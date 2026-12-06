<?php

declare(strict_types=1);

namespace Database\Seeders\Data;

/**
 * 35 lagu MVP (rank 31-35 berlirik, P1 F8). popularity_rank adalah urutan tampil untuk demo, bukan peringkat tangga lagu resmi.
 * Lagu free memakai varian "simple", lagu premium memakai varian "original" (boleh memuat chord barre).
 * progression = daftar slug chord berurutan (posisi mulai 1), null = belum ada urutan chord (konten menyusul).
 *
 * Progresi disederhanakan untuk latihan. Verifikasi dan urus lisensi konten sebelum rilis publik.
 */
final class SongCatalog
{
    /**
     * @return list<array{popularity_rank:int, title:string, artist:string, is_premium:bool, capo:int, progression:list<string>|null}>
     */
    public static function all(): array
    {
        return [
            self::song(1, "Knockin' on Heaven's Door", 'Bob Dylan', false, 0, ['g', 'd', 'am', 'g', 'd', 'c']),
            self::song(2, 'Stand By Me', 'Ben E. King', false, 0, ['g', 'em', 'c', 'd']),
            self::song(3, 'Let It Be', 'The Beatles', true, 0, ['c', 'g', 'am', 'f', 'c', 'g', 'f', 'c']),
            self::song(4, 'Take Me Home, Country Roads', 'John Denver', false, 0, ['g', 'em', 'd', 'c']),
            self::song(5, 'Riptide', 'Vance Joy', false, 1, ['am', 'g', 'c']),
            self::song(6, 'No Woman, No Cry', 'Bob Marley & The Wailers', true, 0, ['c', 'g', 'am', 'f']),
            self::song(7, 'Sweet Home Alabama', 'Lynyrd Skynyrd', false, 0, ['d', 'c', 'g']),
            self::song(8, 'Brown Eyed Girl', 'Van Morrison', false, 0, ['g', 'c', 'g', 'd']),
            self::song(9, 'Hallelujah', 'Leonard Cohen', true, 0, ['c', 'am', 'c', 'am', 'f', 'g', 'c', 'g']),
            self::song(10, 'Three Little Birds', 'Bob Marley & The Wailers', false, 0, ['a', 'd', 'a', 'e']),
            self::song(11, 'Bad Moon Rising', 'Creedence Clearwater Revival', false, 0, ['d', 'a', 'g', 'd']),
            self::song(12, 'Zombie', 'The Cranberries', true, 0, ['em', 'c', 'g', 'd']),
            self::song(13, 'Perfect', 'Ed Sheeran', false, 1, ['g', 'em', 'c', 'd']),
            self::song(14, 'Wonderful Tonight', 'Eric Clapton', false, 0, ['g', 'd', 'c', 'd']),
            self::song(15, 'Wonderwall', 'Oasis', true, 2),
            self::song(16, 'Let Her Go', 'Passenger', false, 0),
            self::song(17, "I'm Yours", 'Jason Mraz', false, 0),
            self::song(18, 'Hotel California', 'Eagles', true, 7),
            self::song(19, 'Photograph', 'Ed Sheeran', false, 0),
            self::song(20, 'Ho Hey', 'The Lumineers', false, 0),
            self::song(21, 'Creep', 'Radiohead', true, 0),
            self::song(22, 'Banana Pancakes', 'Jack Johnson', false, 0),
            self::song(23, 'Hey, Soul Sister', 'Train', false, 0),
            self::song(24, 'Wish You Were Here', 'Pink Floyd', true, 0),
            self::song(25, 'Counting Stars', 'OneRepublic', false, 0),
            self::song(26, 'Budapest', 'George Ezra', false, 0),
            self::song(27, 'Fast Car', 'Tracy Chapman', true, 0),
            self::song(28, 'Jolene', 'Dolly Parton', false, 0),
            self::song(29, 'Redemption Song', 'Bob Marley & The Wailers', false, 0),
            self::song(30, 'Hey Jude', 'The Beatles', true, 0),

            // P1 F8: lagu public domain berlirik (LyricCatalog). Progresi = urutan chord verse pertama.
            self::song(31, 'Amazing Grace', 'John Newton', false, 0, ['g', 'g7', 'c', 'g', 'd', 'g', 'c', 'g', 'd', 'g']),
            self::song(32, 'Oh! Susanna', 'Stephen Foster', false, 0, ['c', 'g', 'c', 'g7', 'c', 'g', 'c', 'g7', 'c']),
            self::song(33, 'Red River Valley', 'Lagu rakyat Amerika', false, 0, ['d', 'a', 'd', 'g', 'd', 'a', 'd']),
            self::song(34, 'Auld Lang Syne', 'Robert Burns', true, 0, ['c', 'g7', 'c', 'f', 'c', 'g7', 'c', 'f', 'g7', 'c']),
            self::song(35, 'Home on the Range', 'Brewster M. Higley', true, 0, ['g', 'g7', 'c', 'g', 'a', 'd', 'g', 'g7', 'c', 'g', 'd', 'g', 'd', 'g', 'em', 'a', 'd']),
        ];
    }

    /**
     * @param  list<string>|null  $progression
     * @return array{popularity_rank:int, title:string, artist:string, is_premium:bool, capo:int, progression:list<string>|null}
     */
    private static function song(
        int $rank,
        string $title,
        string $artist,
        bool $isPremium,
        int $capo,
        ?array $progression = null,
    ): array {
        return [
            'popularity_rank' => $rank,
            'title' => $title,
            'artist' => $artist,
            'is_premium' => $isPremium,
            'capo' => $capo,
            'progression' => $progression,
        ];
    }
}
