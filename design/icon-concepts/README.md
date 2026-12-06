# DRACK Wallet: ikon dibuat ulang (antislop)

Dibaca dari repo antislop asli (`antislop.md`, Part 1 sampai 3, Delivery Gate), bukan dari ringkasan. `antislop-pixel` tidak relevan (itu untuk mereproduksi UI web dari screenshot); aturan yang dipakai: R-01, R-04, R-11, R-13, R-20, R-22, R-23, R-29, R-30, R-31, R-37, Part 3 (dial, focal point, satu aksen, identity motif) dan Delivery Gate.

## Koreksi atas putaran sebelumnya

Putaran 1 sampai 3 memakai biru `#5AA9F0` + mint/amber karena saya mengambil palet dari `ui/theme/Color.kt`. Itu salah arah. Arah desain resmi ada di `DESIGN.md` (R-37): satu-satunya warna merek adalah **lavender**; hijau hanya untuk uang masuk, kuning hanya untuk peringatan; `Glass.kt` (`BankBlue` `#A48BFA`, "selaras web") memakai lavender yang sama. Ikon biru + amber melanggar arah itu (amber = peringatan). Putaran ini dibangun ulang dari `DESIGN.md`. File putaran lama tetap ada di folder ini sebagai arsip.

## Design Read (R-37, Part 3)

Reading this as: ikon aplikasi keuangan pribadi + Ruang Pasangan + investasi/kripto, untuk pengguna Indonesia sehari-hari (HP, layar utama campur ikon warna-warni), bahasa visual tenang-rapi-ramah (kepribadian di DESIGN.md), dial **ENERGY 2 / RHYTHM 1 / MOTION 1** (ikon statis; ENERGY 2 karena harus menonjol di antara ikon lain tanpa berteriak).

Keputusan yang saya ambil sendiri, karena tidak ada brief ikon: R-23 meminta konfirmasi sebelum membuat logo, tetapi pemilik sudah memerintahkan pembuatan ulang secara eksplisit, jadi dibuat langsung. Tetap dibaca sebagai draf sampai pemilik memilih.

## Satu ide

Yang paling khas dari DRACK dibanding aplikasi catatan uang lain adalah **Ruang Pasangan**: dua orang, satu ruang uang. Itu yang dijadikan ide: huruf D yang ada dua, berhadapan, dengan satu garis di tengah sebagai ruang bersama.

## Palet (R-29, R-01) dan alasannya

| Warna | Hex | Peran | Sumber |
|---|---|---|---|
| Latar | `#14111F` | netral gelap berwarna ungu-hitam | teks-di-atas-aksen di DESIGN.md |
| Lavender merek | `#A48BFA` | inti 1 | `BankBlue` (Glass.kt), aksi utama DESIGN.md |
| Lavender muda | `#D2C6FF` | inti 2 | `--cta` web |
| Mint (aksen, satu momen) | `#4ADE9B` | garis ruang bersama | `--mint` web |

Tanpa gradien, glow, kilau, bayangan, atau orb. Gradasi di DESIGN.md hanya untuk kartu saldo, dan ikon bukan kartu saldo.
Kontras (WCAG): lavender/latar 6.77, lavender muda/latar 11.74, mint/latar 10.81. Antar-warna isi tidak menempel (celah latar 2 unit), karena itu kontras mint/lavender (1.6) tidak masalah.

**Tabrakan dengan arah (R-37, harus dijawab pemilik):** DESIGN.md mencadangkan hijau untuk "uang masuk". Garis mint di ikon dibaca sebagai uang masuk ke ruang bersama, tetapi itu tafsiran. Pilihan: pertahankan mint (satu aksen, satu momen), atau jatuhkan dan pakai dua lavender saja (garis tengah lavender muda).

## Preview

`preview-antislop-light.png`, `preview-antislop-dark.png` (2x; kolom: persegi, lingkaran, squircle, 48px, 32px; baris: ikon lama, heksagon biru+amber yang sebelumnya dipush, lalu tiga konsep).

## Tiga konsep

Bahasa bentuk (satu keputusan, R-11): bentuk besar adalah lengkung D penuh; setiap sudut persegi di tepi dalam berradius 4 unit; jarak antarbentuk 2 unit; tidak ada pil.

**1. Berdua (`antislop-1-berdua.svg`, DIPILIH).** Dua D berhadapan: kiri lavender muda, kanan lavender merek, garis mint di tengah. Alasan satu baris per keputusan (R-31): dua D = milik Anda dan pasangan, garis tengah = ruang uang bersama, mint = uang masuk, lavender = satu-satunya warna merek, latar `#14111F` = pasangan warna yang sudah dipakai tombol utama aplikasi. Layer monokrom: tiga bentuk hitam dengan celah, valid.

**2. Sisa (`antislop-2-sisa.svg`).** Satu D dipotong satu garis horizontal; atas lavender (terpakai), bawah mint (sisa saldo). Alasan: anggaran adalah fitur inti. Monokrom: dua bentuk, valid.

**3. Tombol (`antislop-3-tombol.svg`).** Ubin lavender polos, D gelap, titik mint di lengkung D. Alasan: meniru pasangan warna tombol utama aplikasi (lavender + teks `#14111F`). Monokrom: D dengan lubang bulat (titik dilepas), valid.

## Audit mandiri (aturan asli antislop)

| Aturan | 1 Berdua | 2 Sisa | 3 Tombol |
|---|---|---|---|
| R-01 gradien/glow/palet bawaan | PASS: nol gradien, palet dari merek | PASS | PASS |
| R-04 ikon generik (bintang, kilat, berlian, kubus, orb, Lucide) | PASS: tidak ada glyph generik | PASS | PASS |
| R-13 glow, R-12 bayangan | PASS: tidak ada | PASS | PASS |
| R-11 radius seragam/pil | PASS: radius 4 hanya di sudut dalam, lengkung D, tidak ada pil | PASS | PASS |
| R-29 maks 2-3 inti + 1 aksen | PASS: 2 lavender + 1 mint | PASS: lavender + mint (mint seluas 35%, di batas wajar) | PASS |
| R-30 tiruan produk populer | PASS: tidak meniru logo yang saya kenal | PASS | PARTIAL: ubin satu warna + huruf mirip banyak ikon "monogram", tetapi warnanya milik DRACK |
| R-31 alasan satu baris | PASS: tertulis di atas | PASS | PASS |
| R-20 / tes tukar logo ("masih unik tanpa nama?") | PASS bersyarat: bentuk dua D + garis tengah tidak cocok dengan aplikasi keuangan lain yang saya tahu, tetapi saya tidak bisa memeriksa semua toko aplikasi | PARTIAL: D terbelah mirip ikon progres/anggaran umum | FAIL: tanpa nama, ini D di ubin ungu; identitas hanya dari warna |
| Part 3 satu fokus | PASS: garis mint | PASS | PASS: titik mint |
| Part 3 satu aksen, bukan nol/di mana-mana | PASS | PARTIAL: aksen luas | PASS |
| Part 3 identity motif | PASS: "dua yang berbagi satu garis" bisa diulang (splash, widget, empty state Ruang Pasangan) | PARTIAL | FAIL |
| Sterile default | PASS: ada satu ide yang bisa diingat | PASS | FAIL: aman tetapi hambar |
| Terbaca di 48px/32px | PASS: dua setengah bulat + garis tetap terlihat | PASS: dua blok tetap terlihat | PASS: paling jelas |
| Zona aman <=33 unit | PASS: maksimum 26 unit (x) dan 21.9 (sudut), dihitung | PASS | PASS (31.2 di sudut) |
| Keterbacaan sebagai huruf D | RISIKO: dibaca sebagai "dua D"/pil terbelah, bukan satu D tunggal; ini harga dari ide | PASS | PASS |
| R-37 arah (DESIGN.md) | PASS dengan satu pertanyaan terbuka (mint = uang masuk) | sama | sama |

Delivery Gate (scoped, ikon saja): Hard Gate R-02/R-17/R-18/R-24/R-26/R-28 tidak berlaku (tidak ada teks, statistik, tautan, kontrol); R-23 PASS (perintah eksplisit); R-25 PASS (kontras di atas); R-35 PARTIAL (SVG dirender di Chromium dan XML diparse, build Android tidak dijalankan); R-37 PASS dengan satu pertanyaan terbuka. Block 2 R-01/R-04/R-12/R-13/R-22 PASS untuk konsep 1. Block 3 dial, fokus, satu aksen, motif, Design Read: yes. Block 4 R-11, R-20 (bersyarat), R-29, R-30, R-31: no untuk konsep 1.

## Rekomendasi

Konsep 1 (Berdua). Hanya konsep ini yang punya ide milik DRACK (Ruang Pasangan) dan lolos tes "tukar logo". Konsep 3 paling jelas sebagai huruf D tetapi gagal tes identitas. Risikonya nyata: pengguna lama mengenal satu D tunggal; Berdua adalah perubahan besar, bukan "sedikit redesign". Jika pemilik ingin kenali-ulang satu D, konsep 2 adalah jalan tengah.
