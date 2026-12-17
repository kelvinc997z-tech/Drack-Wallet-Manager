# DRACK Wallet: arah desain

Satu bahasa visual untuk landing page (`web/src/Landing.tsx`), dasbor web (`web/src/`) dan aplikasi Android (`app/`).
Aturan antislop (filter anti "AI slop") dipakai di atas arah ini.

## Identitas: "Embun"

- **Kepribadian:** mewah, minimalis, tenang. Seperti lembaran kaca berembun di atas batu sage. Tetap aplikasi uang yang rapi dan bisa dipercaya.
- **Mode:** terang (latar sage keabuan) dan gelap (grafit sage). Pengguna memilih lewat saklar siang/malam di Beranda atau Pengaturan → Tampilan.
- **Kartu:** lembaran kaca besar bersudut lebar, bertumpuk. Terang = putih berembun dengan sedikit mint dan pasir; gelap = grafit dengan kilau sage tipis. Kemewahan dari lapisan dan ruang, bukan dari warna.
- **Warna:** tidak ada aksen besar. Tombol utama tinta (terang) / gading (gelap). Chip terpilih pil putih/gading berteks tinta. Sage tua hanya untuk tautan dan sorotan kecil.
- **Status:** warna hanya untuk arti. Hijau/merah untuk uang masuk/keluar; merah, oranye, kuning hanya untuk penanda kecil (titik, garis tipis).
- **Huruf:** Outfit (geometris, bulat, ringan) untuk semuanya. Angka besar memakai berat tipis; judul memakai kata terakhir tebal ("Total Nilai **Aset**", lihat `emphasis()` di `FreshType.kt`); teks berat biasa. Angka tabular (`tnum`) di semua gaya. Onest di web.
- **Ikon:** Phosphor (MIT) gaya regular, garis tipis tunggal (`PhosphorIcons.kt`). Aksi di kartu saldo berupa tombol bulat kecil.
- **Gerak:** lensa kaca di tab bar meluncur dengan pegas antar tab, bisa diseret dan melar mengikuti kecepatan; kilau tipis menyapu kartu saldo sekali saat Beranda dibuka. Semua gerak mati bila "kurangi gerakan" aktif.

## Warna (tema bawaan Android, `FreshPalette.kt`)

| Token | Gelap | Terang | Dipakai untuk |
|---|---|---|---|
| Latar | `#0E1110` + cahaya sage dan pasir sangat tipis | `#D8DED6` + cahaya putih mint dan pasir | latar layar (memberi kaca sesuatu untuk dibiaskan) |
| Teks utama (`Ink`) | `#EDF0EB` | `#161A17` | judul, angka |
| Teks sekunder (`Dim`) | `#9AA49D` | `#4E5650` | keterangan, ikon tab tidak aktif |
| Aksen (`Sky`) | `#A8C5B1` (sage muda) | `#3E5F4B` (sage tua) | tautan, sorotan kecil |
| Aksi utama (`BankBlue`) | `#ECEFEA`, teks `#161A17` | `#161A17`, teks putih | tombol utama |
| Chip terpilih | `#ECEFEA`, teks `#161A17` | putih, teks `#161A17` | filter dan segmen |
| Kartu saldo | gradasi `#232A26` → `#1A1F1C` | putih → `#EEF3EA` → `#E8E2D2`, berembun | lembaran kaca utama |
| Status | `#E5484D`, `#F08C3A`, `#E6C229` | sama | titik dan garis tipis saja |
| Pemasukan (`Mint`) | `#5BE6A8` | `#047857` | nominal masuk |
| Pengeluaran (`Coral`) | `#FF9B9B` | `#C62828` | nominal keluar |

Kontras (WCAG AA, dijaga `FreshPaletteContrastTest`): Dim terang 5,5:1 di latar sage dan 5,9:1 di kaca, sage tua 5,2:1, Dim gelap 6,5:1 di kartu, sage muda 9:1 di kartu gelap, tinta di atas pil gading 15:1.
Tema kustom (Pro, Alam, Thumbelina, dan lainnya) tidak berubah warnanya; ikon dan huruf baru berlaku di semua tema.

## Warna lama (lavender, sebelum tema Embun)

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
- **Ikon:** satu set per platform (lucide di web, Phosphor duotone di Android). Panah transaksi sama di semua platform: pengeluaran naik (uang keluar), pemasukan turun (uang masuk), transfer dua arah.

## Gerak

- Gerak harus menjelaskan sesuatu: kartu menu dibagikan dari tombol Menu (card deal), kartu terangkat saat disentuh kursor, lensa kaca tab bar meluncur dengan pegas ke tab aktif (bisa diseret, melar sesuai kecepatan), kilau menyapu kartu saldo sekali saat Beranda dibuka.
- Semua gerak non-esensial mati saat `prefers-reduced-motion` / pengaturan animasi sistem dimatikan.

## Teks

- Bahasa Indonesia sehari-hari, kalimat pendek, angka Rupiah lengkap.
- Tanpa tanda em dash; pakai koma, titik dua, atau kurung.
- Tanpa angka, testimoni, atau klaim keamanan yang tidak bisa dibuktikan.

## Catatan pengecualian (antislop R-37)

Pemilik memilih mempertahankan pola berikut sebagai identitas DRACK (dikonfirmasi di sesi desain, November 2026):
susunan kartu bento, aksen lavender/ungu dengan gradasi di kartu saldo, ikon lucide di web, dan tombol berbentuk pil.
Batasannya: gradasi hanya di kartu saldo, pil hanya untuk tombol/chip, glow latar dikurangi menjadi satu lapis tipis.
