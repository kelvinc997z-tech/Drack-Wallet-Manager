import { useMemo, useState } from 'react'
import { Coins, Gauge, PiggyBank, Users } from 'lucide-react'
import { useApp } from '../ctx'
import type { Tx } from '../types'
import { EmojiIcon, Icon, TxIcon } from '../icons'
import { Donut } from '../components/Donut'
import { Trend } from '../components/Trend'
import { StatsCard } from '../components/StatsCard'
import { CashflowCard } from '../components/CashflowCard'
import { CardHead, Empty, LinkBtn, Seg } from '../components/ui'
import { AssetsPanel } from './AssetsPanel'
import { KleponCard } from '../components/Klepon'
import { buildInput2, buildStats } from '../data/klepon'
import { kindOf } from '../export'
import { argbToHex, dateLabel, greeting, monthLabel, MONTHS, MONTHS_SHORT, rp, rpShort } from '../format'
import { dailyExpense, debtLabel, debtOwnedTxIds, debtRemaining, expense, expenseByCategory, globalLimit, inRange, income, monthRange, splitSubNote, subIcon } from '../ledger'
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
const count = (txs: Tx[], type: Tx['type']) => txs.reduce((n, t) => (t.type === type && !t.isTransfer ? n + 1 : n), 0)

const GRAD = {
  mint: 'linear-gradient(135deg,#34D399,#059669)', coral: 'linear-gradient(135deg,#FB9A9A,#EF4444)', lav: 'linear-gradient(135deg,#C4B5FD,#8B5CF6)',
  amber: 'linear-gradient(135deg,#FCD34D,#F59E0B)', sky: 'linear-gradient(135deg,#7DD3FC,#3B82F6)', pink: 'linear-gradient(135deg,#F9A8D4,#DB2777)',
}

/** Hiasan hero: bunga berpilin dari kelopak SVG (tanpa gambar eksternal). */
function HeroShape() {
  const petals = Array.from({ length: 18 }, (_, i) => i)
  return (
    <svg className="bhero-shape" viewBox="-120 -120 240 240" aria-hidden="true">
      <defs>
        <linearGradient id="bh-p" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#F5F0FF" stopOpacity=".95" /><stop offset=".55" stopColor="#B49CF5" stopOpacity=".9" /><stop offset="1" stopColor="#7C5CE0" stopOpacity=".95" /></linearGradient>
        <radialGradient id="bh-c"><stop offset="0" stopColor="#fff" /><stop offset="1" stopColor="#E9C7FF" stopOpacity="0" /></radialGradient>
      </defs>
      {petals.map((i) => <path key={i} d="M0 0C26 -58 92 -62 112 -18C96 22 40 34 0 0Z" fill="url(#bh-p)" stroke="rgba(255,255,255,.55)" strokeWidth=".8" transform={`rotate(${i * 20}) scale(${1 - (i % 3) * 0.06})`} />)}
      <circle r="26" fill="url(#bh-c)" />
    </svg>
  )
}

/** Daftar ringkas transaksi (kolom kanan): dua baris per transaksi, tombol pil "Ubah" + hapus. */
function RecentList({ txs }: { txs: Tx[] }) {
  const { data, categoryOf, openTx, confirmDelete } = useApp()
  const debtTx = useMemo(() => debtOwnedTxIds(data), [data.debts, data.debtEntries]) // eslint-disable-line react-hooks/exhaustive-deps
  const seen = new Set<string>()
  const shown = txs.filter((t) => { if (!t.transferId) return true; if (seen.has(t.transferId)) return false; seen.add(t.transferId); return true })
  return (
    <ul className="feed">
      {shown.map((t) => {
        const c = categoryOf(t.categoryId), hex = argbToHex(c.color)
        const kind = debtTx.has(t.id) ? tr('Utang & Piutang') : tr(kindOf(t))
        const isMove = t.isTransfer
        const { sub, rest } = isMove ? { sub: null, rest: t.note } : splitSubNote(t, data.subcategories)
        const title = rest || (isMove ? kind : sub ? sub.name : c.name)
        return (
          <li className="feed-item" key={t.id}>
            <div className="feed-top">
              <div className="tile" style={{ background: hex + '26' }}>{isMove ? <Icon name={t.pocketId != null ? 'savings' : 'swap'} color={hex} size={19} /> : <EmojiIcon emoji={sub ? subIcon(sub, categoryOf) : c.icon} color={hex} size={19} />}</div>
              <b title={title}>{title}</b>
              <button className={'pillbtn' + (isMove ? ' faded' : '')} onClick={() => openTx({ edit: t })} aria-label={tr('Ubah transaksi')} title={isMove ? tr('Transfer/kantong tidak bisa diubah') : tr('Ubah')}><Icon name="edit" size={13} />{tr('Ubah')}</button>
              <button className="feed-del" onClick={() => confirmDelete(t)} aria-label={tr('Hapus transaksi')} title={tr('Hapus')}><Icon name="trash" size={15} /></button>
            </div>
            <div className="feed-meta">
              <span>{isMove ? kind : sub ? `${c.name} › ${sub.name}` : c.name} · {dateLabel(t.date)}</span>
              <b className={'amt' + (isMove ? '' : t.type === 'IN' ? ' pos' : ' neg')}>{isMove ? '' : t.type === 'IN' ? '+ ' : '- '}{rp(t.amount)}</b>
            </div>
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
  const prevName = MONTHS[prevD.getMonth()]
  const fromPrev = tr('dari {m}', { m: prevName })

  // Utang & piutang aktif (sisa yang belum lunas)
  const open = data.debts.filter((d) => !d.isSettled).map((d) => ({ d, rest: debtRemaining(d, data.debtEntries) })).filter((x) => x.rest > 0)
  const debtSum = open.reduce((s, x) => (x.d.type === 'DEBT' ? s + x.rest : s), 0)
  const lendSum = open.reduce((s, x) => (x.d.type === 'LEND' ? s + x.rest : s), 0)
  const due = open.filter((x) => x.d.dueDate != null).sort((x, y) => x.d.dueDate! - y.d.dueDate!).slice(0, 3)

  // Statistik mingguan / bulanan
  const [period, setPeriod] = useState<'w' | 'm'>('w')
  const thisWeek = weekStart(today)
  const pTx = period === 'w' ? inRange(data.txs, thisWeek, thisWeek + 7 * DAY_MS - 1) : month
  const pIn = count(pTx, 'IN'), pOut = count(pTx, 'OUT')

  // 7 hari terakhir (batang mini)
  const week7 = dailyExpense(data.txs, 7)
  const peak7 = Math.max(1, ...week7.map((d) => d.amount))
  const sum7 = week7.reduce((s, d) => s + d.amount, 0)

  // Kalender mingguan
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

  const top = slices.slice(0, 3)
  const topSum = top.reduce((s, x) => s + x.amount, 0)

  return (
    <div className="bento">
      <div className="bento-main">
        <section className="bhero" aria-label={tr('Ringkasan aset')}>
          {mascot ? <Mascot id={mascot} size={132} className="bhero-masc" /> : <HeroShape />}
          <div className="bhero-body">
            <h1>{greeting()}, {name}</h1>
            <p className="bhero-sub">{tr('Ringkasan keuangan')} {monthName} · {tr(data.walletName)}</p>
            <div className="bhero-bal">
              <div>
                <span className="lbl">{tr('Total Nilai Aset')}</span>
                <div className="bal" data-testid="wealth">{rp(wealth.total + market)}</div>
              </div>
              <span className="chip"><Icon name={net >= 0 ? 'trend' : 'trenddown'} size={14} />{net >= 0 ? '+ ' : '- '}{rp(Math.abs(net))} {tr('bulan ini')}</span>
            </div>
            <div className="lbl">{tr('Rekening:')} {rp(wealth.accounts)} {tr('· Kantong:')} {rp(wealth.pockets)}{market > 0 && <> {tr('· Investasi:')} {rp(market)}</>}</div>
            <div className="acts">
              <button className="act cta" onClick={() => openTx()} id="btn-add"><Icon name="add" size={18} />{tr('Catat Transaksi')}</button>
              <button className="act" onClick={() => openTx({ type: 'TF' })}><TxIcon kind="swap" size={18} color="currentColor" />{tr('Transfer')}</button>
              <button className="act" onClick={() => setView('pie')}><Icon name="chart" size={18} />{tr('Analisis')}</button>
              <button className="act" onClick={() => openExport()} id="btn-export"><Icon name="download" size={18} />{tr('Ekspor')}</button>
            </div>
          </div>
        </section>

        <div className="stats-cards">
          <CashflowCard income={{ value: rp(inc), change: incCh }} expense={{ value: rp(exp), change: expCh }} changeLabel={fromPrev}
            ratio={inc > 0 ? exp / inc : null} note={inc > 0 ? tr('Bulan ini · pengeluaran {p}% dari pemasukan', { p: Math.round((exp / inc) * 100) }) : undefined} />
          <StatsCard title={tr('Selisih bulan ini')} value={rp(net)} valueClass={net < 0 ? 'neg' : undefined} change={netCh} changeLabel={fromPrev} icon={PiggyBank} gradient={GRAD.lav}>
            {inc > 0 && net > 0 ? tr('{p}% pemasukan tersimpan', { p: Math.round((net / inc) * 100) }) : undefined}
          </StatsCard>
          {limit ? (
            <StatsCard title={tr('Batas pengeluaran')} value={usage + '%'} valueClass={usage > 100 ? 'neg' : undefined} icon={Gauge} gradient={GRAD.amber}>
              <div className="bar"><i style={{ width: Math.min(100, usage) + '%', background: usage > 100 ? '#FF9B9B' : usage >= 85 ? 'linear-gradient(90deg,#FFD166,#FF9B9B)' : 'linear-gradient(90deg,#5BE6A8,#FFD166)' }} /></div>
              {rpShort(exp)} {tr('dari')} {rpShort(limit.monthlyLimit)}
            </StatsCard>
          ) : (
            <StatsCard title={tr('Batas pengeluaran')} value="Belum diatur" valueClass="unset" icon={Gauge} gradient={GRAD.amber}>
              <LinkBtn onClick={() => setView('settings')}>{tr('Atur batas')}</LinkBtn>
            </StatsCard>
          )}
          <StatsCard title={tr('Total kantong')} value={rp(wealth.pockets)} icon={Coins} gradient={GRAD.sky}>{data.pockets.length} {tr('kantong')}</StatsCard>
          {open.length > 0 && (
            <StatsCard title={debtSum > 0 && lendSum > 0 ? tr('Piutang aktif') : debtSum > 0 ? tr('Utang aktif') : tr('Piutang aktif')} value={rp(lendSum > 0 ? lendSum : debtSum)} valueClass={lendSum > 0 ? 'neg' : 'pos'} icon={Users} gradient={GRAD.pink}>
              {debtSum > 0 && lendSum > 0 && <>{tr('Utang aktif')} {rp(debtSum)} · </>}<LinkBtn onClick={() => setView('debts')}>{tr('Lihat Utang & Piutang')}</LinkBtn>
            </StatsCard>
          )}
        </div>

        {/* Pengaturan → Pita harga pasar */}
        {tickerOn && <div className="grid"><MarketTicker /></div>}
        <div className="grid">
          <div className="card c5 bcard">
            <div className="bcard-hd"><span>{tr('Pengeluaran teratas')}</span><button className="roundbtn" onClick={() => setView('pie')} aria-label={tr('Buka Analisis')} title={tr('Buka Analisis')}><Icon name="chevron" size={18} /></button></div>
            <div className="bignum">{rpShort(exp).replace('Rp', 'Rp ')}</div>
            <div className="muted">{monthName} · {slices.length} {tr('kategori')}</div>
            {top.length ? (
              <div className="segs">
                {top.map((s, i) => (
                  <div className={'segm s' + i} key={s.id} style={{ flexGrow: Math.max(0.6, (s.amount / topSum) * 3) }}>
                    <small>{rpShort(s.amount)}</small>
                    <i />
                    <span title={s.name}><em />{s.name}</span>
                    <b>{exp > 0 ? Math.round((s.amount / exp) * 100) : 0}%</b>
                  </div>
                ))}
              </div>
            ) : <Empty compact icon="pie" title={tr('Belum ada pengeluaran')} text={tr('Bulan ini masih bersih.')} />}
          </div>

          <div className="card c3 bcard">
            <div className="bcard-hd"><span>{tr('7 hari terakhir')}</span></div>
            <div className="bcard-kpi"><b>{rpShort(sum7)}</b><small className="muted">{tr('pengeluaran')}</small></div>
            <div className="minibars" role="img" aria-label={tr('Pengeluaran 7 hari terakhir: ') + week7.map((d) => `${tr(DAYS[new Date(d.date).getDay()])} ${rpShort(d.amount)}`).join(', ')}>
              {week7.map((d, i) => (
                <div className={'mb' + (i === 6 ? ' now' : '')} key={d.date} title={`${dateLabel(d.date)} · ${rp(d.amount)}`}>
                  <i style={{ height: Math.max(6, (d.amount / peak7) * 100) + '%' }} />
                  <small>{tr(DAYS[new Date(d.date).getDay()])[0]}</small>
                </div>
              ))}
            </div>
          </div>

          <div className="card c4 bcard">
            <div className="bcard-hd"><h3>{tr('Statistik')}</h3>
              <Seg label={tr('Periode statistik')} value={period} onChange={setPeriod} options={[{ v: 'w', label: tr('Mingguan') }, { v: 'm', label: tr('Bulanan') }]} />
            </div>
            <div className="duo"><b data-testid="stat-in">{pIn}</b><i /><b data-testid="stat-out">{pOut}</b><span>{tr('transaksi masuk · keluar')}<br />{period === 'w' ? tr('minggu ini') : tr('bulan ini')}</span></div>
            <div className="tiles2">
              <div><TxIcon kind="in" size={22} color="var(--mint)" /><b className="pos">{rpShort(income(pTx))}</b><small>{tr('Pemasukan')}</small></div>
              <div><TxIcon kind="out" size={22} color="var(--coral)" /><b className="neg">{rpShort(expense(pTx))}</b><small>{tr('Pengeluaran')}</small></div>
            </div>
          </div>

          <KleponCard compact stats={kStats} input2={kInput2} />
          <Trend txs={data.txs} dark={dark} />
          <div className="card c4">
            <CardHead icon={<Icon name="pie" />} title={tr('Proporsi Pengeluaran')} sub={monthName} />
            {slices.length ? <Donut slices={slices} size={200} /> : <Empty icon="pie" title={tr('Belum ada pengeluaran')} text={tr('Bulan ini masih bersih.')} />}
          </div>
        </div>
      </div>

      <aside className="bento-side" aria-label={tr('Aktivitas')}>
        <section className="cal" aria-label={tr('Kalender mingguan')}>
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

        {due.length > 0 && (
          <section className="side-sec">
            <div className="side-hd"><h2>{tr('Jatuh tempo')}</h2><button className="roundbtn" onClick={() => setView('debts')} aria-label={tr('Buka Utang & Piutang')} title={tr('Buka Utang & Piutang')}><Icon name="chevron" size={18} /></button></div>
            <div className="hscroll">
              {due.map(({ d, rest }) => {
                const overdue = d.dueDate! < today
                return (
                  <button className="duecard" key={d.id} onClick={() => setView('debts')}>
                    <span className={'pill tone strong'} style={{ ['--c' as string]: d.type === 'LEND' ? 'var(--coral)' : 'var(--mint)' }}>{debtLabel(d)}</span>
                    <b>{d.personName}</b>
                    <strong className={d.type === 'LEND' ? 'neg' : 'pos'}>{rp(rest)}</strong>
                    <small className={overdue ? 'neg' : undefined}><Icon name="calendar" size={13} />{overdue ? tr('Lewat ') : ''}{dateLabel(d.dueDate!)}</small>
                  </button>
                )
              })}
            </div>
          </section>
        )}

        <section className="side-sec">
          <div className="side-hd"><h2>{tr('Transaksi Terbaru')}</h2><button className="btn ghost sm" onClick={() => setView('list')}>{tr('Lihat semua')}<Icon name="chevron" size={16} /></button></div>
          <div className="muted side-sub">{tr('Tersinkron dengan aplikasi HP')}</div>
          {data.txs.length ? <RecentList txs={data.txs.slice(0, 7)} /> : <div className="card"><Empty compact icon="list" title={tr('Belum ada transaksi')} text={tr('Catat transaksi pertama Anda di sini atau di HP.')}><button className="btn primary" onClick={() => openTx()}><Icon name="add" />{tr('Catat Transaksi')}</button></Empty></div>}
        </section>

        <section className="card">
          <CardHead icon={<Icon name="wallet" />} title={<>{tr('Rekening & Kantong')}</>} sub={tr('Semua aset dalam satu tempat')} />
          <AssetsPanel />
        </section>
      </aside>
    </div>
  )
}
