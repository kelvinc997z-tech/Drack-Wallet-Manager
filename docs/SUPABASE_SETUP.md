# Menyalakan Supabase untuk DRACK Wallet

Kode web dan aplikasi Android sudah memakai Supabase. Langkah di bawah dilakukan sekali di dashboard
Supabase (https://supabase.com/dashboard/project/tpiuiwaxlihmhyfwvkcr). Urutannya penting.

## 1. Buat tabel dan aturan keamanan

SQL Editor → New query → tempel isi file, Run. Lakukan untuk semua file, berurutan:

1. `supabase/migrations/0001_init.sql`
2. `supabase/migrations/0002_klepon_usage.sql`
3. `supabase/migrations/0003_klepon_consume_self.sql`
4. `supabase/migrations/0004_couple_wallets.sql` (kantong kas bersama yang bisa diubah)

Keduanya aman dijalankan ulang.

## 2. Email verifikasi berisi kode 6 digit

Authentication → Emails → **Confirm signup**. Ganti isi template dengan:

- Subject: `Kode verifikasi DRACK Wallet: {{ .Token }}`
- Body:

```html
<div style="font-family:Arial,sans-serif;max-width:420px;margin:auto;padding:24px;background:#0E1A2E;border-radius:18px;color:#fff">
  <h2 style="margin:0 0 8px">DRACK Wallet</h2>
  <p style="color:#C3D3E6">Masukkan kode berikut di aplikasi atau website untuk memverifikasi email Anda:</p>
  <div style="font-size:32px;letter-spacing:10px;font-weight:bold;text-align:center;padding:16px;background:#14263F;border-radius:14px;color:#5BE6A8">{{ .Token }}</div>
  <p style="color:#C3D3E6;font-size:12px">Berlaku 1 jam. Jangan bagikan kode ini kepada siapa pun, termasuk yang mengaku dari DRACK Wallet. Abaikan email ini bila Anda tidak mendaftar.</p>
</div>
```

Template **Reset password**: pakai tautan berikut, bukan `{{ .ConfirmationURL }}`. Token baru dipakai saat
pengguna menyimpan kata sandi, jadi pemindai link di email tidak menghabiskannya.

```html
<p>Klik untuk membuat kata sandi baru DRACK Wallet:</p>
<p><a href="{{ .SiteURL }}/app?token_hash={{ .TokenHash }}&type=recovery">Buat kata sandi baru</a></p>
<p>Abaikan email ini bila Anda tidak meminta atur ulang kata sandi.</p>
```

Pastikan Authentication → Sign In / Providers → Email: **Confirm email** aktif.

## 3. Pengirim email (wajib untuk produksi)

Pengirim bawaan Supabase hanya beberapa email per jam. Pakai Resend (kunci yang sama dengan worker OTP lama):

Authentication → Emails → SMTP Settings → Enable custom SMTP

| Isian | Nilai |
|---|---|
| Host | `smtp.resend.com` |
| Port | `465` |
| Username | `resend` |
| Password | kunci API Resend |
| Sender email | `noreply@drack.site` (domain harus sudah terverifikasi di Resend) |
| Sender name | `DRACK Wallet` |

## 4. Alamat situs

Authentication → URL Configuration

- Site URL: `https://drack.site`
- Redirect URLs: `https://drack.site/app`

## 5. Klepon AI (Cloudflare Worker `drack-otp`)

Klepon dilayani Worker `otp-worker` (`/klepon`), memakai secret `GEMINI_API_KEY` yang sudah ada di Worker.

1. SQL Editor: jalankan `supabase/migrations/0003_klepon_consume_self.sql` (kuota harian).
2. Deploy Worker: `cd otp-worker && npx wrangler deploy`.

Tanpa langkah ini Klepon tetap jalan dengan analisis lokal (tanpa AI). Edge Function
`supabase/functions/klepon` tidak dipakai lagi oleh aplikasi.

## 6. Masuk dengan Google (opsional, untuk Ruang Pasangan di HP)

1. Google Cloud Console → Credentials → OAuth client tipe **Web application** (yang lama dari Firebase boleh dipakai).
2. Supabase → Authentication → Providers → Google: aktifkan, isi Client ID dan Client Secret.
3. Isi Client ID yang sama di `app/src/main/res/values/supabase_config.xml` (`google_web_client_id`).

## 7. Pindahkan data lama dari Firebase

Setelah langkah 1 selesai:

```bash
firebase login
firebase auth:export /tmp/fb-users.json --format=json --project gen-lang-client-0404618107
SUPABASE_SECRET_KEY=sb_secret_... node tools/migrate-firebase-to-supabase.mjs --users /tmp/fb-users.json --dry-run
SUPABASE_SECRET_KEY=sb_secret_... node tools/migrate-firebase-to-supabase.mjs --users /tmp/fb-users.json
```

Kunci secret ada di Project Settings → API Keys. Jangan simpan kunci itu di repo.
Pengguna lama membuat kata sandi baru lewat "Lupa kata sandi?" (hash kata sandi Firebase tidak bisa dipindahkan).

## 8. Hosting website di Cloudflare Pages

`web/public/_headers` dan `_redirects` sudah menggantikan pengaturan hosting di `firebase.json`.

```bash
cd web && npm run build
npx wrangler pages deploy dist --project-name drack-wallet
```

Lalu di Cloudflare: Pages → drack-wallet → Custom domains → tambahkan `drack.site`.
Setelah drack.site melayani versi Cloudflare, proyek Firebase boleh dimatikan.
