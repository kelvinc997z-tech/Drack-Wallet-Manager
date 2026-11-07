# Keamanan & backend DRACK Wallet

## Ringkasan lapisan keamanan

| Area | Perlindungan |
|---|---|
| **Firestore** | Tolak secara default. Data keuangan hanya untuk pemilik dan **divalidasi bentuknya** (field yang diizinkan, tipe, batas nominal 0–100 triliun, panjang teks, ID dokumen = field `id`). Profil `users/{uid}` hanya bisa dibaca pemiliknya. |
| **Ruang pasangan** | Hanya 2 anggota yang bisa membaca/menulis. Kode undangan `DW-` + 8 karakter acak (SecureRandom, ~1,1 triliun kemungkinan) disimpan di `couple_invites/{kode}`: bisa dibaca hanya bila tahu kodenya, tidak bisa didaftar/ditebak massal. Bergabung wajib menyertakan kode yang berlaku; anggota tidak bisa mengubah keanggotaan/identitas ruang; kode lama `DW-1234` otomatis diganti saat pembuat ruang membuka aplikasi. |
| **Email OTP** | Antrean `mail` hanya menerima email OTP **berisi tetap** (hanya 6 digit kode yang berubah) ke email akun sendiri, satu email per kode, kode baru maksimal 1x per 60 detik, dokumen OTP tidak bisa dihapus untuk mengakali jeda → tidak bisa dipakai untuk spam/phishing. |
| **Aplikasi Android** | HTTPS wajib & hanya CA sistem (network security config), FileProvider hanya untuk folder laporan/ekspor, backup & transfer perangkat tidak menyertakan brankas DeFi/PIN/cadangan akun, layar disembunyikan dari "aplikasi terbaru" saat kunci aktif. |
| **Kunci aplikasi** | Sidik jari dan/atau PIN 6 digit (PBKDF2-SHA256 + kunci rahasia Android Keystore, jeda bertahap saat salah, kunci ulang setelah 30 detik di latar belakang). |
| **Backup Google Drive** | Izin hanya `drive.appdata` (folder aplikasi tersembunyi; tidak bisa membaca file lain di Drive). Token akses dari Google Identity Services, berumur pendek dan tidak disimpan aplikasi. Isi cadangan hanya data keuangan (tanpa seed phrase DeFi / PIN). Backup otomatis berhenti bila akun aplikasi berganti; keluar akun memutus sambungan Drive di HP. |
| **DeFi Wallet** | Seed phrase AES-256-GCM di Android Keystore, autentikasi setiap transaksi, tidak pernah ke cloud. Lihat `docs/defi-wallet.md`. |
| **Website** | Header keamanan di Firebase Hosting: Content-Security-Policy ketat, HSTS (preload), X-Frame-Options DENY, nosniff, Referrer-Policy, Permissions-Policy, COOP. Cache data akun di peramban dihapus saat keluar. Dependensi produksi: 0 kerentanan (`npm audit`). |

## Langkah deploy (wajib setelah update)

```bash
# 1. Uji aturan (butuh Java 21)
cd firestore-tests && npm install && npm test        # 72 tes harus lulus

# 2. Deploy aturan Firestore & website
cd .. && firebase deploy --only firestore:rules
cd web && npm run build && cd .. && firebase deploy --only hosting
```

## Pengaturan di Firebase Console (sangat disarankan)

1. **App Check → Enforce** untuk Cloud Firestore dan Authentication setelah semua klien
   (Android: Play Integrity / reCAPTCHA; web: `VITE_RECAPTCHA_ENTERPRISE_SITE_KEY`) terdaftar.
   Ini memblokir akses dari skrip/aplikasi tiruan yang memakai API key Anda.
2. **Authentication → Settings**: aktifkan *Email enumeration protection*, batasi
   *Authorized domains* hanya ke domain Anda, dan pertimbangkan *password policy* (minimal 8 karakter).
3. **Google Cloud → API key**: batasi API key Android ke nama paket + SHA-1, dan API key web ke domain website.
4. **Ekstensi Trigger Email**: pastikan memakai SMTP dengan SPF/DKIM yang benar untuk domain pengirim.

## Batasan yang perlu diketahui

- OTP email dihitung di sisi klien (tanpa Cloud Functions), sehingga pemilik akun secara teknis
  bisa melewatinya untuk akunnya sendiri. Perlakukan `emailOtpVerified` sebagai informasi tampilan;
  untuk bukti kepemilikan email yang kuat gunakan `emailVerified` dari Firebase Authentication
  (tautan verifikasi). Peningkatan berikutnya: pindahkan pembuatan & pemeriksaan OTP ke Cloud Functions.
- Aturan Firestore tidak bisa membatasi jumlah total permintaan per pengguna; App Check + kuota
  Firebase adalah lapisan pelindung untuk itu.
