import React, { createContext, useContext } from 'react';
import { AbsoluteFill, Easing, Img, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import { FONT } from '../theme';
import { Sfx } from '../components';

/** Palet "studio" monokrom, diambil dari piksel tangkapan layar web (terang & gelap). */
export const W = {
  canvas: '#E9E8E4',
  card: '#F4F4F2',
  ink: '#111111',
  mute: '#6B6B68',
  line: 'rgba(17,17,17,0.08)',
  night: '#0A0A0B',
  nightCard: '#161618',
  green: '#1F9D55',
  red: '#D23B3B',
};

const ease = Easing.bezier(0.65, 0, 0.35, 1);
const out = Easing.bezier(0.22, 1, 0.36, 1);
export const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;
export const tween = (f: number, a: number, b: number, from: number, to: number, e = out) => interpolate(f, [a, b], [from, to], { ...clamp, easing: e });

export const useSpring = (delay = 0, damping = 18, stiffness = 110) => {
  const f = useCurrentFrame();
  const { fps } = useVideoConfig();
  return spring({ frame: f - delay, fps, config: { damping, stiffness, mass: 0.9 } });
};

/**
 * Transisi antar adegan. Adegan lama tetap dirender [outT] frame di awal adegan baru (overlap),
 * jadi durasi total tidak berubah. Jenis:
 *  tab    — bingkai browser diam, isi layar bergeser + blur seperti pindah halaman di pill nav (dir 1 = ke kanan di nav).
 *  zoom   — adegan lama membesar + blur lalu hilang (zoom-through).
 *  circle — adegan baru muncul dari lingkaran yang melebar.
 *  sheet  — adegan baru naik dari bawah seperti lembar.
 *  rise   — adegan baru fade + naik (bawaan).
 */
export type Kind = 'tab' | 'zoom' | 'circle' | 'sheet' | 'rise';
type TransInfo = { enter: Kind; exit: Kind | null; inT: number; outT: number; dir: number };
export const Trans = createContext<TransInfo>({ enter: 'rise', exit: null, inT: 24, outT: 0, dir: 1 });
export const useTrans = () => {
  const c = useContext(Trans);
  const f = useCurrentFrame();
  const { durationInFrames: d } = useVideoConfig();
  const inP = c.inT ? ease(Math.min(1, Math.max(0, f / c.inT))) : 1;
  const outP = c.outT ? ease(Math.min(1, Math.max(0, (f - (d - c.outT)) / c.outT))) : 0;
  return { ...c, inP, outP };
};

/** Bingkai adegan. bg kosong = kanvas induk terlihat (dibutuhkan transisi tab agar isi lama tembus). */
export const Scene: React.FC<{ children: React.ReactNode; bg?: string }> = ({ children, bg }) => {
  const t = useTrans();
  let style: React.CSSProperties = {};
  if (t.enter === 'rise') style = { opacity: t.inP, transform: `translateY(${(1 - t.inP) * 36}px)` };
  if (t.enter === 'circle') style = { clipPath: `circle(${t.inP * 1500}px at 50% 52%)` };
  if (t.enter === 'sheet') style = { transform: `translateY(${(1 - t.inP) * 1920}px)`, borderRadius: (1 - t.inP) * 80 };
  const exitZoom = t.exit === 'zoom' ? { transform: `scale(${1 + 0.22 * t.outP})`, filter: `blur(${t.outP * 12}px)` } : {};
  const bgFill = bg ?? (t.enter === 'tab' ? undefined : W.canvas);
  return (
    <AbsoluteFill style={{ fontFamily: FONT, overflow: 'hidden', ...style }}>
      {bgFill && <AbsoluteFill style={{ background: bgFill, opacity: t.enter === 'tab' ? 0 : 1 }} />}
      <AbsoluteFill style={exitZoom}>{children}</AbsoluteFill>
    </AbsoluteFill>
  );
};

/** Judul adegan di area atas: label kecil, judul besar, satu baris penjelas. */
export const Caption: React.FC<{ kicker: string; title: string; sub?: string; at?: number; dark?: boolean }> = ({ kicker, title, sub, at: atIn, dark }) => {
  const t = useTrans();
  const at = atIn ?? (t.enter === 'tab' ? 4 : 6);
  const gone = Math.min(1, t.outP * 2);
  const a = useSpring(at), b = useSpring(at + 8), c = useSpring(at + 16);
  const ink = dark ? '#FFFFFF' : W.ink;
  const mute = dark ? 'rgba(255,255,255,0.6)' : W.mute;
  const rise = (s: number) => ({ opacity: s, transform: `translateY(${(1 - s) * 26}px)` });
  return (
    <div style={{ position: 'absolute', top: 150, left: 72, right: 72, color: ink, opacity: 1 - gone, transform: `translateY(${-18 * gone}px)` }}>
      <div style={{ display: 'inline-flex', alignItems: 'center', gap: 14, fontSize: 30, fontWeight: 600, color: mute, letterSpacing: 0.5, ...rise(a) }}>
        <span style={{ width: 12, height: 12, borderRadius: 6, background: ink }} />
        {kicker}
      </div>
      <div style={{ marginTop: 18, fontSize: 80, fontWeight: 800, lineHeight: 1.04, letterSpacing: -2.6, ...rise(b) }}>{title}</div>
      {sub && <div style={{ marginTop: 22, fontSize: 36, fontWeight: 500, lineHeight: 1.3, color: mute, maxWidth: 900, ...rise(c) }}>{sub}</div>}
    </div>
  );
};

export type Cam = { f: number; x: number; y: number; z: number };
export type Pt = { f: number; x: number; y: number };
export type Callout = { from: number; to: number; x: number; y: number; label: string; tone?: 'ink' | 'green' | 'red'; side?: 'left' | 'right' };

/** Kamera berkeyframe: titik fokus (0–1 pada gambar) + zoom (1 = tinggi gambar pas viewport). */
const camAt = (cam: Cam[], f: number) => {
  let i = 0;
  while (i < cam.length - 1 && f >= cam[i + 1].f) i++;
  const a = cam[i], b = cam[Math.min(i + 1, cam.length - 1)];
  if (a === b || f <= a.f) return a;
  const t = ease(Math.min(1, (f - a.f) / (b.f - a.f)));
  return { f, x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t, z: a.z + (b.z - a.z) * t };
};

const ptAt = (pts: Pt[], f: number) => {
  let i = 0;
  while (i < pts.length - 1 && f >= pts[i + 1].f) i++;
  const a = pts[i], b = pts[Math.min(i + 1, pts.length - 1)];
  if (a === b || f <= a.f) return a;
  const t = ease(Math.min(1, (f - a.f) / (b.f - a.f)));
  return { f, x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t };
};

/** Pemetaan titik gambar → piksel viewport untuk kamera saat ini. */
export const project = (cam: Cam[], f: number, vw: number, vh: number, aspect = 1.6) => {
  const c = camAt(cam, f);
  const dh = vh * c.z, dw = dh * aspect;
  const fit = (v: number, d: number, size: number) => (d <= size ? (size - d) / 2 : Math.min(0, Math.max(size - d, size / 2 - v * d)));
  const tx = fit(c.x, dw, vw), ty = fit(c.y, dh, vh);
  return { tx, ty, dw, dh, map: (x: number, y: number) => ({ x: tx + x * dw, y: ty + y * dh }) };
};

export const Cursor: React.FC<{ x: number; y: number; press: number; dark?: boolean }> = ({ x, y, press, dark }) => (
  <div style={{ position: 'absolute', left: x, top: y, zIndex: 20, pointerEvents: 'none' }}>
    {press > 0 && press < 1 && (
      <div style={{ position: 'absolute', left: -40 * press - 6, top: -40 * press - 6, width: 80 * press + 12, height: 80 * press + 12, borderRadius: '50%', border: `4px solid ${dark ? '#fff' : W.ink}`, opacity: 1 - press }} />
    )}
    <svg width="46" height="54" viewBox="0 0 23 27" style={{ transform: `scale(${1 - 0.12 * Math.sin(Math.PI * Math.min(1, press * 2))})`, transformOrigin: '0 0', filter: 'drop-shadow(0 6px 10px rgba(0,0,0,0.25))' }}>
      <path d="M1.5 1.5 L1.5 21 L6.6 16.4 L10 24.5 L13.6 23 L10.3 15.2 L17.5 15.2 Z" fill={dark ? '#fff' : W.ink} stroke={dark ? W.ink : '#fff'} strokeWidth="1.6" strokeLinejoin="round" />
    </svg>
  </div>
);

const CalloutTag: React.FC<{ c: Callout; f: number; x: number; y: number; vw: number }> = ({ c, f, x, y, vw }) => {
  const o = interpolate(f, [c.from, c.from + 14, c.to - 10, c.to], [0, 1, 1, 0], clamp);
  if (o <= 0) return null;
  const s = tween(f, c.from, c.from + 18, 0.85, 1);
  const bg = c.tone === 'green' ? W.green : c.tone === 'red' ? W.red : W.ink;
  const left = c.side === 'left' || x > vw - 380;
  return (
    <div style={{ position: 'absolute', left: x, top: y, zIndex: 15, opacity: o }}>
      <div style={{ position: 'absolute', left: -14, top: -14, width: 28, height: 28, borderRadius: 14, background: bg, boxShadow: `0 0 0 ${8 + 6 * Math.sin(f / 9)}px ${bg}33` }} />
      <div style={{ position: 'absolute', top: -96, ...(left ? { right: 10 } : { left: 10 }), transform: `scale(${s})`, transformOrigin: left ? 'bottom right' : 'bottom left', whiteSpace: 'nowrap', background: bg, color: '#fff', fontFamily: FONT, fontWeight: 700, fontSize: 32, padding: '16px 28px', borderRadius: 999, boxShadow: '0 18px 40px -16px rgba(0,0,0,0.45)' }}>
        {c.label}
      </div>
    </div>
  );
};

export type Layer = { src: string; from: number };

/**
 * Jendela browser berisi tangkapan layar asli, dengan kamera, kursor, klik dan label.
 * Gambar berganti (crossfade 12 frame) sesuai urutan [layers].
 */
export const Browser: React.FC<{
  layers: Layer[]; cam: Cam[]; cursor?: Pt[]; clicks?: number[]; callouts?: Callout[];
  top?: number; vh?: number; dark?: boolean; url?: string; enter?: number; overlay?: (f: number, p: ReturnType<typeof project>) => React.ReactNode;
}> = ({ layers, cam, cursor, clicks = [], callouts = [], top = 560, vh = 1000, dark, url = 'drack.site/app', enter = 0, overlay }) => {
  const f = useCurrentFrame();
  const t = useTrans();
  const sp = useSpring(enter, 20, 90);
  const s = t.enter === 'tab' ? 1 : sp;
  const vw = 960;
  // tab: isi masuk dari arah pill nav tujuan, isi lama keluar ke arah sebaliknya
  // halaman baru didorong masuk penuh (tanpa fade), halaman lama bergeser sepertiga lebar + meredup
  const slide = t.enter === 'tab' ? (1 - t.inP) * vw * t.dir : 0;
  const slideOut = t.exit === 'tab' ? -t.outP * vw * 0.35 * t.dir : 0;
  const blur = t.enter === 'tab' ? Math.sin(Math.PI * t.inP) * 3 : t.exit === 'tab' ? t.outP * 4 : 0;
  const contentO = t.exit === 'tab' ? 1 - 0.55 * t.outP : 1;
  const p = project(cam, f, vw, vh);
  const cur = cursor && ptAt(cursor, f);
  const press = clicks.reduce((m, c) => (f >= c && f < c + 24 ? (f - c) / 24 : m), 0);
  const chrome = dark ? '#1b1b1d' : '#F7F7F5';
  return (
    <div style={{ position: 'absolute', left: 60, top, width: vw, opacity: s, transform: `translateY(${(1 - s) * 140}px) scale(${0.94 + 0.06 * s})`, transformOrigin: 'center top' }}>
      <div style={{ borderRadius: 34, overflow: 'hidden', boxShadow: '0 50px 110px -40px rgba(0,0,0,0.42), 0 0 0 1.5px rgba(0,0,0,0.06)' }}>
        <div style={{ height: 70, background: chrome, display: 'flex', alignItems: 'center', padding: '0 28px', gap: 12 }}>
          {[0, 1, 2].map((i) => <span key={i} style={{ width: 16, height: 16, borderRadius: 8, background: dark ? '#3a3a3d' : '#D6D5D1' }} />)}
          <div style={{ flex: 1, margin: '0 60px', height: 42, borderRadius: 21, background: dark ? '#0f0f11' : '#ECEBE7', display: 'flex', alignItems: 'center', justifyContent: 'center', fontFamily: FONT, fontSize: 24, fontWeight: 500, color: dark ? '#a5a5a5' : W.mute }}>
            {url}
          </div>
        </div>
        <div style={{ position: 'relative', width: vw, height: vh, overflow: 'hidden' }}>
          <div style={{ position: 'absolute', inset: 0, background: dark ? W.night : W.canvas, opacity: contentO, transform: `translateX(${slide + slideOut}px)`, filter: blur > 0.05 ? `blur(${blur}px)` : undefined, boxShadow: slide ? '0 0 60px rgba(0,0,0,0.18)' : undefined }}>
          {layers.map((l, i) => {
            const o = i === 0 ? 1 : interpolate(f, [l.from, l.from + 12], [0, 1], clamp);
            return o > 0 ? <Img key={l.src + i} src={staticFile(l.src)} style={{ position: 'absolute', left: p.tx, top: p.ty, width: p.dw, height: p.dh, opacity: o }} /> : null;
          })}
          {overlay?.(f, p)}
          {callouts.map((c, i) => { const q = p.map(c.x, c.y); return <CalloutTag key={i} c={c} f={f} x={q.x} y={q.y} vw={vw} />; })}
          {cur && (() => { const q = p.map(cur.x, cur.y); return <Cursor x={q.x} y={q.y} press={press} dark={dark} />; })()}
          </div>
        </div>
      </div>
      {clicks.map((c) => <Sfx key={c} name="tap" at={c} volume={0.35} />)}
      {callouts.map((c, i) => <Sfx key={'c' + i} name="pop" at={c.from} volume={0.12} />)}
    </div>
  );
};

/** Bingkai HP untuk tangkapan layar web versi seluler (390×844). */
export const Phone: React.FC<{ src: string; left: number; top: number; width?: number; delay?: number; rot?: number }> = ({ src, left, top, width = 380, delay = 0, rot = 0 }) => {
  const s = useSpring(delay, 18, 100);
  const h = (width * 844) / 390;
  return (
    <div style={{ position: 'absolute', left, top, width: width + 24, height: h + 24, opacity: s, transform: `translateY(${(1 - s) * 220}px) rotate(${rot * s}deg)`, borderRadius: 64, background: '#0d0d0e', padding: 12, boxShadow: '0 50px 100px -40px rgba(0,0,0,0.5)' }}>
      <Img src={staticFile(src)} style={{ width, height: h, borderRadius: 52, display: 'block' }} />
    </div>
  );
};
