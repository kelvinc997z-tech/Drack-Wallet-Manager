import { InfoPage, S } from './layout'

type Row = [izin: string, untuk: string, kapan: string]

const BIASA: Row[] = [
  ['Internet', 'Sinkronisasi akun, cadangan Cloud, harga aset, asisten Klepon, dan pemeriksaan versi baru.', 'Selalu aktif, tanpa dialog.'],
  ['Notifikasi', 'Pengingat tagihan, tawaran catat transaksi, kabar dari pasangan, dan pembaruan. Tampil sebagai pil hitam di atas layar.', 'Diminta Android 13 ke atas. Bisa ditolak; aplikasi tetap jalan.'],
  ['Biometrik (sidik jari)', 'Membuka kunci aplikasi dan menyetujui transaksi dompet kripto. Android yang memeriksa sidik jarinya.', 'Hanya bila Anda mengaktifkan kunci sidik jari.'],
  ['Mulai saat HP menyala', 'Memasang ulang pengingat tagihan dan pengingat pasangan setelah HP dihidupkan ulang.', 'Tanpa dialog.'],
  ['Getar', 'Umpan balik sentuhan.', 'Tanpa dialog.'],
]

const DIMINTA: Row[] = [
  ['Mikrofon', 'Catat transaksi dengan suara, misalnya "beli kopi 25 ribu". Pengenalan ucapan dikerjakan layanan suara bawaan HP Anda, bukan server kami. Kami tidak menyimpan rekaman.', 'Diminta saat Anda pertama kali menekan tombol suara.'],
  ['Lokasi kasar', 'Hanya untuk tema Alam Live, supaya latar mengikuti cuaca dan jam setempat. Koordinat dikirim ke layanan cuaca Open-Meteo, tanpa data akun. Bila ditolak, tema memakai lokasi Jakarta.', 'Diminta saat Anda memilih tema Alam Live. Tidak dipakai di tempat lain.'],
  ['Akses notifikasi', 'Pencatat otomatis: membaca notifikasi dari aplikasi bank atau e-wallet yang Anda pilih, lalu menawarkan untuk mencatatnya. Dijelaskan di bawah.', 'Mati secara bawaan. Anda mengaktifkannya sendiri di Pengaturan Android.'],
  ['Pasang aplikasi lain', 'Hanya di versi unduhan dari drack.site: memasang pembaruan dari dalam aplikasi setelah file diperiksa tanda tangannya. Android tetap menampilkan layar persetujuan.', 'Tidak ada di versi Google Play.'],
]

const th = { textAlign: 'left', padding: '8px 10px', borderBottom: '1px solid var(--line2)', fontSize: 13, color: 'var(--dim)', fontWeight: 600 } as const
const td = { padding: '10px', borderBottom: '1px solid var(--line)', verticalAlign: 'top', lineHeight: 1.6, color: 'var(--dim)', fontSize: 14.5 } as const

function Table({ rows }: { rows: Row[] }) {
  return (
    <div style={{ overflowX: 'auto' }}>
      <table style={{ width: '100%', borderCollapse: 'collapse', minWidth: 560 }}>
        <thead><tr><th style={th}>Izin</th><th style={th}>Dipakai untuk</th><th style={th}>Kapan</th></tr></thead>
        <tbody>{rows.map(([a, b, c]) => <tr key={a}><td style={{ ...td, color: 'var(--ink)', fontWeight: 700, whiteSpace: 'nowrap' }}>{a}</td><td style={td}>{b}</td><td style={td}>{c}</td></tr>)}</tbody>
      </table>
    </div>
  )
}

export default function Izin() {
  return (
    <InfoPage
      title="Izin aplikasi"
      updated="11 Desember 2026"
      intro="Daftar izin yang diminta DRACK Wallet di Android, untuk apa, dan kapan diminta. Izin yang tidak ada di daftar ini tidak diminta, termasuk SMS, kontak, dan kamera."
    >
      <h2 style={S.h2}>Izin yang tidak memunculkan dialog</h2>
      <Table rows={BIASA} />

      <h2 style={S.h2}>Izin yang Anda putuskan sendiri</h2>
      <Table rows={DIMINTA} />

      <h2 style={S.h2}>Soal pencatat otomatis dari notifikasi</h2>
      <p style={S.p}>Ini izin yang paling sensitif, jadi dijelaskan lebih rinci. Fitur ini opsional dan mati sampai Anda mengaktifkannya.</p>
      <ul>
        <li style={S.li}>Aplikasi hanya membaca notifikasi dari aplikasi bank atau e-wallet yang Anda pilih. Notifikasi aplikasi lain, misalnya chat, tidak diproses.</li>
        <li style={S.li}>Pembacaan dan penguraian nominal terjadi di HP, tanpa koneksi internet.</li>
        <li style={S.li}>Teks notifikasi tidak disimpan, tidak masuk log, dan tidak dikirim ke kami. Yang tersimpan hanya pilihan aplikasi Anda dan penanda nominal sementara untuk mencegah tawaran ganda.</li>
        <li style={S.li}>Tidak ada yang tercatat otomatis. Aplikasi hanya menawarkan, dan transaksi baru tersimpan setelah Anda menekan Simpan. Penambahan bisa langsung diurungkan.</li>
        <li style={S.li}>Untuk mematikannya: Pengaturan Android → Akses notifikasi → DRACK Wallet → matikan.</li>
      </ul>

      <h2 style={S.h2}>Kamera</h2>
      <p style={S.p}>DRACK Wallet tidak meminta izin kamera. Tombol foto di Scan nota membuka aplikasi kamera bawaan HP Anda, dan aplikasi hanya menerima foto nota yang Anda ambil. Foto itu dikecilkan di HP lalu dikirim untuk dibaca, seperti dijelaskan di <a href="/privasi">Kebijakan Privasi</a>.</p>

      <h2 style={S.h2}>Mencabut izin</h2>
      <p style={S.p}>Semua izin bisa dicabut kapan saja di Pengaturan Android → Aplikasi → DRACK Wallet → Izin. Fitur yang bergantung pada izin itu berhenti, dan sisanya tetap berjalan.</p>
    </InfoPage>
  )
}
