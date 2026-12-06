<?php

declare(strict_types=1);

use App\Models\Chord;
use App\Models\Song;
use App\Models\SongChord;
use App\Models\SongLyricChord;
use App\Models\SongLyricLine;
use App\Support\ChordDataValidator;
use Database\Seeders\DatabaseSeeder;
use Illuminate\Foundation\Testing\RefreshDatabase;

uses(RefreshDatabase::class);

beforeEach(fn () => $this->seed(DatabaseSeeder::class));

it('seeds twelve valid chords', function () {
    expect(Chord::count())->toBe(12);

    $invalid = Chord::all()
        ->filter(fn (Chord $chord) => ChordDataValidator::errors($chord->chord_data) !== [])
        ->pluck('slug')
        ->all();

    expect($invalid)->toBe([]);

    expect(Chord::whereSlug('c')->first()->is_trackable)->toBeTrue()
        ->and(Chord::whereSlug('f')->first()->is_trackable)->toBeFalse()
        ->and(Chord::whereSlug('bm')->first()->is_trackable)->toBeFalse();
});

it('seeds eight basic and four intermediate chords', function () {
    expect(Chord::where('difficulty', 'basic')->count())->toBe(8)
        ->and(Chord::where('difficulty', 'intermediate')->count())->toBe(4);
});

it('never marks a barre chord as trackable', function () {
    $offenders = Chord::all()
        ->filter(fn (Chord $chord) => $chord->chord_data['barre'] !== null && $chord->is_trackable)
        ->pluck('slug')
        ->all();

    expect($offenders)->toBe([]);
});

it('seeds thirty five songs with ranks one to thirty five', function () {
    expect(Song::count())->toBe(35)
        ->and(Song::orderBy('popularity_rank')->pluck('popularity_rank')->all())->toBe(range(1, 35))
        ->and(Song::where('is_premium', false)->count())->toBe(23)
        ->and(Song::where('is_premium', true)->count())->toBe(12);
});

it('gives at least ten songs a progression', function () {
    expect(Song::has('chords')->count())->toBeGreaterThanOrEqual(10);
});

it('uses the simple variant for free songs and original for premium songs', function () {
    $offenders = Song::with('chords')->has('chords')->get()
        ->filter(function (Song $song) {
            $expected = $song->is_premium ? 'original' : 'simple';

            return $song->chords->pluck('variant')->unique()->values()->all() !== [$expected];
        })
        ->pluck('title')
        ->all();

    expect($offenders)->toBe([]);
});

it('numbers chord positions from one without gaps', function () {
    $offenders = Song::with('chords')->has('chords')->get()
        ->filter(function (Song $song) {
            $positions = $song->chords->pluck('position')->sort()->values()->all();

            return $positions !== range(1, count($positions));
        })
        ->pluck('title')
        ->all();

    expect($offenders)->toBe([]);
});

it('keeps premium tablature empty for now', function () {
    expect(Song::whereNotNull('tablature')->count())->toBe(0);
});

it('can be seeded twice without duplicates', function () {
    $songChords = SongChord::count();
    $lyricLines = SongLyricLine::count();
    $lyricChords = SongLyricChord::count();

    $this->seed(DatabaseSeeder::class);

    expect(Chord::count())->toBe(12)
        ->and(Song::count())->toBe(35)
        ->and(SongChord::count())->toBe($songChords)
        ->and(SongLyricLine::count())->toBe($lyricLines)
        ->and(SongLyricChord::count())->toBe($lyricChords);
});
