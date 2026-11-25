# Storyboard — DrackWebReel (web drack.site, 90 detik)

Komposisi `DrackWebReel`: 1080×1920, 60 fps, 5400 frame. Kode: `src/web/WebReel.tsx` + `src/web/kit.tsx`.
Semua layar = tangkapan layar asli web (`web/`, mode demo, Bahasa Indonesia) di `public/web-reel/`.
Audio: `music/bed.mp3` (disintesis `tools/make_music.py`) + SFX lokal (`tools/make_sfx.py`) + VO ElevenLabs (Sarah, `eleven_multilingual_v2`).
VO: naskah `web-vo-script.json` → `ELEVENLABS_API_KEY=proxy python3 tools/make_vo.py web` → `public/vo-web/*.mp3` + `src/web/vo-manifest.json`. Musik turun selama VO (dari durasi di manifest), VO mulai 18 frame setelah adegan dimulai. File yang sudah ada dilewati (FORCE=1 untuk membuat ulang).

Transisi (overlap, durasi total tetap 5400 frame; adegan lama tetap dirender selama transisi masuk adegan baru):
- w01→w02 (24 f): teks pembuka zoom-through + blur, landing terbuka dari lingkaran.
- w02→w10, w10→w11 (18–20 f): "pindah tab" — bingkai browser diam, halaman baru didorong masuk dari arah menu tujuan di pill nav, halaman lama bergeser 35% + meredup + blur ringan; judul lama naik keluar, judul baru naik masuk. Utang→Aset dan DeFi→Ringkasan bergerak ke kanan (menu di kiri).
- dalam w11: klik tombol bulan, lingkaran gelap melebar dari tombol (68 f).
- w11→w12 (24 f): kembali terang lewat lingkaran dari tengah.
- w12→w13 (24 f): kartu akhir naik dari bawah seperti lembar.

Render: `REMOTION_CHROME=/opt/pw-browsers/chromium npm run render:web -- --chrome-mode=headless-shell --browser-executable=/opt/pw-browsers/chromium`

| # | Waktu | Teks di layar | Visual |
|---|-------|---------------|--------|
| w01 | 0:00–0:05 | Uang harian Anda, kini rapi di browser. / DRACK Wallet untuk web | Latar hitam, kata naik satu per satu, logo. |
| w02 | 0:05–0:12 | drack.site — Buka dari laptop mana pun. / Masuk dengan akun yang sama seperti di HP. | Jendela browser: hero landing dengan latar fluid WebGL, zoom pelan; HP dengan landing versi seluler masuk dari kanan. |
| w03 | 0:12–0:22 | Ringkasan — Semua saldo di satu layar. / Total aset, pemasukan, pengeluaran, dan batas belanja. | Dasbor penuh, lalu zoom ke kartu hitam (label "Total aset"), kalender ("Kalender"), transaksi terbaru. |
| w04 | 0:22–0:31 | Transaksi — Catat dalam hitungan detik. / Klik + Baru, isi nominal, pilih kategori, simpan. | Daftar transaksi, kursor klik "+ Baru", modal Catat Transaksi; label tab keluar/masuk/transfer dan "Pilih kategori". |
| w05 | 0:31–0:44 | Planner — Satu minggu, semua agenda uang. / Rencana, tagihan, berulang, debt, lend, dan pengeluaran. | Timeline minggu dengan baris jenis, label "Hari ini" pada garis hari ini, panel hitam "Berikutnya"; klik "+ Rencana", form "Servis motor", Simpan, rencana tampil di timeline. |
| w06 | 0:44–0:54 | Analisis · Klepon 2.0 — Lihat ke mana uang Anda pergi. / Skor kesehatan, pola belanja, dan saran langkah hemat. | Halaman Analisis, klik "Analisis dengan Klepon", hasil: skor kesehatan, rekomendasi; lalu grafik 6 bulan terakhir. |
| w07 | 0:54–1:00 | Debt & Lend — Utang dan piutang, tercatat rapi. / Bayar sebagian, tambah pokok, tandai lunas. | Halaman Utang & Piutang, label hijau "Debt" dan merah "Lend". |
| w08 | 1:00–1:04.5 | Rekening & Kantong — Pisahkan uang sesuai tujuan. / Rekening untuk dipakai, kantong untuk ditabung. | Daftar aset, label tab Rekening & Kantong. |
| w09 | 1:04.5–1:10.5 | Ruang Pasangan — Satu ruang untuk berdua. / Kas bersama, impian, dan daftar belanja. | Ruang terhubung (nama ruang bisa diubah), klik tab Impian lalu Belanja. |
| w10 | 1:10.5–1:15 | DeFi Wallet — Pantau dompet kripto Anda. / Mode pantau saja. Frasa pemulihan tetap di ponsel. | Halaman DeFi Wallet (mode pantau, ikon Bitcoin di navigasi), label "Kunci tidak keluar dari HP". |
| w11 | 1:15–1:21 | Tampilan — Terang atau gelap. / Ganti dengan satu klik, transisinya halus. | Kursor klik tombol bulan, lingkaran gelap melebar dari tombol (seperti transisi tema di web). |
| w12 | 1:21–1:25 | Di layar kecil — Tetap rapi di HP. / Satu akun untuk HP dan web. | Tiga HP: Ringkasan, Planner, Analisis versi seluler. |
| w13 | 1:25–1:30 | DRACK Wallet / drack.site / Satu akun untuk HP dan web. / Buka drack.site / © PT DRACK THINGS INDONESIA | Kartu akhir hitam, logo, CTA. |

## Naskah VO

- w01: Uang harian Anda, kini rapi di browser.
- w02: Buka drack dot site dari laptop, dengan akun yang sama seperti di HP.
- w03: Ringkasan menampilkan total aset, pemasukan, pengeluaran, dan batas belanja, lengkap dengan kalender dan transaksi terbaru.
- w04: Untuk mencatat, klik Baru, isi nominal, pilih kategori, lalu simpan.
- w05: Di Planner, rencana, tagihan, transaksi berulang, serta jatuh tempo utang dan piutang tersusun dalam satu minggu. Rencana baru langsung tampil di timeline.
- w06: Klepon dua titik nol membaca keuangan Anda: skor kesehatan, pola belanja, tren enam bulan, dan saran langkah hemat.
- w07: Utang dan piutang tercatat rapi, dari bayar sebagian sampai lunas.
- w08: Pisahkan uang di rekening dan kantong.
- w09: Ruang Pasangan: kas bersama, impian, dan daftar belanja berdua.
- w10: DeFi Wallet memantau dompet kripto, tanpa kunci privat.
- w11: Mode terang atau gelap, cukup satu klik.
- w12: Tetap rapi di layar HP.
- w13: Satu akun untuk HP dan web. Drack dot site.
