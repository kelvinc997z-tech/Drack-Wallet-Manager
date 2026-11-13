package com.example.data.repository

import com.example.data.model.CycleDay
import com.example.data.model.CyclePhase
import com.example.data.model.CycleSettings
import com.example.data.model.CycleShare
import com.example.moneymanager.Supa
import com.example.moneymanager.tr
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.time.LocalDate

/**
 * Siklus di Supabase. Catatan harian dan pengaturan ada di `cycle_days`/`cycle_settings` (RLS hanya pemilik,
 * pasangan pun tidak bisa membaca). Yang dibagikan hanya satu ringkasan di `couple_docs` coll `cycle_share`.
 * Sengaja tanpa Log.*: nilai kesehatan tidak boleh masuk log.
 */
class CycleRepository(private val couple: CoupleRepository) {

    private val sb get() = Supa.client

    private fun uid(): String = Supa.currentUser()?.uid ?: throw IllegalStateException(tr("Masuk ke akun DRACK dulu."))

    /** Catatan sejak [since] (satu kueri untuk bulan yang ditampilkan dan riwayat). */
    suspend fun loadDays(since: LocalDate): Result<List<CycleDay>> = runCatching {
        sb.from("cycle_days").select {
            filter { gte("day", since.toString()) }
            limit(2000)
        }.decodeList<JsonObject>().mapNotNull(::rowToDay)
    }

    suspend fun loadSettings(): Result<CycleSettings> = runCatching {
        val r = sb.from("cycle_settings").select { filter { eq("user_id", uid()) } }.decodeList<JsonObject>().firstOrNull()
            ?: return@runCatching CycleSettings()
        CycleSettings(
            cycleLength = (r["cycle_length"] as? JsonPrimitive)?.intOrNull ?: 28,
            periodLength = (r["period_length"] as? JsonPrimitive)?.intOrNull ?: 5,
            shareWithPartner = (r["share_with_partner"] as? JsonPrimitive)?.contentOrNull == "true",
        )
    }

    suspend fun saveDay(d: CycleDay): Result<Unit> = runCatching {
        sb.from("cycle_days").upsert(buildJsonObject {
            put("user_id", uid()); put("day", d.day.toString()); put("flow", d.flow.coerceIn(0, 3))
            put("symptoms", JsonArray(d.symptoms.take(12).map { JsonPrimitive(it.take(40)) }))
            put("mood", d.mood?.take(40)?.let { JsonPrimitive(it) } ?: JsonNull)
            put("note", d.note?.trim()?.take(300)?.takeIf { it.isNotEmpty() }?.let { JsonPrimitive(it) } ?: JsonNull)
            put("updated_at", java.time.Instant.now().toString())
        }) { onConflict = "user_id,day" }
        Unit
    }

    suspend fun deleteDay(day: LocalDate): Result<Unit> = runCatching {
        sb.from("cycle_days").delete { filter { eq("user_id", uid()); eq("day", day.toString()) } }
        Unit
    }

    suspend fun saveSettings(s: CycleSettings): Result<Unit> = runCatching {
        sb.from("cycle_settings").upsert(buildJsonObject {
            put("user_id", uid())
            put("cycle_length", s.cycleLength.coerceIn(15, 60)); put("period_length", s.periodLength.coerceIn(1, 14))
            put("share_with_partner", s.shareWithPartner)
            put("updated_at", java.time.Instant.now().toString())
        }) { onConflict = "user_id" }
        Unit
    }

    /** Hapus semua catatan harian dan kembalikan pengaturan ke bawaan (termasuk berbagi: mati). */
    suspend fun deleteAll(): Result<Unit> = runCatching {
        val me = uid()
        sb.from("cycle_days").delete { filter { eq("user_id", me) } }
        saveSettings(CycleSettings()).getOrThrow()
    }

    // ------------------------------------------------------------------ ringkasan untuk pasangan

    suspend fun putShare(coupleId: String, s: CycleShare): Result<Unit> = runCatching {
        couple.putDoc(coupleId, COLL, uid(), mapOf(
            "phase" to s.phase.code, "cycleDay" to s.cycleDay, "nextPeriodStart" to s.nextPeriodStart.toString(),
            "daysUntil" to s.daysUntil, "updatedAt" to s.updatedAt,
        ))
    }

    suspend fun deleteShare(coupleId: String): Result<Unit> = runCatching { couple.deleteDoc(coupleId, COLL, uid()) }

    /** Ringkasan pasangan (null bila pasangan tidak membagikan). */
    fun observePartnerShare(coupleId: String, partnerUid: String): Flow<CycleShare?> =
        couple.live("couple_docs", "couple_id", coupleId) {
            couple.getDoc(coupleId, COLL, partnerUid)?.let(::mapToShare)
        }

    /** Satu kali ambil ringkasan pasangan (untuk pengingat latar belakang). Null bila tidak dibagikan. */
    suspend fun fetchPartnerShare(coupleId: String, partnerUid: String): Result<CycleShare?> = runCatching {
        couple.getDoc(coupleId, COLL, partnerUid)?.let(::mapToShare)
    }

    private fun rowToDay(r: JsonObject): CycleDay? {
        val day = (r["day"] as? JsonPrimitive)?.contentOrNull?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
        return CycleDay(
            day = day,
            flow = (r["flow"] as? JsonPrimitive)?.intOrNull ?: 0,
            symptoms = (r["symptoms"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty(),
            mood = (r["mood"] as? JsonPrimitive)?.contentOrNull,
            note = (r["note"] as? JsonPrimitive)?.contentOrNull,
        )
    }

    private fun mapToShare(m: Map<String, Any?>): CycleShare? {
        val phase = CyclePhase.fromCode(m["phase"] as? String) ?: return null
        val next = (m["nextPeriodStart"] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
        return CycleShare(
            phase = phase,
            cycleDay = (m["cycleDay"] as? Number)?.toInt() ?: return null,
            nextPeriodStart = next,
            daysUntil = (m["daysUntil"] as? Number)?.toInt() ?: 0,
            updatedAt = m["updatedAt"] as? String ?: "",
        )
    }

    companion object {
        const val COLL = "cycle_share"
    }
}
