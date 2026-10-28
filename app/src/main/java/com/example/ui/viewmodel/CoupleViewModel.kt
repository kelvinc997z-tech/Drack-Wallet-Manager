package com.example.ui.viewmodel

import android.app.Application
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
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    val userProfile: StateFlow<UserProfile?> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.observeUserProfile(user.uid) else flowOf(null)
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
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val sharedTransactions: StateFlow<List<SharedTransaction>> = _activeCoupleId
        .flatMapLatest { coupleId ->
            if (!coupleId.isNullOrBlank()) repository.observeSharedTransactions(coupleId) else flowOf(emptyList())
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
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val groceries: StateFlow<List<GroceryItem>> = _activeCoupleId
        .flatMapLatest { coupleId ->
            if (!coupleId.isNullOrBlank()) repository.observeGroceries(coupleId) else flowOf(emptyList())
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
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FinancialHealthReport(
            score = 75,
            status = "Kondisi Baik & Terkendali ✨",
            savingsRatio = 0.0,
            expensesTotal = 0.0,
            incomeTotal = 0.0,
            balance = 0.0,
            adviceList = listOf("Catat transaksi bersama pasangan untuk evaluasi kesehatan keuangan rumah tangga.")
        )
    )

    init {
        // Sync active couple id from user profile
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile?.coupleId != null) {
                    _activeCoupleId.value = profile.coupleId
                }
            }
        }
    }

    fun onUserSignedIn(user: FirebaseUser) {
        _currentUser.value = user
        viewModelScope.launch(Dispatchers.IO) {
            val displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Pasangan"
            repository.saveUserProfile(
                UserProfile(
                    userId = user.uid,
                    name = displayName,
                    email = user.email ?: "",
                    coupleId = null,
                    role = "Pasangan"
                )
            )
        }
    }

    fun onUserSignedOut() {
        auth.signOut()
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
            val result = repository.createCoupleSpace(partnerName, partnerRole, coupleName)
            result.onSuccess { space ->
                _activeCoupleId.value = space.id
                viewModelScope.launch(Dispatchers.Main) { onSuccess(space) }
            }.onFailure { error ->
                viewModelScope.launch(Dispatchers.Main) { onError(error.localizedMessage ?: "Gagal membuat ruang bersama") }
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
            val result = repository.joinCoupleSpace(inviteInput, partnerName, partnerRole)
            result.onSuccess { space ->
                _activeCoupleId.value = space.id
                viewModelScope.launch(Dispatchers.Main) { onSuccess(space) }
            }.onFailure { error ->
                viewModelScope.launch(Dispatchers.Main) { onError(error.localizedMessage ?: "Gagal terhubung dengan pasangan") }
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

        val paidByName = profile?.name ?: user.displayName ?: "Pasangan"

        viewModelScope.launch(Dispatchers.IO) {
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

    fun deleteSharedTransaction(txId: String) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSharedTransaction(coupleId, txId)
        }
    }

    fun addTransactionReaction(txId: String, emoji: String) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addTransactionReaction(coupleId, txId, emoji)
        }
    }

    fun updatePartnerIncomes(p1Income: Double, p2Income: Double) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePartnerIncome(coupleId, p1Income, p2Income)
        }
    }

    fun addFamilyGoal(title: String, targetAmount: Double, category: String) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addGoal(
                coupleId = coupleId,
                goal = FamilyGoal(
                    title = title,
                    targetAmount = targetAmount,
                    currentAmount = 0.0,
                    category = category
                )
            )
        }
    }

    fun depositToGoal(goalId: String, amount: Double) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addGoalDeposit(coupleId, goalId, amount)
        }
    }

    fun addGroceryItem(item: String) {
        val coupleId = _activeCoupleId.value ?: return
        val profile = userProfile.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.addGroceryItem(
                coupleId = coupleId,
                item = item,
                addedByName = profile?.name ?: "Pasangan"
            )
        }
    }

    fun toggleGrocery(itemId: String, isDone: Boolean) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleGroceryItem(coupleId, itemId, isDone)
        }
    }

    fun deleteGrocery(itemId: String) {
        val coupleId = _activeCoupleId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteGroceryItem(coupleId, itemId)
        }
    }

    fun answerCard(cardId: String) {
        val coupleId = _activeCoupleId.value ?: return
        val profile = userProfile.value
        val name = profile?.name ?: "Pasangan"
        viewModelScope.launch(Dispatchers.IO) {
            repository.markCardAnswered(coupleId, cardId, name)
        }
    }
}
