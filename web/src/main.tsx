import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'
import JoinLanding from './JoinLanding'
import Landing from './Landing'
import './styles.css'

// drack.site/        → landing page
// drack.site/app     → dasbor (masuk / daftar)
// drack.site/join    → halaman undangan ruang pasangan
const path = location.pathname.replace(/\/+$/, '') || '/'
const page = path === '/join' ? <JoinLanding /> : path === '/app' || path === '/masuk' || path.startsWith('/app/') ? <App /> : <Landing />

createRoot(document.getElementById('root')!).render(<StrictMode>{page}</StrictMode>)
