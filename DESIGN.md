# DRACK Wallet: arah desain

Satu bahasa visual untuk landing page (`web/src/Landing.tsx`), dasbor web (`web/src/`) dan aplikasi Android (`app/`).
Aturan antislop (filter anti "AI slop") dipakai di atas arah ini.

## Identitas: "Embun Segar"

- **Kepribadian:** minimalis tapi tidak polos, segar dan kekinian. Latar lapang dan tenang, lalu blok warna pastel yang dipakai dengan berani, dihias bulatan organik, garis lengkung tipis, titik dan bintang kecil, serta setangkai daun di kartu saldo. Tetap aplikasi uang yang rapi dan bisa dipercaya.
- **Mode:** terang (latar krem terang yang lapang) dan gelap (grafit). Pengguna memilih lewat saklar siang/malam di Beranda atau Pengaturan → Tampilan. Blok pastel tetap pastel di mode gelap, dengan teks tinta gelap.
- **Susunan Beranda:** sapaan besar ("Halo, **Nama!**"), kartu saldo hijau pucuk dengan tombol pil hitam "Catat pengeluaran", tiga ubin aksi warna (Pemasukan mentega, Transfer lavender, Analisis senja) dengan tombol bulat hitam, ringkasan bulan dengan dua ubin statistik pastel, lalu transaksi terbaru di kartu putih.
- **Kartu putih:** lembaran kaca putih bersudut lebar dengan bayangan lembut (`embunSurface`). Kartu warna: `freshBlock` di `CleanHome.kt`.
- **Tombol:** tombol utama dan chip terpilih berupa pil hitam berteks putih (terang) / pil gading berteks tinta (gelap).
- **Status:** hijau/merah untuk uang masuk/keluar; merah, oranye, kuning hanya untuk penanda kecil (titik, garis tipis).
- **Huruf:** Outfit (geometris, bulat, ringan) untuk semuanya. Angka besar memakai berat tipis; judul memakai kata terakhir tebal ("Total Nilai **Aset**", lihat `emphasis()` di `FreshType.kt`). Angka tabular (`tnum`) di semua gaya. Onest di web.
- **Ikon:** Phosphor (MIT) gaya regular, garis tipis tunggal (`PhosphorIcons.kt`).
- **Gerak:** lensa kaca cair di tab bar meluncur dengan pegas antar tab, bisa diseret dan melar mengikuti kecepatan; kilau tipis menyapu kartu saldo sekali saat Beranda dibuka; ubin mengecil sedikit saat ditekan. Semua gerak mati bila "kurangi gerakan" aktif.

## Warna (tema bawaan Android, `FreshPalette.kt`)

| Token | Gelap | Terang | Dipakai untuk |
|---|---|---|---|
| Latar | `#0E1110` + cahaya pucuk dan lavender sangat tipis | `#F3F2EC` + cahaya pucuk dan mentega | latar layar |
| Teks utama (`Ink`) | `#EDF0EB` | `#161A17` | judul, angka |
| Teks sekunder (`Dim`) | `#9AA49D` | `#50564F` | keterangan, ikon tab tidak aktif |
| Aksen (`Sky`) | `#A8C5B1` | `#3E5F4B` | tautan, sorotan kecil |
| Aksi utama (`BankBlue`) | `#ECEFEA`, teks `#161A17` | `#161A17`, teks putih | tombol pil utama |
| Pucuk | `#BFE6CB` (hiasan `#9DD4AE`) | sama | kartu saldo, ubin pemasukan |
| Mentega | `#F7E3A1` (hiasan `#F0CF6C`) | sama | ubin Pemasukan |
| Lavender | `#CCD0F6` (hiasan `#AAB1EE`) | sama | ubin Transfer, kartu total kantong |
| Senja | `#F9C8B0` (hiasan `#F3A986`) | sama | ubin Analisis, ubin pengeluaran |
| Teks di blok pastel | `#161A17` / `#3C443E` | sama | selalu gelap |
| Status | `#E5484D`, `#F08C3A`, `#E6C229` | sama | titik dan garis tipis saja |
| Pemasukan (`Mint`) | `#5BE6A8` | `#047857` | nominal masuk |
| Pengeluaran (`Coral`) | `#FF9B9B` | `#C62828` | nominal keluar |

Kontras (WCAG AA, dijaga `FreshPaletteContrastTest`): Dim terang 6,7:1 di latar, hijau tua 6,4:1, tinta di blok pastel 11,6 sampai 13,8:1, teks sekunder di blok pastel 6,6:1 ke atas, Dim gelap 6,5:1 di kartu.
Tema kustom (Pro, Alam, Thumbelina, dan lainnya) tidak berubah warnanya maupun susunannya; ikon dan huruf baru berlaku di semua tema.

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
- **Ikon:** satu set per platform (lucide di web, Phosphor gaya regular, garis tipis, di Android). Panah transaksi sama di semua platform: pengeluaran naik (uang keluar), pemasukan turun (uang masuk), transfer dua arah.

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
