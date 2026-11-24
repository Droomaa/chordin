<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('songs', function (Blueprint $table): void {
            $table->id();
            $table->string('title');
            $table->string('artist');
            $table->unsignedSmallInteger('popularity_rank')->unique();
            $table->boolean('is_premium')->default(false);
            $table->unsignedTinyInteger('capo')->default(0);
            $table->text('tablature')->nullable();
            $table->timestamps();

            $table->index('is_premium');
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('songs');
    }
};
