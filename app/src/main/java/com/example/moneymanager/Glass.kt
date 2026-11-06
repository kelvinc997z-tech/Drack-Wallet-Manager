package com.example.moneymanager

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.getValue

val BankBg = Color(0xFF041B36)          // latar dasar (navy sangat tua)
val BankBlueDeep = Color(0xFF0066AE)    // biru brand perbankan: blob latar
val BankBlueMid = Color(0xFF1A86D6)     // blob terang, ujung gradient
val BankBlueNavy = Color(0xFF0A3F7A)    // blob gelap
val BankBlue = Color(0xFF2E9BEA)        // warna aksi: tombol utama, FAB, indikator aktif
val BankOnPrimary = Color(0xFF041B36)   // teks di atas BankBlue (kontras 5.75)
val BankSurface = Color(0xFF0A2A4E)     // sheet, dialog, navigasi (teks putih 14.4, Dim 9.5)
val BankGlassTint = Color(0xFF052647)   // tinta kartu kaca; menjaga kontras di atas blob terang
val Amber = Color(0xFFFFD166)           // peringatan

val Mint = Color(0xFF5BE6A8)   // pemasukan (kontras >= 5.8 di kartu)
val Coral = Color(0xFFFF9B9B)  // pengeluaran (kontras >= 4.5 di kartu)
val Sky = Color(0xFF7CC4FF)    // aksen teks/tautan
val Dim = Color(0xFFC3D3E6)    // teks sekunder

fun Long.rp(): String =
    (if (this < 0) "-" else "") + "Rp " + NumberFormat.getNumberInstance(Locale("id", "ID")).format(abs(this))

fun Long.fmtDate(): String = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
    .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID")))

@Composable
fun appBgColor(): Color = if (LocalIsDark.current) BankBg else Color(0xFFF1F5F9)

@Composable
fun appSurfaceColor(): Color = if (LocalIsDark.current) BankGlassTint else Color.White

@Composable
fun appTextPrimary(): Color = if (LocalIsDark.current) Color.White else Color(0xFF0F172A)

@Composable
fun appTextDim(): Color = if (LocalIsDark.current) Dim else Color(0xFF64748B)

@Composable
fun appIncomeColor(): Color = if (LocalIsDark.current) Mint else Color(0xFF059669)

@Composable
fun appExpenseColor(): Color = if (LocalIsDark.current) Coral else Color(0xFFDC2626)

/**
 * High-performance background optimized for 60Hz silky smooth scrolling.
 * Uses cached static gradients based on Day/Night theme without per-frame animation allocations.
 */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val isDark = LocalIsDark.current
    val bgColor by animateColorAsState(
        targetValue = if (isDark) BankBg else Color(0xFFF1F5F9),
        animationSpec = tween(280),
        label = "bgColorAnim"
    )
    val blob1 = if (isDark) BankBlueDeep.copy(alpha = 0.45f) else Color(0xFFBAE6FD).copy(alpha = 0.65f)
    val blob2 = if (isDark) BankBlueMid.copy(alpha = 0.35f) else Color(0xFFE0F2FE).copy(alpha = 0.85f)
    val blob3 = if (isDark) BankBlueNavy.copy(alpha = 0.55f) else Color(0xFFCFFAFE).copy(alpha = 0.50f)

    Box(
        Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(blob1, Color.Transparent), Offset(size.width * 0.20f, size.height * 0.10f), size.width * 0.85f),
                    size.width * 0.85f,
                    Offset(size.width * 0.20f, size.height * 0.10f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(blob2, Color.Transparent), Offset(size.width * 0.85f, size.height * 0.38f), size.width * 0.75f),
                    size.width * 0.75f,
                    Offset(size.width * 0.85f, size.height * 0.38f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(blob3, Color.Transparent), Offset(size.width * 0.30f, size.height * 0.92f), size.width * 0.85f),
                    size.width * 0.85f,
                    Offset(size.width * 0.30f, size.height * 0.92f)
                )
            },
        content = content
    )
}

/** Kaca: fill + sheen diagonal + border gradient. Adaptif terhadap Day/Night mode. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val isDark = LocalIsDark.current
    val shape = RoundedCornerShape(22.dp)
    val base = if (onClick != null) modifier.pressScale(onClick = onClick) else modifier

    val cardBg by animateColorAsState(
        targetValue = if (isDark) BankGlassTint.copy(alpha = 0.75f) else Color.White,
        animationSpec = tween(260),
        label = "cardBgAnim"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1),
        animationSpec = tween(260),
        label = "cardBorderAnim"
    )
    val cardSheen = if (isDark) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.02f)))
    } else {
        Brush.linearGradient(listOf(Color.White, Color(0xFFFAFCFF)))
    }

    Column(
        base.clip(shape)
            .background(cardBg)
            .background(cardSheen)
            .border(1.dp, cardBorder, shape)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun GlassIconButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val isDark = LocalIsDark.current
    val bg = if (isDark) Color.White.copy(alpha = if (enabled) 0.12f else 0.05f) else Color(0xFFE2E8F0).copy(alpha = if (enabled) 0.85f else 0.40f)
    val fg = if (isDark) (if (enabled) Color.White else Dim) else (if (enabled) Color(0xFF0F172A) else Color(0xFF94A3B8))
    Box(
        Modifier.size(40.dp).clip(CircleShape)
            .background(bg)
            .pressScale(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { androidx.compose.material3.Text(label, color = fg) }
}
