import { useState } from 'react'
import type { Account, Pocket } from '../types'
import { ACCOUNT_TYPES, accountType } from '../types'
import { BRANDS, INVEST_GLYPHS, brandsForType, findBrand } from '../data/brands'
import { cardTemplate, setCardTemplate, skinBackground, variantsOf } from '../data/cardSkins'
import { AccountLogo, BrandBadge } from './AccountLogo'
import { EmojiIcon } from '../icons'
import { useApp } from '../ctx'
import { Modal, Seg } from './ui'
import { formatAmountInput, parseAmount, rp } from '../format'
import { tr } from '../i18n'

export function AccountModal({ edit, initialType = 'BANK', onClose }: { edit?: Account; initialType?: string; onClose: () => void }) {
  const { actions, notify } = useApp()
  const [name, setName] = useState(edit?.name ?? '')
  const [type, setType] = useState(edit?.type ?? initialType)
  const [icon, setIcon] = useState(edit?.icon ?? '')
  const [q, setQ] = useState('')
  const [tpl, setTpl] = useState<string | undefined>(edit ? cardTemplate(edit.id) : undefined)
  const [initial, setInitial] = useState(edit ? formatAmountInput(String(edit.initialBalance)) : '')
  const [error, setError] = useState('')
  const t = accountType(type)
  // Nama diganti otomatis hanya bila masih kosong atau masih nama jenis / nama logo bawaan.
  const autoName = () => !name.trim() || ACCOUNT_TYPES.some((x) => tr(x.title) === name) || BRANDS.some((b) => b.name === name)
  const pickType = (id: string) => {
    if (findBrand(icon) && !brandsForType(id).some((b) => b.key === icon)) setIcon('')
    if (autoName() && (!findBrand(icon) || !brandsForType(id).some((b) => b.key === icon))) setName(tr(accountType(id).title))
    setType(id)
  }
  const pickLogo = (key: string, label: string) => { if (autoName()) setName(label); setIcon(key) }
  const brands = brandsForType(type)
  const query = q.trim().toLowerCase()
  const glyphs = t.id === 'INVESTASI' ? INVEST_GLYPHS.filter(([, l]) => !query || tr(l).toLowerCase().includes(query)) : []
  const shown = brands.filter((b) => !query || b.name.toLowerCase().includes(query) || b.short.toLowerCase().includes(query))
  const save = () => {
    const n = parseAmount(initial)
    const r = edit ? actions.updateAccount(edit, name, n, type, icon) : actions.addAccount(name, n, type, icon)
    if (!r.ok) return setError(r.message)
    if (edit) setCardTemplate(edit.id, variantsOf(findBrand(icon)?.key).some((v) => v.id === tpl) && tpl !== variantsOf(findBrand(icon)?.key)[0]?.id ? tpl! : null)
    notify(edit ? tr('Rekening diperbarui') : tr('Rekening “{name}” ditambahkan', { name: name.trim() }), 'ok')
    onClose()
  }
  return (
    <Modal title={edit ? tr('Ubah Rekening') : tr('Tambah Rekening')} onClose={onClose} small>
      <div className="accprev" aria-live="polite">
        <div className="ai"><AccountLogo icon={icon} type={type} size={findBrand(icon) ? 44 : 26} /></div>
        <div><b>{name.trim() || tr('Nama rekening')}</b><small>{tr(t.title)}</small></div>
        <div className="r">{rp(parseAmount(initial))}</div>
      </div>
      <div className="field"><div className="label" id="lbl-at">{tr('Jenis apa?')}</div>
        <div className="catgrid" role="radiogroup" aria-labelledby="lbl-at">
          {ACCOUNT_TYPES.map((x) => (
            <button key={x.id} type="button" role="radio" aria-checked={x.id === t.id} className={x.id === t.id ? 'on' : ''} onClick={() => pickType(x.id)}>
              <EmojiIcon emoji={x.icon} size={20} /><span>{tr(x.title)}</span>
            </button>
          ))}
        </div>
      </div>
      {brands.length > 0 && (
        <div className="field"><div className="label" id="lbl-logo">{tr('Logo')}</div>
          <input type="search" value={q} onChange={(e) => setQ(e.target.value.slice(0, 30))} placeholder={tr('Cari logo…')} aria-label={tr('Cari logo…')} style={{ marginBottom: 8 }} />
          <div className="catgrid" role="radiogroup" aria-labelledby="lbl-logo">
            {!query && <button type="button" role="radio" aria-checked={!findBrand(icon) && !INVEST_GLYPHS.some(([e]) => e === icon)} className={!findBrand(icon) && !INVEST_GLYPHS.some(([e]) => e === icon) ? 'on' : ''} onClick={() => pickLogo('', tr(t.title))}><EmojiIcon emoji={t.icon} size={22} color="var(--sky)" /><span>{tr('Tanpa logo')}</span></button>}
            {glyphs.map(([e, l]) => <button key={e} type="button" role="radio" aria-checked={icon === e} className={icon === e ? 'on' : ''} onClick={() => pickLogo(e, tr(t.title))}><EmojiIcon emoji={e} size={22} color="var(--sky)" /><span>{tr(l)}</span></button>)}
            {shown.map((b) => <button key={b.key} type="button" role="radio" aria-checked={icon === b.key} className={icon === b.key ? 'on' : ''} onClick={() => pickLogo(b.key, b.name)}><BrandBadge brand={b} size={32} decorative /><span>{b.name}</span></button>)}
          </div>
          {!glyphs.length && !shown.length && <div className="hint">{tr('Logo tidak ditemukan')}</div>}
        </div>
      )}
      {edit && variantsOf(findBrand(icon)?.key).length > 0 && (
        <div className="field"><div className="label" id="lbl-tpl">{tr('Template kartu')}</div>
          <div className="tplrow" role="radiogroup" aria-labelledby="lbl-tpl">
            {variantsOf(findBrand(icon)?.key).map((v, i) => {
              const on = (tpl ?? variantsOf(findBrand(icon)?.key)[0].id) === v.id
              return <button key={v.id} type="button" role="radio" aria-checked={on} className={on ? 'on' : ''} onClick={() => setTpl(i === 0 ? undefined : v.id)}><i style={{ background: skinBackground(v.skin) }} /><span>{v.name}</span></button>
            })}
          </div>
        </div>
      )}
      <div className="field"><label htmlFor="an">{tr('Nama rekening')}</label><input id="an" maxLength={40} value={name} onChange={(e) => setName(e.target.value)} placeholder={tr('mis. BCA, GoPay')} /></div>
      <div className="field"><label htmlFor="ai">{tr('Saldo awal')}</label><input id="ai" inputMode="numeric" value={initial ? 'Rp ' + initial : ''} placeholder={tr('Rp 0')} onChange={(e) => setInitial(formatAmountInput(e.target.value))} />
        <div className="hint">{tr('Saldo saat ini = saldo awal + pemasukan − pengeluaran.')}</div></div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button className="btn ghost" onClick={onClose}>{tr('Batal')}</button><button className="btn primary" onClick={save}>{tr('Simpan')}</button></div>
    </Modal>
  )
}

export function PocketModal({ onClose }: { onClose: () => void }) {
  const { actions, notify } = useApp()
  const [name, setName] = useState('')
  const [goal, setGoal] = useState('')
  const [error, setError] = useState('')
  const save = () => {
    const r = actions.addPocket(name, parseAmount(goal))
    if (!r.ok) return setError(r.message)
    notify(tr('Kantong “{name}” dibuat', { name: name.trim() }), 'ok')
    onClose()
  }
  return (
    <Modal title={tr('Kantong Baru')} sub={tr('Sisihkan uang untuk tujuan tertentu.')} onClose={onClose} small>
      <div className="field"><label htmlFor="pn">{tr('Nama kantong')}</label><input id="pn" autoFocus maxLength={40} value={name} onChange={(e) => setName(e.target.value)} placeholder={tr('mis. Dana Darurat')} /></div>
      <div className="field"><label htmlFor="pg">{tr('Target (opsional)')}</label><input id="pg" inputMode="numeric" value={goal ? 'Rp ' + goal : ''} placeholder={tr('Rp 0')} onChange={(e) => setGoal(formatAmountInput(e.target.value))} /></div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button className="btn ghost" onClick={onClose}>{tr('Batal')}</button><button className="btn primary" onClick={save}>{tr('Buat Kantong')}</button></div>
    </Modal>
  )
}

export function PocketMoveModal({ pocket, initialDeposit, onClose }: { pocket: Pocket; initialDeposit: boolean; onClose: () => void }) {
  const { data, actions, notify, wealth } = useApp()
  const active = data.accounts.filter((a) => !a.isArchived)
  const [deposit, setDeposit] = useState(initialDeposit)
  const [acc, setAcc] = useState(active[0]?.id ?? 0)
  const [amount, setAmount] = useState('')
  const [error, setError] = useState('')
  const avail = wealth.pocketBalances.get(pocket.id) ?? 0
  const save = () => {
    const r = actions.movePocket(pocket, acc, parseAmount(amount), deposit)
    if (!r.ok) return setError(r.message)
    notify(deposit ? tr('Disetor ke {name}', { name: pocket.name }) : tr('Ditarik dari {name}', { name: pocket.name }), 'ok')
    onClose()
  }
  return (
    <Modal title={pocket.name} sub={tr('Saldo kantong {v}', { v: rp(avail) })} onClose={onClose} small>
      <Seg label={tr('Arah')} value={deposit ? 1 : 0} onChange={(v) => setDeposit(v === 1)} options={[{ v: 1, label: tr('Setor') }, { v: 0, label: tr('Tarik') }]} />
      <div className="field"><label htmlFor="pma">{tr('Nominal')}</label><input id="pma" className="bigamt" autoFocus inputMode="numeric" value={amount ? 'Rp ' + amount : ''} placeholder={tr('Rp 0')} onChange={(e) => setAmount(formatAmountInput(e.target.value))} /></div>
      <div className="field"><label htmlFor="pmr">{deposit ? tr('Dari rekening') : tr('Ke rekening')}</label>
        <select id="pmr" value={acc} onChange={(e) => setAcc(Number(e.target.value))}>{active.map((a) => <option key={a.id} value={a.id}>{a.name} · {rp(wealth.balances.get(a.id) ?? 0)}</option>)}</select>
      </div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button className="btn ghost" onClick={onClose}>{tr('Batal')}</button><button className="btn primary" onClick={save}>{deposit ? tr('Setor') : tr('Tarik')}</button></div>
    </Modal>
  )
}
