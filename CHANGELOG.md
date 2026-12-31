# Catatan Pembaruan — DRACK Wallet Manager

Semua pembaruan yang dikerjakan, diurutkan dari yang terbaru. Setiap bagian merujuk ke
Pull Request (PR) di GitHub. Cara memasukkan ke aplikasi: merge PR ke `main`, lalu di
Google AI Studio buka **GitHub Sync → Pull → Build**.

---

## 1.1.91

- Buka tagihan langsung dari checkout DRACK Pay di Android, pindai QR, atau tempel tautan tagihan. Membuka tagihan tidak mengirim dana.
- Tinjau penerima, nominal dan biaya sebelum membayar dengan KAS di Kaspa Mainnet atau USDT di BNB Smart Chain. DeFi memantau konfirmasi dan menyimpan pembayaran tertunda.
- Pembelian Kaspa tetap tersedia secara terpisah di menu Beli.

## 1.1.90

- DeFi meminta izin kamera saat pengguna mengetuk Pindai. Foto nota memakai izin yang sama. Jika akses ditolak, pengguna dapat membuka pengaturan aplikasi.
- Beli menampilkan estimasi USDT ke KAS dari StealthEX tanpa kode. Pengajuan order dan pengiriman dana melalui StealthEX dihapus dari aplikasi.
- Keterangan QRIS lebih singkat. Simulasi tetap terpisah dari pembayaran nyata.

## 1.1.89

- DeFi → Beli → Kaspa. Tinjau nominal dan alamat, lalu konfirmasi untuk melihat QRIS uji. Status diperbarui otomatis saat layar terbuka. Demo tanpa kode tidak mengubah saldo.
- Dompet DeFi mengikuti tema, kartu saldo dan tombol Beranda. Ketuk nama jaringan di kartu untuk memilih jaringan.
- Kirim, Terima, Beli dan Pindai punya tombol sendiri. Menyembunyikan saldo juga menyamarkan nominal pada daftar aktivitas.

## 1.1.88

- Status pembelian KAS melalui QRIS uji tersedia di menu Beli.

## 1.1.87

- Saldo, terima, kirim, dan riwayat pengiriman IDRX di DeFi untuk BNB Chain, Polygon, dan Base. Kontrak mengikuti [daftar penerbit](https://docs.idrx.co/introduction/supported-chain-and-contract-address).
- BNB Chain dan Polygon menerima jumlah bulat. Base menerima hingga dua angka desimal. Biaya dibayar dalam BNB, POL, atau ETH sesuai jaringan.

## 1.1.86

- DeFi → Beli → QRIS. Isi rupiah dan kode akses penguji, cek alamat Kaspa dari akun aktif dan jumlah KAS, lalu buka QRIS uji DRACK Pay. Simulasi tanpa dana nyata.
- Dialog Yang Baru kembali memuat catatan versi terbaru.

## 1.1.85

- Pemindaian QR DRACK Pay untuk KAS dan USDT BEP-20 membedakan pembayaran dengan nominal dan alamat toko yang sama.

## 1.1.84

- Menu Beli KAS dan pemindai untuk alamat kripto, tagihan DRACK Pay, serta QRIS.

## 1.1.83

- Estimasi USDT BEP-20 ke KAS dan pilot StealthEX di DeFi Wallet.

## 1.1.82

- Bayar tagihan DRACK Pay dengan KAS dan pantau statusnya dari DeFi Wallet.

## Berikutnya — Domain drack.site · 7 Nov 2026
- Website disiapkan untuk **https://drack.site** (Firebase Hosting + domain kustom); panduan DNS di README.
- **Deploy otomatis**: `.github/workflows/deploy-web.yml` menguji aturan Firestore lalu men-deploy website + aturan
  setiap merge ke `main` (aktif setelah secrets diisi) — tidak perlu lagi menyalin aturan ke Console.
- Tautan undangan ruang pasangan diperbaiki: sebelumnya memakai domain `drackwallet.app` (bukan milik kita) dan skema
  yang tidak terdaftar. Kini `https://drack.site/join?code=…` dengan halaman undangan di website, dan Android
  menawarkan membuka tautan `drack.site/join` / `drackwallet://couple` di aplikasi.
- `firestore.rules` kini hanya karakter ASCII agar aman disalin ke Firebase Console.
- Video promosi: versi institusional (narator profesional, musik latar) di `promo/`.

---

## PR #19 — Siap untuk dana sungguhan: verifikasi alamat Kaspa & pengingat seed phrase · 7 Nov 2026
- **Verifikasi alamat Kaspa** di halaman Terima: "Periksa dari seed phrase" menurunkan ulang alamat lewat SDK resmi
  (dengan sidik jari/PIN) dan mencocokkannya; bila alamat tersimpan berbeda, diganti dengan yang benar + peringatan.
  Menampilkan jalur turunan `m/44'/111111'/0'/0/0` dan panduan mencocokkan di Kaspa-NG / Kaspium.
- **Pengingat seed phrase**: halaman Terima memperingatkan bila seed phrase belum ditandai dicatat; tombol
  "Saya sudah mencatatnya di kertas" di Lihat seed phrase. Dompet baru (sudah diverifikasi) & impor otomatis ditandai.
- `docs/defi-wallet.md`: daftar langkah sebelum memakai uang sungguhan.

---

## PR #18 — Perbaikan Kaspa "memuat SDK" tanpa akhir · 7 Nov 2026
- WebView SDK Kaspa (di proses `:kaspa`) kini dipasang ke **jendela di layar virtual pribadi** aplikasi, bukan berjalan
  tanpa jendela (yang di sebagian HP tidak dijalankan). Bila layar virtual tidak tersedia, kembali ke cara lama.
- Prioritas renderer WebView dibuat "penting" agar tidak diturunkan sistem saat tidak terlihat.
- Halaman SDK melaporkan tahap pemuatan (halaman → file SDK → WASM → siap) dan error apa pun; bila gagal, pesan
  menyebut tahap terakhir. Di kartu "Aktifkan Kaspa" tampil hitungan detik; waktu tunggu maksimal ±60 detik.
- Diuji di Chromium: SDK resmi siap dalam ±0,4 detik; file yang hilang langsung dilaporkan sebagai error.
- **Penyebab sebenarnya ditemukan** lewat pesan baru: `kaspa_bg.wasm` (12,5 MB, biner) tidak ikut ter-sync ke AI Studio.
  File kini disimpan sebagai 7 potongan teks (gzip + base64) dan disatukan di aplikasi dengan verifikasi SHA-256 —
  isi tetap identik byte-per-byte dengan SDK resmi rusty-kaspa v2.1.0.

---

## PR #17 — Ikon pilihan sendiri & hapus kategori dengan tekan lama · 7 Nov 2026
- **Ikon bisa dipilih sendiri**:
  - **Kategori**: tekan lama → *Ganti ikon* (atau ikon pensil di Kelola Kategori);
  - **Rekening**: Kelola Rekening → ketuk rekening → baris *Ikon* → *Pilih ikon* (atau *Bawaan*);
  - **Kantong**: saat membuat kantong, atau ketuk ikon di kartu kantong.
  Ikon ikut tersimpan di akun (database), tampil di HP dan website, dan ikut cadangan. Database HP diperbarui
  otomatis (versi 9) tanpa kehilangan data.
- Pemeriksaan keamanan & bug: aturan Firestore 91 tes lulus; website `npm audit` 0 kerentanan; tidak ada kunci rahasia
  di repo; kolom ikon hanya dikirim bila diisi sehingga sinkronisasi rekening/kantong tetap jalan walau aturan baru
  belum di-deploy.
- **Tekan lama kategori** (di Catat Transaksi atau Kelola Kategori) → menu **Hapus** / **Arsipkan**.
  - Kategori yang tidak dipakai bisa dihapus (dengan konfirmasi) beserta subkategori & batas pengeluarannya,
    juga dari akun di database.
  - Kategori yang sudah dipakai transaksi/pengingat hanya bisa **diarsipkan** agar riwayat tetap utuh; jumlah
    pemakaiannya ditampilkan.
  - Minimal satu kategori aktif per jenis tetap dijaga.
- Contoh nama ruang pasangan kini netral: "cth: Rumah Tangga Kita".

---

## PR #15 — Ikon transaksi baru, kategori bisa diketik, 4 widget baru · 7 Nov 2026
- Ikon baru (kotak membulat) untuk **Pengeluaran** (↓, biru), **Pemasukan** (↑), dan **Transfer** (⇄) di tombol Beranda
  dan pilihan tipe di Catat Transaksi. Pratinjau: `preview/tx-icons.png`.
- **Kategori bisa diketik sendiri** saat mencatat pemasukan/pengeluaran: ketikan menyaring daftar kategori; bila belum ada,
  ketuk "Pakai kategori baru" (atau Enter) → kategori dibuat, dipilih, dan ikut tersinkron ke akun.
- **4 widget baru** (tahan layar utama → Widget → DRACK):
  - **Catat Cepat** (4×1): tombol Pengeluaran / Pemasukan / Transfer dengan ikon baru;
  - **Batas Pengeluaran** (3×2): terpakai vs batas bulan ini, progress bar, sisa & jatah per hari;
  - **Transaksi Terakhir** (4×3): 3 transaksi terbaru + tombol catat;
  - **Pengingat Berikutnya** (4×1): tagihan terdekat dan waktunya (ketuk → halaman Pengingat).
  Semua diperbarui otomatis; nominal disembunyikan bila PIN/sidik jari atau "Sembunyikan saldo" aktif.
  Pratinjau: `preview/update-ikon-kategori-widget.png`.
- Tulisan teknis "Room DB" dihapus dari tampilan; label AI kini **"Powered by Klepon 1.0"** ("Klepon sedang berpikir...").

---

## PR #14 — Akun langsung tersimpan, verifikasi OTP ditunda · 7 Nov 2026
- **Daftar tanpa menunggu kode OTP**: akun langsung dibuat dan dicatat di database (`users/{uid}`: nama, email,
  waktu dibuat); setiap masuk, data akun dimuat dari database. Verifikasi email OTP bisa diaktifkan lagi nanti
  (`EMAIL_VERIFICATION_ENABLED`).
- **Pulihkan Cadangan Cloud dikonfirmasi kata sandi akun** (bukan OTP).
- Tes aturan Firestore: 87 lulus.

---

## PR #13 — Cadangan Cloud DRACK dengan OTP email · 7 Nov 2026
- **Login Google & backup Google Drive di HP dihapus.** Masuk/daftar hanya dengan email + kode OTP.
- **Cadangan Cloud DRACK**: salinan data per akun di database Firestore aplikasi (backup sekarang, otomatis harian,
  10 cadangan terbaru). **Pulihkan wajib kode OTP** yang dikirim ke email akun.
- Aturan Firestore untuk cadangan (milik sendiri, tidak bisa diubah, ukuran dibatasi) — total **85 tes** lulus.
- README: langkah memasang ekstensi Trigger Email (SMTP) agar email OTP terkirim.
- Ganti mode siang/malam tidak lagi memunculkan notifikasi.

---

## PR #12 — Widget Android, perbaikan Kaspa, logo jaringan · 7 Nov 2026
- **Widget layar utama**: total saldo (sama dengan Beranda), pemasukan & pengeluaran bulan ini, tombol cepat
  **＋ Pemasukan** / **－ Pengeluaran** yang langsung membuka layar Catat Transaksi. Diperbarui otomatis setiap data
  berubah. Nominal disembunyikan bila kunci aplikasi (PIN/sidik jari) atau "Sembunyikan saldo" aktif.
- **Kaspa tidak lagi menutup aplikasi**: SDK resmi Kaspa kini berjalan di **proses Android terpisah** (`:kaspa`).
  Bila memori HP tidak cukup, hanya proses Kaspa yang berhenti dan aplikasi menampilkan pesan. SDK dimuat dulu
  sebelum meminta sidik jari; file SDK yang hilang dari build kini menampilkan pesan, bukan crash.
- Pesan petunjuk bila izin Google Drive diblokir (Error 403: access_denied).
- Setiap jaringan kini tampil dengan **logo resminya**: Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain, Solana,
  Kaspa (di pill jaringan, pemilih jaringan, daftar token, aset di jaringan lain, dan halaman kirim).
- Jaringan uji (Sepolia, Solana Devnet) memakai logo abu-abu agar tidak tertukar dengan jaringan utama.

---

## PR #11 (lanjutan) — DeFi Wallet v2 + Solana, perbaikan Kaspa, edit subkategori · 7 Nov 2026
- **DeFi Wallet v2** bergaya dompet Solana: header akun + identicon, pill jaringan, saldo besar + total semua
  jaringan, tombol bulat, tab Token/Aktivitas, aset di jaringan lain (pindah sekali ketuk).
- **Pemilih jaringan baru**: pencarian, saldo & nilai Rupiah tiap jaringan, label EVM/Solana/Kaspa, sakelar jaringan uji.
- **Jaringan Solana**: alamat kompatibel Phantom/Solflare dari seed phrase yang sama (dibuat otomatis saat dompet
  dibuka), terima, kirim SOL + Maks, aturan rent, token SPL tampil, Solana Devnet. Diverifikasi dengan SDK resmi
  @solana/web3.js v3.
- **Perbaikan force close Kaspa**: proses WebView yang mati (mis. kehabisan memori) kini ditangani, WebView dilepas
  dengan aman, respons API tak terduga tidak lagi menutup aplikasi; semua pemuatan saldo dilindungi dari error.
- **Kategori**: nama subkategori kini bisa diganti (ketuk nama atau ikon pensil); nama kategori tetap bisa diubah lewat ikon pensil.
- **Masuk dengan Google di HP**: tombol "Masuk dengan Google" di layar masuk utama, akun Firebase yang sama dengan
  website (akun yang dibuat lewat Google di website kini bisa masuk di HP).
- **Backup Google Drive sungguhan** (Profil → Data → Cadangan & Pulihkan): hubungkan akun Google, cadangan di folder
  aplikasi tersembunyi (izin `drive.appdata` saja), backup sekarang, pulihkan dari daftar, backup otomatis harian,
  10 cadangan terbaru disimpan. File `.json` manual tetap ada. Butuh langkah Cloud Console (README bagian 4).

---

## PR #11 — PIN aplikasi, data per akun, dan keamanan backend · 7 Nov 2026

### Keamanan aplikasi
- **PIN aplikasi 6 digit** (selain sidik jari) di Profil → Keamanan: atur, ubah, hapus.
  - Disimpan sebagai hash PBKDF2-SHA256 + kunci rahasia Android Keystore, tidak pernah dikirim ke server.
  - PIN lemah (berurutan/sama semua) ditolak; setiap 5 kali salah ada jeda bertahap (30 detik → 1 jam).
- Layar kunci baru: papan PIN + tombol sidik jari; aplikasi terkunci lagi setelah 30 detik di latar belakang.
- Tombol "Masuk Sebagai Tamu" yang bisa melewati kunci **dihapus**, diganti **"Lupa PIN?"**
  (keluar akun & hapus data lokal; data kembali setelah login email).

### Data per akun
- Login dengan email memuat **semua data akun** dari database: rekening, kategori, kantong, transaksi,
  batas pengeluaran, nama dompet, dan **pengingat pembayaran** (baru ikut disinkron, alarm dipasang otomatis).
- Ganti akun di HP yang sama: data akun lama dicadangkan ke file lokal, lalu dibersihkan.
- Keluar akun: perubahan tertunda dikirim dulu, lalu data akun dihapus dari HP (dan dari cache peramban di website).
- ID data dibuat unik antar perangkat, jadi pencatatan offline di dua HP tidak saling menimpa.

### Keamanan backend (Firestore)
- Aturan Firestore ditulis ulang dan **diuji 72 skenario** di Firestore Emulator resmi (`firestore-tests/`).
- Semua data keuangan divalidasi (field, tipe data, batas nominal, panjang teks).
- Profil pengguna hanya bisa dibaca pemiliknya.
- **Ruang pasangan diperbaiki** (sebelumnya semua pengguna bisa membaca semua ruang, kode undangan hanya 4 digit):
  hanya 2 anggota yang bisa mengakses; kode undangan baru `DW-XXXXXXXX` acak dan tidak bisa ditebak massal;
  kode lama diganti otomatis.
- Email OTP hanya bisa berformat tetap (tidak bisa dipakai untuk phishing), satu email per kode,
  maksimal satu kode per menit.

### Android & website
- Android: wajib HTTPS, hanya sertifikat sistem yang dipercaya; berbagi file dibatasi ke folder laporan/ekspor;
  PIN & cadangan akun tidak ikut backup.
- Website: header keamanan (CSP ketat, HSTS, Permissions-Policy, dll.); 0 kerentanan dependensi.
- Perapian: `firebase-blueprint.json` sesuai skema nyata; dokumentasi baru `docs/security.md`.

> Setelah merge: jalankan `firebase deploy --only firestore:rules` dan pakai build aplikasi terbaru.

---

## PR #10 — Kaspa di DeFi Wallet · 7 Nov 2026
- Jaringan **Kaspa (KAS)** di DeFi Wallet memakai **SDK resmi rusty-kaspa v2.1.0** (kode yang sama dengan Kaspa-NG),
  di-build dari kode sumber resmi.
- Alamat `kaspa:…` dari seed phrase yang sama (jalur resmi `m/44'/111111'/0'`), terima (QR), kirim, Maks,
  saldo KAS + perkiraan Rupiah, riwayat, tautan explorer.
- SDK berjalan di dalam aplikasi tanpa akses internet; data jaringan lewat API resmi `api.kaspa.org`.
- README utama berisi panduan setup lengkap.

## PR #9 — Website, sinkronisasi HP ⇄ web, dan DeFi Wallet · 7 Nov 2026
- **Website dashboard** (folder `web/`): login email/Google, ringkasan, transaksi (catat/ubah/hapus + urungkan,
  transfer, filter, cari), analisis, rekening & kantong, batas pengeluaran, mode siang/malam.
- **Ekspor dari website**: Excel (.xlsx), PDF, dan CSV.
- **Sinkronisasi dua arah**: HP dan website memakai satu akun dan satu database (Firestore).
- **Persentase di dalam diagram donut** proporsi pengeluaran, di aplikasi dan website.
- **DeFi Wallet** (tombol + di Beranda → accent bar):
  - impor seed phrase (MetaMask/dompet yang dipakai lewat WAGMI) atau buat dompet baru;
  - terima & kirim ETH/POL/BNB di Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain, Sepolia;
  - seed phrase dienkripsi di Android Keystore, setiap transaksi wajib sidik jari/PIN, layar anti-screenshot.

## PR #8 — Rekening & Kantong + Profil baru · 6 Nov 2026
- Menu **Rekening & Kantong** digabung jadi satu (menu "Aset"), tetap terpisah di dalamnya.
- Halaman **Profil** didesain ulang: kartu identitas, pengaturan dikelompokkan, ganti kata sandi, konfirmasi keluar.

## PR #7 — Perbaikan force close · 6 Nov 2026
- Pencatat crash di dalam aplikasi: laporan bisa dilihat & dikirim saat aplikasi dibuka lagi.
- Mode aman otomatis setelah crash (efek berat dimatikan).
- Efek blur latar dimatikan sementara demi stabilitas.

## PR #6 — Tampilan 3D, swipe to delete, Transfer · 6 Nov 2026
- Kartu saldo **Tilt & Parallax** (bergerak mengikuti kemiringan HP) dan efek **glassmorphism**.
- Mode malam berlatar **hitam polos**.
- **Geser untuk hapus** transaksi.
- Menu "Pindah" menjadi **"Transfer"**.

## PR #5 — Perbaikan OTP & restore · 6 Nov 2026
- Bila email OTP tidak diterima, otomatis dikirim **tautan verifikasi Firebase** sebagai cadangan.
- Data hasil **restore file .json** langsung tampil tanpa perlu membuka ulang aplikasi.

## PR #4 — Beranda lebih ringkas · 6 Nov 2026
- Bagian yang dobel dengan menu Analisis (seperti proporsi pengeluaran) dihapus dari Beranda.

## PR #3 — Ikon & grafik baru · 6 Nov 2026
- Semua ikon diganti set **Material Rounded** yang seragam.
- Grafik **Proporsi Pengeluaran** baru (Liquid Donut beranimasi).
- Grafik **Tren Pengeluaran 30 hari** didesain ulang tanpa mengurangi fungsi yang ada.

## PR #2 — Mode malam elegan, notifikasi, nama dompet, logo · 6 Nov 2026
- "Kirim" menjadi **Pengeluaran**, "Terima" menjadi **Pemasukan**.
- Palet mode malam **Midnight** yang lebih elegan.
- Notifikasi gaya **Island Morph**.
- **Nama dompet bisa diubah** sendiri oleh pengguna.
- **Logo aplikasi** baru.

## PR #1 — UI bergaya OKX Wallet · 6 Nov 2026
- Pendaftaran dengan **OTP email** dan animasi (floating label, progress, centang).
- Efek **Liquid Delete**, notifikasi **Goosey Drop** (termasuk pengingat).
- Tab bar **Liquid Bulge** dan sakelar **Slide Night & Day**.
- Perbaikan stabilitas UI menyeluruh.

---

### Dokumentasi terkait
- `README.md` — setup lengkap (AI Studio, Firebase, website, sinkronisasi).
- `docs/defi-wallet.md` — DeFi Wallet & Kaspa (model keamanan, batasan).
- `docs/security.md` — lapisan keamanan, langkah deploy, pengaturan Firebase Console.
- `web/README.md` — website dashboard.
