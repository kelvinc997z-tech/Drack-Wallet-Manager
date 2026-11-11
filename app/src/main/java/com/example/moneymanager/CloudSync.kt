package com.example.moneymanager

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import com.example.notification.ReminderScheduler
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sinkronisasi cloud dua arah: Room (lokal) ⇄ Firestore `users/{uid}/…`.
 *
 * - Room tetap menjadi sumber data layar, sehingga aplikasi bekerja penuh saat offline.
 *   Firestore menyimpan antrean tulis offline dan mengirimnya saat online.
 * - Perubahan lokal (dari jalur mana pun: tambah, hapus, transfer, restore, transaksi rutin…)
 *   terdeteksi dari aliran tabel Room lalu diunggah sebagai selisih.
 * - Perubahan dari perangkat lain / website datang lewat snapshot listener dan ditulis ke Room.
 * - Tiap dokumen dibandingkan lewat hash isinya, sehingga data yang baru diterima dari cloud
 *   tidak diunggah balik (tidak ada loop).
 * - Data di HP = salinan data akun yang sedang masuk. Saat akun lain masuk, data lokal akun
 *   sebelumnya dicadangkan ke file lokal lalu dibersihkan, dan data akun baru diunduh dari cloud.
 *   Saat keluar, perubahan tertunda dikirim dulu lalu data akun dihapus dari HP.
 * - HP baru (hanya berisi data bawaan) tidak mencampur rekening/kategori bawaan ke akun.
 *
 * Struktur dokumen sama persis dengan nama field entity Room, sehingga website memakai skema yang sama.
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
    private var profileRef: DocumentReference? = null
    private val prefs get() = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val db: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
        } catch (e: Exception) {
            Log.w(TAG, "Firestore tidak tersedia", e)
            null
        }
    }

    fun start(uid: String) {
        if (currentUid == uid && job?.isActive == true) return
        stop()
        val firestore = db ?: run {
            _status.value = Status.Error("Layanan Firestore tidak tersedia di perangkat ini.")
            return
        }
        currentUid = uid
        active = this
        _status.value = Status.Connecting

        val root = firestore.collection("users").document(uid)
        profileRef = root
        job = parentScope.launch(Dispatchers.Default + SupervisorJob()) {
            val fresh = prepareLocalFor(uid)
            val firsts = ArrayList<CompletableDeferred<Unit>>()
            launch { guarded("profil") { syncProfile(root) } }
            specs().forEach { spec ->
                val first = CompletableDeferred<Unit>().also { firsts += it }
                launch { guarded(spec.name) { runCollection(firestore, root.collection(spec.name), spec, first) } }
            }
            // Setelah data cloud pertama masuk: lengkapi data bawaan bila akun masih kosong
            launch {
                firsts.forEach { it.await() }
                LocalDataLock.mutex.withLock { LocalData.seedDefaultsIfEmpty(dao) }
                if (fresh) GooseyCenter.toast("Data akun Anda sudah dimuat dari cloud", "Sinkronisasi")
            }
        }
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
            }
            LocalData.isPristine(dao) -> LocalData.wipe(app, dao) // HP baru: jangan campur data bawaan
            else -> Unit // data mode tamu digabungkan ke akun ini
        }
        prefs.edit().putString(KEY_OWNER, uid).commit()
        true
    }

    /** Mengirim perubahan yang masih tertunda ke cloud. true bila semuanya sudah terkirim. */
    suspend fun flush(timeoutMs: Long = 8_000): Boolean {
        val f = db ?: return true
        return try {
            withTimeout(timeoutMs) { f.waitForPendingWrites().await() }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Perubahan tertunda belum terkirim", e)
            false
        }
    }

    /** Setelah keluar: hentikan sinkronisasi, hapus data akun dari HP, siapkan data bawaan mode tamu. */
    suspend fun clearAfterSignOut() {
        val running = job
        stop()
        running?.cancelAndJoin()
        LocalDataLock.mutex.withLock {
            LocalData.wipe(app, dao)
            LocalData.seedDefaultsIfEmpty(dao)
            prefs.edit().remove(KEY_OWNER).commit()
        }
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
        currentUid = null
        profileRef = null
        if (active === this) active = null
        if (_status.value !is Status.Paused) _status.value = Status.Off
    }

    /** Dipanggil saat nama dompet diubah di HP. */
    fun pushWalletName(name: String) {
        profileRef?.set(mapOf("walletName" to name, "updatedAt" to System.currentTimeMillis()), SetOptions.merge())
    }

    private suspend fun guarded(label: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Sinkronisasi $label gagal", e)
            val denied = (e as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            _status.value = Status.Error(
                if (denied) "Akses Firestore ditolak. Deploy ulang firestore.rules terbaru di Firebase Console."
                else "Sinkronisasi gagal: ${e.localizedMessage ?: e.javaClass.simpleName}"
            )
        }
    }

    private suspend fun syncProfile(root: DocumentReference) {
        var pushedInitial = false
        root.snapshots().collect { snap ->
            val remoteName = snap.getString("walletName")
            if (!remoteName.isNullOrBlank()) {
                if (remoteName != WalletProfile.name) WalletProfile.applyRemoteName(app, remoteName)
            } else if (!pushedInitial && WalletProfile.name != WalletProfile.DEFAULT_NAME) {
                pushWalletName(WalletProfile.name)
            }
            pushedInitial = true
        }
    }

    private suspend fun <T : Any> runCollection(
        firestore: FirebaseFirestore,
        ref: CollectionReference,
        spec: Spec<T>,
        firstDone: CompletableDeferred<Unit>
    ) = coroutineScope {
        val remoteKnown = HashMap<String, Int>()
        val mutex = Mutex()
        val firstRemote = CompletableDeferred<Unit>()

        // 1) Cloud → HP
        launch {
            ref.snapshots().collect { snap ->
                mutex.withLock {
                    val upserts = ArrayList<T>()
                    val deletes = ArrayList<String>()
                    for (change in snap.documentChanges) {
                        val id = change.document.id
                        if (change.type == DocumentChange.Type.REMOVED) {
                            if (remoteKnown.remove(id) != null) deletes += id
                        } else {
                            val entity = spec.fromDoc(id, change.document.data) ?: continue
                            val h = entity.hashCode()
                            if (remoteKnown[id] != h) {
                                remoteKnown[id] = h
                                upserts += entity
                            }
                        }
                    }
                    if (upserts.isNotEmpty()) spec.upsert(upserts)
                    if (deletes.isNotEmpty()) spec.delete(deletes)
                }
                firstRemote.complete(Unit)
                firstDone.complete(Unit)
                _status.value = Status.Active(System.currentTimeMillis())
            }
        }

        // 2) HP → Cloud (dimulai setelah data cloud pertama diterapkan, agar tidak menghapus data cloud)
        firstRemote.await()
        var localPrev: Set<String>? = null
        spec.local.collect { list ->
            mutex.withLock {
                val now = list.associateBy(spec.idOf)
                val ops = ArrayList<(WriteBatch) -> Unit>()
                for ((id, entity) in now) {
                    val h = entity.hashCode()
                    if (remoteKnown[id] != h) {
                        remoteKnown[id] = h
                        val data = spec.toMap(entity)
                        ops.add { b -> b.set(ref.document(id), data) }
                    }
                }
                localPrev?.forEach { id ->
                    if (id !in now && remoteKnown.remove(id) != null) ops.add { b -> b.delete(ref.document(id)) }
                }
                localPrev = now.keys
                // Batch maksimal 500 operasi; tidak di-await agar tetap jalan saat offline (antrean Firestore)
                ops.chunked(450).forEach { chunk ->
                    val batch = firestore.batch()
                    chunk.forEach { it(batch) }
                    batch.commit().addOnFailureListener { e ->
                        Log.e(TAG, "Unggah ${spec.name} gagal", e)
                        val denied = (e as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        _status.value = Status.Error(
                            if (denied) "Akses Firestore ditolak. Deploy ulang firestore.rules terbaru di Firebase Console."
                            else "Gagal mengunggah data: ${e.localizedMessage ?: "periksa koneksi"}"
                        )
                    }
                }
                if (ops.isNotEmpty() && _status.value !is Status.Error) _status.value = Status.Active(System.currentTimeMillis())
            }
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
            // "icon" hanya dikirim bila diisi: tetap kompatibel dengan aturan Firestore lama sebelum di-deploy ulang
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
            // "icon" hanya dikirim bila diisi: tetap kompatibel dengan aturan Firestore lama sebelum di-deploy ulang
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
    )

    companion object {
        private const val TAG = "CloudSync"
        private const val PREFS = "drackwallet_cloudsync"
        private const val KEY_OWNER = "sync_owner_uid"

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
