# DRACK Wallet: konsep refresh ikon

Satu aturan untuk semua opsi: pertahankan monogram "D" dan latar "Midnight" (kenali-ulang), buang gradien biru-ke-mint, kilau, dan tetesan yang menggantung di luar huruf (itu keluar dari zona aman 66dp). Warna diambil dari token aplikasi, bukan nilai baru.

Preview (deviceScaleFactor 2; kolom: persegi, lingkaran, squircle, 48px, 32px lingkaran; baris pertama = ikon saat ini):
`preview-light.png`, `preview-dark.png`

## Token

| Token | Hex | Sumber |
|---|---|---|
| Huruf D | `#5AA9F0` | `PrimaryDark` (Color.kt) |
| Aksen | `#34D399` | `IncomeDark` (Color.kt) |
| Latar atas-kiri | `#111B2E` | `NeutralDarkSurface` |
| Latar bawah-kanan | `#0A1220` | `NeutralDarkBackground` |

Kontras (WCAG): D di atas latar 7.47:1, mint di atas latar 9.75:1. Mint di atas biru hanya 1.31:1, sebab itu aksen selalu dipisah celah warna latar (cincin 4.5 unit) dan tidak pernah menempel langsung ke huruf.

## Opsi

**A. Solid Drop (rekomendasi).** D flat, lubang tetesan dipertahankan, tetesan mint kecil di dalam lubang. Alasan: tetesan adalah hal paling dikenali dari ikon lama; sekarang ia punya makna (nilai yang mengalir ke dalam dompet) dan tidak lagi "memercik" di luar huruf. Paling kecil perubahannya, paling aman untuk pengguna lama. Di 48px masih terbaca; di 32px tetesan dalam menjadi titik, dan siluet D berlubang tetap jelas.

**B. Coin Counter.** Lubang D menjadi lingkaran dengan koin mint di dalamnya. Paling sederhana dan paling kuat di ukuran kecil, tetapi melepas tetesan, jadi kesinambungan dengan ikon lama berkurang dan mirip tombol radio/target.

**C. Ledger Bars.** D diiris tiga pita (seperti tumpukan uang/baris buku besar), pita tengah memiliki penanda mint. Paling berbeda dan paling "keuangan", tetapi terlalu jauh dari "sedikit redesign" dan irisan menjadi noise di 32px.

## Catatan anti-klise

Tanpa gradien ungu/biru, kilau, orb, atau percikan. Setiap elemen punya alasan: D = DRACK, lubang tetesan = merek lama, mint = warna pemasukan di aplikasi.
