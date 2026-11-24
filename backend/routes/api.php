<?php

declare(strict_types=1);

use App\Http\Controllers\Api\V1\AuthController;
use App\Http\Controllers\Api\V1\ChordController;
use App\Http\Controllers\Api\V1\MeController;
use App\Http\Controllers\Api\V1\SongController;
use Illuminate\Support\Facades\Route;

Route::prefix('v1')->name('api.v1.')->group(function (): void {
    Route::prefix('auth')->name('auth.')->group(function (): void {
        Route::post('register', [AuthController::class, 'register'])->name('register');
        Route::post('login', [AuthController::class, 'login'])->middleware('throttle:5,1')->name('login');
        Route::post('logout', [AuthController::class, 'logout'])->middleware('auth:sanctum')->name('logout');
    });

    Route::middleware('auth:sanctum')->group(function (): void {
        Route::get('me', MeController::class)->name('me');

        Route::get('songs', [SongController::class, 'index'])->name('songs.index');
        Route::get('songs/{song}', [SongController::class, 'show'])->whereNumber('song')->name('songs.show');

        Route::get('chords', [ChordController::class, 'index'])->name('chords.index');
        Route::get('chords/{chord:slug}', [ChordController::class, 'show'])->name('chords.show');
    });
});
