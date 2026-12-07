package com.example.moneymanager

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Draf catatan dari satu notifikasi bank/e-wallet. Hanya ini yang disimpan untuk tawaran; teks notifikasi mentah
 * tidak pernah disimpan atau dicatat ke log.
 */
data class NotifDraft(
    val amount: Long,
    val isExpense: Boolean,
    /** Penerima/pengirim/toko bila terbaca, maksimal 40 karakter; kosong bila tidak ada. */
    val note: String,
    val sourceLabel: String
)

/**
 * Pengurai notifikasi bank dan e-wallet Indonesia. Objek MURNI Kotlin (tanpa Android) supaya bisa dites di JVM.
 *
 * Prinsip: presisi di atas cakupan. Bila ragu (OTP, promo, pengingat tagihan, notifikasi saldo, transaksi gagal,
 * arah uang tidak jelas, nominal tidak ada atau lebih dari satu) hasilnya null dan tidak ada tawaran.
 *
 * Format teks nyata tiap aplikasi BELUM diverifikasi; aturan di sini berdasarkan pola umum bahasa notifikasi bank.
 */
object BankNotificationParser {
    /** Kolom nominal di layar Catat dibatasi 12 digit, jadi batas atas yang sama dipakai di sini. */
    const val MAX_AMOUNT = 999_999_999_999L
    private const val MAX_INPUT = 800
    private const val MAX_NOTE = 40

    private const val TOPUP = "top(?:up|-up| up)"

    private fun words(vararg w: String): Regex =
        Regex("\\b(?:" + w.joinToString("|") { it.replace(" ", "\\s+") } + ")\\b")

    // Pesan keamanan: kode sekali pakai, PIN, kata sandi, login
    private val AUTH = words(
        "otp", "kode verifikasi", "kode otp", "kode rahasia", "kode keamanan", "kode login", "kode akses",
        "verification code", "one-time", "one time", "pin", "password", "kata sandi",
        "jangan berikan", "jangan bagikan", "jangan beritahu", "verifikasi", "login", "log in", "perangkat baru"
    )

    private val FAILED = words(
        "gagal", "tidak berhasil", "belum berhasil", "dibatalkan", "batal", "ditolak", "failed", "failure",
        "declined", "expired", "kedaluwarsa", "kadaluarsa", "tidak cukup", "tidak mencukupi", "dikembalikan", "pending"
    )

    private val COMPLETED = words(
        "berhasil", "sukses", "successful", "successfully", "success", "lunas",
        "telah (?:di)?(?:kirim|bayar|transfer|terima|debit)", "sudah (?:di)?(?:bayar|kirim|terima|debit)", "didebit"
    )

    private val PROMO = words(
        "promo", "promosi", "cashback", "diskon", "voucher", "kupon", "hadiah", "undian", "penawaran", "bonus", "poin",
        "potongan", "dapatkan", "klaim", "nikmati", "gratis", "hemat", "flash sale", "tukarkan", "reward", "coupon",
        "discount", "offer"
    )

    private val REMINDER = words(
        "jatuh tempo", "segera", "jangan lupa", "yuk", "ayo", "pengingat", "reminder", "ingatkan", "belum dibayar",
        "belum lunas", "menunggu pembayaran", "selesaikan pembayaran", "batas waktu", "bayar sebelum",
        "sebelum tanggal", "tagihan", "invoice", "due"
    )

    private val CREDIT_CARD = Regex("(?:tagihan\\s+)?(?:kartu\\s+kredit|credit\\s+card)")

    // Arah uang. "Kuat" menentukan sendiri, "lemah" hanya kata umum.
    private val STRONG_INCOME = words(
        "dana masuk", "uang masuk", "transfer masuk", "terima uang", "menerima uang", "kamu menerima", "anda menerima",
        "setoran", "setor tunai", "penerimaan", "pembayaran diterima", "pembayaran masuk", "pembayaran dari",
        "pembayaran qris diterima", "$TOPUP diterima", "kredit\\w*", "dikredit\\w*", "credited", "incoming", "mengirimimu",
        "you received", "received"
    )
    private val WEAK_INCOME = words("diterima", "menerima")
    private val STRONG_EXPENSE = words(
        "transfer berhasil", "transfer ke", "transfer keluar", "pembayaran berhasil", "pembayaran ke", "pembayaran di",
        "pembayaran qris", "qris berhasil", "pembelian", "membayar", "tarik tunai", "penarikan", "dana keluar",
        "uang keluar", "saldo keluar", "didebit", "debit", "$TOPUP berhasil", "transaksi di", "bertransaksi di",
        "kamu mengirim", "anda mengirim", "purchase", "you paid", "payment successful", "payment to", "paid"
    )
    private val WEAK_EXPENSE = words(
        "transfer", "pembayaran", "bayar", "qris", "payment", TOPUP, "mengirim", "pengiriman", "kirim uang", "belanja"
    )

    // Nominal: "Rp1.250.000", "Rp 45.000,00", "IDR 45,000.00", "Rp45rb", "Rp1,5jt", "45.000 IDR". Tanpa awalan Rp/IDR
    // (mis. "45K" saja) tidak dianggap harga.
    private val AMOUNT = Regex(
        "(?i)\\b(?:rp|idr)\\.?\\s*(\\d[\\d.,]*)(?:\\s?(rb|ribu|k|jt|juta)\\b)?|(\\d[\\d.,]*)\\s*(?:rupiah|idr)\\b"
    )

    // Konteks di depan nominal yang menandakan BUKAN nilai transaksi (saldo, cashback, biaya, batas)
    private val NOT_TX_BEFORE = Regex(
        "(?:\\b(?:saldo|sisa|balance|cashback|diskon|potongan|bonus|poin|voucher|kupon|promo|hemat|hadiah|limit|batas|minimal|maksimal|min|maks)" +
            "(?:\\s+[\\w']+){0,3}|\\b(?:biaya admin|biaya layanan|biaya transfer|biaya|admin|fee|charge|ongkir))\\s*[:=]?\\s*$"
    )
    private val NOT_TX_AFTER = Regex("^\\s*(?:cashback|diskon|potongan|bonus|poin|hemat)\\b")

    /**
     * Ubah satu notifikasi menjadi draf, atau null bila bukan transaksi selesai yang jelas.
     * [title] dan [text] boleh null atau kosong.
     */
    fun parse(packageName: String, title: String?, text: String?): NotifDraft? {
        val raw = listOfNotNull(title, text).joinToString(" ").take(MAX_INPUT)
        val flat = raw.replace(Regex("\\s+"), " ").trim()
        if (flat.isEmpty()) return null
        val low = flat.lowercase(Locale.ROOT)

        if (AUTH.containsMatchIn(low)) return null
        if (FAILED.containsMatchIn(low)) return null
        val completed = COMPLETED.containsMatchIn(low)
        if (!completed && (PROMO.containsMatchIn(low) || REMINDER.containsMatchIn(low))) return null

        val amount = pickAmount(flat) ?: return null
        val expense = direction(CREDIT_CARD.replace(low, " ")) ?: return null
        val source = NotifSources.labelFor(packageName) ?: packageName
        return NotifDraft(amount, expense, extractNote(flat, expense), source)
    }

    /** true = pengeluaran, false = pemasukan, null = tidak jelas. */
    private fun direction(low: String): Boolean? {
        val sI = STRONG_INCOME.containsMatchIn(low)
        val sE = STRONG_EXPENSE.containsMatchIn(low)
        val wI = WEAK_INCOME.containsMatchIn(low)
        val wE = WEAK_EXPENSE.containsMatchIn(low)
        return when {
            sI && sE -> null
            sI -> false
            sE -> true
            wI -> false // "diterima"/"menerima" mengalahkan kata umum "transfer"/"pembayaran"
            wE -> true
            else -> null
        }
    }

    /** Nominal transaksi tunggal, atau null bila tidak ada, ambigu (lebih dari satu nilai berbeda), atau tidak terbaca. */
    private fun pickAmount(flat: String): Long? {
        val values = LinkedHashSet<Long>()
        var prevEnd = 0
        for (m in AMOUNT.findAll(flat)) {
            val start = m.range.first
            val end = m.range.last + 1
            val before = flat.substring(maxOf(prevEnd, start - 40), start).lowercase(Locale.ROOT).trimEnd()
            val after = flat.substring(end, minOf(flat.length, end + 20)).lowercase(Locale.ROOT)
            prevEnd = end
            if (NOT_TX_BEFORE.containsMatchIn(before) || NOT_TX_AFTER.containsMatchIn(after)) continue
            val num = m.groupValues[1].ifEmpty { m.groupValues[3] }
            val unit = m.groupValues[2].ifEmpty { null }
            values.add(parseAmount(num, unit?.lowercase(Locale.ROOT)) ?: return null)
        }
        return values.singleOrNull()
    }

    /**
     * Baca teks nominal ke rupiah utuh. Titik/koma boleh sebagai pemisah ribuan atau desimal (pecahan dibuang):
     * "1.250.000", "45.000,00", "45,000.00", "1.250". Bentuk yang meragukan menghasilkan null.
     * [unit]: rb/ribu/k = ribu, jt/juta = juta; hanya dipakai bersama awalan Rp/IDR.
     */
    internal fun parseAmount(num: String, unit: String? = null): Long? {
        val s = num.trimEnd('.', ',')
        if (s.isEmpty() || !s[0].isDigit()) return null
        val dots = s.count { it == '.' }
        val commas = s.count { it == ',' }
        val integer: String
        var frac = ""
        if (dots > 0 && commas > 0) {
            val decPos = maxOf(s.lastIndexOf('.'), s.lastIndexOf(','))
            val decChar = s[decPos]
            val thouChar = if (decChar == '.') ',' else '.'
            if (s.count { it == decChar } != 1) return null
            val before = s.substring(0, decPos)
            val after = s.substring(decPos + 1)
            if (after.length !in 1..2 || !after.all { it.isDigit() }) return null
            if (!validGroups(before, thouChar)) return null
            integer = before.replace(thouChar.toString(), "")
            frac = after
        } else if (dots + commas > 1) {
            val sep = if (dots > 0) '.' else ','
            if (!validGroups(s, sep)) return null
            integer = s.replace(sep.toString(), "")
        } else if (dots + commas == 1) {
            val pos = s.indexOfFirst { it == '.' || it == ',' }
            val before = s.substring(0, pos)
            val after = s.substring(pos + 1)
            if (!before.all { it.isDigit() } || !after.all { it.isDigit() }) return null
            when {
                after.length == 3 && before.length in 1..3 && unit == null -> integer = before + after
                after.length in 1..2 -> { integer = before; frac = after }
                else -> return null
            }
        } else {
            if (!s.all { it.isDigit() }) return null
            integer = s
        }
        if (integer.length > 13) return null
        val value: Long = if (unit != null) {
            val mult = when (unit) {
                "rb", "ribu", "k" -> 1_000L
                "jt", "juta" -> 1_000_000L
                else -> return null
            }
            val bd = BigDecimal(integer + "." + frac.ifEmpty { "0" }).multiply(BigDecimal.valueOf(mult)).setScale(0, RoundingMode.DOWN)
            if (bd > BigDecimal.valueOf(MAX_AMOUNT)) return null
            bd.toLong()
        } else {
            integer.toLongOrNull() ?: return null
        }
        return value.takeIf { it in 1..MAX_AMOUNT }
    }

    private fun validGroups(s: String, sep: Char): Boolean {
        val g = s.split(sep)
        if (g.size < 2) return false
        if (g.any { it.isEmpty() || !it.all { c -> c.isDigit() } }) return false
        return g[0].length in 1..3 && g.drop(1).all { it.length == 3 }
    }

    // Penerima/pengirim/toko ----------------------------------------------------------------------------------

    private val PREFIX_NAME = Regex("(?i)\\b(?:atas nama|a\\.n\\.?)\\s+([^\\n]{2,60})")
    private val PREFIX_TO = Regex("(?i)\\b(?:kepada|ke|to|merchant|penerima)\\s+([^\\n]{2,60})")
    private val PREFIX_AT = Regex("(?i)\\b(?:di|at)\\s+([^\\n]{2,60})")
    private val PREFIX_FROM = Regex("(?i)\\b(?:dari|from|oleh|pengirim)\\s+([^\\n]{2,60})")

    private val STOP = Regex(
        "(?i)\\s+(?:berhasil|sukses|sebesar|senilai|dengan|pada|via|melalui|menggunakan|untuk|no|nomor|tgl|tanggal|jam|pukul|ref|id|karena|saldo|dari|ke)\\b|[,;:!()\\[\\]]|\\.\\s|\\.$|\\s+(?:rp|idr)\\.?\\s*\\d|\\s-\\s|\\s\\u00B7\\s|\\s\\|"
    )
    private val MASKED = Regex("[\\d*xX\\u2022]{4,}")
    private val GENERIC = Regex("(?i)^(?:rekening|akun|account|no\\b|nomor|virtual|va\\b|e-?wallet|dompet|anda|kamu|saldo|tujuan|bank)\\b.*")

    private fun extractNote(flat: String, expense: Boolean): String {
        val order = if (expense) listOf(PREFIX_NAME, PREFIX_TO, PREFIX_AT) else listOf(PREFIX_FROM, PREFIX_NAME)
        for (re in order) {
            for (m in re.findAll(flat)) {
                cleanName(m.groupValues[1])?.let { return it }
            }
        }
        return ""
    }

    private fun cleanName(candidate: String): String? {
        var c = candidate
        STOP.find(c)?.let { c = c.substring(0, it.range.first) }
        // Nomor rekening/kartu tidak ikut ke catatan
        c = c.split(' ').filter { it.isNotEmpty() && !MASKED.matches(it) }.joinToString(" ")
        c = c.trim(' ', '.', '-', '*').take(MAX_NOTE).trim()
        if (c.count { it.isLetter() } < 2) return null
        if (GENERIC.matches(c)) return null
        if (c.contains('@')) return null
        return c
    }

    // Anti-duplikat -------------------------------------------------------------------------------------------

    /** Kunci deterministik: paket + nominal + menit (waktu dibagi 60 detik). */
    fun dedupeKey(packageName: String, amount: Long, atMillis: Long): String = "$packageName|$amount|${atMillis / 60_000L}"
}

/**
 * Peredam notifikasi ganda (aplikasi sering memperbarui notifikasi yang sama). Murni: riwayat berupa daftar kunci
 * dari [BankNotificationParser.dedupeKey], disimpan pemanggil.
 */
object NotifDedupe {
    const val WINDOW_MINUTES = 10L

    private fun minuteOf(key: String): Long? = key.substringAfterLast('|', "").toLongOrNull()

    /** true bila paket yang sama sudah menawarkan nominal yang sama dalam [WINDOW_MINUTES] menit terakhir. */
    fun isRepeat(history: Collection<String>, packageName: String, amount: Long, atMillis: Long): Boolean {
        val minute = atMillis / 60_000L
        val prefix = "$packageName|$amount|"
        return history.any { k ->
            k.startsWith(prefix) && (minuteOf(k)?.let { kotlin.math.abs(minute - it) < WINDOW_MINUTES } == true)
        }
    }

    /** Tambahkan [key] dan buang kunci yang sudah lewat jendela waktu. */
    fun record(history: Collection<String>, key: String, atMillis: Long): List<String> {
        val minute = atMillis / 60_000L
        return (history.filter { k -> minuteOf(k)?.let { minute - it < WINDOW_MINUTES } == true } + key).distinct()
    }
}
