import React, { createContext, useContext } from 'react';
import { AbsoluteFill, Audio, Img, Sequence, interpolate, random, spring, staticFile, useCurrentFrame } from 'remotion';
import '../Promo'; // memuat font Inter (efek samping) agar sama dengan komposisi lain
import { FONT } from '../theme';
import { Cursor, clamp, tween } from '../web/kit';
import vo from './vo-manifest.json';
import { FLOWERS, MASCOTS, RAINBOW, THEMES as CTHEMES } from '../../../web/src/data/themes.gen';

/**
 * Promo TikTok ±30 dtk bergaya motion graphic After Effects (UI-centric, potongan cepat).
 * Ritme mengikuti referensi gaya dari pengguna (hanya pacing & jenis transisi, tanpa aset referensi).
 * Semua potongan adegan dikunci ke ketukan music/tiktok-bed.mp3 (104 BPM, ketukan pertama 0,23 dtk).
 * Musik & SFX khusus komposisi ini dibuat dengan tools/make_tiktok_audio.py (ElevenLabs Sound Effects).
 *
 * Waktu animasi di dalam adegan ditulis dalam "frame lokal" lalu diperlambat SLOW kali:
 * useF(), useSpring() dan Sfx di file ini sudah memakai skala itu. Durasi Sequence = frame asli.
 * VO: tiktok-vo-script.json → public/vo-tiktok (python3 tools/make_vo.py tiktok).
 */
const SLOW = 1.5;
const useF = () => useCurrentFrame() / SLOW;
const useSpring = (delay = 0, damping = 18, stiffness = 110) => spring({ frame: useF() - delay, fps: 60, config: { damping, stiffness, mass: 0.9 } });
/** Salinan adegan untuk efek glitch harus bisu agar SFX tidak terdengar berlipat. */
const Mute = createContext(false);
const SFX_ALIAS: Record<string, string> = { ding: 'chime', notif: 'pop', toggle: 'tap' };
// impact & whoosh hasil generate jauh lebih keras dari klik/pop; disamakan kira-kira
const SFX_GAIN: Record<string, number> = { impact: 0.35, whoosh: 0.6, whip: 0.6, swoosh: 0.6, riser: 0.6 };
/** at = frame lokal (dikali SLOW), kecuali raw = frame asli. */
const Sfx: React.FC<{ name: string; at: number; volume?: number; raw?: boolean }> = ({ name, at, volume = 0.6, raw }) => {
  const n = SFX_ALIAS[name] ?? name;
  if (useContext(Mute)) return null;
  return (
    <Sequence from={raw ? at : Math.round(at * SLOW)} durationInFrames={150} layout="none">
      <Audio src={staticFile(`sfx-tiktok/${n}.mp3`)} volume={volume * (SFX_GAIN[n] ?? 1)} />
    </Sequence>
  );
};
const BEAT0 = 14; // frame ketukan pertama (60 fps)
const BEAT = 34.615; // frame per ketukan (104 BPM)
const b = (n: number) => (n === 0 ? 0 : Math.round(BEAT0 + n * BEAT));

const NAVY = 'radial-gradient(120% 80% at 50% 45%, #13286b 0%, #0a1438 45%, #04060f 100%)';
const ORANGE = '#FF8A1F';
const pop = (s: number) => ({ opacity: Math.min(1, s * 1.4), transform: `scale(${0.6 + 0.4 * s})` });
const rise = (s: number, d = 50) => ({ opacity: Math.min(1, s * 1.3), transform: `translateY(${(1 - s) * d}px)`, filter: s < 0.98 ? `blur(${(1 - s) * 10}px)` : undefined });
const center: React.CSSProperties = { position: 'absolute', left: 0, right: 0, display: 'flex', justifyContent: 'center', alignItems: 'center' };

/** Kata-kata muncul bertahap (blur + naik), gaya kinetic typography. */
const Words: React.FC<{ text: string; at: number; step?: number; style?: React.CSSProperties }> = ({ text, at, step = 4, style }) => {
  const f = useF();
  return (
    <span style={style}>
      {text.split(' ').map((w, i) => {
        const s = tween(f, at + i * step, at + i * step + 14, 0, 1);
        return <span key={i} style={{ display: 'inline-block', marginRight: '0.26em', ...rise(s, 40) }}>{w}</span>;
      })}
    </span>
  );
};

/** Teks diketik huruf demi huruf, dengan caret berkedip. */
const typed = (f: number, text: string, at: number, per: number) => text.slice(0, Math.max(0, Math.min(text.length, Math.floor((f - at) / per) + 1)));
const Caret: React.FC<{ color?: string; h?: number }> = ({ color = '#111', h = 54 }) => {
  const f = useF();
  return <span style={{ display: 'inline-block', width: 4, height: h, marginLeft: 6, background: color, opacity: Math.floor(f / 16) % 2 ? 0 : 1, verticalAlign: 'middle' }} />;
};
const KeySfx: React.FC<{ text: string; at: number; per: number }> = ({ text, at, per }) => (
  <>{text.split('').map((ch, i) => (ch === ' ' ? null : <Sfx key={i} name="key" at={at + i * per} volume={0.45} />))}</>
);

/** Text animator per huruf: tiap huruf naik + blur + membesar, bergiliran. */
const Letters: React.FC<{ text: string; at: number; step?: number; style?: React.CSSProperties }> = ({ text, at, step = 1.2, style }) => {
  const f = useF();
  return (
    <span style={{ display: 'inline-block', whiteSpace: 'pre', ...style }}>
      {[...text].map((ch, i) => {
        const s = tween(f, at + i * step, at + i * step + 12, 0, 1);
        return <span key={i} style={{ display: 'inline-block', opacity: Math.min(1, s * 1.5), transform: `translateY(${(1 - s) * 0.55}em) scale(${0.8 + 0.2 * s})`, filter: s < 0.98 ? `blur(${(1 - s) * 9}px)` : undefined }}>{ch}</span>;
      })}
    </span>
  );
};

/** Partikel bokeh melayang naik (posisi deterministik dari random(seed)). */
const Bokeh: React.FC<{ seed: string; color?: string; n?: number }> = ({ seed, color = 'rgba(150,175,255,0.9)', n = 22 }) => {
  const f = useF();
  return (
    <AbsoluteFill style={{ pointerEvents: 'none' }}>
      {Array.from({ length: n }).map((_, i) => {
        const r = (k: string) => random(`${seed}-${i}-${k}`);
        const size = 10 + r('s') * 50;
        const y = (((r('y') * 2240 - f * (0.6 + r('v') * 1.6)) % 2240) + 2240) % 2240 - 160;
        const x = r('x') * 1080 + Math.sin(f / 40 + i) * 22;
        return <div key={i} style={{ position: 'absolute', left: x, top: y, width: size, height: size, borderRadius: '50%', background: `radial-gradient(circle, ${color} 0%, transparent 70%)`, opacity: 0.15 + r('o') * 0.4, filter: size > 38 ? 'blur(3px)' : undefined }} />;
      })}
    </AbsoluteFill>
  );
};

/** Sapuan lens flare horizontal (blend screen) untuk momen reveal. */
const Flare: React.FC<{ at: number; y: number; dur?: number; rgb?: string }> = ({ at, y, dur = 34, rgb = '255,236,200' }) => {
  const f = useF();
  const p = (f - at) / dur;
  if (p < 0 || p > 1) return null;
  const x = -300 + p * 1680;
  return (
    <AbsoluteFill style={{ pointerEvents: 'none', mixBlendMode: 'screen', opacity: Math.sin(Math.PI * p) }}>
      <div style={{ position: 'absolute', left: x - 500, top: y - 500, width: 1000, height: 1000, borderRadius: '50%', background: `radial-gradient(circle, rgba(${rgb},0.95) 0%, rgba(${rgb},0.3) 16%, transparent 55%)` }} />
      <div style={{ position: 'absolute', left: 0, right: 0, top: y - 6, height: 12, background: `linear-gradient(90deg, transparent, rgba(${rgb},0.9) ${p * 100}%, transparent)`, filter: 'blur(3px)' }} />
      <div style={{ position: 'absolute', left: x - 160, top: -240, width: 320, height: 2400, background: `linear-gradient(90deg, transparent, rgba(${rgb},0.3), transparent)`, transform: 'rotate(18deg)' }} />
      {[0.4, 0.7, 1.25].map((k, i) => (
        <div key={i} style={{ position: 'absolute', left: 540 + (540 - x) * k - 40, top: y + (960 - y) * k * 0.6 - 40, width: 80 - i * 20, height: 80 - i * 20, borderRadius: '50%', border: `2px solid rgba(${rgb},0.45)`, background: `rgba(${rgb},0.12)` }} />
      ))}
    </AbsoluteFill>
  );
};

/** Kilau bintang 4 sudut yang muncul acak di sekitar (cx, cy). */
const Sparkles: React.FC<{ at: number; cx: number; cy: number; n?: number; spread?: number; seed?: string }> = ({ at, cx, cy, n = 14, spread = 420, seed = 'sp' }) => {
  const f = useF();
  return (
    <>
      {Array.from({ length: n }).map((_, i) => {
        const r = (k: string) => random(`${seed}-${i}-${k}`);
        const p = (f - (at + r('t') * 30)) / 22;
        if (p < 0 || p > 1) return null;
        const k = Math.sin(Math.PI * p);
        const size = 40 + r('s') * 56;
        return (
          <svg key={i} width={size} height={size} viewBox="0 0 24 24" style={{ position: 'absolute', left: cx + (r('x') - 0.5) * spread * 2 - size / 2, top: cy + (r('y') - 0.5) * spread * 0.7 - size / 2, transform: `scale(${k}) rotate(${p * 90}deg)`, opacity: k, filter: 'drop-shadow(0 0 6px rgba(255,255,255,1)) drop-shadow(0 0 18px rgba(255,214,120,0.9))' }}>
            <path d="M12 0c.8 6.4 4.8 10.8 12 12-7.2 1.2-11.2 5.6-12 12-.8-6.4-4.8-10.8-12-12 7.2-1.2 11.2-5.6 12-12z" fill="#FFF8DC" />
          </svg>
        );
      })}
    </>
  );
};

/** Kilau cahaya (light leak) yang bergerak pelan, blend screen. */
const Leak: React.FC<{ color: string; x0: number; x1: number; y: number; size?: number; o?: number; dur?: number }> = ({ color, x0, x1, y, size = 900, o = 0.55, dur = 200 }) => {
  const f = useF();
  const x = interpolate(f, [0, dur], [x0, x1], clamp);
  return <div style={{ position: 'absolute', left: x - size / 2, top: y - size / 2, width: size, height: size, borderRadius: '50%', background: `radial-gradient(circle, ${color} 0%, transparent 65%)`, opacity: o, mixBlendMode: 'screen' }} />;
};

const Logo: React.FC<{ size: number; at: number; glow?: string }> = ({ size, at, glow = 'rgba(80,120,255,0.55)' }) => {
  const f = useF();
  const s = useSpring(at, 9, 140);
  const shine = tween(f, at + 14, at + 34, -1, 1); // kilau diagonal melintas logo
  return (
    <div style={{ position: 'relative', width: size, height: size, borderRadius: size * 0.24, overflow: 'hidden', opacity: Math.min(1, s * 2), transform: `scale(${s}) rotate(${(1 - s) * -14}deg)`, boxShadow: `0 30px 90px -10px ${glow}, 0 0 0 ${interpolate(f - at, [0, 30], [0, 26], clamp)}px rgba(255,255,255,${interpolate(f - at, [0, 30], [0.35, 0], clamp)})` }}>
      <Img src={staticFile('logo.png')} style={{ width: size, height: size, display: 'block' }} />
      <div style={{ position: 'absolute', top: -size, left: shine * size * 1.4 - size * 0.3, width: size * 0.45, height: size * 3, background: 'linear-gradient(90deg, transparent, rgba(255,255,255,0.75), transparent)', transform: 'rotate(25deg)' }} />
    </div>
  );
};

const Chip: React.FC<{ label: string; color: string; at: number; dark?: boolean }> = ({ label, color, at, dark }) => {
  const s = useSpring(at, 11, 160);
  return (
    <div style={{ display: 'inline-flex', alignItems: 'center', gap: 14, padding: '16px 30px', borderRadius: 999, background: dark ? 'rgba(255,255,255,0.08)' : '#fff', border: `2px solid ${color}55`, color: dark ? '#fff' : '#1b1d24', fontSize: 34, fontWeight: 700, boxShadow: dark ? 'none' : '0 14px 30px -18px rgba(20,30,80,0.4)', ...pop(s) }}>
      <span style={{ width: 16, height: 16, borderRadius: 8, background: color }} />
      {label}
    </div>
  );
};

/** Bingkai HP sederhana untuk tangkapan layar aplikasi (rasio tangkapan layar dipertahankan). */
const Shot: React.FC<{ src: string; w: number; ratio: number; style?: React.CSSProperties; radius?: number }> = ({ src, w, ratio, style, radius = 44 }) => (
  <div style={{ position: 'absolute', width: w + 16, padding: 8, borderRadius: radius + 8, background: '#0c0d10', boxShadow: '0 50px 90px -30px rgba(0,0,0,0.55)', ...style }}>
    <Img src={staticFile(src)} style={{ width: w, height: w * ratio, borderRadius: radius, display: 'block', objectFit: 'cover', objectPosition: 'top' }} />
  </div>
);

// ───────────────────────── Adegan ─────────────────────────

/** 1 · Hook: dua titik berkedip ("mata") lalu headline dengan kata ber-pill. */
const Hook: React.FC = () => {
  const f = useF();
  const blink = (a: number) => interpolate(f, [a, a + 4, a + 8], [1, 0.1, 1], clamp);
  const eyes = Math.min(blink(8), blink(26));
  const eyesOut = tween(f, 34, 46, 0, 1);
  const pill = tween(f, 62, 82, 0, 1);
  const word = tween(f, 72, 88, 0, 1);
  const strike = tween(f, 108, 124, 0, 1);
  return (
    <AbsoluteFill style={{ background: '#000', transform: `scale(${1 + f * 0.0006})` }}>
      <Bokeh seed="hook" color="rgba(90,120,255,0.9)" n={16} />
      <div style={{ position: 'absolute', left: -200, right: -200, bottom: -500, height: 1100, background: 'radial-gradient(closest-side, rgba(40,60,255,0.55), transparent)', opacity: tween(f, 20, 80, 0.2, 1) }} />
      {[-1, 1].map((d) => (
        <div key={d} style={{ position: 'absolute', left: 540 + d * 46 - 13, top: 860 - eyesOut * 80, width: 26, height: 26, borderRadius: 13, background: d === 1 && eyesOut > 0 ? '#3d6bff' : '#fff', transform: `scaleY(${eyes}) scale(${1 - eyesOut * 0.5})`, opacity: 1 - tween(f, 48, 58, 0, 1) }} />
      ))}
      <div style={{ ...center, top: 760, flexDirection: 'column', color: '#fff', textAlign: 'center' }}>
        <Words text="Masih nyatat keuangan" at={36} style={{ fontSize: 76, fontWeight: 700, letterSpacing: -1.5 }} />
        <div style={{ marginTop: 18, display: 'flex', alignItems: 'center', gap: 26, fontSize: 128, fontWeight: 900, letterSpacing: -4 }}>
          <span style={rise(tween(f, 52, 66, 0, 1))}>di</span>
          <span style={{ position: 'relative', display: 'inline-block', padding: '6px 44px 18px', borderRadius: 90, border: '6px solid #fff', clipPath: `inset(0 ${(1 - pill) * 100}% 0 0 round 90px)`, background: 'rgba(61,107,255,0.25)', boxShadow: '0 0 60px rgba(61,107,255,0.6)' }}>
            <span style={{ display: 'inline-block', opacity: word, transform: `translateY(${(1 - word) * 40}px)` }}>catatan?</span>
            <span style={{ position: 'absolute', left: 30, right: 30, top: '55%', height: 10, borderRadius: 5, background: '#ff4d5e', transform: `scaleX(${strike})`, transformOrigin: 'left' }} />
          </span>
        </div>
        <div style={{ marginTop: 44, fontSize: 46, fontWeight: 600, color: 'rgba(255,255,255,0.75)', ...rise(tween(f, 112, 128, 0, 1)) }}>Gaji habis tanpa jejak.</div>
      </div>
      <Sfx name="pop" at={8} volume={0.18} />
      <Sfx name="pop" at={26} volume={0.18} />
      <Sfx name="whoosh" at={60} volume={0.22} />
      <Sfx name="tap" at={110} volume={0.4} />
    </AbsoluteFill>
  );
};

const LightBg: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const f = useF();
  return (
    <AbsoluteFill style={{ background: '#EEF1F8' }}>
      <div style={{ position: 'absolute', left: 140 + Math.sin(f / 50) * 60, top: 560, width: 800, height: 800, borderRadius: '50%', background: 'radial-gradient(closest-side, rgba(110,150,255,0.45), transparent)', filter: 'blur(20px)' }} />
      {children}
    </AbsoluteFill>
  );
};

/** 2 · Kolom pencarian, nama produk diketik. */
const Search: React.FC<{ dur: number }> = ({ dur }) => {
  const f = useF();
  const s = useSpring(0, 14, 140);
  const NAME = 'DRACK Wallet';
  const t = typed(f, NAME, 20, 5);
  const zoom = tween(f, dur - 22, dur, 0, 1);
  return (
    <LightBg>
      <AbsoluteFill style={{ transform: `scale(${1 + f * 0.0009 + zoom * 1.6})`, filter: zoom > 0 ? `blur(${zoom * 14}px)` : undefined, opacity: 1 - zoom * 0.6 }}>
        <div style={{ ...center, top: 900, gap: 22, opacity: s, transform: `translateY(${(1 - s) * 160}px) scale(${0.7 + 0.3 * s})` }}>
          <div style={{ width: 92, height: 92, borderRadius: 46, background: '#fff', boxShadow: '0 14px 30px -16px rgba(20,30,80,0.35)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 44, color: '#555', fontWeight: 700 }}>‹</div>
          <div style={{ width: 760, height: 120, borderRadius: 60, background: '#fff', boxShadow: '0 30px 60px -30px rgba(20,30,80,0.45)', display: 'flex', alignItems: 'center', padding: '0 40px', gap: 24, fontSize: 52, fontWeight: 600, color: '#111' }}>
            <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="#888" strokeWidth="2.6" strokeLinecap="round"><circle cx="10.5" cy="10.5" r="6.5" /><path d="M15.5 15.5 L21 21" /></svg>
            {f < 20 ? <span style={{ color: '#9a9ca5', fontWeight: 500 }}>Cari aplikasi…</span> : <span>{t}</span>}
            <Caret />
          </div>
          <div style={{ width: 92, height: 92, borderRadius: 46, background: '#fff', boxShadow: '0 14px 30px -16px rgba(20,30,80,0.35)' }} />
        </div>
        {f > 82 && <Cursor x={tween(f, 82, 100, 860, 700)} y={tween(f, 82, 100, 1200, 985)} press={f > 104 && f < 128 ? (f - 104) / 24 : 0} />}
      </AbsoluteFill>
      <KeySfx text={NAME} at={20} per={5} />
      <Sfx name="whoosh" at={2} volume={0.2} />
      <Sfx name="tap" at={104} volume={0.4} />
    </LightBg>
  );
};

/** 3 · Logo pop + nama + chip. */
const Brand: React.FC<{ dur: number }> = ({ dur }) => {
  const f = useF();
  const up = tween(f, dur - 20, dur, 0, 1);
  return (
    <LightBg>
      <div style={{ ...center, top: 640, flexDirection: 'column', transform: `translateY(${-up * 120}px) scale(${1.15 - 0.15 * tween(f, 0, 60, 0, 1)})` }}>
        <Logo size={260} at={0} />
        <div style={{ marginTop: 52, fontSize: 112, fontWeight: 900, letterSpacing: -4, color: '#111' }}><Letters text="DRACK Wallet" at={8} /></div>
        <div style={{ marginTop: 10, fontSize: 40, fontWeight: 500, color: '#5d6170', ...rise(tween(f, 18, 34, 0, 1)) }}>Keuangan pribadi, rapi tiap hari</div>
        <div style={{ marginTop: 50, display: 'flex', gap: 20 }}>
          <Chip label="Catat" color="#3d6bff" at={30} />
          <Chip label="Aset" color="#f59e0b" at={36} />
          <Chip label="Klepon AI" color="#a855f7" at={42} />
        </div>
      </div>
      <Sfx name="pop" at={0} volume={0.5} />
      {[30, 36, 42].map((a) => <Sfx key={a} name="pop" at={a} volume={0.16} />)}
    </LightBg>
  );
};

/** 4 · "Di balik layar": kartu tangkapan layar asli dalam kipas, kursor hover. */
const Behind: React.FC = () => {
  const f = useF();
  const hover = tween(f, 80, 100, 0, 1);
  const cards = [
    { src: 'shots-inst/a-beranda.webp', label: 'Ringkasan', rot: -9, x: -270 },
    { src: 'shots-inst/a-aset.webp', label: 'Rekening & Aset', rot: 0, x: 0 },
    { src: 'shots-inst/p-1-kas-bersama.webp', label: 'Ruang Pasangan', rot: 9, x: 270 },
  ];
  return (
    <LightBg>
      <div style={{ ...center, top: 300, fontSize: 92, fontWeight: 900, letterSpacing: -3, color: '#111' }}><Letters text="Di balik layar" at={2} /></div>
      <AbsoluteFill style={{ perspective: 1500 }}>
      {cards.map((c, i) => {
        const s = useSpring(6 + i * 14, 15, 120);
        const mid = i === 1;
        const spread = 1 + hover * 0.08;
        return (
          <div key={i} style={{ position: 'absolute', left: 540 - 170 + c.x * spread * s, top: 640, width: 340, zIndex: mid ? 3 : 1, opacity: Math.min(1, s * 1.5), transform: `translateY(${(1 - s) * 900 + (mid ? -hover * 50 : 30)}px) rotate(${c.rot * s * spread}deg) rotateY(${-c.rot * 1.6 + Math.sin(f / 26 + i * 1.7) * 5}deg) rotateX(${8 - hover * 6 + Math.cos(f / 31 + i) * 3}deg) scale(${mid ? 1 + hover * 0.08 : 0.92})`, transformOrigin: '50% 100%', filter: `drop-shadow(${-c.rot * 2}px 40px 30px rgba(20,30,80,${mid ? 0.3 : 0.22}))` }}>
            <div style={{ borderRadius: 40, overflow: 'hidden', background: '#fff', boxShadow: mid && hover > 0 ? '0 50px 90px -30px rgba(40,60,200,0.55)' : '0 40px 80px -30px rgba(0,0,0,0.45)' }}>
              <Img src={staticFile(c.src)} style={{ width: 340, height: 600, objectFit: 'cover', objectPosition: 'top', display: 'block' }} />
              <div style={{ padding: '22px 26px', fontSize: 30, fontWeight: 800, color: '#111', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                {c.label}
                <span style={{ width: 44, height: 44, borderRadius: 12, background: '#111', color: '#fff', fontSize: 26, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>›</span>
              </div>
            </div>
          </div>
        );
      })}
      </AbsoluteFill>
      {f > 50 && <Cursor x={tween(f, 50, 90, 900, 600)} y={tween(f, 50, 90, 1650, 1200)} press={f > 94 && f < 118 ? (f - 94) / 24 : 0} />}
      <Sfx name="whoosh" at={4} volume={0.2} />
      <Sfx name="tap" at={94} volume={0.4} />
    </LightBg>
  );
};

/** 5 · Biru gelap: total aset + harga live, kartu terbang masuk, keluar dengan iris wipe. */
const Assets: React.FC<{ dur: number }> = ({ dur }) => {
  const f = useF();
  const iris = tween(f, dur - 18, dur, 0, 1);
  const fly = (at: number) => useSpring(at, 16, 90);
  const a = fly(16), w = fly(24), m = fly(32);
  const drift = f * 0.08;
  return (
    <AbsoluteFill>
      <AbsoluteFill style={{ background: NAVY, clipPath: iris > 0 ? `circle(${(1 - iris) * 1150}px at 50% 50%)` : undefined, transform: `scale(${1 + iris * 0.08})` }}>
        <Leak color="rgba(90,110,255,0.9)" x0={100} x1={900} y={420} size={1100} o={0.4} dur={dur} />
        <Bokeh seed="assets" n={18} />
        <div style={{ position: 'absolute', top: 210, left: 0, right: 0, textAlign: 'center', color: '#fff' }}>
          <Words text="Total aset, harga" at={0} style={{ fontSize: 88, fontWeight: 900, letterSpacing: -3 }} />
          <span style={{ fontSize: 88, fontWeight: 900, letterSpacing: -3, background: 'linear-gradient(90deg,#5eead4,#818cf8,#e879f9)', WebkitBackgroundClip: 'text', color: 'transparent', display: 'inline-block', ...rise(tween(f, 12, 28, 0, 1)) }}>live</span>
        </div>
        <div style={{ ...center, top: 360, gap: 14, flexWrap: 'wrap', padding: '0 60px' }}>
          {['Kripto', 'Saham', 'ETF', 'Emas digital'].map((l, i) => <Chip key={l} label={l} color={['#f7931a', '#22c55e', '#38bdf8', '#facc15'][i]} at={22 + i * 5} dark />)}
        </div>
        <div style={{ position: 'absolute', inset: 0, perspective: 1600 }}>
          <div style={{ position: 'absolute', left: 60, top: 640, width: 960, borderRadius: 30, overflow: 'hidden', boxShadow: '0 60px 120px -30px rgba(0,0,0,0.8), 0 0 0 2px rgba(255,255,255,0.08)', opacity: w, transform: `translateY(${(1 - w) * 500}px) rotateX(${(1 - w) * 40 + 8}deg) rotateY(${-6 + Math.sin(drift / 6) * 2}deg)` }}>
            <div style={{ height: 50, background: '#1b1b1d', display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#9a9aa2', fontSize: 22, fontWeight: 600 }}>drack.site</div>
            <Img src={staticFile('web-reel/d-home.webp')} style={{ width: 960, height: 600, display: 'block' }} />
          </div>
          <Shot src="shots-inst/a-aset.webp" w={300} ratio={1350 / 624} style={{ left: 40, top: 1040, opacity: a, transform: `translateX(${(1 - a) * -600}px) rotate(${-8 * a}deg)` }} />
          <Shot src="web-reel/m-home.webp" w={320} ratio={1688 / 780} style={{ left: 700, top: 1000, opacity: m, transform: `translateX(${(1 - m) * 600}px) rotate(${7 * m}deg)` }} />
        </div>
        <div style={{ ...center, top: 1700, ...rise(tween(f, 50, 66, 0, 1)) }}>
          <div style={{ padding: '18px 36px', borderRadius: 999, background: 'rgba(10,15,40,0.75)', border: '2px solid rgba(255,255,255,0.14)', color: '#fff', fontSize: 36, fontWeight: 700 }}>Web drack.site sinkron dengan HP</div>
        </div>
      </AbsoluteFill>
      <Sfx name="impact" at={0} volume={0.3} />
      <Sfx name="whoosh" at={18} volume={0.18} />
      <Sfx name="whoosh" at={30} volume={0.14} />
      <Sfx name="swoosh" at={dur - 18} volume={0.4} />
    </AbsoluteFill>
  );
};

/** 5b · Catat kripto & investasi: tiru modal "Tambah Aset" di web (Holdings.tsx), lalu daftar aset + total. */
const COINS: [string, string][] = [['BTC', 'Bitcoin'], ['ETH', 'Ethereum'], ['SOL', 'Solana'], ['HYPE', 'Hyperliquid']];
// Harga contoh (mode demo); di aplikasi berasal dari harga live
const BTC_PRICE = 1_560_000_000, BTC_AVG = 1_400_000_000, QTY = '0,0025';
const rpFmt = (n: number) => 'Rp ' + Math.round(n).toLocaleString('id-ID');
const Field: React.FC<{ label: string; children: React.ReactNode; focus?: boolean; style?: React.CSSProperties }> = ({ label, children, focus, style }) => (
  <div style={{ marginTop: 26, ...style }}>
    <div style={{ fontSize: 26, fontWeight: 600, color: 'rgba(255,255,255,0.55)' }}>{label}</div>
    <div style={{ marginTop: 10, padding: '18px 26px', borderRadius: 22, background: 'rgba(255,255,255,0.06)', border: `2.5px solid ${focus ? '#6f8fff' : 'rgba(255,255,255,0.1)'}`, fontSize: 44, fontWeight: 800 }}>{children}</div>
  </div>
);
const Crypto: React.FC<{ dur: number }> = ({ dur }) => {
  const f = useF();
  const modal = useSpring(4, 16, 120);
  const out = tween(f, 272, 296, 0, 1);
  const picked = f >= 44;
  const qty = typed(f, QTY, 70, 5);
  const value = f >= 104 ? tween(f, 104, 140, 0, 2.5 * BTC_PRICE / 1000) : 0; // 0,0025 × harga
  const avg = typed(f, BTC_AVG.toLocaleString('id-ID'), 150, 2);
  const pnl = useSpring(212, 11, 150);
  // hook dipanggil di atas (bukan di dalam blok kondisional) agar urutannya tetap tiap frame
  const coinS = COINS.map((_, k) => useSpring(10 + k * 5, 12, 160));
  const rowS = [0, 1, 2, 3].map((k) => useSpring(282 + k * 14, 15, 130));
  const rows = [
    { sym: 'BTC', img: 'crypto/btc.svg', kind: 'Kripto', color: '#B45309', sub: '0,0025 BTC', v: 3_900_000, chg: '+11,4%' },
    { sym: 'BBCA.JK', kind: 'Saham', color: '#047857', sub: 'Bank Central Asia', v: 2_150_000, chg: '+3,2%' },
    { sym: 'VOO', kind: 'ETF', color: '#1D4ED8', sub: 'Vanguard S&P 500', v: 4_600_000, chg: '+6,8%' },
    { sym: 'XAU', kind: 'Emas', color: '#C9A227', sub: 'Emas · 5 gram', v: 9_750_000, chg: '+4,1%' },
  ];
  const total = tween(f, 352, 392, 23_578_000, 27_478_000);
  const cur: [number, number, number][] = [[20, 900, 1500], [36, 250, 800], [56, 250, 800], [66, 600, 1080], [200, 600, 1080]];
  let cx = cur[0][1], cy = cur[0][2];
  for (let k = 0; k < cur.length - 1; k++) { const [fa, xa, ya] = cur[k], [fb, xb, yb] = cur[k + 1]; if (f >= fa) { cx = tween(f, fa, fb, xa, xb); cy = tween(f, fa, fb, ya, yb); } }
  const press = [40, 66].reduce((m, c) => (f >= c && f < c + 24 ? (f - c) / 24 : m), 0);
  return (
    <AbsoluteFill style={{ background: NAVY }}>
      <Bokeh seed="crypto" color="rgba(255,190,90,0.85)" n={18} />
      <Leak color="rgba(255,150,40,0.6)" x0={900} x1={200} y={500} size={1100} o={0.3} dur={dur} />
      <div style={{ position: 'absolute', top: 170, left: 0, right: 0, textAlign: 'center', color: '#fff', fontSize: 80, fontWeight: 900, letterSpacing: -2.5, lineHeight: 1.05 }}>
        <Letters text="Catat kripto" at={0} /><br />
        <span style={{ color: ORANGE }}><Letters text="& investasi" at={8} /></span>
      </div>
      {out < 1 && (
        <div style={{ position: 'absolute', left: 70, top: 500, width: 940, borderRadius: 44, padding: '40px 46px', background: 'rgba(16,20,40,0.94)', border: '2px solid rgba(255,255,255,0.1)', boxShadow: '0 60px 120px -30px rgba(0,0,0,0.8)', color: '#fff', opacity: modal * (1 - out), transform: `translateY(${(1 - modal) * 300 - out * 260}px) scale(${(0.9 + 0.1 * modal - out * 0.08) * 1.06})`, transformOrigin: '50% 0' }}>
          <div style={{ fontSize: 46, fontWeight: 800 }}>Tambah Aset</div>
          <div style={{ marginTop: 6, fontSize: 26, color: 'rgba(255,255,255,0.55)' }}>Kripto, ETF, atau saham. Harga diperbarui otomatis.</div>
          <div style={{ marginTop: 24, display: 'flex', gap: 8, padding: 7, borderRadius: 999, background: 'rgba(255,255,255,0.06)' }}>
            {['Kripto', 'ETF', 'Saham', 'Emas'].map((t, k) => <div key={t} style={{ flex: 1, textAlign: 'center', padding: '13px 0', borderRadius: 999, fontSize: 28, fontWeight: 700, background: k === 0 ? '#fff' : 'transparent', color: k === 0 ? '#111' : 'rgba(255,255,255,0.6)' }}>{t}</div>)}
          </div>
          <div style={{ marginTop: 24, display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 14 }}>
            {COINS.map(([s], k) => {
              const on = picked && k === 0;
              const sp = coinS[k];
              return (
                <div key={s} style={{ padding: '18px 0', borderRadius: 24, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10, background: on ? 'rgba(255,138,31,0.16)' : 'rgba(255,255,255,0.05)', border: `2.5px solid ${on ? ORANGE : 'transparent'}`, boxShadow: on ? '0 0 30px rgba(255,138,31,0.45)' : 'none', ...pop(sp) }}>
                  <Img src={staticFile(`crypto/${s.toLowerCase()}.svg`)} style={{ width: 64, height: 64, borderRadius: 32 }} />
                  <span style={{ fontSize: 28, fontWeight: 800 }}>{s}</span>
                </div>
              );
            })}
          </div>
          <div style={{ marginTop: 18, height: 36, fontSize: 28, color: 'rgba(255,255,255,0.7)', opacity: tween(f, 48, 58, 0, 1) }}>
            <span style={{ display: 'inline-block', width: 14, height: 14, borderRadius: 7, background: '#22c55e', marginRight: 10, boxShadow: `0 0 ${8 + 6 * Math.sin(f / 5)}px #22c55e` }} />
            Harga live: <b style={{ color: '#fff' }}>{rpFmt(BTC_PRICE)}</b> <span style={{ color: '#22c55e', fontWeight: 700 }}>+2,1%</span>
          </div>
          <Field label="Jumlah unit" focus={f >= 62 && f < 104}>
            {f >= 70 ? qty : <span style={{ color: 'rgba(255,255,255,0.25)' }}>0,0025</span>}{f >= 62 && f < 104 && <Caret color="#fff" h={46} />}
          </Field>
          <div style={{ marginTop: 12, fontSize: 30, color: 'rgba(255,255,255,0.7)', opacity: tween(f, 104, 112, 0, 1) }}>Nilai sekarang: <b style={{ color: '#fff', fontVariantNumeric: 'tabular-nums' }}>{rpFmt(value)}</b></div>
          <Field label="Harga beli rata-rata per unit (opsional)" focus={f >= 146 && f < 186}>
            <span style={{ color: f >= 150 ? '#fff' : 'rgba(255,255,255,0.25)' }}>Rp {f >= 150 ? avg : '0'}</span>
          </Field>
          <div style={{ marginTop: 26, display: 'flex', alignItems: 'center', gap: 18, ...pop(pnl) }}>
            <div style={{ padding: '16px 30px', borderRadius: 999, background: 'rgba(34,197,94,0.16)', border: '2.5px solid #22c55e', color: '#4ade80', fontSize: 36, fontWeight: 800 }}>▲ {rpFmt(2.5 * (BTC_PRICE - BTC_AVG) / 1000)} (+11,4%)</div>
            <div style={{ fontSize: 28, color: 'rgba(255,255,255,0.6)' }}>untung vs harga beli</div>
          </div>
        </div>
      )}
      {f >= 280 && (
        <div style={{ position: 'absolute', left: 70, top: 560, width: 940 }}>
          {rows.map((r, k) => {
            const s = rowS[k];
            return (
              <div key={r.sym} style={{ marginBottom: 20, padding: '26px 30px', borderRadius: 32, background: 'rgba(16,20,40,0.9)', border: '2px solid rgba(255,255,255,0.08)', display: 'flex', alignItems: 'center', gap: 24, color: '#fff', opacity: s, transform: `translateX(${(1 - s) * 500}px)` }}>
                {r.img ? <Img src={staticFile(r.img)} style={{ width: 76, height: 76, borderRadius: 38 }} /> : <div style={{ width: 76, height: 76, borderRadius: 38, background: r.color, display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: r.sym.length > 3 ? 20 : 26, fontWeight: 900 }}>{r.sym.replace('.JK', '')}</div>}
                <div style={{ flex: 1 }}>
                  <div style={{ fontSize: 36, fontWeight: 800 }}>{r.sym} <span style={{ marginLeft: 10, padding: '4px 14px', borderRadius: 999, fontSize: 22, background: r.color + '33', color: '#fff', border: `1.5px solid ${r.color}` }}>{r.kind}</span></div>
                  <div style={{ marginTop: 4, fontSize: 26, color: 'rgba(255,255,255,0.55)' }}>{r.sub}</div>
                </div>
                <div style={{ textAlign: 'right' }}>
                  <div style={{ fontSize: 36, fontWeight: 800 }}>{rpFmt(r.v)}</div>
                  <div style={{ fontSize: 26, fontWeight: 700, color: '#4ade80' }}>{r.chg}</div>
                </div>
              </div>
            );
          })}
          <div style={{ marginTop: 26, padding: '30px 34px', borderRadius: 34, background: 'linear-gradient(135deg, rgba(255,138,31,0.22), rgba(61,107,255,0.22))', border: '2px solid rgba(255,255,255,0.15)', color: '#fff', ...rise(tween(f, 344, 358, 0, 1)) }}>
            <div style={{ fontSize: 28, color: 'rgba(255,255,255,0.7)', fontWeight: 600 }}>Total Nilai Aset</div>
            <div style={{ fontSize: 76, fontWeight: 900, letterSpacing: -2, fontVariantNumeric: 'tabular-nums' }}>{rpFmt(total)}</div>
            <div style={{ fontSize: 28, color: '#4ade80', fontWeight: 700, opacity: tween(f, 392, 400, 0, 1) }}>+ Rp 3.900.000 dari BTC</div>
          </div>
        </div>
      )}
      {f >= 20 && f < 210 && <Cursor x={cx} y={cy} press={press} dark />}
      <Sfx name="whoosh" at={4} volume={0.2} />
      <Sfx name="tap" at={40} volume={0.45} />
      <Sfx name="pop" at={48} volume={0.2} />
      <Sfx name="tap" at={66} volume={0.35} />
      <KeySfx text={QTY} at={70} per={5} />
      <Sfx name="coin" at={106} volume={0.3} />
      <KeySfx text="1.400" at={150} per={4} />
      <Sfx name="chime" at={212} volume={0.3} />
      <Sfx name="whoosh" at={272} volume={0.2} />
      {rows.map((_, k) => <Sfx key={k} name="pop" at={282 + k * 14} volume={0.14} />)}
      <Sfx name="coin" at={352} volume={0.35} />
    </AbsoluteFill>
  );
};


/** 6 · Wipe kolom ungu dengan teks bertumpuk. */
const Columns: React.FC<{ dur: number }> = ({ dur }) => {
  const f = useF();
  const cols = [
    { x: 0, w: 300, c: '#8B5CF6', at: 0 },
    { x: 300, w: 480, c: '#7C3AED', at: 4 },
    { x: 780, w: 300, c: '#6D28D9', at: 8 },
  ];
  const out = tween(f, dur - 13, dur, 0, 1);
  return (
    <AbsoluteFill style={{ background: '#fff' }}>
      {cols.map((c, i) => (
        <div key={i} style={{ position: 'absolute', left: c.x, width: c.w, top: 0, bottom: 0, background: c.c, transform: `translateY(${(1 - tween(f, c.at, c.at + 18, 0, 1)) * 1920 - out * 1920 * (i === 1 ? 1 : 0.7)}px)` }} />
      ))}
      <div style={{ ...center, top: 760, flexDirection: 'column', color: '#fff', textAlign: 'center', transform: `translateY(${-out * 1500}px)` }}>
        <div style={{ padding: '12px 28px', borderRadius: 18, background: '#111', fontSize: 50, fontWeight: 900, ...pop(useSpring(14, 10, 160)) }}>DRACK</div>
        <div style={{ marginTop: 18, fontSize: 48, fontWeight: 600, ...rise(tween(f, 20, 34, 0, 1)) }}>cocok buat</div>
        <div style={{ fontSize: 92, fontWeight: 900, letterSpacing: -3, lineHeight: 1, ...rise(tween(f, 26, 40, 0, 1)) }}>SIAPA<br />AJA</div>
      </div>
      <Sfx name="whoosh" at={0} volume={0.25} />
      <Sfx name="pop" at={14} volume={0.25} />
    </AbsoluteFill>
  );
};

/** 7 · Pill oranye bercahaya yang berganti peran, dengan kursor "Kamu". */
const Roles: React.FC = () => {
  const f = useF();
  const roles = [
    { r: 'Mahasiswa', d: 'Batas belanja bulanan', x: -120, y: -40 },
    { r: 'Freelancer', d: 'Pemasukan & pengeluaran tercatat', x: 110, y: 60 },
    { r: 'Investor', d: 'Kripto, saham, emas: harga live', x: -60, y: 150 },
    { r: 'Pasangan', d: 'Ruang Pasangan untuk kas bersama', x: 80, y: -10 },
  ];
  const STEP = 69; // ±1,7 dtk per peran agar teksnya terbaca
  const i = Math.min(roles.length - 1, Math.floor(f / STEP));
  const local = f - i * STEP;
  const prev = roles[Math.max(0, i - 1)], cur = roles[i];
  const mv = i === 0 ? 1 : tween(local, 0, 12, 0, 1);
  const x = prev.x + (cur.x - prev.x) * mv, y = prev.y + (cur.y - prev.y) * mv;
  const txt = tween(local, 0, 10, 0, 1);
  const s = useSpring(0, 12, 150);
  const glow = 0.7 + 0.3 * Math.sin(f / 6);
  return (
    <AbsoluteFill style={{ background: 'radial-gradient(100% 70% at 50% 50%, #3a1d07 0%, #160b03 55%, #060302 100%)' }}>
      <Leak color="rgba(255,140,40,0.7)" x0={300} x1={760} y={960} size={1200} o={0.35} dur={160} />
      <Bokeh seed="roles" color="rgba(255,160,70,0.9)" n={22} />
      <div style={{ ...center, top: 620, color: 'rgba(255,255,255,0.8)', fontSize: 52, fontWeight: 700, ...rise(tween(f, 0, 14, 0, 1)) }}>Buat kamu yang</div>
      <div style={{ position: 'absolute', left: 540 + x, top: 900 + y, transform: `translate(-50%, -50%) scale(${s})` }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 22, padding: '26px 54px', borderRadius: 999, border: `4px solid ${ORANGE}`, background: 'rgba(255,138,31,0.14)', boxShadow: `0 0 ${60 * glow}px rgba(255,138,31,0.75), inset 0 0 30px rgba(255,138,31,0.3)`, color: '#fff', fontSize: 72, fontWeight: 800, whiteSpace: 'nowrap', overflow: 'hidden' }}>
          <span style={{ width: 22, height: 22, borderRadius: 11, background: '#fff', boxShadow: `0 0 18px ${ORANGE}` }} />
          <span style={{ display: 'inline-block', opacity: txt, transform: `translateY(${(1 - txt) * 50}px)` }}>{cur.r}</span>
        </div>
        <div style={{ position: 'absolute', right: -30, bottom: -76 }}>
          <svg width="56" height="64" viewBox="0 0 23 27"><path d="M1.5 1.5 L1.5 21 L6.6 16.4 L10 24.5 L13.6 23 L10.3 15.2 L17.5 15.2 Z" fill={ORANGE} stroke="#fff" strokeWidth="1.4" strokeLinejoin="round" /></svg>
          <div style={{ position: 'absolute', left: 40, top: 54, padding: '6px 18px', borderRadius: 999, background: ORANGE, color: '#1a0c02', fontSize: 28, fontWeight: 800 }}>Kamu</div>
        </div>
      </div>
      <div style={{ ...center, top: 1230, color: '#ffd9b3', fontSize: 44, fontWeight: 600, opacity: txt, transform: `translateY(${(1 - txt) * 20}px)` }}>{cur.d}</div>
      {roles.map((_, k) => <Sfx key={k} name="tap" at={k * STEP} volume={0.35} />)}
    </AbsoluteFill>
  );
};

/** 7b · Ruang Pasangan: undang dengan kode, lalu kas bersama, impian, daftar belanja (tangkapan layar asli). */
const INVITE = 'DW-7KQ2M9XA'; // format kode asli: DW- + 8 karakter (tanpa I, O, 0, 1)
const Couple: React.FC<{ dur: number }> = ({ dur }) => {
  const f = useF();
  const code = typed(f, INVITE, 14, 3);
  const link = tween(f, 62, 82, 0, 1);
  const phase1Out = tween(f, 104, 122, 0, 1);
  const idx = f < 170 ? 0 : f < 216 ? 1 : 2;
  const cards = [
    { src: 'shots-inst/p-1-kas-bersama.webp', label: 'Kas bersama' },
    { src: 'shots-inst/p-4-impian.webp', label: 'Target impian' },
    { src: 'shots-inst/p-5-belanja.webp', label: 'Daftar belanja' },
  ];
  const slide = tween(f, 170, 186, 0, 1) + tween(f, 216, 232, 0, 1); // 0..2
  const enter = useSpring(118, 16, 110);
  const sync = useSpring(292, 12, 140);
  const avS = [useSpring(40, 11, 150), useSpring(58, 11, 150)];
  const linked = useSpring(86, 10, 160);
  return (
    <AbsoluteFill style={{ background: 'radial-gradient(110% 80% at 50% 40%, #4a1238 0%, #1d0716 55%, #080206 100%)' }}>
      <Bokeh seed="couple" color="rgba(255,120,170,0.85)" n={20} />
      <div style={{ position: 'absolute', top: 170, left: 0, right: 0, textAlign: 'center', color: '#fff', fontSize: 86, fontWeight: 900, letterSpacing: -3 }}>
        <Letters text="Ruang Pasangan" at={0} />
      </div>
      {phase1Out < 1 && (
        <div style={{ ...center, top: 520, flexDirection: 'column', color: '#fff', opacity: 1 - phase1Out, transform: `scale(${1 - phase1Out * 0.15})` }}>
          <div style={{ fontSize: 40, fontWeight: 700, color: 'rgba(255,255,255,0.75)', ...rise(tween(f, 6, 18, 0, 1)) }}>Undang pasangan dengan kode</div>
          <div style={{ marginTop: 26, padding: '28px 46px', borderRadius: 32, background: 'rgba(255,255,255,0.08)', border: '2.5px solid rgba(255,120,170,0.6)', boxShadow: '0 0 50px rgba(255,90,150,0.35)', fontSize: 80, fontWeight: 900, letterSpacing: 6, fontVariantNumeric: 'tabular-nums', minWidth: 640, textAlign: 'center' }}>
            {code}{f < 50 && <Caret color="#fff" h={70} />}
          </div>
          <div style={{ marginTop: 70, display: 'flex', alignItems: 'center', gap: 0 }}>
            {[['K', 'Kelvin', '#6f8fff'], ['A', 'Anisa', '#ff6fa8']].map(([ini, name, c], k) => (
              <React.Fragment key={name}>
                {k === 1 && (
                  <div style={{ position: 'relative', width: 260, height: 8, margin: '0 10px', borderRadius: 4, background: 'rgba(255,255,255,0.12)', overflow: 'visible' }}>
                    <div style={{ width: `${link * 100}%`, height: '100%', borderRadius: 4, background: 'linear-gradient(90deg,#6f8fff,#ff6fa8)' }} />
                    <svg width="70" height="70" viewBox="0 0 24 24" style={{ position: 'absolute', left: 95, top: -31, transform: `scale(${interpolate(f, [78, 86, 96], [0, 1.3, 1], clamp)})` }}><path d="M12 21s-7.5-4.6-9.5-9.2C1.2 8.6 3.3 5 6.8 5c2 0 3.4 1.1 5.2 3 1.8-1.9 3.2-3 5.2-3 3.5 0 5.6 3.6 4.3 6.8C19.5 16.4 12 21 12 21z" fill="#ff4d8d" /></svg>
                  </div>
                )}
                <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12, ...pop(avS[k]) }}>
                  <div style={{ width: 130, height: 130, borderRadius: 65, background: c, display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 60, fontWeight: 900 }}>{ini}</div>
                  <div style={{ fontSize: 34, fontWeight: 700 }}>{name}</div>
                </div>
              </React.Fragment>
            ))}
          </div>
          <div style={{ marginTop: 40, padding: '12px 30px', borderRadius: 999, background: 'rgba(34,197,94,0.18)', border: '2px solid #22c55e', color: '#4ade80', fontSize: 32, fontWeight: 800, ...pop(linked) }}>Terhubung</div>
        </div>
      )}
      {f >= 112 && (
        <div style={{ position: 'absolute', inset: 0, perspective: 1600 }}>
          {cards.map((c, k) => {
            const rel = k - slide; // 0 = di tengah
            const s = enter;
            return (
              <div key={c.src} style={{ position: 'absolute', left: 540 - 220 + rel * 470, top: 420, width: 440, opacity: s * (1 - Math.min(1, Math.abs(rel)) * 0.45), transform: `translateY(${(1 - s) * 700}px) scale(${1 - Math.min(1, Math.abs(rel)) * 0.2}) rotateY(${-rel * 22}deg)`, zIndex: 10 - Math.round(Math.abs(rel) * 3) }}>
                <div style={{ borderRadius: 44, overflow: 'hidden', border: '8px solid #0c0d10', boxShadow: '0 50px 100px -30px rgba(0,0,0,0.75)' }}>
                  <Img src={staticFile(c.src)} style={{ width: 424, height: 860, objectFit: 'cover', objectPosition: 'top', display: 'block' }} />
                </div>
              </div>
            );
          })}
          <div style={{ ...center, top: 1350, flexDirection: 'column', color: '#fff' }}>
            {idx === 0 && (
              <div key="kas" style={{ display: 'flex', alignItems: 'center', gap: 22, padding: '22px 36px', borderRadius: 999, background: 'rgba(255,255,255,0.08)', border: '2px solid rgba(255,255,255,0.15)', fontSize: 36, fontWeight: 700, ...rise(tween(f, 124, 138, 0, 1)) }}>
                <span style={{ width: 56, height: 56, borderRadius: 28, background: '#6f8fff', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', fontWeight: 900 }}>K</span>
                <span style={{ marginLeft: -36, width: 56, height: 56, borderRadius: 28, background: '#ff6fa8', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', fontWeight: 900, border: '3px solid #1d0716' }}>A</span>
                Kas bersama · <span style={{ fontVariantNumeric: 'tabular-nums' }}>{rpFmt(tween(f, 128, 160, 0, 4_100_000))}</span>
              </div>
            )}
            {idx === 1 && (
              <div key="impian" style={{ width: 760, padding: '24px 36px', borderRadius: 32, background: 'rgba(255,255,255,0.08)', border: '2px solid rgba(255,255,255,0.15)', ...rise(tween(f, 172, 186, 0, 1)) }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 36, fontWeight: 800 }}><span>Liburan Bali</span><span>{Math.round(tween(f, 178, 206, 0, 43))}%</span></div>
                <div style={{ marginTop: 16, height: 18, borderRadius: 9, background: 'rgba(255,255,255,0.12)' }}><div style={{ width: `${tween(f, 178, 206, 0, 43)}%`, height: '100%', borderRadius: 9, background: 'linear-gradient(90deg,#a78bfa,#ff6fa8)' }} /></div>
                <div style={{ marginTop: 12, fontSize: 28, color: 'rgba(255,255,255,0.65)' }}>Rp 6.500.000 dari Rp 15.000.000</div>
              </div>
            )}
            {idx === 2 && (
              <div key="belanja" style={{ width: 760, ...rise(tween(f, 218, 232, 0, 1)) }}>
                {['Beras 5 kg', 'Sabun cuci', 'Telur 1 kg'].map((it, k) => {
                  const done = f >= 240 + k * 16;
                  return (
                    <div key={it} style={{ display: 'flex', alignItems: 'center', gap: 22, padding: '16px 30px', marginBottom: 12, borderRadius: 24, background: 'rgba(255,255,255,0.08)', fontSize: 36, fontWeight: 700 }}>
                      <span style={{ width: 44, height: 44, borderRadius: 10, border: '3px solid #ff6fa8', background: done ? '#ff6fa8' : 'transparent', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', transform: `scale(${done ? 1 + 0.2 * interpolate(f, [240 + k * 16, 246 + k * 16, 254 + k * 16], [0, 1, 0], clamp) : 1})` }}>
                        {done && <svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="3.5" strokeLinecap="round" strokeLinejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5" /></svg>}
                      </span>
                      <span style={{ textDecoration: done ? 'line-through' : 'none', opacity: done ? 0.6 : 1 }}>{it}</span>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}
      {f >= 286 && (
        <div style={{ ...center, top: 1740, ...pop(sync) }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 16, padding: '18px 36px', borderRadius: 999, background: 'rgba(255,255,255,0.95)', color: '#1d0716', fontSize: 34, fontWeight: 800 }}>
            <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="#e11d74" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" style={{ transform: `rotate(${f * 4}deg)` }}><path d="M20 11a8 8 0 0 0-14.3-4.9M4 13a8 8 0 0 0 14.3 4.9" /><path d="M4 4v4h4M20 20v-4h-4" /></svg>
            Sinkron di HP kalian berdua
          </div>
        </div>
      )}
      {INVITE.split('').map((ch, k) => (ch === '-' ? null : <Sfx key={k} name="key" at={14 + k * 3} volume={0.3} />))}
      <Sfx name="pop" at={40} volume={0.2} />
      <Sfx name="pop" at={58} volume={0.2} />
      <Sfx name="chime" at={84} volume={0.3} />
      <Sfx name="whoosh" at={112} volume={0.25} />
      <Sfx name="whip" at={170} volume={0.25} />
      <Sfx name="whip" at={216} volume={0.25} />
      {[0, 1, 2].map((k) => <Sfx key={'t' + k} name="tap" at={240 + k * 16} volume={0.35} />)}
      <Sfx name="pop" at={292} volume={0.3} />
      <Leak color="rgba(255,90,160,0.6)" x0={100} x1={950} y={1300} size={1200} o={0.25} dur={dur} />
    </AbsoluteFill>
  );
};


/** 8 · Terowongan kotak 3D berputar dengan lens flare. */
const Tunnel: React.FC<{ dur: number }> = ({ dur }) => {
  const f = useF();
  const N = 14;
  const flareX = tween(f, 0, dur, 250, 900);
  const flash = interpolate(f, [dur - 10, dur], [0, 1], clamp);
  return (
    <AbsoluteFill style={{ background: '#d9cbb0', overflow: 'hidden' }}>
      {Array.from({ length: N }).map((_, k) => {
        const z = (k + f / 10) % N; // kotak bergerak mendekat terus-menerus
        const sc = Math.pow(1.32, z) * 0.12;
        const shade = 230 - k * 3 - z * 4;
        return (
          <div key={k} style={{ position: 'absolute', left: 540 - 500, top: 960 - 500, width: 1000, height: 1000, transform: `scale(${sc}) rotate(${z * 7 + f * 0.9}deg)`, border: '22px solid rgba(255,255,255,0.55)', background: `rgb(${shade},${shade - 14},${shade - 40})`, boxShadow: '0 0 80px rgba(0,0,0,0.35)', zIndex: Math.round(-z * 10) + 200 }} />
        );
      }).reverse()}
      <div style={{ position: 'absolute', left: 540 - 130, top: 960 - 130, width: 260, height: 260, background: '#2b2620', transform: `rotate(${f * 2}deg) scale(${1 + f / dur})`, zIndex: 500, boxShadow: '0 0 60px rgba(0,0,0,0.6)' }} />
      <div style={{ position: 'absolute', left: flareX - 450, top: 760 - 450, width: 900, height: 900, borderRadius: '50%', background: 'radial-gradient(circle, rgba(255,255,240,1) 0%, rgba(255,220,120,0.75) 12%, rgba(255,200,90,0.2) 35%, transparent 65%)', mixBlendMode: 'screen', zIndex: 600 }} />
      <div style={{ position: 'absolute', left: 0, right: 0, top: 754, height: 12, background: 'linear-gradient(90deg, transparent, rgba(255,240,200,0.9), transparent)', filter: 'blur(4px)', zIndex: 600 }} />
      {[0.35, 0.6, 1.3].map((k, i) => (
        <div key={i} style={{ position: 'absolute', left: 540 + (540 - flareX) * k - 60, top: 960 + (960 - 760) * k - 60, width: 120 - i * 30, height: 120 - i * 30, borderRadius: '50%', background: 'rgba(255,230,170,0.25)', zIndex: 600 }} />
      ))}
      <AbsoluteFill style={{ background: '#fff', opacity: flash, zIndex: 700 }} />
      <Sfx name="riser" at={0} volume={0.35} />
    </AbsoluteFill>
  );
};

const ICONS: Record<string, React.ReactNode> = {
  Transaksi: <path d="M12 5v14M5 12h14" />,
  Rekening: <><rect x="3" y="6" width="18" height="13" rx="2.5" /><path d="M3 10.5h18" /></>,
  Kantong: <><path d="M5 7h14v8a5 5 0 0 1-5 5h-4a5 5 0 0 1-5-5z" /><path d="M9 11.5c1.5 1.4 4.5 1.4 6 0" /></>,
  Investasi: <path d="M3 17l5-5 4 3 8-8M15 7h5v5" />,
  'Klepon AI': <path d="M12 3c.6 4.6 2.4 6.4 7 7-4.6.6-6.4 2.4-7 7-.6-4.6-2.4-6.4-7-7 4.6-.6 6.4-2.4 7-7z" />,
  Planner: <><rect x="3.5" y="5" width="17" height="15" rx="2.5" /><path d="M3.5 10h17M8 3v4M16 3v4" /></>,
  Widget: <><rect x="4" y="4" width="7" height="7" rx="1.5" /><rect x="13" y="4" width="7" height="7" rx="1.5" /><rect x="4" y="13" width="7" height="7" rx="1.5" /><rect x="13" y="13" width="7" height="7" rx="1.5" /></>,
  Ekspor: <path d="M12 4v11M7.5 10.5L12 15l4.5-4.5M5 19h14" />,
};

/** 9 · Grid fitur menyala satu per satu. */
const Features: React.FC = () => {
  const f = useF();
  const names = Object.keys(ICONS);
  return (
    <AbsoluteFill style={{ background: 'radial-gradient(120% 80% at 30% 20%, #262833 0%, #121318 60%, #08080b 100%)' }}>
      <div style={{ position: 'absolute', left: -300, top: -200, width: 700, height: 2600, background: 'linear-gradient(90deg, transparent, rgba(255,255,255,0.07), transparent)', transform: `rotate(-25deg) translateX(${f * 3}px)` }} />
      <div style={{ position: 'absolute', top: 250, left: 0, right: 0, textAlign: 'center', color: '#fff', fontSize: 84, fontWeight: 900, letterSpacing: -3, lineHeight: 1.08 }}>
        <Letters text="Kuasai seluruh" at={0} step={1} />
        <div style={{ color: ORANGE, ...rise(tween(f, 8, 22, 0, 1)) }}>keuanganmu.</div>
      </div>
      <div style={{ position: 'absolute', left: 90, top: 560, width: 900, display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 26 }}>
        {names.map((n, i) => {
          const at = 14 + i * 20; // ±0,5 dtk per tile
          const s = useSpring(i * 2, 14, 150);
          const lit = tween(f, at, at + 6, 0, 1);
          const hot = interpolate(f, [at, at + 6, at + 16], [0, 1, 0.35], clamp);
          return (
            <div key={n} style={{ height: 200, borderRadius: 34, padding: '0 34px', display: 'flex', alignItems: 'center', gap: 26, background: `rgba(255,${138 + 60 * (1 - hot)},${31 + 200 * (1 - hot)},${0.06 + 0.22 * hot})`, border: `2.5px solid rgba(255,138,31,${0.08 + 0.7 * hot})`, boxShadow: `0 0 ${50 * hot}px rgba(255,138,31,${0.6 * hot})`, ...pop(s) }}>
              <div style={{ width: 96, height: 96, borderRadius: 26, background: lit > 0.5 ? ORANGE : 'rgba(255,255,255,0.08)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                <svg width="54" height="54" viewBox="0 0 24 24" fill="none" stroke={lit > 0.5 ? '#1a0c02' : '#bbb'} strokeWidth="2.1" strokeLinecap="round" strokeLinejoin="round">{ICONS[n]}</svg>
              </div>
              <div style={{ color: lit > 0.5 ? '#fff' : 'rgba(255,255,255,0.55)', fontSize: 40, fontWeight: 800 }}>{n}</div>
            </div>
          );
        })}
      </div>
      <div style={{ ...center, top: 1560, gap: 18 }}>
        <Chip label="Android" color="#22c55e" at={175} dark />
        <Chip label="drack.site" color="#3d6bff" at={181} dark />
      </div>
      {names.map((_, i) => <Sfx key={i} name="pop" at={14 + i * 20} volume={0.12} />)}
    </AbsoluteFill>
  );
};

/** 9b · Tema: Terang → Dua nada → Gelap dengan circular reveal dari tombol yang diketuk (seperti themeTransition.ts). */
type Theme = 'light' | 'twotone' | 'dark';
const THEMES: Record<Theme, { page: string; bg: string; card: string; ink: string; mute: string; hero: string; heroInk: string; title: string }> = {
  light: { page: '#E9E8E4', bg: '#F4F4F2', card: '#FFFFFF', ink: '#111111', mute: '#6B6B68', hero: 'linear-gradient(135deg,#e2d9ff,#b9a5ff)', heroInk: '#111111', title: '#111111' },
  twotone: { page: '#E9E8E4', bg: '#EEEEEC', card: '#FFFFFF', ink: '#111111', mute: '#6B6B68', hero: '#111111', heroInk: '#FFFFFF', title: '#111111' },
  dark: { page: '#060607', bg: '#0A0A0B', card: '#161618', ink: '#FFFFFF', mute: '#9A9AA2', hero: 'linear-gradient(135deg,#3b2a6b,#1f1636)', heroInk: '#FFFFFF', title: '#FFFFFF' },
};
const SEG_Y = 400;
const SEG_X: Record<Theme, number> = { light: 300, twotone: 540, dark: 780 };
const ThemeView: React.FC<{ t: Theme }> = ({ t }) => {
  const c = THEMES[t];
  const card = (children: React.ReactNode, style?: React.CSSProperties) => <div style={{ borderRadius: 30, background: c.card, padding: '22px 24px', color: c.ink, boxShadow: t === 'dark' ? 'none' : '0 10px 30px -18px rgba(0,0,0,0.25)', ...style }}>{children}</div>;
  return (
    <AbsoluteFill style={{ background: c.page }}>
      <div style={{ position: 'absolute', top: 150, left: 0, right: 0, textAlign: 'center', color: c.title, fontSize: 76, fontWeight: 900, letterSpacing: -2.5 }}>Terang, dua nada, gelap</div>
      <div style={{ position: 'absolute', left: 150, top: SEG_Y - 46, width: 780, height: 92, borderRadius: 46, background: t === 'dark' ? '#161618' : '#fff', display: 'flex', padding: 8, boxShadow: '0 14px 30px -18px rgba(0,0,0,0.35)' }}>
        {(['light', 'twotone', 'dark'] as Theme[]).map((m) => (
          <div key={m} style={{ flex: 1, borderRadius: 38, display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 32, fontWeight: 800, background: m === t ? (t === 'dark' ? '#fff' : '#111') : 'transparent', color: m === t ? (t === 'dark' ? '#111' : '#fff') : c.mute }}>{{ light: 'Terang', twotone: 'Dua nada', dark: 'Gelap' }[m]}</div>
        ))}
      </div>
      <div style={{ position: 'absolute', left: 230, top: 520, width: 620, height: 1300, borderRadius: 80, background: '#0c0d10', padding: 14, boxShadow: '0 60px 120px -40px rgba(0,0,0,0.55)' }}>
        <div style={{ width: '100%', height: '100%', borderRadius: 68, background: c.bg, overflow: 'hidden', padding: '60px 30px 0', fontFamily: FONT }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
            <Img src={staticFile('logo.png')} style={{ width: 54, height: 54, borderRadius: 14 }} />
            <span style={{ fontSize: 30, fontWeight: 900, color: c.ink }}>DRACK</span>
            <span style={{ flex: 1 }} />
            <span style={{ width: 54, height: 54, borderRadius: 27, background: c.card, display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}>
              <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke={c.ink} strokeWidth="2.2" strokeLinecap="round">{t === 'dark' ? <path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z" /> : <><circle cx="12" cy="12" r="4.5" /><path d="M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" /></>}</svg>
            </span>
          </div>
          <div style={{ marginTop: 28, borderRadius: 36, background: c.hero, padding: '30px 30px', color: c.heroInk }}>
            <div style={{ fontSize: 40, fontWeight: 800 }}>Selamat pagi, Demo</div>
            <div style={{ marginTop: 6, fontSize: 22, opacity: 0.7 }}>Ringkasan keuangan November 2026</div>
            <div style={{ marginTop: 22, fontSize: 24, opacity: 0.75 }}>Total Nilai Aset</div>
            <div style={{ fontSize: 60, fontWeight: 900, letterSpacing: -1.5 }}>Rp 23.578.000</div>
            <div style={{ marginTop: 10, display: 'inline-block', padding: '6px 16px', borderRadius: 999, fontSize: 22, fontWeight: 700, background: t === 'light' ? 'rgba(255,255,255,0.6)' : 'rgba(255,255,255,0.12)' }}>+ Rp 5.861.000 bulan ini</div>
            <div style={{ marginTop: 22, display: 'flex', gap: 14 }}>
              <div style={{ flex: 1, textAlign: 'center', padding: '16px 0', borderRadius: 999, background: t === 'light' ? '#111' : '#fff', color: t === 'light' ? '#fff' : '#111', fontSize: 24, fontWeight: 800 }}>+ Catat Transaksi</div>
              <div style={{ flex: 1, textAlign: 'center', padding: '16px 0', borderRadius: 999, background: t === 'light' ? 'rgba(255,255,255,0.6)' : 'rgba(255,255,255,0.12)', fontSize: 24, fontWeight: 800 }}>Transfer</div>
            </div>
          </div>
          <div style={{ marginTop: 20, display: 'flex', gap: 16 }}>
            {card(<><div style={{ fontSize: 22, color: c.mute }}>Pemasukan</div><div style={{ fontSize: 34, fontWeight: 900, color: '#16a34a' }}>Rp 9.750.000</div></>, { flex: 1 })}
            {card(<><div style={{ fontSize: 22, color: c.mute }}>Pengeluaran</div><div style={{ fontSize: 34, fontWeight: 900, color: '#dc2626' }}>Rp 3.889.000</div></>, { flex: 1 })}
          </div>
          {card(<><div style={{ fontSize: 22, color: c.mute }}>Selisih bulan ini</div><div style={{ fontSize: 44, fontWeight: 900 }}>Rp 5.861.000</div><div style={{ marginTop: 14, height: 14, borderRadius: 7, background: t === 'dark' ? '#2a2a2e' : '#ececea' }}><div style={{ width: '60%', height: '100%', borderRadius: 7, background: '#16a34a' }} /></div></>, { marginTop: 18 })}
          {card(<><div style={{ fontSize: 22, color: c.mute }}>Transaksi terbaru</div>{[['Kopi', '- Rp 28.000'], ['Makan siang', '- Rp 33.000'], ['Gaji', '+ Rp 8.500.000']].map(([n, v]) => <div key={n} style={{ display: 'flex', justifyContent: 'space-between', marginTop: 14, fontSize: 28, fontWeight: 700 }}><span>{n}</span><span style={{ color: v[0] === '+' ? '#16a34a' : '#dc2626' }}>{v}</span></div>)}</>, { marginTop: 18 })}
        </div>
      </div>
    </AbsoluteFill>
  );
};
const ThemeScene: React.FC<{ dur: number }> = () => {
  const f = useF();
  const taps: [number, Theme][] = [[110, 'twotone'], [200, 'dark']];
  let base: Theme = 'light', next: Theme | null = null, p = 0;
  for (const [t, th] of taps) {
    if (f >= t + 26) base = th;
    else if (f >= t) { next = th; p = tween(f, t, t + 26, 0, 1); }
  }
  const tx = next ? SEG_X[next] : 0;
  const curPts: [number, number, number][] = [[40, 820, 1500], [96, SEG_X.twotone, SEG_Y + 10], [150, SEG_X.twotone, SEG_Y + 10], [188, SEG_X.dark, SEG_Y + 10], [400, SEG_X.dark, SEG_Y + 10]];
  let cx = curPts[0][1], cy = curPts[0][2];
  for (let k = 0; k < curPts.length - 1; k++) { const [fa, xa, ya] = curPts[k], [fb, xb, yb] = curPts[k + 1]; if (f >= fa) { cx = tween(f, fa, fb, xa, xb); cy = tween(f, fa, fb, ya, yb); } }
  const press = taps.reduce((m, [c]) => (f >= c && f < c + 24 ? (f - c) / 24 : m), 0);
  const intro = useSpring(0, 16, 120);
  return (
    <AbsoluteFill>
      <AbsoluteFill style={{ opacity: intro, transform: `scale(${0.96 + 0.04 * intro})` }}>
        <ThemeView t={base} />
        {next && <AbsoluteFill style={{ clipPath: `circle(${p * 2300}px at ${tx}px ${SEG_Y}px)` }}><ThemeView t={next} /></AbsoluteFill>}
      </AbsoluteFill>
      {f >= 40 && <Cursor x={cx} y={cy} press={press} dark={base === 'dark' || (next === 'dark' && p > 0.3)} />}
      {taps.map(([t]) => <React.Fragment key={t}><Sfx name="toggle" at={t} volume={0.5} /><Sfx name="swoosh" at={t + 2} volume={0.25} /></React.Fragment>)}
    </AbsoluteFill>
  );
};

/** 9c · Tema kustom: HP berganti tema tiap ketukan (data dari web/src/data/themes.gen.ts, sama dengan aplikasi). */
const SHOWCASE = ['stroberi', 'rainbow', 'kucing', 'thumbelina', 'kelinci', 'hutan', 'laut', 'emas', 'liquid'];
const LOCAL_BEAT = BEAT / SLOW;
const MascotSvg: React.FC<{ id: string; size: number }> = ({ id, size }) => (
  <svg width={size} height={size} viewBox="0 0 120 120">
    {MASCOTS[id].map((m, i) => m.fill ? <path key={i} d={m.d} fill={m.fill} fillOpacity={m.alpha} /> : <path key={i} d={m.d} fill="none" stroke={m.stroke} strokeWidth={m.w} strokeLinecap="round" strokeLinejoin="round" />)}
  </svg>
);
const FLOWER = Array.from({ length: 18 }, (_, i) => <path key={i} d="M0 0C26 -58 92 -62 112 -18C96 22 40 34 0 0Z" fill="url(#lgp)" opacity={0.6} transform={`rotate(${i * 20})`} />);
/** Ubin bunga Thumbelina (sama dengan web/Android) sebagai SVG; tile = lebar ubin dalam px. */
const FlowerTile: React.FC<{ tile: number; w: number; h: number; style?: React.CSSProperties }> = ({ tile, w, h, style }) => {
  const out: React.ReactNode[] = [];
  for (let oy = 0; oy < h + tile; oy += tile) for (let ox = 0; ox < w + tile; ox += tile) FLOWERS.forEach(([x, y, r, pc, cc], k) => {
    const cx = ox + x * tile, cy = oy + y * tile, R = r * tile;
    for (let j = 0; j < 5; j++) { const a = ((j * 72 + x * 360) * Math.PI) / 180; out.push(<circle key={`${ox}-${oy}-${k}-${j}`} cx={cx + Math.cos(a) * R * 0.55} cy={cy + Math.sin(a) * R * 0.55} r={R * 0.5} fill={pc} />); }
    out.push(<circle key={`${ox}-${oy}-${k}-c`} cx={cx} cy={cy} r={R * 0.32} fill={cc} />);
  });
  return <svg width={w} height={h} style={{ position: 'absolute', ...style }} opacity={0.8}>{out}</svg>;
};
const CustomPhone: React.FC<{ id: string }> = ({ id }) => {
  const t = CTHEMES.find((x) => x.id === id)!;
  const liquid = t.fx === 'liquid';
  const flowers = t.fx === 'flowers';
  const glass: React.CSSProperties = flowers ? { background: 'rgba(255,255,255,0.58)', border: '1.5px solid rgba(255,255,255,0.85)', boxShadow: 'inset 2px 2px 0 #fff, inset -1px -1px 0 rgba(255,255,255,0.5)', backdropFilter: 'blur(12px) saturate(1.6)' } : liquid ? { background: 'rgba(22,24,29,0.55)', border: '1.5px solid rgba(255,255,255,0.18)', boxShadow: 'inset 2px 2px 0 rgba(255,255,255,0.35), inset -1px -1px 0 rgba(255,255,255,0.12)', backdropFilter: 'blur(14px)' } : { background: t.card };
  const hero = flowers ? 'linear-gradient(160deg, rgba(245,199,201,0.72), rgba(245,199,201,0.9))' : t.fx === 'rainbow' ? `linear-gradient(115deg, ${RAINBOW.join(', ')})` : liquid ? 'linear-gradient(160deg, rgba(255,255,255,0.14), rgba(12,13,16,0.5))' : t.hero;
  return (
    <div style={{ width: '100%', height: '100%', borderRadius: 68, background: t.bg, overflow: 'hidden', position: 'relative', fontFamily: FONT }}>
      {t.fx === 'flowers' && <FlowerTile tile={340} w={600} h={1160} style={{ left: 0, top: 0 }} />}
      {liquid && <svg style={{ position: 'absolute', right: -260, top: 60 }} width="720" height="720" viewBox="-120 -120 240 240"><defs><linearGradient id="lgp" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#EDE6FF" /><stop offset=".55" stopColor="#9F84F0" /><stop offset="1" stopColor="#5B3FC4" /></linearGradient></defs>{FLOWER}</svg>}
      <div style={{ position: 'relative', padding: '60px 30px 0' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
          <Img src={staticFile('logo.png')} style={{ width: 54, height: 54, borderRadius: 14 }} />
          <span style={{ fontSize: 30, fontWeight: 900, color: t.ink }}>DRACK</span>
        </div>
        <div style={{ marginTop: 28, borderRadius: 36, background: hero, padding: 30, color: flowers ? t.ink : '#fff', position: 'relative', overflow: 'hidden', ...(liquid || flowers ? { border: `1.5px solid rgba(255,255,255,${flowers ? 0.8 : 0.2})`, boxShadow: 'inset 2px 2px 0 rgba(255,255,255,0.45)', backdropFilter: 'blur(16px)' } : {}) }}>
          {t.mascot && <div style={{ position: 'absolute', right: 8, bottom: 4 }}><MascotSvg id={t.mascot} size={124} /></div>}
          <div style={{ fontSize: 24, opacity: 0.8 }}>Total Nilai Aset</div>
          <div style={{ fontSize: 52, fontWeight: 900, letterSpacing: -1.5, whiteSpace: 'nowrap' }}>Rp 23.578.000</div>
          <div style={{ marginTop: 22, display: 'inline-block', padding: '14px 30px', borderRadius: 999, background: flowers ? t.cta : '#fff', border: flowers ? '2px solid #fff' : undefined, color: flowers ? t.ctaInk : t.fx === 'rainbow' || liquid ? '#111' : t.hero, fontSize: 24, fontWeight: 800 }}>+ Catat Transaksi</div>
        </div>
        <div style={{ marginTop: 20, display: 'flex', gap: 16 }}>
          {[['Pemasukan', 'Rp 9.750.000'], ['Pengeluaran', 'Rp 3.889.000']].map(([k, v]) => (
            <div key={k} style={{ flex: 1, borderRadius: 30, padding: '22px 24px', ...glass }}><div style={{ fontSize: 22, color: t.dim }}>{k}</div><div style={{ fontSize: 27, fontWeight: 900, color: t.ink, whiteSpace: 'nowrap' }}>{v}</div></div>
          ))}
        </div>
        <div style={{ marginTop: 18, borderRadius: 30, padding: '22px 24px', ...glass }}>
          <div style={{ fontSize: 22, color: t.dim }}>Transaksi terbaru</div>
          {[['Kopi', '- Rp 28.000'], ['Makan siang', '- Rp 33.000'], ['Gaji', '+ Rp 8.500.000']].map(([n, v]) => <div key={n} style={{ display: 'flex', justifyContent: 'space-between', marginTop: 14, fontSize: 28, fontWeight: 700, color: t.ink }}><span>{n}</span><span style={{ color: t.accent }}>{v}</span></div>)}
        </div>
        <div style={{ marginTop: 18, borderRadius: 30, padding: '22px 24px', ...glass }}>
          <div style={{ fontSize: 22, color: t.dim }}>Pengeluaran 7 hari</div>
          <div style={{ marginTop: 16, height: 170, display: 'flex', alignItems: 'flex-end', gap: 14 }}>
            {[0.35, 0.5, 0.9, 0.62, 0.78, 0.45, 1].map((h, k) => <div key={k} style={{ flex: 1, height: `${h * 100}%`, borderRadius: 12, background: t.accent, opacity: k === 6 ? 1 : 0.45 }} />)}
          </div>
        </div>
      </div>
    </div>
  );
};
const CustomThemes: React.FC = () => {
  const f = useF();
  const i = Math.min(SHOWCASE.length - 1, Math.floor(f / LOCAL_BEAT));
  const p = i === 0 ? 1 : tween(f - i * LOCAL_BEAT, 0, 8, 0, 1);
  const cur = CTHEMES.find((x) => x.id === SHOWCASE[i])!;
  const prev = SHOWCASE[Math.max(0, i - 1)];
  const intro = useSpring(0, 16, 120);
  const groups = ['Lucu', 'Karakter', 'Alam', 'Profesional'];
  const page = cur.dark ? '#08090B' : '#F2F0EC';
  const ink = cur.dark ? '#fff' : '#111';
  return (
    <AbsoluteFill style={{ background: page, fontFamily: FONT }}>
      <div style={{ position: 'absolute', top: 140, left: 0, right: 0, textAlign: 'center', color: ink, fontSize: 80, fontWeight: 900, letterSpacing: -2.5 }}><Words text="18 tema, pilih sesukamu" at={0} /></div>
      <div style={{ position: 'absolute', top: 290, left: 0, right: 0, display: 'flex', justifyContent: 'center', gap: 14 }}>
        {groups.map((g) => {
          const on = g === cur.group;
          return <div key={g} style={{ padding: '14px 28px', borderRadius: 999, fontSize: 30, fontWeight: 800, background: on ? cur.cta : 'transparent', color: on ? cur.ctaInk : cur.dark ? 'rgba(255,255,255,0.55)' : 'rgba(0,0,0,0.45)', border: `2px solid ${on ? cur.cta : cur.dark ? 'rgba(255,255,255,0.15)' : 'rgba(0,0,0,0.12)'}` }}>{g}</div>;
        })}
      </div>
      <div style={{ position: 'absolute', left: 230, top: 420, width: 620, height: 1180, borderRadius: 80, background: '#0c0d10', padding: 14, boxShadow: '0 60px 120px -40px rgba(0,0,0,0.55), inset 0 0 0 2px rgba(255,255,255,0.12)', opacity: intro, transform: `scale(${0.94 + 0.06 * intro}) rotate(${(1 - intro) * -4}deg)` }}>
        <div style={{ position: 'relative', width: '100%', height: '100%' }}>
          <AbsoluteFill><CustomPhone id={prev} /></AbsoluteFill>
          <AbsoluteFill style={{ clipPath: `circle(${p * 1300}px at 50% 30%)` }}><CustomPhone id={cur.id} /></AbsoluteFill>
        </div>
      </div>
      <div style={{ position: 'absolute', top: 1660, left: 0, right: 0, textAlign: 'center', color: ink, fontSize: 64, fontWeight: 900, letterSpacing: -1.5, ...pop(tween(f - i * LOCAL_BEAT, 0, 8, 0.4, 1)) }}>{cur.name}</div>
      {SHOWCASE.map((_, k) => k > 0 && <Sfx key={k} name="tap" at={k * LOCAL_BEAT} volume={0.35} />)}
    </AbsoluteFill>
  );
};

/** 10 · Alur "Catat": tombol → nominal diketik → kategori → Simpan. */
const Catat: React.FC = () => {
  const f = useF();
  const word = interpolate(f, [0, 8, 26, 34], [0, 1, 1, 0], clamp);
  const btn = useSpring(30, 12, 160);
  const panel = useSpring(58, 15, 130);
  const AMT = '25.000';
  const amt = typed(f, AMT, 76, 5);
  const cat = f >= 124;
  const saved = f >= 156;
  const curPts: [number, number, number][] = [[30, 860, 1500], [48, 620, 980], [104, 620, 980], [118, 300, 1260], [134, 300, 1260], [150, 560, 1500]];
  let cx = curPts[0][1], cy = curPts[0][2];
  for (let k = 0; k < curPts.length - 1; k++) {
    const [fa, xa, ya] = curPts[k], [fb, xb, yb] = curPts[k + 1];
    if (f >= fa) { cx = tween(f, fa, fb, xa, xb); cy = tween(f, fa, fb, ya, yb); }
  }
  const press = [50, 124, 156].reduce((m, c) => (f >= c && f < c + 24 ? (f - c) / 24 : m), 0);
  return (
    <AbsoluteFill style={{ background: NAVY }}>
      <Leak color="rgba(70,110,255,0.8)" x0={800} x1={300} y={1500} size={1200} o={0.35} dur={180} />
      <Bokeh seed="catat" n={16} />
      <div style={{ ...center, top: 820, color: '#fff', fontSize: 190, fontWeight: 900, letterSpacing: -7, opacity: interpolate(f, [26, 34], [1, 0], clamp), transform: `scale(${1.15 - 0.15 * word})` }}><Letters text="Catat" at={0} step={2} /></div>
      {f >= 30 && f < 64 && (
        <div style={{ ...center, top: 930 }}>
          <div style={{ padding: '30px 60px', borderRadius: 999, background: 'rgba(61,107,255,0.25)', border: '3px solid #6f8fff', boxShadow: '0 0 50px rgba(61,107,255,0.7)', color: '#fff', fontSize: 52, fontWeight: 800, ...pop(btn), transform: `scale(${(0.6 + 0.4 * btn) * (f > 50 && f < 58 ? 0.93 : 1)})` }}>+ Catat Transaksi</div>
        </div>
      )}
      {f >= 58 && (
        <div style={{ position: 'absolute', left: 90, top: 560, width: 900, borderRadius: 48, padding: 50, background: 'rgba(16,20,40,0.92)', border: '2px solid rgba(255,255,255,0.1)', boxShadow: '0 60px 120px -30px rgba(0,0,0,0.8), 0 0 80px rgba(61,107,255,0.25)', color: '#fff', opacity: panel, transform: `scale(${0.5 + 0.5 * panel})` }}>
          <div style={{ fontSize: 44, fontWeight: 800 }}>Transaksi baru</div>
          <div style={{ marginTop: 30, display: 'flex', gap: 10, padding: 8, borderRadius: 999, background: 'rgba(255,255,255,0.06)' }}>
            {['Keluar', 'Masuk', 'Transfer'].map((t, k) => <div key={t} style={{ flex: 1, textAlign: 'center', padding: '16px 0', borderRadius: 999, fontSize: 32, fontWeight: 700, background: k === 0 ? '#fff' : 'transparent', color: k === 0 ? '#111' : 'rgba(255,255,255,0.6)' }}>{t}</div>)}
          </div>
          <div style={{ marginTop: 36, fontSize: 30, color: 'rgba(255,255,255,0.55)', fontWeight: 600 }}>Nominal</div>
          <div style={{ marginTop: 10, padding: '22px 30px', borderRadius: 26, background: 'rgba(255,255,255,0.06)', border: `2.5px solid ${f >= 70 && f < 112 ? '#6f8fff' : 'rgba(255,255,255,0.1)'}`, fontSize: 84, fontWeight: 900, letterSpacing: -2 }}>
            <span style={{ color: 'rgba(255,255,255,0.5)' }}>Rp </span>{f >= 76 ? amt : <span style={{ color: 'rgba(255,255,255,0.25)' }}>0</span>}{f >= 70 && f < 112 && <Caret color="#fff" h={70} />}
          </div>
          <div style={{ marginTop: 36, fontSize: 30, color: 'rgba(255,255,255,0.55)', fontWeight: 600 }}>Kategori</div>
          <div style={{ marginTop: 14, display: 'flex', gap: 16 }}>
            {['Makan', 'Transport', 'Belanja'].map((c, k) => {
              const on = cat && k === 0;
              return <div key={c} style={{ padding: '16px 30px', borderRadius: 999, fontSize: 32, fontWeight: 700, background: on ? '#22c55e' : 'rgba(255,255,255,0.08)', color: on ? '#04140a' : '#fff', transform: `scale(${on ? 1 + 0.12 * interpolate(f, [124, 130, 140], [0, 1, 0], clamp) : 1})` }}>{c}</div>;
            })}
          </div>
          <div style={{ marginTop: 44, padding: '28px 0', borderRadius: 999, textAlign: 'center', fontSize: 40, fontWeight: 800, background: saved ? '#22c55e' : '#3d6bff', transform: `scale(${f > 156 && f < 164 ? 0.95 : 1})` }}>Simpan</div>
        </div>
      )}
      {f >= 30 && <Cursor x={cx} y={cy} press={press} dark />}
      <Sfx name="impact" at={0} volume={0.25} />
      <Sfx name="tap" at={50} volume={0.45} />
      <Sfx name="whoosh" at={58} volume={0.16} />
      <KeySfx text={AMT} at={76} per={5} />
      <Sfx name="toggle" at={124} volume={0.35} />
      <Sfx name="tap" at={156} volume={0.45} />
    </AbsoluteFill>
  );
};

/** 11 · Layar hijau penuh dengan centang besar. */
const Done: React.FC = () => {
  const f = useF();
  const s = useSpring(0, 9, 170);
  const draw = tween(f, 6, 22, 0, 1);
  return (
    <AbsoluteFill style={{ background: 'radial-gradient(70% 50% at 50% 48%, #2fdc6c 0%, #109140 55%, #04361a 100%)' }}>
      <div style={{ ...center, top: 700, flexDirection: 'column' }}>
        <div style={{ width: 300, height: 300, borderRadius: 150, background: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center', boxShadow: '0 0 0 30px rgba(255,255,255,0.15), 0 40px 80px -20px rgba(0,0,0,0.4)', transform: `scale(${s})` }}>
          <svg width="170" height="170" viewBox="0 0 24 24" fill="none" stroke="#109140" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5" pathLength={1} strokeDasharray={1} strokeDashoffset={1 - draw} /></svg>
        </div>
        <div style={{ marginTop: 50, color: '#fff', fontSize: 84, fontWeight: 900, letterSpacing: -2 }}><Letters text="Tersimpan" at={8} /></div>
      </div>
      <Sfx name="ding" at={4} volume={0.5} />
    </AbsoluteFill>
  );
};

const Cloud: React.FC<{ x: number; y: number; s: number }> = ({ x, y, s }) => (
  <div style={{ position: 'absolute', left: x, top: y, transform: `scale(${s})`, transformOrigin: '0 0', filter: 'drop-shadow(0 20px 30px rgba(40,110,180,0.25))' }}>
    {[[0, 80, 200], [120, 20, 260], [300, 60, 220], [440, 110, 170]].map(([cx, cy, d], k) => (
      <div key={k} style={{ position: 'absolute', left: cx, top: cy, width: d, height: d, borderRadius: '50%', background: '#fff' }} />
    ))}
    <div style={{ position: 'absolute', left: 60, top: 160, width: 500, height: 130, borderRadius: 65, background: '#fff' }} />
  </div>
);

/** 12 · Wipe lingkaran putih ke langit biru dengan promo harga. */
const Promo99: React.FC = () => {
  const f = useF();
  const circle = tween(f, 0, 20, 0, 1);
  const sky = tween(f, 14, 34, 0, 1);
  const n = Math.round(tween(f, 40, 80, 129000, 99000));
  const strike = tween(f, 86, 100, 0, 1);
  const clouds = (k: number) => f * (0.4 + k * 0.25);
  return (
    <AbsoluteFill style={{ background: '#109140' }}>
      <AbsoluteFill style={{ clipPath: `circle(${circle * 1200}px at 50% 50%)`, background: '#f3f8ff' }}>
        <AbsoluteFill style={{ opacity: sky, background: 'linear-gradient(180deg, #1d9bf0 0%, #5cc2ff 50%, #bde6ff 100%)' }}>
          <Cloud x={-120 + clouds(0)} y={1300} s={1.3} />
          <Cloud x={520 - clouds(1)} y={1420} s={1.2} />
          <Cloud x={-260 + clouds(2)} y={1560} s={1.7} />
          <Cloud x={600 - clouds(0)} y={240} s={0.6} />
        </AbsoluteFill>
        <div style={{ ...center, top: 420, flexDirection: 'column', color: '#fff', textAlign: 'center', textShadow: '0 10px 40px rgba(0,60,140,0.35)' }}>
          <div style={{ padding: '14px 34px', borderRadius: 999, background: 'rgba(255,255,255,0.22)', border: '2px solid rgba(255,255,255,0.6)', fontSize: 38, fontWeight: 800, ...pop(useSpring(24, 12, 150)) }}>DRACK Pro · sekali bayar</div>
          <div style={{ marginTop: 40, fontSize: 168, fontWeight: 900, letterSpacing: -6, lineHeight: 1, fontVariantNumeric: 'tabular-nums', ...rise(tween(f, 36, 50, 0, 1)) }}>Rp {n.toLocaleString('id-ID')}</div>
          <div style={{ position: 'relative', marginTop: 24, fontSize: 60, fontWeight: 700, color: 'rgba(255,255,255,0.85)', ...rise(tween(f, 80, 92, 0, 1)) }}>
            normal{' '}
            <span style={{ position: 'relative' }}>
              Rp 129.000
              <span style={{ position: 'absolute', left: -6, right: -6, top: '52%', height: 7, borderRadius: 4, background: '#ff4d5e', transform: `scaleX(${strike})`, transformOrigin: 'left' }} />
            </span>
          </div>
          <div style={{ marginTop: 40, padding: '18px 40px', borderRadius: 999, background: '#fff', color: '#0b6fd6', fontSize: 46, fontWeight: 900, textShadow: 'none', ...pop(useSpring(104, 10, 160)) }}>Hemat Rp 30.000</div>
          <div style={{ marginTop: 28, fontSize: 44, fontWeight: 700, ...rise(tween(f, 116, 130, 0, 1)) }}>Promo s.d. 27 Des 2026</div>
        </div>
      </AbsoluteFill>
      <Flare at={40} y={620} dur={36} />
      <AbsoluteFill style={{ pointerEvents: 'none' }}>
        <Sparkles at={44} cx={540} cy={620} seed="price" />
        <Sparkles at={100} cx={540} cy={860} n={8} spread={300} seed="hemat" />
      </AbsoluteFill>
      <Sfx name="whoosh" at={0} volume={0.25} />
      <Sfx name="coin" at={40} volume={0.35} />
      <Sfx name="coin" at={78} volume={0.35} />
      <Sfx name="tap" at={88} volume={0.35} />
      <Sfx name="ding" at={104} volume={0.4} />
    </AbsoluteFill>
  );
};

/** 13 · Kolom ketik "drack.site" berubah jadi gelembung chat CTA. */
const Cta: React.FC = () => {
  const f = useF();
  const URL = 'drack.site';
  const s = useSpring(0, 14, 150);
  const morph = tween(f, 64, 76, 0, 1);
  const bubble = useSpring(70, 10, 170);
  return (
    <AbsoluteFill style={{ background: '#f3f8ff' }}>
      <div style={{ position: 'absolute', left: 600, top: 300, width: 700, height: 700, borderRadius: '50%', background: 'radial-gradient(closest-side, rgba(92,194,255,0.7), transparent)', filter: 'blur(30px)' }} />
      {morph < 1 && (
        <div style={{ ...center, top: 900, opacity: 1 - morph, transform: `scale(${1 - morph * 0.3})` }}>
          <div style={{ width: 760, height: 120, borderRadius: 60, background: '#fff', boxShadow: '0 30px 60px -30px rgba(20,30,80,0.45)', display: 'flex', alignItems: 'center', padding: '0 44px', fontSize: 54, fontWeight: 600, color: '#111', opacity: s, transform: `translateY(${(1 - s) * 120}px)` }}>
            <span style={{ color: '#9a9ca5', marginRight: 16 }}>Buka</span>{typed(f, URL, 8, 5)}<Caret />
          </div>
        </div>
      )}
      {f >= 70 && (
        <div style={{ ...center, top: 860, flexDirection: 'column' }}>
          <div style={{ padding: '40px 64px', borderRadius: '70px 70px 70px 18px', background: 'linear-gradient(135deg,#2f7bff,#1d5bff)', color: '#fff', fontSize: 64, fontWeight: 800, boxShadow: '0 40px 80px -30px rgba(30,90,255,0.7)', transform: `scale(${bubble})`, transformOrigin: '0% 100%' }}>Coba di drack.site</div>
          <div style={{ marginTop: 28, fontSize: 38, fontWeight: 600, color: '#4b5563', ...rise(tween(f, 80, 94, 0, 1)) }}>Ada juga di Android</div>
        </div>
      )}
      <KeySfx text={URL} at={8} per={5} />
      <Sfx name="notif" at={70} volume={0.4} />
    </AbsoluteFill>
  );
};

/** 14 · Kartu penutup: logo, nama, tagline. */
const EndCard: React.FC = () => {
  const f = useF();
  return (
    <AbsoluteFill style={{ background: NAVY }}>
      <Leak color="rgba(90,120,255,0.8)" x0={200} x1={880} y={900} size={1300} o={0.35} dur={120} />
      <Bokeh seed="end" n={20} />
      <Flare at={6} y={800} dur={40} rgb="190,210,255" />
      <div style={{ ...center, top: 660, flexDirection: 'column', color: '#fff', textAlign: 'center' }}>
        <Logo size={220} at={2} />
        <div style={{ marginTop: 50, fontSize: 108, fontWeight: 900, letterSpacing: -4 }}><Letters text="DRACK Wallet" at={10} /></div>
        <div style={{ marginTop: 14, fontSize: 40, fontWeight: 500, color: 'rgba(255,255,255,0.7)', ...rise(tween(f, 20, 36, 0, 1)) }}>Android · Web drack.site</div>
        <div style={{ marginTop: 60, padding: '18px 38px', borderRadius: 999, border: '2px solid rgba(255,255,255,0.25)', fontSize: 36, fontWeight: 700, ...rise(tween(f, 30, 46, 0, 1)) }}>Pro Rp 99.000 · s.d. 27 Des 2026</div>
        <div style={{ marginTop: 34, padding: '26px 56px', borderRadius: 999, background: 'linear-gradient(135deg,#2f7bff,#1d5bff)', fontSize: 46, fontWeight: 800, boxShadow: `0 0 ${40 + 20 * Math.sin(f / 8)}px rgba(47,123,255,0.6)`, ...pop(useSpring(40, 11, 150)) }}>Coba di drack.site</div>
      </div>
      <Sfx name="impact" at={2} volume={0.35} />
    </AbsoluteFill>
  );
};

// ───────────────────────── Rangkaian ─────────────────────────

/** Awal adegan dalam ketukan (lihat b()). Adegan Assets digambar di atas Columns selama iris wipe. */
// Tiap adegan ≥ 2,5 dtk dan ≥ panjang VO-nya + ±0,6 dtk (lihat VO_AT).
const CUT = { hook: 0, search: 7, brand: 14, behind: 20, assets: 30, crypto: 42, columns: 62, roles: 67, couple: 79, tunnel: 96, features: 101, theme: 113, themes: 126, catat: 137, done: 145, promo: 150, cta: 166, end: 171 };
export const TIKTOK_AE_FRAMES = b(178);
const IRIS = 18; // frame lokal

/** Transisi masuk: punch = zoom-blur, whip = geser cepat + motion blur arah + speed lines, glitch = irisan RGB. */
type Fx = 'punch' | 'whip' | 'glitch';
type S = { id: string; from: number; dur: number; el: (d: number) => React.ReactNode; fx?: Fx; over?: number };
const span = (a: keyof typeof CUT, z: keyof typeof CUT | null) => ({ from: b(CUT[a]), dur: (z ? b(CUT[z]) : TIKTOK_AE_FRAMES) - b(CUT[a]) });
const SHOTS: S[] = [
  { id: 'hook', ...span('hook', 'search'), el: () => <Hook /> },
  { id: 'search', ...span('search', 'brand'), el: (d) => <Search dur={d} /> },
  { id: 'brand', ...span('brand', 'behind'), el: (d) => <Brand dur={d} />, fx: 'punch' },
  { id: 'behind', ...span('behind', 'assets'), el: () => <Behind />, fx: 'whip' },
  { id: 'crypto', ...span('crypto', 'columns'), el: (d) => <Crypto dur={d} />, fx: 'punch' },
  { id: 'columns', ...span('columns', 'roles'), el: (d) => <Columns dur={d} /> },
  { id: 'assets', ...span('assets', 'crypto'), over: IRIS, el: (d) => <Assets dur={d} />, fx: 'glitch' },
  { id: 'roles', ...span('roles', 'couple'), el: () => <Roles />, fx: 'whip' },
  { id: 'couple', ...span('couple', 'tunnel'), el: (d) => <Couple dur={d} />, fx: 'whip' },
  { id: 'tunnel', ...span('tunnel', 'features'), el: (d) => <Tunnel dur={d} /> },
  { id: 'features', ...span('features', 'theme'), el: () => <Features /> },
  { id: 'theme', ...span('theme', 'themes'), el: (d) => <ThemeScene dur={d} />, fx: 'punch' },
  { id: 'themes', ...span('themes', 'catat'), el: () => <CustomThemes />, fx: 'whip' },
  { id: 'catat', ...span('catat', 'done'), el: () => <Catat />, fx: 'glitch' },
  { id: 'done', ...span('done', 'promo'), el: () => <Done />, fx: 'punch' },
  { id: 'promo', ...span('promo', 'cta'), el: () => <Promo99 /> },
  { id: 'cta', ...span('cta', 'end'), el: () => <Cta />, fx: 'glitch' },
  { id: 'end', ...span('end', null), el: () => <EndCard />, fx: 'whip' },
];

/** Mulai tiap baris VO (frame asli). t2 menyambung ke Brand, t8 mulai di akhir "Tersimpan", t9 menyambung ke kartu penutup. */
const VO_AT: Record<string, number> = {
  t1: 8, t2: b(CUT.search) + 115, t3: b(CUT.behind) + 4, t4: b(CUT.assets) + 8, tk: b(CUT.crypto) + 12, t5: b(CUT.roles) + 12, tp: b(CUT.couple) + 12,
  t6: b(CUT.features), tt: b(CUT.theme) + 12, tq: b(CUT.themes) + 12, t7: b(CUT.catat) + 12, t8: b(CUT.promo) - 40, t9: b(CUT.cta) + 12,
};
const VO = vo as { enabled: boolean; files: Record<string, string>; durations: Record<string, number> };
const SPANS: [string, number, number][] = VO.enabled ? Object.entries(VO_AT).filter(([id]) => VO.files[id]).map(([id, at]) => [id, at, at + Math.round((VO.durations[id] ?? 0) * 60)]) : [];

/** Transisi masuk adegan (frame lokal, jadi ikut diperlambat). */
const Enter: React.FC<{ id: string; fx?: Fx; children: React.ReactNode }> = ({ id, fx, children }) => {
  const f = useF();
  if (fx === 'punch') {
    const p = tween(f, 0, 10, 1, 0);
    return <AbsoluteFill style={{ transform: `scale(${1 + 0.1 * p})`, filter: p > 0.02 ? `blur(${p * 10}px)` : undefined }}>{children}</AbsoluteFill>;
  }
  if (fx === 'whip') {
    const p = tween(f, 0, 12, 1, 0);
    return (
      <AbsoluteFill>
        <svg width="0" height="0" style={{ position: 'absolute' }}><filter id={`mb-${id}`} x="-20%" y="0" width="140%" height="100%"><feGaussianBlur stdDeviation={`${p * 60} 0`} /></filter></svg>
        <AbsoluteFill style={{ transform: `translateX(${p * 520}px)`, filter: p > 0.02 ? `url(#mb-${id})` : undefined }}>{children}</AbsoluteFill>
        {p > 0.02 && Array.from({ length: 16 }).map((_, i) => {
          const r = (k: string) => random(`${id}-line-${i}-${k}`);
          return <div key={i} style={{ position: 'absolute', top: r('y') * 1920, left: -400 + (1 - p) * 1600 * (0.6 + r('v')), width: 300 + r('w') * 700, height: 2 + r('h') * 5, borderRadius: 4, background: 'linear-gradient(90deg, transparent, rgba(255,255,255,0.85))', opacity: p * (0.4 + r('o') * 0.6) }} />;
        })}
      </AbsoluteFill>
    );
  }
  if (fx === 'glitch' && f < 10) {
    // salinan adegan dalam irisan horizontal yang bergeser; salinan dibisukan (Mute) agar SFX tidak berlipat
    const k = 1 - f / 10;
    const bands = 8;
    return (
      <AbsoluteFill>
        {children}
        <Mute.Provider value>
          {Array.from({ length: bands }).map((_, i) => {
            const r = (q: string) => random(`${id}-g-${i}-${q}-${Math.floor(f / 2)}`);
            const top = (i / bands) * 100, bottom = 100 - ((i + 1) / bands) * 100;
            return (
              <AbsoluteFill key={i} style={{ clipPath: `inset(${top}% 0 ${bottom}% 0)`, transform: `translateX(${(r('x') - 0.5) * 260 * k}px)` }}>{children}</AbsoluteFill>
            );
          })}
        </Mute.Provider>
        {[0, 1, 2].map((i) => {
          const r = (q: string) => random(`${id}-bar-${i}-${q}-${Math.floor(f / 2)}`);
          return <div key={i} style={{ position: 'absolute', left: 0, right: 0, top: r('y') * 1920, height: 10 + r('h') * 60, background: i === 1 ? 'rgba(255,0,140,0.4)' : 'rgba(0,240,255,0.4)', mixBlendMode: 'screen', opacity: k }} />;
        })}
      </AbsoluteFill>
    );
  }
  return <AbsoluteFill>{children}</AbsoluteFill>;
};

/** Pulsa RGB split di tiap potongan keras + kata hook (frame asli). */
const RGB_AT = [...Object.values(CUT).filter((n) => n > 0).map(b), 108, 162];
const rgbAmount = (f: number) => RGB_AT.reduce((m, c) => Math.max(m, interpolate(f - c, [0, 3, 16], [0, 1, 0], clamp)), 0) * 16;
/** Guncangan kamera saat impact (frame asli). */
const SHAKE_AT = [b(CUT.assets), b(CUT.features), b(CUT.catat), b(CUT.end) + 3];
const shake = (f: number) => {
  const a = SHAKE_AT.reduce((m, c) => Math.max(m, interpolate(f - c, [0, 2, 20], [0, 1, 0], clamp)), 0) * 16;
  return a > 0.2 ? `translate(${Math.sin(f * 2.1) * a}px, ${Math.cos(f * 2.7) * a}px) rotate(${Math.sin(f * 1.3) * a * 0.04}deg)` : undefined;
};

/** SVG filter pemisah kanal R/B (chromatic aberration), offset per frame. */
const RgbFilter: React.FC<{ d: number }> = ({ d }) => (
  <svg width="0" height="0" style={{ position: 'absolute' }}>
    <filter id="rgb" x="0" y="0" width="100%" height="100%" colorInterpolationFilters="sRGB">
      <feColorMatrix in="SourceGraphic" type="matrix" values="1 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 1 0" result="r" />
      <feOffset in="r" dx={d} dy={d * 0.15} result="ro" />
      <feColorMatrix in="SourceGraphic" type="matrix" values="0 0 0 0 0  0 1 0 0 0  0 0 0 0 0  0 0 0 1 0" result="g" />
      <feColorMatrix in="SourceGraphic" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 1 0 0  0 0 0 1 0" result="bl" />
      <feOffset in="bl" dx={-d} dy={-d * 0.15} result="bo" />
      <feBlend in="ro" in2="g" mode="screen" result="rg" />
      <feBlend in="rg" in2="bo" mode="screen" />
    </filter>
  </svg>
);

/** Grain film halus + vinyet, digambar setengah resolusi lalu diperbesar. */
const Grain: React.FC = () => {
  const f = useCurrentFrame();
  return (
    <AbsoluteFill style={{ pointerEvents: 'none' }}>
      <svg width="540" height="960" style={{ position: 'absolute', left: 0, top: 0, transform: 'scale(2)', transformOrigin: '0 0', opacity: 0.09, mixBlendMode: 'overlay' }}>
        <filter id="g"><feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="2" seed={Math.floor(f / 2) % 12} /></filter>
        <rect width="540" height="960" filter="url(#g)" />
      </svg>
      <AbsoluteFill style={{ background: 'radial-gradient(120% 90% at 50% 50%, transparent 60%, rgba(0,0,0,0.28) 100%)' }} />
    </AbsoluteFill>
  );
};

const music = (f: number) => {
  let duck = 0;
  for (const [, a, z] of SPANS) duck = Math.max(duck, interpolate(f, [a - 12, a, z, z + 18], [0, 1, 1, 0], clamp));
  // VO ±8 LU di atas musik saat duck (diukur dengan ebur128)
  return (0.6 - 0.18 * duck) * interpolate(f, [0, 10, TIKTOK_AE_FRAMES - 90, TIKTOK_AE_FRAMES], [0, 1, 1, 0], clamp);
};

export const TikTokAE: React.FC = () => {
  const f = useCurrentFrame();
  const d = rgbAmount(f);
  return (
  <AbsoluteFill style={{ background: '#000', fontFamily: FONT }}>
    <Audio src={staticFile('music/tiktok-bed.mp3')} volume={music} />
    <RgbFilter d={d} />
    <AbsoluteFill style={{ transform: shake(f), filter: d > 0.5 ? 'url(#rgb)' : undefined }}>
    {SHOTS.map((s) => (
      <Sequence key={s.id} from={s.from} durationInFrames={s.dur + Math.round((s.over ?? 0) * SLOW)} name={s.id}>
        <Enter id={s.id} fx={s.fx}>{s.el(s.dur / SLOW + (s.over ?? 0))}</Enter>
      </Sequence>
    ))}
    </AbsoluteFill>
    {SHOTS.filter((s) => s.fx === 'glitch').map((s) => <Sfx key={'g' + s.id} name="glitch" at={s.from} volume={0.5} raw />)}
    {SHOTS.filter((s) => s.fx === 'whip').map((s) => <Sfx key={'w' + s.id} name="whip" at={s.from} volume={0.45} raw />)}
    <Sfx name="impact" at={b(CUT.features)} volume={0.3} raw />
    {SPANS.map(([id, at]) => <Sequence key={id} from={at} layout="none" name={`vo-${id}`}><Audio src={staticFile(VO.files[id])} volume={0.7} /></Sequence>)}
    <Grain />
  </AbsoluteFill>
  );
};
