<?php

declare(strict_types=1);

namespace App\Exceptions;

use Illuminate\Auth\AuthenticationException;
use Illuminate\Http\Exceptions\ThrottleRequestsException;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\ValidationException;
use Symfony\Component\HttpKernel\Exception\NotFoundHttpException;
use Throwable;

/**
 * Memetakan exception pada rute api/* ke amplop {"message", "code", "errors"?}.
 * Mengembalikan null untuk exception lain agar penanganan bawaan Laravel tetap berlaku.
 * ModelNotFoundException sudah diubah Laravel menjadi NotFoundHttpException sebelum sampai sini.
 */
final class ApiErrorRenderer
{
    public function render(Throwable $e, Request $request): ?JsonResponse
    {
        if (! $request->is('api/*')) {
            return null;
        }

        return match (true) {
            $e instanceof ApiException => $this->envelope($e->getMessage(), $e->errorCode, $e->status, $e->errors),
            $e instanceof ValidationException => $this->envelope($e->getMessage(), 'VALIDATION_ERROR', $e->status, $e->errors()),
            $e instanceof AuthenticationException => $this->envelope('Unauthenticated.', 'UNAUTHENTICATED', 401),
            $e instanceof ThrottleRequestsException => $this->envelope(
                'Too many attempts. Please try again shortly.', 'TOO_MANY_REQUESTS', 429, headers: $e->getHeaders(),
            ),
            $e instanceof NotFoundHttpException => $this->envelope('Resource not found.', 'NOT_FOUND', 404),
            default => null,
        };
    }

    /**
     * @param  array<string, list<string>>  $errors
     * @param  array<string, string>  $headers
     */
    private function envelope(string $message, string $code, int $status, array $errors = [], array $headers = []): JsonResponse
    {
        $body = ['message' => $message, 'code' => $code];
        if ($errors !== []) {
            $body['errors'] = $errors;
        }

        return new JsonResponse($body, $status, $headers);
    }
}
