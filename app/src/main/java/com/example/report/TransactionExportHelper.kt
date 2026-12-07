package com.example.report

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.moneymanager.AccountEntity
import com.example.moneymanager.Category
import com.example.moneymanager.CategoryRegistry
import com.example.moneymanager.TxEntity
import com.example.moneymanager.TxType
import com.example.moneymanager.categoryOf
import com.example.moneymanager.rp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TransactionExportHelper {

    enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
        CSV("csv", "text/csv", "CSV (.csv)"),
        XLS("xls", "application/vnd.ms-excel", "Excel (.xls)"),
        PDF("pdf", "application/pdf", "PDF (.pdf)")
    }

    enum class FilterType(val label: String) {
        ALL("Semua Tipe"),
        OUT("Pengeluaran"),
        IN("Pemasukan"),
        TRANSFER("Transfer")
    }

    data class ExportFilter(
        val type: FilterType = FilterType.ALL,
        val categoryId: String = "ALL", // "ALL" or specific category ID
        val startMillis: Long? = null,
        val endMillis: Long? = null
    )

    data class ExportResult(
        val file: File,
        val fileName: String,
        val format: ExportFormat,
        val rowCount: Int,
        val isSavedToDownloads: Boolean,
        val publicUri: Uri? = null
    )

    fun filterTransactions(
        txs: List<TxEntity>,
        filter: ExportFilter
    ): List<TxEntity> {
        return txs.filter { tx ->
            // Type filter
            val matchesType = when (filter.type) {
                FilterType.ALL -> true
                FilterType.OUT -> tx.type == TxType.OUT && !tx.isTransfer
                FilterType.IN -> tx.type == TxType.IN && !tx.isTransfer
                FilterType.TRANSFER -> tx.isTransfer
            }
            if (!matchesType) return@filter false

            // Category filter
            if (filter.categoryId != "ALL") {
                if (tx.categoryId != filter.categoryId) return@filter false
            }

            // Date filter
            if (filter.startMillis != null && tx.date < filter.startMillis) {
                return@filter false
            }
            if (filter.endMillis != null) {
                // Ensure endMillis covers the entire end day (up to 23:59:59.999)
                val endOfDay = filter.endMillis + 86400000L - 1L
                if (tx.date > endOfDay) return@filter false
            }

            true
        }.sortedByDescending { it.date }
    }

    fun exportTransactions(
        context: Context,
        txs: List<TxEntity>,
        accounts: List<AccountEntity>,
        format: ExportFormat,
        filter: ExportFilter
    ): ExportResult {
        val filtered = filterTransactions(txs, filter)
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale("id", "ID")).format(Date())
        val fileName = "DRACK_Laporan_${filter.type.name}_$timeStamp.${format.extension}"

        val cacheDir = File(context.filesDir, "exports")
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val localFile = File(cacheDir, fileName)

        when (format) {
            ExportFormat.CSV -> {
                val csvContent = buildCsvContent(filtered, accounts)
                localFile.writeText(csvContent, Charsets.UTF_8)
            }
            ExportFormat.XLS -> {
                val xlsXmlContent = buildExcelXmlContent(filtered, accounts)
                localFile.writeText(xlsXmlContent, Charsets.UTF_8)
            }
            ExportFormat.PDF -> {
                val totalIncome = filtered.filter { it.type == TxType.IN && !it.isTransfer }.sumOf { it.amount }
                val totalExpense = filtered.filter { it.type == TxType.OUT && !it.isTransfer }.sumOf { it.amount }
                val pdfResult = PdfReportGenerator.generateAndDownloadMonthlyReport(
                    context = context,
                    monthTitle = "Kustom_${filter.type.label}",
                    accountNames = accounts.associate { it.id to it.name },
                    periodLabel = run {
                        val df = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))
                        val range = when {
                            filter.startMillis != null && filter.endMillis != null -> "${df.format(Date(filter.startMillis))} - ${df.format(Date(filter.endMillis))}"
                            filter.startMillis != null -> "Sejak ${df.format(Date(filter.startMillis))}"
                            filter.endMillis != null -> "Sampai ${df.format(Date(filter.endMillis))}"
                            else -> "Semua waktu"
                        }
                        if (filter.type == FilterType.ALL) range else "$range · ${filter.type.label}"
                    },
                    txs = filtered,
                    totalIncome = totalIncome,
                    totalExpense = totalExpense
                )
                return ExportResult(
                    file = pdfResult.file,
                    fileName = pdfResult.fileName,
                    format = format,
                    rowCount = filtered.size,
                    isSavedToDownloads = pdfResult.isSavedToDownloads,
                    publicUri = pdfResult.publicUri
                )
            }
        }

        // Save to public Downloads directory
        var isDownloaded = false
        var publicUri: Uri? = null

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                publicUri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (publicUri != null) {
                    context.contentResolver.openOutputStream(publicUri)?.use { out ->
                        localFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    }
                    isDownloaded = true
                }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val destFile = File(downloadsDir, fileName)
                localFile.copyTo(destFile, overwrite = true)
                isDownloaded = true
                publicUri = Uri.fromFile(destFile)
            }
        } catch (_: Exception) {
            isDownloaded = false
        }

        return ExportResult(
            file = localFile,
            fileName = fileName,
            format = format,
            rowCount = filtered.size,
            isSavedToDownloads = isDownloaded,
            publicUri = publicUri
        )
    }

    fun shareExportFile(context: Context, result: ExportResult) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                result.file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = result.format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan DRACK Wallet - ${result.fileName}")
                putExtra(Intent.EXTRA_TEXT, "Berikut terlampir ekspor data transaksi (${result.format.label}) dari DRACK Wallet. Total ${result.rowCount} data.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Bagikan Laporan DRACK Wallet").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            e.printStackTrace()
            com.example.moneymanager.GooseyCenter.toast("Tidak bisa membagikan file: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun escapeCsv(raw: String): String {
        // Teks diawali = + - @ dibaca Excel sebagai rumus (CSV injection): awali dengan petik satu
        val str = if (raw.isNotEmpty() && raw[0] in "=+-@\t\r" && raw.toLongOrNull() == null) "'$raw" else raw
        return if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
            "\"" + str.replace("\"", "\"\"") + "\""
        } else {
            str
        }
    }

    private fun buildCsvContent(txs: List<TxEntity>, accounts: List<AccountEntity>): String {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID"))
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale("id", "ID"))
        val accMap = accounts.associateBy { it.id }

        val sb = java.lang.StringBuilder()
        // UTF-8 BOM for Microsoft Excel compatibility
        sb.append('\uFEFF')
        // CSV Header
        sb.append("No,ID,Tanggal,Waktu,Tipe,Kategori,Rekening,Jumlah (IDR),Catatan,Berulang,Unlimited\n")

        txs.forEachIndexed { index, tx ->
            val dateStr = dateFormat.format(Date(tx.date))
            val timeStr = timeFormat.format(Date(tx.date))
            val typeStr = when {
                tx.isTransfer -> "Transfer"
                tx.type == TxType.IN -> "Pemasukan"
                else -> "Pengeluaran"
            }
            val cat = categoryOf(tx.categoryId)
            val catName = if (cat.icon.isNotBlank()) "${cat.icon} ${cat.name}" else cat.name
            val accName = accMap[tx.accountId]?.name ?: "Rekening #${tx.accountId}"
            val sign = if (tx.type == TxType.IN) "" else "-"
            val amountFormatted = "$sign${tx.amount}"
            val recurringStr = if (tx.isRecurring) tx.recurringFrequency ?: "Ya" else "Tidak"
            val unlimitedStr = if (tx.isRecurring && tx.isUnlimitedRecurring) "Selamanya" else "-"

            sb.append("${index + 1},")
            sb.append("${tx.id},")
            sb.append("${escapeCsv(dateStr)},")
            sb.append("${escapeCsv(timeStr)},")
            sb.append("${escapeCsv(typeStr)},")
            sb.append("${escapeCsv(catName)},")
            sb.append("${escapeCsv(accName)},")
            sb.append("$amountFormatted,")
            sb.append("${escapeCsv(tx.note)},")
            sb.append("${escapeCsv(recurringStr)},")
            sb.append("${escapeCsv(unlimitedStr)}\n")
        }

        return sb.toString()
    }

    private fun buildExcelXmlContent(txs: List<TxEntity>, accounts: List<AccountEntity>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
        val accMap = accounts.associateBy { it.id }

        val totalIncome = txs.filter { it.type == TxType.IN && !it.isTransfer }.sumOf { it.amount }
        val totalExpense = txs.filter { it.type == TxType.OUT && !it.isTransfer }.sumOf { it.amount }
        val totalTransfer = txs.filter { it.isTransfer }.sumOf { it.amount }

        val sb = StringBuilder()
        sb.append("""<?xml version="1.0"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:o="urn:schemas-microsoft-com:office:office"
 xmlns:x="urn:schemas-microsoft-com:office:excel"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:html="http://www.w3.org/TR/REC-html40">
 <Styles>
  <Style ss:ID="Default" ss:Name="Normal">
   <Alignment ss:Vertical="Center"/>
   <Borders/>
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="11" ss:Color="#000000"/>
   <Interior/>
   <NumberFormat/>
   <Protection/>
  </Style>
  <Style ss:ID="Header">
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#0B4F8A"/>
   </Borders>
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="11" ss:Color="#FFFFFF" ss:Bold="1"/>
   <Interior ss:Color="#0B4F8A" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="Title">
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="16" ss:Color="#0B4F8A" ss:Bold="1"/>
  </Style>
  <Style ss:ID="Subtitle">
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="10" ss:Color="#64748B"/>
  </Style>
  <Style ss:ID="Income">
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="11" ss:Color="#16A34A" ss:Bold="1"/>
   <NumberFormat ss:Format="#,##0"/>
  </Style>
  <Style ss:ID="Expense">
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="11" ss:Color="#DC2626" ss:Bold="1"/>
   <NumberFormat ss:Format="#,##0"/>
  </Style>
  <Style ss:ID="Currency">
   <NumberFormat ss:Format="#,##0"/>
  </Style>
  <Style ss:ID="SummaryLabel">
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="11" ss:Bold="1"/>
   <Interior ss:Color="#F1F5F9" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="SummaryValue">
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="11" ss:Bold="1"/>
   <Interior ss:Color="#F1F5F9" ss:Pattern="Solid"/>
   <NumberFormat ss:Format="#,##0"/>
  </Style>
 </Styles>
 <Worksheet ss:Name="Transaksi DRACK Wallet">
  <Table ss:DefaultRowHeight="20">
   <Column ss:Width="40"/>
   <Column ss:Width="80"/>
   <Column ss:Width="60"/>
   <Column ss:Width="80"/>
   <Column ss:Width="140"/>
   <Column ss:Width="120"/>
   <Column ss:Width="110"/>
   <Column ss:Width="200"/>
   <Column ss:Width="80"/>
   <Column ss:Width="80"/>
   <Row ss:Height="26">
    <Cell ss:MergeAcross="9" ss:StyleID="Title"><Data ss:Type="String">DRACK Wallet - Laporan Data Transaksi</Data></Cell>
   </Row>
   <Row ss:Height="18">
    <Cell ss:MergeAcross="9" ss:StyleID="Subtitle"><Data ss:Type="String">Diekspor pada: ${SimpleDateFormat("dd MMMM yyyy HH:mm:ss", Locale("id", "ID")).format(Date())} | Total ${txs.size} Transaksi</Data></Cell>
   </Row>
   <Row ss:Height="10"/>
   <Row ss:Height="24">
    <Cell ss:StyleID="Header"><Data ss:Type="String">No</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Tanggal</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Waktu</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Tipe</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Kategori</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Rekening</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Jumlah (IDR)</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Catatan</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Berulang</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Unlimited</Data></Cell>
   </Row>
""")

        txs.forEachIndexed { index, tx ->
            val dateStr = dateFormat.format(Date(tx.date))
            val timeStr = timeFormat.format(Date(tx.date))
            val typeStr = when {
                tx.isTransfer -> "Transfer"
                tx.type == TxType.IN -> "Pemasukan"
                else -> "Pengeluaran"
            }
            val cat = categoryOf(tx.categoryId)
            val catName = if (cat.icon.isNotBlank()) "${cat.icon} ${cat.name}" else cat.name
            val accName = accMap[tx.accountId]?.name ?: "Rekening #${tx.accountId}"
            val styleId = if (tx.type == TxType.IN) "Income" else "Expense"
            val recurringStr = if (tx.isRecurring) tx.recurringFrequency ?: "Ya" else "Tidak"
            val unlimitedStr = if (tx.isRecurring && tx.isUnlimitedRecurring) "♾️ Selamanya" else "-"
            val safeNote = xmlEscape(tx.note.ifBlank { cat.name })

            sb.append("""   <Row>
    <Cell><Data ss:Type="Number">${index + 1}</Data></Cell>
    <Cell><Data ss:Type="String">$dateStr</Data></Cell>
    <Cell><Data ss:Type="String">$timeStr</Data></Cell>
    <Cell><Data ss:Type="String">$typeStr</Data></Cell>
    <Cell><Data ss:Type="String">${xmlEscape(catName)}</Data></Cell>
    <Cell><Data ss:Type="String">${xmlEscape(accName)}</Data></Cell>
    <Cell ss:StyleID="$styleId"><Data ss:Type="Number">${tx.amount}</Data></Cell>
    <Cell><Data ss:Type="String">$safeNote</Data></Cell>
    <Cell><Data ss:Type="String">$recurringStr</Data></Cell>
    <Cell><Data ss:Type="String">$unlimitedStr</Data></Cell>
   </Row>
""")
        }

        // Summary Rows
        sb.append("""   <Row ss:Height="10"/>
   <Row ss:Height="22">
    <Cell ss:MergeAcross="5" ss:StyleID="SummaryLabel"><Data ss:Type="String">TOTAL PEMASUKAN</Data></Cell>
    <Cell ss:StyleID="Income"><Data ss:Type="Number">$totalIncome</Data></Cell>
   </Row>
   <Row ss:Height="22">
    <Cell ss:MergeAcross="5" ss:StyleID="SummaryLabel"><Data ss:Type="String">TOTAL PENGELUARAN</Data></Cell>
    <Cell ss:StyleID="Expense"><Data ss:Type="Number">$totalExpense</Data></Cell>
   </Row>
   <Row ss:Height="22">
    <Cell ss:MergeAcross="5" ss:StyleID="SummaryLabel"><Data ss:Type="String">SELISIH BERSIH (NET)</Data></Cell>
    <Cell ss:StyleID="SummaryValue"><Data ss:Type="Number">${totalIncome - totalExpense}</Data></Cell>
   </Row>
  </Table>
 </Worksheet>
</Workbook>""")

        return sb.toString()
    }

    private fun xmlEscape(str: String): String {
        return str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
