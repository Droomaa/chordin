<?php

declare(strict_types=1);

use App\Models\Chord;
use App\Models\Song;
use App\Models\User;
use Illuminate\Database\Eloquent\Factories\Sequence;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;

uses(RefreshDatabase::class);

function songsUser(bool $premium = false): User
{
    $user = User::factory()->create();
    if ($premium) {
        $user->forceFill(['is_premium' => true, 'premium_activated_at' => now()])->save();
    }

    return $user;
}

function addSongChord(Song $song, string $slug, int $position, string $variant, ?string $label = null): void
{
    $song->chords()->create([
        'chord_id' => Chord::query()->where('slug', $slug)->value('id'),
        'position' => $position,
        'variant' => $variant,
        'label' => $label,
    ]);
}

beforeEach(function () {
    $this->seed();
});

it('requires token', function () {
    $this->getJson('/api/v1/songs')
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED');

    $this->getJson('/api/v1/songs/'.Song::query()->value('id'))
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED');
});

it('lists twenty songs by rank by default', function () {
    $response = $this->actingAs(songsUser())->getJson('/api/v1/songs');

    $response->assertOk()
        ->assertJsonCount(20, 'data')
        ->assertJsonStructure([
            'data' => [['id', 'title', 'artist', 'popularity_rank', 'is_premium', 'is_locked']],
            'meta' => ['current_page', 'last_page', 'per_page', 'total'],
        ])
        ->assertJsonPath('meta', ['current_page' => 1, 'last_page' => 2, 'per_page' => 20, 'total' => 35]);

    expect($response->json('data.*.popularity_rank'))->toBe(range(1, 20))
        ->and($response->json())->not->toHaveKey('links');
});

it('returns the second page', function () {
    $response = $this->actingAs(songsUser())->getJson('/api/v1/songs?page=2');

    $response->assertOk()->assertJsonPath('meta.current_page', 2);
    expect($response->json('data.*.popularity_rank'))->toBe(range(21, 35));
});

it('per_page 30 returns thirty', function () {
    $this->actingAs(songsUser())->getJson('/api/v1/songs?per_page=30')
        ->assertOk()
        ->assertJsonCount(30, 'data')
        ->assertJsonPath('meta.per_page', 30)
        ->assertJsonPath('meta.last_page', 2);
});

it('per_page 100 is clamped to 50', function () {
    Song::factory()->count(30)->state(new Sequence(fn (Sequence $s): array => ['popularity_rank' => 36 + $s->index]))->create();

    $this->actingAs(songsUser())->getJson('/api/v1/songs?per_page=100')
        ->assertOk()
        ->assertJsonCount(50, 'data')
        ->assertJsonPath('meta.per_page', 50)
        ->assertJsonPath('meta.total', 65);
});

it('per_page abc falls back to 20', function (string $perPage) {
    $this->actingAs(songsUser())->getJson('/api/v1/songs?per_page='.$perPage)
        ->assertOk()
        ->assertJsonCount(20, 'data')
        ->assertJsonPath('meta.per_page', 20);
})->with(['abc', '0', '-5', '2.5']);

it('is_locked true only for premium song and non premium user', function () {
    $free = $this->actingAs(songsUser())->getJson('/api/v1/songs?per_page=30')->assertOk()->json('data');

    expect(collect($free)->every(fn (array $s): bool => $s['is_locked'] === $s['is_premium']))->toBeTrue()
        ->and(collect($free)->where('is_locked', true))->toHaveCount(10);

    $this->app['auth']->forgetGuards();

    $premium = $this->actingAs(songsUser(premium: true))->getJson('/api/v1/songs?per_page=30')->assertOk()->json('data');

    expect(collect($premium)->where('is_locked', true))->toHaveCount(0);
});

it('free song detail returns simple chords in position order', function () {
    $song = Song::factory()->create(['popularity_rank' => 99, 'capo' => 0]);
    addSongChord($song, 'g', 3, 'simple');
    addSongChord($song, 'c', 1, 'simple', 'Intro');
    addSongChord($song, 'am', 2, 'simple');
    addSongChord($song, 'f', 1, 'original');

    $response = $this->actingAs(songsUser())->getJson("/api/v1/songs/{$song->id}");

    $response->assertOk()
        ->assertJsonPath('data.id', $song->id)
        ->assertJsonPath('data.is_premium', false)
        ->assertJsonPath('data.variant', 'simple')
        ->assertJsonCount(3, 'data.chords')
        ->assertJsonPath('data.chords.0', [
            'position' => 1,
            'label' => 'Intro',
            'chord' => [
                'slug' => 'c',
                'name' => 'C',
                'is_trackable' => true,
                'chord_data' => Chord::query()->where('slug', 'c')->first()->chord_data,
            ],
            'original' => ['slug' => 'c', 'name' => 'C'],
            'is_overridden' => false,
        ]);

    expect($response->json('data.chords.*.position'))->toBe([1, 2, 3])
        ->and($response->json('data.chords.*.chord.slug'))->toBe(['c', 'am', 'g'])
        ->and($response->json('data'))->toHaveKeys(['title', 'artist', 'capo', 'tablature']);
});

it('premium song detail is 403 PREMIUM_REQUIRED for non premium user', function () {
    $song = Song::factory()->premium()->create(['popularity_rank' => 99]);
    addSongChord($song, 'c', 1, 'original');

    $response = $this->actingAs(songsUser())->getJson("/api/v1/songs/{$song->id}");

    $response->assertForbidden()
        ->assertJsonPath('code', 'PREMIUM_REQUIRED')
        ->assertJsonStructure(['message', 'code']);
    expect($response->json('data'))->toBeNull();
});

it('premium song detail returns original variant and capo for premium user', function () {
    $song = Song::factory()->premium()->create(['popularity_rank' => 99, 'capo' => 2, 'tablature' => 'e|---0---|']);
    addSongChord($song, 'c', 1, 'simple');
    addSongChord($song, 'f', 2, 'original');
    addSongChord($song, 'c7', 1, 'original');

    $response = $this->actingAs(songsUser(premium: true))->getJson("/api/v1/songs/{$song->id}");

    $response->assertOk()
        ->assertJsonPath('data.is_premium', true)
        ->assertJsonPath('data.variant', 'original')
        ->assertJsonPath('data.capo', 2)
        ->assertJsonPath('data.tablature', 'e|---0---|')
        ->assertJsonPath('data.chords.1.chord.is_trackable', false);

    expect($response->json('data.chords.*.chord.slug'))->toBe(['c7', 'f']);
});

it('unknown song is 404 NOT_FOUND', function (string $id) {
    $this->actingAs(songsUser())->getJson("/api/v1/songs/{$id}")
        ->assertNotFound()
        ->assertJsonPath('code', 'NOT_FOUND');
})->with(['999999', 'abc']);

it('song without chords returns 200 with empty chords', function () {
    $song = Song::factory()->create(['popularity_rank' => 99]);

    $this->actingAs(songsUser())->getJson("/api/v1/songs/{$song->id}")
        ->assertOk()
        ->assertJsonPath('data.chords', [])
        ->assertJsonPath('data.variant', 'simple');
});

it('loads song detail with a constant number of queries', function () {
    $song = Song::factory()->create(['popularity_rank' => 99]);
    foreach (['c', 'g', 'am', 'f', 'd', 'em'] as $i => $slug) {
        addSongChord($song, $slug, $i + 1, 'simple');
    }
    $user = songsUser();

    DB::enableQueryLog();
    $this->actingAs($user)->getJson("/api/v1/songs/{$song->id}")->assertOk();

    // song binding + song_chords + chords + song_lyric_lines (kosong, jadi chord lirik tidak dimuat);
    // override tidak di-query untuk user free.
    expect(count(DB::getQueryLog()))->toBeLessThanOrEqual(4);
});
