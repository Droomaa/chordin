# Validasi akurasi M1 (gerbang)

**Status gerbang: MENUNGGU DATA.** Harness replay sudah siap, tetapi belum ada rekaman dari HP fisik. Task 14 dan seterusnya belum boleh dimulai sampai gerbang ini diputuskan (CLAUDE.md, aturan 5).

Sumber: PRD v2 bagian Tujuan (#5), Metrik keberhasilan, dan Strategi pengujian dan validasi akurasi; plan Task 8.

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
| Analisis MediaPipe | minimal 15 FPS | Angka "Analisis: N FPS" di layar ChordIn Spike | belum diukur |
| Preview kamera | minimal 30 FPS | Android Studio Profiler atau opsi developer Profile HWUI rendering | belum diukur |
| Latensi jari ke indikator | maksimal 200 ms | Rekam layar 60 FPS, hitung frame dari jari bergerak sampai status berubah | belum diukur |
| Delegate | GPU | Logcat tag `HandTracker`: ada `falling back to CPU` atau tidak | belum diukur |

Di emulator (2026-11-28): delegate GPU gagal saat inferensi dan jatuh ke CPU, analisis sekitar 0,5 hasil per detik.

## Hasil

Belum ada. Setelah replay, tempel tabel dari stdout di sini beserta konstanta `TrackerConfig` yang dipakai.

| Chord | Klip benar | Klip salah | Benar terdeteksi | Salah lolos | Keputusan |
| --- | --- | --- | --- | --- | --- |
| Total | 0 | 0 | - | - | data kurang |

## Keputusan

Belum diputuskan.
