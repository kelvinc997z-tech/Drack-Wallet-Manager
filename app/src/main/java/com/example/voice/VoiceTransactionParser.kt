package com.example.voice

import com.example.data.model.FinanceConstants
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import java.util.Locale
import java.util.regex.Pattern

data class ParsedVoiceResult(
    val rawText: String,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val paymentMethod: String,
    val isParsedSuccessfully: Boolean = true
)

object VoiceTransactionParser {

    fun parse(text: String): ParsedVoiceResult {
        val clean = text.trim()
        val lower = clean.lowercase(Locale.ROOT)

        // 1. Determine Transaction Type
        val incomeKeywords = listOf(
            "gaji", "bonus", "thr", "terima", "masuk", "dapat", "penjualan",
            "omset", "untung", "dividen", "cashback", "insentif", "reimbursement"
        )
        val isIncome = incomeKeywords.any { lower.contains(it) }
        val type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE

        // 2. Extract Amount
        val amount = extractAmount(lower)

        // 3. Determine Payment Method
        val paymentMethod = when {
            lower.contains("gopay") || lower.contains("ovo") || lower.contains("dana") ||
                    lower.contains("shopeepay") || lower.contains("qris") || lower.contains("ewallet") || lower.contains("e-wallet") ->
                "E-Wallet (GoPay/OVO/DANA)"
            lower.contains("transfer") || lower.contains("bca") || lower.contains("mandiri") ||
                    lower.contains("bri") || lower.contains("bni") || lower.contains("bank") ->
                "Transfer Bank"
            lower.contains("kartu kredit") || lower.contains("credit card") || lower.contains("cc") ->
                "Kartu Kredit"
            lower.contains("debit") || lower.contains("kartu debit") ->
                "Kartu Debit"
            else -> "Tunai"
        }

        // 4. Determine Category
        val category = determineCategory(lower, type)

        // 5. Clean Title
        val title = cleanTitle(clean, amount, type, paymentMethod)

        return ParsedVoiceResult(
            rawText = clean,
            title = if (title.isBlank()) if (type == TransactionType.INCOME) "Pemasukan Suara" else "Pengeluaran Suara" else title,
            amount = if (amount <= 0.0) 25000.0 else amount,
            type = type,
            category = category,
            paymentMethod = paymentMethod,
            isParsedSuccessfully = amount > 0
        )
    }

    private fun extractAmount(text: String): Double {
        // Pattern 1: numbers followed by "juta" or "jt", e.g. "1.5 juta", "2 juta", "2jt", "1,5jt"
        val jutaPattern = Pattern.compile("([0-9]+(?:[.,][0-9]+)?)\\s*(?:juta|jt)")
        val jutaMatcher = jutaPattern.matcher(text)
        if (jutaMatcher.find()) {
            val numStr = jutaMatcher.group(1)?.replace(",", ".") ?: "0"
            val num = numStr.toDoubleOrNull() ?: 0.0
            return num * 1_000_000.0
        }

        // Pattern 2: numbers followed by "ribu" or "rb" or "k", e.g. "25 ribu", "50rb", "100k"
        val ribuPattern = Pattern.compile("([0-9]+(?:[.,][0-9]+)?)\\s*(?:ribu|rb|k\\b)")
        val ribuMatcher = ribuPattern.matcher(text)
        if (ribuMatcher.find()) {
            val numStr = ribuMatcher.group(1)?.replace(",", ".") ?: "0"
            val num = numStr.toDoubleOrNull() ?: 0.0
            return num * 1_000.0
        }

        // Pattern 3: Indonesian word numbers like "seratus ribu", "dua ratus ribu", "satu juta"
        val wordAmount = parseWordNumbers(text)
        if (wordAmount > 0) return wordAmount

        // Pattern 4: Formatted or plain currency numbers, e.g. "Rp 50.000", "50.000", "50000"
        val plainPattern = Pattern.compile("(?:rp\\.?)?\\s*([0-9]{1,3}(?:\\.[0-9]{3})+(?:,[0-9]+)?|[0-9]{4,})")
        val plainMatcher = plainPattern.matcher(text)
        if (plainMatcher.find()) {
            val rawNum = plainMatcher.group(1) ?: ""
            val normalized = rawNum.replace(".", "").replace(",", ".")
            return normalized.toDoubleOrNull() ?: 0.0
        }

        return 0.0
    }

    private fun parseWordNumbers(text: String): Double {
        var result = 0.0
        if (text.contains("satu juta") || text.contains("sejuta")) result += 1_000_000.0
        if (text.contains("dua juta")) result += 2_000_000.0
        if (text.contains("tiga juta")) result += 3_000_000.0
        if (text.contains("lima juta")) result += 5_000_000.0
        if (text.contains("sepuluh juta")) result += 10_000_000.0

        if (text.contains("seratus ribu")) result += 100_000.0
        if (text.contains("dua ratus ribu")) result += 200_000.0
        if (text.contains("tiga ratus ribu")) result += 300_000.0
        if (text.contains("empat ratus ribu")) result += 400_000.0
        if (text.contains("lima ratus ribu")) result += 500_000.0
        if (text.contains("lima puluh ribu")) result += 50_000.0
        if (text.contains("dua puluh lima ribu")) result += 25_000.0
        if (text.contains("sepuluh ribu")) result += 10_000.0
        if (text.contains("dua puluh ribu")) result += 20_000.0

        return result
    }

    private fun determineCategory(text: String, type: TransactionType): String {
        if (type == TransactionType.INCOME) {
            return when {
                text.contains("bonus") || text.contains("thr") || text.contains("insentif") -> "Bonus & THR"
                text.contains("bisnis") || text.contains("jual") || text.contains("omset") || text.contains("dagang") -> "Bisnis & Penjualan"
                text.contains("investasi") || text.contains("dividen") || text.contains("saham") || text.contains("crypto") -> "Investasi & Dividen"
                text.contains("hadiah") || text.contains("hibah") || text.contains("angpao") -> "Hadiah & Hibah"
                else -> "Gaji & Upah"
            }
        }

        // Expense categories
        return when {
            listOf("makan", "minum", "kopi", "cafe", "soto", "bakso", "nasi", "ayam", "mie", "restoran", "dinner", "sarapan", "snack", "roti", "jajan", "kuliner").any { text.contains(it) } ->
                "Makanan & Minuman"
            listOf("bensin", "pertalite", "pertamax", "solar", "gojek", "grab", "maxim", "tol", "parkir", "ojek", "angkot", "kereta", "krl", "mrt", "busway", "service", "motor", "mobil").any { text.contains(it) } ->
                "Transportasi"
            listOf("listrik", "pln", "air", "pdam", "wifi", "indihome", "biznet", "pulsa", "paket data", "bpjs", "iuran", "pbb", "tagihan").any { text.contains(it) } ->
                "Tagihan & Utilitas"
            listOf("belanja", "baju", "celana", "sepatu", "indomaret", "alfamart", "supermarket", "mall", "shopee", "tokopedia", "tiktok shop", "skincare", "tas").any { text.contains(it) } ->
                "Belanja"
            listOf("bioskop", "film", "cinema", "game", "steam", "topup", "karaoke", "jalan-jalan", "liburan", "staycation", "pantai", "gunung").any { text.contains(it) } ->
                "Hiburan & Rekreasi"
            listOf("obat", "dokter", "apotek", "klinik", "rumah sakit", "vitamin", "rapid", "periksa").any { text.contains(it) } ->
                "Kesehatan"
            listOf("sekolah", "kuliah", "spp", "buku", "kursus", "les", "ujian", "seminar", "skripsi").any { text.contains(it) } ->
                "Pendidikan"
            listOf("susu", "pampers", "anak", "istri", "orang tua", "keluarga").any { text.contains(it) } ->
                "Keluarga & Anak"
            else -> "Lainnya"
        }
    }

    private fun cleanTitle(raw: String, amount: Double, type: TransactionType, paymentMethod: String): String {
        // Strip common trailing amount phrases or payment phrases to make clean title
        var title = raw
        val removePhrases = listOf(
            "pakai gopay", "pakai ovo", "pakai dana", "pakai qris", "pakai transfer", "pakai tunai",
            "pakai cash", "lewat transfer", "via transfer", "kartu kredit", "debit",
            "sebesar", "seharga", "sejumlah", "rp", "rupiah"
        )
        for (phrase in removePhrases) {
            title = title.replace(Regex("(?i)\\b$phrase\\b"), "")
        }

        // Remove number with juta/ribu/k/rb
        title = title.replace(Regex("(?i)[0-9]+(?:[.,][0-9]+)?\\s*(?:juta|jt|ribu|rb|k\\b)"), "")
        title = title.replace(Regex("(?i)[0-9]{1,3}(?:\\.[0-9]{3})+"), "")
        title = title.replace(Regex("[0-9]{4,}"), "")

        // Capitalize first letter of each word
        title = title.trim().replace(Regex("\\s+"), " ")
        if (title.isBlank()) return if (type == TransactionType.INCOME) "Pemasukan" else "Pengeluaran"

        return title.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }
}
