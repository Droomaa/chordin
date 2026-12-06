<?php

declare(strict_types=1);

namespace App\Services\Songs;

use App\Exceptions\ApiException;
use App\Models\Chord;
use App\Models\Song;
use App\Models\SongLyricChord;
use App\Models\User;

/**
 * Ngulik chord: mengganti, mereset satu, atau mereset semua chord satu lagu untuk satu user.
 * Gerbang Premium ada di middleware EnsureUserIsPremium; aturan penerapan override ada di ChordOverrideMap.
 */
final class ChordOverrideService
{
    /**
     * Pengganti yang sama dengan chord asli (tanpa membedakan huruf) dianggap reset. Pengganti yang cocok
     * dengan nama chord katalog disimpan dengan nama katalog dan memakai data chord katalog.
     *
     * @throws ApiException 404 bila chord asli tidak dipakai lagu ini.
     */
    public function save(User $user, Song $song, Chord $original, string $replacement): ResolvedChord
    {
        $this->ensureUsedIn($song, $original);

        if (mb_strtolower($replacement) === mb_strtolower($original->name)) {
            $this->deleteOverride($user, $song, $original);

            return ResolvedChord::unchanged($original);
        }

        $catalog = Chord::query()->whereRaw('LOWER(name) = ?', [mb_strtolower($replacement)])->first();

        $override = $user->chordOverrides()->updateOrCreate(
            ['song_id' => $song->id, 'original_chord_id' => $original->id],
            ['replacement_name' => $catalog->name ?? $replacement, 'replacement_chord_id' => $catalog?->id],
        );

        return new ResolvedChord($original, $override->replacement_name, $catalog, true);
    }

    /**
     * Idempoten: reset chord yang tidak di-override tetap sukses.
     *
     * @throws ApiException 404 bila chord asli tidak dipakai lagu ini.
     */
    public function reset(User $user, Song $song, Chord $original): void
    {
        $this->ensureUsedIn($song, $original);
        $this->deleteOverride($user, $song, $original);
    }

    public function resetAll(User $user, Song $song): void
    {
        $user->chordOverrides()->where('song_id', $song->id)->delete();
    }

    private function deleteOverride(User $user, Song $song, Chord $original): void
    {
        $user->chordOverrides()
            ->where('song_id', $song->id)
            ->where('original_chord_id', $original->id)
            ->delete();
    }

    /** Chord asli harus muncul di progresi varian lagu atau di lembar liriknya. */
    private function ensureUsedIn(Song $song, Chord $original): void
    {
        $inProgression = $song->chords()
            ->where('variant', $song->chordVariant())
            ->where('chord_id', $original->id)
            ->exists();

        $inLyrics = $inProgression || SongLyricChord::query()
            ->where('chord_id', $original->id)
            ->whereHas('line', fn ($query) => $query->where('song_id', $song->id))
            ->exists();

        if (! $inLyrics) {
            throw ApiException::notFound();
        }
    }
}
