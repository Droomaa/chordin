<?php

declare(strict_types=1);

use App\Models\Chord;
use App\Models\Song;
use App\Models\SongChord;
use App\Models\User;
use Illuminate\Database\QueryException;
use Illuminate\Foundation\Testing\RefreshDatabase;

uses(RefreshDatabase::class);

it('defaults a new user to non premium', function () {
    expect(User::factory()->create()->is_premium)->toBeFalse();
});

it('ignores is_premium in mass assignment', function () {
    $user = User::create([
        'name' => 'Mallory',
        'email' => 'mallory@example.com',
        'password' => 'secret-password',
        'is_premium' => true,
    ]);

    expect($user->fresh()->is_premium)->toBeFalse();
});

it('enforces unique position per song and variant', function () {
    $song = Song::factory()->create();
    $chord = Chord::factory()->create();
    $row = ['song_id' => $song->id, 'chord_id' => $chord->id, 'position' => 1, 'variant' => 'simple'];

    SongChord::create($row);

    expect(fn () => SongChord::create($row))->toThrow(QueryException::class);
});

it('allows the same position in the other variant', function () {
    $song = Song::factory()->create();
    $chord = Chord::factory()->create();

    SongChord::create(['song_id' => $song->id, 'chord_id' => $chord->id, 'position' => 1, 'variant' => 'simple']);
    $other = SongChord::create(['song_id' => $song->id, 'chord_id' => $chord->id, 'position' => 1, 'variant' => 'original']);

    expect($other->exists)->toBeTrue();
});

it('casts chord_data to array', function () {
    $chord = Chord::factory()->create();

    expect($chord->fresh()->chord_data)->toBeArray()
        ->and($chord->fresh()->chord_data['schema_version'])->toBe(1);
});

it('deletes song chords with their song', function () {
    $song = Song::factory()->create();
    $chord = Chord::factory()->create();
    SongChord::create(['song_id' => $song->id, 'chord_id' => $chord->id, 'position' => 1, 'variant' => 'simple']);

    $song->delete();

    expect(SongChord::count())->toBe(0);
});

it('refuses to delete a chord that a song uses', function () {
    $song = Song::factory()->create();
    $chord = Chord::factory()->create();
    SongChord::create(['song_id' => $song->id, 'chord_id' => $chord->id, 'position' => 1, 'variant' => 'simple']);

    expect(fn () => $chord->delete())->toThrow(QueryException::class);
});
