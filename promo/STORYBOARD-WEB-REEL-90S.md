# Storyboard — DrackWebReel (web drack.site, 90 detik)

Komposisi `DrackWebReel`: 1080×1920, 60 fps, 5400 frame. Kode: `src/web/WebReel.tsx` + `src/web/kit.tsx`.
Semua layar = tangkapan layar asli web (`web/`, mode demo, Bahasa Indonesia) di `public/web-reel/`.
Audio: `music/bed.mp3` (disintesis `tools/make_music.py`) + SFX lokal (`tools/make_sfx.py`). Tanpa VO.
Slot VO: isi `src/web/vo-manifest.json` (`enabled: true`, `files: { "w03": "vo-web/w03.mp3", ... }`); musik turun otomatis, VO mulai 18 frame setelah adegan dimulai.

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
