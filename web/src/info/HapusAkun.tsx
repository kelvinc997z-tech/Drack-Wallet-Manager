import { InfoPage, S, CONTACT_EMAIL, COMPANY } from './layout'

const SUBJECT = encodeURIComponent('Hapus akun DRACK Wallet')
const BODY = encodeURIComponent('Saya meminta penghapusan akun DRACK Wallet beserta seluruh datanya.\n\nEmail akun: (tulis alamat email akun ini, kirim dari alamat yang sama)\n')

export default function HapusAkun() {
  return (
    <InfoPage
      title="Hapus akun dan data"
      updated="11 Desember 2026"
      intro={<>Halaman ini menjelaskan cara menghapus akun DRACK Wallet (aplikasi Android dengan nama pengembang {COMPANY}) dan data yang ikut terhapus.</>}
    >
      <h2 style={S.h2}>Cara meminta penghapusan akun</h2>
      <ol>
        <li style={S.li}>Kirim email ke <a href={`mailto:${CONTACT_EMAIL}?subject=${SUBJECT}&body=${BODY}`}>{CONTACT_EMAIL}</a> dengan subjek "Hapus akun DRACK Wallet".</li>
        <li style={S.li}><b>Kirim dari alamat email yang terdaftar di akun.</b> Itu cara kami memastikan permintaan ini datang dari pemilik akun. Bila Anda masuk dengan Google, pakai email akun Google tersebut.</li>
        <li style={S.li}>Kami membalas untuk mengonfirmasi, lalu menghapus akun Anda paling lambat 30 hari sejak permintaan diterima.</li>
      </ol>
      <p style={S.p}>Saat ini penghapusan akun dilakukan lewat email, belum ada tombolnya di dalam aplikasi.</p>

      <h2 style={S.h2}>Yang dihapus</h2>
      <ul>
        <li style={S.li}>Akun: email, nama tampilan, dan data masuk.</li>
        <li style={S.li}>Catatan keuangan yang tersinkron: rekening, transaksi, kategori, kantong, anggaran, pengingat tagihan, utang dan piutang.</li>
        <li style={S.li}>Cadangan Cloud milik akun Anda.</li>
        <li style={S.li}>Alamat dompet publik yang tersimpan untuk mode pantau di dasbor web.</li>
      </ul>

      <h2 style={S.h2}>Yang tidak ikut terhapus</h2>
      <ul>
        <li style={S.li}><b>Data di HP Anda.</b> Menghapus akun tidak menghapus isi aplikasi di HP. Untuk membersihkannya, copot pemasangan aplikasi atau pilih Hapus data di Pengaturan Android.</li>
        <li style={S.li}><b>File cadangan .drack</b> yang pernah Anda simpan sendiri. File itu ada di penyimpanan Anda, bukan di server kami.</li>
        <li style={S.li}><b>Dana di blockchain.</b> DRACK adalah dompet non-kustodian. Transaksi di blockchain bersifat publik dan permanen, dan aset Anda tidak berada di akun kami. <b>Catat frasa pemulihan dompet kripto sebelum mencopot aplikasi</b>, karena frasa itu hanya ada di HP Anda dan tidak bisa kami pulihkan.</li>
        <li style={S.li}><b>Ruang Pasangan.</b> Pasangan Anda tetap memiliki akunnya sendiri. Bila Anda tergabung di sebuah ruang, sebutkan di email bagaimana data bersama itu ingin diperlakukan, supaya kami tidak menghapus data yang juga milik pasangan Anda tanpa sepengetahuan Anda berdua.</li>
      </ul>

      <h2 style={S.h2}>Hanya ingin menghapus sebagian data</h2>
      <p style={S.p}>Transaksi, rekening, dan catatan lain bisa dihapus langsung di aplikasi atau dasbor web, dan penghapusannya tersinkron ke semua perangkat Anda. Anda juga bisa mengekspor data ke CSV, Excel, atau PDF sebelum menghapus akun.</p>

      <h2 style={S.h2}>Penyimpanan data</h2>
      <p style={S.p}>Lama penyimpanan data dan pihak yang memprosesnya dijelaskan di <a href="/privasi">Kebijakan Privasi</a>. Pertanyaan lain soal data Anda juga bisa dikirim ke alamat email yang sama.</p>
    </InfoPage>
  )
}
