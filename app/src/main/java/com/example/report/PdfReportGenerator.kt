package com.example.report

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.model.BudgetItem
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.moneymanager.TxEntity
import com.example.moneymanager.TxType
import com.example.moneymanager.categoryOf
import com.example.moneymanager.rp
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    data class GeneratedPdfResult(
        val file: File,
        val fileName: String,
        val isSavedToDownloads: Boolean,
        val publicUri: Uri? = null
    )

    /**
     * Generates and downloads formatted monthly PDF report using stored Room database data
     */
    fun generateAndDownloadMonthlyReport(
        context: Context,
        monthTitle: String,
        txs: List<TxEntity>,
        totalIncome: Long,
        totalExpense: Long
    ): GeneratedPdfResult {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842

        val timeFormat = SimpleDateFormat("dd MMMM yyyy HH:mm", Locale("id", "ID"))
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID"))
        val netBalance = totalIncome - totalExpense

        // Calculate Category Breakdown
        val expenses = txs.filter { it.type == TxType.OUT && !it.isTransfer }
        val categoryBreakdown = if (totalExpense > 0) {
            expenses.groupBy { it.categoryId }.map { (catId, list) ->
                val sum = list.sumOf { it.amount }
                val pct = (sum.toDouble() / totalExpense) * 100.0
                categoryOf(catId).name to Pair(sum, pct)
            }.sortedByDescending { it.second.first }.take(4)
        } else {
            emptyList()
        }

        // Paints
        val brandHeaderPaint = Paint().apply {
            color = Color.parseColor("#0B4F8A") // Primary700
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val brandStripePaint = Paint().apply {
            color = Color.parseColor("#083A66") // Primary900
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val textTitlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 17f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val textSubtitlePaint = Paint().apply {
            color = Color.parseColor("#DCEBF8")
            textSize = 9.5f
            isAntiAlias = true
        }
        val cardBgPaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val rowDividerPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.6f
        }
        val tableHeaderPaint = Paint().apply {
            color = Color.parseColor("#0F63AE") // Primary600
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val tableHeaderText = Paint().apply {
            color = Color.WHITE
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val textHeaderPaint = Paint().apply {
            color = Color.parseColor("#101828")
            textSize = 11.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val textBodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 8.5f
            isAntiAlias = true
        }
        val textBoldPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val textIncomePaint = Paint().apply {
            color = Color.parseColor("#16A34A")
            textSize = 8.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val textExpensePaint = Paint().apply {
            color = Color.parseColor("#DC2626")
            textSize = 8.5f
            isFakeBoldText = true
            isAntiAlias = true
        }

        // Pagination calculations
        val rowsOnFirstPage = if (categoryBreakdown.isNotEmpty()) 16 else 19
        val rowsOnSubsequentPages = 24
        val remainingAfterFirst = (txs.size - rowsOnFirstPage).coerceAtLeast(0)
        val additionalPages = if (remainingAfterFirst == 0) 0 else ((remainingAfterFirst - 1) / rowsOnSubsequentPages) + 1
        val totalPages = 1 + additionalPages

        var txIndex = 0

        for (currentPage in 1..totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPage).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var y = 0f

            if (currentPage == 1) {
                // Header Banner
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 88f, brandHeaderPaint)
                canvas.drawRect(0f, 84f, pageWidth.toFloat(), 88f, brandStripePaint)

                canvas.drawText("DRACK WALLET - LAPORAN KEUANGAN BULANAN", 30f, 34f, textTitlePaint)
                canvas.drawText("Periode: $monthTitle | Dicetak: ${timeFormat.format(Date())}", 30f, 52f, textSubtitlePaint)
                canvas.drawText("Dokumen resmi ringkasan mutasi, pengeluaran & pemasukan database Room lokal", 30f, 68f, textSubtitlePaint)

                y = 104f

                // 3 KPI Cards: Pemasukan, Pengeluaran, Saldo Bersih
                val cardWidth = (pageWidth - 60f - 20f) / 3f
                val cardHeight = 58f

                drawKpiCard(
                    canvas, 30f, y, cardWidth, cardHeight,
                    "Total Pemasukan", formatRupiah(totalIncome.toDouble()),
                    Color.parseColor("#E8F8EE"), Color.parseColor("#16A34A")
                )
                drawKpiCard(
                    canvas, 30f + cardWidth + 10f, y, cardWidth, cardHeight,
                    "Total Pengeluaran", formatRupiah(totalExpense.toDouble()),
                    Color.parseColor("#FDECEC"), Color.parseColor("#DC2626")
                )
                val netBg = if (netBalance >= 0) Color.parseColor("#EBF3FA") else Color.parseColor("#FDECEC")
                val netColor = if (netBalance >= 0) Color.parseColor("#0F63AE") else Color.parseColor("#DC2626")
                drawKpiCard(
                    canvas, 30f + (cardWidth * 2) + 20f, y, cardWidth, cardHeight,
                    "Arus Kas Bersih", (if (netBalance >= 0) "+" else "") + formatRupiah(netBalance.toDouble()),
                    netBg, netColor
                )

                y += cardHeight + 16f

                // Top Spending Categories (if any)
                if (categoryBreakdown.isNotEmpty()) {
                    canvas.drawText("Pos Pengeluaran Terbesar:", 30f, y + 2f, textHeaderPaint.apply { textSize = 9.5f })
                    y += 12f
                    var catX = 30f
                    categoryBreakdown.forEach { (catName, pair) ->
                        val (amount, pct) = pair
                        val chipText = "$catName: ${formatRupiah(amount.toDouble())} (${String.format(Locale.US, "%.1f", pct)}%)"
                        val chipW = textBodyPaint.measureText(chipText) + 14f
                        val chipRect = RectF(catX, y, catX + chipW, y + 16f)
                        canvas.drawRoundRect(chipRect, 4f, 4f, Paint().apply { color = Color.parseColor("#F1F5F9"); isAntiAlias = true })
                        canvas.drawText(chipText, catX + 7f, y + 11.5f, textBodyPaint)
                        catX += chipW + 6f
                    }
                    y += 24f
                }

                // Table Title
                canvas.drawText("Rincian Transaksi (${txs.size} catatan)", 30f, y, textHeaderPaint.apply { textSize = 11f })
                y += 12f
            } else {
                // Subsequent pages header
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 34f, brandHeaderPaint)
                canvas.drawText("DRACK Wallet - Laporan Keuangan ($monthTitle)", 30f, 22f, textTitlePaint.apply { textSize = 11f })
                y = 50f
            }

            // Table Header Bar
            val tableLeft = 30f
            val tableRight = pageWidth - 30f
            val headerH = 20f

            canvas.drawRoundRect(RectF(tableLeft, y, tableRight, y + headerH), 3f, 3f, tableHeaderPaint)
            canvas.drawText("No", 35f, y + 13f, tableHeaderText)
            canvas.drawText("Tanggal", 56f, y + 13f, tableHeaderText)
            canvas.drawText("Keterangan", 120f, y + 13f, tableHeaderText)
            canvas.drawText("Kategori", 285f, y + 13f, tableHeaderText)
            canvas.drawText("Tipe", 415f, y + 13f, tableHeaderText)
            canvas.drawText("Nominal", 485f, y + 13f, tableHeaderText)

            y += headerH + 3f

            val rowsThisPage = if (currentPage == 1) rowsOnFirstPage else rowsOnSubsequentPages
            val endIdx = minOf(txIndex + rowsThisPage, txs.size)

            if (txs.isEmpty()) {
                canvas.drawText("Belum ada catatan transaksi pada bulan ini.", 36f, y + 20f, textBodyPaint)
            } else {
                for (i in txIndex until endIdx) {
                    val tx = txs[i]
                    val cat = categoryOf(tx.categoryId)
                    val rowY = y + 12f

                    if ((i % 2) == 1) {
                        canvas.drawRect(tableLeft, y - 2f, tableRight, y + 15f, cardBgPaint)
                    }

                    canvas.drawText("${i + 1}", 35f, rowY, textBodyPaint)
                    canvas.drawText(dateFormat.format(Date(tx.date)), 56f, rowY, textBodyPaint)

                    val noteStr = tx.note.ifBlank { cat.name }
                    val cleanNote = if (noteStr.length > 28) noteStr.take(26) + ".." else noteStr
                    canvas.drawText(cleanNote, 120f, rowY, textBoldPaint)

                    val cleanCat = if (cat.name.length > 20) cat.name.take(18) + ".." else cat.name
                    canvas.drawText(cleanCat, 285f, rowY, textBodyPaint)

                    val isIncome = tx.type == TxType.IN
                    if (isIncome) {
                        canvas.drawText("Pemasukan", 415f, rowY, textIncomePaint)
                        canvas.drawText("+ " + tx.amount.rp(), 485f, rowY, textIncomePaint)
                    } else {
                        canvas.drawText(if (tx.isTransfer) "Transfer" else "Pengeluaran", 415f, rowY, textExpensePaint)
                        canvas.drawText("- " + tx.amount.rp(), 485f, rowY, textExpensePaint)
                    }

                    canvas.drawLine(tableLeft, y + 16f, tableRight, y + 16f, rowDividerPaint)
                    y += 18f
                }
                txIndex = endIdx
            }

            // Footer
            val footerY = pageHeight - 25f
            canvas.drawLine(30f, footerY - 8f, pageWidth - 30f, footerY - 8f, rowDividerPaint)
            canvas.drawText("DRACK Wallet © Laporan Keuangan Resmi.", 30f, footerY + 5f, textBodyPaint.apply { textSize = 7.5f })
            canvas.drawText("Halaman $currentPage dari $totalPages", pageWidth - 100f, footerY + 5f, textBodyPaint.apply { textSize = 7.5f })

            pdfDocument.finishPage(page)
        }

        // Save internal file
        val reportsDir = File(context.filesDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val safeMonth = monthTitle.replace(" ", "_").replace("/", "-")
        val fileName = "Laporan_Pengeluaran_DRACK_$safeMonth.pdf"
        val outputFile = File(reportsDir, fileName)
        val fos = FileOutputStream(outputFile)
        pdfDocument.writeTo(fos)
        fos.flush()
        fos.close()
        pdfDocument.close()

        // Also copy/download to public Downloads directory
        var isDownloaded = false
        var publicUri: Uri? = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                publicUri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (publicUri != null) {
                    context.contentResolver.openOutputStream(publicUri)?.use { out ->
                        outputFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    }
                    isDownloaded = true
                }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val destFile = File(downloadsDir, fileName)
                outputFile.copyTo(destFile, overwrite = true)
                isDownloaded = true
            }
        } catch (e: Exception) {
            Log.e("PdfReportGenerator", "Failed to save to public Downloads", e)
        }

        return GeneratedPdfResult(
            file = outputFile,
            fileName = fileName,
            isSavedToDownloads = isDownloaded,
            publicUri = publicUri
        )
    }

    fun generateMonthlyReport(
        context: Context,
        monthYearTitle: String,
        transactions: List<TransactionItem>,
        budgets: List<BudgetItem>
    ): File {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID"))
        val timeFormat = SimpleDateFormat("dd MMMM yyyy HH:mm", Locale("id", "ID"))

        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

        val primaryPaint = Paint().apply {
            color = Color.parseColor("#0F63AE")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val cardBgPaint = Paint().apply {
            color = Color.parseColor("#F4F7F4")
            style = Paint.Style.FILL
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
            color = Color.parseColor("#0F63AE")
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
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 95f, primaryPaint)
                canvas.drawText("DRACK WALLET - LAPORAN KEUANGAN BULANAN", 30f, 38f, textTitlePaint)
                canvas.drawText("Periode: $monthYearTitle | Dicetak: ${timeFormat.format(Date())}", 30f, 56f, textSubtitlePaint)
                canvas.drawText("Ringkasan pemasukan, pengeluaran, dan riwayat transaksi pribadi", 30f, 72f, textSubtitlePaint)

                y = 115f

                val cardWidth = (pageWidth - 60f - 20f) / 3f
                val cardHeight = 62f

                drawKpiCard(
                    canvas, 30f, y, cardWidth, cardHeight,
                    "Total Pemasukan", formatRupiah(totalIncome),
                    Color.parseColor("#E8F8EE"), Color.parseColor("#16A34A")
                )
                drawKpiCard(
                    canvas, 30f + cardWidth + 10f, y, cardWidth, cardHeight,
                    "Total Pengeluaran", formatRupiah(totalExpense),
                    Color.parseColor("#FDECEC"), Color.parseColor("#DC2626")
                )
                val netColor = if (netBalance >= 0) Color.parseColor("#0F63AE") else Color.parseColor("#DC2626")
                val netBg = if (netBalance >= 0) Color.parseColor("#EBF3FA") else Color.parseColor("#FDECEC")
                drawKpiCard(
                    canvas, 30f + (cardWidth * 2) + 20f, y, cardWidth, cardHeight,
                    "Saldo Bersih (Net)", formatRupiah(netBalance),
                    netBg, netColor
                )

                y += cardHeight + 25f
                canvas.drawText("Daftar Transaksi Bulanan (${transactions.size} transaksi)", 30f, y, textHeaderPaint)
                y += 15f
            } else {
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 40f, primaryPaint)
                canvas.drawText("DRACK Wallet - Laporan Keuangan ($monthYearTitle)", 30f, 25f, textTitlePaint.apply { textSize = 12f })
                y = 60f
            }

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

            val endIdx = minOf(currentTxIndex + rowsPerPage, transactions.size)
            if (transactions.isEmpty()) {
                canvas.drawText("Belum ada catatan transaksi pada bulan ini.", 36f, y + 20f, textBodyPaint)
                y += 30f
            } else {
                for (i in currentTxIndex until endIdx) {
                    val tx = transactions[i]
                    val rowY = y + 13f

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

            val footerY = pageHeight - 30f
            canvas.drawLine(30f, footerY - 10f, pageWidth - 30f, footerY - 10f, rowDividerPaint)
            canvas.drawText("DRACK Wallet © Catatan Keuangan Pribadi | Dokumen ini sah dan dihasilkan secara otomatis.", 30f, footerY + 5f, textBodyPaint.apply { textSize = 8f })
            canvas.drawText("Halaman $currentPage dari $totalPages", pageWidth - 100f, footerY + 5f, textBodyPaint)

            pdfDocument.finishPage(page)
        }

        val reportsDir = File(context.filesDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val safeMonth = monthYearTitle.replace(" ", "_").replace("/", "-")
        val outputFile = File(reportsDir, "Laporan_Keuangan_DRACK_$safeMonth.pdf")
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
            textSize = 11f
            isFakeBoldText = true
            isAntiAlias = true
        }

        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

        canvas.drawText(label, x + 10f, y + 18f, labelPaint)
        canvas.drawText(amount, x + 10f, y + 40f, valuePaint)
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
            putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan Bulanan DRACK Wallet")
            putExtra(Intent.EXTRA_TEXT, "Berikut adalah lampiran dokumen Laporan Keuangan Bulanan dari aplikasi DRACK Wallet.")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val chooser = Intent.createChooser(intent, "Bagikan Laporan PDF")
        chooser.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(chooser)
    }
}
