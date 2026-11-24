<?php

declare(strict_types=1);

namespace App\Rules;

use App\Support\ChordDataValidator;
use Closure;
use Illuminate\Contracts\Validation\ValidationRule;

final class ValidChordData implements ValidationRule
{
    public function validate(string $attribute, mixed $value, Closure $fail): void
    {
        foreach (ChordDataValidator::errors($value) as $message) {
            $fail($message);
        }
    }
}
