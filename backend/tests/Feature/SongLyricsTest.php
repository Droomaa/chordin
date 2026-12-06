<?php

declare(strict_types=1);

use App\Models\Chord;
use App\Models\Song;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;

uses(RefreshDatabase::class);

beforeEach(function () {
    $this->seed();
});

function lyricsUser(bool $premium = false): User
{
    $user = User::factory()->create();
    if ($premium) {
        $user->forceFill(['is_premium' => true, 'premium_activated_at' => now()])->save();
    }

    return $user;
}

function songByRank(int $rank): Song
{
    return Song::query()->where('popularity_rank', $rank)->firstOrFail();
}

function chordId(string $slug): int
{
    return (int) Chord::query()->where('slug', $slug)->value('id');
}

/** Override langsung di DB (endpoint ngulik dibuat di Task 26). */
function overrideChord(User $user, Song $song, string $original, string $name, ?string $catalogSlug = null): void
{
    $user->chordOverrides()->create([
        'song_id' => $song->id,
        'original_chord_id' => chordId($original),
        'replacement_name' => $name,
        'replacement_chord_id' => $catalogSlug === null ? null : chordId($catalogSlug),
    ]);
}

/**
 * Semua entri chord (progresi dan lirik) yang chord aslinya $slug.
 *
 * @param  array<string, mixed>  $data
 * @return list<array<string, mixed>>
 */
function entriesFor(array $data, string $slug): array
{
    $lyricChords = collect($data['lyrics'])->flatMap(fn (array $line): array => $line['chords']);

    return collect($data['chords'])->concat($lyricChords)
        ->filter(fn (array $entry): bool => $entry['original']['slug'] === $slug)
        ->values()
        ->all();
}

it('song list items include has_lyrics', function () {
    $songs = collect($this->actingAs(lyricsUser())->getJson('/api/v1/songs?per_page=50')->assertOk()->json('data'));

    expect($songs->every(fn (array $song): bool => is_bool($song['has_lyrics'])))->toBeTrue()
        ->and($songs->where('has_lyrics', true)->pluck('popularity_rank')->all())->toBe([31, 32, 33, 34, 35]);
});

it('song list query count does not grow with page size', function () {
    $user = lyricsUser();
    $count = function (int $perPage) use ($user): int {
        DB::flushQueryLog();
        DB::enableQueryLog();
        $this->actingAs($user)->getJson("/api/v1/songs?per_page={$perPage}")->assertOk();
        $queries = count(DB::getQueryLog());
        DB::disableQueryLog();

        return $queries;
    };

    expect($count(5))->toBe($count(30));
});

it('song without lyrics returns lyrics null', function () {
    $this->actingAs(lyricsUser())->getJson('/api/v1/songs/'.songByRank(1)->id)
        ->assertOk()
        ->assertJsonPath('data.lyrics', null);
});

it('free lyric song returns lines in order with chord offsets for free user', function () {
    $response = $this->actingAs(lyricsUser())->getJson('/api/v1/songs/'.songByRank(31)->id)->assertOk();

    expect($response->json('data.lyrics.*.line_no'))->toBe(range(1, 8))
        ->and($response->json('data.lyrics.0.section'))->toBe('Verse 1')
        ->and($response->json('data.lyrics.1.section'))->toBeNull()
        ->and($response->json('data.lyrics.0.text'))->toBe('Amazing grace, how sweet the sound')
        ->and($response->json('data.lyrics.0.chords.*.char_offset'))->toBe([1, 8, 19, 29])
        ->and($response->json('data.lyrics.0.chords.0'))->toBe([
            'char_offset' => 1,
            'chord' => [
                'slug' => 'g',
                'name' => 'G',
                'is_trackable' => true,
                'chord_data' => Chord::query()->where('slug', 'g')->first()->chord_data,
            ],
            'original' => ['slug' => 'g', 'name' => 'G'],
            'is_overridden' => false,
        ])
        // Offset code point, bukan byte: tanda ’ di awal baris dihitung satu karakter.
        ->and($response->json('data.lyrics.4.chords.0.char_offset'))->toBe(6);
});

it('premium lyric song is 403 PREMIUM_REQUIRED for free user', function () {
    $this->actingAs(lyricsUser())->getJson('/api/v1/songs/'.songByRank(34)->id)
        ->assertForbidden()
        ->assertJsonPath('code', 'PREMIUM_REQUIRED');
});

it('override replaces every occurrence in lyrics and chords', function () {
    $user = lyricsUser(premium: true);
    $song = songByRank(34);
    overrideChord($user, $song, 'f', 'Fmaj7');

    $data = $this->actingAs($user)->getJson("/api/v1/songs/{$song->id}")->assertOk()->json('data');
    $entries = entriesFor($data, 'f');

    expect($entries)->not->toBeEmpty()
        ->and(collect($data['chords'])->pluck('original.slug'))->toContain('f');

    foreach ($entries as $entry) {
        expect($entry['chord'])->toBe(['slug' => null, 'name' => 'Fmaj7', 'is_trackable' => false, 'chord_data' => null])
            ->and($entry['original'])->toBe(['slug' => 'f', 'name' => 'F'])
            ->and($entry['is_overridden'])->toBeTrue();
    }

    expect(collect(entriesFor($data, 'c'))->every(fn (array $entry): bool => $entry['is_overridden'] === false))->toBeTrue();
});

it('override matching catalog name uses catalog chord', function () {
    $user = lyricsUser(premium: true);
    $song = songByRank(34);
    overrideChord($user, $song, 'f', 'Am', 'am');

    $entry = entriesFor($this->actingAs($user)->getJson("/api/v1/songs/{$song->id}")->assertOk()->json('data'), 'f')[0];

    expect($entry['chord']['slug'])->toBe('am')
        ->and($entry['chord']['name'])->toBe('Am')
        ->and($entry['chord']['is_trackable'])->toBeTrue()
        ->and($entry['chord']['chord_data'])->toBe(Chord::query()->where('slug', 'am')->first()->chord_data)
        ->and($entry['is_overridden'])->toBeTrue();
});

it('overrides of another user are not applied', function () {
    $song = songByRank(34);
    overrideChord(lyricsUser(premium: true), $song, 'f', 'Fmaj7');

    $data = $this->actingAs(lyricsUser(premium: true))->getJson("/api/v1/songs/{$song->id}")->assertOk()->json('data');

    expect(collect(entriesFor($data, 'f'))->pluck('chord.name')->unique()->all())->toBe(['F']);
});

it('overrides are ignored after downgrade and return after upgrade', function () {
    $user = lyricsUser(premium: true);
    $song = songByRank(31);
    overrideChord($user, $song, 'g7', 'G');

    $user->forceFill(['is_premium' => false])->save();
    $free = $this->actingAs($user)->getJson("/api/v1/songs/{$song->id}")->assertOk()->json('data');
    expect(collect(entriesFor($free, 'g7'))->pluck('is_overridden')->unique()->all())->toBe([false]);

    $user->forceFill(['is_premium' => true])->save();
    $premium = $this->actingAs($user->fresh())->getJson("/api/v1/songs/{$song->id}")->assertOk()->json('data');
    expect(collect(entriesFor($premium, 'g7'))->pluck('chord.name')->unique()->all())->toBe(['G']);
});

it('loads lyric song detail with overrides in a constant number of queries', function () {
    $user = lyricsUser(premium: true);
    $song = songByRank(35);
    overrideChord($user, $song, 'g7', 'G7sus4');
    overrideChord($user, $song, 'em', 'Em', 'em');

    DB::enableQueryLog();
    $this->actingAs($user)->getJson("/api/v1/songs/{$song->id}")->assertOk();

    // song, song_chords, chords, lyric lines, lyric chords, lyric chord catalog, overrides, replacement chords
    expect(count(DB::getQueryLog()))->toBeLessThanOrEqual(8);
});
