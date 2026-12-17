# DRACK Wallet: arah desain

Satu bahasa visual untuk landing page (`web/src/Landing.tsx`), dasbor web (`web/src/`) dan aplikasi Android (`app/`).
Aturan antislop (filter anti "AI slop") dipakai di atas arah ini.

## Identitas: "Prisma"

- **Kepribadian:** segar, muda, percaya diri, dengan wajah sendiri. Tetap aplikasi uang yang rapi: satu kartu berwarna yang mencolok, sisanya tenang.
- **Mode:** terang (latar putih sejuk) dan gelap (hitam sejuk). Pengguna memilih lewat saklar siang/malam di Beranda atau Pengaturan → Tampilan.
- **Ciri utama:** kartu saldo "prisma", dasar putih dengan kilau pastel seperti kartu hologram (air laut, biru es, persik, merah muda), teks tinta. Sama di kedua mode, jadi titik paling cerah di Beranda.
- **Bentuk khas:** kartu saldo dan kartu kantong bersudut asimetris (besar di kiri atas dan kanan bawah, kecil di dua sudut lain). Aksi di kartu saldo berupa kotak membulat, bukan lingkaran.
- **Aksen:** biru kobalt (terang) / kobalt muda (gelap) untuk tombol utama, chip terpilih, tab aktif dan tautan. Sengaja bukan merah atau hijau supaya tidak tertukar dengan arti uang. Tidak ada emas, tidak ada limau.
- **Tombol utama:** kobalt berteks putih (terang), kobalt muda berteks tinta (gelap). Hijau dan merah hanya untuk arti uang, kuning hanya untuk peringatan.
- **Tata letak:** kartu "bento" kaca dengan ukuran berbeda sesuai isi.
- **Huruf:** Bricolage Grotesque untuk judul dan saldo besar (berkarakter, muda), Geist untuk teks dan label (bersih). Angka tabular (`tnum`) di semua teks agar nominal sejajar. Onest di web.
- **Ikon:** Phosphor (MIT) gaya duotone untuk kategori dan antarmuka, gaya bold untuk aksi di kartu saldo (`PhosphorIcons.kt`).
- **Gerak:** lensa kaca di tab bar meluncur dengan pegas antar tab, bisa diseret dan melar mengikuti kecepatan; kilau menyapu kartu saldo sekali saat Beranda dibuka. Semua gerak mati bila "kurangi gerakan" aktif.

## Warna (tema bawaan Android, `FreshPalette.kt`)

| Token | Gelap | Terang | Dipakai untuk |
|---|---|---|---|
| Latar | `#0C0C11` + cahaya kobalt dan merah muda tipis | `#F5F5F7` + cahaya persik dan air laut lembut | latar layar (memberi kaca sesuatu untuk dibiaskan) |
| Teks utama (`Ink`) | `#F4F4F7` | `#121218` | judul, angka |
| Teks sekunder (`Dim`) | `#A2A2AF` | `#5E5E6B` | keterangan |
| Aksen (`Sky`) | `#8AA4FF` (kobalt muda) | `#2A4FE8` (kobalt) | tautan, sorotan |
| Aksi utama (`BankBlue`) | `#8AA4FF`, teks `#121218` | `#2A4FE8`, teks putih | tombol utama, chip terpilih |
| Kartu saldo | dasar `#F7F6FB` + kilau `#9EEFE5`, `#A9D2FF`, `#FFCFB8`, `#FFB3D6` | sama | satu-satunya kartu berwarna di Beranda |
| Pemasukan (`Mint`) | `#5BE6A8` | `#047857` | nominal masuk |
| Pengeluaran (`Coral`) | `#FF9B9B` | `#C62828` | nominal keluar |

Kontras (WCAG AA, dijaga `FreshPaletteContrastTest`): Dim terang 5,9:1 di latar, kobalt 5,7:1, putih di atas kobalt 6,2:1, kobalt muda 7,3:1 di kartu gelap, tinta di atas kobalt muda 7,9:1, teks redup kartu prisma paling rendah 5,7:1.
Tema kustom (Pro, Alam, Thumbelina, dan lainnya) tidak berubah warnanya; ikon dan huruf baru berlaku di semua tema.

## Warna lama (lavender, sebelum tema Prisma)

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
