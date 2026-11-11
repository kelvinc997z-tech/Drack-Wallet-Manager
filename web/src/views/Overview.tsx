import { useApp } from '../ctx'
import { Icon, TxIcon } from '../icons'
import { Donut } from '../components/Donut'
import { Trend } from '../components/Trend'
import { TxTable } from '../components/TxTable'
import { CardHead, Empty, LinkBtn, PageHead, Stat } from '../components/ui'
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


  const monthName = monthLabel(now.getFullYear(), now.getMonth())
  const prevName = MONTHS[prevD.getMonth()]
  const noCompare = 'Belum ada pembanding dari ' + prevName

  return (
    <>
      <PageHead title={<>{greeting()}, {name}</>} sub={'Ringkasan keuangan ' + monthName}>
        <button className="btn ghost" onClick={() => openExport()} id="btn-export"><Icon name="download" />Ekspor</button>
        <button className="btn primary" onClick={() => openTx()} id="btn-add"><Icon name="add" />Catat Transaksi</button>
      </PageHead>
      <div className="grid">
        <div className="card hero c7">
          <div className="hero-top">
            <span className="lbl">Total Nilai Aset · {data.walletName}</span>
            <span className="chip"><Icon name={net >= 0 ? 'trend' : 'trenddown'} size={14} />{net >= 0 ? '+ ' : '- '}{rp(Math.abs(net))} bulan ini</span>
          </div>
          <div className="bal" data-testid="wealth">{rp(wealth.total)}</div>
          <div className="lbl">Rekening: {rp(wealth.accounts)} · Kantong: {rp(wealth.pockets)}</div>
          <div className="acts">
            <button className="act" onClick={() => openTx({ type: 'OUT' })}><TxIcon kind="out" size={18} />Pengeluaran</button>
            <button className="act" onClick={() => openTx({ type: 'IN' })}><TxIcon kind="in" size={18} />Pemasukan</button>
            <button className="act" onClick={() => openTx({ type: 'TF' })}><TxIcon kind="swap" size={18} />Transfer</button>
            <button className="act" onClick={() => setView('pie')}><Icon name="chart" />Analisis</button>
          </div>
        </div>
        <div className="c5 stats">
          <Stat tone="mint" icon={<TxIcon kind="in" size={18} color="currentColor" />} label="Pemasukan bulan ini" value={rp(inc)} valueClass="pos"
            hint={incCh == null ? noCompare : `${incCh >= 0 ? '+' : ''}${incCh}% dari ${prevName}`} />
          <Stat tone="coral" icon={<TxIcon kind="out" size={18} color="currentColor" />} label="Pengeluaran bulan ini" value={rp(exp)} valueClass="neg"
            hint={expCh == null ? noCompare : `${expCh >= 0 ? '+' : '−'}${Math.abs(expCh)}% dari ${prevName}`} hintClass={expCh == null ? undefined : expCh <= 0 ? 'pos' : 'neg'} />
          <Stat tone="sky" icon={<Icon name="savings" />} label="Total kantong" value={rp(wealth.pockets)} hint={`${data.pockets.length} kantong`} />
          {limit ? (
            <Stat tone="amber" icon={<Icon name="lock" />} label="Batas pengeluaran" value={usage + '%'} valueClass={usage > 100 ? 'neg' : undefined} hint={`${rpShort(exp)} dari ${rpShort(limit.monthlyLimit)}`}>
              <div className="bar"><i style={{ width: Math.min(100, usage) + '%', background: usage > 100 ? '#FF9B9B' : usage >= 85 ? 'linear-gradient(90deg,#FFD166,#FF9B9B)' : 'linear-gradient(90deg,#5BE6A8,#FFD166)' }} /></div>
            </Stat>
          ) : (
            <Stat tone="amber" icon={<Icon name="lock" />} label="Batas pengeluaran" value="Belum diatur" valueClass="unset" hint={<LinkBtn onClick={() => setView('settings')}>Atur batas</LinkBtn>} />
          )}
        </div>

        <KleponCard compact stats={kStats} />
        <Trend txs={data.txs} dark={dark} />
        <div className="card c4">
          <CardHead icon={<Icon name="pie" />} title="Proporsi Pengeluaran" sub={monthName} />
          {slices.length ? <Donut slices={slices} size={210} /> : <Empty icon="pie" title="Belum ada pengeluaran" text="Bulan ini masih bersih." />}
        </div>

        <div className="card c8">
          <CardHead icon={<Icon name="list" />} title="Transaksi Terbaru" sub="Tersinkron dengan aplikasi HP">
            <button className="btn ghost sm" onClick={() => setView('list')}>Lihat semua<Icon name="chevron" size={16} /></button>
          </CardHead>
          {data.txs.length ? <TxTable compact txs={data.txs.slice(0, 8)} /> : <Empty icon="list" title="Belum ada transaksi" text="Catat transaksi pertama Anda di sini atau di HP."><button className="btn primary" onClick={() => openTx()}><Icon name="add" />Catat Transaksi</button></Empty>}
        </div>
        <div className="card c4">
          <CardHead icon={<Icon name="wallet" />} title={<>Rekening &amp; Kantong</>} sub="Semua aset dalam satu tempat" />
          <AssetsPanel />
        </div>
      </div>
    </>
  )
}
