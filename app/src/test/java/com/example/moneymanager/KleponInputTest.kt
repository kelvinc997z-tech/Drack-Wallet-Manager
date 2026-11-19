package com.example.moneymanager

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Masukan Klepon 2.0 di HP harus sama dengan buildInput2() di web (data uji yang sama, hasil yang sama). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KleponInputTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private fun at(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private fun tx(id: Long, date: Long, cat: String, amount: Long, type: TxType, note: String = "", rec: Boolean = false) =
        TxEntity(id = id, accountId = 1, categoryId = cat, amount = amount, type = type, note = note, date = date, isRecurring = rec, recurringFrequency = if (rec) "MONTHLY" else null)

    @Test
    fun sameAsWeb() {
        val name = mapOf("food" to "Makan", "fun" to "Hiburan", "salary" to "Gaji")
        val txs = listOf(
            tx(1, at(2026, 10, 3), "salary", 5_000_000, TxType.IN), tx(2, at(2026, 10, 5), "food", 100_000, TxType.OUT),
            tx(3, at(2026, 11, 2), "salary", 5_000_000, TxType.IN), tx(4, at(2026, 11, 14), "food", 50_000, TxType.OUT, "[Kopi] latte"),
            tx(5, at(2026, 11, 15), "fun", 54_000, TxType.OUT, "Netflix", rec = true)
        )
        val subs = listOf(SubcategoryEntity(id = "sub_food_x", parentCategoryId = "food", name = "Kopi"))
        val debts = listOf(DebtEntity(id = 1, personName = "Budi", amount = 300_000, date = at(2026, 10, 1), dueDate = at(2026, 10, 20)))
        val j = KleponInput.build(
            txs = txs, ym = YearMonth.of(2026, 11), zone = zone, today = LocalDate.of(2026, 11, 19),
            categoryName = { name[it] ?: "Lainnya" }, subs = subs, debts = debts, entries = emptyList(),
            accountsTotal = 10_796_000, pockets = listOf(Triple("Darurat", 0L, 5_000_000L)),
            monthName = "November 2026", budget = null, nowMillis = at(2026, 11, 19)
        )
        val months = j.getJSONArray("months")
        assertEquals(2, months.length()) // bulan kosong di awal dibuang
        assertEquals("Okt 2026", months.getJSONObject(0).getString("label"))
        assertEquals(100_000, months.getJSONObject(0).getJSONObject("byCat").getLong("Makan"))
        assertEquals(104_000, months.getJSONObject(1).getLong("expense"))
        assertEquals(19, j.getInt("daysElapsed"))
        assertEquals("[0,0,0,0,0,50000,54000]", j.getJSONArray("weekday").toString()) // Sabtu & Minggu
        val cats = j.getJSONArray("categories")
        assertEquals("Hiburan", cats.getJSONObject(0).getString("name"))
        assertEquals("Kopi", cats.getJSONObject(1).getJSONArray("subs").getJSONObject(0).getString("name"))
        assertEquals("latte", j.getJSONArray("topTx").getJSONObject(1).getString("note"))
        assertEquals("Netflix", j.getJSONArray("recurring").getJSONObject(0).getString("title"))
        val d = j.getJSONObject("debts")
        assertEquals(300_000, d.getLong("debtRemaining")); assertEquals(1, d.getInt("overdueDebt")); assertEquals(0, d.getLong("lendRemaining"))
        assertEquals(JSONObject.NULL, j.get("budget"))
        assertEquals(false, j.toString().contains("Budi")) // nama orang tidak dikirim
    }

    @Test
    fun parsesWorkerMetrics() {
        val m = JSONObject("""{"version":2,"score":78,"status":"Sehat","months":[{"label":"Nov 2026","income":5000000,"expense":104000}],
            "trends":[{"name":"Makan","now":50000,"changePct":-21,"history":[100000,50000]},{"name":"Hiburan","now":54000,"changePct":null,"history":[0,54000]}],
            "patterns":{"peakDay":"Minggu","weekendSharePct":100,"weekday":[0,0,0,0,0,50000,54000],"topSubs":[],"unusual":[],"recurringMonthly":54000,"recurring":[{"title":"Netflix","amount":54000}]},
            "debt":{"debtRemaining":300000,"lendRemaining":0,"overdueDebt":1,"overdueLend":0,"debtToIncomePct":6},
            "assets":{"liquid":10796000,"emergencyMonths":null,"pockets":[]},
            "actionPlan":{"targets":[{"category":"Hiburan","weeklyCap":11000,"monthlySaving":8000}],"savingTarget":1000000,"safeDaily":null}}""")
        val v = KleponV2Ui.parse(m, null)
        assertEquals(78, v.score)
        assertEquals(null, v.trends[1].changePct)
        assertEquals(null, v.emergencyMonths)
        assertEquals(null, v.safeDaily)
        assertEquals(1, v.weeklyPlan.size) // tanpa narasi AI: rencana dari target pasti
        assertEquals("Minggu", v.peakDay)
    }
}
