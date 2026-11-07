import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon } from '../icons'
import { TxTable } from '../components/TxTable'
import { Empty, MonthNav } from '../components/ui'
import { monthLabel, rp } from '../format'
import { expense, income, monthRange } from '../ledger'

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

  const label = (allTime ? 'Semua waktu' : monthLabel(ym[0], ym[1])) + (q ? ` · "${search.trim()}"` : '')
  return (
    <>
      <div className="title-row">
        <div><h1>Transaksi</h1><div className="sub">{list.length} transaksi · {label}</div></div>
        <div style={{ display: 'flex', gap: 10 }}>
          <button className="btn ghost" onClick={() => openExport({ txs: list, label: 'Sesuai filter: ' + label })}><Icon name="download" />Ekspor</button>
          <button className="btn primary" onClick={() => openTx()}><Icon name="add" color="#fff" />Catat</button>
        </div>
      </div>
      <div className="card">
        <div className="hd">
          <MonthNav y={ym[0]} m={ym[1]} onChange={(y, m) => setYm([y, m])} disabled={allTime} />
          <button className={'fchip' + (allTime ? ' on' : '')} onClick={() => setAllTime(!allTime)}>Semua waktu</button>
          <div className="filters">
            {(['all', 'out', 'in', 'tf'] as F[]).map((k) => <button key={k} className={'fchip' + (f === k ? ' on' : '')} onClick={() => setF(k)}>{{ all: 'Semua', out: 'Pengeluaran', in: 'Pemasukan', tf: 'Transfer' }[k]}</button>)}
            <select className="fchip" value={cat} onChange={(e) => setCat(e.target.value)} aria-label="Filter kategori"><option value="">Semua kategori</option>{categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select>
            <select className="fchip" value={acc} onChange={(e) => setAcc(Number(e.target.value))} aria-label="Filter rekening"><option value={0}>Semua rekening</option>{data.accounts.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}</select>
          </div>
        </div>
        <div style={{ display: 'flex', gap: 24, flexWrap: 'wrap', margin: '0 0 12px 4px', fontSize: 13 }}>
          <span>Pemasukan <b style={{ color: 'var(--mint)' }}>{rp(income(list))}</b></span>
          <span>Pengeluaran <b style={{ color: 'var(--coral)' }}>{rp(expense(list))}</b></span>
          {q && <span className="muted">Pencarian: “{search.trim()}” <a onClick={() => setSearch('')}>hapus</a></span>}
        </div>
        {list.length ? (<>
          <TxTable txs={list.slice(0, limit)} />
          {list.length > limit && <button className="btn ghost block" style={{ marginTop: 12 }} onClick={() => setLimit(limit + 100)}>Tampilkan lebih banyak ({list.length - limit} lagi)</button>}
        </>) : <Empty icon="search" title="Tidak ada transaksi" text="Coba ubah bulan atau filter." />}
      </div>
    </>
  )
}
