import React from 'react';
import { AbsoluteFill, interpolate, interpolateColors, useCurrentFrame } from 'remotion';
import { Sfx } from './components';
import { Device, Icon, IconBadge, Logo, NetLogo, P, Panel, ProScene, Row, Section, Title, TxIcon, TxTileP, rp, tween, useAppear } from './pro';

// ------------------------------------------------------------------ 01 Pembuka (5 dtk)
export const P01Open: React.FC = () => {
  const f = useCurrentFrame();
  const words = ['Mengelola', 'keuangan', 'membutuhkan', 'ketelitian.'];
  const line = tween(f, 90, 220, 0, 1);
  const pts = [0, 0.18, 0.12, 0.34, 0.28, 0.52, 0.46, 0.7, 0.64, 0.88];
  const path = pts.map((y, i) => `${i === 0 ? 'M' : 'L'} ${i * 100} ${300 - y * 260}`).join(' ');
  return (
    <ProScene>
      <div style={{ position: 'absolute', top: 640, left: 80, right: 120, fontSize: 92, fontWeight: 600, lineHeight: 1.08, letterSpacing: -2.5 }}>
        {words.map((w, i) => {
          const a = useAppear(8 + i * 16, 34);
          return <span key={w} style={{ display: 'inline-block', marginRight: 24, opacity: a, transform: `translateY(${(1 - a) * 30}px)`, color: i === 3 ? P.brandSoft : P.text }}>{w}</span>;
        })}
      </div>
      <svg width="900" height="320" viewBox="0 0 900 320" style={{ position: 'absolute', left: 90, top: 1080, opacity: 0.9 }}>
        <path d={path} fill="none" stroke={P.brand} strokeWidth="4" strokeLinecap="round" strokeDasharray="1400" strokeDashoffset={1400 * (1 - line)} />
        <path d={`${path} L 900 320 L 0 320 Z`} fill="url(#g)" opacity={line * 0.5} />
        <defs><linearGradient id="g" x1="0" x2="0" y1="0" y2="1"><stop offset="0" stopColor={P.brand} stopOpacity="0.35" /><stop offset="1" stopColor={P.brand} stopOpacity="0" /></linearGradient></defs>
      </svg>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 02 Merek (5 dtk)
export const P02Brand: React.FC = () => {
  const a = useAppear(6, 46), b = useAppear(30, 40), c = useAppear(54, 40);
  const pillars: [string, string][] = [['wallet', 'Anggaran'], ['target', 'Tabungan'], ['key', 'Aset digital']];
  return (
    <ProScene>
      <Sfx name="impact" at={4} volume={0.35} />
      <AbsoluteFill style={{ alignItems: 'center', justifyContent: 'center', flexDirection: 'column', paddingBottom: 220 }}>
        <div style={{ opacity: a, transform: `scale(${0.92 + 0.08 * a})` }}><Logo size={250} /></div>
        <div style={{ marginTop: 60, fontSize: 96, fontWeight: 600, letterSpacing: -3, opacity: b }}>DRACK Wallet</div>
        <div style={{ marginTop: 18, fontSize: 36, color: P.dim, opacity: b, textAlign: 'center', padding: '0 120px', lineHeight: 1.4 }}>Keuangan pribadi dan aset digital, terintegrasi dalam satu aplikasi.</div>
        <div style={{ marginTop: 70, display: 'flex', gap: 60, opacity: c }}>
          {pillars.map(([ic, t]) => (
            <div key={t} style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 16 }}>
              <IconBadge name={ic} size={88} />
              <div style={{ fontSize: 28, color: P.dim, fontWeight: 500 }}>{t}</div>
            </div>
          ))}
        </div>
      </AbsoluteFill>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 03 Pencatatan (11 dtk)
export const P03Record: React.FC = () => {
  const f = useCurrentFrame();
  const press = interpolate(f, [150, 160, 172], [0, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const form = f > 170;
  const fa = tween(f, 170, 200, 0, 1);
  const amount = Math.round(tween(f, 205, 270, 0, 25000) / 500) * 500;
  const typed = 'Parkir'.slice(0, Math.max(0, Math.floor((f - 290) / 8)));
  const chip = useAppear(345, 26);
  const saved = useAppear(450, 20);
  return (
    <ProScene>
      <Sfx name="tap" at={152} volume={0.45} />
      <Sfx name="ding" at={452} volume={0.3} />
      <Section num="01" title="PENCATATAN" />
      <Title text="Setiap transaksi tercatat dalam hitungan detik." sub="Pengeluaran, pemasukan, dan transfer antar-rekening." />
      <Device top={720}>
        {!form ? (
          <div>
            <div style={{ borderRadius: 30, padding: 30, background: 'linear-gradient(135deg,#1D4ED8,#0B2A6B)' }}>
              <div style={{ fontSize: 22, color: '#C7D7FF' }}>Total saldo</div>
              <div style={{ fontSize: 54, fontWeight: 600, letterSpacing: -1, margin: '8px 0 26px' }}>{rp(12450000)}</div>
              <div style={{ display: 'flex', justifyContent: 'space-around' }}>
                <TxTileP kind="out" label="Pengeluaran" primary press={press} />
                <TxTileP kind="in" label="Pemasukan" />
                <TxTileP kind="swap" label="Transfer" />
              </div>
            </div>
            <div style={{ marginTop: 30, fontSize: 22, color: P.faint, letterSpacing: 3 }}>TRANSAKSI TERAKHIR</div>
            {[['out', 'Makan siang', '−Rp 45.000', P.neg], ['in', 'Gaji', '+Rp 8.500.000', P.pos], ['swap', 'Ke Dana Darurat', '−Rp 500.000', P.brandSoft]].map(([k, t, a, col], i) => (
              <div key={i} style={{ display: 'flex', alignItems: 'center', gap: 18, padding: '20px 0', borderBottom: `1px solid ${P.line}` }}>
                <div style={{ width: 56, height: 56, borderRadius: 18, background: '#171B22', display: 'grid', placeItems: 'center' }}><TxIcon kind={k as 'out'} size={26} /></div>
                <div style={{ flex: 1, fontSize: 26, fontWeight: 500 }}>{t}</div>
                <div style={{ fontSize: 26, fontWeight: 600, color: col as string }}>{a}</div>
              </div>
            ))}
            <div style={{ position: 'absolute', left: 108, top: 318, width: 64, height: 64, borderRadius: '50%', border: '2px solid rgba(255,255,255,0.9)', background: 'rgba(255,255,255,0.18)', opacity: interpolate(f, [115, 140, 170, 180], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' }), transform: `scale(${1 - press * 0.2})` }} />
          </div>
        ) : (
          <div style={{ opacity: fa, transform: `translateX(${(1 - fa) * 60}px)` }}>
            <div style={{ fontSize: 22, color: P.faint, letterSpacing: 3 }}>PENGELUARAN BARU</div>
            <Panel style={{ marginTop: 18, padding: 26 }}>
              <div style={{ fontSize: 22, color: P.dim }}>Nominal</div>
              <div style={{ fontSize: 64, fontWeight: 600, letterSpacing: -1.5 }}>{rp(amount)}</div>
            </Panel>
            <Panel style={{ marginTop: 18, padding: 26 }}>
              <div style={{ fontSize: 22, color: P.dim, marginBottom: 14 }}>Kategori</div>
              <div style={{ border: `1px solid ${P.line2}`, borderRadius: 16, padding: '18px 20px', fontSize: 28, display: 'flex', gap: 12, alignItems: 'center' }}>
                <Icon name="doc" size={26} color={P.faint} /><span>{typed}</span><span style={{ width: 2, height: 30, background: P.text, opacity: Math.floor(f / 20) % 2 }} />
              </div>
              <div style={{ marginTop: 14, borderRadius: 16, padding: '16px 20px', fontSize: 26, fontWeight: 500, border: `1px solid ${P.brand}`, background: 'rgba(47,107,255,0.12)', color: P.brandSoft, opacity: chip }}>
                + Buat kategori "Parkir"
              </div>
            </Panel>
            <div style={{ marginTop: 24, borderRadius: 18, padding: 24, textAlign: 'center', fontSize: 28, fontWeight: 600, background: saved > 0.5 ? P.pos : P.brand, color: saved > 0.5 ? '#04241A' : '#fff' }}>
              {saved > 0.5 ? 'Tersimpan' : 'Simpan'}
            </div>
          </div>
        )}
      </Device>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 04 Aset (8 dtk)
export const P04Assets: React.FC = () => {
  const f = useCurrentFrame();
  const total = tween(f, 40, 200, 0, 14950000);
  const acc: [string, string, number][] = [['bank', 'Bank BCA', 8250000], ['wallet', 'GoPay', 1200000], ['cash', 'Kas tunai', 500000]];
  const pk: [string, number, number][] = [['Dana Darurat', 3200000, 0.64], ['Pendidikan', 1800000, 0.38]];
  return (
    <ProScene>
      <Section num="02" title="ASET" />
      <Title text="Seluruh aset dalam satu tampilan." sub="Rekening bank, dompet elektronik, dan tabungan bertarget." />
      <div style={{ position: 'absolute', top: 680, left: 80, right: 80 }}>
        <Panel style={{ padding: 34 }}>
          <div style={{ fontSize: 24, color: P.dim, letterSpacing: 2 }}>TOTAL KEKAYAAN</div>
          <div style={{ fontSize: 80, fontWeight: 600, letterSpacing: -2, marginTop: 6 }}>{rp(total)}</div>
        </Panel>
        {acc.map(([ic, n, v], i) => {
          const a = useAppear(60 + i * 14, 30);
          return (
            <div key={n} style={{ display: 'flex', alignItems: 'center', gap: 24, padding: '24px 6px', borderBottom: `1px solid ${P.line}`, opacity: a }}>
              <IconBadge name={ic} size={70} />
              <div style={{ flex: 1, fontSize: 32, fontWeight: 500 }}>{n}</div>
              <div style={{ fontSize: 32, fontWeight: 600 }}>{rp(v)}</div>
            </div>
          );
        })}
        {pk.map(([n, v, p], i) => {
          const a = useAppear(150 + i * 18, 30);
          const w = tween(f, 180 + i * 18, 300 + i * 18, 0, p);
          return (
            <div key={n} style={{ marginTop: i === 0 ? 34 : 22, opacity: a }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 28 }}>
                <span style={{ fontWeight: 500 }}>{n}</span><span style={{ color: P.dim }}>{rp(v)} · {Math.round(w * 100)}%</span>
              </div>
              <div style={{ marginTop: 12, height: 8, borderRadius: 6, background: 'rgba(255,255,255,0.08)' }}>
                <div style={{ width: `${w * 100}%`, height: '100%', borderRadius: 6, background: P.brand }} />
              </div>
            </div>
          );
        })}
      </div>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 05 Analisis (9 dtk)
export const P05Insight: React.FC = () => {
  const f = useCurrentFrame();
  const sweep = tween(f, 30, 150, 0, 1);
  const segs: [string, number, string][] = [['Makan & minum', 0.34, '#2F6BFF'], ['Transportasi', 0.22, '#5B8CFF'], ['Belanja', 0.18, '#8FB0FF'], ['Tagihan', 0.16, '#C2D3FF'], ['Lainnya', 0.1, '#3DD6A0']];
  let acc = 0;
  const R = 140, L = 2 * Math.PI * R;
  const text = 'Pengeluaran makan naik 18% dibanding minggu lalu. Membatasi Rp 150.000 per minggu mempercepat target Dana Darurat dua bulan.';
  const shown = text.slice(0, Math.max(0, Math.floor((f - 300) * 1.2)));
  const ai = useAppear(280, 32);
  return (
    <ProScene>
      <Section num="03" title="ANALISIS" />
      <Title text="Keputusan berbasis data." sub="Ringkasan pengeluaran dan rekomendasi dari asisten AI." />
      <div style={{ position: 'absolute', top: 680, left: 80, right: 80 }}>
        <Panel style={{ display: 'flex', alignItems: 'center', gap: 34 }}>
          <svg width="320" height="320" viewBox="0 0 320 320" style={{ transform: 'rotate(-90deg)', flex: 'none' }}>
            <circle cx="160" cy="160" r={R} fill="none" stroke="rgba(255,255,255,0.06)" strokeWidth="26" />
            {segs.map(([n, p, col]) => {
              const len = L * p * sweep;
              const el = <circle key={n} cx="160" cy="160" r={R} fill="none" stroke={col} strokeWidth="26" strokeDasharray={`${Math.max(0, len - 8)} ${L}`} strokeDashoffset={-L * acc * sweep} strokeLinecap="round" />;
              acc += p;
              return el;
            })}
          </svg>
          <div style={{ flex: 1 }}>
            {segs.map(([n, p, col], i) => {
              const a = useAppear(60 + i * 10, 26);
              return (
                <div key={n} style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 18, opacity: a }}>
                  <div style={{ width: 14, height: 14, borderRadius: 4, background: col }} />
                  <div style={{ flex: 1, fontSize: 26, color: P.dim }}>{n}</div>
                  <div style={{ fontSize: 26, fontWeight: 600 }}>{Math.round(p * 100)}%</div>
                </div>
              );
            })}
          </div>
        </Panel>
        <Panel style={{ marginTop: 26, opacity: ai, transform: `translateY(${(1 - ai) * 24}px)` }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 18, marginBottom: 18 }}>
            <IconBadge name="spark" size={64} />
            <div style={{ flex: 1 }}>
              <div style={{ fontSize: 30, fontWeight: 600 }}>Rekomendasi</div>
              <div style={{ fontSize: 22, color: P.brandSoft, letterSpacing: 1 }}>Klepon 1.0 · Asisten AI</div>
            </div>
          </div>
          <div style={{ fontSize: 30, lineHeight: 1.45, color: P.text, minHeight: 176 }}>{shown}</div>
        </Panel>
      </div>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 06 Anggaran & pengingat (8 dtk)
export const P06Budget: React.FC = () => {
  const f = useCurrentFrame();
  const pct = tween(f, 40, 170, 0, 0.64);
  const n = useAppear(220, 34);
  return (
    <ProScene>
      <Sfx name="notif" at={222} volume={0.3} />
      <Section num="04" title="ANGGARAN" />
      <Title text="Anggaran terkendali, tagihan tepat waktu." sub="Batas bulanan dan pengingat sebelum jatuh tempo." />
      <div style={{ position: 'absolute', top: 700, left: 80, right: 80 }}>
        <Panel style={{ padding: 34 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 18 }}>
            <IconBadge name="gauge" size={64} />
            <div style={{ fontSize: 28, color: P.dim }}>Anggaran November</div>
          </div>
          <div style={{ fontSize: 64, fontWeight: 600, letterSpacing: -1.5, marginTop: 20 }}>{rp(5000000 * pct)}</div>
          <div style={{ fontSize: 26, color: P.faint }}>dari {rp(5000000)}</div>
          <div style={{ marginTop: 22, height: 10, borderRadius: 6, background: 'rgba(255,255,255,0.08)' }}>
            <div style={{ width: `${pct * 100}%`, height: '100%', borderRadius: 6, background: P.brand }} />
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 16, fontSize: 26 }}>
            <span style={{ color: P.dim }}>{Math.round(pct * 100)}% terpakai</span>
            <span style={{ color: P.pos }}>Sisa {rp((5000000 * (1 - pct)) / 23)} / hari</span>
          </div>
        </Panel>
        <div style={{ marginTop: 40, opacity: n, transform: `translateY(${(1 - n) * -40}px)` }}>
          <Panel style={{ display: 'flex', alignItems: 'center', gap: 22, background: P.panel2 }}>
            <IconBadge name="bell" size={72} color={P.gold} />
            <div style={{ flex: 1 }}>
              <div style={{ fontSize: 22, color: P.gold, letterSpacing: 2 }}>PENGINGAT</div>
              <div style={{ fontSize: 32, fontWeight: 600, marginTop: 4 }}>Tagihan listrik — besok, 09.00</div>
            </div>
            <div style={{ fontSize: 28, fontWeight: 600 }}>{rp(300000)}</div>
          </Panel>
        </div>
      </div>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 07 Tampilan (4 dtk)
export const P07Theme: React.FC = () => {
  const f = useCurrentFrame();
  const m = tween(f, 70, 104, 0, 1);
  const col = (a: string, b: string) => interpolateColors(m, [0, 1], [a, b]);
  return (
    <ProScene>
      <Sfx name="toggle" at={70} volume={0.35} />
      <Section num="05" title="TAMPILAN" />
      <Title text="Mode terang dan gelap." sub="Nyaman dibaca kapan pun." />
      <Device top={640} delay={2}>
        <div style={{ position: 'absolute', inset: 0, background: col('#05070C', '#F4F6FA'), padding: '80px 28px 28px' }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
            <div style={{ fontSize: 32, fontWeight: 600, color: col('#F5F7FA', '#0F172A') }}>Beranda</div>
            <div style={{ width: 120, height: 60, borderRadius: 32, background: col('#1A2030', '#E2E8F0'), position: 'relative' }}>
              <div style={{ position: 'absolute', top: 6, left: 6 + m * 60, width: 48, height: 48, borderRadius: '50%', background: col('#2F6BFF', '#FFFFFF'), display: 'grid', placeItems: 'center', boxShadow: '0 2px 8px rgba(0,0,0,0.25)' }}>
                <Icon name={m > 0.5 ? 'sun' : 'moon'} size={28} color={m > 0.5 ? '#D9A23A' : '#fff'} />
              </div>
            </div>
          </div>
          <div style={{ marginTop: 26, borderRadius: 30, padding: 30, background: 'linear-gradient(135deg,#1D4ED8,#0B2A6B)', color: '#fff' }}>
            <div style={{ fontSize: 22, color: '#C7D7FF' }}>Total saldo</div>
            <div style={{ fontSize: 52, fontWeight: 600, margin: '8px 0 22px' }}>{rp(12450000)}</div>
            <div style={{ display: 'flex', justifyContent: 'space-around' }}>
              <TxTileP kind="out" label="Pengeluaran" primary size={84} />
              <TxTileP kind="in" label="Pemasukan" size={84} />
              <TxTileP kind="swap" label="Transfer" size={84} />
            </div>
          </div>
          {['Makan siang', 'Gaji', 'Transportasi'].map((t, i) => (
            <div key={t} style={{ marginTop: 16, borderRadius: 20, padding: '22px 24px', background: col('#0C1320', '#FFFFFF'), color: col('#F5F7FA', '#0F172A'), fontSize: 26, fontWeight: 500, border: `1px solid ${col('rgba(255,255,255,0.06)', 'rgba(15,23,42,0.06)')}` }}>{t}</div>
          ))}
        </div>
      </Device>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 08 Widget (8 dtk)
const WidgetBox: React.FC<{ d: number; h: number; children: React.ReactNode; style?: React.CSSProperties }> = ({ d, h, children, style }) => {
  const a = useAppear(d, 30);
  return <div style={{ height: h, borderRadius: 34, padding: 26, background: 'linear-gradient(160deg,#0F1B33,#0A1120)', border: `1px solid ${P.line2}`, opacity: a, transform: `translateY(${(1 - a) * 20}px)`, ...style }}>{children}</div>;
};

export const P08Widgets: React.FC = () => (
  <ProScene>
    <Section num="06" title="WIDGET" />
    <Title text="Akses cepat dari layar utama." sub="Lima widget, tanpa perlu membuka aplikasi." />
    <div style={{ position: 'absolute', top: 640, left: 80, right: 80, display: 'grid', gap: 20 }}>
      <WidgetBox d={20} h={210}>
        <div style={{ fontSize: 22, color: P.faint, letterSpacing: 2 }}>SALDO</div>
        <div style={{ fontSize: 56, fontWeight: 600, letterSpacing: -1, marginTop: 4 }}>{rp(12450000)}</div>
        <div style={{ display: 'flex', gap: 28, fontSize: 24, marginTop: 6 }}><span style={{ color: P.pos }}>Masuk {rp(8500000)}</span><span style={{ color: P.neg }}>Keluar {rp(3215000)}</span></div>
      </WidgetBox>
      <WidgetBox d={36} h={180} style={{ display: 'flex', justifyContent: 'space-around', alignItems: 'center' }}>
        <TxTileP kind="out" label="Pengeluaran" primary size={84} />
        <TxTileP kind="in" label="Pemasukan" size={84} />
        <TxTileP kind="swap" label="Transfer" size={84} />
      </WidgetBox>
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 20 }}>
        <WidgetBox d={52} h={220}>
          <div style={{ fontSize: 22, color: P.faint, letterSpacing: 2 }}>ANGGARAN</div>
          <div style={{ fontSize: 44, fontWeight: 600, marginTop: 8 }}>64%</div>
          <div style={{ height: 8, borderRadius: 6, background: 'rgba(255,255,255,0.08)', marginTop: 14 }}><div style={{ width: '64%', height: '100%', borderRadius: 6, background: P.brand }} /></div>
        </WidgetBox>
        <WidgetBox d={68} h={220}>
          <div style={{ fontSize: 22, color: P.faint, letterSpacing: 2 }}>PENGINGAT</div>
          <div style={{ fontSize: 30, fontWeight: 600, marginTop: 12 }}>Tagihan listrik</div>
          <div style={{ fontSize: 24, color: P.gold, marginTop: 6 }}>Besok, 09.00</div>
        </WidgetBox>
      </div>
      <WidgetBox d={84} h={250}>
        <div style={{ fontSize: 22, color: P.faint, letterSpacing: 2, marginBottom: 6 }}>TRANSAKSI TERAKHIR</div>
        {[['out', 'Makan siang', '−Rp 45.000', P.neg], ['in', 'Gaji', '+Rp 8.500.000', P.pos], ['swap', 'Transfer', '−Rp 500.000', P.brandSoft]].map(([k, t, a, col], i) => (
          <div key={i} style={{ display: 'flex', alignItems: 'center', gap: 16, marginTop: 12 }}>
            <div style={{ width: 44, height: 44, borderRadius: 14, background: '#171B22', display: 'grid', placeItems: 'center' }}><TxIcon kind={k as 'out'} size={22} /></div>
            <div style={{ flex: 1, fontSize: 26 }}>{t}</div>
            <div style={{ fontSize: 26, fontWeight: 600, color: col as string }}>{a}</div>
          </div>
        ))}
      </WidgetBox>
    </div>
  </ProScene>
);

// ------------------------------------------------------------------ 09 Sinkronisasi (8 dtk)
export const P09Sync: React.FC = () => {
  const f = useCurrentFrame();
  const a = useAppear(20, 36), b = useAppear(40, 36);
  const flow = (f % 90) / 90;
  return (
    <ProScene>
      <Section num="07" title="SINKRONISASI" />
      <Title text="Ponsel dan web, selalu selaras." sub="Ekspor laporan dan pencadangan otomatis." />
      <div style={{ position: 'absolute', top: 720, left: 80, right: 80, height: 330 }}>
        <div style={{ position: 'absolute', left: 0, top: 0, opacity: a, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 16 }}>
          <div style={{ width: 170, height: 300, borderRadius: 34, border: `1px solid ${P.line2}`, background: P.panel, display: 'grid', placeItems: 'center' }}><Icon name="phone" size={90} color={P.brandSoft} stroke={1.2} /></div>
        </div>
        <div style={{ position: 'absolute', right: 0, top: 30, opacity: b }}>
          <div style={{ width: 460, height: 270, borderRadius: 26, border: `1px solid ${P.line2}`, background: P.panel, display: 'grid', placeItems: 'center' }}><Icon name="laptop" size={150} color={P.brandSoft} stroke={1} /></div>
        </div>
        <div style={{ position: 'absolute', left: 200, right: 490, top: 140, height: 2, background: P.line2 }}>
          {[0, 1, 2].map((i) => {
            const t = (flow + i / 3) % 1;
            return <div key={i} style={{ position: 'absolute', left: `${t * 100}%`, top: -5, width: 12, height: 12, borderRadius: '50%', background: P.brand, opacity: Math.sin(t * Math.PI) }} />;
          })}
        </div>
      </div>
      <div style={{ position: 'absolute', top: 1110, left: 80, right: 80 }}>
        <Row icon="doc" text="Ekspor Excel, PDF, dan CSV" delay={140} />
        <Row icon="cloud" text="Cadangan cloud otomatis" detail="Pemulihan dengan kata sandi akun" delay={170} />
      </div>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 10 Aset digital (10 dtk)
export const P10Digital: React.FC = () => {
  const f = useCurrentFrame();
  const nets: [string, string][] = [['eth', 'Ethereum'], ['base', 'Base'], ['arb', 'Arbitrum'], ['op', 'Optimism'], ['polygon', 'Polygon'], ['bsc', 'BNB Chain'], ['sol', 'Solana'], ['kas', 'Kaspa']];
  const conf = useAppear(330, 34);
  const ok = useAppear(470, 22);
  return (
    <ProScene>
      <Sfx name="ding" at={472} volume={0.3} />
      <Section num="08" title="ASET DIGITAL" />
      <Title text="Dompet aset digital non-kustodian." sub="Kunci privat tetap di perangkat Anda." />
      <div style={{ position: 'absolute', top: 680, left: 80, right: 80, display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', rowGap: 30 }}>
        {nets.map(([id, name], i) => {
          const a = useAppear(40 + i * 8, 28);
          const hl = id === 'kas' ? tween(f, 230, 270, 0, 1) : 0;
          return (
            <div key={id} style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12, opacity: a }}>
              <div style={{ padding: 6, borderRadius: '50%', border: `1px solid ${hl ? `rgba(73,234,203,${0.3 + hl * 0.6})` : P.line}` }}><NetLogo id={id} size={118} /></div>
              <div style={{ fontSize: 24, color: P.dim }}>{name}</div>
            </div>
          );
        })}
      </div>
      <div style={{ position: 'absolute', top: 1110, left: 80, right: 80 }}>
        <div style={{ fontSize: 28, color: P.dim, textAlign: 'center', opacity: tween(f, 240, 280, 0, 1) }}>Kaspa menggunakan SDK resmi <span style={{ color: P.text, fontWeight: 600 }}>rusty-kaspa</span></div>
        <Panel style={{ marginTop: 26, opacity: conf, transform: `translateY(${(1 - conf) * 24}px)` }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 22 }}>
            <NetLogo id="kas" size={72} />
            <div style={{ flex: 1 }}>
              <div style={{ fontSize: 22, color: P.dim }}>Konfirmasi pengiriman</div>
              <div style={{ fontSize: 42, fontWeight: 600 }}>25 KAS</div>
            </div>
            <div style={{ width: 96, height: 96, borderRadius: 28, display: 'grid', placeItems: 'center', border: `1px solid ${ok > 0.5 ? P.pos : P.line2}`, background: ok > 0.5 ? 'rgba(61,214,160,0.12)' : 'transparent' }}>
              <Icon name={ok > 0.5 ? 'check' : 'finger'} size={52} color={ok > 0.5 ? P.pos : P.brandSoft} />
            </div>
          </div>
        </Panel>
        <div style={{ marginTop: 20, fontSize: 21, color: P.faint, textAlign: 'center' }}>Aset kripto mengandung risiko. Simpan frasa pemulihan secara offline.</div>
      </div>
    </ProScene>
  );
};

// ------------------------------------------------------------------ 11 Keamanan (8 dtk)
export const P11Security: React.FC = () => (
  <ProScene>
    <Sfx name="riser" at={370} volume={0.22} />
    <Section num="09" title="KEAMANAN" />
    <Title text="Keamanan berlapis." sub="Dirancang untuk melindungi data dan aset Anda." />
    <div style={{ position: 'absolute', top: 660, left: 80, right: 80 }}>
      <Row icon="lock" text="PIN aplikasi 6 digit" delay={40} />
      <Row icon="finger" text="Autentikasi biometrik" delay={64} />
      <Row icon="key" text="Enkripsi Android Keystore" detail="Frasa pemulihan tidak pernah dikirim ke server" delay={88} />
      <Row icon="shield" text="Verifikasi alamat dari frasa pemulihan" delay={112} />
      <Row icon="check" text="Aturan basis data yang telah diuji" delay={136} />
    </div>
  </ProScene>
);

// ------------------------------------------------------------------ 12 Penutup (6 dtk)
export const P12Close: React.FC = () => {
  const a = useAppear(4, 44), b = useAppear(28, 40), c = useAppear(60, 36);
  return (
    <ProScene>
      <Sfx name="impact" at={2} volume={0.35} />
      <AbsoluteFill style={{ alignItems: 'center', justifyContent: 'center', flexDirection: 'column', paddingBottom: 240 }}>
        <div style={{ opacity: a, transform: `scale(${0.94 + 0.06 * a})` }}><Logo size={220} /></div>
        <div style={{ marginTop: 54, fontSize: 92, fontWeight: 600, letterSpacing: -3, opacity: b }}>DRACK Wallet</div>
        <div style={{ marginTop: 16, fontSize: 38, color: P.dim, opacity: b }}>Kendali penuh atas keuangan Anda.</div>
        <div style={{ marginTop: 70, padding: '30px 64px', borderRadius: 18, fontSize: 38, fontWeight: 600, background: P.brand, opacity: c, transform: `translateY(${(1 - c) * 16}px)` }}>Unduh DRACK Wallet</div>
        <div style={{ marginTop: 26, fontSize: 26, color: P.faint, opacity: c }}>Tersedia untuk Android · Akses web</div>
      </AbsoluteFill>
    </ProScene>
  );
};
