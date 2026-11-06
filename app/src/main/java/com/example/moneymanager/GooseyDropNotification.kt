package com.example.moneymanager

import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max
import kotlin.math.roundToInt

private val gooseyIdSeq = AtomicLong(System.currentTimeMillis())

data class GooseyNotification(
    /** Unik per notifikasi (counter atomik, aman untuk notifikasi beruntun dalam 1 ms yang sama). */
    val id: Long = gooseyIdSeq.incrementAndGet(),
    val title: String = "Pemberitahuan",
    val message: String,
    val iconEmoji: String = "💧",
    val accentColor: Color = Sky,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    /** Lama tampil sebelum otomatis terserap kembali. Notifikasi dengan aksi diberi waktu lebih lama. */
    val durationMillis: Long = if (actionLabel != null) 6000L else 3800L
)

/**
 * Pusat notifikasi in-app tunggal.
 *
 * SEMUA notifikasi aplikasi (pesan ViewModel, hasil hapus transaksi, pengingat pembayaran,
 * pesan validasi yang sebelumnya memakai Toast/Snackbar) dialirkan ke sini lalu ditampilkan
 * satu per satu dengan efek Goosey Drop oleh [GooseyDropHost].
 *
 * Aman dipanggil dari thread mana pun (BroadcastReceiver, callback Firebase, coroutine IO).
 */
object GooseyCenter {
    private const val MAX_QUEUE = 4
    private const val DEDUPE_WINDOW_MS = 1500L

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val queue = ArrayDeque<GooseyNotification>()
    private var lastMessage: String? = null
    private var lastMessageAt = 0L

    /** Notifikasi yang sedang tampil. */
    var current by mutableStateOf<GooseyNotification?>(null)
        private set

    /** true selama UI aplikasi tampil di layar (di-set oleh [GooseyDropHost]). */
    @Volatile
    var isForeground: Boolean = false
        internal set

    fun show(notification: GooseyNotification) {
        if (Looper.myLooper() == Looper.getMainLooper()) enqueue(notification)
        else mainHandler.post { enqueue(notification) }
    }

    /** Pengganti Toast: ikon & warna dipilih otomatis dari isi pesan. */
    fun toast(message: String, title: String = "DRACK Wallet") {
        val (emoji, accent) = styleFor(message)
        show(GooseyNotification(title = title, message = message, iconEmoji = emoji, accentColor = accent))
    }

    /** Dipanggil oleh host saat notifikasi selesai terserap. */
    fun dismissed(id: Long) {
        if (current?.id == id) current = queue.removeFirstOrNull()
    }

    private fun enqueue(n: GooseyNotification) {
        val now = System.currentTimeMillis()
        // Hindari tetesan ganda untuk pesan identik yang datang beruntun (mis. klik ganda).
        if (n.message == lastMessage && now - lastMessageAt < DEDUPE_WINDOW_MS) return
        lastMessage = n.message
        lastMessageAt = now

        if (current == null) {
            current = n
        } else {
            if (queue.size >= MAX_QUEUE) queue.removeFirst()
            queue.addLast(n)
        }
    }

    internal fun styleFor(message: String): Pair<String, Color> {
        val m = message.lowercase()
        return when {
            listOf("⏰", "pengingat", "jatuh tempo", "tagihan").any { it in m } -> "⏰" to Amber
            listOf("gagal", "harap", "mohon", "lengkapi", "tidak valid", "tidak didukung", "tidak tersedia", "tidak ada", "salah", "error", "izin").any { it in m } -> "⚠️" to Coral
            listOf("berhasil", "tersimpan", "disalin", "selamat", "dibuat", "lunas", "terhubung", "ditempel", "diberikan", "terbuka", "ditambahkan", "dijadwalkan").any { it in m } -> "✅" to Mint
            else -> "✨" to Sky
        }
    }
}

/**
 * Host yang dipasang sekali di root aplikasi (di atas semua layar).
 * Setiap notifikasi diberi `key(id)` sehingga punya state animasi sendiri —
 * dismiss notifikasi lama tidak akan pernah menghapus notifikasi baru.
 */
@Composable
fun GooseyDropHost(modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> GooseyCenter.isForeground = true
                Lifecycle.Event.ON_PAUSE -> GooseyCenter.isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        GooseyCenter.isForeground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            GooseyCenter.isForeground = false
        }
    }

    val n = GooseyCenter.current ?: return
    key(n.id) {
        GooseyDropNotification(
            notification = n,
            onDismiss = { GooseyCenter.dismissed(n.id) },
            modifier = modifier
        )
    }
}

/**
 * Efek "Goosey Drop".
 *
 * 1. Tetesan cairan muncul dari tepi atas layar (anchor), lalu kartu notifikasi jatuh
 *    sambil tetap terhubung lewat "leher" cairan yang meregang (bentuk metaball).
 * 2. Saat mendarat, kartu memipih (squash) lalu memantul kembali secara elastis,
 *    sementara leher cairan menipis dan putus — sisa tetesannya terserap ke atas.
 * 3. Saat ditutup (otomatis, ketuk, atau usap ke atas) prosesnya berbalik:
 *    leher terbentuk lagi dan kartu terserap kembali ke tepi atas.
 */
@Composable
fun GooseyDropNotification(
    notification: GooseyNotification?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (notification == null) return

    val isDark = LocalIsDark.current
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    // 0 = tersembunyi di atas, 1 = mendarat
    val drop = remember { Animatable(0f) }
    // 1 = leher cairan utuh, 0 = putus/terserap
    val neck = remember { Animatable(1f) }
    val squashX = remember { Animatable(1f) }
    val squashY = remember { Animatable(1f) }
    val dragY = remember { Animatable(0f) }
    var dismissing by remember { mutableStateOf(false) }
    var cardHeightPx by remember { mutableIntStateOf(with(density) { 72.dp.roundToPx() }) }

    val gapPx = with(density) { 14.dp.toPx() }

    fun absorb() {
        if (dismissing) return
        dismissing = true
        scope.launch {
            if (reduceMotion) {
                drop.snapTo(0f)
            } else {
                launch { neck.animateTo(1f, tween(140)) }
                squashX.animateTo(0.9f, tween(110))
                launch { squashX.animateTo(0.7f, tween(220, easing = FastOutSlowInEasing)) }
                launch { squashY.animateTo(1.12f, tween(160)) }
                drop.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            }
            latestOnDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            drop.snapTo(1f)
            neck.snapTo(0f)
        } else {
            squashX.snapTo(0.74f)
            squashY.snapTo(1.18f)
            // Jatuh dengan sedikit overshoot (gravitasi + elastis)
            launch {
                drop.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 260f))
            }
            delay(230)
            // Mendarat: pipih lalu memantul
            launch {
                squashX.animateTo(1.07f, tween(110))
                squashX.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                squashY.animateTo(0.9f, tween(110))
                squashY.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
            }
            // Leher cairan menipis lalu putus
            neck.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }
        delay(notification.durationMillis)
        absorb()
    }

    val bg = if (isDark) Color(0xFF0E1A2E) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val accent = notification.accentColor

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp)
            .testTag("goosey_drop_host"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Jalur jatuh: dari atas (−tinggi kartu) sampai posisi istirahat (gapPx)
        val restY = gapPx
        val hiddenY = -(cardHeightPx + gapPx)
        val cardY = hiddenY + (restY - hiddenY) * drop.value + dragY.value.coerceAtMost(0f)

        // Lapisan cairan: anchor di tepi atas + leher metaball menuju kartu
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val n = neck.value
            val visible = drop.value.coerceIn(0f, 1f)
            if (n <= 0.01f || visible <= 0.01f) return@Canvas

            val anchorW = 96.dp.toPx() * (0.55f + 0.45f * n)
            val anchorH = 12.dp.toPx() * n
            val cardTop = cardY.coerceAtLeast(0f)

            // Anchor (tetesan sumber di tepi atas)
            drawRoundRect(
                color = bg,
                topLeft = Offset(cx - anchorW / 2f, -anchorH),
                size = Size(anchorW, anchorH * 2f),
                cornerRadius = CornerRadius(anchorH, anchorH)
            )

            // Leher: dua sisi cekung (bezier) yang menyempit ke "pinggang"
            if (cardTop > 1f) {
                val topHalf = anchorW * 0.36f
                val bottomHalf = 64.dp.toPx() * (0.5f + 0.5f * n)
                val waist = max(2.dp.toPx(), 22.dp.toPx() * n * n)
                val midY = cardTop * 0.5f
                val path = Path().apply {
                    moveTo(cx - topHalf, 0f)
                    cubicTo(cx - topHalf, midY * 0.6f, cx - waist, midY * 0.8f, cx - waist, midY)
                    cubicTo(cx - waist, midY * 1.25f, cx - bottomHalf, cardTop * 0.85f, cx - bottomHalf, cardTop + 2f)
                    lineTo(cx + bottomHalf, cardTop + 2f)
                    cubicTo(cx + bottomHalf, cardTop * 0.85f, cx + waist, midY * 1.25f, cx + waist, midY)
                    cubicTo(cx + waist, midY * 0.8f, cx + topHalf, midY * 0.6f, cx + topHalf, 0f)
                    close()
                }
                drawPath(path, color = bg)
                // Garis aksen tipis mengikuti cairan agar menyatu dengan border kartu
                drawPath(path, color = accent.copy(alpha = 0.10f * n))
            }
        }

        // Kartu notifikasi (badan tetesan)
        Box(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .onSizeChanged { cardHeightPx = it.height }
                .offset { androidx.compose.ui.unit.IntOffset(0, cardY.roundToInt()) }
                .graphicsLayer {
                    scaleX = squashX.value
                    scaleY = squashY.value
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    alpha = (drop.value * 1.6f).coerceIn(0f, 1f)
                }
                .pointerInput(notification.id) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            scope.launch { dragY.snapTo((dragY.value + amount).coerceIn(-400f, 24f)) }
                        },
                        onDragEnd = {
                            if (dragY.value < -48f) absorb()
                            else scope.launch { dragY.animateTo(0f, spring(dampingRatio = 0.5f)) }
                        }
                    )
                }
                .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = accent.copy(alpha = 0.25f), spotColor = accent.copy(alpha = if (isDark) 0.5f else 0.3f))
                .clip(RoundedCornerShape(24.dp))
                .background(bg)
                .border(1.dp, accent.copy(alpha = if (isDark) 0.45f else 0.35f), RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { absorb() }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("goosey_drop_notification")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (isDark) 0.20f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(notification.iconEmoji, fontSize = 17.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = notification.title,
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = notification.message,
                        color = textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val action = notification.onAction
                if (notification.actionLabel != null && action != null) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = if (isDark) 0.22f else 0.14f))
                            .clickable {
                                action()
                                absorb()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("btn_goosey_action"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = notification.actionLabel,
                            color = if (isDark) accent else Color(0xFF0F172A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
