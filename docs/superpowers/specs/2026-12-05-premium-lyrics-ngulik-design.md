# Desain: Lembar lirik + chord dan Ngulik chord

Tanggal: 2026-12-05. Status: menunggu persetujuan pemilik proyek. Tingkat: **P1** (dikerjakan hanya bila P0 selesai lebih awal).

## Maksud

Pemain gitar pemula butuh dua hal setelah bisa membentuk chord: membaca lagu utuh (lirik dengan chord di atas kata yang tepat), dan menyederhanakan chord yang terlalu sulit dengan versinya sendiri (misalnya F barre diganti Fmaj7). Ngulik menjadi benefit Premium baru; lembar lirik terbuka untuk siapa pun yang boleh membuka lagunya.

## Keputusan pemilik proyek

| # | Keputusan |
| --- | --- |
| 1 | Hasil ngulik **pribadi** per user. Tidak ada berbagi. |
| 2 | Reset dua tingkat: satu chord ("Kembalikan ke F") dan semua chord lagu (dengan konfirmasi). |
| 3 | Chord pengganti berupa **teks bebas**. Chord tanpa data atau barre ditandai "Tidak bisa latihan kamera" dan dilewati di mode kamera. |
| 4 | Mode latihan lagu memakai chord hasil ngulik bila ada. |
| 5 | Ngulik **hanya mengganti**. Menambah, menghapus, atau memindah posisi chord adalah non-goal MVP. |
| 6 | Penggantian berlaku **per nama chord** untuk seluruh lagu (F → Fmaj7 mengganti semua F di lagu itu). |
| 7 | Lirik terlihat oleh **semua user** pada lagu yang boleh mereka buka. Lagu Premium tetap terkunci untuk user Free. Hanya ngulik yang khusus Premium. |
| 8 | Prioritas **P1**. |
| 9 | Pendekatan A: tabel ternormalisasi, override digabung di server. |

## Tujuan, non-goal, anti-goal

- **Tujuan:** lembar lirik yang bisa di-scroll dengan chord tepat di atas suku kata; ngulik per nama chord yang tersimpan di server dan langsung dipakai mode latihan; gerbang Premium ditegakkan server.
- **Non-goal:** berbagi hasil ngulik; menambah, menghapus, atau memindah chord; transpose atau capo otomatis; lirik untuk 30 lagu lama; editor lirik di aplikasi; auto-scroll mengikuti tempo.
- **Anti-goal:** lirik lagu berhak cipta di data seed; ngulik yang menimpa chord asli (reset harus selalu mungkin); aturan override yang ditulis dua kali (server dan Android) sehingga urutan latihan dan lembar lirik bisa berbeda.

## Batasan

- Backend mengikuti pola yang ada: controller tipis, Form Request, Service, API Resource, Sanctum, amplop `{"data", "meta"}` dan `{"message", "code", "errors"}`, kode `PREMIUM_REQUIRED` (403).
- Android: MVVM, `StateFlow`, composable stateless, `docs/design/DESIGN.md`, state loading, empty, dan error di setiap layar.
- Konten lirik MVP hanya lagu public domain atau lirik buatan sendiri (lihat Risiko).
- P0 dan gerbang akurasi tidak berubah. Gate M1 tercatat GO sementara (2026-12-05).

## Pendekatan yang ditimbang

| | Pendekatan | Trade-off | Status |
| --- | --- | --- | --- |
| A | Tabel `song_lyric_lines`, `song_lyric_chords` (FK `chords`), `user_chord_overrides`; `GET /songs/{id}` menggabungkan override di server | Aturan override di satu tempat (Service, teruji Pest); FK menjaga chord lirik valid; tiga tabel | **Dipilih** |
| B | Chord per baris sebagai JSON, override digabung di Android | Lebih sedikit tabel; tanpa FK; aturan override ditulis dan diuji di Android juga | Ditolak |
| C | Teks ChordPro di satu kolom, di-parse Android | Paling ringkas; bertentangan dengan syarat migration lirik per baris | Ditolak |

## Desain

### Data (migration baru)

| Tabel | Kolom | Catatan |
| --- | --- | --- |
| `song_lyric_lines` | `id`, `song_id` (FK, cascade), `line_no` (mulai 1), `section` (nullable, maks 40, mis. "Verse 1"), `text` (string, boleh kosong untuk baris instrumental), timestamps | Unik (`song_id`, `line_no`) |
| `song_lyric_chords` | `id`, `song_lyric_line_id` (FK, cascade), `char_offset` (unsigned smallint), `chord_id` (FK `chords`) | Unik (`song_lyric_line_id`, `char_offset`); index `chord_id` |
| `user_chord_overrides` | `id`, `user_id` (FK, cascade), `song_id` (FK, cascade), `original_chord_id` (FK `chords`), `replacement_name` (string 16), `replacement_chord_id` (FK `chords`, nullable), timestamps | Unik (`user_id`, `song_id`, `original_chord_id`) |

- Chord di lembar lirik memakai varian yang sama dengan lagu: lagu Free memakai chord `simple`, lagu Premium chord `original`. Satu lembar lirik per lagu.
- `char_offset` menunjuk indeks karakter (Unicode code point, sama dengan `mb_strlen`) di `text`; chord digambar di atas karakter itu. Offset boleh sama dengan panjang teks (chord di akhir baris) dan bebas pada baris kosong. Android mengubahnya ke indeks UTF-16 dengan `String.offsetByCodePoints` sebelum mengukur teks. *(keputusan builder)*
- Validasi seeder: `line_no` berurutan tanpa celah, `char_offset <= mb_strlen(text)` kecuali baris kosong, chord harus ada di tabel `chords`.

### Aturan override (SongService, satu tempat)

- Kunci: (user, lagu, chord asli). Chord asli harus muncul di lagu itu (urutan latihan varian lagu atau lembar lirik); bila tidak, 404 `NOT_FOUND`.
- `replacement_name` divalidasi Form Request: wajib, maks 16, pola `^[A-G](#|b)?[A-Za-z0-9#b+()/°ø-]{0,14}$`. Gagal: 422 `VALIDATION_ERROR`.
- Pencocokan katalog: bila `replacement_name` sama dengan `chords.name` (tanpa membedakan huruf besar/kecil), `replacement_chord_id` diisi. Chord tercocok memakai `chord_data` dan `is_trackable` katalog; yang tidak cocok tampil tanpa diagram dan `is_trackable = false`.
- Override hanya diterapkan saat user **sedang** premium. Bila user turun ke Free, override tetap tersimpan tetapi tidak diterapkan, dan kembali saat upgrade lagi. *(keputusan builder)*
- Mengganti ke nama yang sama dengan chord asli sama dengan reset (override dihapus). *(keputusan builder)*

### API

| Endpoint | Auth | Respons |
| --- | --- | --- |
| `GET /songs` (diperluas) | Token | Tiap item ditambah `has_lyrics` (bool), agar Home bisa memilih tujuan tanpa memuat detail *(keputusan builder)* |
| `GET /songs/{id}` (diperluas) | Token | Seperti sekarang, ditambah `lyrics` (null bila tidak ada) dan override diterapkan ke `chords` dan `lyrics` |
| `PUT /songs/{song}/chord-overrides/{chord:slug}` | Token, premium | Body `{"replacement": "Fmaj7"}`. 200 `{"data": override}`. 403 `PREMIUM_REQUIRED`, 404, 422 |
| `DELETE /songs/{song}/chord-overrides/{chord:slug}` | Token, premium | Reset satu chord. 204, idempoten. 403, 404 |
| `DELETE /songs/{song}/chord-overrides` | Token, premium | Reset semua chord lagu itu. 204, idempoten. 403, 404 |

- `{chord:slug}` di URL selalu slug chord **asli** (`original.slug`), bukan chord yang sedang tampil. Respons 204 mengikuti pola `logout` (`response()->noContent()`).
- Gerbang Premium untuk tiga endpoint baru lewat middleware `EnsureUserIsPremium` (melempar `ApiException::premiumRequired()`), dapat dipakai ulang oleh `POST /song-requests` (P2). Lagu terkunci tetap dicek `SongService` seperti sekarang.
- Bentuk satu chord di `chords` dan `lyrics` (dipakai di dua tempat):

```json
{
  "chord": { "slug": "f", "name": "Fmaj7", "is_trackable": false, "chord_data": null },
  "original": { "slug": "f", "name": "F" },
  "is_overridden": true
}
```

  `chord.slug` adalah slug chord pengganti bila cocok dengan katalog, null bila tidak. Tanpa override, `chord` sama dengan chord asli dan `is_overridden = false`.
- `lyrics`: daftar baris `{ "line_no", "section", "text", "chords": [ { "char_offset", ...bentuk chord di atas } ] }`.

### Android

- **Data:** DTO untuk `lyrics` dan bentuk chord baru; `SongRepository` menambah `saveOverride(songId, originalSlug, replacement)`, `resetOverride(songId, originalSlug)`, `resetAllOverrides(songId)`, masing-masing mengembalikan detail lagu terbaru (memuat ulang `GET /songs/{id}`).
- **Layar Lembar lirik** (`SongSheetScreen` + `SongSheetViewModel`): judul, artis, capo, tombol Latih; baris lirik dengan label bagian; chord digambar di atas karakter pada `char_offset`. Posisi x chord diambil dari `TextMeasurer`, lalu logika murni `ChordLineLayout` menggeser chord yang bertumpuk ke kanan dengan jarak minimum (diuji JVM). Chord hasil ngulik memakai penanda dari token `DESIGN.md`; chord tidak bisa dilacak memakai label "Tidak bisa latihan kamera" di sheet chord. State loading, error (dengan coba lagi), dan lagu tanpa lirik (perilaku lama).
- **Ngulik** (bottom sheet saat mengetuk chord): user Premium mengetik pengganti (validasi pola yang sama di client untuk umpan balik cepat; server tetap penentu), Simpan, "Kembalikan ke F" bila sudah diganti. Menu layar: "Kembalikan semua chord asli" dengan dialog konfirmasi. User Free yang mengetuk chord melihat ajakan Subscribe. Respons 403 membuka Subscribe (sesuai PRD).
- **Navigasi:** lagu yang punya lirik membuka Lembar lirik (lagu Free untuk semua user, lagu Premium untuk user premium); lagu tanpa lirik tetap seperti sekarang. Tombol Latih membuka Belajar Chord mode lagu dengan `chords` dari API (override sudah diterapkan); chord `is_trackable = false` dilewati seperti sekarang.
- **Subscribe:** daftar benefit menjadi chord original, ngulik chord, tablatur (P1), dan Request Lagu (P2).

### Konten

Lima lagu berlirik baru (rank 31-35): tiga Free, dua Premium, lirik public domain atau buatan sendiri, chord dari katalog yang ada. Pemilihan judul dan penulisan lirik diserahkan ke builder dengan syarat status public domain dicatat di seeder (sumber dan tahun) atau ditandai "lirik buatan sendiri". *(keputusan builder)*

## Risiko

- **Hak cipta lirik:** lirik lagu adalah karya berhak cipta; pemakaian komersial butuh lisensi. MVP hanya memakai lagu public domain atau lirik buatan sendiri, kecuali pemilik proyek memutuskan lain. Ke-30 lagu lama tidak diberi lirik.
- **Waktu:** sekitar 4 hari kerja, melebihi jendela P1 (hari 18-20) yang juga dipakai P1 lain. Bila P1 dikerjakan sebagian, urutan nilai: backend lirik, layar lirik, lalu ngulik.
- **Teks bebas:** chord hasil ngulik yang tidak cocok katalog (mis. Fmaj7) tidak bisa dilatih kamera. Menambah chord populer ke katalog adalah opsi lanjutan, di luar desain ini.

## Diserahkan ke builder

Nama kelas dan berkas, isi lirik dan judul lagu demo (dengan syarat di atas), bentuk persis penanda chord hasil ngulik dalam token `DESIGN.md`, jarak minimum antar chord di `ChordLineLayout`, dan susunan koleksi Postman untuk endpoint baru.
