package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val userId: String = "",
    val name: String = "",
    val email: String = "",
    val coupleId: String? = null,
    val role: String = "Pasangan",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CoupleSpace(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val coupleName: String = "Rumah Tangga Kita",
    val partner1Uid: String = "",
    val partner1Name: String = "",
    val partner1Email: String = "",
    val partner1Role: String = "Suami",
    val partner2Uid: String? = null,
    val partner2Name: String? = null,
    val partner2Email: String? = null,
    val partner2Role: String? = null,
    val memberUids: List<String> = emptyList(),
    val partner1Income: Double = 0.0,
    val partner2Income: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPaired: Boolean
        get() = !partner2Uid.isNullOrBlank()

    val inviteLink: String
        get() = "https://drackwallet.app/join?code=$inviteCode"

    val deepLink: String
        get() = "drackwallet://couple/join?code=$inviteCode"

    fun getPartnerName(myUid: String): String {
        return if (myUid == partner1Uid) {
            partner2Name ?: "Menunggu Pasangan..."
        } else {
            partner1Name
        }
    }

    fun getPartnerEmail(myUid: String): String {
        return if (myUid == partner1Uid) {
            partner2Email ?: ""
        } else {
            partner1Email
        }
    }

    fun getMyRole(myUid: String): String {
        return if (myUid == partner1Uid) partner1Role else (partner2Role ?: "Pasangan")
    }

    fun getPartnerRole(myUid: String): String {
        return if (myUid == partner1Uid) (partner2Role ?: "Pasangan") else partner1Role
    }
}

@IgnoreExtraProperties
data class SharedTransaction(
    @DocumentId val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val type: String = "EXPENSE", // EXPENSE or INCOME
    val category: String = "Kebutuhan Rumah Tangga",
    val wallet: String = "Kantong Bersama",
    val paidByUid: String = "",
    val paidByName: String = "",
    val splitType: String = "50_50", // 50_50, 100_PAID_BY_ME, 100_PAID_BY_PARTNER, FAIR_SHARE
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val reactions: Map<String, String> = emptyMap(), // partnerUid -> "❤️" or "👍"
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FamilyGoal(
    @DocumentId val id: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val category: String = "Tabungan Bersama",
    val targetDateMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class GroceryItem(
    @DocumentId val id: String = "",
    val item: String = "",
    val isDone: Boolean = false,
    val addedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ConversationCard(
    @DocumentId val id: String = "",
    val question: String = "",
    val category: String = "Cinta & Masa Depan",
    val answeredBy: List<String> = emptyList()
)

data class FinancialHealthReport(
    val score: Int, // 0 - 100
    val status: String,
    val savingsRatio: Double,
    val expensesTotal: Double,
    val incomeTotal: Double,
    val balance: Double,
    val adviceList: List<String>
)

object SerumaConstants {
    val WALLETS = listOf(
        "Kantong Bersama (Kas Dapur/Rumah)",
        "Tabungan Impian",
        "Rekening Darurat",
        "Dompet Pribadi"
    )

    val SPLIT_OPTIONS = listOf(
        "Patungan Bersama (50% : 50%)",
        "Dibayar Penuh oleh Kamu (100%)",
        "Dibayar Penuh oleh Pasangan (100%)",
        "Proporsional Gaji (Fair Share)"
    )

    val SEED_CONVERSATION_CARDS = listOf(
        ConversationCard(
            id = "card_1",
            question = "Momen kebersamaan apa bulan ini yang paling membuatmu bersyukur bersamaku?",
            category = "Apresiasi & Kasih Sayang"
        ),
        ConversationCard(
            id = "card_2",
            question = "Apa target finansial atau impian terbesar yang ingin kita wujudkan bersama tahun ini?",
            category = "Impian Bersama"
        ),
        ConversationCard(
            id = "card_3",
            question = "Ide kencan atau liburan sederhana seperti apa yang paling kamu idamkan akhir pekan ini?",
            category = "Waktu Berkualitas"
        ),
        ConversationCard(
            id = "card_4",
            question = "Bagaimana kita bisa saling mendukung saat salah satu dari kita sedang lelah atau stres?",
            category = "Dukungan Emosional"
        ),
        ConversationCard(
            id = "card_5",
            question = "Kapan terakhir kali kamu merasa sangat dihargai dan dicintai dalam hal mengurus rumah tangga?",
            category = "Harmoni Rumah Tangga"
        )
    )

    fun calculateFinancialHealth(
        transactions: List<SharedTransaction>,
        goals: List<FamilyGoal>
    ): FinancialHealthReport {
        val income = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
        val expense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val balance = income - expense
        val totalSavedInGoals = goals.sumOf { it.currentAmount }

        val savingsRatio = if (income > 0) (balance.coerceAtLeast(0.0) / income) * 100.0 else 0.0

        var score = 50
        val advice = mutableListOf<String>()

        if (income > 0) {
            if (savingsRatio >= 20.0) {
                score += 25
                advice.add("Hebat! Rasio tabungan rumah tangga mencapai ${savingsRatio.toInt()}%, melampaui batas aman 20%.")
            } else if (savingsRatio > 0) {
                score += 10
                advice.add("Tabungan positif (${savingsRatio.toInt()}%). Tingkatkan pos tabungan hingga mencapai minimal 20% penghasilan.")
            } else {
                score -= 15
                advice.add("Pengeluaran melebihi pemasukan. Evaluasi pengeluaran non-primer bersama pasangan.")
            }
        } else {
            advice.add("Catat pemasukan rutin bersama agar evaluasi keuangan lebih akurat.")
        }

        if (totalSavedInGoals > 0) {
            score += 15
            advice.add("Kalian aktif menabung untuk target impian bersama. Teruskan komitmen ini!")
        } else {
            advice.add("Belum ada tabungan impian aktif. Mulai tentukan 1 target masa depan berdua.")
        }

        if (transactions.size >= 5) {
            score += 10
            advice.add("Pencatatan keuangan sangat transparan dan konsisten antara kedua pasangan.")
        }

        val finalScore = score.coerceIn(10, 100)
        val status = when {
            finalScore >= 80 -> "Sangat Sehat & Harmonis ❤️"
            finalScore >= 60 -> "Kondisi Baik & Terkendali ✨"
            else -> "Perlu Perhatian & Diskusi 💡"
        }

        return FinancialHealthReport(
            score = finalScore,
            status = status,
            savingsRatio = savingsRatio,
            expensesTotal = expense,
            incomeTotal = income,
            balance = balance,
            adviceList = advice
        )
    }
}
