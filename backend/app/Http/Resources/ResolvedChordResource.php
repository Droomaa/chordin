<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Services\Songs\ResolvedChord;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** Satu chord setelah ngulik, bentuknya sama dengan entri `chords` di detail lagu. */
final class ResolvedChordResource extends JsonResource
{
    public function __construct(ResolvedChord $resource)
    {
        parent::__construct($resource);
    }

    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        /** @var ResolvedChord $chord */
        $chord = $this->resource;

        return $chord->toArray();
    }
}
