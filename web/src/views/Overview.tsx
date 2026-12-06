import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import type { Tx } from '../types'
import { EmojiIcon, Icon, TxIcon } from '../icons'
import { Donut } from '../components/Donut'
import { Trend } from '../components/Trend'
import { CardHead, Empty, LinkBtn } from '../components/ui'
import { AssetsPanel } from './AssetsPanel'
import { KleponCard } from '../components/Klepon'
import { buildInput2, buildStats } from '../data/klepon'
import { kindOf } from '../export'
import { argbToHex, dateLabel, greeting, monthLabel, MONTHS, MONTHS_SHORT, rp, rpShort } from '../format'
import { debtLabel, debtOwnedTxIds, debtRemaining, expense, expenseByCategory, globalLimit, inRange, income, monthRange, splitSubNote, subIcon } from '../ledger'
import { tr } from '../i18n'
import { MarketTicker, useMarketValue } from '../components/Holdings'
import { usePrefs } from '../data/prefs'
import { activeTheme } from '../data/themes'
import { Mascot } from '../components/Mascot'

/** Nama sapaan: nama panggilan dari profil, atau bagian depan email yang dirapikan (budi.santoso99 → Budi). */
const displayName = (dn: string | null, email: string | null) => {
  // Nama panggilan yang diatur pengguna dipakai utuh; tanpa itu, ambil bagian depan email
  if (dn?.trim()) return dn.trim()
  const first = (email?.split('@')[0] ?? '').split(/[._\-+0-9]+/).find(Boolean) || ''
  return first ? first.charAt(0).toUpperCase() + first.slice(1) : tr('Anda')
}

const pctChange = (now: number, prev: number) => (prev > 0 ? Math.round(((now - prev) / prev) * 100) : null)
const DAYS = ['Min', 'Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab']
const DAYS_LONG = ['Minggu', 'Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu']
const DAY_MS = 86_400_000
const startOfDay = (d: Date | number) => { const x = new Date(d); x.setHours(0, 0, 0, 0); return x.getTime() }
/** Senin pukul 00.00 dari minggu yang memuat `ms`. */
const weekStart = (ms: number) => { const d = new Date(startOfDay(ms)); d.setDate(d.getDate() - ((d.getDay() + 6) % 7)); return d.getTime() }

/** Perubahan dibanding bulan lalu. Tanda +/- membawa arti, warna hanya redup (bukan satu-satunya penanda). */
const Delta = ({ pct, from }: { pct: number | null; from: string }) =>
  pct == null ? null : <small className="fig-d">{pct >= 0 ? '+' : '-'}{Math.abs(pct)}% {from}</small>

/** Transaksi terbaru: satu kartu, satu baris per transaksi. Seluruh baris membuka form ubah; hapus tetap tombol sendiri. */
function RecentList({ txs }: { txs: Tx[] }) {
  const { data, categoryOf, openTx, confirmDelete } = useApp()
  const debtTx = useMemo(() => debtOwnedTxIds(data), [data.debts, data.debtEntries]) // eslint-disable-line react-hooks/exhaustive-deps
  const seen = new Set<string>()
  const shown = txs.filter((t) => { if (!t.transferId) return true; if (seen.has(t.transferId)) return false; seen.add(t.transferId); return true })
  return (
    <ul className="txl">
      {shown.map((t) => {
        const c = categoryOf(t.categoryId), hex = argbToHex(c.color)
        const kind = debtTx.has(t.id) ? tr('Utang & Piutang') : tr(kindOf(t))
        const isMove = t.isTransfer
        const { sub, rest } = isMove ? { sub: null, rest: t.note } : splitSubNote(t, data.subcategories)
        const title = rest || (isMove ? kind : sub ? sub.name : c.name)
        return (
          <li className="txr" key={t.id}>
            <button className="txr-main" onClick={() => openTx({ edit: t })} aria-label={`${tr('Ubah transaksi')}: ${title}`}>
              <span className="tile" style={{ background: hex + '26' }}>{isMove ? <Icon name={t.pocketId != null ? 'savings' : 'swap'} color={hex} size={19} /> : <EmojiIcon emoji={sub ? subIcon(sub, categoryOf) : c.icon} color={hex} size={19} />}</span>
              <span className="txr-t"><b title={title}>{title}</b><small>{isMove ? kind : sub ? `${c.name} › ${sub.name}` : c.name} · {dateLabel(t.date)}</small></span>
              <b className={'amt' + (isMove ? '' : t.type === 'IN' ? ' pos' : ' neg')}>{isMove ? '' : t.type === 'IN' ? '+ ' : '- '}{rp(t.amount)}</b>
            </button>
            <button className="txr-del" onClick={() => confirmDelete(t)} aria-label={`${tr('Hapus transaksi')}: ${title}`} title={tr('Hapus')}><Icon name="trash" size={16} /></button>
          </li>
        )
      })}
    </ul>
  )
}

export function Overview() {
  const { data, wealth, categoryOf, openTx, openExport, setView, user, dark, pro } = useApp()
  const mascot = activeTheme(usePrefs().theme, pro)?.mascot
  const market = useMarketValue().total // aset investasi (harga live) ikut Total Nilai Aset
  const { tickerOn } = usePrefs()
  const now = new Date()
  const today = startOfDay(now)
  const [a, b] = monthRange(now.getFullYear(), now.getMonth())
  const prevD = new Date(now.getFullYear(), now.getMonth() - 1, 1)
  const [pa, pb] = monthRange(prevD.getFullYear(), prevD.getMonth())
  const month = inRange(data.txs, a, b)
  const prev = inRange(data.txs, pa, pb)
  const inc = income(month), exp = expense(month)
  const pInc = income(prev), pExp = expense(prev)
  const incCh = pctChange(inc, pInc), expCh = pctChange(exp, pExp)
  const limit = globalLimit(data.limits)
  const usage = limit ? Math.round((exp / limit.monthlyLimit) * 100) : 0
  const slices = expenseByCategory(month, categoryOf)
  const name = displayName(user.displayName, user.email)
  const net = inc - exp
  const netCh = pctChange(net, pInc - pExp)
  const kStats = useMemo(() => buildStats(data.txs, now.getFullYear(), now.getMonth(), categoryOf, monthLabel(now.getFullYear(), now.getMonth()), limit?.monthlyLimit ?? null), [data.txs, categoryOf, limit?.monthlyLimit]) // eslint-disable-line react-hooks/exhaustive-deps
  const kInput2 = useMemo(() => buildInput2(data, now.getFullYear(), now.getMonth(), categoryOf, monthLabel(now.getFullYear(), now.getMonth()), limit?.monthlyLimit ?? null), [data, categoryOf, limit?.monthlyLimit]) // eslint-disable-line react-hooks/exhaustive-deps

  const monthName = monthLabel(now.getFullYear(), now.getMonth())
  const fromPrev = tr('dari {m}', { m: MONTHS[prevD.getMonth()] })

  // Utang & piutang aktif (sisa yang belum lunas)
  const open = data.debts.filter((d) => !d.isSettled).map((d) => ({ d, rest: debtRemaining(d, data.debtEntries) })).filter((x) => x.rest > 0)
  const debtSum = open.reduce((s, x) => (x.d.type === 'DEBT' ? s + x.rest : s), 0)
  const lendSum = open.reduce((s, x) => (x.d.type === 'LEND' ? s + x.rest : s), 0)
  const due = open.filter((x) => x.d.dueDate != null).sort((x, y) => x.d.dueDate! - y.d.dueDate!).slice(0, 3)

  // Kalender mingguan
  const thisWeek = weekStart(today)
  const [wk, setWk] = useState(thisWeek)
  const [sel, setSel] = useState(today)
  const days = Array.from({ length: 7 }, (_, i) => { const d = new Date(wk); d.setDate(d.getDate() + i); return d.getTime() })
  const hasTx = useMemo(() => new Set(data.txs.map((t) => startOfDay(t.date))), [data.txs])
  const selD = new Date(sel)
  const selTx = inRange(data.txs, sel, sel + DAY_MS - 1)
  const shiftWeek = (dir: number) => {
    const d = new Date(wk); d.setDate(d.getDate() + dir * 7)
    const s = new Date(sel); s.setDate(s.getDate() + dir * 7)
    setWk(d.getTime()); setSel(Math.min(s.getTime(), today))
  }

  return (
    <div className="bento">
      <div className="bento-main">
        <section className="bhero" aria-label={tr('Ringkasan aset')}>
          {mascot && <Mascot id={mascot} size={132} className="bhero-masc" />}
          <div className="bhero-body">
            <h1>{greeting()}, {name}</h1>
            <p className="bhero-sub">{tr('Ringkasan keuangan')} {monthName} · {tr(data.walletName)}</p>
            <span className="lbl">{tr('Total Nilai Aset')}</span>
            <div className="bhero-bal">
              <div className="bal" data-testid="wealth">{rp(wealth.total + market)}</div>
              <span className="chip">{net >= 0 ? '+ ' : '- '}{rp(Math.abs(net))} {tr('bulan ini')}</span>
            </div>
            <dl className="bhero-parts">
              <div><dt>{tr('Rekening')}</dt><dd>{rp(wealth.accounts)}</dd></div>
              <div><dt>{tr('Kantong')}</dt><dd>{rp(wealth.pockets)}</dd></div>
              {market > 0 && <div><dt>{tr('Investasi')}</dt><dd>{rp(market)}</dd></div>}
            </dl>
            <div className="acts">
              <button className="act cta" onClick={() => openTx()} id="btn-add"><Icon name="add" size={20} />{tr('Catat Transaksi')}</button>
              <button className="act" onClick={() => openTx({ type: 'TF' })}><TxIcon kind="swap" size={20} color="currentColor" />{tr('Transfer')}</button>
              <button className="act" onClick={() => setView('pie')}><Icon name="chart" size={20} />{tr('Analisis')}</button>
              <button className="act" onClick={() => openExport()} id="btn-export"><Icon name="download" size={20} />{tr('Ekspor')}</button>
            </div>
          </div>
        </section>

        <section className="card bmonth" aria-labelledby="bmonth-h">
          <div className="bmonth-hd"><h2 id="bmonth-h">{tr('Bulan ini')}</h2><span className="muted">{monthName}</span></div>
          <dl className="fig">
            <div><dt>{tr('Pemasukan')}</dt><dd className="pos" data-testid="stat-income">{rp(inc)}</dd><Delta pct={incCh} from={fromPrev} /></div>
            <div><dt>{tr('Pengeluaran')}</dt><dd className="neg" data-testid="stat-expense">{rp(exp)}</dd><Delta pct={expCh} from={fromPrev} /></div>
            <div className="fig-net"><dt>{tr('Selisih')}</dt><dd className={net < 0 ? 'neg' : undefined}>{rp(net)}</dd><Delta pct={netCh} from={fromPrev} /></div>
          </dl>
          <div className="blimit">
            {limit ? (
              <>
                <div className="blimit-top"><span>{tr('Batas pengeluaran')}</span><b className={usage > 100 ? 'neg' : undefined}>{usage}%</b></div>
                <div className={'bar blimit-bar' + (usage > 100 ? ' over' : usage >= 85 ? ' near' : '')} role="img" aria-label={`${tr('Batas pengeluaran')} ${usage}%`}><i style={{ width: Math.min(100, usage) + '%' }} /></div>
                <small className="muted">{rpShort(exp)} {tr('dari')} {rpShort(limit.monthlyLimit)}</small>
              </>
            ) : (
              <div className="blimit-top"><span>{tr('Batas pengeluaran')}</span><LinkBtn onClick={() => setView('settings')}>{tr('Atur batas')}</LinkBtn></div>
            )}
          </div>
          {open.length > 0 && (
            <div className="bdebt">
              {debtSum > 0 && <span>{tr('Utang aktif')} <b>{rp(debtSum)}</b></span>}
              {lendSum > 0 && <span>{tr('Piutang aktif')} <b>{rp(lendSum)}</b></span>}
              <LinkBtn onClick={() => setView('debts')}>{tr('Lihat Utang & Piutang')}</LinkBtn>
            </div>
          )}
        </section>

        {/* Pengaturan → Pita harga pasar */}
        {tickerOn && <div className="grid"><MarketTicker /></div>}
        <div className="grid">
          <Trend txs={data.txs} dark={dark} />
          <div className="card c4">
            <CardHead icon={<Icon name="pie" />} title={tr('Proporsi Pengeluaran')} sub={monthName} />
            {slices.length ? <Donut slices={slices} size={200} /> : <Empty icon="pie" title={tr('Belum ada pengeluaran')} text={tr('Bulan ini masih bersih.')} />}
          </div>
          <KleponCard compact stats={kStats} input2={kInput2} />
        </div>
      </div>

      <aside className="bento-side" aria-label={tr('Aktivitas')}>
        <section className="card btx" aria-labelledby="btx-h">
          <div className="side-hd"><h2 id="btx-h">{tr('Transaksi Terbaru')}</h2><button className="btn ghost sm" onClick={() => setView('list')}>{tr('Lihat semua')}</button></div>
          {data.txs.length ? <RecentList txs={data.txs.slice(0, 7)} /> : <Empty compact icon="list" title={tr('Belum ada transaksi')} text={tr('Catat transaksi pertama Anda di sini atau di HP.')}><button className="btn primary" onClick={() => openTx()}><Icon name="add" />{tr('Catat Transaksi')}</button></Empty>}
        </section>

        {due.length > 0 && (
          <section className="card bdue" aria-labelledby="bdue-h">
            <div className="side-hd"><h2 id="bdue-h">{tr('Jatuh tempo')}</h2></div>
            <ul className="duel">
              {due.map(({ d, rest }) => {
                const overdue = d.dueDate! < today
                return (
                  <li key={d.id}>
                    <button onClick={() => setView('debts')} aria-label={`${tr('Buka Utang & Piutang')}: ${d.personName}`}>
                      <span className="duel-t"><b>{d.personName}</b><small>{debtLabel(d)} · <span className={overdue ? 'neg' : undefined}>{overdue ? tr('Lewat ') : ''}{dateLabel(d.dueDate!)}</span></small></span>
                      <b className="duel-a">{rp(rest)}</b>
                    </button>
                  </li>
                )
              })}
            </ul>
          </section>
        )}

        <section className="card cal" aria-label={tr('Kalender mingguan')}>
          <div className="cal-hd">
            <h2>{MONTHS[selD.getMonth()]}, {selD.getFullYear()}</h2>
            <button className="roundbtn" onClick={() => shiftWeek(-1)} aria-label={tr('Minggu sebelumnya')}><Icon name="chevron" size={18} className="flip" /></button>
            <button className="roundbtn" onClick={() => shiftWeek(1)} disabled={wk >= thisWeek} aria-label={tr('Minggu berikutnya')}><Icon name="chevron" size={18} /></button>
          </div>
          <div className="week">
            {days.map((d) => {
              const dd = new Date(d)
              return (
                <button key={d} className={'day' + (d === sel ? ' on' : '') + (d === today ? ' today' : '')} disabled={d > today} onClick={() => setSel(d)} aria-pressed={d === sel}
                  aria-label={`${tr(DAYS_LONG[dd.getDay()])}, ${dateLabel(d)}${hasTx.has(d) ? tr(', ada transaksi') : ''}`}>
                  <small>{tr(DAYS[dd.getDay()])}</small><b>{dd.getDate()}</b><i className={hasTx.has(d) ? 'dot' : undefined} />
                </button>
              )
            })}
          </div>
          <div className="cal-sum" aria-live="polite">
            <b>{sel === today ? tr('Hari ini') : `${DAYS_LONG[selD.getDay()]}, ${selD.getDate()} ${MONTHS_SHORT[selD.getMonth()]}`}</b>
            {selTx.length ? <span>{selTx.length} {tr('transaksi · keluar')} <em className="neg">{rpShort(expense(selTx))}</em> {tr('· masuk')} <em className="pos">{rpShort(income(selTx))}</em></span> : <span>{tr('Tidak ada transaksi')}</span>}
          </div>
        </section>

        <section className="card">
          <CardHead icon={<Icon name="wallet" />} title={<>{tr('Rekening & Kantong')}</>} sub={tr('Semua aset dalam satu tempat')} />
          <AssetsPanel />
        </section>
      </aside>
    </div>
  )
}
