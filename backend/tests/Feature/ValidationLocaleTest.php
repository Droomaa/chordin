<?php

declare(strict_types=1);

use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;

uses(RefreshDatabase::class);

function idRegisterPayload(array $overrides = []): array
{
    return array_merge([
        'name' => 'Budi',
        'email' => 'budi@example.com',
        'password' => 'rahasia123',
        'password_confirmation' => 'rahasia123',
    ], $overrides);
}

it('uses Indonesian as the application locale', function () {
    expect(app()->getLocale())->toBe('id');
});

it('returns Indonesian message for mismatched password confirmation', function () {
    $this->postJson('/api/v1/auth/register', idRegisterPayload(['password_confirmation' => 'beda12345']))
        ->assertStatus(422)
        ->assertJsonPath('code', 'VALIDATION_ERROR')
        ->assertJsonPath('errors.password.0', 'Konfirmasi password tidak cocok.');
});

it('returns Indonesian message for short password', function () {
    $this->postJson('/api/v1/auth/register', idRegisterPayload(['password' => 'pendek7', 'password_confirmation' => 'pendek7']))
        ->assertStatus(422)
        ->assertJsonPath('errors.password.0', 'Password minimal 8 karakter.');
});

it('returns Indonesian messages for missing name and taken email', function () {
    User::factory()->create(['email' => 'budi@example.com']);

    $this->postJson('/api/v1/auth/register', idRegisterPayload(['name' => '']))
        ->assertStatus(422)
        ->assertJsonPath('errors.name.0', 'Nama wajib diisi.')
        ->assertJsonPath('errors.email.0', 'Email sudah dipakai akun lain.');
});

it('returns Indonesian message for invalid email on login', function () {
    $this->postJson('/api/v1/auth/login', ['email' => 'bukan-email', 'password' => 'rahasia123'])
        ->assertStatus(422)
        ->assertJsonPath('errors.email.0', 'Email harus berupa alamat email yang valid.');
});

it('summarises extra errors in Indonesian in the top level message', function () {
    $this->postJson('/api/v1/auth/register', [])
        ->assertStatus(422)
        ->assertJsonPath('message', 'Nama wajib diisi. (dan 2 kesalahan lainnya)');
});
