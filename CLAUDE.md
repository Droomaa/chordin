# ChordIn

Aplikasi Android tutor gitar berbasis kamera (MediaPipe HandLandmarker) + REST API Laravel. MVP 20 hari, hanya tingkat P0.

## Sumber kebenaran

- Spesifikasi: `docs/PRD-chordin-v2.md` (menang bila beda dengan plan, kecuali deviasi di Global Constraints plan).
- Rencana kerja: `docs/superpowers/plans/2026-11-20-chordin-mvp.md` (23 task). Baca **Global Constraints** dan **Review Focus** sebelum mulai.
- Setup lingkungan: `docs/SETUP.md`.
- Progres: `docs/PROGRESS.md` (satu baris per task selesai: nomor, commit, hasil tes).

## Struktur

- `backend/`: Laravel, REST `/api/v1`, Sanctum, MySQL (Laragon), Pest.
- `android/`: Kotlin, Jetpack Compose, MVVM, Hilt, paket `com.chordin.app` (`data`, `domain`, `ui`, `vision`).

## Cara kerja

1. Satu sesi = satu task. Baca hanya task itu di plan, lalu kerjakan langkahnya berurutan.
2. TDD: tulis tes, jalankan dan pastikan **gagal**, baru implementasi, jalankan hingga **lulus**. Jangan menulis kode produksi tanpa tes gagal lebih dulu.
3. Jalankan seluruh suite sebelum menyatakan selesai. Laporkan tes merah apa pun, termasuk yang bukan dari task ini.
4. Bila plan salah atau bertentangan dengan PRD, pilih perubahan terkecil yang sesuai PRD, catat di `docs/PROGRESS.md` sebagai `Ruling:`, lanjutkan.
5. Berhenti dan tanya sebelum: operasi destruktif/tak terbalikkan, push ke remote, mengubah `.env` produksi, atau melompati gerbang akurasi (Task 8 dan Task 21).
6. Di luar cakupan: P1 (ganti password, pencarian, pemuatan lanjutan, tablatur) dan P2 (Request Lagu, tabel `song_requests`) kecuali diminta.

## Perintah

- Backend: `cd backend && vendor\bin\pest` (satu tes: `vendor\bin\pest --filter <nama>`), `php artisan migrate:fresh --seed`, `php artisan serve --host=0.0.0.0 --port=8000`.
- Android: `cd android && gradlew.bat :app:testDebugUnitTest` (satu kelas: `--tests "<FQCN>"`), `gradlew.bat :app:assembleDebug`.
- Windows 10 + Laragon: pakai sintaks Windows (`\`, `.bat`), jalankan dari terminal yang punya `php`, `composer`, `mysql`, `git` di PATH.

## Konvensi umum

- Clean, modular, production-ready; pisahkan concern dengan jelas.
- Tidak ada secret di kode; semua lewat `.env` dengan contoh di `.env.example`. `local.properties` tidak di-commit.
- Validasi di boundary, error handling eksplisit, log berguna. Jangan log frame kamera.
- Setiap perubahan skema DB wajib migration. Index untuk kolom yang sering di-query, FK eksplisit, hindari N+1.
- Git: feature branch, commit kecil dan atomik, format `feat|fix|chore(scope): pesan`.
- Balas dalam Bahasa Indonesia; istilah teknis tetap English. Langsung ke solusi, tanpa pengantar panjang.

## Laravel (PHP 8.2+)

- Controller tipis, validasi di Form Request, business logic di Service class, data lewat Eloquent.
- Response JSON lewat API Resource; typed properties dan return type di mana-mana.
- Amplop API: sukses `{"data": ..., "meta": ...}`; gagal `{"message", "code", "errors"}` dengan kode `VALIDATION_ERROR`, `INVALID_CREDENTIALS`, `UNAUTHENTICATED`, `PREMIUM_REQUIRED`, `NOT_FOUND`, `TOO_MANY_REQUESTS`.
- Premium dicek di server (403 `PREMIUM_REQUIRED`), bukan di client. `is_premium` tidak boleh mass-assignable.

## Kotlin (Jetpack Compose)

- MVVM: state di ViewModel (`StateFlow`), composable stateless, event naik, state turun.
- Logika vision (`Homography`, `FretboardMapper`, `ChordEvaluator`, `TipSmoother`, `HoldDetector`, `TrackerEngine`) ditulis Kotlin murni tanpa dependensi Android supaya diuji di JVM.
- Semua konstanta tracker hanya di `TrackerConfig`: `CELL_MARGIN=0.2`, `HOLD_FRAMES=10`, `EMA_ALPHA=0.4`, `MIN_HAND_CONFIDENCE=0.5`.
- Token disimpan terenkripsi di balik `TokenStore`. HTTP cleartext hanya di build debug.
- Layar wajib punya state loading, empty, dan error.

## Privasi

Tidak ada frame yang dikirim, disimpan, atau dicatat. `LandmarkRecorder` hanya di build debug dan hanya menyimpan koordinat landmark.

@docs/design/DESIGN.md
