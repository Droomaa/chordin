<?php

declare(strict_types=1);

namespace App\Models;

use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;

/**
 * @property int $id
 * @property string $title
 * @property string $artist
 * @property int $popularity_rank
 * @property bool $is_premium
 * @property int $capo
 * @property string|null $tablature
 */
class Song extends Model
{
    use HasFactory;

    protected $fillable = ['title', 'artist', 'popularity_rank', 'is_premium', 'capo', 'tablature'];

    /** @return array<string, string> */
    protected function casts(): array
    {
        return [
            'popularity_rank' => 'integer',
            'is_premium' => 'boolean',
            'capo' => 'integer',
        ];
    }

    /** @return HasMany<SongChord, $this> */
    public function chords(): HasMany
    {
        return $this->hasMany(SongChord::class);
    }
}
