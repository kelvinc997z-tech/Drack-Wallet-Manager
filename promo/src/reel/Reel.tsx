import React from 'react';
import { AbsoluteFill, Audio, Img, Sequence, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { Sfx } from '../components';
import { Caption, Cinematic, Counter, Glass, HudFrame, Kinetic, LightSweep, LineChart, Logo, PhoneShot, R, ReelScene, SectionTag, Ticker, tw, twIO } from './fx';
import vo from './vo-manifest.json';
import script from '../../reel-vo-script.json';

const LINES = Object.fromEntries((script as { lines: { id: string; text: string }[] }).lines.map((l) => [l.id, l.text]));

// ---------------------------------------------------------------- 01 · Pembuka
const S01: React.FC = () => {
  const f = useCurrentFrame();
  return (
    <ReelScene>
      <HudFrame x={70} y={520} w={940} h={760} delay={6} />
      <div style={{ position: 'absolute', top: 600, left: 84, fontSize: 30, letterSpacing: 8, color: R.gold, fontWeight: 600, opacity: tw(f, 10, 36) }}>LAPORAN KEUANGAN PRIBADI</div>
      <Kinetic top={680} text="Keuangan Anda layak standar institusi." accent={['standar', 'institusi']} size={104} at={16} />
      <LineChart x={110} y={1080} w={860} h={170} at={40} points={[12, 18, 15, 24, 22, 30, 28, 38, 36, 46]} />
      <Ticker top={1390} items={['SALDO +12,4%', 'ANGGARAN 68% TERPAKAI', 'TABUNGAN +Rp 1,7 jt', 'SKOR KESEHATAN 86/100', 'SOL 2,5', 'ETH 0,48', 'KAS 1.500']} />
      <LightSweep at={60} />
      <Caption text={LINES.r01} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- 02 · Merek
const S02: React.FC = () => {
  const f = useCurrentFrame();
  const ring = tw(f, 4, 60);
  const s = tw(f, 6, 40, 0.6, 1);
  return (
    <ReelScene hue={-6}>
      <svg style={{ position: 'absolute', left: 290, top: 540 }} width={500} height={500}>
        <circle cx={250} cy={250} r={230} fill="none" stroke="rgba(126,164,255,0.18)" strokeWidth={2} />
        <circle cx={250} cy={250} r={230} fill="none" stroke={R.brand2} strokeWidth={4} strokeLinecap="round" strokeDasharray={2 * Math.PI * 230} strokeDashoffset={2 * Math.PI * 230 * (1 - ring)} transform="rotate(-90 250 250)" style={{ filter: `drop-shadow(0 0 16px ${R.brand})` }} />
        <circle cx={250} cy={250} r={196} fill="none" stroke="rgba(215,180,106,0.4)" strokeWidth={1.5} strokeDasharray="4 12" transform={`rotate(${f * 0.6} 250 250)`} />
      </svg>
      <div style={{ position: 'absolute', left: 390, top: 640, transform: `scale(${s})`, opacity: tw(f, 6, 30) }}><Logo size={300} /></div>
      <Kinetic top={1120} text="DRACK Wallet" size={120} align="center" at={28} accent={['Wallet']} />
      <div style={{ position: 'absolute', top: 1290, left: 0, right: 0, textAlign: 'center', fontSize: 34, color: R.dim, letterSpacing: 4, opacity: tw(f, 60, 90) }}>KEUANGAN PRIBADI · ASET DIGITAL</div>
      <LightSweep at={36} opacity={0.6} />
      <Caption text={LINES.r02} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- 03 · Pencatatan
const S03: React.FC = () => {
  const f = useCurrentFrame();
  const chips: [string, string, string][] = [['↓', 'Pengeluaran', R.neg], ['↑', 'Pemasukan', R.pos], ['⇄', 'Transfer', R.brand2]];
  return (
    <ReelScene>
      <SectionTag num="01" title="PENCATATAN" />
      <Kinetic top={290} text="Catat dalam hitungan detik." accent={['detik']} size={88} at={8} />
      <PhoneShot src="shots/beranda.webp" x={300} y={560} w={480} delay={18} />
      <HudFrame x={270} y={540} w={540} h={1060} delay={40} color="rgba(215,180,106,0.8)" size={36} />
      {chips.map(([ic, t, c], i) => (
        <Glass key={t} x={i % 2 ? 640 : 40} y={720 + i * 250} w={380} delay={60 + i * 22} from={i % 2 ? 'right' : 'left'} style={{ padding: 22 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 18 }}>
            <div style={{ width: 64, height: 64, borderRadius: 20, display: 'grid', placeItems: 'center', fontSize: 36, fontWeight: 800, color: c, background: `${c}22` }}>{ic}</div>
            <div><div style={{ fontSize: 32, fontWeight: 700 }}>{t}</div><div style={{ fontSize: 22, color: R.dim }}>1 ketukan</div></div>
          </div>
        </Glass>
      ))}
      <div style={{ position: 'absolute', top: 1625, left: 0, right: 0, textAlign: 'center', fontSize: 32, color: R.dim, opacity: tw(f, 140, 170) }}>
        Total aset <Counter to={12480000} at={140} dur={90} prefix="Rp " style={{ color: R.text, fontWeight: 800 }} />
      </div>
      {[60, 82, 104].map((t) => <Sfx key={t} name="tap" at={t} volume={0.35} />)}
      <Caption text={LINES.r03} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- 04 · Analisis + Klepon AI
const S04: React.FC = () => {
  const f = useCurrentFrame();
  const score = Math.round(tw(f, 120, 210, 0, 86));
  const r = 92, c = 2 * Math.PI * r;
  return (
    <ReelScene hue={8}>
      <SectionTag num="02" title="ANALISIS · KLEPON AI" />
      <Kinetic top={290} text="Analisis setara analis keuangan." accent={['analis', 'keuangan']} size={84} at={8} />
      <PhoneShot src="shots/analisis.webp" x={60} y={560} w={440} delay={16} rotY={14} />
      <Glass x={540} y={620} w={480} delay={90} from="right">
        <div style={{ fontSize: 22, letterSpacing: 4, color: R.gold, fontWeight: 700 }}>SKOR KESEHATAN</div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 22, marginTop: 16 }}>
          <svg width={210} height={210}>
            <circle cx={105} cy={105} r={r} fill="none" stroke="rgba(255,255,255,0.08)" strokeWidth={16} />
            <circle cx={105} cy={105} r={r} fill="none" stroke={R.pos} strokeWidth={16} strokeLinecap="round" strokeDasharray={`${(score / 100) * c} ${c}`} transform="rotate(-90 105 105)" style={{ filter: `drop-shadow(0 0 10px ${R.pos})` }} />
            <text x={105} y={118} textAnchor="middle" fontSize={64} fontWeight={800} fill={R.text} fontFamily="DrackInter">{score}</text>
          </svg>
          <div><div style={{ fontSize: 34, fontWeight: 800, color: R.pos }}>Sehat</div><div style={{ fontSize: 22, color: R.dim, marginTop: 6 }}>rasio tabungan 21%</div></div>
        </div>
      </Glass>
      {[['TINGGI', 'Kurangi Belanja', '± Rp 137 rb/bln', R.neg], ['SEDANG', 'Sisihkan 20% di awal bulan', '± Rp 1,7 jt', '#F5C451'], ['RENDAH', 'Tambah sumber pemasukan', 'jangka panjang', R.brand2]].map(([p, t, d, col], i) => (
        <Glass key={t} x={540} y={1060 + i * 190} w={480} delay={170 + i * 24} from="right" style={{ padding: 22, borderLeft: `5px solid ${col}` }}>
          <div style={{ fontSize: 18, fontWeight: 800, color: col, letterSpacing: 2 }}>{p}</div>
          <div style={{ fontSize: 28, fontWeight: 700, marginTop: 4 }}>{t}</div>
          <div style={{ fontSize: 20, color: R.pos, marginTop: 2 }}>{d}</div>
        </Glass>
      ))}
      <Sfx name="riser" at={100} volume={0.25} />
      {[170, 194, 218].map((t) => <Sfx key={t} name="pop" at={t} volume={0.3} />)}
      <Caption text={LINES.r04} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- 05 · Anggaran, pengingat, widget
const S05: React.FC = () => {
  const f = useCurrentFrame();
  const bar = tw(f, 80, 170, 0, 0.68);
  return (
    <ReelScene hue={-4}>
      <SectionTag num="03" title="ANGGARAN · PENGINGAT · WIDGET" />
      <Kinetic top={290} text="Selalu dalam kendali." accent={['kendali']} size={92} at={8} />
      <PhoneShot src="shots/transaksi.webp" x={560} y={520} w={440} delay={14} rotY={-14} />
      <Glass x={60} y={560} w={470} delay={50} from="left">
        <div style={{ fontSize: 22, letterSpacing: 4, color: R.gold, fontWeight: 700 }}>BATAS BULANAN</div>
        <div style={{ fontSize: 46, fontWeight: 800, marginTop: 10 }}><Counter to={2720000} at={80} dur={90} prefix="Rp " /></div>
        <div style={{ height: 16, borderRadius: 8, background: 'rgba(255,255,255,0.08)', marginTop: 16, overflow: 'hidden' }}>
          <div style={{ width: `${bar * 100}%`, height: '100%', background: 'linear-gradient(90deg,#3DD6A0,#F5C451)', borderRadius: 8 }} />
        </div>
        <div style={{ fontSize: 22, color: R.dim, marginTop: 10 }}>dari Rp 4 jt · jatah Rp 104 rb/hari</div>
      </Glass>
      <Glass x={60} y={900} w={470} delay={110} from="left" style={{ padding: 24 }}>
        <div style={{ display: 'flex', gap: 16, alignItems: 'center' }}>
          <div style={{ fontSize: 44 }}>🔔</div>
          <div><div style={{ fontSize: 28, fontWeight: 700 }}>Tagihan listrik</div><div style={{ fontSize: 22, color: R.dim }}>besok · 09.00 · Rp 320.000</div></div>
        </div>
      </Glass>
      <div style={{ position: 'absolute', left: 60, top: 1200, width: 960, opacity: tw(f, 170, 200), transform: `translateY(${(1 - tw(f, 170, 210)) * 80}px)` }}>
        <Img src={staticFile('shots/widget.webp')} style={{ width: 620, borderRadius: 34, boxShadow: '0 50px 100px -40px rgba(0,0,0,0.9), 0 0 0 1.5px rgba(255,255,255,0.12)' }} />
        <div style={{ fontSize: 24, color: R.dim, marginTop: 14, letterSpacing: 3 }}>WIDGET LAYAR UTAMA</div>
      </div>
      <Sfx name="notif" at={112} volume={0.35} />
      <Sfx name="whoosh" at={172} volume={0.2} />
      <Caption text={LINES.r05} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- 06 · DeFi Wallet
const NETS = ['eth', 'base', 'arb', 'op', 'polygon', 'bsc', 'sol', 'kas'];
const S06: React.FC = () => {
  const f = useCurrentFrame();
  const cx = 540, cy = 1060, rad = 410;
  return (
    <ReelScene hue={22}>
      <SectionTag num="04" title="DEFI WALLET" />
      <Kinetic top={290} text="Kunci privat tetap di tangan Anda." accent={['Kunci', 'privat']} size={84} at={8} />
      <svg style={{ position: 'absolute', left: 0, top: 0 }} width={1080} height={1920}>
        <circle cx={cx} cy={cy} r={rad} fill="none" stroke="rgba(126,164,255,0.18)" strokeWidth={2} strokeDasharray="3 12" transform={`rotate(${f * 0.3} ${cx} ${cy})`} />
      </svg>
      {NETS.map((n, i) => {
        const ang = (i / NETS.length) * Math.PI * 2 + f / 260 - Math.PI / 2
        const a = tw(f, 40 + i * 8, 70 + i * 8)
        return <Img key={n} src={staticFile(`net_${n}.png`)} style={{ position: 'absolute', left: cx + Math.cos(ang) * rad - 46, top: cy + Math.sin(ang) * rad - 46, width: 92, height: 92, borderRadius: 46, opacity: a, transform: `scale(${0.5 + a * 0.5})`, boxShadow: '0 0 30px rgba(126,164,255,0.45)' }} />
      })}
      <PhoneShot src="shots/defi.webp" x={330} y={700} w={420} delay={20} rotY={0} />
      <Glass x={110} y={1520} w={860} delay={150} style={{ padding: 24, display: 'flex', justifyContent: 'space-around', textAlign: 'center' }}>
        {[['8', 'jaringan'], ['0', 'kunci di server'], ['100%', 'non-kustodian']].map(([v, l]) => (
          <div key={l}><div style={{ fontSize: 52, fontWeight: 800, color: R.brand2 }}>{v}</div><div style={{ fontSize: 22, color: R.dim }}>{l}</div></div>
        ))}
      </Glass>
      <Sfx name="coin" at={60} volume={0.3} />
      <Sfx name="impact" at={150} volume={0.25} />
      <LightSweep at={200} />
      <Caption text={LINES.r06} to={undefined} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- 07 · Keamanan
const S07: React.FC = () => {
  const f = useCurrentFrame();
  const items: [string, string][] = [['PIN 6 digit', 'jeda bertahap saat salah'], ['Biometrik', 'sidik jari / wajah'], ['Android Keystore', 'enkripsi perangkat keras'], ['Verifikasi email OTP', 'kode 6 digit via email']];
  const shield = tw(f, 10, 60);
  return (
    <ReelScene hue={-10}>
      <SectionTag num="05" title="KEAMANAN" />
      <Kinetic top={290} text="Keamanan berlapis, sejak awal." accent={['berlapis']} size={88} at={8} />
      <svg style={{ position: 'absolute', left: 340, top: 520 }} width={400} height={440}>
        <path d="M200 20 L360 80 V200 C360 300 290 380 200 420 C110 380 40 300 40 200 V80 Z" fill="rgba(47,107,255,0.12)" stroke={R.brand2} strokeWidth={5} strokeDasharray={1400} strokeDashoffset={1400 * (1 - shield)} style={{ filter: `drop-shadow(0 0 20px ${R.brand})` }} />
        <path d="M130 215 L180 265 L275 165" fill="none" stroke={R.pos} strokeWidth={14} strokeLinecap="round" strokeLinejoin="round" strokeDasharray={260} strokeDashoffset={260 * (1 - tw(f, 50, 80))} />
      </svg>
      {items.map(([t, d], i) => (
        <Glass key={t} x={90} y={1010 + i * 150} w={900} delay={80 + i * 22} from={i % 2 ? 'right' : 'left'} style={{ padding: 22, display: 'flex', alignItems: 'center', gap: 22 }}>
          <div style={{ width: 54, height: 54, borderRadius: 27, display: 'grid', placeItems: 'center', background: 'rgba(61,214,160,0.16)', color: R.pos, fontSize: 30, fontWeight: 800 }}>✓</div>
          <div><div style={{ fontSize: 32, fontWeight: 700 }}>{t}</div><div style={{ fontSize: 22, color: R.dim }}>{d}</div></div>
        </Glass>
      ))}
      <Sfx name="key" at={50} volume={0.35} />
      {[80, 102, 124, 146].map((t) => <Sfx key={t} name="ding" at={t} volume={0.18} />)}
      <Caption text={LINES.r07} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- 08 · Sinkron HP ⇄ Web
const S08: React.FC = () => {
  const f = useCurrentFrame();
  const flow = (f * 6) % 400;
  return (
    <ReelScene hue={4}>
      <SectionTag num="06" title="SINKRON PONSEL ⇄ WEB" />
      <Kinetic top={290} text="Satu akun. Ponsel dan web." accent={['Satu', 'akun']} size={88} at={8} />
      <div style={{ position: 'absolute', left: 40, top: 600, width: 780, opacity: tw(f, 16, 46), transform: `perspective(1800px) rotateY(${tw(f, 16, 70, 12, 4)}deg) translateY(${(1 - tw(f, 16, 56)) * 80}px)` }}>
        <div style={{ borderRadius: 26, padding: 14, background: 'linear-gradient(160deg,#2B2F3A,#0E1016)', boxShadow: '0 60px 120px -50px rgba(0,0,0,0.9), 0 0 0 1.5px rgba(255,255,255,0.12)' }}>
          <Img src={staticFile('shots/web-dashboard.webp')} style={{ width: '100%', borderRadius: 16, display: 'block' }} />
        </div>
        <div style={{ fontSize: 24, color: R.dim, letterSpacing: 4, marginTop: 14 }}>DASBOR WEB · DRACK.SITE</div>
      </div>
      <PhoneShot src="shots/beranda.webp" x={730} y={930} w={300} delay={60} rotY={-10} />
      <Glass x={80} y={1520} w={920} delay={120} style={{ padding: 22, display: 'flex', alignItems: 'center', gap: 20 }}>
        <div style={{ fontSize: 40, color: R.brand2, transform: `rotate(${(flow / 400) * 360}deg)` }}>⟳</div>
        <div><div style={{ fontSize: 30, fontWeight: 700 }}>Tersinkron otomatis</div><div style={{ fontSize: 22, color: R.dim }}>catat di ponsel, tinjau di laptop · ekspor Excel / PDF / CSV</div></div>
      </Glass>
      <Sfx name="whoosh" at={16} volume={0.2} />
      <Caption text={LINES.r08} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- 09 · Penutup
const S09: React.FC = () => {
  const f = useCurrentFrame();
  return (
    <ReelScene hue={-8}>
      <HudFrame x={120} y={560} w={840} h={900} delay={4} color="rgba(215,180,106,0.75)" />
      <div style={{ position: 'absolute', left: 390, top: 660, opacity: tw(f, 4, 30), transform: `scale(${tw(f, 4, 40, 0.7, 1)})` }}><Logo size={300} /></div>
      <Kinetic top={1020} text="Kendali penuh atas keuangan Anda." accent={['Kendali', 'penuh']} size={84} align="center" at={22} />
      <div style={{ position: 'absolute', top: 1300, left: 0, right: 0, display: 'flex', justifyContent: 'center', opacity: tw(f, 80, 110), transform: `translateY(${(1 - tw(f, 80, 120)) * 30}px)` }}>
        <div style={{ padding: '22px 46px', borderRadius: 999, background: '#fff', color: '#0B1020', fontSize: 40, fontWeight: 800, boxShadow: '0 20px 60px -20px rgba(47,107,255,0.8)' }}>drack.site</div>
      </div>
      <div style={{ position: 'absolute', top: 1430, left: 0, right: 0, textAlign: 'center', fontSize: 28, color: R.dim, letterSpacing: 3, opacity: tw(f, 110, 140) }}>ANDROID · DASBOR WEB</div>
      <LightSweep at={40} opacity={0.6} />
      <Sfx name="impact" at={6} volume={0.3} />
      <Caption text={LINES.r09} />
    </ReelScene>
  );
};

// ---------------------------------------------------------------- komposisi
/** Urutan adegan (frame @60 fps): total 3600 = 60 detik. id = nama file VO (public/vo-reel/<id>.mp3). */
const SCENES: [string, React.FC, number][] = [
  ['r01', S01, 270], ['r02', S02, 240], ['r03', S03, 450], ['r04', S04, 480], ['r05', S05, 420],
  ['r06', S06, 540], ['r07', S07, 420], ['r08', S08, 360], ['r09', S09, 420],
];
export const REEL_FRAMES = SCENES.reduce((a, [, , d]) => a + d, 0);

const VO = vo as { enabled: boolean; files: Record<string, string>; durations?: Record<string, number> };
const VO_OFFSET = 14;
const SPANS: [number, number][] = (() => {
  const out: [number, number][] = []; let at = 0;
  for (const [id, , d] of SCENES) { const s = VO.enabled && VO.files[id] ? VO.durations?.[id] ?? 0 : 0; if (s) out.push([at + VO_OFFSET, at + VO_OFFSET + Math.round(s * 60)]); at += d }
  return out;
})();
const musicVolume = (f: number) => {
  let duck = 0;
  for (const [a, b] of SPANS) duck = Math.max(duck, interpolate(f, [a - 12, a, b, b + 12], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' }));
  const edge = interpolate(f, [0, 45, REEL_FRAMES - 90, REEL_FRAMES], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  return (0.34 - 0.22 * duck) * edge;
};

export const Reel: React.FC = () => {
  let from = 0;
  return (
    <AbsoluteFill style={{ background: R.bg }}>
      <Audio src={staticFile('music/bed.mp3')} volume={musicVolume} />
      {SCENES.map(([id, Comp, d], i) => {
        const file = VO.enabled ? VO.files[id] : undefined;
        const el = (
          <Sequence key={id} from={from} durationInFrames={d} name={id}>
            <Comp />
            {i > 0 && <Sfx name="whoosh" at={0} volume={0.18} />}
            {file && <Sequence from={VO_OFFSET} durationInFrames={d - VO_OFFSET} layout="none"><Audio src={staticFile(file)} /></Sequence>}
          </Sequence>
        );
        from += d;
        return el;
      })}
      <Cinematic />
    </AbsoluteFill>
  );
};
