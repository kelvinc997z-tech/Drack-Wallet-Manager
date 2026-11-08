import { useState } from 'react'
import { useApp } from '../ctx'
import { EmojiIcon, Icon } from '../icons'
import { Modal, Seg } from './ui'
import { IconPicker } from './IconPicker'
import { argbToHex } from '../format'
import { subIcon } from '../ledger'
import type { Category, Subcategory } from '../types'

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
      <div className="hd" style={{ flexWrap: 'wrap' }}>
        <div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="category" color="var(--sky)" /></div>
        <div style={{ flex: 1, minWidth: 180 }}><h3>Kategori &amp; Subkategori</h3><div className="muted">Subkategori dipakai saat mencatat transaksi dan untuk anggaran yang lebih rinci.</div></div>
        <div style={{ minWidth: 220 }}><Seg value={kind} onChange={(v) => { setKind(v); setOpen(null) }} options={[{ v: 'out', label: 'Pengeluaran' }, { v: 'in', label: 'Pemasukan' }]} /></div>
      </div>
      {cats.map((c, i) => {
        const hex = argbToHex(c.color)
        const subs = subsOf(c.id)
        const isOpen = open === c.id
        return (
          <div key={c.id}>
            {i > 0 && <div className="sdiv" />}
            <div className="srow" style={{ cursor: 'pointer' }} role="button" tabIndex={0} aria-expanded={isOpen}
              onClick={() => setOpen(isOpen ? null : c.id)} onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); setOpen(isOpen ? null : c.id) } }}>
              <div className="si" style={{ background: hex + '26' }}><EmojiIcon emoji={c.icon} color={hex} size={19} /></div>
              <div><b>{c.name}</b><small>{subs.length ? `${subs.length} subkategori` : 'Belum ada subkategori'}</small></div>
              <Icon name="chevron" color="var(--dim)" style={{ transform: isOpen ? 'rotate(90deg)' : undefined, transition: 'transform .15s' }} />
            </div>
            {isOpen && (
              <div className="sublist">
                {subs.map((s) => (
                  <div className="srow" key={s.id}>
                    <div className="si" style={{ background: hex + '1f' }}><EmojiIcon emoji={subIcon(s, categoryOf)} color={hex} size={17} /></div>
                    <div><b>{s.name}</b></div>
                    <div className="rowact">
                      <button title="Ubah" aria-label={'Ubah subkategori ' + s.name} onClick={() => setForm({ parent: c, edit: s })}><Icon name="edit" size={17} /></button>
                      <button title="Hapus" aria-label={'Hapus subkategori ' + s.name} onClick={() => setDel(s)}><Icon name="trash" size={17} /></button>
                    </div>
                  </div>
                ))}
                <button className="btn ghost sm" style={{ marginTop: 6 }} onClick={() => setForm({ parent: c })}><Icon name="add" size={16} />Tambah subkategori</button>
              </div>
            )}
          </div>
        )
      })}
      {form && <SubModal parent={form.parent} edit={form.edit} onClose={() => setForm(null)} />}
      {del && (
        <Modal title="Hapus subkategori?" small onClose={() => setDel(null)}>
          <div className="muted" style={{ marginTop: 8, fontSize: 13, lineHeight: 1.6 }}>
            “{del.name}” akan dihapus dari {categoryOf(del.parentCategoryId).name}. Catatan transaksi lama tetap utuh{data.limits.some((l) => l.categoryId === del.id) ? ', batas pengeluaran subkategori ini ikut dihapus' : ''}.<br />Penghapusan juga berlaku di aplikasi HP.
          </div>
          <div className="mfoot"><button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={() => setDel(null)}>Batal</button>
            <button className="btn danger" style={{ flex: 1, justifyContent: 'center' }} onClick={() => { actions.deleteSubcategory(del); notify('Subkategori dihapus', 'info'); setDel(null) }}>Hapus</button></div>
        </Modal>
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
    notify(edit ? 'Subkategori diperbarui' : `Subkategori '${name.trim()}' ditambahkan`, 'ok')
    onClose()
  }
  return (
    <Modal title={edit ? 'Ubah subkategori' : 'Tambah subkategori'} sub={'Kategori: ' + parent.name} onClose={onClose}>
      <div className="field"><label htmlFor="sn">Nama subkategori</label>
        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
          <div className="si" style={{ width: 44, height: 44, borderRadius: 12, display: 'grid', placeItems: 'center', background: hex + '26', flex: 'none' }}><EmojiIcon emoji={icon || parent.icon} color={hex} size={22} /></div>
          <input id="sn" autoFocus maxLength={60} placeholder="mis. Jajanan & Kopi" value={name} onChange={(e) => setName(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter') save() }} />
        </div>
        <div className="hint">Tanpa tanda [ atau ] — dipakai sebagai penanda di catatan transaksi. Ganti nama ikut memperbarui catatan transaksi lama.</div>
      </div>
      <div className="field"><label>Ikon</label>
        <IconPicker value={icon} onChange={setIcon} color={hex} fallback={parent.icon} fallbackLabel="Ikon induk" />
      </div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={onClose}>Batal</button>
        <button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={save}>Simpan</button>
      </div>
    </Modal>
  )
}
