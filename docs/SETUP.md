# ChordIn — Setup dari nol (Windows 10 + Laragon)

Urutan: **A** instalasi → **B** scaffold backend → **C** database → **D** verifikasi → **E** Android.
Jalankan perintah di **Laragon Terminal** (Menu → Terminal), bukan CMD biasa, supaya `php`, `composer`, `git`, `mysql` ada di PATH.

---

## A. Instalasi

| App | Cek |
|---|---|
| Laragon **Full** | `php -v` → 8.2+ (disarankan 8.3), `composer -V`, `git -v`, `mysql --version` |
| Android Studio `android-studio-rabbit2-patch1-windows.exe` | Buka sekali, wizard **Standard**, tunggu SDK terunduh |
| Postman | Login opsional |

Android Studio → **More Actions → SDK Manager**: pasang Android SDK Platform terbaru, Build-Tools, Emulator, Platform-Tools.
**Device Manager → Create Device**: Pixel + image **x86_64 Google APIs**. Advanced Settings → **Front camera = Webcam0** (tanpa ini MediaPipe tidak melihat tangan).

---

## B. Scaffold backend

```bat
cd C:\laragon\www
mkdir chordin
cd chordin
git init
composer create-project laravel/laravel backend
cd backend
php artisan install:api
composer require pestphp/pest pestphp/pest-plugin-laravel --dev -W
vendor\bin\pest --init
```

Jawab `y` bila Composer menanyakan izin plugin Pest.

### B1. Salin paket file
Ekstrak `chordin-backend-pack.zip` ke `C:\laragon\www\chordin\`, **gabungkan (merge)** dengan folder yang ada. Isinya:

```
backend/config/chordin.php
backend/app/Models/{Chord,Song,SongChord}.php
backend/app/Rules/ValidChordData.php
backend/app/Support/ChordDataValidator.php
backend/database/migrations/2026_11_21_10000{1..4}_*.php
backend/database/factories/{Chord,Song}Factory.php
backend/database/seeders/{DatabaseSeeder,ChordSeeder,SongSeeder}.php
backend/database/seeders/Data/{ChordCatalog,SongCatalog}.php
backend/tests/Feature/{ConfigTest,SchemaTest,SeederTest}.php
backend/tests/Unit/ChordDataRuleTest.php
docs/SETUP.md, .gitignore, snippets/User.php.patch.md
```

Bila diminta menimpa `DatabaseSeeder.php`: **ya**.

### B2. Empat edit manual

1. **`app/Models/User.php`** → ikuti `snippets/User.php.patch.md`.
2. **`config/sanctum.php`** → ubah `'expiration' => null,` menjadi `'expiration' => 43200,`.
3. **`phpunit.xml`** → pastikan di dalam `<php>` ada (hapus komentar bila perlu):
   ```xml
   <env name="DB_CONNECTION" value="sqlite"/>
   <env name="DB_DATABASE" value=":memory:"/>
   <env name="MOCK_SUBSCRIPTION" value="false"/>
   ```
   Baris terakhir mencegah `.env` lokal (`MOCK_SUBSCRIPTION=true`) merusak `ConfigTest`.
4. **`.env`** dan **`.env.example`** → set seperti ini (di `.env.example` jangan isi rahasia):
   ```env
   APP_NAME=ChordIn
   APP_URL=http://localhost:8000

   DB_CONNECTION=mysql
   DB_HOST=127.0.0.1
   DB_PORT=3306
   DB_DATABASE=chordin
   DB_USERNAME=root
   DB_PASSWORD=

   MOCK_SUBSCRIPTION=true
   ```

`pdo_sqlite` harus aktif untuk tes (aktif di Laragon secara bawaan). Cek: `php -m | findstr sqlite`.

---

## C. Database

Laragon → **Start All** (Apache/Nginx + MySQL harus hijau). Lalu:

```bat
mysql -u root -e "CREATE DATABASE chordin CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
php artisan migrate:fresh --seed
```

Expected: empat migrasi baru + migrasi bawaan sukses, seeder `ChordSeeder`, `SongSeeder` selesai tanpa error.

### Skema

| Tabel | Kolom penting | Constraint |
|---|---|---|
| `users` | + `is_premium` bool default 0, `premium_activated_at` null | email unik (bawaan) |
| `personal_access_tokens` | bawaan Sanctum | `expires_at` diisi saat login (Task 11) |
| `chords` | `slug`, `name`, `difficulty` enum(basic,intermediate), `is_trackable`, `chord_data` JSON | `slug` unik, index `difficulty` |
| `songs` | `title`, `artist`, `popularity_rank`, `is_premium`, `capo`, `tablature` null | `popularity_rank` unik |
| `song_chords` | `song_id`, `chord_id`, `position`, `variant` enum(simple,original), `label` null | unik (`song_id`,`variant`,`position`); hapus lagu → baris ikut terhapus; chord yang dipakai tidak bisa dihapus |

`song_requests` **tidak dibuat** (F7 = P2, ditunda).

### Isi seed

| Data | Jumlah | Rincian |
|---|---|---|
| `chords` | 12 | Basic 8: C G D A E Am Em Dm. Intermediate 4: G7 C7 F Bm. **F dan Bm `is_trackable=false`** (barre) |
| `songs` | 30 | rank 1–30; 20 free, 10 premium (rank 3, 6, 9, 12, 15, 18, 21, 24, 27, 30) |
| `song_chords` | 64 baris | 14 lagu punya urutan chord: 10 free (varian `simple`), 4 premium (varian `original`: Let It Be, No Woman No Cry, Hallelujah, Zombie). 16 lagu lain sengaja kosong (konten menyusul; app wajib menampilkan pesan, bukan crash) |
| `users` | 2 (hanya `APP_ENV=local`) | `demo@chordin.test` (free) dan `premium@chordin.test` (premium), password `password123` |

Verifikasi di HeidiSQL atau `mysql -u root chordin`:

```sql
SELECT (SELECT COUNT(*) FROM chords)      AS chords,       -- 12
       (SELECT COUNT(*) FROM songs)       AS songs,        -- 30
       (SELECT COUNT(*) FROM song_chords) AS song_chords,  -- 64
       (SELECT COUNT(*) FROM users)       AS users;        -- 2

SELECT slug, is_trackable, JSON_EXTRACT(chord_data,'$.barre') FROM chords WHERE is_trackable = 0;  -- f, bm
SELECT is_premium, COUNT(*) FROM songs GROUP BY is_premium;  -- 0:20, 1:10
```

---

## D. Verifikasi backend

```bat
vendor\bin\pest
```

Expected: semua hijau (ConfigTest 2, SchemaTest 7, ChordDataRuleTest 11, SeederTest 9 = 29 tes, ditambah `ExampleTest` bawaan Laravel). Lalu:

```bat
php artisan serve --host=0.0.0.0 --port=8000
```

Buka `http://localhost:8000` → halaman Laravel. Izinkan Windows Firewall bila muncul.

Commit pertama:

```bat
cd ..
git add .
git commit -m "chore(backend): scaffold laravel, sanctum, pest; add chord/song schema and seeders"
```

---

## E. Android (Task 2)

1. Android Studio → **New Project → Empty Activity** (Compose). Name `ChordIn`, Package `com.chordin.app`, Save location `C:\laragon\www\chordin\android`, **Minimum SDK API 26**, Build configuration **Kotlin DSL**.
2. `local.properties` (otomatis dibuat; tambahkan satu baris, file ini di-ignore git):
   ```properties
   api.base.url=http://10.0.2.2:8000/api/v1/
   ```
3. `app/build.gradle.kts` (di atas blok `android {}`):
   ```kotlin
   import java.util.Properties

   val localProps = Properties().apply {
       rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
   }
   ```
   di dalam `android { defaultConfig { ... } }`:
   ```kotlin
   buildConfigField(
       "String", "API_BASE_URL",
       "\"${localProps.getProperty("api.base.url", "http://10.0.2.2:8000/api/v1/")}\""
   )
   ```
   dan di `android { buildFeatures { buildConfig = true } }`.
4. `app/src/main/AndroidManifest.xml`: tambahkan `<uses-permission android:name="android.permission.INTERNET" />` (jangan tambahkan `usesCleartextTraffic`).
5. `app/src/debug/res/xml/network_security_config.xml` (buat folder bila belum ada):
   ```xml
   <?xml version="1.0" encoding="utf-8"?>
   <network-security-config>
       <domain-config cleartextTrafficPermitted="true">
           <domain includeSubdomains="false">10.0.2.2</domain>
           <domain includeSubdomains="false">localhost</domain>
       </domain-config>
   </network-security-config>
   ```
   `app/src/debug/AndroidManifest.xml`:
   ```xml
   <?xml version="1.0" encoding="utf-8"?>
   <manifest xmlns:android="http://schemas.android.com/apk/res/android">
       <application android:networkSecurityConfig="@xml/network_security_config" />
   </manifest>
   ```
6. Model MediaPipe → `app/src/main/assets/hand_landmarker.task` (buat folder `assets`):
   ```bat
   mkdir android\app\src\main\assets
   curl -L -o android\app\src\main\assets\hand_landmarker.task https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/latest/hand_landmarker.task
   ```
7. Jalankan app di emulator → **BUILD SUCCESSFUL**. Dengan `php artisan serve` aktif, buka `http://10.0.2.2:8000` di Chrome emulator → halaman Laravel tampil.

**Dependensi** (Hilt, Navigation, CameraX, MediaPipe, Retrofit, dst.) ditambahkan setelah kamu mengirim `android/gradle/libs.versions.toml` dan `app/build.gradle.kts` hasil proyek barumu, agar versinya cocok dengan template Android Studio yang kamu pakai.
