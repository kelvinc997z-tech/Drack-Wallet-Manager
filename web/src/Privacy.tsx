/**
 * Halaman Kebijakan Privasi & Keamanan: https://drack.site/privasi
 * Isi harus sesuai praktik nyata aplikasi (Supabase, Cloudflare, Resend, Gemini, node blockchain publik).
 * Ubah halaman ini setiap kali ada layanan pihak ketiga baru atau data baru yang dikumpulkan.
 */
const UPDATED = '11 Desember 2026'
const COMPANY = 'PT DRACK THINGS INDONESIA'
const CONTACT_EMAIL = 'support@drack.site'

const S = { h2: { fontSize: 19, margin: '30px 0 8px' }, p: { color: 'var(--dim)', lineHeight: 1.7, margin: '0 0 10px' }, li: { color: 'var(--dim)', lineHeight: 1.7, marginBottom: 6 } } as const

export default function Privacy() {
  return (
    <main style={{ minHeight: '100vh', padding: '32px 20px 64px' }}>
      <article style={{ maxWidth: 760, margin: '0 auto' }}>
        <a href="/" style={{ display: 'inline-flex', alignItems: 'center', gap: 10, color: 'var(--ink)', fontWeight: 700, textDecoration: 'none' }}>
          <img src="/logo.png" alt="" width={34} height={34} style={{ borderRadius: 9 }} />DRACK Wallet
        </a>
        <h1 style={{ fontSize: 30, margin: '26px 0 6px' }}>Kebijakan Privasi &amp; Keamanan</h1>
        <p style={S.p}>Berlaku untuk aplikasi Android DRACK Wallet dan situs drack.site. Terakhir diperbarui {UPDATED}.</p>
        <p style={S.p}>DRACK Wallet dikelola oleh {COMPANY} ("kami"). Kebijakan ini menjelaskan data apa yang kami simpan, untuk apa, siapa saja pihak yang ikut memprosesnya, dan bagaimana Anda mengendalikannya.</p>

        <h2 style={S.h2}>1. Data yang kami simpan</h2>
        <ul>
          <li style={S.li}><b>Akun:</b> alamat email, nama tampilan, dan kata sandi (disimpan dalam bentuk hash oleh penyedia autentikasi, kami tidak bisa membacanya). Bila masuk dengan Google, kami menerima email dan nama dari akun Google Anda.</li>
          <li style={S.li}><b>Catatan keuangan:</b> rekening, transaksi, kategori, kantong, anggaran, pengingat tagihan, utang dan piutang, serta daftar nama orang yang Anda catat. Data ini disinkronkan agar sama di HP dan web.</li>
          <li style={S.li}><b>Ruang Pasangan:</b> transaksi bersama, target, daftar belanja, kartu obrolan, dan kantong bersama. Data ini bisa dilihat dan diubah oleh Anda dan pasangan yang tergabung di ruang yang sama.</li>
          <li style={S.li}><b>Cadangan:</b> salinan data catatan keuangan Anda yang tersimpan di akun Anda bila fitur cadangan cloud dipakai.</li>
          <li style={S.li}><b>DeFi Wallet:</b> hanya alamat publik dompet Anda, agar dasbor web bisa menampilkan saldo dalam mode pantau. Frasa pemulihan dan kunci privat <b>tidak pernah</b> dikirim ke server kami.</li>
        </ul>
        <p style={S.p}>Kami tidak memasang iklan, tidak memakai pelacak analitik pihak ketiga, dan tidak menjual data Anda.</p>

        <h2 style={S.h2}>2. Data yang tetap di perangkat Anda</h2>
        <ul>
          <li style={S.li}>Database catatan keuangan di HP, dienkripsi (SQLCipher) dengan kunci yang dijaga Android Keystore. Cadangan berupa file (.drack) selalu dienkripsi dengan kata sandi pilihan Anda.</li>
          <li style={S.li}>Frasa pemulihan dan kunci privat dompet kripto, dienkripsi dengan Android Keystore. Kami tidak bisa memulihkannya bila hilang, jadi simpan frasa pemulihan Anda secara offline.</li>
          <li style={S.li}>PIN aplikasi dan data sidik jari. Sidik jari diperiksa oleh sistem Android dan tidak pernah sampai ke aplikasi maupun ke kami.</li>
          <li style={S.li}>Hasil pemindaian kode QR (misalnya QRIS) dibaca di perangkat dan hanya ditampilkan, tidak dikirim ke kami.</li>
          <li style={S.li}>Tawaran catat dari notifikasi (opsional, mati secara bawaan): bila Anda mengaktifkannya dan memberi akses notifikasi di Pengaturan Android, aplikasi membaca notifikasi hanya dari aplikasi bank atau e-wallet yang Anda pilih, untuk menawarkan pencatatan transaksi. Pembacaan dan penguraian terjadi di perangkat tanpa koneksi internet. Teks notifikasi tidak disimpan, tidak dicatat ke log, dan tidak dikirim ke kami; yang tersimpan hanya pilihan aplikasi dan penanda nominal sementara untuk mencegah tawaran ganda. Transaksi baru tersimpan bila Anda menekan Simpan.</li>
        </ul>

        <h2 style={S.h2}>3. Pihak yang ikut memproses data</h2>
        <ul>
          <li style={S.li}><b>Supabase:</b> database dan autentikasi akun. Setiap baris data dilindungi aturan akses (Row Level Security) sehingga hanya pemilik akun, atau anggota Ruang Pasangan untuk data bersama, yang bisa membacanya.</li>
          <li style={S.li}><b>Cloudflare:</b> hosting situs drack.site dan layanan kecil untuk kode verifikasi email serta asisten Klepon.</li>
          <li style={S.li}><b>Resend:</b> pengiriman email kode verifikasi (OTP) ke alamat email Anda.</li>
          <li style={S.li}><b>Google (Gemini API):</b> saat Anda memakai asisten Klepon, layanan kami menghitung metrik dari ringkasan keuangan Anda (total per bulan hingga 6 bulan, total per kategori dan subkategori, pengeluaran per hari dalam seminggu, 5 transaksi terbesar bulan itu beserta catatannya, tagihan berulang, total utang dan piutang tanpa nama orang, serta saldo rekening dan kantong), lalu mengirim metrik tersebut dan pertanyaan yang Anda ketik ke Gemini untuk ditulis menjadi analisis. Daftar transaksi lengkap, nama orang, dan identitas akun tidak ikut dikirim. Pemakaian Klepon dibatasi per hari.</li>
          <li style={S.li}><b>Google (Gemini API), scan nota:</b> saat Anda menekan "Scan nota", foto nota dikecilkan di perangkat lalu dikirim lewat layanan kami ke Gemini untuk dibaca (total, nama toko, tanggal, kategori, daftar barang). Foto tidak kami simpan di server kami; hasil bacaan hanya mengisi formulir dan baru tersimpan bila Anda menyimpannya. Jangan memotret nota yang memuat data pribadi yang tidak ingin Anda kirim, misalnya nama atau nomor kartu. Scan nota memakai kuota Klepon Anda.</li>
          <li style={S.li}><b>Unduhan dan pembaruan aplikasi:</b> file APK dan informasi versi (dl.drack.site) disajikan lewat Cloudflare. Saat aplikasi dibuka, aplikasi membaca informasi versi untuk memberi tahu bila ada pembaruan. Permintaan ini tidak membawa data akun Anda; seperti semua layanan web, alamat IP Anda terlihat oleh Cloudflare.</li>
          <li style={S.li}><b>Logo merek:</b> logo bank, e-wallet, aplikasi investasi, saham, dan ETF diambil server kami dari layanan ikon situs Google (gstatic.com) berdasarkan daftar merek tetap, lalu disimpan sementara di server kami. Perangkat Anda tidak terhubung langsung ke Google untuk ini, dan yang diminta hanya domain merek, tanpa data akun atau identitas Anda.</li>
          <li style={S.li}><b>Open-Meteo (cuaca):</b> hanya bila Anda memilih tema Alam Live. Aplikasi mengirim koordinat kasar (dari izin lokasi kasar bila Anda memberikannya, atau titik Jakarta bila tidak) untuk mendapat cuaca dan jam setempat. Tidak ada data akun yang ikut dikirim.</li>
          <li style={S.li}><b>Node blockchain publik</b> (misalnya publicnode.com, Solana, XRP Ledger, Kaspa): saat Anda melihat saldo atau mengirim kripto, alamat publik dan transaksi yang sudah Anda tandatangani dikirim ke jaringan. Transaksi di blockchain bersifat publik dan permanen.</li>
        </ul>

        <h2 style={S.h2}>4. Keamanan</h2>
        <ul>
          <li style={S.li}>Semua koneksi memakai HTTPS. Aplikasi Android menolak koneksi yang tidak terenkripsi.</li>
          <li style={S.li}>Akses data dibatasi per akun di sisi database, bukan hanya di aplikasi.</li>
          <li style={S.li}>Email harus diverifikasi dengan kode sekali pakai sebelum akun dipakai.</li>
          <li style={S.li}>Aplikasi bisa dikunci dengan PIN atau sidik jari dan terkunci lagi setelah lama di latar belakang. Dasbor web keluar otomatis setelah 30 menit tidak dipakai.</li>
          <li style={S.li}>Situs memakai Content Security Policy yang ketat untuk mengurangi risiko skrip berbahaya.</li>
          <li style={S.li}>Tidak ada sistem yang sepenuhnya kebal. Bila kami mengetahui kebocoran yang memengaruhi data Anda, kami akan memberi tahu Anda lewat email yang terdaftar.</li>
        </ul>

        <h2 style={S.h2}>5. Hak dan kendali Anda</h2>
        <ul>
          <li style={S.li}>Melihat dan mengubah data Anda kapan saja di aplikasi atau dasbor web.</li>
          <li style={S.li}>Mengekspor data ke CSV, Excel, atau PDF dari dasbor web dan aplikasi.</li>
          <li style={S.li}>Menghapus catatan tertentu. Penghapusan ikut tersinkron ke semua perangkat Anda.</li>
          <li style={S.li}>Meminta penghapusan akun beserta semua datanya dengan mengikuti langkah di <a href="/hapus-akun">halaman Hapus akun dan data</a> (kirim email ke <a href={`mailto:${CONTACT_EMAIL}`}>{CONTACT_EMAIL}</a> dari alamat email akun Anda). Kami memprosesnya paling lambat 30 hari.</li>
        </ul>

        <h2 style={S.h2}>6. Penyimpanan data</h2>
        <p style={S.p}>Data disimpan selama akun Anda aktif. Setelah akun dihapus, data catatan keuangan, cadangan, dan alamat dompet publik ikut dihapus dari database kami.</p>

        <h2 style={S.h2}>7. Anak-anak</h2>
        <p style={S.p}>DRACK Wallet tidak ditujukan untuk anak di bawah 17 tahun. Fitur dompet kripto hanya untuk pengguna dewasa yang memahami risikonya.</p>

        <h2 style={S.h2}>8. Perubahan kebijakan</h2>
        <p style={S.p}>Bila kebijakan ini berubah, tanggal di bagian atas ikut diperbarui. Perubahan besar akan kami umumkan di aplikasi atau lewat email.</p>

        <h2 style={S.h2}>9. Kontak</h2>
        <p style={S.p}>
          {COMPANY}
           · <a href={`mailto:${CONTACT_EMAIL}`}>{CONTACT_EMAIL}</a>
        </p>

        <p style={{ ...S.p, marginTop: 40 }}><a href="/">← Kembali ke beranda</a></p>
      </article>
    </main>
  )
}
