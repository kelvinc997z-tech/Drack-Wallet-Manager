# Video promosi TikTok — DRACK Wallet (Remotion)

Video vertikal **1080×1920 (9:16), 60 fps, 90 detik (5.400 frame)**, semua teks berbahasa Indonesia.

Gaya **institusional**: palet navy & biru merek, tipografi Inter, label bagian bernomor, ikon garis (tanpa emoji),
gerakan halus, naskah formal ("Anda"), narator profesional, musik latar korporat yang mengecil saat narasi.

| Detik | Bagian |
|---|---|
| 0:00–0:05 | Pembuka — "Mengelola keuangan membutuhkan ketelitian." |
| 0:05–0:10 | Merek — DRACK Wallet |
| 0:10–0:21 | 01 Pencatatan (ikon transaksi, kategori dapat disesuaikan) |
| 0:21–0:29 | 02 Aset (rekening, dompet elektronik, tabungan bertarget) |
| 0:29–0:38 | 03 Analisis + rekomendasi Klepon 1.0 |
| 0:38–0:46 | 04 Anggaran & pengingat tagihan |
| 0:46–0:50 | 05 Mode terang & gelap |
| 0:50–0:58 | 06 Widget layar utama |
| 0:58–1:06 | 07 Sinkronisasi, ekspor, cadangan cloud |
| 1:06–1:16 | 08 Aset digital (EVM, Solana, Kaspa — SDK resmi) |
| 1:16–1:24 | 09 Keamanan |
| 1:24–1:30 | Penutup & ajakan unduh |

Adegan: `src/scenesPro.tsx`, komponen desain: `src/pro.tsx` (versi awal yang lebih ceria: `src/scenes.tsx`).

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
- **Musik latar** korporat disintesis oleh `python3 tools/make_music.py` → `public/music/bed.mp3` (bebas hak cipta);
  volumenya otomatis turun saat narasi (lihat `musicVolume` di `src/Promo.tsx`).
- **Voice over** bahasa Indonesia: naskah, suara (`voice`), dan pengaturan (`settings`) di `vo-script.json`.
  Kalimat yang sudah ada dilewati (hemat kuota); `FORCE=1` untuk membuat ulang semuanya. Buat suaranya:
  ```bash
  ELEVENLABS_API_KEY=xxxx python3 tools/make_vo.py                 # ElevenLabs (eleven_multilingual_v2)
  VO_PROVIDER=openai OPENAI_API_KEY=sk-xxxx python3 tools/make_vo.py # atau OpenAI gpt-4o-mini-tts
  npm run render
  ```
  Skrip menyimpan `public/vo/*.mp3`, mempercepat sedikit bila terlalu panjang, lalu menyalakan VO di video
  (`src/vo-manifest.json`). Bisa juga pakai rekaman suara sendiri: simpan `public/vo/s01.mp3 … s12.mp3` dan isi
  manifest secara manual.

## Lisensi
- Font Inter: SIL Open Font License (`public/fonts/LICENSE-Inter.txt`).
- Logo jaringan: `@web3icons/core` (MIT) — merek milik pemilik masing-masing.
- Remotion gratis untuk individu & perusahaan kecil (≤ 3 karyawan); perusahaan lebih besar perlu lisensi
  perusahaan Remotion (lihat remotion.dev/license).

## Reel 60 detik (efek institusional, suara perempuan)

Komposisi `DrackReel` — 1080×1920, 60 fps, 60 detik, 9 adegan dengan tangkapan layar asli aplikasi
(`public/shots/`), takarir di layar (bisa ditonton tanpa suara), musik & efek suara.

```bash
python3 tools/make_vo.py reel   # voice over perempuan ElevenLabs "Sarah" → public/vo-reel/, src/reel/vo-manifest.json
npm run render:reel             # → out/drack-reel.mp4
```

Naskah VO: `reel-vo-script.json` (± 530 karakter). Bila Chrome Remotion tidak bisa diunduh, set
`REMOTION_CHROME` ke Chromium yang terpasang.

## Film institusional 90 detik (semua fitur)

Komposisi `DrackInstitusional` — 1080×1920, 60 fps, 90,00 detik (5.400 frame), sepuluh bagian bernomor, narasi perempuan offline.
Storyboard dan daftar periksa fitur: `STORYBOARD-INSTITUSIONAL-90S.md`; naskah narasi + waktu: `NARASI-INSTITUSIONAL-90S.txt`.

```bash
npm run still:institusional        # satu frame uji
npm run render:institusional       # → out/drack-institusional-90s.mp4 (tambahkan --concurrency=3 bila perlu)
/path/venv/bin/python tools/make_vo_local.py   # narasi offline VoxCPM2 (ONLY=i08 untuk satu kalimat)
node tools/stills.mjs out/st 300 900 ...       # banyak still dengan satu bundle; python3 tools/montage.py untuk lembar kontak
```

Kode: `src/institusional/` (kit.tsx = komponen, scenes.tsx = isi tiap ketukan, Institusional.tsx = urutan, musik, narasi).
