package com.example.moneymanager

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalIsDark = compositionLocalOf { true }

class ThemePreference(context: Context) {
    private val prefs = context.getSharedPreferences("drackwallet_theme", Context.MODE_PRIVATE)
    var isDark: Boolean
        get() = prefs.getBoolean("is_dark", true)
        set(value) = prefs.edit().putBoolean("is_dark", value).apply()
}

/**
 * Global reactive Theme State holding Dark/Light mode state.
 * Any component reading ThemeState.isDark will automatically and instantly
 * recompose upon toggle.
 */
object ThemeState {
    var isDark by mutableStateOf(true)

    fun init(context: Context) {
        isDark = ThemePreference(context).isDark
    }

    fun toggle(context: Context, newMode: Boolean? = null) {
        val target = newMode ?: !isDark
        isDark = target
        ThemePreference(context).isDark = target
    }
}

/**
 * OKX Wallet Style Day & Night Toggle.
 * Follows Rule 4 (Scale to 0.97 on press), Rule 5 (Stretch moving knobs 12%),
 * and Rule 13 (No bounce on everyday UI).
 * Guaranteed to click and automatically transitions between Light and Dark mode.
 */
@Composable
fun FlipKnopDayNight(
    isDark: Boolean = LocalIsDark.current,
    onToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Animated knob horizontal slide offset (76dp pill, 28dp knob -> 4dp to 44dp)
    val knobOffset by animateDpAsState(
        targetValue = if (isDark) 44.dp else 4.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "knobSlide"
    )

    // Animated 3D flip rotation around Y-axis
    val rotationY by animateFloatAsState(
        targetValue = if (isDark) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "knobRotation"
    )

    // Rule 5: Stretch moving knobs 12% during motion
    val isMoving = rotationY > 5f && rotationY < 175f
    val knobStretchX by animateFloatAsState(
        targetValue = if (isMoving) 1.12f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "knobStretchX"
    )
    val knobStretchY by animateFloatAsState(
        targetValue = if (isMoving) 0.88f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "knobStretchY"
    )

    // Vibrant day/night scenery colors
    val dayPillBg = Brush.horizontalGradient(
        listOf(Color(0xFF38BDF8), Color(0xFF60A5FA), Color(0xFF93C5FD))
    )
    val nightPillBg = Brush.horizontalGradient(
        listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155))
    )

    val borderTint by animateColorAsState(
        targetValue = if (isDark) Color(0xFF818CF8).copy(alpha = 0.8f) else Color(0xFF38BDF8).copy(alpha = 0.9f),
        label = "borderTint"
    )

    var lastToggleTime by remember { mutableLongStateOf(0L) }

    val handleToggleClick: () -> Unit = {
        val now = System.currentTimeMillis()
        if (now - lastToggleTime > 300L) {
            lastToggleTime = now
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            ThemeState.toggle(context)
            onToggle(ThemeState.isDark)
        }
    }

    Box(
        modifier = modifier
            .size(76.dp, 36.dp)
            .pressScale(targetScale = 0.96f) {
                handleToggleClick()
            }
            .clip(RoundedCornerShape(20.dp))
            .background(if (isDark) nightPillBg else dayPillBg)
            .border(1.5.dp, borderTint, RoundedCornerShape(20.dp))
            .padding(horizontal = 2.dp)
            .testTag("toggle_dark_light_mode"),
        contentAlignment = Alignment.CenterStart
    ) {
        // Decorative cues (stars for night, cloud for day)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isDark) {
                Text(
                    text = "✦",
                    color = Color(0xFFFDE047).copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 2.dp)
                )
                Text(
                    text = "Night",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 2.dp)
                )
            } else {
                Text(
                    text = "Day",
                    color = Color(0xFF0369A1),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Text(
                    text = "☁️",
                    fontSize = 9.sp,
                    modifier = Modifier.padding(end = 2.dp)
                )
            }
        }

        // Sliding & Flipping Knop with Rule 5 Stretch 12%
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(28.dp)
                .graphicsLayer {
                    this.rotationY = rotationY
                    this.scaleX = knobStretchX
                    this.scaleY = knobStretchY
                    cameraDistance = 14f * density
                }
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    spotColor = if (isDark) Color(0xFF818CF8) else Color(0xFFF59E0B)
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        if (isDark) {
                            listOf(Color(0xFF6366F1), Color(0xFF312E81))
                        } else {
                            listOf(Color(0xFFFDE047), Color(0xFFF59E0B))
                        }
                    )
                )
                .border(
                    1.5.dp,
                    if (isDark) Color(0xFFA5B4FC) else Color(0xFFFFFBEB),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isDark) {
                Text(
                    text = "🌙",
                    fontSize = 13.sp,
                    modifier = Modifier.graphicsLayer { this.rotationY = 180f }
                )
            } else {
                Text(
                    text = "☀️",
                    fontSize = 13.sp
                )
            }
        }
    }
}
