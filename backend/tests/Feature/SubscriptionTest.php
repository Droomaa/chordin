<?php

declare(strict_types=1);

use App\Models\Song;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;

uses(RefreshDatabase::class);

const MOCK_UPGRADE_URL = '/api/v1/subscription/mock-upgrade';
const MOCK_DOWNGRADE_URL = '/api/v1/subscription/mock-downgrade';

beforeEach(function () {
    config(['chordin.mock_subscription' => true]);
});

it('upgrade sets is_premium and activation time', function () {
    $this->freezeSecond();
    $user = User::factory()->create();

    $this->actingAs($user)->postJson(MOCK_UPGRADE_URL)
        ->assertOk()
        ->assertExactJson([
            'data' => [
                'id' => $user->id,
                'name' => $user->name,
                'email' => $user->email,
                'is_premium' => true,
            ],
        ]);

    $user->refresh();
    expect($user->is_premium)->toBeTrue()
        ->and($user->premium_activated_at?->equalTo(now()))->toBeTrue();
});

it('downgrade clears premium', function () {
    $user = User::factory()->create();
    $user->forceFill(['is_premium' => true, 'premium_activated_at' => now()])->save();

    $this->actingAs($user)->postJson(MOCK_DOWNGRADE_URL)
        ->assertOk()
        ->assertJsonPath('data.id', $user->id)
        ->assertJsonPath('data.is_premium', false);

    $user->refresh();
    expect($user->is_premium)->toBeFalse()
        ->and($user->premium_activated_at)->toBeNull();
});

it('upgrade unlocks premium song detail', function () {
    $this->seed();
    $user = User::factory()->create();
    $premiumSongId = Song::query()->where('is_premium', true)->value('id');

    $this->actingAs($user)->getJson("/api/v1/songs/{$premiumSongId}")->assertForbidden();

    $this->postJson(MOCK_UPGRADE_URL)->assertOk();

    $this->getJson("/api/v1/songs/{$premiumSongId}")
        ->assertOk()
        ->assertJsonPath('data.variant', 'original');
});

it('both return 404 when flag is off', function (string $url) {
    config(['chordin.mock_subscription' => false]);
    $user = User::factory()->create();

    $this->actingAs($user)->postJson($url)
        ->assertNotFound()
        ->assertJsonPath('code', 'NOT_FOUND');

    expect($user->refresh()->is_premium)->toBeFalse();
})->with([MOCK_UPGRADE_URL, MOCK_DOWNGRADE_URL]);

it('returns 404 without revealing the endpoint when flag is off and no token is sent', function () {
    config(['chordin.mock_subscription' => false]);

    $this->postJson(MOCK_UPGRADE_URL)
        ->assertNotFound()
        ->assertJsonPath('code', 'NOT_FOUND');
});

it('requires token', function (string $url) {
    $this->postJson($url)
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED');
})->with([MOCK_UPGRADE_URL, MOCK_DOWNGRADE_URL]);
