import { useApp } from '../ctx'
import { Icon } from '../icons'
import { rp } from '../format'
import { CardHead, PageHead } from '../components/ui'
import { AssetsPanel } from './AssetsPanel'
import { useMarketValue } from '../components/Holdings'
import { tr } from '../i18n'

export function Assets() {
  const { wealth, openTx, setView } = useApp()
  const market = useMarketValue().total
  return (
    <>
      <PageHead title={<>{tr('Rekening & Kantong')}</>} sub={market > 0 ? tr('Total aset {t} · Rekening {a} · Kantong {p} · Aset investasi (harga pasar) {m}', { t: rp(wealth.total + market), a: rp(wealth.accounts), p: rp(wealth.pockets), m: rp(market) }) : tr('Total aset {t} · Rekening {a} · Kantong {p}', { t: rp(wealth.total), a: rp(wealth.accounts), p: rp(wealth.pockets) })}>
        <button className="btn ghost" onClick={() => setView('debts')}><Icon name="cash" />{tr('Utang & Piutang')}</button>
        <button className="btn primary" onClick={() => openTx({ type: 'TF' })}><Icon name="swap" />{tr('Transfer')}</button>
      </PageHead>
      <div className="grid">
        <div className="card c8">
          <CardHead icon={<Icon name="wallet" />} title={tr('Daftar aset')} sub={tr('Kelola rekening dan kantong tabungan')} />
          <AssetsPanel full />
        </div>
        <div className="card c4">
          <CardHead tone="amber" icon={<Icon name="bell" />} title={tr('Cara kerja')} sub={tr('Aturan saldo, sama dengan aplikasi HP')} />
          <div className="prose">
            <p><b>{tr('Rekening')}</b> {tr('menyimpan uang yang siap dipakai. Saldo = saldo awal + pemasukan − pengeluaran.')}</p>
            <p><b>{tr('Kantong')}</b> {tr('menyisihkan uang dari rekening untuk tujuan tertentu. Setor/tarik tidak dihitung sebagai pengeluaran.')}</p>
            <p><b>{tr('Aset investasi (harga pasar)')}</b> {tr('— kripto, ETF, dan saham di tab Investasi — dihitung terpisah dari saldo rekening, memakai harga live.')}</p>
            <p>{tr('Rekening hanya bisa diarsipkan bila saldonya Rp 0. Semua perubahan langsung tersinkron ke HP.')}</p>
          </div>
        </div>
      </div>
    </>
  )
}
