<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('song_lyric_chords', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('song_lyric_line_id')->constrained()->cascadeOnDelete();
            $table->unsignedSmallInteger('char_offset');
            $table->foreignId('chord_id')->index()->constrained()->restrictOnDelete();

            $table->unique(['song_lyric_line_id', 'char_offset']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('song_lyric_chords');
    }
};
