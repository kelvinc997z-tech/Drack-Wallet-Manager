import React from 'react';
import { useCurrentFrame } from 'remotion';

export type Mood = 'happy' | 'sad' | 'confused' | 'neutral' | 'wow';
/** [bahu, siku] dalam derajat. 0 = lurus ke bawah, positif = ke luar/atas, negatif = menyilang ke depan badan. */
export type Arm = [number, number];

export type Look = { skin: string; hair: string; top: string; pants: string; shoe: string; longHair: boolean };
export const DITA: Look = { skin: '#F2C29B', hair: '#2B1B14', top: '#1463FF', pants: '#0A2A57', shoe: '#FFFFFF', longHair: true };
export const RAKA: Look = { skin: '#C98B5F', hair: '#16110E', top: '#1F9D55', pants: '#2A2F3A', shoe: '#F5F5F5', longHair: false };

/**
 * Karakter flat (SVG 400×900) yang digerakkan dari props per frame.
 * x = titik tengah, y = posisi telapak kaki di kanvas 1080×1920.
 */
export const Person: React.FC<{
  x: number; y: number; scale?: number; look?: Look; mood?: Mood;
  armL?: Arm; armR?: Arm; phone?: boolean; legSwing?: number; lean?: number; lookX?: number; flip?: boolean; seed?: number;
}> = ({ x, y, scale = 1, look = DITA, mood = 'neutral', armL = [8, 6], armR = [8, 6], phone, legSwing = 0, lean = 0, lookX = 0, flip, seed = 0 }) => {
  const f = useCurrentFrame() + seed;
  const blink = (f % 157) < 6 ? 0.12 : 1;
  const breathe = 1 + 0.012 * Math.sin(f / 18);
  const w = 400 * scale, h = 900 * scale;
  const ex = lookX * 8;

  const arm = (side: 'l' | 'r', [a, e]: Arm, withPhone?: boolean) => {
    const sx = side === 'l' ? 146 : 254, sy = 352;
    const s = side === 'l' ? 1 : -1; // tangan kanan dicerminkan agar "ke luar" selalu positif
    return (
      <g transform={`rotate(${a * s} ${sx} ${sy})`}>
        <rect x={sx - 20} y={sy - 10} width={40} height={128} rx={20} fill={look.top} />
        <g transform={`rotate(${e * s} ${sx} ${sy + 110})`}>
          <rect x={sx - 17} y={sy + 100} width={34} height={112} rx={17} fill={look.skin} />
          <rect x={sx - 19} y={sy + 96} width={38} height={36} rx={14} fill={look.top} />
          <circle cx={sx} cy={sy + 214} r={21} fill={look.skin} />
          {withPhone && (
            <g transform={`rotate(${-(a + e) * s} ${sx} ${sy + 214})`}>
              <rect x={sx - 34} y={sy + 150} width={68} height={120} rx={12} fill="#0B0D12" />
              <rect x={sx - 28} y={sy + 158} width={56} height={102} rx={7} fill="#1463FF" />
              <circle cx={sx} cy={sy + 205} r={13} fill="#fff" opacity={0.9} />
            </g>
          )}
        </g>
      </g>
    );
  };

  const brows: Record<Mood, [number, number]> = { happy: [-6, 6], sad: [16, -16], confused: [-14, 4], neutral: [0, 0], wow: [-10, 10] };
  const [bl, br] = brows[mood];
  const browY = mood === 'wow' ? 186 : 194;
  const mouth = {
    happy: <path d="M168 262 Q200 304 232 262 Z" fill="#7A2230" />,
    sad: <path d="M174 286 Q200 266 226 286" stroke="#5A2A22" strokeWidth={7} fill="none" strokeLinecap="round" />,
    confused: <path d="M174 278 Q187 268 200 278 T226 276" stroke="#5A2A22" strokeWidth={7} fill="none" strokeLinecap="round" />,
    neutral: <path d="M180 276 L220 276" stroke="#5A2A22" strokeWidth={7} strokeLinecap="round" />,
    wow: <ellipse cx={200} cy={278} rx={15} ry={20} fill="#7A2230" />,
  }[mood];

  return (
    <div style={{ position: 'absolute', left: x - w / 2, top: y - h, width: w, height: h, transform: `${flip ? 'scaleX(-1) ' : ''}rotate(${lean}deg)`, transformOrigin: '50% 100%' }}>
      <svg viewBox="0 0 400 900" width={w} height={h} style={{ overflow: 'visible' }}>
        <ellipse cx={200} cy={892} rx={120} ry={14} fill="rgba(0,0,0,0.16)" />
        {/* kaki */}
        {[[176, legSwing], [224, -legSwing]].map(([hx, sw], i) => (
          <g key={i} transform={`rotate(${sw} ${hx} 590)`}>
            <rect x={hx - 24} y={580} width={48} height={270} rx={22} fill={look.pants} />
            <rect x={hx - 30} y={842} width={i ? 70 : 70} height={34} rx={17} fill={look.shoe} transform={i ? undefined : `translate(-10 0)`} />
          </g>
        ))}
        {/* rambut belakang (panjang) */}
        {look.longHair && <path d="M104 214 Q98 106 200 100 Q302 106 296 214 L300 330 Q250 350 200 340 Q150 350 100 330 Z" fill={look.hair} />}
        {/* badan */}
        <g transform={`scale(1 ${breathe})`} style={{ transformOrigin: '200px 600px' }}>
          <path d="M138 340 Q200 318 262 340 L276 604 Q200 622 124 604 Z" fill={look.top} />
          <path d="M178 334 Q200 352 222 334" stroke="rgba(255,255,255,0.55)" strokeWidth={6} fill="none" strokeLinecap="round" />
          <rect x={186} y={300} width={28} height={40} rx={10} fill={look.skin} />
        </g>
        {/* kepala */}
        <g transform={`translate(${lookX * 4} 0)`}>
          <circle cx={108} cy={232} r={18} fill={look.skin} />
          <circle cx={292} cy={232} r={18} fill={look.skin} />
          <circle cx={200} cy={215} r={92} fill={look.skin} />
          {look.longHair
            ? <path d="M108 222 Q104 116 200 112 Q296 116 292 222 Q276 160 214 150 Q190 186 124 196 Q114 206 108 222 Z" fill={look.hair} />
            : <path d="M110 206 Q108 112 200 110 Q292 112 290 206 Q270 156 200 160 Q130 156 110 206 Z" fill={look.hair} />}
          <g transform={`translate(${ex} 0)`}>
            <ellipse cx={166} cy={228} rx={10} ry={13 * blink} fill="#1D1412" />
            <ellipse cx={234} cy={228} rx={10} ry={13 * blink} fill="#1D1412" />
            <circle cx={169} cy={223} r={3.4 * blink} fill="#fff" />
            <circle cx={237} cy={223} r={3.4 * blink} fill="#fff" />
          </g>
          <rect x={148} y={browY} width={36} height={8} rx={4} fill={look.hair} transform={`rotate(${bl} 166 ${browY + 4})`} />
          <rect x={216} y={browY} width={36} height={8} rx={4} fill={look.hair} transform={`rotate(${br} 234 ${browY + 4})`} />
          {mood === 'happy' && <><circle cx={150} cy={258} r={13} fill="#FF7A8A" opacity={0.45} /><circle cx={250} cy={258} r={13} fill="#FF7A8A" opacity={0.45} /></>}
          {mouth}
          {(mood === 'sad' || mood === 'confused') && (
            <path d={`M292 ${150 + 6 * Math.sin(f / 10)} q12 20 0 30 q-12 -10 0 -30 Z`} fill="#7FC8FF" />
          )}
        </g>
        {arm('l', armL)}
        {arm('r', armR, phone)}
      </svg>
    </div>
  );
};
