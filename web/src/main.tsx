import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'
import JoinLanding from './JoinLanding'
import Privacy from './Privacy'
import Terms from './Terms'
import Landing from './Landing'
import './styles.css'
import { useLang } from './i18n'

// drack.site/        → landing page
// drack.site/app     → dasbor (masuk / daftar)
// drack.site/join    → halaman undangan ruang pasangan
const path = location.pathname.replace(/\/+$/, '') || '/'
const page = path === '/join' ? <JoinLanding /> : path === '/privasi' || path === '/privacy' ? <Privacy /> : path === '/syarat' || path === '/terms' ? <Terms /> : path === '/app' || path === '/masuk' || path.startsWith('/app/') ? <App /> : <Landing />

/** Saat bahasa diganti, seluruh halaman dirender ulang dengan teks baru. */
function Root() {
  const lang = useLang()
  return <div key={lang} style={{ display: 'contents' }}>{page}</div>
}

createRoot(document.getElementById('root')!).render(<StrictMode><Root /></StrictMode>)
