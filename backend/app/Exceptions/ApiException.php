<?php

declare(strict_types=1);

namespace App\Exceptions;

use RuntimeException;

/**
 * Error domain API yang dirender ApiErrorRenderer menjadi {message, code, errors?}.
 */
final class ApiException extends RuntimeException
{
    /**
     * @param  array<string, list<string>>  $errors
     */
    public function __construct(
        string $message,
        public readonly string $errorCode,
        public readonly int $status,
        public readonly array $errors = [],
    ) {
        parent::__construct($message);
    }

    public static function invalidCredentials(): self
    {
        return new self('The provided credentials are incorrect.', 'INVALID_CREDENTIALS', 401);
    }

    public static function notFound(): self
    {
        return new self('Resource not found.', 'NOT_FOUND', 404);
    }

    public static function premiumRequired(): self
    {
        return new self('A premium subscription is required to access this resource.', 'PREMIUM_REQUIRED', 403);
    }
}
