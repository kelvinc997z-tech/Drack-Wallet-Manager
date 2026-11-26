import React from 'react';
import { AbsoluteFill, Audio, Img, Sequence, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import '../Promo'; // memuat font Inter (efek samping)
import { Sfx } from '../components';
import { FONT } from '../theme';
import { Arm, DITA, Person, RAKA } from './Person';
import vo from './vo-manifest.json';

/** Video promosi 60 dtk bergaya motion graphic dengan karakter "Dita". Naskah: story-vo-script.json. */
const K = { navy: '#0A1F44', blue: '#1463FF', sky: '#DCE8FF', cream: '#FFF6E9', mint: '#5BE6A8', green: '#1F9D55', red: '#E5484D', amber: '#FFB547', ink: '#0B1220', mute: '#5B6475' };
const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;
const lerp = (f: number, a: number, b: number, from: number, to: number) => interpolate(f, [a, b], [from, to], clamp);
const useS = (delay = 0, damping = 14) => { const f = useCurrentFrame(); const { fps } = useVideoConfig(); return spring({ frame: f - delay, fps, config: { damping, stiffness: 120, mass: 0.8 } }); };
/** Gerak lengan bertahap: daftar [frame, bahu, siku]. */
const armAt = (f: number, keys: [number, number, number][]): Arm => [
  interpolate(f, keys.map((k) => k[0]), keys.map((k) => k[1]), clamp),
  interpolate(f, keys.map((k) => k[0]), keys.map((k) => k[2]), clamp),
];

const Bg: React.FC<{ color: string; dot?: string }> = ({ color, dot = 'rgba(255,255,255,0.08)' }) => {
  const f = useCurrentFrame();
  return (
    <AbsoluteFill style={{ background: color }}>
      {[[180, 420, 260], [920, 760, 340], [260, 1500, 300], [880, 1700, 220]].map(([x, y, r], i) => (
        <div key={i} style={{ position: 'absolute', left: x - r, top: y - r + 18 * Math.sin(f / 40 + i), width: r * 2, height: r * 2, borderRadius: '50%', background: dot }} />
      ))}
    </AbsoluteFill>
  );
};

const Title: React.FC<{ kicker?: string; text: string; dark?: boolean; at?: number }> = ({ kicker, text, dark, at = 8 }) => {
  const a = useS(at), b = useS(at + 8);
  const ink = dark ? '#fff' : K.ink;
  return (
    <div style={{ position: 'absolute', top: 170, left: 80, right: 80, fontFamily: FONT, color: ink }}>
      {kicker && <div style={{ fontSize: 34, fontWeight: 700, color: dark ? K.mint : K.blue, letterSpacing: 1, opacity: a, transform: `translateY(${(1 - a) * 24}px)` }}>{kicker}</div>}
      <div style={{ marginTop: 14, fontSize: 86, fontWeight: 800, lineHeight: 1.04, letterSpacing: -2.5, opacity: b, transform: `translateY(${(1 - b) * 30}px)` }}>{text}</div>
    </div>
  );
};

const Card: React.FC<{ x: number; y: number; w: number; s?: number; rot?: number; children: React.ReactNode; bg?: string }> = ({ x, y, w, s = 1, rot = 0, children, bg = '#fff' }) => (
  <div style={{ position: 'absolute', left: x, top: y, width: w, background: bg, borderRadius: 32, padding: 28, fontFamily: FONT, boxShadow: '0 30px 60px -24px rgba(10,20,50,0.45)', opacity: Math.min(1, s), transform: `scale(${0.6 + 0.4 * s}) rotate(${rot}deg)`, transformOrigin: 'center' }}>
    {children}
  </div>
);

const Receipt: React.FC<{ x: number; y: number; rot: number; amount: string }> = ({ x, y, rot, amount }) => (
  <div style={{ position: 'absolute', left: x, top: y, width: 170, padding: '20px 18px 26px', background: '#fff', transform: `rotate(${rot}deg)`, fontFamily: FONT, boxShadow: '0 16px 30px -12px rgba(0,0,0,0.35)', clipPath: 'polygon(0 0,100% 0,100% 92%,90% 100%,80% 92%,70% 100%,60% 92%,50% 100%,40% 92%,30% 100%,20% 92%,10% 100%,0 92%)' }}>
    {[70, 90, 60].map((w, i) => <div key={i} style={{ height: 10, width: `${w}%`, background: '#E2E5EA', borderRadius: 5, marginBottom: 10 }} />)}
    <div style={{ fontSize: 26, fontWeight: 800, color: K.ink }}>{amount}</div>
  </div>
);

const Pill: React.FC<{ x: number; y: number; s: number; color: string; text: string }> = ({ x, y, s, color, text }) => (
  <div style={{ position: 'absolute', left: x, top: y, opacity: s, transform: `scale(${0.7 + 0.3 * s})`, display: 'flex', alignItems: 'center', gap: 14, background: '#fff', borderRadius: 999, padding: '18px 28px', fontFamily: FONT, fontSize: 30, fontWeight: 700, color: K.ink, boxShadow: '0 18px 36px -16px rgba(0,0,0,0.4)', whiteSpace: 'nowrap' }}>
    <span style={{ width: 18, height: 18, borderRadius: 9, background: color }} />{text}
  </div>
);

/* 1 — tanggal tua */
const S1: React.FC = () => {
  const f = useCurrentFrame();
  const day = Math.round(lerp(f, 20, 110, 25, 28));
  const moth = lerp(f, 150, 330, 0, 1);
  return (
    <AbsoluteFill>
      <Bg color={K.navy} />
      <Title kicker="Akhir bulan" text="Gaji kok sudah habis?" dark />
      <Card x={700} y={560} w={250} s={useS(14)} rot={6}>
        <div style={{ background: K.red, color: '#fff', textAlign: 'center', borderRadius: 14, fontWeight: 700, fontSize: 28, padding: 8 }}>NOVEMBER</div>
        <div style={{ textAlign: 'center', fontSize: 130, fontWeight: 800, color: K.ink, lineHeight: 1.1 }}>{day}</div>
      </Card>
      <Person x={480} y={1780} scale={1.15} mood={f < 120 ? 'neutral' : 'sad'} armL={[22, -95]} armR={[22, -95]} lookX={f < 120 ? 0.6 : 0} />
      {/* dompet kosong */}
      <div style={{ position: 'absolute', left: 380, top: 1240, width: 200, height: 130, borderRadius: 22, background: '#8A5A3B', transform: `rotate(${3 * Math.sin(f / 7)}deg)`, boxShadow: '0 14px 30px -10px rgba(0,0,0,0.5)' }}>
        <div style={{ position: 'absolute', left: 0, right: 0, top: 0, height: 44, borderRadius: '22px 22px 6px 6px', background: '#6E4529' }} />
      </div>
      {moth > 0 && (
        <svg width={90} height={60} style={{ position: 'absolute', left: 450 + 260 * moth + 30 * Math.sin(f / 9), top: 1200 - 520 * moth }}>
          <ellipse cx={45} cy={32} rx={8} ry={16} fill="#D9CBB5" />
          <ellipse cx={24} cy={30} rx={22} ry={14 * (0.4 + 0.6 * Math.abs(Math.sin(f / 3)))} fill="#EDE3D2" />
          <ellipse cx={66} cy={30} rx={22} ry={14 * (0.4 + 0.6 * Math.abs(Math.sin(f / 3)))} fill="#EDE3D2" />
        </svg>
      )}
      <Sfx name="pop" at={150} volume={0.25} />
    </AbsoluteFill>
  );
};

/* 2 — kacau */
const S2: React.FC = () => {
  const f = useCurrentFrame();
  const shake = 6 * Math.sin(f / 2.5) * lerp(f, 60, 120, 0, 1);
  const items = [
    { at: 30, el: (s: number) => <Pill x={90} y={560} s={s} color={K.red} text="Tagihan listrik jatuh tempo!" /> },
    { at: 80, el: (s: number) => <Pill x={330} y={690} s={s} color={K.amber} text="Utang ke Budi belum dicatat" /> },
    { at: 130, el: (s: number) => <Pill x={120} y={820} s={s} color={K.blue} text="Langganan otomatis terpotong" /> },
  ];
  return (
    <AbsoluteFill>
      <Bg color="#2A1640" />
      <Title text="Semua berantakan." dark />
      {[[90, 1000, -14, 'Rp 54.000'], [790, 980, 12, 'Rp 120.000'], [120, 1400, 9, 'Rp 32.500'], [800, 1380, -8, 'Rp 450.000']].map(([x, y, r, a], i) => (
        <Receipt key={i} x={(x as number) + 20 * Math.sin(f / 20 + i)} y={(y as number) + 30 * Math.cos(f / 25 + i)} rot={(r as number) + 10 * Math.sin(f / 30 + i)} amount={a as string} />
      ))}
      {items.map((it, i) => <React.Fragment key={i}>{it.el(useS(it.at))}<Sfx name="notif" at={it.at} volume={0.2} /></React.Fragment>)}
      <div style={{ position: 'absolute', inset: 0, transform: `translateX(${shake}px)` }}>
        <Person x={540} y={1800} scale={1.05} mood="confused" armL={[150, 40]} armR={[150, 40]} lookX={Math.sin(f / 15)} />
      </div>
    </AbsoluteFill>
  );
};

/* 3 — kenal DRACK */
const S3: React.FC = () => {
  const f = useCurrentFrame();
  const burst = useS(150, 10);
  const arm = armAt(f, [[0, 8, 6], [60, -10, -120], [420, -10, -120]]);
  return (
    <AbsoluteFill>
      <Bg color={K.blue} />
      <Title kicker="Sampai akhirnya…" text="Dita pakai DRACK Wallet." dark at={10} />
      {/* sinar */}
      <div style={{ position: 'absolute', left: 540 - 520, top: 960 - 520, width: 1040, height: 1040, opacity: burst * 0.5, transform: `rotate(${f / 3}deg) scale(${burst})` }}>
        {Array.from({ length: 12 }).map((_, i) => (
          <div key={i} style={{ position: 'absolute', left: 500, top: 0, width: 40, height: 520, background: 'rgba(255,255,255,0.25)', transformOrigin: '20px 520px', transform: `rotate(${i * 30}deg)`, clipPath: 'polygon(0 0,100% 0,60% 100%,40% 100%)' }} />
        ))}
      </div>
      <div style={{ position: 'absolute', left: 540 - 130, top: 830, width: 260, height: 260, transform: `scale(${burst}) rotate(${(1 - burst) * -30}deg)` }}>
        <Img src={staticFile('logo.png')} style={{ width: 260, height: 260, borderRadius: 60, boxShadow: '0 30px 80px -20px rgba(0,0,0,0.5)' }} />
      </div>
      <Person x={540} y={1840} scale={0.95} mood={f < 140 ? 'wow' : 'happy'} armL={[10, 8]} armR={arm} phone lean={f > 150 ? 2 * Math.sin(f / 12) : 0} />
      <Sfx name="riser" at={70} volume={0.25} />
      <Sfx name="impact" at={150} volume={0.3} />
    </AbsoluteFill>
  );
};

/* 4 — catat + kategori */
const S4: React.FC = () => {
  const f = useCurrentFrame();
  const phone = useS(6);
  const typed = 'Rp 54.000'.slice(0, Math.max(0, Math.floor((f - 40) / 6)));
  const segs = [[K.blue, 0.38], [K.amber, 0.24], [K.green, 0.2], [K.red, 0.18]] as const;
  const grow = lerp(f, 200, 300, 0, 1);
  let acc = 0;
  return (
    <AbsoluteFill>
      <Bg color={K.cream} dot="rgba(20,99,255,0.07)" />
      <Title kicker="Catat dalam detik" text="Rapi per kategori." />
      <div style={{ position: 'absolute', left: 520, top: 560, width: 470, height: 960, borderRadius: 64, background: '#0B0D12', padding: 18, opacity: phone, transform: `translateY(${(1 - phone) * 200}px)`, boxShadow: '0 40px 90px -30px rgba(0,0,0,0.5)' }}>
        <div style={{ width: '100%', height: '100%', borderRadius: 48, background: '#F4F6FA', padding: 30, fontFamily: FONT, overflow: 'hidden' }}>
          <div style={{ fontSize: 26, color: K.mute, fontWeight: 600 }}>Pengeluaran</div>
          <div style={{ fontSize: 60, fontWeight: 800, color: K.ink, height: 76 }}>{typed}<span style={{ opacity: f % 30 < 15 ? 1 : 0 }}>|</span></div>
          <div style={{ display: 'flex', gap: 10, marginTop: 14 }}>
            {['Makan', 'Transport', 'Hiburan'].map((c, i) => (
              <div key={c} style={{ padding: '12px 18px', borderRadius: 999, fontSize: 22, fontWeight: 700, background: i === 0 && f > 110 ? K.blue : '#E3E8F2', color: i === 0 && f > 110 ? '#fff' : K.ink }}>{c}</div>
            ))}
          </div>
          <svg viewBox="0 0 200 200" width={300} height={300} style={{ display: 'block', margin: '40px auto 0' }}>
            {segs.map(([c, v], i) => {
              const len = v * grow * 471, off = -acc * grow * 471;
              acc += v;
              return <circle key={i} cx={100} cy={100} r={75} fill="none" stroke={c} strokeWidth={34} strokeDasharray={`${len} 471`} strokeDashoffset={off} transform="rotate(-90 100 100)" />;
            })}
            <text x={100} y={110} textAnchor="middle" fontSize={26} fontWeight={800} fill={K.ink} fontFamily={FONT}>{Math.round(grow * 100)}%</text>
          </svg>
          {[['Makan siang', 'Rp 54.000', 140], ['Ojek', 'Rp 18.000', 175], ['Bioskop', 'Rp 50.000', 210]].map(([n, a, at], i) => {
            const s = useS(at as number);
            return (
              <div key={i} style={{ display: 'flex', justifyContent: 'space-between', marginTop: 16, padding: '18px 20px', background: '#fff', borderRadius: 20, fontSize: 26, fontWeight: 700, color: K.ink, opacity: s, transform: `translateX(${(1 - s) * 120}px)` }}>
                <span>{n}</span><span style={{ color: K.red }}>-{a}</span>
              </div>
            );
          })}
        </div>
      </div>
      <Person x={280} y={1800} scale={0.92} mood="happy" armL={[8, 6]} armR={armAt(f, [[0, -10, -120], [40, -10, -125], [60, -10, -115], [80, -10, -125]])} phone />
      {[60, 72, 84, 96, 108, 120].map((t) => <Sfx key={t} name="key" at={t} volume={0.12} />)}
      <Sfx name="tap" at={110} volume={0.3} />
      <Sfx name="ding" at={200} volume={0.2} />
    </AbsoluteFill>
  );
};

/* 5 — Planner + pengingat */
const S5: React.FC = () => {
  const f = useCurrentFrame();
  const card = useS(8);
  const ring = f > 170 && f < 260 ? 18 * Math.sin(f / 2) : 0;
  const marks: Record<number, [string, string]> = { 5: [K.blue, 'SPP'], 12: [K.green, 'Gaji'], 20: [K.amber, 'Galon'], 25: [K.red, 'Listrik'] };
  return (
    <AbsoluteFill>
      <Bg color={K.sky} dot="rgba(20,99,255,0.08)" />
      <Title kicker="Planner" text="Tagihan tak lagi lupa." />
      <Card x={90} y={540} w={900} s={card}>
        <div style={{ fontSize: 34, fontWeight: 800, color: K.ink, marginBottom: 18 }}>Desember</div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)', gap: 10 }}>
          {Array.from({ length: 28 }).map((_, i) => {
            const d = i + 1, m = marks[d];
            const s = m ? useS(40 + Object.keys(marks).indexOf(String(d)) * 22) : 1;
            return (
              <div key={d} style={{ height: 96, borderRadius: 18, background: m ? m[0] : '#F1F4F9', color: m ? '#fff' : K.mute, fontSize: 26, fontWeight: 700, padding: 10, transform: m ? `scale(${0.7 + 0.3 * s})` : undefined }}>
                {d}
                {m && <div style={{ fontSize: 18, marginTop: 6 }}>{m[1]}</div>}
              </div>
            );
          })}
        </div>
      </Card>
      {/* lonceng pengingat */}
      <div style={{ position: 'absolute', left: 800, top: 1180, transform: `scale(${useS(160)}) rotate(${ring}deg)`, transformOrigin: '50% 10%' }}>
        <svg width={150} height={160} viewBox="0 0 150 160">
          <path d="M75 12 C38 12 30 50 30 82 L18 118 L132 118 L120 82 C120 50 112 12 75 12 Z" fill={K.amber} />
          <circle cx={75} cy={134} r={16} fill={K.amber} />
        </svg>
      </div>
      <Pill x={420} y={1380} s={useS(190)} color={K.red} text="Listrik besok · Rp 450.000" />
      <Person x={250} y={1830} scale={0.9} mood="happy" armL={[8, 6]} armR={armAt(f, [[0, 8, 6], [200, 8, 6], [230, 140, 30], [420, 140, 30]])} />
      <Sfx name="pop" at={40} volume={0.15} />
      <Sfx name="notif" at={170} volume={0.3} />
    </AbsoluteFill>
  );
};

/* 6 — Klepon AI */
const S6: React.FC = () => {
  const f = useCurrentFrame();
  const score = Math.round(lerp(f, 60, 200, 48, 82));
  const p = (score - 0) / 100;
  return (
    <AbsoluteFill>
      <Bg color="#0E2A22" dot="rgba(91,230,168,0.07)" />
      <Title kicker="Klepon AI" text="Saran hemat yang masuk akal." dark />
      <Card x={140} y={600} w={800} s={useS(10)}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 30 }}>
          <svg viewBox="0 0 200 120" width={260} height={156}>
            <path d="M20 110 A80 80 0 0 1 180 110" stroke="#E6EAF0" strokeWidth={22} fill="none" strokeLinecap="round" />
            <path d="M20 110 A80 80 0 0 1 180 110" stroke={score > 70 ? K.green : K.amber} strokeWidth={22} fill="none" strokeLinecap="round" strokeDasharray={`${p * 251} 251`} />
            <text x={100} y={104} textAnchor="middle" fontSize={44} fontWeight={800} fill={K.ink} fontFamily={FONT}>{score}</text>
          </svg>
          <div>
            <div style={{ fontSize: 28, color: K.mute, fontWeight: 600 }}>Skor kesehatan</div>
            <div style={{ fontSize: 46, fontWeight: 800, color: score > 70 ? K.green : K.ink }}>{score > 70 ? 'Sehat' : 'Cukup'}</div>
          </div>
        </div>
      </Card>
      {[['Kopi kekinian naik 40% bulan ini.', 220], ['Kurangi 3 gelas/minggu, hemat Rp 300 rb.', 270]].map(([t, at], i) => {
        const s = useS(at as number);
        return (
          <div key={i} style={{ position: 'absolute', left: 90 + i * 40, top: 1000 + i * 170, maxWidth: 600, background: i ? K.mint : '#fff', color: K.ink, borderRadius: '32px 32px 32px 8px', padding: '26px 32px', fontFamily: FONT, fontSize: 34, fontWeight: 700, opacity: s, transform: `translateY(${(1 - s) * 40}px)` }}>{t}</div>
        );
      })}
      <Person x={900} y={1880} scale={0.7} mood="happy" armL={[8, 6]} armR={[-10, -120]} phone lean={2 * Math.sin(f / 14)} />
      <Sfx name="pop" at={220} volume={0.2} />
      <Sfx name="pop" at={270} volume={0.2} />
    </AbsoluteFill>
  );
};

/* 7 — rekening, kantong, crypto & ETF */
const S7: React.FC = () => {
  const f = useCurrentFrame();
  const assets = [['BTC', '#F7931A', 1_520_000_000, 0.004], ['ETH', '#627EEA', 52_400_000, 0.006], ['SPY', K.ink, 9_650_000, 0.003]] as const;
  const line = Array.from({ length: 12 }, (_, i) => 150 - i * 9 - 18 * Math.sin(i * 1.3));
  const draw = lerp(f, 150, 300, 0, 1);
  return (
    <AbsoluteFill>
      <Bg color={K.cream} dot="rgba(247,147,26,0.08)" />
      <Title kicker="Investasi" text="Semua aset, harga live." />
      {[['BCA', K.blue, 'Rp 12.450.000', 20], ['Kantong Liburan', K.green, 'Rp 3.200.000', 36]].map(([n, c, v, at], i) => (
        <Card key={i} x={90} y={540 + i * 170} w={900} s={useS(at as number)} bg={c as string}>
          <div style={{ display: 'flex', justifyContent: 'space-between', color: '#fff', fontSize: 36, fontWeight: 800 }}><span>{n}</span><span>{v}</span></div>
        </Card>
      ))}
      {assets.map(([s, c, base, vol], i) => {
        const sp = useS(80 + i * 16);
        const price = base * (1 + vol * Math.sin(f / 11 + i * 2));
        const up = Math.cos(f / 11 + i * 2) >= 0;
        return (
          <div key={s} style={{ position: 'absolute', left: 90 + i * 305, top: 900, width: 290, padding: 24, borderRadius: 28, background: '#fff', fontFamily: FONT, opacity: sp, transform: `translateY(${(1 - sp) * 60}px)`, boxShadow: '0 20px 40px -20px rgba(0,0,0,0.3)' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <span style={{ width: 52, height: 52, borderRadius: 26, background: c, color: '#fff', display: 'grid', placeItems: 'center', fontSize: 18, fontWeight: 800 }}>{s}</span>
              <span style={{ fontSize: 30, fontWeight: 800, color: K.ink }}>{s}</span>
            </div>
            <div style={{ marginTop: 14, fontSize: 26, fontWeight: 800, color: K.ink }}>Rp {Math.round(price).toLocaleString('id-ID')}</div>
            <div style={{ fontSize: 22, fontWeight: 700, color: up ? K.green : K.red }}>{up ? '▲' : '▼'} live</div>
          </div>
        );
      })}
      <svg viewBox="0 0 330 170" width={560} height={290} style={{ position: 'absolute', left: 460, top: 1150 }}>
        <polyline points={line.map((y, i) => `${i * 30},${y}`).join(' ')} fill="none" stroke={K.green} strokeWidth={8} strokeLinecap="round" strokeLinejoin="round" pathLength={1} strokeDasharray={`${draw} 1`} />
      </svg>
      <Person x={260} y={1840} scale={0.9} mood="happy" armL={[8, 6]} armR={armAt(f, [[0, 8, 6], [150, 8, 6], [180, 140, 30], [420, 140, 30]])} lean={-3} />
      <Sfx name="coin" at={80} volume={0.2} />
      <Sfx name="coin" at={112} volume={0.2} />
    </AbsoluteFill>
  );
};

/* 8 — pasangan + web */
const S8: React.FC = () => {
  const f = useCurrentFrame();
  const walk = lerp(f, 0, 110, 1, 0);
  const rx = 1250 - 530 * (1 - walk);
  const five = f > 140 && f < 200;
  const laptop = useS(200);
  return (
    <AbsoluteFill>
      <Bg color={K.sky} dot="rgba(31,157,85,0.08)" />
      <Title kicker="Ruang Pasangan" text="Atur uang berdua." />
      <div style={{ position: 'absolute', left: 300, top: 560, width: 480, opacity: laptop, transform: `scale(${0.7 + 0.3 * laptop})`, fontFamily: FONT }}>
        <div style={{ background: '#0B0D12', borderRadius: '24px 24px 0 0', padding: 14 }}>
          <div style={{ background: '#fff', borderRadius: 12, height: 250, padding: 22 }}>
            <div style={{ fontSize: 24, color: K.mute, fontWeight: 700 }}>drack.site</div>
            <div style={{ fontSize: 40, fontWeight: 800, color: K.ink, marginTop: 10 }}>Kas bersama</div>
            <div style={{ fontSize: 46, fontWeight: 800, color: K.green }}>Rp 8.750.000</div>
          </div>
        </div>
        <div style={{ height: 22, background: '#C9CFD8', borderRadius: '0 0 18px 18px', margin: '0 -30px' }} />
      </div>
      <Person x={360} y={1840} scale={0.9} mood="happy" armL={[8, 6]} armR={five ? [115, -5] : [8, 6]} />
      <Person x={rx} y={1840} scale={0.95} look={RAKA} mood="happy" flip legSwing={walk > 0 ? 18 * Math.sin(f / 5) : 0} armL={[8, 6]} armR={five ? [115, -5] : [walk > 0 ? 14 * Math.sin(f / 5) : 8, 6]} seed={40} />
      {five && [0, 1, 2].map((i) => {
        const t = (f - 150 - i * 10) / 50;
        return t > 0 && t < 1 ? <div key={i} style={{ position: 'absolute', left: 560 + i * 40 - 30, top: 1000 - t * 260, fontSize: 70, color: K.red, opacity: 1 - t, fontFamily: FONT }}>♥</div> : null;
      })}
      <Sfx name="pop" at={150} volume={0.35} />
      <Sfx name="whoosh" at={200} volume={0.15} />
    </AbsoluteFill>
  );
};

/* 9 — penutup */
const S9: React.FC = () => {
  const f = useCurrentFrame();
  const a = useS(10), b = useS(26), c = useS(44);
  const jump = Math.max(0, Math.sin(f / 9)) * 40;
  return (
    <AbsoluteFill>
      <Bg color={K.navy} />
      <div style={{ position: 'absolute', top: 360, left: 0, right: 0, textAlign: 'center', fontFamily: FONT, color: '#fff' }}>
        <Img src={staticFile('logo.png')} style={{ width: 220, height: 220, borderRadius: 52, transform: `scale(${a})` }} />
        <div style={{ fontSize: 96, fontWeight: 800, letterSpacing: -2, marginTop: 30, opacity: b, transform: `translateY(${(1 - b) * 30}px)` }}>DRACK Wallet</div>
        <div style={{ fontSize: 46, fontWeight: 600, color: 'rgba(255,255,255,0.75)', marginTop: 12, opacity: b }}>Uang rapi, hidup tenang.</div>
        <div style={{ display: 'inline-block', marginTop: 48, padding: '24px 56px', borderRadius: 999, background: K.mint, color: K.ink, fontSize: 48, fontWeight: 800, opacity: c, transform: `scale(${0.8 + 0.2 * c})` }}>drack.site</div>
      </div>
      <Person x={540} y={1840 - jump} scale={0.8} mood="happy" armL={[160, 10]} armR={[160, 10]} />
    </AbsoluteFill>
  );
};

const SCENES: [string, React.FC, number][] = [
  ['s1', S1, 360], ['s2', S2, 420], ['s3', S3, 420], ['s4', S4, 480], ['s5', S5, 420],
  ['s6', S6, 420], ['s7', S7, 420], ['s8', S8, 360], ['s9', S9, 300],
];
export const STORY_FRAMES = SCENES.reduce((a, s) => a + s[2], 0);

const VO = vo as { enabled: boolean; files: Record<string, string>; durations?: Record<string, number> };
const VO_OFFSET = 18;
const T = 20; // durasi transisi lingkaran (adegan lama tetap dirender selama itu)
const SPANS: [number, number][] = (() => {
  const out: [number, number][] = [];
  let at = 0;
  for (const [id, , d] of SCENES) {
    const sec = VO.enabled && VO.files[id] ? VO.durations?.[id] ?? 0 : 0;
    if (sec > 0) out.push([at + VO_OFFSET, at + VO_OFFSET + Math.round(sec * 60)]);
    at += d;
  }
  return out;
})();
const musicVolume = (f: number) => {
  let duck = 0;
  for (const [a, b] of SPANS) duck = Math.max(duck, interpolate(f, [a - 14, a, b, b + 14], [0, 1, 1, 0], clamp));
  return (0.34 - 0.22 * duck) * interpolate(f, [0, 40, STORY_FRAMES - 120, STORY_FRAMES], [0, 1, 1, 0], clamp);
};

const Reveal: React.FC<{ children: React.ReactNode; first: boolean }> = ({ children, first }) => {
  const f = useCurrentFrame();
  const p = first ? 1 : interpolate(f, [0, T], [0, 1], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  return <AbsoluteFill style={{ clipPath: p < 1 ? `circle(${p * 1150}px at 50% 55%)` : undefined }}>{children}</AbsoluteFill>;
};

export const Story: React.FC = () => {
  let from = 0;
  return (
    <AbsoluteFill style={{ background: K.navy }}>
      <Audio src={staticFile('music/bed.mp3')} volume={musicVolume} />
      {SCENES.map(([id, Comp, d], i) => {
        const file = VO.enabled ? VO.files[id] : undefined;
        const el = (
          <Sequence key={id} from={from} durationInFrames={d + (i < SCENES.length - 1 ? T : 0)} name={id}>
            <Reveal first={i === 0}><Comp /></Reveal>
            {i > 0 && <Sfx name="whoosh" at={0} volume={0.14} />}
            {file && <Sequence from={VO_OFFSET} durationInFrames={d - VO_OFFSET} layout="none"><Audio src={staticFile(file)} /></Sequence>}
          </Sequence>
        );
        from += d;
        return el;
      })}
    </AbsoluteFill>
  );
};
