import type { ReactNode } from 'react'
import { InfoPage, S, CONTACT_EMAIL } from './layout'

const QA: [string, ReactNode][] = [
  ['Apakah DRACK Wallet gratis?', 'Aplikasi dan dasbor web bisa dipakai tanpa biaya. Sebagian fitur, misalnya beberapa tema, Tema Kustom, dan kuota Klepon yang lebih besar, untuk akun DRACK Pro. Harga dan cara membayarnya ditampilkan sebelum Anda membayar. Tidak ada iklan.'],
  ['Di perangkat apa saja bisa dipakai?', 'Aplikasi saat ini hanya untuk Android. Dasbor web di drack.site/app memakai akun yang sama, jadi catatan di HP dan di web selalu sama.'],
  ['Dari mana mengunduhnya?', <>Dari tombol Unduh APK Android di <a href="/">drack.site</a>. Unduh hanya dari sana supaya file yang Anda pasang asli. Pembaruan berikutnya bisa dipasang dari dalam aplikasi, dan filenya diperiksa tanda tangannya sebelum dipasang.</>],
  ['Data saya disimpan di mana?', <>Di HP Anda, dalam database terenkripsi, dan disinkronkan ke akun Anda di server kami supaya sama di HP dan web. Rinciannya, termasuk pihak yang ikut memprosesnya, ada di <a href="/privasi">Kebijakan Privasi</a> dan <a href="/keamanan">halaman Keamanan</a>.</>],
  ['Bagaimana pindah ke HP baru?', 'Pasang DRACK Wallet di HP baru dan masuk dengan akun yang sama; catatan keuangan tersinkron kembali. Bisa juga memulihkan dari Cadangan Cloud, atau dari file cadangan .drack (butuh kata sandi yang Anda pilih saat membuatnya). Frasa pemulihan dompet kripto tidak ikut cadangan, jadi siapkan frasa itu untuk memulihkan dompet di HP baru.'],
  ['Saya lupa kata sandi file .drack. Bisa dibuka?', 'Tidak. Kata sandinya tidak kami simpan, dan enkripsinya memang dibuat supaya tidak bisa dibuka tanpa itu. Cadangan Cloud tidak terpengaruh, dan Anda bisa membuat file .drack baru dengan kata sandi lain dari data yang ada di aplikasi.'],
  ['Apakah DRACK bisa melihat atau memegang kripto saya?', 'Tidak. DRACK adalah dompet non-kustodian. Frasa pemulihan dan kunci privat hanya ada di HP Anda, tidak dikirim ke server, dan tidak bisa kami pulihkan bila hilang. Catat frasa pemulihan di kertas dan simpan offline.'],
  ['Apakah fitur Crypto dan ETF menyarankan investasi?', <>Tidak. Pelacak aset hanya menghitung nilai dari jumlah yang Anda masukkan dan harga pasar terbaru. Itu bukan saran, rekomendasi, atau penawaran membeli atau menjual aset apa pun. Harga bisa tertunda atau keliru, dan nilai aset kripto bisa turun tajam. Lihat <a href="/syarat">Syarat & Ketentuan</a>.</>],
  ['Apakah DRACK membaca SMS atau semua notifikasi saya?', <>Tidak membaca SMS sama sekali. Pencatat otomatis memang membaca notifikasi, tetapi hanya dari aplikasi bank atau e-wallet yang Anda pilih, hanya setelah Anda mengaktifkannya, dan semuanya diproses di HP. Rinciannya ada di <a href="/izin">halaman Izin aplikasi</a>.</>],
  ['Data apa yang dikirim ke Klepon?', <>Klepon menerima metrik ringkasan keuangan dan pertanyaan yang Anda ketik. Daftar transaksi lengkap, nama orang, dan identitas akun tidak ikut dikirim. Daftar lengkapnya ada di <a href="/privasi">Kebijakan Privasi</a>.</>],
  ['Apa yang pasangan saya bisa lihat di Ruang Pasangan?', 'Hanya data yang masuk ke ruang bersama: transaksi bersama, target, daftar belanja, dan kantong bersama. Catatan pribadi Anda tetap pribadi. Obrolan di ruang itu terenkripsi ujung ke ujung. Anda bisa keluar dari ruang kapan saja.'],
  ['Bagaimana menghapus akun saya?', <>Kirim email dari alamat akun Anda. Langkah dan data yang ikut terhapus ada di <a href="/hapus-akun">halaman Hapus akun dan data</a>.</>],
  ['Aplikasinya bermasalah atau ada pertanyaan lain.', <>Tulis ke <a href={`mailto:${CONTACT_EMAIL}`}>{CONTACT_EMAIL}</a>. Sebutkan versi aplikasi dan merek HP Anda supaya lebih cepat ditelusuri.</>],
]

export default function Faq() {
  return (
    <InfoPage title="Pertanyaan umum" intro="Jawaban singkat untuk hal yang paling sering ditanyakan. Untuk penjelasan lengkap, ikuti tautan di tiap jawaban.">
      {QA.map(([q, a]) => (
        <section key={q}>
          <h2 style={{ ...S.h3, color: 'var(--ink)', marginTop: 26 }}>{q}</h2>
          <p style={S.p}>{a}</p>
        </section>
      ))}
    </InfoPage>
  )
}
