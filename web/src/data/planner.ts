import type { Debt, PaymentReminder, Plan, Tx } from '../types'

/** Satu kejadian uang di Planner. */
export type PlanKind = 'plan' | 'bill' | 'recurring' | 'debt' | 'lend'
export interface PlanEvent { id: string; kind: PlanKind; date: number; title: string; amount: number; done?: boolean; planId?: number }

const DAY = 86_400_000
const startOfDay = (t: number) => { const d = new Date(t); d.setHours(0, 0, 0, 0); return d.getTime() }

/** Hari-hari dalam rentang [from, to), tiap elemen = awal hari (lokal). */
export const daysBetween = (from: number, to: number): number[] => {
  const out: number[] = []
  for (let d = new Date(startOfDay(from)); d.getTime() < to; d.setDate(d.getDate() + 1)) out.push(d.getTime())
  return out
}

/** Awal minggu (Senin) dan awal bulan untuk tanggal [t]. */
export const weekStart = (t: number) => { const d = new Date(startOfDay(t)); d.setDate(d.getDate() - ((d.getDay() + 6) % 7)); return d.getTime() }
export const monthStart = (t: number) => { const d = new Date(t); return new Date(d.getFullYear(), d.getMonth(), 1).getTime() }

/**
 * Semua kejadian uang di [from, to): pengingat tagihan (dari HP), transaksi berulang berikutnya,
 * dan jatuh tempo utang/piutang yang belum lunas. Diurutkan menurut waktu.
 * shortcut: pengingat YEARLY dilewati karena entity tidak menyimpan bulannya; tambahkan bila Android menyimpan bulan.
 */
export function planEvents(input: { reminders: PaymentReminder[]; txs: Tx[]; debts: Debt[]; remaining: (d: Debt) => number; plans?: Plan[] }, from: number, to: number): PlanEvent[] {
  const out: PlanEvent[] = []
  const days = daysBetween(from, to)
  for (const r of input.reminders) {
    if (!r.isEnabled) continue
    for (const day of days) {
      const d = new Date(day)
      const last = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate()
      const hit = r.frequency === 'DAILY' || (r.frequency === 'WEEKLY' && ((d.getDay() + 6) % 7) + 1 === r.dayOfWeek)
        || (r.frequency === 'MONTHLY' && d.getDate() === Math.min(Math.max(1, r.dayOfMonth), last))
      if (hit) out.push({ id: `r${r.id}_${day}`, kind: 'bill', date: day + (r.timeHour * 60 + r.timeMinute) * 60_000, title: r.title, amount: r.amount })
    }
  }
  const step = (f: string | null) => (f === 'DAILY' ? 1 : f === 'WEEKLY' ? 7 : 0)
  for (const t of input.txs) {
    if (!t.isRecurring || t.nextRecurringDate == null || t.isTransfer) continue
    const s = step(t.recurringFrequency)
    for (let at = t.nextRecurringDate, n = 0; at < to && n < 62; n++) {
      if (at >= from) out.push({ id: `t${t.id}_${at}`, kind: 'recurring', date: at, title: t.note || 'Transaksi berulang', amount: t.amount })
      if (s) at += s * DAY
      else { const d = new Date(at); d.setMonth(d.getMonth() + 1); at = d.getTime() } // bulanan
    }
  }
  for (const d of input.debts) {
    if (d.isSettled || d.dueDate == null || d.dueDate < from || d.dueDate >= to) continue
    const rest = input.remaining(d)
    if (rest > 0) out.push({ id: `d${d.id}`, kind: d.type === 'LEND' ? 'lend' : 'debt', date: d.dueDate, title: d.personName, amount: rest })
  }
  for (const p of input.plans ?? []) {
    if (p.date >= from && p.date < to) out.push({ id: `p${p.id}`, kind: 'plan', date: p.date, title: p.title, amount: p.amount, done: p.done, planId: p.id })
  }
  return out.sort((a, b) => a.date - b.date)
}

/** Cek judul & tanggal rencana (aturan sama dengan migrasi 0007). Mengembalikan judul rapi, atau pesan galat. */
export function checkPlan(title: string, date: number): { ok: true; title: string } | { ok: false; message: string } {
  const t = title.replace(/\s+/g, ' ').trim()
  if (!t) return { ok: false, message: 'Judul rencana wajib diisi' }
  if (t.length > 120) return { ok: false, message: 'Judul maksimal 120 karakter' }
  if (!Number.isFinite(date) || date < 0) return { ok: false, message: 'Tanggal tidak valid' }
  return { ok: true, title: t }
}

/** Pengeluaran nyata per hari (tanpa transfer), untuk baris "Pengeluaran" di timeline. */
export function dailySpend(txs: Tx[], days: number[]): number[] {
  const idx = new Map(days.map((d, i) => [d, i]))
  const out = days.map(() => 0)
  for (const t of txs) {
    if (t.type !== 'OUT' || t.isTransfer) continue
    const i = idx.get(startOfDay(t.date))
    if (i != null) out[i] += t.amount
  }
  return out
}
