import { useEffect, useMemo, useState } from 'react'
import { useApp } from '../ctx'
import { supabase } from '../supabase'
import { Icon } from '../icons'
import { Confirm, Modal, PageHead, Seg } from '../components/ui'
import { CashTab, ChatTab, GoalsTab, GroceriesTab, HealthTab, TasksTab } from '../components/couple/CoupleTabs'
import { DepositModal, GoalModal, Over, TaskModal, TxModal, WalletModal } from '../components/couple/CoupleModals'
import { demoCoupleStore, supabaseCoupleStore, type CoupleStore, type InvitePreview } from '../data/coupleStore'
import { notifyBrowser, useCouple, useCoupleChat, useTaskReminders, type CoupleActions } from '../data/useCouple'
import { DEFAULT_COUPLE_NAME, ROLES, isPaired, parseInviteCode, type CoupleSpace, type Goal, type SharedTx, type Task } from '../data/couple'
import { rp } from '../format'
import { tr } from '../i18n'

const TABS = ['Kas Bersama', 'Kesehatan', 'Impian', 'Belanja', 'Tugas', 'Obrolan']
const HINTS = [
  'Catat uang masuk dan keluar berdua. Ketuk transaksi untuk mengubah atau menghapusnya.',
  'Skor kesehatan keuangan dari transaksi bersama, beserta saran perbaikannya.',
  'Buat target tabungan bersama dan isi setorannya sedikit demi sedikit.',
  'Daftar belanja bersama. Centang barang yang sudah dibeli, lalu bersihkan sekaligus.',
  'Bagi tugas, atur siapa yang mengerjakan dan kapan jatuh tempo, lalu pasang pengingat.',
  'Ngobrol langsung dengan pasangan. Pesan tampil seketika di HP dan web.',
]

/** Kode dari tautan undangan (drack.site/join lalu "Gabung lewat web"): dari alamat atau sessionStorage, dipakai sekali. */
const JOIN_KEY = 'drack_join_code'
const pendingCode = () => parseInviteCode(new URLSearchParams(location.search).get('join') ?? sessionStorage.getItem(JOIN_KEY) ?? '')

let demoStore: CoupleStore | null = null // mode demo: ruang bertahan selama halaman tidak dimuat ulang

export function Couple() {
  const { user, notify } = useApp()
  const store = useMemo(() => (user.demo || !supabase ? (demoStore ??= demoCoupleStore(user.uid, user.displayName || 'Anda')) : supabaseCoupleStore(supabase, user.uid)), [user.uid, user.demo])
  const c = useCouple(store, user, (m) => notify(m, 'err'))
  const startName = user.displayName?.trim() || user.email?.split('@')[0] || ''

  if (c.status === 'loading') return <div className="empty loading" role="status"><span className="spinner lg" />{tr('Memuat ruang pasangan…')}</div>
  if (c.status === 'error') return (
    <div className="couple"><PageHead title={tr('Ruang Pasangan')} />
      <div className="card"><div className="err" role="alert">{c.error || tr('Gagal memuat ruang pasangan.')}</div><div className="mfoot"><button className="btn primary" onClick={c.actions.retry}>{tr('Coba lagi')}</button></div></div>
    </div>
  )
  if (!c.space) return <div className="couple"><StartScreen actions={c.actions} defaultName={startName} email={user.email} /></div>
  return <Space c={c} space={c.space} store={store} startName={startName} />
}

function Space({ c, space, store, startName }: { c: ReturnType<typeof useCouple>; space: CoupleSpace; store: CoupleStore; startName: string }) {
  const { notify } = useApp()
  const { actions } = c
  const [tab, setTab] = useState(0)
  const [txForm, setTxForm] = useState<{ edit?: SharedTx } | null>(null)
  const [delTx, setDelTx] = useState<SharedTx | null>(null)
  const [goalForm, setGoalForm] = useState<{ edit?: Goal } | null>(null)
  const [delGoal, setDelGoal] = useState<Goal | null>(null)
  const [deposit, setDeposit] = useState<Goal | null>(null)
  const [wallets, setWallets] = useState(false)
  const [joinOpen, setJoinOpen] = useState(false)
  const [renaming, setRenaming] = useState<string | null>(null)
  const [taskForm, setTaskForm] = useState<{ edit?: Task } | null>(null)
  const chat = useCoupleChat(store, space, c.uid, tab === 5, (m) => notify(m, 'err'))
  useTaskReminders(c.tasks, c.uid, (t) => { notify(tr('Pengingat: {t}', { t: t.title }), 'info'); notifyBrowser(tr('Pengingat tugas'), t.title) })

  return (
    <div className="couple">
      <PageHead title={tr('Ruang Pasangan')} sub={renaming == null
        ? <span className="cname">{space.coupleName}<button type="button" className="iconbtn sm" onClick={() => setRenaming(space.coupleName)} aria-label={tr('Ubah nama ruang')} title={tr('Ubah nama ruang')} id="btn-rename-couple"><Icon name="edit" size={15} /></button></span>
        : <form className="cname-edit" onSubmit={async (e) => { e.preventDefault(); if (await actions.renameSpace(renaming)) { setRenaming(null); notify(tr('Nama ruang disimpan'), 'ok') } }}>
            <input className="input" autoFocus maxLength={60} value={renaming} onChange={(e) => setRenaming(e.target.value)} aria-label={tr('Nama ruang')} onKeyDown={(e) => { if (e.key === 'Escape') setRenaming(null) }} />
            <button type="submit" className="btn primary sm" disabled={!renaming.trim() || renaming.trim() === space.coupleName} id="btn-save-couple-name">{tr('Simpan')}</button>
            <button type="button" className="btn ghost sm" onClick={() => setRenaming(null)}>{tr('Batal')}</button>
          </form>} />
      <div className="ctabs" role="tablist" aria-label={tr('Bagian Ruang Pasangan')}>
        {TABS.map((t, i) => <button key={t} type="button" role="tab" id={'ctab-' + i} aria-selected={tab === i} aria-controls="ctab-panel" className={'fchip' + (tab === i ? ' on' : '')} onClick={() => setTab(i)}>{tr(t)}{i === 5 && chat.unread > 0 && <span className="cbadge" aria-label={tr('{n} pesan baru', { n: chat.unread })}>{chat.unread}</span>}</button>)}
      </div>
      <p className="muted chint">{tr(HINTS[tab])}</p>
      <div role="tabpanel" id="ctab-panel" aria-labelledby={'ctab-' + tab}>
        {tab === 0 && <div className="cstack">
          {isPaired(space) ? <PairedCard space={space} uid={c.uid} /> : <InviteCard space={space} onJoin={() => setJoinOpen(true)} onSimulate={actions.simulatePartner} notify={notify} />}
          <CashTab txs={c.txs} wallets={c.wallets} uid={c.uid} onAdd={() => setTxForm({})} onEdit={(t) => setTxForm({ edit: t })} onWallets={() => setWallets(true)} onReact={(id, e) => void actions.react(id, e)} />
        </div>}
        {tab === 1 && <HealthTab health={c.health} />}
        {tab === 2 && <GoalsTab goals={c.goals} onAdd={() => setGoalForm({})} onEdit={(g) => setGoalForm({ edit: g })} onDeposit={setDeposit} />}
        {tab === 3 && <GroceriesTab items={c.groceries} actions={actions} />}
        {tab === 4 && <TasksTab tasks={c.tasks} space={space} uid={c.uid} onAdd={() => setTaskForm({})} onEdit={(t) => setTaskForm({ edit: t })} onToggle={(id, done) => void actions.toggleTask(id, done)} />}
        {tab === 5 && <ChatTab messages={chat.messages} uid={c.uid} paired={isPaired(space)} onSend={chat.send} onDelete={(id) => void chat.remove(id)} code={chat.code} onCreateCode={chat.createCode} onSetCode={chat.setCode} onSendSticker={chat.sendSticker} />}
      </div>

      <Over>
      {txForm && <TxModal wallets={c.wallets} initial={txForm.edit} onClose={() => setTxForm(null)} onDelete={txForm.edit && (() => { setDelTx(txForm.edit!); setTxForm(null) })}
        onSave={async (i) => { const edit = txForm.edit; setTxForm(null); if (await (edit ? actions.editTx(edit.id, i) : actions.addTx(i))) notify(edit ? tr('Transaksi diperbarui') : tr('Transaksi tersimpan'), 'ok') }} />}
      {delTx && <Confirm title={tr('Hapus transaksi?')} onClose={() => setDelTx(null)} confirmId="btn-confirm-delete-ctx"
        onConfirm={async () => { const t = delTx; setDelTx(null); if (await actions.deleteTx(t.id)) notify(tr('Transaksi dihapus'), 'info') }}>
        {tr('{t} ({a}) akan hilang dari ruang ini untuk kalian berdua.', { t: delTx.title, a: rp(delTx.amount) })}
      </Confirm>}
      {goalForm && <GoalModal initial={goalForm.edit} onClose={() => setGoalForm(null)} onDelete={goalForm.edit && (() => { setDelGoal(goalForm.edit!); setGoalForm(null) })}
        onSave={async (title, target, date) => { const edit = goalForm.edit; setGoalForm(null); if (await (edit ? actions.editGoal(edit.id, title, target, date) : actions.addGoal(title, target, date))) notify(edit ? tr('Target diperbarui') : tr('Target tersimpan'), 'ok') }} />}
      {delGoal && <Confirm title={tr('Hapus target?')} onClose={() => setDelGoal(null)} confirmId="btn-confirm-delete-goal"
        onConfirm={async () => { const g = delGoal; setDelGoal(null); if (await actions.deleteGoal(g.id)) notify(tr('Target dihapus'), 'info') }}>
        {tr('{t} dan setoran {a} akan hilang untuk kalian berdua.', { t: delGoal.title, a: rp(delGoal.currentAmount) })}
      </Confirm>}
      {deposit && <DepositModal goal={deposit} onClose={() => setDeposit(null)} onDeposit={async (n) => {
        const g = deposit; setDeposit(null)
        if (await actions.deposit(g.id, n)) {
          const reached = g.targetAmount > 0 && g.currentAmount < g.targetAmount && g.currentAmount + n >= g.targetAmount
          notify(reached ? tr('Selamat, {t} tercapai! 🎉', { t: g.title }) : tr('{a} masuk ke {t}', { a: rp(n), t: g.title }), 'ok')
        }
      }} />}
      {taskForm && <TaskModal initial={taskForm.edit} space={space} uid={c.uid} onClose={() => setTaskForm(null)}
        onDelete={taskForm.edit && (async () => { const t = taskForm.edit!; setTaskForm(null); if (await actions.deleteTask(t.id)) notify(tr('Tugas dihapus'), 'info') })}
        onSave={async (i) => {
          const edit = taskForm.edit; setTaskForm(null)
          if (i.remindBeforeMin !== null && typeof Notification !== 'undefined' && Notification.permission === 'default') void Notification.requestPermission()
          if (await actions.saveTask(edit?.id ?? null, i)) notify(edit ? tr('Tugas diperbarui') : tr('Tugas tersimpan'), 'ok')
        }} />}
      {wallets && <WalletModal wallets={c.wallets} actions={actions} notify={notify} onClose={() => setWallets(false)} />}
      {joinOpen && <Modal title={tr('Gabung dengan kode')} onClose={() => setJoinOpen(false)} small>
        <p className="muted">{tr('Bergabung ke ruang pasangan Anda akan menggantikan ruang yang masih menunggu ini.')}</p>
        <JoinForm actions={actions} defaultName={startName} initialCode="" onDone={() => setJoinOpen(false)} />
      </Modal>}
      </Over>
    </div>
  )
}

const memberLine = (name: string, role: string, me: boolean) => (me ? tr('{n} ({r}, Anda)', { n: name, r: tr(role) }) : tr('{n} ({r})', { n: name, r: tr(role) }))

function PairedCard({ space, uid }: { space: CoupleSpace; uid: string }) {
  const me1 = uid === space.partner1Uid
  return (
    <div className="card cpair">
      <span className="cpair-ic"><Icon name="heart" size={22} /></span>
      <div className="row-main">
        <b>{space.coupleName}</b>
        <small>{memberLine(space.partner1Name, space.partner1Role, me1)} · {memberLine(space.partner2Name ?? '', space.partner2Role ?? 'Pasangan', !me1)}</small>
      </div>
      <span className="pill tone strong" style={{ ['--c' as string]: 'var(--mint)' }}>{tr('Terhubung')}</span>
    </div>
  )
}

function InviteCard({ space, onJoin, onSimulate, notify }: { space: CoupleSpace; onJoin: () => void; onSimulate?: () => Promise<boolean>; notify: (m: string, t?: 'ok' | 'err' | 'info') => void }) {
  const link = `https://drack.site/join?code=${space.inviteCode}`
  const copy = async (text: string, msg: string) => { try { await navigator.clipboard.writeText(text); notify(msg, 'ok') } catch { notify(tr('Salin gagal. Salin kode secara manual.'), 'err') } }
  const share = async () => {
    const text = tr('Gabung ke ruang pasangan kita di DRACK Wallet. Kode undangan: {c}', { c: space.inviteCode })
    if (navigator.share) { try { await navigator.share({ title: 'DRACK Wallet', text, url: link }); return } catch (e) { if ((e as Error).name === 'AbortError') return } }
    await copy(`${text}\n${link}`, tr('Tautan undangan disalin'))
  }
  return (
    <div className="card cinvite" data-testid="invite-card">
      <div className="cinvite-top">
        <div className="row-main"><b>{tr('Menunggu pasangan bergabung')}</b><small>{space.coupleName}</small></div>
        <span className="pill tone strong" style={{ ['--c' as string]: 'var(--amber)' }}>{tr('Menunggu')}</span>
      </div>
      <span className="label" id="inv-label">{tr('Kode undangan')}</span>
      <button type="button" className="cinvite-code" aria-labelledby="inv-label" aria-describedby="inv-hint" onClick={() => void copy(space.inviteCode, tr('Kode undangan disalin'))} data-testid="invite-code">{space.inviteCode}</button>
      <p className="muted" id="inv-hint">{tr('Kirim kode atau tautan ini ke pasangan. Sambil menunggu, Anda sudah bisa mencatat di sini.')}</p>
      <div className="cinvite-acts">
        <button type="button" className="btn primary" onClick={() => void share()} id="btn-share-invite">{tr('Bagikan')}</button>
        <button type="button" className="btn ghost" onClick={() => void copy(link, tr('Tautan undangan disalin'))} id="btn-copy-invite">{tr('Salin tautan')}</button>
        <button type="button" className="btn quiet" onClick={onJoin} id="btn-join-code">{tr('Punya kode dari pasangan? Gabung')}</button>
        {onSimulate && <button type="button" className="btn quiet" onClick={() => void onSimulate()} id="btn-demo-partner">{tr('Demo: pasangan bergabung')}</button>}
      </div>
    </div>
  )
}

function RoleChips({ value, onChange }: { value: string; onChange: (r: string) => void }) {
  return (
    <div className="field"><span className="label" id="role-label">{tr('Peran Anda')}</span>
      <div className="chiprow" role="group" aria-labelledby="role-label">
        {ROLES.map((r) => <button type="button" key={r} className={'fchip' + (value === r ? ' on' : '')} aria-pressed={value === r} onClick={() => onChange(r)}>{tr(r)}</button>)}
      </div>
    </div>
  )
}

type Prev = { s: 'idle' } | { s: 'loading' } | { s: 'ok'; p: InvitePreview } | { s: 'none' } | { s: 'err' }

function JoinForm({ actions, defaultName, initialCode, onDone }: { actions: CoupleActions; defaultName: string; initialCode: string; onDone: () => void }) {
  const [input, setInput] = useState(initialCode)
  const [name, setName] = useState(defaultName)
  const [role, setRole] = useState('Istri')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [prev, setPrev] = useState<Prev>({ s: 'idle' })
  const code = parseInviteCode(input)
  useEffect(() => {
    if (!code) { setPrev({ s: 'idle' }); return }
    setPrev({ s: 'loading' })
    let stale = false
    const t = setTimeout(() => { actions.preview(code).then((p) => !stale && setPrev(p ? { s: 'ok', p } : { s: 'none' })).catch(() => !stale && setPrev({ s: 'err' })) }, 350)
    return () => { stale = true; clearTimeout(t) }
  }, [code, actions])
  const submit = async () => {
    setError('')
    if (!name.trim()) { setError(tr('Isi nama panggilan Anda.')); return }
    if (!code) { setError(tr('Kode tidak valid. Bentuknya DW- lalu 8 huruf/angka, contoh DW-AB23CD45.')); return }
    setBusy(true)
    const id = await actions.join(input, name, role)
    setBusy(false)
    if (id) { sessionStorage.removeItem(JOIN_KEY); onDone() }
  }
  return (
    <form onSubmit={(e) => { e.preventDefault(); void submit() }}>
      <div className="field"><label htmlFor="cj-code">{tr('Kode undangan')}</label>
        <input id="cj-code" className="cinvite-input" autoFocus autoCapitalize="characters" autoComplete="off" spellCheck={false} placeholder="DW-AB23CD45" aria-invalid={!!input.trim() && !code || undefined} aria-describedby="cj-prev"
          value={input} onChange={(e) => { setInput(e.target.value); setError('') }} />
        <div className="hint" id="cj-prev" role="status">
          {input.trim() && !code && tr('Kode tidak valid. Bentuknya DW- lalu 8 huruf/angka, contoh DW-AB23CD45.')}
          {code && prev.s === 'loading' && tr('Memeriksa kode…')}
          {code && prev.s === 'ok' && (prev.p.isFull ? tr('Ruang ini sudah berisi 2 akun.') : tr('Diundang oleh {n} ke ruang "{r}"', { n: prev.p.partner1Name || tr('Pasangan'), r: prev.p.coupleName }))}
          {code && prev.s === 'none' && tr('Kode tidak ditemukan. Cek lagi kode dari pasangan.')}
          {code && prev.s === 'err' && tr('Kode belum bisa diperiksa. Coba lagi nanti.')}
        </div>
      </div>
      <div className="field"><label htmlFor="cj-name">{tr('Nama panggilan Anda')}</label><input id="cj-name" maxLength={60} value={name} onChange={(e) => { setName(e.target.value); setError('') }} /></div>
      <RoleChips value={role} onChange={setRole} />
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button type="submit" className="btn primary" disabled={busy || (prev.s === 'ok' && prev.p.isFull)} id="btn-join-couple">{busy && <span className="spinner" />}{tr('Gabung')}</button></div>
    </form>
  )
}

function CreateForm({ actions, defaultName }: { actions: CoupleActions; defaultName: string }) {
  const [spaceName, setSpaceName] = useState(tr(DEFAULT_COUPLE_NAME))
  const [name, setName] = useState(defaultName)
  const [role, setRole] = useState('Suami')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async () => {
    setError('')
    if (!name.trim()) { setError(tr('Isi nama panggilan Anda.')); return }
    setBusy(true)
    await actions.create(spaceName, name, role)
    setBusy(false)
  }
  return (
    <form onSubmit={(e) => { e.preventDefault(); void submit() }}>
      <div className="field"><label htmlFor="cc-space">{tr('Nama ruang')}</label><input id="cc-space" maxLength={60} placeholder={tr(DEFAULT_COUPLE_NAME)} value={spaceName} onChange={(e) => setSpaceName(e.target.value)} /></div>
      <div className="field"><label htmlFor="cc-name">{tr('Nama panggilan Anda')}</label><input id="cc-name" maxLength={60} value={name} onChange={(e) => { setName(e.target.value); setError('') }} /></div>
      <RoleChips value={role} onChange={setRole} />
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button type="submit" className="btn primary" disabled={busy} id="btn-create-couple">{busy && <span className="spinner" />}{tr('Buat ruang')}</button></div>
    </form>
  )
}

function StartScreen({ actions, defaultName, email }: { actions: CoupleActions; defaultName: string; email: string | null }) {
  const [initial] = useState(pendingCode)
  useEffect(() => { sessionStorage.removeItem(JOIN_KEY) }, []) // dipakai sekali
  const [mode, setMode] = useState<'create' | 'join'>(initial ? 'join' : 'create')
  return (
    <>
      <PageHead title={tr('Ruang Pasangan')} sub={tr('Satu ruang untuk berdua')} />
      <div className="cstart">
        <div className="card cstart-intro">
          <span className="cpair-ic"><Icon name="heart" size={22} /></span>
          <h3>{tr('Satu ruang untuk berdua')}</h3>
          <p className="muted">{tr('Catat kas bersama, target impian, dan daftar belanja dengan pasangan.')}</p>
          <ol>
            <li>{tr('Salah satu membuat ruang.')}</li>
            <li>{tr('Kirim kode undangan ke pasangan.')}</li>
            <li>{tr('Pasangan pilih Punya kode, lalu masukkan kodenya.')}</li>
          </ol>
          {email && <p className="muted">{tr('Masuk sebagai {n}', { n: email })}</p>}
        </div>
        <div className="card">
          <Seg label={tr('Pilihan ruang pasangan')} value={mode} onChange={setMode} options={[{ v: 'create', label: tr('Buat ruang') }, { v: 'join', label: tr('Punya kode') }]} />
          {mode === 'create' ? <CreateForm actions={actions} defaultName={defaultName} /> : <JoinForm actions={actions} defaultName={defaultName} initialCode={initial ?? ''} onDone={() => {}} />}
          <p className="muted ccenter">{tr('Satu ruang hanya untuk 2 akun: Anda dan pasangan.')}</p>
        </div>
      </div>
    </>
  )
}
