import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon, TxIcon } from '../icons'
import { CardHead, Confirm, Empty, Modal, PageHead, Seg, Stat } from '../components/ui'
import { dateLabel, formatAmountInput, fromDateTimeInput, parseAmount, rp, timeLabel, toDateInput, toTimeInput } from '../format'
import { debtEntryLabel, debtLabel, debtOutstanding, debtPaid, debtRemaining, debtTotal, entriesOf } from '../ledger'
import type { Account, Debt, DebtEntry, DebtEntryKind, DebtType } from '../types'

type F = 'all' | 'debt' | 'lend' | 'settled'

const startOfToday = () => new Date().setHours(0, 0, 0, 0)

const Check = ({ size = 17 }: { size?: number }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" aria-hidden="true"><path fill="none" stroke="currentColor" strokeWidth={2.4} strokeLinecap="round" strokeLinejoin="round" d="M5 12.5l4.2 4.2L19 7" /></svg>
)

/** Pilihan rekening dengan saldo saat ini, mis. "BCA · Rp 2.500.000". */
function AccountOptions({ accounts }: { accounts: Account[] }) {
  const { wealth } = useApp()
  return <>{accounts.map((a) => <option key={a.id} value={a.id}>{a.name} · {rp(wealth.balances.get(a.id) ?? 0)}</option>)}</>
}

export function Debts() {
  const { data, actions, notify } = useApp()
  const [f, setF] = useState<F>('all')
  const [form, setForm] = useState<{ edit?: Debt; type?: DebtType } | null>(null)
  const [entryForm, setEntryForm] = useState<{ debt: Debt; kind: DebtEntryKind } | null>(null)
  const [del, setDel] = useState<Debt | null>(null)
  const [delEntry, setDelEntry] = useState<DebtEntry | null>(null)
  const accName = useMemo(() => new Map(data.accounts.map((a) => [a.id, a.name])), [data.accounts])
  const entries = data.debtEntries

  const active = data.debts.filter((d) => !d.isSettled)
  const totalDebt = active.filter((d) => d.type === 'DEBT').reduce((s, d) => s + debtRemaining(d, entries), 0)
  const totalLend = active.filter((d) => d.type === 'LEND').reduce((s, d) => s + debtRemaining(d, entries), 0)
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
  const doDeleteEntry = () => {
    if (!delEntry) return
    const snap = actions.deleteDebtEntry(delEntry)
    setDelEntry(null)
    notify('Riwayat dihapus', 'info', { label: 'Urungkan', run: () => actions.restoreDebtEntry(snap) })
  }
  const delEntryDebt = delEntry ? data.debts.find((d) => d.id === delEntry.debtId) : undefined
  const delEntries = del ? entriesOf(del.id, entries) : []

  return (
    <>
      <PageHead title={<>Utang &amp; Piutang</>} sub="Catat pinjaman ke dan dari orang lain · tersinkron dengan HP">
        <button className="btn ghost" onClick={() => setForm({ type: 'LEND' })}><TxIcon kind="out" size={18} color="currentColor" />Piutang</button>
        <button className="btn primary" onClick={() => setForm({ type: 'DEBT' })}><Icon name="add" />Catat Utang</button>
      </PageHead>
      <div className="grid">
        <div className="c12 stats three">
          <Stat tone="coral" icon={<TxIcon kind="in" size={18} color="currentColor" />} label="Utang aktif" value={rp(totalDebt)} valueClass="neg" testId="debt-total"
            hint={countDebt ? `${countDebt} belum lunas · sisa yang harus dibayar` : 'Tidak ada utang'} />
          <Stat tone="mint" icon={<TxIcon kind="out" size={18} color="currentColor" />} label="Piutang aktif" value={rp(totalLend)} valueClass="pos" testId="lend-total"
            hint={countLend ? `${countLend} belum lunas · sisa yang akan diterima` : 'Tidak ada piutang'} />
          <Stat tone="sky" icon={<Icon name="swap" />} label="Posisi bersih" value={rp(totalLend - totalDebt)} valueClass={totalLend - totalDebt >= 0 ? 'pos' : 'neg'} hint="Piutang − utang" />
        </div>
        <div className="card c12">
          <CardHead icon={<Icon name="cash" />} title="Daftar catatan" sub="Bayar sebagian, tambah pokok, atau tandai lunas">
            <div className="filters" role="tablist" aria-label="Filter utang & piutang">
              {(['all', 'debt', 'lend', 'settled'] as F[]).map((k) => <button key={k} role="tab" aria-selected={f === k} className={'fchip' + (f === k ? ' on' : '')} onClick={() => setF(k)}>{{ all: 'Semua', debt: 'Utang', lend: 'Piutang', settled: 'Lunas' }[k]}</button>)}
            </div>
          </CardHead>
          {list.length ? (
            <div className="debts">
              {list.map((d) => {
                const lend = d.type === 'LEND'
                const total = debtTotal(d, entries), paid = debtPaid(d, entries), rest = debtRemaining(d, entries)
                const pct = total > 0 ? Math.min(100, d.isSettled ? 100 : (paid / total) * 100) : 0
                const overdue = !d.isSettled && d.dueDate != null && d.dueDate < startOfToday()
                const status = d.isSettled ? 'Lunas' : overdue ? 'Lewat jatuh tempo' : 'Belum lunas'
                const statusColor = d.isSettled ? '#5BE6A8' : overdue ? '#FF9B9B' : '#FFD166'
                const hist = entriesOf(d.id, entries)
                return (
                  <article className={'debt' + (d.isSettled ? ' settled' : '')} key={d.id} data-testid={'debt-' + d.id}>
                    <div className="debt-top">
                      <div className={'tile ' + (lend ? 'mint' : 'coral')}><TxIcon kind={lend ? 'out' : 'in'} size={19} color="currentColor" /></div>
                      <div className="row-main">
                        <b title={d.personName}>{d.personName}</b>
                        <small>{lend ? 'Piutang · saya meminjamkan' : 'Utang · saya meminjam'}{d.note ? ' · ' + d.note : ''}</small>
                      </div>
                      <span className="pill tone strong" style={{ ['--c' as string]: statusColor }}>{status}</span>
                    </div>
                    <div className="mstats">
                      <div><small>Total</small><b>{rp(total)}</b></div>
                      <div><small>Sudah dibayar</small><b className="pos">{rp(paid)}</b></div>
                      <div><small>Sisa</small><b className={d.isSettled ? 'dimtext' : lend ? 'pos' : 'neg'} data-testid="debt-remaining">{rp(rest)}</b></div>
                    </div>
                    <div className="bar" role="progressbar" aria-label="Progres pembayaran" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(pct)}><i style={{ width: pct + '%', background: d.isSettled ? '#5BE6A8' : lend ? 'linear-gradient(90deg,#2DD4BF,#5BE6A8)' : 'linear-gradient(90deg,#FFD166,#FF9B9B)' }} /></div>
                    <div className="debt-meta">
                      <span>{d.accountId != null ? accName.get(d.accountId) ?? 'Rekening terhapus' : 'Tanpa rekening'}{d.recordToBalance ? ' · dicatat ke saldo' : ''}</span>
                      <span>{dateLabel(d.date)} {timeLabel(d.date)}</span>
                      {d.dueDate != null && <span className={overdue ? 'neg' : undefined}>Jatuh tempo {dateLabel(d.dueDate)}</span>}
                      {d.isSettled && d.settledAt != null && <span>Lunas {dateLabel(d.settledAt)}</span>}
                    </div>
                    <div className="debt-acts">
                      {!d.isSettled && <>
                        <button className="btn primary sm" onClick={() => setEntryForm({ debt: d, kind: 'PAY' })}><Icon name="cash" size={16} />{lend ? 'Terima pembayaran' : 'Bayar'}</button>
                        <button className="btn ghost sm" onClick={() => setEntryForm({ debt: d, kind: 'ADD' })}><Icon name="add" size={16} />{lend ? 'Tambah piutang' : 'Tambah utang'}</button>
                      </>}
                      <button className="btn ghost sm" onClick={() => toggleSettled(d)}>{d.isSettled ? <><Icon name="swap" size={16} />Batalkan lunas</> : <><Check size={16} />Tandai lunas</>}</button>
                      <div className="rowact">
                        <button title="Ubah" aria-label={'Ubah ' + debtLabel(d).toLowerCase() + ' ' + d.personName} onClick={() => setForm({ edit: d })}><Icon name="edit" size={17} /></button>
                        <button title="Hapus" aria-label={'Hapus ' + debtLabel(d).toLowerCase() + ' ' + d.personName} onClick={() => setDel(d)}><Icon name="trash" size={17} /></button>
                      </div>
                    </div>
                    {hist.length > 0 && (
                      <div className="entries" aria-label={'Riwayat ' + d.personName}>
                        <h4 className="sec-title">Riwayat ({hist.length})</h4>
                        {hist.map((e) => {
                          const pay = e.kind === 'PAY'
                          return (
                            <div className="entry" key={e.id} data-testid="debt-entry">
                              <div className={'tile ' + (pay ? 'mint' : 'amber')}>{pay ? <Check size={15} /> : <Icon name="add" size={16} />}</div>
                              <div className="row-main">
                                <b>{debtEntryLabel(d.type, e.kind)}</b>
                                <small>{dateLabel(e.date)} {timeLabel(e.date)} · {e.accountId != null ? accName.get(e.accountId) ?? 'Rekening terhapus' : 'Tanpa rekening'}{e.txId != null ? ' · dicatat ke saldo' : ''}{e.note ? ' · ' + e.note : ''}</small>
                              </div>
                              <span className={'amt ' + (pay ? 'pos' : 'neg')}>{pay ? '− ' : '+ '}{rp(e.amount)}</span>
                              <div className="rowact"><button title="Hapus riwayat" aria-label={`Hapus ${debtEntryLabel(d.type, e.kind).toLowerCase()} ${rp(e.amount)}`} onClick={() => setDelEntry(e)}><Icon name="trash" size={17} /></button></div>
                            </div>
                          )
                        })}
                      </div>
                    )}
                  </article>
                )
              })}
            </div>
          ) : (
            <Empty icon="cash" title={f === 'settled' ? 'Belum ada yang lunas' : 'Belum ada catatan'} text="Catat uang yang Anda pinjam atau pinjamkan agar tidak lupa.">
              <button className="btn primary" onClick={() => setForm({ type: f === 'lend' ? 'LEND' : 'DEBT' })}><Icon name="add" />Catat</button>
            </Empty>
          )}
        </div>
      </div>
      {form && <DebtModal edit={form.edit} initialType={form.type} onClose={() => setForm(null)} />}
      {entryForm && <EntryModal debt={entryForm.debt} kind={entryForm.kind} onClose={() => setEntryForm(null)} />}
      {del && (
        <Confirm title={`Hapus ${debtLabel(del).toLowerCase()}?`} onClose={() => setDel(null)} onConfirm={doDelete}>
          {del.personName} · {rp(debtTotal(del, entries))}
          {delEntries.length > 0 && <><br />Riwayat pembayaran/penambahan ({delEntries.length}) ikut terhapus.</>}
          {(del.linkedTxId != null || del.settleTxId != null || delEntries.some((e) => e.txId != null)) && <><br />Transaksi saldo yang terkait juga ikut terhapus.</>}<br />Penghapusan juga berlaku di aplikasi HP.
        </Confirm>
      )}
      {delEntry && (
        <Confirm title="Hapus riwayat?" onClose={() => setDelEntry(null)} onConfirm={doDeleteEntry}>
          {delEntryDebt ? `${debtEntryLabel(delEntryDebt.type, delEntry.kind)} · ${delEntryDebt.personName}` : 'Riwayat'} · {rp(delEntry.amount)} · {dateLabel(delEntry.date)}
          {delEntry.txId != null && <><br />Transaksi saldo yang terkait juga ikut terhapus.</>}<br />Penghapusan juga berlaku di aplikasi HP.
        </Confirm>
      )}
    </>
  )
}

/** Bayar sebagian / terima pembayaran (PAY) atau tambah pokok (ADD). */
function EntryModal({ debt, kind, onClose }: { debt: Debt; kind: DebtEntryKind; onClose: () => void }) {
  const { data, actions, notify } = useApp()
  const d = data.debts.find((x) => x.id === debt.id) ?? debt
  const accounts = data.accounts.filter((a) => !a.isArchived)
  const rest = debtOutstanding(d, data.debtEntries)
  const lend = d.type === 'LEND'
  const pay = kind === 'PAY'
  const label = debtEntryLabel(d.type, kind)
  const [amount, setAmount] = useState(pay ? formatAmountInput(String(rest)) : '')
  const [acc, setAcc] = useState<number>(accounts.some((a) => a.id === d.accountId) ? d.accountId! : accounts[0]?.id ?? 0)
  const [date, setDate] = useState(toDateInput(Date.now()))
  const [time, setTime] = useState(toTimeInput(Date.now()))
  const [note, setNote] = useState('')
  const [error, setError] = useState('')

  const save = () => {
    const n = parseAmount(amount)
    if (!n) { setError('Isi nominal'); return }
    if (pay && n > rest) { setError(`Nominal melebihi sisa (${rp(rest)})`); return }
    if (!date) { setError('Tanggal wajib diisi'); return }
    const r = actions.addDebtEntry(d, { kind, amount: n, accountId: acc ? acc : null, date: fromDateTimeInput(date, time), note })
    if (!r.ok) { setError(r.message); return }
    notify(pay ? (n >= rest ? `${debtLabel(d)} ${d.personName} lunas` : `${label} ${rp(n)} tersimpan`) : `${label} ${rp(n)} tersimpan`, 'ok')
    onClose()
  }

  const direction = pay ? (lend ? 'masuk ke' : 'keluar dari') : lend ? 'keluar dari' : 'masuk ke'
  return (
    <Modal title={`${label} · ${d.personName}`} sub={`Sisa saat ini ${rp(rest)} dari total ${rp(debtTotal(d, data.debtEntries))}`} onClose={onClose} small>
      <div className="field"><label htmlFor="ea">Nominal</label>
        <input id="ea" className="bigamt" autoFocus inputMode="numeric" placeholder="Rp 0" value={amount ? 'Rp ' + amount : ''} onChange={(e) => { setAmount(formatAmountInput(e.target.value)); setError('') }} />
        <div className="hint">{pay ? `Maksimal ${rp(rest)}. Bila sisa menjadi Rp 0, otomatis ditandai lunas.` : `Menambah pokok ${lend ? 'piutang' : 'utang'}; sisa bertambah.`}</div>
      </div>
      {pay && rest > 0 && (
        <div className="chiprow" role="group" aria-label="Nominal cepat">
          {[0.25, 0.5, 1].map((p) => <button type="button" key={p} className="fchip" onClick={() => setAmount(formatAmountInput(String(Math.max(1, Math.round(rest * p)))))}>{p === 1 ? 'Semua sisa' : `${p * 100}%`}</button>)}
        </div>
      )}
      <div className="field"><label htmlFor="eacc">Rekening</label>
        <select id="eacc" value={acc} onChange={(e) => setAcc(Number(e.target.value))}>
          <option value={0}>Tanpa rekening</option>
          <AccountOptions accounts={accounts} />
        </select>
        <div className="hint">{d.recordToBalance
          ? acc ? `Dicatat ke saldo: uang ${direction} rekening ini (bukan pemasukan/pengeluaran).` : 'Tanpa rekening: saldo rekening tidak berubah.'
          : 'Catatan ini tidak dicatat ke saldo rekening (pengaturan utang/piutang).'}</div>
      </div>
      <div className="row2 keep">
        <div className="field"><label htmlFor="ed">Tanggal</label><input id="ed" type="date" value={date} onChange={(e) => setDate(e.target.value)} /></div>
        <div className="field"><label htmlFor="et">Jam</label><input id="et" type="time" value={time} onChange={(e) => setTime(e.target.value)} /></div>
      </div>
      <div className="field"><label htmlFor="en">Catatan <span className="optional">(opsional)</span></label><input id="en" maxLength={1000} placeholder={pay ? 'mis. Cicilan kedua' : 'mis. Pinjam lagi untuk ongkos'} value={note} onChange={(e) => setNote(e.target.value)} /></div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" onClick={onClose}>Batal</button>
        <button className="btn primary" onClick={save} id="btn-save-entry">Simpan</button>
      </div>
    </Modal>
  )
}

function DebtModal({ edit, initialType, onClose }: { edit?: Debt; initialType?: DebtType; onClose: () => void }) {
  const { data, actions, notify } = useApp()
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
  const hasEntries = !!edit && data.debtEntries.some((e) => e.debtId === edit.id)

  const save = () => {
    if (!date) { setError('Tanggal wajib diisi'); return }
    const accountId = acc ? acc : null
    const input = {
      type, personName: name, amount: parseAmount(amount), accountId, date: fromDateTimeInput(date, time),
      dueDate: due ? fromDateTimeInput(due, '23:59') : null, note, recordToBalance: record && accountId != null,
    }
    const r = edit ? actions.updateDebt(edit, input) : actions.addDebt(input)
    if (!r.ok) { setError(r.message); return }
    notify(edit ? 'Catatan diperbarui' : `${lend ? 'Piutang' : 'Utang'} tersimpan`, 'ok')
    onClose()
  }

  return (
    <Modal title={edit ? 'Ubah Utang/Piutang' : lend ? 'Catat Piutang' : 'Catat Utang'} sub="Tersimpan ke akun Anda dan langsung muncul di HP." onClose={onClose}>
      <Seg label="Jenis catatan" value={type} onChange={(v) => { setType(v); setError('') }} options={[{ v: 'DEBT', label: 'Utang (saya meminjam)' }, { v: 'LEND', label: 'Piutang (saya meminjamkan)' }]} />
      <div className="field"><label htmlFor="dn">Nama</label><input id="dn" autoFocus maxLength={100} placeholder={lend ? 'Dipinjamkan ke siapa?' : 'Pinjam dari siapa?'} value={name} onChange={(e) => setName(e.target.value)} /></div>
      <div className="field"><label htmlFor="da">{hasEntries ? 'Jumlah awal' : 'Jumlah'}</label>
        <input id="da" className="bigamt" inputMode="numeric" placeholder="Rp 0" value={amount ? 'Rp ' + amount : ''} onChange={(e) => setAmount(formatAmountInput(e.target.value))} />
        {hasEntries && <div className="hint">Pembayaran dan penambahan dicatat terpisah di riwayat.</div>}
      </div>
      <div className="field"><label htmlFor="dacc">Rekening</label>
        <select id="dacc" value={acc} onChange={(e) => { const v = Number(e.target.value); setAcc(v); if (!v) setRecord(false) }}>
          <option value={0}>Tanpa rekening</option>
          <AccountOptions accounts={accounts} />
        </select>
      </div>
      <label className={'checkrow' + (acc ? '' : ' off')}>
        <input type="checkbox" checked={record && !!acc} disabled={!acc} onChange={(e) => setRecord(e.target.checked)} />
        <span><b>Catat ke saldo rekening</b><small>{lend ? 'Saldo berkurang saat dipinjamkan dan bertambah saat dilunasi.' : 'Saldo bertambah saat menerima pinjaman dan berkurang saat dilunasi.'} Tidak dihitung sebagai pemasukan/pengeluaran.</small></span>
      </label>
      <div className="row2">
        <div className="field"><label htmlFor="dd">Tanggal</label><input id="dd" type="date" value={date} onChange={(e) => setDate(e.target.value)} /></div>
        <div className="field"><label htmlFor="dt">Jam</label><input id="dt" type="time" value={time} onChange={(e) => setTime(e.target.value)} /></div>
      </div>
      <div className="field"><label htmlFor="ddue">Jatuh tempo <span className="optional">(opsional)</span></label>
        <div className="inline">
          <input id="ddue" type="date" value={due} min={date || undefined} onChange={(e) => setDue(e.target.value)} />
          {due && <button type="button" className="btn ghost" onClick={() => setDue('')}>Hapus</button>}
        </div>
      </div>
      <div className="field"><label htmlFor="dnote">Catatan</label><input id="dnote" maxLength={500} placeholder="mis. Untuk bayar kos" value={note} onChange={(e) => setNote(e.target.value)} /></div>
      {edit?.isSettled && <div className="hint">Sudah lunas{edit.settledAt != null ? ' sejak ' + dateLabel(edit.settledAt) : ''}. Status lunas diubah dari daftar.</div>}
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" onClick={onClose}>Batal</button>
        <button className="btn primary" onClick={save}>Simpan</button>
      </div>
    </Modal>
  )
}
