package com.example.moneymanager

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** Akun yang sedang masuk (pengganti FirebaseUser di layar-layar aplikasi). */
data class AccountUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val isEmailVerified: Boolean,
)

/**
 * Klien Supabase bersama (pengganti Firebase Auth + Firestore + Firebase AI).
 * URL proyek dan kunci "publishable" memang untuk aplikasi; akses data dibatasi Row Level Security
 * (supabase/migrations). Kunci secret tidak pernah ada di aplikasi.
 */
object Supa {
    const val URL = "https://tpiuiwaxlihmhyfwvkcr.supabase.co"
    private const val KEY = "sb_publishable_aZXKuOmWTj31jNiy1duCTA_5pnPf4jt"

    /** Alamat dasbor web, dipakai untuk tautan atur ulang kata sandi. */
    const val WEB_APP = "https://drack.site/app"

    val client: SupabaseClient by lazy {
        createSupabaseClient(URL, KEY) {
            httpEngine = OkHttp.create()
            install(Auth) {
                alwaysAutoRefresh = true
                autoLoadFromStorage = true
            }
            install(Postgrest)
            install(Realtime)
            install(Functions)
        }
    }

    fun currentUser(): AccountUser? = runCatching { client.auth.currentUserOrNull()?.toAccount() }.getOrNull()

    /** Akun aktif; null saat keluar. Hanya berubah bila akun/status verifikasinya berubah. */
    val user: Flow<AccountUser?> get() = client.auth.sessionStatus
        .map { (it as? SessionStatus.Authenticated)?.session?.user?.toAccount() }
        .distinctUntilChanged()

    @OptIn(kotlin.time.ExperimentalTime::class)
    fun UserInfo.toAccount(): AccountUser {
        val meta = userMetadata
        fun m(k: String) = (meta?.get(k) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        return AccountUser(
            uid = id,
            email = email,
            displayName = m("display_name") ?: m("full_name") ?: m("name"),
            isEmailVerified = emailConfirmedAt != null,
        )
    }
}

// ------------------------------------------------------------------ JSON ⇄ Map (isi dokumen user_docs.data)

fun Any?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is JsonElement -> this
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is String -> JsonPrimitive(this)
    is Map<*, *> -> JsonObject(entries.associate { (k, v) -> k.toString() to v.toJsonElement() })
    is Iterable<*> -> JsonArray(map { it.toJsonElement() })
    else -> JsonPrimitive(toString())
}

fun Map<String, Any?>.toJsonObject(): JsonObject = JsonObject(mapValues { it.value.toJsonElement() })

/** Angka bulat menjadi Long (seperti Firestore), pecahan menjadi Double. */
fun JsonElement.toPlain(): Any? = when (this) {
    is JsonNull -> null
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        longOrNull != null -> longOrNull
        else -> doubleOrNull
    }
    is JsonObject -> mapValues { it.value.toPlain() }
    is JsonArray -> map { it.toPlain() }
}

fun JsonObject.toPlainMap(): Map<String, Any?> = mapValues { it.value.toPlain() }
