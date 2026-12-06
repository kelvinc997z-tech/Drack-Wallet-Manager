# DRACK Wallet: ikon dibuat ulang (antislop)

Dibaca dari repo antislop asli (`antislop.md`, Part 1 sampai 3, Delivery Gate), bukan dari ringkasan. `antislop-pixel` tidak relevan (itu untuk mereproduksi UI web dari screenshot); aturan yang dipakai: R-01, R-04, R-11, R-13, R-20, R-22, R-23, R-29, R-30, R-31, R-37, Part 3 (dial, focal point, satu aksen, identity motif) dan Delivery Gate.

## Putaran terbaru: Dua Kartu diperkuat dengan rantai blok (menggantikan rekomendasi di bawah)

Pemilik menyukai `trio-2-dua-kartu` (dua kartu dompet bertumpuk miring), tetapi isyarat blockchain-nya terlalu lemah (satu heksagon). Dasar dua kartu dipertahankan persis; tiga variasi isyarat blockchain diuji. Preview: `preview-chain-light.png`, `preview-chain-dark.png` (2x; baris: ikon lama, trio-2 sebelumnya, tiga varian). Palet tetap dari DESIGN.md: latar `#14111F`, lavender `#A48BFA`, lavender muda `#D2C6FF`, satu aksen mint `#4ADE9B` (pertanyaan R-37 lama masih terbuka: hijau di DESIGN.md untuk uang masuk, di sini dipakai sebagai aksen kripto). Tanpa gradien, glow, kilau, bayangan; blok datar, bukan kubus isometrik.

| Varian | Cara membaca dompet + pasangan + blockchain |
|---|---|
| a. Mata Rantai `chain-a-mata-rantai.svg` | Dua kartu (dompet milik dua orang) dikaitkan oleh satu mata rantai mint besar di pertemuannya. |
| b. Blok Tertaut `chain-b-blok-tertaut.svg` | Dua kartu, masing-masing menampung satu blok bertakik, disambung satu tautan. |
| **c. Tiga Blok `chain-c-tiga-blok.svg` (DIPILIH)** | Dua kartu (dompet dua orang) dilewati satu rantai tiga blok mint yang bertaut, jelas "blok-bertaut-blok". |

Kontras: lavender/latar 6.77, lavender muda/latar 11.74, mint/latar 10.81. Celah rantai terhadap kartu 3 unit; blok radius 2, kartu radius 6, tautan lurus (satu keputusan: sudut kecil untuk benda kecil). Semua bentuk dalam radius 32.8 unit dari pusat (sudut kartu depan kanan bawah). Layer monokrom memotong kartu dengan jalur rantai (celah 2 unit antar-kartu dan 3 unit ke rantai), diperiksa dengan render: dua kartu, tiga blok dan tautan tetap terbaca.

### Audit mandiri

| Aturan / uji | a. Mata Rantai | b. Blok Tertaut | c. Tiga Blok |
|---|---|---|---|
| R-01 / R-13 gradien, glow | PASS | PASS | PASS |
| R-04 glyph generik (B, koin stok, gembok, perisai, kubus) | PASS | PASS | PASS |
| R-29 inti + satu aksen | PASS | PASS | PASS |
| Aksen hanya di momen kunci (Part 3) | FAIL: cincin mint besar mendominasi, kartu jadi latar | PASS | PASS |
| Terbaca sebagai blockchain | PARTIAL: satu mata rantai terbaca "tautan/link URL" seperti ikon hyperlink, bukan blockchain | FAIL: dua blok bertakik dan tautan menjadi gumpalan, tidak terbaca | PASS: tiga blok bertaut = rantai blok; ini paling jelas |
| Terbaca sebagai dompet + pasangan | PARTIAL: dua kartu tertutup cincin, terbaca ikon kamera/VR | FAIL: kartu hampir tertutup | PASS bersyarat: dua kartu miring tetap terlihat di kiri-atas dan kanan-bawah; terbaca "kartu" lebih dari "dompet" |
| 48px / 32px | PARTIAL: cincin terisi di 32px | FAIL: kabur | PARTIAL: di 32px tiga blok menjadi "garis putus-putus" mint, tautan 3 unit hilang (kurang dari 1px); masih terbaca sebagai pita mint di antara dua kartu |
| R-20 tukar logo | PARTIAL | FAIL | PASS bersyarat: dua kartu + rantai tiga blok khas, belum bisa dicek terhadap seluruh toko aplikasi |
| Ide terlemah | blockchain (terbaca "link") | semuanya | **Dompet**: dua kartu bukan siluet dompet; di 32px yang terbaca adalah "dua kartu dengan garis hijau" dan blok menjadi garis |
| Delivery Gate scoped | R-20 PARTIAL, tidak dipilih | R-20 FAIL, tidak dikirim | R-23 PASS (perintah eksplisit), R-25 PASS, R-31 PASS, R-35 PARTIAL (render Chromium + parse XML; build Android tidak dijalankan), R-37 PASS dengan satu pertanyaan terbuka |

**Rekomendasi: c.** Hanya varian ini yang membuat blockchain tidak salah dibaca dan tetap menyisakan dua kartu. Harga: jalur rantai memotong kartu sehingga kartu kehilangan sekitar sepertiga luasnya, dan di 32px rantai menyusut jadi pita mint. Inisial D tetap tidak ada.

---

## Putaran sebelumnya: tiga ide dalam satu tanda (dompet, kripto, pasangan)

Preview: `preview-trio-light.png`, `preview-trio-dark.png` (2x; baris: ikon lama, Berdua yang sebelumnya dipush, lalu tiga konstruksi baru). Aturan antislop dibaca ulang dari `antislop.md` (R-01, R-04, R-11 sampai R-13, R-20, R-29 sampai R-31, R-37, Part 3, Delivery Gate). Palet tetap dari DESIGN.md: latar `#14111F`, lavender `#A48BFA`, lavender muda `#D2C6FF`, satu aksen mint `#4ADE9B`. Pertanyaan R-37 yang masih terbuka: DESIGN.md mencadangkan hijau untuk uang masuk; di sini mint dipakai sebagai satu-satunya aksen untuk simpul kripto.

Prinsip: tiga ide tidak ditumpuk, tetapi diberi hierarki. **Dompet** = siluet (wadah). **Pasangan** = wadah itu terbelah dua warna. **Kripto** = satu simpul heksagon mint di titik pertemuan kedua belahan. Satu gerakan: simpul itu sekaligus kancing dompet, titik temu dua orang, dan bentuk blok kripto.

| Konstruksi | Cara membaca ketiga ide dalam satu kalimat |
|---|---|
| **1. Dompet Berdua** `trio-1-dompet-berdua.svg` (DIPILIH) | Satu dompet persegi panjang terbelah dua (Anda dan pasangan) dan dikancing oleh sebuah simpul heksagon mint. |
| 2. Dua Kartu `trio-2-dua-kartu.svg` | Dua kartu dompet bertumpuk miring (dua orang) dengan simpul heksagon mint di area tumpang tindih. |
| 3. Dua Heksagon `trio-3-dua-heksagon.svg` | Dua blok heksagon yang beririsan (dua orang, rantai blok) dengan simpul mint di irisannya. |

Bahasa bentuk (R-11): sudut luar dompet radius 6, sisi heksagon lurus, celah antarbentuk 4 unit, tanpa pil. Tanpa gradien, glow, kilau, bayangan.

Kontras (WCAG): lavender/latar 6.77, lavender muda/latar 11.74, mint/latar 10.81. Semua bentuk dalam radius 32.2 unit dari pusat (batas 33; sudut dompet paling jauh). Layer monokrom: tiga bentuk hitam dengan celah 4 unit, valid.

### Audit mandiri

| Aturan / uji | 1 Dompet Berdua | 2 Dua Kartu | 3 Dua Heksagon |
|---|---|---|---|
| R-01 gradien/glow/orb | PASS | PASS | PASS |
| R-04 glyph generik (bintang, kilat, berlian, kubus, gembok/perisai, B, koin stok) | PASS: heksagon datar bukan kubus 3D, bukan koin berlogo | PASS | PARTIAL: dua heksagon beririsan dekat ke "logo blockchain generik" |
| R-11 radius | PASS | PASS | PASS (tanpa radius, lurus) |
| R-29 2-3 inti + 1 aksen | PASS | PASS | PASS |
| R-30 tiruan produk populer | PASS: tidak meniru logo yang saya kenal | PARTIAL: dua kartu bertumpuk umum di aplikasi bank | PARTIAL: mirip diagram Venn |
| R-20 uji tukar logo | PASS bersyarat: belahan dompet + kancing heksagon khas, tetapi saya tidak bisa memeriksa seluruh toko aplikasi | FAIL: terbaca seperti ikon kamera/kartu generik | PARTIAL |
| Part 3 satu fokus, satu aksen, identity motif | PASS: simpul mint di tengah, berulang jadi motif "dua yang bertemu di satu simpul" | PASS | PASS |
| Sterile default | PASS | PASS | PASS |
| Terbaca 48px/32px | PASS: persegi panjang dua warna dan titik mint terlihat di 32px (hex kecil ~3.5px) | PARTIAL: di 32px tumpukan jadi gumpalan | PARTIAL: di 32px dua heksagon menyatu |
| Ide terlemah | **Kripto**: di 32px simpul hanya titik mint, bisa dibaca sebagai kancing biasa, tidak jelas kripto tanpa konteks. **Dompet**: siluet adalah persegi panjang polos, tanpa lipatan atau saku, sehingga bisa dibaca panel/tombol ganda. Inisial D hilang. | **Dompet** (kartu bukan dompet) | **Dompet** (tidak ada sama sekali) |
| Delivery Gate scoped | R-23 PASS (perintah eksplisit), R-25 PASS, R-35 PARTIAL (render Chromium dan parse XML; build Android tidak dijalankan), R-37 PASS dengan satu pertanyaan terbuka, R-31 PASS (alasan per bentuk di atas) | R-20 FAIL, tidak dikirim | tidak dikirim |

Catatan jujur: tiga ide penuh tidak bisa terbaca di 32px sebagai tiga hal terpisah. Yang terbaca di 32px hanya "wadah dua warna dengan satu titik hijau". Hierarki yang dipakai: dompet + pasangan di siluet, kripto sebagai satu aksen. Orang yang belum tahu aplikasinya tidak akan menyebut ini "kripto" dari ikon saja; konteks (nama, deskripsi toko) yang menutup itu.

**Rekomendasi: konstruksi 1.** Satu-satunya yang tidak gagal di satu pun aturan dan tetap memuat ketiga ide dalam satu gerakan. Harganya: inisial D (kenali-ulang dari ikon lama) hilang sepenuhnya, jadi ini perubahan besar, bukan "sedikit redesign". Bila D harus dipertahankan, kembali ke Berdua (di bawah), yang tidak memuat dompet dan kripto.

---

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

## Rekomendasi putaran sebelumnya (digantikan oleh putaran terbaru di atas)

Konsep 1 (Berdua). Hanya konsep ini yang punya ide milik DRACK (Ruang Pasangan) dan lolos tes "tukar logo". Konsep 3 paling jelas sebagai huruf D tetapi gagal tes identitas. Risikonya nyata: pengguna lama mengenal satu D tunggal; Berdua adalah perubahan besar, bukan "sedikit redesign". Jika pemilik ingin kenali-ulang satu D, konsep 2 adalah jalan tengah.
