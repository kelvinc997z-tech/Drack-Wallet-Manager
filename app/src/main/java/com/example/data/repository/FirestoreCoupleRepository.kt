package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.ConversationCard
import com.example.data.model.CoupleSpace
import com.example.data.model.FamilyGoal
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreCoupleRepository(private val context: Context) {

    private val db: FirebaseFirestore
        get() {
            val databaseId = context.getString(R.string.firestore_database_id)
            return FirebaseFirestore.getInstance(databaseId)
        }

    private fun requireUserId(): String {
        return Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk terlebih dahulu.")
    }

    // 1. User Profile
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) snapshot.toObject(UserProfile::class.java) else null
                }
                .catch { e ->
                    if (e is Exception) {
                        handleFirestoreError(e, OperationType.GET, docRef.path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val existingCoupleId = existing.getString("coupleId")
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to profile.name.ifBlank { existing.getString("name") ?: "Pasangan" },
                    "email" to profile.email.ifBlank { existing.getString("email") ?: "" },
                    "role" to (existing.getString("role") ?: profile.role),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingCoupleId != null) {
                    payload["coupleId"] = existingCoupleId
                }
                docRef.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to profile.name,
                    "email" to profile.email,
                    "coupleId" to profile.coupleId,
                    "role" to profile.role,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${profile.userId}")
            Result.failure(e)
        }
    }

    suspend fun updateUserCoupleId(coupleId: String?): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "coupleId" to coupleId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${Firebase.auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    // 2. Create Couple Space (Ruang Berdua Baru)
    suspend fun createCoupleSpace(
        partner1Name: String,
        partner1Role: String,
        coupleName: String
    ): Result<CoupleSpace> {
        return try {
            val uid = requireUserId()
            val userEmail = Firebase.auth.currentUser?.email ?: ""
            val coupleId = UUID.randomUUID().toString()
            val inviteCode = newInviteCode()

            val coupleDoc = db.collection("couples").document(coupleId)
            val space = CoupleSpace(
                id = coupleId,
                inviteCode = inviteCode,
                coupleName = coupleName.ifBlank { "Rumah Tangga Kita" },
                partner1Uid = uid,
                partner1Name = partner1Name.ifBlank { "Pasangan 1" },
                partner1Email = userEmail,
                partner1Role = partner1Role.ifBlank { "Suami" },
                partner2Uid = null,
                partner2Name = null,
                partner2Email = null,
                partner2Role = null,
                memberUids = listOf(uid),
                partner1Income = 0.0,
                partner2Income = 0.0
            )

            val payload = mapOf(
                "id" to coupleId,
                "inviteCode" to inviteCode,
                "coupleName" to space.coupleName,
                "partner1Uid" to uid,
                "partner1Name" to space.partner1Name,
                "partner1Email" to userEmail,
                "partner1Role" to space.partner1Role,
                "partner2Uid" to null,
                "partner2Name" to null,
                "partner2Email" to null,
                "partner2Role" to null,
                "memberUids" to listOf(uid),
                "partner1Income" to 0.0,
                "partner2Income" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // Ruang + kode undangan ditulis bersamaan (aturan memeriksa keduanya)
            db.batch()
                .set(coupleDoc, payload)
                .set(db.collection(INVITES).document(inviteCode), invitePayload(coupleId, uid, space.coupleName, space.partner1Name))
                .commit().await()

            // Seed initial conversation cards safely
            try {
                SerumaConstants.SEED_CONVERSATION_CARDS.forEach { card ->
                    coupleDoc.collection("cards").document(card.id).set(card).await()
                }
            } catch (cardErr: Exception) {
                Log.w("FirestoreCoupleRepo", "Could not seed cards", cardErr)
            }

            // Update user's coupleId
            updateUserCoupleId(coupleId)

            Result.success(space)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "couples")
            Result.failure(e)
        }
    }

    // 3. Join Existing Couple Space with Invite Code or Link
    suspend fun joinCoupleSpace(
        inviteInput: String,
        partner2Name: String,
        partner2Role: String
    ): Result<CoupleSpace> {
        return try {
            val uid = requireUserId()
            val userEmail = Firebase.auth.currentUser?.email ?: ""

            // Extract code if input is a link
            val cleanedCode = if (inviteInput.contains("code=")) {
                inviteInput.substringAfter("code=").substringBefore("&").trim().uppercase()
            } else {
                inviteInput.trim().uppercase()
            }

            if (!INVITE_CODE_REGEX.matches(cleanedCode)) {
                return Result.failure(IllegalArgumentException("Kode undangan tidak valid atau sudah kedaluwarsa. Minta pasangan membuka Ruang Berdua untuk mendapatkan kode baru (format DW-XXXXXXXX)."))
            }
            // Kode undangan → ID ruang (ruang lain tidak bisa dibaca/ditebak oleh non-anggota)
            val invite = db.collection(INVITES).document(cleanedCode).get().await()
            if (!invite.exists()) {
                return Result.failure(IllegalArgumentException("Kode atau tautan undangan tidak ditemukan. Pastikan tautan/kode benar."))
            }
            val coupleId = invite.getString("coupleId")
                ?: return Result.failure(IllegalStateException("Data undangan tidak lengkap."))
            val coupleRef = db.collection("couples").document(coupleId)

            if (invite.getString("partner1Uid") == uid) {
                val own = coupleRef.get().await().toObject(CoupleSpace::class.java)
                    ?: return Result.failure(IllegalStateException("Data ruang pasangan gagal dimuat."))
                return Result.success(own)
            }

            try {
                coupleRef.update(
                    mapOf(
                        "partner2Uid" to uid,
                        "partner2Name" to partner2Name.ifBlank { "Pasangan 2" }.take(60),
                        "partner2Email" to userEmail,
                        "partner2Role" to partner2Role.ifBlank { "Istri" }.take(40),
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "joinedWithCode" to cleanedCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    return Result.failure(IllegalStateException("Ruang ini sudah penuh (maksimal 2 akun) atau kode tidak berlaku lagi."))
                }
                throw e
            }

            // Kode sekali pakai: hapus setelah berhasil bergabung
            runCatching { db.collection(INVITES).document(cleanedCode).delete().await() }
            updateUserCoupleId(coupleId)

            val joinedSpace = coupleRef.get().await().toObject(CoupleSpace::class.java)
                ?: return Result.failure(IllegalStateException("Data ruang pasangan gagal dimuat."))
            Result.success(joinedSpace)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "couples")
            Result.failure(e)
        }
    }

    /**
     * Migrasi & perawatan undangan (dipanggil saat ruang dimuat, hanya oleh pembuat ruang):
     * - ruang lama dengan kode lemah (DW-1234) atau tanpa dokumen undangan → kode kuat baru;
     * - ruang yang sudah berpasangan → dokumen undangan dihapus.
     */
    suspend fun ensureActiveInvite(space: CoupleSpace) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        if (space.partner1Uid != uid || space.id.isBlank()) return
        try {
            val current = space.inviteCode
            val inviteRef = if (INVITE_CODE_REGEX.matches(current)) db.collection(INVITES).document(current) else null
            if (space.partner2Uid != null) {
                inviteRef?.let { ref -> if (ref.get().await().exists()) ref.delete().await() }
                return
            }
            if (inviteRef != null && inviteRef.get().await().exists()) return
            val code = newInviteCode()
            db.batch()
                .update(db.collection("couples").document(space.id), mapOf("inviteCode" to code, "updatedAt" to FieldValue.serverTimestamp()))
                .set(db.collection(INVITES).document(code), invitePayload(space.id, uid, space.coupleName, space.partner1Name))
                .commit().await()
        } catch (e: Exception) {
            Log.w("FirestoreCoupleRepo", "Gagal memperbarui kode undangan", e)
        }
    }

    private fun invitePayload(coupleId: String, uid: String, coupleName: String, partner1Name: String) = mapOf(
        "coupleId" to coupleId,
        "partner1Uid" to uid,
        "coupleName" to coupleName.take(100),
        "partner1Name" to partner1Name.take(60),
        "createdAt" to FieldValue.serverTimestamp()
    )

    // 4. Observe Couple Space
    fun observeCoupleSpace(coupleId: String): Flow<CoupleSpace?> = flow {
        val docRef = db.collection("couples").document(coupleId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) snapshot.toObject(CoupleSpace::class.java) else null
                }
                .catch { e ->
                    if (e is Exception) {
                        handleFirestoreError(e, OperationType.GET, docRef.path)
                    }
                    emit(null)
                }
        )
    }

    // 5. Shared Transactions (Keluarga & Pasangan)
    fun observeSharedTransactions(coupleId: String): Flow<List<SharedTransaction>> = flow {
        val collection = db.collection("couples").document(coupleId)
            .collection("transactions")
            .orderBy("dateMillis", com.google.firebase.firestore.Query.Direction.DESCENDING)

        emitAll(
            collection.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SharedTransaction::class.java)
                }
                .catch { e ->
                    if (e is Exception) {
                        handleFirestoreError(e, OperationType.LIST, "couples/$coupleId/transactions")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun addSharedTransaction(coupleId: String, tx: SharedTransaction): Result<Unit> {
        return try {
            val collection = db.collection("couples").document(coupleId).collection("transactions")
            val payload = mapOf(
                "title" to tx.title,
                "amount" to tx.amount,
                "type" to tx.type,
                "category" to tx.category,
                "wallet" to tx.wallet,
                "paidByUid" to tx.paidByUid,
                "paidByName" to tx.paidByName,
                "splitType" to tx.splitType,
                "dateMillis" to tx.dateMillis,
                "notes" to tx.notes,
                "reactions" to tx.reactions,
                "createdAt" to FieldValue.serverTimestamp()
            )
            collection.add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "couples/$coupleId/transactions")
            Result.failure(e)
        }
    }

    suspend fun deleteSharedTransaction(coupleId: String, txId: String): Result<Unit> {
        return try {
            db.collection("couples").document(coupleId)
                .collection("transactions").document(txId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "couples/$coupleId/transactions/$txId")
            Result.failure(e)
        }
    }

    suspend fun addTransactionReaction(coupleId: String, txId: String, emoji: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("couples").document(coupleId)
                .collection("transactions").document(txId)
                .update("reactions.$uid", emoji)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "couples/$coupleId/transactions/$txId")
            Result.failure(e)
        }
    }

    suspend fun updatePartnerIncome(coupleId: String, partner1Income: Double, partner2Income: Double): Result<Unit> {
        return try {
            db.collection("couples").document(coupleId)
                .update(
                    mapOf(
                        "partner1Income" to partner1Income,
                        "partner2Income" to partner2Income,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "couples/$coupleId")
            Result.failure(e)
        }
    }

    // 6. Family Goals / Wishlist Tabungan Berdua
    fun observeGoals(coupleId: String): Flow<List<FamilyGoal>> = flow {
        val collection = db.collection("couples").document(coupleId)
            .collection("goals")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)

        emitAll(
            collection.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FamilyGoal::class.java)
                }
                .catch { e ->
                    if (e is Exception) {
                        handleFirestoreError(e, OperationType.LIST, "couples/$coupleId/goals")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun addGoal(coupleId: String, goal: FamilyGoal): Result<Unit> {
        return try {
            val collection = db.collection("couples").document(coupleId).collection("goals")
            val payload = mapOf(
                "title" to goal.title,
                "targetAmount" to goal.targetAmount,
                "currentAmount" to goal.currentAmount,
                "category" to goal.category,
                "createdAt" to FieldValue.serverTimestamp()
            )
            collection.add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "couples/$coupleId/goals")
            Result.failure(e)
        }
    }

    suspend fun addGoalDeposit(coupleId: String, goalId: String, depositAmount: Double): Result<Unit> {
        return try {
            val docRef = db.collection("couples").document(coupleId).collection("goals").document(goalId)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val current = snapshot.getDouble("currentAmount") ?: 0.0
                transaction.update(docRef, "currentAmount", current + depositAmount)
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "couples/$coupleId/goals/$goalId")
            Result.failure(e)
        }
    }

    // 7. Shared Grocery Checklist
    fun observeGroceries(coupleId: String): Flow<List<GroceryItem>> = flow {
        val collection = db.collection("couples").document(coupleId)
            .collection("groceries")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.ASCENDING)

        emitAll(
            collection.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GroceryItem::class.java)
                }
                .catch { e ->
                    if (e is Exception) {
                        handleFirestoreError(e, OperationType.LIST, "couples/$coupleId/groceries")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun addGroceryItem(coupleId: String, item: String, addedByName: String): Result<Unit> {
        return try {
            val collection = db.collection("couples").document(coupleId).collection("groceries")
            val payload = mapOf(
                "item" to item,
                "isDone" to false,
                "addedByName" to addedByName,
                "createdAt" to FieldValue.serverTimestamp()
            )
            collection.add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "couples/$coupleId/groceries")
            Result.failure(e)
        }
    }

    suspend fun toggleGroceryItem(coupleId: String, itemId: String, isDone: Boolean): Result<Unit> {
        return try {
            db.collection("couples").document(coupleId)
                .collection("groceries").document(itemId)
                .update("isDone", isDone)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "couples/$coupleId/groceries/$itemId")
            Result.failure(e)
        }
    }

    suspend fun deleteGroceryItem(coupleId: String, itemId: String): Result<Unit> {
        return try {
            db.collection("couples").document(coupleId)
                .collection("groceries").document(itemId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "couples/$coupleId/groceries/$itemId")
            Result.failure(e)
        }
    }

    // 8. Conversation Cards Berdua
    fun observeCards(coupleId: String): Flow<List<ConversationCard>> = flow {
        val collection = db.collection("couples").document(coupleId).collection("cards")
        emitAll(
            collection.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ConversationCard::class.java)
                }
                .catch { e ->
                    if (e is Exception) {
                        handleFirestoreError(e, OperationType.LIST, collection.path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun markCardAnswered(coupleId: String, cardId: String, partnerName: String): Result<Unit> {
        return try {
            val docRef = db.collection("couples").document(coupleId).collection("cards").document(cardId)
            docRef.update("answeredBy", FieldValue.arrayUnion(partnerName)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "couples/$coupleId/cards/$cardId")
            Result.failure(e)
        }
    }

    companion object {
        private const val INVITES = "couple_invites"
        private const val INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // tanpa I, O, 0, 1 (mudah tertukar)
        val INVITE_CODE_REGEX = Regex("^DW-[A-HJ-NP-Z2-9]{8}$")
        private val secureRandom = java.security.SecureRandom()

        /** Kode undangan acak 8 karakter (~1,1 triliun kemungkinan) dari SecureRandom. */
        fun newInviteCode(): String =
            "DW-" + (1..8).map { INVITE_ALPHABET[secureRandom.nextInt(INVITE_ALPHABET.length)] }.joinToString("")
    }
}
