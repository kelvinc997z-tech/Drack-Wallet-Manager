import { InfoPage, S, CONTACT_EMAIL } from './layout'

export default function Keamanan() {
  return (
    <InfoPage
      title="Keamanan data"
      updated="11 Desember 2026"
      intro={<>Apa saja yang melindungi data Anda di DRACK Wallet, dan juga batasnya. Yang tertulis di sini mengikuti isi aplikasi versi 1.1.58. Hal yang tidak kami lakukan atau belum bisa kami jamin sengaja ditulis juga.</>}
    >
      <h2 style={S.h2}>Di HP Anda</h2>
      <ul>
        <li style={S.li}><b>Database terenkripsi.</b> Sejak versi 1.1.57, catatan di HP disimpan dalam database SQLCipher. Kuncinya dijaga Android Keystore dan tidak pernah keluar dari HP. Data dari versi lama dipindahkan otomatis saat aplikasi pertama dibuka; berkas lamanya baru dihapus setelah salinan terenkripsinya terbukti identik.</li>
        <li style={S.li}><b>Kunci aplikasi.</b> PIN 6 digit dan/atau sidik jari. Aplikasi terkunci lagi setelah 30 detik di latar belakang. Sidik jari diperiksa oleh Android; aplikasi dan kami tidak pernah menerima datanya.</li>
        <li style={S.li}><b>Layar disembunyikan.</b> Bila kunci PIN atau sidik jari aktif, saldo tidak tampil di daftar aplikasi terbaru dan layar tidak bisa di-screenshot. Layar DeFi Wallet selalu begitu, juga saat tidak memakai kunci.</li>
        <li style={S.li}><b>Dompet kripto.</b> Frasa pemulihan dan kunci privat dienkripsi AES-256-GCM dengan Android Keystore, diminta autentikasi setiap kali menandatangani transaksi, dan tidak pernah dikirim ke server maupun masuk ke cadangan.</li>
      </ul>

      <h2 style={S.h2}>Cadangan</h2>
      <ul>
        <li style={S.li}><b>Cadangan file (.drack).</b> Selalu terenkripsi dengan kata sandi yang Anda pilih (AES-256-GCM, kunci diturunkan dengan PBKDF2-SHA256, 210.000 iterasi, minimal 8 karakter). Kata sandi ini tidak kami simpan, jadi <b>file .drack tidak bisa dibuka bila kata sandinya lupa</b>. Ini disengaja. File .json lama tetap bisa dipulihkan.</li>
        <li style={S.li}><b>Cadangan Cloud.</b> Berjalan otomatis tiap 4 jam di latar belakang saat ada internet, dan dilewati bila data tidak berubah. Tersimpan di akun Anda dan hanya pemilik akun yang bisa membacanya. Isinya data keuangan saja, tanpa frasa pemulihan dompet dan tanpa PIN. Memulihkannya meminta kata sandi akun.</li>
      </ul>

      <h2 style={S.h2}>Di server</h2>
      <ul>
        <li style={S.li}>Semua koneksi memakai HTTPS. Aplikasi Android menolak koneksi yang tidak terenkripsi.</li>
        <li style={S.li}>Akses data dibatasi per akun di sisi database (Row Level Security), bukan hanya di aplikasi. Ruang Pasangan hanya terbuka untuk dua anggotanya.</li>
        <li style={S.li}>Email diverifikasi dengan kode sekali pakai sebelum akun dipakai.</li>
        <li style={S.li}><b>Obrolan pasangan terenkripsi ujung ke ujung.</b> Kuncinya dibagikan antar HP pasangan, jadi server tidak bisa membaca isi pesan. Di Pengaturan tersedia kode keamanan pendek untuk dicocokkan dengan HP pasangan.</li>
      </ul>

      <h2 style={S.h2}>Dasbor web</h2>
      <ul>
        <li style={S.li}>Content Security Policy yang ketat, HSTS, dan pengaturan header lain untuk mengurangi risiko skrip berbahaya.</li>
        <li style={S.li}>Keluar otomatis setelah 30 menit tidak dipakai.</li>
      </ul>

      <h2 style={S.h2}>Batasnya</h2>
      <ul>
        <li style={S.li}>Enkripsi database melindungi berkas data bila HP hilang atau disalin. Ia tidak melindungi bila HP Anda sedang terbuka di tangan orang lain atau sudah terpasang aplikasi berbahaya.</li>
        <li style={S.li}>Cadangan Cloud tidak diklaim sebagai enkripsi ujung ke ujung. Bila Anda ingin cadangan yang hanya bisa dibuka dengan kata sandi milik Anda sendiri, pakai cadangan file .drack.</li>
        <li style={S.li}>Frasa pemulihan yang hilang tidak bisa kami pulihkan. Catat di kertas dan simpan offline.</li>
        <li style={S.li}>Tidak ada sistem yang sepenuhnya kebal. Bila kami mengetahui kebocoran yang memengaruhi data Anda, kami memberi tahu lewat email yang terdaftar.</li>
      </ul>

      <h2 style={S.h2}>Menemukan celah?</h2>
      <p style={S.p}>Kirim rincian dan langkah mengulanginya ke <a href={`mailto:${CONTACT_EMAIL}?subject=Laporan%20keamanan`}>{CONTACT_EMAIL}</a>. Mohon jangan menyebarkannya dulu sampai kami sempat memperbaikinya. Data apa yang kami simpan dan pihak mana yang ikut memprosesnya ada di <a href="/privasi">Kebijakan Privasi</a>.</p>
    </InfoPage>
  )
}
