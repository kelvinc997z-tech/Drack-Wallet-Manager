package com.example.moneymanager

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.PdfReportGenerator
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ExpenseAnalyticsScreen(
    s: UiState,
    vm: MainViewModel,
    onNavigateToAddTx: () -> Unit = {}
) {
    val context = LocalContext.current
    val monthName = s.month.month.getDisplayName(TextStyle.FULL, Locale("id", "ID"))
        .replaceFirstChar { it.uppercase() } + " " + s.month.year

    val categoryExpenses = remember(s.monthTx) {
        vm.getCategoryExpenses(s.monthTx)
    }

    val aiState by vm.aiState.collectAsState()
    val trend30Days by vm.expenseTrend30Days.collectAsState()
    var selectedCategory by remember { mutableStateOf<CategoryExpenseItem?>(null) }

    var isGeneratingPdf by remember { mutableStateOf(false) }
    var pdfResult by remember { mutableStateOf<PdfReportGenerator.GeneratedPdfResult?>(null) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    // Clear selected category if month changes or not found in new data
    LaunchedEffect(s.month) {
        selectedCategory = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_analytics_screen"),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Analisis Pengeluaran",
                        color = appTextPrimary(),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Visualisasi Kategori & AI Insights",
                        color = appTextDim(),
                        fontSize = 12.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Sky.copy(alpha = 0.15f))
                            .border(1.dp, Sky.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable {
                                isGeneratingPdf = true
                                try {
                                    val res = PdfReportGenerator.generateAndDownloadMonthlyReport(
                                        context = context,
                                        monthTitle = monthName,
                                        txs = s.monthTx,
                                        totalIncome = s.income,
                                        totalExpense = s.expense
                                    )
                                    pdfResult = res
                                } catch (e: Exception) {
                                    pdfError = e.localizedMessage ?: "Gagal membuat dokumen PDF."
                                } finally {
                                    isGeneratingPdf = false
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("btn_quick_pdf_report"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("📄", fontSize = 12.sp)
                            Text("PDF", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Sky.copy(alpha = 0.15f))
                            .border(1.dp, Sky.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable { onNavigateToAddTx() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+ Catat", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Month Selector
        item {
            MonthNav(s, vm)
        }

        // Monthly Financial Snapshot (Income vs Expense vs Savings)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Pemasukan", color = appTextDim(), fontSize = 11.sp)
                    Text(
                        "+ " + s.income.rp(),
                        color = appIncomeColor(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Pengeluaran", color = appTextDim(), fontSize = 11.sp)
                    Text(
                        "- " + s.expense.rp(),
                        color = appExpenseColor(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassCard(modifier = Modifier.weight(1f)) {
                    val net = s.income - s.expense
                    Text("Arus Kas", color = appTextDim(), fontSize = 11.sp)
                    Text(
                        (if (net >= 0) "+ " else "- ") + kotlin.math.abs(net).rp(),
                        color = if (net >= 0) appIncomeColor() else appExpenseColor(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Feature: Generate & Download PDF Report Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF131E35).copy(alpha = 0.85f))
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(Sky.copy(alpha = 0.5f), Color(0xFF10B981).copy(alpha = 0.35f))
                        ),
                        RoundedCornerShape(20.dp)
                    )
                    .padding(16.dp)
                    .testTag("card_pdf_report_export")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Sky.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("📄", fontSize = 20.sp)
                        }
                        Column {
                            Text(
                                text = "Laporan PDF Bulanan",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ekspor seluruh catatan mutasi $monthName ke file PDF & unduh ke folder Download",
                                color = Dim,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Button(
                        onClick = {
                            isGeneratingPdf = true
                            try {
                                val res = PdfReportGenerator.generateAndDownloadMonthlyReport(
                                    context = context,
                                    monthTitle = monthName,
                                    txs = s.monthTx,
                                    totalIncome = s.income,
                                    totalExpense = s.expense
                                )
                                pdfResult = res
                            } catch (e: Exception) {
                                pdfError = e.localizedMessage ?: "Gagal membuat dokumen PDF."
                            } finally {
                                isGeneratingPdf = false
                            }
                        },
                        modifier = Modifier.testTag("btn_download_pdf_report"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Sky,
                            contentColor = Color(0xFF04213B)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        if (isGeneratingPdf) {
                            CircularProgressIndicator(
                                color = Color(0xFF04213B),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Unduh", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("↓", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Data Visualization: Interactive Donut Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth().testTag("expense_donut_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Proporsi Pengeluaran",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (selectedCategory != null) {
                        Text(
                            text = "Reset pilihan",
                            color = Sky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clickable { selectedCategory = null }
                                .padding(4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (categoryExpenses.isEmpty()) {
                    // Empty state for chart
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.04f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("📊", fontSize = 32.sp)
                            Text(
                                "Belum ada pengeluaran di $monthName",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                "Tambahkan transaksi baru untuk melihat visualisasi grafik donat kategori.",
                                color = Dim,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Interactive Canvas Donut Chart
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DonutChartCanvas(
                            categoryExpenses = categoryExpenses,
                            selected = selectedCategory,
                            onSelect = { selectedCategory = if (selectedCategory == it) null else it }
                        )

                        // Center Data Display
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 48.dp)
                        ) {
                            if (selectedCategory != null) {
                                val item = selectedCategory!!
                                Text(
                                    text = item.category.name,
                                    color = item.category.color,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f%%", item.percentage),
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = item.totalAmount.rp(),
                                    color = Dim,
                                    fontSize = 12.sp
                                )
                            } else {
                                Text(
                                    text = "Total Pengeluaran",
                                    color = Dim,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = s.expense.rp(),
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${categoryExpenses.size} kategori",
                                    color = Sky,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                val propItems = categoryExpenses.map {
                    FinancialProportionItem(
                        categoryId = it.category.id,
                        categoryName = it.category.name,
                        icon = it.category.icon.ifBlank { "🏷️" },
                        color = it.category.color,
                        amount = it.totalAmount,
                        percentage = it.percentage
                    )
                }
                Spacer(Modifier.height(14.dp))
                MultiSegmentLiquidBar(
                    items = propItems,
                    isDark = LocalIsDark.current,
                    onItemClick = { clicked ->
                        selectedCategory = categoryExpenses.firstOrNull { it.category.id == clicked.categoryId }
                    }
                )
            }
        }

        // Category Breakdown Bars & Progress List
        if (categoryExpenses.isNotEmpty()) {
            item {
                Text(
                    text = "Rincian Kategori (${categoryExpenses.size})",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            items(categoryExpenses, key = { it.category.id }) { item ->
                val isSelected = selectedCategory == item
                CategoryExpenseBarCard(
                    item = item,
                    isSelected = isSelected,
                    onClick = {
                        selectedCategory = if (isSelected) null else item
                    }
                )
            }
        }

        // 30-Day Expense Trend Line Chart (Recharts / D3 Style)
        item {
            ExpenseTrendLineChart(trends = trend30Days)
        }

        // AI Financial Analysis Feature (Powered by Gemini via Firebase AI Logic)
        item {
            AiFinancialAnalysisCard(
                s = s,
                monthName = monthName,
                categoryExpenses = categoryExpenses,
                aiState = aiState,
                onAnalyze = {
                    vm.analyzeFinancialHealth(
                        monthName = monthName,
                        income = s.income,
                        expense = s.expense,
                        breakdown = categoryExpenses
                    )
                },
                onReset = {
                    vm.resetAiState()
                }
            )
        }
    }

    // PDF Export Success Dialog
    pdfResult?.let { result ->
        AlertDialog(
            onDismissRequest = { pdfResult = null },
            containerColor = Color(0xFF131D33),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📄", fontSize = 20.sp)
                    Text("Laporan PDF Selesai", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Dokumen PDF pengeluaran $monthName berhasil digenerate dari database Room.",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Nama File:", color = Dim, fontSize = 10.sp)
                            Text(result.fileName, color = Sky, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            if (result.isSavedToDownloads) {
                                Text("✓ Tersimpan di folder Download perangkat", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        PdfReportGenerator.openPdf(context, result.file)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Sky, contentColor = Color(0xFF04213B)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Buka PDF", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            PdfReportGenerator.sharePdf(context, result.file)
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Bagikan", fontSize = 12.sp)
                    }
                    TextButton(
                        onClick = { pdfResult = null }
                    ) {
                        Text("Tutup", color = Dim, fontSize = 12.sp)
                    }
                }
            }
        )
    }

    // PDF Error Dialog
    pdfError?.let { err ->
        AlertDialog(
            onDismissRequest = { pdfError = null },
            containerColor = Color(0xFF131D33),
            title = { Text("Gagal Membuat PDF", color = Coral, fontWeight = FontWeight.Bold) },
            text = { Text(err, color = Color.White) },
            confirmButton = {
                TextButton(onClick = { pdfError = null }) {
                    Text("Tutup", color = Sky)
                }
            }
        )
    }
}

/**
 * Native Jetpack Compose Canvas Donut Chart with responsive animations and segment highlighting
 */
@Composable
fun DonutChartCanvas(
    categoryExpenses: List<CategoryExpenseItem>,
    selected: CategoryExpenseItem?,
    onSelect: (CategoryExpenseItem) -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 800),
        label = "donut_draw_anim"
    )

    Canvas(
        modifier = Modifier
            .size(210.dp)
            .testTag("donut_chart_canvas")
            .clickable {
                // Tapping rotates or clears selection
                if (selected != null) onSelect(selected)
            }
    ) {
        val strokeWidth = 32.dp.toPx()
        val highlightedStrokeWidth = 40.dp.toPx()
        val diameter = size.minDimension - highlightedStrokeWidth
        val topLeft = Offset(
            (size.width - diameter) / 2f,
            (size.height - diameter) / 2f
        )
        val arcSize = Size(diameter, diameter)

        var currentAngle = -90f // Start from 12 o'clock

        // Background track
        drawArc(
            color = Color.White.copy(alpha = 0.05f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth)
        )

        categoryExpenses.forEach { item ->
            val sliceSweep = ((item.percentage / 100f) * 360f) * animatedProgress
            val isCurrentSelected = selected == item
            val isAnySelected = selected != null

            // Slight gap between slices
            val sweepWithGap = if (sliceSweep > 4f) sliceSweep - 2f else sliceSweep

            val sliceColor = if (isCurrentSelected) {
                item.category.color
            } else if (isAnySelected) {
                item.category.color.copy(alpha = 0.28f)
            } else {
                item.category.color
            }

            val currentStroke = if (isCurrentSelected) highlightedStrokeWidth else strokeWidth

            drawArc(
                color = sliceColor,
                startAngle = currentAngle,
                sweepAngle = sweepWithGap,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = currentStroke, cap = StrokeCap.Round)
            )

            currentAngle += sliceSweep
        }
    }
}

/**
 * Breakdown Bar Row for a single category
 */
@Composable
fun CategoryExpenseBarCard(
    item: CategoryExpenseItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = (item.percentage / 100f).coerceIn(0.01f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "bar_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isSelected) item.category.color.copy(alpha = 0.12f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) item.category.color.copy(alpha = 0.7f)
                else Color.White.copy(alpha = 0.12f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("category_bar_${item.category.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circle badge
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(item.category.color.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.category.name.take(1),
                        color = item.category.color,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.category.name,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "${item.count} transaksi",
                        color = Dim,
                        fontSize = 11.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = item.totalAmount.rp(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(item.category.color.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f%%", item.percentage),
                            color = item.category.color,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Progress Bar Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(item.category.color)
                )
            }
        }
    }
}

/**
 * AI Financial Analysis Glass Card powered by Gemini via Firebase AI Logic
 */
@Composable
fun AiFinancialAnalysisCard(
    s: UiState,
    monthName: String,
    categoryExpenses: List<CategoryExpenseItem>,
    aiState: AiAnalysisState,
    onAnalyze: () -> Unit,
    onReset: () -> Unit
) {
    val aiShape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(aiShape)
            .background(Color(0xFF131D33).copy(alpha = 0.85f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Sky.copy(alpha = 0.6f),
                        Color(0xFF8B5CF6).copy(alpha = 0.4f),
                        Color.White.copy(alpha = 0.1f)
                    )
                ),
                aiShape
            )
            .padding(18.dp)
            .testTag("ai_analysis_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header with AI Sparkle badge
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Sky, Color(0xFF8B5CF6))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Gemini",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "AI Analisis Keuangan",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Powered by Gemini 3.8 Flash",
                            color = Sky,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (aiState is AiAnalysisState.Success) {
                    IconButton(
                        onClick = onAnalyze,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Analisis Ulang",
                            tint = Sky,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Divider(color = Color.White.copy(alpha = 0.1f))

            // Body based on state
            when (aiState) {
                is AiAnalysisState.Idle -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Dapatkan ringkasan cerdas pola pengeluaran $monthName, evaluasi arus kas, dan tips penghematan personal yang disesuaikan dengan data riil Anda.",
                            color = Dim,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )

                        Button(
                            onClick = onAnalyze,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("btn_ai_analyze"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Sky,
                                contentColor = Color(0xFF04213B)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Analisis Keuangan Bulan Ini",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                is AiAnalysisState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BouncingBallThinking(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            title = "Gemini sedang berpikir...",
                            subtitle = "Menganalisis rasio pengeluaran per kategori, arus kas, dan menyusun rekomendasi hemat..."
                        )
                        AiAnalysisSkeletonCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_skeleton_screen")
                        )
                    }
                }

                is AiAnalysisState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Badges Row: Health status & savings rate
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val statusColor = when {
                                aiState.healthStatus.contains("Sangat", true) || aiState.healthStatus.contains("Baik", true) -> Mint
                                aiState.healthStatus.contains("Sehat", true) -> Mint
                                aiState.healthStatus.contains("Perlu", true) || aiState.healthStatus.contains("Stabil", true) -> Color(0xFFFBBF24)
                                else -> Coral
                            }

                            // Health Status Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(statusColor.copy(alpha = 0.15f))
                                    .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Status: ${aiState.healthStatus}",
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            // Savings Rate Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Sky.copy(alpha = 0.15f))
                                    .border(1.dp, Sky.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = aiState.savingsRate,
                                    color = Sky,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Executive Summary
                        Text(
                            text = aiState.summary,
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )

                        // Observations Section
                        if (aiState.topCategoryObservations.isNotEmpty()) {
                            Text(
                                text = "Sorotan Pengeluaran:",
                                color = Sky,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            aiState.topCategoryObservations.forEach { obs ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("•", color = Sky, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = obs,
                                        color = Dim,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }

                        // Recommendations Section
                        if (aiState.recommendations.isNotEmpty()) {
                            Text(
                                text = "Saran Penghematan & Tindakan:",
                                color = Mint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            aiState.recommendations.forEachIndexed { idx, rec ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Mint.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            color = Mint,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = rec,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }

                is AiAnalysisState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = Coral,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Analisis Tidak Dapat Dimuat",
                                color = Coral,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }

                        Text(
                            text = aiState.message,
                            color = Dim,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            OutlinedButton(
                                onClick = onAnalyze,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Coba Lagi", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = onReset,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Dim),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Tutup", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shimmer skeleton card for AI Financial Analysis loading state
 */
@Composable
fun AiAnalysisSkeletonCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ai_shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_shimmer_alpha"
    )

    val shimmerColor = Color.White.copy(alpha = alpha)
    val highlightColor = Sky.copy(alpha = alpha * 0.9f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Badges Skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(130.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(highlightColor)
            )
            Box(
                modifier = Modifier
                    .width(90.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(shimmerColor)
            )
        }

        // Summary Lines Skeleton
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.60f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerColor)
            )
        }

        // Section header skeleton
        Box(
            modifier = Modifier
                .width(140.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(highlightColor)
        )

        // Observation Skeleton Cards
        repeat(2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(highlightColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmerColor)
                )
            }
        }

        // Recommendation Skeleton Cards
        repeat(2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Mint.copy(alpha = alpha))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmerColor)
                )
            }
        }
    }
}
