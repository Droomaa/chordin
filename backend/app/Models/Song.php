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

    /** @return HasMany<SongLyricLine, $this> */
    public function lyricLines(): HasMany
    {
        return $this->hasMany(SongLyricLine::class)->orderBy('line_no');
    }

    /** Satu-satunya aturan entitlement: lagu premium terkunci bagi user non-premium. */
    public function isLockedFor(User $user): bool
    {
        return $this->is_premium && ! $user->is_premium;
    }

    /** Varian progresi yang disajikan: lagu premium memakai `original`, lagu free memakai `simple`. */
    public function chordVariant(): string
    {
        return $this->is_premium ? SongChord::VARIANT_ORIGINAL : SongChord::VARIANT_SIMPLE;
    }
}
