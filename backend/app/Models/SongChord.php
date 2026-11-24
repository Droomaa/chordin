<?php

declare(strict_types=1);

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

/**
 * @property int $id
 * @property int $song_id
 * @property int $chord_id
 * @property int $position
 * @property string $variant simple|original
 * @property string|null $label
 */
class SongChord extends Model
{
    public const VARIANT_SIMPLE = 'simple';

    public const VARIANT_ORIGINAL = 'original';

    public $timestamps = false;

    protected $fillable = ['song_id', 'chord_id', 'position', 'variant', 'label'];

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['position' => 'integer'];
    }

    /** @return BelongsTo<Song, $this> */
    public function song(): BelongsTo
    {
        return $this->belongsTo(Song::class);
    }

    /** @return BelongsTo<Chord, $this> */
    public function chord(): BelongsTo
    {
        return $this->belongsTo(Chord::class);
    }
}
