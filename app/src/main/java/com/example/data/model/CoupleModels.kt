package com.example.data.model


data class UserProfile(
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val coupleId: String? = null,
    val role: String = "Pasangan",
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

data class CoupleSpace(
    val id: String = "",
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
    val createdAt: Long? = null,
    val updatedAt: Long? = null
) {
    val isPaired: Boolean
        get() = !partner2Uid.isNullOrBlank()

    val inviteLink: String
        get() = "https://drack.site/join?code=$inviteCode"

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

data class SharedTransaction(
    val id: String = "",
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
    val createdAt: Long? = null
)

data class FamilyGoal(
    val id: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val category: String = "Tabungan Bersama",
    val targetDateMillis: Long? = null,
    val createdAt: Long? = null
)

data class GroceryItem(
    val id: String = "",
    val item: String = "",
    val isDone: Boolean = false,
    val addedByName: String = "",
    val createdAt: Long? = null,
    val price: Double = 0.0,
    val category: String = "",
    val subCategory: String = "",
    val txId: String = "" // pengeluaran Kas Bersama yang dibuat saat barang dicentang
)

data class ConversationCard(
    val id: String = "",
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

/** Jenis kantong kas bersama. Transaksi menyimpan nama kantong sebagai teks. */
data class CoupleWallet(
    val id: String,
    val name: String,
    val icon: String = "",
    val order: Int = 0,
    val note: String = ""
)

/** Alasan nama kantong ditolak, atau null bila boleh dipakai. [selfId] = kantong yang sedang diubah. */
fun walletNameProblem(name: String, others: List<CoupleWallet>, selfId: String? = null): String? {
    val n = name.replace(Regex("\\s+"), " ").trim()
    return when {
        n.isEmpty() -> "Nama kantong wajib diisi"
        n.length > 40 -> "Nama kantong maksimal 40 karakter"
        others.any { it.id != selfId && it.name.equals(n, ignoreCase = true) } -> "Nama kantong sudah ada"
        else -> null
    }
}

object SerumaConstants {
    val WALLETS = listOf(
        "Kantong Bersama (Kas Dapur/Rumah)",
        "Tabungan Impian",
        "Rekening Darurat",
        "Dompet Pribadi"
    )

    /** Kantong bawaan (nama, ikon). Muncul sampai pasangan mengubah daftar kantongnya. */
    val DEFAULT_WALLETS = listOf(
        "Kantong Bersama (Kas Dapur/Rumah)" to "🏠",
        "Tabungan Impian" to "🎯",
        "Rekening Darurat" to "🛡",
        "Dompet Pribadi" to "👛"
    )

    val SPLIT_OPTIONS = listOf(
        "Patungan Bersama (50% : 50%)",
        "Dibayar Penuh oleh Kamu (100%)",
        "Dibayar Penuh oleh Pasangan (100%)",
        "Proporsional Gaji (Fair Share)"
    )

    /** Dek kartu obrolan (kategori ke pertanyaan), diambil acak di tab Kartu Obrolan. */
    val CONVERSATION_DECK = listOf(
        "Impian Bersama" to "Kalau kita punya tabungan bebas 50 juta, mau dipakai untuk apa?",
        "Impian Bersama" to "Rumah impian kita lima tahun lagi seperti apa?",
        "Impian Bersama" to "Liburan apa yang ingin kita tabung bareng tahun ini?",
        "Uang & Kebiasaan" to "Pengeluaran kecil apa yang paling sulit kamu kurangi?",
        "Uang & Kebiasaan" to "Bagaimana keluargamu dulu membicarakan uang?",
        "Uang & Kebiasaan" to "Berapa batas belanja yang menurutmu perlu dibicarakan dulu sebelum dibeli?",
        "Uang & Kebiasaan" to "Barang apa yang paling kamu syukuri sudah kita beli?",
        "Uang & Kebiasaan" to "Lebih suka uang dikelola satu orang, berdua, atau dipisah sebagian?",
        "Rencana Keuangan" to "Berapa dana darurat yang membuat kita merasa aman?",
        "Rencana Keuangan" to "Tagihan rutin apa yang bisa kita hemat bulan depan?",
        "Rencana Keuangan" to "Apa satu target keuangan yang ingin kita capai bulan ini?",
        "Rencana Keuangan" to "Kalau penghasilan salah satu dari kita turun, apa rencana kita?",
        "Apresiasi & Kasih Sayang" to "Apa hal kecil yang aku lakukan minggu ini dan membuatmu senang?",
        "Apresiasi & Kasih Sayang" to "Kapan kamu merasa paling didukung olehku?",
        "Apresiasi & Kasih Sayang" to "Hadiah sederhana apa yang paling berkesan untukmu?",
        "Waktu Berkualitas" to "Kencan hemat apa yang ingin kita coba akhir pekan ini?",
        "Waktu Berkualitas" to "Kegiatan apa yang ingin kita lakukan rutin setiap minggu?",
        "Waktu Berkualitas" to "Kenangan liburan bersama mana yang paling kamu suka?",
        "Dukungan Emosional" to "Apa yang paling membuatmu cemas soal uang akhir-akhir ini?",
        "Dukungan Emosional" to "Bagaimana cara terbaik aku menghiburmu saat kamu lelah?",
        "Harmoni Rumah Tangga" to "Pekerjaan rumah mana yang ingin kamu tukar denganku?",
        "Harmoni Rumah Tangga" to "Aturan kecil apa yang bisa membuat rumah kita lebih nyaman?",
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
