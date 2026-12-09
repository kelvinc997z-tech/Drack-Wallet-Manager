import { useState } from 'react'
import type { Account } from '../types'
import { accountType } from '../types'
import { cardStats, splitThousands, typeAccent } from '../data/accountCards'
import { findBrand } from '../data/brands'
import { cardTemplate, skinBackground, skinFor, skinInk, variantsOf } from '../data/cardSkins'
import { AccountLogo } from './AccountLogo'
import { Icon } from '../icons'
import { useApp } from '../ctx'
import { rp } from '../format'
import { tr } from '../i18n'

const STRIP = 58
const CARD = 252

/** Angka rupiah dengan ribuan terakhir lebih tipis, mis. "Rp 48.750" + ".000". */
export function RpSplit({ v }: { v: number }) {
  const [h, t] = splitThousands(rp(v))
  return <span className="rpsplit">{h}<i>{t}</i></span>
}

function Spark({ pts }: { pts: number[] }) {
  const min = Math.min(...pts), max = Math.max(...pts), span = Math.max(1, max - min)
  const d = pts.map((v, i) => `${i ? 'L' : 'M'}${(i / (pts.length - 1)) * 100},${38 - ((v - min) / span) * 34}`).join(' ')
  return <svg className="spark" viewBox="0 0 100 40" preserveAspectRatio="none" role="img" aria-label={tr('Grafik saldo 30 hari')}><path d={d} fill="none" stroke="currentColor" strokeWidth="2" vectorEffect="non-scaling-stroke" strokeLinecap="round" strokeLinejoin="round" /></svg>
}

/**
 * Rekening sebagai tumpukan kartu (gaya dompet): kartu lain hanya terlihat strip atasnya, kartu terpilih terbuka
 * penuh di depan. Ketuk strip → kartu naik ke depan (transisi pegas; dimatikan oleh prefers-reduced-motion).
 */
export function AccountStack({ accounts, onEdit, onArchive }: { accounts: Account[]; onEdit?: (a: Account) => void; onArchive?: (a: Account) => void }) {
  const { data, wealth, openTx, setSearch, setView } = useApp()
  const [sel, setSel] = useState<number | null>(null)
  if (!accounts.length) return null
  const selected = accounts.some((a) => a.id === sel) ? sel! : accounts[accounts.length - 1].id
  const others = accounts.filter((a) => a.id !== selected)
  const now = Date.now()
  return (
    <div className="astack" style={{ height: STRIP * others.length + CARD }}>
      {accounts.map((a) => {
        const open = a.id === selected
        const slot = open ? others.length : others.findIndex((o) => o.id === a.id)
        const bal = wealth.balances.get(a.id) ?? 0
        const st = open ? cardStats(a.id, bal, data.txs, now) : null
        const variantId = cardTemplate(a.id)
        const skin = skinFor(a.icon, variantId)
        const ink = skin ? skinInk(skin) : undefined
        const tplName = variantsOf(findBrand(a.icon)?.key).find((v) => v.id === variantId)?.name
        const skinStyle = skin ? { background: skinBackground(skin), color: ink, '--accent-ink': ink, '--accent-card': skin.colors[1] } : {}
        return (
          <div key={a.id} className={'acard' + (open ? ' open' : '') + (skin ? ' skinned' : '')} style={{ transform: `translateY(${STRIP * slot}px)`, zIndex: open ? 100 : slot, '--acc': typeAccent(a.type), ...skinStyle } as unknown as React.CSSProperties}>
            {open ? (
              <div className="acard-top">
                <span className="acard-logo"><AccountLogo icon={a.icon} type={a.type} size={findBrand(a.icon) ? 30 : 17} color="currentColor" /></span>
                <div className="acard-name"><b>{a.name}</b><small>{tplName ?? tr(accountType(a.type).title)}</small></div>
                {onEdit && <button className="acard-ic" onClick={() => onEdit(a)} aria-label={tr('Ubah') + ' ' + a.name} title={tr('Ubah')}><Icon name="edit" size={16} /></button>}
                {onArchive && <button className="acard-ic" onClick={() => onArchive(a)} aria-label={tr('Arsipkan ') + a.name} title={tr('Arsipkan')}><Icon name="lock" size={16} /></button>}
              </div>
            ) : (
              <button className="acard-top acard-strip" onClick={() => setSel(a.id)} aria-label={tr('Buka kartu') + ' ' + a.name}>
                <span className="acard-logo"><AccountLogo icon={a.icon} type={a.type} size={findBrand(a.icon) ? 30 : 17} color="currentColor" /></span>
                <div className="acard-name"><b>{a.name}</b></div>
                <b className="acard-bal">{rp(bal)}</b>
              </button>
            )}
            {open && st && (
              <div className="acard-body">
                <small>{tr('Saldo')}</small>
                <div className="acard-big"><RpSplit v={bal} /></div>
                <small>{tr('Keluar minggu ini {v}', { v: rp(st.weekOut) })}</small>
                <div className="acard-spark">{st.spark.length >= 2 && <Spark pts={st.spark} />}</div>
                <div className="acard-acts">
                  <button className="acard-pill fill" onClick={() => openTx({ type: 'OUT', accountId: a.id })}>+ {tr('Catat')}</button>
                  <button className="acard-pill" onClick={() => openTx({ type: 'TF', accountId: a.id })}>{tr('Transfer')}</button>
                  <button className="acard-go" onClick={() => { setSearch(a.name); setView('list') }} aria-label={tr('Riwayat {name}', { name: a.name })} title={tr('Riwayat transaksi')}><Icon name="ne" size={18} /></button>
                </div>
              </div>
            )}
          </div>
        )
      })}
    </div>
  )
}
