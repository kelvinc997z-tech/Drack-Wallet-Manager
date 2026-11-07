# Video promosi TikTok — DRACK Wallet (Remotion)

Video vertikal **1080×1920 (9:16), 60 fps, 90 detik (5.400 frame)**, semua teks berbahasa Indonesia.

| Detik | Adegan |
|---|---|
| 0:00–0:05 | Hook: "Gaji baru masuk… tiba-tiba habis?" |
| 0:05–0:10 | Perkenalan DRACK Wallet |
| 0:10–0:22 | Catat transaksi (ikon Pengeluaran/Pemasukan/Transfer), kategori diketik sendiri |
| 0:22–0:31 | Rekening & kantong bertarget |
| 0:31–0:41 | Analisis (diagram) + AI "Powered by Klepon 1.0" |
| 0:41–0:49 | Batas pengeluaran & pengingat tagihan |
| 0:49–0:57 | 5 widget layar utama |
| 0:57–1:05 | Sinkron HP ⇄ website, ekspor Excel/PDF/CSV, cadangan cloud |
| 1:05–1:16 | DeFi Wallet: EVM, Solana, Kaspa (SDK resmi rusty-kaspa) |
| 1:16–1:24 | Keamanan |
| 1:24–1:30 | Ajakan download |

## Menjalankan

```bash
cd promo
npm install
npm run studio        # pratinjau & edit di browser (http://localhost:3000)
npm run render        # hasil: out/drack-promo.mp4
```

Bila Remotion tidak bisa mengunduh Chrome sendiri, arahkan ke Chrome/Chromium yang terpasang:

```bash
REMOTION_CHROME=/path/ke/chrome npm run render
```

## Mengubah isi
- Teks & animasi tiap adegan: `src/scenes.tsx`; durasi & urutan: `src/Promo.tsx` (`SCENES`).
- Warna: `src/theme.ts`. Logo & logo jaringan: `public/`.
- Video **tanpa musik** — tambahkan musik/suara populer langsung di TikTok saat mengunggah
  (lebih aman soal hak cipta dan bisa memakai audio yang sedang tren).

## Lisensi
- Font Inter: SIL Open Font License (`public/fonts/LICENSE-Inter.txt`).
- Logo jaringan: `@web3icons/core` (MIT) — merek milik pemilik masing-masing.
- Remotion gratis untuk individu & perusahaan kecil (≤ 3 karyawan); perusahaan lebih besar perlu lisensi
  perusahaan Remotion (lihat remotion.dev/license).
