package com.example.moneymanager

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Ringkasan kartu rekening: pengeluaran minggu ini (Senin–sekarang) dan saldo akhir hari selama 30 hari. */
data class CardStats(val weekOut: Long, val spark: List<Long>)

/** Logika tampilan "tumpukan kartu" rekening. Sama dengan web/src/data/accountCards.ts. */
object AccountCards {
    /** Warna kartu per jenis bila rekening tidak memakai logo merek. */
    fun typeColor(type: String): Long = when (AccountType.from(type)) {
        AccountType.TUNAI -> 0xFF22C55E
        AccountType.EWALLET -> 0xFF7C3AED
        AccountType.TABUNGAN -> 0xFF7DD3FC
        AccountType.BANK -> 0xFFC6F432
        AccountType.INVESTASI -> 0xFFF97316
        AccountType.KARTU_KREDIT -> 0xFFDC2626
        AccountType.LAINNYA -> 0xFF64748B
    }

    fun cardColor(a: AccountEntity): Long = BrandLogos.find(a.icon)?.bg ?: typeColor(a.type)

    /** Teks di atas kartu: putih atau hampir hitam, mana yang kontrasnya lebih tinggi (selalu ≥ 4,5:1 untuk palet di atas). */
    fun textOn(bg: Long): Long = if (BrandLogos.whiteBetter(bg)) 0xFFFFFFFF else 0xFF111111

    /** Pengeluaran = OUT bukan transfer dan bukan setoran ke kantong. */
    private fun isSpend(t: LedgerTx) = t.type == TxType.OUT && !t.isTransfer && t.pocketId == null

    fun stats(accountId: Long, balance: Long, txs: List<LedgerTx>, now: Long, zone: ZoneId): CardStats {
        val mine = txs.filter { it.accountId == accountId }
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay(zone).toInstant().toEpochMilli()
        val weekOut = mine.filter { isSpend(it) && it.date in weekStart..now }.sumOf { it.amount }
        val from = today.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli()
        // Tanpa transaksi 30 hari terakhir: tidak ada grafik (jangan menggambar garis datar palsu)
        if (mine.none { it.date >= from }) return CardStats(weekOut, emptyList())
        val spark = (29 downTo 0).map { back ->
            val endOfDay = endOf(today.minusDays(back.toLong()), zone)
            balance - mine.filter { it.date >= endOfDay }.sumOf { if (it.type == TxType.IN) it.amount else -it.amount }
        }
        return CardStats(weekOut, spark)
    }

    private fun endOf(d: LocalDate, zone: ZoneId) = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    /** "Rp 48.750.000" → ("Rp 48.750", ".000"): ribuan terakhir ditampilkan lebih tipis. */
    fun splitThousands(formatted: String): Pair<String, String> {
        val i = formatted.lastIndexOf('.')
        return if (i < 0 || formatted.length - i != 4) formatted to "" else formatted.substring(0, i) to formatted.substring(i)
    }
}
