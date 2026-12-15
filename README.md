<div align="center">

# DRACK Wallet Manager

**Catat uang sepenuh hati, tanpa ribet.**
Aplikasi keuangan pribadi Android yang cantik, cepat, dan privat. Lengkap dengan website pendamping dan dompet kripto non-kustodian.

[Unduh & info di drack.site](https://drack.site) · [Catatan pembaruan](CHANGELOG.md) · [Keamanan](docs/security.md)

![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![React](https://img.shields.io/badge/Web-React%20%2B%20Vite-61DAFB?logo=react&logoColor=black)
![Supabase](https://img.shields.io/badge/Backend-Supabase-3FCF8E?logo=supabase&logoColor=white)
![Cloudflare](https://img.shields.io/badge/Edge-Cloudflare%20Workers-F38020?logo=cloudflare&logoColor=white)

<img src="docs/screenshots/beranda-terang.png" width="230" alt="Beranda mode terang" />
&nbsp;
<img src="docs/screenshots/beranda-gelap.png" width="230" alt="Beranda mode gelap" />
&nbsp;
<img src="docs/screenshots/cadangan-terenkripsi-gelap.png" width="230" alt="Cadangan terenkripsi" />

</div>

---

## Kenapa DRACK?

- **Pencatat otomatis.** Pulau pencatat dan notifikasi membaca transaksi dari notifikasi bank, lalu kamu tinggal menambah atau mengurungkannya.
- **Semua rekeningmu di satu tempat.** Kartu rekening, kantong, anggaran, tagihan, utang, dan laporan berikut ekspor PDF multi-halaman.
- **Ruang Pasangan.** Kelola keuangan berdua dengan undangan sekali klik.
- **Klepon, asisten AI.** Tanya atau catat lewat percakapan.
- **Streak harian** supaya mencatat jadi kebiasaan, bukan beban.
- **Tampilan yang enak dipandang.** Mode terang dan gelap, banyak tema, widget layar utama.
- **DeFi Wallet non-kustodian.** Ethereum dan jaringan EVM lain, plus Kaspa. Seed phrase tidak pernah meninggalkan HP.

<div align="center">
<img src="docs/screenshots/streak-gelap.png" width="420" alt="Streak harian" />
</div>

## Privasi dan keamanan

Data keuanganmu milikmu. Beberapa pegangan utama (rinciannya di [`docs/security.md`](docs/security.md)):

| Area | Perlindungan |
|---|---|
| Database di HP | Dienkripsi (SQLCipher), kuncinya dijaga Android Keystore |
| Cadangan | File `.drack` terenkripsi AES-256-GCM dengan kunci turunan PBKDF2 dari kata sandimu |
| Kunci aplikasi | Sidik jari atau PIN, layar disembunyikan dari tangkapan layar (`FLAG_SECURE`) |
| DeFi Wallet | Seed phrase terenkripsi di Keystore, setiap kirim wajib autentikasi, tidak pernah disinkronkan |
| Backend | Akses data dibatasi per pengguna (Row Level Security), rahasia hanya hidup di secret Cloudflare dan GitHub, bukan di repo |

Menemukan celah? Lihat bagian [Melapor masalah keamanan](#melapor-masalah-keamanan).

## Isi repo

| Bagian | Lokasi | Keterangan |
|---|---|---|
| Aplikasi Android | [`app/`](app/) | Kotlin + Jetpack Compose, Room, WorkManager |
| Website | [`web/`](web/) | React + Vite, di-deploy ke Cloudflare Pages (drack.site) |
| Worker OTP, Klepon, MCP pemasaran | [`otp-worker/`](otp-worker/) | Cloudflare Worker (kirim email lewat Resend) |
| Skema database dan fungsi | [`supabase/`](supabase/) | Migrasi SQL, RLS, tes, edge function |
| DeFi Wallet | `app/.../moneymanager/defi/` | Lihat [`docs/defi-wallet.md`](docs/defi-wallet.md) |
| Video promosi | [`promo/`](promo/) | Remotion |
| Dokumentasi | [`docs/`](docs/) | Keamanan, Supabase, OTP, Google Play, pemasaran |

## Menjalankan sendiri

Kamu butuh JDK 21 dan Android SDK 36 untuk aplikasi, Node 22 untuk website dan worker.

```bash
# Aplikasi Android: tes unit
gradle :app:testDebugUnitTest

# Website
cd web
npm install
cp .env.example .env      # isi dengan nilai proyekmu sendiri
npm run dev               # http://localhost:5173

# Worker
cd otp-worker
npm install
npm test
```

Konfigurasi dan kunci milikmu sendiri **tidak boleh** di-commit. File `.env`, `local.properties`, keystore, dan kunci API sudah diabaikan oleh Git. Panduan backend ada di [`docs/SUPABASE_SETUP.md`](docs/SUPABASE_SETUP.md) dan [`docs/otp-resend.md`](docs/otp-resend.md). Catatan setup Firebase masa lalu diarsipkan di [`docs/setup-firebase-lama.md`](docs/setup-firebase-lama.md).

## Rilis

Rilis APK dijalankan manual lewat workflow **Rilis APK** (`workflow_dispatch` dari `main`). APK ditandatangani di runner memakai rahasia pada GitHub Environment, lalu diunggah ke penyimpanan unduhan. Tidak ada rahasia yang disimpan di repo ini.

## Berkontribusi

Saran dan laporan bug lewat Issues sangat diterima. Untuk perubahan kode, buka Pull Request ke `main`. Workflow CI hanya jalan bila file Android berubah.

## Melapor masalah keamanan

Jangan membuka Issue publik untuk celah keamanan. Kirim detailnya lewat halaman kontak di [drack.site](https://drack.site) agar bisa ditangani dulu sebelum diumumkan.

## Lisensi

© 2026 PT. Drack Things Indonesia. Seluruh hak dilindungi. Kode dipublikasikan untuk transparansi dan peninjauan, bukan untuk disalin atau dipakai ulang tanpa izin tertulis. Rincian di [`LICENSE`](LICENSE). Komponen pihak ketiga di `third_party/` mengikuti lisensinya masing-masing.
