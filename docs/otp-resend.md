# Verifikasi email pendaftaran (OTP via Resend)

Setiap akun email baru wajib memverifikasi email dengan kode OTP 6 digit, di aplikasi HP maupun di website.

> **Status: ditunda.** Cloud Functions membutuhkan paket Blaze (billing). Saklarnya `EMAIL_OTP_ENABLED` di `web/src/firebase.ts` dan `EMAIL_VERIFICATION_ENABLED` di `EmailOtpService.kt` (keduanya `false`). Setelah Blaze aktif: simpan rahasia, deploy functions, lalu ubah kedua saklar ke `true`.

## Cara kerja

| Langkah | Di mana |
|---|---|
| Pengguna daftar (email + kata sandi) | HP: `SignUpFlowScreen` · Web: `views/Login.tsx` |
| `requestEmailOtp` membuat kode acak, menyimpan **hash**-nya di `otp_codes/{uid}`, lalu mengirim email lewat API Resend | `functions/index.js` |
| Pengguna memasukkan kode → `verifyEmailOtp` mencocokkan di server | `functions/index.js` |
| Bila benar, server menandai akun `emailVerified = true` (Admin SDK) | Firebase Authentication |
| Web menampilkan dasbor hanya untuk akun yang emailnya terverifikasi | `web/src/views/VerifyEmail.tsx` |

Batasan keamanan: kode berlaku 10 menit, maks. 5 percobaan salah per kode, jeda kirim ulang 60 detik,
maks. 5 email per jam per akun. `otp_codes` tidak bisa dibaca/ditulis klien (aturan Firestore menolak semua).

## Pengaturan (sekali saja)

1. Project Firebase memakai paket **Blaze** (wajib untuk Cloud Functions).
2. Domain pengirim sudah **Verified** di Resend (Domains). Buat API key di Resend (API Keys, izin *Sending access*).
3. Simpan API key sebagai rahasia `RESEND_API_KEY` di Google Cloud **Secret Manager** project
   `gen-lang-client-0404618107` (atau `firebase functions:secrets:set RESEND_API_KEY`).
4. Alamat pengirim default `DRACK Wallet <no-reply@drack.site>`. Ganti lewat parameter `MAIL_FROM`
   (file `functions/.env`, mis. `MAIL_FROM=DRACK Wallet <otp@drack.site>`) bila domain Resend berbeda.
5. Deploy:

```bash
npx -y firebase-tools@latest deploy --only functions,firestore,hosting
```

Wilayah fungsi: `asia-southeast1` (sama dengan `FUNCTIONS_REGION` di aplikasi Android dan web).

## Uji

```bash
cd functions && npm test
```
