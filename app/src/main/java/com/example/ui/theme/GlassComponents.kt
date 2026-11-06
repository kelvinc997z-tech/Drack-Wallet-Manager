package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * Mobile Banking Design System Glass and Surface Components.
 * Strictly uses AppTheme.colors and MaterialTheme.colorScheme.
 */
object GlassTokens {
    val cornerRadius: Dp = 20.dp
    val blurRadius: Dp = 24.dp
    val borderWidth: Dp = 1.dp
    val glassShape = RoundedCornerShape(cornerRadius)

    val borderBrushDark = Brush.linearGradient(
        colors = listOf(
            NeutralDarkOutline,
            NeutralDarkOutline.copy(alpha = 0.5f)
        ),
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    val borderBrushLight = Brush.linearGradient(
        colors = listOf(
            NeutralLightOutline,
            NeutralLightOutline.copy(alpha = 0.6f)
        ),
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
}

/**
 * Micro-interaction: scale 0.97 bounce on press with smooth spring animation
 */
@Composable
fun Modifier.bounceClick(
    scaleDown: Float = 0.97f,
    onClick: (() -> Unit)? = null
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "bounce_scale"
    )

    return this
        .scale(animatedScale)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else Modifier
        )
}

/**
 * Gradient Mesh Background with subtle, restrained radial gradients for mobile banking.
 * Uses 80% neutral surfaces with conservative brand primary accents.
 */
@Composable
fun GlassmorphicBackground(
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = AppTheme.colors
    val isDark = colors.isDark

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.background,
                            colors.surface,
                            colors.background
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.background,
                            colors.surfaceVariant,
                            colors.background
                        )
                    )
                }
            )
    ) {
        // Restrained, subtle ambient lighting blobs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            if (isDark) {
                // Subtle primary brand glow at top-left
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.primary900.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(width * 0.15f, height * 0.18f),
                        radius = width * 0.70f
                    ),
                    radius = width * 0.70f,
                    center = Offset(width * 0.15f, height * 0.18f)
                )

                // Subtle deep blue glow at middle-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.primary700.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(width * 0.85f, height * 0.45f),
                        radius = width * 0.65f
                    ),
                    radius = width * 0.65f,
                    center = Offset(width * 0.85f, height * 0.45f)
                )
            } else {
                // Light mode subtle primary50 / primary100 ambient blooms
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.primary100.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(width * 0.2f, height * 0.2f),
                        radius = width * 0.6f
                    ),
                    radius = width * 0.6f,
                    center = Offset(width * 0.2f, height * 0.2f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.surfaceVariant.copy(alpha = 0.6f), Color.Transparent),
                        center = Offset(width * 0.8f, height * 0.5f),
                        radius = width * 0.6f
                    ),
                    radius = width * 0.6f,
                    center = Offset(width * 0.8f, height * 0.5f)
                )
            }
        }

        // Haze Source Layer for backdrop blur
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (hazeState != null) Modifier.hazeSource(state = hazeState) else Modifier
                )
        ) {
            content()
        }
    }
}

/**
 * Standard Banking Card component with clean 1dp outline border on surface.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = GlassTokens.glassShape,
    glowColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = AppTheme.colors
    val isDark = colors.isDark
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val borderBrush = if (isDark) GlassTokens.borderBrushDark else GlassTokens.borderBrushLight
    val baseFill = if (isDark) colors.surface else colors.surface

    val hazeModifier = if (supportsBlur && hazeState != null) {
        try {
            Modifier.hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    blurRadius = GlassTokens.blurRadius,
                    tint = HazeTint(baseFill.copy(alpha = if (isDark) 0.85f else 0.92f))
                )
            )
        } catch (_: Throwable) {
            Modifier.background(baseFill)
        }
    } else {
        Modifier.background(baseFill)
    }

    Box(
        modifier = modifier
            .drawBehind {
                if (glowColor != Color.Transparent) {
                    drawRoundRect(
                        color = glowColor.copy(alpha = 0.15f),
                        topLeft = Offset(0f, 4.dp.toPx()),
                        size = size,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx(), 20.dp.toPx())
                    )
                }
            }
            .clip(shape)
            .then(hazeModifier)
            .border(
                width = GlassTokens.borderWidth,
                brush = borderBrush,
                shape = shape
            )
            .then(
                if (onClick != null) Modifier.bounceClick(scaleDown = 0.98f, onClick = onClick) else Modifier
            )
    ) {
        content()
    }
}

/**
 * Banking Pill Button or Interactive Tab
 */
@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectedColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = AppTheme.colors
    val isDark = colors.isDark

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(30.dp))
            .background(
                if (isSelected) {
                    selectedColor.copy(alpha = 0.16f)
                } else {
                    colors.surfaceVariant
                }
            )
            .border(
                width = 1.dp,
                brush = if (isSelected) {
                    Brush.linearGradient(listOf(selectedColor, selectedColor.copy(alpha = 0.5f)))
                } else {
                    if (isDark) GlassTokens.borderBrushDark else GlassTokens.borderBrushLight
                },
                shape = RoundedCornerShape(30.dp)
            )
            .bounceClick(scaleDown = 0.95f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        content()
    }
}
