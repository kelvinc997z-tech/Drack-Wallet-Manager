import { useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { Icon } from '../icons'
import { CardHead, Empty, Modal, ProgressRow } from './ui'
import { argbToHex, formatAmountInput, parseAmount, rp, rpShort } from '../format'
import { inRange, isSubId, limitSpent, limitTarget, monthRange, scopedLimits } from '../ledger'
import type { SpendLimit } from '../types'
import { tr } from '../i18n'

/** Baris anggaran (kategori atau "Kategori › Subkategori") dengan bar pemakaian. */
export function BudgetRow({ limit, spent, onClick }: { limit: SpendLimit; spent: number; onClick?: () => void }) {
  const { categoryOf, data } = useApp()
  const t = limitTarget(limit.categoryId!, categoryOf, data.subcategories)
  return (
    <ProgressRow emoji={t.icon} hex={argbToHex(t.color)} title={t.name} dim={t.missing} onClick={onClick}
      ratio={limit.monthlyLimit ? spent / limit.monthlyLimit : 0} over={spent > limit.monthlyLimit}
      right={<>{rp(spent)}<span className="muted"> / {rpShort(limit.monthlyLimit)}</span></>} />
  )
}

/** Urutan anggaran: per kategori, kategori induk dulu lalu subkategorinya. */
export const sortLimits = (limits: SpendLimit[], order: (catId: string) => number) =>
  [...limits].sort((a, b) => order(a.categoryId!) - order(b.categoryId!) || Number(isSubId(a.categoryId)) - Number(isSubId(b.categoryId)) || b.monthlyLimit - a.monthlyLimit)

/** Kartu pengaturan anggaran per kategori / subkategori (Akun). */
export function BudgetManager() {
  const { data, categories, categoryOf, requirePro } = useApp()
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
      <CardHead tone="amber" icon={<Icon name="lock" />} title={tr('Anggaran per Kategori')} sub={tr('Batas bulanan untuk kategori atau subkategori · terpakai bulan ini')}>
        <button className="btn ghost sm" onClick={() => { if (requirePro('Anggaran per kategori')) setForm({}) }}><Icon name="add" size={16} />{tr('Tambah anggaran')}</button>
      </CardHead>
      {limits.length ? limits.map((l) => <BudgetRow key={l.id} limit={l} spent={limitSpent(month, l.categoryId!, data.subcategories)} onClick={() => setForm({ edit: l })} />)
        : <Empty compact icon="lock" title={tr('Belum ada anggaran kategori')} text={tr('Contoh: batasi “Makan › Jajanan & Kopi” Rp 400.000 per bulan.')} />}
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
    if (!n) { setError(tr('Isi nominal anggaran')); return }
    const r = actions.setCategoryLimit(target, n)
    if (!r.ok) { setError(r.message); return }
    // Target berubah: hapus batas lama agar tidak tersisa dua batas
    if (edit && edit.categoryId !== target) actions.setCategoryLimit(edit.categoryId!, null)
    notify(tr('Anggaran disimpan'), 'ok')
    onClose()
  }
  const remove = () => {
    if (edit?.categoryId) actions.setCategoryLimit(edit.categoryId, null)
    notify(tr('Anggaran dihapus'), 'info')
    onClose()
  }
  const exists = !edit && data.limits.some((l) => l.categoryId === target && l.monthlyLimit > 0)

  return (
    <Modal title={edit ? tr('Ubah anggaran') : tr('Tambah anggaran')} sub={tr('Batas pengeluaran bulanan, sama dengan di aplikasi HP.')} onClose={onClose} small>
      <div className="field"><label htmlFor="bc">{tr('Kategori')}</label>
        <select id="bc" value={cat} onChange={(e) => { setCat(e.target.value); setScope('') }}>
          {expenseCats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </div>
      <div className="field"><label htmlFor="bs">{tr('Cakupan')}</label>
        <select id="bs" value={target === cat ? '' : target} onChange={(e) => setScope(e.target.value)}>
          <option value="">{tr('Semua')} {catName}</option>
          {subs.map((s) => <option key={s.id} value={s.id}>{catName} › {s.name}</option>)}
        </select>
        <div className="hint">{target === cat ? tr('Semua pengeluaran kategori ini dihitung.') : tr('Dihitung dari transaksi yang memakai subkategori ini.')}</div>
      </div>
      <div className="field"><label htmlFor="ba">{tr('Batas per bulan')}</label><input id="ba" autoFocus inputMode="numeric" placeholder={tr('Rp 0')} value={amount ? 'Rp ' + amount : ''} onChange={(e) => setAmount(formatAmountInput(e.target.value))} />
        {exists && <div className="hint">{tr('Anggaran untuk cakupan ini sudah ada dan akan diganti.')}</div>}</div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        {edit ? <button className="btn danger" onClick={remove}>{tr('Hapus')}</button>
          : <button className="btn ghost" onClick={onClose}>{tr('Batal')}</button>}
        <button className="btn primary" onClick={save} disabled={!expenseCats.length}>{tr('Simpan')}</button>
      </div>
    </Modal>
  )
}
