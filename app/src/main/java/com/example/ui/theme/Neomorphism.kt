package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Neomorphism (Soft UI) Design System for DRACK Wallet Manager.
 * Provides soft tactile surfaces, extruded (convex) cards, sunken (concave) inputs,
 * dual light/dark shadows, and smooth rounded pill contours.
 */

// Core Soft UI Color Tokens redirected to Mobile Banking Neutral Palette
val SoftUiBgLight = NeutralLightBackground
val SoftUiSurfaceLight = NeutralLightSurface
val SoftUiHighlightLight = NeutralLightSurface
val SoftUiShadowLight = NeutralLightOutline.copy(alpha = 0.55f)
val SoftUiInsetLight = NeutralLightSurfaceVariant

val SoftUiBgDark = NeutralDarkBackground
val SoftUiSurfaceDark = NeutralDarkSurface
val SoftUiHighlightDark = NeutralDarkSurfaceVariant.copy(alpha = 0.65f)
val SoftUiShadowDark = NeutralDarkBackground.copy(alpha = 0.9f)
val SoftUiInsetDark = NeutralDarkSurfaceVariant

@Composable
fun isNeumorphicDark(): Boolean {
    return MaterialTheme.colorScheme.background.red < 0.3f
}

/**
 * Tactile Extruded Neomorphic Card (Convex Surface)
 */
@Composable
fun NeumorphicCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 6.dp,
    isPressed: Boolean = false,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color? = null,
    borderStroke: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isNeumorphicDark()
    val bg = backgroundColor ?: if (isDark) SoftUiSurfaceDark else SoftUiSurfaceLight
    val highlight = if (isDark) SoftUiHighlightDark else SoftUiHighlightLight
    val shadowColor = if (isDark) SoftUiShadowDark else SoftUiShadowLight

    val interactionSource = remember { MutableInteractionSource() }
    val pressedState by interactionSource.collectIsPressedAsState()
    val effectivelyPressed = isPressed || pressedState

    val animatedElevation by animateFloatAsState(
        targetValue = if (effectivelyPressed) 1f else elevation.value,
        animationSpec = tween(durationMillis = 150),
        label = "neumorphic_elevation"
    )

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .drawBehind {
                val offsetPx = animatedElevation * density
                // 1. Bottom-right dark drop shadow
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(offsetPx * 0.7f, offsetPx * 0.7f),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx(), 18.dp.toPx())
                )
                // 2. Top-left light reflection highlight
                drawRoundRect(
                    color = highlight,
                    topLeft = Offset(-offsetPx * 0.7f, -offsetPx * 0.7f),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx(), 18.dp.toPx())
                )
            }
            .clip(shape)
            .background(
                if (effectivelyPressed) {
                    Brush.verticalGradient(
                        colors = listOf(
                            if (isDark) SoftUiInsetDark else SoftUiInsetLight,
                            bg
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            if (isDark) bg.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.7f),
                            bg
                        )
                    )
                }
            )
            .then(
                if (borderStroke) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                highlight.copy(alpha = 0.6f),
                                shadowColor.copy(alpha = 0.2f)
                            )
                        ),
                        shape = shape
                    )
                } else Modifier
            )
            .then(clickableMod)
    ) {
        content()
    }
}

/**
 * Sunken / Concave Neomorphic Inset Container (e.g. for Text Inputs, Search Bars)
 */
@Composable
fun NeumorphicInset(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isNeumorphicDark()
    val insetBg = if (isDark) SoftUiInsetDark else SoftUiInsetLight
    val shadowColor = if (isDark) SoftUiShadowDark.copy(alpha = 0.6f) else SoftUiShadowLight.copy(alpha = 0.45f)
    val highlightColor = if (isDark) SoftUiHighlightDark.copy(alpha = 0.3f) else SoftUiHighlightLight.copy(alpha = 0.7f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(insetBg)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        shadowColor,
                        highlightColor
                    )
                ),
                shape = shape
            )
    ) {
        content()
    }
}

/**
 * Tactile Neomorphic Push Button
 */
@Composable
fun NeumorphicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    accentColor: Color = EmeraldPrimary,
    elevation: Dp = 5.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isNeumorphicDark()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val shadow = if (isDark) SoftUiShadowDark else SoftUiShadowLight
    val highlight = if (isDark) SoftUiHighlightDark else SoftUiHighlightLight

    val currentElevation by animateFloatAsState(
        targetValue = if (isPressed) 1f else elevation.value,
        animationSpec = tween(durationMillis = 100),
        label = "btn_elevation"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .drawBehind {
                val off = currentElevation * density
                drawRoundRect(
                    color = shadow,
                    topLeft = Offset(off * 0.75f, off * 0.75f),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx(), 16.dp.toPx())
                )
                drawRoundRect(
                    color = highlight,
                    topLeft = Offset(-off * 0.75f, -off * 0.75f),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx(), 16.dp.toPx())
                )
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (isPressed) {
                        listOf(accentColor.copy(alpha = 0.85f), accentColor)
                    } else {
                        listOf(accentColor, accentColor.copy(alpha = 0.9f))
                    }
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Circular Neomorphic Tactile Icon Button
 */
@Composable
fun NeumorphicIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    backgroundColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isNeumorphicDark()
    val bg = backgroundColor ?: if (isDark) SoftUiSurfaceDark else SoftUiSurfaceLight
    val shadow = if (isDark) SoftUiShadowDark else SoftUiShadowLight
    val highlight = if (isDark) SoftUiHighlightDark else SoftUiHighlightLight

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .size(size)
            .minimumInteractiveComponentSize()
            .drawBehind {
                val off = if (isPressed) 1.dp.toPx() else 3.5.dp.toPx()
                drawCircle(
                    color = shadow,
                    radius = (size.toPx() / 2f),
                    center = Offset(center.x + off, center.y + off)
                )
                drawCircle(
                    color = highlight,
                    radius = (size.toPx() / 2f),
                    center = Offset(center.x - off, center.y - off)
                )
            }
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(highlight.copy(alpha = 0.7f), shadow.copy(alpha = 0.2f))
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Neomorphic Pill Tag / Segment Filter
 */
@Composable
fun NeumorphicPill(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = EmeraldPrimary
) {
    val isDark = isNeumorphicDark()
    val surface = if (isDark) SoftUiSurfaceDark else SoftUiSurfaceLight
    val highlight = if (isDark) SoftUiHighlightDark else SoftUiHighlightLight
    val shadow = if (isDark) SoftUiShadowDark else SoftUiShadowLight

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (isSelected) {
                    Brush.verticalGradient(
                        colors = listOf(selectedColor, selectedColor.copy(alpha = 0.85f))
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(surface, if (isDark) SoftUiInsetDark else SoftUiInsetLight)
                    )
                }
            )
            .border(
                width = 1.dp,
                color = if (isSelected) Color.White.copy(alpha = 0.4f) else shadow.copy(alpha = 0.3f),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text = text,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
            fontSize = 12.sp
        )
    }
}
