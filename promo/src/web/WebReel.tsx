import React from 'react';
import { AbsoluteFill, Audio, Easing, Img, Sequence, interpolate, staticFile, useCurrentFrame } from 'remotion';
import '../Promo'; // memuat font Inter (efek samping) agar sama dengan komposisi lain
import { Sfx } from '../components';
import { FONT } from '../theme';
import { Browser, Caption, Cam, Kind, Phone, Scene, Trans, W, clamp, project, tween, useSpring } from './kit';
import vo from './vo-manifest.json';

// Semua gambar = tangkapan layar asli web DRACK (mode demo), lihat STORYBOARD-WEB-REEL-90S.md.
const R = (n: string) => `web-reel/${n}.webp`;
const OVERVIEW = (f: number): Cam => ({ f, x: 0.5, y: 0.5, z: 0.6125 }); // lebar gambar pas jendela

const Open: React.FC = () => {
  const f = useCurrentFrame();
  const words = ['Uang', 'harian', 'Anda,', 'kini', 'rapi', 'di', 'browser.'];
  const tag = useSpring(170);
  return (
    <Scene bg={W.night}>
      <div style={{ position: 'absolute', left: 80, right: 80, top: 640, color: '#fff', fontSize: 112, fontWeight: 800, lineHeight: 1.05, letterSpacing: -3.5 }}>
        {words.map((w, i) => {
          const s = tween(f, 20 + i * 9, 50 + i * 9, 0, 1);
          return <span key={i} style={{ display: 'inline-block', marginRight: 28, opacity: s, transform: `translateY(${(1 - s) * 50}px)`, filter: `blur(${(1 - s) * 8}px)` }}>{w}</span>;
        })}
      </div>
      <div style={{ position: 'absolute', left: 80, top: 1080, display: 'flex', alignItems: 'center', gap: 22, opacity: tag, transform: `translateY(${(1 - tag) * 24}px)` }}>
        <Img src={staticFile('logo.png')} style={{ width: 72, height: 72, borderRadius: 18 }} />
        <div style={{ color: 'rgba(255,255,255,0.7)', fontSize: 38, fontWeight: 600 }}>DRACK Wallet untuk web</div>
      </div>
    </Scene>
  );
};

const Landing: React.FC = () => (
  <Scene>
    <Caption kicker="drack.site" title="Buka dari laptop mana pun." sub="Masuk dengan akun yang sama seperti di HP." />
    <Browser url="drack.site" layers={[{ src: R('d-landing'), from: 0 }]} cam={[{ f: 0, x: 0.5, y: 0.45, z: 1 }, { f: 420, x: 0.5, y: 0.42, z: 1.12 }]} enter={10} />
    <Phone src={R('m-landing')} left={760} top={1190} width={260} delay={190} rot={4} />
  </Scene>
);

const Home: React.FC = () => (
  <Scene>
    <Caption kicker="Ringkasan" title="Semua saldo di satu layar." sub="Total aset, pemasukan, pengeluaran, dan batas belanja." />
    <Browser
      layers={[{ src: R('d-home'), from: 0 }]}
      cam={[OVERVIEW(0), OVERVIEW(70), { f: 130, x: 0.25, y: 0.27, z: 1.3 }, { f: 250, x: 0.25, y: 0.27, z: 1.3 }, { f: 310, x: 0.86, y: 0.18, z: 1.45 }, { f: 410, x: 0.86, y: 0.18, z: 1.45 }, { f: 460, x: 0.86, y: 0.72, z: 1.3 }, { f: 600, x: 0.86, y: 0.76, z: 1.35 }]}
      callouts={[
        { from: 140, to: 255, x: 0.1, y: 0.28, label: 'Total aset' },
        { from: 320, to: 415, x: 0.87, y: 0.17, label: 'Kalender' },
        { from: 470, to: 590, x: 0.8, y: 0.56, label: 'Transaksi terbaru' },
      ]}
      enter={4}
    />
  </Scene>
);

const List: React.FC = () => (
  <Scene>
    <Caption kicker="Transaksi" title="Catat dalam hitungan detik." sub="Klik + Baru, isi nominal, pilih kategori, simpan." />
    <Browser
      layers={[{ src: R('d-list'), from: 0 }, { src: R('x-add'), from: 175 }]}
      cam={[OVERVIEW(0), { f: 90, x: 0.5, y: 0.4, z: 0.75 }, { f: 190, x: 0.5, y: 0.45, z: 0.75 }, { f: 250, x: 0.5, y: 0.42, z: 1.15 }, { f: 540, x: 0.5, y: 0.5, z: 1.2 }]}
      cursor={[{ f: 0, x: 0.62, y: 0.62 }, { f: 60, x: 0.62, y: 0.62 }, { f: 150, x: 0.955, y: 0.047 }, { f: 260, x: 0.955, y: 0.047 }, { f: 330, x: 0.38, y: 0.36 }, { f: 430, x: 0.38, y: 0.36 }, { f: 500, x: 0.62, y: 0.955 }]}
      clicks={[165, 345, 515]}
      callouts={[
        { from: 265, to: 380, x: 0.5, y: 0.15, label: 'Keluar, masuk, transfer' },
        { from: 390, to: 500, x: 0.46, y: 0.33, label: 'Pilih kategori' },
      ]}
    />
  </Scene>
);

const Planner: React.FC = () => (
  <Scene>
    <Caption kicker="Planner" title="Satu minggu, semua agenda uang." sub="Rencana, tagihan, berulang, debt, lend, dan pengeluaran." />
    <Browser
      layers={[{ src: R('d-planner'), from: 0 }, { src: R('x-plan-filled'), from: 470 }, { src: R('x-plan-saved'), from: 590 }]}
      cam={[OVERVIEW(0), OVERVIEW(60), { f: 120, x: 0.35, y: 0.68, z: 0.9 }, { f: 250, x: 0.38, y: 0.68, z: 0.9 }, { f: 300, x: 0.86, y: 0.7, z: 1.25 }, { f: 395, x: 0.86, y: 0.7, z: 1.25 }, { f: 440, x: 0.7, y: 0.2, z: 0.9 }, { f: 500, x: 0.35, y: 0.25, z: 0.9 }, { f: 585, x: 0.35, y: 0.25, z: 0.9 }, { f: 640, x: 0.6, y: 0.55, z: 1.15 }, { f: 780, x: 0.6, y: 0.55, z: 1.2 }]}
      cursor={[{ f: 0, x: 0.55, y: 0.75 }, { f: 380, x: 0.55, y: 0.75 }, { f: 445, x: 0.82, y: 0.152 }, { f: 480, x: 0.82, y: 0.152 }, { f: 555, x: 0.66, y: 0.386 }, { f: 620, x: 0.66, y: 0.386 }, { f: 700, x: 0.7, y: 0.66 }]}
      clicks={[458, 572]}
      callouts={[
        { from: 140, to: 255, x: 0.653, y: 0.47, label: 'Hari ini' },
        { from: 310, to: 400, x: 0.79, y: 0.47, label: 'Berikutnya' },
        { from: 490, to: 570, x: 0.2, y: 0.32, label: 'Rencana baru' },
        { from: 650, to: 770, x: 0.622, y: 0.534, label: 'Langsung di timeline', side: 'left' },
      ]}
    />
  </Scene>
);

const Analisis: React.FC = () => (
  <Scene>
    <Caption kicker="Analisis · Klepon 2.0" title="Lihat ke mana uang Anda pergi." sub="Skor kesehatan, pola belanja, dan saran langkah hemat." />
    <Browser
      layers={[{ src: R('d-pie'), from: 0 }, { src: R('x-klepon'), from: 165 }, { src: R('x-klepon-1400'), from: 420 }]}
      cam={[OVERVIEW(0), OVERVIEW(50), { f: 110, x: 0.5, y: 0.3, z: 1.05 }, { f: 200, x: 0.3, y: 0.38, z: 1.05 }, { f: 400, x: 0.3, y: 0.5, z: 1.05 }, { f: 430, x: 0.5, y: 0.5, z: 0.6125 }, { f: 480, x: 0.7, y: 0.4, z: 1.1 }, { f: 600, x: 0.7, y: 0.42, z: 1.12 }]}
      cursor={[{ f: 0, x: 0.6, y: 0.5 }, { f: 70, x: 0.6, y: 0.5 }, { f: 140, x: 0.898, y: 0.255 }, { f: 200, x: 0.898, y: 0.255 }, { f: 260, x: 0.6, y: 0.62 }]}
      clicks={[150]}
      callouts={[
        { from: 220, to: 330, x: 0.07, y: 0.33, label: 'Skor kesehatan' },
        { from: 300, to: 410, x: 0.1, y: 0.73, label: 'Saran hemat' },
        { from: 485, to: 595, x: 0.452, y: 0.266, label: 'Tren 6 bulan' },
      ]}
    />
  </Scene>
);

const Debts: React.FC = () => (
  <Scene>
    <Caption kicker="Debt & Lend" title="Utang dan piutang, tercatat rapi." sub="Bayar sebagian, tambah pokok, tandai lunas." />
    <Browser
      layers={[{ src: R('d-debts'), from: 0 }]}
      cam={[OVERVIEW(0), OVERVIEW(50), { f: 120, x: 0.27, y: 0.38, z: 1.15 }, { f: 360, x: 0.28, y: 0.4, z: 1.2 }]}
      callouts={[
        { from: 140, to: 350, x: 0.094, y: 0.3, label: 'Debt', tone: 'green' },
        { from: 175, to: 350, x: 0.41, y: 0.3, label: 'Lend', tone: 'red' },
      ]}
    />
  </Scene>
);

const Wallet: React.FC = () => (
  <Scene>
    <Caption kicker="Rekening & Kantong" title="Pisahkan uang sesuai tujuan." sub="Rekening untuk dipakai, kantong untuk ditabung." />
    <Browser
      layers={[{ src: R('d-wallet'), from: 0 }]}
      cam={[OVERVIEW(0), OVERVIEW(40), { f: 100, x: 0.27, y: 0.3, z: 1.2 }, { f: 270, x: 0.27, y: 0.32, z: 1.25 }]}
      callouts={[
        { from: 110, to: 262, x: 0.19, y: 0.32, label: 'Rekening' },
        { from: 135, to: 262, x: 0.48, y: 0.32, label: 'Kantong' },
      ]}
    />
  </Scene>
);

const Couple: React.FC = () => (
  <Scene>
    <Caption kicker="Ruang Pasangan" title="Satu ruang untuk berdua." sub="Kas bersama, impian, dan daftar belanja." />
    <Browser
      layers={[{ src: R('x-couple-joined'), from: 0 }, { src: R('x-couple-impian'), from: 128 }, { src: R('x-couple-belanja'), from: 238 }]}
      cam={[{ f: 0, x: 0.3, y: 0.3, z: 1.0 }, { f: 360, x: 0.3, y: 0.33, z: 1.05 }]}
      cursor={[{ f: 0, x: 0.45, y: 0.5 }, { f: 50, x: 0.45, y: 0.5 }, { f: 105, x: 0.188, y: 0.252 }, { f: 160, x: 0.188, y: 0.252 }, { f: 215, x: 0.242, y: 0.252 }, { f: 300, x: 0.3, y: 0.6 }]}
      clicks={[115, 225]}
      callouts={[
        { from: 30, to: 110, x: 0.12, y: 0.15, label: 'Nama ruang bisa diubah' },
        { from: 150, to: 232, x: 0.2, y: 0.42, label: 'Target bersama' },
        { from: 260, to: 352, x: 0.2, y: 0.46, label: 'Daftar belanja' },
      ]}
    />
  </Scene>
);

const Defi: React.FC = () => (
  <Scene>
    <Caption kicker="DeFi Wallet" title="Pantau dompet kripto Anda." sub="Mode pantau saja. Frasa pemulihan tetap di ponsel." />
    <Browser
      layers={[{ src: R('d-defi'), from: 0 }]}
      cam={[OVERVIEW(0), OVERVIEW(40), { f: 100, x: 0.5, y: 0.3, z: 0.9 }, { f: 270, x: 0.5, y: 0.32, z: 0.95 }]}
      callouts={[{ from: 115, to: 262, x: 0.36, y: 0.56, label: 'Kunci tidak keluar dari HP' }]}
    />
  </Scene>
);

/** Transisi tema lingkaran dari tombol bulan, seperti di web. */
const Theme: React.FC = () => {
  const f = useCurrentFrame();
  const TOP = 560;
  const cam: Cam[] = [{ f: 0, x: 0.6, y: 0.3, z: 1 }, { f: 360, x: 0.62, y: 0.32, z: 1.04 }];
  const moon = project(cam, f, 960, 1000).map(0.861, 0.047);
  const cx = 60 + moon.x, cy = TOP + 70 + moon.y;
  const r = tween(f, 112, 180, 0, 2300, Easing.bezier(0.65, 0, 0.35, 1));
  const cursor = [{ f: 0, x: 0.5, y: 0.55 }, { f: 40, x: 0.5, y: 0.55 }, { f: 100, x: 0.861, y: 0.047 }, { f: 360, x: 0.861, y: 0.047 }];
  const body = (dark: boolean) => (
    <>
      <Caption kicker="Tampilan" title="Terang atau gelap." sub="Ganti dengan satu klik, transisinya halus." dark={dark} at={dark ? -60 : 6} />
      <Browser layers={[{ src: R(dark ? 'dd-home' : 'd-home'), from: 0 }]} cam={cam} cursor={cursor} clicks={dark ? [] : [110]} dark={dark} top={TOP} enter={dark ? -60 : 0} />
    </>
  );
  return (
    <Scene>
      {body(false)}
      <AbsoluteFill style={{ background: W.night, clipPath: `circle(${r}px at ${cx}px ${cy}px)` }}>{body(true)}</AbsoluteFill>
      <Sfx name="toggle" at={110} volume={0.4} />
    </Scene>
  );
};

const Mobile: React.FC = () => (
  <Scene>
    <Caption kicker="Di layar kecil" title="Tetap rapi di HP." sub="Satu akun untuk HP dan web." />
    <Phone src={R('m-home')} left={40} top={720} width={310} delay={20} rot={-3} />
    <Phone src={R('m-planner')} left={385} top={680} width={310} delay={32} />
    <Phone src={R('m-pie')} left={730} top={720} width={310} delay={44} rot={3} />
  </Scene>
);

const End: React.FC = () => {
  const a = useSpring(10), b = useSpring(30), c = useSpring(50), d = useSpring(80);
  const rise = (s: number) => ({ opacity: s, transform: `translateY(${(1 - s) * 30}px)` });
  return (
    <Scene bg={W.night}>
      <AbsoluteFill style={{ alignItems: 'center', justifyContent: 'center', color: '#fff', textAlign: 'center' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 22, ...rise(a) }}>
          <Img src={staticFile('logo.png')} style={{ width: 96, height: 96, borderRadius: 24 }} />
          <div style={{ fontSize: 52, fontWeight: 700, letterSpacing: -1 }}>DRACK Wallet</div>
        </div>
        <div style={{ marginTop: 70, fontSize: 150, fontWeight: 800, letterSpacing: -5, ...rise(b) }}>drack.site</div>
        <div style={{ marginTop: 30, fontSize: 44, fontWeight: 500, color: 'rgba(255,255,255,0.7)', ...rise(c) }}>Satu akun untuk HP dan web.</div>
        <div style={{ marginTop: 70, padding: '28px 56px', borderRadius: 999, background: '#fff', color: W.ink, fontSize: 38, fontWeight: 700, ...rise(d) }}>Buka drack.site</div>
      </AbsoluteFill>
      <div style={{ position: 'absolute', bottom: 150, width: '100%', textAlign: 'center', color: 'rgba(255,255,255,0.45)', fontSize: 28, fontWeight: 500, fontFamily: FONT, opacity: d }}>© PT DRACK THINGS INDONESIA</div>
    </Scene>
  );
};

/**
 * [id, komponen, durasi frame @60 fps, transisi masuk, arah (1 = ke kanan di pill nav), panjang transisi].
 * id = kunci voice over di vo-manifest.json. Total 5400 frame = 90,00 detik (transisi = overlap, durasi tetap).
 */
const SCENES: [string, React.FC, number, Kind, number, number][] = [
  ['w01', Open, 300, 'rise', 1, 0],
  ['w02', Landing, 420, 'circle', 1, 24], // Open zoom-through, landing terbuka dari lingkaran
  ['w03', Home, 600, 'tab', 1, 20], // "masuk": drack.site → /app
  ['w04', List, 540, 'tab', 1, 18], // Ringkasan → Transaksi
  ['w05', Planner, 780, 'tab', 1, 18], // Transaksi → Planner
  ['w06', Analisis, 600, 'tab', 1, 18], // Planner → Analisis
  ['w07', Debts, 360, 'tab', 1, 18], // Analisis → Utang
  ['w08', Wallet, 270, 'tab', -1, 18], // Utang → Aset (kiri di nav)
  ['w09', Couple, 360, 'tab', 1, 18], // Aset → Pasangan
  ['w10', Defi, 270, 'tab', 1, 18], // Pasangan → DeFi
  ['w11', Theme, 360, 'tab', -1, 20], // DeFi → Ringkasan (untuk ganti tema)
  ['w12', Mobile, 240, 'circle', 1, 24], // gelap → terang lewat lingkaran
  ['w13', End, 300, 'sheet', 1, 24], // kartu akhir naik dari bawah
];
export const WEB_REEL_FRAMES = SCENES.reduce((a, s) => a + s[2], 0);

// Slot VO: belum ada narasi. Isi files + set enabled=true di vo-manifest.json untuk menambah VO; musik otomatis turun.
const VO = vo as { enabled: boolean; files: Record<string, string>; durations?: Record<string, number> };
const VO_OFFSET = 18;
// Rentang frame tiap VO (dari durasi di manifest) untuk menurunkan musik saat narasi.
const SPANS: [number, number][] = (() => {
  const out: [number, number][] = [];
  let at = 0;
  for (const [id, , d] of SCENES) {
    const sec = VO.enabled && VO.files[id] ? VO.durations?.[id] ?? d / 60 : 0;
    if (sec > 0) out.push([at + VO_OFFSET, at + VO_OFFSET + Math.round(sec * 60)]);
    at += d;
  }
  return out;
})();
const musicVolume = (f: number) => {
  let duck = 0;
  for (const [a, b] of SPANS) duck = Math.max(duck, interpolate(f, [a - 14, a, b, b + 14], [0, 1, 1, 0], clamp));
  return (0.32 - 0.2 * duck) * interpolate(f, [0, 60, WEB_REEL_FRAMES - 150, WEB_REEL_FRAMES], [0, 1, 1, 0], clamp);
};

export const WebReel: React.FC = () => {
  let from = 0;
  return (
    <AbsoluteFill style={{ background: W.canvas }}>
      <Audio src={staticFile('music/bed.mp3')} volume={musicVolume} />
      {SCENES.map(([id, Comp, d, enter, dir, inT], i) => {
        const next = SCENES[i + 1];
        const outT = next ? next[5] : 0; // tetap tampil selama transisi masuk adegan berikutnya
        const exit: Kind | null = !next ? null : next[3] === 'tab' ? 'tab' : i === 0 ? 'zoom' : null;
        const file = VO.enabled ? VO.files[id] : undefined;
        const el = (
          <Sequence key={id} from={from} durationInFrames={d + outT} name={id}>
            <Trans.Provider value={{ enter, exit, inT, outT, dir }}>
              <Comp />
            </Trans.Provider>
            {i > 0 && <Sfx name="whoosh" at={0} volume={enter === 'tab' ? 0.08 : 0.14} />}
            {i === SCENES.length - 1 && <Sfx name="impact" at={28} volume={0.25} />}
            {file && <Sequence from={VO_OFFSET} durationInFrames={d - VO_OFFSET} layout="none"><Audio src={staticFile(file)} /></Sequence>}
          </Sequence>
        );
        from += d;
        return el;
      })}
    </AbsoluteFill>
  );
};
