package com.example.moneymanager

import android.content.Context
import android.util.Log
import com.example.notification.ReminderScheduler
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sinkronisasi cloud dua arah: Room (lokal) ⇄ Supabase tabel `user_docs` (user_id, coll, doc_id, data).
 *
 * - Room tetap menjadi sumber data layar, sehingga aplikasi bekerja penuh saat offline.
 * - Perubahan lokal (dari jalur mana pun) terdeteksi dari aliran tabel Room. Dokumen yang berubah
 *   dicatat di antrean persisten (SharedPreferences) lalu dikirim; bila gagal (offline), dikirim ulang
 *   otomatis dengan jeda bertahap, juga setelah aplikasi dibuka ulang. Data dari cloud tidak menimpa
 *   dokumen yang masih ada di antrean (perubahan lokal menang).
 * - Perubahan dari perangkat lain / website datang lewat Supabase Realtime dan ditulis ke Room.
 *   Setiap kali Realtime (kembali) tersambung, semua data dimuat ulang agar tidak ada yang terlewat.
 * - Tiap dokumen dibandingkan lewat hash isinya, sehingga data yang baru diterima dari cloud
 *   tidak diunggah balik (tidak ada loop).
 * - Data di HP = salinan data akun yang sedang masuk. Saat akun lain masuk, data lokal akun
 *   sebelumnya dicadangkan ke file lokal lalu dibersihkan, dan data akun baru diunduh dari cloud.
 *
 * Isi dokumen = nama field entity Room, sama dengan website (web/src/data/parse.ts).
 */
class CloudSync(
    private val app: Context,
    private val dao: AppDao,
    private val parentScope: CoroutineScope
) {
    sealed interface Status {
        object Off : Status
        object Connecting : Status
        data class Active(val lastSyncAt: Long) : Status
        data class Paused(val reason: String) : Status
        data class Error(val message: String) : Status
    }

    private val _status = MutableStateFlow<Status>(Status.Off)
    val status: StateFlow<Status> = _status.asStateFlow()

    private var job: Job? = null
    private var currentUid: String? = null
    private var engines: List<Engine<*>> = emptyList()
    private val kick = Channel<Unit>(Channel.CONFLATED)
    @Volatile private var firstLoad: CompletableDeferred<Unit>? = null
    private val prefs get() = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val sb get() = Supa.client

    fun start(uid: String) {
        if (currentUid == uid && job?.isActive == true) return
        stop()
        currentUid = uid
        active = this
        _status.value = Status.Connecting

        val list = specs().map { Engine(it, uid) }
        engines = list
        job = parentScope.launch(Dispatchers.Default + SupervisorJob()) {
            val fresh = prepareLocalFor(uid)
            list.forEach { it.loadQueue() }
            val loaded = CompletableDeferred<Unit>().also { firstLoad = it }

            // 1) Cloud → HP: Realtime + muat ulang penuh setiap kali tersambung
            launch { guarded("realtime") { listen(uid, list, loaded) } }
            // 2) HP → antrean (dimulai setelah data cloud pertama diterapkan, agar tidak menghapus data cloud)
            list.forEach { e -> launch { loaded.await(); guarded(e.name) { e.watchLocal { kick.trySend(Unit) } } } }
            // 3) Antrean → cloud, dengan percobaan ulang
            launch { loaded.await(); pushLoop() }
            // Profil (nama dompet)
            launch { loaded.await(); guarded("profil") { pullProfile(uid) } }
            // Setelah data cloud pertama masuk: lengkapi data bawaan bila akun masih kosong
            launch {
                loaded.await()
                LocalDataLock.mutex.withLock { LocalData.seedDefaultsIfEmpty(dao) }
                if (fresh) GooseyCenter.toast(tr("Data akun Anda sudah dimuat dari cloud"), tr("Sinkronisasi"))
            }
        }
    }

    private suspend fun listen(uid: String, list: List<Engine<*>>, loaded: CompletableDeferred<Unit>) {
        val byName = list.associateBy { it.name }
        val ch: RealtimeChannel = sb.channel("user_docs_${uid.take(8)}_${java.util.UUID.randomUUID().toString().take(6)}") // nama unik: kanal lama yang masih tersambung tidak boleh dipakai ulang
        val docs = ch.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "user_docs"
            filter("user_id", FilterOperator.EQ, uid)
        }
        val profile = ch.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "profiles"
            filter("user_id", FilterOperator.EQ, uid)
        }
        try {
            coroutineScopeLaunch {
                launch {
                    docs.collect { a ->
                        val row = when (a) {
                            is PostgresAction.Insert -> a.record
                            is PostgresAction.Update -> a.record
                            is PostgresAction.Delete -> a.oldRecord
                            else -> null
                        } ?: return@collect
                        val coll = (row["coll"] as? JsonPrimitive)?.contentOrNull ?: return@collect
                        val id = (row["doc_id"] as? JsonPrimitive)?.contentOrNull ?: return@collect
                        val e = byName[coll] ?: return@collect
                        if (a is PostgresAction.Delete) e.applyRemoteDelete(id)
                        else (row["data"] as? JsonObject)?.let { e.applyRemote(id, it.toPlainMap()) }
                        _status.value = Status.Active(System.currentTimeMillis())
                    }
                }
                launch {
                    profile.collect { a ->
                        val rec = (a as? PostgresAction.Insert)?.record ?: (a as? PostgresAction.Update)?.record ?: return@collect
                        val n = (rec["wallet_name"] as? JsonPrimitive)?.contentOrNull
                        if (!n.isNullOrBlank() && n != WalletProfile.name) WalletProfile.applyRemoteName(app, n)
                    }
                }
                launch {
                    // Muat ulang semua setiap kali kanal (kembali) tersambung
                    var wasSubscribed = false
                    ch.status.collect { st ->
                        if (st == RealtimeChannel.Status.SUBSCRIBED && !wasSubscribed) {
                            wasSubscribed = true
                            pullAllWithRetry(list)
                            loaded.complete(Unit)
                            kick.trySend(Unit)
                        } else if (st != RealtimeChannel.Status.SUBSCRIBED) wasSubscribed = false
                    }
                }
                ch.subscribe(blockUntilSubscribed = false)
                // Bila Realtime tidak tersambung (mis. jaringan membatasi WebSocket), tetap muat data lewat HTTP
                launch {
                    delay(8_000)
                    if (!loaded.isCompleted) { pullAllWithRetry(list); loaded.complete(Unit); kick.trySend(Unit) }
                }
            }
        } finally {
            withContext(NonCancellable) { runCatching { ch.unsubscribe(); sb.realtime.removeChannel(ch) } }
        }
    }

    /** Muat ulang dari cloud (mis. saat aplikasi dibuka lagi), untuk perubahan yang terlewat oleh Realtime. */
    fun refresh() {
        if (firstLoad?.isCompleted != true) return
        val list = engines
        parentScope.launch(Dispatchers.IO) { guarded("refresh") { list.forEach { it.pull() }; _status.value = Status.Active(System.currentTimeMillis()) } }
    }

    private suspend fun coroutineScopeLaunch(block: suspend CoroutineScope.() -> Unit) = kotlinx.coroutines.coroutineScope { block() }

    private suspend fun pullAllWithRetry(list: List<Engine<*>>) {
        var wait = 2_000L
        while (true) {
            try {
                list.forEach { it.pull() }
                _status.value = Status.Active(System.currentTimeMillis())
                return
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                Log.w(TAG, "Memuat data cloud gagal", e)
                _status.value = statusFor(e)
                if (_status.value is Status.Error) return
                delay(wait); wait = (wait * 2).coerceAtMost(60_000)
            }
        }
    }

    private suspend fun pushLoop() {
        var wait = 3_000L
        while (true) {
            kick.receive()
            while (engines.any { it.hasPending() }) {
                // Tanpa sesi, permintaan berangkat sebagai anon dan ditolak database (42501). Tunggu sesi pulih, jangan kirim.
                if (runCatching { sb.auth.currentSessionOrNull() }.getOrNull() == null) {
                    _status.value = Status.Paused(tr("Menunggu sesi masuk · perubahan dikirim setelah masuk lagi"))
                    delay(wait); wait = (wait * 2).coerceAtMost(60_000)
                    continue
                }
                try {
                    engines.forEach { it.push() }
                    wait = 3_000L
                    _status.value = Status.Active(System.currentTimeMillis())
                } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                    Log.w(TAG, "Mengunggah perubahan gagal", e)
                    // 401/42501 = permintaan terkirim tanpa token pengguna (sesi kedaluwarsa): segarkan sesi dulu sebelum mencoba lagi
                    if (e is PostgrestRestException && (e.code == "42501" || e.statusCode == 401 || e.statusCode == 403)) {
                        runCatching { sb.auth.refreshCurrentSession() }.onFailure { Log.w(TAG, "Menyegarkan sesi gagal", it) }
                    }
                    _status.value = statusFor(e)
                    delay(wait); wait = (wait * 2).coerceAtMost(60_000)
                }
            }
        }
    }

    private fun statusFor(e: Exception): Status = when {
        e is PostgrestRestException && (e.code == "42501" || e.statusCode == 401 || e.statusCode == 403) ->
            Status.Error(tr("Akses database ditolak. Keluar lalu masuk lagi."))
        e is HttpRequestException || e is java.io.IOException || e.cause is java.io.IOException ->
            Status.Paused(tr("Offline · perubahan dikirim saat online"))
        else -> Status.Paused(tr("Sinkronisasi tertunda: {0}", e.localizedMessage ?: e.javaClass.simpleName))
    }

    /**
     * Menyiapkan data lokal untuk akun [uid]. Mengembalikan true bila akun ini baru pertama
     * tersambung di HP ini.
     */
    private suspend fun prepareLocalFor(uid: String): Boolean = LocalDataLock.mutex.withLock {
        val owner = prefs.getString(KEY_OWNER, null)
        if (owner == uid) return@withLock false
        when {
            owner != null -> {
                // Data milik akun lain: cadangkan ke file lokal, lalu bersihkan
                runCatching { backupLocal(owner) }.onFailure { Log.w(TAG, "Cadangan lokal gagal", it) }
                LocalData.wipe(app, dao)
                clearQueues(owner)
            }
            LocalData.isPristine(dao) -> LocalData.wipe(app, dao) // HP baru: jangan campur data bawaan
            else -> Unit // data mode tamu digabungkan ke akun ini
        }
        prefs.edit().putString(KEY_OWNER, uid).commit()
        true
    }

    /** Mengirim perubahan yang masih tertunda ke cloud. true bila semuanya sudah terkirim. */
    suspend fun flush(timeoutMs: Long = 8_000): Boolean = try {
        withTimeout(timeoutMs) {
            kick.trySend(Unit)
            while (engines.any { it.hasPending() }) delay(200)
        }
        true
    } catch (e: Exception) {
        Log.w(TAG, "Perubahan tertunda belum terkirim", e)
        false
    }

    /** Setelah keluar: hentikan sinkronisasi, hapus data akun dari HP, siapkan data bawaan mode tamu. */
    suspend fun clearAfterSignOut() {
        val running = job
        val owner = prefs.getString(KEY_OWNER, null)
        stop()
        running?.cancelAndJoin()
        LocalDataLock.mutex.withLock {
            LocalData.wipe(app, dao)
            LocalData.seedDefaultsIfEmpty(dao)
            owner?.let { clearQueues(it) }
            prefs.edit().remove(KEY_OWNER).commit()
        }
    }

    private fun clearQueues(uid: String) {
        val e = prefs.edit()
        prefs.all.keys.filter { it.startsWith("q_${uid}_") }.forEach { e.remove(it) }
        e.commit()
    }

    /** Cadangan JSON data lokal (di penyimpanan privat aplikasi) sebelum dibersihkan. */
    private suspend fun backupLocal(owner: String) {
        val out = JSONObject().put("owner", owner).put("createdAt", System.currentTimeMillis())
        for (spec in specs()) out.put(spec.name, backupOf(spec))
        val dir = java.io.File(app.filesDir, "account_backups").apply { mkdirs() }
        java.io.File(dir, "backup_${System.currentTimeMillis()}.json").writeText(out.toString())
        dir.listFiles()?.sortedByDescending { it.name }?.drop(3)?.forEach { it.delete() } // simpan 3 terakhir
    }

    private suspend fun <T : Any> backupOf(spec: Spec<T>): JSONArray =
        JSONArray().apply { spec.local.first().forEach { put(JSONObject(spec.toMap(it).filterValues { v -> v != null })) } }

    fun stop() {
        job?.cancel()
        job = null
        firstLoad = null
        currentUid = null
        engines = emptyList()
        if (active === this) active = null
        if (_status.value !is Status.Paused) _status.value = Status.Off
    }

    /** Dipanggil saat nama dompet diubah di HP. */
    fun pushWalletName(name: String) {
        val uid = currentUid ?: return
        parentScope.launch(Dispatchers.IO) {
            runCatching {
                sb.from("profiles").upsert(buildJsonObject {
                    put("user_id", uid); put("wallet_name", name.take(60)); put("updated_at", java.time.Instant.now().toString())
                }) { onConflict = "user_id" }
            }.onFailure { Log.w(TAG, "Nama dompet belum terkirim", it) }
        }
    }

    private suspend fun pullProfile(uid: String) {
        val rows = sb.from("profiles").select(Columns.list("wallet_name")) { filter { eq("user_id", uid) } }.decodeList<JsonObject>()
        val remote = (rows.firstOrNull()?.get("wallet_name") as? JsonPrimitive)?.contentOrNull
        if (!remote.isNullOrBlank()) {
            if (remote != WalletProfile.name) WalletProfile.applyRemoteName(app, remote)
        } else if (WalletProfile.name != WalletProfile.DEFAULT_NAME) pushWalletName(WalletProfile.name)
    }

    private suspend fun guarded(label: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Sinkronisasi $label gagal", e)
            _status.value = statusFor(e)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Mesin per koleksi: hash dokumen di server, antrean tulis persisten, penerapan perubahan
    // ---------------------------------------------------------------------------------------------

    private inner class Engine<T : Any>(private val spec: Spec<T>, private val uid: String) {
        val name get() = spec.name
        private val mutex = Mutex()
        /** Hash isi dokumen yang diketahui ada di server. */
        private val remoteKnown = HashMap<String, Int>()
        /** Dokumen yang berubah di HP dan belum terkirim. */
        private val dirty = LinkedHashSet<String>()
        /** Dokumen yang dihapus di HP dan penghapusannya belum terkirim. */
        private val pendingDel = LinkedHashSet<String>()
        private var lastLocal: Map<String, T> = emptyMap()
        private val kDirty = "q_${uid}_${spec.name}_dirty"
        private val kDel = "q_${uid}_${spec.name}_del"
        /** Id yang diketahui ada di server, disimpan agar penghapusan dari web saat aplikasi tertutup ikut terhapus di HP. */
        private val kKnown = "q_${uid}_${spec.name}_known"

        fun loadQueue() {
            dirty += prefs.getStringSet(kDirty, emptySet()).orEmpty()
            pendingDel += prefs.getStringSet(kDel, emptySet()).orEmpty()
            // Hash belum diketahui: nilai penanda membuat pull() menerapkan ulang isi server
            prefs.getStringSet(kKnown, emptySet()).orEmpty().forEach { remoteKnown.putIfAbsent(it, UNKNOWN_HASH) }
        }
        private fun saveQueue() {
            prefs.edit().putStringSet(kDirty, HashSet(dirty)).putStringSet(kDel, HashSet(pendingDel))
                .putStringSet(kKnown, HashSet(remoteKnown.keys)).apply()
        }
        suspend fun hasPending() = mutex.withLock { dirty.isNotEmpty() || pendingDel.isNotEmpty() }

        /** Memuat semua dokumen koleksi dari server dan menerapkannya ke Room. */
        suspend fun pull() {
            val remote = HashMap<String, T>()
            var from = 0L
            while (true) {
                val page = sb.from("user_docs").select(Columns.list("doc_id", "data")) {
                    filter { eq("user_id", uid); eq("coll", spec.name) }
                    range(from, from + 999)
                }.decodeList<JsonObject>()
                for (r in page) {
                    val id = (r["doc_id"] as? JsonPrimitive)?.contentOrNull ?: continue
                    val data = r["data"]?.jsonObject?.toPlainMap() ?: continue
                    spec.fromDoc(id, data)?.let { remote[id] = it }
                }
                if (page.size < 1000) break
                from += 1000
            }
            mutex.withLock {
                val upserts = ArrayList<T>()
                for ((id, entity) in remote) {
                    if (id in dirty || id in pendingDel) continue
                    val h = entity.hashCode()
                    if (remoteKnown[id] != h) { remoteKnown[id] = h; upserts += entity }
                }
                // Dihapus di perangkat lain selama kanal terputus
                val gone = remoteKnown.keys.filter { it !in remote && it !in dirty }
                gone.forEach { remoteKnown.remove(it) }
                if (upserts.isNotEmpty()) spec.upsert(upserts)
                if (gone.isNotEmpty()) spec.delete(gone)
                if (upserts.isNotEmpty() || gone.isNotEmpty()) saveQueue()
            }
        }

        suspend fun applyRemote(id: String, data: Map<String, Any?>) = mutex.withLock {
            if (id in dirty || id in pendingDel) return@withLock
            val entity = spec.fromDoc(id, data) ?: return@withLock
            val h = entity.hashCode()
            if (remoteKnown[id] != h) { val isNew = id !in remoteKnown; remoteKnown[id] = h; spec.upsert(listOf(entity)); if (isNew) saveQueue() }
        }

        suspend fun applyRemoteDelete(id: String) = mutex.withLock {
            if (id in dirty) return@withLock
            pendingDel.remove(id)
            if (remoteKnown.remove(id) != null) { spec.delete(listOf(id)); saveQueue() }
        }

        /** Mengamati Room: dokumen yang berbeda dari server masuk antrean. */
        suspend fun watchLocal(onQueued: () -> Unit) {
            var prev: Set<String>? = null
            spec.local.collect { list ->
                var changed = false
                mutex.withLock {
                    val now = list.associateBy(spec.idOf)
                    lastLocal = now
                    for ((id, entity) in now) {
                        if (remoteKnown[id] != entity.hashCode() && dirty.add(id)) changed = true
                        if (pendingDel.remove(id)) changed = true
                    }
                    prev?.forEach { id ->
                        if (id !in now) {
                            if (dirty.remove(id)) changed = true
                            if (remoteKnown.containsKey(id) && pendingDel.add(id)) changed = true
                        }
                    }
                    prev = now.keys
                    if (changed) saveQueue()
                }
                if (changed) onQueued()
            }
        }

        /** Mengirim antrean ke server. Melempar exception bila gagal (dicoba lagi nanti). */
        suspend fun push() {
            val (ups, dels) = mutex.withLock {
                dirty.mapNotNull { id -> lastLocal[id]?.let { id to it } } to pendingDel.toList()
            }
            for (chunk in ups.chunked(500)) {
                val rows = chunk.map { (id, e) -> row(id, e) }
                try {
                    sb.from("user_docs").upsert(rows) { onConflict = "user_id,coll,doc_id" }
                } catch (e: PostgrestRestException) {
                    if (e.code != "23514") throw e
                    // Ada dokumen yang ditolak validasi server: kirim satu per satu, lewati yang tidak valid
                    for ((i, r) in rows.withIndex()) {
                        try { sb.from("user_docs").upsert(r) { onConflict = "user_id,coll,doc_id" } }
                        catch (x: PostgrestRestException) {
                            if (x.code != "23514") throw x
                            Log.e(TAG, "Dokumen ${spec.name}/${chunk[i].first} ditolak server, dilewati", x)
                            mutex.withLock { dirty.remove(chunk[i].first); saveQueue() }
                        }
                    }
                }
                mutex.withLock {
                    for ((id, e) in chunk) {
                        val h = e.hashCode()
                        remoteKnown[id] = h
                        if (lastLocal[id]?.hashCode() == h) dirty.remove(id)
                    }
                    saveQueue()
                }
            }
            // Antrean berisi id yang sudah tidak ada di HP (mis. dibuat lalu dihapus saat offline)
            mutex.withLock { if (dirty.removeAll { it !in lastLocal }) saveQueue() }
            for (chunk in dels.chunked(200)) {
                sb.from("user_docs").delete {
                    filter { eq("user_id", uid); eq("coll", spec.name); isIn("doc_id", chunk) }
                }
                mutex.withLock {
                    chunk.forEach { pendingDel.remove(it); remoteKnown.remove(it) }
                    saveQueue()
                }
            }
        }

        private fun row(id: String, e: T): JsonObject = buildJsonObject {
            put("user_id", uid)
            put("coll", spec.name)
            put("doc_id", id)
            put("data", spec.toMap(e).toJsonObject())
            put("updated_at", java.time.Instant.now().toString())
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Pemetaan entity ⇄ dokumen (nama field = nama properti entity)
    // ---------------------------------------------------------------------------------------------

    private class Spec<T : Any>(
        val name: String,
        val local: Flow<List<T>>,
        val idOf: (T) -> String,
        val toMap: (T) -> Map<String, Any?>,
        val fromDoc: (String, Map<String, Any?>) -> T?,
        val upsert: suspend (List<T>) -> Unit,
        val delete: suspend (List<String>) -> Unit
    )

    private fun specs(): List<Spec<*>> = listOf(
        Spec(
            name = "accounts",
            local = dao.accounts(),
            idOf = { it.id.toString() },
            // "icon" hanya dikirim bila diisi (sama dengan website)
            toMap = { buildMap<String, Any?> { put("id", it.id); put("name", it.name); put("initialBalance", it.initialBalance); put("isArchived", it.isArchived); put("type", it.type); if (it.icon.isNotBlank()) put("icon", it.icon) } },
            fromDoc = { id, d ->
                id.toLongOrNull()?.let { key ->
                    AccountEntity(id = key, name = d.str("name", "Rekening"), initialBalance = d.long("initialBalance"), isArchived = d.bool("isArchived"), type = d.str("type", "BANK"), icon = d.str("icon", ""))
                }
            },
            upsert = { dao.insertAccounts(it) },
            delete = { ids -> ids.mapNotNull { it.toLongOrNull() }.forEach { dao.deleteAccountById(it) } }
        ),
        Spec(
            name = "categories",
            local = dao.categories(),
            idOf = { it.id },
            toMap = { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "isIncome" to it.isIncome, "isArchived" to it.isArchived, "sortOrder" to it.sortOrder, "icon" to it.icon) },
            fromDoc = { id, d ->
                CategoryEntity(id = id, name = d.str("name", id), color = d.long("color", 0xFF94A3B8L), isIncome = d.bool("isIncome"), isArchived = d.bool("isArchived"), sortOrder = d.long("sortOrder").toInt(), icon = d.str("icon", ""))
            },
            upsert = { list -> list.forEach { dao.upsertCategory(it) } },
            delete = { ids -> ids.forEach { dao.deleteCategoryById(it) } }
        ),
        Spec(
            name = "subcategories",
            local = dao.subcategoriesAll(),
            idOf = { it.id },
            // "icon" hanya dikirim bila diisi (sama dengan website)
            toMap = { buildMap<String, Any?> { put("id", it.id); put("parentCategoryId", it.parentCategoryId); put("name", it.name); put("isArchived", it.isArchived); put("sortOrder", it.sortOrder); if (it.icon.isNotBlank()) put("icon", it.icon) } },
            fromDoc = { id, d ->
                SubcategoryEntity(id = id, parentCategoryId = d.str("parentCategoryId", "other"), name = d.str("name", id), isArchived = d.bool("isArchived"), sortOrder = d.long("sortOrder").toInt(), icon = d.str("icon", ""))
            },
            upsert = { dao.insertSubcategories(it) },
            delete = { ids -> ids.forEach { dao.deleteSubcategoryById(it) } }
        ),
        Spec(
            name = "pockets",
            local = dao.pockets(),
            idOf = { it.id.toString() },
            toMap = { buildMap<String, Any?> { put("id", it.id); put("name", it.name); put("goal", it.goal); put("color", it.color); if (it.icon.isNotBlank()) put("icon", it.icon) } },
            fromDoc = { id, d ->
                id.toLongOrNull()?.let { key ->
                    PocketEntity(id = key, name = d.str("name", "Kantong"), goal = d.long("goal"), color = d.long("color", 0xFF2E9BEAL), icon = d.str("icon", ""))
                }
            },
            upsert = { dao.insertPockets(it) },
            delete = { ids -> ids.mapNotNull { it.toLongOrNull() }.forEach { dao.deletePocketById(it) } }
        ),
        Spec(
            name = "transactions",
            local = dao.txs(),
            idOf = { it.id.toString() },
            toMap = {
                mapOf(
                    "id" to it.id, "accountId" to it.accountId, "categoryId" to it.categoryId, "amount" to it.amount,
                    "type" to it.type.name, "note" to it.note, "date" to it.date, "pocketId" to it.pocketId,
                    "isTransfer" to it.isTransfer, "transferId" to it.transferId, "isRecurring" to it.isRecurring,
                    "recurringFrequency" to it.recurringFrequency, "nextRecurringDate" to it.nextRecurringDate,
                    "isUnlimitedRecurring" to it.isUnlimitedRecurring
                )
            },
            fromDoc = { id, d ->
                id.toLongOrNull()?.let { key -> TxEntity(
                    id = key,
                    accountId = d.long("accountId"),
                    categoryId = d.str("categoryId", "other"),
                    amount = d.long("amount"),
                    type = if (d.str("type", "OUT").equals("IN", ignoreCase = true)) TxType.IN else TxType.OUT,
                    note = d.str("note", ""),
                    date = d.long("date", System.currentTimeMillis()),
                    pocketId = d.longOrNull("pocketId"),
                    isTransfer = d.bool("isTransfer"),
                    transferId = d.strOrNull("transferId"),
                    isRecurring = d.bool("isRecurring"),
                    recurringFrequency = d.strOrNull("recurringFrequency"),
                    nextRecurringDate = d.longOrNull("nextRecurringDate"),
                    isUnlimitedRecurring = d.bool("isUnlimitedRecurring", true)
                ) }
            },
            upsert = { dao.insertTxs(it) },
            delete = { ids -> ids.mapNotNull { it.toLongOrNull() }.chunked(500).forEach { dao.deleteByIds(it) } }
        ),
        Spec(
            name = "payment_reminders",
            local = dao.remindersAll(),
            idOf = { it.id.toString() },
            toMap = {
                mapOf(
                    "id" to it.id, "title" to it.title, "amount" to it.amount, "categoryId" to it.categoryId,
                    "frequency" to it.frequency, "dayOfWeek" to it.dayOfWeek, "dayOfMonth" to it.dayOfMonth,
                    "timeHour" to it.timeHour, "timeMinute" to it.timeMinute, "isEnabled" to it.isEnabled,
                    "linkedTxId" to it.linkedTxId, "notes" to it.notes
                )
            },
            fromDoc = { id, d ->
                id.toLongOrNull()?.let { key -> PaymentReminderEntity(
                    id = key, title = d.str("title", "Pengingat"), amount = d.long("amount"), categoryId = d.str("categoryId", "bill"),
                    frequency = d.str("frequency", "MONTHLY"), dayOfWeek = d.long("dayOfWeek", 1).toInt(), dayOfMonth = d.long("dayOfMonth", 1).toInt(),
                    timeHour = d.long("timeHour", 9).toInt(), timeMinute = d.long("timeMinute").toInt(), isEnabled = d.bool("isEnabled", true),
                    linkedTxId = d.longOrNull("linkedTxId"), notes = d.str("notes", "")
                ) }
            },
            upsert = { list ->
                dao.insertReminders(list)
                // Pasang/lepas alarm pengingat di HP ini sesuai data dari cloud
                list.forEach { r -> runCatching { if (r.isEnabled) ReminderScheduler.scheduleReminder(app, r) else ReminderScheduler.cancelReminder(app, r.id) } }
            },
            delete = { ids ->
                ids.mapNotNull { it.toLongOrNull() }.forEach { id ->
                    runCatching { ReminderScheduler.cancelReminder(app, id) }
                    dao.deleteReminderById(id)
                }
            }
        ),
        Spec(
            name = "spend_limits",
            local = dao.spendLimits(),
            idOf = { it.id.toString() },
            toMap = { mapOf("id" to it.id, "categoryId" to it.categoryId, "monthlyLimit" to it.monthlyLimit, "periodMonth" to it.periodMonth) },
            fromDoc = { id, d ->
                id.toLongOrNull()?.let { key ->
                    SpendLimitEntity(id = key, categoryId = d.strOrNull("categoryId"), monthlyLimit = d.long("monthlyLimit"), periodMonth = d.str("periodMonth", ""))
                }
            },
            upsert = { list -> list.forEach { dao.upsertSpendLimit(it) } },
            delete = { ids -> ids.mapNotNull { it.toLongOrNull() }.forEach { dao.deleteSpendLimitById(it) } }
        ),
        Spec(
            name = "debts",
            local = dao.debts(),
            idOf = { it.id.toString() },
            toMap = {
                mapOf(
                    "id" to it.id, "type" to it.type, "personName" to it.personName, "amount" to it.amount,
                    "accountId" to it.accountId, "date" to it.date, "dueDate" to it.dueDate, "note" to it.note,
                    "isSettled" to it.isSettled, "settledAt" to it.settledAt, "recordToBalance" to it.recordToBalance,
                    "linkedTxId" to it.linkedTxId, "settleTxId" to it.settleTxId
                )
            },
            fromDoc = { id, d ->
                id.toLongOrNull()?.let { key -> DebtEntity(
                    id = key,
                    type = if (d.str("type", DEBT_TYPE_DEBT).equals(DEBT_TYPE_LEND, ignoreCase = true)) DEBT_TYPE_LEND else DEBT_TYPE_DEBT,
                    personName = d.str("personName", "Tanpa nama"),
                    amount = d.long("amount"),
                    accountId = d.longOrNull("accountId"),
                    date = d.long("date", System.currentTimeMillis()),
                    dueDate = d.longOrNull("dueDate"),
                    note = d.str("note", ""),
                    isSettled = d.bool("isSettled"),
                    settledAt = d.longOrNull("settledAt"),
                    recordToBalance = d.bool("recordToBalance"),
                    linkedTxId = d.longOrNull("linkedTxId"),
                    settleTxId = d.longOrNull("settleTxId")
                ) }
            },
            upsert = { dao.insertDebts(it) },
            delete = { ids -> ids.mapNotNull { it.toLongOrNull() }.forEach { dao.deleteDebtById(it) } }
        ),
        Spec(
            name = "debt_entries",
            local = dao.debtEntries(),
            idOf = { it.id.toString() },
            toMap = {
                mapOf(
                    "id" to it.id, "debtId" to it.debtId, "kind" to it.kind, "amount" to it.amount,
                    "accountId" to it.accountId, "date" to it.date, "note" to it.note, "txId" to it.txId
                )
            },
            fromDoc = { id, d ->
                id.toLongOrNull()?.let { key -> DebtEntryEntity(
                    id = key,
                    debtId = d.long("debtId"),
                    kind = if (d.str("kind", DEBT_ENTRY_PAY).equals(DEBT_ENTRY_ADD, ignoreCase = true)) DEBT_ENTRY_ADD else DEBT_ENTRY_PAY,
                    amount = d.long("amount"),
                    accountId = d.longOrNull("accountId"),
                    date = d.long("date", System.currentTimeMillis()),
                    note = d.str("note", ""),
                    txId = d.longOrNull("txId")
                ) }
            },
            upsert = { dao.insertDebtEntries(it) },
            delete = { ids -> ids.mapNotNull { it.toLongOrNull() }.forEach { dao.deleteDebtEntryById(it) } }
        )
        ,
        Spec(
            name = "contacts",
            local = dao.contacts(),
            idOf = { it.id.toString() },
            toMap = { buildMap<String, Any?> { put("id", it.id); put("name", it.name); if (it.note.isNotBlank()) put("note", it.note) } },
            fromDoc = { id, d -> id.toLongOrNull()?.let { key -> ContactEntity(id = key, name = d.str("name", "Tanpa nama"), note = d.str("note", "")) } },
            upsert = { dao.insertContacts(it) },
            delete = { ids -> ids.mapNotNull { it.toLongOrNull() }.forEach { dao.deleteContactById(it) } }
        ),
        Spec(
            // qty dikirim sebagai string desimal (validator 0008); field opsional hanya bila diisi — sama dengan web holdingDoc
            name = "holdings",
            local = dao.holdings(),
            idOf = { it.id.toString() },
            toMap = {
                buildMap<String, Any?> {
                    put("id", it.id); put("kind", it.kind); put("symbol", it.symbol); put("qty", it.qty)
                    if (it.name.isNotBlank()) put("name", it.name)
                    if (it.avgCost > 0) put("avgCost", it.avgCost)
                    if (it.note.isNotBlank()) put("note", it.note)
                }
            },
            fromDoc = { id, d -> id.toLongOrNull()?.let { key -> Holdings.fromDoc(key, d.str("kind", ""), d.str("symbol", ""), d.str("qty", ""), d.str("name", ""), d.long("avgCost"), d.str("note", "")) } },
            upsert = { dao.insertHoldings(it) },
            delete = { ids -> ids.mapNotNull { it.toLongOrNull() }.forEach { dao.deleteHoldingById(it) } }
        )
    )

    companion object {
        private const val TAG = "CloudSync"
        private const val PREFS = "drackwallet_cloudsync"
        private const val KEY_OWNER = "sync_owner_uid"
        private const val UNKNOWN_HASH = Int.MIN_VALUE

        /** Sinkronisasi yang sedang berjalan (untuk menyebarkan perubahan nama dompet). */
        @Volatile var active: CloudSync? = null
            private set
    }
}

private fun Map<String, Any?>.long(key: String, def: Long = 0L): Long = (this[key] as? Number)?.toLong() ?: def
private fun Map<String, Any?>.longOrNull(key: String): Long? = (this[key] as? Number)?.toLong()
private fun Map<String, Any?>.str(key: String, def: String): String = (this[key] as? String) ?: def
private fun Map<String, Any?>.strOrNull(key: String): String? = this[key] as? String
private fun Map<String, Any?>.bool(key: String, def: Boolean = false): Boolean = (this[key] as? Boolean) ?: def
