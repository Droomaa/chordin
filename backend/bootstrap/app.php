<?php

use App\Exceptions\ApiErrorRenderer;
use App\Http\Middleware\EnsureMockSubscriptionEnabled;
use Illuminate\Contracts\Auth\Middleware\AuthenticatesRequests;
use Illuminate\Foundation\Application;
use Illuminate\Foundation\Configuration\Exceptions;
use Illuminate\Foundation\Configuration\Middleware;
use Illuminate\Http\Request;

return Application::configure(basePath: dirname(__DIR__))
    ->withRouting(
        web: __DIR__.'/../routes/web.php',
        api: __DIR__.'/../routes/api.php',
        commands: __DIR__.'/../routes/console.php',
        health: '/up',
    )
    ->withMiddleware(function (Middleware $middleware): void {
        // Klien API tidak selalu mengirim Accept: application/json; jangan arahkan ke rute login web.
        $middleware->redirectGuestsTo(
            fn (Request $request) => $request->is('api/*') ? null : route('login'),
        );

        // Tanpa ini Laravel mengurutkan auth lebih dulu, sehingga endpoint mock nonaktif menjawab 401, bukan 404.
        $middleware->prependToPriorityList(
            before: AuthenticatesRequests::class,
            prepend: EnsureMockSubscriptionEnabled::class,
        );
    })
    ->withExceptions(function (Exceptions $exceptions): void {
        $exceptions->shouldRenderJsonWhen(
            fn (Request $request) => $request->is('api/*') || $request->expectsJson(),
        );

        $exceptions->render(
            fn (Throwable $e, Request $request) => (new ApiErrorRenderer)->render($e, $request),
        );
    })->create();
