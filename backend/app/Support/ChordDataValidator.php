<?php

declare(strict_types=1);

namespace App\Support;

/**
 * Validator murni (tanpa dependensi framework) untuk format chord_data v1.
 * Dipakai oleh rule ValidChordData, seeder, dan tes.
 */
final class ChordDataValidator
{
    private const STATES = ['muted', 'open', 'fretted'];

    /**
     * @return list<string> daftar pesan galat; kosong berarti valid
     */
    public static function errors(mixed $data): array
    {
        if (! is_array($data)) {
            return ['chord_data must be an object.'];
        }

        $errors = [];

        if (($data['schema_version'] ?? null) !== 1) {
            $errors[] = 'schema_version must be 1.';
        }

        $strings = $data['strings'] ?? null;
        if (! is_array($strings) || count($strings) !== 6) {
            $errors[] = 'strings must contain exactly 6 entries.';

            return $errors;
        }

        $seen = [];
        /** @var array<int, list<array{string:int, fret:int}>> $fingerUsage */
        $fingerUsage = [];

        foreach ($strings as $entry) {
            if (! is_array($entry)) {
                $errors[] = 'each strings entry must be an object.';

                continue;
            }

            $number = $entry['string'] ?? null;
            if (! is_int($number) || $number < 1 || $number > 6) {
                $errors[] = 'string number must be an integer 1-6.';

                continue;
            }
            if (isset($seen[$number])) {
                $errors[] = "string {$number} is duplicated.";

                continue;
            }
            $seen[$number] = true;

            $state = $entry['state'] ?? null;
            if (! in_array($state, self::STATES, true)) {
                $errors[] = "string {$number}: state must be muted, open, or fretted.";

                continue;
            }
            if ($state !== 'fretted') {
                continue;
            }

            $fret = $entry['fret'] ?? null;
            $finger = $entry['finger_id'] ?? null;

            if (! is_int($fret) || $fret < 1 || $fret > 5) {
                $errors[] = "string {$number}: fret must be an integer 1-5.";
            }
            if (! is_int($finger) || $finger < 1 || $finger > 4) {
                $errors[] = "string {$number}: finger_id must be an integer 1-4.";
            }
            if (is_int($fret) && is_int($finger)) {
                $fingerUsage[$finger][] = ['string' => $number, 'fret' => $fret];
            }
        }

        $barre = self::validBarre($data['barre'] ?? null, $errors);

        foreach ($fingerUsage as $finger => $uses) {
            if (count($uses) < 2) {
                continue;
            }
            if (! self::coveredByBarre($finger, $uses, $barre)) {
                $errors[] = "finger_id {$finger} is used more than once.";
            }
        }

        return $errors;
    }

    /**
     * @param  list<string>  $errors
     * @return array{fret:int, lo:int, hi:int, finger_id:int}|null
     */
    private static function validBarre(mixed $barre, array &$errors): ?array
    {
        if ($barre === null) {
            return null;
        }
        if (! is_array($barre)) {
            $errors[] = 'barre must be null or an object.';

            return null;
        }

        $fret = $barre['fret'] ?? null;
        $from = $barre['from_string'] ?? null;
        $to = $barre['to_string'] ?? null;
        $finger = $barre['finger_id'] ?? null;

        $ok = is_int($fret) && $fret >= 1 && $fret <= 5
            && is_int($from) && $from >= 1 && $from <= 6
            && is_int($to) && $to >= 1 && $to <= 6
            && $from !== $to
            && is_int($finger) && $finger >= 1 && $finger <= 4;

        if (! $ok) {
            $errors[] = 'barre needs fret 1-5, two different strings 1-6 (from_string, to_string), and finger_id 1-4.';

            return null;
        }

        return ['fret' => $fret, 'lo' => min($from, $to), 'hi' => max($from, $to), 'finger_id' => $finger];
    }

    /**
     * @param  list<array{string:int, fret:int}>  $uses
     * @param  array{fret:int, lo:int, hi:int, finger_id:int}|null  $barre
     */
    private static function coveredByBarre(int $finger, array $uses, ?array $barre): bool
    {
        if ($barre === null || $barre['finger_id'] !== $finger) {
            return false;
        }

        foreach ($uses as $use) {
            if ($use['fret'] !== $barre['fret'] || $use['string'] < $barre['lo'] || $use['string'] > $barre['hi']) {
                return false;
            }
        }

        return true;
    }
}
