<?php

declare(strict_types=1);

namespace Database\Seeders\Data;

use InvalidArgumentException;

/**
 * Lirik lagu rank 31-35 (PRD F8). Hanya lirik public domain; sumber dan tahun dicatat per lagu.
 * Chord ditulis inline seperti ChordPro (`A[G]mazing`) lalu diubah menjadi offset code point Unicode
 * (sama dengan `mb_strlen`) di teks tanpa tanda chord. Isi kurung adalah slug chord katalog.
 *
 * Lagu free memakai chord tanpa barre (varian simple); lagu premium memakai varian original dan boleh memuat F.
 */
final class LyricCatalog
{
    /**
     * @return array<int, list<array{section: ?string, text: string, chords: array<int, string>}>> rank => baris
     */
    public static function all(): array
    {
        return [
            // Amazing Grace, John Newton (1779). Public domain.
            31 => [
                self::line('Verse 1', 'A[G]mazing [G7]grace, how [C]sweet the [G]sound'),
                self::line(null, 'That saved a wretch like [D]me'),
                self::line(null, 'I [G]once was lost, but [C]now am [G]found'),
                self::line(null, 'Was blind, but [D]now I [G]see'),
                self::line('Verse 2', '’Twas [G]grace that [G7]taught my [C]heart to [G]fear'),
                self::line(null, 'And grace my fears re[D]lieved'),
                self::line(null, 'How [G]precious did that [C]grace ap[G]pear'),
                self::line(null, 'The hour I [D]first be[G]lieved'),
            ],
            // Oh! Susanna, Stephen Foster (1848). Public domain.
            32 => [
                self::line('Verse', 'I [C]come from Alabama with my [G]banjo on my knee'),
                self::line(null, 'I’m [C]going to Louisiana, my [G7]true love for to [C]see'),
                self::line(null, 'It rained all night the day I left, the [G]weather it was dry'),
                self::line(null, 'The [C]sun so hot I froze to death, Su[G7]sanna, don’t you [C]cry'),
                self::line('Chorus', 'Oh! Su[C]sanna, oh don’t you [G]cry for me'),
                self::line(null, 'For I [C]come from Alabama with my [G7]banjo on my [C]knee'),
            ],
            // Red River Valley, lagu rakyat Amerika (terbit 1896 sebagai "In the Bright Mohawk Valley"). Public domain.
            33 => [
                self::line('Verse', 'From this [D]valley they say you are going'),
                self::line(null, 'We will miss your bright [A]eyes and sweet smile'),
                self::line(null, 'For they [D]say you are taking the [G]sunshine'),
                self::line(null, 'That has [D]brightened our [A]pathway a [D]while'),
                self::line('Chorus', 'Come and [D]sit by my side if you love me'),
                self::line(null, 'Do not hasten to bid me a[A]dieu'),
                self::line(null, 'But re[D]member the Red River [G]Valley'),
                self::line(null, 'And the [D]one who has [A]loved you so [D]true'),
            ],
            // Auld Lang Syne, Robert Burns (1788). Public domain.
            34 => [
                self::line('Verse', 'Should [C]auld acquaintance [G7]be for[C]got'),
                self::line(null, 'And [F]never brought to [C]mind?'),
                self::line(null, 'Should [C]auld acquaintance [G7]be for[C]got'),
                self::line(null, 'And [F]auld [G7]lang [C]syne!'),
                self::line('Chorus', 'For [C]auld lang [G7]syne, my [C]jo'),
                self::line(null, 'For [F]auld lang [C]syne'),
                self::line(null, 'We’ll [C]tak a cup o’ [G7]kindness [C]yet'),
                self::line(null, 'For [F]auld [G7]lang [C]syne'),
            ],
            // Home on the Range, Brewster M. Higley (1872). Public domain.
            35 => [
                self::line('Verse', 'Oh, give me a [G]home where the [G7]buffalo [C]roam'),
                self::line(null, 'Where the [G]deer and the [A]antelope [D]play'),
                self::line(null, 'Where [G]seldom is [G7]heard a dis[C]couraging word'),
                self::line(null, 'And the [G]skies are not [D]cloudy all [G]day'),
                self::line('Chorus', '[D]Home, home on the [G]range'),
                self::line(null, 'Where the [Em]deer and the [A]antelope [D]play'),
                self::line(null, 'Where [G]seldom is [G7]heard a dis[C]couraging word'),
                self::line(null, 'And the [G]skies are not [D]cloudy all [G]day'),
            ],
        ];
    }

    /**
     * Memastikan lembar lirik konsisten dengan progresi latihan lagu, agar tombol Latih melatih chord yang
     * sama dengan yang terlihat di lirik.
     *
     * @param  list<array{section: ?string, text: string, chords: array<int, string>}>  $lines
     * @param  list<string>  $progressionSlugs
     *
     * @throws InvalidArgumentException
     */
    public static function validate(array $lines, array $progressionSlugs): void
    {
        foreach ($lines as $index => $line) {
            $number = $index + 1;
            $length = mb_strlen($line['text']);

            if ($line['section'] !== null && mb_strlen($line['section']) > 40) {
                throw new InvalidArgumentException("Line {$number}: section longer than 40 characters.");
            }

            foreach ($line['chords'] as $offset => $slug) {
                if ($offset < 0 || ($line['text'] !== '' && $offset > $length)) {
                    throw new InvalidArgumentException("Line {$number}: chord '{$slug}' offset {$offset} is outside the text.");
                }
                if (! in_array($slug, $progressionSlugs, true)) {
                    throw new InvalidArgumentException("Line {$number}: chord '{$slug}' is not in the song progression.");
                }
            }
        }
    }

    /**
     * Mengubah satu baris berformat `A[G]mazing` menjadi teks polos dan peta offset code point => slug.
     *
     * @return array{section: ?string, text: string, chords: array<int, string>}
     */
    private static function line(?string $section, string $chordPro): array
    {
        $text = '';
        $chords = [];

        foreach (preg_split('/(\[[^\]]+\])/u', $chordPro, -1, PREG_SPLIT_DELIM_CAPTURE | PREG_SPLIT_NO_EMPTY) as $part) {
            if (preg_match('/^\[([^\]]+)\]$/u', $part, $match) === 1) {
                $offset = mb_strlen($text);
                if (isset($chords[$offset])) {
                    throw new InvalidArgumentException("Two chords at offset {$offset} in '{$chordPro}'.");
                }
                $chords[$offset] = strtolower($match[1]);

                continue;
            }
            $text .= $part;
        }

        return ['section' => $section, 'text' => $text, 'chords' => $chords];
    }
}
