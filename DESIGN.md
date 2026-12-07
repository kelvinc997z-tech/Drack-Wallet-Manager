# DRACK Wallet: arah desain

Satu bahasa visual untuk landing page (`web/src/Landing.tsx`), dasbor web (`web/src/`) dan aplikasi Android (`app/`).
Aturan antislop (filter anti "AI slop") dipakai di atas arah ini.

## Identitas

- **Kepribadian:** tenang, rapi, ramah. Uang terasa terkendali, bukan menegangkan.
- **Aksen:** lavender, satu-satunya warna merek. Hijau dan merah hanya untuk arti uang (masuk/keluar), kuning hanya untuk peringatan.
- **Tata letak:** kartu "bento" dengan ukuran berbeda sesuai isi (pilihan pemilik, lihat Catatan pengecualian).
- **Huruf:** Onest (web, landing memakai Inter untuk teks panjang), font sistem di Android.

## Warna

| Token | Gelap | Terang | Dipakai untuk |
|---|---|---|---|
| Aksen teks/tautan (`--sky`, `Sky`) | `#C4B5FD` | `#6D4AE8` | tautan, ikon aktif, angka sorotan |
| Aksi utama (`BankBlue`, tombol app) | `#A48BFA`, teks `#14111F` | `#6D4AE8`, teks putih | tombol utama, FAB, indikator tab |
| CTA dasbor web (`--cta`) | putih, teks `#111114` | `#111114`, teks putih | tombol paling penting di satu layar |
| Pemasukan (`Mint`, `--mint`) | `#4ADE9B` / `#5BE6A8` | `#047857` | nominal masuk |
| Pengeluaran (`Coral`, `--coral`) | `#FF8A8A` / `#FF9B9B` | `#B91C1C` | nominal keluar |
| Peringatan (`Warn`, `--amber`) | `#F5C451` | `#B45309` / `#D97706` | batas anggaran, jatuh tempo |
| Fokus keyboard (`--focus`) | `#C4B5FD` | `#6D4AE8` | cincin fokus |

Semua pasangan teks di atas lulus WCAG AA (dicek dengan `contrast-check.py` antislop):
`#C4B5FD` di `#161B24` 9,35:1 · `#6D4AE8` di putih 5,53:1 · `#6D4AE8` di `#ECECF1` 4,70:1 · teks `#14111F` di `#A48BFA` 6,77:1 · putih di `#6D4AE8` 5,53:1.

Gradasi hanya di satu tempat per layar: kartu saldo utama (banner Ringkasan web, kartu saldo Beranda app, latar widget). Kartu lain polos.

## Bentuk

- **Radius:** kartu 28 dp/px, kontrol (field, ubin ikon) 18, lencana 10 (lebih bulat sejak gaya Apple). Bentuk pil hanya untuk tombol, chip filter, dan tab bar.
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
