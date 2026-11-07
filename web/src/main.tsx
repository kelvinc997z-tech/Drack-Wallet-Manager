import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'
import JoinLanding from './JoinLanding'
import './styles.css'

// drack.site/join?code=… → halaman undangan ruang pasangan; selain itu dasbor
const isJoin = location.pathname.replace(/\/+$/, '') === '/join'

createRoot(document.getElementById('root')!).render(<StrictMode>{isJoin ? <JoinLanding /> : <App />}</StrictMode>)
