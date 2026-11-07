import React from 'react';
import { AbsoluteFill, interpolate, interpolateColors, useCurrentFrame } from 'remotion';
import { C } from './theme';
import { Bg, Card, CheckRow, Headline, Logo, NetLogo, Phone, Pill, Scene, Sfx, TxGlyph, TxTile, lerp, rp, useIn } from './components';

// ------------------------------------------------------------------ 1. Hook (5 dtk)
export const S1Hook: React.FC = () => {
  const f = useCurrentFrame();
  const a = useIn(4), b = useIn(70), c = useIn(160, 11, 140);
  const shake = f > 70 && f < 110 ? Math.sin(f * 1.6) * 6 : 0;
  return (
    <Scene>
      <Sfx name="pop" at={4} volume={0.5} />
      <Sfx name="impact" at={70} volume={0.45} />
      <Sfx name="tap" at={160} volume={0.6} />
      <Bg hue={C.coral} hue2={C.blue} />
      {/* koin Rupiah berjatuhan */}
      {Array.from({ length: 14 }).map((_, i) => {
        const x = (i * 137) % 1000 + 40;
        const y = ((f * (4 + (i % 4)) + i * 260) % 2300) - 300;
        return <div key={i} style={{ position: 'absolute', left: x, top: y, fontSize: 40 + (i % 3) * 14, fontWeight: 900, color: `${C.amber}55`, transform: `rotate(${f * (i % 2 ? 2 : -2)}deg)` }}>Rp</div>;
      })}
      <div style={{ position: 'absolute', top: 520, left: 70, right: 150 }}>
        <div style={{ fontSize: 92, fontWeight: 900, lineHeight: 1.05, letterSpacing: -2, opacity: a, transform: `translateY(${(1 - a) * 40}px)` }}>Gaji baru masuk…</div>
        <div style={{ marginTop: 26, fontSize: 92, fontWeight: 900, lineHeight: 1.05, letterSpacing: -2, color: C.coral, opacity: b, transform: `translate(${shake}px, ${(1 - b) * 40}px)` }}>…tiba-tiba habis? 😱</div>
        <div style={{ marginTop: 90, fontSize: 64, fontWeight: 800, lineHeight: 1.15, opacity: c, transform: `scale(${0.8 + 0.2 * c})`, transformOrigin: 'left' }}>
          Saatnya pegang <span style={{ color: C.mint }}>kendali</span> uangmu.
        </div>
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 2. Perkenalan (5 dtk)
export const S2Intro: React.FC = () => {
  const s = useIn(4, 10, 120);
  const t = useIn(22);
  const f = useCurrentFrame();
  return (
    <Scene>
      <Sfx name="impact" at={2} volume={0.8} />
      {[50, 62, 74].map((a) => <Sfx key={a} name="pop" at={a} volume={0.4} />)}
      <Bg />
      <AbsoluteFill style={{ alignItems: 'center', justifyContent: 'center', flexDirection: 'column', paddingBottom: 200 }}>
        <div style={{ transform: `scale(${0.4 + 0.6 * s}) rotate(${(1 - s) * -20}deg)`, opacity: s }}><Logo size={300} /></div>
        <div style={{ marginTop: 56, fontSize: 104, fontWeight: 900, letterSpacing: -3, opacity: t, transform: `translateY(${(1 - t) * 30}px)` }}>
          DRACK <span style={{ color: C.sky }}>Wallet</span>
        </div>
        <div style={{ marginTop: 20, fontSize: 40, color: C.dim, fontWeight: 500, textAlign: 'center', padding: '0 120px', lineHeight: 1.3, opacity: t }}>
          Keuangan pribadi + dompet kripto, dalam satu aplikasi.
        </div>
        <div style={{ marginTop: 60, display: 'flex', gap: 18, flexWrap: 'wrap', justifyContent: 'center', padding: '0 80px', transform: `translateY(${Math.sin(f / 30) * 4}px)` }}>
          <Pill delay={50} color={C.mint}>Bahasa Indonesia</Pill>
          <Pill delay={62} color={C.sky}>HP + Website</Pill>
          <Pill delay={74} color={C.amber}>Aman & privat</Pill>
        </div>
      </AbsoluteFill>
    </Scene>
  );
};

// ------------------------------------------------------------------ 3. Catat transaksi (12 dtk)
export const S3Catat: React.FC = () => {
  const f = useCurrentFrame();
  const press = interpolate(f, [150, 162, 174], [0, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const showForm = f > 172;
  const formIn = lerp(f, 172, 200, 0, 1);
  const amount = Math.round(lerp(f, 210, 280, 0, 25000) / 1000) * 1000;
  const typed = 'Parkir'.slice(0, Math.max(0, Math.floor((f - 300) / 9)));
  const chip = useIn(360, 12, 150);
  const saved = useIn(470, 12, 150);
  return (
    <Scene>
      <Sfx name="tap" at={152} volume={0.7} />
      <Sfx name="whoosh" at={168} volume={0.35} />
      <Sfx name="coin" at={278} volume={0.45} />
      {[0, 1, 2, 3, 4, 5].map((k) => <Sfx key={k} name="key" at={300 + k * 9} volume={0.45} />)}
      <Sfx name="pop" at={360} volume={0.5} />
      {[380, 420].map((a) => <Sfx key={a} name="pop" at={a} volume={0.35} />)}
      <Sfx name="ding" at={470} volume={0.6} />
      <Bg />
      <Headline text="Catat transaksi dalam 3 detik" highlight="3 detik" sub="Pengeluaran, pemasukan & transfer — tinggal ketuk." />
      <Phone top={640}>
        {!showForm ? (
          <div>
            <div style={{ borderRadius: 34, padding: 34, background: 'linear-gradient(135deg,#0A5FB4,#0A3F7A 60%,#082a52)' }}>
              <div style={{ fontSize: 24, color: '#cfe3ff' }}>Dompet DRACK · November</div>
              <div style={{ fontSize: 58, fontWeight: 900, margin: '10px 0 26px' }}>{rp(12450000)}</div>
              <div style={{ display: 'flex', justifyContent: 'space-around' }}>
                <TxTile kind="out" label="Pengeluaran" blue size={100} pressed={press} />
                <TxTile kind="in" label="Pemasukan" size={100} />
                <TxTile kind="swap" label="Transfer" size={100} />
              </div>
            </div>
            <div style={{ marginTop: 30, fontSize: 26, color: C.dim }}>Transaksi terakhir</div>
            {[['🍔', 'Makan siang', '−Rp 45.000', C.coral], ['💼', 'Gaji', '+Rp 8.500.000', C.mint], ['🚗', 'Bensin', '−Rp 100.000', C.coral]].map(([i, t, a, col], k) => (
              <div key={k} style={{ display: 'flex', alignItems: 'center', gap: 18, padding: '18px 0', borderBottom: `1px solid ${C.line}` }}>
                <div style={{ width: 62, height: 62, borderRadius: 20, background: '#1B1D1C', display: 'grid', placeItems: 'center', fontSize: 30 }}>{i}</div>
                <div style={{ flex: 1, fontSize: 28, fontWeight: 700 }}>{t}</div>
                <div style={{ fontSize: 28, fontWeight: 800, color: col as string }}>{a}</div>
              </div>
            ))}
            {/* jari mengetuk */}
            <div style={{ position: 'absolute', left: 120, top: 330, width: 70, height: 70, borderRadius: '50%', background: 'rgba(255,255,255,0.35)', border: '3px solid #fff', opacity: interpolate(f, [110, 140, 175, 185], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' }), transform: `scale(${1 - press * 0.25})` }} />
          </div>
        ) : (
          <div style={{ opacity: formIn, transform: `translateX(${(1 - formIn) * 80}px)` }}>
            <div style={{ display: 'flex', gap: 10, background: 'rgba(255,255,255,0.06)', borderRadius: 20, padding: 8 }}>
              {[['out', 'Pengeluaran', C.coral], ['in', 'Pemasukan', C.dim], ['swap', 'Transfer', C.dim]].map(([k, l, col], i) => (
                <div key={i} style={{ flex: 1, display: 'flex', gap: 8, justifyContent: 'center', alignItems: 'center', padding: '16px 0', borderRadius: 14, fontSize: 22, fontWeight: 700, color: col as string, background: i === 0 ? `${C.coral}33` : 'transparent', border: i === 0 ? `2px solid ${C.coral}aa` : '2px solid transparent' }}>
                  <TxGlyph kind={k as 'out'} size={22} color={col as string} />{l}
                </div>
              ))}
            </div>
            <Card style={{ marginTop: 22, padding: 26 }}>
              <div style={{ fontSize: 24, color: C.dim }}>Nominal Pengeluaran</div>
              <div style={{ fontSize: 66, fontWeight: 900 }}>{rp(amount)}</div>
            </Card>
            <Card style={{ marginTop: 22, padding: 26 }}>
              <div style={{ fontSize: 24, color: C.dim, marginBottom: 14 }}>Pilih Kategori</div>
              <div style={{ border: '2px solid #3a4352', borderRadius: 18, padding: '18px 20px', fontSize: 30, display: 'flex', gap: 12 }}>
                🔍 <span>{typed}</span><span style={{ width: 3, background: '#fff', opacity: Math.floor(f / 20) % 2 }} />
              </div>
              <div style={{ marginTop: 16, borderRadius: 18, padding: '18px 20px', fontSize: 28, fontWeight: 700, background: `${C.coral}22`, border: `2px solid ${C.coral}88`, opacity: chip, transform: `scale(${0.85 + 0.15 * chip})` }}>
                <span style={{ color: C.coral }}>＋</span> Pakai kategori baru "Parkir"
              </div>
            </Card>
            <div style={{ marginTop: 26, borderRadius: 22, padding: 24, textAlign: 'center', fontSize: 32, fontWeight: 800, background: saved > 0.5 ? C.mint : C.blue, color: saved > 0.5 ? '#04213B' : '#fff', transform: `scale(${1 + saved * 0.04})` }}>
              {saved > 0.5 ? 'Tersimpan ✓' : 'Simpan'}
            </div>
          </div>
        )}
      </Phone>
      <div style={{ position: 'absolute', top: 1500, left: 70, right: 150, display: 'flex', flexWrap: 'wrap', gap: 14 }}>
        <Pill delay={380} color={C.mint}>Kategori ketik sendiri</Pill>
        <Pill delay={420} color={C.sky}>Ikon pilihan</Pill>
        <Pill delay={460} color={C.amber}>Tekan lama → hapus</Pill>
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 4. Rekening & Kantong (9 dtk)
export const S4Aset: React.FC = () => {
  const f = useCurrentFrame();
  const total = lerp(f, 40, 200, 0, 14950000);
  const accounts: [string, string, number, string][] = [['🏦', 'Bank BCA', 8250000, C.sky], ['📱', 'GoPay', 1200000, C.violet], ['💵', 'Tunai', 500000, C.mint]];
  const pockets: [string, string, number, number][] = [['🛟', 'Dana Darurat', 3200000, 0.64], ['🏝️', 'Liburan Bali', 1800000, 0.38]];
  return (
    <Scene>
      {[60, 76, 92, 170, 190].map((a) => <Sfx key={a} name="pop" at={a} volume={0.35} />)}
      <Sfx name="coin" at={200} volume={0.5} />
      <Bg hue={C.navy} hue2={C.violet} />
      <Headline text="Semua rekening & tabungan di satu tempat" highlight="satu tempat" />
      <div style={{ position: 'absolute', top: 560, left: 70, right: 70 }}>
        <Card style={{ textAlign: 'center' }}>
          <div style={{ fontSize: 30, color: C.dim }}>Total kekayaan</div>
          <div style={{ fontSize: 84, fontWeight: 900, letterSpacing: -2 }}>{rp(total)}</div>
        </Card>
        <div style={{ marginTop: 28, fontSize: 30, color: C.dim, fontWeight: 700 }}>Rekening</div>
        {accounts.map(([i, n, v, col], k) => {
          const s = useIn(60 + k * 16);
          return (
            <div key={k} style={{ display: 'flex', alignItems: 'center', gap: 22, padding: '20px 26px', marginTop: 14, borderRadius: 26, background: C.card, border: `1.5px solid ${C.line}`, opacity: s, transform: `translateX(${(1 - s) * 80}px)` }}>
              <div style={{ width: 72, height: 72, borderRadius: 22, background: `${col}26`, display: 'grid', placeItems: 'center', fontSize: 36 }}>{i}</div>
              <div style={{ flex: 1, fontSize: 34, fontWeight: 700 }}>{n}</div>
              <div style={{ fontSize: 34, fontWeight: 800 }}>{rp(v)}</div>
            </div>
          );
        })}
        <div style={{ marginTop: 34, fontSize: 30, color: C.dim, fontWeight: 700 }}>Kantong bertarget</div>
        {pockets.map(([i, n, v, pct], k) => {
          const s = useIn(170 + k * 20);
          const w = lerp(f, 200 + k * 20, 320 + k * 20, 0, pct);
          return (
            <div key={k} style={{ padding: '24px 26px', marginTop: 14, borderRadius: 26, background: C.card, border: `1.5px solid ${C.line}`, opacity: s }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 18 }}>
                <div style={{ fontSize: 40 }}>{i}</div>
                <div style={{ flex: 1, fontSize: 32, fontWeight: 700 }}>{n}</div>
                <div style={{ fontSize: 30, fontWeight: 800, color: C.mint }}>{Math.round(w * 100)}%</div>
              </div>
              <div style={{ marginTop: 16, height: 18, borderRadius: 10, background: 'rgba(255,255,255,0.1)', overflow: 'hidden' }}>
                <div style={{ width: `${w * 100}%`, height: '100%', borderRadius: 10, background: `linear-gradient(90deg, ${C.mint}aa, ${C.mint})` }} />
              </div>
              <div style={{ marginTop: 10, fontSize: 24, color: C.dim }}>{rp(v)} terkumpul</div>
            </div>
          );
        })}
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 5. Analisis + AI Klepon (10 dtk)
export const S5Analisis: React.FC = () => {
  const f = useCurrentFrame();
  const sweep = lerp(f, 30, 150, 0, 1);
  const segs: [string, number, string][] = [['Makan', 0.34, C.coral], ['Transport', 0.22, C.sky], ['Belanja', 0.18, C.violet], ['Tagihan', 0.16, C.amber], ['Lainnya', 0.1, C.mint]];
  let acc = 0;
  const R = 150, L = 2 * Math.PI * R;
  const insight = 'Pengeluaran makan naik 18% minggu ini. Coba batasi Rp 150 rb/minggu supaya target Dana Darurat tercapai 2 bulan lebih cepat.';
  const shown = insight.slice(0, Math.max(0, Math.floor((f - 320) * 1.15)));
  const ai = useIn(300);
  return (
    <Scene>
      {[60, 72, 84, 96, 108].map((a) => <Sfx key={a} name="pop" at={a} volume={0.3} />)}
      <Sfx name="pop" at={300} volume={0.5} />
      {Array.from({ length: 22 }).map((_, k) => <Sfx key={k} name="key" at={320 + k * 7} volume={0.25} />)}
      <Bg hue={C.violet} hue2={C.blue} />
      <Headline text="Tahu ke mana uangmu pergi" highlight="ke mana" />
      <div style={{ position: 'absolute', top: 520, left: 70, right: 70 }}>
        <Card style={{ display: 'flex', alignItems: 'center', gap: 34 }}>
          <svg width="360" height="360" viewBox="0 0 360 360" style={{ transform: 'rotate(-90deg)', flex: 'none' }}>
            {segs.map(([n, p, col], i) => {
              const len = L * p * sweep;
              const el = <circle key={n} cx="180" cy="180" r={R} fill="none" stroke={col} strokeWidth="48" strokeDasharray={`${Math.max(0, len - 6)} ${L}`} strokeDashoffset={-L * acc * sweep} />;
              acc += p;
              return el;
            })}
          </svg>
          <div style={{ flex: 1 }}>
            {segs.map(([n, p, col], i) => {
              const s = useIn(60 + i * 12);
              return (
                <div key={n} style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 16, opacity: s }}>
                  <div style={{ width: 22, height: 22, borderRadius: 6, background: col }} />
                  <div style={{ flex: 1, fontSize: 30, fontWeight: 600 }}>{n}</div>
                  <div style={{ fontSize: 30, fontWeight: 800 }}>{Math.round(p * 100)}%</div>
                </div>
              );
            })}
          </div>
        </Card>
        <Card style={{ marginTop: 30, opacity: ai, transform: `translateY(${(1 - ai) * 60}px)`, border: `2px solid ${C.violet}66` }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 18, marginBottom: 18 }}>
            <div style={{ width: 70, height: 70, borderRadius: 22, background: `linear-gradient(135deg, ${C.violet}, ${C.blue})`, display: 'grid', placeItems: 'center', fontSize: 36 }}>✨</div>
            <div>
              <div style={{ fontSize: 34, fontWeight: 800 }}>Analisis AI</div>
              <div style={{ fontSize: 24, color: C.violet, fontWeight: 700 }}>Powered by Klepon 1.0</div>
            </div>
          </div>
          <div style={{ fontSize: 32, lineHeight: 1.4, minHeight: 180 }}>{shown}<span style={{ opacity: Math.floor(f / 18) % 2 }}>▍</span></div>
        </Card>
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 6. Batas & pengingat (8 dtk)
export const S6Batas: React.FC = () => {
  const f = useCurrentFrame();
  const pct = lerp(f, 40, 170, 0, 0.64);
  const notif = useIn(230, 11, 150);
  return (
    <Scene>
      <Sfx name="coin" at={168} volume={0.4} />
      <Sfx name="notif" at={228} volume={0.65} />
      <Bg hue={C.amber} hue2={C.blue} />
      <Headline text="Batas pengeluaran & pengingat tagihan" highlight="pengingat tagihan" sub="Tidak ada lagi tagihan telat bayar." />
      <div style={{ position: 'absolute', top: 640, left: 70, right: 70 }}>
        <Card>
          <div style={{ fontSize: 30, color: C.dim }}>Batas bulan ini</div>
          <div style={{ fontSize: 66, fontWeight: 900, marginTop: 6 }}>{rp(5000000 * pct)}</div>
          <div style={{ fontSize: 28, color: C.dim }}>dari {rp(5000000)} · {Math.round(pct * 100)}%</div>
          <div style={{ marginTop: 22, height: 26, borderRadius: 14, background: 'rgba(255,255,255,0.12)', overflow: 'hidden' }}>
            <div style={{ width: `${pct * 100}%`, height: '100%', borderRadius: 14, background: `linear-gradient(90deg, ${C.mint}, ${pct > 0.6 ? C.amber : C.mint})` }} />
          </div>
          <div style={{ marginTop: 18, fontSize: 30, fontWeight: 700, color: C.mint }}>Sisa {rp(5000000 * (1 - pct))} · {rp((5000000 * (1 - pct)) / 23)}/hari</div>
        </Card>
        <div style={{ marginTop: 50, opacity: notif, transform: `translateY(${(1 - notif) * -140}px) scale(${0.9 + 0.1 * notif})` }}>
          <div style={{ display: 'flex', gap: 22, alignItems: 'center', padding: 30, borderRadius: 36, background: 'rgba(30,34,46,0.95)', border: `2px solid ${C.amber}88`, boxShadow: `0 30px 60px -20px ${C.amber}55` }}>
            <div style={{ width: 86, height: 86, borderRadius: 26, background: `${C.amber}33`, display: 'grid', placeItems: 'center', fontSize: 46 }}>⏰</div>
            <div style={{ flex: 1 }}>
              <div style={{ fontSize: 26, color: C.amber, fontWeight: 700 }}>Pengingat Pembayaran</div>
              <div style={{ fontSize: 36, fontWeight: 800 }}>Listrik PLN — besok 09:00</div>
              <div style={{ fontSize: 30, color: C.dim }}>{rp(300000)}</div>
            </div>
          </div>
        </div>
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 7. Widget (8 dtk)
const W: React.FC<{ d: number; h: number; children: React.ReactNode; style?: React.CSSProperties }> = ({ d, h, children, style }) => {
  const s = useIn(d, 12, 150);
  return <div style={{ height: h, borderRadius: 40, padding: 28, background: 'linear-gradient(135deg,#0A3F7A,#06101F)', border: '2px solid rgba(46,155,234,0.25)', opacity: s, transform: `scale(${0.7 + 0.3 * s})`, ...style }}>{children}</div>;
};

export const S7Widget: React.FC = () => {
  return (
    <Scene>
      {[20, 40, 60, 80, 100].map((a) => <Sfx key={a} name="pop" at={a} volume={0.4} />)}
      <Bg hue={C.blue} hue2={C.sky} />
      <Headline text="5 widget langsung di layar utama" highlight="5 widget" />
      <div style={{ position: 'absolute', top: 470, left: 70, right: 70, display: 'grid', gap: 22 }}>
        <W d={20} h={250}>
          <div style={{ fontSize: 24, color: '#ffffffaa', fontWeight: 700 }}>Dompet DRACK</div>
          <div style={{ fontSize: 60, fontWeight: 900 }}>{rp(12450000)}</div>
          <div style={{ display: 'flex', gap: 30, fontSize: 26 }}><span style={{ color: C.mint }}>↓ {rp(8500000)}</span><span style={{ color: C.coral }}>↑ {rp(3215000)}</span></div>
        </W>
        <W d={40} h={190} style={{ display: 'flex', justifyContent: 'space-around', alignItems: 'center' }}>
          <TxTile kind="out" label="Pengeluaran" blue size={92} />
          <TxTile kind="in" label="Pemasukan" size={92} />
          <TxTile kind="swap" label="Transfer" size={92} />
        </W>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 22 }}>
          <W d={60} h={260}>
            <div style={{ fontSize: 24, color: '#ffffffaa', fontWeight: 700 }}>Batas Pengeluaran</div>
            <div style={{ fontSize: 40, fontWeight: 900, marginTop: 6 }}>64%</div>
            <div style={{ height: 16, borderRadius: 8, background: 'rgba(255,255,255,0.15)', marginTop: 14 }}><div style={{ width: '64%', height: '100%', borderRadius: 8, background: C.mint }} /></div>
            <div style={{ fontSize: 22, color: C.mint, marginTop: 14 }}>Rp 77.608/hari</div>
          </W>
          <W d={80} h={260}>
            <div style={{ fontSize: 24, color: '#ffffffaa', fontWeight: 700 }}>Pengingat</div>
            <div style={{ fontSize: 34, fontWeight: 800, marginTop: 10 }}>⏰ Listrik PLN</div>
            <div style={{ fontSize: 24, color: C.amber, marginTop: 8 }}>Besok, 09:00</div>
          </W>
        </div>
        <W d={100} h={300}>
          <div style={{ fontSize: 24, color: '#ffffffaa', fontWeight: 700, marginBottom: 10 }}>Transaksi Terakhir</div>
          {[['out', 'Makan', '−Rp 45.000', C.coral], ['in', 'Gaji', '+Rp 8.500.000', C.mint], ['swap', 'Transfer', '−Rp 500.000', C.sky]].map(([k, t, a, col], i) => (
            <div key={i} style={{ display: 'flex', alignItems: 'center', gap: 16, marginTop: 12 }}>
              <div style={{ width: 46, height: 46, borderRadius: 14, background: '#1B1D1C', display: 'grid', placeItems: 'center' }}><TxGlyph kind={k as 'out'} size={24} /></div>
              <div style={{ flex: 1, fontSize: 28, fontWeight: 700 }}>{t}</div>
              <div style={{ fontSize: 28, fontWeight: 800, color: col as string }}>{a}</div>
            </div>
          ))}
        </W>
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 8. Sinkron & ekspor (8 dtk)
export const S8Sync: React.FC = () => {
  const f = useCurrentFrame();
  const pulse = (f % 60) / 60;
  const ph = useIn(20), lp = useIn(40);
  return (
    <Scene>
      {[150, 170, 190, 220].map((a) => <Sfx key={a} name="pop" at={a} volume={0.35} />)}
      <Bg hue={C.mint} hue2={C.blue} />
      <Headline text="HP & website selalu sinkron" highlight="selalu sinkron" sub="Satu akun email, data sama di mana pun." />
      <div style={{ position: 'absolute', top: 700, left: 0, right: 0, height: 520 }}>
        {/* HP */}
        <div style={{ position: 'absolute', left: 90, top: 40, width: 230, height: 440, borderRadius: 44, border: '9px solid #1c2130', background: 'linear-gradient(180deg,#10204a,#000)', opacity: ph, transform: `translateX(${(1 - ph) * -120}px)` }}>
          <div style={{ margin: '70px 22px 0', height: 120, borderRadius: 20, background: 'linear-gradient(135deg,#0A5FB4,#0A3F7A)' }} />
          {[0, 1, 2].map((i) => <div key={i} style={{ margin: '18px 22px 0', height: 36, borderRadius: 10, background: 'rgba(255,255,255,0.1)' }} />)}
        </div>
        {/* Laptop */}
        <div style={{ position: 'absolute', right: 70, top: 90, width: 520, opacity: lp, transform: `translateX(${(1 - lp) * 120}px)` }}>
          <div style={{ height: 320, borderRadius: '24px 24px 0 0', border: '9px solid #1c2130', background: 'linear-gradient(180deg,#0b1430,#000)', padding: 26 }}>
            <div style={{ display: 'flex', gap: 14 }}>
              <div style={{ flex: 1, height: 90, borderRadius: 14, background: 'linear-gradient(135deg,#0A5FB4,#0A3F7A)' }} />
              <div style={{ flex: 1, height: 90, borderRadius: 14, background: 'rgba(255,255,255,0.08)' }} />
            </div>
            <div style={{ marginTop: 16, height: 130, borderRadius: 14, background: 'rgba(255,255,255,0.06)' }} />
          </div>
          <div style={{ height: 26, borderRadius: '0 0 24px 24px', background: '#2a3142', margin: '0 -30px' }} />
        </div>
        {/* panah sinkron */}
        <div style={{ position: 'absolute', left: 350, top: 220, width: 200, display: 'flex', justifyContent: 'center' }}>
          {[0, 1, 2].map((i) => {
            const t = (pulse + i / 3) % 1;
            return <div key={i} style={{ position: 'absolute', left: t * 180, width: 22, height: 22, borderRadius: '50%', background: C.mint, opacity: Math.sin(t * Math.PI), boxShadow: `0 0 20px ${C.mint}` }} />;
          })}
        </div>
      </div>
      <div style={{ position: 'absolute', top: 1270, left: 70, right: 150, display: 'flex', flexWrap: 'wrap', gap: 16 }}>
        <Pill delay={150} color={C.mint}>Ekspor Excel</Pill>
        <Pill delay={170} color={C.coral}>PDF</Pill>
        <Pill delay={190} color={C.sky}>CSV</Pill>
        <Pill delay={220} color={C.amber}>☁️ Cadangan Cloud otomatis</Pill>
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 9. DeFi Wallet (11 dtk)
export const S9Defi: React.FC = () => {
  const f = useCurrentFrame();
  const nets = ['eth', 'base', 'arb', 'op', 'polygon', 'bsc', 'sol', 'kas'];
  const names: Record<string, string> = { eth: 'Ethereum', base: 'Base', arb: 'Arbitrum', op: 'Optimism', polygon: 'Polygon', bsc: 'BNB Chain', sol: 'Solana', kas: 'Kaspa' };
  const kasFocus = useIn(250, 14, 120);
  const send = useIn(380, 13, 140);
  const ok = useIn(500, 12, 160);
  return (
    <Scene>
      {[40, 50, 60, 70, 80, 90, 100, 110].map((a) => <Sfx key={a} name="pop" at={a} volume={0.3} />)}
      <Sfx name="impact" at={250} volume={0.4} />
      <Sfx name="whoosh" at={380} volume={0.3} />
      <Sfx name="tap" at={470} volume={0.6} />
      <Sfx name="ding" at={500} volume={0.6} />
      <Bg hue="#9945FF" hue2="#14F195" />
      <Headline text="Dompet kripto di dalamnya" highlight="kripto" sub="Non-kustodian: kunci hanya di HP-mu." />
      <div style={{ position: 'absolute', top: 600, left: 70, right: 70, display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 26 }}>
        {nets.map((n, i) => {
          const s = useIn(40 + i * 10, 11, 150);
          const isKas = n === 'kas';
          const dim = isKas ? 1 : 1 - kasFocus * 0.55;
          return (
            <div key={n} style={{ textAlign: 'center', opacity: s * dim, transform: `scale(${(0.5 + 0.5 * s) * (isKas ? 1 + kasFocus * 0.18 : 1)}) translateY(${Math.sin((f + i * 20) / 40) * 6}px)` }}>
              <NetLogo id={n} size={150} style={{ boxShadow: isKas ? `0 0 ${kasFocus * 60}px #49EACB` : 'none' }} />
              <div style={{ marginTop: 10, fontSize: 24, fontWeight: 700 }}>{names[n]}</div>
            </div>
          );
        })}
      </div>
      <div style={{ position: 'absolute', top: 1060, left: 70, right: 70 }}>
        <div style={{ opacity: kasFocus, transform: `translateY(${(1 - kasFocus) * 30}px)`, fontSize: 36, fontWeight: 800, color: '#49EACB', textAlign: 'center' }}>Kaspa memakai SDK resmi rusty-kaspa</div>
        <Card style={{ marginTop: 26, opacity: send, transform: `translateY(${(1 - send) * 60}px)` }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 20 }}>
            <NetLogo id="kas" size={80} />
            <div style={{ flex: 1 }}>
              <div style={{ fontSize: 26, color: C.dim }}>Kirim</div>
              <div style={{ fontSize: 44, fontWeight: 900 }}>25 KAS</div>
              <div style={{ fontSize: 24, color: C.dim, fontFamily: 'JetBrains Mono, monospace' }}>→ kaspa:qr7g…4m2x</div>
            </div>
            <div style={{ width: 110, height: 110, borderRadius: 32, display: 'grid', placeItems: 'center', fontSize: 54, background: ok > 0.5 ? `${C.mint}33` : 'rgba(255,255,255,0.08)', border: `3px solid ${ok > 0.5 ? C.mint : C.line}` }}>{ok > 0.5 ? '✓' : '👆'}</div>
          </div>
          <div style={{ marginTop: 18, fontSize: 26, color: ok > 0.5 ? C.mint : C.dim, fontWeight: 700 }}>{ok > 0.5 ? 'Terkirim — dikonfirmasi sidik jari' : 'Konfirmasi dengan sidik jari / PIN'}</div>
        </Card>
        <div style={{ marginTop: 22, fontSize: 22, color: 'rgba(255,255,255,0.45)', textAlign: 'center' }}>Aset kripto berisiko. Simpan seed phrase di tempat aman & offline.</div>
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 10. Keamanan (8 dtk)
export const S10Aman: React.FC = () => {
  const f = useCurrentFrame();
  const sh = useIn(10, 10, 110);
  return (
    <Scene>
      {[60, 90, 120, 150, 180, 210].map((a) => <Sfx key={a} name="pop" at={a} volume={0.35} />)}
      <Sfx name="riser" at={380} volume={0.45} />
      <Bg hue={C.mint} hue2={C.navy} />
      <Headline text="Keamanan tingkat tinggi" highlight="tingkat tinggi" />
      <div style={{ position: 'absolute', top: 470, left: 0, right: 0, display: 'flex', justifyContent: 'center' }}>
        <svg width="230" height="260" viewBox="0 0 24 27" style={{ opacity: sh, transform: `scale(${0.6 + 0.4 * sh}) translateY(${Math.sin(f / 30) * 4}px)`, filter: `drop-shadow(0 0 40px ${C.mint}88)` }}>
          <path d="M12 1.5 3 5v7.2c0 6 3.9 10.6 9 12.3 5.1-1.7 9-6.3 9-12.3V5L12 1.5z" fill={`${C.mint}33`} stroke={C.mint} strokeWidth="1.4" strokeLinejoin="round" />
          <path d="M8 13.2l2.8 2.8L16.4 10" fill="none" stroke={C.mint} strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </div>
      <div style={{ position: 'absolute', top: 800, left: 70, right: 90 }}>
        <CheckRow text="PIN 6 digit & sidik jari" delay={60} />
        <CheckRow text="Seed phrase terenkripsi Android Keystore" delay={90} />
        <CheckRow text="Anti-screenshot di DeFi Wallet" delay={120} />
        <CheckRow text="Verifikasi alamat dari seed phrase" delay={150} />
        <CheckRow text="Data per akun & aturan database teruji" delay={180} />
        <CheckRow text="Cadangan cloud, pulihkan pakai kata sandi" delay={210} />
      </div>
    </Scene>
  );
};

// ------------------------------------------------------------------ 11. Ajakan (6 dtk)
export const S11CTA: React.FC = () => {
  const f = useCurrentFrame();
  const s = useIn(6, 10, 110), t = useIn(26), b = useIn(60, 10, 150);
  const glow = 0.6 + Math.sin(f / 10) * 0.4;
  return (
    <Scene>
      <Sfx name="impact" at={2} volume={0.8} />
      <Sfx name="ding" at={60} volume={0.5} />
      <Bg />
      <AbsoluteFill style={{ alignItems: 'center', justifyContent: 'center', flexDirection: 'column', paddingBottom: 260 }}>
        <div style={{ transform: `scale(${0.5 + 0.5 * s})`, opacity: s }}><Logo size={260} /></div>
        <div style={{ marginTop: 50, fontSize: 96, fontWeight: 900, letterSpacing: -3, opacity: t }}>DRACK <span style={{ color: C.sky }}>Wallet</span></div>
        <div style={{ marginTop: 14, fontSize: 42, color: C.dim, fontWeight: 600, opacity: t, textAlign: 'center', padding: '0 100px' }}>Atur uang, kendalikan masa depan.</div>
        <div style={{ marginTop: 70, padding: '34px 70px', borderRadius: 999, fontSize: 48, fontWeight: 900, background: `linear-gradient(90deg, ${C.blue}, #2E9BEA)`, boxShadow: `0 0 ${50 * glow}px ${C.blue}`, opacity: b, transform: `scale(${0.7 + 0.3 * b})` }}>Download sekarang</div>
        <div style={{ marginTop: 30, fontSize: 36, color: C.mint, fontWeight: 700, opacity: b }}>Link di bio 👆</div>
      </AbsoluteFill>
    </Scene>
  );
};

// ------------------------------------------------------------------ Mode siang & malam (4 dtk)
export const SLight: React.FC = () => {
  const f = useCurrentFrame();
  // 0 = malam, 1 = siang (berganti di frame 70–100)
  const m = interpolate(f, [70, 100], [0, 1], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const col = (a: string, b: string) => interpolateColors(m, [0, 1], [a, b]);
  const bg = col('#000000', '#F4F7FB');
  const ink = col('#FFFFFF', '#0F172A');
  const sub = col('rgba(255,255,255,0.6)', '#64748B');
  const card = col('rgba(22,30,48,0.9)', '#FFFFFF');
  return (
    <Scene>
      <Sfx name="tap" at={64} volume={0.6} />
      <Sfx name="toggle" at={70} volume={0.6} />
      <Bg hue={interpolateColors(m, [0, 1], [C.blue, C.amber])} hue2={C.sky} />
      <Headline text="Mode siang & malam" highlight="siang & malam" sub="Nyaman di mata, kapan saja." />
      <Phone top={600} delay={2}>
        <div style={{ position: 'absolute', inset: 0, background: bg, padding: '84px 30px 30px' }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
            <div style={{ fontSize: 34, fontWeight: 800, color: ink }}>Beranda</div>
            {/* sakelar siang/malam */}
            <div style={{ width: 130, height: 66, borderRadius: 40, background: col('#1e293b', '#FDE68A'), position: 'relative', border: `2px solid ${col('#334155', '#F59E0B')}` }}>
              <div style={{ position: 'absolute', top: 5, left: 6 + m * 62, width: 52, height: 52, borderRadius: '50%', background: col('#CBD5E1', '#F59E0B'), display: 'grid', placeItems: 'center', fontSize: 28 }}>{m > 0.5 ? '☀️' : '🌙'}</div>
            </div>
          </div>
          <div style={{ marginTop: 28, borderRadius: 34, padding: 32, background: 'linear-gradient(135deg,#0A5FB4,#0A3F7A 60%,#082a52)', color: '#fff' }}>
            <div style={{ fontSize: 24, color: '#cfe3ff' }}>Dompet DRACK</div>
            <div style={{ fontSize: 56, fontWeight: 900, margin: '8px 0 22px' }}>{rp(12450000)}</div>
            <div style={{ display: 'flex', justifyContent: 'space-around' }}>
              <TxTile kind="out" label="Pengeluaran" blue size={92} />
              <TxTile kind="in" label="Pemasukan" size={92} />
              <TxTile kind="swap" label="Transfer" size={92} />
            </div>
          </div>
          <div style={{ marginTop: 26, borderRadius: 28, padding: 26, background: card, display: 'flex', justifyContent: 'space-between' }}>
            <div><div style={{ fontSize: 24, color: sub }}>Pemasukan</div><div style={{ fontSize: 34, fontWeight: 800, color: '#16A34A' }}>{rp(8500000)}</div></div>
            <div style={{ textAlign: 'right' }}><div style={{ fontSize: 24, color: sub }}>Pengeluaran</div><div style={{ fontSize: 34, fontWeight: 800, color: '#E11D48' }}>{rp(3215000)}</div></div>
          </div>
          {['Makan siang', 'Gaji', 'Bensin'].map((t, k) => (
            <div key={k} style={{ marginTop: 16, borderRadius: 22, padding: '22px 24px', background: card, color: ink, fontSize: 28, fontWeight: 700 }}>{t}</div>
          ))}
        </div>
      </Phone>
    </Scene>
  );
};
