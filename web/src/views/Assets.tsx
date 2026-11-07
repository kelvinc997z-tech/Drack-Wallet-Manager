import { useApp } from '../ctx'
import { Icon } from '../icons'
import { rp } from '../format'
import { AssetsPanel } from './AssetsPanel'

export function Assets() {
  const { wealth, openTx } = useApp()
  return (
    <>
      <div className="title-row">
        <div><h1>Rekening &amp; Kantong</h1><div className="sub">Total aset {rp(wealth.total)} · Rekening {rp(wealth.accounts)} · Kantong {rp(wealth.pockets)}</div></div>
        <div style={{ display: 'flex', gap: 10 }}><button className="btn primary" onClick={() => openTx({ type: 'TF' })}><Icon name="swap" color="#fff" />Transfer</button></div>
      </div>
      <div className="grid"><div className="card c8"><AssetsPanel full /></div>
        <div className="card c4">
          <h3 style={{ marginBottom: 10 }}>Cara kerja</h3>
          <div className="muted" style={{ lineHeight: 1.7, fontSize: 13 }}>
            <p style={{ margin: '0 0 8px' }}><b style={{ color: 'var(--ink)' }}>Rekening</b> menyimpan uang yang siap dipakai. Saldo = saldo awal + pemasukan − pengeluaran.</p>
            <p style={{ margin: '0 0 8px' }}><b style={{ color: 'var(--ink)' }}>Kantong</b> menyisihkan uang dari rekening untuk tujuan tertentu. Setor/tarik tidak dihitung sebagai pengeluaran.</p>
            <p style={{ margin: 0 }}>Rekening hanya bisa diarsipkan bila saldonya Rp 0. Semua perubahan langsung tersinkron ke HP.</p>
          </div>
        </div>
      </div>
    </>
  )
}
