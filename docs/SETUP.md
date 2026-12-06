# ChordIn: setup lingkungan lokal (Windows 10 + Laragon)

Panduan ini menjalankan repo yang sudah ada sampai aplikasi Android terhubung ke API lokal. Urutannya **A** prasyarat → **B** backend → **C** jaringan → **D** Android → **E** perangkat uji. Jalankan perintah dari **Laragon Terminal** (Menu → Terminal) supaya `php`, `composer`, `mysql`, dan `git` ada di PATH.

Struktur repo: `backend/` (Laravel 13, REST `/api/v1`, Sanctum, Pest), `android/` (Kotlin, Jetpack Compose, Hilt, CameraX, MediaPipe), dan `docs/` (PRD, plan, koleksi Postman, panduan ini).

---

## A. Prasyarat

| Kebutuhan | Cek |
|---|---|
| Laragon Full dengan PHP 8.2+ dan MySQL | `php -v`, `composer -V`, `mysql --version`, `git -v` |
| Ekstensi `pdo_sqlite` (untuk tes Pest) | `php -m \| findstr sqlite` |
| Android Studio dengan Android SDK, Platform-Tools, dan Emulator | SDK Manager di Android Studio |
| JDK 25 untuk daemon Gradle (`android/gradle/gradle-daemon-jvm.properties`) | JBR bawaan Android Studio terbaru, atau JDK 25 lain |
| Postman (opsional) | Impor `docs/postman/chordin.postman_collection.json` |

---

## B. Backend Laravel

### B1. Instal dan konfigurasi

```bat
cd C:\laragon\www\chordin\backend
composer install
copy .env.example .env
php artisan key:generate
```

Nilai penting di `.env` (contohnya ada di `.env.example`; jangan menaruh rahasia di `.env.example`):

```env
APP_ENV=local
DB_CONNECTION=mysql
DB_HOST=127.0.0.1
DB_PORT=3306
DB_DATABASE=chordin
DB_USERNAME=root
DB_PASSWORD=
MOCK_SUBSCRIPTION=true
```

`MOCK_SUBSCRIPTION=true` membuka endpoint `POST /subscription/mock-upgrade` dan `mock-downgrade` untuk demo. Masa berlaku token Sanctum 30 hari (`config/sanctum.php`, `expiration = 43200` menit) sudah diatur di repo.

### B2. Database

Laragon → **Start All** (MySQL harus hijau), lalu:

```bat
mysql -u root -e "CREATE DATABASE IF NOT EXISTS chordin CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
php artisan migrate:fresh --seed
```

`migrate:fresh` menghapus semua tabel di database `chordin` lalu membuatnya ulang. Jangan jalankan terhadap database yang datanya ingin disimpan.

Isi seed:

| Data | Jumlah |
|---|---|
| Chord | 12: Basic C, G, D, A, E, Am, Em, Dm; Intermediate G7, C7, F, Bm. F dan Bm `is_trackable=false` (barre, belum bisa dilatih dengan kamera) |
| Lagu | 30, rank 1-30: 20 Free dan 10 Premium. Sebagian lagu sengaja belum punya urutan chord, dan aplikasi menampilkan pesan, bukan crash |
| Akun demo (hanya `APP_ENV=local`) | `demo@chordin.test` (Free) dan `premium@chordin.test` (Premium), password `password123` |

### B3. Tes dan server

```bat
vendor\bin\pest
php artisan serve --host=0.0.0.0 --port=8000
```

Tes Pest memakai SQLite in-memory (`phpunit.xml`), jadi tidak menyentuh database MySQL. `--host=0.0.0.0` diperlukan agar server terjangkau dari HP di jaringan WiFi; untuk emulator saja, `127.0.0.1` sudah cukup.

Endpoint (`/api/v1`): `POST auth/register`, `POST auth/login` (5 percobaan per menit), `POST auth/logout`, `GET me`, `GET songs`, `GET songs/{id}`, `GET chords`, `GET chords/{slug}`, `POST subscription/mock-upgrade`, `POST subscription/mock-downgrade`. Semua selain register dan login memerlukan `Authorization: Bearer <token>`.

---

## C. Jaringan

### C1. Windows Firewall (hanya untuk HP lewat WiFi)

Izinkan koneksi masuk TCP 8000 pada jaringan **privat**. Jalankan dari terminal Administrator:

```bat
netsh advfirewall firewall add rule name="ChordIn Laravel 8000" dir=in action=allow protocol=TCP localport=8000 profile=private
```

Emulator dan HP lewat `adb reverse` tidak memerlukan aturan ini.

### C2. HTTP cleartext hanya di build debug

Android 9 ke atas memblokir HTTP tanpa TLS. Build debug memakai `android/app/src/debug/res/xml/network_security_config.xml`, yang mengizinkan cleartext hanya ke `10.0.2.2` (emulator), `localhost`, dan `127.0.0.1` (HP lewat `adb reverse`). Build release tidak memakai file ini, jadi tetap menolak HTTP.

---

## D. Aplikasi Android

### D1. `local.properties`

File ini tidak di-commit. Android Studio membuat `sdk.dir` otomatis; tambahkan base URL API sesuai perangkat (tabel di bagian E):

```properties
sdk.dir=C\:\\Users\\<kamu>\\AppData\\Local\\Android\\Sdk
api.base.url=http://10.0.2.2:8000/api/v1/
```

Base URL dibaca ke `BuildConfig.API_BASE_URL` saat build. Setelah mengubahnya, build ulang aplikasi. Pada build debug, layar "Gagal terhubung" dan pesan koneksi menampilkan base URL yang sedang dipakai, sehingga alamat yang salah mudah terlihat.

### D2. Model MediaPipe

`android/app/src/main/assets/hand_landmarker.task` sudah ada di repo. Bila hilang, unduh ulang:

```bat
curl -L -o android\app\src\main\assets\hand_landmarker.task https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/latest/hand_landmarker.task
```

Tanpa file ini aplikasi tidak crash, tetapi layar latihan menampilkan "Pelacak tangan tidak tersedia".

### D3. Build dan tes

```bat
cd C:\laragon\www\chordin\android
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
gradlew.bat :app:testDebugUnitTest
gradlew.bat :app:assembleDebug
gradlew.bat :app:installDebug
```

Sesuaikan `JAVA_HOME` dengan lokasi JBR Android Studio (atau JDK 25). Satu kelas tes: `gradlew.bat :app:testDebugUnitTest --tests "com.chordin.app.vision.TrackerEngineTest"`. `ReplayAccuracyTest` di-skip selama `app/src/test/resources/recordings/` belum berisi rekaman (lihat `docs/accuracy-m1.md`).

Build debug memasang dua launcher: **ChordIn** (aplikasi) dan **ChordIn Spike** (layar uji tracker dengan perekam landmark untuk validasi akurasi; tidak ada di build release).

---

## E. Perangkat uji

| Perangkat | `api.base.url` | Langkah tambahan |
|---|---|---|
| Emulator | `http://10.0.2.2:8000/api/v1/` | Webcam di AVD (E1) |
| HP fisik, kabel USB (disarankan) | `http://localhost:8000/api/v1/` | `adb reverse tcp:8000 tcp:8000` setiap kali HP disambungkan |
| HP fisik, WiFi yang sama dengan PC | `http://<IPv4 PC>:8000/api/v1/` | Firewall (C1) dan izin cleartext untuk IP itu (E3) |

### E1. Emulator dengan webcam

1. Device Manager → Create Device → Pixel dengan system image **x86_64 Google APIs**.
2. Edit device → Show Advanced Settings → Camera → **Front: Webcam0**. Bila laptop punya beberapa kamera (misalnya kamera virtual DroidCam), cek daftarnya dengan `emulator -webcam-list` lalu jalankan dengan kamera yang benar, misalnya `emulator -avd Pixel_6 -camera-front webcam1`.
3. Dari emulator, `http://10.0.2.2:8000` adalah alias `localhost` PC.

Di emulator, delegate GPU MediaPipe biasanya gagal (log `GL_INVALID_ENUM`) lalu otomatis pindah ke CPU dengan laju rendah. Ini perilaku yang diketahui, bukan bug. Ukur FPS dan latensi di HP fisik.

### E2. HP fisik lewat kabel (adb reverse)

1. Aktifkan Opsi pengembang → Debugging USB, sambungkan kabel, lalu terima sidik jari RSA.
2. `adb devices` harus menampilkan HP berstatus `device`.
3. `adb reverse tcp:8000 tcp:8000`, lalu pasang aplikasi dengan `api.base.url=http://localhost:8000/api/v1/`.

Cara ini tidak bergantung pada WiFi dan firewall. `adb reverse` hilang saat kabel dicabut atau adb di-restart, jadi jalankan lagi bila aplikasi menampilkan "Gagal terhubung".

### E3. HP fisik lewat WiFi

1. Cari IPv4 PC dengan `ipconfig` (adapter WiFi), misalnya `192.168.1.5`.
2. Pastikan server berjalan dengan `--host=0.0.0.0` dan aturan firewall C1 aktif.
3. Dari browser HP, buka `http://192.168.1.5:8000`. Halaman Laravel harus tampil.
4. Tambahkan IP itu ke `network_security_config.xml` debug secara lokal, misalnya `<domain includeSubdomains="false">192.168.1.5</domain>`. Jangan commit perubahan ini karena IP berbeda di tiap jaringan.

---

## F. Masalah umum

| Gejala | Penyebab dan solusi |
|---|---|
| "Gagal terhubung ke server" di Splash | Server mati, base URL salah, atau `adb reverse` hilang. Di build debug, base URL tampil di layar; bandingkan dengan tabel E |
| Login: "Terlalu banyak percobaan, coba lagi sebentar." | Batas 5 percobaan login per menit; tunggu satu menit |
| Selalu kembali ke Login | Token kedaluwarsa atau dicabut. Masuk lagi |
| Kamera hitam di emulator | Webcam AVD belum diatur (E1) atau dipakai aplikasi lain |
| "Pelacak tangan tidak tersedia" | `hand_landmarker.task` hilang (D2) atau ABI perangkat tidak didukung MediaPipe |
| `mock-upgrade` mengembalikan 404 | `MOCK_SUBSCRIPTION` bukan `true` di `.env`; jalankan `php artisan config:clear` setelah mengubahnya |

## Privasi

Frame kamera tidak pernah dikirim, disimpan, atau dicatat. `LandmarkRecorder` (layar ChordIn Spike) hanya ada di build debug dan hanya menyimpan koordinat landmark ke penyimpanan aplikasi.
