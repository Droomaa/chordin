# Validasi akurasi M1 (gerbang)

**Status gerbang: GO (kualitatif, sementara), diputuskan pemilik proyek 2026-12-05.** Lihat Ruling di bawah; dievaluasi ulang di gerbang M5 (Task 21).

Sumber: PRD v2 bagian Tujuan (#5), Metrik keberhasilan, dan Strategi pengujian dan validasi akurasi; plan Task 8.

> **Ruling:** Gate M1 kualitatif (uji langsung Am, C, G × 3 percobaan + 1 percobaan redup), bukan 160 klip. ReplayAccuracyTest tetap di-skip. Keputusan sementara, dievaluasi ulang di gate M5 Task 21.

Kriteria dan protokol 160 klip di bawah tidak dijalankan untuk M1 karena keterbatasan waktu. Keduanya tetap berlaku sebagai acuan untuk gerbang M5. Kode dan ambang (`AccuracyReplay`, `TrackerConfig`) tidak diubah.

## Kriteria

Satu **klip** = satu berkas rekaman dari layar ChordIn Spike (Rekam benar atau Rekam salah, lalu Stop rekam). Setiap klip diputar ulang lewat `TrackerEngine` baru, lalu dicatat apakah "Perfect!" pernah muncul.

| Metrik | Rumus | Target |
| --- | --- | --- |
| Benar terdeteksi | klip benar yang mencapai Perfect / semua klip benar | minimal 80% |
| Salah lolos | klip salah yang mencapai Perfect / semua klip salah | maksimal 10% |

- **Go:** dataset lengkap (10 klip benar dan 10 klip salah per chord) dan kedua target tercapai pada total 8 chord.
- **Chord gagal:** benar di bawah 8/10 atau salah lolos 2/10 atau lebih. Chord itu ditandai `is_trackable = false` di seeder (Task 10) dan dicatat di bawah; gerbang total tetap bisa go.
- **No-go:** target total tidak tercapai setelah penyetelan konstanta di `TrackerConfig` (hanya file itu). Hasil dibawa ke pemilik proyek sebelum lanjut. Opsi dari PRD: batasi chord yang dilacak, ubah posisi kamera, atau turunkan klaim menjadi indikator perkiraan.

## Protokol rekam (HP fisik, bukan emulator)

Emulator tidak dipakai untuk gerbang ini: di emulator Pixel_6 inferensi berjalan di CPU lewat translasi arm64 (sekitar 0,5 hasil per detik) dan 2 dari 3 frame tanpa tangan, sehingga satu klip butuh 20 detik lebih untuk 10 frame.

1. Pasang debug APK di HP arm64, buka **ChordIn Spike**. Kamera depan, portrait, HP di stand 40-60 cm di depan pemain.
2. Seret 4 handle ke sudut area fret 0-5; garis fret putih harus jatuh di fret asli. Kalibrasi ulang tiap kali HP atau gitar bergeser.
3. Untuk tiap chord (C, G, D, A, E, Am, Em, Dm): 10 klip **benar** dan 10 klip **salah**, dibagi 5 di cahaya terang dan 5 di cahaya redup (total 160 klip).
4. Klip salah: tepat satu jari bergeser satu fret atau satu senar, jari lain tetap benar. Variasikan jari dan arah geser.
5. Panjang klip sekitar 3 detik dan sama untuk klip benar dan salah (klip salah yang lebih panjang memberi lebih banyak kesempatan lolos).
6. Klip tanpa tangan terdeteksi tetap dihitung (gagal untuk klip benar, tidak lolos untuk klip salah).
7. Ambil berkas: `adb pull /sdcard/Android/data/com.chordin.app/files/recordings`, lalu taruh di `android/app/src/test/resources/recordings/bright/` atau `.../dim/`.

## Menjalankan replay

```
cd android
gradlew.bat :app:testDebugUnitTest --tests "com.chordin.app.vision.ReplayAccuracyTest"
```

Tes mencetak tabel per chord, ringkasan per kondisi cahaya, dan menegaskan target total. Tanpa rekaman, tes di-skip.

## Performa (dicatat, bukan syarat gerbang M1)

| Metrik | Target PRD | Cara ukur di HP fisik | Hasil |
| --- | --- | --- | --- |
| Analisis MediaPipe | minimal 15 FPS | Angka "Analisis: N FPS" di layar ChordIn Spike | HP fisik: di bawah 15 FPS (angka pasti tidak dicatat), **di bawah target** |
| Preview kamera | minimal 30 FPS | Android Studio Profiler atau opsi developer Profile HWUI rendering | HP fisik: mulus menurut pengamatan, FPS tidak diukur |
| Latensi jari ke indikator | maksimal 200 ms | Rekam layar 60 FPS, hitung frame dari jari bergerak sampai status berubah | HP fisik: perkiraan sekitar 0,5 detik, tidak dihitung dari rekaman layar, **di atas target** |
| Delegate | GPU | Logcat tag `HandTracker`: ada `falling back to CPU` atau tidak | HP fisik: belum dicek |

Di emulator (2026-11-28): delegate GPU gagal saat inferensi dan jatuh ke CPU, analisis sekitar 0,5 hasil per detik.

Catatan HP fisik: analisis di bawah 15 FPS dan latensi sekitar 0,5 detik belum memenuhi target PRD. Delegate belum dicek; bila HandTracker jatuh ke CPU, itu bisa menjelaskan keduanya. Perlu dicek sebelum gerbang M5.

## Hasil

Uji langsung di HP fisik (arm64) oleh pemilik proyek, tanpa rekaman, dengan konstanta `TrackerConfig` bawaan (`CELL_MARGIN=0.2`, `HOLD_FRAMES=10`, `EMA_ALPHA=0.4`, `MIN_HAND_CONFIDENCE=0.5`):

| Uji | Hasil |
| --- | --- |
| Am, C, G × 3 percobaan (cahaya normal) | Status mengikuti jari dengan benar di 9 dari 9 percobaan; tidak ada yang meleset |
| Waktu rata-rata sampai "Perfect!" | Lebih dari 3 detik (angka pasti tidak dicatat) |
| Am, 1 percobaan redup | Status mengikuti jari; "Perfect!" muncul |

Yang tidak diukur di M1: klip salah (tingkat salah lolos), chord D, A, E, Em, Dm, dan replay `ReplayAccuracyTest` (tetap di-skip karena tidak ada rekaman).

## Keputusan

**GO** (kualitatif, sementara), diputuskan pemilik proyek 2026-12-05. Dievaluasi ulang di gerbang M5 (Task 21).

---

# Validasi akurasi M5 (gerbang Task 21)

**Status gerbang: TERBUKA, menunggu rekaman dari HP fisik oleh pemilik proyek.** Belum ada keputusan GO atau NO-GO. Atas permintaan pemilik proyek (2026-12-06), Task 22-23 (error state dan dokumentasi, tidak bergantung pada akurasi) dikerjakan lebih dulu. Gerbang ini tetap terbuka dan tidak dianggap lolos (CLAUDE.md: gerbang akurasi tidak boleh dilewati tanpa pemilik proyek).

Sumber: plan Task 21, PRD v2 Milestone M5 ("Validasi akurasi diulang dan lolos"), kriteria di bagian M1 di atas.

## Kondisi saat disiapkan (2026-12-06)

- Layar produksi Belajar Chord (Task 20) sudah memakai `CameraPreview`, `HandTracker`, dan `TrackerEngine` yang sama dengan layar ChordIn Spike. Konstanta `TrackerConfig` tidak berubah sejak M1 (`CELL_MARGIN=0.2`, `HOLD_FRAMES=10`, `EMA_ALPHA=0.4`, `MIN_HAND_CONFIDENCE=0.5`).
- `ReplayAccuracyTest` dijalankan 2026-12-06: **di-skip**, karena `src/test/resources/recordings/` belum berisi rekaman. Belum ada angka akurasi M5.
- Belum diuji dengan tangan sungguhan: "Perfect!" di layar produksi. Di emulator, jalurnya hanya diuji lewat `LearnViewModelTest` dengan `TrackerEngine` asli.
- Catatan performa dari M1 (analisis di bawah 15 FPS, latensi sekitar 0,5 detik di HP fisik, delegate belum dicek) masih terbuka.

## Protokol M5 (HP fisik)

Minimal sesuai plan Task 21: **3 klip benar dan 3 klip salah per chord** untuk 8 chord trackable (C, G, D, A, E, Am, Em, Dm), total minimal 48 klip. Protokol lengkap 10 + 10 per chord (bagian M1) tetap lebih kuat bila waktu cukup.

1. Pasang debug APK terbaru (`gradlew.bat :app:assembleDebug`) di HP arm64.
2. Cek delegate dulu: buka Belajar → pilih chord → Mulai, lalu `adb logcat -s HandTracker`. Catat apakah ada `falling back to CPU`.
3. Uji layar produksi: Belajar → Satu chord → C → kalibrasi → Mulai → tahan posisi benar. Catat apakah "Perfect!" muncul dan kira-kira berapa detik. Ulangi untuk satu lagu free (mis. Stand By Me) sampai layar "Lagu selesai!".
4. Rekam klip lewat **ChordIn Spike** (debug), karena layar produksi sengaja tidak punya perekam (privasi: `LandmarkRecorder` hanya di build debug). Pipeline tracker-nya sama. Langkah rekam, panjang klip, dan definisi klip salah sama dengan bagian "Protokol rekam" M1. Bagi klip di cahaya terang dan redup.
5. `adb pull /sdcard/Android/data/com.chordin.app/files/recordings`, lalu taruh di `android/app/src/test/resources/recordings/bright/` atau `.../dim/`.
6. Jalankan `gradlew.bat :app:testDebugUnitTest --tests "com.chordin.app.vision.ReplayAccuracyTest"`. Target total: benar terdeteksi minimal 80%, salah lolos maksimal 10%.
7. Tulis tabel per chord dan per kondisi cahaya di bagian Hasil M5 di bawah, termasuk chord yang gagal.

## Bila di bawah target (keputusan pemilik proyek)

- Chord gagal (benar di bawah target atau salah lolos di atas target): tandai `is_trackable = false` di `ChordSeeder`, ulangi replay.
- Atau setel konstanta di `TrackerConfig` (hanya file itu), ulangi replay. Perubahan konstanta wajib dicatat di sini.
- Bila target total tetap tidak tercapai: opsi PRD (batasi chord yang dilacak, ubah posisi kamera, atau turunkan klaim menjadi indikator perkiraan). Ini keputusan pemilik proyek.

## Hasil M5

Belum ada. Diisi setelah rekaman diputar ulang.

## Keputusan M5

Belum diputuskan.
