import { useEffect, useRef, useState } from 'react'
import { analyze, ask, KleponError, kleponAiAvailable, localReport, startChat, type KleponChat, type KleponReport, type MonthStats, type Priority, type Verdict } from '../data/klepon'
import { useApp } from '../ctx'
import { CardHead, Empty } from './ui'
import { rp, rpShort } from '../format'
import { tr } from '../i18n'

const Spark = ({ size = 18 }: { size?: number }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden="true">
    <path d="M12 3v4M12 17v4M3 12h4M17 12h4M6 6l2.5 2.5M15.5 15.5 18 18M6 18l2.5-2.5M15.5 8.5 18 6" />
  </svg>
)
const TONE: Record<string, string> = { 'Sangat Sehat': 'var(--mint)', Sehat: 'var(--mint)', 'Perlu Perhatian': 'var(--amber)', Waspada: 'var(--coral)' }
const VERDICT: Record<Verdict, string> = { Wajar: 'var(--mint)', 'Perlu dikurangi': 'var(--amber)', Boros: 'var(--coral)' }
const PRIO: Record<Priority, string> = { Tinggi: 'var(--coral)', Sedang: 'var(--amber)', Rendah: 'var(--sky)' }
const SUGGEST = ['Kategori mana yang paling boros?', 'Berapa aman dipakai per hari?', 'Buatkan rencana hemat 3 langkah']
const pct = (v: number | null, digits = 0) => (v == null ? '-' : `${v >= 0 ? '+' : '−'}${Math.abs(v).toFixed(digits)}%`)

function Gauge({ score, tone }: { score: number; tone: string }) {
  const r = 34, c = 2 * Math.PI * r
  return (
    <svg width="88" height="88" viewBox="0 0 88 88" className="k-gauge" role="img" aria-label={tr('Skor kesehatan {s} dari 100', { s: score })}>
      <circle cx="44" cy="44" r={r} fill="none" stroke="var(--card2)" strokeWidth="8" />
      <circle cx="44" cy="44" r={r} fill="none" stroke={tone} strokeWidth="8" strokeLinecap="round" strokeDasharray={`${(score / 100) * c} ${c}`} transform="rotate(-90 44 44)" style={{ transition: 'stroke-dasharray .8s cubic-bezier(.2,.9,.3,1)' }} />
      <text x="44" y="42" textAnchor="middle" fontSize="22" fontWeight="800" fill="var(--ink)">{score}</text>
      <text x="44" y="58" textAnchor="middle" fontSize="10" fill="var(--dim)">/100</text>
    </svg>
  )
}

type Msg = { who: 'me' | 'ai'; text: string }

/** Kartu Klepon 1.0: analisis keuangan terstruktur + tanya jawab lanjutan untuk bulan yang dipilih. */
export function KleponCard({ stats, compact }: { stats: MonthStats; compact?: boolean }) {
  const { user, setView } = useApp()
  const key = `klepon2:${user.uid}:${stats.monthName}:${stats.income}:${stats.expense}`
  const load = () => { try { const s = sessionStorage.getItem(key); return s ? (JSON.parse(s) as KleponReport) : null } catch { return null } }
  const [report, setReport] = useState<KleponReport | null>(load)
  const [busy, setBusy] = useState(false)
  const [msgs, setMsgs] = useState<Msg[]>([])
  const [q, setQ] = useState('')
  const [thinking, setThinking] = useState(false)
  const chat = useRef<KleponChat | null>(null)
  const list = useRef<HTMLDivElement>(null)

  useEffect(() => { setReport(load()); setMsgs([]); chat.current = null }, [key]) // eslint-disable-line react-hooks/exhaustive-deps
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
      setMsgs((m) => [...m, { who: 'ai', text: a || tr('Maaf, saya belum bisa menjawab itu.') }])
    } catch (e) {
      chat.current = null
      setMsgs((m) => [...m, { who: 'ai', text: user.demo ? tr('Tanya jawab Klepon tersedia setelah masuk dengan akun Anda.') : e instanceof KleponError ? e.message : !kleponAiAvailable() ? tr('Tanya jawab Klepon di website sedang disiapkan. Sementara itu, gunakan analisis di atas atau Klepon di aplikasi HP.') : tr('Klepon sedang tidak dapat dihubungi. Periksa koneksi lalu coba lagi.') }])
    } finally { setThinking(false) }
  }

  const m = report?.metrics
  const tone = m ? TONE[m.status] ?? 'var(--sky)' : 'var(--sky)'
  const totalImpact = report?.recommendations.reduce((s, r) => s + (r.impactRp || 0), 0) ?? 0

  return (
    <div className="card klepon c12">
      <CardHead tileClass="klepon-ic" icon={<Spark />} title={tr('Klepon 1.0 · Analisis Keuangan')} sub={'Asisten AI · ' + stats.monthName}>
        {compact && report && <button className="btn ghost sm" onClick={() => setView('pie')}>{tr('Lihat analisis lengkap')}</button>}
        <button className="btn primary sm" onClick={run} disabled={busy} id="btn-klepon">
          {busy ? <span className="spinner" /> : <Spark size={15} />}{report ? tr('Analisis ulang') : tr('Analisis dengan Klepon')}
        </button>
      </CardHead>

      {busy && <div className="klepon-thinking"><span /><span /><span /><b>{tr('Klepon sedang menganalisis pemasukan & pengeluaran…')}</b></div>}

      {!busy && !report && (
        <div className="klepon-empty">{tr('Klepon menilai kesehatan keuangan Anda (skor 0–100), membandingkan setiap kategori dengan bulan lalu, menguji pola 50/30/20, memproyeksikan pengeluaran akhir bulan, dan menyusun rekomendasi berprioritas lengkap dengan estimasi penghematan.')}</div>
      )}

      {!busy && report && m && (
        <div className="klepon-body">
          {/* Ringkasan + metrik utama */}
          <div className="k-head">
            <div className="k-score"><Gauge score={m.score} tone={tone} /><div><small>{tr('Kesehatan keuangan')}</small><b style={{ color: tone }}>{m.status}</b></div></div>
            <p className="klepon-summary">{report.summary}</p>
          </div>
          <div className="k-metrics">
            <div><small>{tr('Arus kas bersih')}</small><b className={m.net >= 0 ? 'pos' : 'neg'}>{rp(m.net)}</b><em>{m.savingsRatePct == null ? tr('tanpa pemasukan') : tr('rasio tabungan {p}%', { p: m.savingsRatePct.toFixed(0) })}</em></div>
            <div><small>{tr('Pengeluaran vs bulan lalu')}</small><b className={(m.expenseChangePct ?? 0) > 0 ? 'neg' : 'pos'}>{pct(m.expenseChangePct)}</b><em>{tr('pemasukan')} {pct(m.incomeChangePct)}</em></div>
            <div><small>{m.remainingDays > 0 ? tr('Proyeksi akhir bulan') : tr('Total pengeluaran')}</small><b>{rpShort(m.projection)}</b><em>{tr('rata-rata')} {rpShort(m.dailyAvg)}{tr('/hari')}</em></div>
            <div><small>{m.safeDaily != null ? tr('Jatah aman per hari') : tr('Pemakaian anggaran')}</small><b>{m.safeDaily != null ? rpShort(m.safeDaily) : m.budgetUsagePct != null ? `${m.budgetUsagePct.toFixed(0)}%` : '-'}</b><em>{m.budgetUsagePct != null ? tr('anggaran terpakai {p}%', { p: m.budgetUsagePct.toFixed(0) }) : tr('batas belum diatur')}</em></div>
          </div>

          {compact ? (
            report.recommendations[0] && <div className="klepon-reco"><b>{tr('Prioritas utama:')}</b> {report.recommendations[0].title}: {report.recommendations[0].action}</div>
          ) : (
            <>
              {/* Rekomendasi terstruktur */}
              <div className="k-sec">
                <div className="k-sec-h"><h4>{tr('Rekomendasi')}</h4>{totalImpact > 0 && <span className="k-pill">{tr('Potensi hemat ±')} {rp(totalImpact)}{tr('/bulan')}</span>}</div>
                <div className="k-recs">
                  {report.recommendations.map((r, i) => (
                    <div className="k-rec" key={i} style={{ ['--p' as string]: PRIO[r.priority] }}>
                      <div className="k-rec-top"><span className="k-prio">{r.priority}</span><span className="k-area">{r.area}</span>{r.impactRp > 0 && <span className="k-impact">± {rpShort(r.impactRp)}{tr('/bln')}</span>}</div>
                      <b>{i + 1}. {r.title}</b>
                      <p>{r.action}</p>
                    </div>
                  ))}
                </div>
              </div>

              <div className="k-grid">
                {/* Pengeluaran per kategori */}
                <div className="k-sec">
                  <div className="k-sec-h"><h4>{tr('Pengeluaran per kategori')}</h4></div>
                  <p className="k-note">{report.expenseNote}</p>
                  {report.categories.length ? (
                    <div className="k-cats">
                      {report.categories.map((c) => (
                        <div className="k-cat" key={c.name}>
                          <div className="k-cat-top">
                            <b>{c.name}</b><span className="k-kind">{c.kind === 'needs' ? tr('Kebutuhan') : tr('Keinginan')}</span>
                            <span className="k-verdict pill tone" style={{ ['--c' as string]: VERDICT[c.verdict] }}>{c.verdict}</span>
                            <em>{rp(c.amount)}</em>
                          </div>
                          <div className="bar"><i style={{ width: Math.min(100, c.share) + '%', background: VERDICT[c.verdict] }} /></div>
                          <small>{c.share.toFixed(1)}% · {c.change == null ? tr('tidak ada data bulan lalu') : tr('{a} {p}% vs bulan lalu', { a: c.change >= 0 ? '↑' : '↓', p: Math.abs(c.change).toFixed(0) })} · {c.note}</small>
                        </div>
                      ))}
                    </div>
                  ) : <Empty compact icon="pie" title={tr('Belum ada pengeluaran')} />}
                </div>

                <div>
                  {/* Pemasukan */}
                  <div className="k-sec">
                    <div className="k-sec-h"><h4>{tr('Pemasukan')}</h4></div>
                    <p className="k-note">{report.incomeNote}</p>
                    {report.income.map((x) => (
                      <div className="k-inc" key={x.name}><span>{x.name}</span><div className="bar"><i style={{ width: Math.min(100, x.share) + '%', background: 'var(--mint)' }} /></div><em>{rpShort(x.amount)}</em></div>
                    ))}
                  </div>
                  {/* 50/30/20 */}
                  <div className="k-sec">
                    <div className="k-sec-h"><h4>{tr('Pola 50/30/20')}</h4></div>
                    {([['Kebutuhan (50%)', m.plan.needs, 'var(--sky)'], ['Keinginan (30%)', m.plan.wants, 'var(--amber)'], ['Tabungan (20%)', m.plan.savings, 'var(--mint)']] as const).map(([label, v, col]) => {
                      const ratio = v.ideal > 0 ? v.actual / v.ideal : 0
                      const over = label.startsWith('Tabungan') ? ratio < 1 : ratio > 1
                      return (
                        <div className="k-plan" key={label}>
                          <div className="k-plan-top"><span>{label}</span><em className={over ? 'neg' : 'pos'}>{rpShort(v.actual)} / {rpShort(v.ideal)}</em></div>
                          <div className="bar"><i style={{ width: Math.min(100, ratio * 100) + '%', background: col }} /></div>
                        </div>
                      )
                    })}
                  </div>
                  {/* Temuan */}
                  <div className="k-sec">
                    <div className="k-sec-h"><h4>{tr('Temuan')}</h4></div>
                    <ul className="k-obs">{report.observations.map((o, i) => <li key={i}>{o}</li>)}</ul>
                  </div>
                </div>
              </div>
            </>
          )}
          <div className="klepon-src">{report.source === 'ai' ? tr('Narasi & rekomendasi oleh Klepon 1.0 (Gemini); angka dihitung dari data akun Anda') : user.demo ? tr('Mode demo · analisis cepat di perangkat') : tr('Analisis cepat di perangkat berbasis aturan perencana keuangan')} {tr('· bukan nasihat keuangan profesional')}</div>
        </div>
      )}

      {!compact && (
        <div className="klepon-chat">
          {msgs.length > 0 && (
            <div className="klepon-msgs" ref={list}>
              {msgs.map((mm, i) => <div key={i} className={'kbub ' + mm.who}>{mm.text}</div>)}
              {thinking && <div className="kbub ai typing"><span /><span /><span /></div>}
            </div>
          )}
          {msgs.length === 0 && <div className="klepon-chips">{SUGGEST.map((s) => <button key={s} type="button" className="fchip" onClick={() => send(tr(s))}>{tr(s)}</button>)}</div>}
          <form className="klepon-input" onSubmit={(e) => { e.preventDefault(); void send(q) }}>
            <input className="input" value={q} onChange={(e) => setQ(e.target.value)} placeholder={tr('Tanya Klepon tentang keuangan bulan ini…')} maxLength={300} aria-label={tr('Pertanyaan untuk Klepon')} />
            <button className="btn primary" disabled={!q.trim() || thinking} type="submit">{tr('Kirim')}</button>
          </form>
        </div>
      )}
    </div>
  )
}
