import { useState } from 'react'
import type { Account, Pocket } from '../types'
import { accountType } from '../types'
import { findBrand, isInvestment } from '../data/brands'
import { AccountLogo } from '../components/AccountLogo'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { argbToHex, rp } from '../format'
import { Empty, Seg } from '../components/ui'
import { AccountModal, PocketModal, PocketMoveModal } from '../components/AssetModals'
import { AccountStack, RpSplit } from '../components/AccountStack'
import { HoldingsSection, useMarketValue } from '../components/Holdings'
import { ProLocked } from '../components/Upgrade'
import { FREE_ACCOUNTS, FREE_POCKETS } from '../data/pro'
import { tr } from '../i18n'

/** Rekening & Kantong dalam satu panel (sama seperti menu "Aset" di aplikasi). */
export function AssetsPanel({ full }: { full?: boolean }) {
  const { pro, requirePro, data, wealth, actions, notify } = useApp()
  const [tab, setTab] = useState(0)
  const [showArchived, setShowArchived] = useState(false)
  const [accModal, setAccModal] = useState<{ edit?: Account; type?: string } | null>(null)
  const [pocketNew, setPocketNew] = useState(false)
  const [move, setMove] = useState<{ p: Pocket; dep: boolean } | null>(null)
  // Tab 0 Rekening, 1 Kantong, 2 Investasi (rekening jenis INVESTASI; tetap dihitung di total aset).
  const inv = tab === 2
  const ofTab = data.accounts.filter((a) => isInvestment(a.type) === inv)
  const active = ofTab.filter((a) => !a.isArchived)
  const archived = showArchived ? ofTab.filter((a) => a.isArchived) : []
  const archivedCount = ofTab.filter((a) => a.isArchived).length
  const activeCount = (i: boolean) => data.accounts.filter((a) => !a.isArchived && isInvestment(a.type) === i).length
  const market = useMarketValue().total
  // Batas paket Gratis: 3 rekening aktif, 2 kantong, rekening investasi & Crypto/ETF khusus Pro
  const addAccount = () => {
    if (inv ? requirePro('Investasi') : activeCount(false) < FREE_ACCOUNTS || requirePro('Lebih dari 3 rekening')) setAccModal(inv ? { type: 'INVESTASI' } : {})
  }
  const addPocket = () => { if (data.pockets.length < FREE_POCKETS || requirePro('Lebih dari 2 kantong')) setPocketNew(true) }
  const subtotal = ofTab.filter((a) => !a.isArchived).reduce((s, a) => s + (wealth.balances.get(a.id) ?? 0), 0)
  const pocketTotal = data.pockets.reduce((s, p) => s + (wealth.pocketBalances.get(p.id) ?? 0), 0)
  const total = Math.max(1, wealth.total)

  return (
    <div>
      {full && (
        <div className="stackhead">
          <div><small>{tr('{n} dompet · total saldo', { n: data.accounts.filter((a) => !a.isArchived).length })}</small><RpSplit v={wealth.total + market} />{market > 0 && <small>{tr('Rekening {a} · Kantong {p} · Aset investasi (harga pasar) {m}', { a: rp(wealth.accounts), p: rp(wealth.pockets), m: rp(market) })}</small>}</div>
          {archivedCount > 0 && tab !== 1 && <button className={'fchip' + (showArchived ? ' on' : '')} aria-pressed={showArchived} onClick={() => setShowArchived(!showArchived)}><Icon name="filter" size={15} />{tr('Arsip ({n})', { n: archivedCount })}</button>}
          <button className="btn primary sm" onClick={() => (tab === 1 ? addPocket() : addAccount())}><Icon name="add" size={16} />{tr('Tambah')}</button>
        </div>
      )}
      <Seg label={tr('Jenis aset')} value={tab} onChange={setTab} options={[{ v: 0, label: tr('Rekening ({n})', { n: activeCount(false) }) }, { v: 1, label: tr('Kantong ({n})', { n: data.pockets.length }) }, { v: 2, label: tr('Investasi ({n})', { n: activeCount(true) }) }]} />
      {tab !== 1 ? (
        <>
          {inv ? (
            <div className="subtot"><span>{tr('Total investasi')}<small className="subbreak">{tr('Akun investasi {a} + nilai pasar {m}', { a: rp(subtotal), m: rp(market) })}</small></span><b>{rp(subtotal + market)}</b></div>
          ) : <div className="subtot"><span>{tr('Total rekening')}</span><b>{rp(subtotal)}</b></div>}
          {inv && (pro ? <HoldingsSection /> : <ProLocked feature="Investasi" onUpgrade={() => requirePro('Investasi')} />)}
          {inv && <h3 className="sechead">{tr('Akun investasi')}</h3>}
          <AccountStack accounts={active} onEdit={full ? (a) => setAccModal({ edit: a }) : undefined} onArchive={full ? (a) => {
            const r = actions.setAccountArchived(a, true)
            notify(r.ok ? tr('Rekening diarsipkan') : r.message, r.ok ? 'ok' : 'err')
          } : undefined} />
          {inv && !active.length && <Empty compact icon="trend" title={tr('Belum ada akun investasi')} text={tr('Catat saldo reksa dana, saham, emas, atau kripto Anda.')} />}
          {archived.map((a) => {
            const t = accountType(a.type)
            const b = wealth.balances.get(a.id) ?? 0
            return (
              <div className={'acc' + (a.isArchived ? ' off' : '')} key={a.id}>
                <div className={'ai' + (findBrand(a.icon) ? ' logo' : '')}><AccountLogo icon={a.icon} type={a.type} size={findBrand(a.icon) ? 36 : 19} /></div>
                <div><b>{a.name}</b><small>{tr(t.title)}{a.isArchived ? tr(' · diarsipkan') : ''}</small></div>
                <div className={'r' + (b < 0 ? ' neg' : '')}>{rp(b)}<small>{Math.max(0, Math.round((b / total) * 100))}{tr('% aset')}</small></div>
                {full && (
                  <div className="rowact">
                    <button title={tr('Ubah')} aria-label={'Ubah ' + a.name} onClick={() => setAccModal({ edit: a })}><Icon name="edit" size={17} /></button>
                    <button title={a.isArchived ? tr('Pulihkan') : tr('Arsipkan')} aria-label={(a.isArchived ? tr('Pulihkan ') : tr('Arsipkan ')) + a.name} onClick={() => {
                      const r = actions.setAccountArchived(a, !a.isArchived)
                      notify(r.ok ? (a.isArchived ? tr('Rekening dipulihkan') : tr('Rekening diarsipkan')) : r.message, r.ok ? 'ok' : 'err')
                    }}><Icon name={a.isArchived ? 'visibility' : 'lock'} size={17} /></button>
                  </div>
                )}
              </div>
            )
          })}
          <button className="btn ghost block more" onClick={addAccount}><Icon name="add" size={17} />{inv ? tr('Tambah Investasi') : tr('Tambah Rekening')}</button>
        </>
      ) : (
        <>
          <div className="subtot"><span>{tr('Total semua kantong')}</span><b>{rp(pocketTotal)}</b></div>
          {data.pockets.map((p) => {
            const b = wealth.pocketBalances.get(p.id) ?? 0
            const hex = argbToHex(p.color)
            const pct = p.goal > 0 ? Math.min(100, (b / p.goal) * 100) : 0
            return (
              <div className="acc wrap" key={p.id}>
                <div className="ai" style={{ background: hex + '22' }}>{p.icon ? <EmojiIcon emoji={p.icon} color={hex} size={19} /> : <Icon name="savings" color={hex} size={19} />}</div>
                <div><b>{p.name}</b><small>{p.goal > 0 ? tr('Target ') + rp(p.goal) : tr('Tanpa target')}</small></div>
                <div className="r">{rp(b)}{p.goal > 0 && <small style={{ color: hex }}>{Math.round(pct)}%</small>}</div>
                {p.goal > 0 && <div className="bar"><i style={{ width: pct + '%', background: hex }} /></div>}
                <div className="acts2">
                  <button className="btn ghost sm" onClick={() => setMove({ p, dep: true })}><Icon name="ne" size={15} />{tr('Setor')}</button>
                  <button className="btn ghost sm" onClick={() => setMove({ p, dep: false })} disabled={b <= 0}><Icon name="sw" size={15} />{tr('Tarik')}</button>
                </div>
              </div>
            )
          })}
          {!data.pockets.length && <Empty compact icon="savings" title={tr('Belum ada kantong.')} />}
          <button className="btn ghost block more" onClick={addPocket}><Icon name="add" size={17} />{tr('Kantong Baru')}</button>
        </>
      )}
      {accModal && <AccountModal edit={accModal.edit} initialType={accModal.type} onClose={() => setAccModal(null)} />}
      {pocketNew && <PocketModal onClose={() => setPocketNew(false)} />}
      {move && <PocketMoveModal pocket={move.p} initialDeposit={move.dep} onClose={() => setMove(null)} />}
    </div>
  )
}
