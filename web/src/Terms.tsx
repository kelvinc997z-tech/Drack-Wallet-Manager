/**
 * Halaman Syarat & Ketentuan: https://drack.site/syarat
 * Draf umum; isinya harus sesuai praktik aplikasi. Sebaiknya ditinjau penasihat hukum sebelum dipakai untuk keperluan resmi.
 */
const UPDATED = '11 Desember 2026'
const COMPANY = 'PT DRACK THINGS INDONESIA'
const CONTACT_EMAIL = 'support@drack.site'

const S = { h2: { fontSize: 19, margin: '30px 0 8px' }, p: { color: 'var(--dim)', lineHeight: 1.7, margin: '0 0 10px' }, li: { color: 'var(--dim)', lineHeight: 1.7, marginBottom: 6 } } as const

export default function Terms() {
  return (
    <main style={{ minHeight: '100vh', padding: '32px 20px 64px' }}>
      <article style={{ maxWidth: 760, margin: '0 auto' }}>
        <a href="/" style={{ display: 'inline-flex', alignItems: 'center', gap: 10, color: 'var(--ink)', fontWeight: 700, textDecoration: 'none' }}>
          <img src="/logo.png" alt="" width={34} height={34} style={{ borderRadius: 9 }} />DRACK Wallet
        </a>
        <h1 style={{ fontSize: 30, margin: '26px 0 6px' }}>Syarat &amp; Ketentuan</h1>
        <p style={S.p}>Berlaku untuk aplikasi Android DRACK Wallet dan situs drack.site. Terakhir diperbarui {UPDATED}.</p>
        <p style={S.p}>Dengan membuat akun atau memakai DRACK Wallet, Anda menyetujui syarat ini. DRACK Wallet dikelola oleh {COMPANY} ("kami"). Cara kami memperlakukan data Anda dijelaskan di <a href="/privasi">Kebijakan Privasi</a>.</p>

        <h2 style={S.h2}>1. Layanan</h2>
        <p style={S.p}>DRACK Wallet adalah alat pencatat keuangan pribadi dan bersama pasangan: transaksi, rekening, anggaran, utang dan piutang, daftar belanja, pelacak aset, asisten Klepon, dan dompet kripto yang kuncinya disimpan di perangkat Anda. Kami bukan bank, bukan penyedia pembayaran, dan bukan penasihat keuangan atau investasi.</p>

        <h2 style={S.h2}>2. Akun</h2>
        <ul>
          <li style={S.li}>Anda harus berusia minimal 17 tahun dan memberi data yang benar.</li>
          <li style={S.li}>Anda bertanggung jawab menjaga kata sandi, PIN, dan perangkat Anda. Beri tahu kami bila akun Anda dipakai orang lain.</li>
          <li style={S.li}>Ruang Pasangan membagikan data tertentu kepada pasangan yang Anda undang. Undang hanya orang yang Anda percaya; Anda dapat keluar dari ruang itu kapan saja.</li>
        </ul>

        <h2 style={S.h2}>3. Informasi bukan saran</h2>
        <ul>
          <li style={S.li}>Analisis Klepon, harga aset, hasil scan nota, dan perhitungan lain bersifat perkiraan dan bisa keliru atau tertunda. Periksa hasilnya sebelum mengandalkannya.</li>
          <li style={S.li}>Tidak ada isi di aplikasi ini yang merupakan saran investasi, pajak, atau hukum. Keputusan keuangan sepenuhnya milik Anda.</li>
        </ul>

        <h2 style={S.h2}>4. Pelacak Crypto dan ETF</h2>
        <ul>
          <li style={S.li}>Fitur Crypto, ETF, saham, dan emas di DRACK Wallet hanya untuk <b>memantau portofolio</b>: aplikasi menghitung nilai dari jumlah yang Anda masukkan dan harga pasar terbaru.</li>
          <li style={S.li}>Ini bukan saran, rekomendasi, atau penawaran untuk membeli, menjual, atau menahan aset apa pun. Kami tidak menjual aset, tidak menjadi perantara perdagangan, dan tidak mengelola dana Anda.</li>
          <li style={S.li}>Harga berasal dari sumber pihak ketiga dan bisa tertunda, keliru, atau tidak tersedia. Nilai aset kripto dan ETF dapat turun tajam, dan hasil di masa lalu tidak menjamin hasil di masa depan. Putuskan sendiri, dan bila perlu tanya penasihat keuangan berlisensi.</li>
        </ul>

        <h2 style={S.h2}>5. Dompet kripto</h2>
        <ul>
          <li style={S.li}>Frasa pemulihan dan kunci privat hanya ada di perangkat Anda. Kami tidak dapat memulihkannya bila hilang. Simpan frasa pemulihan secara offline.</li>
          <li style={S.li}>Transaksi blockchain bersifat permanen dan tidak bisa dibatalkan. Periksa alamat dan jumlah sebelum mengirim. Kami tidak bertanggung jawab atas dana yang terkirim ke alamat yang salah, kehilangan kunci, atau perubahan harga aset.</li>
        </ul>

        <h2 style={S.h2}>6. Penggunaan yang dilarang</h2>
        <ul>
          <li style={S.li}>Memakai layanan untuk melanggar hukum, penipuan, atau pencucian uang.</li>
          <li style={S.li}>Mengganggu, membebani, atau mencoba menembus keamanan layanan, termasuk memakai Klepon atau scan nota sebagai alat AI umum atau mengirim konten yang bukan nota.</li>
          <li style={S.li}>Membongkar, menyalin, atau menjual ulang aplikasi tanpa izin.</li>
        </ul>

        <h2 style={S.h2}>7. DRACK Pro dan dukungan</h2>
        <p style={S.p}>Sebagian fitur (misalnya kuota Klepon yang lebih besar) tersedia untuk akun DRACK Pro. Rincian harga dan cara membayar ditampilkan di situs sebelum Anda membayar. Kuota dan fitur dapat berubah dengan pemberitahuan di aplikasi.</p>

        <h2 style={S.h2}>8. Pembaruan aplikasi</h2>
        <p style={S.p}>Aplikasi dibagikan lewat drack.site sebagai file APK. Pemasangan pembaruan selalu atas persetujuan Anda di layar pemasang Android. Unduh hanya dari drack.site agar file yang Anda pasang asli.</p>

        <h2 style={S.h2}>9. Ketersediaan dan batas tanggung jawab</h2>
        <ul>
          <li style={S.li}>Layanan diberikan sebagaimana adanya. Kami berusaha menjaganya tetap berjalan, tetapi tidak menjamin tanpa gangguan, tanpa kesalahan, atau selalu tersedia.</li>
          <li style={S.li}>Sejauh diizinkan hukum, kami tidak bertanggung jawab atas kerugian tidak langsung, kehilangan keuntungan, atau kehilangan data akibat penggunaan layanan, termasuk kerugian dari keputusan keuangan Anda. Buat cadangan data penting Anda lewat fitur ekspor dan cadangan.</li>
        </ul>

        <h2 style={S.h2}>10. Penutupan akun</h2>
        <p style={S.p}>Anda dapat meminta penghapusan akun kapan saja dengan mengikuti langkah di <a href="/hapus-akun">halaman Hapus akun dan data</a>; data Anda dihapus sesuai Kebijakan Privasi. Kami dapat menangguhkan atau menutup akun yang melanggar syarat ini atau membahayakan pengguna lain.</p>

        <h2 style={S.h2}>11. Perubahan syarat dan hukum yang berlaku</h2>
        <p style={S.p}>Bila syarat ini berubah, tanggal di atas ikut diperbarui, dan perubahan besar kami umumkan di aplikasi atau lewat email. Memakai layanan setelah perubahan berarti Anda menerimanya. Syarat ini tunduk pada hukum Republik Indonesia.</p>

        <h2 style={S.h2}>12. Kontak</h2>
        <p style={S.p}>
          {COMPANY}
           · <a href={`mailto:${CONTACT_EMAIL}`}>{CONTACT_EMAIL}</a>
        </p>

        <p style={{ ...S.p, marginTop: 40 }}><a href="/">← Kembali ke beranda</a></p>
      </article>
    </main>
  )
}
