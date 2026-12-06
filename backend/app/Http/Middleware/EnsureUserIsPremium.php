<?php

declare(strict_types=1);

namespace App\Http\Middleware;

use App\Exceptions\ApiException;
use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

/**
 * Gerbang fitur khusus Premium (ngulik; nanti juga Request Lagu). Dipasang setelah `auth:sanctum`;
 * status premium selalu dibaca dari server.
 */
final class EnsureUserIsPremium
{
    /** @param  Closure(Request): Response  $next */
    public function handle(Request $request, Closure $next): Response
    {
        if ($request->user()?->is_premium !== true) {
            throw ApiException::premiumRequired();
        }

        return $next($request);
    }
}
