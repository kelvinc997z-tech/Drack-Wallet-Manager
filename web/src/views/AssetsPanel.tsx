import { useState } from 'react'
import type { Account, Pocket } from '../types'
import { accountType } from '../types'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { argbToHex, rp } from '../format'
import { Seg } from '../components/ui'
import { AccountModal, PocketModal, PocketMoveModal } from '../components/AssetModals'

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
      <Seg value={tab} onChange={setTab} options={[{ v: 0, label: `Rekening (${data.accounts.filter((a) => !a.isArchived).length})` }, { v: 1, label: `Kantong (${data.pockets.length})` }]} />
      {tab === 0 ? (
        <>
          {accounts.map((a) => {
            const t = accountType(a.type)
            const b = wealth.balances.get(a.id) ?? 0
            return (
              <div className="acc" key={a.id} style={{ opacity: a.isArchived ? 0.55 : 1 }}>
                <div className="ai"><EmojiIcon emoji={a.icon || t.icon} color="var(--sky)" size={19} /></div>
                <div><b>{a.name}</b><small>{t.title}{a.isArchived ? ' · diarsipkan' : ''}</small></div>
                <div className="r" style={{ color: b < 0 ? 'var(--coral)' : undefined }}>{rp(b)}<div className="muted" style={{ fontSize: 11, fontWeight: 500 }}>{Math.max(0, Math.round((b / total) * 100))}% aset</div></div>
                {full && (
                  <div className="rowact" style={{ marginLeft: 4 }}>
                    <button title="Ubah" aria-label={'Ubah ' + a.name} onClick={() => setAccModal({ edit: a })}><Icon name="edit" size={17} /></button>
                    <button title={a.isArchived ? 'Pulihkan' : 'Arsipkan'} aria-label={(a.isArchived ? 'Pulihkan ' : 'Arsipkan ') + a.name} onClick={() => {
                      const r = actions.setAccountArchived(a, !a.isArchived)
                      notify(r.ok ? (a.isArchived ? 'Rekening dipulihkan' : 'Rekening diarsipkan') : r.message, r.ok ? 'ok' : 'err')
                    }}><Icon name={a.isArchived ? 'visibility' : 'lock'} size={17} /></button>
                  </div>
                )}
              </div>
            )
          })}
          {full && archivedCount > 0 && <button className="fchip" style={{ marginTop: 6 }} onClick={() => setShowArchived(!showArchived)}>{showArchived ? 'Sembunyikan arsip' : `Tampilkan arsip (${archivedCount})`}</button>}
          <button className="btn ghost block" style={{ marginTop: 8 }} onClick={() => setAccModal({})}><Icon name="add" color="var(--sky)" size={17} />Tambah Rekening</button>
        </>
      ) : (
        <>
          {data.pockets.map((p) => {
            const b = wealth.pocketBalances.get(p.id) ?? 0
            const hex = argbToHex(p.color)
            const pct = p.goal > 0 ? Math.min(100, (b / p.goal) * 100) : 0
            return (
              <div className="acc" key={p.id} style={{ flexWrap: 'wrap' }}>
                <div className="ai" style={{ background: hex + '22' }}>{p.icon ? <EmojiIcon emoji={p.icon} color={hex} size={19} /> : <Icon name="savings" color={hex} size={19} />}</div>
                <div><b>{p.name}</b><small>{p.goal > 0 ? 'Target ' + rp(p.goal) : 'Tanpa target'}</small></div>
                <div className="r">{rp(b)}{p.goal > 0 && <div style={{ fontSize: 11, color: hex }}>{Math.round(pct)}%</div>}</div>
                {p.goal > 0 && <div className="bar" style={{ width: '100%', margin: '6px 0 2px' }}><i style={{ width: pct + '%', background: hex }} /></div>}
                <div style={{ display: 'flex', gap: 8, width: '100%', marginTop: 6 }}>
                  <button className="btn ghost sm" style={{ flex: 1, justifyContent: 'center' }} onClick={() => setMove({ p, dep: true })}><Icon name="ne" size={15} />Setor</button>
                  <button className="btn ghost sm" style={{ flex: 1, justifyContent: 'center' }} onClick={() => setMove({ p, dep: false })} disabled={b <= 0}><Icon name="sw" size={15} />Tarik</button>
                </div>
              </div>
            )
          })}
          {!data.pockets.length && <div className="muted" style={{ textAlign: 'center', padding: 16 }}>Belum ada kantong.</div>}
          <button className="btn ghost block" style={{ marginTop: 8 }} onClick={() => setPocketNew(true)}><Icon name="add" color="var(--sky)" size={17} />Kantong Baru</button>
        </>
      )}
      {accModal && <AccountModal edit={accModal.edit} onClose={() => setAccModal(null)} />}
      {pocketNew && <PocketModal onClose={() => setPocketNew(false)} />}
      {move && <PocketMoveModal pocket={move.p} initialDeposit={move.dep} onClose={() => setMove(null)} />}
    </div>
  )
}
