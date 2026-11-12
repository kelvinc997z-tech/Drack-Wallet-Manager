import { useCallback, useEffect, useMemo, useState } from 'react'
import { onAuthStateChanged, signOut as fbSignOut, updateProfile, type User } from 'firebase/auth'
import { auth, db, EMAIL_OTP_ENABLED, isFirebaseConfigured, OTP_REQUIRED_SINCE } from './firebase'
import { clearIndexedDbPersistence, terminate, waitForPendingWrites } from 'firebase/firestore'
import { AppCtx, type AppCtxValue, type AppUser, type Notice, type View } from './ctx'
import { demoBackend, firestoreBackend } from './data/backend'
import { useWallet } from './data/useWallet'
import { allCategories, debtOwnedTxIds, deletionGroup, makeCategoryOf, wealth as calcWealth } from './ledger'
import type { Tx, TxType } from './types'
import { Icon, Logo, type UiIcon } from './icons'
import { Confirm, Island, Modal, syncInfo } from './components/ui'
import { TxModal } from './components/TxModal'
import { ExportModal } from './components/ExportModal'
import { Login } from './views/Login'
import { VerifyEmail } from './views/VerifyEmail'
import { Overview } from './views/Overview'
import { Transactions } from './views/Transactions'
import { Analysis } from './views/Analysis'
import { Assets } from './views/Assets'
import { Settings } from './views/Settings'
import { Defi } from './views/Defi'
import { Debts } from './views/Debts'
import { MobileNav } from './components/MobileNav'
import { rp } from './format'
import { tr } from './i18n'

const NAV: { v: View; icon: UiIcon; label: string; short: string; hint?: string }[] = [
  { v: 'home', icon: 'home', label: 'Ringkasan', short: 'Ringkasan' },
  { v: 'list', icon: 'list', label: 'Transaksi', short: 'Transaksi' },
  { v: 'pie', icon: 'pie', label: 'Analisis', short: 'Analisis', hint: 'Kategori, tren & anggaran' },
  { v: 'wallet', icon: 'wallet', label: 'Rekening & Kantong', short: 'Aset' },
  { v: 'debts', icon: 'cash', label: 'Utang & Piutang', short: 'Utang', hint: 'Cicilan & jatuh tempo' },
  { v: 'defi', icon: 'card', label: 'DeFi Wallet', short: 'DeFi', hint: 'Pantau aset kripto' },
  { v: 'settings', icon: 'settings', label: 'Akun', short: 'Akun', hint: 'Pengaturan & kategori' },
]

/** Tab bawah di HP: tiga tab utama; sisanya dibagikan sebagai kartu dari tombol Menu. */
const MAIN_TABS: View[] = ['home', 'list', 'wallet']

const toAppUser = (u: User): AppUser => ({ uid: u.uid, email: u.email, displayName: u.displayName, emailVerified: u.emailVerified, demo: false, createdAt: Date.parse(u.metadata.creationTime ?? '') || 0 })
const DEMO_USER: AppUser = { uid: 'demo', email: 'demo@drack.app', displayName: 'Demo', emailVerified: true, demo: true }

export default function App() {
  const [dark, setDark] = useState(() => localStorage.getItem('drack_theme') !== 'light')
  const [user, setUser] = useState<AppUser | null>(null)
  const [authReady, setAuthReady] = useState(!isFirebaseConfigured)
  const [notice, setNotice] = useState<Notice | null>(null)

  useEffect(() => {
    document.body.classList.toggle('light', !dark)
    document.querySelector('meta[name=theme-color]')?.setAttribute('content', dark ? '#000000' : '#F1F5F9')
    localStorage.setItem('drack_theme', dark ? 'dark' : 'light')
  }, [dark])

  useEffect(() => {
    if (!auth) {
      if (sessionStorage.getItem('drack_demo') === '1' || new URLSearchParams(location.search).has('demo')) setUser(DEMO_USER)
      return
    }
    return onAuthStateChanged(auth, (u) => { setUser(u ? toAppUser(u) : null); setAuthReady(true) })
  }, [])

  // Pesan diterjemahkan di sini, jadi teks dari lapisan data (useWallet, ledger) ikut berganti bahasa
  const notify = useCallback((message: string, tone: Notice['tone'] = 'info', action?: Notice['action']) => setNotice({ id: Date.now(), message: tr(message), tone, action: action && { ...action, label: tr(action.label) } }), [])
  // Pendaftaran baru wajib OTP dulu; akun lama yang belum terverifikasi boleh menyusul dari halaman Akun
  const needsOtp = EMAIL_OTP_ENABLED && !!user && !user.demo && !user.emailVerified && !!user.email && (user.createdAt ?? 0) >= OTP_REQUIRED_SINCE
  const refreshUser = useCallback(async () => {
    const u = auth?.currentUser
    if (!u) return
    await u.reload(); await u.getIdToken(true)
    setUser(toAppUser(u))
  }, [])
  /** Nama panggilan: disimpan di profil Firebase Auth (sama untuk web & HP); di mode demo hanya di sesi ini. */
  const updateDisplayName = useCallback(async (name: string): Promise<{ ok: true } | { ok: false; message: string }> => {
    const clean = name.replace(/\s+/g, ' ').trim()
    if (!clean) return { ok: false, message: tr('Nama tidak boleh kosong') }
    if (clean.length > 40) return { ok: false, message: tr('Nama maksimal 40 karakter') }
    if (user?.demo || !auth?.currentUser) { setUser((u) => (u ? { ...u, displayName: clean } : u)); return { ok: true } }
    try { await updateProfile(auth.currentUser, { displayName: clean }); await refreshUser(); return { ok: true } }
    catch { return { ok: false, message: tr('Nama gagal disimpan. Periksa koneksi lalu coba lagi.') } }
  }, [user?.demo, refreshUser])
  // Data akun baru dimuat setelah email terverifikasi
  const backend = useMemo(() => (!user || needsOtp ? null : user.demo || !db ? demoBackend() : firestoreBackend(db, user.uid)), [user, needsOtp])
  const { data, ready, sync, actions } = useWallet(backend, (m) => notify(m, 'err'))

  const signOut = useCallback(async () => {
    sessionStorage.removeItem('drack_demo')
    if (!auth || !user || user.demo) { setUser(null); return }
    // Kirim perubahan tertunda dulu (maks. 8 dtk), lalu hapus cache data akun dari peramban ini
    if (db) await Promise.race([waitForPendingWrites(db).catch(() => {}), new Promise((r) => setTimeout(r, 8000))])
    await fbSignOut(auth)
    if (db) { try { await terminate(db); await clearIndexedDbPersistence(db) } catch { /* cache tetap terlindungi aturan akses */ } }
    location.reload()
  }, [user])

  // Keamanan: keluar otomatis setelah 30 menit tanpa aktivitas (peringatan 1 menit sebelumnya)
  useEffect(() => {
    if (!user || user.demo) return
    const IDLE_MS = 30 * 60 * 1000, WARN_MS = 60 * 1000
    let last = Date.now(), warned = false
    const bump = () => { last = Date.now(); warned = false }
    const events = ['pointerdown', 'keydown', 'wheel', 'touchstart', 'visibilitychange'] as const
    events.forEach((e) => window.addEventListener(e, bump, { passive: true }))
    const timer = setInterval(() => {
      const idle = Date.now() - last
      if (idle >= IDLE_MS) { clearInterval(timer); sessionStorage.setItem('drack_idle_logout', '1'); void signOut() }
      else if (!warned && idle >= IDLE_MS - WARN_MS) { warned = true; notify(tr('Sesi akan berakhir dalam 1 menit karena tidak ada aktivitas.'), 'info') }
    }, 15_000)
    return () => { clearInterval(timer); events.forEach((e) => window.removeEventListener(e, bump)) }
  }, [user, signOut, notify])

  useEffect(() => {
    if (!user && sessionStorage.getItem('drack_idle_logout') === '1') {
      sessionStorage.removeItem('drack_idle_logout')
      notify(tr('Anda telah keluar otomatis karena tidak ada aktivitas selama 30 menit.'), 'info')
    }
  }, [user, notify])

  if (!authReady) return <Splash text={tr('Memeriksa sesi…')} />
  if (!user) return (<><div className="glow" /><Login onDemo={() => { sessionStorage.setItem('drack_demo', '1'); setUser(DEMO_USER) }} /><Island notice={notice} onDone={() => setNotice(null)} /></>)
  if (needsOtp) return (<><div className="glow" /><VerifyEmail email={user.email ?? ''} onSignOut={() => void signOut()} onVerified={async () => {
    await refreshUser(); notify(tr('Email terverifikasi. Selamat datang di DRACK Wallet!'), 'ok')
  }} /><Island notice={notice} onDone={() => setNotice(null)} /></>)
  return <Dashboard {...{ user, data, ready, sync, actions, notify, notice, setNotice, dark, setDark, signOut, refreshUser, updateDisplayName }} />
}

function Splash({ text }: { text: string }) {
  return <div className="splash"><div><Logo size={56} /><span className="spinner tint" />{text}</div></div>
}

type DashProps = Pick<AppCtxValue, 'user' | 'data' | 'ready' | 'sync' | 'actions' | 'notify' | 'dark' | 'signOut'> & {
  notice: Notice | null; setNotice: (n: Notice | null) => void; setDark: (d: boolean) => void; refreshUser: () => Promise<void>; updateDisplayName: AppCtxValue['updateDisplayName']
}

function Dashboard({ user, data, ready, sync, actions, notify, notice, setNotice, dark, setDark, signOut, refreshUser, updateDisplayName }: DashProps) {
  const [verifyOpen, setVerifyOpen] = useState(false)
  const [verifyBannerHidden, setVerifyBannerHidden] = useState(() => sessionStorage.getItem('drack_verify_banner') === '0')
  const showVerifyBanner = EMAIL_OTP_ENABLED && !user.demo && !user.emailVerified && !!user.email && !verifyBannerHidden
  const [view, setViewState] = useState<View>(() => (location.hash.slice(1) as View) || 'home')
  const [search, setSearch] = useState('')
  const [txModal, setTxModal] = useState<{ type?: TxType | 'TF'; edit?: Tx } | null>(null)
  const [exportModal, setExportModal] = useState<{ txs?: Tx[]; label?: string } | null>(null)
  const [del, setDel] = useState<Tx | null>(null)
  const setView = useCallback((v: View) => { setViewState(v); history.replaceState(null, '', '#' + v); window.scrollTo({ top: 0 }) }, [])
  useEffect(() => { const h = () => setViewState((location.hash.slice(1) as View) || 'home'); window.addEventListener('hashchange', h); return () => window.removeEventListener('hashchange', h) }, [])

  const categories = useMemo(() => allCategories(data), [data])
  const categoryOf = useMemo(() => makeCategoryOf(categories), [categories])
  const wealth = useMemo(() => calcWealth(data.accounts, data.pockets, data.txs), [data.accounts, data.pockets, data.txs])
  const debtTxIds = useMemo(() => debtOwnedTxIds(data), [data.debts, data.debtEntries]) // eslint-disable-line react-hooks/exhaustive-deps

  const ctx: AppCtxValue = {
    user, data, ready, sync, actions, categories, categoryOf, wealth, view, setView, search, setSearch, notify,
    openTx: (o) => {
      const e = o?.edit
      if (e && (e.isTransfer || e.transferId || e.pocketId != null)) {
        const linkedDebt = debtTxIds.has(e.id)
        notify(linkedDebt ? tr('Transaksi ini terhubung ke Utang & Piutang. Ubah dari menu Utang & Piutang.')
          : e.pocketId != null ? tr('Setor/tarik kantong tidak bisa diubah. Hapus lalu catat ulang.')
          : tr('Transfer tidak bisa diubah. Hapus lalu catat ulang.'), 'err')
        return
      }
      setTxModal(o ?? {})
    }, openExport: (p) => setExportModal(p ?? {}), confirmDelete: setDel, openVerifyEmail: () => setVerifyOpen(true), updateDisplayName,
    dark, toggleTheme: () => setDark(!dark), signOut,
  }
  const si = syncInfo(sync)
  const initial = ((user.displayName || user.email || 'D').match(/[\p{L}\p{N}]/u)?.[0] ?? 'D').toUpperCase()
  const doDelete = () => {
    if (!del) return
    const victims = actions.deleteTx(del)
    setDel(null)
    notify(victims.length > 1 ? tr('Transfer dihapus (2 sisi)') : tr('Transaksi dihapus'), 'info', { label: tr('Urungkan'), run: () => actions.restoreTxs(victims) })
  }

  return (
    <AppCtx.Provider value={ctx}>
      <div className="glow" />
      <div className="app">
        <aside aria-label={tr('Navigasi utama')}>
          <div className="rail">
            <div className="brand" tabIndex={0} aria-label={'DRACK Wallet · ' + data.walletName}><Logo size={36} /><span className="tip"><b>{tr('DRACK Wallet')}</b><small>{tr(data.walletName)}</small></span></div>
            <div className="rail-nav">
              {NAV.map((n) => <button key={n.v} className={'nav' + (view === n.v ? ' on' : '')} onClick={() => setView(n.v)} aria-label={tr(n.label)} aria-current={view === n.v ? 'page' : undefined}><Icon name={n.icon} /><span className="tip" aria-hidden="true">{tr(n.label)}</span></button>)}
            </div>
            <div className="side-sep" />
            <div className="sync" tabIndex={0} aria-label={si.title + ' · ' + si.text}><span className={'dot' + (si.pulse ? ' pulse' : '')} style={{ background: si.color }} /><span className="tip" aria-hidden="true"><b>{si.title}</b><small>{si.text}</small></span></div>
            <button className="nav" onClick={() => setDark(!dark)} aria-label={dark ? tr('Ganti ke mode siang') : tr('Ganti ke mode malam')} id="rail-theme"><Icon name={dark ? 'sun' : 'moon'} /><span className="tip" aria-hidden="true">{dark ? tr('Mode siang') : tr('Mode malam')}</span></button>
            <button className="nav" onClick={signOut} aria-label={tr('Keluar')} id="rail-logout"><Icon name="logout" /><span className="tip" aria-hidden="true">{tr('Keluar')}</span></button>
          </div>
        </aside>
        <main>
          <header>
            <div className="hdr-brand"><Logo size={28} /><b>{tr('DRACK')}</b></div>
            <div className="search"><Icon name="search" /><input placeholder={tr('Cari transaksi, kategori, rekening…')} value={search} onChange={(e) => { setSearch(e.target.value); if (view !== 'list') setView('list') }} aria-label={tr('Cari transaksi')} /></div>
            <div className="hdr-right">
              <button className="toggle" onClick={() => setDark(!dark)} title={tr('Mode siang / malam')} aria-label={tr('Ganti mode siang/malam')}><i /></button>
              <button className="iconbtn hide-lg" onClick={() => setView('list')} aria-label={tr('Cari')}><Icon name="search" /></button>
              <button className="user" onClick={() => setView('settings')} aria-label={tr('Buka pengaturan akun')}><span className="avatar">{initial}</span><div><b>{user.displayName || tr(data.walletName)}</b><small>{user.email}</small></div></button>
            </div>
          </header>
          <div className="content">
            {sync.kind === 'error' && <div className="err" role="alert">{sync.message}</div>}
            {showVerifyBanner && (
              <div className="verify-banner" role="status">
                <span><b>{tr('Email belum terverifikasi.')}</b> {tr('Verifikasi')} {user.email} {tr('dengan kode OTP untuk mengamankan akun Anda.')}</span>
                <button className="btn primary sm" onClick={() => setVerifyOpen(true)} id="btn-verify-banner">{tr('Verifikasi sekarang')}</button>
                <button className="iconbtn sm" aria-label={tr('Sembunyikan')} onClick={() => { sessionStorage.setItem('drack_verify_banner', '0'); setVerifyBannerHidden(true) }}><Icon name="close" size={16} /></button>
              </div>
            )}
            {!ready ? <div className="empty loading" role="status"><span className="spinner lg" />{tr('Memuat data dari database…')}</div> : (
              <>
                {view === 'home' && <Overview />}
                {view === 'list' && <Transactions />}
                {view === 'pie' && <Analysis />}
                {view === 'wallet' && <Assets />}
                {view === 'debts' && <Debts />}
                {view === 'defi' && <Defi />}
                {view === 'settings' && <Settings />}
              </>
            )}
          </div>
        </main>
      </div>
      <MobileNav view={view} setView={setView} main={NAV.filter((n) => MAIN_TABS.includes(n.v))} more={NAV.filter((n) => !MAIN_TABS.includes(n.v))} />
      {txModal && <TxModal initial={txModal.type} edit={txModal.edit} onClose={() => setTxModal(null)} />}
      {exportModal && <ExportModal preset={exportModal} onClose={() => setExportModal(null)} />}
      {verifyOpen && user.email && (
        <Modal title={tr('Verifikasi email')} small onClose={() => setVerifyOpen(false)}>
          <VerifyEmail variant="modal" email={user.email} onSignOut={() => setVerifyOpen(false)} onVerified={async () => {
            await refreshUser(); setVerifyOpen(false); notify(tr('Email berhasil diverifikasi'), 'ok')
          }} />
        </Modal>
      )}
      {del && (
        <Confirm title={tr('Hapus transaksi?')} onClose={() => setDel(null)} onConfirm={doDelete} confirmId="btn-confirm-delete">
          {del.note || categoryOf(del.categoryId).name} · {rp(del.amount)}
          {deletionGroup(data.txs, del).length > 1 && <><br />{tr('Kedua sisi transfer akan ikut terhapus.')}</>}
          {debtTxIds.has(del.id) && <><br />{tr('Transaksi ini milik Utang & Piutang; catatan utang/piutangnya tidak ikut terhapus.')}</>}<br />{tr('Penghapusan juga berlaku di aplikasi HP.')}
        </Confirm>
      )}
      <Island notice={notice} onDone={() => setNotice(null)} />
    </AppCtx.Provider>
  )
}
