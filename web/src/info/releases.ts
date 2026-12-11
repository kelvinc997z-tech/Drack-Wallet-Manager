/**
 * Catatan rilis untuk halaman /rilis. Salin dari WhatsNew.kt (RELEASE_NOTES) setiap kali merilis versi baru,
 * terbaru di atas. Hanya cantumkan yang terlihat oleh pengguna.
 */
export type Release = { version: string; date: string; notes: string[] }

export const RELEASES: Release[] = [
  { version: '1.1.58', date: '11 Desember 2026', notes: [
    'Cadangan Cloud kini otomatis tiap 4 jam di latar belakang saat ada internet, dan dilewati bila data tidak berubah. Tombol Backup tetap ada.',
  ] },
  { version: '1.1.57', date: '11 Desember 2026', notes: [
    'Database di HP kini dienkripsi (SQLCipher), kuncinya dijaga Android Keystore. Data lama dipindahkan otomatis saat pertama dibuka; file lama baru dihapus setelah salinan terenkripsinya terbukti identik.',
    'Cadangan file kini selalu terenkripsi dengan kata sandi (.drack). File .json lama tetap bisa dipulihkan.',
    'Saldo tidak lagi tampil di layar aplikasi terbaru saat kunci PIN aktif, dan log di versi rilis tidak lagi memuat data pengingat.',
  ] },
  { version: '1.1.56', date: '10 Desember 2026', notes: [
    'Tombol panah bulan dan beberapa tombol ikon kecil lebih mudah diketuk dan dibaca TalkBack; teks yang sangat kecil dinaikkan.',
    'Tanggal transaksi tidak lagi terpotong di daftar; kartu Total Aset di tema berwarna tidak lagi bertumpuk dengan lencana streak.',
    'Mutasi lebih rapi: pilihan Bulan Ini/Semua Database pindah di bawah judul. Hapus dari layar Ubah transaksi kini langsung, dengan tombol Urungkan.',
    'Transaksi berulang bulanan tidak lagi bergeser tanggalnya, dan tombol Catat di notifikasi tidak terkirim ulang.',
  ] },
  { version: '1.1.55', date: '10 Desember 2026', notes: [
    'Ubah transaksi memakai layar Catat transaksi yang baru, sudah terisi data transaksinya.',
    'Tombol Back di ruang pasangan mundur satu layar, tidak lagi langsung ke ruang pribadi.',
    'Lencana streak (api) selalu tampil di samping ikon sembunyikan saldo, juga saat streak masih 0.',
    'Perbaikan di Android 7: aplikasi tidak lagi tertutup sendiri saat memuat tanggal, logo rekening tampil, dan pembaruan dari dalam aplikasi bisa dipasang.',
  ] },
  { version: '1.1.54', date: '10 Desember 2026', notes: [
    'Pencatat otomatis dari notifikasi bank dan e-wallet tampil sebagai pulau (island): ketuk untuk membuka, lalu Tambah, dan bisa Urungkan dengan progres anggaran.',
    'Semua notifikasi aplikasi (tawaran catat, tagihan, pengingat, pasangan) berbentuk pil hitam yang melayang di atas layar.',
  ] },
  { version: '1.1.53', date: '10 Desember 2026', notes: [
    'Catat transaksi dirombak: nominal besar dengan tombol angka sendiri, kategori berupa chip dengan subkategori di bawahnya, rekening dan tanggal ringkas, plus Simpan & lagi.',
    'Streak pencatatan: lencana api di samping ikon sembunyikan saldo menghitung hari berturut-turut; mulai 7 hari apinya beranimasi, sampai tonggak 100 hari.',
    'Tema Thumbelina terang dan malam lebih terbaca: warna masuk/keluar, tombol, tab, dan nama dompet.',
  ] },
  { version: '1.1.52', date: '9 Desember 2026', notes: [
    'Scan nota memilih kategori otomatis dari isi nota (toko dan barang), bukan hanya dari kategori umum.',
    'Tema Thumbelina: judul Ruang Pasangan, kolom ketik obrolan, tab jenis transaksi, dan tombol scan lebih mudah dibaca.',
  ] },
  { version: '1.1.50', date: '9 Desember 2026', notes: [
    'Scan nota: foto dari kamera kini diproses (tidak lagi terhenti karena kunci aplikasi), dan jam transaksi memakai jam saat memindai.',
    'Tanggal hasil scan nota hanya dipakai bila wajar (maksimal 31 hari lalu), supaya transaksi tidak hilang ke bulan lain.',
  ] },
  { version: '1.1.49', date: '9 Desember 2026', notes: [
    'DeFi Wallet: kirim dan terima USDT (TRC-20) di jaringan TRON, lengkap dengan saldo, perkiraan biaya TRX, dan pemeriksaan isi transaksi sebelum ditandatangani.',
    'Sheet Tanya Klepon bisa ditarik ke atas; filter di layar Utang lebih mudah dibaca.',
  ] },
  { version: '1.1.48', date: '9 Desember 2026', notes: [
    'Tanya Klepon: tombol bulat di layar Analisis untuk mengobrol dengan Klepon AI tentang keuangan bulan ini.',
    'Template kartu bank: pilih produk kartu (misalnya Mandiri Gold, BRI Simpedes) di pengaturan rekening.',
    'Chat pasangan lebih mudah dibaca, ada tombol Rp untuk membagikan transaksi, dan tanda "dibaca" diperbaiki.',
  ] },
]
