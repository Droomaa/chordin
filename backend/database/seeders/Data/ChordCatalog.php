<?php

declare(strict_types=1);

namespace Database\Seeders\Data;

use InvalidArgumentException;

/**
 * Katalog 12 chord MVP (PRD v2, bagian Ruang lingkup MVP).
 * Fingering ditulis dari senar 6 (E rendah) ke senar 1 (E tinggi); x = tidak dimainkan.
 * Nomor jari: 1 telunjuk, 2 tengah, 3 manis, 4 kelingking.
 */
final class ChordCatalog
{
    /**
     * Membangun chord_data v1 dari string fingering.
     *
     * @param  array<int, int>  $fingers  senar => finger_id, wajib untuk tiap senar bernomor fret > 0
     * @param  array{fret:int, from_string:int, to_string:int, finger_id:int}|null  $barre
     * @return array<string, mixed>
     */
    public static function build(string $fingering, array $fingers, ?array $barre = null): array
    {
        if (strlen($fingering) !== 6) {
            throw new InvalidArgumentException("Fingering '{$fingering}' must have 6 characters.");
        }

        $strings = [];
        foreach (str_split($fingering) as $index => $char) {
            $string = 6 - $index;

            if ($char === 'x') {
                $strings[] = ['string' => $string, 'state' => 'muted'];

                continue;
            }
            if (! ctype_digit($char)) {
                throw new InvalidArgumentException("Invalid fingering character '{$char}'.");
            }

            $fret = (int) $char;
            if ($fret === 0) {
                $strings[] = ['string' => $string, 'state' => 'open'];

                continue;
            }

            $finger = $fingers[$string] ?? throw new InvalidArgumentException(
                "Fingering '{$fingering}': string {$string} needs a finger_id."
            );
            $strings[] = ['string' => $string, 'state' => 'fretted', 'fret' => $fret, 'finger_id' => $finger];
        }

        return ['schema_version' => 1, 'strings' => $strings, 'barre' => $barre];
    }

    /**
     * @return list<array{slug:string, name:string, difficulty:string, is_trackable:bool, chord_data:array<string,mixed>}>
     */
    public static function all(): array
    {
        return [
            self::row('c', 'C', 'basic', true, 'x32010', [5 => 3, 4 => 2, 2 => 1]),
            self::row('g', 'G', 'basic', true, '320003', [6 => 2, 5 => 1, 1 => 3]),
            self::row('d', 'D', 'basic', true, 'xx0232', [3 => 1, 2 => 3, 1 => 2]),
            self::row('a', 'A', 'basic', true, 'x02220', [4 => 1, 3 => 2, 2 => 3]),
            self::row('e', 'E', 'basic', true, '022100', [5 => 2, 4 => 3, 3 => 1]),
            self::row('am', 'Am', 'basic', true, 'x02210', [4 => 2, 3 => 3, 2 => 1]),
            self::row('em', 'Em', 'basic', true, '022000', [5 => 2, 4 => 3]),
            self::row('dm', 'Dm', 'basic', true, 'xx0231', [3 => 2, 2 => 3, 1 => 1]),
            self::row('g7', 'G7', 'intermediate', true, '320001', [6 => 3, 5 => 2, 1 => 1]),
            self::row('c7', 'C7', 'intermediate', true, 'x32310', [5 => 3, 4 => 2, 3 => 4, 2 => 1]),
            self::row(
                'f', 'F', 'intermediate', false, '133211',
                [6 => 1, 5 => 4, 4 => 3, 3 => 2, 2 => 1, 1 => 1],
                ['fret' => 1, 'from_string' => 6, 'to_string' => 1, 'finger_id' => 1],
            ),
            self::row(
                'bm', 'Bm', 'intermediate', false, 'x24432',
                [5 => 1, 4 => 3, 3 => 4, 2 => 2, 1 => 1],
                ['fret' => 2, 'from_string' => 5, 'to_string' => 1, 'finger_id' => 1],
            ),
        ];
    }

    /**
     * @param  array<int, int>  $fingers
     * @param  array{fret:int, from_string:int, to_string:int, finger_id:int}|null  $barre
     * @return array{slug:string, name:string, difficulty:string, is_trackable:bool, chord_data:array<string,mixed>}
     */
    private static function row(
        string $slug,
        string $name,
        string $difficulty,
        bool $isTrackable,
        string $fingering,
        array $fingers,
        ?array $barre = null,
    ): array {
        return [
            'slug' => $slug,
            'name' => $name,
            'difficulty' => $difficulty,
            'is_trackable' => $isTrackable,
            'chord_data' => self::build($fingering, $fingers, $barre),
        ];
    }
}
