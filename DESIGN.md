# DRACK Wallet: arah desain

Satu bahasa visual untuk landing page (`web/src/Landing.tsx`), dasbor web (`web/src/`) dan aplikasi Android (`app/`).
Aturan antislop (filter anti "AI slop") dipakai di atas arah ini.

## Identitas: "Ivory & Onyx"

- **Kepribadian:** tenang, rapi, terasa mewah lewat bahan (kaca, logam, gading), bukan hiasan. Uang terasa terkendali.
- **Mode:** Ivory (terang, latar gading hangat) dan Onyx (gelap, hitam lembut). Pengguna memilih lewat saklar siang/malam di Beranda atau Pengaturan → Tampilan.
- **Aksen:** sampanye, satu-satunya warna merek, untuk tautan, ikon aktif, lensa tab bar, dan sorotan kecil. Tombol utama memakai warna tinta (hitam di Ivory, gading di Onyx). Hijau dan merah hanya untuk arti uang (masuk/keluar), kuning hanya untuk peringatan.
- **Tata letak:** kartu "bento" kaca dengan ukuran berbeda sesuai isi; kartu saldo berupa kartu onyx (seperti kartu logam) di kedua mode.
- **Huruf:** Plus Jakarta Sans (karya Tokotype, Jakarta) di Android, angka tabular (`tnum`) di semua teks agar nominal sejajar. Onest di web.

## Warna (tema bawaan Android, `LuxPalette.kt`)

| Token | Onyx (gelap) | Ivory (terang) | Dipakai untuk |
|---|---|---|---|
| Latar | `#0B0B0C` + dua cahaya lembut | `#F3F0EA` + dua cahaya lembut | latar layar (memberi kaca sesuatu untuk dibiaskan) |
| Teks utama (`Ink`) | `#F4F1EA` | `#151413` | judul, angka |
| Teks sekunder (`Dim`) | `#A29D94` | `#6B665E` | keterangan |
| Aksen (`Sky`) | `#D8BC8A` | `#7D5F28` | tautan, ikon aktif, lensa tab bar |
| Aksi utama (`BankBlue`) | `#F4F1EA`, teks `#151413` | `#151413`, teks `#F4F1EA` | tombol utama, chip terpilih |
| Kartu saldo | gradasi `#26241F` → `#0F0F10`, tepi sampanye | sama | satu-satunya gradasi di layar |
| Pemasukan (`Mint`) | `#5BE6A8` | `#047857` | nominal masuk |
| Pengeluaran (`Coral`) | `#FF9B9B` | `#C62828` | nominal keluar |

Kontras (WCAG AA): Dim Ivory 5,0:1 di latar, aksen Ivory 5,2:1, aksen Onyx 10,8:1, Dim Onyx 7,3:1, teks kartu saldo 16,3:1.
Tema kustom (Pro, Alam, Thumbelina, dan lainnya) tidak berubah.

## Warna lama (lavender, sebelum Ivory & Onyx)

| Token | Gelap | Terang | Dipakai untuk |
|---|---|---|---|
| Aksen teks/tautan (`--sky`, `Sky`) | `#C4B5FD` | `#6D4AE8` | tautan, ikon aktif, angka sorotan |
| Aksi utama (`BankBlue`, tombol app) | `#A48BFA`, teks `#14111F` | `#6D4AE8`, teks putih | tombol utama, FAB, indikator tab |
| CTA dasbor web (`--cta`) | putih, teks `#111114` | `#111114`, teks putih | tombol paling penting di satu layar |

Web masih memakai palet lavender ini.

## Bentuk

- **Radius:** kartu 28 dp/px (kartu saldo 30), kontrol (field, ubin ikon) 18, lencana 10. Tombol (tinggi 48dp), chip filter, dan tab bar berbentuk pil penuh.
- **Kaca cair:** kartu tema bawaan memakai kaca beku (blur 14dp, lensa tipis di tepi) di kedua mode; di Android lama blur dilewati dan kartu tetap terbaca karena isiannya cukup pekat.
- **Bayangan:** satu tingkat lembut untuk kartu, satu tingkat lebih kuat untuk yang melayang (tab bar, menu kartu, dialog).
- **Ikon:** satu set per platform (lucide di web, Material di Android), garis seragam. Panah transaksi sama di semua platform: pengeluaran naik (uang keluar), pemasukan turun (uang masuk), transfer dua arah.

## Gerak

- Gerak harus menjelaskan sesuatu: kartu menu dibagikan dari tombol Menu (card deal), kartu terangkat saat disentuh kursor, tetesan tab bar mengikuti tab aktif.
- Semua gerak non-esensial mati saat `prefers-reduced-motion` / pengaturan animasi sistem dimatikan.

## Teks

- Bahasa Indonesia sehari-hari, kalimat pendek, angka Rupiah lengkap.
- Tanpa tanda em dash; pakai koma, titik dua, atau kurung.
- Tanpa angka, testimoni, atau klaim keamanan yang tidak bisa dibuktikan.

## Catatan pengecualian (antislop R-37)

Pemilik memilih mempertahankan pola berikut sebagai identitas DRACK (dikonfirmasi di sesi desain, November 2026):
susunan kartu bento, aksen lavender/ungu dengan gradasi di kartu saldo, ikon lucide di web, dan tombol berbentuk pil.
Batasannya: gradasi hanya di kartu saldo, pil hanya untuk tombol/chip, glow latar dikurangi menjadi satu lapis tipis.
