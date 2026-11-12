import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon } from '../icons'
import { TxTable } from '../components/TxTable'
import { Empty, LinkBtn, MonthNav, PageHead } from '../components/ui'
import { monthLabel, rp } from '../format'
import { expense, income, monthRange } from '../ledger'
import { tr } from '../i18n'

type F = 'all' | 'out' | 'in' | 'tf'

export function Transactions() {
  const { data, categories, categoryOf, search, setSearch, openTx, openExport } = useApp()
  const now = new Date()
  const [ym, setYm] = useState<[number, number]>([now.getFullYear(), now.getMonth()])
  const [allTime, setAllTime] = useState(false)
  const [f, setF] = useState<F>('all')
  const [cat, setCat] = useState('')
  const [acc, setAcc] = useState(0)
  const [limit, setLimit] = useState(60)
  const q = search.trim().toLowerCase()

  const list = useMemo(() => {
    const [a, b] = monthRange(ym[0], ym[1])
    const accName = new Map(data.accounts.map((x) => [x.id, x.name.toLowerCase()]))
    return data.txs
      .filter((t) => allTime || (t.date >= a && t.date < b))
      .filter((t) => f === 'all' || (f === 'tf' ? t.isTransfer : !t.isTransfer && t.type === (f === 'in' ? 'IN' : 'OUT')))
      .filter((t) => !cat || t.categoryId === cat)
      .filter((t) => !acc || t.accountId === acc)
      .filter((t) => !q || t.note.toLowerCase().includes(q) || categoryOf(t.categoryId).name.toLowerCase().includes(q) || (accName.get(t.accountId) ?? '').includes(q) || String(t.amount).includes(q.replace(/\D/g, '') || '§'))
      .sort((x, y) => y.date - x.date)
  }, [data.txs, data.accounts, ym, allTime, f, cat, acc, q, categoryOf])

  const label = (allTime ? tr('Semua waktu') : monthLabel(ym[0], ym[1])) + (q ? ` · "${search.trim()}"` : '')
  return (
    <>
      <PageHead title={tr('Transaksi')} sub={tr('{n} transaksi · {label}', { n: list.length, label })}>
        <button className="btn ghost" onClick={() => openExport({ txs: list, label: tr('Sesuai filter: ') + label })}><Icon name="download" />{tr('Ekspor')}</button>
        <button className="btn primary" onClick={() => openTx()}><Icon name="add" />{tr('Catat')}</button>
      </PageHead>
      <div className="card">
        <div className="hd">
          <MonthNav y={ym[0]} m={ym[1]} onChange={(y, m) => setYm([y, m])} disabled={allTime} />
          <button className={'fchip' + (allTime ? ' on' : '')} aria-pressed={allTime} onClick={() => setAllTime(!allTime)}>{tr('Semua waktu')}</button>
          <div className="filters">
            {(['all', 'out', 'in', 'tf'] as F[]).map((k) => <button key={k} className={'fchip' + (f === k ? ' on' : '')} aria-pressed={f === k} onClick={() => setF(k)}>{{ all: tr('Semua'), out: tr('Pengeluaran'), in: tr('Pemasukan'), tf: tr('Transfer') }[k]}</button>)}
            <select className="fchip" value={cat} onChange={(e) => setCat(e.target.value)} aria-label={tr('Filter kategori')}><option value="">{tr('Semua kategori')}</option>{categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select>
            <select className="fchip" value={acc} onChange={(e) => setAcc(Number(e.target.value))} aria-label={tr('Filter rekening')}><option value={0}>{tr('Semua rekening')}</option>{data.accounts.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}</select>
          </div>
        </div>
        <div className="txsum">
          <span>{tr('Pemasukan')} <b className="pos">{rp(income(list))}</b></span>
          <span>{tr('Pengeluaran')} <b className="neg">{rp(expense(list))}</b></span>
          {q && <span>{tr('Pencarian: “')}{search.trim()}” <LinkBtn onClick={() => setSearch('')}>{tr('hapus')}</LinkBtn></span>}
        </div>
        {list.length ? (<>
          <TxTable txs={list.slice(0, limit)} />
          {list.length > limit && <button className="btn ghost block more" onClick={() => setLimit(limit + 100)}>{tr('Tampilkan lebih banyak (')}{list.length - limit} {tr('lagi)')}</button>}
        </>) : <Empty icon="search" title={tr('Tidak ada transaksi')} text={tr('Coba ubah bulan atau filter.')} />}
      </div>
    </>
  )
}
