import React from 'react';
import { AbsoluteFill, Img, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { Logo, NetLogo, TxTileP, rp } from '../pro';
import { Bar, Card, Center, Icon, IconBadge, Label, ListCard, ListRow, P, Pill, SceneDef, Shot, tween, typed, useAppear } from './kit';

const S = 'shots-inst/';
const mono = "'DrackInter', Inter, sans-serif";

// ================================================================= 01 PENCATATAN
const VTx: React.FC = () => {
  const f = useCurrentFrame();
  const rows = [
    { kind: 'in' as const, t: 'Gaji', d: 'Pemasukan · Bank', v: '+ Rp 8.500.000', c: P.pos },
    { kind: 'out' as const, t: 'Belanja bulanan', d: 'Pengeluaran · Tunai', v: '- Rp 1.250.000', c: P.neg },
    { kind: 'swap' as const, t: 'Bank ke GoPay', d: 'Transfer · antar rekening', v: 'Rp 500.000', c: P.text },
  ];
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 36 }}>
      <div style={{ display: 'flex', gap: 90, marginTop: 10 }}>
        <TxTileP kind="in" label="Pemasukan" size={130} press={f > 40 && f < 52 ? 1 : 0} />
        <TxTileP kind="out" label="Pengeluaran" primary size={130} press={f > 70 && f < 82 ? 1 : 0} />
        <TxTileP kind="swap" label="Transfer" size={130} press={f > 100 && f < 112 ? 1 : 0} />
      </div>
      <Card style={{ width: 830, padding: '10px 28px' }} delay={20}>
        {rows.map((r, i) => <TxLine key={r.t} {...r} delay={46 + i * 28} />)}
      </Card>
    </Center>
  );
};
const TxLine: React.FC<{ kind: 'in' | 'out' | 'swap'; t: string; d: string; v: string; c: string; delay: number }> = ({ kind, t, d, v, c, delay }) => {
  const a = useAppear(delay, 26);
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 22, padding: '24px 0', borderBottom: `1px solid ${P.line}`, opacity: a, transform: `translateX(${(1 - a) * 40}px)` }}>
      <div style={{ width: 66, height: 66, borderRadius: 22, background: kind === 'out' ? P.brand : '#171B22', display: 'grid', placeItems: 'center' }}><Icon name={kind === 'in' ? 'chart' : kind === 'out' ? 'cash' : 'swap'} size={34} color="#fff" /></div>
      <div style={{ flex: 1 }}><div style={{ fontSize: 33, fontWeight: 500 }}>{t}</div><div style={{ fontSize: 23, color: P.faint }}>{d}</div></div>
      <div style={{ fontSize: 31, fontWeight: 600, color: c }}>{v}</div>
    </div>
  );
};

const VCat: React.FC = () => {
  const f = useCurrentFrame();
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 20 }}>
      <Card style={{ width: 830, padding: '24px 30px' }}>
        <CatRow icon="cash" t="Makanan & Minuman" used="Rp 1.800.000" lim="Rp 2.500.000" pct={72} delay={8} />
        <CatRow icon="cart" t="Makanan › Kopi" used="Rp 120.000" lim="Rp 300.000" pct={40} sub delay={34} />
        <CatRow icon="bell" t="Tagihan" used="Rp 950.000" lim="Rp 1.000.000" pct={95} color={P.gold} delay={60} />
      </Card>
      <Card style={{ width: 830, padding: '22px 30px' }} delay={70}>
        <Label>Ikon kategori dapat diatur</Label>
        <div style={{ display: 'flex', gap: 18, marginTop: 18 }}>
          {['cash', 'cart', 'bell', 'heart', 'target', 'wallet', 'tag'].map((n, i) => {
            const on = Math.floor((f - 90) / 22) % 7 === i && f > 90;
            return <div key={n} style={{ width: 90, height: 90, borderRadius: 26, display: 'grid', placeItems: 'center', border: `1.5px solid ${on ? P.brandSoft : P.line2}`, background: on ? 'rgba(47,107,255,0.25)' : 'rgba(47,107,255,0.06)' }}><Icon name={n} size={42} color={on ? '#fff' : P.brandSoft} /></div>;
          })}
        </div>
      </Card>
    </Center>
  );
};
const CatRow: React.FC<{ icon: string; t: string; used: string; lim: string; pct: number; delay: number; sub?: boolean; color?: string }> = ({ icon, t, used, lim, pct, delay, sub, color }) => {
  const a = useAppear(delay, 26);
  return (
    <div style={{ padding: '18px 0', marginLeft: sub ? 44 : 0, opacity: a }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 18 }}>
        <IconBadge name={icon} size={58} />
        <div style={{ flex: 1, fontSize: 31, fontWeight: 500 }}>{t}</div>
        <div style={{ fontSize: 23, color: P.dim }}>{used} / {lim}</div>
      </div>
      <div style={{ marginTop: 14 }}><Bar pct={pct} color={color ?? P.brand} delay={delay + 6} /></div>
    </div>
  );
};

const VSwipeVoice: React.FC = () => {
  const f = useCurrentFrame();
  const sw = tween(f, 24, 70, 0, -250);
  const wave = (i: number) => 14 + 38 * Math.abs(Math.sin(f / 7 + i * 0.9)) * (f > 100 ? 1 : 0.15);
  const text = typed('makan siang 45 ribu', f, 110, 14);
  const parsed = useAppear(190, 24);
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 26 }}>
      <Card style={{ width: 830, padding: 0, overflow: 'hidden', position: 'relative', height: 150 }}>
        <div style={{ position: 'absolute', right: 0, top: 0, bottom: 0, display: 'flex' }}>
          <div style={{ width: 125, background: P.brand, display: 'grid', placeItems: 'center' }}><div style={{ textAlign: 'center' }}><Icon name="edit" size={38} color="#fff" /><div style={{ fontSize: 21, fontWeight: 600 }}>Ubah</div></div></div>
          <div style={{ width: 125, background: '#B84A4A', display: 'grid', placeItems: 'center' }}><div style={{ textAlign: 'center' }}><Icon name="trash" size={38} color="#fff" /><div style={{ fontSize: 21, fontWeight: 600 }}>Hapus</div></div></div>
        </div>
        <div style={{ position: 'absolute', inset: 0, background: P.panel2, display: 'flex', alignItems: 'center', gap: 22, padding: '0 30px', transform: `translateX(${sw}px)`, borderRadius: 28 }}>
          <div style={{ width: 66, height: 66, borderRadius: 22, background: P.brand, display: 'grid', placeItems: 'center' }}><Icon name="cash" size={34} color="#fff" /></div>
          <div style={{ flex: 1 }}><div style={{ fontSize: 33, fontWeight: 500 }}>Belanja bulanan</div><div style={{ fontSize: 23, color: P.faint }}>Geser ke kiri untuk ubah atau hapus</div></div>
          <div style={{ fontSize: 31, fontWeight: 600, color: P.neg }}>- Rp 1.250.000</div>
        </div>
      </Card>
      <Card style={{ width: 830, height: 440, padding: 30 }} delay={80}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 30 }}>
          <div style={{ width: 110, height: 110, borderRadius: 55, background: P.brand, display: 'grid', placeItems: 'center', boxShadow: `0 0 0 ${(f % 50) * 0.9}px rgba(47,107,255,${0.35 - (f % 50) * 0.007})` }}><Icon name="mic" size={52} color="#fff" /></div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center', height: 90 }}>{Array.from({ length: 18 }).map((_, i) => <div key={i} style={{ width: 8, height: wave(i), borderRadius: 4, background: P.brandSoft }} />)}</div>
        </div>
        <div style={{ marginTop: 28, fontSize: 38, fontWeight: 500, minHeight: 52 }}>{text}<span style={{ opacity: f % 30 < 15 ? 1 : 0, color: P.brandSoft }}>|</span></div>
        <div style={{ marginTop: 22, opacity: parsed, transform: `translateY(${(1 - parsed) * 16}px)`, padding: '20px 24px', borderRadius: 22, border: `1px solid ${P.line2}`, background: 'rgba(47,107,255,0.08)' }}>
          <Label>Hasil pengenalan</Label>
          <div style={{ marginTop: 8, fontSize: 32, fontWeight: 600 }}>Pengeluaran · Rp 45.000</div>
        </div>
      </Card>
    </Center>
  );
};

const VReminder: React.FC = () => {
  const f = useCurrentFrame();
  const n = tween(f, 30, 66, -200, 0);
  const o = useAppear(30, 20);
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 28 }}>
      <Card style={{ width: 830 }}>
        <Label>Pengingat Pembayaran</Label>
        <ListRow icon="bell" title="Listrik" detail="Jatuh tempo 20 Nov · setiap bulan" right="Rp 450.000" delay={10} />
        <div style={{ height: 16 }} />
        <ListRow icon="bell" title="Internet" detail="Jatuh tempo 25 Nov · setiap bulan" right="Rp 350.000" delay={26} />
      </Card>
      <div style={{ width: 830, padding: '26px 30px', borderRadius: 28, background: '#141C2C', border: `1px solid ${P.line2}`, display: 'flex', gap: 22, alignItems: 'center', transform: `translateY(${n}px)`, opacity: o, boxShadow: '0 30px 60px -30px rgba(0,0,0,0.8)' }}>
        <IconBadge name="bell" size={70} />
        <div><div style={{ fontSize: 22, color: P.faint }}>DRACK Wallet · notifikasi</div><div style={{ fontSize: 31, fontWeight: 600, marginTop: 4 }}>Tagihan listrik jatuh tempo besok</div></div>
      </div>
    </Center>
  );
};

export const SC_CATAT: SceneDef = {
  num: '01', name: 'PENCATATAN',
  beats: [
    { tag: 'Pemasukan · pengeluaran · transfer', title: 'Tiga jenis transaksi', desc: 'Pemasukan, pengeluaran, dan transfer antar rekening dicatat dalam satu alur.', dur: 150, visual: VTx, sfx: [['tap', 40], ['tap', 70], ['tap', 100]] },
    { tag: 'Kategori & subkategori', title: 'Kategori, subkategori, dan anggaran', desc: 'Ikon dapat diatur. Anggaran per kategori atau subkategori.', dur: 170, visual: VCat, sfx: [['pop', 8]] },
    { tag: 'Geser · input suara', title: 'Geser untuk mengubah, ucapkan untuk mencatat', desc: 'Geser baris untuk ubah atau hapus. Input suara mengenali nominal.', dur: 160, visual: VSwipeVoice, sfx: [['whoosh', 24], ['key', 110]] },
    { tag: 'Pengingat tagihan', title: 'Pengingat tagihan dan notifikasi', desc: 'Tagihan rutin diingatkan sebelum jatuh tempo.', dur: 120, visual: VReminder, sfx: [['notif', 36]] },
  ],
};

// ================================================================= 02 ASET
const VCombined: React.FC = () => {
  const f = useCurrentFrame();
  const total = Math.round(tween(f, 20, 90, 0, 23578000));
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 22 }}>
      <Card style={{ width: 830 }}>
        <Label>Total nilai aset · saldo gabungan</Label>
        <div style={{ fontSize: 80, fontWeight: 600, letterSpacing: -2, marginTop: 8 }}>{rp(total)}</div>
      </Card>
      <ListCard delay={30} rows={[
        { icon: 'bank', title: 'Rekening (3)', detail: 'Bank · Tunai · Dompet elektronik', right: 'Rp 22.078.000' },
        { icon: 'target', title: 'Kantong (3)', detail: 'Tabungan bertarget', right: 'Rp 1.500.000' },
      ]} />
    </Center>
  );
};
export const SC_ASET: SceneDef = {
  num: '02', name: 'ASET',
  beats: [
    { tag: 'Banyak rekening', title: 'Banyak rekening dan kantong tabungan', desc: 'Bank, tunai, dan dompet elektronik. Kantong untuk tujuan menabung.', dur: 200, visual: () => <Center><Shot src={`${S}a-aset.webp`} ratio={1350 / 624} y0={0} y1={0.35} w={600} /></Center> },
    { tag: 'Kantong bertarget · saldo gabungan', title: 'Saldo gabungan, terlihat sekaligus', desc: 'Total rekening dan kantong dihitung otomatis.', dur: 160, visual: VCombined, sfx: [['coin', 20]] },
  ],
};

// ================================================================= 03 ANALISIS
const Donut: React.FC = () => {
  const f = useCurrentFrame();
  const parts: [string, number, string][] = [['Makanan', 38, P.brand], ['Transportasi', 24, P.brandSoft], ['Tagihan', 21, P.gold], ['Lainnya', 17, '#4B5A75']];
  const r = 130, c = 2 * Math.PI * r;
  let off = 0;
  const k = tween(f, 6, 70, 0, 1);
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 26 }}>
      <Card style={{ width: 830, display: 'flex', alignItems: 'center', gap: 40 }}>
        <svg width={330} height={330} viewBox="0 0 330 330">
          {parts.map(([n, p, col]) => {
            const len = (p / 100) * c * k;
            const el = <circle key={n} cx={165} cy={165} r={r} fill="none" stroke={col} strokeWidth={42} strokeDasharray={`${Math.max(0, len - 3)} ${c}`} strokeDashoffset={-off * k} transform="rotate(-90 165 165)" />;
            off += (p / 100) * c;
            return el;
          })}
          <text x={165} y={158} textAnchor="middle" fill={P.faint} fontSize={22} fontFamily={mono}>Pengeluaran</text>
          <text x={165} y={196} textAnchor="middle" fill={P.text} fontSize={34} fontWeight={600} fontFamily={mono}>Rp 2,49 jt</text>
        </svg>
        <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 20 }}>
          {parts.map(([n, p, col], i) => <Leg key={n} n={n} p={p} col={col} delay={20 + i * 10} />)}
        </div>
      </Card>
      <Card style={{ width: 830 }} delay={50}>
        <Label>Ringkasan pengeluaran · bulan ini</Label>
        <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 12, fontSize: 30 }}><span style={{ color: P.dim }}>Pemasukan</span><b style={{ color: P.pos }}>Rp 8.500.000</b></div>
        <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 10, fontSize: 30 }}><span style={{ color: P.dim }}>Pengeluaran</span><b style={{ color: P.neg }}>Rp 2.491.000</b></div>
      </Card>
    </Center>
  );
};
const Leg: React.FC<{ n: string; p: number; col: string; delay: number }> = ({ n, p, col, delay }) => {
  const a = useAppear(delay, 24);
  return <div style={{ display: 'flex', alignItems: 'center', gap: 16, opacity: a }}><span style={{ width: 18, height: 18, borderRadius: 6, background: col }} /><span style={{ flex: 1, fontSize: 28 }}>{n}</span><b style={{ fontSize: 30 }}>{p}%</b></div>;
};

const VTrend: React.FC = () => {
  const f = useCurrentFrame();
  const pts = [30, 34, 28, 40, 38, 52, 46, 60, 55, 48, 62, 58, 70, 66, 74];
  const W = 770, H = 230;
  const path = pts.map((v, i) => `${i ? 'L' : 'M'}${(i / (pts.length - 1)) * W},${H - (v / 80) * H}`).join(' ');
  const k = tween(f, 6, 80, 0, 1);
  const score = Math.round(tween(f, 40, 120, 0, 86));
  const R = 78, C = 2 * Math.PI * R;
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 22 }}>
      <Card style={{ width: 830 }}>
        <Label>Tren pengeluaran · 30 hari</Label>
        <svg width={W} height={H + 20} style={{ marginTop: 16, overflow: 'visible' }}>
          {[0, 1, 2].map((i) => <line key={i} x1={0} x2={W} y1={(i + 0.5) * (H / 3)} y2={(i + 0.5) * (H / 3)} stroke={P.line} />)}
          <path d={path} fill="none" stroke={P.brandSoft} strokeWidth={5} strokeLinecap="round" strokeLinejoin="round" pathLength={1} strokeDasharray={1} strokeDashoffset={1 - k} />
        </svg>
      </Card>
      <Card style={{ width: 830, display: 'flex', alignItems: 'center', gap: 36 }} delay={30}>
        <svg width={190} height={190} viewBox="0 0 190 190">
          <circle cx={95} cy={95} r={R} fill="none" stroke="rgba(255,255,255,0.08)" strokeWidth={16} />
          <circle cx={95} cy={95} r={R} fill="none" stroke={P.pos} strokeWidth={16} strokeLinecap="round" strokeDasharray={C} strokeDashoffset={C * (1 - score / 100)} transform="rotate(-90 95 95)" />
          <text x={95} y={106} textAnchor="middle" fill={P.text} fontSize={50} fontWeight={600} fontFamily={mono}>{score}</text>
        </svg>
        <div><Label>Skor kesehatan keuangan</Label><div style={{ fontSize: 36, fontWeight: 600, marginTop: 8 }}>{score} dari 100</div><div style={{ fontSize: 24, color: P.faint, marginTop: 4 }}>Dihitung dari data transaksi Anda</div></div>
      </Card>
    </Center>
  );
};

const VKlepon: React.FC = () => {
  const f = useCurrentFrame();
  const q = typed('Kategori mana yang paling boros?', f, 30, 20);
  const ans = useAppear(120, 30);
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 22 }}>
      <Card style={{ width: 830 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 20 }}><IconBadge name="spark" size={72} /><div><div style={{ fontSize: 34, fontWeight: 600 }}>Klepon 1.0 · Analisis Keuangan</div><div style={{ fontSize: 24, color: P.faint }}>Asisten AI · analisis dan tanya jawab</div></div></div>
        <div style={{ marginTop: 26, padding: '18px 24px', borderRadius: 999, border: `1px solid ${P.line2}`, fontSize: 30, minHeight: 36 }}>{q}<span style={{ opacity: f % 30 < 15 ? 1 : 0, color: P.brandSoft }}>|</span></div>
        <div style={{ marginTop: 22, padding: '22px 26px', borderRadius: 24, background: 'rgba(47,107,255,0.1)', border: `1px solid ${P.line}`, fontSize: 28, lineHeight: 1.4, color: P.dim, opacity: ans, transform: `translateY(${(1 - ans) * 20}px)` }}>
          Pengeluaran terbesar bulan ini ada pada kategori Makanan & Minuman, sekitar 38% dari total pengeluaran.
        </div>
      </Card>
    </Center>
  );
};

const VLimit: React.FC = () => {
  const f = useCurrentFrame();
  const n = Math.round(tween(f, 20, 80, 0, 18));
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 22 }}>
      <Card style={{ width: 830 }}>
        <Label>Pemakaian Klepon hari ini</Label>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', marginTop: 14 }}><span style={{ fontSize: 40, fontWeight: 600 }}>{n} pertanyaan</span><span style={{ fontSize: 26, color: P.faint }}>batas harian per akun</span></div>
        <div style={{ marginTop: 20 }}><Bar pct={30} delay={14} h={16} /></div>
      </Card>
      <Card style={{ width: 830, display: 'flex', gap: 22, alignItems: 'center' }} delay={30}>
        <IconBadge name="shield" size={72} />
        <div style={{ fontSize: 30, lineHeight: 1.35 }}>Klepon adalah asisten AI, bukan penasihat keuangan berlisensi. Keputusan tetap pada Anda.</div>
      </Card>
    </Center>
  );
};

export const SC_ANALISIS: SceneDef = {
  num: '03', name: 'ANALISIS',
  beats: [
    { tag: 'Ringkasan · donat', title: 'Ringkasan dan diagram donat', desc: 'Persentase pengeluaran per kategori, dalam satu pandangan.', dur: 150, visual: Donut, sfx: [['pop', 10]] },
    { tag: 'Tren 30 hari · skor', title: 'Tren 30 hari dan skor kesehatan', desc: 'Pantau arah pengeluaran dan nilai kesehatan keuangan.', dur: 150, visual: VTrend },
    { tag: 'Klepon 1.0', title: 'Klepon 1.0: analisis dan tanya jawab', desc: 'Ajukan pertanyaan tentang data keuangan Anda.', dur: 170, visual: VKlepon, sfx: [['key', 40], ['ding', 128]] },
    { tag: 'Batas harian', title: 'Pemakaian dibatasi per hari', desc: 'Setiap akun memiliki batas pertanyaan harian.', dur: 130, visual: VLimit },
  ],
  foot: 'Contoh tampilan · data contoh. Klepon adalah asisten, bukan penasihat keuangan berlisensi.',
};

// ================================================================= 04 UTANG & PIUTANG
const VDebtForm: React.FC = () => {
  const f = useCurrentFrame();
  const bal = Math.round(tween(f, 80, 120, 22078000, 22578000));
  const fields: [string, string, string][] = [['Nama orang', 'Budi', 'users'], ['Rekening', 'Bank', 'bank'], ['Tanggal dan jam', '13 Nov 2026 · 14.30', 'clock'], ['Jatuh tempo', '13 Des 2026', 'calendar']];
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 14 }}>
      {fields.map(([l, v, ic], i) => <ListRow key={l} icon={ic} title={v} detail={l} delay={4 + i * 14} />)}
      <Card style={{ width: 830, padding: '20px 28px' }} delay={70}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div><Label>Saldo rekening Bank</Label><div style={{ fontSize: 40, fontWeight: 600, marginTop: 6 }}>{rp(bal)}</div></div>
          <div style={{ fontSize: 26, color: P.pos, fontWeight: 600 }}>+ Rp 500.000</div>
        </div>
      </Card>
    </Center>
  );
};
const VDebtList: React.FC = () => {
  const f = useCurrentFrame();
  const paid = tween(f, 30, 90, 0, 100);
  const lunas = useAppear(100, 20);
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 22 }}>
      <Card style={{ width: 830 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}><div><div style={{ fontSize: 34, fontWeight: 600 }}>Budi</div><div style={{ fontSize: 24, color: P.faint }}>Utang · cicilan ke-2 dari 3</div></div><Pill color={lunas > 0.5 ? P.pos : P.gold}>{lunas > 0.5 ? 'Lunas' : 'Belum lunas'}</Pill></div>
        <div style={{ marginTop: 24 }}><Bar pct={paid} color={P.pos} delay={14} h={16} /></div>
        <div style={{ marginTop: 16, display: 'flex', justifyContent: 'space-between', fontSize: 25, color: P.dim }}><span>Dibayar Rp {Math.round((paid / 100) * 500).toLocaleString('id-ID')}.000</span><span>Total Rp 500.000</span></div>
      </Card>
      <Card style={{ width: 830, display: 'flex', gap: 14, flexWrap: 'wrap' }} delay={40}>
        <Pill delay={50}>Bayar sebagian</Pill><Pill delay={62}>Tambah pokok</Pill><Pill delay={74}>Tandai lunas</Pill>
        <div style={{ width: '100%', fontSize: 26, color: P.faint, marginTop: 8 }}>Daftar kontak nama orang tersimpan di aplikasi.</div>
      </Card>
    </Center>
  );
};
export const SC_UTANG: SceneDef = {
  num: '04', name: 'UTANG & PIUTANG',
  beats: [
    { tag: 'Utang & piutang', title: 'Utang dan piutang tercatat rapi', desc: 'Pinjaman ke dan dari orang lain, tersinkron dengan akun Anda.', dur: 140, visual: () => <Center><Shot src={`${S}a-utang.webp`} ratio={1350 / 624} y0={0} y1={0.5} w={600} /></Center> },
    { tag: 'Rekening · tanggal & jam', title: 'Pilih rekening, tanggal, dan jam', desc: 'Saldo rekening ikut berubah saat pinjaman dicatat.', dur: 160, visual: VDebtForm, sfx: [['coin', 82]] },
    { tag: 'Cicilan · jatuh tempo · lunas', title: 'Cicilan, penambahan, dan pelunasan', desc: 'Pantau jatuh tempo hingga status lunas.', dur: 120, visual: VDebtList, sfx: [['ding', 100]] },
  ],
};

// ================================================================= 05 RUANG PASANGAN
const ps = (n: string) => `${S}p-${n}.webp`;
const PH = (src: string, y0 = 0, y1 = 0.1): React.FC => () => <Center><Shot src={src} ratio={2580 / 1200} y0={y0} y1={y1} w={680} /></Center>;
const VInvite: React.FC = () => {
  const f = useCurrentFrame();
  const code = typed('K7M2-Q9XA', f, 24, 10);
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 22 }}>
      <Card style={{ width: 830, textAlign: 'center' }}>
        <Label>Kode undangan pasangan</Label>
        <div style={{ fontSize: 96, fontWeight: 600, letterSpacing: 10, marginTop: 20, minHeight: 112 }}>{code}</div>
      </Card>
      <ListCard delay={40} rows={[{ icon: 'link', title: 'Bagikan tautan atau kode', detail: 'Pasangan bergabung dari drack.site/join' }, { icon: 'mail', title: 'Cukup akun email', detail: 'Tanpa nomor telepon' }]} />
    </Center>
  );
};
const VFlip: React.FC = () => {
  const f = useCurrentFrame();
  const ang = tween(f, 40, 80, 0, 180);
  const back = ang > 90;
  return (
    <Center>
      <div style={{ perspective: 1600 }}>
        <div style={{ transform: `rotateY(${back ? ang - 180 : ang}deg)` }}>
          <Shot src={back ? ps('6c-kartu-terbuka') : ps('6b-kartu-tertutup')} ratio={2580 / 1200} y0={0.12} y1={0.15} w={680} />
        </div>
      </div>
    </Center>
  );
};
export const SC_PASANGAN: SceneDef = {
  num: '05', name: 'RUANG PASANGAN',
  beats: [
    { tag: 'Kode undangan', title: 'Undang pasangan dengan kode', desc: 'Cukup akun email untuk bergabung.', dur: 100, visual: VInvite, sfx: [['key', 24]] },
    { tag: 'Kas bersama', title: 'Kas bersama dengan reaksi', desc: 'Catat uang masuk dan keluar berdua.', dur: 110, visual: PH(ps('1b-kas-bulan-filter'), 0.0, 0.35) },
    { tag: 'Kantong', title: 'Kantong bersama, ikon dapat diubah', desc: 'Tambah dan ubah jenis kantong sesuai kebutuhan.', dur: 90, visual: PH(ps('1e-ubah-kantong'), 0.7, 0.8) },
    { tag: 'Bagi Adil', title: 'Bagi Adil sesuai penghasilan', desc: 'Porsi patungan mengikuti penghasilan masing-masing.', dur: 100, visual: PH(ps('3-bagi-adil'), 0.05, 0.5) },
    { tag: 'Kesehatan', title: 'Kesehatan keuangan bersama', desc: 'Skor dihitung dari transaksi dan target bersama.', dur: 90, visual: PH(ps('2-kesehatan'), 0.0, 0.25) },
    { tag: 'Impian', title: 'Impian bersama dengan tenggat', desc: 'Setor bertahap hingga target tercapai.', dur: 100, visual: PH(ps('4b-impian-tenggat'), 0, 0.6) },
    { tag: 'Belanja', title: 'Daftar belanja bersama', desc: 'Centang barang yang sudah dibeli.', dur: 80, visual: PH(ps('5-belanja'), 0.0, 0.0) },
    { tag: 'Kartu obrolan', title: 'Kartu obrolan', desc: 'Kartu flip acak untuk membuka pertanyaan berdua.', dur: 110, visual: VFlip, sfx: [['toggle', 40]] },
  ],
};

// ================================================================= 06 ASET DIGITAL
const VImport: React.FC = () => {
  const f = useCurrentFrame();
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 22 }}>
      <Card style={{ width: 830 }}>
        <Label>Frasa pemulihan · BIP39</Label>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 12, marginTop: 20 }}>
          {Array.from({ length: 12 }).map((_, i) => {
            const a = useAppear(8 + i * 4, 18);
            return <div key={i} style={{ padding: '14px 12px', borderRadius: 16, border: `1px solid ${P.line2}`, fontSize: 24, color: P.dim, opacity: a }}>{i + 1} · {f > 70 ? '••••••' : ''}</div>;
          })}
        </div>
      </Card>
      <ListCard delay={50} rows={[{ icon: 'key', title: 'Impor frasa pemulihan', detail: 'Kunci privat tidak keluar dari perangkat' }, { icon: 'lock', title: 'Disimpan di Android Keystore', detail: 'Setiap kirim dikonfirmasi sidik jari atau PIN' }]} />
    </Center>
  );
};
const VNets: React.FC = () => {
  const evm: [string, string][] = [['eth', 'Ethereum'], ['base', 'Base'], ['arb', 'Arbitrum'], ['op', 'Optimism'], ['polygon', 'Polygon'], ['bsc', 'BNB Chain']];
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 20 }}>
      <Card style={{ width: 830 }}>
        <Label>Jaringan EVM</Label>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 18, marginTop: 18 }}>
          {evm.map(([id, n], i) => <NetCell key={id} delay={8 + i * 8} name={n}><NetLogo id={id} size={56} /></NetCell>)}
        </div>
      </Card>
      <Card style={{ width: 830 }} delay={50}>
        <Label>Jaringan lain</Label>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 18, marginTop: 18 }}>
          <NetCell delay={60} name="Solana"><NetLogo id="sol" size={56} /></NetCell>
          <NetCell delay={68} name="Kaspa"><NetLogo id="kas" size={56} /></NetCell>
          <NetCell delay={76} name="XRP Ledger"><div style={{ width: 56, height: 56, borderRadius: 28, background: '#23292F', display: 'grid', placeItems: 'center', fontSize: 20, fontWeight: 700 }}>XRP</div></NetCell>
        </div>
      </Card>
    </Center>
  );
};
const NetCell: React.FC<{ name: string; delay: number; children: React.ReactNode }> = ({ name, delay, children }) => {
  const a = useAppear(delay, 22);
  return <div style={{ display: 'flex', alignItems: 'center', gap: 14, padding: '14px 16px', borderRadius: 20, border: `1px solid ${P.line}`, background: P.panel2, opacity: a, transform: `scale(${0.94 + 0.06 * a})` }}>{children}<span style={{ fontSize: 25, fontWeight: 500 }}>{name}</span></div>;
};
const VSend: React.FC = () => (
  <Center style={{ flexDirection: 'row', gap: 30 }}>
    <Shot src="shots/defi.webp" ratio={1519 / 719} y0={0} y1={0.1} w={376} delay={4} />
    <Shot src="shots/defi-kirim.webp" ratio={1519 / 719} y0={0} y1={0.1} w={376} delay={26} />
  </Center>
);
const VWatch: React.FC = () => {
  const f = useCurrentFrame();
  const scan = tween(f % 120, 0, 120, 0, 1);
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 20 }}>
      <Card style={{ width: 830 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 18 }}><IconBadge name="eye" size={64} /><div style={{ flex: 1 }}><div style={{ fontSize: 31, fontWeight: 600 }}>Mode pantau di website</div><div style={{ fontSize: 23, color: P.faint }}>Hanya alamat publik, tanpa kunci privat</div></div><Pill>Hanya pantau</Pill></div>
      </Card>
      <Card style={{ width: 830, display: 'flex', gap: 28, alignItems: 'center' }} delay={30}>
        <div style={{ width: 190, height: 190, borderRadius: 22, border: `2px dashed ${P.brandSoft}`, position: 'relative', display: 'grid', placeItems: 'center', flex: 'none' }}>
          <Icon name="qr" size={90} color={P.brandSoft} />
          <div style={{ position: 'absolute', left: 8, right: 8, top: 8 + scan * 170, height: 3, background: P.brandSoft, boxShadow: `0 0 18px ${P.brand}` }} />
        </div>
        <div style={{ fontSize: 26, lineHeight: 1.45, color: P.dim }}><b style={{ color: P.text, fontSize: 31 }}>Pemindai QRIS</b><br />Membaca nama merchant, kota, dan nominal. Hanya baca, tidak membayar.</div>
      </Card>
    </Center>
  );
};
export const SC_DIGITAL: SceneDef = {
  num: '06', name: 'ASET DIGITAL',
  beats: [
    { tag: 'Impor BIP39', title: 'DeFi Wallet: impor frasa pemulihan', desc: 'Dompet non-kustodian. Kunci tetap di perangkat Anda.', dur: 150, visual: VImport, sfx: [['pop', 10]] },
    { tag: 'EVM · Solana · Kaspa · XRP', title: 'Empat keluarga jaringan', desc: 'Enam jaringan EVM, Solana, Kaspa, dan XRP Ledger.', dur: 160, visual: VNets },
    { tag: 'Terima & kirim', title: 'Terima dan kirim', desc: 'Dikonfirmasi dengan sidik jari atau PIN.', dur: 170, visual: VSend },
    { tag: 'Pantau · QRIS', title: 'Pantau di web, baca QRIS', desc: 'Mode pantau hanya-baca dan pemindai QRIS.', dur: 180, visual: VWatch },
  ],
  foot: 'Aset digital berisiko. Bukan nasihat investasi. Contoh tampilan · data contoh.',
};

// ================================================================= 07 KEAMANAN
const VPin: React.FC = () => {
  const f = useCurrentFrame();
  const dots = Math.min(6, Math.floor(f / 14));
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 20 }}>
      <Card style={{ width: 830, display: 'flex', justifyContent: 'center', gap: 28, padding: '34px 30px' }}>
        {Array.from({ length: 6 }).map((_, i) => <div key={i} style={{ width: 34, height: 34, borderRadius: 17, background: i < dots ? P.text : 'transparent', border: `2px solid ${P.line2}` }} />)}
      </Card>
      <ListCard delay={30} rows={[{ icon: 'lock', title: 'PIN aplikasi', detail: 'Kunci saat aplikasi dibuka' }, { icon: 'finger', title: 'Sidik jari', detail: 'Konfirmasi cepat dan pengiriman aset' }, { icon: 'key', title: 'Android Keystore', detail: 'Penyimpanan kunci aset digital' }]} />
    </Center>
  );
};
const VAcct: React.FC = () => {
  const f = useCurrentFrame();
  return (
    <Center style={{ justifyContent: 'flex-start', gap: 20 }}>
      <Card style={{ width: 830, display: 'flex', justifyContent: 'center', gap: 16, padding: '34px 30px' }}>
        {Array.from({ length: 6 }).map((_, i) => <div key={i} style={{ width: 82, height: 100, borderRadius: 18, border: `1.5px solid ${P.line2}`, display: 'grid', placeItems: 'center', fontSize: 50, fontWeight: 600 }}>{f > 20 + i * 8 ? '4829 17'[i] : ''}</div>)}
      </Card>
      <ListCard delay={30} rows={[{ icon: 'mail', title: 'Verifikasi email dengan kode', detail: 'Akun terhubung ke alamat email Anda' }, { icon: 'key', title: 'Atur ulang kata sandi lewat email', detail: 'Tersedia di aplikasi dan website' }, { icon: 'shield', title: 'Data per akun', detail: 'Aturan akses Row Level Security' }]} />
    </Center>
  );
};
export const SC_KEAMANAN: SceneDef = {
  num: '07', name: 'KEAMANAN',
  beats: [
    { tag: 'PIN · sidik jari · Keystore', title: 'Kunci aplikasi berlapis', desc: 'PIN, sidik jari, dan penyimpanan kunci di Android Keystore.', dur: 180, visual: VPin, sfx: [['tap', 14], ['tap', 28], ['tap', 42], ['ding', 90]] },
    { tag: 'Verifikasi email · RLS', title: 'Akun yang terverifikasi', desc: 'Kode verifikasi, atur ulang kata sandi, dan akses data per akun.', dur: 180, visual: VAcct, sfx: [['key', 28], ['key', 44]] },
  ],
};

// ================================================================= 08 SINKRONISASI, CADANGAN, EKSPOR
const VSync: React.FC = () => {
  const f = useCurrentFrame();
  const p = (f % 70) / 70;
  return (
    <Center style={{ gap: 30 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 20 }}>
        <div style={{ width: 230, height: 230, borderRadius: 40, border: `1px solid ${P.line2}`, background: P.panel, display: 'grid', placeItems: 'center' }}><div style={{ textAlign: 'center' }}><Icon name="phone" size={92} color={P.brandSoft} /><div style={{ fontSize: 28, marginTop: 8 }}>Ponsel</div></div></div>
        <div style={{ width: 150, position: 'relative', height: 40 }}>
          <div style={{ position: 'absolute', top: 19, left: 0, right: 0, height: 2, background: P.line2 }} />
          <div style={{ position: 'absolute', top: 10, left: p * 130, width: 20, height: 20, borderRadius: 10, background: P.brandSoft }} />
          <div style={{ position: 'absolute', top: 10, left: (1 - p) * 130, width: 20, height: 20, borderRadius: 10, background: P.pos, opacity: 0.8 }} />
        </div>
        <div style={{ width: 230, height: 230, borderRadius: 40, border: `1px solid ${P.line2}`, background: P.panel, display: 'grid', placeItems: 'center' }}><div style={{ textAlign: 'center' }}><Icon name="laptop" size={92} color={P.brandSoft} /><div style={{ fontSize: 28, marginTop: 8 }}>Website</div></div></div>
      </div>
      <Pill>Dua arah · realtime</Pill>
    </Center>
  );
};
const VBackup: React.FC = () => (
  <Center style={{ justifyContent: 'flex-start', gap: 20 }}>
    <ListCard delay={6} rows={[{ icon: 'cloud', title: 'Cadangan Google Drive otomatis', detail: 'Berjalan harian saat aplikasi ke latar belakang' }, { icon: 'sync', title: 'Pemulihan data', detail: 'Pulihkan dari cadangan terakhir' }]} />
  </Center>
);
const VExport: React.FC = () => (
  <Center style={{ justifyContent: 'flex-start', gap: 20 }}>
    <Card style={{ width: 830 }}>
      <Label>Rentang tanggal</Label>
      <div style={{ display: 'flex', alignItems: 'center', gap: 20, marginTop: 14, fontSize: 32, fontWeight: 500 }}><Icon name="calendar" size={40} color={P.brandSoft} />1 Nov 2026<span style={{ color: P.faint }}>sampai</span>30 Nov 2026</div>
    </Card>
    <div style={{ display: 'flex', gap: 16 }}>
      {[['doc', 'PDF', 'Laporan siap cetak'], ['list', 'CSV', 'Data mentah'], ['chart', 'Excel', 'Berkas .xlsx']].map(([ic, t, d], i) => (
        <Card key={t} delay={20 + i * 12} style={{ width: 266, padding: 24, textAlign: 'center' }}><Icon name={ic} size={54} color={P.brandSoft} /><div style={{ fontSize: 33, fontWeight: 600, marginTop: 10 }}>{t}</div><div style={{ fontSize: 21, color: P.faint, marginTop: 4 }}>{d}</div></Card>
      ))}
    </div>
  </Center>
);
export const SC_SINKRON: SceneDef = {
  num: '08', name: 'SINKRONISASI & CADANGAN',
  beats: [
    { tag: 'Sinkron HP-web', title: 'Sinkron dua arah, ponsel dan web', desc: 'Catatan di ponsel muncul di website, dan sebaliknya.', dur: 130, visual: VSync },
    { tag: 'Cadangan Drive', title: 'Cadangan dan pemulihan', desc: 'Cadangan otomatis ke Google Drive, siap dipulihkan.', dur: 110, visual: VBackup },
    { tag: 'Ekspor PDF · CSV · Excel', title: 'Ekspor dengan rentang tanggal', desc: 'Unduh laporan dalam PDF, CSV, atau Excel.', dur: 120, visual: VExport, sfx: [['pop', 24]] },
  ],
};

// ================================================================= 09 WIDGET
const VWidget: React.FC = () => (
  <Center style={{ justifyContent: 'flex-start', gap: 20 }}>
    <Img src={staticFile('shots/widget.webp')} style={{ width: 640, borderRadius: 28, border: `1px solid ${P.line2}` }} />
    <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12, justifyContent: 'center' }}>
      {['Ringkasan', 'Batas pengeluaran', 'Transaksi terakhir', 'Pengingat berikutnya', 'Catat cepat'].map((t, i) => <Pill key={t} delay={10 + i * 14}>{t}</Pill>)}
    </div>
  </Center>
);
export const SC_WIDGET: SceneDef = {
  num: '09', name: 'WIDGET',
  beats: [{ tag: 'Lima jenis widget', title: 'Lima widget di layar utama', desc: 'Pantau dan catat tanpa membuka aplikasi.', dur: 240, visual: VWidget, sfx: [['pop', 10], ['pop', 24], ['pop', 38], ['pop', 52], ['pop', 66]] }],
};

// ================================================================= 10 WEBSITE
const VDash: React.FC = () => {
  const f = useCurrentFrame();
  const sw = tween(f, 60, 90, 0, 1);
  return (
    <Center>
      <div style={{ width: 830, height: 520, borderRadius: 24, overflow: 'hidden', border: `1px solid ${P.line2}`, position: 'relative', boxShadow: '0 40px 80px -40px rgba(47,107,255,0.5)' }}>
        <Img src={staticFile(`${S}dasbor-dark.webp`)} style={{ position: 'absolute', width: 830, height: 519 }} />
        <Img src={staticFile(`${S}dasbor-light.webp`)} style={{ position: 'absolute', width: 830, height: 519, opacity: sw }} />
      </div>
      <div style={{ display: 'flex', gap: 14, alignItems: 'center' }}><Pill color={P.text}>drack.site</Pill><Pill delay={14}>Dasbor bento</Pill><Pill delay={28}>Mode gelap dan terang</Pill></div>
    </Center>
  );
};
const VLang: React.FC = () => (
  <Center style={{ justifyContent: 'flex-start', gap: 16 }}>
    {[['Bahasa Indonesia', 'ID'], ['English', 'EN'], ['Bahasa Melayu', 'MS'], ['简体中文', '中文']].map(([n, s], i) => <ListRow key={n} icon="globe" title={n} right={s} delay={6 + i * 14} />)}
  </Center>
);
export const SC_WEB: SceneDef = {
  num: '10', name: 'WEBSITE & BAHASA',
  beats: [
    { tag: 'drack.site · dasbor bento', title: 'Website drack.site', desc: 'Dasbor ala bento, mode terang dan gelap.', dur: 130, visual: VDash, sfx: [['toggle', 60]] },
    { tag: 'Empat bahasa', title: 'Empat bahasa', desc: 'Indonesia, English, Melayu, dan 中文.', dur: 110, visual: VLang },
  ],
};

// ================================================================= PEMBUKA, MEREK, PENUTUP
export const OpenScene: React.FC = () => {
  const f = useCurrentFrame();
  const k = tween(f, 10, 200, 0, 1);
  const a = useAppear(14, 40);
  const b = useAppear(60, 40);
  const pts = [20, 26, 22, 34, 30, 44, 40, 54, 52, 66];
  const path = pts.map((v, i) => `${i ? 'L' : 'M'}${(i / 9) * 840},${300 - v * 4}`).join(' ');
  return (
    <AbsoluteFill>
      <div style={{ position: 'absolute', top: 480, left: 80, width: 860 }}>
        <div style={{ fontSize: 26, fontWeight: 600, color: P.brandSoft, letterSpacing: 8, opacity: useAppear(4, 30) }}>DRACK WALLET</div>
        <div style={{ marginTop: 30, fontSize: 104, fontWeight: 600, lineHeight: 1.04, letterSpacing: -3, opacity: a, transform: `translateY(${(1 - a) * 30}px)` }}>Keuangan Anda.</div>
        <div style={{ marginTop: 10, fontSize: 104, fontWeight: 600, lineHeight: 1.04, letterSpacing: -3, color: P.brandSoft, opacity: b, transform: `translateY(${(1 - b) * 30}px)` }}>Dikelola dengan teliti.</div>
      </div>
      <svg style={{ position: 'absolute', left: 80, top: 1060 }} width={840} height={320} viewBox="0 0 840 320">
        {[0, 1, 2, 3].map((i) => <line key={i} x1={0} x2={840} y1={40 + i * 80} y2={40 + i * 80} stroke={P.line} />)}
        <path d={path} fill="none" stroke={P.brandSoft} strokeWidth={5} strokeLinecap="round" strokeLinejoin="round" pathLength={1} strokeDasharray={1} strokeDashoffset={1 - k} />
      </svg>
    </AbsoluteFill>
  );
};
export const BrandScene: React.FC = () => {
  const f = useCurrentFrame();
  const s = tween(f, 4, 50, 0.85, 1);
  const o = useAppear(4, 30);
  const tag = useAppear(46, 30);
  const R = 250, C = 2 * Math.PI * R;
  return (
    <AbsoluteFill>
      <svg style={{ position: 'absolute', left: 290, top: 470 }} width={500} height={500} viewBox="0 0 500 500">
        <circle cx={250} cy={250} r={R - 10} fill="none" stroke="rgba(143,176,255,0.16)" strokeWidth={2} />
        <circle cx={250} cy={250} r={R - 10} fill="none" stroke={P.brandSoft} strokeWidth={3} strokeLinecap="round" strokeDasharray={C} strokeDashoffset={C * (1 - tween(f, 4, 80, 0, 1))} transform="rotate(-90 250 250)" />
      </svg>
      <div style={{ position: 'absolute', left: 390, top: 570, transform: `scale(${s})`, opacity: o }}><Logo size={300} /></div>
      <div style={{ position: 'absolute', top: 1040, left: 0, right: 0, textAlign: 'center', fontSize: 108, fontWeight: 600, letterSpacing: -3, opacity: tag }}>DRACK Wallet</div>
      <div style={{ position: 'absolute', top: 1190, left: 0, right: 0, textAlign: 'center', fontSize: 32, color: P.dim, letterSpacing: 3, opacity: useAppear(80, 30) }}>Keuangan pribadi · Aset digital</div>
    </AbsoluteFill>
  );
};
export const CloseScene: React.FC = () => {
  const f = useCurrentFrame();
  const a = useAppear(10, 36);
  const b = useAppear(60, 36);
  return (
    <AbsoluteFill>
      <div style={{ position: 'absolute', left: 80, right: 80, top: 440, textAlign: 'center', opacity: a }}>
        <div style={{ display: 'inline-block', transform: `scale(${tween(f, 0, 40, 0.9, 1)})` }}><Logo size={190} /></div>
        <div style={{ marginTop: 44, fontSize: 84, fontWeight: 600, letterSpacing: -2.4, lineHeight: 1.08 }}>Kendali penuh atas keuangan Anda.</div>
      </div>
      <div style={{ position: 'absolute', left: 80, right: 80, top: 1020, textAlign: 'center', opacity: b, transform: `translateY(${(1 - b) * 20}px)` }}>
        <div style={{ fontSize: 30, letterSpacing: 6, color: P.dim }}>APLIKASI ANDROID · DASBOR WEB</div>
        <div style={{ display: 'inline-block', marginTop: 28, padding: '22px 56px', borderRadius: 999, background: P.brand, fontSize: 56, fontWeight: 600, letterSpacing: -0.5 }}>drack.site</div>
      </div>
      <div style={{ position: 'absolute', left: 80, right: 150, top: 1408, textAlign: 'center', fontSize: 21, lineHeight: 1.45, color: P.faint, opacity: useAppear(90, 30) }}>
        Contoh tampilan menggunakan data contoh. Aset digital berisiko. Bukan nasihat investasi. Klepon adalah asisten AI, bukan penasihat keuangan berlisensi.
      </div>
    </AbsoluteFill>
  );
};
