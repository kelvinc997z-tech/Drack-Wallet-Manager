# Setup Firebase lama (arsip)

> Arsip README lama dari masa Firebase. Backend sekarang Supabase + Cloudflare Worker (lihat `docs/SUPABASE_SETUP.md`, `docs/otp-resend.md`).

Aplikasi keuangan pribadi Android (Kotlin + Jetpack Compose) dengan **website pendamping**
dan **DeFi Wallet**. HP dan website memakai **satu akun Firebase dan satu database Firestore**.

| Bagian | Lokasi | Keterangan |
|---|---|---|
| Aplikasi Android | `app/` | Dibangun di Google AI Studio (GitHub Sync → Pull → Build) |
| Website dashboard | `web/` | React + Vite + Firebase JS SDK, deploy ke Firebase Hosting |
| Aturan Firestore | `firestore.rules` | Wajib di-deploy agar sinkronisasi berjalan |
| DeFi Wallet | `app/.../moneymanager/defi/` | Dompet kripto non-kustodian, lihat `docs/defi-wallet.md` |
| Pratinjau desain | `preview/` | HTML + PNG |
| Tes aturan Firestore | `firestore-tests/` | 87 tes di Firestore Emulator (`npm test`) |
| Dokumentasi keamanan | `docs/security.md` | Lapisan keamanan, langkah deploy, pengaturan Console |
| Catatan pembaruan | `CHANGELOG.md` | Semua pembaruan per Pull Request |

## 1. Alur kerja dengan Google AI Studio

1. Perubahan di-commit ke branch lalu di-merge ke `main` (lewat Pull Request).
2. Di AI Studio: **GitHub Sync → Pull**, lalu **Build**.
3. File `google-services.json` disediakan oleh AI Studio (tidak disimpan di repo).

## 2. Setup Firebase (sekali saja)

Semua langkah di **Firebase Console** pada project yang sama dengan aplikasi Android.

1. **Uji lalu deploy aturan Firestore** (validasi data, akses pemilik saja, ruang pasangan, antrean email):
   ```bash
   cd firestore-tests && npm install && npm test && cd ..
   firebase deploy --only firestore:rules
   ```
   Database yang dipakai: `<ID-DATABASE>`
   (sudah diatur di `firebase.json`).
2. **Authentication → Sign-in method**: aktifkan *Email/Password* dan *Google*.
3. **Project settings → Your apps → Add app → Web (</>)**: salin konfigurasinya ke `web/.env`
   (contoh di `web/.env.example`).
4. **Authentication → Settings → Authorized domains**: tambahkan domain website
   **`drack.site`** dan **`www.drack.site`** (serta `<project-id>.web.app`).
5. Opsional, bila App Check di-*enforce*: buat kunci reCAPTCHA Enterprise tipe *Website* dan isi
   `VITE_RECAPTCHA_ENTERPRISE_SITE_KEY`.

## 3. Sinkronisasi HP ⇄ Website

- Data disimpan di `users/{uid}/accounts | categories | subcategories | pockets | transactions | spend_limits`
  dengan nama field yang sama persis dengan entity Room (lihat `CloudSync.kt`).
- Di HP: masuk dengan akun yang sama seperti di website. Cek **Profil → Data → Sinkronisasi Cloud**;
  statusnya harus "Tersinkron dengan website". Data lama di HP diunggah otomatis saat pertama tersambung.
- **Data per akun.** Masuk dengan email → semua data akun itu (rekening, kategori, kantong, transaksi,
  batas pengeluaran, pengingat pembayaran, nama dompet) dimuat dari database. Ganti akun di HP yang sama →
  data akun sebelumnya dicadangkan ke file lokal lalu dibersihkan, data akun baru diunduh.
- **Keluar akun** mengirim dulu perubahan tertunda, lalu menghapus data akun dari HP (dan dari cache peramban
  di website). Masuk lagi dengan email yang sama untuk memuat semuanya kembali.
- HP baru yang hanya berisi data bawaan tidak mencampurkan rekening/kategori bawaan ke akun.
- ID baris dibuat unik antar perangkat, jadi pencatatan offline di dua perangkat tidak saling menimpa.
- Bekerja offline: perubahan diantrekan dan dikirim saat online kembali.

## 4. Akun email & Cadangan Cloud DRACK

- **Masuk/daftar dengan email + kata sandi.** Saat daftar, akun langsung dibuat dan dicatat di database
  (`users/{uid}`: nama, email, waktu dibuat). Saat masuk, semua data akun itu dimuat dari database.
  Login Google di HP sudah dihapus.
- **Verifikasi email dengan OTP sementara ditunda** (`EmailOtpService.EMAIL_VERIFICATION_ENABLED = false`).
  Untuk mengaktifkannya lagi: pasang pengirim email (langkah di bawah), lalu ubah nilai itu menjadi `true`.
- **Cadangan Cloud DRACK** (Profil → Data → Cadangan & Pulihkan):
  - salinan data disimpan di database Firestore aplikasi, di `users/{uid}/backups`, hanya bisa dibaca pemilik akun;
  - *Backup sekarang*, *backup otomatis tiap 4 jam* (latar belakang, hanya bila data berubah), 10 cadangan terbaru disimpan;
  - *Pulihkan…* → pilih cadangan → **masukkan kata sandi akun** → data dipulihkan.
  - File `.json` manual tetap tersedia.

### Nanti: mengaktifkan email OTP (Trigger Email + SMTP/Resend)
Aplikasi menulis email OTP ke koleksi Firestore `mail`; ekstensi resmi **Trigger Email from Firestore**
yang mengirimkannya lewat SMTP.

1. **Siapkan SMTP.** Contoh paling mudah: Gmail + *App Password*
   (myaccount.google.com → Keamanan → Verifikasi 2 langkah → **Sandi aplikasi**), lalu pakai
   `smtps://alamat@gmail.com@smtp.gmail.com:465` dan sandi aplikasinya. Untuk banyak pengguna, sebaiknya
   pakai layanan email (Brevo, SendGrid, Mailgun, dll.) dengan domain sendiri (SPF/DKIM).
2. **Firebase Console → Extensions → Trigger Email from Firestore → Install** (perlu paket Blaze; kuota gratisnya besar).
   - *Email documents collection*: `mail`
   - *Firestore database / instance ID* (bila ditanyakan): `<ID-DATABASE>`
   - *SMTP connection URI* & *SMTP password*: dari langkah 1
   - *Default FROM address*: mis. `DRACK Wallet <alamat@gmail.com>`
3. **Deploy aturan Firestore terbaru** (koleksi `mail` dan `backups` sudah diatur & teruji):
   ```bash
   firebase deploy --only firestore:rules
   ```
4. Coba daftar akun baru di HP: email berisi kode harus masuk dalam beberapa detik (cek juga folder Spam).
   Status pengiriman terlihat di dokumen `mail/{id}` → field `delivery.state` (`SUCCESS` / `ERROR` + pesan).

Resend juga bisa dipakai: SMTP URI `smtps://resend@smtp.resend.com:465`, password = API key Resend, dan alamat
FROM harus memakai domain yang sudah diverifikasi di Resend.

### Widget layar utama
Tahan layar utama HP → **Widget** → **DRACK Wallet**. Pilihan widget:
- **Saldo**: total saldo, pemasukan & pengeluaran bulan ini, tombol cepat.
- **Catat Cepat**: tombol Pengeluaran / Pemasukan / Transfer.
- **Batas Pengeluaran**: terpakai vs batas bulan ini, sisa & jatah per hari.
- **Transaksi Terakhir**: 3 transaksi terbaru.
- **Pengingat Berikutnya**: tagihan terdekat.

Nominal disembunyikan bila kunci aplikasi atau "Sembunyikan saldo" aktif.

## 5. Website

```bash
cd web
npm install
cp .env.example .env   # isi konfigurasi Firebase web
npm run dev            # http://localhost:5173
npm run build          # hasil di web/dist
cd .. && firebase deploy --only hosting
```

Tanpa `.env`, website berjalan dalam **mode demo** (data contoh, hanya di peramban).
Detail fitur: `web/README.md`.

### Domain drack.site
Website dipublikasikan di **Firebase Hosting** dan diarahkan ke **https://drack.site**.

1. **Publikasikan website sekali** (pilih salah satu):
   - Otomatis: isi secrets GitHub (lihat langkah 6), lalu setiap merge ke `main` akan men-deploy website +
     aturan Firestore lewat `.github/workflows/deploy-web.yml`.
   - Manual: `cd web && npm run build && cd .. && firebase deploy --only hosting`.
2. **Firebase Console → Hosting → Add custom domain** → ketik `drack.site`.
   Ulangi untuk `www.drack.site` dan pilih **Redirect ke drack.site**.
3. Firebase menampilkan record DNS (biasanya **TXT** untuk verifikasi dan **A** berisi alamat IP Firebase).
   Masuk ke panel DNS tempat Anda membeli domain, **hapus record A/AAAA/CNAME bawaan (parkir)** untuk `@` dan
   `www`, lalu tambahkan record **persis** seperti yang ditampilkan Firebase. Kembali ke Firebase → **Verify**.
4. Tunggu propagasi DNS & sertifikat SSL otomatis (beberapa menit sampai ±24 jam). Status di Hosting berubah
   menjadi **Connected**.
5. **Authentication → Settings → Authorized domains**: tambahkan `drack.site` dan `www.drack.site`.
   Bila App Check (reCAPTCHA Enterprise) dipakai, tambahkan kedua domain ke kunci reCAPTCHA website.
6. **Secrets GitHub** untuk deploy otomatis (repo → Settings → Secrets and variables → Actions):
   - `FIREBASE_SERVICE_ACCOUNT`: isi JSON kunci service account (Google Cloud Console → IAM → Service accounts →
     buat akun, beri peran **Firebase Hosting Admin** + **Firebase Rules Admin**, lalu Keys → Add key → JSON).
   - `FIREBASE_PROJECT_ID` dan `VITE_FIREBASE_API_KEY`, `VITE_FIREBASE_AUTH_DOMAIN`, `VITE_FIREBASE_APP_ID`,
     `VITE_FIREBASE_STORAGE_BUCKET`, `VITE_FIREBASE_MESSAGING_SENDER_ID` (opsional `VITE_RECAPTCHA_ENTERPRISE_SITE_KEY`)
     — nilainya sama dengan `web/.env`.

Tautan undangan ruang pasangan memakai `https://drack.site/join?code=DW-XXXXXXXX`: website menampilkan kode dan
cara bergabung, dan HP Android yang memasang DRACK menawarkan membuka tautan di aplikasi.

## 6. DeFi Wallet

Dibuka dari tombol **+** di Beranda → accent bar → **DeFi Wallet**. Seed phrase dienkripsi di
Android Keystore, setiap kirim wajib sidik jari/PIN, dan dompet **tidak pernah** disinkronkan ke
cloud atau website. Jaringan: Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain, Sepolia, dan
**Kaspa** (SDK resmi rusty-kaspa v2.1.0 di `app/src/main/assets/kaspa/`). Model keamanan dan batasan:
`docs/defi-wallet.md`.

## 7. Keamanan aplikasi

- **Profil → Keamanan**: kunci dengan **sidik jari** dan/atau **PIN aplikasi 6 digit**.
- PIN disimpan sebagai hash PBKDF2-SHA256 + kunci rahasia Android Keystore (tidak pernah dikirim ke server);
  PIN lemah (berurutan/sama semua) ditolak; setiap 5 kali salah ada jeda yang makin lama (30 dtk → 1 jam).
- Aplikasi terkunci lagi bila lebih dari 30 detik di latar belakang; tampilan disembunyikan dari "aplikasi terbaru".
- DeFi Wallet tetap memakai sidik jari / PIN perangkat (Android Keystore) untuk setiap transaksi.
- Backend & website: lihat `docs/security.md` (aturan Firestore teruji, header keamanan hosting, App Check).

## 8. Pemecahan masalah

| Gejala | Penyebab & solusi |
|---|---|
| "Akses Firestore ditolak" | `firestore.rules` terbaru belum di-deploy (langkah 2.1) |
| Data akun belum muncul setelah login | Pastikan internet aktif; tunggu notifikasi "Data akun Anda sudah dimuat dari cloud" |
| Lupa PIN aplikasi | Di layar kunci pilih **Lupa PIN?** → keluar & atur ulang, lalu masuk lagi dengan email (data kembali dari cloud) |
| Login Google di web gagal: *unauthorized-domain* | Tambahkan domain ke Authorized domains (langkah 2.4) |
| Website hanya menampilkan data contoh | `web/.env` belum diisi (mode demo) |
| Aplikasi tertutup sendiri (force close) | Buka aplikasi lagi → layar laporan crash → kirim laporannya; mode aman menonaktifkan efek berat |
| Email kode OTP tidak masuk (bila OTP diaktifkan) | Pasang ekstensi Trigger Email + SMTP (bagian 4); cek folder Spam dan `delivery.state` di dokumen `mail` |
| "Akses database ditolak" saat backup | Deploy aturan Firestore terbaru (`firebase deploy --only firestore:rules`) |
| DeFi: "Aktifkan kunci layar" | Pasang PIN/pola/sidik jari di pengaturan HP; Keystore membutuhkannya |
