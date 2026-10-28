package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Glassmorphic Design Helpers for Jetpack Compose
 */
object GlassmorphismDefaults {
    val DefaultCornerRadius: Dp = 20.dp
    val DefaultBorderWidth: Dp = 1.dp

    // Recharts styling color palette
    val RechartsSpending = Color(0xFFF43F5E) // Vibrant Coral/Rose for actual spending
    val RechartsLimit = Color(0xFF06B6D4)    // Electric Cyan for budget limits
    val RechartsOverLimit = Color(0xFFEF4444)// Crimson Red for over-budget alerts
    val RechartsSafe = Color(0xFF10B981)     // Mint Emerald for safe budget
    val RechartsReferenceLine = Color(0xFFA855F7) // Purple dashed reference benchmark
    val RechartsGoal = Color(0xFF8B5CF6)     // Royal Violet for financial goals
}

/**
 * Renders glowing ambient color orbs behind content to create the authentic
 * translucent Glassmorphism / Frosted Acrylic aesthetic.
 */
@Composable
fun GlassmorphicBackgroundOrbs(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme() || ThemeState.currentMode == ThemeMode.DARK

    Box(modifier = modifier.fillMaxSize()) {
        // Ambient background glowing orbs canvas
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Orb 1: Emerald glow top right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) EmeraldPrimary else EmeraldLight).copy(alpha = if (isDark) 0.18f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.12f),
                    radius = w * 0.55f
                )
            )

            // Orb 2: Cyan/Indigo glow center left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF06B6D4).copy(alpha = if (isDark) 0.15f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.1f, h * 0.42f),
                    radius = w * 0.6f
                )
            )

            // Orb 3: Violet/Rose glow bottom right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF8B5CF6).copy(alpha = if (isDark) 0.16f else 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.9f, h * 0.78f),
                    radius = w * 0.5f
                )
            )

            // Orb 4: Warm Gold glow top left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF59E0B).copy(alpha = if (isDark) 0.10f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.15f, h * 0.05f),
                    radius = w * 0.45f
                )
            )
        }

        content()
    }
}

/**
 * Standard Glassmorphic frosted card container with specular border gradient.
 */
@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassmorphismDefaults.DefaultCornerRadius),
    borderWidth: Dp = GlassmorphismDefaults.DefaultBorderWidth,
    glowColor: Color? = null,
    content: @Composable () -> Unit
) {
    val isDark = isSystemInDarkTheme() || ThemeState.currentMode == ThemeMode.DARK

    val surfaceGradient = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1E293B).copy(alpha = 0.70f),
                Color(0xFF0F172A).copy(alpha = 0.85f)
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.82f),
                Color(0xFFF8FAFC).copy(alpha = 0.68f)
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }

    val borderGradient = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                (glowColor ?: Color.White).copy(alpha = 0.35f),
                Color.White.copy(alpha = 0.08f),
                (glowColor ?: Color(0xFF38BDF8)).copy(alpha = 0.20f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.90f),
                Color.White.copy(alpha = 0.45f),
                (glowColor ?: EmeraldPrimary).copy(alpha = 0.30f)
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 4.dp else 6.dp,
                shape = shape,
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color(0xFF64748B).copy(alpha = 0.15f),
                spotColor = glowColor?.copy(alpha = 0.25f) ?: Color.Transparent
            )
            .clip(shape)
            .background(surfaceGradient)
            .border(BorderStroke(borderWidth, borderGradient), shape)
    ) {
        content()
    }
}

/**
 * Pill-shaped glassmorphic badge for percentages, statuses, and tags.
 */
@Composable
fun GlassmorphicBadge(
    modifier: Modifier = Modifier,
    accentColor: Color = EmeraldPrimary,
    shape: Shape = RoundedCornerShape(12.dp),
    content: @Composable () -> Unit
) {
    val isDark = isSystemInDarkTheme() || ThemeState.currentMode == ThemeMode.DARK

    val bgBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = if (isDark) 0.20f else 0.15f),
            accentColor.copy(alpha = if (isDark) 0.08f else 0.05f)
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = if (isDark) 0.6f else 0.5f),
            accentColor.copy(alpha = 0.2f)
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.dp, borderBrush), shape)
    ) {
        content()
    }
}
