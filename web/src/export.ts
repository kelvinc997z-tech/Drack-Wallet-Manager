import type { Account, Category, Pocket, Tx } from './types'
import { dateLabel, rp, timeLabel } from './format'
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

interface Row { date: string; time: string; kind: string; category: string; account: string; note: string; amount: number }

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
    const s = String(v)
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
    [{ v: `Laporan Transaksi — ${inp.walletName}`, s: 'title' }],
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

/** Font bawaan PDF hanya mendukung Latin-1: buang emoji/aksara lain agar tidak jadi simbol aneh. */
const latin1 = (s: string) => s.replace(/⇄/g, '<->').replace(/—/g, '-').replace(/[^\u0000-ÿ]/g, '').trim()

export async function exportPdf(inp: ExportInput) {
  const [{ jsPDF }, { autoTable }] = await Promise.all([import('jspdf'), import('jspdf-autotable')])
  const doc = new jsPDF({ unit: 'pt', format: 'a4' })
  const W = doc.internal.pageSize.getWidth()
  const rs = rows(inp)
  const inc = income(inp.txs)
  const exp = expense(inp.txs)

  // Kop laporan
  doc.setFillColor(30, 58, 138)
  doc.rect(0, 0, W, 92, 'F')
  doc.setFillColor(46, 155, 234)
  doc.rect(W * 0.55, 0, W * 0.45, 92, 'F')
  doc.setFillColor(52, 211, 160)
  doc.rect(W * 0.85, 0, W * 0.15, 92, 'F')
  doc.setTextColor(255, 255, 255)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(18)
  doc.text('Laporan Transaksi', 40, 40)
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(10)
  doc.text(latin1(`${inp.walletName} - ${inp.periodLabel}`), 40, 60)
  doc.text(latin1(`Dibuat ${dateLabel(Date.now())} ${timeLabel(Date.now())}${inp.email ? ' - ' + inp.email : ''}`), 40, 76)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(12)
  doc.text('DRACK Wallet', W - 40, 40, { align: 'right' })

  // Ringkasan
  const boxes: [string, string, [number, number, number]][] = [
    ['Pemasukan', rp(inc), [5, 150, 105]],
    ['Pengeluaran', rp(exp), [220, 38, 38]],
    ['Selisih', rp(inc - exp), inc - exp >= 0 ? [2, 132, 199] : [220, 38, 38]],
    ['Transaksi', String(inp.txs.length), [15, 23, 42]],
  ]
  const bw = (W - 80 - 30) / 4
  boxes.forEach(([label, value, color], i) => {
    const x = 40 + i * (bw + 10)
    doc.setFillColor(241, 245, 249)
    doc.roundedRect(x, 108, bw, 50, 6, 6, 'F')
    doc.setTextColor(100, 116, 139)
    doc.setFont('helvetica', 'normal')
    doc.setFontSize(8.5)
    doc.text(label, x + 10, 125)
    doc.setTextColor(...color)
    doc.setFont('helvetica', 'bold')
    doc.setFontSize(11.5)
    doc.text(value, x + 10, 145)
  })

  autoTable(doc, {
    startY: 174,
    head: [['Tanggal', 'Jenis', 'Kategori', 'Rekening', 'Catatan', 'Nominal']],
    body: rs.map((r) => [`${r.date}\n${r.time}`, r.kind, latin1(r.category), latin1(r.account), latin1(r.note), (r.amount >= 0 ? '+ ' : '- ') + rp(Math.abs(r.amount))]),
    styles: { font: 'helvetica', fontSize: 8.5, cellPadding: 5, valign: 'middle', lineColor: [226, 232, 240], lineWidth: { bottom: 0.5 } },
    headStyles: { fillColor: [15, 23, 42], textColor: 255, fontStyle: 'bold' },
    alternateRowStyles: { fillColor: [248, 250, 252] },
    columnStyles: { 0: { cellWidth: 62 }, 1: { cellWidth: 66 }, 5: { halign: 'right', fontStyle: 'bold', cellWidth: 92 } },
    didParseCell: (h) => {
      if (h.section === 'body' && h.column.index === 5) {
        const v = rs[h.row.index]?.amount ?? 0
        h.cell.styles.textColor = v >= 0 ? [5, 150, 105] : [220, 38, 38]
      }
    },
    margin: { left: 40, right: 40 },
  })

  const slices = expenseByCategory(inp.txs, inp.categoryOf)
  if (slices.length) {
    const finalY = (doc as unknown as { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? 174
    autoTable(doc, {
      startY: finalY + 24,
      head: [['Pengeluaran per kategori', 'Transaksi', 'Total', 'Porsi']],
      body: slices.map((s) => [latin1(s.name), String(s.count), rp(s.amount), `${exp ? Math.round((s.amount / exp) * 100) : 0}%`]),
      styles: { font: 'helvetica', fontSize: 9, cellPadding: 5 },
      headStyles: { fillColor: [46, 155, 234], textColor: 255, fontStyle: 'bold' },
      columnStyles: { 1: { halign: 'center' }, 2: { halign: 'right' }, 3: { halign: 'right' } },
      margin: { left: 40, right: 40 },
    })
  }

  const pages = doc.getNumberOfPages()
  for (let i = 1; i <= pages; i++) {
    doc.setPage(i)
    doc.setFont('helvetica', 'normal')
    doc.setFontSize(8)
    doc.setTextColor(148, 163, 184)
    const H = doc.internal.pageSize.getHeight()
    doc.text('Dibuat dengan DRACK Wallet - data tersinkron dengan aplikasi HP', 40, H - 20)
    doc.text(`Halaman ${i} / ${pages}`, W - 40, H - 20, { align: 'right' })
  }
  doc.save(fileBase(inp) + '.pdf')
}

export async function runExport(format: ExportFormat, inp: ExportInput) {
  if (format === 'csv') exportCsv(inp)
  else if (format === 'xlsx') exportXlsx(inp)
  else await exportPdf(inp)
}
