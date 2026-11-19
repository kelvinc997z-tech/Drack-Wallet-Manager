package com.example.moneymanager

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/**
 * Masukan Klepon 2.0: ringkasan teragregasi untuk Worker (angka dihitung di otp-worker/src/klepon2.js).
 * Harus sama dengan buildInput2() di web/src/data/klepon.ts. Tanpa nama orang di utang/piutang.
 */
object KleponInput {
    private val SHORT = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val SUB_TAG = Regex("\\[([^\\]]+)\\]")

    /** Subkategori dari penanda "[Nama]" di catatan (hanya milik kategori transaksi), dan sisa catatan. */
    private fun splitSub(t: TxEntity, subs: List<SubcategoryEntity>): Pair<String?, String> {
        val own = subs.filter { it.parentCategoryId == t.categoryId && t.note.contains("[${it.name}]") }.maxByOrNull { it.name.length }
            ?: return null to t.note.trim()
        return own.name to t.note.replace("[${own.name}]", "").replace(Regex("\\s{2,}"), " ").trim()
    }

    fun build(
        txs: List<TxEntity>, ym: YearMonth, zone: ZoneId, today: java.time.LocalDate,
        categoryName: (String) -> String, subs: List<SubcategoryEntity>,
        debts: List<DebtEntity>, entries: List<DebtEntryEntity>,
        accountsTotal: Long, pockets: List<Triple<String, Long, Long>>, // nama, saldo, target
        monthName: String, budget: Long?, nowMillis: Long = System.currentTimeMillis()
    ): JSONObject {
        val real = txs.filter { !it.isTransfer }
        fun startOf(m: YearMonth) = m.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val months = (5 downTo 0).map { back ->
            val m = ym.minusMonths(back.toLong())
            val list = real.filter { it.date >= startOf(m) && it.date < startOf(m.plusMonths(1)) }
            val byCat = LinkedHashMap<String, Long>()
            var income = 0L; var expense = 0L
            for (t in list) if (t.type == TxType.IN) income += t.amount else { expense += t.amount; val n = categoryName(t.categoryId); byCat[n] = (byCat[n] ?: 0L) + t.amount }
            JSONObject().put("label", "${SHORT[m.monthValue - 1]} ${m.year}").put("income", income).put("expense", expense).put("byCat", JSONObject(byCat as Map<*, *>))
        }
        // Buang bulan kosong di awal (sama dengan web), bulan terakhir selalu ada
        val firstUsed = months.indexOfFirst { it.getLong("income") > 0 || it.getLong("expense") > 0 }.let { if (it < 0) months.size - 1 else it }
        val monthsArr = JSONArray(months.drop(firstUsed.coerceAtMost(months.size - 1)))

        val from = startOf(ym); val to = startOf(ym.plusMonths(1))
        val month = real.filter { it.date in from until to }
        val out = month.filter { it.type == TxType.OUT }
        data class Sub(val name: String, var amount: Long = 0, var count: Int = 0)
        data class Cat(val name: String, var amount: Long = 0, var count: Int = 0, val subs: LinkedHashMap<String, Sub> = LinkedHashMap())
        val cats = LinkedHashMap<String, Cat>()
        val weekday = LongArray(7)
        for (t in out) {
            val name = categoryName(t.categoryId)
            val c = cats.getOrPut(name) { Cat(name) }
            c.amount += t.amount; c.count++
            splitSub(t, subs).first?.let { sn -> c.subs.getOrPut(sn) { Sub(sn) }.apply { amount += t.amount; count++ } }
            weekday[Instant.ofEpochMilli(t.date).atZone(zone).dayOfWeek.value - 1] += t.amount // Senin = 0
        }
        val incomeCats = month.filter { it.type == TxType.IN }.groupBy { categoryName(it.categoryId) }.mapValues { (_, v) -> v.sumOf { it.amount } }
        val recurring = LinkedHashMap<String, JSONObject>()
        for (t in real.sortedBy { it.date }) if (t.isRecurring && t.type == TxType.OUT) {
            val title = splitSub(t, subs).second.ifBlank { categoryName(t.categoryId) }.take(40)
            recurring[title.lowercase()] = JSONObject().put("title", title).put("amount", t.amount).put("frequency", t.recurringFrequency ?: "MONTHLY")
        }
        val active = debts.map { it to it.remainingOf(entries) }.filter { it.second > 0 }
        fun sumBy(debt: Boolean) = active.filter { it.first.isDebt == debt }.sumOf { it.second }
        fun countBy(debt: Boolean) = active.count { it.first.isDebt == debt }
        fun overdue(debt: Boolean) = active.count { it.first.isDebt == debt && (it.first.dueDate ?: Long.MAX_VALUE) < nowMillis }
        val dim = ym.lengthOfMonth()

        return JSONObject()
            .put("monthName", monthName).put("budget", budget ?: JSONObject.NULL).put("daysInMonth", dim)
            .put("daysElapsed", if (YearMonth.from(today) == ym) today.dayOfMonth else dim)
            .put("months", monthsArr)
            .put("categories", JSONArray(cats.values.sortedByDescending { it.amount }.map { c ->
                JSONObject().put("name", c.name).put("amount", c.amount).put("count", c.count)
                    .put("subs", JSONArray(c.subs.values.sortedByDescending { it.amount }.map { JSONObject().put("name", it.name).put("amount", it.amount).put("count", it.count) }))
            }))
            .put("incomeCats", JSONArray(incomeCats.entries.sortedByDescending { it.value }.map { JSONObject().put("name", it.key).put("amount", it.value) }))
            .put("weekday", JSONArray(weekday.toList()))
            .put("topTx", JSONArray(out.sortedByDescending { it.amount }.take(5).map { t ->
                JSONObject().put("note", splitSub(t, subs).second.ifBlank { categoryName(t.categoryId) }.take(40)).put("category", categoryName(t.categoryId)).put("amount", t.amount)
            }))
            .put("recurring", JSONArray(recurring.values.take(15)))
            .put("debts", JSONObject().put("debtRemaining", sumBy(true)).put("lendRemaining", sumBy(false)).put("debtCount", countBy(true)).put("lendCount", countBy(false))
                .put("overdueDebt", overdue(true)).put("overdueLend", overdue(false)))
            .put("assets", JSONObject().put("accountsTotal", accountsTotal)
                .put("pockets", JSONArray(pockets.map { (n, b, g) -> JSONObject().put("name", n).put("balance", b).put("goal", g) })))
    }
}

internal fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter { it.isNotBlank() }

/** Hasil Klepon 2.0 yang ditampilkan di layar Analisis (dari metrik Worker + narasi Gemini). */
data class KleponV2Ui(
    val score: Int,
    val months: List<Triple<String, Long, Long>>,          // label, pemasukan, pengeluaran
    val trends: List<Trend>,
    val trendNote: String, val patternNote: String, val debtNote: String,
    val peakDay: String?, val weekendSharePct: Int?, val weekday: List<Long>,
    val topSubs: List<Triple<String, String, Long>>,        // subkategori, kategori, nominal
    val unusual: List<String>, val recurringMonthly: Long, val recurring: List<Pair<String, Long>>,
    val debtRemaining: Long, val lendRemaining: Long, val debtToIncomePct: Int?, val overdueDebt: Int, val overdueLend: Int,
    val emergencyMonths: Double?, val liquid: Long, val pockets: List<Triple<String, Long, Long>>,
    val weeklyPlan: List<String>, val targets: List<Triple<String, Long, Long>>, // kategori, batas/minggu, hemat/bulan
    val savingTarget: Long, val safeDaily: Long?
) {
    data class Trend(val name: String, val now: Long, val changePct: Int?, val history: List<Long>)

    fun fallbackObservations(): List<String> = listOfNotNull(
        trends.filter { it.changePct != null }.maxByOrNull { it.changePct!! }?.let { tr("{0} berubah {1}% dibanding rata-rata bulan sebelumnya.", it.name, it.changePct.toString()) },
        peakDay?.let { tr("Belanja paling besar di hari {0}.", tr(it)) },
        emergencyMonths?.let { tr("Dana darurat cukup untuk {0} bulan pengeluaran.", it.toString()) }
    )

    companion object {
        private fun JSONObject.intOrNull(k: String) = if (isNull(k) || !has(k)) null else optInt(k)
        private fun JSONArray?.objs(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

        fun parse(m: JSONObject, report: JSONObject?): KleponV2Ui {
            val p = m.optJSONObject("patterns") ?: JSONObject()
            val d = m.optJSONObject("debt") ?: JSONObject()
            val a = m.optJSONObject("assets") ?: JSONObject()
            val plan = m.optJSONObject("actionPlan") ?: JSONObject()
            val targets = plan.optJSONArray("targets").objs().map { Triple(it.optString("category"), it.optLong("weeklyCap"), it.optLong("monthlySaving")) }
            val aiPlan = report?.optJSONArray("weeklyPlan").objs().filter { it.optString("action").isNotBlank() }
                .map { tr("Minggu {0} · {1}: {2}", it.optInt("week").toString(), it.optString("focus"), it.optString("action")) }.take(4)
            val trends = m.optJSONArray("trends").objs().map { t ->
                val h = t.optJSONArray("history"); Trend(t.optString("name"), t.optLong("now"), t.intOrNull("changePct"), (0 until (h?.length() ?: 0)).map { h!!.optLong(it) })
            }
            return KleponV2Ui(
                score = m.optInt("score"),
                months = m.optJSONArray("months").objs().map { Triple(it.optString("label"), it.optLong("income"), it.optLong("expense")) },
                trends = trends,
                trendNote = report?.optString("trendNote").orEmpty(), patternNote = report?.optString("patternNote").orEmpty(), debtNote = report?.optString("debtNote").orEmpty(),
                peakDay = if (p.isNull("peakDay")) null else p.optString("peakDay").ifBlank { null },
                weekendSharePct = p.intOrNull("weekendSharePct"),
                weekday = p.optJSONArray("weekday").let { w -> (0 until (w?.length() ?: 0)).map { w!!.optLong(it) } },
                topSubs = p.optJSONArray("topSubs").objs().map { Triple(it.optString("name"), it.optString("category"), it.optLong("amount")) },
                unusual = p.optJSONArray("unusual").objs().map { tr("{0} ({1}) {2}, {3}× rata-rata kategorinya", it.optString("note"), it.optString("category"), it.optLong("amount").rp(), it.optDouble("timesAvg").toString()) },
                recurringMonthly = p.optLong("recurringMonthly"),
                recurring = p.optJSONArray("recurring").objs().map { it.optString("title") to it.optLong("amount") },
                debtRemaining = d.optLong("debtRemaining"), lendRemaining = d.optLong("lendRemaining"), debtToIncomePct = d.intOrNull("debtToIncomePct"),
                overdueDebt = d.optInt("overdueDebt"), overdueLend = d.optInt("overdueLend"),
                emergencyMonths = if (a.isNull("emergencyMonths") || !a.has("emergencyMonths")) null else a.optDouble("emergencyMonths"),
                liquid = a.optLong("liquid"),
                pockets = a.optJSONArray("pockets").objs().map { Triple(it.optString("name"), it.optLong("balance"), it.optLong("goal")) },
                weeklyPlan = aiPlan.ifEmpty { targets.map { (c, cap, save) -> tr("Batasi {0} maksimal {1} per minggu (hemat ±{2}/bulan).", c, cap.rp(), save.rp()) } },
                targets = targets, savingTarget = plan.optLong("savingTarget"),
                safeDaily = if (plan.isNull("safeDaily") || !plan.has("safeDaily")) null else plan.optLong("safeDaily")
            )
        }
    }
}
