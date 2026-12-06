# DRACK Wallet: konsep refresh ikon

Satu aturan untuk semua opsi: pertahankan monogram "D" dan latar "Midnight" (kenali-ulang), buang gradien biru-ke-mint, kilau, dan tetesan yang menggantung di luar huruf (itu keluar dari zona aman 66dp). Warna diambil dari token aplikasi, bukan nilai baru.

Preview (deviceScaleFactor 2; kolom: persegi, lingkaran, squircle, 48px, 32px lingkaran; baris pertama = ikon saat ini):
- Putaran 1: `preview-light.png`, `preview-dark.png`
- Putaran 2 (aksen dompet kripto): `preview-crypto-light.png`, `preview-crypto-dark.png`

## Token

| Token | Hex | Sumber |
|---|---|---|
| Huruf D | `#5AA9F0` | `PrimaryDark` (Color.kt) |
| Aksen | `#34D399` | `IncomeDark` (Color.kt) |
| Latar atas-kiri | `#111B2E` | `NeutralDarkSurface` |
| Latar bawah-kanan | `#0A1220` | `NeutralDarkBackground` |

Kontras (WCAG): D di atas latar 7.47:1, mint di atas latar 9.75:1. Mint di atas biru hanya 1.31:1, sebab itu aksen selalu dipisah celah warna latar dan tidak pernah menempel langsung ke huruf. Semua bentuk berada dalam radius 31.2 unit dari pusat (batas 33).

## Putaran 2: aksen dompet kripto (rekomendasi: crypto-1)

**crypto-1, Token (`crypto-1-token.svg`, DIPILIH).** Lubang D berbentuk heksagon bersegi (token/blok), berisi heksagon mint. Alasan: heksagon adalah bentuk baku blok/token/node dan tidak dimiliki satu koin pun (bukan huruf B, bukan lingkaran koin generik). Ukuran dan posisi lubang sama dengan tetesan lama, sehingga D tetap terbaca sebagai D yang sama dan ikon lama masih dikenali. Paling jelas di 48px dan 32px: siluet segi enam tetap tegas dan titik mint tetap terlihat. Layer monokrom: D berlubang heksagon plus heksagon dalam, dipisah celah.

**crypto-2, Strap + Node (`crypto-2-strap-node.svg`).** Slot pil (tali/kartu dompet) dan simpul bulat bermint di sisi kanan D (rantai/node). Ide dompetnya jelas, tetapi di ukuran kecil terbaca seperti tombol toggle dan D kehilangan lubangnya, jadi kenali-ulang paling lemah. Tidak dipilih.

**crypto-3, Keyhole (`crypto-3-keyhole.svg`).** Lubang kunci di dalam D dengan titik mint (kustodi mandiri: kunci Anda). Pesan "non-kustodian" kuat, tetapi mirip ikon gembok/pin peta dan lubang menjadi sempit di 32px. Cadangan yang baik bila ingin menekankan keamanan.

## Putaran 1 (arsip)

**A. Solid Drop** (`a-solid-drop.svg`): tetesan mint di lubang tetesan. Aman, tetapi tidak berkaitan dengan dompet kripto. **B. Coin Counter** (`b-coin-counter.svg`): lubang bulat dengan koin mint, mirip tombol radio. **C. Ledger Bars** (`c-ledger-bars.svg`): D diiris tiga pita, terlalu jauh dari "sedikit redesign".

## Catatan anti-klise

Tanpa gradien, kilau, glow neon, orb, percikan, atau glyph B. Setiap elemen punya alasan: D = DRACK, heksagon = token/blok on-chain, mint = warna pemasukan di aplikasi.
