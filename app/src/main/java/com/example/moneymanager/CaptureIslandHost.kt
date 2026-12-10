package com.example.moneymanager

import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/** Satu tawaran catat yang sedang/akan tampil sebagai pulau. */
data class IslandOffer(
    val id: Long,
    val draft: NotifDraft,
    val pkg: String,
    /** Kutipan pesan asli: hanya di memori selama pulau tampil, tidak disimpan dan tidak masuk ke Intent/log. */
    val quote: String?,
    val at: Long
)

/** Hasil pencatatan langsung dari pulau. */
data class QuickAdded(val txId: Long, val categoryName: String, val budgetPercent: Int?)

/**
 * Mengatur alur pulau pencatat otomatis saat aplikasi tampil di layar:
 * pil "Terdeteksi" → kartu "Tambah" → "Ditambahkan · Urungkan" → pil "Tercatat".
 * Tawaran yang datang saat pulau sibuk antre dan muncul sebagai pil "N perlu ditinjau".
 * Tawaran yang tidak disentuh sampai waktunya habis tidak hilang: diteruskan ke notifikasi biasa ([onTimeout]).
 * Saat aplikasi di latar belakang, [offer] mengembalikan false dan pemanggil memakai notifikasi sistem.
 */
object CaptureIslandCenter {
    enum class Phase { PILL, EXPANDED, CONFIRMED, ADDED, REVIEW }

    private val seq = AtomicLong(System.currentTimeMillis())
    private val main by lazy { Handler(Looper.getMainLooper()) }
    private val queue = ArrayDeque<IslandOffer>()

    var current by mutableStateOf<IslandOffer?>(null); private set
    var phase by mutableStateOf(Phase.PILL); internal set
    var categoryId by mutableStateOf<String?>(null); internal set
    var confirmed by mutableStateOf<QuickAdded?>(null); internal set
    var reviewCount by mutableStateOf(0); private set

    // Diisi MainActivity (punya akses ke ViewModel). Bila belum terpasang, pulau tidak dipakai.
    @Volatile var quickAdd: (suspend (IslandOffer, String?) -> QuickAdded?)? = null
    @Volatile var onUndo: ((Long) -> Unit)? = null
    @Volatile var onOpenForm: ((IslandOffer) -> Unit)? = null
    @Volatile var onTimeout: ((IslandOffer) -> Unit)? = null

    /** true bila pulau bisa dipakai sekarang (aplikasi tampil dan penangan terpasang). */
    fun available(): Boolean = GooseyCenter.isForeground && quickAdd != null

    /** Menaruh tawaran di pulau. false bila pulau tak tersedia (pemanggil memakai notifikasi sistem). */
    fun offer(draft: NotifDraft, pkg: String, quote: String?): Boolean {
        if (!available()) return false
        val o = IslandOffer(seq.incrementAndGet(), draft, pkg, quote?.take(180), System.currentTimeMillis())
        main.post { enqueue(o) }
        return true
    }

    private fun enqueue(o: IslandOffer) {
        if (current == null) start(o) else { queue.addLast(o); reviewCount = queue.size }
    }

    private fun start(o: IslandOffer) {
        current = o
        categoryId = guessCategoryId(o.draft)
        confirmed = null
        phase = Phase.PILL
    }

    /** Dipanggil host ketika tawaran saat ini selesai (diabaikan, dicatat, atau waktu habis). */
    internal fun advance() {
        if (queue.isNotEmpty()) { reviewCount = queue.size; phase = Phase.REVIEW }
        else { current = null; reviewCount = 0 }
    }

    internal fun openNextFromQueue() {
        val next = queue.removeFirstOrNull() ?: run { current = null; return }
        reviewCount = queue.size
        current = next
        categoryId = guessCategoryId(next.draft)
        phase = Phase.EXPANDED
    }

    /** Waktu habis: tawaran yang belum ditangani tetap sampai ke pengguna lewat notifikasi sistem. */
    internal fun flushToNotifications() {
        val all = listOfNotNull(current.takeIf { phase == Phase.PILL || phase == Phase.EXPANDED }) + queue
        queue.clear()
        current = null
        reviewCount = 0
        all.forEach { onTimeout?.invoke(it) }
    }

    /** Hanya untuk tes. */
    internal fun resetForTest() { queue.clear(); current = null; reviewCount = 0; phase = Phase.PILL; confirmed = null; categoryId = null }

    // ───────── Tebakan kategori & jenis (murni, bisa dites di JVM) ─────────

    private val AUTOPAY = Regex("(?i)\\b(auto\\s?-?debet|autodebet|auto\\s?-?pay|langganan|subscription|iuran|recurring|netflix|spotify|youtube premium|disney)\\b")

    fun kindOf(d: NotifDraft): DetectKind = when {
        !d.isExpense -> DetectKind.CREDIT
        AUTOPAY.containsMatchIn(d.note) -> DetectKind.AUTOPAY
        else -> DetectKind.DEBIT
    }

    /** Penerima tidak terbaca: nominal saja belum cukup yakin, minta pengguna memeriksa. */
    fun lowConfidence(d: NotifDraft): Boolean = d.note.isBlank()

    /** Kata kunci nama toko → kategori nota (daftar yang dipahami [matchReceiptCategory]). */
    internal fun receiptCategoryFor(note: String): String {
        val n = note.lowercase()
        fun any(vararg k: String) = k.any { it in n }
        return when {
            any("kopi", "coffee", "cafe", "kafe", "resto", "warung", "bakso", "mie ", "nasi", "ayam", "pizza", "burger", "kfc", "mcd", "starbucks", "bread", "bakery", "food") -> "Makanan & Minuman"
            any("grab", "gojek", "gocar", "goride", "maxim", "tol", "parkir", "pertamina", "shell", "spbu", "krl", "mrt", "transjakarta", "kai", "bluebird") -> "Transportasi"
            any("pln", "listrik", "pulsa", "telkom", "indihome", "pdam", "wifi", "internet", "bpjs", "token") -> "Tagihan"
            any("apotek", "kimia farma", "guardian", "klinik", "rumah sakit", "dokter") -> "Kesehatan"
            any("cinema", "xxi", "cgv", "steam", "game", "bioskop") -> "Hiburan"
            any("indomaret", "alfamart", "alfa", "tokopedia", "shopee", "lazada", "supermarket", "superindo", "hypermart", "mart") -> "Kebutuhan Rumah Tangga"
            else -> ""
        }
    }

    fun guessCategoryId(d: NotifDraft): String? {
        val options = CATEGORIES.filter { it.income == !d.isExpense }
        if (options.isEmpty()) return null
        val hint = d.note
        if (!d.isExpense) {
            val low = hint.lowercase()
            if ("gaji" in low || "salary" in low || "payroll" in low) options.firstOrNull { it.name.contains("gaji", true) }?.let { return it.id }
        }
        return matchReceiptCategory(if (d.isExpense) receiptCategoryFor(hint) else "", options, { it.name }, hint)?.id
    }

    fun timeLabel(at: Long): String = tr("Hari ini") + " · " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(at))
}

/**
 * Host pulau pencatat otomatis. Dipasang sekali di root aplikasi, di atas semua layar (di samping GooseyDropHost).
 */
@Composable
fun CaptureIslandHost(modifier: Modifier = Modifier) {
    val o = CaptureIslandCenter.current ?: return
    val phase = CaptureIslandCenter.phase
    val scope = rememberCoroutineScope()
    val C = CaptureIslandCenter

    // Pewaktu per keadaan. Berhenti otomatis saat keadaan/tawaran berganti.
    LaunchedEffect(o.id, phase) {
        when (phase) {
            CaptureIslandCenter.Phase.PILL -> { delay(9_000); C.flushToNotifications() }
            CaptureIslandCenter.Phase.EXPANDED -> { delay(60_000); C.flushToNotifications() }
            CaptureIslandCenter.Phase.CONFIRMED -> { delay(6_000); C.phase = CaptureIslandCenter.Phase.ADDED }
            CaptureIslandCenter.Phase.ADDED -> { delay(1_600); C.advance() }
            CaptureIslandCenter.Phase.REVIEW -> { delay(8_000); C.flushToNotifications() }
        }
    }

    val d = o.draft
    val reduce = rememberReduceMotion()
    Box(
        modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp, start = 14.dp, end = 14.dp).testTag("capture_island_host"),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                if (reduce) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else (fadeIn(tween(160, 60)) + scaleIn(spring(0.78f, 260f), initialScale = 0.82f)) togetherWith
                    (fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.9f))
            },
            modifier = Modifier.animateContentSize(spring(0.8f, 260f)),
            label = "captureIsland"
        ) { ph ->
            val shell = Modifier.widthIn(max = 440.dp)
            when (ph) {
                CaptureIslandCenter.Phase.PILL -> {
                    val state = if (C.lowConfidence(d)) IslandState.LowConfidence
                    else IslandState.Detected(C.kindOf(d), (if (d.isExpense) "-" else "+") + Money.idr(d.amount))
                    IslandPill(state, shell.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { C.phase = CaptureIslandCenter.Phase.EXPANDED })
                }

                CaptureIslandCenter.Phase.EXPANDED -> {
                    val cats = remember(d.isExpense) { CATEGORIES.filter { it.income == !d.isExpense }.map { it.id to it.name } }
                    val cat = C.categoryId?.let { categoryOf(it) }
                    IslandExpandedPrompt(
                        IslandPrompt(
                            sourceLabel = d.sourceLabel,
                            merchant = d.note.ifBlank { d.sourceLabel },
                            amount = Money.idr(d.amount).replace("Rp ", "Rp"),
                            isExpense = d.isExpense,
                            categoryName = cat?.name ?: tr("Pilih kategori"),
                            categoryIcon = Icons.Rounded.Sell,
                            timeLabel = C.timeLabel(o.at),
                            quote = o.quote,
                            hint = if (cat != null && d.note.isNotBlank()) tr("Kategori ditebak dari nama penerima, bisa diubah") else null
                        ),
                        categories = cats,
                        onPickCategory = { C.categoryId = it },
                        onIgnore = { C.advance() },
                        onAdd = {
                            scope.launch {
                                val r = C.quickAdd?.invoke(o, C.categoryId)
                                if (r == null) { C.onOpenForm?.invoke(o); C.advance() }
                                else { C.confirmed = r; C.phase = CaptureIslandCenter.Phase.CONFIRMED }
                            }
                        },
                        modifier = shell
                    )
                }

                CaptureIslandCenter.Phase.CONFIRMED -> {
                    val r = C.confirmed
                    if (r != null) IslandConfirmedUndo(
                        IslandConfirmed(r.categoryName, Money.idr(d.amount), r.budgetPercent),
                        onUndo = {
                            C.onUndo?.invoke(r.txId)
                            GooseyCenter.toast(tr("Pencatatan diurungkan"))
                            C.advance()
                        },
                        modifier = shell
                    )
                }

                CaptureIslandCenter.Phase.ADDED -> IslandPill(IslandState.Added, shell)

                CaptureIslandCenter.Phase.REVIEW -> IslandPill(
                    IslandState.ReviewLater(C.reviewCount),
                    shell.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { C.openNextFromQueue() }
                )
            }
        }
    }
}
