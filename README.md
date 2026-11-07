# DRACK Wallet Manager

Aplikasi keuangan pribadi Android (Kotlin + Jetpack Compose) dengan **website pendamping**
dan **DeFi Wallet**. HP dan website memakai **satu akun Firebase dan satu database Firestore**.

| Bagian | Lokasi | Keterangan |
|---|---|---|
| Aplikasi Android | `app/` | Dibangun di Google AI Studio (GitHub Sync → Pull → Build) |
| Website dashboard | `web/` | React + Vite + Firebase JS SDK, deploy ke Firebase Hosting |
| Aturan Firestore | `firestore.rules` | Wajib di-deploy agar sinkronisasi berjalan |
| DeFi Wallet | `app/.../moneymanager/defi/` | Dompet kripto non-kustodian, lihat `docs/defi-wallet.md` |
| Pratinjau desain | `preview/` | HTML + PNG |

## 1. Alur kerja dengan Google AI Studio

1. Perubahan di-commit ke branch lalu di-merge ke `main` (lewat Pull Request).
2. Di AI Studio: **GitHub Sync → Pull**, lalu **Build**.
3. File `google-services.json` disediakan oleh AI Studio (tidak disimpan di repo).

## 2. Setup Firebase (sekali saja)

Semua langkah di **Firebase Console** pada project yang sama dengan aplikasi Android.

1. **Deploy aturan Firestore** (berisi izin koleksi data pribadi untuk sinkronisasi):
   ```bash
   firebase deploy --only firestore:rules
   ```
   Database yang dipakai: `ai-studio-android-finease-69036a8f-8edd-4c3e-97ca-8ebbddd8e537`
   (sudah diatur di `firebase.json`).
2. **Authentication → Sign-in method**: aktifkan *Email/Password* dan *Google*.
3. **Project settings → Your apps → Add app → Web (</>)**: salin konfigurasinya ke `web/.env`
   (contoh di `web/.env.example`).
4. **Authentication → Settings → Authorized domains**: tambahkan domain website
   (mis. `<project-id>.web.app`).
5. Opsional, bila App Check di-*enforce*: buat kunci reCAPTCHA Enterprise tipe *Website* dan isi
   `VITE_RECAPTCHA_ENTERPRISE_SITE_KEY`.

## 3. Sinkronisasi HP ⇄ Website

- Data disimpan di `users/{uid}/accounts | categories | subcategories | pockets | transactions | spend_limits`
  dengan nama field yang sama persis dengan entity Room (lihat `CloudSync.kt`).
- Di HP: masuk dengan akun yang sama seperti di website. Cek **Profil → Data → Sinkronisasi Cloud**;
  statusnya harus "Tersinkron dengan website". Data lama di HP diunggah otomatis saat pertama tersambung.
- Akun pertama yang tersinkron di sebuah HP menjadi pemilik data lokal HP itu. Bila akun lain masuk di
  HP yang sama, sinkronisasi dijeda agar data tidak tercampur.
- Bekerja offline: perubahan diantrekan dan dikirim saat online kembali.

## 4. Website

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

## 5. DeFi Wallet

Dibuka dari tombol **+** di Beranda → accent bar → **DeFi Wallet**. Seed phrase dienkripsi di
Android Keystore, setiap kirim wajib sidik jari/PIN, dan dompet **tidak pernah** disinkronkan ke
cloud atau website. Jaringan: Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain, Sepolia, dan
**Kaspa** (SDK resmi rusty-kaspa v2.1.0 di `app/src/main/assets/kaspa/`). Model keamanan dan batasan:
`docs/defi-wallet.md`.

## 6. Pemecahan masalah

| Gejala | Penyebab & solusi |
|---|---|
| "Akses Firestore ditolak" | `firestore.rules` terbaru belum di-deploy (langkah 2.1) |
| Sinkronisasi "Dijeda" di HP | Akun berbeda dengan pemilik data di HP itu; masuk dengan akun semula |
| Login Google di web gagal: *unauthorized-domain* | Tambahkan domain ke Authorized domains (langkah 2.4) |
| Website hanya menampilkan data contoh | `web/.env` belum diisi (mode demo) |
| Aplikasi tertutup sendiri (force close) | Buka aplikasi lagi → layar laporan crash → kirim laporannya; mode aman menonaktifkan efek berat |
| DeFi: "Aktifkan kunci layar" | Pasang PIN/pola/sidik jari di pengaturan HP; Keystore membutuhkannya |
