# PRD ChordIn v2 — AI Virtual Music Tutor

2026-11-20 · @Droma

## Ringkasan dan keputusan kunci

ChordIn v2 mengunci MVP ke satu skenario yang bisa dibuktikan: pemula gitar menaruh HP di stand, lalu aplikasi mengenali apakah posisi jarinya sesuai chord open dasar. Status: PRD v2, fase MVP lokal (Laragon), Android saja, model freemium.

Keputusan di bawah saya tetapkan sendiri karena pertanyaan posisi kamera belum terjawab. Semuanya bisa diubah lewat komentar, dan perubahan itu akan merambat ke skema data dan roadmap.

| #   | Keputusan                                                                                                                                                                | Alasan                                                                                                                  |
| --- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------- |
| 1   | Instrumen MVP: gitar saja. Piano masuk Fase 2.                                                                                                                           | PRD lama menyebut piano tetapi tidak ada spesifikasinya. Fokus menekan risiko computer vision.                          |
| 2   | Posisi kamera: kamera depan HP, portrait, di stand 40-60 cm di depan pemain, fretboard masuk frame dan preview di-mirror. Orientasi fretboard ditentukan oleh kalibrasi. | Pemain bisa melihat layar sambil bermain, dan jari terlihat dari atas senar.                                            |
| 3   | Pemetaan fretboard: kalibrasi 4 titik per sesi. Target chord disimpan sebagai (senar, fret), bukan x/y layar.                                                            | MediaPipe hanya mendeteksi tangan, bukan fretboard.                                                                     |
| 4   | Tracker mencakup chord open pada fret 0-5. Chord barre tampil di library tetapi tidak dievaluasi kamera.                                                                 | Ujung jari adalah satu titik, jadi jari yang menekan banyak senar tidak bisa dinilai andal.                             |
| 5   | Klaim akurasi diturunkan menjadi "perkiraan posisi". Target awal: benar terdeteksi minimal 80%, salah terdeteksi benar maksimal 10%.                                     | Koordinat z MediaPipe relatif terhadap pergelangan tangan, dan jari sering tertutup. Target divalidasi di milestone M1. |
| 6   | Auth memakai Laravel Sanctum personal access token, bukan JWT. Token kedaluwarsa 30 hari, logout mencabut token di server.                                               | Sanctum tidak menerbitkan JWT. Satu mekanisme lebih sederhana.                                                          |
| 7   | Hak akses premium divalidasi di backend (403 `PREMIUM_REQUIRED`). UI hanya mencerminkan.                                                                                 | Client Android bisa dimanipulasi.                                                                                       |
| 8   | Room dihapus dari MVP. Token disimpan terenkripsi, tema di DataStore.                                                                                                    | Tidak ada kebutuhan cache offline di MVP.                                                                               |
| 9   | Konten: seeder 30 lagu (metadata), minimal 10 lagu dengan urutan chord lengkap.                                                                                          | Cukup untuk demo daftar lagu populer dalam batas 20 hari; sisa konten menyusul.                                         |
| 10  | Benefit premium: chord original, tablatur teks, dan Request Lagu (form sederhana).                                                                                       | Ketiganya disebut di PRD lama, kini masing-masing punya spesifikasi.                                                    |
| 11  | (P1, 2026-12-05) Lembar lirik + chord untuk semua user pada lagu yang boleh dibuka; ngulik chord (ganti chord per nama, teks bebas, pribadi, bisa direset) khusus premium. | Benefit premium baru yang membantu pemula menyederhanakan chord sulit; lirik gratis menambah nilai lagu free. Desain: `docs/superpowers/specs/2026-12-05-premium-lyrics-ngulik-design.md`. |

**Pembaruan 20 November 2026:** posisi kamera dikonfirmasi portrait, perangkat uji sementara emulator Android Studio, dan batas waktu 20 hari. Cakupan (bagian Ruang lingkup MVP), roadmap, dan setup disesuaikan.

## Tujuan, non-goals, dan metrik

ChordIn membantu pemula gitar otodidak memeriksa posisi jari chord open lewat kamera HP, dengan umpan balik per jari secara real-time. Tiga sasaran MVP:

1. Umpan balik posisi jari untuk 8 chord open (C, G, D, A, E, Am, Em, Dm) dari kamera depan.
2. Alur end-to-end berjalan di jaringan lokal: register, login, pilih lagu atau chord, latihan, paywall.
3. Hak akses premium ditegakkan oleh server, bukan oleh aplikasi.

**Non-goals MVP:**

- Piano, iOS, dan panel admin (konten diisi lewat seeder dan HeidiSQL).
- Deteksi ritme, timing, atau nada dari audio.
- Pembayaran sungguhan, lupa password, verifikasi email, dan login sosial.
- Mode offline dan cache.
- Evaluasi chord barre, lebih dari satu tangan, dan inferensi di cloud.

**Anti-goals:** aplikasi menampilkan "Perfect!" saat posisi jari salah (lebih buruk daripada menolak posisi yang benar), dan frame kamera apa pun keluar dari HP.

**Metrik keberhasilan** (target awal, direvisi setelah milestone M1):

| Metrik                                          | Target            | Cara ukur                                       |
| ----------------------------------------------- | ----------------- | ----------------------------------------------- |
| Posisi benar terdeteksi benar                   | minimal 80%       | Dataset uji bagian Pengujian, per chord         |
| Posisi salah terdeteksi benar (false positive)  | maksimal 10%      | Dataset yang sama, posisi sengaja salah         |
| Frame rate preview kamera                       | minimal 30 FPS    | Profiler di HP fisik; di emulator hanya dicatat |
| Frame rate analisis MediaPipe                   | minimal 15 FPS    | Counter di `HandTracker`                        |
| Latensi dari jari bergerak ke indikator berubah | maksimal 200 ms   | Rekaman layar 60 FPS, hitung frame              |
| Waktu kalibrasi 4 titik                         | maksimal 60 detik | 5 percobaan manual                              |
| Auto-login sampai Home di LAN                   | maksimal 3 detik  | Stopwatch, 5 percobaan                          |

## Persona dan alur pengguna

**Persona:** pemula gitar otodidak usia 17-25, punya gitar akustik dan HP Android kelas menengah, belajar di kamar tanpa guru. Dia tahu nama chord tetapi tidak yakin posisi jarinya benar.

**Alur utama:**

1. Buka aplikasi. Jika token masih valid, langsung ke Home. Jika tidak, ke Login atau Register.
2. Di Home, pilih lagu Free. Lagu Premium mengarahkan user non-premium ke halaman Subscribe.
3. Layar Belajar Chord meminta izin kamera, lalu panduan memasang HP di stand dan mengkalibrasi fretboard dengan 4 titik.
4. Aplikasi menampilkan chord target dan overlay posisi jari yang benar. Pengguna menaruh jari, lalu tiap jari diberi tanda benar, salah, atau belum terdeteksi.
5. Saat semua jari benar dan stabil, muncul "Perfect!" dan lagu lanjut ke chord berikutnya.
6. Dari Library, pengguna juga bisa membuka satu chord dan berlatih langsung tanpa lagu.

Untuk MVP, kalibrasi diulang setiap kali layar Belajar Chord dibuka, karena posisi HP berubah antar sesi.

## Ruang lingkup MVP

MVP mencakup delapan fitur (F1-F8, rinciannya di bagian Spesifikasi fitur), tiga tab navigasi (Home, Library, Profile), dan layar Belajar Chord serta Subscribe yang dibuka dari tab-tab tersebut. Tab Subscribe tidak tampil untuk user premium.

Katalog chord yang di-seed. Fingering ditulis dari senar 6 (E rendah) ke senar 1 (E tinggi); x berarti senar tidak dimainkan.

| Chord | Tingkat      | Fingering | Dilacak kamera |
| ----- | ------------ | --------- | -------------- |
| C     | Basic        | x32010    | Ya             |
| G     | Basic        | 320003    | Ya             |
| D     | Basic        | xx0232    | Ya             |
| A     | Basic        | x02220    | Ya             |
| E     | Basic        | 022100    | Ya             |
| Am    | Basic        | x02210    | Ya             |
| Em    | Basic        | 022000    | Ya             |
| Dm    | Basic        | xx0231    | Ya             |
| G7    | Intermediate | 320001    | Ya             |
| C7    | Intermediate | x32310    | Ya             |
| F     | Intermediate | 133211    | Tidak (barre)  |
| Bm    | Intermediate | x24432    | Tidak (barre)  |

Chord Library gratis sepenuhnya. Pembatasan premium hanya berlaku pada chord original lagu, tablatur, ngulik chord, dan Request Lagu. Lembar lirik (F8) terbuka untuk semua user pada lagu yang boleh mereka buka.

### Prioritas untuk batas 20 hari

Batas 20 hari untuk satu developer jauh lebih pendek dari estimasi awal sekitar 11 minggu, jadi cakupan dibagi tiga tingkat. P0 wajib selesai, P1 dikerjakan hanya bila ada sisa waktu, P2 ditunda. Dalam rincian fitur, kriteria pencarian, pemuatan lanjutan, detail premium dengan tablatur, ganti password, dan F7 mengikuti tingkat di tabel ini.

| Tingkat | Isi                                                                                                                                                                                                                  | Catatan                                                                                                                                                                                        |
| ------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| P0      | F1 autentikasi, F2 Home (daftar lagu, label Free dan Premium, lagu terkunci membuka Subscribe), F3 Chord Library, F4 Belajar Chord (mode chord tunggal dan mode lagu), F5 Subscribe mock, F6 (profil, log out, tema) | Lagu premium untuk user premium membuka Belajar Chord dengan chord varian original, chord non-trackable dilewati. Home memuat satu halaman 30 lagu. Backend hanya endpoint yang dibutuhkan P0. |
| P1      | Ganti password, pencarian lagu, pemuatan lanjutan, detail lagu premium dengan tablatur teks, F8 lembar lirik + chord dan ngulik chord (sekitar 4 hari, lihat plan Task 24-29)                                      | Dikerjakan hanya di hari 18-20 bila M5 selesai lebih awal.                                                                                                                                     |
| P2      | F7 Request Lagu                                                                                                                                                                                                      | Ditunda sampai setelah 20 hari. Tabel `song_requests` belum dibuat.                                                                                                                            |

## Arsitektur dan tech stack

Seluruh computer vision berjalan di HP; server hanya menyimpan akun, konten, dan status premium.

> [Diagram: arsitektur sistem · Android, Laravel, MySQL. Lihat versi di Claude Docs.]

Kamera, MediaPipe, dan evaluator memberi umpan balik tanpa jaringan; Retrofit hanya memanggil API untuk akun, lagu, dan chord.

| Lapisan           | Pilihan                                           | Catatan                                                          |
| ----------------- | ------------------------------------------------- | ---------------------------------------------------------------- |
| Bahasa dan UI     | Kotlin, Jetpack Compose, Navigation Compose       | Satu modul Android dengan paket `data`, `domain`, `ui`, `vision` |
| State dan DI      | ViewModel, StateFlow, Coroutines, Hilt            | Hilt adalah keputusan saya, bukan dari PRD lama                  |
| Kamera            | CameraX (`Preview` dan `ImageAnalysis`)           | Analisis di executor satu thread                                 |
| AI di perangkat   | MediaPipe Tasks Vision, `HandLandmarker`          | Model `hand_landmarker.task` di assets                           |
| Jaringan          | Retrofit, OkHttp, kotlinx.serialization           | Base URL dari `BuildConfig`                                      |
| Penyimpanan lokal | DataStore (tema), penyimpanan terenkripsi (token) | Room dihapus dari MVP                                            |
| Backend           | PHP, Laravel 11 atau lebih baru, Sanctum          | Berjalan di Laragon                                              |
| Database dan alat | MySQL, HeidiSQL, Postman                          | Skema ada di bagian Model data                                   |

## Desain computer vision

Chord dinilai di ruang fretboard (senar, fret), bukan di piksel layar, dan kalibrasi 4 titik menjembatani keduanya. Karena itu data chord tidak berubah ketika HP bergeser.

**Pipeline per frame:**

1. CameraX `ImageAnalysis` (RGBA_8888, sekitar 640x480, strategi `KEEP_ONLY_LATEST`) berjalan di executor satu thread, bukan main thread.
2. MediaPipe `HandLandmarker` dalam mode `LIVE_STREAM`, `numHands = 1`, delegate GPU dengan fallback CPU. Model `hand_landmarker.task` disimpan di assets.
3. Landmark ujung jari (indeks 8 telunjuk, 12 tengah, 16 manis, 20 kelingking) diubah dari koordinat ternormalisasi ke piksel preview, dengan koreksi rotasi dan mirror. Ibu jari tidak dievaluasi.
4. `FretboardMapper` mengubah piksel ke koordinat fretboard (u, v) memakai matriks perspektif dari 4 titik kalibrasi.
5. `ChordEvaluator` membandingkan tiap ujung jari dengan sel target dan menghasilkan status per jari.
6. `TrackerState` dipancarkan lewat StateFlow. Overlay Compose Canvas menggambar 21 titik sendi dan indikator per jari.

**Kalibrasi.** Pengguna menyeret 4 handle ke: nut di senar 6, nut di senar 1, fret 5 di senar 6, dan fret 5 di senar 1. Android `Matrix.setPolyToPoly` menghitung perspektif (homografi) dari 4 titik itu dalam Kotlin murni, supaya bisa diuji di JVM tanpa emulator. Karena orientasi ditentukan oleh titik yang diseret, pemain kidal didukung tanpa pengaturan tambahan.

**Ruang fretboard.** u = 0 di nut dan u = 1 di fret wire ke-5, dengan jarak fret mengikuti rumus skala gitar, d(n) = 1 - 2^(-n/12), dinormalisasi oleh d(5). v = 0 di senar 6 dan v = 1 di senar 1, senar s berpusat di v = (6 - s) / 5. Sel target fret n adalah interval antar fret wire n-1 dan n:

| Fret | Batas u (awal - akhir) | Pusat u |
| ---- | ---------------------- | ------- |
| 1    | 0.000 - 0.224          | 0.112   |
| 2    | 0.224 - 0.435          | 0.329   |
| 3    | 0.435 - 0.634          | 0.535   |
| 4    | 0.634 - 0.822          | 0.728   |
| 5    | 0.822 - 1.000          | 0.911   |

Sebuah ujung jari dianggap tepat jika berada di dalam sel targetnya yang diperlebar margin. Fret 0 (senar open) tidak dievaluasi.

**Konstanta awal** (disetel pada milestone M1, disimpan di satu file `TrackerConfig`):

| Konstanta             | Nilai awal | Arti                                                     |
| --------------------- | ---------- | -------------------------------------------------------- |
| `CELL_MARGIN`         | 0.2        | Pelebaran sel target, sebagai fraksi ukuran sel          |
| `HOLD_FRAMES`         | 10         | Frame berturut-turut yang harus tepat sebelum "Perfect!" |
| `EMA_ALPHA`           | 0.4        | Penghalusan posisi ujung jari antar frame                |
| `MIN_HAND_CONFIDENCE` | 0.5        | Batas keyakinan deteksi tangan MediaPipe                 |

**Status per jari:** CORRECT (hijau, di dalam sel target), WRONG (merah, di atas fretboard tetapi di luar sel target), MISSING (abu-abu, jari tidak terdeteksi atau di luar area fretboard). "Perfect!" muncul saat semua jari yang dibutuhkan CORRECT selama `HOLD_FRAMES` frame berturut-turut. Satu frame tanpa tangan mengulang hitungan.

**Batasan yang diterima:** jari yang tertutup neck atau jari lain, cahaya redup, dan sudut kamera ekstrem menurunkan akurasi. Karena itu M1 adalah gerbang go/no-go sebelum fitur lain dikerjakan.

## Model data

Skema MySQL terdiri dari lima tabel buatan sendiri ditambah tabel token bawaan Sanctum, dan tiga tabel F8 (P1) di akhir tabel berikut. Nama jari dan warna overlay adalah konstanta di aplikasi Android, jadi tidak disimpan per chord.

| Tabel                    | Kolom                                                                                                                                                | Catatan                                                                                                     |
| ------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------- |
| `users`                  | `id`, `name`, `email` (unik), `password` (bcrypt), `is_premium` (bool, default false), `premium_activated_at` (nullable), timestamps                 | Status premium dibaca server pada tiap request                                                              |
| `personal_access_tokens` | Bawaan Sanctum                                                                                                                                       | `expires_at` diisi 30 hari saat login                                                                       |
| `chords`                 | `id`, `slug` (unik), `name`, `difficulty` (basic atau intermediate), `is_trackable` (bool), `chord_data` (JSON), timestamps                          | Gambar chord di Library digambar dari `chord_data`, tanpa file gambar                                       |
| `songs`                  | `id`, `title`, `artist`, `popularity_rank` (unik, 1-100), `is_premium` (bool), `capo` (tinyint, default 0), `tablature` (text, nullable), timestamps | `tablature` hanya terisi untuk lagu premium                                                                 |
| `song_chords`            | `id`, `song_id`, `chord_id`, `position` (mulai 1), `variant` (simple atau original), `label` (nullable)                                              | Unik pada (`song_id`, `variant`, `position`). Lagu free hanya punya `simple`, lagu premium punya `original` |
| `song_requests`          | `id`, `user_id`, `title`, `artist`, `note` (nullable), `status` (pending atau reviewed, default pending), timestamps                                 | Hanya dibuat oleh user premium                                                                              |
| `song_lyric_lines` (P1)  | `id`, `song_id` (FK, cascade), `line_no` (mulai 1), `section` (nullable, maksimal 40), `text`, timestamps                                         | Unik pada (`song_id`, `line_no`). Satu lembar lirik per lagu                                                |
| `song_lyric_chords` (P1) | `id`, `song_lyric_line_id` (FK, cascade), `char_offset` (code point Unicode di `text`), `chord_id` (FK `chords`)                                  | Unik pada (`song_lyric_line_id`, `char_offset`). Chord memakai varian lagu: `simple` untuk lagu free, `original` untuk lagu premium |
| `user_chord_overrides` (P1) | `id`, `user_id` (FK, cascade), `song_id` (FK, cascade), `original_chord_id` (FK `chords`), `replacement_name` (maksimal 16), `replacement_chord_id` (FK `chords`, nullable), timestamps | Unik pada (`user_id`, `song_id`, `original_chord_id`). Hasil ngulik pribadi; berlaku untuk semua kemunculan chord asli di lagu itu |

**Format \*\***chord_data\***\* v1.** Contoh C Major (x32010). Daftar jari yang dibutuhkan diturunkan dari senar berstatus `fretted`; nomor jari 1 telunjuk, 2 tengah, 3 manis, 4 kelingking.

```json
{
  "schema_version": 1,
  "strings": [
    { "string": 6, "state": "muted" },
    { "string": 5, "state": "fretted", "fret": 3, "finger_id": 3 },
    { "string": 4, "state": "fretted", "fret": 2, "finger_id": 2 },
    { "string": 3, "state": "open" },
    { "string": 2, "state": "fretted", "fret": 1, "finger_id": 1 },
    { "string": 1, "state": "open" }
  ],
  "barre": null
}
```

**Aturan validasi** (dicek oleh seeder dan tes backend):

- Tepat 6 entri `strings`, nomor senar 1-6 tanpa duplikat.
- `fret` bernilai 1-5 dan `finger_id` bernilai 1-4 untuk senar `fretted`; `finger_id` tidak boleh dipakai dua kali, kecuali pada `barre`.
- `barre`, jika ada, berisi `fret`, `from_string`, `to_string`, dan `finger_id`.
- Chord dengan `barre` tidak null wajib `is_trackable = false`.
- Chord tambahan untuk varian `original` lagu premium di-seed sebagai baris `chords` dengan `is_trackable = false` bila membutuhkan barre.

## Spesifikasi REST API

Semua endpoint berada di bawah `/api/v1`, berformat JSON, dan memakai header `Authorization: Bearer <token>` kecuali dua endpoint auth publik. Respons sukses berbentuk `{"data": ..., "meta": ...}`. Respons gagal berbentuk `{"message": "...", "code": "...", "errors": {"field": ["..."]}}`.

| Method dan path                     | Akses                         | Fungsi                                                                                                                                     | Sukses | Gagal                          |
| ----------------------------------- | ----------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------ | ------ | ------------------------------ |
| `POST /auth/register`               | Publik                        | Body: `name`, `email`, `password`, `password_confirmation`. Mengembalikan user dan token.                                                  | 201    | 422                            |
| `POST /auth/login`                  | Publik, 5 percobaan per menit | Body: `email`, `password`. Mengembalikan user dan token.                                                                                   | 200    | 401 `INVALID_CREDENTIALS`, 429 |
| `POST /auth/logout`                 | Token                         | Mencabut token yang dipakai.                                                                                                               | 204    | 401                            |
| `GET /me`                           | Token                         | `id`, `name`, `email`, `is_premium`.                                                                                                       | 200    | 401                            |
| `PUT /me/password`                  | Token                         | Body: `current_password`, `password`, `password_confirmation`. Token lain milik user dicabut.                                              | 204    | 422                            |
| `GET /songs`                        | Token                         | Query `page`, `per_page` (default 20, maksimal 50), `q`. Tiap item: `id`, `title`, `artist`, `popularity_rank`, `is_premium`, `is_locked`. | 200    | 401                            |
| `GET /songs/{id}`                   | Token                         | Lagu free: chord varian `simple`. Lagu premium untuk user premium: varian `original`, `capo`, `tablature`.                                 | 200    | 403 `PREMIUM_REQUIRED`, 404    |
| `GET /chords`                       | Token                         | Query `difficulty`. Mengembalikan `slug`, `name`, `difficulty`, `is_trackable`, `chord_data`.                                              | 200    | 401                            |
| `GET /chords/{slug}`                | Token                         | Detail satu chord.                                                                                                                         | 200    | 404                            |
| `POST /subscription/mock-upgrade`   | Token                         | Mengubah `is_premium` menjadi true. Aktif hanya bila `MOCK_SUBSCRIPTION=true`.                                                             | 200    | 404 jika nonaktif              |
| `POST /subscription/mock-downgrade` | Token                         | Mengembalikan `is_premium` ke false untuk pengujian. Aturan aktif sama.                                                                    | 200    | 404 jika nonaktif              |
| `POST /song-requests`               | Token, premium                | Body: `title` (wajib, maksimal 150), `artist` (wajib, maksimal 100), `note` (maksimal 500).                                                | 201    | 403 `PREMIUM_REQUIRED`, 422    |
| `PUT /songs/{id}/chord-overrides/{slug}` (P1) | Token, premium      | Ngulik: body `replacement` (wajib, maksimal 16, diawali A-G). `{slug}` adalah chord asli. Mengganti ke nama chord asli sama dengan reset.    | 200    | 403 `PREMIUM_REQUIRED`, 404, 422 |
| `DELETE /songs/{id}/chord-overrides/{slug}` (P1) | Token, premium   | Reset satu chord ke aslinya. Idempoten.                                                                                                   | 204    | 403 `PREMIUM_REQUIRED`, 404    |
| `DELETE /songs/{id}/chord-overrides` (P1) | Token, premium          | Reset semua chord lagu itu milik user. Idempoten.                                                                                         | 204    | 403 `PREMIUM_REQUIRED`, 404    |

F8 (P1) juga memperluas dua endpoint: tiap item `GET /songs` mendapat `has_lyrics`, dan `GET /songs/{id}` mendapat `lyrics` (null bila tidak ada; daftar baris `line_no`, `section`, `text`, `chords` dengan `char_offset`). Setiap chord di `chords` dan `lyrics` berbentuk `{chord: {slug, name, is_trackable, chord_data}, original: {slug, name}, is_overridden}`. Override user diterapkan hanya saat user sedang premium; chord pengganti yang tidak cocok dengan nama di katalog memiliki `slug` dan `chord_data` null serta `is_trackable` false.

`is_locked` bernilai true bila lagu premium dan user belum premium; aplikasi memakainya untuk menampilkan label dan mengarahkan ke Subscribe. Kode error yang dipakai: `VALIDATION_ERROR`, `INVALID_CREDENTIALS`, `UNAUTHENTICATED`, `PREMIUM_REQUIRED`, `NOT_FOUND`, `TOO_MANY_REQUESTS`.

## Spesifikasi fitur

Setiap fitur dianggap selesai bila seluruh acceptance criteria-nya lulus.

### F1. Autentikasi

- Register dengan nama, email, dan password minimal 8 karakter. Error validasi dari API tampil di bawah field yang bersangkutan.
- Login menyimpan token di penyimpanan terenkripsi, lalu membuka Home.
- Saat aplikasi dibuka, `GET /me` menentukan tujuan. Respons 200 membuka Home, 401 menghapus token dan membuka Login, kegagalan jaringan menampilkan tombol coba lagi tanpa menghapus token.
- Respons 401 di layar mana pun menghapus token dan kembali ke Login.

### F2. Home dan daftar lagu

- Menampilkan lagu urut `popularity_rank`, 20 per halaman dengan pemuatan lanjutan saat scroll, dan kolom pencarian yang memakai parameter `q`.
- Setiap item berlabel Free atau Premium. Item terkunci memakai ikon gembok.
- Lagu Free membuka layar Belajar Chord dengan urutan chord lagu tersebut.
- Lagu Premium oleh user non-premium membuka Subscribe. Oleh user premium, membuka detail lagu: chord original, capo, tablatur teks berfont monospace, dan tombol Mulai Latihan.
- (P1) Lagu yang punya lirik dan boleh dibuka user membuka Lembar lirik (F8), bukan langsung Belajar Chord.

### F3. Chord Library

- Grid 12 chord dengan filter Basic dan Intermediate, tanpa menyalakan kamera.
- Detail chord menggambar diagram fretboard dari `chord_data`, lengkap dengan nomor jari dan senar yang tidak dimainkan.
- Chord yang dapat dilacak menampilkan tombol Latihan dengan Kamera. Chord barre menampilkan keterangan bahwa latihan kamera belum tersedia.

### F4. Belajar Chord (fitur inti)

- Meminta izin kamera. Jika ditolak, tampil penjelasan dan tombol coba lagi. Jika ditolak permanen, tampil tombol ke pengaturan aplikasi.
- Preview memakai kamera depan secara default, di-mirror, dengan tombol untuk berganti ke kamera belakang.
- Langkah kalibrasi sesuai bagian Desain computer vision. Tombol Mulai aktif setelah 4 titik terpasang.
- Overlay menggambar 21 titik sendi tangan dan sel target tiap jari dengan warna jari. Warna jari: telunjuk merah, tengah hijau, manis biru, kelingking oranye.
- Tiap jari menampilkan status CORRECT, WRONG, atau MISSING. Teks "Perfect!" dan border hijau muncul sesuai aturan `HOLD_FRAMES`.
- Dalam mode lagu, indikator posisi (misalnya 2/8), tombol Lewati, dan layar selesai di akhir. Dalam mode chord tunggal, tombol Ulangi.
- Kamera dilepas saat layar ditinggalkan atau aplikasi masuk background. Tidak ada gambar yang disimpan atau dikirim.

### F5. Subscribe (paywall)

- Hanya dapat dibuka oleh user dengan `is_premium = false`. Untuk user premium, entri navigasinya disembunyikan dan rute langsung diarahkan ke Home.
- Menampilkan benefit: chord original, ngulik chord (P1), tablatur, dan Request Lagu.
- Tombol Berlangganan memanggil `POST /subscription/mock-upgrade`, lalu memuat ulang `GET /me` dan kembali ke layar asal dengan akses terbuka.

### F6. Profile dan pengaturan

- Menampilkan nama, email, dan status akun (Free atau Premium).
- Ubah password memakai `PUT /me/password`, dengan error API tampil di field yang sesuai.
- Log Out memanggil `POST /auth/logout`, menghapus token lokal meskipun panggilan gagal, lalu membuka Login.
- Toggle tema Light dan Dark mengubah tema Compose seketika dan tersimpan di DataStore. Nilai awal mengikuti pengaturan sistem.

### F7. Request Lagu (premium, P2)

- Form judul, artis, dan catatan dibuka dari Profile. User non-premium diarahkan ke Subscribe.
- Pengiriman memanggil `POST /song-requests`, menampilkan konfirmasi, dan mengosongkan form.

### F8. Lembar lirik + chord dan Ngulik chord (P1)

Desain lengkap: `docs/superpowers/specs/2026-12-05-premium-lyrics-ngulik-design.md`.

- **Lembar lirik** terbuka untuk semua user pada lagu yang boleh mereka buka (lagu free untuk semua, lagu premium hanya untuk user premium). Lirik per baris dengan label bagian, chord tepat di atas suku kata, bisa di-scroll, dengan tombol Latih yang membuka Belajar Chord mode lagu.
- **Ngulik chord** khusus user premium: mengetuk chord lalu mengetik pengganti teks bebas (mis. F menjadi Fmaj7). Penggantian berlaku untuk semua kemunculan chord itu di lagu, pribadi per user, dan diberi penanda visual. User free yang mengetuk chord melihat ajakan Subscribe; server menolak dengan 403 `PREMIUM_REQUIRED`.
- **Reset** dua tingkat: "Kembalikan ke F" per chord, dan "Kembalikan semua chord asli" dengan konfirmasi.
- **Mode latihan** memakai chord hasil ngulik. Chord pengganti tanpa data di katalog atau chord barre ditandai "Tidak bisa latihan kamera" dan dilewati, seperti chord barre sekarang.
- **Non-goal:** berbagi hasil ngulik; menambah, menghapus, atau memindah chord di lirik; transpose; editor lirik di aplikasi.
- **Konten:** lima lagu berlirik baru (rank 31-35, tiga free dan dua premium) dengan lirik public domain atau buatan sendiri. Ke-30 lagu lama tidak diberi lirik.

## Non-functional requirements dan penanganan error

| Area               | Persyaratan                                                                                                                                                                                                                                       |
| ------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Performa           | Seluruh kerja MediaPipe berjalan di background thread (Coroutines). Preview minimal 30 FPS, analisis minimal 15 FPS, latensi umpan balik maksimal 200 ms, diukur di HP fisik (emulator hanya dicatat). Overlay digambar dari satu `TrackerState`. |
| Konektivitas lokal | Base URL dibaca dari `local.properties` (`api.base.url`) ke `BuildConfig`, sehingga berganti tanpa mengubah kode. Timeout Retrofit: connect 10 detik, read 15 detik.                                                                              |
| Privasi kamera     | Tidak ada gambar atau video yang dikirim ke backend, ditulis ke storage, atau dicatat di log. Semua inferensi terjadi di memori HP.                                                                                                               |
| Keamanan           | Password di-hash bcrypt. Token kedaluwarsa 30 hari. Login dibatasi 5 percobaan per menit. Hak premium dicek server. HTTP cleartext hanya diizinkan pada build debug.                                                                              |
| Penyimpanan token  | Penyimpanan terenkripsi. Status deprecation `androidx.security-crypto` dicek saat implementasi; fallback: DataStore dengan enkripsi Keystore.                                                                                                     |
| Kompatibilitas     | Android min SDK 26. Seluruh layar portrait, termasuk Belajar Chord.                                                                                                                                                                               |
| Aksesibilitas      | Status jari tidak hanya berupa warna: ikon dan teks menyertai hijau, merah, abu-abu.                                                                                                                                                              |

**Penanganan error:**

| Kondisi                                           | Perilaku aplikasi                                                                             |
| ------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| Tangan tidak terdeteksi atau cahaya terlalu redup | Semua jari MISSING, tampil teks "Tangan tidak terlihat. Pastikan tangan dan cahaya cukup."    |
| Belum kalibrasi                                   | Tombol Mulai nonaktif.                                                                        |
| Izin kamera ditolak                               | Sesuai F4: penjelasan, coba lagi, atau tombol ke pengaturan.                                  |
| Delegate GPU gagal                                | Otomatis memakai CPU dan mencatat peringatan.                                                 |
| File model MediaPipe tidak ditemukan              | Layar error yang jelas, aplikasi tidak crash.                                                 |
| API tidak terjangkau                              | Pesan koneksi dan tombol coba lagi. Pada build debug, base URL yang dipakai ikut ditampilkan. |
| 401                                               | Hapus token, buka Login.                                                                      |
| 403 `PREMIUM_REQUIRED`                            | Buka Subscribe.                                                                               |
| 422                                               | Tampilkan error di field terkait.                                                             |
| 429                                               | "Terlalu banyak percobaan, coba lagi sebentar."                                               |
| 5xx                                               | Pesan umum dan tombol coba lagi.                                                              |

## Strategi pengujian dan validasi akurasi

Logika yang paling berisiko (pemetaan fretboard dan evaluasi chord) ditulis sebagai kode Kotlin murni tanpa dependensi Android, supaya bisa diuji deterministik dengan fixture landmark sebelum kamera dipakai.

**Perangkat uji.** Sementara memakai emulator Android Studio dengan webcam laptop sebagai kamera depan. Emulator dipakai untuk fungsi dan akurasi posisi, tetapi tidak mewakili FPS HP sungguhan, dan delegate GPU bisa tidak tersedia sehingga jatuh ke CPU. Target FPS baru dinyatakan lulus setelah diukur di HP fisik; sampai saat itu hanya dicatat.

| Lapisan           | Alat                            | Yang diuji                                                                                                                                                                                                                                     |
| ----------------- | ------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Backend           | Pest atau PHPUnit, feature test | Register, login, logout, auto-login (`/me`), ganti password, akses lagu Free, Premium, dan terkunci, flag mock subscription, Request Lagu, validasi `chord_data` pada seeder, (P1) lirik di detail lagu, override diterapkan per user, endpoint ngulik dan gerbang premium-nya                                                                   |
| Android, unit JVM | JUnit                           | `FretboardMapper` (titik kalibrasi ke (u, v) yang diharapkan), `ChordEvaluator` (semua benar, satu salah, ada yang hilang, hitungan `HOLD_FRAMES` mengulang saat tangan hilang), routing auto-login untuk respons 200, 401, dan gagal jaringan |
| Android, UI       | Compose test                    | Subscribe tersembunyi untuk user premium, lagu terkunci membuka Subscribe, toggle tema                                                                                                                                                         |
| Manual            | Daftar periksa                  | Izin kamera, rotasi layar, aplikasi ke background lalu kembali, WiFi terputus saat login                                                                                                                                                       |

**Validasi akurasi tracker** (dikerjakan di M1, diulang di M5):

1. Build debug memiliki `LandmarkRecorder` yang menyimpan urutan landmark ke berkas JSON, sehingga penyetelan konstanta bisa diuji ulang tanpa merekam lagi.
2. Untuk tiap 8 chord dasar, rekam 10 klip dengan posisi benar dan 10 klip dengan satu jari sengaja bergeser satu fret atau satu senar.
3. Rekam di dua kondisi cahaya: terang dan redup.
4. Ukur: persentase klip benar yang mencapai "Perfect!" dan persentase klip salah yang mencapainya. Target ada di bagian Tujuan.
5. Hasil di bawah target pada chord tertentu berarti chord itu ditandai tidak dilacak, atau konstanta disetel ulang. Hasil di bawah target secara umum berarti fitur inti ditinjau ulang sebelum M2.

## Setup lingkungan lokal

Proyek berupa satu repositori dengan tiga folder: `backend/` (Laravel), `android/` (Kotlin), dan `docs/` (PRD, koleksi Postman, rencana implementasi).

1. Laragon: aktifkan MySQL, buat database `chordin`, isi kredensial di `.env` Laravel.
2. Buat proyek Laravel 11 atau lebih baru, lalu pasang API dan Sanctum dengan `php artisan install:api`.
3. Atur `sanctum.expiration` ke 43200 menit (30 hari) dan tambahkan `MOCK_SUBSCRIPTION=true` di `.env`.
4. Jalankan `php artisan migrate --seed`, lalu `php artisan serve --host=0.0.0.0 --port=8000` agar terjangkau dari HP.
5. Windows Firewall: izinkan koneksi masuk TCP 8000 pada jaringan privat.
6. Android: isi `api.base.url` di `local.properties`, yang tidak ikut di-commit.

| Perangkat                     | Nilai `api.base.url`                                                    |
| ----------------------------- | ----------------------------------------------------------------------- |
| HP fisik, WiFi sama dengan PC | `http://<IPv4 PC>:8000/api/v1/`                                         |
| HP fisik, kabel USB           | `http://localhost:8000/api/v1/` setelah `adb reverse tcp:8000 tcp:8000` |
| Emulator                      | `http://10.0.2.2:8000/api/v1/`                                          |

1. Android 9 ke atas memblokir HTTP cleartext. Tambahkan `network_security_config.xml` di `src/debug/res/xml/` dan rujuk dari manifest build debug saja.
2. Impor koleksi Postman dari `docs/postman/` untuk memverifikasi semua endpoint sebelum UI dikerjakan.

Opsi `adb reverse` menghilangkan ketergantungan pada WiFi dan firewall, jadi disarankan untuk HP fisik.

Untuk saat ini perangkat uji adalah emulator, jadi jalur utamanya `http://10.0.2.2:8000/api/v1/`. Aktifkan webcam laptop di AVD Manager: Show Advanced Settings, lalu Camera, Front: Webcam0.

## Roadmap dan milestone

Tujuh milestone berurutan dalam 20 hari untuk satu developer, dengan dua gerbang akurasi. Estimasi awal sekitar 11 minggu dipadatkan dengan memotong cakupan sesuai tingkat P0, P1, dan P2.

> [Diagram: roadmap · 7 milestone, 2 gerbang. Lihat versi di Claude Docs.]

M1 dan M5 adalah gerbang: pekerjaan berikutnya tidak dimulai sebelum akurasi tracker diverifikasi.

| Milestone | Hasil yang diserahkan                                                                                                                                            | Kriteria selesai                                                                       |
| --------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------- |
| M0        | Monorepo `backend/`, `android/`, `docs/`. Laravel dan proyek Android kosong berjalan.                                                                            | Emulator dapat membuka halaman Laravel lewat base URL 10.0.2.2.                        |
| M1        | Layar kamera dengan MediaPipe dan overlay 21 titik, kalibrasi 4 titik, `FretboardMapper`, `ChordEvaluator`, `LandmarkRecorder`, hasil validasi akurasi tertulis. | Target akurasi pada 8 chord dasar tercapai di emulator, atau keputusan revisi dicatat. |
| M2        | Semua endpoint pada bagian API, seeder 12 chord dan 30 lagu, koleksi Postman, tes backend.                                                                       | Seluruh tes backend lulus dan tiap endpoint terverifikasi di Postman.                  |
| M3        | Navigasi, tema Light dan Dark, F1 autentikasi, F5 Subscribe, F6 Profile.                                                                                         | Register, login, auto-login, logout, dan upgrade mock berjalan di emulator.            |
| M4        | F2 Home, F3 Chord Library.                                                                                                                                       | Daftar lagu tampil dan lagu terkunci membuka Subscribe.                                |
| M5        | F4 terhubung ke mode lagu dan chord tunggal, layar selesai.                                                                                                      | Validasi akurasi diulang dan lolos. Alur Free dan Premium berjalan end-to-end.         |
| M6        | Error state lengkap, daftar periksa manual, dokumentasi setup.                                                                                                   | Seluruh acceptance criteria tingkat P0 lulus dan demo berjalan tanpa crash.            |

## Risiko dan pertanyaan terbuka

Risiko terbesar adalah akurasi tracker, dan milestone M1 dirancang untuk mengujinya sebelum biaya lain keluar.

| Risiko                                                     | Dampak                            | Mitigasi                                                                                                                             |
| ---------------------------------------------------------- | --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| Jari tertutup neck atau jari lain, akurasi di bawah target | Fitur inti tidak layak            | Gerbang go/no-go di M1. Opsi: batasi daftar chord yang dilacak, ubah posisi kamera, atau turunkan klaim menjadi indikator perkiraan. |
| Analisis di bawah 15 FPS di HP kelas menengah              | Umpan balik terasa lambat         | Delegate GPU, resolusi analisis lebih rendah, lewati frame.                                                                          |
| Kalibrasi 4 titik terasa merepotkan atau sering salah      | Pengguna berhenti sebelum latihan | Garis fretboard tampil langsung saat handle digeser. Deteksi fretboard otomatis dicatat untuk fase berikutnya.                       |
| Hak cipta chord dan tablatur lagu original                 | Hambatan hukum saat rilis publik  | MVP lokal memakai data seed terbatas. Lisensi konten diselesaikan sebelum rilis.                                                     |
| Hak cipta lirik lagu (F8)                                  | Pemakaian komersial butuh lisensi | MVP hanya memakai lagu public domain atau lirik buatan sendiri, dengan sumber dicatat di seeder, kecuali pemilik proyek memutuskan lain. Lagu komersial di katalog tidak diberi lirik. |
| F8 melebihi sisa waktu P1                                  | Fitur P1 lain atau F8 tidak selesai | Sekitar 4 hari melebihi jendela P1. Bila dikerjakan sebagian, urutannya backend lirik, layar lirik, lalu ngulik.                        |
| Status deprecation `androidx.security-crypto`              | Pemeliharaan jangka panjang       | Dicek saat implementasi F1. Fallback DataStore dengan enkripsi Keystore.                                                             |
| WiFi atau firewall memblokir HP ke PC                      | Pengembangan terhambat            | Jalur `adb reverse` lewat USB.                                                                                                       |

**Risiko dari jawaban terbaru:**

- Batas 20 hari menuntut pemotongan cakupan. Jika M1 gagal gerbang, sisa hari dipakai merevisi pendekatan tracker, bukan menambah fitur.
- Emulator tidak mewakili HP fisik untuk FPS dan kualitas kamera, sehingga target FPS belum terverifikasi sampai ada HP fisik.

**Pertanyaan terbuka** (jawaban Anda mengubah isi dokumen ini):

- Apakah posisi kamera pada keputusan 2 (kamera depan, landscape, stand 40-60 cm) sesuai kenyataan cara Anda bermain? = kamera depan, portrait
- HP apa yang dipakai sebagai perangkat uji utama? Ini menentukan target FPS. = sementara masih virtual android dari android studio
- Berapa batas waktu pengerjaan? Estimasi roadmap mengasumsikan satu developer. 20 hari
