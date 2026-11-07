import React from 'react';
import { AbsoluteFill, Easing, Img, interpolate, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';

/** Palet institusional: navy gelap, putih, satu aksen biru merek; mint/merah hanya untuk angka. */
export const P = {
  bg: '#060A12',
  panel: '#0C1320',
  panel2: '#101A2B',
  line: 'rgba(255,255,255,0.08)',
  line2: 'rgba(255,255,255,0.14)',
  text: '#F5F7FA',
  dim: 'rgba(245,247,250,0.62)',
  faint: 'rgba(245,247,250,0.38)',
  brand: '#2F6BFF',
  brandSoft: '#8FB0FF',
  pos: '#3DD6A0',
  neg: '#FF8A8A',
  gold: '#D9B26A',
};
export const PF = "'DrackInter', Inter, sans-serif";

const ease = Easing.bezier(0.22, 1, 0.36, 1);

/** 0→1 halus (tanpa pantulan) dari frame lokal [delay] selama [dur] frame. */
export const useAppear = (delay = 0, dur = 34) => {
  const f = useCurrentFrame();
  return interpolate(f, [delay, delay + dur], [0, 1], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: ease });
};

export const tween = (f: number, a: number, b: number, from: number, to: number) =>
  interpolate(f, [a, b], [from, to], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: ease });

/** Latar tenang: navy pekat, cahaya biru lembut di atas, garis kisi sangat tipis. */
export const ProBg: React.FC = () => {
  const f = useCurrentFrame();
  const drift = Math.sin(f / 240) * 4;
  return (
    <AbsoluteFill style={{ background: P.bg }}>
      <AbsoluteFill style={{ background: `radial-gradient(1100px 760px at ${50 + drift}% -6%, rgba(47,107,255,0.22), transparent 70%)` }} />
      <AbsoluteFill style={{ background: 'radial-gradient(900px 700px at 50% 120%, rgba(47,107,255,0.10), transparent 70%)' }} />
      <AbsoluteFill style={{ backgroundImage: 'linear-gradient(rgba(255,255,255,0.025) 1px, transparent 1px)', backgroundSize: '100% 96px', maskImage: 'linear-gradient(180deg, transparent, black 30%, black 70%, transparent)' }} />
    </AbsoluteFill>
  );
};

/** Pembungkus adegan: fade + skala sangat halus saat masuk/keluar. */
export const ProScene: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const f = useCurrentFrame();
  const { durationInFrames: d } = useVideoConfig();
  const o = interpolate(f, [0, 20, d - 18, d], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const s = tween(f, 0, 40, 1.015, 1);
  return <AbsoluteFill style={{ opacity: o, transform: `scale(${s})`, fontFamily: PF, color: P.text }}><ProBg />{children}</AbsoluteFill>;
};

/** Label bagian bernomor: "02 — PENCATATAN" dengan garis yang memanjang. */
export const Section: React.FC<{ num: string; title: string; top?: number }> = ({ num, title, top = 230 }) => {
  const a = useAppear(4, 30);
  return (
    <div style={{ position: 'absolute', top, left: 80, display: 'flex', alignItems: 'center', gap: 22, opacity: a }}>
      <span style={{ fontSize: 26, fontWeight: 600, color: P.brandSoft, letterSpacing: 2 }}>{num}</span>
      <span style={{ width: 70 * a, height: 2, background: P.brandSoft, opacity: 0.6 }} />
      <span style={{ fontSize: 24, fontWeight: 600, color: P.dim, letterSpacing: 6 }}>{title}</span>
    </div>
  );
};

/** Judul + deskripsi dengan munculan halus. */
export const Title: React.FC<{ text: string; sub?: string; top?: number; delay?: number; size?: number }> = ({ text, sub, top = 290, delay = 10, size = 68 }) => {
  const a = useAppear(delay, 36);
  const b = useAppear(delay + 14, 36);
  return (
    <div style={{ position: 'absolute', top, left: 80, right: 160 }}>
      <div style={{ fontSize: size, fontWeight: 600, lineHeight: 1.1, letterSpacing: -1.6, opacity: a, transform: `translateY(${(1 - a) * 26}px)` }}>{text}</div>
      {sub && <div style={{ marginTop: 22, fontSize: 34, fontWeight: 400, lineHeight: 1.4, color: P.dim, opacity: b, transform: `translateY(${(1 - b) * 18}px)` }}>{sub}</div>}
    </div>
  );
};

export const Panel: React.FC<{ children: React.ReactNode; style?: React.CSSProperties }> = ({ children, style }) => (
  <div style={{ background: P.panel, border: `1px solid ${P.line}`, borderRadius: 28, padding: 30, ...style }}>{children}</div>
);

/** Ikon garis sederhana (stroke), konsisten di seluruh video. */
export const Icon: React.FC<{ name: string; size?: number; color?: string; stroke?: number }> = ({ name, size = 40, color = P.text, stroke = 1.7 }) => {
  const paths: Record<string, React.ReactNode> = {
    bank: <><path d="M3 9.5 12 4l9 5.5" /><path d="M5 10v8M9.5 10v8M14.5 10v8M19 10v8" /><path d="M3 20h18" /></>,
    wallet: <><rect x="3" y="6" width="18" height="13" rx="3" /><path d="M16 12.5h2.5" /><path d="M6 6V5a2 2 0 0 1 2-2h8" /></>,
    cash: <><rect x="3" y="6.5" width="18" height="11" rx="2" /><circle cx="12" cy="12" r="2.6" /><path d="M6.5 9.5v5M17.5 9.5v5" /></>,
    target: <><circle cx="12" cy="12" r="8.5" /><circle cx="12" cy="12" r="4.5" /><circle cx="12" cy="12" r="1" /></>,
    chart: <><path d="M4 20V4" /><path d="M4 20h16" /><path d="M7 15l4-4 3 3 5-6" /></>,
    spark: <><path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z" /><path d="M19 16l.7 1.8 1.8.7-1.8.7L19 21l-.7-1.8-1.8-.7 1.8-.7z" /></>,
    bell: <><path d="M6 16V11a6 6 0 1 1 12 0v5l1.5 2h-15z" /><path d="M10 20a2 2 0 0 0 4 0" /></>,
    gauge: <><path d="M4 16a8 8 0 1 1 16 0" /><path d="M12 16l4-5" /></>,
    sun: <><circle cx="12" cy="12" r="4" /><path d="M12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8" /></>,
    moon: <path d="M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z" />,
    grid: <><rect x="3.5" y="3.5" width="7" height="7" rx="1.6" /><rect x="13.5" y="3.5" width="7" height="7" rx="1.6" /><rect x="3.5" y="13.5" width="7" height="7" rx="1.6" /><rect x="13.5" y="13.5" width="7" height="7" rx="1.6" /></>,
    sync: <><path d="M20 8a8 8 0 0 0-14.5-2.5L4 7" /><path d="M4 3v4h4" /><path d="M4 16a8 8 0 0 0 14.5 2.5L20 17" /><path d="M20 21v-4h-4" /></>,
    cloud: <><path d="M7 18h10a4 4 0 0 0 .5-8 5.5 5.5 0 0 0-10.7 1.5A3.3 3.3 0 0 0 7 18z" /><path d="M12 15.5v-5M10 12.5l2-2 2 2" /></>,
    doc: <><path d="M6 3h8l4 4v14H6z" /><path d="M14 3v4h4" /><path d="M9 13h6M9 17h6" /></>,
    shield: <><path d="M12 3 4.5 6v6c0 4.8 3.2 8.4 7.5 9.8 4.3-1.4 7.5-5 7.5-9.8V6z" /><path d="M8.8 12.2l2.3 2.3 4.2-4.4" /></>,
    lock: <><rect x="5" y="10.5" width="14" height="10" rx="2.5" /><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5" /><path d="M12 14.5v2.5" /></>,
    finger: <><path d="M8.5 20c-1-2-1.5-4-1.5-6a5 5 0 0 1 10 0" /><path d="M12 21c-.8-2.2-1-4.3-1-7a1 1 0 0 1 2 0c0 2 .3 3.8 1 5.5" /><path d="M5 11a7 7 0 0 1 13.5-2.5" /><path d="M17 14c0 1.7.3 3.2.8 4.5" /></>,
    key: <><circle cx="8" cy="15" r="4" /><path d="M11 12l8-8M16 7l2 2M14 9l1.5 1.5" /></>,
    check: <path d="M5 12.5l4.2 4.2L19 7" />,
    phone: <><rect x="7" y="2.5" width="10" height="19" rx="2.5" /><path d="M11 18.5h2" /></>,
    laptop: <><rect x="4.5" y="5" width="15" height="10" rx="1.5" /><path d="M2.5 19h19" /></>,
  };
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke={color} strokeWidth={stroke} strokeLinecap="round" strokeLinejoin="round">{paths[name]}</svg>
  );
};

/** Lingkaran ikon berbingkai tipis. */
export const IconBadge: React.FC<{ name: string; size?: number; color?: string }> = ({ name, size = 76, color = P.brandSoft }) => (
  <div style={{ width: size, height: size, borderRadius: size * 0.3, border: `1px solid ${P.line2}`, background: 'rgba(47,107,255,0.08)', display: 'grid', placeItems: 'center', flex: 'none' }}>
    <Icon name={name} size={size * 0.5} color={color} />
  </div>
);

/** Perangkat (HP) bergaya rapi dengan bezel tipis. */
export const Device: React.FC<{ children: React.ReactNode; top?: number; delay?: number; light?: number }> = ({ children, top = 700, delay = 8 }) => {
  const a = useAppear(delay, 44);
  return (
    <div style={{ position: 'absolute', left: '50%', top, width: 600, height: 1000, marginLeft: -300, opacity: a, transform: `translateY(${(1 - a) * 80}px)` }}>
      <div style={{ position: 'absolute', inset: 0, borderRadius: 72, background: '#05070C', border: '10px solid #1A2030', boxShadow: '0 70px 120px -50px rgba(47,107,255,0.45), inset 0 0 0 1px rgba(255,255,255,0.05)', overflow: 'hidden' }}>
        <div style={{ position: 'absolute', top: 16, left: '50%', width: 130, height: 30, marginLeft: -65, borderRadius: 18, background: '#0A0C12', zIndex: 5 }} />
        <div style={{ position: 'absolute', inset: 0, padding: '80px 28px 28px', background: 'linear-gradient(180deg, #0B1426 0%, #05070C 55%)' }}>{children}</div>
      </div>
    </div>
  );
};

/** Ikon transaksi aplikasi (↓ pengeluaran, ↑ pemasukan, ⇄ transfer). */
export const TxIcon: React.FC<{ kind: 'out' | 'in' | 'swap'; size?: number; color?: string }> = ({ kind, size = 40, color = '#fff' }) => {
  const head = (pts: string) => <polygon points={pts} fill={color} stroke={color} strokeWidth={2.34} strokeLinejoin="round" />;
  const ln = (x1: number, y1: number, x2: number, y2: number) => <line x1={x1} y1={y1} x2={x2} y2={y2} stroke={color} strokeWidth={2.6} strokeLinecap="round" />;
  return (
    <svg width={size} height={size} viewBox="0 0 24 24">
      {kind === 'out' && <>{ln(12, 4.5, 12, 13)}{head('7,12.5 17,12.5 12,18.8')}</>}
      {kind === 'in' && <>{ln(12, 19.5, 12, 11)}{head('7,11.5 17,11.5 12,5.2')}</>}
      {kind === 'swap' && <>{ln(5, 10, 18.5, 10)}{head('13.2,5.6 18.8,10 13.2,10')}{ln(19, 14, 5.5, 14)}{head('10.8,18.4 5.2,14 10.8,14')}</>}
    </svg>
  );
};

export const TxTileP: React.FC<{ kind: 'out' | 'in' | 'swap'; label: string; primary?: boolean; size?: number; press?: number }> = ({ kind, label, primary, size = 92, press = 0 }) => (
  <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12 }}>
    <div style={{ width: size, height: size, borderRadius: size * 0.32, background: primary ? P.brand : '#171B22', display: 'grid', placeItems: 'center', transform: `scale(${1 - press * 0.08})` }}>
      <TxIcon kind={kind} size={size * 0.44} />
    </div>
    <div style={{ fontSize: 22, fontWeight: 500, color: P.text }}>{label}</div>
  </div>
);

export const Logo: React.FC<{ size: number }> = ({ size }) => (
  <Img src={staticFile('logo.png')} style={{ width: size, height: size, borderRadius: size * 0.24, boxShadow: '0 40px 90px -30px rgba(47,107,255,0.7)' }} />
);

export const NetLogo: React.FC<{ id: string; size: number; style?: React.CSSProperties }> = ({ id, size, style }) => (
  <Img src={staticFile(`net_${id}.png`)} style={{ width: size, height: size, borderRadius: '50%', ...style }} />
);

export const rp = (v: number) => 'Rp ' + Math.round(v).toLocaleString('id-ID');

/** Baris daftar dengan ikon garis + teks, muncul berurutan. */
export const Row: React.FC<{ icon: string; text: string; delay: number; detail?: string }> = ({ icon, text, delay, detail }) => {
  const a = useAppear(delay, 30);
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 26, padding: '24px 0', borderBottom: `1px solid ${P.line}`, opacity: a, transform: `translateY(${(1 - a) * 16}px)` }}>
      <IconBadge name={icon} size={72} />
      <div style={{ flex: 1 }}>
        <div style={{ fontSize: 36, fontWeight: 500 }}>{text}</div>
        {detail && <div style={{ fontSize: 26, color: P.faint, marginTop: 4 }}>{detail}</div>}
      </div>
    </div>
  );
};
