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
 * Glassmorphic Design Helpers for Jetpack Compose.
 * Uses Mobile Banking Color System.
 */
object GlassmorphismDefaults {
    val DefaultCornerRadius: Dp = 20.dp
    val DefaultBorderWidth: Dp = 1.dp

    // Recharts styling color palette redirected to Mobile Banking Tokens
    val RechartsSpending = ExpenseLight
    val RechartsLimit = Primary600
    val RechartsOverLimit = ExpenseLight
    val RechartsSafe = IncomeLight
    val RechartsReferenceLine = ChartPurple
    val RechartsGoal = ChartTeal
}

/**
 * Renders glowing ambient color orbs behind content using mobile banking palette.
 */
@Composable
fun GlassmorphicBackgroundOrbs(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = AppTheme.colors
    val isDark = colors.isDark

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Orb 1: Primary brand glow top right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) colors.primary900 else colors.primary100).copy(alpha = if (isDark) 0.30f else 0.40f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.12f),
                    radius = w * 0.55f
                )
            )

            // Orb 2: Primary blue glow center left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.primary500.copy(alpha = if (isDark) 0.15f else 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.1f, h * 0.42f),
                    radius = w * 0.6f
                )
            )

            // Orb 3: Chart Teal glow bottom right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ChartTeal.copy(alpha = if (isDark) 0.12f else 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.9f, h * 0.78f),
                    radius = w * 0.5f
                )
            )

            // Orb 4: Subtle warm accent glow top left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.warning.copy(alpha = if (isDark) 0.08f else 0.10f),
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
 * Standard Glassmorphic frosted card container using banking surface and outline tokens.
 */
@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassmorphismDefaults.DefaultCornerRadius),
    borderWidth: Dp = GlassmorphismDefaults.DefaultBorderWidth,
    glowColor: Color? = null,
    content: @Composable () -> Unit
) {
    val colors = AppTheme.colors
    val isDark = colors.isDark

    val surfaceGradient = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                colors.surface.copy(alpha = 0.90f),
                colors.surfaceVariant.copy(alpha = 0.85f)
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                colors.surface.copy(alpha = 0.95f),
                colors.surfaceVariant.copy(alpha = 0.90f)
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }

    val borderGradient = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                colors.outline,
                colors.outline.copy(alpha = 0.50f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                colors.outline,
                colors.outline.copy(alpha = 0.60f)
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 2.dp else 4.dp,
                shape = shape,
                ambientColor = colors.outline.copy(alpha = 0.20f),
                spotColor = glowColor?.copy(alpha = 0.15f) ?: Color.Transparent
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
    accentColor: Color = MaterialTheme.colorScheme.primary,
    shape: Shape = RoundedCornerShape(12.dp),
    content: @Composable () -> Unit
) {
    val isDark = AppTheme.colors.isDark

    val bgBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = if (isDark) 0.16f else 0.12f),
            accentColor.copy(alpha = if (isDark) 0.08f else 0.05f)
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = if (isDark) 0.5f else 0.4f),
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
