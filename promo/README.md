# Video promosi TikTok — DRACK Wallet (Remotion)

Video vertikal **1080×1920 (9:16), 60 fps, 90 detik (5.400 frame)**, semua teks berbahasa Indonesia.

| Detik | Adegan |
|---|---|
| 0:00–0:05 | Hook: "Gaji baru masuk… tiba-tiba habis?" |
| 0:05–0:10 | Perkenalan DRACK Wallet |
| 0:10–0:21 | Catat transaksi (ikon Pengeluaran/Pemasukan/Transfer), kategori diketik sendiri |
| 0:21–0:29 | Rekening & kantong bertarget |
| 0:29–0:38 | Analisis (diagram) + AI "Powered by Klepon 1.0" |
| 0:38–0:46 | Batas pengeluaran & pengingat tagihan |
| 0:46–0:50 | Mode siang & malam |
| 0:50–0:58 | 5 widget layar utama |
| 0:58–1:06 | Sinkron HP ⇄ website, ekspor Excel/PDF/CSV, cadangan cloud |
| 1:06–1:16 | DeFi Wallet: EVM, Solana, Kaspa (SDK resmi rusty-kaspa) |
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
- **Efek suara** (whoosh, pop, ketuk, ketik, ding, notifikasi, impact, riser) dibuat sintetis oleh
  `python3 tools/make_sfx.py` → `public/sfx/` (bebas hak cipta). Penempatannya: komponen `<Sfx>` di `src/scenes.tsx`.
- **Voice over** bahasa Indonesia: naskah di `vo-script.json` (ada batas durasi per adegan). Buat suaranya:
  ```bash
  ELEVENLABS_API_KEY=xxxx python3 tools/make_vo.py                 # ElevenLabs (eleven_multilingual_v2)
  VO_PROVIDER=openai OPENAI_API_KEY=sk-xxxx python3 tools/make_vo.py # atau OpenAI gpt-4o-mini-tts
  npm run render
  ```
  Skrip menyimpan `public/vo/*.mp3`, mempercepat sedikit bila terlalu panjang, lalu menyalakan VO di video
  (`src/vo-manifest.json`). Bisa juga pakai rekaman suara sendiri: simpan `public/vo/s01.mp3 … s12.mp3` dan isi
  manifest secara manual.
- Musik latar tidak disertakan — tambahkan audio yang sedang tren langsung di TikTok (aman soal hak cipta).

## Lisensi
- Font Inter: SIL Open Font License (`public/fonts/LICENSE-Inter.txt`).
- Logo jaringan: `@web3icons/core` (MIT) — merek milik pemilik masing-masing.
- Remotion gratis untuk individu & perusahaan kecil (≤ 3 karyawan); perusahaan lebih besar perlu lisensi
  perusahaan Remotion (lihat remotion.dev/license).
