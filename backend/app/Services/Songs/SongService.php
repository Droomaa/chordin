<?php

declare(strict_types=1);

namespace App\Services\Songs;

use App\Exceptions\ApiException;
use App\Models\Song;
use App\Models\User;
use Illuminate\Contracts\Pagination\LengthAwarePaginator;
use Illuminate\Database\Eloquent\Relations\HasMany;

final class SongService
{
    /** @return LengthAwarePaginator<int, Song> */
    public function paginate(int $perPage): LengthAwarePaginator
    {
        return Song::query()
            ->orderBy('popularity_rank')
            ->paginate($perPage);
    }

    /**
     * Mengembalikan lagu dengan progresi varian yang berhak diterima user, urut `position`.
     *
     * @throws ApiException 403 PREMIUM_REQUIRED bila lagu premium dan user belum premium.
     */
    public function detailFor(Song $song, User $user): Song
    {
        if ($song->isLockedFor($user)) {
            throw ApiException::premiumRequired();
        }

        return $song->load([
            'chords' => fn (HasMany $query) => $query
                ->where('variant', $song->chordVariant())
                ->orderBy('position')
                ->with('chord'),
        ]);
    }
}
