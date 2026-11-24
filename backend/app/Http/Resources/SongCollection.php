<?php

declare(strict_types=1);

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\ResourceCollection;

/**
 * Daftar lagu berpaginasi dengan amplop `{"data": [...], "meta": {current_page, last_page, per_page, total}}`.
 */
final class SongCollection extends ResourceCollection
{
    public $collects = SongResource::class;

    /**
     * Mengganti `links` dan `meta` bawaan Laravel dengan meta ringkas sesuai kontrak API.
     *
     * @param  array<string, mixed>  $paginated
     * @param  array<string, mixed>  $default
     * @return array{meta: array{current_page: int, last_page: int, per_page: int, total: int}}
     */
    public function paginationInformation(Request $request, array $paginated, array $default): array
    {
        return [
            'meta' => [
                'current_page' => (int) $paginated['current_page'],
                'last_page' => (int) $paginated['last_page'],
                'per_page' => (int) $paginated['per_page'],
                'total' => (int) $paginated['total'],
            ],
        ];
    }
}
