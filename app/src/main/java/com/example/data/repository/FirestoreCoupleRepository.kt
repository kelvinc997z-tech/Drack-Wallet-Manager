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
            val inviteCode = "DW-${(1000..9999).random()}"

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
            coupleDoc.set(payload).await()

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

            val querySnapshot = db.collection("couples")
                .whereEqualTo("inviteCode", cleanedCode)
                .limit(1)
                .get()
                .await()

            if (querySnapshot.isEmpty) {
                return Result.failure(IllegalArgumentException("Kode atau tautan undangan tidak ditemukan. Pastikan tautan/kode benar."))
            }

            val doc = querySnapshot.documents[0]
            val existing = doc.toObject(CoupleSpace::class.java)
                ?: return Result.failure(IllegalStateException("Data ruang pasangan gagal dimuat."))

            if (existing.partner1Uid == uid) {
                return Result.success(existing)
            }

            if (existing.partner2Uid != null && existing.partner2Uid != uid) {
                return Result.failure(IllegalStateException("Ruang ini sudah penuh (maksimal 2 akun pasangan)."))
            }

            val updatedMembers = (existing.memberUids + uid).distinct()
            val updatePayload = mapOf(
                "partner2Uid" to uid,
                "partner2Name" to partner2Name.ifBlank { "Pasangan 2" },
                "partner2Email" to userEmail,
                "partner2Role" to partner2Role.ifBlank { "Istri" },
                "memberUids" to updatedMembers,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            doc.reference.update(updatePayload).await()

            updateUserCoupleId(existing.id)

            val joinedSpace = existing.copy(
                partner2Uid = uid,
                partner2Name = partner2Name,
                partner2Email = userEmail,
                partner2Role = partner2Role,
                memberUids = updatedMembers
            )
            Result.success(joinedSpace)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "couples")
            Result.failure(e)
        }
    }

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
}
