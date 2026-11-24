<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Models\Chord;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Chord */
final class ChordResource extends JsonResource
{
    /** @return array{slug: string, name: string, difficulty: string, is_trackable: bool, chord_data: array<string, mixed>} */
    public function toArray(Request $request): array
    {
        return [
            'slug' => $this->slug,
            'name' => $this->name,
            'difficulty' => $this->difficulty,
            'is_trackable' => $this->is_trackable,
            'chord_data' => $this->chord_data,
        ];
    }
}
