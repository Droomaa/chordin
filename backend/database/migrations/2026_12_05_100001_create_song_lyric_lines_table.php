<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('song_lyric_lines', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('song_id')->constrained()->cascadeOnDelete();
            $table->unsignedSmallInteger('line_no');
            $table->string('section', 40)->nullable();
            $table->string('text');
            $table->timestamps();

            $table->unique(['song_id', 'line_no']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('song_lyric_lines');
    }
};
