# Analisis & desain warna: "Bank Blue"

## Masalah palet lama (dihitung)
Kartu kaca = putih transparan di atas latar bergradient + blob ungu/teal. Pada titik terang di bawah kartu (blob ungu):

| Teks | Kontras (lama) | Syarat WCAG |
|---|---|---|
| Dim #A9B8CE | 3.01 | 4.5 |
| Sky #5AA9F0 | 2.42 | 4.5 |
| Mint #34D399 | 3.16 | 4.5 |
| Coral #F87171 | 2.19 | 4.5 |
| Putih | 6.07 | 4.5 |

Di latar gelap polos semuanya lolos; masalahnya hanya saat kartu berada di atas blob terang.
Selain itu ungu/teal membuat tampilan terasa "app AI/crypto", bukan perbankan.

## Palet baru (pakaian: biru perbankan, putih, navy)
Pendekatan: blob hanya biru, dan kartu diberi tinta navy (bukan sekadar putih transparan) sehingga kontras stabil
di mana pun kartu berada. Diukur pada titik latar paling terang.

| Token | Hex | Fungsi | Kontras di kartu terterang |
|---|---|---|---|
| BankBg | #041B36 | latar dasar | |
| BankBlueDeep / Mid / Navy | #0066AE / #1A86D6 / #0A3F7A | blob latar | |
| BankBlue | #2E9BEA | tombol utama, FAB, aktif | teks navy di atasnya 5.75 |
| BankSurface | #0A2A4E | sheet, dialog, navigasi | putih 14.4, Dim 9.5 |
| Putih | #FFFFFF | teks utama | 9.81 |
| Dim | #C3D3E6 | teks sekunder | 6.44 |
| Sky | #7CC4FF | aksen/tautan | 5.23 |
| Mint | #5BE6A8 | pemasukan | 6.23 |
| Coral | #FF9B9B | pengeluaran | 4.86 |
| Amber | #FFD166 | peringatan | 6.80 |

Aturan pakai: biru = aksi, hijau/merah hanya untuk uang (selalu disertai tanda + / -), selebihnya netral.
Ungu dihapus dari UI inti (gradient analitik kini biru ke biru). Warna kategori tetap beragam agar bisa dibedakan.

## Catatan jujur
- Ini terinspirasi gaya biru perbankan, bukan salinan myBCA. Hex brand BCA tidak saya ambil dari sumber resmi;
  #0066AE adalah perkiraan. Jangan memakai logo atau aset BCA.
- myBCA aslinya terang (putih + biru). Versi ini tetap dark-glass. Tema terang butuh mengganti 156 pemakaian
  `Color.White` menjadi token tema; bisa saya kerjakan sebagai langkah berikutnya.
- Belum dilihat di perangkat: cek visual di HP, terutama kartu di atas blob terang.
