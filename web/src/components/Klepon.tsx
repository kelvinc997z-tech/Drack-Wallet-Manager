import { useEffect, useRef, useState } from 'react'
import type { ChatSession } from 'firebase/ai'
import { analyze, ask, localReport, startChat, type KleponReport, type MonthStats } from '../data/klepon'
import { useApp } from '../ctx'
import { hasAppCheck } from '../firebase'

const Spark = ({ size = 18 }: { size?: number }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden="true">
    <path d="M12 3v4M12 17v4M3 12h4M17 12h4M6 6l2.5 2.5M15.5 15.5 18 18M6 18l2.5-2.5M15.5 8.5 18 6" />
  </svg>
)
const TONE: Record<string, string> = { 'Sangat Sehat': 'var(--mint)', Sehat: 'var(--mint)', 'Perlu Perhatian': 'var(--amber)', Waspada: 'var(--coral)' }
const SUGGEST = ['Kategori mana yang paling boros?', 'Berapa aman dipakai per hari?', 'Bagaimana cara menabung 20%?']

type Msg = { who: 'me' | 'ai'; text: string }

/** Kartu Klepon 1.0: analisis kesehatan keuangan + tanya jawab lanjutan untuk bulan yang dipilih. */
export function KleponCard({ stats, compact }: { stats: MonthStats; compact?: boolean }) {
  const { user, setView } = useApp()
  const key = `klepon:${user.uid}:${stats.monthName}:${stats.income}:${stats.expense}`
  const [report, setReport] = useState<KleponReport | null>(() => { try { const s = sessionStorage.getItem(key); return s ? JSON.parse(s) : null } catch { return null } })
  const [busy, setBusy] = useState(false)
  const [msgs, setMsgs] = useState<Msg[]>([])
  const [q, setQ] = useState('')
  const [thinking, setThinking] = useState(false)
  const chat = useRef<ChatSession | null>(null)
  const list = useRef<HTMLDivElement>(null)

  // Data bulan berubah → laporan & obrolan lama tidak berlaku
  useEffect(() => {
    try { const s = sessionStorage.getItem(key); setReport(s ? JSON.parse(s) : null) } catch { setReport(null) }
    setMsgs([]); chat.current = null
  }, [key])
  useEffect(() => { list.current?.scrollTo({ top: list.current.scrollHeight, behavior: 'smooth' }) }, [msgs, thinking])

  const run = async () => {
    setBusy(true)
    const r = user.demo ? localReport(stats) : await analyze(stats)
    setReport(r); setBusy(false)
    try { sessionStorage.setItem(key, JSON.stringify(r)) } catch { /* penuh */ }
  }

  const send = async (text: string) => {
    const t = text.trim()
    if (!t || thinking) return
    setQ(''); setMsgs((m) => [...m, { who: 'me', text: t }]); setThinking(true)
    try {
      if (user.demo) throw new Error('demo')
      chat.current ??= startChat(stats)
      if (!chat.current) throw new Error('AI tidak tersedia')
      const a = await ask(chat.current, t)
      setMsgs((m) => [...m, { who: 'ai', text: a || 'Maaf, saya belum bisa menjawab itu.' }])
    } catch {
      chat.current = null
      setMsgs((m) => [...m, { who: 'ai', text: user.demo ? 'Tanya jawab Klepon tersedia setelah masuk dengan akun Anda.' : !hasAppCheck ? 'Tanya jawab Klepon di website sedang disiapkan. Sementara itu, gunakan Analisis di atas atau Klepon di aplikasi HP.' : 'Klepon sedang tidak dapat dihubungi. Periksa koneksi lalu coba lagi.' }])
    } finally { setThinking(false) }
  }

  return (
    <div className={'card klepon ' + (compact ? 'c12' : 'c12')}>
      <div className="hd">
        <div className="ico klepon-ic"><Spark /></div>
        <div><h3>Klepon 1.0 · Analisis Keuangan</h3><div className="muted">Asisten AI · {stats.monthName}</div></div>
        <div style={{ marginLeft: 'auto', display: 'flex', gap: 8 }}>
          {compact && report && <button className="btn ghost sm" onClick={() => setView('pie')}>Tanya Klepon</button>}
          <button className="btn primary sm" onClick={run} disabled={busy} id="btn-klepon">
            {busy ? <span className="spinner" /> : <Spark size={15} />}{report ? 'Analisis ulang' : 'Analisis dengan Klepon'}
          </button>
        </div>
      </div>

      {busy && <div className="klepon-thinking"><span /><span /><span /><b>Klepon sedang berpikir…</b></div>}

      {!busy && !report && (
        <div className="klepon-empty">Klepon membaca pemasukan, pengeluaran, dan kategori terbesar Anda bulan ini, lalu memberi status kesehatan keuangan dan saran yang bisa langsung dijalankan.</div>
      )}

      {!busy && report && (
        <div className="klepon-body">
          <div className="klepon-top">
            <div className="klepon-status" style={{ ['--tone' as string]: TONE[report.healthStatus] ?? 'var(--sky)' }}><small>Status</small><b>{report.healthStatus}</b></div>
            <div className="klepon-status"><small>Rasio tabungan</small><b>{report.savingsRate}</b></div>
            <p className="klepon-summary">{report.summary}</p>
          </div>
          {!compact && (
            <div className="klepon-cols">
              <div><h4>Pengamatan</h4><ul>{report.topCategoryObservations.map((o, i) => <li key={i}>{o}</li>)}</ul></div>
              <div><h4>Rekomendasi</h4><ol>{report.recommendations.map((o, i) => <li key={i}>{o}</li>)}</ol></div>
            </div>
          )}
          {compact && <div className="klepon-reco"><b>Saran utama:</b> {report.recommendations[0]}</div>}
          <div className="klepon-src">{report.source === 'ai' ? 'Dibuat oleh Klepon 1.0 (Gemini) dari data akun Anda' : user.demo ? 'Mode demo · analisis cepat di perangkat' : hasAppCheck ? 'Analisis cepat di perangkat (AI tidak terjangkau saat ini)' : 'Analisis cepat di perangkat'} · bukan nasihat keuangan profesional</div>
        </div>
      )}

      {!compact && (
        <div className="klepon-chat">
          {msgs.length > 0 && (
            <div className="klepon-msgs" ref={list}>
              {msgs.map((m, i) => <div key={i} className={'kbub ' + m.who}>{m.text}</div>)}
              {thinking && <div className="kbub ai typing"><span /><span /><span /></div>}
            </div>
          )}
          {msgs.length === 0 && <div className="klepon-chips">{SUGGEST.map((s) => <button key={s} onClick={() => send(s)}>{s}</button>)}</div>}
          <form className="klepon-input" onSubmit={(e) => { e.preventDefault(); void send(q) }}>
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Tanya Klepon tentang keuangan bulan ini…" maxLength={300} aria-label="Pertanyaan untuk Klepon" />
            <button className="btn primary sm" disabled={!q.trim() || thinking} type="submit">Kirim</button>
          </form>
        </div>
      )}
    </div>
  )
}
