import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon, TxIcon } from '../icons'
import { Donut } from '../components/Donut'
import { KleponCard } from '../components/Klepon'
import { buildInput2, buildStats } from '../data/klepon'
import { CardHead, Empty, MonthNav, PageHead, ProgressRow, Stat } from '../components/ui'
import { argbToHex, MONTHS, MONTHS_SHORT, monthLabel, rp, rpShort } from '../format'
import { categoryLimit, expense, expenseByCategory, globalLimit, inRange, income, isSubId, limitSpent, limitTarget, monthRange, scopedLimits } from '../ledger'
import { BudgetRow, sortLimits } from '../components/BudgetManager'
import { tr } from '../i18n'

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
  const kInput2 = useMemo(() => buildInput2(data, ym[0], ym[1], categoryOf, `${MONTHS[ym[1]]} ${ym[0]}`, gl?.monthlyLimit ?? null), [data, ym, categoryOf, gl?.monthlyLimit])

  return (
    <>
      <PageHead title={tr('Analisis')} sub={'Ke mana uang Anda pergi · ' + monthLabel(ym[0], ym[1])}>
        <MonthNav y={ym[0]} m={ym[1]} onChange={(y, m) => setYm([y, m])} />
        <button className="btn ghost" onClick={() => openExport({ txs: month, label: monthLabel(ym[0], ym[1]) })}><Icon name="download" />{tr('Ekspor')}</button>
      </PageHead>
      <div className="grid">
        <KleponCard stats={kStats} input2={kInput2} />
        <div className="card c5">
          <CardHead icon={<Icon name="pie" />} title={tr('Proporsi Pengeluaran')} sub={tr('Persentase tertulis di dalam diagram')} />
          {slices.length ? <Donut slices={slices} size={260} /> : <Empty icon="pie" title={tr('Belum ada pengeluaran')} text={tr('Tidak ada pengeluaran di bulan ini.')} />}
        </div>
        <div className="c7 stack fill">
          <div className="stats">
            <Stat tone="mint" icon={<TxIcon kind="in" size={18} color="currentColor" />} label={tr('Pemasukan')} value={rp(inc)} valueClass="pos" />
            <Stat tone="coral" icon={<TxIcon kind="out" size={18} color="currentColor" />} label={tr('Pengeluaran')} value={rp(exp)} valueClass="neg" />
            <Stat tone="sky" icon={<Icon name="swap" />} label={tr('Selisih')} value={rp(inc - exp)} valueClass={inc - exp >= 0 ? 'pos' : 'neg'} />
            <Stat tone="amber" icon={<Icon name="calendar" />} label={tr('Rata-rata harian')} value={rp(Math.round(exp / days))} />
          </div>
          <div className="card flexcol">
            <CardHead icon={<Icon name="chart" />} title={tr('6 Bulan Terakhir')} sub={tr('Pemasukan vs pengeluaran')}>
              <div className="legend-inline"><span><i style={{ background: '#5BE6A8' }} />{tr('Masuk')}</span><span><i style={{ background: '#FF9B9B' }} />{tr('Keluar')}</span></div>
            </CardHead>
            <div className="bars">
              {six.map((s, i) => (
                <div className="col" key={i} title={tr('{l}: masuk {i}, keluar {e}', { l: s.l, i: rp(s.inc), e: rp(s.exp) })}>
                  <div className="pair"><i style={{ height: (s.inc / mx) * 100 + '%', background: 'linear-gradient(180deg,#5BE6A8,#34D3A055)' }} /><i style={{ height: (s.exp / mx) * 100 + '%', background: 'linear-gradient(180deg,#FF9B9B,#F8717155)' }} /></div>
                  <small className={i === 5 ? 'now' : undefined}>{s.l}</small>
                </div>
              ))}
            </div>
          </div>
        </div>
        <div className="card c12">
          <CardHead tone="amber" icon={<Icon name="lock" />} title={tr('Anggaran per Kategori')} sub={gl ? tr('Batas bulanan keseluruhan ') + rp(gl.monthlyLimit) + tr(' · terpakai {p}%', { p: Math.round((exp / gl.monthlyLimit) * 100) }) : tr('Atur batas di menu Akun atau di aplikasi HP')}>
            <button className="btn ghost sm" onClick={() => setView('settings')}>{tr('Atur anggaran')}<Icon name="chevron" size={16} /></button>
          </CardHead>
          {slices.length ? slices.map((s) => {
            const lim = categoryLimit(data.limits, s.id)
            const ratio = lim ? s.amount / lim.monthlyLimit : exp ? s.amount / exp : 0
            return (
              <ProgressRow key={s.id} emoji={s.icon} hex={argbToHex(s.color)} ratio={ratio} over={lim ? s.amount > lim.monthlyLimit : false}
                title={<>{s.name} <span className="muted">· {s.count} {tr('transaksi')}</span></>}
                right={<>{rp(s.amount)}{lim && <span className="muted"> / {rpShort(lim.monthlyLimit)}</span>}</>} />
            )
          }) : <Empty compact icon="pie" title={tr('Belum ada pengeluaran')} />}
          {extraLimits.length > 0 && (<>
            <h4 className="sec-title">{tr('Anggaran rinci')}</h4>
            {extraLimits.map((l) => <BudgetRow key={l.id} limit={l} spent={limitSpent(month, l.categoryId!, data.subcategories)} />)}
          </>)}
        </div>
      </div>
    </>
  )
}
