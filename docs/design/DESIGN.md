---
version: 1
name: "ChordIn UI — sticker-pack"
description: "Design spec untuk implementasi Jetpack Compose. Sumber: file Figma 'ChordIn UI', halaman Design System (layar x 1000-4300, komponen v2 x 4600)."
colors:
  ink: "#1a1830"          # teks utama, outline, hard shadow (neutral/900)
  violet: "#6a47f0"       # brand/primary, tombol utama, tab aktif (violet/600)
  lilac: "#eee9ff"        # brand/primary-container, selected, skeleton (violet/100)
  bg: "#f7f6fb"           # bg/app (neutral/50)
  surface: "#ffffff"      # kartu, field, sheet (neutral/0)
  muted: "#75718a"        # text/secondary (neutral/500)
  line: "#dcd9e6"         # border/default, field nonaktif (neutral/200)
  lemon: "#ffd84d"        # aksen: kartu lanjut latihan, target chord, Premium chip, pick aktif   [BARU]
  pink: "#ff6fb5"         # aksen: avatar, kartu Satu lagu, dekorasi                         [BARU]
  sky: "#4cb8ff"          # aksen dekorasi                                                  [BARU]
  mint: "#3ddc97"         # Perfect, badge Correct, border kamera saat pas                  [BARU]
  mint-container: "#ddf7e7" # chip Free, Level Basic (green/100)
  red: "#ef4444"          # error, badge Wrong, tombol Keluar (red/500)
  red-container: "#fde3e3"  # banner error, baris jari salah (red/100)
  gold: "#f5a623"         # ikon mahkota (premium/gold)
  camera-bg: "#17142a"    # latar layar kamera
  scrim: "#0000008c"      # overlay sheet/dialog (alpha 0.55)
finger:                   # Ruling 2026-11-27 (docs/PROGRESS.md), menggantikan PRD F4
  index: "#6a47f0"        # telunjuk, nomor jari 1
  middle: "#4cb8ff"       # tengah, 2
  ring: "#ffd84d"         # manis, 3
  pinky: "#ff6fb5"        # kelingking, 4
typography:               # Inter (keputusan 2026-11-27)
  display-xl: { fontFamily: Inter, fontSize: 52px, fontWeight: 800 }   # TargetChord
  display-lg: { fontFamily: Inter, fontSize: 40px, fontWeight: 800, lineHeight: 42px }  # judul Subscribe, Lagu selesai, ChordCard
  display-md: { fontFamily: Inter, fontSize: 34px, fontWeight: 800, lineHeight: 37px }  # judul tab (Chord Library, Profile)
  headline:   { fontFamily: Inter, fontSize: 30px, fontWeight: 800, lineHeight: 33px }  # sapaan Home
  title-lg:   { fontFamily: Inter, fontSize: 22px, fontWeight: 800 }   # judul sheet kamera, dialog
  title:      { fontFamily: Inter, fontSize: 20px, fontWeight: 800 }   # judul seksi (Chord Library, Top lagu)
  button:     { fontFamily: Inter, fontSize: 18px, fontWeight: 700 }
  body-lg:    { fontFamily: Inter, fontSize: 16px, fontWeight: 400, lineHeight: 24px }
  body-strong:{ fontFamily: Inter, fontSize: 16px, fontWeight: 700 }   # judul lagu
  body:       { fontFamily: Inter, fontSize: 14px, fontWeight: 400, lineHeight: 20px }
  label:      { fontFamily: Inter, fontSize: 12px, fontWeight: 700 }   # chip
  caption:    { fontFamily: Inter, fontSize: 11px, fontWeight: 500 }   # label navbar
  mono:       { fontFamily: Roboto Mono, fontSize: 12px, lineHeight: 20px }  # tablatur
spacing: { xs: 4px, sm: 8px, md: 12px, lg: 16px, xl: 24px, 2xl: 32px }  # sama dengan variable Spacing
rounded:  { chip: 999px, field: 16px, button: 18px, list-item: 20px, card: 24px, hero: 32px, sheet: 32px }
stroke:   { default: 2px, chip: 1.5px }
shadow:   { sm: "3px 3px 0 ink", md: "4px 4px 0 ink", lg: "5px 5px 0 ink" }  # hard shadow, tanpa blur
---

## Arah visual

"Sticker-pack": setiap elemen interaktif tampil seperti stiker yang ditempel, dengan outline `ink` 2px, sudut membulat besar, dan **hard shadow tanpa blur** yang bergeser ke kanan bawah. Warna dasarnya tetap violet dari design system lama. Lemon, pink, sky, dan mint dipakai sebagai aksen untuk kartu utama, avatar, dan status. Copy memakai bahasa santai tapi jelas ("Mau genjreng lagu apa hari ini?").

Hal yang membuat desain ini khas adalah navbar: tombol **Belajar** berbentuk pick gitar yang selalu menonjol di tengah, dan tab aktif berubah jadi stiker violet yang pop up di atas bar.

## Keputusan yang perlu diketahui developer

1. **Font: Inter** (diputuskan user 2026-11-27). Semua teks memakai Inter: ExtraBold 800 untuk judul dan angka, Bold 700 untuk tombol dan label, Regular 400 untuk body. Roboto Mono hanya untuk tablatur. Di Compose, bundel Inter di `res/font` atau pakai downloadable Google Fonts. Text style lama di Figma (`display/perfect`, `headline/*`, dan lainnya) masih Roboto dan belum diselaraskan, jadi jangan dijadikan acuan.
2. **Warna jari** mengikuti Ruling 2026-11-27, bukan PRD F4. Status jari ditunjukkan oleh badge (✓ mint, ✗ merah, Missing = lingkaran putus-putus), bukan oleh warna jari. Variable `finger/*` di Figma **belum** diperbarui.
3. **Warna baru** (`lemon`, `pink`, `sky`, `mint`, `red-container`, `camera-bg`) belum ada di koleksi variable Figma. Tambahkan sebagai token di tema Compose.
4. **Navbar Free vs Premium.** User Free melihat 5 tab: Home, Library, Belajar, Plus, Profile. User Premium melihat 4 tab: tab Plus hilang, dan Profile mengisi lebar dua slot supaya pick tetap di tengah (lebar slot `75.2dp × 1,1,1,2`). Rute Subscribe untuk user Premium dialihkan ke Home (PRD F5).
5. **Mode gelap.** Layar gelap tidak didesain. Mode Dark di variable `Color` Figma dipakai sebagai acuan bila toggle tema (PRD F6, P0) tetap dibuat.
6. **Layar kamera** tidak menampilkan navbar. Tab Belajar membuka layar "Latihan apa sekarang?", lalu sheet Pilih chord atau Pilih lagu.

## Komponen (Figma: Components v2, x 4600)

Nama component di Figma memakai pola `Grup/Varian` dan dipetakan langsung ke composable dengan parameter varian.

| Component Figma | Composable usulan | Spec |
|---|---|---|
| `Button/Primary`, `Secondary`, `Danger`, `Disabled`, `Loading` | `ChordInButton(style, loading, enabled)` | tinggi 56, radius 18, stroke 2 ink, shadow md; label `button`; Disabled: bg lilac, teks muted, stroke line, tanpa shadow; Loading: spinner 22 + opacity 0.85 |
| `IconButton/Default` | `StickerIconButton` | 44×44, radius 14, bg surface, stroke 2 ink |
| `Chip/Free`, `Premium`, `Level-Basic`, `Level-Intermediate`, `Info`, `Filter-Active`, `Filter-Inactive`, `Camera` | `StickerChip(kind)` | tinggi 26 (Info 30, Filter/Camera 36), radius pill, stroke 1.5 ink, label 12/700; Premium bg lemon + ikon mahkota |
| `TextField/Default`, `Focus`, `Error` | `StickerTextField(state)` | field 54, radius 16, stroke 2; Default stroke line; Focus stroke ink + shadow sm violet; Error stroke red + shadow sm red + pesan merah 12px di bawah |
| `SongItem/Free`, `Locked`, `Premium-Unlocked` | `SongItem(song, locked)` | lebar penuh, padding 12/14, radius 20, stroke 2; nomor rank 26/800 (1-3 violet, sisanya muted); Locked = ikon gembok, lainnya chevron |
| `SongOption/Selected`, `Default`, `Locked` | `SongOption` | padding 10/12, radius 18; Selected bg lilac, stroke violet, shadow sm violet, radio terisi |
| `ChordCard/Basic`, `Intermediate` | `ChordCard` | 172×132, radius 24, shadow md; nama chord 40/800 + diagram mini 57×64 |
| `ChordChip/Default`, `Selected` | `ChordChip` | 84 lebar, radius 20; Selected bg lilac |
| `ChordPick/Default`, `Selected`, `Barre` | `ChordPickCell` | 58×56, radius 16; Selected bg violet teks putih shadow sm; Barre stroke putus-putus line, teks muted, nonaktif |
| `TargetChord/Default` | `TargetChordBadge` | 112×112, radius 30, bg lemon, shadow lg, teks 52/800 |
| `PerfectBadge/Default` | `PerfectBadge` | bg mint, radius 30, shadow lg, "Perfect!" 46/800 |
| `FingerDot/{Index,Middle,Ring,Pinky}/{Correct,Wrong,Missing}` | `FingerDot(finger, status)` | dot 32 warna jari stroke 2 ink; badge 18 di kanan bawah (✓ mint / ✗ red); Missing: lingkaran putus-putus muted + inti warna jari opacity 0.5 |
| `FingerStatusRow/Correct`, `Wrong`, `Missing` | `FingerStatusRow` | tinggi 36, radius 14; Wrong bg red-container teks red; Missing teks muted + "belum terdeteksi" |
| `BottomNav/Free/*` (5), `BottomNav/Premium/*` (4) | `ChordInBottomBar(active, isPremium)` | bar tinggi 68, inset 16, radius 24, stroke 2, shadow md; tab aktif = stiker 50×50 radius 17 violet naik 22dp; pick Belajar 68×72 naik 36dp (aktif: lemon, naik 44dp) |

## Layar (Figma, halaman Design System)

| Baris | Layar |
|---|---|
| Layar utama (y 0) | Auth / Masuk, Home, Chord Library, Belajar / Pilih latihan, Belajar / Kamera, Subscribe / ChordIn Plus, Profile & Settings |
| Alur 1 (y 1900) | Auth / Daftar, Auth / Masuk gagal, Splash / Gagal terhubung |
| Alur 2 (y 2940) | Belajar / Izin kamera, Izin ditolak, Kalibrasi, Perfect, Lagu selesai |
| Alur 3 (y 3980) | Subscribe / Berhasil, Lagu / Detail Premium, Chord Library / Detail Am, Detail F |
| Alur 4 (y 5020) | Belajar / Pilih chord, Pilih lagu, Profile / Konfirmasi keluar, Home / Memuat, Home / Gagal memuat |
| Alur 5 (y 6060) | Home / Premium, Profile / Premium, Subscribe / Memproses, Belajar / Tangan belum terlihat, Belajar / Model tidak ditemukan |

Ukuran frame 412×892 (Android, portrait). Padding horizontal layar 24, jarak antarseksi 24-28.

## Do & Don't

- **Do** pakai hard shadow (offset tanpa blur) hanya pada elemen yang bisa diketuk atau elemen utama. Item list dan field nonaktif tidak memakai shadow.
- **Do** tunjukkan status lewat badge dan teks, bukan lewat warna jari.
- **Do** sediakan state loading (skeleton lilac), empty, dan error di setiap layar (CLAUDE.md).
- **Don't** menambah warna di luar daftar di atas tanpa memperbarui dokumen ini dan Figma.
- **Don't** menampilkan navbar di layar kamera.
