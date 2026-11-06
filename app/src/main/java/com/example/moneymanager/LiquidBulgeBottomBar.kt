package com.example.moneymanager

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class NavBulgeItem(
    val label: String,
    val icon: String,
    val targetTab: Int
)

/**
 * Bottom navigation bar with an organic "Liquid Bulge" effect.
 * The active item is embraced by a fluid upward bezier curve (liquid crest)
 * with a glowing droplet bubble and buoyant icon elevation.
 */
@Composable
fun LiquidBulgeBottomBar(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            NavBulgeItem("Beranda", "🏠", 0),
            NavBulgeItem("Mutasi", "📋", 1),
            NavBulgeItem("Analisis", "📊", 2),
            NavBulgeItem("Kantong", "👛", 3),
            NavBulgeItem("Pasangan", "❤️", 7)
        )
    }

    val selectedIndex = items.indexOfFirst { it.targetTab == currentTab }.coerceAtLeast(0)

    // Animated position of liquid bulge center (0f to 4f)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "bulgeIndex"
    )

    val isDark = LocalIsDark.current
    val barBg = if (isDark) BankSurface.copy(alpha = 0.92f) else Color(0xFFFFFFFF).copy(alpha = 0.94f)
    val liquidColor = if (isDark) BankBlue else Color(0xFF2563EB)
    val liquidGlow = if (isDark) Sky else Color(0xFF60A5FA)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Main Liquid Bar Container
        Box(
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .shadow(12.dp, RoundedCornerShape(32.dp), spotColor = if (isDark) BankBlue.copy(alpha = 0.4f) else Color(0xFF94A3B8))
                .clip(RoundedCornerShape(32.dp))
                .background(barBg)
                .border(1.dp, if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFCBD5E1), RoundedCornerShape(32.dp))
        ) {
            // Liquid Bulge Canvas Background
            Canvas(modifier = Modifier.fillMaxSize()) {
                val totalWidth = size.width
                val tabWidth = totalWidth / items.size
                val bulgeCenterX = (animatedIndex + 0.5f) * tabWidth

                val bulgeRadius = 38.dp.toPx()
                val bulgeHeight = 18.dp.toPx()

                // Draw liquid bulge curve extending upward
                val path = Path().apply {
                    moveTo(0f, 0f)
                    val startX = (bulgeCenterX - bulgeRadius).coerceAtLeast(0f)
                    lineTo(startX, 0f)

                    // Cubic bezier liquid crest
                    cubicTo(
                        bulgeCenterX - bulgeRadius * 0.55f, 0f,
                        bulgeCenterX - bulgeRadius * 0.45f, -bulgeHeight,
                        bulgeCenterX, -bulgeHeight
                    )
                    cubicTo(
                        bulgeCenterX + bulgeRadius * 0.45f, -bulgeHeight,
                        bulgeCenterX + bulgeRadius * 0.55f, 0f,
                        (bulgeCenterX + bulgeRadius).coerceAtMost(totalWidth), 0f
                    )
                    lineTo(totalWidth, 0f)
                    lineTo(totalWidth, size.height)
                    lineTo(0f, size.height)
                    close()
                }

                // Draw glowing liquid droplet around active tab
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            liquidGlow.copy(alpha = if (isDark) 0.35f else 0.25f),
                            Color.Transparent
                        ),
                        center = androidx.compose.ui.geometry.Offset(bulgeCenterX, size.height * 0.45f),
                        radius = bulgeRadius * 1.3f
                    ),
                    center = androidx.compose.ui.geometry.Offset(bulgeCenterX, size.height * 0.45f),
                    radius = bulgeRadius * 1.3f
                )

                // Draw liquid droplet pill behind active icon
                drawCircle(
                    color = liquidColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                    center = androidx.compose.ui.geometry.Offset(bulgeCenterX, size.height * 0.42f),
                    radius = 24.dp.toPx(),
                    style = Fill
                )
            }

            // Interactive Tab Items
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = selectedIndex == index
                    val itemScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 0.95f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                        label = "itemScale"
                    )
                    val itemOffsetY by animateFloatAsState(
                        targetValue = if (isSelected) -4f else 0f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                        label = "itemOffsetY"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) (if (isDark) Sky else Color(0xFF0284C7)) else (if (isDark) Dim else Color(0xFF64748B)),
                        animationSpec = tween(220),
                        label = "labelColor"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onTabSelected(item.targetTab)
                            }
                            .testTag("nav_item_${item.label.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .scale(itemScale)
                                .offset(y = itemOffsetY.dp)
                        ) {
                            Text(
                                text = item.icon,
                                fontSize = if (isSelected) 18.sp else 16.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                color = labelColor,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Tactile Add (+) FAB with Liquid Bounce
        var isFabPressed by remember { mutableStateOf(false) }
        val fabScale by animateFloatAsState(
            targetValue = if (isFabPressed) 0.88f else 1.0f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
            label = "fabScale"
        )

        Box(
            modifier = Modifier
                .size(58.dp)
                .scale(fabScale)
                .shadow(10.dp, CircleShape, spotColor = liquidColor)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            liquidColor,
                            if (isDark) BankBlueMid else Color(0xFF1D4ED8)
                        )
                    )
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                .clickable {
                    onFabClick()
                }
                .testTag("fab_add_tx_liquid"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
