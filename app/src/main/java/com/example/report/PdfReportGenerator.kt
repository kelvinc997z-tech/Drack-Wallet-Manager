package com.example.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.BudgetItem
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    fun generateMonthlyReport(
        context: Context,
        monthYearTitle: String,
        transactions: List<TransactionItem>,
        budgets: List<BudgetItem>
    ): File {
        val pdfDocument = PdfDocument()
        val pageNumber = 1
        val pageWidth = 595
        val pageHeight = 842

        val numberFormat = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID"))
        val timeFormat = SimpleDateFormat("dd MMMM yyyy HH:mm", Locale("id", "ID"))

        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

        // Paints
        val primaryPaint = Paint().apply {
            color = Color.parseColor("#136F48") // Emerald
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val primaryDarkPaint = Paint().apply {
            color = Color.parseColor("#0A3D24")
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val cardBgPaint = Paint().apply {
            color = Color.parseColor("#F4F7F4")
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val cardBorderPaint = Paint().apply {
            color = Color.parseColor("#D0DCD1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }

        val textTitlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val textSubtitlePaint = Paint().apply {
            color = Color.parseColor("#E0EFE6")
            textSize = 10f
            isAntiAlias = true
        }

        val textHeaderPaint = Paint().apply {
            color = Color.parseColor("#1A1C1A")
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val textBodyPaint = Paint().apply {
            color = Color.parseColor("#2E332F")
            textSize = 9f
            isAntiAlias = true
        }

        val textBoldPaint = Paint().apply {
            color = Color.parseColor("#1A1C1A")
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val textIncomePaint = Paint().apply {
            color = Color.parseColor("#16A34A")
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val textExpensePaint = Paint().apply {
            color = Color.parseColor("#DC2626")
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val rowDividerPaint = Paint().apply {
            color = Color.parseColor("#E2E8E3")
            strokeWidth = 0.5f
        }

        val tableHeaderPaint = Paint().apply {
            color = Color.parseColor("#136F48")
            style = Paint.Style.FILL
        }

        val tableHeaderWhiteText = Paint().apply {
            color = Color.WHITE
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val rowsPerPage = 22
        val totalTransactions = transactions.size
        val totalPages = if (totalTransactions == 0) 1 else ((totalTransactions - 1) / rowsPerPage) + 1

        var currentTxIndex = 0

        for (currentPage in 1..totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPage).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            var y = 0f

            if (currentPage == 1) {
                // Header Banner
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 95f, primaryPaint)
                canvas.drawRect(0f, 90f, pageWidth.toFloat(), 95f, primaryDarkPaint)

                canvas.drawText("KASPINTAR - LAPORAN KEUANGAN BULANAN", 30f, 38f, textTitlePaint)
                canvas.drawText("Periode: $monthYearTitle | Dicetak: ${timeFormat.format(Date())}", 30f, 56f, textSubtitlePaint)
                canvas.drawText("Ringkasan pemasukan, pengeluaran, anggaran, dan riwayat transaksi pribadi", 30f, 72f, textSubtitlePaint)

                y = 115f

                // 3 KPI Cards: Pemasukan, Pengeluaran, Saldo Bersih
                val cardWidth = (pageWidth - 60f - 20f) / 3f
                val cardHeight = 62f

                // Card 1: Pemasukan
                drawKpiCard(
                    canvas, 30f, y, cardWidth, cardHeight,
                    "Total Pemasukan", formatRupiah(totalIncome),
                    Color.parseColor("#E8F8EE"), Color.parseColor("#16A34A")
                )

                // Card 2: Pengeluaran
                drawKpiCard(
                    canvas, 30f + cardWidth + 10f, y, cardWidth, cardHeight,
                    "Total Pengeluaran", formatRupiah(totalExpense),
                    Color.parseColor("#FDECEC"), Color.parseColor("#DC2626")
                )

                // Card 3: Saldo Bersih
                val netColor = if (netBalance >= 0) Color.parseColor("#136F48") else Color.parseColor("#DC2626")
                val netBg = if (netBalance >= 0) Color.parseColor("#E6F4EA") else Color.parseColor("#FDECEC")
                drawKpiCard(
                    canvas, 30f + (cardWidth * 2) + 20f, y, cardWidth, cardHeight,
                    "Saldo Bersih (Net)", formatRupiah(netBalance),
                    netBg, netColor
                )

                y += cardHeight + 25f

                // Section: Riwayat Transaksi
                canvas.drawText("Daftar Transaksi Bulanan (${transactions.size} transaksi)", 30f, y, textHeaderPaint)
                y += 15f
            } else {
                // Subsequent pages top header
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 40f, primaryPaint)
                canvas.drawText("KasPintar - Laporan Keuangan ($monthYearTitle)", 30f, 25f, textTitlePaint.apply { textSize = 12f })
                y = 60f
            }

            // Table Header
            val tableLeft = 30f
            val tableRight = pageWidth - 30f
            val headerHeight = 22f

            canvas.drawRoundRect(RectF(tableLeft, y, tableRight, y + headerHeight), 4f, 4f, tableHeaderPaint)

            canvas.drawText("No", 36f, y + 14f, tableHeaderWhiteText)
            canvas.drawText("Tanggal", 60f, y + 14f, tableHeaderWhiteText)
            canvas.drawText("Keterangan", 125f, y + 14f, tableHeaderWhiteText)
            canvas.drawText("Kategori", 280f, y + 14f, tableHeaderWhiteText)
            canvas.drawText("Metode", 390f, y + 14f, tableHeaderWhiteText)
            canvas.drawText("Jenis", 465f, y + 14f, tableHeaderWhiteText)
            canvas.drawText("Jumlah (Rp)", 505f, y + 14f, tableHeaderWhiteText)

            y += headerHeight + 5f

            // Table Rows
            val endIdx = minOf(currentTxIndex + rowsPerPage, transactions.size)
            if (transactions.isEmpty()) {
                canvas.drawText("Belum ada catatan transaksi pada bulan ini.", 36f, y + 20f, textBodyPaint)
                y += 30f
            } else {
                for (i in currentTxIndex until endIdx) {
                    val tx = transactions[i]
                    val rowY = y + 13f

                    // Alternating background
                    if ((i % 2) == 1) {
                        canvas.drawRect(tableLeft, y - 2f, tableRight, y + 18f, cardBgPaint)
                    }

                    canvas.drawText("${i + 1}", 36f, rowY, textBodyPaint)
                    canvas.drawText(dateFormat.format(Date(tx.dateMillis)), 60f, rowY, textBodyPaint)

                    val cleanTitle = if (tx.title.length > 26) tx.title.take(24) + ".." else tx.title
                    canvas.drawText(cleanTitle, 125f, rowY, textBoldPaint)

                    val cleanCat = if (tx.category.length > 18) tx.category.take(16) + ".." else tx.category
                    canvas.drawText(cleanCat, 280f, rowY, textBodyPaint)

                    val cleanMethod = if (tx.paymentMethod.length > 13) tx.paymentMethod.take(11) + ".." else tx.paymentMethod
                    canvas.drawText(cleanMethod, 390f, rowY, textBodyPaint)

                    if (tx.type == TransactionType.INCOME) {
                        canvas.drawText("Masuk", 465f, rowY, textIncomePaint)
                        canvas.drawText("+${formatRupiah(tx.amount)}", 505f, rowY, textIncomePaint)
                    } else {
                        canvas.drawText("Keluar", 465f, rowY, textExpensePaint)
                        canvas.drawText("-${formatRupiah(tx.amount)}", 505f, rowY, textExpensePaint)
                    }

                    canvas.drawLine(tableLeft, y + 18f, tableRight, y + 18f, rowDividerPaint)
                    y += 20f
                }
                currentTxIndex = endIdx
            }

            // Footer
            val footerY = pageHeight - 30f
            canvas.drawLine(30f, footerY - 10f, pageWidth - 30f, footerY - 10f, rowDividerPaint)
            canvas.drawText("KasPintar © Catatan Keuangan Pribadi | Dokumen ini sah dan dihasilkan secara otomatis.", 30f, footerY + 5f, textBodyPaint.apply { textSize = 8f })
            canvas.drawText("Halaman $currentPage dari $totalPages", pageWidth - 100f, footerY + 5f, textBodyPaint)

            pdfDocument.finishPage(page)
        }

        // Save PDF file
        val reportsDir = File(context.filesDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val safeMonth = monthYearTitle.replace(" ", "_").replace("/", "-")
        val outputFile = File(reportsDir, "Laporan_Keuangan_KasPintar_$safeMonth.pdf")
        val outputStream = FileOutputStream(outputFile)
        pdfDocument.writeTo(outputStream)
        outputStream.flush()
        outputStream.close()
        pdfDocument.close()

        return outputFile
    }

    private fun drawKpiCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        label: String,
        amount: String,
        bgColor: Int,
        textColor: Int
    ) {
        val rect = RectF(x, y, x + w, y + h)
        val bgPaint = Paint().apply {
            color = bgColor
            isAntiAlias = true
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#E0E6E0")
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#4B5563")
            textSize = 8.5f
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = textColor
            textSize = 11.5f
            isFakeBoldText = true
            isAntiAlias = true
        }

        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

        canvas.drawText(label, x + 10f, y + 20f, labelPaint)
        canvas.drawText(amount, x + 10f, y + 42f, valuePaint)
    }

    fun formatRupiah(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return "Rp " + formatter.format(amount.toLong())
    }

    fun openPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val chooser = Intent.createChooser(intent, "Buka Laporan PDF")
        chooser.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(chooser)
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan KasPintar")
            putExtra(Intent.EXTRA_TEXT, "Berikut adalah lampiran dokumen Laporan Keuangan Bulanan dari aplikasi KasPintar.")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val chooser = Intent.createChooser(intent, "Bagikan Laporan PDF")
        chooser.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(chooser)
    }
}
