<?php

declare(strict_types=1);

namespace App\Models;

use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;

/**
 * @property int $id
 * @property string $slug
 * @property string $name
 * @property string $difficulty basic|intermediate
 * @property bool $is_trackable
 * @property array<string, mixed> $chord_data
 */
class Chord extends Model
{
    use HasFactory;

    /** Nilai enum kolom `difficulty`, sama dengan migrasi. */
    public const DIFFICULTIES = ['basic', 'intermediate'];

    protected $fillable = ['slug', 'name', 'difficulty', 'is_trackable', 'chord_data'];

    /** @return array<string, string> */
    protected function casts(): array
    {
        return [
            'is_trackable' => 'boolean',
            'chord_data' => 'array',
        ];
    }

    /** @return HasMany<SongChord, $this> */
    public function songChords(): HasMany
    {
        return $this->hasMany(SongChord::class);
    }
}
