# Analisis base.apk (DRACK Wallet Manager)

## Fakta yang terbaca dari APK
- Package: com.aistudio.kaspintar.vfruqk, versi 1.0 (code 1), minSdk 24, targetSdk 36, ukuran 31 MB, 14 file dex.
- Ini build DEBUG dari kode v2 (ada Ledger, BootReceiver, transferId, ManageKt, FxKt di dex).
- Izin: INTERNET, ACCESS_NETWORK_STATE, USE_BIOMETRIC, USE_FINGERPRINT, RECORD_AUDIO, POST_NOTIFICATIONS, VIBRATE.

## Kekurangan, urut prioritas

### Tinggi
1. **Debuggable + ditandatangani sertifikat debug.** `debuggable=true`: siapa pun dengan adb bisa membaca data app (`run-as`).
   Tidak bisa diunggah ke Play Store. Rilis harus memakai build release dengan keystore sendiri.
2. **Backup membawa seluruh data keuangan.** `allowBackup=true` dan `data_extraction_rules.xml` masih berisi contoh kosong,
   jadi database Room ikut cloud backup/device transfer. Isi `<exclude>` untuk database, atau set allowBackup=false.
3. **Tidak ada penguncian app.** `BiometricAuthManager` hanya dipakai kode lama (paket ui.components) yang tidak dipanggil
   oleh layar aktif. Tidak ada `FLAG_SECURE` sama sekali: saldo tampil di recent apps dan bisa di-screenshot.
4. **Kode mati ikut terpasang.** Dex berisi sekitar 1.700 class com.example, tetapi paket `moneymanager` tidak mengimpor
   satu pun dari `ui.*`, `data.*`, `voice.*`, `security.*`. Isinya: database Room kedua (`data.local`), FinanceViewModel,
   CoupleViewModel, Firestore couple repository, VoiceInputDialog. Ini menambah ukuran dan permukaan serangan
   (aturan Firestore couples/users yang longgar tetap aktif walau fiturnya tak terpakai UI baru).
5. **Izin tidak dipakai UI aktif.** RECORD_AUDIO hanya dipakai VoiceInputDialog (kode mati); USE_FINGERPRINT sudah deprecated
   (USE_BIOMETRIC cukup). Izin mikrofon di app keuangan menurunkan kepercayaan dan memicu review Play.

### Sedang
6. **Aset tak terpakai ~1,3 MB**: `ic_app_logo_*.jpg` (350 KB), `img_finance_growth_*.jpg` (674 KB), `res/raw/videoplayback.mp4`
   (206 KB), `hello.wav` (27 KB). Tidak ada referensi dari kode aktif.
7. **Belum dioptimalkan**: classes.dex 42 MB menandakan tanpa R8. Build rilis perlu `isMinifyEnabled` + `isShrinkResources`.
8. **applicationId dari AI Studio** (`com.aistudio.kaspintar.vfruqk`) dan versi 1.0/1. Ganti ke ID milikmu sebelum rilis
   (mengganti ID berarti app baru, jadi putuskan sekarang).
9. **Kontras warna rendah** pada teks berwarna di atas kartu kaca (detail di COLOR_ANALYSIS.md). Sudah diperbaiki di v3.
10. **Model AI `gemini-3.8-flash`** belum terverifikasi di dokumentasi Firebase yang saya cari, dan ringkasan keuangan
    dikirim ke cloud tanpa persetujuan eksplisit pengguna.

### Fungsi yang masih bisa ditambah
Ekspor/impor backup lokal terenkripsi, date picker pada transaksi, PIN/biometrik aktif di layar utama,
pencarian di Mutasi, edit transaksi (saat ini hanya hapus + undo).

## Batas analisis
Saya membaca manifest, daftar class, resource, dan string di dex; saya tidak menjalankan app. Temuan perilaku runtime
(mis. crash di perangkat tertentu) tidak bisa saya pastikan dari APK saja.
