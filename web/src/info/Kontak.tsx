import { InfoPage, S, COMPANY, CONTACT_EMAIL } from './layout'

export default function Kontak() {
  return (
    <InfoPage title="Kontak" intro={<>DRACK Wallet dikembangkan dan dikelola oleh {COMPANY}.</>}>
      <h2 style={S.h2}>Email</h2>
      <p style={S.p}><a href={`mailto:${CONTACT_EMAIL}`}>{CONTACT_EMAIL}</a>. Satu alamat untuk semua keperluan.</p>

      <h2 style={S.h2}>Pilih subjek yang sesuai</h2>
      <ul>
        <li style={S.li}><a href={`mailto:${CONTACT_EMAIL}?subject=Bantuan%20DRACK%20Wallet`}>Bantuan memakai aplikasi</a>. Sebutkan versi aplikasi dan merek HP, supaya lebih cepat ditelusuri.</li>
        <li style={S.li}><a href={`mailto:${CONTACT_EMAIL}?subject=Hapus%20akun%20DRACK%20Wallet`}>Hapus akun dan data</a>. Kirim dari email akun Anda; langkahnya di <a href="/hapus-akun">halaman ini</a>.</li>
        <li style={S.li}><a href={`mailto:${CONTACT_EMAIL}?subject=Laporan%20keamanan`}>Melaporkan celah keamanan</a>. Lihat <a href="/keamanan">halaman Keamanan</a>.</li>
        <li style={S.li}><a href={`mailto:${CONTACT_EMAIL}?subject=Pertanyaan%20privasi`}>Pertanyaan soal data pribadi</a>. Dasarnya ada di <a href="/privasi">Kebijakan Privasi</a>.</li>
      </ul>

      <h2 style={S.h2}>Penghapusan akun</h2>
      <p style={S.p}>Permintaan penghapusan akun diproses paling lambat 30 hari.</p>

      <h2 style={S.h2}>Sebelum menulis</h2>
      <p style={S.p}>Jawaban untuk banyak hal ada di <a href="/faq">Pertanyaan umum</a>. Jangan pernah mengirim frasa pemulihan dompet, PIN, atau kata sandi lewat email. Kami tidak akan meminta itu.</p>
    </InfoPage>
  )
}
