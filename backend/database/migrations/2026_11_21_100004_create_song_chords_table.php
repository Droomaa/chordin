<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('song_chords', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('song_id')->constrained()->cascadeOnDelete();
            $table->foreignId('chord_id')->constrained()->restrictOnDelete();
            $table->unsignedSmallInteger('position');
            $table->enum('variant', ['simple', 'original']);
            $table->string('label', 40)->nullable();

            $table->unique(['song_id', 'variant', 'position']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('song_chords');
    }
};
