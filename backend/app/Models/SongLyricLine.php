<?php

declare(strict_types=1);

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;

/**
 * Satu baris lirik. `section` (mis. "Verse 1") hanya diisi pada baris pertama sebuah bagian.
 *
 * @property int $id
 * @property int $song_id
 * @property int $line_no
 * @property string|null $section
 * @property string $text
 */
class SongLyricLine extends Model
{
    protected $fillable = ['line_no', 'section', 'text'];

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['line_no' => 'integer'];
    }

    /** @return BelongsTo<Song, $this> */
    public function song(): BelongsTo
    {
        return $this->belongsTo(Song::class);
    }

    /** @return HasMany<SongLyricChord, $this> */
    public function chords(): HasMany
    {
        return $this->hasMany(SongLyricChord::class)->orderBy('char_offset');
    }
}
