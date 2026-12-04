package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ConversationCard
import com.example.data.model.CoupleWallet
import com.example.data.model.CoupleSpace
import com.example.data.model.FamilyGoal
import com.example.data.model.FinancialHealthReport
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.data.model.UserProfile
import com.example.data.repository.CoupleRepository
import com.example.moneymanager.AccountUser
import com.example.moneymanager.GooseyCenter
import com.example.moneymanager.Supa
import com.example.moneymanager.tr
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Keadaan layar Ruang Pasangan. */
sealed interface CoupleUiState {
    /** Memuat profil atau ruang. */
    data object Loading : CoupleUiState
    /** Belum masuk akun DRACK. */
    data object SignedOut : CoupleUiState
    /** Sudah masuk, belum punya ruang: tampilkan buat/gabung. */
    data object NoSpace : CoupleUiState
    /** Gagal memuat (biasanya koneksi). */
    data class Error(val message: String) : CoupleUiState
    /** Ruang siap dipakai (pasangan mungkin belum bergabung, lihat [CoupleSpace.isPaired]). */
    data class Ready(val space: CoupleSpace) : CoupleUiState
}

/** Status muat satu sumber data. */
private sealed interface Load<out T> {
    data object Idle : Load<Nothing>
    data object Loading : Load<Nothing>
    data class Done<T>(val value: T) : Load<T>
    data class Failed(val message: String) : Load<Nothing>
}

class CoupleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CoupleRepository(application)

    private val _currentUser = MutableStateFlow<AccountUser?>(Supa.currentUser())
    val currentUser: StateFlow<AccountUser?> = _currentUser.asStateFlow()

    private val _activeCoupleId = MutableStateFlow<String?>(null)
    val activeCoupleId: StateFlow<String?> = _activeCoupleId.asStateFlow()

    /** Dinaikkan oleh [retry] untuk memuat ulang profil & ruang. */
    private val reload = MutableStateFlow(0)

    private val _busy = MutableStateFlow(false)
    /** True selama membuat/bergabung ke ruang. */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun messageOf(e: Throwable, fallback: String): String =
        CoupleRepository.friendlyError(e).message?.takeIf { it.isNotBlank() } ?: fallback

    /**
     * Profil akun: baris `profiles` dibuat bila belum ada (agar couple_id bisa disimpan),
     * lalu diamati realtime (mis. bergabung dari web langsung terlihat di HP).
     */
    private val profileLoad: StateFlow<Load<UserProfile?>> = combine(_currentUser, reload) { user, _ -> user }
        .flatMapLatest { user ->
            if (user == null) flowOf(Load.Idle)
            else flow<Load<UserProfile?>> {
                emit(Load.Loading)
                val ensured = withContext(Dispatchers.IO) { repository.ensureUserProfile(user) }
                emit(Load.Done(ensured))
                emitAll(repository.observeUserProfile(user.uid).map { Load.Done(it ?: ensured) })
            }.catch { e ->
                Log.e(TAG, "Profil gagal dimuat", e)
                emit(Load.Failed(messageOf(e, tr("Gagal memuat ruang pasangan."))))
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Load.Idle)

    val userProfile: StateFlow<UserProfile?> = profileLoad
        .map { (it as? Load.Done)?.value }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val spaceLoad: StateFlow<Load<CoupleSpace?>> = combine(_activeCoupleId, reload) { id, _ -> id }
        .flatMapLatest { coupleId ->
            if (coupleId.isNullOrBlank()) flowOf(Load.Idle)
            else repository.observeCoupleSpace(coupleId)
                .map<CoupleSpace?, Load<CoupleSpace?>> { Load.Done(it) }
                .onStart { emit(Load.Loading) }
                .catch { e ->
                    Log.e(TAG, "Ruang gagal dimuat", e)
                    emit(Load.Failed(messageOf(e, tr("Gagal memuat ruang pasangan."))))
                }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Load.Idle)

    val coupleSpace: StateFlow<CoupleSpace?> = spaceLoad
        .map { (it as? Load.Done)?.value }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val uiState: StateFlow<CoupleUiState> = combine(_currentUser, profileLoad, spaceLoad) { user, profile, space ->
        when {
            user == null -> CoupleUiState.SignedOut
            space is Load.Done && space.value != null -> CoupleUiState.Ready(space.value)
            space is Load.Loading -> CoupleUiState.Loading
            space is Load.Failed -> CoupleUiState.Error(space.message)
            profile is Load.Failed -> CoupleUiState.Error(profile.message)
            // couple_id ada tetapi ruang belum mulai dimuat: tunggu, jangan sempat menampilkan buat/gabung
            profile is Load.Done && space is Load.Idle && !profile.value?.coupleId.isNullOrBlank() -> CoupleUiState.Loading
            profile is Load.Done -> CoupleUiState.NoSpace // tanpa couple_id, atau ruangnya sudah tidak ada
            else -> CoupleUiState.Loading
        }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, if (_currentUser.value == null) CoupleUiState.SignedOut else CoupleUiState.Loading)

    private fun <T> perCouple(empty: T, name: String, source: (String) -> Flow<T>): StateFlow<T> = _activeCoupleId
        .flatMapLatest { coupleId -> if (!coupleId.isNullOrBlank()) source(coupleId) else flowOf(empty) }
        .catch { e ->
            Log.e(TAG, "Error in $name flow", e)
            emit(empty)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), empty)

    val sharedTransactions: StateFlow<List<SharedTransaction>> = perCouple(emptyList(), "sharedTransactions") { repository.observeSharedTransactions(it) }
    val familyGoals: StateFlow<List<FamilyGoal>> = perCouple(emptyList(), "familyGoals") { repository.observeGoals(it) }
    val groceries: StateFlow<List<GroceryItem>> = perCouple(emptyList(), "groceries") { repository.observeGroceries(it) }
    val wallets: StateFlow<List<CoupleWallet>> = perCouple(SerumaConstants.DEFAULT_WALLETS.mapIndexed { i, (n, ic) -> CoupleWallet("w_default_$i", n, ic, i) }, "wallets") { repository.observeWallets(it) }
    val conversationCards: StateFlow<List<ConversationCard>> = perCouple(emptyList(), "conversationCards") { repository.observeCards(it) }

    val financialHealth: StateFlow<FinancialHealthReport> = combine(sharedTransactions, familyGoals) { txs, goals ->
        SerumaConstants.calculateFinancialHealth(txs, goals)
    }
        .catch { e ->
            Log.e(TAG, "Error in financialHealth flow", e)
            emit(SerumaConstants.calculateFinancialHealth(emptyList(), emptyList()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SerumaConstants.calculateFinancialHealth(emptyList(), emptyList())
        )

    // Ruang lama dengan kode lemah otomatis diberi kode kuat (hanya oleh pembuat ruang)
    private val inviteChecked = mutableSetOf<String>()

    // Blok init sengaja diletakkan SETELAH semua properti: Kotlin menginisialisasi berurutan, dan
    // launch di Main.immediate langsung membaca properti tersebut (sebelumnya userProfile masih null di sini).
    init {
        viewModelScope.launch {
            runCatching {
                Supa.client.auth.sessionStatus.collect { status ->
                    val user = when (status) {
                        is SessionStatus.Authenticated -> with(Supa) { status.session.user?.toAccount() } ?: Supa.currentUser()
                        is SessionStatus.NotAuthenticated -> null
                        // Sesi masih dimuat dari penyimpanan, atau gagal diperbarui karena jaringan: akun tetap sama
                        else -> return@collect
                    }
                    if (user?.uid != _currentUser.value?.uid) _activeCoupleId.value = null
                    _currentUser.value = user
                }
            }.onFailure { Log.e(TAG, "Error collecting Supabase session", it) }
        }

        // couple_id dari profil (buka ulang aplikasi, atau bergabung dari perangkat lain)
        viewModelScope.launch {
            profileLoad.collect { load ->
                val id = (load as? Load.Done)?.value?.coupleId
                if (!id.isNullOrBlank()) _activeCoupleId.value = id
            }
        }

        viewModelScope.launch {
            coupleSpace.collect { space ->
                if (space != null && inviteChecked.add("${space.id}|${space.inviteCode}|${space.partner2Uid}")) {
                    runCatching { repository.ensureActiveInvite(space) }
                }
            }
        }
    }

    /** Muat ulang profil & ruang setelah galat. */
    fun retry() {
        reload.value++
    }

    fun createCoupleSpace(
        partnerName: String,
        partnerRole: String,
        coupleName: String,
        onSuccess: (CoupleSpace) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError(tr("Masuk ke akun DRACK dulu."))
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    runCatching { repository.ensureUserProfile(user) }
                        .mapCatching { repository.createCoupleSpace(partnerName.trim(), partnerRole, coupleName.trim()).getOrThrow() }
                }
                result.onSuccess { space ->
                    _activeCoupleId.value = space.id
                    onSuccess(space)
                }.onFailure { e ->
                    onError(messageOf(e, tr("Gagal membuat ruang. Coba lagi.")))
                }
            } finally {
                _busy.value = false
            }
        }
    }

    fun joinCoupleSpace(
        inviteInput: String,
        partnerName: String,
        partnerRole: String,
        onSuccess: (CoupleSpace) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError(tr("Masuk ke akun DRACK dulu."))
        if (_busy.value) return
        _busy.value = true
        val previous = coupleSpace.value
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    runCatching { repository.ensureUserProfile(user) }
                        .mapCatching { repository.joinCoupleSpace(inviteInput, partnerName.trim(), partnerRole).getOrThrow() }
                }
                result.onSuccess { space ->
                    // Ruang sendiri yang belum berpasangan tidak dipakai lagi setelah bergabung ke ruang pasangan
                    if (previous != null && previous.id != space.id && previous.partner1Uid == user.uid && !previous.isPaired) {
                        launch(Dispatchers.IO) { repository.deleteOwnUnpairedSpace(previous) }
                    }
                    _activeCoupleId.value = space.id
                    onSuccess(space)
                }.onFailure { e ->
                    onError(messageOf(e, tr("Gagal bergabung. Coba lagi.")))
                }
            } finally {
                _busy.value = false
            }
        }
    }

    /** Jalankan aksi data di ruang aktif; galat ditampilkan sebagai notifikasi singkat. */
    private fun inSpace(what: String, block: suspend (coupleId: String) -> Result<Unit>) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { block(coupleId).getOrThrow() } }
            result.onFailure { e ->
                Log.e(TAG, "Error: $what", e)
                GooseyCenter.toast(messageOf(e, tr("Gagal menyimpan. Coba lagi.")))
            }
        }
    }

    /** Nama saya di ruang ini (nama panggilan saat membuat/bergabung), cadangannya nama profil. */
    private fun myNameInSpace(): String {
        val space = coupleSpace.value
        val user = _currentUser.value
        return when {
            space != null && user?.uid == space.partner1Uid && space.partner1Name.isNotBlank() -> space.partner1Name
            space != null && user?.uid == space.partner2Uid && !space.partner2Name.isNullOrBlank() -> space.partner2Name
            else -> userProfile.value?.name?.takeIf { it.isNotBlank() }
                ?: user?.displayName?.takeIf { it.isNotBlank() }
                ?: user?.email?.substringBefore("@")
                ?: tr("Pasangan")
        }
    }

    fun addSharedTransaction(
        title: String,
        amount: Double,
        type: String,
        category: String,
        wallet: String,
        splitType: String,
        notes: String
    ) {
        val user = _currentUser.value ?: return
        val paidByName = myNameInSpace()
        inSpace("addSharedTransaction") { coupleId ->
            repository.addSharedTransaction(
                coupleId = coupleId,
                tx = SharedTransaction(
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    wallet = wallet,
                    paidByUid = user.uid,
                    paidByName = paidByName,
                    splitType = splitType,
                    dateMillis = System.currentTimeMillis(),
                    notes = notes
                )
            )
        }
    }

    fun updateSharedTransaction(
        txId: String, title: String, amount: Double, type: String, category: String, wallet: String, splitType: String, notes: String
    ) = inSpace("updateSharedTransaction") {
        repository.updateSharedTransaction(it, SharedTransaction(
            id = txId, title = title, amount = amount, type = type, category = category, wallet = wallet, splitType = splitType, notes = notes
        ))
    }

    fun deleteSharedTransaction(txId: String) = inSpace("deleteSharedTransaction") { repository.deleteSharedTransaction(it, txId) }

    fun addTransactionReaction(txId: String, emoji: String) = inSpace("addTransactionReaction") { repository.addTransactionReaction(it, txId, emoji) }

    fun renameCouple(name: String) = inSpace("renameCouple") { repository.renameCouple(it, name) }

    fun addFamilyGoal(title: String, targetAmount: Double, category: String, targetDateMillis: Long? = null) = inSpace("addFamilyGoal") { coupleId ->
        repository.addGoal(
            coupleId = coupleId,
            goal = FamilyGoal(title = title, targetAmount = targetAmount, currentAmount = 0.0, category = category, targetDateMillis = targetDateMillis)
        )
    }

    fun updateFamilyGoal(goalId: String, title: String, targetAmount: Double, targetDateMillis: Long?) =
        inSpace("updateFamilyGoal") { repository.updateGoal(it, goalId, title, targetAmount, targetDateMillis) }

    fun deleteFamilyGoal(goalId: String) = inSpace("deleteFamilyGoal") { repository.deleteGoal(it, goalId) }

    fun depositToGoal(goalId: String, amount: Double) = inSpace("depositToGoal") { repository.addGoalDeposit(it, goalId, amount) }

    fun addGroceryItem(item: String, price: Double, category: String, subCategory: String) {
        val name = myNameInSpace()
        inSpace("addGroceryItem") { repository.addGroceryItem(it, item, name, price, category, subCategory) }
    }

    fun toggleGrocery(itemId: String, isDone: Boolean) {
        val uid = _currentUser.value?.uid.orEmpty()
        val name = myNameInSpace()
        inSpace("toggleGrocery") { repository.toggleGroceryItem(it, itemId, isDone, uid, name) }
    }

    fun editGrocery(itemId: String, price: Double, category: String, subCategory: String) {
        val uid = _currentUser.value?.uid.orEmpty()
        val name = myNameInSpace()
        inSpace("editGrocery") { repository.editGroceryItem(it, itemId, price, category, subCategory, uid, name) }
    }

    fun deleteGrocery(itemId: String) = inSpace("deleteGrocery") { repository.deleteGroceryItem(it, itemId) }

    fun clearBoughtGroceries(ids: List<String>) = inSpace("clearBoughtGroceries") { coupleId ->
        ids.map { repository.deleteGroceryItem(coupleId, it) }.firstOrNull { it.isFailure } ?: Result.success(Unit)
    }

    fun saveWallet(id: String?, name: String, icon: String, note: String = "") = inSpace("saveWallet") { repository.saveWallet(it, id, name, icon, note) }

    fun deleteWallet(id: String) = inSpace("deleteWallet") { repository.deleteWallet(it, id) }

    fun answerCard(cardId: String) {
        val name = myNameInSpace()
        inSpace("answerCard") { repository.markCardAnswered(it, cardId, name) }
    }

    private companion object {
        const val TAG = "CoupleViewModel"
    }
}
