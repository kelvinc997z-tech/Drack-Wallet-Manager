package com.example.moneymanager

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val LocalIsDark = compositionLocalOf { true }

class ThemePreference(context: Context) {
    private val prefs = context.getSharedPreferences("drackwallet_theme", Context.MODE_PRIVATE)
    var isDark: Boolean
        get() = prefs.getBoolean("is_dark", true)
        set(value) = prefs.edit().putBoolean("is_dark", value).apply()
    /** Dua nada: latar terang, kartu utama (hero) gelap. Hanya berlaku saat isDark = false. */
    var twoTone: Boolean
        get() = prefs.getBoolean("two_tone", false)
        set(value) = prefs.edit().putBoolean("two_tone", value).apply()
    /** Tema kustom (ThemesGen.kt); "" = Terang/Dua nada/Gelap bawaan. */
    var custom: String
        get() = prefs.getString("custom_theme", "").orEmpty()
        set(value) = prefs.edit().putString("custom_theme", value).apply()

    fun saveTheme(id: String, dark: Boolean, twoTone: Boolean) {
        prefs.edit().putString("custom_theme", id).putBoolean("is_dark", dark)
            .putBoolean("two_tone", twoTone).apply()
    }
}

/**
 * Global reactive Theme State holding Dark/Light mode state.
 * Any component reading ThemeState.isDark will automatically and instantly
 * recompose upon toggle.
 */
/** Turunan terang/gelap dari tema yang sama: aksen dipertahankan, latar/kartu/teks disesuaikan. */
internal fun ThemeDef.withMode(dark: Boolean): ThemeDef {
    val bg2 = if (dark) androidx.compose.ui.graphics.lerp(Color(0xFF0B0B10), accent, 0.12f) else androidx.compose.ui.graphics.lerp(Color.White, accent, 0.07f)
    val card2 = if (dark) androidx.compose.ui.graphics.lerp(bg2, Color.White, 0.08f) else Color.White
    val ink2 = if (dark) Color(0xFFF2F4F8) else Color(0xFF14181F)
    return copy(dark = dark, bg = bg2, card = card2, ink = ink2, dim = androidx.compose.ui.graphics.lerp(ink2, bg2, 0.3f), hero = if (dark) androidx.compose.ui.graphics.lerp(accent, Color.Black, 0.25f) else hero)
}

internal const val MATRIX_THEME_ID = "titik"
internal const val MATRIX_LIGHT_THEME_ID = "titikterang"

internal fun matrixThemeId(dark: Boolean) = if (dark) MATRIX_THEME_ID else MATRIX_LIGHT_THEME_ID

object ThemeState {
    var isDark by mutableStateOf(true)
    var twoTone by mutableStateOf(false)
    var customId by mutableStateOf("")

    /** Tema kustom yang berlaku: tema gratis, atau semua tema untuk akun Pro (sama dengan activeTheme di web). */
    val theme: ThemeDef? get() {
        val base = if (customId == CUSTOM_THEME_ID) (if (Pro.isPro) buildCustomTheme(CustomThemeState.accent, CustomThemeState.bg) else null)
        else THEMES.firstOrNull { it.id == natureResolve(if (customId == MATRIX_THEME_ID || customId == MATRIX_LIGHT_THEME_ID) matrixThemeId(isDark) else customId) && it.id in KEPT_THEME_IDS && (it.free || Pro.isPro) }
        val want = modeOverride
        return if (base != null && want != null && base.dark != want) base.withMode(want) else base
    }

    /** Pilihan terang/gelap dari tombol siang/malam untuk tema yang tidak punya pasangan siang/malam sendiri; null = bawaan tema. */
    var modeOverride by mutableStateOf<Boolean?>(null)

    /** Alam Live memilih versi siang/malam dari jam dan cuaca. */
    private fun natureResolve(id: String) = if (id == NATURE_DAY_ID || id == NATURE_NIGHT_ID) (if (NatureWeather.night) NATURE_NIGHT_ID else NATURE_DAY_ID) else id

    fun init(context: Context) {
        val p = ThemePreference(context)
        val storedTheme = p.custom
        isDark = if (storedTheme == MATRIX_LIGHT_THEME_ID) false else p.isDark
        twoTone = p.twoTone && !isDark
        customId = if (storedTheme == MATRIX_LIGHT_THEME_ID) MATRIX_THEME_ID else storedTheme
        modeOverride = isDark.takeIf { customId.isNotEmpty() && customId != NATURE_DAY_ID && customId != NATURE_NIGHT_ID }
        if (storedTheme == MATRIX_LIGHT_THEME_ID) {
            p.saveTheme(MATRIX_THEME_ID, dark = false, twoTone = false)
        }
        CustomThemeState.init(context)
        AppPrefs.init(context)
        // Warna wallpaper untuk Material You. Harus di sini (bukan di satu Activity saja): Activity peluncur yang
        // sebenarnya adalah com.example.MainActivity, dan tanpa ini pilihan Material You selalu jatuh ke Netral.
        FreshSchemes.loadDynamic(context)
    }

    /** "light" | "twotone" | "dark" */
    val mode: String get() = if (theme != null) "custom" else if (isDark) "dark" else if (twoTone) "twotone" else "light"

    /** Thumbelina (siang) dan Thumbelina Malam adalah satu tema: terang/gelap menukar keduanya. Null bila bukan tema ini. */
    private fun thumbelinaSibling(dark: Boolean): ThemeDef? =
        if (theme?.id == "thumbelina" || theme?.id == "thumbelinamalam") THEMES.firstOrNull { it.id == if (dark) "thumbelinamalam" else "thumbelina" } else null

    fun setMode(context: Context, mode: String) {
        if (mode == "dark" || mode == "light") thumbelinaSibling(mode == "dark")?.let { return setCustom(context, it) }
        modeOverride = null
        val p = ThemePreference(context)
        isDark = mode == "dark"; twoTone = mode == "twotone"; customId = ""
        p.saveTheme("", isDark, twoTone)
        DrackWidget.updateAll(context)
    }

    /** Pasang tema kustom; mode gelap/terang mengikuti tema. */
    fun setCustom(context: Context, t: ThemeDef) {
        if (t.id == NATURE_DAY_ID || t.id == NATURE_NIGHT_ID) NatureWeather.manualNight = null
        modeOverride = null
        val dark = if (t.id == MATRIX_THEME_ID) isDark else t.dark
        customId = if (t.id == MATRIX_LIGHT_THEME_ID) MATRIX_THEME_ID else t.id
        isDark = dark
        twoTone = false
        ThemePreference(context).saveTheme(customId, dark, twoTone = false)
        DrackWidget.updateAll(context) // widget ikut warna tema
    }

    fun toggle(context: Context, newMode: Boolean? = null) {
        val target = newMode ?: !isDark
        // Alam Live: tombol siang/malam tetap di tema ini, hanya menukar pemandangan siang/malam
        if (theme?.id == NATURE_DAY_ID || theme?.id == NATURE_NIGHT_ID) {
            NatureWeather.manualNight = target
            isDark = target
            ThemePreference(context).isDark = target
            DrackWidget.updateAll(context)
            return
        }
        thumbelinaSibling(target)?.let { return setCustom(context, it) }
        val active = theme
        if (active != null) {
            modeOverride = target
            isDark = target
            ThemePreference(context).isDark = target
            DrackWidget.updateAll(context)
            return
        }
        isDark = target
        twoTone = false
        customId = ""
        ThemePreference(context).saveTheme("", target, twoTone = false)
        DrackWidget.updateAll(context)
    }
}

/**
 * "Slide Night & Day" — toggle Light/Dark mode.
 *
 * - Ketuk untuk berganti, atau geser knob (slide) ke kiri/kanan: knob mengikuti jari,
 *   lalu melenting ke sisi terdekat saat dilepas.
 * - Siang: langit biru, matahari bercahaya, awan. Malam: langit gelap, bulan berkawah, bintang.
 *   Pemandangan ikut bergeser seiring posisi knob sehingga transisinya terasa kontinu.
 * - Knob meregang ±12% saat bergerak, tanpa pantulan berlebih (UI sehari-hari).
 *
 * Nama fungsi dipertahankan agar seluruh pemanggil lama tetap bekerja. Sekarang menampilkan [EclipseThemeToggle] (saklar pil dengan animasi gerhana); [GlassThemeToggle] dan
 * [SlideNightDayToggle] (saklar langit siang/malam) tetap tersedia.
 */
@Composable
fun FlipKnopDayNight(
    isDark: Boolean = LocalIsDark.current,
    onToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    EclipseThemeToggle(isDark = isDark, onToggle = onToggle, modifier = modifier)
}

private val MoonPath = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z").toPath()

/**
 * Toggle gelap/terang bergaya Liquid Glass, sama dengan tombol di landing page:
 * tombol bulat kaca dengan ikon garis (bulan saat terang, matahari saat gelap) yang berputar masuk saat berganti.
 */
@Composable
fun GlassThemeToggle(
    isDark: Boolean = LocalIsDark.current,
    onToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 36.dp
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    val latestOnToggle by rememberUpdatedState(onToggle)
    var lastToggleTime by remember { mutableLongStateOf(0L) }
    // Ikon berputar & membesar masuk setiap kali mode berganti (seperti animasi mm-spin di web)
    val spin = remember { Animatable(1f) }
    LaunchedEffect(isDark) {
        if (reduceMotion) spin.snapTo(1f)
        else { spin.snapTo(0f); spin.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
    }
    val ink = appTextPrimary()
    Box(
        modifier
            .size(size)
            .glassSurface(CircleShape)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures {
                    val now = System.currentTimeMillis()
                    if (now - lastToggleTime < 250L) return@detectTapGestures
                    lastToggleTime = now
                    val target = !ThemeState.isDark
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    ThemeState.toggle(context, target)
                    latestOnToggle(target)
                }
            }
            .semantics {
                role = Role.Switch
                contentDescription = if (isDark) tr("Ganti ke mode terang") else tr("Ganti ke mode gelap")
                stateDescription = if (isDark) tr("Mode gelap") else tr("Mode terang")
            }
            .testTag("theme_toggle"),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Canvas(
            Modifier
                .size(size * 0.48f)
                .graphicsLayer {
                    val t = spin.value
                    rotationZ = (1f - t) * -90f
                    scaleX = 0.6f + 0.4f * t; scaleY = scaleX
                    alpha = t.coerceIn(0f, 1f)
                }
        ) {
            val k = this.size.minDimension / 24f
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8f * k, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
            if (isDark) {
                // Matahari: lingkaran + 8 sinar
                drawCircle(ink, radius = 4f * k, center = Offset(12f * k, 12f * k), style = stroke)
                val rays = listOf(12f to 2.5f, 12f to 5f, 12f to 19f, 12f to 21.5f, 2.5f to 12f, 5f to 12f, 19f to 12f, 21.5f to 12f,
                    5.3f to 5.3f, 7.1f to 7.1f, 16.9f to 16.9f, 18.7f to 18.7f, 5.3f to 18.7f, 7.1f to 16.9f, 16.9f to 7.1f, 18.7f to 5.3f)
                for (i in rays.indices step 2) {
                    val (x0, y0) = rays[i]; val (x1, y1) = rays[i + 1]
                    drawLine(ink, Offset(x0 * k, y0 * k), Offset(x1 * k, y1 * k), strokeWidth = 1.8f * k, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            } else {
                // Bulan sabit
                scale(k, pivot = Offset.Zero) {
                    drawPath(MoonPath, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
            }
        }
    }
}

@Composable
fun SlideNightDayToggle(
    isDark: Boolean = LocalIsDark.current,
    onToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()
    val latestOnToggle by rememberUpdatedState(onToggle)

    val trackW = 64.dp
    val trackH = 32.dp
    val knobPad = 3.dp
    val knobSize = trackH - knobPad * 2

    // 0f = siang (knob kiri), 1f = malam (knob kanan)
    val pos = remember { Animatable(if (isDark) 1f else 0f) }
    var dragging by remember { mutableStateOf(false) }

    // Sinkron bila tema diubah dari tempat lain
    LaunchedEffect(isDark) {
        if (!dragging) {
            val target = if (isDark) 1f else 0f
            if (reduceMotion) pos.snapTo(target)
            else pos.animateTo(target, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }

    var lastToggleTime by remember { mutableLongStateOf(0L) }
    fun commit(targetDark: Boolean) {
        val now = System.currentTimeMillis()
        if (targetDark != ThemeState.isDark && now - lastToggleTime > 250L) {
            lastToggleTime = now
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            ThemeState.toggle(context, targetDark)
            latestOnToggle(targetDark)
        }
        scope.launch {
            pos.animateTo(
                if (targetDark) 1f else 0f,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    // Regangan knob sebanding kecepatan (selisih posisi terhadap tujuan)
    val restTarget = if (ThemeState.isDark) 1f else 0f
    val moving = dragging || kotlin.math.abs(pos.value - restTarget) > 0.04f
    val stretch by animateFloatAsState(
        targetValue = if (moving) 1.12f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "knobStretch"
    )

    val p = pos.value
    val daySky = lerpColor(Color(0xFF38BDF8), Color(0xFF0B1226), p)
    val daySky2 = lerpColor(Color(0xFF7DD3FC), Color(0xFF1E1B4B), p)
    val borderTint by animateColorAsState(
        targetValue = if (isDark) Color(0xFF818CF8).copy(alpha = 0.55f) else Color(0xFF0EA5E9).copy(alpha = 0.55f),
        label = "dnBorder"
    )

    Box(
        modifier = modifier
            .size(trackW, trackH)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (isDark) tr("Mode malam") else tr("Mode siang")
                contentDescription = tr("Geser untuk mengganti mode siang atau malam")
            }
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(daySky, daySky2)))
            .border(1.dp, borderTint, RoundedCornerShape(50))
            .pointerInput(Unit) {
                val travelPx = (trackW - knobSize - knobPad * 2).toPx()
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        scope.launch { pos.snapTo((pos.value + delta / travelPx).coerceIn(0f, 1f)) }
                    },
                    onDragEnd = {
                        dragging = false
                        commit(pos.value >= 0.5f)
                    },
                    onDragCancel = {
                        dragging = false
                        commit(ThemeState.isDark)
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { commit(!ThemeState.isDark) })
            }
            .testTag("toggle_dark_light_mode")
    ) {
        // Pemandangan: awan (siang) dan bintang (malam) ikut bergeser bersama knob
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Bintang — memudar masuk saat malam
            val starAlpha = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
            if (starAlpha > 0f) {
                val stars = listOf(0.18f to 0.30f, 0.30f to 0.68f, 0.42f to 0.25f, 0.12f to 0.62f, 0.50f to 0.55f)
                stars.forEachIndexed { i, (sx, sy) ->
                    drawCircle(
                        color = Color.White.copy(alpha = starAlpha * (0.6f + 0.1f * i)),
                        radius = (0.9f + (i % 2) * 0.6f).dp.toPx(),
                        center = Offset(w * sx - (1f - p) * 10.dp.toPx(), h * sy)
                    )
                }
            }
            // Awan — bergeser keluar ke kanan saat malam
            val cloudAlpha = (1f - p * 1.6f).coerceIn(0f, 1f)
            if (cloudAlpha > 0f) {
                val dx = p * 18.dp.toPx()
                val c = Color.White.copy(alpha = 0.92f * cloudAlpha)
                val baseX = w * 0.66f + dx
                val baseY = h * 0.62f
                drawCircle(c, radius = 5.dp.toPx(), center = Offset(baseX, baseY))
                drawCircle(c, radius = 6.5.dp.toPx(), center = Offset(baseX + 7.dp.toPx(), baseY - 3.dp.toPx()))
                drawCircle(c, radius = 4.5.dp.toPx(), center = Offset(baseX + 14.dp.toPx(), baseY))
                drawRoundRect(
                    c,
                    topLeft = Offset(baseX, baseY - 1.dp.toPx()),
                    size = Size(14.dp.toPx(), 5.5.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
        }

        // Knob: matahari → bulan
        Box(
            modifier = Modifier
                .padding(knobPad)
                .offset { IntOffset(((trackW - knobSize - knobPad * 2).toPx() * p).roundToInt(), 0) }
                .size(knobSize)
                .graphicsLayer {
                    scaleX = stretch
                    scaleY = 2f - stretch
                }
                .shadow(4.dp, CircleShape, spotColor = lerpColor(Color(0xFFF59E0B), Color(0xFF6366F1), p))
        ) {
            Canvas(Modifier.matchParentSize()) {
                val r = size.minDimension / 2f
                if (r < 1f) return@Canvas
                val center = Offset(size.width / 2f, size.height / 2f)
                // Cahaya matahari
                if (p < 0.6f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFF3B0).copy(alpha = (1f - p / 0.6f) * 0.6f), Color.Transparent),
                            center = center, radius = r * 1.6f
                        ),
                        radius = r * 1.6f, center = center
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            lerpColor(Color(0xFFFDE047), Color(0xFFE2E8F0), p),
                            lerpColor(Color(0xFFF59E0B), Color(0xFF94A3B8), p)
                        ),
                        center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
                        radius = r * 1.4f
                    ),
                    radius = r, center = center
                )
                // Kawah bulan muncul saat malam
                if (p > 0.4f) {
                    val a = ((p - 0.4f) / 0.6f).coerceIn(0f, 1f)
                    val crater = Color(0xFF64748B).copy(alpha = 0.55f * a)
                    drawCircle(crater, radius = r * 0.22f, center = Offset(center.x + r * 0.25f, center.y - r * 0.2f))
                    drawCircle(crater, radius = r * 0.14f, center = Offset(center.x - r * 0.3f, center.y + r * 0.28f))
                    drawCircle(crater, radius = r * 0.10f, center = Offset(center.x + r * 0.15f, center.y + r * 0.42f))
                }
            }
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}
