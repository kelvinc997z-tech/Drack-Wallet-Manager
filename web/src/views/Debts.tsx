import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon, TxIcon } from '../icons'
import { CardHead, Confirm, Empty, Modal, PageHead, Seg, Stat } from '../components/ui'
import { dateLabel, formatAmountInput, fromDateTimeInput, parseAmount, rp, timeLabel, toDateInput, toTimeInput } from '../format'
import { canDeleteDebtEntry, debtEntryIncoming, debtEntryLabel, debtLabel, debtOutstanding, debtPaid, debtRemaining, debtTotal, entriesOf } from '../ledger'
import type { Account, Debt, DebtEntry, DebtEntryKind, DebtType } from '../types'
import { tr } from '../i18n'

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
    notify(d.isSettled ? tr('{label} {name} dibuka kembali', { label: debtLabel(d), name: d.personName }) : tr('{label} {name} ditandai lunas', { label: debtLabel(d), name: d.personName }), 'ok', { label: tr('Urungkan'), run: () => actions.setDebtSettled(d, d.isSettled) })
  }
  const doDelete = () => {
    if (!del) return
    const snap = actions.deleteDebt(del)
    setDel(null)
    notify(tr('{label} dihapus', { label: debtLabel(del) }), 'info', { label: tr('Urungkan'), run: () => actions.restoreDebt(snap) })
  }
  const doDeleteEntry = () => {
    if (!delEntry) return
    const owner = data.debts.find((d) => d.id === delEntry.debtId)
    if (owner && !canDeleteDebtEntry(owner, delEntry, entries)) {
      setDelEntry(null)
      notify(tr('Penambahan ini sudah tertutup pembayaran. Hapus pembayarannya dulu.'), 'err')
      return
    }
    const snap = actions.deleteDebtEntry(delEntry)
    setDelEntry(null)
    notify(tr('Riwayat dihapus'), 'info', { label: tr('Urungkan'), run: () => actions.restoreDebtEntry(snap) })
  }
  const delEntryDebt = delEntry ? data.debts.find((d) => d.id === delEntry.debtId) : undefined
  const delEntries = del ? entriesOf(del.id, entries) : []

  return (
    <>
      <PageHead title={<>{tr('Utang & Piutang')}</>} sub={tr('Catat pinjaman ke dan dari orang lain · tersinkron dengan HP')}>
        <button className="btn ghost" onClick={() => setForm({ type: 'LEND' })}><TxIcon kind="out" size={18} color="currentColor" />{tr('Piutang')}</button>
        <button className="btn primary" onClick={() => setForm({ type: 'DEBT' })}><Icon name="add" />{tr('Catat Utang')}</button>
      </PageHead>
      <div className="grid">
        <div className="c12 stats three">
          <Stat tone="mint" icon={<TxIcon kind="in" size={18} color="currentColor" />} label={tr('Utang aktif')} value={rp(totalDebt)} valueClass="pos" testId="debt-total"
            hint={countDebt ? tr('{n} belum lunas · sisa yang harus dibayar', { n: countDebt }) : tr('Tidak ada utang')} />
          <Stat tone="coral" icon={<TxIcon kind="out" size={18} color="currentColor" />} label={tr('Piutang aktif')} value={rp(totalLend)} valueClass="neg" testId="lend-total"
            hint={countLend ? tr('{n} belum lunas · sisa yang akan diterima', { n: countLend }) : tr('Tidak ada piutang')} />
          <Stat tone="sky" icon={<Icon name="swap" />} label={tr('Posisi bersih')} value={rp(totalLend - totalDebt)} valueClass={totalLend > totalDebt ? 'neg' : totalLend < totalDebt ? 'pos' : undefined} hint={tr('Piutang − utang')} />
        </div>
        <div className="card c12">
          <CardHead icon={<Icon name="cash" />} title={tr('Daftar catatan')} sub={tr('Bayar sebagian, tambah pokok, atau tandai lunas')}>
            <div className="filters" role="tablist" aria-label={tr('Filter utang & piutang')}>
              {(['all', 'debt', 'lend', 'settled'] as F[]).map((k) => <button key={k} role="tab" aria-selected={f === k} className={'fchip' + (f === k ? ' on' : '')} onClick={() => setF(k)}>{{ all: tr('Semua'), debt: tr('Utang'), lend: tr('Piutang'), settled: tr('Lunas') }[k]}</button>)}
            </div>
          </CardHead>
          {list.length ? (
            <div className="debts">
              {list.map((d) => {
                const lend = d.type === 'LEND'
                const total = debtTotal(d, entries), paid = debtPaid(d, entries), rest = debtRemaining(d, entries)
                const pct = total > 0 ? Math.min(100, d.isSettled ? 100 : (paid / total) * 100) : 0
                const overdue = !d.isSettled && d.dueDate != null && d.dueDate < startOfToday()
                const status = d.isSettled ? tr('Lunas') : overdue ? tr('Lewat jatuh tempo') : tr('Belum lunas')
                const statusColor = d.isSettled ? '#5BE6A8' : overdue ? '#FF9B9B' : '#FFD166'
                const hist = entriesOf(d.id, entries)
                return (
                  <article className={'debt' + (d.isSettled ? ' settled' : '')} key={d.id} data-testid={'debt-' + d.id}>
                    <div className="debt-top">
                      <div className={'tile ' + (lend ? 'coral' : 'mint')}><TxIcon kind={lend ? 'out' : 'in'} size={19} color="currentColor" /></div>
                      <div className="row-main">
                        <b title={d.personName}>{d.personName}</b>
                        <small>{lend ? tr('Piutang · saya meminjamkan') : tr('Utang · saya meminjam')}{d.note ? ' · ' + d.note : ''}</small>
                      </div>
                      <span className="pill tone strong" style={{ ['--c' as string]: statusColor }}>{status}</span>
                    </div>
                    <div className="mstats">
                      <div><small>{tr('Total')}</small><b>{rp(total)}</b></div>
                      <div><small>{tr('Sudah dibayar')}</small><b className={lend ? 'pos' : 'neg'}>{rp(paid)}</b></div>
                      <div><small>{tr('Sisa')}</small><b className={d.isSettled ? 'dimtext' : lend ? 'neg' : 'pos'} data-testid="debt-remaining">{rp(rest)}</b></div>
                    </div>
                    <div className="bar" role="progressbar" aria-label={tr('Progres pembayaran')} aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(pct)}><i style={{ width: pct + '%', background: d.isSettled ? '#5BE6A8' : lend ? 'linear-gradient(90deg,#FFD166,#FF9B9B)' : 'linear-gradient(90deg,#2DD4BF,#5BE6A8)' }} /></div>
                    <div className="debt-meta">
                      <span>{d.accountId != null ? accName.get(d.accountId) ?? tr('Rekening terhapus') : tr('Tanpa rekening')}</span>
                      <span>{dateLabel(d.date)} {timeLabel(d.date)}</span>
                      {d.dueDate != null && <span className={overdue ? 'neg' : undefined}>{tr('Jatuh tempo')} {dateLabel(d.dueDate)}</span>}
                      {d.isSettled && d.settledAt != null && <span>{tr('Lunas')} {dateLabel(d.settledAt)}</span>}
                    </div>
                    <div className="debt-acts">
                      {!d.isSettled && <>
                        <button className="btn primary sm" onClick={() => setEntryForm({ debt: d, kind: 'PAY' })}><Icon name="cash" size={16} />{lend ? tr('Terima pembayaran') : tr('Bayar')}</button>
                        <button className="btn ghost sm" onClick={() => setEntryForm({ debt: d, kind: 'ADD' })}><Icon name="add" size={16} />{lend ? tr('Tambah piutang') : tr('Tambah utang')}</button>
                      </>}
                      <button className="btn ghost sm" onClick={() => toggleSettled(d)}>{d.isSettled ? <><Icon name="swap" size={16} />{tr('Batalkan lunas')}</> : <><Check size={16} />{tr('Tandai lunas')}</>}</button>
                      <div className="rowact">
                        <button title={tr('Ubah')} aria-label={'Ubah ' + debtLabel(d).toLowerCase() + ' ' + d.personName} onClick={() => setForm({ edit: d })}><Icon name="edit" size={17} /></button>
                        <button title={tr('Hapus')} aria-label={'Hapus ' + debtLabel(d).toLowerCase() + ' ' + d.personName} onClick={() => setDel(d)}><Icon name="trash" size={17} /></button>
                      </div>
                    </div>
                    {hist.length > 0 && (
                      <div className="entries" aria-label={'Riwayat ' + d.personName}>
                        <h4 className="sec-title">{tr('Riwayat (')}{hist.length})</h4>
                        {hist.map((e) => {
                          const pay = e.kind === 'PAY'
                          // Warna & tanda mengikuti arus uang: masuk = hijau (+), keluar = merah (−)
                          const incoming = debtEntryIncoming(d.type, e.kind)
                          return (
                            <div className="entry" key={e.id} data-testid="debt-entry">
                              <div className={'tile ' + (incoming ? 'mint' : 'coral')}>{pay ? <Check size={15} /> : <Icon name="add" size={16} />}</div>
                              <div className="row-main">
                                <b>{debtEntryLabel(d.type, e.kind)}</b>
                                <small>{dateLabel(e.date)} {timeLabel(e.date)} · {e.accountId != null ? accName.get(e.accountId) ?? tr('Rekening terhapus') : tr('Tanpa rekening')}{e.txId != null ? tr(' · dicatat ke saldo') : ''}{e.note ? ' · ' + e.note : ''}</small>
                              </div>
                              <span className={'amt ' + (incoming ? 'pos' : 'neg')}>{incoming ? '+ ' : '− '}{rp(e.amount)}</span>
                              <div className="rowact"><button title={tr('Hapus riwayat')} aria-label={`Hapus ${debtEntryLabel(d.type, e.kind).toLowerCase()} ${rp(e.amount)}`} onClick={() => setDelEntry(e)}><Icon name="trash" size={17} /></button></div>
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
            <Empty icon="cash" title={f === 'settled' ? tr('Belum ada yang lunas') : tr('Belum ada catatan')} text={tr('Catat uang yang Anda pinjam atau pinjamkan agar tidak lupa.')}>
              <button className="btn primary" onClick={() => setForm({ type: f === 'lend' ? 'LEND' : 'DEBT' })}><Icon name="add" />{tr('Catat')}</button>
            </Empty>
          )}
        </div>
      </div>
      {form && <DebtModal edit={form.edit} initialType={form.type} onClose={() => setForm(null)} />}
      {entryForm && <EntryModal debt={entryForm.debt} kind={entryForm.kind} onClose={() => setEntryForm(null)} />}
      {del && (
        <Confirm title={`Hapus ${debtLabel(del).toLowerCase()}?`} onClose={() => setDel(null)} onConfirm={doDelete}>
          {del.personName} · {rp(debtTotal(del, entries))}
          {delEntries.length > 0 && <><br />{tr('Riwayat pembayaran/penambahan (')}{delEntries.length}{tr(') ikut terhapus.')}</>}
          {(del.linkedTxId != null || del.settleTxId != null || delEntries.some((e) => e.txId != null)) && <><br />{tr('Transaksi saldo yang terkait juga ikut terhapus.')}</>}<br />{tr('Penghapusan juga berlaku di aplikasi HP.')}
        </Confirm>
      )}
      {delEntry && (
        <Confirm title={tr('Hapus riwayat?')} onClose={() => setDelEntry(null)} onConfirm={doDeleteEntry}>
          {delEntryDebt ? `${debtEntryLabel(delEntryDebt.type, delEntry.kind)} · ${delEntryDebt.personName}` : tr('Riwayat')} · {rp(delEntry.amount)} · {dateLabel(delEntry.date)}
          {delEntry.txId != null && <><br />{tr('Transaksi saldo yang terkait juga ikut terhapus.')}</>}<br />{tr('Penghapusan juga berlaku di aplikasi HP.')}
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
    if (!n) { setError(tr('Isi nominal')); return }
    if (pay && n > rest) { setError(tr('Nominal melebihi sisa ({v})', { v: rp(rest) })); return }
    if (!date) { setError(tr('Tanggal wajib diisi')); return }
    const r = actions.addDebtEntry(d, { kind, amount: n, accountId: acc ? acc : null, date: fromDateTimeInput(date, time), note })
    if (!r.ok) { setError(r.message); return }
    notify(pay ? (n >= rest ? tr('{label} {name} lunas', { label: debtLabel(d), name: d.personName }) : tr('{label} {v} tersimpan', { label, v: rp(n) })) : tr('{label} {v} tersimpan', { label, v: rp(n) }), 'ok')
    onClose()
  }

  const direction = pay ? (lend ? 'masuk ke' : 'keluar dari') : lend ? 'keluar dari' : 'masuk ke'
  return (
    <Modal title={`${label} · ${d.personName}`} sub={tr('Sisa saat ini {v} dari total {t}', { v: rp(rest), t: rp(debtTotal(d, data.debtEntries)) })} onClose={onClose} small>
      <div className="field"><label htmlFor="ea">{tr('Nominal')}</label>
        <input id="ea" className="bigamt" autoFocus inputMode="numeric" placeholder={tr('Rp 0')} value={amount ? 'Rp ' + amount : ''} onChange={(e) => { setAmount(formatAmountInput(e.target.value)); setError('') }} />
        <div className="hint">{pay ? tr('Maksimal {v}. Bila sisa menjadi Rp 0, otomatis ditandai lunas.', { v: rp(rest) }) : (lend ? tr('Menambah pokok piutang; sisa bertambah.') : tr('Menambah pokok utang; sisa bertambah.'))}</div>
      </div>
      {pay && rest > 0 && (
        <div className="chiprow" role="group" aria-label={tr('Nominal cepat')}>
          {[0.25, 0.5, 1].map((p) => <button type="button" key={p} className="fchip" onClick={() => setAmount(formatAmountInput(String(Math.max(1, Math.round(rest * p)))))}>{p === 1 ? tr('Semua sisa') : `${p * 100}%`}</button>)}
        </div>
      )}
      <div className="field"><label htmlFor="eacc">{tr('Rekening')}</label>
        <select id="eacc" value={acc} onChange={(e) => setAcc(Number(e.target.value))}>
          <option value={0}>{tr('Tanpa rekening')}</option>
          <AccountOptions accounts={accounts} />
        </select>
        <div className="hint">{acc ? (direction === 'masuk ke' ? tr('Saldo ikut berubah: uang masuk ke rekening ini (bukan pemasukan/pengeluaran).') : tr('Saldo ikut berubah: uang keluar dari rekening ini (bukan pemasukan/pengeluaran).')) : tr('Tanpa rekening: hanya dicatat, saldo rekening tidak berubah.')}</div>
      </div>
      <div className="row2 keep">
        <div className="field"><label htmlFor="ed">{tr('Tanggal')}</label><input id="ed" type="date" value={date} onChange={(e) => setDate(e.target.value)} /></div>
        <div className="field"><label htmlFor="et">{tr('Jam')}</label><input id="et" type="time" value={time} onChange={(e) => setTime(e.target.value)} /></div>
      </div>
      <div className="field"><label htmlFor="en">{tr('Catatan')} <span className="optional">{tr('(opsional)')}</span></label><input id="en" maxLength={1000} placeholder={pay ? tr('mis. Cicilan kedua') : tr('mis. Pinjam lagi untuk ongkos')} value={note} onChange={(e) => setNote(e.target.value)} /></div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
        <button className="btn primary" onClick={save} id="btn-save-entry">{tr('Simpan')}</button>
      </div>
    </Modal>
  )
}

/** Pilihan cepat nama dari daftar kontak (tersinkron dengan HP). */
function ContactChips({ name, onPick }: { name: string; onPick: (n: string) => void }) {
  const { data, actions, notify } = useApp()
  const [manage, setManage] = useState(false)
  const q = name.trim().toLowerCase()
  const shown = data.contacts.filter((c) => !q || (c.name.toLowerCase().includes(q) && c.name.toLowerCase() !== q)).slice(0, 12)
  const known = data.contacts.some((c) => c.name.toLowerCase() === q)
  const save = () => { const r = actions.saveContact(name); if (!r.ok) notify(r.message, 'err'); else notify(tr('Kontak "{name}" tersimpan', { name: name.trim() }), 'ok') }
  return (
    <>
      <div className="range-chips contact-chips" role="group" aria-label={tr('Pilih dari kontak')}>
        {shown.map((c) => <button type="button" key={c.id} className="fchip" onClick={() => onPick(c.name)}>{c.name}</button>)}
        {q && !known && <button type="button" className="fchip on" onClick={save} id="btn-save-contact">{tr('+ Simpan ke kontak')}</button>}
        <button type="button" className="fchip" onClick={() => setManage(true)} id="btn-manage-contacts">{data.contacts.length ? tr('Kelola kontak') : tr('Kontak')}</button>
      </div>
      {manage && <ContactsModal onClose={() => setManage(false)} onPick={(n) => { onPick(n); setManage(false) }} />}
    </>
  )
}

function ContactsModal({ onClose, onPick }: { onClose: () => void; onPick?: (n: string) => void }) {
  const { data, actions, notify } = useApp()
  const [name, setName] = useState('')
  const [edit, setEdit] = useState<{ id: number; name: string } | null>(null)
  const add = () => { const r = actions.saveContact(name); if (!r.ok) notify(r.message, 'err'); else setName('') }
  return (
    <Modal title={tr('Kontak')} sub={tr('Simpan nama orang yang sering pinjam-meminjam dengan Anda, lalu pilih cepat saat mencatat.')} onClose={onClose} small>
      <form className="inline" onSubmit={(e) => { e.preventDefault(); add() }}>
        <input id="contact-new" maxLength={100} placeholder={tr('Nama baru, mis. Budi')} value={name} onChange={(e) => setName(e.target.value)} />
        <button className="btn primary" disabled={!name.trim()} type="submit">{tr('Tambah')}</button>
      </form>
      {!data.contacts.length && <p className="muted">{tr('Belum ada kontak.')}</p>}
      <ul className="contact-list">
        {data.contacts.map((c) => {
          const count = data.debts.filter((d) => d.personName.toLowerCase() === c.name.toLowerCase()).length
          return (
            <li key={c.id}>
              {edit?.id === c.id ? (
                <form className="inline" onSubmit={(e) => { e.preventDefault(); const r = actions.saveContact(edit.name, c.id); if (!r.ok) notify(r.message, 'err'); else setEdit(null) }}>
                  <input autoFocus maxLength={100} value={edit.name} onChange={(e) => setEdit({ id: c.id, name: e.target.value })} aria-label={tr('Ubah nama kontak')} />
                  <button className="btn primary sm" type="submit">{tr('Simpan')}</button>
                </form>
              ) : (
                <>
                  <button type="button" className="contact-name" disabled={!onPick} onClick={() => onPick?.(c.name)}>
                    <b>{c.name}</b><small>{count ? tr('{n} catatan utang/piutang', { n: count }) : tr('Belum ada catatan')}</small>
                  </button>
                  <button type="button" className="iconbtn sm" title={tr('Ubah')} aria-label={tr('Ubah') + ' ' + c.name} onClick={() => setEdit({ id: c.id, name: c.name })}><Icon name="edit" size={16} /></button>
                  <button type="button" className="iconbtn sm" title={tr('Hapus')} aria-label={tr('Hapus') + ' ' + c.name} onClick={() => actions.deleteContact(c.id)}><Icon name="trash" size={16} /></button>
                </>
              )}
            </li>
          )
        })}
      </ul>
      <p className="hint">{tr('Menghapus kontak tidak menghapus catatan utang/piutang dengan nama itu.')}</p>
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
  const [date, setDate] = useState(toDateInput(edit?.date ?? Date.now()))
  const [time, setTime] = useState(toTimeInput(edit?.date ?? Date.now()))
  const [due, setDue] = useState(edit?.dueDate != null ? toDateInput(edit.dueDate) : '')
  const [note, setNote] = useState(edit?.note ?? '')
  const [error, setError] = useState('')
  const lend = type === 'LEND'
  const hasEntries = !!edit && data.debtEntries.some((e) => e.debtId === edit.id)

  const save = () => {
    if (!date) { setError(tr('Tanggal wajib diisi')); return }
    const accountId = acc ? acc : null
    const input = {
      type, personName: name, amount: parseAmount(amount), accountId, date: fromDateTimeInput(date, time),
      dueDate: due ? fromDateTimeInput(due, '23:59') : null, note, recordToBalance: accountId != null,
    }
    const r = edit ? actions.updateDebt(edit, input) : actions.addDebt(input)
    if (!r.ok) { setError(r.message); return }
    notify(edit ? tr('Catatan diperbarui') : (lend ? tr('Piutang tersimpan') : tr('Utang tersimpan')), 'ok')
    onClose()
  }

  return (
    <Modal title={edit ? tr('Ubah Utang/Piutang') : lend ? tr('Catat Piutang') : tr('Catat Utang')} sub={tr('Tersimpan ke akun Anda dan langsung muncul di HP.')} onClose={onClose}>
      <Seg label={tr('Jenis catatan')} value={type} onChange={(v) => { setType(v); setError('') }} options={[{ v: 'DEBT', label: tr('Utang (saya meminjam)') }, { v: 'LEND', label: tr('Piutang (saya meminjamkan)') }]} />
      <div className="field"><label htmlFor="dn">{tr('Nama')}</label><input id="dn" autoFocus maxLength={100} placeholder={lend ? tr('Dipinjamkan ke siapa?') : tr('Pinjam dari siapa?')} value={name} onChange={(e) => setName(e.target.value)} />
        <ContactChips name={name} onPick={setName} /></div>
      <div className="field"><label htmlFor="da">{hasEntries ? tr('Jumlah awal') : tr('Jumlah')}</label>
        <input id="da" className="bigamt" inputMode="numeric" placeholder={tr('Rp 0')} value={amount ? 'Rp ' + amount : ''} onChange={(e) => setAmount(formatAmountInput(e.target.value))} />
        {hasEntries && <div className="hint">{tr('Pembayaran dan penambahan dicatat terpisah di riwayat.')}</div>}
      </div>
      <div className="field"><label htmlFor="dacc">{tr('Rekening')}</label>
        <select id="dacc" value={acc} onChange={(e) => setAcc(Number(e.target.value))}>
          <option value={0}>{tr('Tanpa rekening')}</option>
          <AccountOptions accounts={accounts} />
        </select>
        <div className="hint">{acc ? (lend ? tr('Saldo rekening ini berkurang sekarang dan bertambah saat lunas.') : tr('Saldo rekening ini bertambah sekarang dan berkurang saat lunas.')) : tr('Tanpa rekening: hanya dicatat, saldo rekening tidak berubah.')}</div>
      </div>
      <div className="row2">
        <div className="field"><label htmlFor="dd">{tr('Tanggal')}</label><input id="dd" type="date" value={date} onChange={(e) => setDate(e.target.value)} /></div>
        <div className="field"><label htmlFor="dt">{tr('Jam')}</label><input id="dt" type="time" value={time} onChange={(e) => setTime(e.target.value)} /></div>
      </div>
      <div className="field"><label htmlFor="ddue">{tr('Jatuh tempo')} <span className="optional">{tr('(opsional)')}</span></label>
        <div className="inline">
          <input id="ddue" type="date" value={due} min={date || undefined} onChange={(e) => setDue(e.target.value)} />
          {due && <button type="button" className="btn ghost" onClick={() => setDue('')}>{tr('Hapus')}</button>}
        </div>
      </div>
      <div className="field"><label htmlFor="dnote">{tr('Catatan')}</label><input id="dnote" maxLength={500} placeholder={tr('mis. Untuk bayar kos')} value={note} onChange={(e) => setNote(e.target.value)} /></div>
      {edit?.isSettled && <div className="hint">{tr('Sudah lunas')}{edit.settledAt != null ? ' sejak ' + dateLabel(edit.settledAt) : ''}{tr('. Status lunas diubah dari daftar.')}</div>}
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
        <button className="btn primary" onClick={save}>{tr('Simpan')}</button>
      </div>
    </Modal>
  )
}
