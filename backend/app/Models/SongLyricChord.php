<?php

declare(strict_types=1);

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

/**
 * Chord di atas karakter ke-`char_offset` (indeks code point Unicode, seperti `mb_strlen`) di teks baris.
 *
 * @property int $id
 * @property int $song_lyric_line_id
 * @property int $char_offset
 * @property int $chord_id
 */
class SongLyricChord extends Model
{
    public $timestamps = false;

    protected $fillable = ['char_offset', 'chord_id'];

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['char_offset' => 'integer'];
    }

    /** @return BelongsTo<SongLyricLine, $this> */
    public function line(): BelongsTo
    {
        return $this->belongsTo(SongLyricLine::class, 'song_lyric_line_id');
    }

    /** @return BelongsTo<Chord, $this> */
    public function chord(): BelongsTo
    {
        return $this->belongsTo(Chord::class);
    }
}
