# Verifikasi email dengan OTP (Resend + Cloudflare Workers, tanpa billing Google)

Pendaftaran baru **wajib** memverifikasi email dengan kode OTP 6 digit sebelum bisa memakai akun, di aplikasi HP
maupun di website. Akun lama yang belum terverifikasi tetap bisa masuk dan memverifikasi kapan saja
(web: tombol di halaman **Akun** dan pengingat di dasbor; HP: ketuk label "Email belum terverifikasi" di profil).

## Cara kerja

| Langkah | Di mana |
|---|---|
| Pengguna daftar (email + kata sandi) | HP `SignUpFlowScreen` · Web `views/Login.tsx` |
| `POST /otp/request` (ID token Firebase) → kode acak, **hash**-nya disimpan di Firestore `otp_codes/{uid}`, email dikirim lewat Resend | `otp-worker/src/index.js` |
| `POST /otp/verify` → kode dicocokkan di server | `otp-worker/src/index.js` |
| Bila benar, akun ditandai `emailVerified = true` lewat Identity Toolkit (service account) | Firebase Authentication |

Keamanan: ID token Firebase diverifikasi (RS256 + klaim), kode berlaku 10 menit, maks. 5 percobaan salah,
jeda kirim ulang 60 detik, maks. 5 email per jam per akun, hanya hash yang disimpan, `otp_codes` tidak bisa
dibaca/ditulis klien (aturan Firestore), CORS hanya untuk domain DRACK.

## Pengaturan Cloudflare (sekali saja)

1. Cloudflare → **Workers & Pages** → **Create** → **Import a repository** → pilih repo ini.
   - Project name: `drack-otp` (harus sama dengan `name` di `otp-worker/wrangler.toml`)
   - **Root directory**: `otp-worker`
   - Build command: *(kosong)* · Deploy command: `npx wrangler deploy`
   - Production branch: `main`
2. Setelah Worker dibuat: **Settings → Variables and Secrets → Add**, tipe **Secret**:
   - `RESEND_API_KEY` = kunci API Resend (izin *Sending access*)
   - `FIREBASE_SERVICE_ACCOUNT` = isi lengkap file JSON service account Firebase
3. **Deployments → Retry/Deploy** agar rahasia terbaca. Buka `https://drack-otp.<subdomain>.workers.dev/`
   → harus tampil `{"ok":true,"service":"drack-otp"}`.
4. Isi alamat Worker:
   - Web: `VITE_OTP_API_URL=https://drack-otp.<subdomain>.workers.dev` (file `web/.env.production`), build & deploy hosting.
   - Android: `OTP_API_URL` di `EmailOtpService.kt`, lalu build ulang di AI Studio.

Pengirim email default `DRACK Wallet <no-reply@drack.site>` (variabel `MAIL_FROM` di `wrangler.toml`; domain harus
**Verified** di Resend).

## Uji

```bash
cd otp-worker && npm test
```

## Klepon AI di website (lewat Worker yang sama)

Tanya jawab & analisis Klepon di dasbor web memakai endpoint `POST /klepon` di Worker ini (Gemini dipanggil
di server, hanya untuk pengguna yang login, maks. 60 permintaan/akun/hari). Tambahkan Secret di Cloudflare:

- `GEMINI_API_KEY` = API key dari Google AI Studio (aistudio.google.com → Get API key; paket gratis)

Opsional: variabel `KLEPON_MODEL` (bawaan `gemini-3.5-flash-lite`).
