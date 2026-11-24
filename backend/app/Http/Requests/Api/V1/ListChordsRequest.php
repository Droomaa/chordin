<?php

declare(strict_types=1);

namespace App\Http\Requests\Api\V1;

use App\Models\Chord;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

final class ListChordsRequest extends FormRequest
{
    /** @return array<string, mixed> */
    public function rules(): array
    {
        return [
            'difficulty' => ['nullable', 'string', Rule::in(Chord::DIFFICULTIES)],
        ];
    }

    public function difficulty(): ?string
    {
        $value = $this->validated('difficulty');

        return is_string($value) ? $value : null;
    }
}
