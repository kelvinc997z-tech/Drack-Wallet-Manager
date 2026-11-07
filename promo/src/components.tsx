import React from 'react';
import { AbsoluteFill, Audio, Img, Sequence, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig, Easing } from 'remotion';
import { C, FONT } from './theme';
import vo from './vo-manifest.json';

/** Efek suara dikecilkan saat voice over aktif agar narasi tetap jelas. */
const SFX_GAIN = (vo as { enabled: boolean }).enabled ? 0.6 : 1;

/** Nilai 0→1 berpegas, mulai pada frame lokal [delay]. */
export const useIn = (delay = 0, damping = 14, stiffness = 120) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  return spring({ frame: frame - delay, fps, config: { damping, stiffness, mass: 0.9 } });
};

/** Interpolasi linier yang dijepit, dengan easing halus. */
export const lerp = (frame: number, from: number, to: number, a: number, b: number) =>
  interpolate(frame, [from, to], [a, b], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: Easing.bezier(0.33, 1, 0.68, 1) });

/** Latar gelap DRACK dengan cahaya biru yang bergerak pelan. */
export const Bg: React.FC<{ hue?: string; hue2?: string }> = ({ hue = C.blue, hue2 = C.mint }) => {
  const f = useCurrentFrame();
  const x1 = 30 + Math.sin(f / 90) * 18;
  const y1 = 22 + Math.cos(f / 110) * 10;
  const x2 = 70 + Math.cos(f / 120) * 16;
  const y2 = 78 + Math.sin(f / 100) * 8;
  return (
    <AbsoluteFill style={{ background: C.bg }}>
      <AbsoluteFill style={{ background: `radial-gradient(900px 900px at ${x1}% ${y1}%, ${hue}55, transparent 60%)` }} />
      <AbsoluteFill style={{ background: `radial-gradient(800px 800px at ${x2}% ${y2}%, ${hue2}33, transparent 62%)` }} />
      <AbsoluteFill style={{ backgroundImage: 'linear-gradient(rgba(255,255,255,0.035) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.035) 1px, transparent 1px)', backgroundSize: '72px 72px', maskImage: 'radial-gradient(ellipse at center, black 30%, transparent 75%)' }} />
    </AbsoluteFill>
  );
};

/** Pembungkus adegan: masuk (naik + fade) dan keluar (fade) otomatis. */
export const Scene: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const f = useCurrentFrame();
  const { durationInFrames: d } = useVideoConfig();
  const opacity = interpolate(f, [0, 16, d - 14, d], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const y = lerp(f, 0, 22, 40, 0);
  return <AbsoluteFill style={{ opacity, transform: `translateY(${y}px)`, fontFamily: FONT, color: C.text }}>{children}</AbsoluteFill>;
};

/** Judul besar di area aman atas (TikTok), kata [highlight] diberi gradasi. */
export const Headline: React.FC<{ text: string; highlight?: string; sub?: string; delay?: number; top?: number }> = ({ text, highlight, sub, delay = 0, top = 210 }) => {
  const s = useIn(delay);
  const s2 = useIn(delay + 12);
  const parts = highlight ? text.split(highlight) : [text];
  return (
    <div style={{ position: 'absolute', top, left: 70, right: 150 }}>
      <div style={{ fontSize: 78, fontWeight: 900, lineHeight: 1.05, letterSpacing: -2, opacity: s, transform: `translateY(${(1 - s) * 30}px) scale(${0.94 + s * 0.06})`, transformOrigin: 'left' }}>
        {parts[0]}
        {highlight && <span style={{ background: `linear-gradient(90deg, ${C.sky}, ${C.mint})`, WebkitBackgroundClip: 'text', color: 'transparent' }}>{highlight}</span>}
        {parts[1]}
      </div>
      {sub && <div style={{ marginTop: 22, fontSize: 38, fontWeight: 500, color: C.dim, lineHeight: 1.3, opacity: s2, transform: `translateY(${(1 - s2) * 20}px)` }}>{sub}</div>}
    </div>
  );
};

/** Kartu kaca. */
export const Card: React.FC<{ children: React.ReactNode; style?: React.CSSProperties }> = ({ children, style }) => (
  <div style={{ background: C.card, border: `1.5px solid ${C.line}`, borderRadius: 34, padding: 30, boxShadow: '0 30px 60px -30px rgba(0,0,0,0.8)', ...style }}>{children}</div>
);

/** Bingkai HP untuk memperagakan layar aplikasi. */
export const Phone: React.FC<{ children: React.ReactNode; top?: number; scale?: number; delay?: number }> = ({ children, top = 640, scale = 1, delay = 6 }) => {
  const s = useIn(delay, 16, 110);
  return (
    <div style={{ position: 'absolute', left: '50%', top, width: 640, height: 1060, marginLeft: -320, transform: `translateY(${(1 - s) * 260}px) scale(${scale * (0.9 + 0.1 * s)})`, opacity: s, transformOrigin: 'top center' }}>
      <div style={{ position: 'absolute', inset: 0, borderRadius: 78, background: '#000', border: '12px solid #1c2130', boxShadow: `0 60px 120px -40px ${C.blue}88`, overflow: 'hidden' }}>
        <div style={{ position: 'absolute', top: 18, left: '50%', width: 150, height: 34, marginLeft: -75, borderRadius: 20, background: '#0d0f16', zIndex: 5 }} />
        <div style={{ position: 'absolute', inset: 0, padding: '84px 30px 30px', background: `radial-gradient(140% 70% at 50% 0%, #10204a 0%, #000 60%)` }}>{children}</div>
      </div>
    </div>
  );
};

/** Ikon panah transaksi (sama dengan ikon di aplikasi). */
export const TxGlyph: React.FC<{ kind: 'out' | 'in' | 'swap'; size?: number; color?: string }> = ({ kind, size = 40, color = '#fff' }) => {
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

export const TxTile: React.FC<{ kind: 'out' | 'in' | 'swap'; label: string; blue?: boolean; size?: number; pressed?: number }> = ({ kind, label, blue, size = 104, pressed = 0 }) => (
  <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12 }}>
    <div style={{ width: size, height: size, borderRadius: size * 0.32, background: blue ? C.blue : '#1B1D1C', display: 'grid', placeItems: 'center', transform: `scale(${1 - pressed * 0.12})`, boxShadow: blue ? `0 0 ${30 + pressed * 40}px ${C.blue}aa` : 'none' }}>
      <TxGlyph kind={kind} size={size * 0.46} />
    </div>
    <div style={{ fontSize: 24, fontWeight: 700 }}>{label}</div>
  </div>
);

export const Pill: React.FC<{ children: React.ReactNode; color?: string; delay?: number; style?: React.CSSProperties }> = ({ children, color = C.sky, delay = 0, style }) => {
  const s = useIn(delay, 12, 160);
  return (
    <div style={{ display: 'inline-flex', alignItems: 'center', gap: 12, padding: '16px 26px', borderRadius: 999, background: `${color}22`, border: `2px solid ${color}88`, color, fontSize: 32, fontWeight: 700, opacity: s, transform: `scale(${0.6 + 0.4 * s})`, ...style }}>{children}</div>
  );
};

/** Baris daftar dengan centang yang muncul berurutan. */
export const CheckRow: React.FC<{ text: string; delay: number; color?: string }> = ({ text, delay, color = C.mint }) => {
  const s = useIn(delay, 14, 140);
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 22, opacity: s, transform: `translateX(${(1 - s) * -60}px)`, marginBottom: 26 }}>
      <div style={{ width: 58, height: 58, borderRadius: 18, background: `${color}26`, border: `2px solid ${color}`, display: 'grid', placeItems: 'center', flex: 'none' }}>
        <svg width="30" height="30" viewBox="0 0 24 24"><path d="M5 12.5l4.2 4.2L19 7" fill="none" stroke={color} strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" /></svg>
      </div>
      <div style={{ fontSize: 40, fontWeight: 700, lineHeight: 1.2 }}>{text}</div>
    </div>
  );
};

export const Logo: React.FC<{ size: number }> = ({ size }) => (
  <Img src={staticFile('logo.png')} style={{ width: size, height: size, borderRadius: size * 0.24, boxShadow: `0 30px 80px -20px ${C.blue}cc` }} />
);

export const NetLogo: React.FC<{ id: string; size: number; style?: React.CSSProperties }> = ({ id, size, style }) => (
  <Img src={staticFile(`net_${id}.png`)} style={{ width: size, height: size, borderRadius: '50%', ...style }} />
);

/** Format Rupiah. */
export const rp = (v: number) => 'Rp ' + Math.round(v).toLocaleString('id-ID');

/** Efek suara pada frame lokal [at] (bebas hak cipta, dibuat oleh tools/make_sfx.py). */
export const Sfx: React.FC<{ name: string; at: number; volume?: number }> = ({ name, at, volume = 0.6 }) => (
  <Sequence from={at} durationInFrames={120} layout="none">
    <Audio src={staticFile(`sfx/${name}.wav`)} volume={volume * SFX_GAIN} />
  </Sequence>
);
