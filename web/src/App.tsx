import { useCallback, useEffect, useMemo, useState } from 'react'
import type { User } from '@supabase/supabase-js'
import { EMAIL_OTP_ENABLED, isBackendConfigured, supabase } from './supabase'
import { AppCtx, type AppCtxValue, type AppUser, type Notice, type View } from './ctx'
import { demoBackend, supabaseBackend } from './data/backend'
import { useWallet } from './data/useWallet'
import { allCategories, debtOwnedTxIds, deletionGroup, makeCategoryOf, wealth as calcWealth } from './ledger'
import type { Tx, TxType } from './types'
import { Icon, Logo, type UiIcon } from './icons'
import { Avatar } from './components/Avatar'
import { Confirm, Island, Modal, syncInfo } from './components/ui'
import { TxModal } from './components/TxModal'
import { ExportModal } from './components/ExportModal'
import { Login } from './views/Login'
import { VerifyEmail } from './views/VerifyEmail'
import { VerifiedDone, useVerifiedDone } from './components/VerifiedDone'
import { ResetPassword } from './views/ResetPassword'
import { Overview } from './views/Overview'
import { Transactions } from './views/Transactions'
import { Analysis } from './views/Analysis'
import { Assets } from './views/Assets'
import { Settings } from './views/Settings'
import { Defi } from './views/Defi'
import { Debts } from './views/Debts'
import { Couple } from './views/Couple'
import { Planner } from './views/Planner'
import { MobileNav } from './components/MobileNav'
import { activeTheme, applyTheme, baseThemeId } from './data/themes'
import { useIsNight } from './useLocalWeather'
import { NatureSky } from './NatureSky'
import { refreshFx, setPrefs, usePrefs } from './data/prefs'
import { rp } from './format'
import { tr } from './i18n'
import { switchTheme } from './themeTransition'
import { usePro } from './data/pro'
import { ProLocked, UpgradeModal } from './components/Upgrade'

const NAV: { v: View; icon: UiIcon; label: string; short: string; hint?: string }[] = [
  { v: 'home', icon: 'home', label: 'Ringkasan', short: 'Ringkasan' },
  { v: 'list', icon: 'list', label: 'Transaksi', short: 'Transaksi' },
  { v: 'planner', icon: 'calendar', label: 'Planner', short: 'Planner', hint: 'Tagihan & jatuh tempo' },
  { v: 'pie', icon: 'pie', label: 'Analisis', short: 'Analisis', hint: 'Kategori, tren & anggaran' },
  { v: 'wallet', icon: 'wallet', label: 'Rekening & Kantong', short: 'Aset' },
  { v: 'debts', icon: 'cash', label: 'Utang & Piutang', short: 'Utang', hint: 'Cicilan & jatuh tempo' },
  { v: 'couple', icon: 'heart', label: 'Pasangan', short: 'Pasangan', hint: 'Kas, impian & belanja berdua' },
  { v: 'defi', icon: 'bitcoin', label: 'DeFi Wallet', short: 'DeFi', hint: 'Pantau aset kripto' },
  { v: 'settings', icon: 'settings', label: 'Akun', short: 'Akun', hint: 'Pengaturan & kategori' },
]

/** Tab bawah di HP: tiga tab utama; sisanya dibagikan sebagai kartu dari tombol Menu. */
const MAIN_TABS: View[] = ['home', 'list', 'wallet']

const toAppUser = (u: User): AppUser => {
  const m = (u.user_metadata ?? {}) as { display_name?: string; full_name?: string; name?: string }
  return { uid: u.id, email: u.email ?? null, displayName: m.display_name || m.full_name || m.name || null, emailVerified: Boolean(u.email_confirmed_at), demo: false, createdAt: Date.parse(u.created_at) || 0 }
}
const DEMO_USER: AppUser = { uid: 'demo', email: 'demo@drack.app', displayName: 'Demo', emailVerified: true, demo: true }

export default function App() {
  const [dark, setDark] = useState(() => localStorage.getItem('drack_theme') !== 'light')
  const [user, setUser] = useState<AppUser | null>(null)
  const doneInfo = useVerifiedDone()
  const [authReady, setAuthReady] = useState(!isBackendConfigured)
  // Dibaca sebelum Supabase membersihkan hash URL dari tautan email
  // token_hash: token baru dipakai saat kata sandi disimpan, jadi pemindai link di email tidak menghabiskannya
  const [recoveryToken] = useState(() => { const q = new URLSearchParams(location.search); return q.get('type') === 'recovery' ? q.get('token_hash') : null })
  const [recovery, setRecovery] = useState(() => /type=recovery/.test(location.hash) || Boolean(recoveryToken))
  const [linkError] = useState(() => new URLSearchParams(location.hash.slice(1) || location.search).get('error_description'))
  const [notice, setNotice] = useState<Notice | null>(null)

  useEffect(() => {
    document.body.classList.toggle('light', !dark)
    document.querySelector('meta[name=theme-color]')?.setAttribute('content', dark ? '#000000' : '#F1F5F9')
    localStorage.setItem('drack_theme', dark ? 'dark' : 'light')
  }, [dark])

  useEffect(() => {
    if (!supabase) {
      if (sessionStorage.getItem('drack_demo') === '1' || new URLSearchParams(location.search).has('demo')) setUser(DEMO_USER)
      return
    }
    // Hanya ganti objek user bila akunnya berganti, agar sinkronisasi tidak dimulai ulang setiap token diperbarui
    const set = (u: User | null) => setUser((prev) => (u ? (prev && prev.uid === u.id && prev.emailVerified === Boolean(u.email_confirmed_at) ? prev : toAppUser(u)) : null))
    void supabase.auth.getSession().then(({ data }) => { set(data.session?.user ?? null); setAuthReady(true) })
    const { data: sub } = supabase.auth.onAuthStateChange((event, session) => {
      if (event === 'PASSWORD_RECOVERY') setRecovery(true)
      set(session?.user ?? null)
      setAuthReady(true)
    })
    return () => sub.subscription.unsubscribe()
  }, [])

  // Pesan diterjemahkan di sini, jadi teks dari lapisan data (useWallet, ledger) ikut berganti bahasa
  const notify = useCallback((message: string, tone: Notice['tone'] = 'info', action?: Notice['action']) => setNotice({ id: Date.now(), message: tr(message), tone, action: action && { ...action, label: tr(action.label) } }), [])
  // Supabase tidak memberi sesi sebelum email terverifikasi (kode OTP di halaman daftar), jadi tidak ada gerbang di sini
  const needsOtp = false
  const refreshUser = useCallback(async () => {
    if (!supabase) return
    const { data } = await supabase.auth.getUser()
    if (data.user) setUser(toAppUser(data.user))
  }, [])
  /** Nama panggilan: disimpan di metadata akun Supabase (sama untuk web & HP); di mode demo hanya di sesi ini. */
  const updateDisplayName = useCallback(async (name: string): Promise<{ ok: true } | { ok: false; message: string }> => {
    const clean = name.replace(/\s+/g, ' ').trim()
    if (!clean) return { ok: false, message: tr('Nama tidak boleh kosong') }
    if (clean.length > 40) return { ok: false, message: tr('Nama maksimal 40 karakter') }
    if (user?.demo || !supabase) { setUser((u) => (u ? { ...u, displayName: clean } : u)); return { ok: true } }
    try {
      const { error } = await supabase.auth.updateUser({ data: { display_name: clean } })
      if (error) throw error
      await refreshUser(); return { ok: true }
    }
    catch { return { ok: false, message: tr('Nama gagal disimpan. Periksa koneksi lalu coba lagi.') } }
  }, [user?.demo, refreshUser])
  // Data akun baru dimuat setelah email terverifikasi
  const backend = useMemo(() => (!user || needsOtp ? null : user.demo || !supabase ? demoBackend() : supabaseBackend(supabase, user.uid)), [user, needsOtp])
  const { data, ready, sync, actions } = useWallet(backend, (m) => notify(m, 'err'))

  const signOut = useCallback(async () => {
    sessionStorage.removeItem('drack_demo')
    if (!supabase || !user || user.demo) { setUser(null); return }
    await supabase.auth.signOut().catch(() => {})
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
    if (linkError) notify(tr('Tautan dari email sudah kedaluwarsa atau sudah dipakai. Minta tautan baru.'), 'err')
  }, [linkError, notify])

  useEffect(() => {
    if (!user && sessionStorage.getItem('drack_idle_logout') === '1') {
      sessionStorage.removeItem('drack_idle_logout')
      notify(tr('Anda telah keluar otomatis karena tidak ada aktivitas selama 30 menit.'), 'info')
    }
  }, [user, notify])

  if (!authReady) return <Splash text={tr('Memeriksa sesi…')} />
  if (recovery) return (<><div className="glow" /><ResetPassword tokenHash={recoveryToken} onDone={() => { setRecovery(false); notify(tr('Kata sandi baru tersimpan.'), 'ok') }} /><Island notice={notice} onDone={() => setNotice(null)} /></>)
  if (doneInfo) return (<><div className="glow" /><VerifiedDone info={doneInfo} /></>)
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
  // Preferensi tampilan: berlangganan agar seluruh dasbor digambar ulang saat mata uang/kurs berganti
  const prefs = usePrefs()
  useEffect(() => { void refreshFx(prefs.currency, user.demo) }, [prefs.currency, user.demo])
  const [verifyBannerHidden, setVerifyBannerHidden] = useState(() => sessionStorage.getItem('drack_verify_banner') === '0')
  const showVerifyBanner = EMAIL_OTP_ENABLED && !user.demo && !user.emailVerified && !!user.email && !verifyBannerHidden
  const [view, setViewState] = useState<View>(() => (location.hash.slice(1) as View) || 'home')
  const [search, setSearch] = useState('')
  const [txModal, setTxModal] = useState<{ type?: TxType | 'TF'; edit?: Tx; accountId?: number } | null>(null)
  const [exportModal, setExportModal] = useState<{ txs?: Tx[]; label?: string } | null>(null)
  const [del, setDel] = useState<Tx | null>(null)
  const proSt = usePro(user.uid, user.demo)
  const [upgrade, setUpgrade] = useState<{ feature: string | null } | null>(null)
  const requirePro = (feature: string) => { if (proSt.pro) return true; setUpgrade({ feature }); return false }
  // Tema kustom: token warna di <body>; mode gelap/terang mengikuti tema. Ganti mode manual = lepas tema kustom.
  const night = useIsNight()
  const theme = activeTheme(prefs.theme, proSt.pro, { dark, night, custom: { accent: prefs.customAccent, bg: prefs.customBg } })
  useEffect(() => { applyTheme(theme); if (theme && theme.dark !== dark) setDark(theme.dark) }, [theme, dark, setDark])
  useEffect(() => () => applyTheme(null), [])
  // Thumbelina punya pasangan terang/gelap: tombol mode cukup berganti varian; tema lain dilepas seperti biasa
  const flipTheme = (e?: { clientX: number; clientY: number }) => switchTheme(() => { if (baseThemeId(prefs.theme) !== 'thumbelina') setPrefs({ theme: '' }); setDark(!dark) }, e)
  // Sambutan sekali untuk akun yang belum Pro (setelah status dimuat)
  useEffect(() => {
    if (!proSt.loaded || proSt.pro || user.demo) return
    const k = 'drack_pro_intro_' + user.uid
    try { if (localStorage.getItem(k)) return; localStorage.setItem(k, '1') } catch { return }
    setUpgrade({ feature: null })
  }, [proSt.loaded, proSt.pro, user.uid, user.demo])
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
    }, openExport: (p) => { if (requirePro('Ekspor')) setExportModal(p ?? {}) }, confirmDelete: (t) => {
      // Transaksi milik Utang & Piutang hanya dihapus lewat menu itu, agar catatan dan saldo tetap sinkron
      if (t && debtTxIds.has(t.id)) { notify(tr('Transaksi ini milik Utang & Piutang. Hapus dari menu Utang & Piutang.'), 'err'); return }
      setDel(t)
    }, openVerifyEmail: () => setVerifyOpen(true), updateDisplayName,
    dark, toggleTheme: flipTheme, signOut,
    pro: proSt.pro, requirePro,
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
      {theme?.fx === 'nature' && <NatureSky />}
      <div className="app">
        <main>
          <header className="topbar">
            <button className="tb-brand" onClick={() => setView('home')} aria-label={'DRACK Wallet · ' + data.walletName}>
              <Logo size={38} /><span><b>{tr('DRACK Wallet')}</b><small>{tr(data.walletName)}</small></span>
            </button>
            <nav className="tnav" aria-label={tr('Navigasi utama')}>
              {NAV.map((n) => (
                <button key={n.v} className={view === n.v ? 'on' : ''} onClick={() => setView(n.v)} aria-label={tr(n.label)} aria-current={view === n.v ? 'page' : undefined} title={n.hint ? tr(n.hint) : tr(n.label)}>
                  <Icon name={n.icon} size={18} /><span>{tr(n.short)}</span>
                </button>
              ))}
            </nav>
            <div className="hdr-right">
              <div className="search"><Icon name="search" /><input placeholder={tr('Cari…')} value={search} onChange={(e) => { setSearch(e.target.value); if (view !== 'list') setView('list') }} aria-label={tr('Cari transaksi')} /></div>
              <button className="iconbtn hide-lg" onClick={() => setView('list')} aria-label={tr('Cari')}><Icon name="search" /></button>
              <button className="roundbtn" onClick={flipTheme} aria-label={dark ? tr('Ganti ke mode siang') : tr('Ganti ke mode malam')} title={dark ? tr('Mode siang') : tr('Mode malam')} id="rail-theme"><Icon name={dark ? 'sun' : 'moon'} size={18} /></button>
              <button className="user" onClick={() => setView('settings')} aria-label={tr('Buka pengaturan akun') + ' · ' + si.title} title={si.title + ' · ' + si.text}>
                <span className="avatar"><Avatar initial={initial} size={42} /><i className={'sync-dot' + (si.pulse ? ' pulse' : '')} style={{ background: si.color }} /></span>
              </button>
              {proSt.loaded && !proSt.pro && <button className="btn tb-pro" onClick={() => setUpgrade({ feature: null })} id="btn-upgrade-pro" aria-label={tr('Upgrade ke Pro')}><span aria-hidden="true">⭐</span><span>{tr('Upgrade Pro')}</span></button>}
              <button className="btn primary tb-new" onClick={() => ctx.openTx()} id="btn-new-tx"><Icon name="add" size={18} /><span>{tr('Baru')}</span></button>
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
                {view === 'planner' && (proSt.pro ? <Planner /> : <ProLocked feature="Planner" onUpgrade={() => setUpgrade({ feature: 'Planner' })} />)}
                {view === 'pie' && <Analysis />}
                {view === 'wallet' && <Assets />}
                {view === 'debts' && <Debts />}
                {view === 'couple' && (proSt.pro ? <Couple /> : <ProLocked feature="Ruang Pasangan" onUpgrade={() => setUpgrade({ feature: 'Ruang Pasangan' })} />)}
                {view === 'defi' && <Defi />}
                {view === 'settings' && <Settings />}
              </>
            )}
          </div>
        </main>
      </div>
      <MobileNav view={view} setView={setView} main={NAV.filter((n) => MAIN_TABS.includes(n.v))} more={NAV.filter((n) => !MAIN_TABS.includes(n.v))} />
      {txModal && <TxModal initial={txModal.type} edit={txModal.edit} accountId={txModal.accountId} onClose={() => setTxModal(null)} />}
      {exportModal && <ExportModal preset={exportModal} onClose={() => setExportModal(null)} />}
      {upgrade && <UpgradeModal feature={upgrade.feature} onClose={() => setUpgrade(null)} />}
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
<br />{tr('Penghapusan juga berlaku di aplikasi HP.')}
        </Confirm>
      )}
      <Island notice={notice} onDone={() => setNotice(null)} />
    </AppCtx.Provider>
  )
}
