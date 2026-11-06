package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.report.PdfReportGenerator
import com.example.ui.theme.AppTheme
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.ColorExpense
import com.example.ui.theme.ColorIncome
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LuxuryCardGradient
import java.util.Calendar

@Composable
fun LuxuryWalletCard(
    totalBalance: Double,
    totalIncome: Double,
    totalExpense: Double,
    savingsRate: Float,
    monthName: String,
    modifier: Modifier = Modifier
) {
    var isBalanceVisible by remember { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.headerGradient)
        ) {
            // Background Decorative Canvas Art (Fintech subtle watermarks)
            val colors = AppTheme.colors
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Radial ambient shine
                drawCircle(
                    color = colors.primary500.copy(alpha = 0.20f),
                    radius = w * 0.45f,
                    center = Offset(w * 0.9f, h * 0.2f)
                )
                drawCircle(
                    color = colors.primary100.copy(alpha = 0.15f),
                    radius = w * 0.35f,
                    center = Offset(w * 0.1f, h * 0.9f)
                )

                // Concentric geometric lines
                drawCircle(
                    color = colors.onPrimary.copy(alpha = 0.08f),
                    radius = 120.dp.toPx(),
                    center = Offset(w * 0.85f, h * 0.3f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = colors.onPrimary.copy(alpha = 0.04f),
                    radius = 160.dp.toPx(),
                    center = Offset(w * 0.85f, h * 0.3f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                // Top row: Brand & EMV Chip + Contactless
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.warning, // Gold Chip
                            modifier = Modifier
                                .size(width = 34.dp, height = 24.dp)
                                .border(0.5.dp, colors.warningText, RoundedCornerShape(6.dp))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(20.dp, 14.dp)) {
                                    drawLine(
                                        color = colors.warningText,
                                        start = Offset(0f, size.height / 2),
                                        end = Offset(size.width, size.height / 2),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    drawLine(
                                        color = colors.warningText,
                                        start = Offset(size.width / 2, 0f),
                                        end = Offset(size.width / 2, size.height),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = "Contactless",
                            tint = colors.onPrimary.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "DRACK ENTERPRISE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppTheme.colors.onPrimary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Balance section with privacy eye toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Saldo Bersih ($monthName)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                    IconButton(
                        onClick = { isBalanceVisible = !isBalanceVisible },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = if (isBalanceVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Sembunyikan Saldo",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isBalanceVisible) PdfReportGenerator.formatRupiah(totalBalance) else "Rp ••••••••••",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom Cashflow Split (Glassmorphism Pods)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pemasukan Pod
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AppTheme.colors.incomeContainer,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = null,
                                        tint = AppTheme.colors.income,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Pemasukan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = if (isBalanceVisible) PdfReportGenerator.formatRupiah(totalIncome) else "••••••",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Pengeluaran Pod
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AppTheme.colors.expenseContainer,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = null,
                                        tint = AppTheme.colors.expense,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Pengeluaran",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = if (isBalanceVisible) PdfReportGenerator.formatRupiah(totalExpense) else "••••••",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Enterprise Audit Series Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CORPORATE AUDIT ID: #DK-9842",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.5f),
                        letterSpacing = 1.sp,
                        fontSize = 9.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AppTheme.colors.incomeContainer,
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, AppTheme.colors.income.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "RETENSI DANA: ${(savingsRate * 100).toInt()}%",
                            color = AppTheme.colors.income,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    categoryExpenses: Map<String, Double>,
    totalExpense: Double,
    modifier: Modifier = Modifier
) {
    if (categoryExpenses.isEmpty() || totalExpense <= 0) return

    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 900),
        label = "donutProgress"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Alokasi Pengeluaran",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${categoryExpenses.size} Kategori",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Donut Canvas with Center Info
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Canvas(modifier = Modifier.size(160.dp)) {
                    val stroke = 22.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset(stroke / 2, stroke / 2)
                    val arcSize = Size(diameter, diameter)

                    var startAngle = -90f
                    categoryExpenses.entries.sortedByDescending { it.value }.forEach { (cat, amount) ->
                        val sweep = ((amount / totalExpense) * 360f).toFloat() * animatedProgress
                        val color = CategoryColors.getCategoryColor(cat)

                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep - 1.5f, // slight gap
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        startAngle += sweep
                    }
                }

                // Center Text
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Total Pengeluaran",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                    Text(
                        text = PdfReportGenerator.formatRupiah(totalExpense),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Legend Grid / Horizontal List
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                categoryExpenses.entries.sortedByDescending { it.value }.forEach { (cat, amount) ->
                    val color = CategoryColors.getCategoryColor(cat)
                    val pct = ((amount / totalExpense) * 100).toInt()

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = color.copy(alpha = 0.08f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$cat ($pct%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyCashflowBarChart(
    transactions: List<TransactionItem>,
    modifier: Modifier = Modifier
) {
    if (transactions.isEmpty()) return

    // Aggregate by Day of Month
    val cal = Calendar.getInstance()
    val dailyIncome = mutableMapOf<Int, Double>()
    val dailyExpense = mutableMapOf<Int, Double>()

    transactions.forEach { tx ->
        cal.timeInMillis = tx.dateMillis
        val day = cal.get(Calendar.DAY_OF_MONTH)
        if (tx.type == TransactionType.INCOME) {
            dailyIncome[day] = (dailyIncome[day] ?: 0.0) + tx.amount
        } else {
            dailyExpense[day] = (dailyExpense[day] ?: 0.0) + tx.amount
        }
    }

    val maxAmount = maxOf(
        dailyIncome.values.maxOrNull() ?: 1.0,
        dailyExpense.values.maxOrNull() ?: 1.0,
        50000.0
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Aktivitas Arus Kas Harian",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Grafik pergerakan harian pemasukan & pengeluaran",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AppTheme.colors.income))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Masuk", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AppTheme.colors.expense))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Keluar", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                    }
                }
            }

            // Scrollable Daily Bars
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (day in 1..31) {
                    val inc = dailyIncome[day] ?: 0.0
                    val exp = dailyExpense[day] ?: 0.0
                    val hasActivity = inc > 0 || exp > 0

                    val incHeightRatio = (inc / maxAmount).coerceIn(0.0, 1.0).toFloat()
                    val expHeightRatio = (exp / maxAmount).coerceIn(0.0, 1.0).toFloat()

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.width(18.dp)
                    ) {
                        // Bars Pair
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.height(80.dp)
                        ) {
                            // Income bar
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height((80 * incHeightRatio).coerceAtLeast(if (inc > 0) 6f else 2f).dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(if (inc > 0) AppTheme.colors.income else Color.Transparent)
                            )
                            // Expense bar
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height((80 * expHeightRatio).coerceAtLeast(if (exp > 0) 6f else 2f).dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(if (exp > 0) AppTheme.colors.expense else Color.Transparent)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "$day",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = if (hasActivity) FontWeight.Bold else FontWeight.Normal,
                            color = if (hasActivity) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}
