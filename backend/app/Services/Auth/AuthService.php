<?php

declare(strict_types=1);

namespace App\Services\Auth;

use App\Exceptions\ApiException;
use App\Models\User;
use Illuminate\Support\Facades\Hash;
use Laravel\Sanctum\PersonalAccessToken;

final class AuthService
{
    private const TOKEN_NAME = 'mobile';

    /**
     * @param  array{name: string, email: string, password: string}  $data  email sudah dinormalisasi
     */
    public function register(array $data): AuthResult
    {
        $user = User::create([
            'name' => $data['name'],
            'email' => $data['email'],
            'password' => $data['password'],
        ]);

        return new AuthResult($user, $this->issueToken($user));
    }

    /**
     * @throws ApiException INVALID_CREDENTIALS bila email tidak terdaftar atau password salah
     */
    public function login(string $email, string $password): AuthResult
    {
        $user = User::query()->where('email', $email)->first();

        if ($user === null || ! Hash::check($password, $user->password)) {
            throw ApiException::invalidCredentials();
        }

        return new AuthResult($user, $this->issueToken($user));
    }

    /** Mencabut hanya token yang dipakai request ini; token di perangkat lain tetap berlaku. */
    public function logout(User $user): void
    {
        $token = $user->currentAccessToken();

        if ($token instanceof PersonalAccessToken) {
            $token->delete();
        }
    }

    private function issueToken(User $user): string
    {
        $expiresAt = now()->addMinutes((int) config('sanctum.expiration'));

        return $user->createToken(self::TOKEN_NAME, ['*'], $expiresAt)->plainTextToken;
    }
}
