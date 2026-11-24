<?php

declare(strict_types=1);

use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;

uses(RefreshDatabase::class);

function registerPayload(array $overrides = []): array
{
    return array_merge([
        'name' => 'Budi',
        'email' => 'budi@example.com',
        'password' => 'rahasia123',
        'password_confirmation' => 'rahasia123',
    ], $overrides);
}

it('register returns 201 with token and non premium user', function () {
    $response = $this->postJson('/api/v1/auth/register', registerPayload());

    $response->assertCreated()
        ->assertJsonPath('data.user.name', 'Budi')
        ->assertJsonPath('data.user.email', 'budi@example.com')
        ->assertJsonPath('data.user.is_premium', false);

    expect($response->json('data.token'))->toBeString()->not->toBeEmpty()
        ->and($response->json('data.user'))->not->toHaveKey('password');

    $this->withToken($response->json('data.token'))
        ->getJson('/api/v1/me')
        ->assertOk()
        ->assertJsonPath('data.email', 'budi@example.com');
});

it('register rejects password shorter than 8', function () {
    $this->postJson('/api/v1/auth/register', registerPayload([
        'password' => 'pendek7',
        'password_confirmation' => 'pendek7',
    ]))
        ->assertStatus(422)
        ->assertJsonPath('code', 'VALIDATION_ERROR')
        ->assertJsonValidationErrors(['password']);

    expect(User::count())->toBe(0);
});

it('register rejects duplicate email regardless of case', function () {
    $this->postJson('/api/v1/auth/register', registerPayload(['email' => 'a@x.com']))->assertCreated();

    $this->postJson('/api/v1/auth/register', registerPayload(['email' => 'A@X.com']))
        ->assertStatus(422)
        ->assertJsonPath('code', 'VALIDATION_ERROR')
        ->assertJsonValidationErrors(['email']);

    expect(User::count())->toBe(1);
});

it('login returns 200 with token for the right password in any email case', function () {
    User::factory()->create(['email' => 'budi@example.com', 'password' => 'rahasia123']);

    $response = $this->postJson('/api/v1/auth/login', [
        'email' => 'Budi@Example.com',
        'password' => 'rahasia123',
    ]);

    $response->assertOk()->assertJsonPath('data.user.email', 'budi@example.com');
    expect($response->json('data.token'))->toBeString()->not->toBeEmpty();
});

it('login with wrong password returns 401 INVALID_CREDENTIALS', function () {
    User::factory()->create(['email' => 'budi@example.com', 'password' => 'rahasia123']);

    $response = $this->postJson('/api/v1/auth/login', [
        'email' => 'budi@example.com',
        'password' => 'salah-sekali',
    ]);

    $response->assertUnauthorized()
        ->assertJsonPath('code', 'INVALID_CREDENTIALS')
        ->assertJsonStructure(['message', 'code']);
    expect($response->json('data'))->toBeNull();
});

it('sixth login attempt in a minute returns 429 TOO_MANY_REQUESTS', function () {
    $credentials = ['email' => 'budi@example.com', 'password' => 'salah-sekali'];

    for ($attempt = 1; $attempt <= 5; $attempt++) {
        $this->postJson('/api/v1/auth/login', $credentials)->assertUnauthorized();
    }

    $this->postJson('/api/v1/auth/login', $credentials)
        ->assertStatus(429)
        ->assertJsonPath('code', 'TOO_MANY_REQUESTS')
        ->assertJsonStructure(['message', 'code']);
});

it('me without token returns 401 UNAUTHENTICATED', function () {
    $this->getJson('/api/v1/me')
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED')
        ->assertJsonStructure(['message', 'code']);
});

it('me without token returns the 401 envelope even without an Accept json header', function () {
    $this->get('/api/v1/me')
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED');
});

it('me returns id name email is_premium', function () {
    $user = User::factory()->create(['name' => 'Sari', 'email' => 'sari@example.com']);
    $user->forceFill(['is_premium' => true])->save();
    $token = $user->createToken('mobile')->plainTextToken;

    $response = $this->withToken($token)->getJson('/api/v1/me');

    $response->assertOk()->assertExactJson([
        'data' => [
            'id' => $user->id,
            'name' => 'Sari',
            'email' => 'sari@example.com',
            'is_premium' => true,
        ],
    ]);
});

it('logout returns 204 and revokes token', function () {
    $token = $this->postJson('/api/v1/auth/register', registerPayload())->json('data.token');

    $this->withToken($token)->postJson('/api/v1/auth/logout')->assertNoContent();

    $this->app['auth']->forgetGuards();

    $this->withToken($token)->getJson('/api/v1/me')
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED');
});

it('token expires after 30 days', function () {
    $token = $this->postJson('/api/v1/auth/register', registerPayload())->json('data.token');

    $this->travel(31)->days();

    $this->withToken($token)->getJson('/api/v1/me')
        ->assertUnauthorized()
        ->assertJsonPath('code', 'UNAUTHENTICATED');
});

it('returns the NOT_FOUND envelope for an unknown api route', function () {
    $this->getJson('/api/v1/tidak-ada')
        ->assertNotFound()
        ->assertJsonPath('code', 'NOT_FOUND')
        ->assertJsonStructure(['message', 'code']);
});
