package com.example.moneymanager

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Tema "Liquid Aqua": kaca bening di atas pemandangan hijau-biru yang tenang. */
val ThemeDef?.isAqua: Boolean get() = this?.id == "aqua"

/** Langit biru-mint, matahari berpendar, tiga lapis bukit hijau, dan cahaya lembut; dibuat blur agar terasa berjarak. */
fun DrawScope.drawAquaLandscape() {
    val w = size.width; val h = size.height
    if (w < 1f || h < 1f) return
    drawRect(Brush.verticalGradient(listOf(Color(0xFFB9CEFF), Color(0xFFCFE6FA), Color(0xFFB4F0D6)), 0f, h))
    // Matahari berpendar
    val sun = Offset(w * 0.78f, h * 0.13f)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.25f), Color.Transparent), sun, w * 0.55f), w * 0.55f, sun)
    // Berkas cahaya
    for (i in 0 until 3) {
        val x0 = w * (0.52f + i * 0.12f)
        val ray = Path().apply { moveTo(x0, 0f); lineTo(x0 + w * 0.10f, 0f); lineTo(x0 - w * (0.45f - i * 0.1f), h * 0.7f); lineTo(x0 - w * (0.62f - i * 0.1f), h * 0.7f); close() }
        drawPath(ray, Color.White.copy(alpha = 0.10f))
    }
    // Bukit berlapis
    fun hill(y: Float, amp: Float, phase: Float, c1: Color, c2: Color) {
        val p = Path().apply {
            moveTo(0f, h)
            lineTo(0f, y)
            cubicTo(w * 0.25f, y - amp + phase, w * 0.45f, y + amp, w * 0.7f, y - amp * 0.4f + phase)
            cubicTo(w * 0.85f, y - amp * 0.9f, w * 0.95f, y + amp * 0.3f, w, y - amp * 0.2f)
            lineTo(w, h); close()
        }
        drawPath(p, Brush.verticalGradient(listOf(c1, c2), y - amp, h))
    }
    hill(h * 0.60f, h * 0.05f, 0f, Color(0xFF9DB6F5).copy(alpha = 0.85f), Color(0xFF7BA2EE))
    hill(h * 0.71f, h * 0.06f, h * 0.02f, Color(0xFF4F98E6), Color(0xFF3A84D6))
    hill(h * 0.83f, h * 0.05f, -h * 0.015f, Color(0xFF3B86D8), Color(0xFF2468B8))
    // Cahaya sekitar: biru di kiri atas, hijau di kanan bawah
    val b = Offset(w * 0.05f, h * 0.18f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF4FB6F5).copy(alpha = 0.40f), Color.Transparent), b, w * 0.6f), w * 0.6f, b)
    val g = Offset(w * 0.95f, h * 0.92f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF7BF0B5).copy(alpha = 0.45f), Color.Transparent), g, w * 0.7f), w * 0.7f, g)
}

/**
 * Sakelar baku aplikasi. Di tema kaca (liquid / aqua) tampil sebagai kapsul kaca beku dengan kenop kaca mengilap
 * dan aksen hijau saat aktif; selain itu Material Switch biasa.
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors? = null
) {
    val theme = ThemeState.theme
    if (theme?.fx != "liquid") {
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled, colors = colors ?: SwitchDefaults.colors())
        return
    }
    val accent = if (theme.isAqua) Color(0xFF2E9BEA) else theme.accent
    val x by animateDpAsState(if (checked) 22.dp else 0.dp, label = "glassSwitchX")
    val rim = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.6f)))
    Box(
        modifier
            .size(width = 54.dp, height = 32.dp)
            .clip(CircleShape)
            .background(if (checked) Brush.horizontalGradient(listOf(accent.copy(alpha = 0.95f), accent.copy(alpha = 0.62f))) else SolidColor(Color.White.copy(alpha = 0.30f)))
            .border(1.dp, rim, CircleShape)
            .then(if (onCheckedChange != null) Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange) else Modifier)
            .padding(3.dp)
    ) {
        // Kilau tipis di separuh atas kapsul
        Box(Modifier.size(width = 40.dp, height = 8.dp).offset(x = 6.dp, y = 0.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
        Box(
            Modifier
                .offset(x = x)
                .size(26.dp)
                .shadow(5.dp, CircleShape, ambientColor = accent.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.25f))
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFDCEBFF))))
                .border(1.dp, Color.White, CircleShape)
        ) {
            Box(Modifier.offset(x = 5.dp, y = 3.dp).size(width = 12.dp, height = 6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.95f)))
        }
    }
}
