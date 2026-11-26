import type { Account, Category, Pocket, Tx } from './types'
import { dateLabel, idr as rp, timeLabel } from './format' // ekspor selalu rupiah
import { expense, expenseByCategory, income } from './ledger'
import { buildXlsx, type XCell } from './xlsx'

export type ExportFormat = 'xlsx' | 'csv' | 'pdf'

export interface ExportInput {
  txs: Tx[] // sudah difilter & diurutkan
  accounts: Account[]
  pockets: Pocket[]
  categoryOf: (id: string) => Category
  walletName: string
  periodLabel: string
  email?: string | null
}

export const kindOf = (t: Tx) => (t.pocketId != null ? 'Kantong' : t.isTransfer ? 'Transfer' : t.type === 'IN' ? 'Pemasukan' : 'Pengeluaran')

interface Row { date: string; time: string; kind: string; category: string; account: string; note: string; amount: number; /** pemasukan/pengeluaran sungguhan (bukan transfer/kantong) */ real: boolean }

/** Pisahkan penanda subkategori "[Sub] catatan" yang dipakai aplikasi HP. */
const splitTag = (note: string) => { const m = /^\[([^\]]+)\]\s*(.*)$/s.exec(note.trim()); return m ? { sub: m[1], rest: m[2] } : { sub: '', rest: note } }

function rows(inp: ExportInput): Row[] {
  const acc = new Map(inp.accounts.map((a) => [a.id, a.name]))
  const pk = new Map(inp.pockets.map((p) => [p.id, p.name]))
  return inp.txs.map((t) => {
    const d = new Date(t.date)
    const account = (acc.get(t.accountId) ?? 'Rekening terhapus') + (t.pocketId != null ? ` ⇄ ${pk.get(t.pocketId) ?? 'Kantong'}` : '')
    return {
      date: `${String(d.getDate()).padStart(2, '0')}/${String(d.getMonth() + 1).padStart(2, '0')}/${d.getFullYear()}`,
      time: timeLabel(t.date),
      kind: kindOf(t),
      category: inp.categoryOf(t.categoryId).name,
      account,
      note: t.note,
      amount: t.type === 'IN' ? t.amount : -t.amount,
      real: !t.isTransfer && t.pocketId == null,
    }
  })
}

const fileBase = (inp: ExportInput) =>
  `DRACK-${inp.walletName.replace(/[^\p{L}\p{N}]+/gu, '-').replace(/^-|-$/g, '') || 'Dompet'}-${inp.periodLabel.replace(/[^\p{L}\p{N}]+/gu, '-')}`

function download(blob: Blob, name: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = name
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 4000)
}

const HEAD = ['Tanggal', 'Waktu', 'Jenis', 'Kategori', 'Rekening', 'Catatan', 'Nominal (Rp)']

/** CSV UTF-8 ber-BOM, pemisah titik-koma (cocok untuk Excel berbahasa Indonesia). */
export function exportCsv(inp: ExportInput) {
  const q = (v: string | number) => {
    // Teks yang diawali = + - @ dibaca Excel sebagai rumus (CSV injection): awali dengan petik satu
    const s = typeof v === 'string' && /^[=+\-@\t\r]/.test(v) ? "'" + v : String(v)
    return /[";\n\r]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s
  }
  const lines = [HEAD.join(';'), ...rows(inp).map((r) => [r.date, r.time, r.kind, r.category, r.account, r.note, r.amount].map(q).join(';'))]
  download(new Blob(['﻿' + lines.join('\r\n')], { type: 'text/csv;charset=utf-8' }), fileBase(inp) + '.csv')
}

export function exportXlsx(inp: ExportInput) {
  const rs = rows(inp)
  const inc = income(inp.txs)
  const exp = expense(inp.txs)
  const sheet1: XCell[][] = [
    [{ v: `Laporan Transaksi: ${inp.walletName}`, s: 'title' }],
    [`Periode: ${inp.periodLabel}`],
    [`Dibuat: ${dateLabel(Date.now())} ${timeLabel(Date.now())}${inp.email ? ' · ' + inp.email : ''}`],
    [],
    ['Pemasukan', { v: inc, s: 'pos' }],
    ['Pengeluaran', { v: -exp, s: 'neg' }],
    [{ v: 'Selisih', s: 'bold' }, { v: inc - exp, s: 'numBold' }],
    [],
    HEAD.map((h) => ({ v: h, s: 'bold' as const })),
    ...rs.map((r) => [r.date, r.time, r.kind, r.category, r.account, r.note, { v: r.amount, s: r.amount >= 0 ? ('pos' as const) : ('neg' as const) }]),
  ]
  const slices = expenseByCategory(inp.txs, inp.categoryOf)
  const sheet2: XCell[][] = [
    [{ v: 'Kategori', s: 'bold' }, { v: 'Jumlah transaksi', s: 'bold' }, { v: 'Total pengeluaran', s: 'bold' }, { v: 'Persentase', s: 'bold' }],
    ...slices.map((s) => [s.name, s.count, { v: s.amount, s: 'num' as const }, `${exp ? Math.round((s.amount / exp) * 100) : 0}%`]),
    [{ v: 'Total', s: 'bold' }, slices.reduce((a, s) => a + s.count, 0), { v: exp, s: 'numBold' }, '100%'],
  ]
  download(
    buildXlsx([
      { name: 'Transaksi', rows: sheet1, widths: [12, 8, 13, 16, 26, 34, 18], freezeRow: 9 },
      { name: 'Per Kategori', rows: sheet2, widths: [22, 18, 20, 12], freezeRow: 1 },
    ]),
    fileBase(inp) + '.xlsx',
  )
}

/** Inter tidak memuat emoji: buang piktogram agar tidak jadi kotak kosong di PDF. */
const pdfText = (s: string) => s.replace(/⇄/g, '<->').replace(/\p{Extended_Pictographic}|️|‍/gu, '').replace(/\s+/g, ' ').trim()

type RGB = [number, number, number]
const C = {
  ink: [17, 17, 20] as RGB, body: [71, 76, 92] as RGB, dim: [118, 122, 138] as RGB, line: [230, 226, 242] as RGB,
  band: [244, 240, 255] as RGB, accent: [109, 74, 232] as RGB, accentSoft: [236, 230, 252] as RGB,
  inc: [4, 120, 87] as RGB, exp: [185, 28, 28] as RGB, zebra: [250, 249, 253] as RGB,
}
const argbToRgb = (argb: number): RGB => [(argb >>> 16) & 255, (argb >>> 8) & 255, argb & 255]
const DAYS = ['Minggu', 'Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu']

async function fetchBase64(url: string): Promise<string | null> {
  try {
    const res = await fetch(url)
    if (!res.ok) return null
    const bytes = new Uint8Array(await res.arrayBuffer())
    let bin = ''
    for (let i = 0; i < bytes.length; i += 0x8000) bin += String.fromCharCode(...bytes.subarray(i, i + 0x8000))
    return btoa(bin)
  } catch { return null }
}

export async function exportPdf(inp: ExportInput) {
  const [{ jsPDF }, { autoTable }] = await Promise.all([import('jspdf'), import('jspdf-autotable')])
  const doc = new jsPDF({ unit: 'pt', format: 'a4' })
  const W = doc.internal.pageSize.getWidth()
  const H = doc.internal.pageSize.getHeight()
  const M = 40

  // Font Inter (sama dengan website); bila gagal dimuat, Helvetica bawaan tetap dipakai
  const [reg, semi, bold, logo] = await Promise.all([
    fetchBase64('/fonts/Inter-Regular.ttf'), fetchBase64('/fonts/Inter-SemiBold.ttf'), fetchBase64('/fonts/Inter-Bold.ttf'), fetchBase64('/logo.png'),
  ])
  let F = 'helvetica'
  if (reg && semi && bold) {
    doc.addFileToVFS('Inter-Regular.ttf', reg); doc.addFont('Inter-Regular.ttf', 'Inter', 'normal')
    doc.addFileToVFS('Inter-SemiBold.ttf', semi); doc.addFont('Inter-SemiBold.ttf', 'Inter', 'semibold')
    doc.addFileToVFS('Inter-Bold.ttf', bold); doc.addFont('Inter-Bold.ttf', 'Inter', 'bold')
    F = 'Inter'
  }
  const font = (style: 'normal' | 'semibold' | 'bold', size: number, color: RGB) => {
    doc.setFont(F, F === 'Inter' ? style : style === 'normal' ? 'normal' : 'bold')
    doc.setFontSize(size)
    doc.setTextColor(...color)
  }

  const rs = rows(inp)
  const inc = income(inp.txs)
  const exp = expense(inp.txs)
  const net = inc - exp
  const now = Date.now()

  // ---- Kop ----
  doc.setFillColor(...C.band)
  doc.rect(0, 0, W, 118, 'F')
  if (logo) doc.addImage('data:image/png;base64,' + logo, 'PNG', M, 30, 26, 26, undefined, 'FAST')
  font('bold', 11, C.ink)
  doc.text('DRACK Wallet', M + (logo ? 34 : 0), 47)
  font('normal', 8.5, C.dim)
  doc.text('Dibuat ' + dateLabel(now) + ', ' + timeLabel(now), W - M, 41, { align: 'right' })
  if (inp.email) doc.text(pdfText(inp.email), W - M, 54, { align: 'right' })
  font('bold', 22, C.ink)
  doc.text('Laporan Transaksi', M, 88)
  font('normal', 10, C.body)
  doc.text(pdfText(`${inp.walletName} · ${inp.periodLabel}`), M, 105)

  // ---- Ringkasan ----
  let y = 140
  const tiles: { label: string; value: string; sub: string; color: RGB }[] = [
    { label: 'Pemasukan', value: rp(inc), sub: `${inp.txs.filter((t) => t.type === 'IN' && !t.isTransfer && t.pocketId == null).length} transaksi`, color: C.inc },
    { label: 'Pengeluaran', value: rp(exp), sub: inc > 0 ? `${Math.round((exp / inc) * 100)}% dari pemasukan` : `${inp.txs.filter((t) => t.type === 'OUT' && !t.isTransfer && t.pocketId == null).length} transaksi`, color: C.exp },
    { label: 'Selisih', value: rp(net), sub: inc > 0 && net > 0 ? `${Math.round((net / inc) * 100)}% pemasukan tersisa` : net < 0 ? 'Pengeluaran melebihi pemasukan' : 'Belum ada pemasukan', color: net < 0 ? C.exp : C.accent },
  ]
  const gap = 12
  const tw = (W - 2 * M - gap * 2) / 3
  tiles.forEach((t, i) => {
    const x = M + i * (tw + gap)
    doc.setFillColor(255, 255, 255); doc.setDrawColor(...C.line); doc.setLineWidth(0.8)
    doc.roundedRect(x, y, tw, 66, 9, 9, 'FD')
    font('semibold', 8.5, C.dim); doc.text(t.label, x + 14, y + 20)
    font('bold', 15, t.color); doc.text(t.value, x + 14, y + 40)
    font('normal', 8, C.dim); doc.text(t.sub, x + 14, y + 55)
  })
  y += 66 + 14

  // Batang perbandingan pengeluaran terhadap pemasukan
  if (inc > 0) {
    const bw = W - 2 * M
    doc.setFillColor(...C.accentSoft); doc.roundedRect(M, y, bw, 7, 3.5, 3.5, 'F')
    const r = Math.min(1, exp / inc)
    if (r > 0) { doc.setFillColor(...(exp > inc ? C.exp : C.accent)); doc.roundedRect(M, y, Math.max(7, bw * r), 7, 3.5, 3.5, 'F') }
    font('normal', 8, C.dim)
    doc.text(`${inp.txs.length} transaksi dalam periode ini`, M, y + 20)
    doc.text(`Pengeluaran ${Math.round((exp / inc) * 100)}% dari pemasukan`, W - M, y + 20, { align: 'right' })
    y += 34
  } else y += 6

  // ---- Pengeluaran per kategori (batang horizontal) ----
  const slices = expenseByCategory(inp.txs, inp.categoryOf)
  if (slices.length) {
    font('bold', 12, C.ink); doc.text('Pengeluaran per kategori', M, y + 10)
    y += 24
    const top = slices.slice(0, 8)
    const rest = slices.slice(8)
    const list = rest.length ? [...top, { id: 'lain', name: `${rest.length} kategori lain`, color: 0xFF9AA3B2, icon: '', amount: rest.reduce((a, s) => a + s.amount, 0), count: rest.reduce((a, s) => a + s.count, 0) }] : top
    const max = list[0].amount || 1
    const nameW = 130, valW = 120, barX = M + nameW, barW = W - 2 * M - nameW - valW
    list.forEach((s) => {
      font('semibold', 9, C.ink); doc.text(pdfText(s.name) || 'Tanpa kategori', M, y + 8, { maxWidth: nameW - 8 })
      doc.setFillColor(...C.accentSoft); doc.roundedRect(barX, y + 1, barW, 9, 4.5, 4.5, 'F')
      doc.setFillColor(...argbToRgb(s.color)); doc.roundedRect(barX, y + 1, Math.max(9, (barW * s.amount) / max), 9, 4.5, 4.5, 'F')
      font('semibold', 9, C.ink); doc.text(rp(s.amount), W - M - 34, y + 8, { align: 'right' })
      font('normal', 8.5, C.dim); doc.text(`${exp ? Math.round((s.amount / exp) * 100) : 0}%`, W - M, y + 8, { align: 'right' })
      y += 19
    })
    y += 10
  }

  // ---- Rincian transaksi, dikelompokkan per hari ----
  font('bold', 12, C.ink); doc.text('Rincian transaksi', M, y + 10)
  y += 18
  type Body = { kind: 'day'; label: string; net: number } | { kind: 'tx'; r: Row }
  const body: Body[] = []
  let lastDay = ''
  for (let i = 0; i < rs.length; i++) {
    const d = new Date(inp.txs[i].date)
    const key = d.toDateString()
    if (key !== lastDay) {
      lastDay = key
      const dayNet = rs.filter((r, j) => r.real && new Date(inp.txs[j].date).toDateString() === key).reduce((a, r) => a + r.amount, 0)
      body.push({ kind: 'day', label: `${DAYS[d.getDay()]}, ${dateLabel(d.getTime())}`, net: dayNet })
    }
    body.push({ kind: 'tx', r: rs[i] })
  }
  const sign = (v: number) => (v > 0 ? '+ ' : v < 0 ? '- ' : '') + rp(Math.abs(v))

  autoTable(doc, {
    startY: y,
    head: [['Waktu', 'Keterangan', 'Kategori · Rekening', 'Jenis', 'Nominal']],
    body: body.map((b) => b.kind === 'day'
      ? [{ content: b.label, colSpan: 4 }, sign(b.net)]
      : (() => { const { sub, rest } = splitTag(b.r.note); return [b.r.time, pdfText(rest) || pdfText(sub || b.r.category), pdfText(`${b.r.category}${sub ? ' › ' + sub : ''} · ${b.r.account}`), b.r.kind, sign(b.r.amount)] })()),
    foot: rs.length ? [[{ content: `Selisih ${rs.length} transaksi (tanpa transfer & kantong)`, colSpan: 4 }, sign(net)]] : undefined,
    showFoot: 'lastPage',
    theme: 'plain',
    styles: { font: F, fontStyle: 'normal', fontSize: 8.5, textColor: C.body, cellPadding: { top: 5, bottom: 5, left: 6, right: 6 }, valign: 'middle', overflow: 'linebreak' },
    headStyles: { font: F, fontStyle: 'bold', fontSize: 8, textColor: C.dim, fillColor: [255, 255, 255], lineColor: C.line, lineWidth: { bottom: 0.8 } },
    footStyles: { font: F, fontStyle: 'bold', fontSize: 9, textColor: C.ink, fillColor: C.band },
    columnStyles: { 0: { cellWidth: 40 }, 2: { cellWidth: 178, textColor: C.dim, fontSize: 8 }, 3: { cellWidth: 72 }, 4: { cellWidth: 84, halign: 'right' } },
    didParseCell: (h) => {
      if (h.section === 'head' && h.column.index === 4) h.cell.styles.halign = 'right'
      if (h.section === 'foot' && h.column.index === 4) h.cell.styles.halign = 'right'
      if (h.section !== 'body') return
      const b = body[h.row.index]
      if (!b) return
      if (b.kind === 'day') {
        h.cell.styles.fillColor = C.band
        h.cell.styles.fontStyle = 'bold'
        h.cell.styles.textColor = C.ink
        h.cell.styles.cellPadding = { top: 6, bottom: 6, left: 6, right: 6 }
        if (h.column.index === 4) { h.cell.styles.halign = 'right'; h.cell.styles.textColor = b.net < 0 ? C.exp : b.net > 0 ? C.inc : C.dim }
      } else {
        h.cell.styles.lineColor = C.line
        h.cell.styles.lineWidth = { bottom: 0.4 }
        if (h.column.index === 1) { h.cell.styles.textColor = C.ink; h.cell.styles.fontStyle = 'bold' }
        if (h.column.index === 4) {
          h.cell.styles.fontStyle = 'bold'
          h.cell.styles.textColor = b.r.kind === 'Transfer' || b.r.kind === 'Kantong' ? C.dim : b.r.amount >= 0 ? C.inc : C.exp
        }
      }
    },
    margin: { left: M, right: M, top: 48, bottom: 52 },
  })
  if (!rs.length) { font('normal', 10, C.dim); doc.text('Tidak ada transaksi pada periode ini.', M, y + 40) }

  // ---- Kepala & kaki halaman ----
  const pages = doc.getNumberOfPages()
  for (let i = 1; i <= pages; i++) {
    doc.setPage(i)
    if (i > 1) {
      font('semibold', 8.5, C.dim)
      doc.text(pdfText(`Laporan Transaksi · ${inp.walletName} · ${inp.periodLabel}`), M, 30)
    }
    doc.setDrawColor(...C.line); doc.setLineWidth(0.6); doc.line(M, H - 36, W - M, H - 36)
    font('normal', 8, C.dim)
    doc.text('DRACK Wallet · © PT DRACK THINGS INDONESIA · drack.site', M, H - 22)
    doc.text(`Halaman ${i} dari ${pages}`, W - M, H - 22, { align: 'right' })
  }
  doc.save(fileBase(inp) + '.pdf')
}

export async function runExport(format: ExportFormat, inp: ExportInput) {
  if (format === 'csv') exportCsv(inp)
  else if (format === 'xlsx') exportXlsx(inp)
  else await exportPdf(inp)
}
