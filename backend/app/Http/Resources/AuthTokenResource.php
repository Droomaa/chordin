<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Services\Auth\AuthResult;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @property AuthResult $resource */
final class AuthTokenResource extends JsonResource
{
    /** @return array{user: UserResource, token: string} */
    public function toArray(Request $request): array
    {
        return [
            'user' => new UserResource($this->resource->user),
            'token' => $this->resource->token,
        ];
    }
}
