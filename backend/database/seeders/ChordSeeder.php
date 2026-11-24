<?php

declare(strict_types=1);

namespace Database\Seeders;

use App\Models\Chord;
use App\Support\ChordDataValidator;
use Database\Seeders\Data\ChordCatalog;
use Illuminate\Database\Seeder;
use InvalidArgumentException;

class ChordSeeder extends Seeder
{
    public function run(): void
    {
        foreach (ChordCatalog::all() as $row) {
            $errors = ChordDataValidator::errors($row['chord_data']);
            if ($errors !== []) {
                throw new InvalidArgumentException(
                    "Invalid chord_data for '{$row['slug']}': ".implode(' ', $errors)
                );
            }

            if ($row['chord_data']['barre'] !== null && $row['is_trackable']) {
                throw new InvalidArgumentException(
                    "Chord '{$row['slug']}' has a barre and must have is_trackable = false."
                );
            }

            Chord::updateOrCreate(
                ['slug' => $row['slug']],
                [
                    'name' => $row['name'],
                    'difficulty' => $row['difficulty'],
                    'is_trackable' => $row['is_trackable'],
                    'chord_data' => $row['chord_data'],
                ],
            );
        }
    }
}
