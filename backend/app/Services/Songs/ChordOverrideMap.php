<?php

declare(strict_types=1);

namespace App\Services\Songs;

use App\Models\Chord;
use App\Models\Song;
use App\Models\User;
use App\Models\UserChordOverride;
use Illuminate\Support\Collection;

/**
 * Override ngulik milik satu user untuk satu lagu, dimuat dengan satu query. Override hanya berlaku saat
 * user sedang premium; datanya tetap tersimpan saat user turun ke Free dan kembali berlaku saat upgrade.
 */
final class ChordOverrideMap
{
    /** @param  Collection<int, UserChordOverride>  $byOriginalId */
    private function __construct(private readonly Collection $byOriginalId) {}

    public static function for(User $user, Song $song): self
    {
        if (! $user->is_premium) {
            return self::empty();
        }

        return new self(
            $user->chordOverrides()
                ->where('song_id', $song->id)
                ->with('replacementChord')
                ->get()
                ->keyBy('original_chord_id'),
        );
    }

    public static function empty(): self
    {
        return new self(new Collection);
    }

    public function resolve(Chord $original): ResolvedChord
    {
        $override = $this->byOriginalId->get($original->id);

        if ($override === null) {
            return ResolvedChord::unchanged($original);
        }

        return new ResolvedChord($original, $override->replacement_name, $override->replacementChord, true);
    }
}
