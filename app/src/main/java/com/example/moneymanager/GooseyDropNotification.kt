package com.example.moneymanager

import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

private val gooseyIdSeq = AtomicLong(System.currentTimeMillis())

data class GooseyNotification(
    /** Unik per notifikasi (counter atomik, aman untuk notifikasi beruntun dalam 1 ms yang sama). */
    val id: Long = gooseyIdSeq.incrementAndGet(),
    val title: String = "Pemberitahuan",
    val message: String,
    val iconEmoji: String = "✨",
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
 * satu per satu dengan efek Island Morph oleh [GooseyDropHost].
 * (Nama `Goosey*` dipertahankan agar seluruh pemanggil lama tidak perlu diubah.)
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
    fun toast(message: String, title: String = tr("DRACK Wallet")) {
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
        IslandMorphNotification(
            notification = n,
            onDismiss = { GooseyCenter.dismissed(n.id) },
            modifier = modifier
        )
    }
}

/**
 * Efek "Island Morph" (gaya Dynamic Island).
 *
 * 1. Kapsul hitam kecil muncul di bawah status bar (skala 0.6 → 1).
 * 2. Kapsul mengembang dengan pegas — lebar & tinggi bertambah, sudut melunak —
 *    menjadi kartu notifikasi; isi kartu baru memudar masuk saat bentuknya hampir penuh.
 * 3. Saat ditutup (otomatis, ketuk, atau usap ke atas) prosesnya berbalik:
 *    kartu menyusut kembali menjadi kapsul lalu menghilang.
 *
 * Isi kartu diukur pada lebar penuhnya sejak awal, jadi teks tidak "melompat" (reflow)
 * selama bentuknya berubah — bagian yang belum muat cukup terpotong oleh bentuk kapsul.
 * Kapsul selalu hitam (seperti Dynamic Island), baik di mode malam maupun siang.
 */
@Composable
fun IslandMorphNotification(
    notification: GooseyNotification?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (notification == null) return

    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val appear = remember { Animatable(0f) }   // 0 = tak terlihat, 1 = kapsul tampil
    val expand = remember { Animatable(0f) }   // 0 = kapsul, 1 = kartu penuh
    val dragY = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }

    fun close() {
        if (closing) return
        closing = true
        scope.launch {
            if (reduceMotion) {
                appear.snapTo(0f)
            } else {
                expand.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 320f))
                appear.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
            }
            latestOnDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            appear.snapTo(1f)
            expand.snapTo(1f)
        } else {
            launch { appear.animateTo(1f, tween(180, easing = EaseOutEntrance)) }
            delay(120)
            expand.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 220f))
        }
        delay(notification.durationMillis)
        close()
    }

    val accent = notification.accentColor
    val collapsedW = 118.dp
    val collapsedH = 34.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp, start = 14.dp, end = 14.dp)
            .testTag("island_morph_host"),
        contentAlignment = Alignment.TopCenter
    ) {
        val fullW = min(maxWidth, 440.dp)
        val e = expand.value.coerceIn(0f, 1.08f)
        val corner = (17f + 7f * e.coerceIn(0f, 1f)).dp
        val shape = RoundedCornerShape(corner)
        val scale = 0.6f + 0.4f * appear.value

        Box(
            modifier = Modifier
                .offset { IntOffset(0, dragY.value.roundToInt()) }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = appear.value
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .shadow(14.dp * e.coerceIn(0f, 1f), shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(Color.Black)
                .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
                .layout { measurable, _ ->
                    // Ukur isi pada lebar penuh agar teks tidak reflow selama morph
                    val fullPx = fullW.roundToPx()
                    val placeable = measurable.measure(Constraints.fixedWidth(fullPx))
                    val w = (collapsedW.toPx() + (fullPx - collapsedW.toPx()) * e).roundToInt().coerceAtLeast(1)
                    val h = (collapsedH.toPx() + (placeable.height - collapsedH.toPx()) * e).roundToInt().coerceAtLeast(1)
                    layout(w, h) {
                        placeable.place((w - placeable.width) / 2, (h - placeable.height) / 2)
                    }
                }
                .pointerInput(notification.id) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            scope.launch { dragY.snapTo((dragY.value + amount).coerceIn(-300f, 16f)) }
                        },
                        onDragEnd = {
                            if (dragY.value < -40f) close()
                            else scope.launch { dragY.animateTo(0f, spring(dampingRatio = 0.7f)) }
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { close() }
                .testTag("goosey_drop_notification")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = ((expand.value - 0.6f) / 0.4f).coerceIn(0f, 1f) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon(notification.iconEmoji, tint = accent, size = 18.dp)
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
                        color = Color.White,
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .clickable {
                                action()
                                close()
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("btn_goosey_action"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = notification.actionLabel,
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
