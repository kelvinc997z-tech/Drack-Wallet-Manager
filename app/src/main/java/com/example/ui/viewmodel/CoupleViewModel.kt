package com.example.ui.viewmodel


import com.example.moneymanager.tr
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ConversationCard
import com.example.data.model.CoupleSpace
import com.example.data.model.FamilyGoal
import com.example.data.model.FinancialHealthReport
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.data.model.UserProfile
import com.example.data.repository.FirestoreCoupleRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CoupleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FirestoreCoupleRepository(application)
    private val auth = Firebase.auth

    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _activeCoupleId = MutableStateFlow<String?>(null)
    val activeCoupleId: StateFlow<String?> = _activeCoupleId.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _currentUser.value = user
        if (user == null) {
            _activeCoupleId.value = null
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)

        // Sync active couple id from user profile safely
        viewModelScope.launch {
            try {
                userProfile.collect { profile ->
                    if (profile?.coupleId != null) {
                        _activeCoupleId.value = profile.coupleId
                    }
                }
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error collecting userProfile in init"), e)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
    }

    val userProfile: StateFlow<UserProfile?> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.observeUserProfile(user.uid) else flowOf(null)
        }
        .catch { e ->
            Log.e("CoupleViewModel", tr("Error in userProfile flow"), e)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val coupleSpace: StateFlow<CoupleSpace?> = _activeCoupleId
        .flatMapLatest { coupleId ->
            if (!coupleId.isNullOrBlank()) repository.observeCoupleSpace(coupleId) else flowOf(null)
        }
        .catch { e ->
            Log.e("CoupleViewModel", tr("Error in coupleSpace flow"), e)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    // Ruang lama dengan kode lemah → otomatis diganti kode kuat; undangan dihapus setelah berpasangan
    private val inviteChecked = mutableSetOf<String>()
    init {
        viewModelScope.launch {
            coupleSpace.collect { space ->
                if (space != null && inviteChecked.add("${space.id}|${space.inviteCode}|${space.partner2Uid}")) {
                    repository.ensureActiveInvite(space)
                }
            }
        }
    }

    val sharedTransactions: StateFlow<List<SharedTransaction>> = _activeCoupleId
        .flatMapLatest { coupleId ->
            if (!coupleId.isNullOrBlank()) repository.observeSharedTransactions(coupleId) else flowOf(emptyList())
        }
        .catch { e ->
            Log.e("CoupleViewModel", tr("Error in sharedTransactions flow"), e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val familyGoals: StateFlow<List<FamilyGoal>> = _activeCoupleId
        .flatMapLatest { coupleId ->
            if (!coupleId.isNullOrBlank()) repository.observeGoals(coupleId) else flowOf(emptyList())
        }
        .catch { e ->
            Log.e("CoupleViewModel", tr("Error in familyGoals flow"), e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val groceries: StateFlow<List<GroceryItem>> = _activeCoupleId
        .flatMapLatest { coupleId ->
            if (!coupleId.isNullOrBlank()) repository.observeGroceries(coupleId) else flowOf(emptyList())
        }
        .catch { e ->
            Log.e("CoupleViewModel", tr("Error in groceries flow"), e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val conversationCards: StateFlow<List<ConversationCard>> = _activeCoupleId
        .flatMapLatest { coupleId ->
            if (!coupleId.isNullOrBlank()) repository.observeCards(coupleId) else flowOf(emptyList())
        }
        .catch { e ->
            Log.e("CoupleViewModel", tr("Error in conversationCards flow"), e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val financialHealth: StateFlow<FinancialHealthReport> = combine(
        sharedTransactions,
        familyGoals
    ) { txs, goals ->
        SerumaConstants.calculateFinancialHealth(txs, goals)
    }
    .catch { e ->
        Log.e("CoupleViewModel", tr("Error in financialHealth flow"), e)
        emit(
            FinancialHealthReport(
                score = 75,
                status = tr("Kondisi Baik & Terkendali ✨"),
                savingsRatio = 0.0,
                expensesTotal = 0.0,
                incomeTotal = 0.0,
                balance = 0.0,
                adviceList = listOf(tr("Catat transaksi bersama pasangan untuk evaluasi kesehatan keuangan rumah tangga."))
            )
        )
    }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FinancialHealthReport(
            score = 75,
            status = tr("Kondisi Baik & Terkendali ✨"),
            savingsRatio = 0.0,
            expensesTotal = 0.0,
            incomeTotal = 0.0,
            balance = 0.0,
            adviceList = listOf(tr("Catat transaksi bersama pasangan untuk evaluasi kesehatan keuangan rumah tangga."))
        )
    )

    fun onUserSignedIn(user: FirebaseUser) {
        _currentUser.value = user
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val displayName = user.displayName ?: user.email?.substringBefore("@") ?: tr("Pasangan")
                repository.saveUserProfile(
                    UserProfile(
                        userId = user.uid,
                        name = displayName,
                        email = user.email ?: "",
                        coupleId = null,
                        role = tr("Pasangan")
                    )
                )
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error saving user profile on sign in"), e)
            }
        }
    }

    fun onUserSignedOut() {
        try {
            auth.signOut()
        } catch (e: Exception) {
            Log.e("CoupleViewModel", tr("Error signing out"), e)
        }
        _currentUser.value = null
        _activeCoupleId.value = null
    }

    fun createCoupleSpace(
        partnerName: String,
        partnerRole: String,
        coupleName: String,
        onSuccess: (CoupleSpace) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = repository.createCoupleSpace(partnerName, partnerRole, coupleName)
                result.onSuccess { space ->
                    _activeCoupleId.value = space.id
                    viewModelScope.launch(Dispatchers.Main) { onSuccess(space) }
                }.onFailure { error ->
                    viewModelScope.launch(Dispatchers.Main) { onError(error.localizedMessage ?: tr("Gagal membuat ruang bersama")) }
                }
            } catch (e: Exception) {
                viewModelScope.launch(Dispatchers.Main) { onError(e.localizedMessage ?: tr("Gagal membuat ruang bersama")) }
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
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = repository.joinCoupleSpace(inviteInput, partnerName, partnerRole)
                result.onSuccess { space ->
                    _activeCoupleId.value = space.id
                    viewModelScope.launch(Dispatchers.Main) { onSuccess(space) }
                }.onFailure { error ->
                    viewModelScope.launch(Dispatchers.Main) { onError(error.localizedMessage ?: tr("Gagal terhubung dengan pasangan")) }
                }
            } catch (e: Exception) {
                viewModelScope.launch(Dispatchers.Main) { onError(e.localizedMessage ?: tr("Gagal terhubung dengan pasangan")) }
            }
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
        val coupleId = _activeCoupleId.value ?: return
        val user = _currentUser.value ?: return
        val profile = userProfile.value

        val paidByName = profile?.name ?: user.displayName ?: tr("Pasangan")

        viewModelScope.launch(Dispatchers.IO) {
            try {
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
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error adding shared transaction"), e)
            }
        }
    }

    fun deleteSharedTransaction(txId: String) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.deleteSharedTransaction(coupleId, txId)
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error deleting transaction"), e)
            }
        }
    }

    fun addTransactionReaction(txId: String, emoji: String) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.addTransactionReaction(coupleId, txId, emoji)
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error adding reaction"), e)
            }
        }
    }

    fun updatePartnerIncomes(p1Income: Double, p2Income: Double) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.updatePartnerIncome(coupleId, p1Income, p2Income)
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error updating incomes"), e)
            }
        }
    }

    fun addFamilyGoal(title: String, targetAmount: Double, category: String) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.addGoal(
                    coupleId = coupleId,
                    goal = FamilyGoal(
                        title = title,
                        targetAmount = targetAmount,
                        currentAmount = 0.0,
                        category = category
                    )
                )
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error adding goal"), e)
            }
        }
    }

    fun depositToGoal(goalId: String, amount: Double) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.addGoalDeposit(coupleId, goalId, amount)
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error depositing to goal"), e)
            }
        }
    }

    fun addGroceryItem(item: String) {
        val coupleId = _activeCoupleId.value ?: return
        val profile = userProfile.value
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.addGroceryItem(
                    coupleId = coupleId,
                    item = item,
                    addedByName = profile?.name ?: tr("Pasangan")
                )
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error adding grocery item"), e)
            }
        }
    }

    fun toggleGrocery(itemId: String, isDone: Boolean) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.toggleGroceryItem(coupleId, itemId, isDone)
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error toggling grocery item"), e)
            }
        }
    }

    fun deleteGrocery(itemId: String) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.deleteGroceryItem(coupleId, itemId)
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error deleting grocery item"), e)
            }
        }
    }

    fun answerCard(cardId: String) {
        val coupleId = _activeCoupleId.value ?: return
        val profile = userProfile.value
        val name = profile?.name ?: tr("Pasangan")
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.markCardAnswered(coupleId, cardId, name)
            } catch (e: Exception) {
                Log.e("CoupleViewModel", tr("Error answering card"), e)
            }
        }
    }
}
