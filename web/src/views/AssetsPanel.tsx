import { useState } from 'react'
import type { Account, Pocket } from '../types'
import { accountType } from '../types'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { argbToHex, rp } from '../format'
import { Empty, Seg } from '../components/ui'
import { AccountModal, PocketModal, PocketMoveModal } from '../components/AssetModals'
import { tr } from '../i18n'

/** Rekening & Kantong dalam satu panel (sama seperti menu "Aset" di aplikasi). */
export function AssetsPanel({ full }: { full?: boolean }) {
  const { data, wealth, actions, notify } = useApp()
  const [tab, setTab] = useState(0)
  const [showArchived, setShowArchived] = useState(false)
  const [accModal, setAccModal] = useState<{ edit?: Account } | null>(null)
  const [pocketNew, setPocketNew] = useState(false)
  const [move, setMove] = useState<{ p: Pocket; dep: boolean } | null>(null)
  const accounts = data.accounts.filter((a) => showArchived || !a.isArchived)
  const archivedCount = data.accounts.filter((a) => a.isArchived).length
  const total = Math.max(1, wealth.total)

  return (
    <div>
      <Seg label={tr('Jenis aset')} value={tab} onChange={setTab} options={[{ v: 0, label: tr('Rekening ({n})', { n: data.accounts.filter((a) => !a.isArchived).length }) }, { v: 1, label: tr('Kantong ({n})', { n: data.pockets.length }) }]} />
      {tab === 0 ? (
        <>
          {accounts.map((a) => {
            const t = accountType(a.type)
            const b = wealth.balances.get(a.id) ?? 0
            return (
              <div className={'acc' + (a.isArchived ? ' off' : '')} key={a.id}>
                <div className="ai"><EmojiIcon emoji={a.icon || t.icon} color="var(--sky)" size={19} /></div>
                <div><b>{a.name}</b><small>{t.title}{a.isArchived ? ' · diarsipkan' : ''}</small></div>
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
          {full && archivedCount > 0 && <button className="btn quiet sm" onClick={() => setShowArchived(!showArchived)}>{showArchived ? tr('Sembunyikan arsip') : tr('Tampilkan arsip ({n})', { n: archivedCount })}</button>}
          <button className="btn ghost block more" onClick={() => setAccModal({})}><Icon name="add" size={17} />{tr('Tambah Rekening')}</button>
        </>
      ) : (
        <>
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
          <button className="btn ghost block more" onClick={() => setPocketNew(true)}><Icon name="add" size={17} />{tr('Kantong Baru')}</button>
        </>
      )}
      {accModal && <AccountModal edit={accModal.edit} onClose={() => setAccModal(null)} />}
      {pocketNew && <PocketModal onClose={() => setPocketNew(false)} />}
      {move && <PocketMoveModal pocket={move.p} initialDeposit={move.dep} onClose={() => setMove(null)} />}
    </div>
  )
}
