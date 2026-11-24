<?php

declare(strict_types=1);

namespace Database\Seeders;

use App\Models\Chord;
use App\Models\Song;
use Database\Seeders\Data\SongCatalog;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\DB;
use InvalidArgumentException;

class SongSeeder extends Seeder
{
    public function run(): void
    {
        $chordIds = Chord::query()->pluck('id', 'slug');

        DB::transaction(function () use ($chordIds): void {
            foreach (SongCatalog::all() as $row) {
                $song = Song::updateOrCreate(
                    ['popularity_rank' => $row['popularity_rank']],
                    [
                        'title' => $row['title'],
                        'artist' => $row['artist'],
                        'is_premium' => $row['is_premium'],
                        'capo' => $row['capo'],
                        'tablature' => null,
                    ],
                );

                $song->chords()->delete();

                $variant = $row['is_premium'] ? 'original' : 'simple';

                foreach ($row['progression'] ?? [] as $index => $slug) {
                    $chordId = $chordIds[$slug] ?? throw new InvalidArgumentException(
                        "Song '{$row['title']}' references unknown chord '{$slug}'. Run ChordSeeder first."
                    );

                    $song->chords()->create([
                        'chord_id' => $chordId,
                        'position' => $index + 1,
                        'variant' => $variant,
                        'label' => null,
                    ]);
                }
            }
        });
    }
}
