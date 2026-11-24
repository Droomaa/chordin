<?php

declare(strict_types=1);

use App\Models\Chord;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;

uses(RefreshDatabase::class);

beforeEach(function () {
    $this->seed();
});

it('requires token', function () {
    $this->getJson('/api/v1/chords')
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED');

    $this->getJson('/api/v1/chords/c')
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED');
});

it('lists twelve chords', function () {
    $response = $this->actingAs(User::factory()->create())->getJson('/api/v1/chords');

    $response->assertOk()
        ->assertJsonCount(12, 'data')
        ->assertJsonStructure(['data' => [['slug', 'name', 'difficulty', 'is_trackable', 'chord_data']]]);

    expect($response->json('data.0.slug'))->toBe('c');
});

it('difficulty basic filter returns eight', function () {
    $response = $this->actingAs(User::factory()->create())->getJson('/api/v1/chords?difficulty=basic');

    $response->assertOk()->assertJsonCount(8, 'data');
    expect(collect($response->json('data'))->pluck('difficulty')->unique()->all())->toBe(['basic']);
});

it('difficulty intermediate filter returns four', function () {
    $this->actingAs(User::factory()->create())->getJson('/api/v1/chords?difficulty=intermediate')
        ->assertOk()
        ->assertJsonCount(4, 'data');
});

it('rejects an unknown difficulty with VALIDATION_ERROR', function () {
    $this->actingAs(User::factory()->create())->getJson('/api/v1/chords?difficulty=expert')
        ->assertStatus(422)
        ->assertJsonPath('code', 'VALIDATION_ERROR')
        ->assertJsonValidationErrors(['difficulty']);
});

it('show by slug returns chord_data', function () {
    $chord = Chord::query()->where('slug', 'am')->firstOrFail();

    $this->actingAs(User::factory()->create())->getJson('/api/v1/chords/am')
        ->assertOk()
        ->assertExactJson([
            'data' => [
                'slug' => 'am',
                'name' => 'Am',
                'difficulty' => 'basic',
                'is_trackable' => true,
                'chord_data' => $chord->chord_data,
            ],
        ]);
});

it('unknown slug is 404', function () {
    $this->actingAs(User::factory()->create())->getJson('/api/v1/chords/zz9')
        ->assertNotFound()
        ->assertJsonPath('code', 'NOT_FOUND');
});
