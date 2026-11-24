<?php

declare(strict_types=1);

namespace App\Http\Requests\Api\V1;

use Illuminate\Foundation\Http\FormRequest;

/**
 * `per_page` sengaja lunak: nilai bukan bilangan bulat positif jatuh ke default, di atas batas dipotong.
 * `page` yang tidak valid ditangani paginator Laravel (kembali ke halaman 1).
 */
final class ListSongsRequest extends FormRequest
{
    public const DEFAULT_PER_PAGE = 20;

    public const MAX_PER_PAGE = 50;

    /** @return array<string, mixed> */
    public function rules(): array
    {
        return [];
    }

    public function perPage(): int
    {
        $raw = $this->query('per_page');

        if (! is_string($raw) || ! ctype_digit($raw) || (int) $raw < 1) {
            return self::DEFAULT_PER_PAGE;
        }

        return min((int) $raw, self::MAX_PER_PAGE);
    }
}
