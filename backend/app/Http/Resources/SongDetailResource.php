<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Models\Song;
use App\Models\SongChord;
use App\Models\SongLyricChord;
use App\Models\SongLyricLine;
use App\Services\Songs\ChordOverrideMap;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/**
 * Detail lagu. Relasi `chords` dan `lyricLines.chords.chord` harus sudah dimuat SongService::detailFor;
 * override user diterapkan ke setiap kemunculan chord di progresi dan lirik.
 *
 * @mixin Song
 */
final class SongDetailResource extends JsonResource
{
    public function __construct(Song $resource, private readonly ChordOverrideMap $overrides)
    {
        parent::__construct($resource);
    }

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
                ...$this->overrides->resolve($item->chord)->toArray(),
            ])->values()->all(),
            'lyrics' => $this->lyrics(),
        ];
    }

    /** @return list<array<string, mixed>>|null */
    private function lyrics(): ?array
    {
        if ($this->lyricLines->isEmpty()) {
            return null;
        }

        return $this->lyricLines->map(fn (SongLyricLine $line): array => [
            'line_no' => $line->line_no,
            'section' => $line->section,
            'text' => $line->text,
            'chords' => $line->chords->map(fn (SongLyricChord $chord): array => [
                'char_offset' => $chord->char_offset,
                ...$this->overrides->resolve($chord->chord)->toArray(),
            ])->values()->all(),
        ])->values()->all();
    }
}
