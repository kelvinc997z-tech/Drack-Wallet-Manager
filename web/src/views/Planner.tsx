import { useEffect, useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon, type UiIcon } from '../icons'
import { PageHead, Seg } from '../components/ui'
import { dateLabel, monthLabel, MONTHS_SHORT, rp, rpShort, timeLabel } from '../format'
import { debtRemaining } from '../ledger'
import { dailySpend, daysBetween, monthStart, planEvents, weekStart, type PlanEvent, type PlanKind } from '../data/planner'
import { tr } from '../i18n'

const ROWS: { k: PlanKind | 'spend'; label: string; icon: UiIcon }[] = [
  { k: 'bill', label: 'Tagihan', icon: 'bell' },
  { k: 'recurring', label: 'Berulang', icon: 'swap' },
  { k: 'debt', label: 'Debt jatuh tempo', icon: 'sw' },
  { k: 'lend', label: 'Lend jatuh tempo', icon: 'ne' },
  { k: 'spend', label: 'Pengeluaran', icon: 'chart' },
]
const KIND_LABEL: Record<PlanKind, string> = { bill: 'Tagihan', recurring: 'Berulang', debt: 'Bayar debt', lend: 'Terima lend' }
const DOW = ['Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab', 'Min']
const DAY = 86_400_000

/** Planner: timeline uang (tagihan, transaksi berulang, jatuh tempo utang/piutang) per minggu atau bulan. */
export function Planner() {
  const { data, setView } = useApp()
  const [mode, setMode] = useState<'week' | 'month'>('week')
  const [offset, setOffset] = useState(0)
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 60_000); return () => clearInterval(t) }, [])
  useEffect(() => setOffset(0), [mode])

  const [from, to] = useMemo(() => {
    if (mode === 'week') { const s = weekStart(now) + offset * 7 * DAY; return [s, new Date(s).setDate(new Date(s).getDate() + 7)] }
    const d = new Date(monthStart(now)); d.setMonth(d.getMonth() + offset)
    return [d.getTime(), new Date(d.getFullYear(), d.getMonth() + 1, 1).getTime()]
  }, [mode, offset, now])
  const days = useMemo(() => daysBetween(from, to), [from, to])
  const input = useMemo(() => ({ reminders: data.reminders ?? [], txs: data.txs, debts: data.debts, remaining: (d: typeof data.debts[number]) => debtRemaining(d, data.debtEntries) }), [data])
  const events = useMemo(() => planEvents(input, from, to), [input, from, to])
  const spend = useMemo(() => dailySpend(data.txs, days), [data.txs, days])
  const upcoming = useMemo(() => planEvents(input, now, now + 45 * DAY).filter((e) => e.date >= now - 60_000), [input, now])

  const out = events.filter((e) => e.kind !== 'lend').reduce((s, e) => s + e.amount, 0)
  const inn = events.filter((e) => e.kind === 'lend').reduce((s, e) => s + e.amount, 0)
  const spent = spend.reduce((a, b) => a + b, 0)
  const todayIdx = days.findIndex((d) => now >= d && now < d + DAY)
  const maxSpend = Math.max(1, ...spend)
  const next = upcoming[0]
  const rangeLabel = mode === 'week' ? `${dateLabel(from)} – ${dateLabel(to - DAY)}` : monthLabel(new Date(from).getFullYear(), new Date(from).getMonth())
  const inDays = (t: number) => { const n = Math.round((new Date(t).setHours(0, 0, 0, 0) - new Date(now).setHours(0, 0, 0, 0)) / DAY); return n <= 0 ? tr('Hari ini') : n === 1 ? tr('Besok') : tr('Dalam {n} hari', { n }) }
  const open = (e: PlanEvent) => { if (e.kind === 'debt' || e.kind === 'lend') setView('debts') }

  return (
    <>
      <PageHead title={tr('Planner')} sub={<>{rangeLabel} · {tr('{n} agenda uang', { n: events.length })}{next && <> · <b className="ul">{tr('berikutnya: {t}', { t: next.title })}</b></>}</>}>
        <Seg value={mode} onChange={setMode} label={tr('Rentang')} options={[{ v: 'week', label: tr('Per minggu') }, { v: 'month', label: tr('Per bulan') }]} />
        <div className="pl-step">
          <button className="iconbtn" onClick={() => setOffset(offset - 1)} aria-label={tr('Sebelumnya')}><Icon name="chevron" size={18} style={{ transform: 'rotate(180deg)' }} /></button>
          <button className="btn ghost sm" onClick={() => setOffset(0)} disabled={offset === 0}>{tr('Sekarang')}</button>
          <button className="iconbtn" onClick={() => setOffset(offset + 1)} aria-label={tr('Berikutnya')}><Icon name="chevron" size={18} /></button>
        </div>
      </PageHead>

      <div className="pl-stats">
        <div className="card stat accent"><span className="muted">{tr('Keluar terjadwal')}</span><div className="v">{rpShort(out)}</div><small>{tr('tagihan, berulang & bayar debt')}</small></div>
        <div className="card stat"><span className="muted">{tr('Masuk terjadwal')}</span><div className="v">{rpShort(inn)}</div><small>{tr('lend yang jatuh tempo')}</small></div>
        <div className="card stat"><span className="muted">{tr('Pengeluaran nyata')}</span><div className="v">{rpShort(spent)}</div><small>{tr('tercatat di rentang ini')}</small></div>
        <div className="card stat"><span className="muted">{tr('Agenda')}</span><div className="v">{events.length}</div><small>{tr('{a} tagihan · {b} jatuh tempo', { a: events.filter((e) => e.kind === 'bill' || e.kind === 'recurring').length, b: events.filter((e) => e.kind === 'debt' || e.kind === 'lend').length })}</small></div>
      </div>

      <div className="pl-grid">
        <div className="card pl-board">
          <div className="pl-board-hd"><div><h3>{mode === 'week' ? tr('Minggu ini di dompet') : tr('Bulan ini di dompet')}</h3><small className="muted">{tr('Ketuk jatuh tempo untuk membuka Utang & Piutang')}</small></div></div>
          <div className="pl-scroll">
            <div className="pl-table" style={{ ['--cols' as string]: days.length }}>
              <div className="pl-corner">{tr('Jenis')}</div>
              {days.map((d, i) => (
                <div key={d} className={'pl-day' + (i === todayIdx ? ' today' : '')}>
                  {i === todayIdx ? <span className="pl-now">{timeLabel(now)}</span> : <><small>{tr(DOW[(new Date(d).getDay() + 6) % 7])}</small><b>{new Date(d).getDate()}</b></>}
                </div>
              ))}
              {ROWS.map((r) => (
                <div className="pl-row" key={r.k}>
                  <div className="pl-rowlabel"><span className="pl-ic"><Icon name={r.icon} size={15} /></span>{tr(r.label)}</div>
                  {days.map((d, i) => (
                    <div key={d} className={'pl-cell' + (i === todayIdx ? ' today' : '')}>
                      {r.k === 'spend'
                        ? spend[i] > 0 && <span className="pl-spend" title={rp(spend[i])}><i style={{ height: Math.max(3, (spend[i] / maxSpend) * 26) + 'px' }} />{mode === 'week' && <em>{rpShort(spend[i])}</em>}</span>
                        : events.filter((e) => e.kind === r.k && e.date >= d && e.date < d + DAY).map((e) => (
                          <button key={e.id} type="button" className={'pl-chip ' + e.kind + (e.date < now ? ' past' : '')} onClick={() => open(e)} title={`${e.title} · ${rp(e.amount)} · ${dateLabel(e.date)}`}>
                            {e.date < now && <span aria-hidden="true">✓</span>}<span>{e.title}</span>{mode === 'week' && <em>{rpShort(e.amount)}</em>}
                          </button>
                        ))}
                    </div>
                  ))}
                </div>
              ))}
            </div>
          </div>
        </div>

        <div className="card pl-next">
          <div className="pl-next-hd"><div><h3>{tr('Berikutnya')}</h3><small>{tr('45 hari ke depan')}</small></div><span className="pl-dot" /></div>
          {next ? (
            <div className="pl-next-main">
              <small>{inDays(next.date)} · {tr(KIND_LABEL[next.kind])}</small>
              <b>{next.title}</b>
              <span>{dateLabel(next.date)}{next.kind === 'bill' ? ' · ' + timeLabel(next.date) : ''}</span>
              <div className="pl-next-amt"><em className={next.kind === 'lend' ? 'pos' : undefined}>{next.kind === 'lend' ? '+ ' : '− '}{rp(next.amount)}</em>{(next.kind === 'debt' || next.kind === 'lend') && <button className="btn sm" onClick={() => setView('debts')}>{tr('Buka')}</button>}</div>
            </div>
          ) : <p className="pl-none">{tr('Tidak ada tagihan atau jatuh tempo dalam 45 hari. Pengingat tagihan dibuat di aplikasi HP.')}</p>}
          {upcoming.length > 1 && <small className="pl-after">{tr('Setelah itu')}</small>}
          <ul className="pl-list">
            {upcoming.slice(1, 6).map((e) => (
              <li key={e.id}><span className="pl-when">{new Date(e.date).getDate()} {MONTHS_SHORT[new Date(e.date).getMonth()]}</span><div><b>{e.title}</b><small>{tr(KIND_LABEL[e.kind])}</small></div><em className={e.kind === 'lend' ? 'pos' : undefined}>{rpShort(e.amount)}</em></li>
            ))}
          </ul>
        </div>
      </div>
    </>
  )
}
