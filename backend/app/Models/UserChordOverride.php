<?php

declare(strict_types=1);

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

/**
 * Hasil ngulik pribadi: semua kemunculan chord asli di satu lagu diganti `replacement_name` untuk satu user.
 * `user_id` sengaja tidak fillable; baris dibuat lewat `User::chordOverrides()`.
 *
 * @property int $id
 * @property int $user_id
 * @property int $song_id
 * @property int $original_chord_id
 * @property string $replacement_name
 * @property int|null $replacement_chord_id
 */
class UserChordOverride extends Model
{
    protected $fillable = ['song_id', 'original_chord_id', 'replacement_name', 'replacement_chord_id'];

    /** @return BelongsTo<User, $this> */
    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }

    /** @return BelongsTo<Song, $this> */
    public function song(): BelongsTo
    {
        return $this->belongsTo(Song::class);
    }

    /** @return BelongsTo<Chord, $this> */
    public function originalChord(): BelongsTo
    {
        return $this->belongsTo(Chord::class, 'original_chord_id');
    }

    /** @return BelongsTo<Chord, $this> */
    public function replacementChord(): BelongsTo
    {
        return $this->belongsTo(Chord::class, 'replacement_chord_id');
    }
}
