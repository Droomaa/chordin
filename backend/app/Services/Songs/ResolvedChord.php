<?php

declare(strict_types=1);

namespace App\Services\Songs;

use App\Models\Chord;

/**
 * Satu chord lagu setelah override user diterapkan. Bentuk JSON-nya dipakai di `chords` dan `lyrics`.
 */
final class ResolvedChord
{
    public function __construct(
        public readonly Chord $original,
        public readonly string $name,
        public readonly ?Chord $replacement,
        public readonly bool $isOverridden,
    ) {}

    public static function unchanged(Chord $original): self
    {
        return new self($original, $original->name, null, false);
    }

    /**
     * Pengganti yang cocok dengan katalog memakai data chord katalog; teks bebas tidak punya slug,
     * diagram, maupun pelacakan kamera.
     *
     * @return array{
     *     chord: array{slug: ?string, name: string, is_trackable: bool, chord_data: array<string, mixed>|null},
     *     original: array{slug: string, name: string},
     *     is_overridden: bool
     * }
     */
    public function toArray(): array
    {
        $shown = $this->isOverridden ? $this->replacement : $this->original;

        return [
            'chord' => [
                'slug' => $shown?->slug,
                'name' => $this->name,
                'is_trackable' => $shown?->is_trackable ?? false,
                'chord_data' => $shown?->chord_data,
            ],
            'original' => [
                'slug' => $this->original->slug,
                'name' => $this->original->name,
            ],
            'is_overridden' => $this->isOverridden,
        ];
    }
}
