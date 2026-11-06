package com.example.moneymanager

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

data class FinancialProportionItem(
    val categoryId: String,
    val categoryName: String,
    val icon: String,
    val color: Color,
    val amount: Long,
    val percentage: Float
)

/**
 * Animated Financial Proportion Section with Liquid Wave Fill & Bulging Badges.
 * Features:
 * - Fluid sinusoidal liquid wave filling each proportion gauge
 * - Floating micro-bubbles inside the liquid chamber
 * - Bulging percentage badges with vibrant color glow
 * - Category spending breakdown list with animated progress
 */
@Composable
fun LiquidFinancialProportionCard(
    items: List<FinancialProportionItem>,
    totalExpense: Long,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<FinancialProportionItem?>(null) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_liquid_proportion")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("💧", fontSize = 16.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Proporsi Keuangan",
                            color = appTextPrimary(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Aliran pengeluaran bulan ini",
                        color = appTextDim(),
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Coral.copy(alpha = if (isDark) 0.18f else 0.12f))
                        .border(1.dp, Coral.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = totalExpense.rp(),
                        color = if (isDark) Coral else Color(0xFFDC2626),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (items.isEmpty() || totalExpense <= 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada catatan pengeluaran di periode ini.",
                        color = appTextDim(),
                        fontSize = 12.sp
                    )
                }
            } else {
                // Multi-Segment Liquid Bulge Proportion Bar
                MultiSegmentLiquidBar(
                    items = items.take(5),
                    isDark = isDark,
                    onItemClick = { selectedCategory = it }
                )

                // Category Breakdown Rows
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items.take(5).forEach { item ->
                        val isSelected = selectedCategory?.categoryId == item.categoryId
                        LiquidCategoryProportionRow(
                            item = item,
                            isSelected = isSelected,
                            isDark = isDark,
                            onClick = {
                                selectedCategory = if (isSelected) null else item
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Continuous Liquid Multi-Segment Proportion Bar with Sinusoidal Waves
 */
@Composable
fun MultiSegmentLiquidBar(
    items: List<FinancialProportionItem>,
    isDark: Boolean,
    onItemClick: (FinancialProportionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "liquidBarWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .shadow(6.dp, RoundedCornerShape(14.dp), spotColor = Sky.copy(alpha = 0.3f))
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF07172C) else Color(0xFFE2E8F0))
            .border(1.dp, if (isDark) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            var startX = 0f

            items.forEach { item ->
                val segmentWidth = w * item.percentage.coerceIn(0f, 1f)
                val endX = startX + segmentWidth

                val wavePath = Path().apply {
                    moveTo(startX, 0f)
                    var x = startX
                    while (x <= endX) {
                        val y = sin((x / w * 4f * PI + wavePhase).toDouble()).toFloat() * 2.5.dp.toPx()
                        lineTo(x, (h / 2f) + y)
                        x += 4f
                    }
                    lineTo(endX, h)
                    lineTo(startX, h)
                    close()
                }

                drawPath(
                    path = wavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            item.color.copy(alpha = 0.90f),
                            item.color.copy(alpha = 0.65f)
                        ),
                        startY = 0f,
                        endY = h
                    )
                )

                startX = endX
            }
        }
    }
}

/**
 * Individual Category Proportion Row with Liquid Progress Bar & Bulge Badge
 */
@Composable
fun LiquidCategoryProportionRow(
    item: FinancialProportionItem,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rowWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rowWavePhase"
    )

    val animatedPercent by animateFloatAsState(
        targetValue = item.percentage.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "animatedPercent"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) (if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(item.color.copy(alpha = 0.20f))
                        .border(1.dp, item.color.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item.icon, fontSize = 13.sp)
                }

                Text(
                    text = item.categoryName,
                    color = appTextPrimary(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.amount.rp(),
                    color = appTextPrimary(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                // Bulging Percentage Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(item.color.copy(alpha = if (isDark) 0.25f else 0.16f))
                        .border(1.dp, item.color.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${(item.percentage * 100).toInt()}%",
                        color = if (isDark) item.color else Color(0xFF0F172A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Animated Liquid Wave Fill Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isDark) Color(0xFF091F38) else Color(0xFFE2E8F0))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fillWidth = size.width * animatedPercent
                val h = size.height

                val wavePath = Path().apply {
                    moveTo(0f, 0f)
                    var x = 0f
                    while (x <= fillWidth) {
                        val y = sin((x / fillWidth * 2f * PI + wavePhase).toDouble()).toFloat() * 1.5.dp.toPx()
                        lineTo(x, (h / 2f) + y)
                        x += 4f
                    }
                    lineTo(fillWidth, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            item.color.copy(alpha = 0.75f),
                            item.color
                        ),
                        startX = 0f,
                        endX = fillWidth
                    )
                )
            }
        }
    }
}
