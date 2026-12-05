# ChordIn MVP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Membangun MVP ChordIn (aplikasi Android + REST API Laravel) dalam 20 hari, tingkat P0 saja: pemula gitar mendapat umpan balik posisi jari chord open dari kamera depan.

**Architecture:** Monorepo `chordin/` berisi `backend/` (Laravel 11+, REST `/api/v1`, Sanctum, MySQL) dan `android/` (Kotlin, Compose, MVVM, Hilt). Logika vision (homografi, evaluasi chord, hold) ditulis Kotlin murni tanpa dependensi Android supaya diuji di JVM; CameraX dan MediaPipe hanya menghasilkan `HandFrame`. Akses premium ditegakkan di server.

**Tech Stack:** Kotlin, Jetpack Compose, Navigation Compose, Hilt, CameraX, MediaPipe Tasks Vision (`HandLandmarker`), Retrofit, OkHttp, kotlinx.serialization, DataStore; PHP, Laravel 11+, Sanctum, MySQL (Laragon), Pest; Postman.

**Spec:** PRD ChordIn v2 di Claude Docs (`https://claude.ai/artifact/3DW71zuCWyfuyPWDPjroat`). Ekspor ke `docs/PRD-chordin-v2.md` pada Task 1 agar spesifikasi ikut repositori. Bila ada beda antara rencana ini dan PRD, PRD menang kecuali pada deviasi yang dicatat di Global Constraints.

## Global Constraints

- Android: Kotlin, Jetpack Compose, minSdk 26, seluruh layar portrait, tanpa Room. DI memakai Hilt, satu modul `app`, paket `com.chordin.app` dengan sub-paket `data`, `domain`, `ui`, `vision`.
- Kamera: kamera depan default, preview di-mirror. CameraX `ImageAnalysis` RGBA_8888 sekitar 640x480, `STRATEGY_KEEP_ONLY_LATEST`, executor satu thread. Preview dan overlay berada di satu box dengan rasio sama dengan frame analisis, tanpa crop (keputusan rencana, supaya koordinat ternormalisasi = koordinat overlay).
- MediaPipe: `HandLandmarker`, `RunningMode.LIVE_STREAM`, `numHands = 1`, `minHandDetectionConfidence = TrackerConfig.MIN_HAND_CONFIDENCE`, delegate GPU dengan fallback CPU, model `hand_landmarker.task` di `app/src/main/assets`.
- `TrackerConfig`: `CELL_MARGIN = 0.2f`, `HOLD_FRAMES = 10`, `EMA_ALPHA = 0.4f`, `MIN_HAND_CONFIDENCE = 0.5f`. Semua konstanta hanya didefinisikan di file ini.
- Ruang fretboard: u = 0 di nut, u = 1 di fret wire ke-5; `boundary(n) = (1 - 2^(-n/12)) / (1 - 2^(-5/12))`; senar s berpusat di v = (6 - s) / 5 dengan band ±0.1; sel target fret n = [boundary(n-1), boundary(n)]. Fret 0 tidak dievaluasi.
- Jari: 1 telunjuk (landmark 8, merah), 2 tengah (12, hijau), 3 manis (16, biru), 4 kelingking (20, oranye). Ibu jari tidak dievaluasi.
- Status jari: CORRECT (di dalam sel target diperlebar `CELL_MARGIN` × ukuran sel di tiap sisi), WRONG (di dalam area fretboard u dan v dalam [0, 1] tetapi di luar sel target), MISSING (tidak terdeteksi atau di luar area fretboard). "Perfect!" muncul setelah semua jari CORRECT selama `HOLD_FRAMES` frame berturut-turut; frame apa pun yang tidak semua CORRECT, termasuk tanpa tangan, mengulang hitungan.
- Deviasi dari PRD: homografi dihitung `FretboardMapper` dalam Kotlin murni (bukan `android.graphics.Matrix.setPolyToPoly`) agar bisa diuji di JVM.
- API: prefix `/api/v1`, JSON, `Authorization: Bearer <token>`. Sukses `{"data": ..., "meta": ...}`; gagal `{"message": "...", "code": "...", "errors": {...}}`. Kode: `VALIDATION_ERROR` (422), `INVALID_CREDENTIALS` (401), `UNAUTHENTICATED` (401), `PREMIUM_REQUIRED` (403), `NOT_FOUND` (404), `TOO_MANY_REQUESTS` (429).
- Auth: Sanctum personal access token, `sanctum.expiration = 43200` menit, password minimal 8 karakter, login 5 percobaan per menit, logout mencabut token di server.
- Daftar lagu: `per_page` default 20, maksimal 50. Home memuat satu halaman dengan `per_page=30`.
- Premium: dicek server (`403 PREMIUM_REQUIRED`). `MOCK_SUBSCRIPTION=true` di `.env` mengaktifkan `POST /subscription/mock-upgrade` dan `mock-downgrade`; bila false, keduanya 404.
- Jaringan: base URL dari `local.properties` kunci `api.base.url` ke `BuildConfig.API_BASE_URL`; nilai bawaan emulator `http://10.0.2.2:8000/api/v1/`. HTTP cleartext hanya di build debug. Timeout connect 10 detik, read 15 detik.
- Privasi: tidak ada frame yang dikirim, disimpan, atau dicatat di log. `LandmarkRecorder` hanya ada di build debug dan hanya menyimpan koordinat landmark.
- Token disimpan terenkripsi di balik interface `TokenStore`. Cek status deprecation `androidx.security-crypto` saat Task 14; bila deprecated, pakai DataStore dengan enkripsi Keystore.
- Copy UI: `"Perfect!"`, `"Tangan tidak terlihat. Pastikan tangan dan cahaya cukup."`, `"Terlalu banyak percobaan, coba lagi sebentar."`.
- Cakupan: hanya P0. P1 (ganti password, pencarian, pemuatan lanjutan, tablatur) dan P2 (F7 Request Lagu, tabel `song_requests`) tidak dikerjakan kecuali ada instruksi baru. Pengecualian: P1 F8 (lembar lirik dan ngulik chord) sudah direncanakan di bagian "P1 Lirik + chord dan Ngulik" (Task 24-29) dan dikerjakan hanya bila ada sisa waktu setelah P0.
- Trailer commit: Co-Authored-By dengan model yang menjalankan sesi; tanpa Claude-Session.
- Perintah uji: backend `cd backend && ./vendor/bin/pest --filter <nama>`; Android `cd android && ./gradlew :app:testDebugUnitTest --tests "<FQCN>"`.

## Review Focus

Lima kondisi yang tidak ditulis eksplisit di PRD tetapi paling mungkin dialami pengguna. Tiap baris punya tes di task pemiliknya.

1. Register dengan email yang sama tetapi huruf besar/kecil berbeda harus 422 `VALIDATION_ERROR`, bukan 500 atau akun ganda (Task 11).
2. Kalibrasi degenerat (titik berimpit atau segaris) tidak boleh membuat mapper crash; tombol Mulai tetap nonaktif (Task 4 dan Task 20).
3. Satu frame jari salah atau tangan hilang di tengah hold mengulang hitungan, sehingga "Perfect!" tidak pernah muncul palsu (Task 5).
4. Lagu tanpa chord, atau yang semua chordnya non-trackable, mengembalikan 200 dengan daftar kosong dari API dan menampilkan pesan di layar, bukan crash (Task 12 dan Task 19).
5. Respons 401 di layar mana pun (token kedaluwarsa atau dicabut) menghapus token dan membuka Login (Task 14 dan Task 15).

## Jadwal

| Hari | Milestone | Task |
| --- | --- | --- |
| 1 | M0 | 1, 2 |
| 2 | M1 | 3, 4 |
| 3 | M1 | 5, 6 |
| 4 | M1 | 7 |
| 5 | M1, gerbang | 8 |
| 6 | M2 | 9, 10 |
| 7 | M2 | 11 |
| 8 | M2 | 12, 13 |
| 9 | M3 | 14 |
| 10 | M3 | 15 |
| 11 | M3 | 16 |
| 12 | M4 | 17 |
| 13-14 | M4 | 18 |
| 15 | M5 | 19 |
| 16-17 | M5, gerbang | 20, 21 |
| 18-19 | M6 | 22 |
| 20 | M6 | 23 |
| sisa waktu | P1 F8 | 24-29 |

Dampak ke timeline: Task 24-29 (sekitar 4 hari) tidak menggeser jalur P0. Task itu hanya dikerjakan bila Task 22 selesai sebelum Hari 18, dan 4 hari melebihi jendela P1 (Hari 18-20) yang juga dipakai P1 lain. Bila hanya sebagian sempat dikerjakan, urutannya Task 24, 25, 27, 28 (lembar lirik tanpa ngulik), lalu 26 dan 29.

---

## M0 Setup (Hari 1)

### Task 1: Backend scaffold

**Files:**
- Create: `backend/` (proyek Laravel), `backend/config/chordin.php`, `backend/tests/Feature/ConfigTest.php`, `docs/PRD-chordin-v2.md`, `.gitignore` (root, mengabaikan `local.properties`, `.env`, `vendor/`, `build/`)
- Modify: `backend/config/sanctum.php`, `backend/.env.example`, `backend/phpunit.xml`

**Interfaces:**
- Produces: `config('chordin.mock_subscription'): bool`, `config('sanctum.expiration'): int`.

- [ ] **Step 1: Buat proyek.** `composer create-project laravel/laravel backend`, lalu `php artisan install:api`, lalu `composer require pestphp/pest pestphp/pest-plugin-laravel --dev -W` dan `./vendor/bin/pest --init`. Atur `phpunit.xml` memakai `DB_CONNECTION=sqlite`, `DB_DATABASE=:memory:`. Ekspor PRD ke `docs/PRD-chordin-v2.md`.
- [ ] **Step 2: Tulis tes yang gagal** di `tests/Feature/ConfigTest.php`: `it('sets sanctum token expiry to 30 days')` dengan `expect(config('sanctum.expiration'))->toBe(43200)`; `it('keeps mock subscription off by default')` dengan `expect(config('chordin.mock_subscription'))->toBeFalse()`.
- [ ] **Step 3: Jalankan** `./vendor/bin/pest --filter ConfigTest`. Expected: FAIL.
- [ ] **Step 4: Implementasi.** `config/chordin.php` mengembalikan `['mock_subscription' => env('MOCK_SUBSCRIPTION', false)]`; set `'expiration' => 43200` di `config/sanctum.php`; tambahkan `MOCK_SUBSCRIPTION=true` ke `.env.example`.
- [ ] **Step 5: Jalankan** tes yang sama. Expected: PASS.
- [ ] **Step 6: Commit** `chore(backend): scaffold laravel with sanctum and pest`.

### Task 2: Android scaffold dan konektivitas

**Files:**
- Create: `android/` (proyek Empty Activity Compose, `applicationId = com.chordin.app`, minSdk 26), `android/app/src/main/java/com/chordin/app/ChordInApp.kt` (`@HiltAndroidApp`), `android/app/src/debug/res/xml/network_security_config.xml`, `android/app/src/debug/AndroidManifest.xml`, `android/app/src/main/assets/hand_landmarker.task`
- Modify: `android/app/build.gradle.kts`, `android/gradle/libs.versions.toml`

**Interfaces:**
- Produces: `BuildConfig.API_BASE_URL: String`.

- [ ] **Step 1: Buat proyek** lewat Android Studio, lalu tambahkan dependensi pada version catalog (versi stabil terbaru saat implementasi): Hilt, Navigation Compose, CameraX (core, camera2, lifecycle, view), MediaPipe `tasks-vision`, Retrofit, OkHttp, kotlinx.serialization (plus converter Retrofit), DataStore Preferences, security-crypto, serta untuk tes: JUnit, kotlinx-coroutines-test, MockWebServer.
- [ ] **Step 2: Konfigurasi `API_BASE_URL`.** Di `build.gradle.kts` baca `api.base.url` dari `local.properties`, bawaan `http://10.0.2.2:8000/api/v1/`, jadikan `buildConfigField("String", "API_BASE_URL", ...)`.
- [ ] **Step 3: Cleartext hanya debug.** `network_security_config.xml` di `src/debug` mengizinkan cleartext untuk domain `10.0.2.2` dan `localhost`; manifest debug merujuknya. Manifest utama tidak memuat `usesCleartextTraffic`.
- [ ] **Step 4: Unduh model** `hand_landmarker.task` dari halaman resmi MediaPipe HandLandmarker ke `assets/`.
- [ ] **Step 5: Verifikasi.** Jalankan `./gradlew :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`. Jalankan `php artisan serve --host=0.0.0.0 --port=8000` di `backend/`, lalu buka `http://10.0.2.2:8000` di Chrome emulator. Expected: halaman selamat datang Laravel tampil. Jalankan `grep -r usesCleartextTraffic android/app/src/main`. Expected: tidak ada keluaran.
- [ ] **Step 6: Commit** `chore(android): scaffold compose app with hilt and base url config`.

---

## M1 Spike tracker (Hari 2-5)

### Task 3: Model domain, TrackerConfig, dan parser chord_data

**Files:**
- Create: `android/app/src/main/java/com/chordin/app/vision/TrackerConfig.kt`, `.../domain/ChordTarget.kt`, `.../data/remote/dto/ChordDataDto.kt`
- Test: `android/app/src/test/java/com/chordin/app/domain/ChordDataParsingTest.kt`

**Interfaces:**
- Produces:
  - `enum class FingerId(val id: Int, val landmark: Int) { INDEX(1, 8), MIDDLE(2, 12), RING(3, 16), PINKY(4, 20) }`
  - `data class FingerTarget(val finger: FingerId, val string: Int, val fret: Int)`
  - `data class ChordTarget(val slug: String, val name: String, val fingers: List<FingerTarget>)`
  - `@Serializable data class ChordDataDto(val schemaVersion: Int, val strings: List<StringDto>, val barre: BarreDto? = null)` dengan `StringDto(string: Int, state: String, fret: Int? = null, fingerId: Int? = null)`, `BarreDto(fret, fromString, toString, fingerId)`; nama JSON snake_case lewat `@SerialName`
  - `fun ChordDataDto.toTarget(slug: String, name: String): ChordTarget`
  - `object TrackerConfig` dengan empat konstanta di Global Constraints.

- [ ] **Step 1: Tes gagal.** `ChordDataParsingTest`: `c major json parses into three finger targets` memakai JSON C Major dari PRD (x32010) dan menegaskan `target.fingers == listOf(FingerTarget(INDEX, 2, 1), FingerTarget(MIDDLE, 4, 2), FingerTarget(RING, 5, 3))` (urut `finger.id` naik); `muted and open strings produce no finger targets` menegaskan `fingers.none { it.string == 6 || it.string == 3 || it.string == 1 }`.
- [ ] **Step 2: Jalankan** tes. Expected: FAIL (kelas belum ada).
- [ ] **Step 3: Implementasi** semua tipe di atas. `toTarget` mengambil senar `state == "fretted"` dan memetakan `finger_id` ke `FingerId`, diurutkan menurut `finger.id`.
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Commit** `feat(vision): add chord target model and chord_data parser`.

### Task 4: Homografi dan FretboardMapper

**Files:**
- Create: `.../vision/Point2.kt` (berisi `Point2`, `FretPoint`, `Calibration`), `.../vision/FretGeometry.kt`, `.../vision/Homography.kt`, `.../vision/FretboardMapper.kt`
- Test: `.../vision/FretGeometryTest.kt`, `.../vision/FretboardMapperTest.kt`

**Interfaces:**
- Produces:
  - `data class Point2(val x: Float, val y: Float)`, `data class FretPoint(val u: Float, val v: Float)`
  - `data class Calibration(val nutString6: Point2, val nutString1: Point2, val fret5String6: Point2, val fret5String1: Point2)`
  - `object FretGeometry { fun boundary(n: Int): Float; fun stringV(string: Int): Float }`
  - `class FretboardMapper private constructor(...) { fun toFretboard(p: Point2): FretPoint; companion object { fun create(c: Calibration): FretboardMapper? } }` (null bila kalibrasi degenerat). Pemetaan: nutString6→(0,0), nutString1→(0,1), fret5String6→(1,0), fret5String1→(1,1).

- [ ] **Step 1: Tes gagal untuk geometri.** `FretGeometryTest`: `boundary(0)` = 0; `boundary(1..5)` = 0.224, 0.435, 0.634, 0.822, 1.0 (toleransi 1e-3); `stringV(6)` = 0, `stringV(1)` = 1, `stringV(5)` = 0.2.
- [ ] **Step 2: Tes gagal untuk mapper.** `FretboardMapperTest` dengan `square = Calibration(Point2(100,100), Point2(100,350), Point2(500,100), Point2(500,350))`:

```kotlin
@Test fun `axis aligned quad maps linearly`() {
    val p = FretboardMapper.create(square)!!.toFretboard(Point2(300f, 225f))
    assertEquals(0.5f, p.u, 1e-3f); assertEquals(0.5f, p.v, 1e-3f)
}
@Test fun `perspective quad maps diagonal intersection to center`() {
    val trap = Calibration(Point2(150f,120f), Point2(150f,300f), Point2(500f,60f), Point2(500f,360f))
    val p = FretboardMapper.create(trap)!!.toFretboard(Point2(281.25f, 210f))
    assertEquals(0.5f, p.u, 1e-3f); assertEquals(0.5f, p.v, 1e-3f)
}
@Test fun `corners map to unit square corners`() { /* tiap sudut `trap` -> (0,0),(0,1),(1,0),(1,1), toleransi 1e-3 */ }
@Test fun `identical points return null`() { assertNull(FretboardMapper.create(Calibration(P, P, P, P))) }
@Test fun `collinear points return null`() { /* keempat titik pada garis y = 100 */ }
```
- [ ] **Step 3: Jalankan** kedua kelas. Expected: FAIL.
- [ ] **Step 4: Implementasi** `Homography.fromQuad(src: List<Point2>, dst: List<Point2>): DoubleArray?` dengan eliminasi Gauss pada sistem 8x8 (pivot parsial), mengembalikan null bila pivot di bawah 1e-9. `FretboardMapper.create` memanggilnya dengan src = titik layar, dst = sudut persegi satuan, dan menerapkan transformasi `(x, y) → ((h0x+h1y+h2)/w, (h3x+h4y+h5)/w)`, `w = h6x+h7y+1`.
- [ ] **Step 5: Jalankan** tes. Expected: PASS.
- [ ] **Step 6: Commit** `feat(vision): add fretboard homography mapper`.

### Task 5: ChordEvaluator, TipSmoother, HoldDetector, TrackerEngine

**Files:**
- Create: `.../vision/ChordEvaluator.kt`, `.../vision/TipSmoother.kt`, `.../vision/HoldDetector.kt`, `.../vision/TrackerEngine.kt`, `.../vision/HandFrame.kt`
- Test: `.../vision/ChordEvaluatorTest.kt`, `.../vision/TipSmootherTest.kt`, `.../vision/HoldDetectorTest.kt`, `.../vision/TrackerEngineTest.kt`

**Interfaces:**
- Consumes: Task 3 (`ChordTarget`, `FingerId`, `TrackerConfig`), Task 4 (`FretPoint`, `FretGeometry`, `FretboardMapper`, `Point2`).
- Produces:
  - `enum class FingerStatus { CORRECT, WRONG, MISSING }`
  - `data class ChordEvaluation(val perFinger: Map<FingerId, FingerStatus>) { val allCorrect: Boolean }` (true bila `perFinger` tidak kosong dan semuanya CORRECT)
  - `object ChordEvaluator { fun evaluate(target: ChordTarget, tips: Map<FingerId, FretPoint?>): ChordEvaluation }`
  - `class TipSmoother(alpha: Float = TrackerConfig.EMA_ALPHA) { fun smooth(finger: FingerId, p: FretPoint?): FretPoint?; fun reset() }`
  - `class HoldDetector(holdFrames: Int = TrackerConfig.HOLD_FRAMES) { fun update(allCorrect: Boolean): Boolean; fun reset() }`
  - `data class HandFrame(val landmarks: List<Point2>)` (21 titik piksel overlay) dengan `fun tip(f: FingerId): Point2 = landmarks[f.landmark]`
  - `data class TrackerOutput(val evaluation: ChordEvaluation, val handVisible: Boolean, val perfect: Boolean, val tips: Map<FingerId, FretPoint?>)`
  - `class TrackerEngine(mapper: FretboardMapper, target: ChordTarget) { fun process(frame: HandFrame?): TrackerOutput; fun reset() }`

- [ ] **Step 1: Tes gagal evaluator.** Target fret 3 senar 5 (sel u [0.435, 0.634], v [0.1, 0.3], margin ±0.04 pada u dan ±0.04 pada v): `tip at cell center is CORRECT` (0.535, 0.2); `tip inside margin is CORRECT` (0.66, 0.2); `tip outside margin but on fretboard is WRONG` (0.70, 0.2); `tip beyond fretboard is MISSING` (1.2, 0.2); `null tip is MISSING`; `allCorrect false when one finger wrong`.
- [ ] **Step 2: Tes gagal smoother dan hold.** Smoother: langkah pertama (1,1) → (1,1); lalu (0,0) → (0.6, 0.6) (toleransi 1e-4); `null resets so next value passes through`. Hold: sembilan `update(true)` mengembalikan false lalu kesepuluh true; `update(false)` di tengah mengulang hitungan; setelah reset butuh sepuluh lagi.
- [ ] **Step 3: Tes gagal engine.** Mapper identitas (`Calibration((0,0),(0,1),(1,0),(1,1))`) dan target C Major. `perfect only on tenth consecutive correct frame` (frame benar: telunjuk (0.112, 0.8), tengah (0.329, 0.4), manis (0.535, 0.2)); `null frame mid-hold resets` (null di frame ke-6, lalu perfect baru pada frame ke-10 setelahnya dan `handVisible == false` pada frame null dengan semua jari MISSING); `single wrong frame resets hold` (satu jari digeser ke (0.9, 0.8) di frame ke-6).
- [ ] **Step 4: Jalankan** keempat kelas. Expected: FAIL.
- [ ] **Step 5: Implementasi.** Evaluator: sel = `[boundary(n-1), boundary(n)]` × `[stringV(s)-0.1, stringV(s)+0.1]`, diperlebar `CELL_MARGIN` × lebar/tinggi sel di tiap sisi; titik dengan u atau v di luar [0, 1] → MISSING. Engine: frame null → reset smoother dan hold, semua jari MISSING; frame ada → ambil tip tiap jari target, `mapper.toFretboard`, `smoother.smooth`, evaluasi, `hold.update(evaluation.allCorrect)`.
- [ ] **Step 6: Jalankan** tes. Expected: PASS.
- [ ] **Step 7: Commit** `feat(vision): add chord evaluator, smoothing, and hold detection`.

### Task 6: Kamera dan HandTracker

**Files:**
- Create: `.../vision/LandmarkProjector.kt`, `.../vision/HandTracker.kt`, `.../ui/learn/CameraPreview.kt`
- Test: `.../vision/LandmarkProjectorTest.kt`

**Interfaces:**
- Consumes: `HandFrame`, `Point2`, `TrackerConfig`.
- Produces:
  - `object LandmarkProjector { fun project(nx: Float, ny: Float, width: Float, height: Float, mirror: Boolean): Point2 }`
  - `class HandTracker(context: Context, onFrame: (HandFrame?) -> Unit) { fun analyze(image: ImageProxy, mirror: Boolean, boxWidth: Float, boxHeight: Float); fun close() }`
  - `@Composable fun CameraPreview(front: Boolean, onFrame: (HandFrame?) -> Unit, modifier: Modifier)`

- [ ] **Step 1: Tes gagal.** `LandmarkProjectorTest`: `project(0.25, 0.5, 300, 400, mirror=false)` = (75, 200); `mirror=true` = (225, 200).
- [ ] **Step 2: Jalankan.** Expected: FAIL. Lalu implementasi `project` (`x = (if (mirror) 1 - nx else nx) * width`, `y = ny * height`). Expected: PASS.
- [ ] **Step 3: Implementasi `HandTracker`.** Buat `HandLandmarker` dengan `RunningMode.LIVE_STREAM`, `numHands = 1`, `minHandDetectionConfidence = TrackerConfig.MIN_HAND_CONFIDENCE`; coba delegate GPU dan tangkap kegagalan untuk jatuh ke CPU (catat peringatan). `analyze` mengubah `ImageProxy` ke `MPImage`, memanggil `detectAsync` dengan `ImageProcessingOptions` berisi `rotationDegrees` dari `imageInfo`, dan menutup `ImageProxy`. Listener hasil memproyeksikan 21 landmark lewat `LandmarkProjector` lalu memanggil `onFrame(HandFrame)` atau `onFrame(null)` bila tidak ada tangan.
- [ ] **Step 4: Implementasi `CameraPreview`.** CameraX `Preview` + `ImageAnalysis` (`RGBA_8888`, `STRATEGY_KEEP_ONLY_LATEST`, executor satu thread) pada kamera depan, ditempatkan di `Box` berrasio 3:4 tanpa crop; lepas semua use case pada `DisposableEffect` saat keluar komposisi.
- [ ] **Step 5: Verifikasi di emulator** (AVD Manager, Advanced Settings, Camera Front: Webcam0). Panggil `CameraPreview` dari layar sementara dan catat di Logcat jumlah `onFrame` per detik. Expected: preview tampil dan `onFrame(HandFrame)` terpanggil saat tangan di depan webcam.
- [ ] **Step 6: Commit** `feat(vision): add camerax pipeline and mediapipe hand tracker`.

### Task 7: Layar spike tracker, kalibrasi, dan LandmarkRecorder

**Files:**
- Create: `.../ui/learn/SpikeTrackerScreen.kt`, `.../ui/learn/CalibrationOverlay.kt`, `.../ui/learn/HandOverlay.kt`, `.../vision/LandmarkRecorder.kt` (hanya di `src/debug`), `.../vision/RecordingFile.kt` (di `src/main` karena dipakai tes)
- Test: `.../vision/RecordingFileTest.kt`

**Interfaces:**
- Consumes: Task 4, 5, 6.
- Produces:
  - `@Serializable data class PointDto(val x: Float, val y: Float)` dan `@Serializable data class CalibrationDto(val nutString6: PointDto, val nutString1: PointDto, val fret5String6: PointDto, val fret5String1: PointDto)`
  - `@Serializable data class RecordingFile(val chordSlug: String, val label: String, val calibration: CalibrationDto, val frames: List<List<PointDto>?>)` (`label` bernilai `"correct"` atau `"wrong"`; frame null = tangan tidak ada)
  - `fun RecordingFile.toCalibration(): Calibration`, `fun RecordingFile.toFrames(): List<HandFrame?>`
  - `class LandmarkRecorder(dir: File) { fun start(chordSlug: String, label: String, calibration: Calibration); fun add(frame: HandFrame?); fun stop(): File }`

- [ ] **Step 1: Tes gagal.** `RecordingFileTest`: `serialize then parse round trips` (satu frame dengan 21 titik dan satu frame null kembali sama), `toCalibration maps four named points`.
- [ ] **Step 2: Jalankan.** Expected: FAIL. Implementasi `RecordingFile`, lalu jalankan lagi. Expected: PASS.
- [ ] **Step 3: Implementasi `CalibrationOverlay`.** Empat handle yang bisa diseret (label: Nut senar 6, Nut senar 1, Fret 5 senar 6, Fret 5 senar 1), garis fretboard digambar langsung antar handle, status `Calibration?` naik ke pemanggil lewat `onChange`; kembali null bila `FretboardMapper.create` null.
- [ ] **Step 3b: Implementasi `HandOverlay`.** Canvas menggambar 21 landmark dan, untuk jari target, status berwarna (hijau, merah, abu-abu) dengan ikon dan teks.
- [ ] **Step 4: Rakit `SpikeTrackerScreen`** (hanya build debug): pilih chord dari 8 chord dasar yang di-hardcode (`ChordTarget` dibuat dari konstanta), kalibrasi, tombol Mulai (aktif bila `Calibration` valid), `TrackerEngine` menerima frame, overlay dan teks `"Perfect!"` saat `perfect`. Tombol Rekam memanggil `LandmarkRecorder` ke `getExternalFilesDir("recordings")`.
- [ ] **Step 5: Verifikasi manual di emulator.** Kalibrasi, pilih C Major, tahan posisi benar di depan webcam. Expected: status jari berubah, `"Perfect!"` muncul setelah sekitar 10 frame, berkas rekaman tercipta.
- [ ] **Step 6: Commit** `feat(vision): add spike tracker screen, calibration, and landmark recorder`.

### Task 8: Validasi akurasi M1 (gerbang)

**Files:**
- Create: `android/app/src/test/java/com/chordin/app/vision/ReplayAccuracyTest.kt`, `android/app/src/test/resources/recordings/` (berkas rekaman), `docs/accuracy-m1.md`

**Interfaces:**
- Consumes: Task 3, 5, 7 (`RecordingFile`, `TrackerEngine`, `ChordTarget`).
- Produces: `docs/accuracy-m1.md` berisi tabel per chord: klip benar, klip salah, benar-terdeteksi (%), salah-terdeteksi-benar (%), keputusan go atau no-go.

- [ ] **Step 1: Rekam dataset.** Untuk 8 chord dasar (C, G, D, A, E, Am, Em, Dm): 10 klip posisi benar dan 10 klip dengan satu jari sengaja bergeser satu fret atau satu senar, dua kondisi cahaya (terang, redup). Salin berkas dari `recordings/` perangkat ke `src/test/resources/recordings/`.
- [ ] **Step 2: Tulis tes replay.** `ReplayAccuracyTest` memuat semua berkas, menjalankan `TrackerEngine` per klip, dan menghitung apakah `perfect` pernah true. Tes di-`assumeTrue` bila direktori kosong. Tes mencetak tabel ke stdout dan menegaskan `correctRate >= 0.80` dan `falsePositiveRate <= 0.10` untuk total 8 chord.
- [ ] **Step 3: Jalankan** `./gradlew :app:testDebugUnitTest --tests "com.chordin.app.vision.ReplayAccuracyTest"`. Bila di bawah target, setel `TrackerConfig` (hanya konstanta di file itu) lalu jalankan ulang; chord yang tetap gagal ditandai tidak dilacak di seeder (Task 10) dan dicatat.
- [ ] **Step 4: Tulis `docs/accuracy-m1.md`** dengan hasil akhir dan keputusan. **Gerbang:** bila target total tidak tercapai setelah penyetelan, hentikan dan bawa hasil ke pengguna sebelum Task 9; jangan lanjut membangun fitur lain.
- [ ] **Step 5: Commit** `test(vision): add replay accuracy harness and m1 results`.

---

## M2 Backend (Hari 6-8)

### Task 9: Migrasi dan model

**Files:**
- Create: `backend/database/migrations/*_add_premium_to_users_table.php`, `*_create_chords_table.php`, `*_create_songs_table.php`, `*_create_song_chords_table.php`, `backend/app/Models/Chord.php`, `Song.php`, `SongChord.php`, `backend/database/factories/ChordFactory.php`, `SongFactory.php`
- Modify: `backend/app/Models/User.php`
- Test: `backend/tests/Feature/SchemaTest.php`

**Interfaces:**
- Produces: kolom dan relasi sesuai bagian Model data PRD tanpa `song_requests`: `users.is_premium` (bool, default false), `users.premium_activated_at` (nullable); `chords(slug unik, name, difficulty enum basic|intermediate, is_trackable, chord_data json)`; `songs(title, artist, popularity_rank unik, is_premium, capo default 0, tablature nullable)`; `song_chords(song_id, chord_id, position, variant enum simple|original, label nullable)` dengan unik (`song_id`, `variant`, `position`). Model: `Song::chords()` (hasMany `SongChord`), `SongChord::chord()` (belongsTo).

- [ ] **Step 1: Tes gagal.** `SchemaTest`: `user defaults to non premium` (`User::factory()->create()->is_premium === false`); `song chords enforce unique position per variant` (dua baris `song_id`, `variant`, `position` sama melempar `QueryException`); `chord_data casts to array`.
- [ ] **Step 2: Jalankan** `./vendor/bin/pest --filter SchemaTest`. Expected: FAIL.
- [ ] **Step 3: Implementasi** migrasi, model (`$casts` untuk `chord_data` array, `is_premium` bool), dan factory.
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Commit** `feat(backend): add chord, song, and premium schema`.

### Task 10: Aturan ChordData dan seeder

**Files:**
- Create: `backend/app/Rules/ValidChordData.php`, `backend/database/seeders/ChordSeeder.php`, `SongSeeder.php`
- Modify: `backend/database/seeders/DatabaseSeeder.php`
- Test: `backend/tests/Unit/ChordDataRuleTest.php`, `backend/tests/Feature/SeederTest.php`

**Interfaces:**
- Produces: `ValidChordData implements ValidationRule` (aturan validasi dari bagian Model data PRD); `ChordSeeder` mengisi 12 chord (tabel katalog PRD; `is_trackable=false` untuk F dan Bm serta chord tambahan varian original); `SongSeeder` mengisi 30 lagu `popularity_rank` 1-30 (20 free, 10 premium), minimal 10 lagu dengan `song_chords` (lagu free varian `simple`, lagu premium varian `original`).

- [ ] **Step 1: Tes gagal rule.** `ChordDataRuleTest`: `accepts c major`; menolak: senar duplikat, jumlah senar bukan 6, `fret` 0 atau 6 pada senar fretted, `finger_id` 5, `finger_id` dipakai dua kali tanpa barre, `barre` tidak null (dipakai untuk chord F) dengan `is_trackable` true (dicek pada tingkat seeder di tes berikut).
- [ ] **Step 2: Tes gagal seeder.** `SeederTest`: `seeds twelve valid chords` (12 baris, tiap `chord_data` lolos `ValidChordData`, `is_trackable` false untuk `f` dan `bm`, true untuk `c`); `seeds thirty songs with ranks one to thirty`; `at least ten songs have progressions`; `no barre chord is trackable`.
- [ ] **Step 3: Jalankan** kedua berkas. Expected: FAIL.
- [ ] **Step 4: Implementasi** rule dan seeder. `chord_data` tiap chord ditulis dari fingering di tabel katalog PRD; nomor jari mengikuti fingering umum (telunjuk, tengah, manis).
- [ ] **Step 5: Jalankan** tes dan `php artisan migrate:fresh --seed`. Expected: PASS dan seed tanpa error.
- [ ] **Step 6: Commit** `feat(backend): add chord_data rule and seeders`.

### Task 11: Endpoint autentikasi dan envelope error

**Files:**
- Create: `backend/app/Http/Controllers/Api/V1/AuthController.php`, `MeController.php`, `backend/app/Http/Resources/UserResource.php`, `backend/app/Exceptions/ApiException.php` (opsional), `backend/tests/Feature/AuthTest.php`
- Modify: `backend/routes/api.php`, `backend/bootstrap/app.php`

**Interfaces:**
- Produces: `POST /api/v1/auth/register`, `POST /auth/login`, `POST /auth/logout`, `GET /me`. `UserResource`: `id`, `name`, `email`, `is_premium`. Register dan login: `{"data": {"user": {...}, "token": "..."}}`. Penangan exception di `bootstrap/app.php` memetakan `ValidationException` → 422 `VALIDATION_ERROR`, `AuthenticationException` → 401 `UNAUTHENTICATED`, `ThrottleRequestsException` → 429 `TOO_MANY_REQUESTS`, `NotFoundHttpException`/`ModelNotFoundException` → 404 `NOT_FOUND`, semuanya berbentuk `{message, code, errors?}` untuk rute `api/*`.

- [ ] **Step 1: Tes gagal** (`AuthTest`): `register returns 201 with token and non premium user`; `register rejects password shorter than 8` (422, `errors.password`); `register rejects duplicate email regardless of case` (daftar `a@x.com`, lalu `A@X.com` → 422 `VALIDATION_ERROR`, `errors.email`; tidak 500); `login with wrong password returns 401 INVALID_CREDENTIALS`; `sixth login attempt in a minute returns 429 TOO_MANY_REQUESTS`; `me without token returns 401 UNAUTHENTICATED`; `me returns id name email is_premium`; `logout returns 204 and revokes token` (panggil `$this->app['auth']->forgetGuards()` sebelum `GET /me` kedua → 401); `token expires after 30 days` (`$this->travel(31)->days()` lalu `GET /me` → 401).
- [ ] **Step 2: Jalankan** `./vendor/bin/pest --filter AuthTest`. Expected: FAIL.
- [ ] **Step 3: Implementasi.** Email dinormalisasi `strtolower` sebelum validasi dan penyimpanan (`prepareForValidation`); `unique:users,email`. Login memakai `Auth::attempt`-setara dan melempar 401 `INVALID_CREDENTIALS`; rute login memakai `throttle:5,1`. Token dibuat `createToken('mobile')->plainTextToken`.
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Commit** `feat(backend): add auth endpoints and api error envelope`.

### Task 12: Endpoint lagu dan chord

**Files:**
- Create: `backend/app/Http/Controllers/Api/V1/SongController.php`, `ChordController.php`, `backend/app/Http/Resources/SongResource.php`, `SongDetailResource.php`, `ChordResource.php`, `backend/tests/Feature/SongsTest.php`, `ChordsTest.php`
- Modify: `backend/routes/api.php`

**Interfaces:**
- Produces:
  - `GET /songs?page&per_page` → item `id, title, artist, popularity_rank, is_premium, is_locked`; `meta: {current_page, last_page, per_page, total}`; urut `popularity_rank`. `per_page`: bukan angka atau di bawah 1 → 20; di atas 50 → 50.
  - `GET /songs/{id}` → `{id, title, artist, is_premium, capo, tablature, variant, chords: [{position, label, chord: {slug, name, is_trackable, chord_data}}]}`. Lagu free: varian `simple`. Lagu premium untuk user premium: varian `original`. Lagu premium untuk user non-premium: 403 `PREMIUM_REQUIRED`. Tidak ada: 404 `NOT_FOUND`. Lagu tanpa baris `song_chords`: 200 dengan `chords: []`.
  - `GET /chords?difficulty=` → daftar `{slug, name, difficulty, is_trackable, chord_data}`; `GET /chords/{slug}` → satu chord atau 404.

- [ ] **Step 1: Tes gagal** (`SongsTest`): `requires token`; `lists twenty songs by rank by default`; `per_page 30 returns thirty`; `per_page 100 is clamped to 50`; `per_page abc falls back to 20`; `is_locked true only for premium song and non premium user`; `free song detail returns simple chords in position order`; `premium song detail is 403 PREMIUM_REQUIRED for non premium user`; `premium song detail returns original variant and capo for premium user`; `unknown song is 404 NOT_FOUND`; `song without chords returns 200 with empty chords`. (`ChordsTest`): `lists twelve chords`; `difficulty basic filter returns eight`; `show by slug returns chord_data`; `unknown slug is 404`.
- [ ] **Step 2: Jalankan** kedua berkas. Expected: FAIL.
- [ ] **Step 3: Implementasi** controller dan resource. Entitlement di controller: `$song->is_premium && ! $request->user()->is_premium` → lempar respons 403 `PREMIUM_REQUIRED`. Pilih varian lewat kondisi yang sama.
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Commit** `feat(backend): add song and chord endpoints with premium gating`.

### Task 13: Subscription mock dan koleksi Postman

**Files:**
- Create: `backend/app/Http/Controllers/Api/V1/SubscriptionController.php`, `backend/tests/Feature/SubscriptionTest.php`, `docs/postman/chordin.postman_collection.json`
- Modify: `backend/routes/api.php`

**Interfaces:**
- Produces: `POST /subscription/mock-upgrade` dan `/mock-downgrade` (auth; 200 `{"data": {user}}`; 404 `NOT_FOUND` bila `config('chordin.mock_subscription')` false). Upgrade mengisi `premium_activated_at`; downgrade mengosongkannya.

- [ ] **Step 1: Tes gagal** (`SubscriptionTest`): `upgrade sets is_premium and activation time` (flag true); `downgrade clears premium`; `both return 404 when flag is off`; `requires token`.
- [ ] **Step 2: Jalankan** `./vendor/bin/pest --filter SubscriptionTest`. Expected: FAIL.
- [ ] **Step 3: Implementasi** controller dan rute.
- [ ] **Step 4: Jalankan** seluruh suite `./vendor/bin/pest`. Expected: semua PASS.
- [ ] **Step 5: Verifikasi di Postman.** Buat koleksi untuk setiap endpoint pada bagian API PRD (kecuali `PUT /me/password` dan `/song-requests`), jalankan terhadap `migrate:fresh --seed`, ekspor ke `docs/postman/chordin.postman_collection.json`. Expected: tiap request sesuai status pada PRD.
- [ ] **Step 6: Commit** `feat(backend): add mock subscription and postman collection`.

---

## M3 Android shell dan auth (Hari 9-11)

### Task 14: Lapisan jaringan dan sesi

**Files:**
- Create: `.../data/remote/ChordInApi.kt`, `.../data/remote/dto/*.kt` (envelope, user, song, chord), `.../data/remote/AppError.kt`, `.../data/remote/ApiResult.kt`, `.../data/remote/SafeApiCall.kt`, `.../data/remote/AuthInterceptor.kt`, `.../data/local/TokenStore.kt`, `.../data/local/EncryptedTokenStore.kt`, `.../data/SessionManager.kt`, `.../di/NetworkModule.kt`
- Test: `.../data/remote/SafeApiCallTest.kt`, `.../data/SessionManagerTest.kt`

**Interfaces:**
- Produces:
  - `sealed interface AppError { Unauthenticated; InvalidCredentials; PremiumRequired; NotFound; TooManyRequests; Network; Server; data class Validation(val fields: Map<String, List<String>>) }`
  - `sealed interface ApiResult<out T> { data class Success<T>(val value: T); data class Failure(val error: AppError) }`
  - `suspend fun <T> safeApiCall(sessionManager: SessionManager, block: suspend () -> T): ApiResult<T>` (memetakan `HttpException` berdasarkan status dan `code` body, `IOException` → `Network`; pada `Unauthenticated` memanggil `sessionManager.onUnauthenticated()`)
  - `interface TokenStore { suspend fun get(): String?; suspend fun save(token: String); suspend fun clear() }`
  - `class SessionManager(tokenStore: TokenStore) { val events: SharedFlow<SessionEvent>; suspend fun onUnauthenticated() }` dengan `SessionEvent.LoggedOut`
  - `interface ChordInApi` untuk endpoint P0: `register`, `login`, `logout`, `me`, `songs(page, perPage)`, `song(id)`, `chords(difficulty)`, `chord(slug)`, `mockUpgrade`.

- [ ] **Step 1: Tes gagal** (`SafeApiCallTest`, MockWebServer): `401 maps to Unauthenticated and clears token`; `401 INVALID_CREDENTIALS maps to InvalidCredentials without clearing token`; `403 PREMIUM_REQUIRED maps to PremiumRequired`; `422 maps to Validation with field messages`; `429 maps to TooManyRequests`; `500 maps to Server`; `connection failure maps to Network`. (`SessionManagerTest`): `onUnauthenticated clears token and emits LoggedOut`.
- [ ] **Step 2: Jalankan** kedua kelas. Expected: FAIL.
- [ ] **Step 3: Implementasi.** Cek status deprecation `androidx.security-crypto`; implementasi `EncryptedTokenStore` memakai pustaka itu bila masih layak, bila tidak DataStore dengan enkripsi Keystore. `AuthInterceptor` menambah header Bearer bila token ada. `NetworkModule` menyediakan OkHttp (timeout 10/15 detik), Retrofit dengan `BuildConfig.API_BASE_URL` dan kotlinx.serialization (`ignoreUnknownKeys = true`).
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Commit** `feat(android): add network layer, error mapping, and session manager`.

### Task 15: Alur autentikasi

**Files:**
- Create: `.../data/repo/AuthRepository.kt`, `.../data/repo/UserRepository.kt`, `.../data/repo/SessionRepository.kt`, `.../ui/auth/LoginViewModel.kt`, `RegisterViewModel.kt`, `LoginScreen.kt`, `RegisterScreen.kt`, `.../ui/SplashViewModel.kt`
- Test: `.../data/repo/SessionRepositoryTest.kt`, `.../ui/auth/AuthViewModelsTest.kt`

**Interfaces:**
- Consumes: Task 14 (`ChordInApi`, `TokenStore`, `ApiResult`, `AppError`).
- Produces:
  - `enum class StartDestination { Home, Login, Retry }`
  - `class SessionRepository { suspend fun resolveStart(): StartDestination }`: tanpa token → `Login`; token dan `me` sukses → `Home`; 401 → `Login` dan token terhapus; gagal jaringan → `Retry` dan token tetap.
  - `class AuthRepository { suspend fun login(email, password): ApiResult<User>; suspend fun register(name, email, password, confirmation): ApiResult<User>; suspend fun logout() }` (login dan register menyimpan token; `logout` menghapus token lokal meskipun panggilan gagal)
  - `data class User(val id: Long, val name: String, val email: String, val isPremium: Boolean)`
  - `class UserRepository { suspend fun me(): ApiResult<User> }`

- [ ] **Step 1: Tes gagal** (`SessionRepositoryTest`, fake `TokenStore` dan `ChordInApi`): empat kasus di atas. (`AuthViewModelsTest`): `login failure with validation errors exposes field errors`; `register with mismatched confirmation shows field error from api`; `successful login emits navigation to Home`; `logout clears token even when api call fails`.
- [ ] **Step 2: Jalankan.** Expected: FAIL.
- [ ] **Step 3: Implementasi** repository, ViewModel (StateFlow `UiState`), dan layar Compose Login/Register (error per field di bawah input).
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Commit** `feat(android): add auth flow with auto-login routing`.

### Task 16: Shell navigasi, tema, Profile, dan Subscribe

**Files:**
- Create: `.../ui/nav/AppNavHost.kt`, `.../ui/nav/NavGate.kt`, `.../data/local/ThemeRepository.kt`, `.../ui/theme/ThemeMode.kt`, `.../ui/profile/ProfileScreen.kt`, `ProfileViewModel.kt`, `.../ui/subscribe/SubscribeScreen.kt`, `SubscribeViewModel.kt`, `.../data/repo/SubscriptionRepository.kt`
- Modify: `.../MainActivity.kt`, `.../ui/theme/Theme.kt`
- Test: `.../ui/nav/NavGateTest.kt`, `.../data/local/ThemeRepositoryTest.kt`, `.../ui/subscribe/SubscribeViewModelTest.kt`

**Interfaces:**
- Produces:
  - `enum class ThemeMode { SYSTEM, LIGHT, DARK }`; `class ThemeRepository(dataStore: DataStore<Preferences>) { val mode: Flow<ThemeMode>; suspend fun set(mode: ThemeMode) }` (bawaan `SYSTEM`)
  - `object NavGate { fun showSubscribeEntry(isPremium: Boolean): Boolean; fun subscribeRoute(isPremium: Boolean, origin: String): String }` (premium: `showSubscribeEntry` false dan `subscribeRoute` kembali ke `"home"`)
  - `class SubscriptionRepository { suspend fun upgrade(): ApiResult<User> }` (memanggil `mockUpgrade` lalu `me`)
  - Rute: `login`, `register`, `home`, `library`, `profile`, `subscribe`, `learn/song/{id}`, `learn/chord/{slug}`.

- [ ] **Step 1: Tes gagal.** `NavGateTest`: `subscribe entry hidden for premium`, `subscribe route redirects premium user to home`. `ThemeRepositoryTest` (DataStore sementara di folder temp): `defaults to SYSTEM`, `persists LIGHT then DARK`. `SubscribeViewModelTest`: `upgrade success refreshes user and signals return`, `upgrade failure exposes error`.
- [ ] **Step 2: Jalankan.** Expected: FAIL.
- [ ] **Step 3: Implementasi.** `AppNavHost` dengan bottom nav (Home, Library, Profile), tujuan awal dari `SessionRepository.resolveStart()` (layar Retry dengan tombol coba lagi), dan kolektor `SessionManager.events` yang menavigasi ke `login` sambil membersihkan back stack. `Theme.kt` membaca `ThemeRepository.mode`. Profile: nama, email, status Free atau Premium, toggle tema Light/Dark, tombol Log Out; entri ke Subscribe hanya bila `NavGate.showSubscribeEntry`.
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Verifikasi manual di emulator.** Register, tutup aplikasi lalu buka lagi (langsung Home), ganti tema (langsung berubah dan bertahan), Subscribe lalu tombol hilang, Log Out kembali ke Login. Hentikan `php artisan serve` lalu buka aplikasi dengan token aktif. Expected: layar Retry, token tidak terhapus.
- [ ] **Step 6: Commit** `feat(android): add navigation shell, theme, profile, and subscribe`.

---

## M4 Lagu dan Chord Library (Hari 12-14)

### Task 17: Home dan daftar lagu

**Files:**
- Create: `.../data/repo/SongRepository.kt`, `.../ui/home/HomeViewModel.kt`, `.../ui/home/HomeScreen.kt`, `.../ui/home/SongTap.kt`
- Test: `.../ui/home/HomeViewModelTest.kt`, `.../ui/home/SongTapTest.kt`

**Interfaces:**
- Consumes: Task 14 (`ChordInApi.songs`), Task 15 (`User`).
- Produces:
  - `data class SongSummary(val id: Long, val title: String, val artist: String, val rank: Int, val isPremium: Boolean, val isLocked: Boolean)`
  - `class SongRepository { suspend fun page(perPage: Int = 30): ApiResult<List<SongSummary>> }`
  - `sealed interface HomeState { Loading; Content(songs); Error(error: AppError) }`
  - `object SongTap { fun destination(song: SongSummary): String }`: terkunci → `"subscribe"`; selain itu → `"learn/song/{id}"`.

- [ ] **Step 1: Tes gagal.** `HomeViewModelTest` (fake repo): `loads songs into Content ordered by rank`, `network failure exposes Error and retry reloads`. `SongTapTest`: `free song opens learn`, `locked premium song opens subscribe`, `unlocked premium song opens learn`.
- [ ] **Step 2: Jalankan.** Expected: FAIL.
- [ ] **Step 3: Implementasi** repository, ViewModel, dan `HomeScreen` (daftar dengan label Free/Premium dan ikon gembok untuk `isLocked`, status loading, error dengan tombol coba lagi).
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Commit** `feat(android): add home song list with premium labels`.

### Task 18: Chord Library dan diagram fretboard

**Files:**
- Create: `.../data/repo/ChordRepository.kt`, `.../ui/library/FretboardDiagramModel.kt`, `.../ui/library/FretboardDiagram.kt`, `.../ui/library/LibraryViewModel.kt`, `LibraryScreen.kt`, `ChordDetailScreen.kt`
- Test: `.../ui/library/FretboardDiagramModelTest.kt`, `.../ui/library/LibraryViewModelTest.kt`

**Interfaces:**
- Consumes: Task 3 (`ChordDataDto`, `ChordTarget`), Task 14.
- Produces:
  - `data class ChordSummary(val slug: String, val name: String, val difficulty: Difficulty, val isTrackable: Boolean, val data: ChordDataDto)` dengan `enum class Difficulty { BASIC, INTERMEDIATE }`
  - `class ChordRepository { suspend fun all(): ApiResult<List<ChordSummary>>; suspend fun bySlug(slug: String): ApiResult<ChordSummary> }`
  - `data class FretboardDiagramModel(val dots: List<Dot>, val muted: List<Int>, val open: List<Int>, val barre: BarreDto?)` dengan `Dot(string: Int, fret: Int, finger: Int)` dan `FretboardDiagramModel.from(data: ChordDataDto)`
  - `class LibraryViewModel { fun filter(d: Difficulty?) }` mengekspos daftar terfilter.

- [ ] **Step 1: Tes gagal.** `FretboardDiagramModelTest`: `c major yields dots (5,3,3) (4,2,2) (2,1,1), muted [6], open [3,1]`; `f major keeps barre info`. `LibraryViewModelTest`: `basic filter returns only basic chords`, `no filter returns all`.
- [ ] **Step 2: Jalankan.** Expected: FAIL.
- [ ] **Step 3: Implementasi.** `FretboardDiagram` composable menggambar senar, fret 1-5, titik berjari bernomor, tanda X (mute) dan O (open), dan garis barre. `LibraryScreen`: grid dengan chip filter Basic/Intermediate. `ChordDetailScreen`: diagram; tombol "Latihan dengan Kamera" hanya bila `isTrackable` (rute `learn/chord/{slug}`), selain itu keterangan bahwa latihan kamera belum tersedia untuk chord barre.
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Verifikasi manual di emulator.** Library menampilkan 12 chord, diagram C Major sesuai x32010, chord F tanpa tombol kamera.
- [ ] **Step 6: Commit** `feat(android): add chord library with fretboard diagrams`.

---

## M5 Belajar Chord penuh (Hari 15-17)

### Task 19: Sesi latihan dan izin kamera

**Files:**
- Create: `.../ui/learn/PracticeSession.kt`, `.../ui/learn/CameraPermissionState.kt`, `.../ui/learn/LearnLoader.kt`
- Test: `.../ui/learn/PracticeSessionTest.kt`, `.../ui/learn/CameraPermissionStateTest.kt`, `.../ui/learn/LearnLoaderTest.kt`

**Interfaces:**
- Consumes: Task 3 (`ChordTarget`), Task 12 API (`song(id)`, `chord(slug)`), Task 14, Task 18 (`ChordSummary`).
- Produces:
  - `class PracticeSession(chords: List<ChordSummary>) { val playable: List<ChordTarget>; val index: Int; val current: ChordTarget?; val isEmpty: Boolean; val isFinished: Boolean; fun advance(); fun skip() }`. `playable` hanya berisi chord `isTrackable`, urutan asli terjaga.
  - `enum class CameraPermissionState { Granted, NotRequested, Denied, PermanentlyDenied }` dengan `fun from(granted: Boolean, requestedBefore: Boolean, shouldShowRationale: Boolean): CameraPermissionState`
  - `class LearnLoader { suspend fun forSong(id: Long): ApiResult<PracticeSession>; suspend fun forChord(slug: String): ApiResult<PracticeSession> }`

- [ ] **Step 1: Tes gagal.** `PracticeSessionTest`: `non trackable chords are filtered out keeping order` (C, F, G → C, G); `song with only non trackable chords is empty`; `song with no chords is empty`; `advance past last chord marks finished`; `skip moves to next like advance`. `CameraPermissionStateTest`: `granted`; `never asked is NotRequested`; `denied with rationale is Denied`; `denied without rationale after asking is PermanentlyDenied`. `LearnLoaderTest`: `forSong maps api chords to session`, `forSong premium required surfaces PremiumRequired`, `forChord builds single chord session`.
- [ ] **Step 2: Jalankan.** Expected: FAIL.
- [ ] **Step 3: Implementasi** ketiga kelas.
- [ ] **Step 4: Jalankan** tes. Expected: PASS.
- [ ] **Step 5: Commit** `feat(android): add practice session and camera permission state`.

### Task 20: Layar Belajar Chord terintegrasi

**Files:**
- Create: `.../ui/learn/LearnViewModel.kt`, `.../ui/learn/LearnScreen.kt`, `.../ui/learn/PermissionPrompt.kt`, `.../ui/learn/TrackerMessages.kt`
- Modify: `.../ui/nav/AppNavHost.kt` (rute `learn/song/{id}` dan `learn/chord/{slug}`), hapus `SpikeTrackerScreen.kt` dari rute produksi (tetap di `src/debug` untuk perekaman)
- Test: `.../ui/learn/LearnViewModelTest.kt`

**Interfaces:**
- Consumes: Task 4, 5, 6, 7, 19.
- Produces:
  - `enum class LearnPhase { LoadingContent, ContentError, EmptyPlayable, NeedPermission, Calibrating, Running, Finished }`
  - `data class LearnUiState(val phase: LearnPhase, val calibration: Calibration?, val canStart: Boolean, val output: TrackerOutput?, val index: Int, val total: Int)`
  - `class LearnViewModel { fun onPermission(state: CameraPermissionState); fun onCalibrationChanged(c: Calibration?); fun start(); fun onFrame(frame: HandFrame?); fun skip(); fun repeat() }`
  - Konstanta di `TrackerMessages`: `NO_HAND = "Tangan tidak terlihat. Pastikan tangan dan cahaya cukup."`, `PERFECT = "Perfect!"`.

- [ ] **Step 1: Tes gagal** (`LearnViewModelTest`, `TrackerEngine` asli, sesi fake): `start is disabled until calibration is valid`; `degenerate calibration keeps start disabled` (titik berimpit → `onCalibrationChanged(null)` → `canStart` false); `perfect on tenth correct frame advances to next chord after advance`; `skip moves to next chord and resets hold`; `finishing last chord moves to Finished`; `empty playable session shows EmptyPlayable`; `no hand frame exposes handVisible false`.
- [ ] **Step 2: Jalankan.** Expected: FAIL.
- [ ] **Step 3: Implementasi ViewModel.** Pada `Running`, `onFrame` menyalurkan frame ke `TrackerEngine` chord saat ini; saat `perfect`, tampilkan `"Perfect!"` dan border hijau selama sekitar satu detik, lalu `PracticeSession.advance()` dan buat engine baru. Mode chord tunggal: tombol Ulangi (`repeat`) menggantikan lanjut.
- [ ] **Step 4: Implementasi `LearnScreen`** (portrait): `PermissionPrompt` untuk tiga keadaan izin (permanen ditolak → tombol ke pengaturan aplikasi), `CameraPreview` + `CalibrationOverlay` pada fase kalibrasi, `HandOverlay` + indikator posisi (misalnya 2/8) + tombol Lewati pada fase `Running`, layar selesai, pesan `EmptyPlayable` ("Lagu ini belum bisa dilatih dengan kamera."), dan tombol ganti kamera depan/belakang.
- [ ] **Step 5: Jalankan** tes. Expected: PASS.
- [ ] **Step 6: Verifikasi manual di emulator.** Dari Library buka C Major, beri izin, kalibrasi, tahan posisi benar. Expected: "Perfect!" muncul. Dari Home buka lagu free dengan beberapa chord. Expected: lanjut antar chord, layar selesai di akhir. Tolak izin dua kali. Expected: tombol ke pengaturan.
- [ ] **Step 7: Commit** `feat(android): integrate tracker into learn screen for songs and single chords`.

### Task 21: Validasi akurasi ulang M5 (gerbang)

**Files:**
- Modify: `docs/accuracy-m1.md` (tambah bagian M5), `android/app/src/test/resources/recordings/` (rekaman baru bila ada)

**Interfaces:**
- Consumes: Task 8 (`ReplayAccuracyTest`), Task 20.

- [ ] **Step 1: Rekam ulang** minimal 3 klip benar dan 3 klip salah per chord melalui layar produksi (build debug) pada kondisi nyata penggunaan, lalu salin ke `src/test/resources/recordings/`.
- [ ] **Step 2: Jalankan** `./gradlew :app:testDebugUnitTest --tests "com.chordin.app.vision.ReplayAccuracyTest"`. Expected: target total (benar-terdeteksi minimal 80%, salah-terdeteksi-benar maksimal 10%) tetap lolos.
- [ ] **Step 3: Tambahkan hasil** ke `docs/accuracy-m1.md` dan catat chord yang gagal. **Gerbang:** bila di bawah target, tandai chord bermasalah `is_trackable=false` di `ChordSeeder` atau setel `TrackerConfig`, lalu ulangi; bawa ke pengguna bila target total tidak tercapai.
- [ ] **Step 4: Commit** `test(vision): record m5 accuracy results`.

---

## M6 Polish dan demo (Hari 18-20)

### Task 22: Error state dan pesan

**Files:**
- Create: `.../ui/common/ErrorMessages.kt`, `.../ui/common/ErrorView.kt`
- Modify: `HomeScreen.kt`, `LibraryScreen.kt`, `LoginScreen.kt`, `RegisterScreen.kt`, `SubscribeScreen.kt`, `LearnScreen.kt`
- Test: `.../ui/common/ErrorMessagesTest.kt`

**Interfaces:**
- Produces: `object ErrorMessages { fun forError(error: AppError, debug: Boolean, baseUrl: String): String }`:
  - `Network` → pesan koneksi; bila `debug` true, tambahkan `baseUrl` di akhir
  - `Server` → pesan umum
  - `TooManyRequests` → `"Terlalu banyak percobaan, coba lagi sebentar."`
  - `PremiumRequired` → pesan bahwa konten khusus premium
  - `Unauthenticated` dan `InvalidCredentials` → pesan sesuai konteks login
  - `Validation` → tidak melewati fungsi ini (ditampilkan per field)
- `@Composable fun ErrorView(error: AppError, onRetry: () -> Unit)`.

- [ ] **Step 1: Tes gagal** (`ErrorMessagesTest`): `network error in debug includes base url`; `network error in release hides base url`; `too many requests uses fixed copy`; `server error uses generic message`.
- [ ] **Step 2: Jalankan.** Expected: FAIL.
- [ ] **Step 3: Implementasi** dan pasang `ErrorView` di tiap layar yang memuat data, serta penanganan `PremiumRequired` yang membuka Subscribe.
- [ ] **Step 4: Jalankan** seluruh tes unit `./gradlew :app:testDebugUnitTest`. Expected: semua PASS.
- [ ] **Step 5: Commit** `feat(android): add consistent error messages and error view`.

### Task 23: Dokumentasi, daftar periksa manual, dan demo

**Files:**
- Create: `docs/SETUP.md`, `docs/MANUAL-CHECKLIST.md`, `README.md`

**Interfaces:**
- Consumes: seluruh task sebelumnya.

- [ ] **Step 1: Tulis `docs/SETUP.md`** dengan langkah dari bagian Setup lingkungan lokal PRD: Laragon, `.env`, `migrate --seed`, `serve --host=0.0.0.0 --port=8000`, `local.properties`, emulator dengan webcam, 10.0.2.2, jalur HP fisik (`adb reverse` dan WiFi), dan firewall.
- [ ] **Step 2: Tulis `docs/MANUAL-CHECKLIST.md`**: izin kamera (ditolak, ditolak permanen, diberikan), aplikasi ke background lalu kembali saat latihan (kamera terlepas dan menyala lagi), putus jaringan saat login, token kedaluwarsa (ubah `expires_at` di HeidiSQL lalu buka aplikasi), user premium vs non-premium di Home, dan seluruh acceptance criteria P0 (F1-F6) sebagai kotak centang.
- [ ] **Step 3: Jalankan seluruh suite** dari awal: `cd backend && php artisan migrate:fresh --seed && ./vendor/bin/pest` dan `cd android && ./gradlew :app:testDebugUnitTest :app:assembleDebug`. Expected: semua PASS dan BUILD SUCCESSFUL.
- [ ] **Step 4: Jalankan demo end-to-end** di emulator mengikuti daftar periksa, centang tiap butir.
- [ ] **Step 5: Commit** `docs: add setup guide, manual checklist, and readme`.

---

## P1 Lirik + chord dan Ngulik (bila ada sisa waktu)

**Goal:** Lembar lirik dengan chord di atas suku kata untuk semua user pada lagu yang boleh mereka buka, dan ngulik chord (ganti per nama chord, pribadi, bisa direset) khusus Premium yang ikut dipakai mode latihan.

**Spec:** `docs/superpowers/specs/2026-12-05-premium-lyrics-ngulik-design.md` (PRD F8). Prasyarat: P0 selesai (Task 22) dan gate M5 sudah diputuskan; Task 27-29 memodifikasi kode Task 14, 16, 17, 19, dan 20.

**Global Constraints (tambahan untuk Task 24-29):**
- Nama chord pengganti: wajib, maksimal 16 karakter, pola `^[A-G](#|b)?[A-Za-z0-9#b+()/°ø-]{0,14}$`; sama persis di server (Form Request) dan Android (`ChordNameRule`).
- Override per (user, lagu, chord asli); berlaku untuk semua kemunculan chord asli di `chords` dan `lyrics`; diterapkan hanya saat user sedang premium; tersimpan saat user turun ke Free.
- Pencocokan katalog: `replacement_name` sama dengan `chords.name` tanpa membedakan huruf besar/kecil → pakai chord katalog; selain itu `slug` dan `chord_data` null, `is_trackable` false.
- `char_offset` = indeks code point Unicode (`mb_strlen`); Android mengonversi dengan `String.offsetByCodePoints`.
- Konten lirik hanya public domain (sumber dan tahun dicatat di seeder) atau ditandai `// Lirik buatan sendiri`.
- Copy UI: `"Kembalikan ke %s"`, `"Kembalikan semua chord asli"`, `"Tidak bisa latihan kamera"`, `"Ngulik chord"` (benefit Subscribe).
- Gerbang premium endpoint ngulik lewat middleware `EnsureUserIsPremium`; respons 204 memakai `response()->noContent()` seperti `logout`.

**Review Focus (Task 24-29):**
1. Lirik dengan karakter di luar BMP (emoji) tidak menggeser chord: offset code point dikonversi benar (Task 28).
2. User yang turun ke Free tidak lagi melihat hasil ngulik, tetapi datanya kembali saat upgrade (Task 25).
3. Hasil ngulik satu user tidak pernah bocor ke user lain (Task 25 dan 26).
4. Input pengganti aneh (`<script>`, `H7`, 17 karakter, string kosong) ditolak 422, bukan disimpan (Task 26 dan 27).
5. Chord hasil ngulik tanpa `chord_data` di mode latihan dilewati, tidak crash (Task 27).

### Task 24: Migration, model, dan seeder lirik

**Files:**
- Create: `backend/database/migrations/2026_12_05_100001_create_song_lyric_lines_table.php`, `..._100002_create_song_lyric_chords_table.php`, `..._100003_create_user_chord_overrides_table.php`, `backend/app/Models/SongLyricLine.php`, `SongLyricChord.php`, `UserChordOverride.php`, `backend/database/seeders/Data/LyricCatalog.php`
- Modify: `backend/app/Models/Song.php` (relasi `lyricLines()`), `backend/database/seeders/SongSeeder.php`, `backend/database/seeders/Data/SongCatalog.php`, `backend/tests/Feature/SeederTest.php` (jumlah lagu 35, 23 free, 12 premium)
- Test: `backend/tests/Feature/LyricSeederTest.php`

**Interfaces:**
- Produces: tabel sesuai PRD Model data (P1); `Song::lyricLines(): HasMany` urut `line_no`; `SongLyricLine::chords(): HasMany` urut `char_offset` dengan relasi `chord`; `UserChordOverride` (`$fillable`: `replacement_name`, `replacement_chord_id`; relasi `originalChord`, `replacementChord`); `LyricCatalog::all(): array<int, list<array{section: ?string, text: string, chords: array<int, string>}>>` (rank → baris; `chords` = offset → slug); `LyricCatalog::validate(array $lines, array $progressionSlugs): void` melempar `InvalidArgumentException` (setiap chord lirik wajib ada di progresi latihan lagu itu, agar Latih melatih chord yang sama dengan lembar lirik).

- [ ] **Step 1: Tes gagal** (`LyricSeederTest`, `RefreshDatabase` + seed): `seeds five lyric songs ranked 31 to 35, three free and two premium`; `every lyric song also has a practice progression`; `line numbers are contiguous from 1 per song`; `every lyric chord offset is within its line text unless the line is empty`; `every lyric chord appears in the song progression of its variant`; `validate rejects offset beyond text`; `validate rejects chord not in the song progression`; `duplicate override for same user song and original chord violates unique key` (insert kedua melempar `QueryException`). Ubah `SeederTest` ke 35 lagu (23 free, 12 premium).
- [ ] **Step 2: Jalankan** `vendor\bin\pest --filter "LyricSeederTest|SeederTest"`. Expected: FAIL.
- [ ] **Step 3: Implementasi** migration (FK cascade sesuai PRD, index `chord_id`), model, `LyricCatalog` (lima lagu, chord dari katalog, sumber lirik di komentar), dan `SongSeeder` yang memanggil `LyricCatalog::validate` sebelum insert.
- [ ] **Step 4: Jalankan** tes yang sama lalu `vendor\bin\pest` dan `php artisan migrate:fresh --seed`. Expected: PASS, seed tanpa error.
- [ ] **Step 5: Commit** `feat(backend): add lyric and chord override schema with demo lyrics`.

### Task 25: Lirik dan override di endpoint lagu

**Files:**
- Create: `backend/app/Services/Songs/ResolvedChord.php`, `backend/app/Services/Songs/ChordOverrideMap.php`
- Modify: `backend/app/Services/Songs/SongService.php`, `backend/app/Http/Resources/SongDetailResource.php`, `backend/app/Http/Resources/SongResource.php`
- Test: `backend/tests/Feature/SongLyricsTest.php`

**Interfaces:**
- Consumes: Task 24 (model dan relasi), Task 12 (`SongService::detailFor`, `isLockedFor`).
- Produces:
  - `final class ResolvedChord { public function __construct(public readonly Chord $original, public readonly string $name, public readonly ?Chord $replacement, public readonly bool $isOverridden) {} public function toArray(): array }` dengan bentuk `{chord: {slug, name, is_trackable, chord_data}, original: {slug, name}, is_overridden}` (tanpa override: `chord` = chord asli).
  - `final class ChordOverrideMap { public static function for(User $user, Song $song): self; public function resolve(Chord $original): ResolvedChord }` (kosong bila user tidak premium; satu query per lagu).
  - `GET /songs` item + `has_lyrics` (lewat `withExists('lyricLines')`); `GET /songs/{id}` + `lyrics` (null atau daftar `{line_no, section, text, chords: [{char_offset, ...ResolvedChord}]}`), dan setiap item `chords` memakai bentuk `ResolvedChord` ditambah `position` dan `label`.

- [ ] **Step 1: Tes gagal** (`SongLyricsTest`): `song list items include has_lyrics`; `song list query count does not grow with page size` (jumlah query `per_page=5` sama dengan `per_page=30`); `song without lyrics returns lyrics null`; `free lyric song returns lines in order with chord offsets for free user`; `premium lyric song is 403 PREMIUM_REQUIRED for free user`; `override replaces every occurrence in lyrics and chords` (F → `Fmaj7`: semua kemunculan `name` `Fmaj7`, `original.slug` `f`, `is_overridden` true, `chord.slug` null, `chord_data` null, `is_trackable` false); `override matching catalog name uses catalog chord` (`am` → `chord.slug` `am`, `is_trackable` true); `overrides of another user are not applied`; `overrides are ignored after downgrade and return after upgrade`.
- [ ] **Step 2: Jalankan** `vendor\bin\pest --filter SongLyricsTest`. Expected: FAIL. Juga pastikan `SongsTest` (Task 12) masih dijalankan di Step 4 karena bentuk `chords` berubah; perbarui asersinya ke `chord.slug` dan `original`.
- [ ] **Step 3: Implementasi** `ResolvedChord`, `ChordOverrideMap`, eager load lirik di `SongService::detailFor` (`lyricLines.chords.chord`), dan pemetaan di kedua Resource.
- [ ] **Step 4: Jalankan** `vendor\bin\pest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(backend): return lyrics and resolved chord overrides in song detail`.

### Task 26: Endpoint ngulik dan middleware Premium

**Files:**
- Create: `backend/app/Http/Middleware/EnsureUserIsPremium.php`, `backend/app/Http/Requests/Api/V1/SaveChordOverrideRequest.php`, `backend/app/Services/Songs/ChordOverrideService.php`, `backend/app/Http/Controllers/Api/V1/ChordOverrideController.php`
- Modify: `backend/routes/api.php`, `docs/postman/chordin.postman_collection.json` (tiga request baru)
- Test: `backend/tests/Feature/ChordOverridesTest.php`

**Interfaces:**
- Consumes: Task 25 (`ChordOverrideMap`, `ResolvedChord`), `ApiException::premiumRequired()`, `ApiException` NOT_FOUND.
- Produces:
  - Rute (dalam grup `auth:sanctum` + `EnsureUserIsPremium`): `PUT songs/{song}/chord-overrides/{chord:slug}`, `DELETE songs/{song}/chord-overrides/{chord:slug}`, `DELETE songs/{song}/chord-overrides`.
  - `ChordOverrideService { public function save(User $user, Song $song, Chord $original, string $replacement): ResolvedChord; public function reset(User $user, Song $song, Chord $original): void; public function resetAll(User $user, Song $song): void }`. `save` dan `reset` melempar 404 `NOT_FOUND` bila chord asli tidak muncul di progresi varian lagu maupun liriknya; `save` dengan nama sama dengan chord asli (tanpa membedakan huruf) menghapus override dan mengembalikan chord asli.
  - PUT 200 `{"data": ResolvedChord}`; DELETE 204.

- [ ] **Step 1: Tes gagal** (`ChordOverridesTest`): `requires token`; `free user gets 403 PREMIUM_REQUIRED on save, reset and reset all`; `premium user saves override and song detail reflects it`; `saving again updates the same row`; `catalog match is case insensitive` (`AM` → chord `am`); `invalid replacement is 422 VALIDATION_ERROR` dengan dataset `''`, `'H7'`, `'asdf'`, `str_repeat('C', 17)`, `'Am<script>'`; `chord not used in song is 404 NOT_FOUND`; `unknown chord slug is 404`; `replacement equal to original removes override`; `reset one restores original and is idempotent` (dua kali 204); `reset all removes only this users overrides for this song` (override user lain dan lagu lain tetap ada).
- [ ] **Step 2: Jalankan** `vendor\bin\pest --filter ChordOverridesTest`. Expected: FAIL.
- [ ] **Step 3: Implementasi** middleware, Form Request (aturan `required|string|max:16|regex:` sesuai Global Constraints), Service, controller tipis, rute, dan tiga request Postman.
- [ ] **Step 4: Jalankan** `vendor\bin\pest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(backend): add premium chord override endpoints`.

### Task 27: Data layer Android lirik dan ngulik

**Files:**
- Create: `.../domain/SongSheet.kt`, `.../domain/ChordNameRule.kt`
- Modify: `.../data/remote/dto/` (DTO detail lagu dan item daftar lagu), `.../data/remote/ChordInApi.kt`, `.../data/repo/SongRepository.kt`, `.../ui/learn/LearnLoader.kt`
- Test: `.../data/remote/SongDetailParsingTest.kt`, `.../data/repo/SongRepositoryTest.kt`, `.../domain/ChordNameRuleTest.kt`, `.../ui/learn/LearnLoaderTest.kt` (tambah kasus)

**Interfaces:**
- Consumes: Task 14 (`safeApiCall`, `ApiResult`, `AppError`), Task 17 (`SongSummary`, `SongRepository`), Task 19 (`LearnLoader`, `PracticeSession`, `ChordSummary`), API Task 25-26.
- Produces:
  - `data class ResolvedChord(val originalSlug: String, val originalName: String, val name: String, val slug: String?, val isTrackable: Boolean, val isOverridden: Boolean, val data: ChordDataDto?)`
  - `data class SheetChord(val charOffset: Int, val chord: ResolvedChord)`; `data class SheetLine(val lineNo: Int, val section: String?, val text: String, val chords: List<SheetChord>)`
  - `data class SongSheet(val id: Long, val title: String, val artist: String, val capo: Int, val isPremium: Boolean, val lines: List<SheetLine>?)` (`lines` null = tanpa lirik)
  - `SongSummary` + `val hasLyrics: Boolean`
  - `SongRepository`: `suspend fun sheet(id: Long): ApiResult<SongSheet>`, `suspend fun saveOverride(songId: Long, originalSlug: String, replacement: String): ApiResult<SongSheet>`, `suspend fun resetOverride(songId: Long, originalSlug: String): ApiResult<SongSheet>`, `suspend fun resetAllOverrides(songId: Long): ApiResult<SongSheet>` (tiga terakhir memuat ulang `sheet` setelah sukses)
  - `object ChordNameRule { const val MAX_LENGTH = 16; fun isValid(name: String): Boolean }`
  - `LearnLoader.forSong` membuang chord dengan `chord_data` null sebelum membentuk `ChordSummary`, urutan sisanya terjaga.

- [ ] **Step 1: Tes gagal.** `SongDetailParsingTest`: `parses lyrics lines with section text and chord offsets`; `lyrics null parses as no lines`; `overridden chord without chord data parses as non trackable with original name`. `SongRepositoryTest` (MockWebServer): `saveOverride sends PUT to original slug with replacement then reloads sheet`; `resetAllOverrides sends DELETE then reloads sheet`; `403 maps to PremiumRequired`. `ChordNameRuleTest`: valid `C`, `F#m`, `Bbmaj7`, `Fmaj7`, `G/B`, `Dsus2`, `Cadd9`; invalid `''`, `H7`, `asdf`, `Am<script>`, 17 karakter. `LearnLoaderTest`: `forSong drops chords without chord data keeping order` (C, Fmaj7 tanpa data, G → C, G).
- [ ] **Step 2: Jalankan** `gradlew.bat :app:testDebugUnitTest --tests "com.chordin.app.*"` untuk kelas di atas. Expected: FAIL.
- [ ] **Step 3: Implementasi** DTO (`slug` dan `chord_data` nullable), tiga endpoint `ChordInApi`, metode repository, `ChordNameRule`, dan filter di `LearnLoader`.
- [ ] **Step 4: Jalankan** `gradlew.bat :app:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(android): add lyric sheet and chord override data layer`.

### Task 28: Layar Lembar lirik

**Files:**
- Create: `.../ui/song/SongSheetScreen.kt`, `.../ui/song/SongSheetViewModel.kt`, `.../ui/song/ChordLineLayout.kt`
- Modify: `.../ui/home/SongTap.kt`, `.../ui/nav/AppNavHost.kt` (rute `song/{id}/sheet`)
- Test: `.../ui/song/ChordLineLayoutTest.kt`, `.../ui/song/SongSheetViewModelTest.kt`, `.../ui/home/SongTapTest.kt` (tambah kasus)

**Interfaces:**
- Consumes: Task 27 (`SongSheet`, `SongRepository.sheet`, `SongSummary.hasLyrics`), Task 16 (rute `subscribe`), Task 20 (rute `learn/song/{id}`), `docs/design/DESIGN.md`.
- Produces:
  - `object ChordLineLayout { fun utf16Index(text: String, codePointOffset: Int): Int; fun place(starts: List<Float>, widths: List<Float>, minGap: Float): List<Float> }` (`utf16Index` dijepit ke `text.length`; `place` menjaga urutan dan menggeser chord yang bertumpuk ke kanan agar jarak antarlabel minimal `minGap`)
  - `sealed interface SheetState { Loading; data class Content(val sheet: SongSheet, val isPremium: Boolean); NoLyrics; data class Error(val error: AppError) }`; `sealed interface SheetEvent { OpenSubscribe; data class OpenLearn(val songId: Long) }`
  - `class SongSheetViewModel { val state: StateFlow<SheetState>; val events: Flow<SheetEvent>; fun retry(); fun onChordTap(originalSlug: String); fun onPractice() }` (Task 29 menambah state editor)
  - `SongTap.destination`: tidak terkunci dan `hasLyrics` → `"song/{id}/sheet"`; lainnya seperti Task 17.

- [ ] **Step 1: Tes gagal.** `ChordLineLayoutTest`: `ascii offset maps to same index`; `offset after an emoji converts to utf16 index` (`"😀a"`, offset 1 → 2); `offset beyond text clamps to length`; `non overlapping chords keep their x`; `overlapping chord shifts right by min gap`; `shift cascades to later chords`. `SongSheetViewModelTest` (fake repo): `loads sheet into Content`; `song without lyrics is NoLyrics`; `premium required emits OpenSubscribe`; `network error exposes Error and retry reloads`; `free user tapping chord emits OpenSubscribe`; `practice emits OpenLearn`. `SongTapTest`: `unlocked song with lyrics opens sheet`; `locked song with lyrics opens subscribe`; `song without lyrics opens learn as before`.
- [ ] **Step 2: Jalankan** ketiga kelas. Expected: FAIL.
- [ ] **Step 3: Implementasi** `ChordLineLayout`, ViewModel, dan layar: judul, artis, capo, tombol Latih; label bagian; chord diukur dengan `TextMeasurer` lalu ditempatkan lewat `ChordLineLayout`; nama chord gaya `body-strong` warna `Violet`; chord hasil ngulik dalam pil `Lemon` dengan outline `Ink` 1.5dp; state loading (skeleton `Lilac`), error dengan coba lagi.
- [ ] **Step 4: Jalankan** `gradlew.bat :app:testDebugUnitTest` dan `gradlew.bat :app:assembleDebug`. Expected: PASS dan BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `feat(android): add lyric sheet screen`.

### Task 29: Ngulik di Android

**Files:**
- Create: `.../ui/song/ChordEditSheet.kt`
- Modify: `.../ui/song/SongSheetViewModel.kt`, `.../ui/song/SongSheetScreen.kt`, `.../ui/subscribe/SubscribeScreen.kt`
- Test: `.../ui/song/SongSheetViewModelTest.kt` (tambah kasus), `.../ui/subscribe/SubscribeBenefitsTest.kt`

**Interfaces:**
- Consumes: Task 27 (`saveOverride`, `resetOverride`, `resetAllOverrides`, `ChordNameRule`), Task 28 (`SongSheetViewModel`, `SheetEvent.OpenSubscribe`).
- Produces:
  - `data class ChordEditor(val chord: ResolvedChord, val draft: String, val canSave: Boolean, val saving: Boolean, val error: String?)`; `SheetState.Content` + `val editor: ChordEditor?` dan `val confirmResetAll: Boolean`
  - `SongSheetViewModel`: `fun onDraftChange(text: String)`, `fun save()`, `fun resetChord()`, `fun requestResetAll()`, `fun confirmResetAll()`, `fun dismissEditor()`, `fun dismissResetAll()`; `onChordTap` untuk user premium membuka `ChordEditor` dengan `draft` = nama chord yang tampil.
  - `object SubscribeBenefits { val items: List<String> }` = `["Chord original", "Ngulik chord", "Tablatur", "Request Lagu"]`.

- [ ] **Step 1: Tes gagal.** `SongSheetViewModelTest`: `premium tap opens editor with current chord name`; `invalid draft disables save` (`H7`); `save success replaces sheet and closes editor`; `save validation error stays in editor with server message`; `save premium required emits OpenSubscribe`; `reset chord restores original and closes editor`; `reset all needs confirmation then reloads sheet`; `dismiss reset all keeps overrides`. `SubscribeBenefitsTest`: `lists ngulik chord and not lyrics`.
- [ ] **Step 2: Jalankan** kedua kelas. Expected: FAIL.
- [ ] **Step 3: Implementasi** state editor di ViewModel; `ChordEditSheet` (bottom sheet: field nama chord, tombol Simpan, tombol `"Kembalikan ke %s"` hanya bila `isOverridden`, label `"Tidak bisa latihan kamera"` bila `isTrackable` false); menu layar `"Kembalikan semua chord asli"` dengan dialog konfirmasi; daftar benefit Subscribe dari `SubscribeBenefits`.
- [ ] **Step 4: Jalankan** `gradlew.bat :app:testDebugUnitTest` dan `:app:assembleDebug`. Expected: PASS dan BUILD SUCCESSFUL.
- [ ] **Step 5: Verifikasi manual di emulator:** user premium mengganti F ke Fmaj7 di lagu berlirik (semua F berubah, berpenanda), Latih melewati Fmaj7, reset satu dan reset semua mengembalikan F; user free melihat lirik lagu free dan diarahkan ke Subscribe saat mengetuk chord.
- [ ] **Step 6: Commit** `feat(android): add chord override editing and reset`.

## Di luar rencana ini

P1 selain F8 (ganti password, pencarian lagu, pemuatan lanjutan, detail lagu premium dengan tablatur) dikerjakan hanya bila Task 22 selesai lebih awal dari Hari 18 dan butuh rencana terpisah; F8 sudah direncanakan di Task 24-29. P2 (F7 Request Lagu, tabel `song_requests`) ditunda.
