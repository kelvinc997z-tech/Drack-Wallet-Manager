package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BudgetItem
import com.example.report.PdfReportGenerator
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.ColorExpense
import com.example.ui.theme.ColorIncome
import com.example.ui.theme.ColorWarning
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassmorphicBadge
import com.example.ui.theme.GlassmorphicCard
import com.example.ui.theme.GlassmorphismDefaults

data class CategoryBudgetComparison(
    val category: String,
    val spent: Double,
    val limit: Double,
    val percentage: Float,
    val isOver: Boolean
)

/**
 * High-fidelity Recharts-style Data Visualization Component
 * Visualizes monthly spending categories vs set limits with dual grouped bars,
 * grid lines, reference lines, and interactive frosted-glass tooltips.
 */
@Composable
fun RechartsBudgetOverviewChart(
    budgets: List<BudgetItem>,
    categoryExpenses: Map<String, Double>,
    totalBudgetLimit: Double,
    totalBudgetSpent: Double,
    modifier: Modifier = Modifier
) {
    // Build comparison list for categories that have budgets or expenses
    val allCategories = (budgets.map { it.category } + categoryExpenses.keys)
        .distinct()
        .filter { it != "Semua Kategori" }

    val comparisonList = remember(budgets, categoryExpenses) {
        allCategories.map { cat ->
            val spent = categoryExpenses[cat] ?: 0.0
            val limit = budgets.find { it.category == cat }?.monthlyLimit ?: 0.0
            val pct = if (limit > 0) (spent / limit).toFloat() else if (spent > 0) 1.5f else 0f
            CategoryBudgetComparison(
                category = cat,
                spent = spent,
                limit = limit,
                percentage = pct,
                isOver = limit > 0 && spent > limit
            )
        }.sortedByDescending { maxOf(it.spent, it.limit) }
    }

    // Selected category for the interactive Recharts Tooltip
    var selectedComparison by remember {
        mutableStateOf(comparisonList.firstOrNull())
    }

    val maxVal = remember(comparisonList) {
        val highest = comparisonList.maxOfOrNull { maxOf(it.spent, it.limit) } ?: 1000000.0
        if (highest <= 0.0) 1000000.0 else highest * 1.15
    }

    GlassmorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recharts_budget_overview_card"),
        glowColor = GlassmorphismDefaults.RechartsLimit
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Recharts Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        GlassmorphismDefaults.RechartsLimit.copy(alpha = 0.25f),
                                        GlassmorphismDefaults.RechartsSpending.copy(alpha = 0.25f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoGraph,
                            contentDescription = null,
                            tint = GlassmorphismDefaults.RechartsLimit,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Grafik Recharts: Belanja vs Batas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Visualisasi perbandingan per kategori",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Status chip
                val overCount = comparisonList.count { it.isOver }
                GlassmorphicBadge(
                    accentColor = if (overCount > 0) ColorExpense else EmeraldPrimary
                ) {
                    Text(
                        text = if (overCount > 0) "$overCount Over-Budget" else "Semua Terkendali",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (overCount > 0) ColorExpense else EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Recharts Interactive Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Spending Legend
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(GlassmorphismDefaults.RechartsSpending)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pengeluaran (Realisasi)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Limit Legend
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(GlassmorphismDefaults.RechartsLimit)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Batas Anggaran",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Reference benchmark
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(2.dp)
                            .background(GlassmorphismDefaults.RechartsReferenceLine)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Threshold",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Recharts Chart Container with Grid & Dual-Bars
            if (comparisonList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada data transaksi atau anggaran untuk divisualisasikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    // Background Recharts Grid Lines & Reference Line Canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height - 35f // leave space for category labels

                        val strokeEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                        // 3 Horizontal Grid lines (25%, 50%, 75%)
                        for (i in 1..3) {
                            val y = h * (i / 4f)
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.15f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.5f,
                                pathEffect = strokeEffect
                            )
                        }

                        // Reference Line (100% boundary / safe threshold)
                        val refY = h * 0.2f
                        drawLine(
                            color = GlassmorphismDefaults.RechartsReferenceLine.copy(alpha = 0.45f),
                            start = Offset(0f, refY),
                            end = Offset(w, refY),
                            strokeWidth = 2f,
                            pathEffect = strokeEffect
                        )
                    }

                    // Horizontal Scrollable Bars Area
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        comparisonList.forEach { comp ->
                            val isSelected = selectedComparison?.category == comp.category

                            val spentRatio = (comp.spent / maxVal).coerceIn(0.0, 1.0).toFloat()
                            val limitRatio = (comp.limit / maxVal).coerceIn(0.0, 1.0).toFloat()

                            val animatedSpentRatio by animateFloatAsState(
                                targetValue = spentRatio,
                                animationSpec = tween(700),
                                label = "spent_ratio"
                            )
                            val animatedLimitRatio by animateFloatAsState(
                                targetValue = limitRatio,
                                animationSpec = tween(700),
                                label = "limit_ratio"
                            )

                            val categoryColor = CategoryColors.getCategoryColor(comp.category)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .width(62.dp)
                                    .clickable { selectedComparison = comp }
                            ) {
                                // Grouped Paired Bars
                                Row(
                                    modifier = Modifier
                                        .height(165.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    // Bar 1: Spent Bar (Recharts Spending)
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .fillMaxHeight(animatedSpentRatio.coerceAtLeast(0.04f))
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        if (comp.isOver) GlassmorphismDefaults.RechartsOverLimit else GlassmorphismDefaults.RechartsSpending,
                                                        categoryColor.copy(alpha = 0.75f)
                                                    )
                                                )
                                            )
                                            .border(
                                                width = if (isSelected) 1.5.dp else 0.dp,
                                                color = Color.White,
                                                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                            )
                                    )

                                    Spacer(modifier = Modifier.width(4.dp))

                                    // Bar 2: Limit Bar (Recharts Limit)
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .fillMaxHeight(animatedLimitRatio.coerceAtLeast(0.04f))
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        GlassmorphismDefaults.RechartsLimit.copy(alpha = 0.75f),
                                                        GlassmorphismDefaults.RechartsLimit.copy(alpha = 0.25f)
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = GlassmorphismDefaults.RechartsLimit.copy(alpha = 0.6f),
                                                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Category Label (Truncated nicely)
                                Text(
                                    text = if (comp.category.length > 7) comp.category.take(6) + "…" else comp.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                // Percentage Pill
                                Text(
                                    text = "${(comp.percentage * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (comp.isOver) ColorExpense else if (comp.percentage >= 0.8f) ColorWarning else EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Recharts Frosted Tooltip
            selectedComparison?.let { comp ->
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    GlassmorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        shape = RoundedCornerShape(16.dp),
                        borderWidth = 1.dp,
                        glowColor = if (comp.isOver) ColorExpense else EmeraldPrimary
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(CategoryColors.getCategoryColor(comp.category))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = comp.category,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                GlassmorphicBadge(
                                    accentColor = if (comp.isOver) ColorExpense else if (comp.percentage >= 0.8f) ColorWarning else EmeraldPrimary
                                ) {
                                    Text(
                                        text = if (comp.isOver) "OVER LIMIT" else if (comp.percentage >= 0.8f) "WASPADA" else "TERKONTROL",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp,
                                        color = if (comp.isOver) ColorExpense else if (comp.percentage >= 0.8f) ColorWarning else EmeraldPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Realisasi Belanja", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        PdfReportGenerator.formatRupiah(comp.spent),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GlassmorphismDefaults.RechartsSpending
                                    )
                                }
                                Column {
                                    Text("Batas Anggaran", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        if (comp.limit > 0) PdfReportGenerator.formatRupiah(comp.limit) else "Belum diatur",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GlassmorphismDefaults.RechartsLimit
                                    )
                                }
                                Column {
                                    Text("Sisa / Selisih", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val diff = comp.limit - comp.spent
                                    Text(
                                        text = (if (diff >= 0) "+ " else "- ") + PdfReportGenerator.formatRupiah(kotlin.math.abs(diff)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (diff >= 0) ColorIncome else ColorExpense
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
