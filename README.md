# ChordIn

Aplikasi Android tutor gitar berbasis kamera. Pengguna memasang 4 titik kalibrasi di fretboard, lalu ChordIn membaca posisi ujung jari lewat MediaPipe HandLandmarker dan menilai tiap jari (benar, salah, atau belum terdeteksi) sampai chord ditahan dengan benar ("Perfect!"). Data lagu, chord, akun, dan status premium disediakan oleh REST API Laravel.

Semua pemrosesan kamera berjalan di perangkat. Tidak ada frame yang dikirim, disimpan, atau dicatat.

## Fitur MVP (P0)

- **Autentikasi:** daftar, masuk, token Sanctum disimpan terenkripsi, sesi berakhir membuka Login.
- **Home:** 30 lagu urut popularitas, label Free/Premium, gembok untuk lagu premium.
- **Chord Library:** 12 chord dengan filter Basic/Intermediate dan diagram fretboard.
- **Belajar Chord:** latihan satu chord atau satu lagu dengan kamera, kalibrasi 4 titik, status per jari, "Perfect!", Lewati/Ulangi, dan layar selesai.
- **Subscribe:** paywall dengan langganan mock untuk demo; hak premium dicek di server.
- **Profile:** status akun, tema Sistem/Terang/Gelap, dan Keluar.

## Struktur

| Folder | Isi |
|---|---|
| `backend/` | Laravel 13, REST `/api/v1`, Sanctum, MySQL (Laragon), tes Pest |
| `android/` | Kotlin, Jetpack Compose, MVVM, Hilt, CameraX, MediaPipe; paket `com.chordin.app` (`data`, `domain`, `ui`, `vision`) |
| `docs/` | PRD, rencana kerja, progres, desain, koleksi Postman, panduan setup, dan daftar periksa manual |

## Mulai cepat

```bat
cd backend
composer install
copy .env.example .env
php artisan key:generate
php artisan migrate:fresh --seed
php artisan serve --host=0.0.0.0 --port=8000
```

Tambahkan baris berikut ke `android/local.properties` (file ini tidak di-commit), lalu pasang build debug di emulator:

```properties
api.base.url=http://10.0.2.2:8000/api/v1/
```

```bat
cd android
gradlew.bat :app:installDebug
```

Masuk dengan `demo@chordin.test` (Free) atau `premium@chordin.test` (Premium), password `password123`. Akun demo hanya dibuat bila `APP_ENV=local`.

Langkah lengkap (database, firewall, emulator dengan webcam, HP fisik lewat `adb reverse` atau WiFi) ada di [docs/SETUP.md](docs/SETUP.md).

## Tes

```bat
cd backend && vendor\bin\pest
cd android && gradlew.bat :app:testDebugUnitTest
```

Logika vision (`Homography`, `FretboardMapper`, `ChordEvaluator`, `TipSmoother`, `HoldDetector`, `TrackerEngine`) ditulis dalam Kotlin murni sehingga diuji di JVM tanpa kamera. Validasi akurasi dengan rekaman landmark dijelaskan di [docs/accuracy-m1.md](docs/accuracy-m1.md). Skenario yang perlu dicek dengan tangan ada di [docs/MANUAL-CHECKLIST.md](docs/MANUAL-CHECKLIST.md).

## Dokumen

- [docs/PRD-chordin-v2.md](docs/PRD-chordin-v2.md): spesifikasi produk
- [docs/superpowers/plans/2026-11-20-chordin-mvp.md](docs/superpowers/plans/2026-11-20-chordin-mvp.md): rencana kerja per task
- [docs/PROGRESS.md](docs/PROGRESS.md): progres dan keputusan (Ruling)
- [docs/design/DESIGN.md](docs/design/DESIGN.md): arah visual dan komponen
- [docs/postman/](docs/postman/): koleksi Postman untuk semua endpoint
