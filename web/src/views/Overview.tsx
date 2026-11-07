import { useApp } from '../ctx'
import { Icon, TxIcon } from '../icons'
import { Donut } from '../components/Donut'
import { Trend } from '../components/Trend'
import { TxTable } from '../components/TxTable'
import { Empty } from '../components/ui'
import { AssetsPanel } from './AssetsPanel'
import { KleponCard } from '../components/Klepon'
import { buildStats } from '../data/klepon'
import { useMemo } from 'react'
import { greeting, monthLabel, MONTHS, rp, rpShort } from '../format'
import { expense, expenseByCategory, globalLimit, inRange, income, monthRange } from '../ledger'

/** Nama sapaan: nama depan dari profil, atau bagian depan email yang dirapikan (budi.santoso99 → Budi). */
const displayName = (dn: string | null, email: string | null) => {
  const raw = dn?.trim() || (email?.split('@')[0] ?? '').split(/[._\-+0-9]+/).find(Boolean) || ''
  const first = raw.split(/\s+/)[0]
  return first ? first.charAt(0).toUpperCase() + first.slice(1) : 'Anda'
}

const pctChange = (now: number, prev: number) => (prev > 0 ? Math.round(((now - prev) / prev) * 100) : null)

export function Overview() {
  const { data, wealth, categoryOf, openTx, openExport, setView, user, dark } = useApp()
  const now = new Date()
  const [a, b] = monthRange(now.getFullYear(), now.getMonth())
  const prevD = new Date(now.getFullYear(), now.getMonth() - 1, 1)
  const [pa, pb] = monthRange(prevD.getFullYear(), prevD.getMonth())
  const month = inRange(data.txs, a, b)
  const prev = inRange(data.txs, pa, pb)
  const inc = income(month), exp = expense(month)
  const incCh = pctChange(inc, income(prev)), expCh = pctChange(exp, expense(prev))
  const limit = globalLimit(data.limits)
  const usage = limit ? Math.round((exp / limit.monthlyLimit) * 100) : 0
  const slices = expenseByCategory(month, categoryOf)
  const name = displayName(user.displayName, user.email)
  const net = inc - exp
  const kStats = useMemo(() => buildStats(data.txs, now.getFullYear(), now.getMonth(), categoryOf, monthLabel(now.getFullYear(), now.getMonth()), limit?.monthlyLimit ?? null), [data.txs, categoryOf, limit?.monthlyLimit]) // eslint-disable-line react-hooks/exhaustive-deps


  return (
    <>
      <div className="title-row">
        <div><h1>{greeting()}, {name}</h1><div className="sub">Ringkasan keuangan {monthLabel(now.getFullYear(), now.getMonth())}</div></div>
        <div style={{ display: 'flex', gap: 10 }}>
          <button className="btn ghost" onClick={() => openExport()} id="btn-export"><Icon name="download" />Ekspor</button>
          <button className="btn primary" onClick={() => openTx()} id="btn-add"><Icon name="add" color="#fff" />Catat Transaksi</button>
        </div>
      </div>
      <div className="grid">
        <div className="card hero c7">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap', position: 'relative' }}>
            <span className="lbl">Total Nilai Aset · {data.walletName}</span>
            <span className="chip"><Icon name={net >= 0 ? 'trend' : 'trenddown'} color="#fff" size={14} />{net >= 0 ? '+ ' : '- '}{rp(Math.abs(net))} bulan ini</span>
          </div>
          <div className="bal" data-testid="wealth">{rp(wealth.total)}</div>
          <div className="lbl">Rekening: {rp(wealth.accounts)} · Kantong: {rp(wealth.pockets)}</div>
          <div className="acts">
            <button className="act" onClick={() => openTx({ type: 'OUT' })}><TxIcon kind="out" size={18} />Pengeluaran</button>
            <button className="act" onClick={() => openTx({ type: 'IN' })}><TxIcon kind="in" size={18} />Pemasukan</button>
            <button className="act" onClick={() => openTx({ type: 'TF' })}><TxIcon kind="swap" size={18} />Transfer</button>
            <button className="act" onClick={() => setView('pie')}><Icon name="chart" color="#fff" />Analisis</button>
          </div>
        </div>
        <div className="c5 stats">
          <div className="card stat"><div className="hd" style={{ margin: 0 }}><div className="ico" style={{ background: 'rgba(91,230,168,.14)' }}><TxIcon kind="in" size={18} color="var(--mint)" /></div><span className="muted">Pemasukan bulan ini</span></div>
            <div className="v" style={{ color: 'var(--mint)' }}>{rp(inc)}</div><div className="d muted">{incCh == null ? 'Belum ada pembanding dari ' + MONTHS[prevD.getMonth()] : `${incCh >= 0 ? '+' : ''}${incCh}% dari ${MONTHS[prevD.getMonth()]}`}</div></div>
          <div className="card stat"><div className="hd" style={{ margin: 0 }}><div className="ico" style={{ background: 'rgba(255,155,155,.14)' }}><TxIcon kind="out" size={18} color="var(--coral)" /></div><span className="muted">Pengeluaran bulan ini</span></div>
            <div className="v" style={{ color: 'var(--coral)' }}>{rp(exp)}</div><div className="d" style={{ color: expCh == null ? 'var(--dim)' : expCh <= 0 ? 'var(--mint)' : 'var(--coral)' }}>{expCh == null ? 'Belum ada pembanding dari ' + MONTHS[prevD.getMonth()] : `${expCh >= 0 ? '+' : '−'}${Math.abs(expCh)}% dari ${MONTHS[prevD.getMonth()]}`}</div></div>
          <div className="card stat"><div className="hd" style={{ margin: 0 }}><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="savings" color="var(--sky)" /></div><span className="muted">Total kantong</span></div>
            <div className="v">{rp(wealth.pockets)}</div><div className="d muted">{data.pockets.length} kantong</div></div>
          <div className="card stat"><div className="hd" style={{ margin: 0 }}><div className="ico" style={{ background: 'rgba(255,209,102,.14)' }}><Icon name="lock" color="var(--amber)" /></div><span className="muted">Batas pengeluaran</span></div>
            {limit ? (<>
              <div className="v" style={{ color: usage > 100 ? 'var(--coral)' : undefined }}>{usage}%</div>
              <div className="bar"><i style={{ width: Math.min(100, usage) + '%', background: usage > 100 ? '#FF9B9B' : usage >= 85 ? 'linear-gradient(90deg,#FFD166,#FF9B9B)' : 'linear-gradient(90deg,#5BE6A8,#FFD166)' }} /></div>
              <div className="d muted">{rpShort(exp)} dari {rpShort(limit.monthlyLimit)}</div>
            </>) : (<><div className="v" style={{ fontSize: 15, color: 'var(--dim)' }}>Belum diatur</div><div className="d"><a onClick={() => setView('settings')}>Atur batas</a></div></>)}
          </div>
        </div>

        <KleponCard compact stats={kStats} />
        <Trend txs={data.txs} dark={dark} />
        <div className="card c4">
          <div className="hd"><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="pie" color="var(--sky)" /></div><div><h3>Proporsi Pengeluaran</h3><div className="muted">{monthLabel(now.getFullYear(), now.getMonth())}</div></div></div>
          {slices.length ? <Donut slices={slices} size={210} /> : <Empty icon="pie" title="Belum ada pengeluaran" text="Bulan ini masih bersih." />}
        </div>

        <div className="card c8">
          <div className="hd"><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="list" color="var(--sky)" /></div><div><h3>Transaksi Terbaru</h3><div className="muted">Tersinkron dengan aplikasi HP</div></div>
            <button className="btn ghost sm" style={{ marginLeft: 'auto' }} onClick={() => setView('list')}>Lihat semua<Icon name="chevron" size={16} /></button></div>
          {data.txs.length ? <TxTable txs={data.txs.slice(0, 8)} /> : <Empty icon="list" title="Belum ada transaksi" text="Catat transaksi pertama Anda di sini atau di HP."><button className="btn primary" onClick={() => openTx()}><Icon name="add" color="#fff" />Catat Transaksi</button></Empty>}
        </div>
        <div className="card c4">
          <div className="hd"><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="wallet" color="var(--sky)" /></div><div><h3>Rekening &amp; Kantong</h3><div className="muted">Semua aset dalam satu tempat</div></div></div>
          <AssetsPanel />
        </div>
      </div>
    </>
  )
}
