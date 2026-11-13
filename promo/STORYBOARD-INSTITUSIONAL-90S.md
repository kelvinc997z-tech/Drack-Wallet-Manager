# Storyboard DRACK Wallet — Film Institusional 90 detik

Komposisi Remotion: `DrackInstitusional` · 1080x1920 (9:16) · 60 fps · 5.400 frame = 90,00 detik · berkas: `promo/out/drack-institusional-90s.mp4`.

## Ringkasan kreatif

**Khalayak:** pengguna ponsel di Indonesia (pekerja, keluarga muda, pasangan, pemilik aset digital) yang ingin mengelola uang dengan rapi. **Pembuka (0:00–0:05):** pernyataan tenang "Keuangan Anda. Dikelola dengan teliti." di atas garis tren yang digambar perlahan, tanpa janji hasil. **Nada:** film korporat fintech yang tertahan, tepat, dan percaya diri; bahasa formal ("Anda"), tanpa slang, tanpa pekik, tanpa emoji; narator perempuan yang tenang. **Struktur:** pembuka, merek, sepuluh bagian bernomor (01 Pencatatan, 02 Aset, 03 Analisis, 04 Utang & Piutang, 05 Ruang Pasangan, 06 Aset Digital, 07 Keamanan, 08 Sinkronisasi & Cadangan, 09 Widget, 10 Website & Bahasa), lalu ajakan penutup ke drack.site. Fitur yang lebih berat (Pencatatan, Analisis, Ruang Pasangan, Aset Digital) mendapat waktu lebih panjang. **Palet:** navy pekat `#060A12`, panel `#0C1320`, teks putih lembut, aksen biru merek `#2F6BFF`/`#8FB0FF`, mint dan merah muda hanya untuk angka masuk/keluar, emas untuk peringatan; lavender merek `#A48BFA` muncul lewat tangkapan layar Ruang Pasangan asli. **Tipografi:** Inter (OFL) saja, bobot 400–600, judul 60 px, deskripsi 31 px, label bagian berspasi lebar; ikon garis tipis tanpa emoji. **Gerak:** pudar silang antar-ketukan, naik 24 px dengan kurva halus, parallax ringan, gambar garis/cincin; tidak ada pantulan. **Layar aman TikTok:** teks penting berada di antara y=220 dan y=1500 px dan x≤930 px; hanya latar yang keluar dari zona itu. Setiap adegan memuat label "Contoh tampilan · data contoh" (atau catatan hukum yang lebih panjang pada bagian Analisis, Aset Digital, dan penutup).

**Aturan kejujuran:** tidak ada klaim "bank-grade" atau "dijamin aman", tidak ada logo/nama regulator, tidak ada janji imbal hasil atau nominal tabungan, tidak ada pesaing bernama, testimoni, jumlah pengguna, atau rating. Semua angka adalah data contoh. Klepon disebut asisten AI, bukan penasihat keuangan berlisensi. Bagian Aset Digital menampilkan "Aset digital berisiko. Bukan nasihat investasi."

**Audio:** musik latar sintetis (`tools/make_music.py` → `public/music/bed.mp3`) turun otomatis saat narasi; efek suara sintetis (`tools/make_sfx.py`); narasi perempuan offline VoxCPM2 (`tools/make_vo_local.py`, naskah `institusional-vo-script.json`). Narasi mulai 0,3 detik setelah setiap adegan masuk.

## Urutan bagian

| Bagian | Mulai | Selesai | Narasi |
|---|---|---|---|
| Pembuka | 0:00 | 0:05 | i01 |
| Merek | 0:05 | 0:09 | i02 |
| 01 Pencatatan | 0:09.00 | 0:19.00 | i03 |
| 02 Aset | 0:19.00 | 0:25.00 | i04 |
| 03 Analisis | 0:25.00 | 0:35.00 | i05 |
| 04 Utang & Piutang | 0:35.00 | 0:42.00 | i06 |
| 05 Ruang Pasangan | 0:42.00 | 0:55.00 | i07 |
| 06 Aset Digital | 0:55.00 | 1:06.00 | i08 |
| 07 Keamanan | 1:06.00 | 1:12.00 | i09 |
| 08 Sinkronisasi & Cadangan | 1:12.00 | 1:18.00 | i10 |
| 09 Widget | 1:18.00 | 1:22.00 | i11 |
| 10 Website & Bahasa | 1:22.00 | 1:26.00 | i12 |
| Penutup | 1:26.00 | 1:30 | i13 |

## Tabel bidikan

| Waktu | Selesai | Adegan | Fitur | Teks di layar (persis) | Narasi | Visual / gerak | Transisi | SFX | Komponen / aset |
|---|---|---|---|---|---|---|---|---|---|
| 0:00.00 | 0:05.00 | Pembuka | Hook | Keuangan Anda. / Dikelola dengan teliti. | i01: "Keuangan Anda layak dikelola dengan teliti." | Teks besar naik halus, garis tren digambar | fade | SFX: tidak ada; musik masuk | OpenScene (scenes.tsx), ProBg |
| 0:05.00 | 0:09.00 | Merek | Identitas | DRACK Wallet / Keuangan pribadi · Aset digital | i02: "Perkenalkan, DRACK Wallet." | Cincin digambar, logo membesar halus | fade + whoosh | SFX: whoosh, impact | BrandScene, Logo (public/logo.png) |
| 0:09.00 | 0:11.50 | 01 Pencatatan | Pemasukan · pengeluaran · transfer | Tiga jenis transaksi — Pemasukan, pengeluaran, dan transfer antar rekening dicatat dalam satu alur. | i03: "Catat pemasukan, pengeluaran, dan transfer. Atur kategori, anggaran, dan pengingat tagihan. Cukup geser, atau gunakan suara." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: tap | TxTileP + TxLine (pro.tsx, kit) |
| 0:11.50 | 0:14.33 | 01 Pencatatan | Kategori & subkategori | Kategori, subkategori, dan anggaran — Ikon dapat diatur. Anggaran per kategori atau subkategori. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: pop | CatRow, Bar, Icon (garis) |
| 0:14.33 | 0:17.00 | 01 Pencatatan | Geser · input suara | Geser untuk mengubah, ucapkan untuk mencatat — Geser baris untuk ubah atau hapus. Input suara mengenali nominal. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: key, whoosh | baris geser + panel suara (Icon mic) |
| 0:17.00 | 0:19.00 | 01 Pencatatan | Pengingat tagihan | Pengingat tagihan dan notifikasi — Tagihan rutin diingatkan sebelum jatuh tempo. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: notif | ListRow + kartu notifikasi |
| 0:19.00 | 0:22.33 | 02 Aset | Banyak rekening | Banyak rekening dan kantong tabungan — Bank, tunai, dan dompet elektronik. Kantong untuk tujuan menabung. | i04: "Kelola banyak rekening, kantong tabungan bertarget, dan saldo gabungan." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | Shot a-aset.webp |
| 0:22.33 | 0:25.00 | 02 Aset | Kantong bertarget · saldo gabungan | Saldo gabungan, terlihat sekaligus — Total rekening dan kantong dihitung otomatis. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: coin | Card + ListCard (hitung naik) |
| 0:25.00 | 0:27.50 | 03 Analisis | Ringkasan · donat | Ringkasan dan diagram donat — Persentase pengeluaran per kategori, dalam satu pandangan. | i05: "Pahami pengeluaran lewat diagram dan tren. Klepon adalah asisten AI, bukan penasihat keuangan berlisensi." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: pop | donat SVG + legenda |
| 0:27.50 | 0:30.00 | 03 Analisis | Tren 30 hari · skor | Tren 30 hari dan skor kesehatan — Pantau arah pengeluaran dan nilai kesehatan keuangan. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | VTrend } |
| 0:30.00 | 0:32.83 | 03 Analisis | Klepon 1.0 | Klepon 1.0: analisis dan tanya jawab — Ajukan pertanyaan tentang data keuangan Anda. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: ding, key | kartu Klepon + ketik |
| 0:32.83 | 0:35.00 | 03 Analisis | Batas harian | Pemakaian dibatasi per hari — Setiap akun memiliki batas pertanyaan harian. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | VLimit } |
| 0:35.00 | 0:37.33 | 04 Utang & Piutang | Utang & piutang | Utang dan piutang tercatat rapi — Pinjaman ke dan dari orang lain, tersinkron dengan akun Anda. | i06: "Catat utang dan piutang, cicilan, serta jatuh tempo. Saldo rekening ikut berubah." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | Shot a-utang.webp |
| 0:37.33 | 0:40.00 | 04 Utang & Piutang | Rekening · tanggal & jam | Pilih rekening, tanggal, dan jam — Saldo rekening ikut berubah saat pinjaman dicatat. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: coin | ListRow x4 + saldo berubah |
| 0:40.00 | 0:42.00 | 04 Utang & Piutang | Cicilan · jatuh tempo · lunas | Cicilan, penambahan, dan pelunasan — Pantau jatuh tempo hingga status lunas. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: ding | Bar + Pill |
| 0:42.00 | 0:43.67 | 05 Ruang Pasangan | Kode undangan | Undang pasangan dengan kode — Cukup akun email untuk bergabung. | i07: "Ruang Pasangan. Undang pasangan dengan kode, kelola kas bersama, bagi adil sesuai penghasilan, wujudkan impian, dan susun daftar belanja." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: key | kode ketik + ListCard |
| 0:43.67 | 0:45.50 | 05 Ruang Pasangan | Kas bersama | Kas bersama dengan reaksi — Catat uang masuk dan keluar berdua. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | Shot screenshots-pasangan/1b-kas-bulan-filter.png (webp 640 px) |
| 0:45.50 | 0:47.00 | 05 Ruang Pasangan | Kantong | Kantong bersama, ikon dapat diubah — Tambah dan ubah jenis kantong sesuai kebutuhan. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | Shot screenshots-pasangan/1e-ubah-kantong.png (webp 640 px) |
| 0:47.00 | 0:48.67 | 05 Ruang Pasangan | Bagi Adil | Bagi Adil sesuai penghasilan — Porsi patungan mengikuti penghasilan masing-masing. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | Shot screenshots-pasangan/3-bagi-adil.png (webp 640 px) |
| 0:48.67 | 0:50.17 | 05 Ruang Pasangan | Kesehatan | Kesehatan keuangan bersama — Skor dihitung dari transaksi dan target bersama. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | Shot screenshots-pasangan/2-kesehatan.png (webp 640 px) |
| 0:50.17 | 0:51.83 | 05 Ruang Pasangan | Impian | Impian bersama dengan tenggat — Setor bertahap hingga target tercapai. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | Shot screenshots-pasangan/4b-impian-tenggat.png (webp 640 px) |
| 0:51.83 | 0:53.17 | 05 Ruang Pasangan | Belanja | Daftar belanja bersama — Centang barang yang sudah dibeli. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | Shot screenshots-pasangan/5-belanja.png (webp 640 px) |
| 0:53.17 | 0:55.00 | 05 Ruang Pasangan | Kartu obrolan | Kartu obrolan — Kartu flip acak untuk membuka pertanyaan berdua. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: toggle | Shot p-6b/p-6c, putar 3D |
| 0:55.00 | 0:57.50 | 06 Aset Digital | Impor BIP39 | DeFi Wallet: impor frasa pemulihan — Dompet non-kustodian. Kunci tetap di perangkat Anda. | i08: "Aset digital: impor frasa pemulihan, terima dan kirim di jaringan EVM, Solana, Kaspa, dan XRP Ledger. Aset digital berisiko. Bukan nasihat investasi." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: pop | grid 12 kata + ListCard |
| 0:57.50 | 1:00.17 | 06 Aset Digital | EVM · Solana · Kaspa · XRP | Empat keluarga jaringan — Enam jaringan EVM, Solana, Kaspa, dan XRP Ledger. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | VNets } |
| 1:00.17 | 1:03.00 | 06 Aset Digital | Terima & kirim | Terima dan kirim — Dikonfirmasi dengan sidik jari atau PIN. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | VSend } |
| 1:03.00 | 1:06.00 | 06 Aset Digital | Pantau · QRIS | Pantau di web, baca QRIS — Mode pantau hanya-baca dan pemindai QRIS. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | VWatch } |
| 1:06.00 | 1:09.00 | 07 Keamanan | PIN · sidik jari · Keystore | Kunci aplikasi berlapis — PIN, sidik jari, dan penyimpanan kunci di Android Keystore. | i09: "Dilindungi PIN, sidik jari, Keystore, dan verifikasi email." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: ding, tap | titik PIN + ListCard |
| 1:09.00 | 1:12.00 | 07 Keamanan | Verifikasi email · RLS | Akun yang terverifikasi — Kode verifikasi, atur ulang kata sandi, dan akses data per akun. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: key | kotak kode + ListCard |
| 1:12.00 | 1:14.17 | 08 Sinkronisasi & Cadangan | Sinkron HP-web | Sinkron dua arah, ponsel dan web — Catatan di ponsel muncul di website, dan sebaliknya. | i10: "Tersinkron di ponsel dan web, dengan cadangan Drive dan ekspor laporan." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | VSync } |
| 1:14.17 | 1:16.00 | 08 Sinkronisasi & Cadangan | Cadangan Drive | Cadangan dan pemulihan — Cadangan otomatis ke Google Drive, siap dipulihkan. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | VBackup } |
| 1:16.00 | 1:18.00 | 08 Sinkronisasi & Cadangan | Ekspor PDF · CSV · Excel | Ekspor dengan rentang tanggal — Unduh laporan dalam PDF, CSV, atau Excel. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: pop | Card rentang + 3 kartu format |
| 1:18.00 | 1:22.00 | 09 Widget | Lima jenis widget | Lima widget di layar utama — Pantau dan catat tanpa membuka aplikasi. | i11: "Lima widget di layar utama." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: pop | shots/widget.webp + Pill |
| 1:22.00 | 1:24.17 | 10 Website & Bahasa | drack.site · dasbor bento | Website drack.site — Dasbor ala bento, mode terang dan gelap. | i12: "Dasbor web, mode terang dan gelap, empat bahasa." | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | SFX: toggle | Shot dasbor-dark/light.webp |
| 1:24.17 | 1:26.00 | 10 Website & Bahasa | Empat bahasa | Empat bahasa — Indonesia, English, Melayu, dan 中文. | (narasi berlanjut) | Visual muncul bertahap, panel pindah dengan pudar silang | pudar silang (14 f) | musik saja | VLang } |
| 1:26.00 | 1:30.00 | Penutup | Ajakan | Kendali penuh atas keuangan Anda. / drack.site + catatan hukum | i13: "DRACK Wallet. Kunjungi drack titik site." | Logo, tombol drack.site, catatan kecil | fade out | SFX: whoosh, riser | CloseScene |

## Naskah narasi (persis, per adegan)

- i01: "Keuangan Anda layak dikelola dengan teliti."
- i02: "Perkenalkan, DRACK Wallet."
- i03: "Catat pemasukan, pengeluaran, dan transfer. Atur kategori, anggaran, dan pengingat tagihan. Cukup geser, atau gunakan suara."
- i04: "Kelola banyak rekening, kantong tabungan bertarget, dan saldo gabungan."
- i05: "Pahami pengeluaran lewat diagram dan tren. Klepon adalah asisten AI, bukan penasihat keuangan berlisensi."
- i06: "Catat utang dan piutang, cicilan, serta jatuh tempo. Saldo rekening ikut berubah."
- i07: "Ruang Pasangan. Undang pasangan dengan kode, kelola kas bersama, bagi adil sesuai penghasilan, wujudkan impian, dan susun daftar belanja."
- i08: "Aset digital: impor frasa pemulihan, terima dan kirim di jaringan EVM, Solana, Kaspa, dan XRP Ledger. Aset digital berisiko. Bukan nasihat investasi."
- i09: "Dilindungi PIN, sidik jari, Keystore, dan verifikasi email."
- i10: "Tersinkron di ponsel dan web, dengan cadangan Drive dan ekspor laporan."
- i11: "Lima widget di layar utama."
- i12: "Dasbor web, mode terang dan gelap, empat bahasa."
- i13: "DRACK Wallet. Kunjungi drack titik site."

## Daftar periksa cakupan fitur

Setiap fitur diverifikasi pada kode sebelum dimasukkan (aplikasi: `app/src/main/java/com/example/**`; website: `web/src/**`; Supabase: `supabase/**`). Kolom terakhir adalah ketukan tempat fitur tampil.

| Fitur | Bukti di kode | Ketukan |
|---|---|---|
| Pemasukan, pengeluaran, transfer | `ManualAddTxScreen.kt`, `Ledger.kt` | 01 Pemasukan · pengeluaran · transfer |
| Kategori & subkategori, ikon dapat diatur | `Data.kt` (CategoryEntity, SubcategoryEntity, kolom icon), `CategoryIconPack.kt` | 01 Kategori & subkategori |
| Anggaran per kategori/subkategori | `web/src/components/BudgetManager.tsx`, `TransactionBudgetDao.kt` | 01 Kategori & subkategori |
| Geser untuk ubah/hapus | `SwipeToDelete.kt`, `Screens.kt` | 01 Geser · input suara |
| Input suara | `ui/voice/VoiceInputDialog.kt`, `voice/VoiceTransactionParser.kt` | 01 Geser · input suara |
| Pengingat tagihan & notifikasi pembayaran | `ReminderSchedulerScreen.kt`, `notification/*` | 01 Pengingat tagihan |
| Banyak rekening | `AssetsScreen.kt`, `Data.kt` | 02 Banyak rekening |
| Kantong tabungan bertarget, saldo gabungan | `Data.kt` (PocketEntity), tangkapan layar Aset | 02 Kantong bertarget · saldo gabungan |
| Ringkasan pengeluaran, donat dengan persentase | `ExpenseAnalyticsScreen.kt`, `web/src/components/Donut.tsx` | 03 Ringkasan · donat |
| Tren 30 hari, skor kesehatan keuangan | `ExpenseTrendLineChart.kt`, `Klepon.tsx` (skor 0–100) | 03 Tren 30 hari · skor |
| Klepon 1.0 (analisis AI + tanya jawab) | `ExpenseAnalyticsScreen.kt`, `supabase/functions/klepon` | 03 Klepon 1.0 |
| Batas pemakaian harian Klepon | `supabase/functions/klepon/index.ts` (DAILY_LIMIT), migrasi `0002_klepon_usage.sql` | 03 Batas harian |
| Utang & piutang: rekening, tanggal & jam, kontak, cicilan/penambahan, jatuh tempo, lunas, saldo berubah | `DebtScreen.kt`, `ContactsUi.kt`, `Data.kt` (DebtEntity, DebtEntryEntity, ContactEntity) | 04 (tiga ketukan) |
| Undang pasangan dengan kode, cukup akun email | `CoupleModels.kt` (inviteCode, drack.site/join), `CoupleAuthAndPairingScreen.kt` | 05 Kode undangan |
| Kas bersama dengan reaksi | `CoupleCollaborationScreen.kt` (reactions) | 05 Kas bersama |
| Jenis kantong bersama (tambah/ubah, ikon) | `CoupleCollaborationScreen.kt`, tangkapan layar 1d/1e | 05 Kantong |
| Bagi Adil sesuai penghasilan | `CoupleCollaborationScreen.kt` | 05 Bagi Adil |
| Kesehatan keuangan bersama | `CoupleCollaborationScreen.kt` | 05 Kesehatan |
| Impian bersama dengan tenggat | `CoupleCollaborationScreen.kt` | 05 Impian |
| Daftar belanja bersama | `CoupleCollaborationScreen.kt` | 05 Belanja |
| Kartu obrolan (kartu flip acak) | `CoupleCollaborationScreen.kt` (animasi flip) | 05 Kartu obrolan |
| Impor frasa pemulihan BIP39 | `defi/EvmWallet.kt`, `SolanaWallet.kt`, `XrplWallet.kt` | 06 Impor BIP39 |
| EVM (Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain), Solana, Kaspa, XRP Ledger | `defi/EvmNetworks.kt`, `Chains.kt`, `KaspaEngine.kt`, `XrplApi.kt` | 06 EVM · Solana · Kaspa · XRP |
| Terima dan kirim | `defi/DefiWalletScreen.kt` | 06 Terima & kirim |
| Mode pantau (watch-only) di website | `web/src/views/Defi.tsx` ("Hanya pantau") | 06 Pantau · QRIS |
| Pemindai QRIS (baca saja) | `defi/Qris.kt` | 06 Pantau · QRIS |
| PIN aplikasi dan sidik jari | `security/AppPinManager.kt`, `BiometricAuthManager.kt` | 07 PIN · sidik jari · Keystore |
| Penyimpanan kunci di Android Keystore | `defi/SecureVault.kt` | 07 PIN · sidik jari · Keystore |
| Verifikasi email dengan kode, atur ulang kata sandi lewat email | `EmailVerifyDialog.kt`, `web/src/views/ResetPassword.tsx` | 07 Verifikasi email · RLS |
| Data per akun dengan aturan akses (RLS) | `supabase/migrations/0001_init.sql` | 07 Verifikasi email · RLS |
| Sinkronisasi dua arah HP-web, realtime | `CloudSync.kt` (postgresChangeFlow) | 08 Sinkron HP-web |
| Cadangan Google Drive otomatis + pemulihan | `CloudBackup.kt` (autoBackupIfDue), `GoogleDriveBackupManager.kt` | 08 Cadangan Drive |
| Ekspor PDF/CSV/Excel dengan rentang tanggal | `web/src/components/ExportModal.tsx`, `report/PdfReportGenerator.kt` | 08 Ekspor PDF · CSV · Excel |
| Widget layar utama (lima jenis) | `DrackWidget.kt` (BALANCE, QUICK, BUDGET, RECENT, REMINDER) | 09 Lima jenis widget |
| Website drack.site: dasbor bento, halaman depan | `web/src/styles.css` (bento), `Landing.tsx` | 10 drack.site · dasbor bento |
| Mode terang dan gelap | `web/src/ctx.tsx` (toggleTheme), `FlipKnopDayNight.kt` | 10 drack.site · dasbor bento |
| Empat bahasa (Indonesia, English, Melayu, 中文) | `web/src/i18n/index.ts` (LANGS), `I18n.kt` | 10 Empat bahasa |

Catatan cakupan: halaman depan (landing) tidak ditampilkan sebagai layar tersendiri; hanya dasbor bento yang diperlihatkan, sedangkan nama "drack.site" muncul pada ketukan website dan penutup. Bahasa aplikasi Android dan website sama-sama mendukung empat bahasa menurut `I18n.kt` dan `web/src/i18n`.
