import type { Tx } from '../types'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { argbToHex, dateLabel, rp, timeLabel } from '../format'
import { kindOf } from '../export'
import { splitSubNote, subIcon } from '../ledger'

export function TxTable({ txs, compact }: { txs: Tx[]; compact?: boolean }) {
  const { data, categoryOf, openTx, confirmDelete } = useApp()
  const acc = new Map(data.accounts.map((a) => [a.id, a.name]))
  const pk = new Map(data.pockets.map((p) => [p.id, p.name]))
  const debtTx = new Set<number>()
  for (const d of data.debts) { if (d.linkedTxId != null) debtTx.add(d.linkedTxId); if (d.settleTxId != null) debtTx.add(d.settleTxId) }
  const pairs = new Map<string, Tx[]>()
  for (const t of data.txs) if (t.transferId) pairs.set(t.transferId, [...(pairs.get(t.transferId) ?? []), t])

  // Dua sisi transfer antar rekening ditampilkan sebagai satu baris
  const shown: Tx[] = []
  const seen = new Set<string>()
  for (const t of txs) {
    if (t.transferId) { if (seen.has(t.transferId)) continue; seen.add(t.transferId) }
    shown.push(t)
  }
  return (
    <div style={{ overflowX: 'auto' }}>
      <table>
        <thead>
          <tr><th>Transaksi</th><th className="hide-sm">Rekening</th><th className="hide-sm">Tanggal</th>{!compact && <th className="hide-sm">Kategori</th>}<th className="num">Nominal</th><th aria-label="Aksi" /></tr>
        </thead>
        <tbody>
          {shown.map((t) => {
            const c = categoryOf(t.categoryId)
            const hex = argbToHex(c.color)
            const kind = debtTx.has(t.id) ? 'Utang & Piutang' : kindOf(t)
            const { sub, rest } = t.isTransfer ? { sub: null, rest: t.note } : splitSubNote(t, data.subcategories)
            const catText = sub ? `${c.name} › ${sub.name}` : c.name
            let accountText = acc.get(t.accountId) ?? 'Rekening terhapus'
            if (t.transferId) {
              const pair = pairs.get(t.transferId) ?? []
              const from = pair.find((x) => x.type === 'OUT'), to = pair.find((x) => x.type === 'IN')
              accountText = `${acc.get(from?.accountId ?? -1) ?? '?'} → ${acc.get(to?.accountId ?? -1) ?? '?'}`
            } else if (t.pocketId != null) {
              accountText = t.type === 'OUT' ? `${accountText} → ${pk.get(t.pocketId) ?? 'Kantong'}` : `${pk.get(t.pocketId) ?? 'Kantong'} → ${accountText}`
            }
            const isMove = t.isTransfer
            const col = isMove ? 'var(--ink)' : t.type === 'IN' ? 'var(--mint)' : 'var(--coral)'
            const sign = isMove ? '' : t.type === 'IN' ? '+ ' : '- '
            const title = rest || (isMove ? kind : sub ? sub.name : c.name)
            return (
              <tr className="row" key={t.id}>
                <td>
                  <div className="cat">
                    <div className="ci" style={{ background: hex + '26' }}>{isMove ? <Icon name={t.pocketId != null ? 'savings' : 'swap'} color={hex} size={19} /> : <EmojiIcon emoji={sub ? subIcon(sub, categoryOf) : c.icon} color={hex} size={19} />}</div>
                    <div><b title={title}>{title}</b><small>{isMove ? kind : catText}{t.isRecurring ? ' · berulang' : ''}<span className="show-sm"> · {dateLabel(t.date)}</span></small></div>
                  </div>
                </td>
                <td className="hide-sm sub2">{accountText}</td>
                <td className="hide-sm sub2" style={{ whiteSpace: 'nowrap' }}>{dateLabel(t.date)}<div className="time">{timeLabel(t.date)}</div></td>
                {!compact && <td className="hide-sm"><span className="pill tone" style={{ ['--c' as string]: hex }}>{isMove ? kind : catText}</span></td>}
                <td className="amt" style={{ color: col }}>{sign}{rp(t.amount)}</td>
                <td className="rowact">
                  <button title={isMove ? 'Transfer/kantong tidak bisa diubah' : 'Ubah'} aria-label="Ubah transaksi" onClick={() => openTx({ edit: t })} style={isMove ? { opacity: 0.45 } : undefined}><Icon name="edit" size={17} /></button>
                  <button title="Hapus" aria-label="Hapus transaksi" onClick={() => confirmDelete(t)}><Icon name="trash" size={17} /></button>
                </td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}
