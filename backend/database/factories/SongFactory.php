<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Models\Song;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Song> */
class SongFactory extends Factory
{
    protected $model = Song::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'title' => fake()->words(3, true),
            'artist' => fake()->name(),
            'popularity_rank' => fake()->unique()->numberBetween(1, 100),
            'is_premium' => false,
            'capo' => 0,
            'tablature' => null,
        ];
    }

    public function premium(): static
    {
        return $this->state(fn (): array => ['is_premium' => true]);
    }
}
