<?php

declare(strict_types=1);

namespace App\Http\Requests\Api\V1;

use Illuminate\Foundation\Http\FormRequest;

/** Nama chord pengganti ngulik. Pola dan panjang sama persis dengan `ChordNameRule` di Android. */
final class SaveChordOverrideRequest extends FormRequest
{
    public const NAME_PATTERN = '/^[A-G](#|b)?[A-Za-z0-9#b+()\/°ø-]{0,14}$/u';

    public function authorize(): bool
    {
        return true;
    }

    /** @return array<string, list<string>> */
    public function rules(): array
    {
        return [
            'replacement' => ['required', 'string', 'max:16', 'regex:'.self::NAME_PATTERN],
        ];
    }

    public function replacement(): string
    {
        return $this->string('replacement')->toString();
    }
}
