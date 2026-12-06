<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('user_chord_overrides', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->foreignId('song_id')->constrained()->cascadeOnDelete();
            $table->foreignId('original_chord_id')->constrained('chords')->restrictOnDelete();
            $table->string('replacement_name', 16);
            $table->foreignId('replacement_chord_id')->nullable()->constrained('chords')->nullOnDelete();
            $table->timestamps();

            $table->unique(['user_id', 'song_id', 'original_chord_id']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('user_chord_overrides');
    }
};
