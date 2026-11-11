import { useApp } from '../ctx'
import { Icon } from '../icons'
import { rp } from '../format'
import { CardHead, PageHead } from '../components/ui'
import { AssetsPanel } from './AssetsPanel'

export function Assets() {
  const { wealth, openTx, setView } = useApp()
  return (
    <>
      <PageHead title={<>Rekening &amp; Kantong</>} sub={`Total aset ${rp(wealth.total)} · Rekening ${rp(wealth.accounts)} · Kantong ${rp(wealth.pockets)}`}>
        <button className="btn ghost" onClick={() => setView('debts')}><Icon name="cash" />Utang &amp; Piutang</button>
        <button className="btn primary" onClick={() => openTx({ type: 'TF' })}><Icon name="swap" />Transfer</button>
      </PageHead>
      <div className="grid">
        <div className="card c8">
          <CardHead icon={<Icon name="wallet" />} title="Daftar aset" sub="Kelola rekening dan kantong tabungan" />
          <AssetsPanel full />
        </div>
        <div className="card c4">
          <CardHead tone="amber" icon={<Icon name="bell" />} title="Cara kerja" sub="Aturan saldo, sama dengan aplikasi HP" />
          <div className="prose">
            <p><b>Rekening</b> menyimpan uang yang siap dipakai. Saldo = saldo awal + pemasukan − pengeluaran.</p>
            <p><b>Kantong</b> menyisihkan uang dari rekening untuk tujuan tertentu. Setor/tarik tidak dihitung sebagai pengeluaran.</p>
            <p>Rekening hanya bisa diarsipkan bila saldonya Rp 0. Semua perubahan langsung tersinkron ke HP.</p>
          </div>
        </div>
      </div>
    </>
  )
}
