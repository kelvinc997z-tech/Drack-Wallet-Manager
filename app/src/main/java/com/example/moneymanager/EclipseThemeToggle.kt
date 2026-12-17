package com.example.moneymanager

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** Lama satu perpindahan penuh, kiri ke kanan. Tema berganti di tengahnya, saat gerhana total. */
internal const val ECLIPSE_MILLIS = 1200

/**
 * Saklar terang/gelap berbentuk pil kaca. Knob kaca bergeser kiri-kanan, ikon di dalamnya berubah lewat
 * gerhana: sinar matahari masuk ke pusat, cakram gelap menutup, cincin korona emas di tengah, lalu menjadi
 * bulan sabit putih. Arah sebaliknya persis kebalikannya. Tema diganti di titik tengah supaya pergantian
 * warna layar jatuh tepat saat gerhana total.
 */
@Composable
fun EclipseThemeToggle(
    isDark: Boolean = LocalIsDark.current,
    onToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    height: Dp = 34.dp
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()
    val latestOnToggle by rememberUpdatedState(onToggle)
    // 0 = terang (knob kiri, matahari), 1 = gelap (knob kanan, bulan)
    val p = remember { Animatable(if (isDark) 1f else 0f) }
    var running by remember { mutableStateOf(false) }
    val view = androidx.compose.ui.platform.LocalView.current
    var center by remember { mutableStateOf(Offset.Zero) }

    // Tema diubah dari tempat lain: ikuti tanpa animasi
    LaunchedEffect(isDark) { if (!running) p.snapTo(if (isDark) 1f else 0f) }

    fun toggle() {
        if (running) return
        val target = !ThemeState.isDark
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (reduceMotion) {
            ThemeState.toggle(context, target); latestOnToggle(target)
            scope.launch { p.snapTo(if (target) 1f else 0f) }
            return
        }
        running = true
        // Layar lama dipotret dulu, lalu tema berganti seketika di bawahnya dan terbuka melingkar dari tombol ini
        ThemeFade.run(view, center) { ThemeState.toggle(context, target); latestOnToggle(target) }
        scope.launch {
            p.animateTo(if (target) 1f else 0f, tween(ECLIPSE_MILLIS, easing = FastOutSlowInEasing))
            running = false
        }
    }

    Box(
        modifier
            .size(height * 2.3f, height)
            .onGloballyPositioned { c -> center = c.positionInWindow() + Offset(c.size.width / 2f, c.size.height / 2f) }
            .pointerInput(Unit) { detectTapGestures { toggle() } }
            // Geser: knob mengikuti jari; dilepas melewati tengah = pindah mode, kalau tidak kembali
            .pointerInput(Unit) {
                var dragging = false
                fun settle() {
                    if (!dragging) return
                    dragging = false
                    val target = p.value > 0.5f
                    if (target != ThemeState.isDark) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        ThemeState.toggle(context, target); latestOnToggle(target)
                    }
                    scope.launch { p.animateTo(if (target) 1f else 0f, tween(if (reduceMotion) 0 else 220)) }
                }
                detectHorizontalDragGestures(
                    onDragStart = { if (!running) dragging = true },
                    onDragEnd = { settle() },
                    onDragCancel = { settle() },
                    onHorizontalDrag = { change, dx ->
                        if (dragging) {
                            change.consume()
                            val travel = size.width * 0.45f
                            scope.launch { p.snapTo((p.value + dx / travel).coerceIn(0f, 1f)) }
                        }
                    }
                )
            }
            .semantics {
                role = Role.Switch
                contentDescription = if (isDark) tr("Ganti ke mode terang") else tr("Ganti ke mode gelap")
                stateDescription = if (isDark) tr("Mode gelap") else tr("Mode terang")
            }
            .testTag("theme_toggle")
    ) {
        EclipseToggleCanvas(p.value, Modifier.size(height * 2.3f, height))
    }
}

/** Gambar saklar pada posisi [p] (0 terang, 1 gelap). Dipisah supaya setiap fase bisa ditangkap di tes. */
@Composable
fun EclipseToggleCanvas(p: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawEclipseToggle(p.coerceIn(0f, 1f)) }
}

private fun smooth(a: Float, b: Float, x: Float): Float {
    val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// Tema bawaan (Embun): korona embun dan nada sage; tema kustom: nada hangat lama
private val fresh: Boolean get() = ThemeState.theme == null
private val GOLD: Color get() = if (fresh) Fresh.StatusYellow else Color(0xFFF2C46B)
private val MOON: Color get() = if (fresh) Fresh.DarkInk else Color(0xFFF7F3EE)
private fun tone(cool: Long, warm: Long) = Color(if (fresh) cool else warm)

internal fun DrawScope.drawEclipseToggle(p: Float) {
    val w = size.width; val h = size.height
    val r = h / 2f
    // Pil luar: kaca hangat (krem di terang, coklat sangat gelap di gelap)
    val track = lerp(tone(0xFFE1E6DF, 0xFFE9DFD0).copy(alpha = 0.72f), tone(0xFF1A1F1C, 0xFF1C1714).copy(alpha = 0.82f), p)
    val rim = lerp(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.16f), p)
    drawRoundRect(track, cornerRadius = CornerRadius(r))
    drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = lerpF(0.35f, 0.06f, p)), Color.Transparent), 0f, h * 0.6f), cornerRadius = CornerRadius(r))
    drawRoundRect(rim, cornerRadius = CornerRadius(r), style = Stroke(width = 1.dp.toPx()))

    // Ikon garis di sisi kosong: bulan di kanan saat terang, matahari di kiri saat gelap. Hilang di tengah.
    val side = lerp(tone(0xFF5E6B62, 0xFF8A7B6C), tone(0xFF8C948E, 0xFF9A8E85), p)
    val iconR = h * 0.2f
    val moonA = 1f - smooth(0f, 0.18f, p)
    val sunA = smooth(0.82f, 1f, p)
    if (moonA > 0f) drawOutlineMoon(Offset(w - h * 0.62f, r), iconR, side.copy(alpha = side.alpha * moonA))
    if (sunA > 0f) drawOutlineSun(Offset(h * 0.62f, r), iconR * 0.72f, side.copy(alpha = side.alpha * sunA))

    // Knob kaca: lebih lebar dari tinggi, ~55% lebar pil
    val pad = 3.dp.toPx()
    val kw = w * 0.55f; val kh = h - pad * 2
    val kx = pad + (w - kw - pad * 2) * p
    val ky = pad
    val kr = CornerRadius(kh / 2f)
    // Bayangan lembut
    for (i in 1..4) drawRoundRect(Color.Black.copy(alpha = 0.045f * (5 - i) * lerpF(0.7f, 1.3f, p)), Offset(kx - i * 0.6f, ky + i * 0.9f), Size(kw + i * 1.2f, kh + i * 0.6f), CornerRadius(kh / 2f + i))
    val kTop = lerp(tone(0xFFFFFFFF, 0xFFFCF8F2), tone(0xFF2C322E, 0xFF3B332D), p)
    val kBot = lerp(tone(0xFFE3E7E1, 0xFFEBE0D0), tone(0xFF1A1E1C, 0xFF221C18), p)
    drawRoundRect(Brush.verticalGradient(listOf(kTop, kBot), ky, ky + kh), Offset(kx, ky), Size(kw, kh), kr)
    // Kilau dalam: garis terang di tepi atas seperti lensa kaca
    drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = lerpF(0.9f, 0.28f, p)), Color.Transparent), ky, ky + kh * 0.55f),
        Offset(kx + kw * 0.08f, ky + 1.2f), Size(kw * 0.84f, kh * 0.42f), CornerRadius(kh * 0.25f))
    drawRoundRect(Color.White.copy(alpha = lerpF(0.7f, 0.12f, p)), Offset(kx, ky), Size(kw, kh), kr, style = Stroke(width = 0.8.dp.toPx()))

    // Ikon gerhana di tengah knob
    drawEclipseIcon(Offset(kx + kw / 2f, ky + kh / 2f), kh * 0.2f, p)
}

private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * r0 = jari-jari inti matahari.
 * 0.00-0.20  sinar memendek masuk ke pusat
 * 0.18-0.50  cakram gelap datang dari kanan dan menutup (gerhana sebagian, lalu total)
 * 0.42-0.58  cincin korona emas paling terang di 0.5
 * 0.50-0.88  cakram bergeser ke kiri-atas: sisa cahaya jadi sabit emas tipis yang menebal
 * 0.65-1.00  sabit menjadi putih penuh, cakram penutup memudar
 */
private fun DrawScope.drawEclipseIcon(c: Offset, r0: Float, p: Float) {
    val ink = tone(0xFF2A302C, 0xFF3A3029)
    // Sinar
    val ray = 1f - smooth(0f, 0.2f, p)
    if (ray > 0f) {
        val inner = r0 * 1.4f; val len = r0 * 0.5f * ray
        for (i in 0 until 8) {
            val a = (i * PI / 4).toFloat()
            val d = Offset(cos(a), sin(a))
            drawLine(ink.copy(alpha = ray.coerceAtLeast(0.15f)), c + d * inner, c + d * (inner + len), strokeWidth = r0 * 0.26f, cap = StrokeCap.Round)
        }
    }
    // Cakram yang menyala: tinta gelap (matahari ikon) -> emas (gerhana) -> putih (bulan); sedikit membesar jadi bulan
    val lit = when {
        p < 0.3f -> ink
        p < 0.5f -> lerp(ink, GOLD, smooth(0.3f, 0.5f, p))
        else -> lerp(GOLD, MOON, smooth(0.62f, 0.95f, p))
    }
    val discR = r0 * lerpF(1f, 1.32f, smooth(0.55f, 1f, p))
    // Posisi cakram penutup relatif pusat
    val occ = if (p <= 0.5f) {
        val t = smooth(0.18f, 0.5f, p)
        Offset(lerpF(r0 * 2.4f, 0f, t), 0f)
    } else {
        val t = smooth(0.5f, 0.9f, p)
        Offset(lerpF(0f, -discR * 0.52f, t), lerpF(0f, -discR * 0.34f, t))
    }
    val occR = if (p <= 0.5f) r0 * 1.04f else lerpF(r0 * 1.04f, discR * 0.92f, smooth(0.5f, 0.9f, p))

    // Korona: cincin emas tipis + cahaya, puncak tepat di gerhana total
    val corona = exp(-((p - 0.5f) / 0.07f).let { it * it })
    if (corona > 0.01f) {
        drawCircle(Brush.radialGradient(listOf(GOLD.copy(alpha = 0.55f * corona), Color.Transparent), c, r0 * 2.2f), r0 * 2.2f, c)
        drawCircle(GOLD.copy(alpha = corona), r0 * 1.12f, c, style = Stroke(width = r0 * 0.16f))
    }

    // Bagian cakram yang tidak tertutup
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, discR)) }
    val cover = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + occ, occR)) }
    val visible = Path().apply { op(disc, cover, PathOperation.Difference) }
    drawPath(visible, lit)

    // Cakram penutup terlihat gelap hanya selama gerhana; di awal dan akhir tak terlihat (sabit terpotong bersih)
    val occA = smooth(0.18f, 0.32f, p) * (1f - smooth(0.6f, 0.86f, p))
    if (occA > 0f) {
        val inter = Path().apply { op(cover, disc, PathOperation.Intersect) }
        drawPath(inter, tone(0xFF0D100F, 0xFF14100D).copy(alpha = occA))
    }
}

private fun DrawScope.drawOutlineMoon(c: Offset, r: Float, color: Color) {
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    val cut = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + Offset(-r * 0.52f, -r * 0.34f), r * 0.92f)) }
    val moon = Path().apply { op(disc, cut, PathOperation.Difference) }
    drawPath(moon, color, style = Stroke(width = 1.3.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

private fun DrawScope.drawOutlineSun(c: Offset, r: Float, color: Color) {
    val sw = 1.3.dp.toPx()
    drawCircle(color, r, c, style = Stroke(width = sw))
    for (i in 0 until 8) {
        val a = (i * PI / 4).toFloat(); val d = Offset(cos(a), sin(a))
        drawLine(color, c + d * (r * 1.55f), c + d * (r * 2.1f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}
