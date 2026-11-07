# DRACK Wallet — Dashboard Web

Website ini memakai **akun Firebase dan database Firestore yang sama** dengan aplikasi Android.
Data tersimpan di `users/{uid}/accounts|categories|subcategories|pockets|transactions|spend_limits`
dengan nama field yang sama persis dengan Room (lihat `CloudSync.kt`). Perubahan di web langsung
muncul di HP, dan sebaliknya.

Fitur: login (email/kata sandi, Google, lupa sandi), ringkasan + tren 7/14/30 hari, donut proporsi
dengan **persentase di dalam diagram**, transaksi (catat/ubah/hapus + urungkan, transfer, filter,
pencarian), analisis 6 bulan + anggaran per kategori, rekening & kantong (tambah, ubah, arsip,
setor/tarik), batas pengeluaran, nama dompet, mode siang/malam, **ekspor Excel (.xlsx), PDF, dan CSV**.

## Menjalankan

```bash
cd web
npm install
cp .env.example .env   # isi konfigurasi Firebase web (lihat di bawah)
npm run dev            # http://localhost:5173
```

Tanpa `.env`, website berjalan dalam **mode demo** (data contoh di peramban saja).

## Menyambungkan ke database yang sama dengan HP (sekali saja)

1. **Firebase Console → Project settings → General → Your apps → Add app → Web (</>)**
   pada project yang sama dengan aplikasi Android. Salin `apiKey`, `authDomain`, `projectId`,
   `appId` (dan opsional `storageBucket`, `messagingSenderId`) ke `web/.env`.
2. **Deploy aturan Firestore terbaru** (wajib, agar koleksi data pribadi boleh dibaca/ditulis pemiliknya):
   `firebase deploy --only firestore:rules`
3. **Authentication → Sign-in method**: aktifkan *Email/Password* dan *Google*.
4. **Authentication → Settings → Authorized domains**: tambahkan domain website
   (`drack.site`, `www.drack.site`, dan `nama-project.web.app`). `localhost` sudah diizinkan secara bawaan.
5. Bila **App Check di-enforce**, buat kunci reCAPTCHA Enterprise bertipe *Website* lalu isi
   `VITE_RECAPTCHA_ENTERPRISE_SITE_KEY`.

## Deploy ke Firebase Hosting

```bash
cd web && npm run build && cd ..
firebase deploy --only hosting
```

`firebase.json` di root sudah berisi konfigurasi hosting (`web/dist`, rewrite SPA).

## Penting soal sinkronisasi

- Di HP, **masuk dengan akun yang sama**. Buka Profil → Data → *Sinkronisasi Cloud*: statusnya
  harus "Tersinkron dengan website". Data lama di HP otomatis diunggah saat pertama kali tersambung.
- Akun pertama yang tersinkron di sebuah HP menjadi pemilik data lokal HP itu. Bila akun lain masuk
  di HP yang sama, sinkronisasi dijeda agar data tidak tercampur.
- Dompet kripto (DeFi Wallet) **tidak pernah** disinkronkan ke cloud maupun ditampilkan di web.
