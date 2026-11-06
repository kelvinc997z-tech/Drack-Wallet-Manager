package com.example.moneymanager

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

/**
 * Interactive D3 / Recharts-style Line and Area Chart for 30-Day Expense Trends.
 * Features:
 * - Smooth Monotone Cubic Bézier spline curve
 * - Neon horizontal gradient line stroke
 * - Soft translucent vertical gradient area fill
 * - Touch scrubbing with dynamic tooltip and snap indicator dot
 * - Y-axis guidelines and X-axis date milestones
 */
@Composable
fun ExpenseTrendLineChart(
    trends: List<MainViewModel.DailyExpenseTrend>,
    modifier: Modifier = Modifier
) {
    if (trends.isEmpty()) return

    val total30Days = remember(trends) { trends.sumOf { it.amount } }
    val avgPerDay = remember(trends) { if (trends.isNotEmpty()) total30Days / trends.size else 0L }
    val maxDaily = remember(trends) { trends.maxOfOrNull { it.amount } ?: 0L }
    val peakDay = remember(trends) { trends.maxByOrNull { it.amount } }

    // Interactive scrub state: selected index (0..29) or null
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    val activeItem = selectedIndex?.let { trends.getOrNull(it) }

    GlassCard(modifier = modifier.fillMaxWidth().testTag("expense_trend_line_chart")) {
        // Top Header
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
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Sky.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📈", fontSize = 16.sp)
                }
                Column {
                    Text(
                        text = "Tren Pengeluaran 30 Hari",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Visualisasi D3 / Recharts style",
                        color = Dim,
                        fontSize = 11.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF818CF8).copy(alpha = 0.18f))
                    .border(1.dp, Color(0xFF818CF8).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Area & Curve",
                    color = Color(0xFFA5B4FC),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Summary Metric Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Text("Total 30 Hari", color = Dim, fontSize = 10.sp)
                    Text(
                        text = total30Days.rp(),
                        color = Coral,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Text("Rata-rata/Hari", color = Dim, fontSize = 10.sp)
                    Text(
                        text = avgPerDay.rp(),
                        color = Sky,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            if (peakDay != null && peakDay.amount > 0) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column {
                        Text("Puncak (${peakDay.dayLabel})", color = Dim, fontSize = 10.sp)
                        Text(
                            text = peakDay.amount.rp(),
                            color = Color(0xFFFBBF24),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Interactive Floating Tooltip Pill (Recharts Tooltip)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            contentAlignment = Alignment.Center
        ) {
            if (activeItem != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF1E293B).copy(alpha = 0.95f))
                        .border(1.dp, Sky.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "📅 ${activeItem.fullDateLabel}",
                        color = Dim,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "·",
                        color = Dim,
                        fontSize = 11.sp
                    )
                    Text(
                        text = activeItem.amount.rp(),
                        color = if (activeItem.amount > 0) Coral else Mint,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            } else {
                Text(
                    text = "💡 Sentuh atau geser grafik untuk melihat detail per hari",
                    color = Dim.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Canvas Chart Area
        val safeMax = max(maxDaily, 100_000L).toFloat()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0F172A).copy(alpha = 0.6f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .pointerInput(trends) {
                    detectTapGestures(
                        onPress = { offset ->
                            val itemWidth = size.width / trends.size.toFloat()
                            val idx = (offset.x / itemWidth).toInt().coerceIn(0, trends.size - 1)
                            selectedIndex = idx
                        }
                    )
                }
                .pointerInput(trends) {
                    detectDragGestures(
                        onDrag = { change, _ ->
                            change.consume()
                            val itemWidth = size.width / trends.size.toFloat()
                            val idx = (change.position.x / itemWidth).toInt().coerceIn(0, trends.size - 1)
                            selectedIndex = idx
                        },
                        onDragEnd = {
                            // keep selected for a moment or until next tap
                        }
                    )
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val n = trends.size
                if (n < 2) return@Canvas

                val stepX = width / (n - 1).toFloat()

                // 1. Horizontal Grid Lines (0%, 50%, 100%)
                val gridY0 = height
                val gridY50 = height * 0.5f
                val gridY100 = 0f

                val gridEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, gridY100),
                    end = Offset(width, gridY100),
                    strokeWidth = 1f,
                    pathEffect = gridEffect
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, gridY50),
                    end = Offset(width, gridY50),
                    strokeWidth = 1f,
                    pathEffect = gridEffect
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.12f),
                    start = Offset(0f, gridY0),
                    end = Offset(width, gridY0),
                    strokeWidth = 1.5f
                )

                // Calculate (x, y) coordinates for all 30 points
                val points = trends.mapIndexed { index, item ->
                    val x = index * stepX
                    // Invert Y: 0 amount is at height (bottom), safeMax is at top (0)
                    val normalized = (item.amount.toFloat() / safeMax).coerceIn(0f, 1f)
                    val y = height - (normalized * (height - 12f))
                    Offset(x, y)
                }

                // 2. Monotone Cubic Bézier Spline Path
                val curvePath = Path()
                curvePath.moveTo(points.first().x, points.first().y)

                for (i in 0 until points.size - 1) {
                    val p0 = if (i > 0) points[i - 1] else points[i]
                    val p1 = points[i]
                    val p2 = points[i + 1]
                    val p3 = if (i + 2 < points.size) points[i + 2] else p2

                    // Monotone cubic control points
                    val ctrl1X = p1.x + (p2.x - p0.x) / 6f
                    val ctrl1Y = p1.y + (p2.y - p0.y) / 6f
                    val ctrl2X = p2.x - (p3.x - p1.x) / 6f
                    val ctrl2Y = p2.y - (p3.y - p1.y) / 6f

                    curvePath.cubicTo(ctrl1X, ctrl1Y, ctrl2X, ctrl2Y, p2.x, p2.y)
                }

                // 3. Area Gradient Fill (Underneath the curve)
                val areaPath = Path().apply {
                    addPath(curvePath)
                    lineTo(width, height)
                    lineTo(0f, height)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Sky.copy(alpha = 0.35f),
                            Color(0xFF818CF8).copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = height
                    )
                )

                // 4. Line Stroke (Horizontal Gradient from Sky to Indigo to Coral)
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Sky, Color(0xFF818CF8), Coral),
                        startX = 0f,
                        endX = width
                    ),
                    style = Stroke(
                        width = 3.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // 5. Interactive Scrub Highlight (Line & Dot)
                selectedIndex?.let { idx ->
                    if (idx in points.indices) {
                        val pt = points[idx]

                        // Vertical guide line
                        drawLine(
                            color = Sky.copy(alpha = 0.8f),
                            start = Offset(pt.x, 0f),
                            end = Offset(pt.x, height),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )

                        // Outer pulsing halo
                        drawCircle(
                            color = Sky.copy(alpha = 0.30f),
                            radius = 11.dp.toPx(),
                            center = pt
                        )

                        // Inner solid dot
                        drawCircle(
                            color = Color(0xFF04213B),
                            radius = 6.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = Coral,
                            radius = 4.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // X-Axis Milestone Dates
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = trends.firstOrNull()?.dayLabel ?: "-30h",
                color = Dim,
                fontSize = 10.sp
            )
            Text(
                text = trends.getOrNull(10)?.dayLabel ?: "-20h",
                color = Dim,
                fontSize = 10.sp
            )
            Text(
                text = trends.getOrNull(20)?.dayLabel ?: "-10h",
                color = Dim,
                fontSize = 10.sp
            )
            Text(
                text = "Hari Ini",
                color = Sky,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}
