# DRACK Wallet: konsep refresh ikon

Geometri final (crypto-1): huruf "D" dengan lubang heksagon (token/blok) dan heksagon kecil di dalamnya. Heksagon adalah bentuk baku blok/token/node dan bukan glyph B atau koin bulat generik. Semua bentuk berada dalam radius 31.2 unit dari pusat (batas zona aman 33).

Preview (deviceScaleFactor 2; kolom: persegi, lingkaran, squircle, 48px, 32px lingkaran; baris pertama = ikon lama):
- Putaran 1 (bentuk): `preview-light.png`, `preview-dark.png`
- Putaran 2 (aksen dompet kripto): `preview-crypto-light.png`, `preview-crypto-dark.png`
- Putaran 3 (warna, baris: lama, crypto-1 sebelumnya, 3 colorway): `preview-colors-light.png`, `preview-colors-dark.png`

## Putaran 3: colorway (rekomendasi: color-2 navy-amber)

Aturan: maksimum dua warna rata di atas latar, tanpa gradien/kilau/glow. Latar Android kini satu warna rata. Kontras dihitung WCAG; aksen tidak pernah menempel pada D (selalu ada celah warna latar dari lubang heksagon).

| Opsi | Latar | D | Aksen | D/latar | aksen/latar | aksen/D (dipisah celah) |
|---|---|---|---|---|---|---|
| color-1 navy-mint | `#0A1220` | `#5AA9F0` | `#34D399` | 7.47 | 9.75 | 1.31 |
| **color-2 navy-amber** | `#0A1220` | `#5AA9F0` | `#F5A623` | 7.47 | 9.25 | 1.24 |
| color-3 blue-white | `#0F63AE` | `#FFFFFF` | `#34D399` | 6.15 | 3.20 | 1.92 |

Sumber token (Color.kt): `#0A1220` NeutralDarkBackground, `#5AA9F0` PrimaryDark, `#34D399` IncomeDark, `#F5A623` ChartAmber, `#0F63AE` Primary600.

**color-2 navy-amber (DIPILIH).** Biru dingin + amber hangat adalah pasangan komplementer, sehingga heksagon menjadi satu-satunya titik fokus dan terbaca sebagai "koin emas/aset bernilai" tanpa glyph kripto yang dipakai semua orang. Hanya dua warna. Latar tetap Midnight seperti ikon lama (kenali-ulang) dan sama dengan latar gelap aplikasi, jadi ikon terasa satu keluarga dengan aplikasi. Amber di sini bukan WarningFill (`#F79009`), melainkan warna seri grafik, dipakai sebagai aksen merek.

**color-1 navy-mint.** Paling tenang dan paling dekat ke palet aplikasi (mint = pemasukan), tetapi biru dan mint sama-sama dingin sehingga tidak ada titik fokus tegas; terlihat lebih "fintech umum".

**color-3 blue-white.** Paling mencolok di layar gelap: D putih di atas ubin biru primer. Sederhana, tetapi mint di atas biru hanya 3.2:1 (lolos 3:1, paling lemah), dan ubin biru terang berbeda dari latar gelap aplikasi sehingga kurang selaras dengan UI dalam. Alternatif bila ingin ikon yang menonjol di launcher.

Layer monokrom Android tidak berubah (geometri sama, satu warna oleh sistem), tetap valid.

## Putaran 2 (arsip): `crypto-1-token.svg` dipilih; `crypto-2-strap-node.svg` terbaca seperti toggle; `crypto-3-keyhole.svg` mirip gembok/pin.

## Putaran 1 (arsip): `a-solid-drop.svg`, `b-coin-counter.svg`, `c-ledger-bars.svg`.
