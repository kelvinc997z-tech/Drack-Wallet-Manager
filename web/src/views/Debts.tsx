import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon, TxIcon } from '../icons'
import { Empty, Modal, Seg } from '../components/ui'
import { dateLabel, formatAmountInput, fromDateTimeInput, parseAmount, rp, timeLabel, toDateInput, toTimeInput } from '../format'
import { debtLabel } from '../ledger'
import type { Debt, DebtType } from '../types'

type F = 'all' | 'debt' | 'lend' | 'settled'

const startOfToday = () => new Date().setHours(0, 0, 0, 0)

export function Debts() {
  const { data, actions, notify } = useApp()
  const [f, setF] = useState<F>('all')
  const [form, setForm] = useState<{ edit?: Debt; type?: DebtType } | null>(null)
  const [del, setDel] = useState<Debt | null>(null)
  const accName = useMemo(() => new Map(data.accounts.map((a) => [a.id, a.name])), [data.accounts])

  const active = data.debts.filter((d) => !d.isSettled)
  const totalDebt = active.filter((d) => d.type === 'DEBT').reduce((s, d) => s + d.amount, 0)
  const totalLend = active.filter((d) => d.type === 'LEND').reduce((s, d) => s + d.amount, 0)
  const countDebt = active.filter((d) => d.type === 'DEBT').length
  const countLend = active.length - countDebt

  const list = useMemo(() => data.debts
    .filter((d) => f === 'all' || (f === 'settled' ? d.isSettled : !d.isSettled && d.type === (f === 'debt' ? 'DEBT' : 'LEND')))
    // Belum lunas dulu, lalu terbaru
    .sort((a, b) => Number(a.isSettled) - Number(b.isSettled) || b.date - a.date || b.id - a.id), [data.debts, f])

  const toggleSettled = (d: Debt) => {
    const r = actions.setDebtSettled(d, !d.isSettled)
    if (!r.ok) { notify(r.message, 'err'); return }
    notify(d.isSettled ? `${debtLabel(d)} ${d.personName} dibuka kembali` : `${debtLabel(d)} ${d.personName} ditandai lunas`, 'ok', { label: 'Urungkan', run: () => actions.setDebtSettled(d, d.isSettled) })
  }
  const doDelete = () => {
    if (!del) return
    const snap = actions.deleteDebt(del)
    setDel(null)
    notify(`${debtLabel(del)} dihapus`, 'info', { label: 'Urungkan', run: () => actions.restoreDebt(snap) })
  }

  return (
    <>
      <div className="title-row">
        <div><h1>Utang &amp; Piutang</h1><div className="sub">Catat pinjaman ke dan dari orang lain · tersinkron dengan HP</div></div>
        <div style={{ display: 'flex', gap: 10 }}>
          <button className="btn ghost" onClick={() => setForm({ type: 'LEND' })}><TxIcon kind="out" size={18} color="currentColor" />Piutang</button>
          <button className="btn primary" onClick={() => setForm({ type: 'DEBT' })}><Icon name="add" color="#fff" />Catat Utang</button>
        </div>
      </div>
      <div className="grid">
        <div className="c12 stats debt-stats">
          <div className="card stat"><div className="hd" style={{ margin: 0 }}><div className="ico" style={{ background: 'rgba(255,155,155,.14)' }}><TxIcon kind="in" size={18} color="var(--coral)" /></div><span className="muted">Utang aktif</span></div>
            <div className="v" style={{ color: 'var(--coral)' }} data-testid="debt-total">{rp(totalDebt)}</div><div className="d muted">{countDebt ? `${countDebt} belum lunas · harus dibayar` : 'Tidak ada utang'}</div></div>
          <div className="card stat"><div className="hd" style={{ margin: 0 }}><div className="ico" style={{ background: 'rgba(91,230,168,.14)' }}><TxIcon kind="out" size={18} color="var(--mint)" /></div><span className="muted">Piutang aktif</span></div>
            <div className="v" style={{ color: 'var(--mint)' }} data-testid="lend-total">{rp(totalLend)}</div><div className="d muted">{countLend ? `${countLend} belum lunas · akan diterima` : 'Tidak ada piutang'}</div></div>
          <div className="card stat"><div className="hd" style={{ margin: 0 }}><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="swap" color="var(--sky)" /></div><span className="muted">Posisi bersih</span></div>
            <div className="v" style={{ color: totalLend - totalDebt >= 0 ? 'var(--mint)' : 'var(--coral)' }}>{rp(totalLend - totalDebt)}</div><div className="d muted">Piutang − utang</div></div>
        </div>
        <div className="card c12">
          <div className="hd">
            <div className="filters" role="tablist" aria-label="Filter utang & piutang">
              {(['all', 'debt', 'lend', 'settled'] as F[]).map((k) => <button key={k} role="tab" aria-selected={f === k} className={'fchip' + (f === k ? ' on' : '')} onClick={() => setF(k)}>{{ all: 'Semua', debt: 'Utang', lend: 'Piutang', settled: 'Lunas' }[k]}</button>)}
            </div>
          </div>
          {list.length ? (
            <div style={{ overflowX: 'auto' }}>
              <table>
                <thead><tr><th>Nama</th><th className="hide-sm">Rekening</th><th className="hide-sm">Tanggal</th><th className="num">Jumlah</th><th className="hide-sm">Status</th><th aria-label="Aksi" /></tr></thead>
                <tbody>
                  {list.map((d) => {
                    const lend = d.type === 'LEND'
                    const col = d.isSettled ? 'var(--dim)' : lend ? 'var(--mint)' : 'var(--coral)'
                    const overdue = !d.isSettled && d.dueDate != null && d.dueDate < startOfToday()
                    const status = d.isSettled ? 'Lunas' : overdue ? 'Lewat jatuh tempo' : 'Belum lunas'
                    const statusColor = d.isSettled ? '#5BE6A8' : overdue ? '#FF9B9B' : '#FFD166'
                    return (
                      <tr className="row" key={d.id}>
                        <td>
                          <div className="cat">
                            <div className="ci" style={{ background: lend ? 'rgba(91,230,168,.14)' : 'rgba(255,155,155,.14)' }}><TxIcon kind={lend ? 'out' : 'in'} size={19} color={lend ? 'var(--mint)' : 'var(--coral)'} /></div>
                            <div><b title={d.personName}>{d.personName}</b>
                              <small>{lend ? 'Piutang · saya meminjamkan' : 'Utang · saya meminjam'}{d.note ? ' · ' + d.note : ''}<span className="show-sm"> · {dateLabel(d.date)} · {status}</span></small></div>
                          </div>
                        </td>
                        <td className="hide-sm sub2">{d.accountId != null ? accName.get(d.accountId) ?? 'Rekening terhapus' : '—'}{d.recordToBalance && <div className="time">Dicatat ke saldo</div>}</td>
                        <td className="hide-sm sub2" style={{ whiteSpace: 'nowrap' }}>{dateLabel(d.date)}<div className="time">{timeLabel(d.date)}{d.dueDate != null && <> · tempo {dateLabel(d.dueDate)}</>}</div></td>
                        <td className="amt" style={{ color: col, textDecoration: d.isSettled ? 'line-through' : undefined }}>{rp(d.amount)}</td>
                        <td className="hide-sm"><span className="pill tone" style={{ ['--c' as string]: statusColor }}>{status}</span>{d.isSettled && d.settledAt != null && <div className="time">{dateLabel(d.settledAt)}</div>}</td>
                        <td className="rowact">
                          <button title={d.isSettled ? 'Tandai belum lunas' : 'Tandai lunas'} aria-label={d.isSettled ? 'Tandai belum lunas' : 'Tandai lunas'} onClick={() => toggleSettled(d)}>
                            {d.isSettled ? <Icon name="swap" size={17} /> : <svg width={17} height={17} viewBox="0 0 24 24" aria-hidden="true"><path fill="none" stroke="currentColor" strokeWidth={2.4} strokeLinecap="round" strokeLinejoin="round" d="M5 12.5l4.2 4.2L19 7" /></svg>}
                          </button>
                          <button title="Ubah" aria-label="Ubah utang/piutang" onClick={() => setForm({ edit: d })}><Icon name="edit" size={17} /></button>
                          <button title="Hapus" aria-label="Hapus utang/piutang" onClick={() => setDel(d)}><Icon name="trash" size={17} /></button>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          ) : (
            <Empty icon="cash" title={f === 'settled' ? 'Belum ada yang lunas' : 'Belum ada catatan'} text="Catat uang yang Anda pinjam atau pinjamkan agar tidak lupa.">
              <button className="btn primary" onClick={() => setForm({ type: f === 'lend' ? 'LEND' : 'DEBT' })}><Icon name="add" color="#fff" />Catat</button>
            </Empty>
          )}
        </div>
      </div>
      {form && <DebtModal edit={form.edit} initialType={form.type} onClose={() => setForm(null)} />}
      {del && (
        <Modal title={`Hapus ${debtLabel(del).toLowerCase()}?`} small onClose={() => setDel(null)}>
          <div className="muted" style={{ marginTop: 8, fontSize: 13, lineHeight: 1.6 }}>
            {del.personName} · {rp(del.amount)}
            {(del.linkedTxId != null || del.settleTxId != null) && <><br />Transaksi saldo yang terkait juga ikut terhapus.</>}<br />Penghapusan juga berlaku di aplikasi HP.
          </div>
          <div className="mfoot"><button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={() => setDel(null)}>Batal</button><button className="btn danger" style={{ flex: 1, justifyContent: 'center' }} onClick={doDelete}>Hapus</button></div>
        </Modal>
      )}
    </>
  )
}

function DebtModal({ edit, initialType, onClose }: { edit?: Debt; initialType?: DebtType; onClose: () => void }) {
  const { data, actions, notify, wealth } = useApp()
  const accounts = data.accounts.filter((a) => !a.isArchived || a.id === edit?.accountId)
  const [type, setType] = useState<DebtType>(edit?.type ?? initialType ?? 'DEBT')
  const [name, setName] = useState(edit?.personName ?? '')
  const [amount, setAmount] = useState(edit ? formatAmountInput(String(edit.amount)) : '')
  const [acc, setAcc] = useState<number>(edit ? edit.accountId ?? 0 : accounts[0]?.id ?? 0)
  const [record, setRecord] = useState(edit?.recordToBalance ?? false)
  const [date, setDate] = useState(toDateInput(edit?.date ?? Date.now()))
  const [time, setTime] = useState(toTimeInput(edit?.date ?? Date.now()))
  const [due, setDue] = useState(edit?.dueDate != null ? toDateInput(edit.dueDate) : '')
  const [note, setNote] = useState(edit?.note ?? '')
  const [error, setError] = useState('')
  const lend = type === 'LEND'

  const save = () => {
    if (!date) { setError('Tanggal wajib diisi'); return }
    const accountId = acc ? acc : null
    const input = {
      type, personName: name, amount: parseAmount(amount), accountId, date: fromDateTimeInput(date, time),
      dueDate: due ? fromDateTimeInput(due, '00:00') : null, note, recordToBalance: record && accountId != null,
    }
    const r = edit ? actions.updateDebt(edit, input) : actions.addDebt(input)
    if (!r.ok) { setError(r.message); return }
    notify(edit ? 'Catatan diperbarui' : `${lend ? 'Piutang' : 'Utang'} tersimpan`, 'ok')
    onClose()
  }

  return (
    <Modal title={edit ? 'Ubah Utang/Piutang' : lend ? 'Catat Piutang' : 'Catat Utang'} sub="Tersimpan ke akun Anda dan langsung muncul di HP." onClose={onClose}>
      <div style={{ marginTop: 16 }}>
        <Seg value={type} onChange={(v) => { setType(v); setError('') }} options={[{ v: 'DEBT', label: 'Utang (saya meminjam)' }, { v: 'LEND', label: 'Piutang (saya meminjamkan)' }]} />
      </div>
      <div className="field"><label htmlFor="dn">Nama</label><input id="dn" autoFocus maxLength={100} placeholder={lend ? 'Dipinjamkan ke siapa?' : 'Pinjam dari siapa?'} value={name} onChange={(e) => setName(e.target.value)} /></div>
      <div className="field"><label htmlFor="da">Jumlah</label>
        <input id="da" className="bigamt" inputMode="numeric" placeholder="Rp 0" value={amount ? 'Rp ' + amount : ''} onChange={(e) => setAmount(formatAmountInput(e.target.value))} />
      </div>
      <div className="field"><label htmlFor="dacc">Rekening</label>
        <select id="dacc" value={acc} onChange={(e) => { const v = Number(e.target.value); setAcc(v); if (!v) setRecord(false) }}>
          <option value={0}>Tanpa rekening</option>
          {accounts.map((a) => <option key={a.id} value={a.id}>{a.name} · {rp(wealth.balances.get(a.id) ?? 0)}</option>)}
        </select>
      </div>
      <label className="checkrow" style={{ opacity: acc ? 1 : 0.5 }}>
        <input type="checkbox" checked={record && !!acc} disabled={!acc} onChange={(e) => setRecord(e.target.checked)} />
        <span><b>Catat ke saldo rekening</b><small>{lend ? 'Saldo berkurang saat dipinjamkan dan bertambah saat dilunasi.' : 'Saldo bertambah saat menerima pinjaman dan berkurang saat dilunasi.'} Tidak dihitung sebagai pemasukan/pengeluaran.</small></span>
      </label>
      <div className="row2">
        <div className="field"><label htmlFor="dd">Tanggal</label><input id="dd" type="date" value={date} onChange={(e) => setDate(e.target.value)} /></div>
        <div className="field"><label htmlFor="dt">Jam</label><input id="dt" type="time" value={time} onChange={(e) => setTime(e.target.value)} /></div>
      </div>
      <div className="field"><label htmlFor="ddue">Jatuh tempo <span style={{ fontWeight: 500 }}>(opsional)</span></label>
        <div style={{ display: 'flex', gap: 8 }}>
          <input id="ddue" type="date" value={due} min={date || undefined} onChange={(e) => setDue(e.target.value)} />
          {due && <button type="button" className="btn ghost" onClick={() => setDue('')}>Hapus</button>}
        </div>
      </div>
      <div className="field"><label htmlFor="dnote">Catatan</label><input id="dnote" maxLength={500} placeholder="mis. Untuk bayar kos" value={note} onChange={(e) => setNote(e.target.value)} /></div>
      {edit?.isSettled && <div className="hint" style={{ marginTop: 10, fontSize: 12, color: 'var(--dim)' }}>Sudah lunas{edit.settledAt != null ? ' sejak ' + dateLabel(edit.settledAt) : ''}. Status lunas diubah dari daftar.</div>}
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={onClose}>Batal</button>
        <button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={save}>Simpan</button>
      </div>
    </Modal>
  )
}
