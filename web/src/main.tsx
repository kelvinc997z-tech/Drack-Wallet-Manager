import { StrictMode, type ReactElement } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'
import JoinLanding from './JoinLanding'
import Privacy from './Privacy'
import Terms from './Terms'
import Landing from './Landing'
import Keamanan from './info/Keamanan'
import HapusAkun from './info/HapusAkun'
import Izin from './info/Izin'
import Faq from './info/Faq'
import Rilis from './info/Rilis'
import Kontak from './info/Kontak'
import './styles.css'
import { useLang } from './i18n'

// drack.site/        → landing page
// drack.site/app     → dasbor (masuk / daftar)
// drack.site/join    → halaman undangan ruang pasangan
const path = location.pathname.replace(/\/+$/, '') || '/'
const PAGES: Record<string, () => ReactElement> = {
  '/join': JoinLanding,
  '/privasi': Privacy, '/privacy': Privacy,
  '/syarat': Terms, '/terms': Terms,
  '/keamanan': Keamanan, '/security': Keamanan,
  '/hapus-akun': HapusAkun, '/delete-account': HapusAkun,
  '/izin': Izin, '/permissions': Izin,
  '/faq': Faq,
  '/rilis': Rilis, '/changelog': Rilis,
  '/kontak': Kontak, '/contact': Kontak,
}
const Page = PAGES[path] ?? (path === '/app' || path === '/masuk' || path.startsWith('/app/') ? App : Landing)
const page = <Page />

/** Saat bahasa diganti, seluruh halaman dirender ulang dengan teks baru. */
function Root() {
  const lang = useLang()
  return <div key={lang} style={{ display: 'contents' }}>{page}</div>
}

createRoot(document.getElementById('root')!).render(<StrictMode><Root /></StrictMode>)
