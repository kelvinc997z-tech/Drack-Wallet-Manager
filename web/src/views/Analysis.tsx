import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { Donut } from '../components/Donut'
import { KleponCard } from '../components/Klepon'
import { buildStats } from '../data/klepon'
import { Empty, MonthNav } from '../components/ui'
import { argbToHex, MONTHS, MONTHS_SHORT, monthLabel, rp, rpShort } from '../format'
import { categoryLimit, expense, expenseByCategory, globalLimit, inRange, income, isSubId, limitSpent, limitTarget, monthRange, scopedLimits } from '../ledger'
import { BudgetRow, sortLimits } from '../components/BudgetManager'

export function Analysis() {
  const { data, categories, categoryOf, openExport, setView } = useApp()
  const now = new Date()
  const [ym, setYm] = useState<[number, number]>([now.getFullYear(), now.getMonth()])
  const [a, b] = monthRange(ym[0], ym[1])
  const month = inRange(data.txs, a, b)
  const slices = expenseByCategory(month, categoryOf)
  const exp = expense(month), inc = income(month)
  const gl = globalLimit(data.limits)
  const days = Math.max(1, Math.round((Math.min(Date.now(), b) - a) / 86400000))
  const six = Array.from({ length: 6 }, (_, i) => {
    const d = new Date(ym[0], ym[1] - 5 + i, 1)
    const [x, y] = monthRange(d.getFullYear(), d.getMonth())
    const t = inRange(data.txs, x, y)
    return { l: MONTHS_SHORT[d.getMonth()], inc: income(t), exp: expense(t) }
  })
  // Anggaran subkategori + anggaran kategori yang belum ada pengeluarannya bulan ini
  const extraLimits = sortLimits(
    // Batas subkategori yang tidak dikenal diabaikan (sama dengan HP)
    scopedLimits(data.limits).filter((l) => isSubId(l.categoryId) ? data.subcategories.some((x) => x.id === l.categoryId) : !slices.some((s) => s.id === l.categoryId)),
    (id) => { const i = categories.findIndex((c) => c.id === limitTarget(id, categoryOf, data.subcategories).category.id); return i < 0 ? 999 : i },
  )
  const mx = Math.max(1, ...six.map((s) => Math.max(s.inc, s.exp)))
  const kStats = useMemo(() => buildStats(data.txs, ym[0], ym[1], categoryOf, `${MONTHS[ym[1]]} ${ym[0]}`, gl?.monthlyLimit ?? null), [data.txs, ym, categoryOf, gl?.monthlyLimit])

  return (
    <>
      <div className="title-row">
        <div><h1>Analisis</h1><div className="sub">Ke mana uang Anda pergi · {monthLabel(ym[0], ym[1])}</div></div>
        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
          <MonthNav y={ym[0]} m={ym[1]} onChange={(y, m) => setYm([y, m])} />
          <button className="btn ghost" onClick={() => openExport({ txs: month, label: monthLabel(ym[0], ym[1]) })}><Icon name="download" />Ekspor</button>
        </div>
      </div>
      <div className="grid">
        <KleponCard stats={kStats} />
        <div className="card c5">
          <div className="hd"><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="pie" color="var(--sky)" /></div><div><h3>Proporsi Pengeluaran</h3><div className="muted">Persentase tertulis di dalam diagram</div></div></div>
          {slices.length ? <Donut slices={slices} size={260} /> : <Empty icon="pie" title="Belum ada pengeluaran" text="Tidak ada pengeluaran di bulan ini." />}
        </div>
        <div className="c7" style={{ display: 'grid', gap: 'var(--gap)', gridTemplateRows: 'auto 1fr' }}>
          <div className="stats">
            <div className="card stat"><span className="muted">Pemasukan</span><div className="v" style={{ color: 'var(--mint)' }}>{rp(inc)}</div></div>
            <div className="card stat"><span className="muted">Pengeluaran</span><div className="v" style={{ color: 'var(--coral)' }}>{rp(exp)}</div></div>
            <div className="card stat"><span className="muted">Selisih</span><div className="v" style={{ color: inc - exp >= 0 ? 'var(--mint)' : 'var(--coral)' }}>{rp(inc - exp)}</div></div>
            <div className="card stat"><span className="muted">Rata-rata harian</span><div className="v">{rp(Math.round(exp / days))}</div></div>
          </div>
          <div className="card flexcol">
            <div className="hd"><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="chart" color="var(--sky)" /></div><div><h3>6 Bulan Terakhir</h3><div className="muted">Pemasukan vs pengeluaran</div></div>
              <div className="legend-inline"><span><i style={{ background: '#5BE6A8' }} />Masuk</span><span><i style={{ background: '#FF9B9B' }} />Keluar</span></div></div>
            <div className="bars">
              {six.map((s, i) => (
                <div className="col" key={i} title={`${s.l}: masuk ${rp(s.inc)}, keluar ${rp(s.exp)}`}>
                  <div className="pair"><i style={{ height: (s.inc / mx) * 100 + '%', background: 'linear-gradient(180deg,#5BE6A8,#34D3A055)' }} /><i style={{ height: (s.exp / mx) * 100 + '%', background: 'linear-gradient(180deg,#FF9B9B,#F8717155)' }} /></div>
                  <small style={{ fontWeight: i === 5 ? 700 : 400, color: i === 5 ? 'var(--ink)' : undefined }}>{s.l}</small>
                </div>
              ))}
            </div>
          </div>
        </div>
        <div className="card c12">
          <div className="hd"><div className="ico" style={{ background: 'rgba(255,209,102,.14)' }}><Icon name="lock" color="var(--amber)" /></div><div style={{ flex: 1, minWidth: 0 }}><h3>Anggaran per Kategori</h3><div className="muted">{gl ? 'Batas bulanan keseluruhan ' + rp(gl.monthlyLimit) + ` · terpakai ${Math.round((exp / gl.monthlyLimit) * 100)}%` : 'Atur batas di menu Akun atau di aplikasi HP'}</div></div>
            <button className="btn ghost sm" onClick={() => setView('settings')}>Atur anggaran<Icon name="chevron" size={16} /></button></div>
          {slices.length ? slices.map((s) => {
            const lim = categoryLimit(data.limits, s.id)
            const hex = argbToHex(s.color)
            const ratio = lim ? s.amount / lim.monthlyLimit : exp ? s.amount / exp : 0
            const over = lim ? s.amount > lim.monthlyLimit : false
            return (
              <div key={s.id} style={{ display: 'flex', alignItems: 'center', gap: 12, padding: '10px 4px' }}>
                <div className="ico" style={{ width: 36, height: 36, borderRadius: 11, display: 'grid', placeItems: 'center', background: hex + '22', flex: 'none' }}><EmojiIcon emoji={s.icon} color={hex} size={19} /></div>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, fontSize: 13 }}><b>{s.name} <span className="muted" style={{ fontWeight: 500 }}>· {s.count} transaksi</span></b><b style={{ color: over ? 'var(--coral)' : undefined, whiteSpace: 'nowrap' }}>{rp(s.amount)}{lim && <span className="muted" style={{ fontWeight: 500 }}> / {rpShort(lim.monthlyLimit)}</span>}</b></div>
                  <div className="bar" style={{ marginTop: 8 }}><i style={{ width: Math.min(100, ratio * 100) + '%', background: over ? '#FF9B9B' : hex }} /></div>
                </div>
                <span style={{ width: 44, textAlign: 'right', fontSize: 12, fontWeight: 700, color: over ? 'var(--coral)' : 'var(--dim)' }}>{Math.round(ratio * 100)}%</span>
              </div>
            )
          }) : <div className="muted">Belum ada pengeluaran.</div>}
          {extraLimits.length > 0 && (<>
            <div className="muted" style={{ fontSize: 12, fontWeight: 700, margin: '14px 4px 4px', textTransform: 'uppercase', letterSpacing: '.04em' }}>Anggaran rinci</div>
            {extraLimits.map((l) => <BudgetRow key={l.id} limit={l} spent={limitSpent(month, l.categoryId!, data.subcategories)} />)}
          </>)}
        </div>
      </div>
    </>
  )
}
