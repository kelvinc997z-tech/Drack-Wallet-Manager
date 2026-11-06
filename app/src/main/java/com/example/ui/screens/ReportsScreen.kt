package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.report.PdfReportGenerator
import com.example.ui.theme.AppTheme
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.GlassAmber
import com.example.ui.theme.GlassCoral
import com.example.ui.theme.GlassMint
import com.example.ui.theme.bounceClick
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.MonthCashflowData
import com.example.ui.viewmodel.MonthFilter
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.atan2

/**
 * Redesigned Reports Screen with Glassmorphism:
 * - Horizontal scrolling chip month filter (no modal dialog)
 * - Canvas donut chart with gradient segments, total in hole, interactive segment tap to highlight and show details below
 * - 6-month bar chart with rounded bars, active month highlighted, and grow-in animation
 * - PDF export card with executive glass styling
 */
@Composable
fun ReportsScreen(
    currentFilter: MonthFilter,
    summary: FinancialSummary,
    transactions: List<TransactionItem>,
    sixMonthCashflow: List<MonthCashflowData> = emptyList(),
    isGeneratingPdf: Boolean,
    lastGeneratedPdf: File?,
    onMonthSelected: ((MonthFilter) -> Unit)? = null,
    onGeneratePdf: () -> Unit,
    onDismissPdfDialog: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategoryForDetail by remember { mutableStateOf<String?>(null) }

    // Grow-in animation for 6-month bar chart
    var hasEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        hasEntered = true
    }
    val chartProgress by animateFloatAsState(
        targetValue = if (hasEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "barchart_grow"
    )

    // PDF Ready Alert
    lastGeneratedPdf?.let { file ->
        AlertDialog(
            onDismissRequest = onDismissPdfDialog,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = GlassMint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Laporan PDF Siap!", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dokumen resmi laporan keuangan ${currentFilter.displayName} telah berhasil diekspor.")
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ukuran file: ${file.length() / 1024} KB • Standar Cetak A4",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { PdfReportGenerator.openPdf(context, file) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buka PDF", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = { PdfReportGenerator.sharePdf(context, file) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reports_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Horizontal Scroll Month Filter Chips (No Modal Dialog)
        item {
            val monthsList = remember {
                val cal = Calendar.getInstance()
                val list = mutableListOf<MonthFilter>()
                for (i in 5 downTo 0) {
                    val mCal = Calendar.getInstance().apply { add(Calendar.MONTH, -i) }
                    list.add(MonthFilter(mCal.get(Calendar.YEAR), mCal.get(Calendar.MONTH)))
                }
                list
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                monthsList.forEach { filter ->
                    val isSelected = filter.year == currentFilter.year && filter.month == currentFilter.month

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isSelected) GlassMint.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) GlassMint else Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onMonthSelected?.invoke(filter) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = filter.displayName,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // 2. Executive PDF Export Glass Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.outline,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        ),
                        RoundedCornerShape(26.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AppTheme.colors.incomeContainer
                            ) {
                                Text(
                                    text = "DOKUMEN RESMI A4",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppTheme.colors.income,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Laporan Keuangan",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = currentFilter.displayName,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = AppTheme.colors.incomeContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    tint = AppTheme.colors.income,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Ekspor berkas PDF berisi rekapitulasi arus kas, anggaran kategori, serta buku besar transaksi.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onGeneratePdf,
                        enabled = !isGeneratingPdf,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_export_pdf_generate")
                    ) {
                        if (isGeneratingPdf) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Membuat Laporan PDF...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unduh Laporan PDF", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // 3. 6-Month Cashflow Bar Chart with Rounded Bars & Active Month Highlight
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.BarChart, contentDescription = null, tint = GlassMint, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Arus Kas 6 Bulan",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }

                        // Legend
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(GlassMint))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Masuk", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(GlassCoral))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Keluar", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                            }
                        }
                    }

                    // Bar Chart Canvas
                    val displayCashflows = if (sixMonthCashflow.isNotEmpty()) {
                        sixMonthCashflow
                    } else {
                        // Fallback sample view matching current month
                        listOf(
                            MonthCashflowData(2026, 4, "Mei", 8500000.0, 6200000.0, false),
                            MonthCashflowData(2026, 5, "Jun", 9000000.0, 7100000.0, false),
                            MonthCashflowData(2026, 6, "Jul", 8700000.0, 6800000.0, false),
                            MonthCashflowData(2026, 7, "Ags", 9200000.0, 7500000.0, false),
                            MonthCashflowData(2026, 8, "Sep", 9500000.0, 7300000.0, false),
                            MonthCashflowData(2026, 9, "Okt", summary.totalIncome, summary.totalExpense, true)
                        )
                    }

                    val maxVal = (displayCashflows.flatMap { listOf(it.income, it.expense) }.maxOrNull() ?: 1.0).coerceAtLeast(1000000.0)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height - 24.dp.toPx() // leave room for labels
                        val barGroupWidth = canvasWidth / displayCashflows.size
                        val barWidth = barGroupWidth * 0.32f

                        displayCashflows.forEachIndexed { index, data ->
                            val groupCenterX = (index * barGroupWidth) + (barGroupWidth / 2f)

                            val incomeHeight = ((data.income / maxVal) * canvasHeight * chartProgress).toFloat().coerceAtLeast(4f)
                            val expenseHeight = ((data.expense / maxVal) * canvasHeight * chartProgress).toFloat().coerceAtLeast(4f)

                            val incomeX = groupCenterX - barWidth - 2.dp.toPx()
                            val expenseX = groupCenterX + 2.dp.toPx()

                            // Active month highlight circle behind
                            if (data.isCurrent) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.08f),
                                    radius = barGroupWidth * 0.45f,
                                    center = Offset(groupCenterX, canvasHeight / 2f)
                                )
                            }

                            // Income bar (rounded top)
                            drawRoundRect(
                                color = GlassMint,
                                topLeft = Offset(incomeX, canvasHeight - incomeHeight),
                                size = Size(barWidth, incomeHeight),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )

                            // Expense bar (rounded top)
                            drawRoundRect(
                                color = GlassCoral,
                                topLeft = Offset(expenseX, canvasHeight - expenseHeight),
                                size = Size(barWidth, expenseHeight),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }

                    // Labels below Canvas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        displayCashflows.forEach { data ->
                            Text(
                                text = data.label,
                                fontSize = 11.sp,
                                fontWeight = if (data.isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (data.isCurrent) GlassMint else Color.White.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 4. Interactive Donut Chart: Gradient Segments, Total in Center, Tap to Highlight
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.PieChart, contentDescription = null, tint = GlassMint, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Distribusi Pengeluaran",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "Ketuk segmen",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }

                    if (summary.categoryExpenses.isEmpty()) {
                        Text(
                            text = "Belum ada catatan pengeluaran di bulan ini.",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        val entries = summary.categoryExpenses.entries.toList()
                        val totalExp = summary.totalExpense

                        // Interactive Canvas Donut Chart
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .pointerInput(entries, totalExp) {
                                    detectTapGestures { offset ->
                                        val center = Offset(size.width / 2f, size.height / 2f)
                                        val dx = offset.x - center.x
                                        val dy = offset.y - center.y
                                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                        if (angle < 0) angle += 360f

                                        // Find which segment was tapped
                                        var currentStart = -90f
                                        if (currentStart < 0) currentStart += 360f

                                        var startAcc = -90f
                                        for (entry in entries) {
                                            val sweep = (entry.value / totalExp).toFloat() * 360f
                                            val normAngle = (angle - startAcc + 360f) % 360f
                                            if (normAngle in 0f..sweep) {
                                                selectedCategoryForDetail = if (selectedCategoryForDetail == entry.key) null else entry.key
                                                break
                                            }
                                            startAcc += sweep
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 28.dp.toPx()
                                val highlightExtra = 8.dp.toPx()
                                val radius = (size.minDimension - strokeWidth - highlightExtra) / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)

                                var startAngle = -90f

                                entries.forEach { (cat, amount) ->
                                    val sweep = (amount / totalExp).toFloat() * 360f
                                    val catColor = CategoryColors.getCategoryColor(cat)
                                    val isHighlighted = selectedCategoryForDetail == cat

                                    val currentStroke = if (isHighlighted) strokeWidth + highlightExtra else strokeWidth

                                    drawArc(
                                        color = catColor,
                                        startAngle = startAngle + 1f,
                                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                        useCenter = false,
                                        topLeft = Offset(center.x - radius, center.y - radius),
                                        size = Size(radius * 2, radius * 2),
                                        style = Stroke(width = currentStroke, cap = StrokeCap.Round)
                                    )
                                    startAngle += sweep
                                }
                            }

                            // Center Hole Content (Total Pengeluaran)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "TOTAL KELUAR",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = PdfReportGenerator.formatRupiah(totalExp),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                )
                            }
                        }

                        // Category Chips / Legend (Tap to highlight as well!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            entries.forEach { (cat, amount) ->
                                val isSelected = selectedCategoryForDetail == cat
                                val catColor = CategoryColors.getCategoryColor(cat)

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) catColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f))
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) catColor else Color.White.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            selectedCategoryForDetail = if (isSelected) null else cat
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(catColor))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = cat,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        // Detail Glass Card for Selected Category Segment
                        selectedCategoryForDetail?.let { cat ->
                            val amount = summary.categoryExpenses[cat] ?: 0.0
                            val pct = if (totalExp > 0) (amount / totalExp).toFloat() * 100 else 0f
                            val catColor = CategoryColors.getCategoryColor(cat)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(catColor.copy(alpha = 0.15f))
                                    .border(1.dp, catColor.copy(alpha = 0.40f), RoundedCornerShape(18.dp))
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = CircleShape,
                                            color = catColor.copy(alpha = 0.25f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = getCategoryIcon(cat),
                                                    contentDescription = cat,
                                                    tint = catColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(text = cat, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                            Text(
                                                text = "${pct.toInt()}% dari total belanja",
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.7f)
                                            )
                                        }
                                    }

                                    Text(
                                        text = PdfReportGenerator.formatRupiah(amount),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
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
