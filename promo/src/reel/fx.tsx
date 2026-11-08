import React from 'react';
import { AbsoluteFill, Easing, Img, interpolate, random, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';

/** Palet institusional reel: navy pekat, putih, aksen biru merek & emas tipis. */
export const R = {
  bg: '#04070E',
  navy: '#0A1430',
  panel: 'rgba(14,22,40,0.78)',
  line: 'rgba(255,255,255,0.08)',
  line2: 'rgba(255,255,255,0.16)',
  text: '#F4F7FC',
  dim: 'rgba(244,247,252,0.64)',
  faint: 'rgba(244,247,252,0.36)',
  brand: '#2F6BFF',
  brand2: '#7EA4FF',
  gold: '#D7B46A',
  pos: '#3DD6A0',
  neg: '#FF8A8A',
};
export const RF = "'DrackInter', Inter, sans-serif";

const ease = Easing.bezier(0.22, 1, 0.36, 1);
const easeInOut = Easing.bezier(0.65, 0, 0.35, 1);
export const tw = (f: number, a: number, b: number, from = 0, to = 1, e = ease) =>
  interpolate(f, [a, b], [from, to], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: e });
export const twIO = (f: number, a: number, b: number, from = 0, to = 1) => tw(f, a, b, from, to, easeInOut);

/** Latar: navy, cahaya biru bergerak pelan, kisi perspektif, partikel data halus. */
export const ReelBg: React.FC<{ hue?: number }> = ({ hue = 0 }) => {
  const f = useCurrentFrame();
  const x = 50 + Math.sin(f / 200) * 14, y = 18 + Math.cos(f / 260) * 6;
  return (
    <AbsoluteFill style={{ background: R.bg, overflow: 'hidden' }}>
      <AbsoluteFill style={{ background: `radial-gradient(1200px 900px at ${x}% ${y}%, hsla(${222 + hue},100%,58%,0.26), transparent 70%)` }} />
      <AbsoluteFill style={{ background: `radial-gradient(900px 800px at ${100 - x}% 105%, hsla(${210 + hue},90%,50%,0.16), transparent 70%)` }} />
      {/* kisi lantai perspektif yang bergerak */}
      <div style={{ position: 'absolute', left: -540, right: -540, bottom: -200, height: 900, transform: 'perspective(700px) rotateX(64deg)', transformOrigin: '50% 100%',
        backgroundImage: 'linear-gradient(rgba(126,164,255,0.16) 1.5px, transparent 1.5px), linear-gradient(90deg, rgba(126,164,255,0.16) 1.5px, transparent 1.5px)',
        backgroundSize: '90px 90px', backgroundPosition: `0 ${(f * 1.4) % 90}px`, maskImage: 'linear-gradient(0deg, black, transparent 85%)' }} />
      {/* partikel */}
      {Array.from({ length: 26 }).map((_, i) => {
        const px = random(`p${i}`) * 1080, sp = 0.3 + random(`s${i}`) * 0.7, sz = 2 + random(`z${i}`) * 3
        const py = (random(`y${i}`) * 2200 - f * sp * 1.6) % 2200
        return <div key={i} style={{ position: 'absolute', left: px, top: (py + 2200) % 2200 - 100, width: sz, height: sz, borderRadius: 9, background: 'rgba(170,196,255,0.55)', boxShadow: '0 0 10px rgba(126,164,255,0.8)', opacity: 0.25 + 0.5 * random(`o${i}`) }} />
      })}
    </AbsoluteFill>
  );
};

/** Lapisan sinematik: vinyet, butiran film, garis pindai halus. */
export const Cinematic: React.FC = () => {
  const f = useCurrentFrame();
  return (
    <AbsoluteFill style={{ pointerEvents: 'none' }}>
      <AbsoluteFill style={{ background: 'radial-gradient(130% 95% at 50% 45%, transparent 55%, rgba(0,0,0,0.65) 100%)' }} />
      <AbsoluteFill style={{ opacity: 0.06, backgroundImage: 'repeating-linear-gradient(0deg, rgba(255,255,255,0.6) 0 1px, transparent 1px 4px)' }} />
      <AbsoluteFill style={{ opacity: 0.07, mixBlendMode: 'overlay', backgroundImage: `url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='220' height='220'><filter id='n'><feTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='2' seed='${f % 8}'/></filter><rect width='100%' height='100%' filter='url(%23n)'/></svg>")` }} />
    </AbsoluteFill>
  );
};

/** Sapuan cahaya diagonal (light sweep) melintasi layar. */
export const LightSweep: React.FC<{ at: number; dur?: number; opacity?: number }> = ({ at, dur = 50, opacity = 0.5 }) => {
  const f = useCurrentFrame();
  const p = twIO(f, at, at + dur, -0.4, 1.4);
  if (f < at || f > at + dur) return null;
  return <AbsoluteFill style={{ pointerEvents: 'none', background: `linear-gradient(115deg, transparent ${p * 100 - 12}%, rgba(255,255,255,${opacity * 0.5}) ${p * 100 - 2}%, rgba(170,200,255,${opacity}) ${p * 100}%, transparent ${p * 100 + 10}%)`, mixBlendMode: 'screen' }} />;
};

/** Sudut bingkai HUD (siku) yang memanjang. */
export const HudFrame: React.FC<{ x: number; y: number; w: number; h: number; delay?: number; color?: string; size?: number }> = ({ x, y, w, h, delay = 0, color = R.brand2, size = 44 }) => {
  const f = useCurrentFrame();
  const a = tw(f, delay, delay + 26);
  const s = size * a, b = 3;
  const corner = (st: React.CSSProperties) => <div style={{ position: 'absolute', width: s, height: s, borderColor: color, borderStyle: 'solid', opacity: a, ...st }} />;
  return (
    <div style={{ position: 'absolute', left: x, top: y, width: w, height: h, pointerEvents: 'none' }}>
      {corner({ left: 0, top: 0, borderWidth: `${b}px 0 0 ${b}px` })}
      {corner({ right: 0, top: 0, borderWidth: `${b}px ${b}px 0 0` })}
      {corner({ left: 0, bottom: 0, borderWidth: `0 0 ${b}px ${b}px` })}
      {corner({ right: 0, bottom: 0, borderWidth: `0 ${b}px ${b}px 0` })}
    </div>
  );
};

/** Label bagian bernomor ala laporan institusi: "03 · PENCATATAN" + garis. */
export const SectionTag: React.FC<{ num: string; title: string; top?: number; delay?: number }> = ({ num, title, top = 210, delay = 4 }) => {
  const f = useCurrentFrame();
  const a = tw(f, delay, delay + 28);
  return (
    <div style={{ position: 'absolute', top, left: 84, right: 84, display: 'flex', alignItems: 'center', gap: 20, opacity: a, transform: `translateY(${(1 - a) * 18}px)` }}>
      <span style={{ fontSize: 28, fontWeight: 700, color: R.gold, letterSpacing: 3, fontVariantNumeric: 'tabular-nums' }}>{num}</span>
      <span style={{ fontSize: 26, fontWeight: 600, color: R.dim, letterSpacing: 6 }}>{title}</span>
      <div style={{ flex: 1, height: 2, background: `linear-gradient(90deg, ${R.line2}, transparent)`, transform: `scaleX(${tw(f, delay + 6, delay + 46)})`, transformOrigin: 'left' }} />
    </div>
  );
};

/** Judul kinetik: kata demi kata naik dari balik masker. */
export const Kinetic: React.FC<{ text: string; at?: number; size?: number; top: number; stagger?: number; accent?: string[]; align?: 'left' | 'center'; weight?: number }> = ({ text, at = 8, size = 92, top, stagger = 5, accent = [], align = 'left', weight = 800 }) => {
  const f = useCurrentFrame();
  const words = text.split(' ');
  return (
    <div style={{ position: 'absolute', top, left: 84, right: 84, textAlign: align, fontSize: size, fontWeight: weight, lineHeight: 1.06, letterSpacing: -size * 0.035 }}>
      {words.map((w, i) => {
        const p = tw(f, at + i * stagger, at + i * stagger + 30);
        const hi = accent.includes(w.replace(/[.,]/g, ''));
        return (
          <span key={i} style={{ display: 'inline-block', overflow: 'hidden', verticalAlign: 'top', paddingBottom: size * 0.08, marginRight: size * 0.24 }}>
            <span style={{ display: 'inline-block', transform: `translateY(${(1 - p) * 110}%)`, opacity: p, color: hi ? 'transparent' : R.text,
              backgroundImage: hi ? `linear-gradient(90deg, ${R.brand2}, #B9CCFF, ${R.gold})` : undefined, WebkitBackgroundClip: hi ? 'text' : undefined, backgroundClip: hi ? 'text' : undefined }}>{w}</span>
          </span>
        );
      })}
    </div>
  );
};

/** Angka berhitung (format Indonesia). */
export const Counter: React.FC<{ from?: number; to: number; at: number; dur?: number; prefix?: string; suffix?: string; style?: React.CSSProperties }> = ({ from = 0, to, at, dur = 60, prefix = '', suffix = '', style }) => {
  const f = useCurrentFrame();
  const v = Math.round(tw(f, at, at + dur, from, to));
  return <span style={{ fontVariantNumeric: 'tabular-nums', ...style }}>{prefix}{v.toLocaleString('id-ID')}{suffix}</span>;
};

/** Kartu kaca dengan tepi bercahaya. */
export const Glass: React.FC<{ x: number; y: number; w: number; h?: number; delay?: number; children: React.ReactNode; from?: 'up' | 'left' | 'right'; style?: React.CSSProperties }> = ({ x, y, w, h, delay = 0, children, from = 'up', style }) => {
  const f = useCurrentFrame();
  const a = tw(f, delay, delay + 30);
  const t = from === 'up' ? `translateY(${(1 - a) * 60}px)` : from === 'left' ? `translateX(${(a - 1) * 120}px)` : `translateX(${(1 - a) * 120}px)`;
  return (
    <div style={{ position: 'absolute', left: x, top: y, width: w, height: h, opacity: a, transform: t, borderRadius: 30, padding: 30,
      background: 'linear-gradient(160deg, rgba(30,44,78,0.82), rgba(10,16,32,0.86))', border: `1.5px solid ${R.line2}`,
      boxShadow: '0 40px 90px -40px rgba(0,0,0,0.9), inset 0 1px 0 rgba(255,255,255,0.08)', backdropFilter: 'blur(14px)', ...style }}>
      {children}
    </div>
  );
};

/** Ponsel dengan tangkapan layar ASLI aplikasi, masuk dengan dorongan 3D dan sapuan pantulan. */
export const PhoneShot: React.FC<{ src: string; x: number; y: number; w?: number; delay?: number; rotY?: number; rotZ?: number; drift?: boolean }> = ({ src, x, y, w = 520, delay = 0, rotY = -14, rotZ = 0, drift = true }) => {
  const f = useCurrentFrame();
  const a = tw(f, delay, delay + 44);
  const ry = rotY * (1 - a) + (drift ? Math.sin((f - delay) / 70) * 3 : 0);
  const glare = twIO(f, delay + 20, delay + 90, -60, 160);
  return (
    <div style={{ position: 'absolute', left: x, top: y, width: w, perspective: 1600, opacity: a }}>
      <div style={{ transform: `translateY(${(1 - a) * 140}px) rotateY(${ry}deg) rotateZ(${rotZ}deg) scale(${0.9 + a * 0.1})`, transformStyle: 'preserve-3d',
        borderRadius: w * 0.13, padding: w * 0.03, background: 'linear-gradient(150deg,#3A3F4C,#0E1016 55%,#4A5060)',
        boxShadow: `0 0 0 2px #5A6070 inset, 0 90px 160px -60px rgba(0,0,0,0.95), 0 0 120px -40px rgba(47,107,255,0.55)` }}>
        <div style={{ position: 'relative', borderRadius: w * 0.105, overflow: 'hidden', background: '#05080F' }}>
          <Img src={staticFile(src)} style={{ display: 'block', width: '100%' }} />
          <div style={{ position: 'absolute', inset: 0, background: `linear-gradient(105deg, transparent ${glare - 20}%, rgba(255,255,255,0.18) ${glare}%, transparent ${glare + 18}%)` }} />
        </div>
      </div>
    </div>
  );
};

/** Garis grafik yang tergambar + area bercahaya. */
export const LineChart: React.FC<{ x: number; y: number; w: number; h: number; at: number; points: number[]; color?: string }> = ({ x, y, w, h, at, points, color = R.brand2 }) => {
  const f = useCurrentFrame();
  const p = tw(f, at, at + 70);
  const max = Math.max(...points), min = Math.min(...points);
  const pts = points.map((v, i) => [(i / (points.length - 1)) * w, h - ((v - min) / (max - min || 1)) * h * 0.86 - h * 0.07]);
  const d = pts.map(([px, py], i) => `${i ? 'L' : 'M'}${px.toFixed(1)},${py.toFixed(1)}`).join(' ');
  const len = w * 1.6;
  return (
    <svg style={{ position: 'absolute', left: x, top: y, overflow: 'visible' }} width={w} height={h}>
      <defs><linearGradient id="lc" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor={color} stopOpacity="0.35" /><stop offset="1" stopColor={color} stopOpacity="0" /></linearGradient>
        <clipPath id="lcClip"><rect width={w * p} height={h + 20} y={-10} /></clipPath></defs>
      {[0.25, 0.5, 0.75].map((g) => <line key={g} x1={0} x2={w} y1={h * g} y2={h * g} stroke="rgba(255,255,255,0.07)" strokeDasharray="6 10" />)}
      <path d={`${d} L${w},${h} L0,${h} Z`} fill="url(#lc)" clipPath="url(#lcClip)" />
      <path d={d} fill="none" stroke={color} strokeWidth={6} strokeLinecap="round" strokeLinejoin="round" strokeDasharray={len} strokeDashoffset={len * (1 - p)} style={{ filter: `drop-shadow(0 0 12px ${color})` }} />
      {p > 0.98 && <circle cx={pts[pts.length - 1][0]} cy={pts[pts.length - 1][1]} r={11 + Math.sin(f / 6) * 2} fill={color} style={{ filter: `drop-shadow(0 0 14px ${color})` }} />}
    </svg>
  );
};

/** Pita data berjalan di bawah (ticker) — kesan terminal keuangan. */
export const Ticker: React.FC<{ items: string[]; top: number; speed?: number }> = ({ items, top, speed = 2.2 }) => {
  const f = useCurrentFrame();
  const text = items.join('   •   ') + '   •   ';
  return (
    <div style={{ position: 'absolute', top, left: 0, right: 0, height: 64, overflow: 'hidden', borderTop: `1px solid ${R.line2}`, borderBottom: `1px solid ${R.line2}`, background: 'rgba(8,14,28,0.7)' }}>
      <div style={{ position: 'absolute', whiteSpace: 'nowrap', top: 14, left: -((f * speed) % 1400), fontSize: 28, fontWeight: 600, letterSpacing: 2, color: R.dim, fontVariantNumeric: 'tabular-nums' }}>
        {text.repeat(4)}
      </div>
    </div>
  );
};

/** Takarir (subtitle) di bawah: muncul bertahap, untuk ditonton tanpa suara. */
export const Caption: React.FC<{ text: string; from?: number; to?: number }> = ({ text, from = 14, to }) => {
  const f = useCurrentFrame();
  const { durationInFrames: d } = useVideoConfig();
  const end = to ?? d - 16;
  const a = Math.min(tw(f, from, from + 16), 1 - tw(f, end - 14, end));
  return (
    <div style={{ position: 'absolute', left: 70, right: 70, bottom: 96, display: 'flex', justifyContent: 'center', opacity: a, transform: `translateY(${(1 - a) * 14}px)` }}>
      <div style={{ maxWidth: 900, padding: '18px 30px', borderRadius: 20, background: 'rgba(4,7,14,0.72)', border: `1px solid ${R.line}`, fontSize: 36, fontWeight: 600, lineHeight: 1.35, textAlign: 'center', color: R.text }}>
        {text}
      </div>
    </div>
  );
};

/** Pembungkus adegan: transisi masuk (zoom keluar + blur) dan keluar (zoom masuk + fade). */
export const ReelScene: React.FC<{ children: React.ReactNode; hue?: number }> = ({ children, hue }) => {
  const f = useCurrentFrame();
  const { durationInFrames: d } = useVideoConfig();
  const inP = tw(f, 0, 22), outP = tw(f, d - 16, d);
  const s = 1.06 - 0.06 * inP + 0.05 * outP;
  return (
    <AbsoluteFill style={{ fontFamily: RF, color: R.text, opacity: inP * (1 - outP), transform: `scale(${s})`, filter: `blur(${(1 - inP) * 10 + outP * 8}px)` }}>
      <ReelBg hue={hue} />
      {children}
    </AbsoluteFill>
  );
};

export const Logo: React.FC<{ size: number; style?: React.CSSProperties }> = ({ size, style }) => (
  <Img src={staticFile('logo.png')} style={{ width: size, height: size, borderRadius: size * 0.26, boxShadow: '0 30px 80px -20px rgba(47,107,255,0.7)', ...style }} />
);
