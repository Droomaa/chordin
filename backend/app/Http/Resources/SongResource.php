<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Models\Song;
use App\Models\User;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/**
 * Item daftar lagu. `lyric_lines_exists` diisi `withExists('lyricLines')` di SongService::paginate.
 *
 * @mixin Song
 */
final class SongResource extends JsonResource
{
    /** @return array{id: int, title: string, artist: string, popularity_rank: int, is_premium: bool, is_locked: bool, has_lyrics: bool} */
    public function toArray(Request $request): array
    {
        /** @var User $user */
        $user = $request->user();

        return [
            'id' => $this->id,
            'title' => $this->title,
            'artist' => $this->artist,
            'popularity_rank' => $this->popularity_rank,
            'is_premium' => $this->is_premium,
            'is_locked' => $this->resource->isLockedFor($user),
            'has_lyrics' => (bool) $this->lyric_lines_exists,
        ];
    }
}
