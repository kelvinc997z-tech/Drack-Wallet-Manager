package com.example.moneymanager

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class LiquidParticle(
    val angle: Double,
    val speed: Float,
    val radius: Float,
    val useAccent: Boolean
)

private fun seg(p: Float, start: Float, end: Float): Float =
    ((p - start) / (end - start)).coerceIn(0f, 1f)

private fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t) * (1f - t)
private fun easeInOut(t: Float): Float = if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).let { it * it * it } / 2f

/**
 * Efek "Liquid Delete" untuk menghapus transaksi.
 *
 * Fase (total ±800 ms):
 * 1. Jelly    : baris bergoyang (stretch horizontal, squash vertikal).
 * 2. Flood    : cairan coral naik dari bawah dengan permukaan bergelombang, menutupi baris.
 * 3. Gather   : cairan mengerut menjadi pil lalu satu tetesan bulat di tengah.
 * 4. Splash   : tetesan pecah, percikan jatuh dengan gravitasi.
 * 5. Collapse : tinggi baris menyusut ke 0 sehingga daftar di bawahnya naik mulus.
 * Setelah selesai barulah [onDeleted] dipanggil (logika hapus tidak berubah).
 *
 * Catatan: pemanggil wajib membungkus baris dengan `key(id)` di dalam daftar,
 * agar state animasi tidak berpindah ke baris lain setelah item terhapus.
 */
/** true = efek cairan lama (jelly, banjir, percikan); false = geser-memudar yang tenang. */
const val LIQUID_DELETE = false

@Composable
fun LiquidDeleteContainer(
    isDeleting: Boolean,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    liquidColor: Color = Coral,
    accentColor: Color = BankBlue,
    content: @Composable () -> Unit
) {
    val reduceMotion = rememberReduceMotion()
    val latestOnDeleted by rememberUpdatedState(onDeleted)
    val progress = remember { Animatable(0f) }
    val collapse = remember { Animatable(1f) }

    val particles = remember {
        val rnd = Random(20240611)
        List(18) {
            LiquidParticle(
                angle = -PI / 2 + (rnd.nextDouble() - 0.5) * PI * 1.5,
                speed = rnd.nextFloat() * 0.9f + 0.5f,
                radius = rnd.nextFloat() * 3.5f + 2.5f,
                useAccent = it % 4 == 0
            )
        }
    }

    LaunchedEffect(isDeleting) {
        if (!isDeleting) {
            progress.snapTo(0f)
            collapse.snapTo(1f)
            return@LaunchedEffect
        }
        if (reduceMotion) {
            latestOnDeleted()
            return@LaunchedEffect
        }
        if (!LIQUID_DELETE) {
            // Gaya perbankan: baris bergeser sedikit ke kiri sambil memudar, lalu daftar menutup celahnya
            progress.animateTo(1f, tween(durationMillis = (160 * AppPrefs.animScale).toInt().coerceAtLeast(1), easing = EaseOutEntrance))
            collapse.animateTo(0f, tween(durationMillis = (200 * AppPrefs.animScale).toInt().coerceAtLeast(1), easing = EaseInOutMove))
            latestOnDeleted()
            return@LaunchedEffect
        }
        progress.animateTo(1f, tween(durationMillis = 640, easing = LinearEasing))
        collapse.animateTo(0f, tween(durationMillis = 200, easing = EaseInOutMove))
        latestOnDeleted()
    }

    val p = progress.value
    val jelly = seg(p, 0f, 0.22f)
    val flood = easeOut(seg(p, 0.08f, 0.42f))
    val gather = easeInOut(seg(p, 0.42f, 0.72f))
    val splash = easeOut(seg(p, 0.70f, 1f))
    val wobble = sin(jelly * PI * 2).toFloat()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val h = (placeable.height * collapse.value).roundToInt()
                layout(placeable.width, h) { placeable.place(0, 0) }
            }
            .then(if (collapse.value < 1f) Modifier.clipToBounds() else Modifier)
            .testTag("liquid_delete_container")
    ) {
        // Konten asli: bergoyang lalu larut ke dalam cairan
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (p > 0f && !LIQUID_DELETE) {
                        alpha = 1f - p
                        translationX = -24.dp.toPx() * p
                    } else if (p > 0f) {
                        scaleX = 1f + 0.035f * wobble - 0.08f * gather
                        scaleY = 1f - 0.08f * wobble - 0.25f * gather
                        alpha = 1f - seg(p, 0.30f, 0.55f)
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                }
        ) {
            content()
        }

        if (p > 0f && LIQUID_DELETE) {
            Canvas(Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f

                // Fase 2 & 3: genangan cairan
                if (splash <= 0f || gather < 1f) {
                    val dropR = min(h, w) * 0.22f
                    val bodyW = w + (dropR * 2f - w) * gather
                    val bodyH = h + (dropR * 2f - h) * gather
                    val left = cx - bodyW / 2f
                    val corner = 14f + (bodyH / 2f - 14f) * gather

                    if (gather <= 0f) {
                        // Banjir naik dengan permukaan gelombang
                        val level = h * (1f - flood)
                        val amp = 5f * (1f - flood * 0.6f)
                        val path = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, level)
                            var x = 0f
                            while (x <= w) {
                                val y = level + sin((x / w) * 3f * PI + p * 18f).toFloat() * amp
                                lineTo(x, y.coerceIn(0f, h))
                                x += 8f
                            }
                            lineTo(w, h)
                            close()
                        }
                        drawPath(path, color = liquidColor.copy(alpha = 0.30f + 0.55f * flood))
                    } else {
                        drawRoundRect(
                            color = liquidColor.copy(alpha = 0.85f),
                            topLeft = Offset(left, cy - bodyH / 2f),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(corner, corner)
                        )
                        // Kilau kecil di tetesan
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f * gather),
                            radius = dropR * 0.28f,
                            center = Offset(cx - dropR * 0.35f, cy - dropR * 0.35f)
                        )
                    }
                }

                // Fase 4: tetesan pecah + percikan bergravitasi
                if (splash > 0f) {
                    val dropR = min(h, w) * 0.22f
                    drawCircle(
                        color = liquidColor.copy(alpha = 0.85f * (1f - splash)),
                        radius = dropR * (1f - splash),
                        center = Offset(cx, cy)
                    )
                    val reach = h * 1.1f
                    particles.forEach { pt ->
                        val d = reach * pt.speed * splash
                        val gravity = h * 0.9f * splash * splash
                        val px = cx + cos(pt.angle).toFloat() * d * 1.8f
                        val py = cy + sin(pt.angle).toFloat() * d + gravity
                        drawCircle(
                            color = (if (pt.useAccent) accentColor else liquidColor).copy(alpha = (1f - splash).coerceIn(0f, 1f)),
                            radius = pt.radius * (1f - splash * 0.5f),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }
    }
}
