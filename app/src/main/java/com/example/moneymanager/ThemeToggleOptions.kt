package com.example.moneymanager

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Calon pengganti saklar terang/gelap (EclipseThemeToggle). Belum dipasang di layar mana pun; Kelvin memilih dulu.
 * Ketiganya mengikuti tema: kaca di tema Liquid Glass (dan tema bawaan dengan Efek kaca), polos dengan warna tema
 * di tema lain. Posisi animasi dibaca di fase gambar, jadi pergantian tidak membangun ulang layar.
 */

/** Pakai gaya kaca: tema kaca penuh, atau tema bawaan dengan Efek kaca nyala. */
internal fun toggleUsesGlass(): Boolean = isFullGlassTheme() || (ThemeState.theme == null && AppPrefs.glassFx)

private fun toggleAccent(dark: Boolean): Color = ThemeState.theme?.accent ?: if (dark) Fresh.DarkAccent else Fresh.LightAccent

private fun onColor(c: Color): Color = if (c.luminance() > 0.55f) Color(0xFF14181F) else Color.White

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

@Composable
private fun rememberModeProgress(isDark: Boolean): State<Float> {
    val reduce = rememberReduceMotion()
    return animateFloatAsState(
        if (isDark) 1f else 0f,
        if (reduce) spring(stiffness = Spring.StiffnessHigh, dampingRatio = 1f) else spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "mode"
    )
}

@Composable
private fun Modifier.modeToggleClick(isDark: Boolean, onToggle: (Boolean) -> Unit): Modifier {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val latest by rememberUpdatedState(onToggle)
    return this
        .clickable(remember { MutableInteractionSource() }, indication = null) {
            val target = !ThemeState.isDark
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            ThemeState.toggle(context, target)
            latest(target)
        }
        .semantics {
            role = Role.Switch
            contentDescription = if (isDark) tr("Ganti ke mode terang") else tr("Ganti ke mode gelap")
            stateDescription = if (isDark) tr("Mode gelap") else tr("Mode terang")
        }
        .testTag("theme_toggle")
}

/** Matahari garis: lingkaran dan 8 sinar pendek. [t] 0..1 memendekkan sinar (untuk peralihan). */
internal fun DrawScope.lineSun(c: Offset, r: Float, color: Color, stroke: Float, rays: Float = 1f) {
    drawCircle(color, r, c, style = Stroke(stroke))
    if (rays <= 0f) return
    for (i in 0 until 8) {
        val a = (i * PI / 4).toFloat(); val d = Offset(cos(a), sin(a))
        drawLine(color.copy(alpha = color.alpha * rays), c + d * (r * 1.6f), c + d * (r * (1.6f + 0.55f * rays)), stroke, StrokeCap.Round)
    }
}

/** Bulan sabit garis. */
internal fun DrawScope.lineMoon(c: Offset, r: Float, color: Color, stroke: Float, fill: Boolean = false) {
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    val cut = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + Offset(r * 0.55f, -r * 0.42f), r * 0.86f)) }
    val moon = Path().apply { op(disc, cut, PathOperation.Difference) }
    if (fill) drawPath(moon, color) else drawPath(moon, color, style = Stroke(stroke, join = StrokeJoin.Round))
}

/** Lapisan kaca kecil (sama dengan tombol lonceng di sebelahnya) atau isian polos warna tema. */
@Composable
private fun Modifier.toggleSurface(shape: androidx.compose.ui.graphics.Shape, glass: Boolean, dark: Boolean): Modifier =
    if (glass) glassSurface(shape)
    else this.clip(shape).background(appSurfaceColor()).border(1.dp, appCardBorder(), shape)

/**
 * Pilihan A, "Tombol bulat": satu tombol bulat 36dp seukuran tombol lonceng. Ikon matahari berputar dan
 * menyusut jadi bulan sabit. Paling tenang dan paling hemat tempat.
 */
@Composable
fun ToggleOptionRound(
    isDark: Boolean = LocalIsDark.current,
    onToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    glass: Boolean = toggleUsesGlass(),
    size: Dp = 36.dp
) {
    val p = rememberModeProgress(isDark)
    val ink = appTextPrimary()
    Box(modifier.size(size).toggleSurface(CircleShape, glass, isDark).modeToggleClick(isDark, onToggle), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 0.5f)) {
            val t = p.value
            val c = center; val s = this.size.minDimension
            val sw = s * 0.085f
            rotate(t * 90f, c) {
                // matahari memudar dan sinarnya masuk, bulan muncul dari ukuran kecil
                val sunA = (1f - t * 1.6f).coerceIn(0f, 1f)
                if (sunA > 0f) lineSun(c, s * 0.2f, ink.copy(alpha = sunA), sw, rays = 1f - t)
            }
            val moonA = ((t - 0.35f) / 0.65f).coerceIn(0f, 1f)
            if (moonA > 0f) scale(0.7f + 0.3f * moonA, c) { rotate(-20f * (1f - moonA), c) { lineMoon(c, s * 0.36f, ink.copy(alpha = moonA), sw) } }
        }
    }
}

/**
 * Pilihan B, "Pil dua ikon": pil berisi matahari dan bulan; sorotan bulat bergeser ke ikon yang aktif.
 * Jelas terbaca mana yang sedang dipakai tanpa perlu menebak.
 */
@Composable
fun ToggleOptionSegment(
    isDark: Boolean = LocalIsDark.current,
    onToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    glass: Boolean = toggleUsesGlass(),
    height: Dp = 36.dp
) {
    val p = rememberModeProgress(isDark)
    val ink = appTextPrimary()
    val muted = appTextMuted()
    val accent = toggleAccent(isDark)
    val shape = RoundedCornerShape(50)
    val pad = 3.dp
    val knob = height - pad * 2
    Box(modifier.size(height * 1.9f, height).toggleSurface(shape, glass, isDark).modeToggleClick(isDark, onToggle)) {
        // Sorotan: kaca lebih terang di tema kaca, warna aksen tema di tema polos
        Box(
            Modifier
                .padding(pad)
                .offset { IntOffset(((height * 1.9f - pad * 2 - knob).toPx() * p.value).roundToInt(), 0) }
                .size(knob)
                .then(
                    if (glass) Modifier.shadow(3.dp, CircleShape, clip = false).clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (isDark) 0.32f else 0.86f), Color.White.copy(alpha = if (isDark) 0.16f else 0.62f))))
                        .border(1.dp, Color.White.copy(alpha = if (isDark) 0.35f else 0.9f), CircleShape)
                    else Modifier.clip(CircleShape).background(accent)
                )
        )
        Canvas(Modifier.size(height * 1.9f, height)) {
            val t = p.value
            val r = size.height * 0.15f
            val sw = size.height * 0.055f
            val sunC = Offset(size.height / 2f, size.height / 2f)
            val moonC = Offset(size.width - size.height / 2f, size.height / 2f)
            val on = if (glass) ink else onColor(accent)
            lineSun(sunC, r * 0.85f, lerp(on, muted, t), sw)
            lineMoon(moonC, r * 1.25f, lerp(muted, on, t), sw)
        }
    }
}

/**
 * Pilihan C, "Saklar": saklar kecil biasa. Jalur berwarna aksen saat gelap, knob membawa ikon kecil.
 * Paling akrab, mirip saklar di Pengaturan.
 */
@Composable
fun ToggleOptionSwitch(
    isDark: Boolean = LocalIsDark.current,
    onToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    glass: Boolean = toggleUsesGlass(),
    height: Dp = 30.dp
) {
    val p = rememberModeProgress(isDark)
    val accent = toggleAccent(isDark)
    val shape = RoundedCornerShape(50)
    val pad = 3.dp
    val knob = height - pad * 2
    val w = height * 1.75f
    val trackOff = appControlFill()
    Box(
        modifier.size(w, height)
            .then(if (glass) Modifier.glassSurface(shape) else Modifier.clip(shape).border(1.dp, appCardBorder(), shape))
            .modeToggleClick(isDark, onToggle)
    ) {
        if (!glass) Canvas(Modifier.size(w, height)) {
            drawRoundRect(lerp(trackOff, accent, p.value), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f))
        }
        // Aksen terang (mis. tema bawaan gelap): knob gelap supaya ikon dan knob tetap terlihat di atas jalur
        val knobFill = if (accent.luminance() > 0.6f) Color(0xFF1B1F24) else Color.White
        val knobInk = if (glass) appTextPrimary() else accent
        Box(
            Modifier
                .padding(pad)
                .offset { IntOffset(((w - pad * 2 - knob).toPx() * p.value).roundToInt(), 0) }
                .size(knob)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(if (glass) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.7f))) else Brush.verticalGradient(listOf(knobFill, knobFill))),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(knob * 0.62f)) {
                val t = p.value
                val s = size.minDimension; val sw = s * 0.1f
                val ink = if (glass) Color(0xFF1B2230) else knobInk
                if (t < 0.5f) lineSun(center, s * 0.19f, ink.copy(alpha = 1f - t * 2f), sw, rays = 1f - t * 2f)
                else lineMoon(center, s * 0.34f, ink.copy(alpha = t * 2f - 1f), sw, fill = true)
            }
        }
    }
}

/** Alat bantu agar tes bisa memotret satu posisi diam. */
@Composable
internal fun ToggleOptionStatic(which: Char, dark: Boolean, glass: Boolean) {
    when (which) {
        'A' -> ToggleOptionRound(isDark = dark, glass = glass)
        'B' -> ToggleOptionSegment(isDark = dark, glass = glass)
        else -> ToggleOptionSwitch(isDark = dark, glass = glass)
    }
}

