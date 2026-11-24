<?php

declare(strict_types=1);

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\HttpKernel\Exception\NotFoundHttpException;

/**
 * Menyembunyikan endpoint subscription mock (404 NOT_FOUND) bila `chordin.mock_subscription` false.
 * Dipasang sebelum auth agar endpoint tidak terdeteksi sama sekali saat nonaktif.
 */
final class EnsureMockSubscriptionEnabled
{
    /**
     * @param  Closure(Request): (Response)  $next
     */
    public function handle(Request $request, Closure $next): Response
    {
        if (config('chordin.mock_subscription') !== true) {
            throw new NotFoundHttpException;
        }

        return $next($request);
    }
}
