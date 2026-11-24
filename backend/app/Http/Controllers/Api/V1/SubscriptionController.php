<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Http\Controllers\Controller;
use App\Http\Resources\UserResource;
use App\Services\Subscription\SubscriptionService;
use Illuminate\Http\Request;

final class SubscriptionController extends Controller
{
    public function __construct(private readonly SubscriptionService $subscriptions) {}

    public function mockUpgrade(Request $request): UserResource
    {
        return new UserResource($this->subscriptions->mockUpgrade($request->user()));
    }

    public function mockDowngrade(Request $request): UserResource
    {
        return new UserResource($this->subscriptions->mockDowngrade($request->user()));
    }
}
