import { useEffect, useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon, type UiIcon } from '../icons'
import { PageHead, Seg } from '../components/ui'
import { dateLabel, monthLabel, MONTHS_SHORT, formatAmountInput, parseAmount, rp, rpShort, timeLabel } from '../format'
import { debtRemaining } from '../ledger'
import { dailySpend, daysBetween, monthStart, planEvents, weekStart, type PlanEvent, type PlanKind } from '../data/planner'
import { tr } from '../i18n'
import type { Plan } from '../types'

const ROWS: { k: PlanKind | 'spend'; label: string; icon: UiIcon }[] = [
  { k: 'plan', label: 'Rencana saya', icon: 'calendar' },
  { k: 'bill', label: 'Tagihan', icon: 'bell' },
  { k: 'recurring', label: 'Berulang', icon: 'swap' },
  { k: 'debt', label: 'Debt jatuh tempo', icon: 'sw' },
  { k: 'lend', label: 'Lend jatuh tempo', icon: 'ne' },
  { k: 'spend', label: 'Pengeluaran', icon: 'chart' },
]
const KIND_LABEL: Record<PlanKind, string> = { plan: 'Rencana', bill: 'Tagihan', recurring: 'Berulang', debt: 'Bayar debt', lend: 'Terima lend' }
const DOW = ['Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab', 'Min']
const DAY = 86_400_000

/** Planner: timeline uang (tagihan, transaksi berulang, jatuh tempo utang/piutang) per minggu atau bulan. */
export function Planner() {
  const { data, setView, actions, notify } = useApp()
  const [form, setForm] = useState<{ edit?: Plan; date?: number } | null>(null)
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
  const input = useMemo(() => ({ reminders: data.reminders ?? [], txs: data.txs, debts: data.debts, remaining: (d: typeof data.debts[number]) => debtRemaining(d, data.debtEntries), plans: data.plans ?? [] }), [data])
  const events = useMemo(() => planEvents(input, from, to), [input, from, to])
  const spend = useMemo(() => dailySpend(data.txs, days), [data.txs, days])
  const upcoming = useMemo(() => planEvents(input, now, now + 45 * DAY).filter((e) => e.date >= now - 60_000 && !e.done), [input, now])
  const myPlans = events.filter((e) => e.kind === 'plan')

  const out = events.filter((e) => e.kind !== 'lend' && !e.done).reduce((s, e) => s + e.amount, 0)
  const inn = events.filter((e) => e.kind === 'lend').reduce((s, e) => s + e.amount, 0)
  const spent = spend.reduce((a, b) => a + b, 0)
  const todayIdx = days.findIndex((d) => now >= d && now < d + DAY)
  const maxSpend = Math.max(1, ...spend)
  const next = upcoming[0]
  const rangeLabel = mode === 'week' ? `${dateLabel(from)} – ${dateLabel(to - DAY)}` : monthLabel(new Date(from).getFullYear(), new Date(from).getMonth())
  const inDays = (t: number) => { const n = Math.round((new Date(t).setHours(0, 0, 0, 0) - new Date(now).setHours(0, 0, 0, 0)) / DAY); return n <= 0 ? tr('Hari ini') : n === 1 ? tr('Besok') : tr('Dalam {n} hari', { n }) }
  const planOf = (e: PlanEvent) => (data.plans ?? []).find((p) => p.id === e.planId)
  const open = (e: PlanEvent) => { if (e.kind === 'debt' || e.kind === 'lend') setView('debts'); else if (e.kind === 'plan') setForm({ edit: planOf(e) }) }
  const remove = (p: Plan) => {
    actions.deletePlan(p.id)
    notify(tr('Rencana "{t}" dihapus', { t: p.title }), 'info', { label: tr('Urungkan'), run: () => { actions.savePlan(p, p.id); if (p.done) actions.togglePlan(p.id) } })
  }

  return (
    <>
      <PageHead title={tr('Planner')} sub={<>{rangeLabel} · {tr('{n} agenda uang', { n: events.length })}{next && <> · <b className="ul">{tr('berikutnya: {t}', { t: next.title })}</b></>}</>}>
        <Seg value={mode} onChange={setMode} label={tr('Rentang')} options={[{ v: 'week', label: tr('Per minggu') }, { v: 'month', label: tr('Per bulan') }]} />
        <button className="btn primary" onClick={() => setForm({ date: Math.max(from, Math.min(now, to - DAY)) })} id="btn-add-plan"><Icon name="add" size={18} />{tr('Rencana')}</button>
        <div className="pl-step">
          <button className="iconbtn" onClick={() => setOffset(offset - 1)} aria-label={tr('Sebelumnya')}><Icon name="chevron" size={18} style={{ transform: 'rotate(180deg)' }} /></button>
          <button className="btn ghost sm" onClick={() => setOffset(0)} disabled={offset === 0}>{tr('Sekarang')}</button>
          <button className="iconbtn" onClick={() => setOffset(offset + 1)} aria-label={tr('Berikutnya')}><Icon name="chevron" size={18} /></button>
        </div>
      </PageHead>

      {form && <PlanForm key={form.edit?.id ?? 'new'} plan={form.edit} date={form.date ?? now} onClose={() => setForm(null)} onDelete={form.edit ? () => { remove(form.edit!); setForm(null) } : undefined}
        onSave={(v) => { const res = actions.savePlan(v, form.edit?.id); if (!res.ok) { notify(tr(res.message), 'err'); return } setForm(null); notify(form.edit ? tr('Rencana diperbarui') : tr('Rencana ditambahkan'), 'ok') }} />}

      <div className="pl-stats">
        <div className="card stat accent"><span className="muted">{tr('Keluar terjadwal')}</span><div className="v">{rpShort(out)}</div><small>{tr('rencana, tagihan, berulang & bayar debt')}</small></div>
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
                          <button key={e.id} type="button" className={'pl-chip ' + e.kind + ((e.kind === 'plan' ? e.done : e.date < now) ? ' past' : '')} onClick={() => open(e)} title={`${e.title} · ${rp(e.amount)} · ${dateLabel(e.date)}`}>
                            {(e.kind === 'plan' ? e.done : e.date < now) && <span aria-hidden="true">✓</span>}<span>{e.title}</span>{mode === 'week' && e.amount > 0 && <em>{rpShort(e.amount)}</em>}
                          </button>
                        ))}
                    </div>
                  ))}
                </div>
              ))}
            </div>
          </div>
          <div className="pl-mine">
            <div className="pl-mine-hd"><h3>{tr('Rencana saya')}</h3><small className="muted">{tr('{n} rencana di rentang ini', { n: myPlans.length })}</small></div>
            {myPlans.length === 0 ? <p className="muted pl-mine-empty">{tr('Belum ada rencana. Ketuk "+ Rencana" untuk menambahkan target bertanggal, misalnya bayar SPP atau servis motor.')}</p> : (
              <ul className="pl-mine-list">
                {myPlans.map((e) => { const p = planOf(e); if (!p) return null; return (
                  <li key={e.id} className={p.done ? 'done' : ''}>
                    <button type="button" className={'pl-check' + (p.done ? ' on' : '')} onClick={() => actions.togglePlan(p.id)} aria-pressed={p.done} aria-label={p.done ? tr('Tandai belum selesai') : tr('Tandai selesai')}>{p.done ? '✓' : ''}</button>
                    <button type="button" className="pl-mine-main" onClick={() => setForm({ edit: p })}><b>{p.title}</b><small>{dateLabel(p.date)} · {timeLabel(p.date)}{p.note ? ' · ' + p.note : ''}</small></button>
                    {p.amount > 0 && <em>{rp(p.amount)}</em>}
                    <button type="button" className="iconbtn sm" onClick={() => remove(p)} aria-label={tr('Hapus rencana {t}', { t: p.title })}><Icon name="trash" size={16} /></button>
                  </li>
                ) })}
              </ul>
            )}
          </div>
        </div>

        <div className="card pl-next">
          <div className="pl-next-hd"><div><h3>{tr('Berikutnya')}</h3><small>{tr('45 hari ke depan')}</small></div><span className="pl-dot" /></div>
          {next ? (
            <div className="pl-next-main">
              <small>{inDays(next.date)} · {tr(KIND_LABEL[next.kind])}</small>
              <b>{next.title}</b>
              <span>{dateLabel(next.date)}{next.kind === 'bill' ? ' · ' + timeLabel(next.date) : ''}</span>
              <div className="pl-next-amt">{next.amount > 0 ? <em className={next.kind === 'lend' ? 'pos' : undefined}>{next.kind === 'lend' ? '+ ' : '− '}{rp(next.amount)}</em> : <span />}{(next.kind === 'debt' || next.kind === 'lend' || next.kind === 'plan') && <button className="btn sm" onClick={() => open(next)}>{tr('Buka')}</button>}</div>
            </div>
          ) : <p className="pl-none">{tr('Tidak ada tagihan atau jatuh tempo dalam 45 hari. Pengingat tagihan dibuat di aplikasi HP.')}</p>}
          {upcoming.length > 1 && <small className="pl-after">{tr('Setelah itu')}</small>}
          <ul className="pl-list">
            {upcoming.slice(1, 6).map((e) => (
              <li key={e.id}><span className="pl-when">{new Date(e.date).getDate()} {MONTHS_SHORT[new Date(e.date).getMonth()]}</span><div><b>{e.title}</b><small>{tr(KIND_LABEL[e.kind])}</small></div><em className={e.kind === 'lend' ? 'pos' : undefined}>{e.amount > 0 ? rpShort(e.amount) : ''}</em></li>
            ))}
          </ul>
        </div>
      </div>
    </>
  )
}

const pad = (n: number) => String(n).padStart(2, '0')
const toLocalInput = (t: number) => { const d = new Date(t); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}` }

/** Isian rencana (tambah/ubah) di atas Planner. */
function PlanForm({ plan, date, onSave, onClose, onDelete }: { plan?: Plan; date: number; onSave: (v: { title: string; date: number; amount: number; note: string }) => void; onClose: () => void; onDelete?: () => void }) {
  const base = plan?.date ?? (() => { const d = new Date(date); d.setHours(9, 0, 0, 0); return d.getTime() })()
  const [title, setTitle] = useState(plan?.title ?? '')
  const [when, setWhen] = useState(toLocalInput(base))
  const [amount, setAmount] = useState(plan?.amount ? formatAmountInput(String(plan.amount)) : '')
  const [note, setNote] = useState(plan?.note ?? '')
  return (
    <form className="card pl-form" onSubmit={(e) => { e.preventDefault(); onSave({ title, date: new Date(when).getTime(), amount: parseAmount(amount), note }) }}>
      <h3>{plan ? tr('Ubah rencana') : tr('Rencana baru')}</h3>
      <div className="pl-form-grid">
        <div className="field"><label htmlFor="pl-title">{tr('Judul')}</label><input id="pl-title" autoFocus maxLength={120} value={title} onChange={(e) => setTitle(e.target.value)} placeholder={tr('Contoh: Bayar SPP anak')} /></div>
        <div className="field"><label htmlFor="pl-when">{tr('Tanggal & jam')}</label><input id="pl-when" type="datetime-local" required value={when} onChange={(e) => setWhen(e.target.value)} /></div>
        <div className="field"><label htmlFor="pl-amt">{tr('Nominal (opsional)')}</label><input id="pl-amt" inputMode="numeric" value={amount} onChange={(e) => setAmount(formatAmountInput(e.target.value))} placeholder="0" /></div>
        <div className="field"><label htmlFor="pl-note">{tr('Catatan (opsional)')}</label><input id="pl-note" maxLength={500} value={note} onChange={(e) => setNote(e.target.value)} /></div>
      </div>
      <div className="mfoot">
        {onDelete && <button type="button" className="btn danger" onClick={onDelete}>{tr('Hapus')}</button>}
        <button type="button" className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
        <button type="submit" className="btn primary" disabled={!title.trim() || !when} id="btn-save-plan">{tr('Simpan')}</button>
      </div>
    </form>
  )
}
