import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { Modal } from './ui'
import { argbToHex, formatAmountInput, parseAmount, rp, rpShort } from '../format'
import { inRange, isSubId, limitSpent, limitTarget, monthRange, scopedLimits } from '../ledger'
import type { SpendLimit } from '../types'

/** Baris anggaran (kategori atau "Kategori › Subkategori") dengan bar pemakaian. */
export function BudgetRow({ limit, spent, onClick }: { limit: SpendLimit; spent: number; onClick?: () => void }) {
  const { categoryOf, data } = useApp()
  const t = limitTarget(limit.categoryId!, categoryOf, data.subcategories)
  const hex = argbToHex(t.color)
  const ratio = limit.monthlyLimit ? spent / limit.monthlyLimit : 0
  const over = spent > limit.monthlyLimit
  return (
    <div className="srow" style={{ cursor: onClick ? 'pointer' : undefined }} role={onClick ? 'button' : undefined} tabIndex={onClick ? 0 : undefined} onClick={onClick}
      onKeyDown={onClick ? (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); onClick() } } : undefined}>
      <div className="si" style={{ background: hex + '26' }}><EmojiIcon emoji={t.icon} color={hex} size={19} /></div>
      <div>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, fontSize: 13 }}>
          <b style={{ fontSize: 13, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', color: t.missing ? 'var(--dim)' : undefined }}>{t.name}</b>
          <b style={{ fontSize: 13, whiteSpace: 'nowrap', color: over ? 'var(--coral)' : undefined }}>{rp(spent)}<span className="muted" style={{ fontWeight: 500 }}> / {rpShort(limit.monthlyLimit)}</span></b>
        </div>
        <div className="bar" style={{ marginTop: 8 }}><i style={{ width: Math.min(100, ratio * 100) + '%', background: over ? '#FF9B9B' : hex }} /></div>
      </div>
      <span style={{ width: 44, textAlign: 'right', fontSize: 12, fontWeight: 700, color: over ? 'var(--coral)' : 'var(--dim)' }}>{Math.round(ratio * 100)}%</span>
    </div>
  )
}

/** Urutan anggaran: per kategori, kategori induk dulu lalu subkategorinya. */
export const sortLimits = (limits: SpendLimit[], order: (catId: string) => number) =>
  [...limits].sort((a, b) => order(a.categoryId!) - order(b.categoryId!) || Number(isSubId(a.categoryId)) - Number(isSubId(b.categoryId)) || b.monthlyLimit - a.monthlyLimit)

/** Kartu pengaturan anggaran per kategori / subkategori (Akun). */
export function BudgetManager() {
  const { data, categories, categoryOf } = useApp()
  const [form, setForm] = useState<{ edit?: SpendLimit } | null>(null)
  const now = new Date()
  const [a, b] = monthRange(now.getFullYear(), now.getMonth())
  const month = useMemo(() => inRange(data.txs, a, b), [data.txs, a, b])
  const order = (catId: string) => {
    const t = limitTarget(catId, categoryOf, data.subcategories)
    const i = categories.findIndex((c) => c.id === t.category.id)
    return i < 0 ? 999 : i
  }
  const limits = sortLimits(scopedLimits(data.limits), order)
  return (
    <div className="card c12">
      <div className="hd">
        <div className="ico" style={{ background: 'rgba(255,209,102,.14)' }}><Icon name="lock" color="var(--amber)" /></div>
        <div style={{ flex: 1, minWidth: 160 }}><h3>Anggaran per Kategori</h3><div className="muted">Batas bulanan untuk kategori atau subkategori · terpakai bulan ini</div></div>
        <button className="btn ghost sm" onClick={() => setForm({})}><Icon name="add" size={16} />Tambah anggaran</button>
      </div>
      {limits.length ? limits.map((l) => <BudgetRow key={l.id} limit={l} spent={limitSpent(month, l.categoryId!, data.subcategories)} onClick={() => setForm({ edit: l })} />)
        : <div className="muted" style={{ padding: '4px 4px 8px' }}>Belum ada anggaran kategori. Contoh: batasi “Makan › Jajanan &amp; Kopi” Rp 400.000 per bulan.</div>}
      {form && <BudgetModal edit={form.edit} onClose={() => setForm(null)} />}
    </div>
  )
}

export function BudgetModal({ edit, onClose }: { edit?: SpendLimit; onClose: () => void }) {
  const { data, categories, categoryOf, actions, notify } = useApp()
  const expenseCats = categories.filter((c) => !c.isIncome && !c.isArchived)
  const initial = edit?.categoryId ? limitTarget(edit.categoryId, categoryOf, data.subcategories) : null
  const [cat, setCat] = useState(initial?.category.id ?? expenseCats[0]?.id ?? '')
  const [scope, setScope] = useState<string>(edit?.categoryId && isSubId(edit.categoryId) ? edit.categoryId : '')
  const [amount, setAmount] = useState(edit ? formatAmountInput(String(edit.monthlyLimit)) : '')
  const [error, setError] = useState('')
  const subs = data.subcategories.filter((s) => s.parentCategoryId === cat && (!s.isArchived || s.id === scope)).sort((x, y) => x.sortOrder - y.sortOrder || x.name.localeCompare(y.name))
  const target = scope && subs.some((s) => s.id === scope) ? scope : cat
  const catName = categoryOf(cat).name

  const save = () => {
    const n = parseAmount(amount)
    if (!n) { setError('Isi nominal anggaran'); return }
    const r = actions.setCategoryLimit(target, n)
    if (!r.ok) { setError(r.message); return }
    // Target berubah: hapus batas lama agar tidak tersisa dua batas
    if (edit && edit.categoryId !== target) actions.setCategoryLimit(edit.categoryId!, null)
    notify('Anggaran disimpan', 'ok')
    onClose()
  }
  const remove = () => {
    if (edit?.categoryId) actions.setCategoryLimit(edit.categoryId, null)
    notify('Anggaran dihapus', 'info')
    onClose()
  }
  const exists = !edit && data.limits.some((l) => l.categoryId === target && l.monthlyLimit > 0)

  return (
    <Modal title={edit ? 'Ubah anggaran' : 'Tambah anggaran'} sub="Batas pengeluaran bulanan, sama dengan di aplikasi HP." onClose={onClose} small>
      <div className="field"><label htmlFor="bc">Kategori</label>
        <select id="bc" value={cat} onChange={(e) => { setCat(e.target.value); setScope('') }}>
          {expenseCats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </div>
      <div className="field"><label htmlFor="bs">Cakupan</label>
        <select id="bs" value={target === cat ? '' : target} onChange={(e) => setScope(e.target.value)}>
          <option value="">Semua {catName}</option>
          {subs.map((s) => <option key={s.id} value={s.id}>{catName} › {s.name}</option>)}
        </select>
        <div className="hint">{target === cat ? 'Semua pengeluaran kategori ini dihitung.' : 'Dihitung dari transaksi yang memakai subkategori ini.'}</div>
      </div>
      <div className="field"><label htmlFor="ba">Batas per bulan</label><input id="ba" autoFocus inputMode="numeric" placeholder="Rp 0" value={amount ? 'Rp ' + amount : ''} onChange={(e) => setAmount(formatAmountInput(e.target.value))} />
        {exists && <div className="hint">Anggaran untuk cakupan ini sudah ada dan akan diganti.</div>}</div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        {edit ? <button className="btn danger" style={{ flex: 1, justifyContent: 'center' }} onClick={remove}>Hapus</button>
          : <button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={onClose}>Batal</button>}
        <button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={save} disabled={!expenseCats.length}>Simpan</button>
      </div>
    </Modal>
  )
}
