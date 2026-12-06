# ChordIn: daftar periksa manual (demo M6)

Jalankan setelah suite otomatis hijau. Persiapan: `php artisan migrate:fresh --seed`, `php artisan serve --host=0.0.0.0 --port=8000`, lalu pasang build debug di emulator atau HP (`docs/SETUP.md`). Akun: `demo@chordin.test` (Free) dan `premium@chordin.test` (Premium), password `password123`.

Centang butir yang lulus. Butir yang gagal atau tidak bisa diuji dicatat di bagian **Hasil run** beserta alasannya. Butir bertanda *(P1)* atau *(P2)* di luar cakupan MVP P0 dan tidak perlu lulus.

## 1. Skenario wajib

### Izin kamera (PRD F4)
- [ ] Buka latihan chord C untuk pertama kali → layar "Izinkan kamera" dengan penjelasan bahwa gambar tidak disimpan.
- [ ] Tolak sekali → "Izin kamera ditolak" dengan tombol **Coba lagi**.
- [ ] Tolak lagi → "Kamera masih diblokir" dengan tombol **Buka pengaturan** yang membuka App info ChordIn.
- [ ] Beri izin dari App info, lalu kembali ke aplikasi → langsung ke langkah kalibrasi tanpa membuka ulang layar.

### Background saat latihan
- [ ] Saat kalibrasi atau latihan berjalan, tekan Home → kamera dilepas (indikator kamera Android padam; event terbaru di `adb shell dumpsys media.camera` adalah `DISCONNECT ... com.chordin.app`).
- [ ] Kembali ke aplikasi → preview menyala lagi (event `CONNECT`), posisi chord dan kalibrasi tetap.
- [ ] Tinggalkan layar latihan (tombol tutup atau Back) → kamera dilepas.

### Jaringan
- [ ] Matikan `php artisan serve`, lalu coba Masuk → "Tidak bisa terhubung ke server. Cek koneksimu, lalu coba lagi." Di build debug ada baris `Server: <base URL>`.
- [ ] Dengan token tersimpan dan server mati, buka aplikasi → Splash "Gagal terhubung ke server" + **Coba lagi**, token tidak dihapus. Hidupkan server lalu Coba lagi → Home.
- [ ] Server mati, lalu buka tab yang belum pernah dimuat (misalnya Library setelah login) → kartu error dengan **Coba lagi**; hidupkan server lalu Coba lagi → data tampil.
- [ ] Masuk dengan password salah 6 kali dalam satu menit → "Terlalu banyak percobaan, coba lagi sebentar."

### Token kedaluwarsa (PRD F1)
- [ ] Login, lalu di HeidiSQL jalankan `UPDATE personal_access_tokens SET expires_at = UTC_TIMESTAMP() - INTERVAL 1 MINUTE WHERE tokenable_id = <id user>;` (pakai `UTC_TIMESTAMP()`, bukan `NOW()`: Laravel menyimpan waktu dalam UTC, sedangkan `NOW()` MySQL memakai zona waktu lokal). Buka ulang aplikasi → token dihapus dan Login terbuka.
- [ ] Ulangi saat aplikasi sudah di Home, lalu buka tab lain yang memuat data → 401 membuka Login dengan back stack bersih (Back tidak kembali ke Home).

### Free vs Premium
- [ ] Akun Free: Home menampilkan label Free/Premium, lagu premium bergembok; tap lagu premium → Subscribe.
- [ ] Akun Free: navbar 5 tab (Home, Library, Belajar, Plus, Profile).
- [ ] Akun Premium: tidak ada gembok, tap lagu premium → latihan; navbar 4 tab tanpa Plus, Profile mengisi dua slot.
- [ ] Akun Premium: rute Subscribe dialihkan ke Home.
- [ ] Server menolak 403 `PREMIUM_REQUIRED`: login Premium dan biarkan Home terbuka, lalu turunkan akun di server (`UPDATE users SET is_premium = 0 WHERE email = 'premium@chordin.test';` atau `mock-downgrade` dari Postman), lalu tap lagu premium yang belum bergembok → Subscribe terbuka otomatis; Back → Home dengan gembok dan tab Plus kembali (status mengikuti server).

## 2. Acceptance criteria P0

### F1. Autentikasi
- [ ] Daftar dengan nama, email, dan password minimal 8 karakter. Error validasi API (email sudah dipakai, password pendek) tampil di bawah field terkait.
- [ ] Login menyimpan token terenkripsi lalu membuka Home.
- [ ] Saat aplikasi dibuka, `GET /me` menentukan tujuan: 200 → Home, 401 → token dihapus dan Login, gagal jaringan → Coba lagi tanpa menghapus token.
- [ ] 401 di layar mana pun menghapus token dan kembali ke Login.

### F2. Home dan daftar lagu
- [ ] Lagu urut `popularity_rank`.
- [ ] Setiap item berlabel Free atau Premium; item terkunci memakai ikon gembok.
- [ ] Lagu Free membuka Belajar Chord dengan urutan chord lagu itu; lagu tanpa urutan chord menampilkan "Lagu ini belum bisa dilatih dengan kamera."
- [ ] Lagu Premium oleh user Free membuka Subscribe; oleh user Premium membuka latihan dengan chord original (detail lagu dengan tablatur ditunda bersama tablatur, P1).
- [ ] *(P1)* 20 per halaman dengan pemuatan lanjutan dan pencarian `q`.

### F3. Chord Library
- [ ] Grid 12 chord dengan filter Semua, Basic, dan Intermediate, tanpa menyalakan kamera.
- [ ] Detail chord menggambar diagram dari `chord_data` dengan nomor jari dan senar yang tidak dimainkan (C: X di senar 6).
- [ ] Chord yang dapat dilacak punya tombol **Latihan dengan Kamera**; F dan Bm menampilkan keterangan bahwa latihan kamera belum tersedia.

### F4. Belajar Chord
- [ ] Izin kamera sesuai bagian 1.
- [ ] Preview kamera depan secara default dan di-mirror; tombol ganti ke kamera belakang berfungsi.
- [ ] Kalibrasi 4 titik; tombol **Mulai** nonaktif sampai kalibrasi valid.
- [ ] Overlay 21 titik sendi tangan dan sel target tiap jari dengan warna jari (Ruling 2026-11-27: status ditunjukkan badge, bukan warna).
- [ ] Tiap jari berstatus benar, salah, atau belum terdeteksi; tanpa tangan tampil "Tangan tidak terlihat. Pastikan tangan dan cahaya cukup."
- [ ] Menahan posisi benar ±10 frame → "Perfect!" dan border hijau.
- [ ] Mode lagu: indikator posisi (misalnya 1/4), chord berikutnya, **Lewati**, dan layar "Lagu selesai!" di akhir. Mode chord tunggal: **Ulangi**.
- [ ] Kamera dilepas saat layar ditinggalkan atau aplikasi ke background; tidak ada gambar yang disimpan atau dikirim.

### F5. Subscribe
- [ ] Hanya untuk user Free; untuk user Premium entri disembunyikan dan rute diarahkan ke Home.
- [ ] Benefit: chord original, ngulik chord, tablatur, dan Request Lagu (yang belum ada bertanda "Segera").
- [ ] **Berlangganan** memanggil `mock-upgrade`, memuat ulang `GET /me`, menampilkan layar berhasil, lalu kembali ke layar asal dengan gembok hilang.

### F6. Profile dan pengaturan
- [ ] Nama, email, dan status akun (Free atau Premium) tampil.
- [ ] **Keluar** → dialog konfirmasi → `POST /auth/logout`, token lokal dihapus meskipun panggilan gagal (uji juga dengan server mati), lalu Login terbuka.
- [ ] Tema Sistem, Terang, dan Gelap berlaku seketika dan bertahan setelah aplikasi ditutup; nilai awal mengikuti sistem.
- [ ] *(P1)* Ubah password lewat `PUT /me/password`.

### F8. Lembar lirik dan ngulik chord *(P1)*
- [ ] Home menampilkan lagu rank 31-35; lagu berlirik yang tidak terkunci membuka lembar lirik, lagu premium untuk user Free membuka Subscribe.
- [ ] Lembar lirik: label bagian, chord tepat di atas suku kata, bisa di-scroll, tombol **Latih chord lagu ini** membuka mode lagu.
- [ ] Premium: ketuk F → ganti ke Fmaj7 → semua F berubah dan berpenanda pil kuning; Latih melewati Fmaj7 ("Tidak bisa latihan kamera").
- [ ] Premium: pengganti dari katalog (mis. C → Am) ikut dilatih kamera.
- [ ] "Kembalikan ke F" per chord dan "Kembalikan semua chord asli" (dengan konfirmasi; Batal tidak mengubah apa pun).
- [ ] Free: ketuk chord di lagu free → Subscribe; benefit "Ngulik chord" tanpa tanda "Segera".

### Penanganan error (PRD)
- [ ] Model MediaPipe tidak ada → layar "Pelacak tangan tidak tersedia", tanpa crash.
- [ ] Tidak ada crash selama seluruh demo (`adb logcat -b crash` kosong).

## 3. Hasil run

Isi per run: tanggal, perangkat, build, dan butir yang gagal atau tidak diuji beserta alasannya.

### Run 2026-12-06: emulator Pixel_6 (x86_64, webcam laptop), build debug commit `dd523ed`, `migrate:fresh --seed`

Suite: Pest 81/81; Android unit 247 tes, 0 gagal, 1 di-skip (`ReplayAccuracyTest`, belum ada rekaman); `assembleDebug` sukses.

**Lulus:**
- Izin kamera: keempat butir (tolak → Coba lagi, tolak lagi → Buka pengaturan → App info, izin diberikan saat di background → langsung kalibrasi).
- Background: Home saat latihan → `DISCONNECT`; kembali → `CONNECT`, chord C dan kalibrasi tetap; Back dari latihan → `DISCONNECT`.
- Jaringan: login saat server mati → pesan koneksi + `Server: http://10.0.2.2:8000/api/v1/`; Splash "Gagal terhubung" + baris Server, Coba lagi → Home dengan token tetap; Library saat server mati → kartu error + Coba lagi → 12 chord; password salah ke-6 → "Terlalu banyak percobaan, coba lagi sebentar."
- Token kedaluwarsa saat aplikasi dibuka → Login (catatan: `NOW()` tidak bekerja karena zona waktu, lihat butir di atas).
- Free vs Premium: Free 5 tab dengan gembok; Premium 4 tab tanpa gembok dan Profile dua slot; 403 setelah akun diturunkan di server → Subscribe otomatis, Back → Home dengan gembok dan tab Plus.
- F1: daftar dengan email yang sudah dipakai → "Email sudah dipakai akun lain." di bawah field email; login → Home; `GET /me` saat buka aplikasi (200, 401, gagal jaringan).
- F2: urutan rank, label Free/Premium, gembok; Stand By Me → "Chord 1/4", "Berikutnya Em"; Jolene (tanpa urutan chord) → "Lagu ini belum bisa dilatih dengan kamera."
- F4: mode lagu Lewati ×4 → "Lagu selesai!" → Selesai → Home; chord tunggal punya Ulangi dan Kalibrasi; tanpa tangan → 3 jari "Belum terdeteksi" dan pesan tangan tidak terlihat.
- F5: Berlangganan → "Kamu sekarang anggota Plus" → Lanjut → Home tanpa gembok, tab Plus hilang.
- F6: nama, email, "Akun Premium"; tema Gelap bertahan setelah force-stop; Keluar saat server mati → dialog → Login, Back keluar aplikasi.
- Jalur HP lewat kabel disimulasikan di emulator: build dengan `api.base.url=http://localhost:8000/api/v1/` + `adb reverse tcp:8000 tcp:8000` → login sukses.
- Tidak ada crash (`adb logcat -b crash` 0 baris).

**Tidak diuji pada run ini:**
- "Perfect!", overlay 21 titik, dan status benar/salah per jari dengan tangan sungguhan: butuh orang memegang gitar di depan kamera; pemeriksaan layar kamera hanya lewat UI dump, tanpa screenshot webcam. Jalur Perfect → chord berikutnya → selesai diuji di `LearnViewModelTest`.
- Preview ter-mirror dan tombol ganti kamera: butuh pengamatan visual preview (ganti kamera tanpa crash sudah diverifikasi di Task 20).
- 401 saat aplikasi sudah terbuka (butir kedua token kedaluwarsa), filter Library dan detail F/Bm (diverifikasi di Task 18), larangan Subscribe untuk Premium (diverifikasi di Task 16), dan model MediaPipe hilang.
- Jalur WiFi HP fisik (tidak ada HP di sesi ini).

### Run 2026-12-06 (P1 F8): emulator Pixel_6, build debug commit `1a7c863`, DB dev hasil `migrate:fresh --seed` Task 24

Suite: Pest 116/116; Android unit 285 tes, 0 gagal, 1 di-skip; `assembleDebug` sukses.

**Lulus:** semua butir F8 di atas (Auld Lang Syne untuk Premium, Amazing Grace untuk Free); 0 crash. Ditemukan dan diperbaiki saat run: Home hanya memuat 30 lagu sehingga lagu rank 31-35 tidak tampil (`77f5bf5`).

**Tidak diuji:** latihan kamera dengan tangan sungguhan pada lagu hasil ngulik (hanya urutan chord lewat UI dump).
