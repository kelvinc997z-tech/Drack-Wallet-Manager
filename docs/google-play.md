# Rencana rilis Google Play

Status kode: build Play sudah disiapkan. Jalankan workflow **Rilis AAB (Google Play)** (`.github/workflows/release-aab.yml`) dari `main`.
Hasilnya AAB bertanda tangan kunci upload, tanpa pembaruan mandiri dan tanpa izin `REQUEST_INSTALL_PACKAGES`.
Build unduhan langsung (APK di R2) tidak berubah.

## 1. Akun & aplikasi
- Daftar Google Play Console (biaya sekali US$25). Akun pribadi baru wajib verifikasi identitas.
- Akun **pribadi** baru: uji tertutup minimal **12 penguji selama 14 hari berturut-turut** sebelum boleh produksi. Akun organisasi tidak dikenai syarat ini.
- Package name build Play: `com.drackwallet` (dipakai otomatis saat `PLAY_BUILD=true`). Bersifat permanen setelah dipublikasikan. Build unduhan langsung tetap `com.aistudio.kaspintar.vfruqk` supaya pembaruan lewat pop-up tidak putus; keduanya terpasang sebagai aplikasi terpisah.
- Aktifkan **Play App Signing**. Keystore saat ini (alias `upload`) menjadi kunci upload. Simpan cadangannya.

## 2. Kebijakan yang paling berisiko
| Hal | Kondisi | Tindakan |
|---|---|---|
| Pembaruan mandiri / pemasang APK | Dilarang di Play | Sudah dimatikan di build Play (`PLAY_BUILD=true`) |
| Dompet kripto | Dompet non-kustodian diperbolehkan | Isi Financial features declaration; jelaskan kunci hanya di perangkat, tanpa jual-beli/penukaran aset oleh kami |
| Fitur keuangan | Perlu deklarasi & kebijakan privasi | Tidak ada pinjaman/kredit yang kami tawarkan; sebutkan itu |
| Izin lokasi (kasar) | Dipakai tema Nature (cuaca/waktu setempat) | Jelaskan di form izin; opsional, tidak wajib |
| Izin mikrofon | Input suara | Jelaskan, diminta saat dipakai |
| Notifikasi, boot, biometrik | Pengingat, widget, kunci aplikasi | Standar |
| Langganan Pro | Bila dijual di aplikasi, wajib Google Play Billing | Saat ini Pro dibeli di luar Play; **ini kemungkinan ditolak**. Pilih: Play Billing, atau sembunyikan pembelian di build Play |

## 3. Formulir Play Console
- Data safety: data yang dikumpulkan (email, transaksi tersinkron ke Supabase, ID perangkat bila ada), terenkripsi dalam transit, bisa minta hapus akun. Samakan dengan halaman Privasi di web.
- URL kebijakan privasi (drack.site/privacy) dan URL penghapusan akun/data.
- Content rating (kuesioner), target audiens (bukan anak-anak), kategori Keuangan.
- Pengungkapan iklan: tidak ada. Akses aplikasi: sediakan akun demo bila ada layar login.
- Listing: ikon 512×512, feature graphic 1024×500, minimal 2 screenshot ponsel, deskripsi pendek (≤80) dan panjang (≤4000), bahasa id/en/ms/zh.

## 4. Urutan kerja
1. Putuskan soal Pro/Billing (package name sudah `com.drackwallet`).
2. Buat akun Console, buat aplikasi, isi data safety dan deklarasi.
3. Jalankan workflow AAB, unggah ke jalur **Pengujian tertutup**, undang 12+ penguji (grup Google/email).
4. Tunggu 14 hari, perbaiki masukan, ajukan akses produksi.
5. Rilis produksi bertahap (mulai 10–20%).

## 5. Perlu keputusan pemilik
- Pro: Play Billing atau tidak dijual di build Play.
- Akun pribadi vs organisasi (menentukan syarat 12 penguji).
- Nama tampil dan email kontak developer (publik).
