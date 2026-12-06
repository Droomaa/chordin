<?php

declare(strict_types=1);

namespace Database\Seeders;

use App\Models\Chord;
use App\Models\Song;
use Database\Seeders\Data\LyricCatalog;
use Database\Seeders\Data\SongCatalog;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\DB;
use InvalidArgumentException;

class SongSeeder extends Seeder
{
    public function run(): void
    {
        $chordIds = Chord::query()->pluck('id', 'slug');

        $lyrics = LyricCatalog::all();

        DB::transaction(function () use ($chordIds, $lyrics): void {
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

                $this->seedLyrics($song, $lyrics[$row['popularity_rank']] ?? [], $row['progression'] ?? [], $chordIds->all());
            }
        });
    }

    /**
     * Mengganti lembar lirik lagu (idempoten); baris chord ikut terhapus lewat cascade.
     *
     * @param  list<array{section: ?string, text: string, chords: array<int, string>}>  $lines
     * @param  list<string>  $progression
     * @param  array<string, int>  $chordIds
     */
    private function seedLyrics(Song $song, array $lines, array $progression, array $chordIds): void
    {
        $song->lyricLines()->delete();

        if ($lines === []) {
            return;
        }

        try {
            LyricCatalog::validate($lines, $progression);
        } catch (InvalidArgumentException $e) {
            throw new InvalidArgumentException("Song '{$song->title}': {$e->getMessage()}", previous: $e);
        }

        foreach ($lines as $index => $line) {
            $lyricLine = $song->lyricLines()->create([
                'line_no' => $index + 1,
                'section' => $line['section'],
                'text' => $line['text'],
            ]);

            foreach ($line['chords'] as $offset => $slug) {
                $lyricLine->chords()->create(['char_offset' => $offset, 'chord_id' => $chordIds[$slug]]);
            }
        }
    }
}
