import React from 'react';
import { AbsoluteFill, Img, Sequence, interpolate, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import { Icon as BaseIcon, P, PF, ProScene, Section, tween, useAppear } from '../pro';
import { Sfx } from '../components';

/** Satu "ketukan" dalam adegan: judul, deskripsi, label tag, dan visual. dur dalam frame (60 fps). */
export type Beat = { tag: string; title: string; desc: string; dur: number; visual: React.FC; sfx?: [string, number][] };
export type SceneDef = { num: string; name: string; beats: Beat[]; foot?: string };

export const VIS_TOP = 640; // area visual 640..1340
export const VIS_H = 700;
export const SAMPLE = 'Contoh tampilan · data contoh';

const BeatFrame: React.FC<{ b: Beat }> = ({ b }) => {
  const f = useCurrentFrame();
  const { durationInFrames: d } = useVideoConfig();
  const o = interpolate(f, [0, 14, d - 12, d], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const t = tween(f, 0, 30, 24, 0);
  const V = b.visual;
  return (
    <AbsoluteFill style={{ opacity: o }}>
      <div style={{ position: 'absolute', top: 296, left: 80, width: 830, transform: `translateY(${t}px)` }}>
        <div style={{ fontSize: 60, fontWeight: 600, lineHeight: 1.1, letterSpacing: -1.4 }}>{b.title}</div>
        <div style={{ marginTop: 18, fontSize: 31, lineHeight: 1.35, color: P.dim }}>{b.desc}</div>
      </div>
      <div style={{ position: 'absolute', top: VIS_TOP, left: 80, width: 830, height: VIS_H }}><V /></div>
      {b.sfx?.map(([n, at]) => <Sfx key={n + at} name={n} at={at} volume={0.3} />)}
    </AbsoluteFill>
  );
};

/** Baris tag fitur: yang sedang tampil menyala. */
const Tags: React.FC<{ tags: string[]; active: number }> = ({ tags, active }) => (
  <div style={{ position: 'absolute', top: 1362, left: 80, width: 830, display: 'flex', flexWrap: 'wrap', gap: 10 }}>
    {tags.map((t, i) => (
      <span key={t} style={{ fontSize: 20, fontWeight: 500, padding: '6px 14px', borderRadius: 999, border: `1px solid ${i === active ? P.brandSoft : P.line2}`, color: i === active ? P.text : P.faint, background: i === active ? 'rgba(47,107,255,0.22)' : 'transparent' }}>{t}</span>
    ))}
  </div>
);

export const SceneRunner: React.FC<{ def: SceneDef }> = ({ def }) => {
  const f = useCurrentFrame();
  let at = 0;
  let active = 0;
  def.beats.forEach((b, i) => { if (f >= at) active = i; at += b.dur; });
  at = 0;
  return (
    <ProScene>
      <Section num={def.num} title={def.name} top={232} />
      {def.beats.map((b, i) => {
        const s = (
          <Sequence key={i} from={at} durationInFrames={b.dur} name={`${def.num} ${b.tag}`}><BeatFrame b={b} /></Sequence>
        );
        at += b.dur;
        return s;
      })}
      <Tags tags={def.beats.map((b) => b.tag)} active={active} />
      <div style={{ position: 'absolute', top: 1474, left: 80, fontSize: 21, color: P.faint, letterSpacing: 0.4 }}>{def.foot ?? SAMPLE}</div>
    </ProScene>
  );
};

// ---------------------------------------------------------------- Primitif visual

/** Cuplikan tangkapan layar asli di dalam bingkai ponsel; pan vertikal halus dari y0 ke y1 (0..1 dari tinggi gambar). */
export const Shot: React.FC<{ src: string; w?: number; h?: number; y0?: number; y1?: number; ratio: number; hi?: { x: number; y: number; w: number; h: number }; style?: React.CSSProperties; delay?: number }> = ({ src, w = 600, h = VIS_H, y0 = 0, y1 = 0.1, ratio, hi, style, delay = 0 }) => {
  const f = useCurrentFrame();
  const a = useAppear(delay, 30);
  const imgH = w * ratio;
  const maxShift = Math.max(0, imgH - h);
  const y = -maxShift * interpolate(f, [0, 300], [y0, y1], { extrapolateRight: 'clamp', extrapolateLeft: 'clamp' });
  return (
    <div style={{ width: w + 16, height: h + 16, borderRadius: 54, border: '8px solid #1A2030', background: '#05070C', overflow: 'hidden', position: 'relative', opacity: a, transform: `translateY(${(1 - a) * 40}px)`, boxShadow: '0 50px 90px -40px rgba(47,107,255,0.45)', ...style }}>
      <Img src={staticFile(src)} style={{ width: w, height: imgH, transform: `translateY(${y}px)`, display: 'block' }} />
      {hi && <HighlightBox hi={hi} w={w} h={h} />}
    </div>
  );
};

const HighlightBox: React.FC<{ hi: { x: number; y: number; w: number; h: number }; w: number; h: number }> = ({ hi, w, h }) => {
  const a = useAppear(40, 24);
  return <div style={{ position: 'absolute', left: hi.x * w, top: hi.y * h, width: hi.w * w, height: hi.h * h, border: `2px solid ${P.brandSoft}`, borderRadius: 18, boxShadow: '0 0 0 2000px rgba(5,9,20,0.35)', opacity: a }} />;
};

export const Center: React.FC<{ children: React.ReactNode; style?: React.CSSProperties }> = ({ children, style }) => (
  <div style={{ position: 'absolute', inset: 0, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: 22, ...style }}>{children}</div>
);

/** Bantuan ketik: potong teks sesuai frame. */
export const typed = (s: string, f: number, start: number, cps = 22) => s.slice(0, Math.max(0, Math.floor(((f - start) / 60) * cps)));

/** Kartu daftar: baris ikon + judul + detail (+ nilai kanan) yang muncul bergantian. */
export const ListCard: React.FC<{ rows: { icon: string; title: string; detail?: string; right?: string; rightColor?: string }[]; delay?: number; gap?: number; width?: number }> = ({ rows, delay = 6, gap = 16, width = 830 }) => (
  <div style={{ display: 'flex', flexDirection: 'column', gap, width }}>
    {rows.map((r, i) => <ListRow key={r.title} {...r} delay={delay + i * 16} />)}
  </div>
);

export const ListRow: React.FC<{ icon: string; title: string; detail?: string; right?: string; rightColor?: string; delay?: number; active?: boolean }> = ({ icon, title, detail, right, rightColor = P.text, delay = 0, active }) => {
  const a = useAppear(delay, 28);
  return (
    <div style={{ width: 830, boxSizing: 'border-box', display: 'flex', alignItems: 'center', gap: 22, padding: '20px 24px', borderRadius: 24, background: P.panel, border: `1px solid ${active ? P.brandSoft : P.line}`, opacity: a, transform: `translateY(${(1 - a) * 22}px)` }}>
      <IconBadge name={icon} size={68} />
      <div style={{ flex: 1, minWidth: 0 }}>
        <div style={{ fontSize: 33, fontWeight: 500 }}>{title}</div>
        {detail && <div style={{ fontSize: 24, color: P.faint, marginTop: 3 }}>{detail}</div>}
      </div>
      {right && <div style={{ fontSize: 31, fontWeight: 600, color: rightColor, whiteSpace: 'nowrap' }}>{right}</div>}
    </div>
  );
};

export const Bar: React.FC<{ pct: number; color?: string; delay?: number; h?: number }> = ({ pct, color = P.brand, delay = 10, h = 12 }) => {
  const a = useAppear(delay, 50);
  return <div style={{ height: h, borderRadius: h, background: 'rgba(255,255,255,0.08)', overflow: 'hidden' }}><div style={{ width: `${pct * a}%`, height: '100%', borderRadius: h, background: color }} /></div>;
};

export const Pill: React.FC<{ children: React.ReactNode; color?: string; delay?: number }> = ({ children, color = P.brandSoft, delay = 0 }) => {
  const a = useAppear(delay, 24);
  return <span style={{ display: 'inline-block', fontSize: 24, fontWeight: 600, padding: '8px 18px', borderRadius: 999, border: `1px solid ${color}`, color, opacity: a }}>{children}</span>;
};

export const Card: React.FC<{ children: React.ReactNode; style?: React.CSSProperties; delay?: number }> = ({ children, style, delay = 0 }) => {
  const a = useAppear(delay, 30);
  return <div style={{ background: P.panel, border: `1px solid ${P.line}`, borderRadius: 28, padding: 30, opacity: a, transform: `translateY(${(1 - a) * 24}px)`, ...style }}>{children}</div>;
};

export const Label: React.FC<{ children: React.ReactNode }> = ({ children }) => <div style={{ fontSize: 22, color: P.faint, letterSpacing: 1.5, textTransform: 'uppercase' }}>{children}</div>;

const EXTRA: Record<string, React.ReactNode> = {
  mic: <><rect x="9" y="3" width="6" height="11" rx="3" /><path d="M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21" /></>,
  edit: <><path d="M4 20l1-4L16.5 4.5a2 2 0 0 1 3 3L8 19z" /><path d="M14.5 6.5l3 3" /></>,
  trash: <><path d="M4.5 7h15M9.5 7V4.5h5V7" /><path d="M6.5 7l1 13h9l1-13M10 11v6M14 11v6" /></>,
  heart: <path d="M12 20s-7.5-4.6-7.5-10A4.2 4.2 0 0 1 12 7.4 4.2 4.2 0 0 1 19.5 10c0 5.4-7.5 10-7.5 10z" />,
  users: <><circle cx="9" cy="9" r="3.2" /><path d="M3 20c.5-3.4 3-5 6-5s5.5 1.6 6 5" /><circle cx="17" cy="9.5" r="2.4" /><path d="M16.5 14.5c2.5 0 4.3 1.3 4.7 4.5" /></>,
  cart: <><path d="M3 4h2.5l2 11h10l2-8H7" /><circle cx="9" cy="19" r="1.4" /><circle cx="17" cy="19" r="1.4" /></>,
  card: <><rect x="4" y="3.5" width="16" height="17" rx="3" /><path d="M8 9h8M8 13h5" /></>,
  qr: <><rect x="4" y="4" width="6" height="6" rx="1" /><rect x="14" y="4" width="6" height="6" rx="1" /><rect x="4" y="14" width="6" height="6" rx="1" /><path d="M14 14h3v3M20 14v6h-3M14 20h.01" /></>,
  eye: <><path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z" /><circle cx="12" cy="12" r="3" /></>,
  mail: <><rect x="3" y="5.5" width="18" height="13" rx="2.5" /><path d="M3.5 7.5l8.5 6 8.5-6" /></>,
  globe: <><circle cx="12" cy="12" r="8.5" /><path d="M3.5 12h17M12 3.5c2.5 2.6 3.5 5.5 3.5 8.5s-1 5.9-3.5 8.5c-2.5-2.6-3.5-5.5-3.5-8.5s1-5.9 3.5-8.5z" /></>,
  calendar: <><rect x="4" y="5.5" width="16" height="14.5" rx="2.5" /><path d="M4 10h16M8.5 3.5v4M15.5 3.5v4" /></>,
  swap: <><path d="M4 8h14M14.5 4.5L18 8l-3.5 3.5M20 16H6M9.5 12.5L6 16l3.5 3.5" /></>,
  pie: <><path d="M12 3.5v8.5h8.5A8.5 8.5 0 0 0 12 3.5z" /><path d="M10.5 5A8.5 8.5 0 1 0 19 13.5" /></>,
  list: <><path d="M8 6.5h12M8 12h12M8 17.5h12" /><circle cx="4.5" cy="6.5" r=".8" /><circle cx="4.5" cy="12" r=".8" /><circle cx="4.5" cy="17.5" r=".8" /></>,
  download: <><path d="M12 4v11M7.5 11l4.5 4.5 4.5-4.5M5 20h14" /></>,
  tag: <><path d="M3.5 12.5V4.5h8l9 9-8 8z" /><circle cx="8" cy="9" r="1.2" /></>,
  clock: <><circle cx="12" cy="12" r="8.5" /><path d="M12 7v5l3.5 2" /></>,
  split: <><path d="M12 4v6M12 10L6 20M12 10l6 10" /></>,
  flag: <><path d="M5 21V4M5 5h12l-2 4 2 4H5" /></>,
  link: <><path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1" /><path d="M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1" /></>,
};
export const Icon: React.FC<{ name: string; size?: number; color?: string; stroke?: number }> = ({ name, size = 40, color = P.text, stroke = 1.7 }) =>
  EXTRA[name] ? <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke={color} strokeWidth={stroke} strokeLinecap="round" strokeLinejoin="round">{EXTRA[name]}</svg> : <BaseIcon name={name} size={size} color={color} stroke={stroke} />;

export const IconBadge: React.FC<{ name: string; size?: number; color?: string }> = ({ name, size = 76, color = P.brandSoft }) => (
  <div style={{ width: size, height: size, borderRadius: size * 0.3, border: `1px solid ${P.line2}`, background: 'rgba(47,107,255,0.08)', display: 'grid', placeItems: 'center', flex: 'none' }}>
    <Icon name={name} size={size * 0.5} color={color} />
  </div>
);

export { P, PF, useAppear, tween };
