import type { Tx } from '../types'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { argbToHex, dateLabel, rp, timeLabel } from '../format'
import { kindOf } from '../export'

export function TxTable({ txs, compact }: { txs: Tx[]; compact?: boolean }) {
  const { data, categoryOf, openTx, confirmDelete } = useApp()
  const acc = new Map(data.accounts.map((a) => [a.id, a.name]))
  const pk = new Map(data.pockets.map((p) => [p.id, p.name]))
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
          <tr><th>Transaksi</th><th className="hide-sm">Rekening</th><th className="hide-sm">Tanggal</th>{!compact && <th className="hide-sm">Kategori</th>}<th style={{ textAlign: 'right' }}>Nominal</th><th /></tr>
        </thead>
        <tbody>
          {shown.map((t) => {
            const c = categoryOf(t.categoryId)
            const hex = argbToHex(c.color)
            const kind = kindOf(t)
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
            const title = t.note || (isMove ? kind : c.name)
            return (
              <tr className="row" key={t.id}>
                <td>
                  <div className="cat">
                    <div className="ci" style={{ background: hex + '26' }}>{isMove ? <Icon name={t.pocketId != null ? 'savings' : 'swap'} color={hex} size={19} /> : <EmojiIcon emoji={c.icon} color={hex} size={19} />}</div>
                    <div><b title={title}>{title}</b><small>{isMove ? kind : c.name}{t.isRecurring ? ' · berulang' : ''}<span className="show-sm"> · {dateLabel(t.date)}</span></small></div>
                  </div>
                </td>
                <td className="hide-sm" style={{ color: 'var(--dim)' }}>{accountText}</td>
                <td className="hide-sm" style={{ color: 'var(--dim)', whiteSpace: 'nowrap' }}>{dateLabel(t.date)}<div style={{ fontSize: 11 }}>{timeLabel(t.date)}</div></td>
                {!compact && <td className="hide-sm"><span className="pill" style={{ color: hex, background: hex + '1f' }}>{isMove ? kind : c.name}</span></td>}
                <td className="amt" style={{ color: col }}>{sign}{rp(t.amount)}</td>
                <td className="rowact">
                  {!isMove && <button title="Ubah" aria-label="Ubah transaksi" onClick={() => openTx({ edit: t })}><Icon name="edit" size={17} /></button>}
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
