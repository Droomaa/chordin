<?php

declare(strict_types=1);

namespace App\Http\Requests\Api\V1\Concerns;

/**
 * Email disimpan dan dicari dalam huruf kecil, sehingga A@X.com dan a@x.com adalah akun yang sama.
 */
trait NormalizesEmail
{
    protected function prepareForValidation(): void
    {
        $email = $this->input('email');

        if (is_string($email)) {
            $this->merge(['email' => mb_strtolower(trim($email))]);
        }
    }
}
