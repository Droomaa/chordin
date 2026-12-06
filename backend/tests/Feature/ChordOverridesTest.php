<?php

declare(strict_types=1);

use App\Models\Chord;
use App\Models\Song;
use App\Models\User;
use App\Models\UserChordOverride;
use Illuminate\Foundation\Testing\RefreshDatabase;

uses(RefreshDatabase::class);

beforeEach(function () {
    $this->seed();
    // Auld Lang Syne (rank 34, premium) memakai C, G7, dan F di progresi dan lirik.
    $this->song = Song::query()->where('popularity_rank', 34)->firstOrFail();
});

function overridesUser(bool $premium = true): User
{
    $user = User::factory()->create();
    if ($premium) {
        $user->forceFill(['is_premium' => true, 'premium_activated_at' => now()])->save();
    }

    return $user;
}

function overrideUrl(Song $song, ?string $slug = null): string
{
    return "/api/v1/songs/{$song->id}/chord-overrides".($slug === null ? '' : "/{$slug}");
}

it('requires token', function () {
    $this->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'Fmaj7'])->assertUnauthorized()->assertJsonPath('code', 'UNAUTHENTICATED');
    $this->deleteJson(overrideUrl($this->song, 'f'))->assertUnauthorized();
    $this->deleteJson(overrideUrl($this->song))->assertUnauthorized();
});

it('free user gets 403 PREMIUM_REQUIRED on save, reset and reset all', function () {
    $free = overridesUser(premium: false);
    $freeSong = Song::query()->where('popularity_rank', 31)->firstOrFail();

    $this->actingAs($free)->putJson(overrideUrl($freeSong, 'g7'), ['replacement' => 'G'])->assertForbidden()->assertJsonPath('code', 'PREMIUM_REQUIRED');
    $this->actingAs($free)->deleteJson(overrideUrl($freeSong, 'g7'))->assertForbidden()->assertJsonPath('code', 'PREMIUM_REQUIRED');
    $this->actingAs($free)->deleteJson(overrideUrl($freeSong))->assertForbidden()->assertJsonPath('code', 'PREMIUM_REQUIRED');

    expect(UserChordOverride::query()->count())->toBe(0);
});

it('premium user saves override and song detail reflects it', function () {
    $user = overridesUser();

    $this->actingAs($user)->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'Fmaj7'])
        ->assertOk()
        ->assertExactJson(['data' => [
            'chord' => ['slug' => null, 'name' => 'Fmaj7', 'is_trackable' => false, 'chord_data' => null],
            'original' => ['slug' => 'f', 'name' => 'F'],
            'is_overridden' => true,
        ]]);

    $detail = $this->actingAs($user)->getJson("/api/v1/songs/{$this->song->id}")->assertOk();
    $names = collect($detail->json('data.chords'))->where('original.slug', 'f')->pluck('chord.name')->unique()->all();

    expect($names)->toBe(['Fmaj7']);
});

it('saving again updates the same row', function () {
    $user = overridesUser();

    $this->actingAs($user)->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'Fmaj7'])->assertOk();
    $this->actingAs($user)->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'Fsus2'])->assertOk()
        ->assertJsonPath('data.chord.name', 'Fsus2');

    expect(UserChordOverride::query()->count())->toBe(1)
        ->and(UserChordOverride::query()->value('replacement_name'))->toBe('Fsus2');
});

it('catalog match is case insensitive', function () {
    $this->actingAs(overridesUser())->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'AM'])
        ->assertOk()
        ->assertJsonPath('data.chord.slug', 'am')
        ->assertJsonPath('data.chord.name', 'Am')
        ->assertJsonPath('data.chord.is_trackable', true)
        ->assertJsonPath('data.chord.chord_data', Chord::query()->where('slug', 'am')->first()->chord_data);

    expect(UserChordOverride::query()->value('replacement_chord_id'))->toBe(Chord::query()->where('slug', 'am')->value('id'));
});

it('invalid replacement is 422 VALIDATION_ERROR', function (string $replacement) {
    $this->actingAs(overridesUser())->putJson(overrideUrl($this->song, 'f'), ['replacement' => $replacement])
        ->assertUnprocessable()
        ->assertJsonPath('code', 'VALIDATION_ERROR')
        ->assertJsonStructure(['message', 'code', 'errors' => ['replacement']]);

    expect(UserChordOverride::query()->count())->toBe(0);
})->with(['empty' => '', 'H7' => 'H7', 'asdf' => 'asdf', '17 chars' => str_repeat('C', 17), 'script' => 'Am<script>']);

it('missing replacement is 422', function () {
    $this->actingAs(overridesUser())->putJson(overrideUrl($this->song, 'f'), [])
        ->assertUnprocessable()
        ->assertJsonPath('code', 'VALIDATION_ERROR');
});

it('chord not used in song is 404 NOT_FOUND', function () {
    $user = overridesUser();

    $this->actingAs($user)->putJson(overrideUrl($this->song, 'em'), ['replacement' => 'Em7'])->assertNotFound()->assertJsonPath('code', 'NOT_FOUND');
    $this->actingAs($user)->deleteJson(overrideUrl($this->song, 'em'))->assertNotFound()->assertJsonPath('code', 'NOT_FOUND');

    expect(UserChordOverride::query()->count())->toBe(0);
});

it('unknown chord slug is 404', function () {
    $this->actingAs(overridesUser())->putJson(overrideUrl($this->song, 'zz9'), ['replacement' => 'C'])
        ->assertNotFound()
        ->assertJsonPath('code', 'NOT_FOUND');
});

it('replacement equal to original removes override', function () {
    $user = overridesUser();
    $this->actingAs($user)->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'Fmaj7'])->assertOk();

    $this->actingAs($user)->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'F'])
        ->assertOk()
        ->assertJsonPath('data.is_overridden', false)
        ->assertJsonPath('data.chord.slug', 'f')
        ->assertJsonPath('data.chord.name', 'F');

    expect(UserChordOverride::query()->count())->toBe(0);
});

it('reset one restores original and is idempotent', function () {
    $user = overridesUser();
    $this->actingAs($user)->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'Fmaj7'])->assertOk();
    $this->actingAs($user)->putJson(overrideUrl($this->song, 'c'), ['replacement' => 'Cmaj7'])->assertOk();

    $this->actingAs($user)->deleteJson(overrideUrl($this->song, 'f'))->assertNoContent();
    $this->actingAs($user)->deleteJson(overrideUrl($this->song, 'f'))->assertNoContent();

    expect(UserChordOverride::query()->pluck('replacement_name')->all())->toBe(['Cmaj7']);
});

it('reset all removes only this users overrides for this song', function () {
    $user = overridesUser();
    $other = overridesUser();
    $otherSong = Song::query()->where('popularity_rank', 31)->firstOrFail();

    $this->actingAs($user)->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'Fmaj7'])->assertOk();
    $this->actingAs($user)->putJson(overrideUrl($this->song, 'c'), ['replacement' => 'Cmaj7'])->assertOk();
    $this->actingAs($user)->putJson(overrideUrl($otherSong, 'g7'), ['replacement' => 'G'])->assertOk();
    $this->actingAs($other)->putJson(overrideUrl($this->song, 'f'), ['replacement' => 'Fadd9'])->assertOk();

    $this->actingAs($user)->deleteJson(overrideUrl($this->song))->assertNoContent();
    $this->actingAs($user)->deleteJson(overrideUrl($this->song))->assertNoContent();

    expect(UserChordOverride::query()->orderBy('replacement_name')->pluck('replacement_name')->all())->toBe(['Fadd9', 'G']);
});
