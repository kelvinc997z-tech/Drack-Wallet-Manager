import { useState } from 'react'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { CardHead, Confirm, Modal, Seg } from './ui'
import { IconPicker } from './IconPicker'
import { argbToHex } from '../format'
import { subIcon } from '../ledger'
import type { Category, Subcategory } from '../types'
import { tr } from '../i18n'

/** Kelola subkategori per kategori: tambah (nama + ikon), ubah nama/ikon, hapus. */
export function CategoryManager() {
  const { data, categories, categoryOf, actions, notify } = useApp()
  const [kind, setKind] = useState<'out' | 'in'>('out')
  const [open, setOpen] = useState<string | null>(null)
  const [form, setForm] = useState<{ parent: Category; edit?: Subcategory } | null>(null)
  const [del, setDel] = useState<Subcategory | null>(null)
  const cats = categories.filter((c) => !c.isArchived && c.isIncome === (kind === 'in'))
  const subsOf = (id: string) => data.subcategories.filter((s) => s.parentCategoryId === id && !s.isArchived).sort((a, b) => a.sortOrder - b.sortOrder || a.name.localeCompare(b.name))

  return (
    <div className="card c12">
      <CardHead icon={<Icon name="category" />} title={<>{tr('Kategori & Subkategori')}</>} sub={tr('Subkategori dipakai saat mencatat transaksi dan untuk anggaran yang lebih rinci.')}>
        <Seg label={tr('Jenis kategori')} value={kind} onChange={(v) => { setKind(v); setOpen(null) }} options={[{ v: 'out', label: tr('Pengeluaran') }, { v: 'in', label: tr('Pemasukan') }]} />
      </CardHead>
      {cats.map((c, i) => {
        const hex = argbToHex(c.color)
        const subs = subsOf(c.id)
        const isOpen = open === c.id
        return (
          <div key={c.id}>
            {i > 0 && <div className="sdiv" />}
            <div className="srow" role="button" tabIndex={0} aria-expanded={isOpen}
              onClick={() => setOpen(isOpen ? null : c.id)} onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); setOpen(isOpen ? null : c.id) } }}>
              <div className="si" style={{ background: hex + '26' }}><EmojiIcon emoji={c.icon} color={hex} size={19} /></div>
              <div><b>{c.name}</b><small>{subs.length ? tr('{n} subkategori', { n: subs.length }) : tr('Belum ada subkategori')}</small></div>
              <Icon name="chevron" className="chev" />
            </div>
            {isOpen && (
              <div className="sublist">
                {subs.map((s) => (
                  <div className="srow" key={s.id}>
                    <div className="si" style={{ background: hex + '1f' }}><EmojiIcon emoji={subIcon(s, categoryOf)} color={hex} size={17} /></div>
                    <div><b>{s.name}</b></div>
                    <div className="rowact">
                      <button title={tr('Ubah')} aria-label={'Ubah subkategori ' + s.name} onClick={() => setForm({ parent: c, edit: s })}><Icon name="edit" size={17} /></button>
                      <button title={tr('Hapus')} aria-label={'Hapus subkategori ' + s.name} onClick={() => setDel(s)}><Icon name="trash" size={17} /></button>
                    </div>
                  </div>
                ))}
                <button className="btn ghost sm" onClick={() => setForm({ parent: c })}><Icon name="add" size={16} />{tr('Tambah subkategori')}</button>
              </div>
            )}
          </div>
        )
      })}
      {form && <SubModal parent={form.parent} edit={form.edit} onClose={() => setForm(null)} />}
      {del && (
        <Confirm title={tr('Hapus subkategori?')} onClose={() => setDel(null)} onConfirm={() => { actions.deleteSubcategory(del); notify(tr('Subkategori dihapus'), 'info'); setDel(null) }}>
          “{del.name}{tr('” akan dihapus dari')} {categoryOf(del.parentCategoryId).name}{tr('. Catatan transaksi lama tetap utuh')}{data.limits.some((l) => l.categoryId === del.id) ? ', batas pengeluaran subkategori ini ikut dihapus' : ''}.<br />{tr('Penghapusan juga berlaku di aplikasi HP.')}
        </Confirm>
      )}
    </div>
  )
}

function SubModal({ parent, edit, onClose }: { parent: Category; edit?: Subcategory; onClose: () => void }) {
  const { actions, notify } = useApp()
  const [name, setName] = useState(edit?.name ?? '')
  const [icon, setIcon] = useState(edit?.icon ?? '')
  const [error, setError] = useState('')
  const hex = argbToHex(parent.color)
  const save = () => {
    const r = edit ? actions.updateSubcategory(edit, name, icon) : actions.addSubcategory(parent.id, name, icon)
    if (!r.ok) { setError(r.message); return }
    notify(edit ? tr('Subkategori diperbarui') : tr("Subkategori '{name}' ditambahkan", { name: name.trim() }), 'ok')
    onClose()
  }
  return (
    <Modal title={edit ? tr('Ubah subkategori') : tr('Tambah subkategori')} sub={'Kategori: ' + parent.name} onClose={onClose}>
      <div className="field"><label htmlFor="sn">{tr('Nama subkategori')}</label>
        <div className="inline">
          <div className="tile lg" style={{ background: hex + '26' }}><EmojiIcon emoji={icon || parent.icon} color={hex} size={22} /></div>
          <input id="sn" autoFocus maxLength={60} placeholder={tr('mis. Jajanan & Kopi')} value={name} onChange={(e) => setName(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter') save() }} />
        </div>
        <div className="hint">{tr('Tanpa tanda [ atau ], karena dipakai sebagai penanda di catatan transaksi. Ganti nama ikut memperbarui catatan transaksi lama.')}</div>
      </div>
      <div className="field"><div className="label">{tr('Ikon')}</div>
        <IconPicker value={icon} onChange={setIcon} color={hex} fallback={parent.icon} fallbackLabel="Ikon induk" />
      </div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
        <button className="btn primary" onClick={save}>{tr('Simpan')}</button>
      </div>
    </Modal>
  )
}
