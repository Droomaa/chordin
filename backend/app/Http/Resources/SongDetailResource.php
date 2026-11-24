<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Models\Song;
use App\Models\SongChord;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/**
 * Detail lagu. Relasi `chords` harus sudah dimuat SongService::detailFor (terfilter varian, urut position).
 *
 * @mixin Song
 */
final class SongDetailResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'title' => $this->title,
            'artist' => $this->artist,
            'is_premium' => $this->is_premium,
            'capo' => $this->capo,
            'tablature' => $this->tablature,
            'variant' => $this->resource->chordVariant(),
            'chords' => $this->chords->map(fn (SongChord $item): array => [
                'position' => $item->position,
                'label' => $item->label,
                'chord' => [
                    'slug' => $item->chord->slug,
                    'name' => $item->chord->name,
                    'is_trackable' => $item->chord->is_trackable,
                    'chord_data' => $item->chord->chord_data,
                ],
            ])->values()->all(),
        ];
    }
}
