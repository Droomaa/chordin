<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Models\Chord;
use Database\Seeders\Data\ChordCatalog;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Chord> */
class ChordFactory extends Factory
{
    protected $model = Chord::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        $slug = fake()->unique()->bothify('ch-####');

        return [
            'slug' => $slug,
            'name' => strtoupper($slug),
            'difficulty' => 'basic',
            'is_trackable' => true,
            'chord_data' => ChordCatalog::build('x32010', [5 => 3, 4 => 2, 2 => 1]),
        ];
    }
}
