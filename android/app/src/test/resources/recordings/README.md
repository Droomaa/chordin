# Rekaman akurasi M1

Dataset untuk `ReplayAccuracyTest` (gerbang M1). Protokol lengkap ada di `docs/accuracy-m1.md`.

- `bright/` rekaman di cahaya terang, `dim/` di cahaya redup.
- Satu berkas `.json` = satu klip dari layar ChordIn Spike (`<chord>-<correct|wrong>-<waktu>.json`).
- Ambil dari HP: `adb pull /sdcard/Android/data/com.chordin.app/files/recordings`.
- Berkas hanya berisi koordinat landmark dan kalibrasi, tanpa gambar kamera.
