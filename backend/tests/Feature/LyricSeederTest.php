<?php

declare(strict_types=1);

use App\Models\Chord;
use App\Models\Song;
use App\Models\SongLyricLine;
use App\Models\User;
use App\Models\UserChordOverride;
use Database\Seeders\Data\LyricCatalog;
use Database\Seeders\DatabaseSeeder;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Database\QueryException;
use Illuminate\Foundation\Testing\RefreshDatabase;

uses(RefreshDatabase::class);

beforeEach(fn () => $this->seed(DatabaseSeeder::class));

/** @return Collection<int, Song> */
function lyricSongs(): Collection
{
    return Song::query()
        ->has('lyricLines')
        ->with(['lyricLines.chords.chord', 'chords.chord'])
        ->orderBy('popularity_rank')
        ->get();
}

it('seeds five lyric songs ranked 31 to 35, three free and two premium', function () {
    $songs = lyricSongs();

    expect($songs->pluck('popularity_rank')->all())->toBe([31, 32, 33, 34, 35])
        ->and($songs->where('is_premium', false))->toHaveCount(3)
        ->and($songs->where('is_premium', true))->toHaveCount(2);
});

it('every lyric song also has a practice progression', function () {
    $offenders = lyricSongs()
        ->filter(fn (Song $song): bool => $song->chords->where('variant', $song->chordVariant())->isEmpty())
        ->pluck('title')
        ->all();

    expect($offenders)->toBe([]);
});

it('line numbers are contiguous from 1 per song', function () {
    $offenders = lyricSongs()
        ->filter(function (Song $song): bool {
            $numbers = $song->lyricLines->pluck('line_no')->all();

            return $numbers !== range(1, count($numbers));
        })
        ->pluck('title')
        ->all();

    expect($offenders)->toBe([]);
});

it('every lyric chord offset is within its line text unless the line is empty', function () {
    $offenders = SongLyricLine::query()->with('chords')->get()
        ->filter(fn (SongLyricLine $line): bool => $line->text !== ''
            && $line->chords->contains(fn ($chord): bool => $chord->char_offset > mb_strlen($line->text)))
        ->map(fn (SongLyricLine $line): string => "{$line->song_id}:{$line->line_no}")
        ->values()
        ->all();

    expect($offenders)->toBe([]);
});

it('every lyric chord appears in the song progression of its variant', function () {
    $offenders = [];
    foreach (lyricSongs() as $song) {
        $progression = $song->chords->where('variant', $song->chordVariant())->pluck('chord.slug')->unique();
        $lyric = $song->lyricLines->flatMap->chords->pluck('chord.slug')->unique();

        foreach ($lyric->diff($progression) as $slug) {
            $offenders[] = "{$song->title}:{$slug}";
        }
    }

    expect($offenders)->toBe([]);
});

it('validate rejects offset beyond text', function () {
    LyricCatalog::validate([
        ['section' => null, 'text' => 'Hai', 'chords' => [4 => 'c']],
    ], ['c']);
})->throws(InvalidArgumentException::class);

it('validate rejects chord not in the song progression', function () {
    LyricCatalog::validate([
        ['section' => 'Verse', 'text' => 'Hai dunia', 'chords' => [0 => 'c', 4 => 'g']],
    ], ['c']);
})->throws(InvalidArgumentException::class);

it('validate accepts a chord at the end of the line and on an empty line', function () {
    LyricCatalog::validate([
        ['section' => null, 'text' => 'Hai', 'chords' => [3 => 'c']],
        ['section' => null, 'text' => '', 'chords' => [8 => 'c']],
    ], ['c']);

    expect(true)->toBeTrue();
});

it('duplicate override for same user song and original chord violates unique key', function () {
    $user = User::factory()->create();
    $song = Song::query()->firstOrFail();
    $chord = Chord::query()->where('slug', 'f')->firstOrFail();
    $row = ['song_id' => $song->id, 'original_chord_id' => $chord->id, 'replacement_name' => 'Fmaj7'];

    $user->chordOverrides()->create($row);

    expect(fn () => $user->chordOverrides()->create($row))->toThrow(QueryException::class);
    expect(UserChordOverride::query()->count())->toBe(1);
});
