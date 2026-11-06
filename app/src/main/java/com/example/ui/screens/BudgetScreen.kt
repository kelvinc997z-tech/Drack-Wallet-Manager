package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.model.BudgetItem
import com.example.data.model.FinanceConstants
import com.example.data.model.TransactionItem
import com.example.report.PdfReportGenerator
import com.example.ui.components.CategoryManagementDialog
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.GlassAmber
import com.example.ui.theme.GlassCoral
import com.example.ui.theme.GlassMint
import com.example.ui.theme.bounceClick
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.MonthFilter

/**
 * Redesigned Budget Screen with Glassmorphism:
 * - Budget per category: Thick progress bar with transparent track
 * - Color transition: Green (<80%), Amber (>=80%), Red (>=100%)
 * - Shows "Sisa Rp X" more prominently than percentage!
 * - Calculated dynamically from live transaction data
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    currentFilter: MonthFilter,
    summary: FinancialSummary,
    budgets: List<BudgetItem>,
    transactions: List<TransactionItem>,
    allCategories: List<CategoryEntity> = emptyList(),
    expenseCategories: List<String> = FinanceConstants.EXPENSE_CATEGORIES,
    onAddCustomCategory: ((name: String, type: String, colorHex: String, iconName: String) -> Unit)? = null,
    onDeleteCustomCategory: ((Long) -> Unit)? = null,
    onSaveBudget: (category: String, limit: Double) -> Unit,
    onDeleteBudget: (BudgetItem) -> Unit
) {
    val context = LocalContext.current
    var showAddBudgetDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }

    // Bottom sheet for adding/editing budget limits
    if (showAddBudgetDialog) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var selectedCategory by remember { mutableStateOf(expenseCategories.firstOrNull() ?: "Makanan") }
        var limitText by remember { mutableStateOf("") }
        var dropdownExpanded by remember { mutableStateOf(false) }

        val allAvailableCategories = listOf("Semua Kategori") + expenseCategories

        ModalBottomSheet(
            onDismissRequest = { showAddBudgetDialog = false },
            sheetState = sheetState,
            dragHandle = null,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Atur Batas Anggaran",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Periode ${currentFilter.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                    IconButton(onClick = { showAddBudgetDialog = false }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup", tint = Color.White.copy(alpha = 0.7f))
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pilih Kategori", color = Color.White.copy(alpha = 0.7f)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        allAvailableCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    selectedCategory = cat
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Batas Maksimal (Rp)", color = Color.White.copy(alpha = 0.7f)) },
                    placeholder = { Text("Contoh: 1500000", color = Color.White.copy(alpha = 0.4f)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_budget_limit"),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )

                // Quick Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(500000.0, 1000000.0, 2000000.0, 5000000.0).forEach { preset ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassMint.copy(alpha = 0.15f))
                                .border(1.dp, GlassMint.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                                .clickable { limitText = preset.toLong().toString() }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PdfReportGenerator.formatRupiah(preset).replace("Rp ", "").replace(",00", ""),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassMint
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        val limit = limitText.toDoubleOrNull() ?: 0.0
                        if (limit > 0) {
                            onSaveBudget(selectedCategory, limit)
                            showAddBudgetDialog = false
                            Toast.makeText(context, "Anggaran $selectedCategory berhasil disimpan!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Harap masukkan nominal anggaran", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassMint),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_save_budget_submit")
                ) {
                    Text("Simpan Anggaran", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onPrimary)
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("budget_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Kontrol Anggaran",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Pantau batas pengeluaran bulan ${currentFilter.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                            .bounceClick { showManageCategoriesDialog = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("btn_manage_categories_budget")
                    ) {
                        Text("🏷️ Kategori", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .bounceClick { showAddBudgetDialog = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("btn_add_budget")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Atur Batas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }

        // 2. Master Budget Card
        item {
            val totalLimit = summary.totalBudgetLimit
            val totalSpent = summary.totalBudgetSpent
            val remaining = (totalLimit - totalSpent).coerceAtLeast(0.0)
            val usagePercent = if (totalLimit > 0) (totalSpent / totalLimit).toFloat() else 0f
            val isOverBudget = totalSpent > totalLimit && totalLimit > 0

            val statusColor = when {
                isOverBudget -> GlassCoral
                usagePercent >= 0.8f -> GlassAmber
                else -> GlassMint
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, statusColor.copy(alpha = 0.40f), RoundedCornerShape(26.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Anggaran Bulanan",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = currentFilter.displayName,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = statusColor.copy(alpha = 0.20f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isOverBudget || usagePercent >= 0.8f) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${(usagePercent * 100).toInt()}% Terpakai",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }
                    }

                    // Prominent Sisa Kuota Highlight
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isOverBudget) "OVER BUDGET" else "SISA ANGGARAN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        Text(
                            text = if (isOverBudget) {
                                "Lebih " + PdfReportGenerator.formatRupiah(totalSpent - totalLimit)
                            } else {
                                "Sisa " + PdfReportGenerator.formatRupiah(remaining)
                            },
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor,
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                        )
                    }

                    // Thick Progress Bar with Transparent Track
                    LinearProgressIndicator(
                        progress = { usagePercent.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp)),
                        color = statusColor,
                        trackColor = Color.White.copy(alpha = 0.10f)
                    )

                    // Realisasi vs Batas Footnote
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Realisasi Belanja", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                            Text(
                                PdfReportGenerator.formatRupiah(totalSpent),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassCoral
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Batas Maksimal", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                            Text(
                                PdfReportGenerator.formatRupiah(totalLimit),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassMint
                            )
                        }
                    }
                }
            }
        }

        // 3. Category Budgets Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batas per Kategori (${budgets.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // 4. Category Budget Cards with Thick Progress Bar, Green/Amber(80%)/Red(100%), Prominent Sisa Rp X
        if (budgets.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GlassMint.copy(alpha = 0.18f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PieChart,
                                    contentDescription = null,
                                    tint = GlassMint,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Text("Belum Ada Batas Kategori", fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            "Ketik tombol 'Atur Batas' di atas untuk membatasi pengeluaran per kategori.",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(budgets, key = { it.id }) { budget ->
                // Calculate directly from transaction records
                val spent = if (budget.category == "Semua Kategori") {
                    summary.totalExpense
                } else {
                    summary.categoryExpenses[budget.category] ?: 0.0
                }
                val pct = if (budget.monthlyLimit > 0) (spent / budget.monthlyLimit).toFloat() else 0f
                val isOver = spent > budget.monthlyLimit
                val remaining = (budget.monthlyLimit - spent).coerceAtLeast(0.0)

                // Color shifts at 80% (amber) and 100% (red)
                val progressColor = when {
                    isOver -> GlassCoral
                    pct >= 0.8f -> GlassAmber
                    else -> GlassMint
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, progressColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = progressColor.copy(alpha = 0.20f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = getCategoryIcon(budget.category),
                                            contentDescription = budget.category,
                                            tint = progressColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = budget.category,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Limit: ${PdfReportGenerator.formatRupiah(budget.monthlyLimit)}",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Prominently displayed Sisa Rp X!
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isOver) "Lebih ${PdfReportGenerator.formatRupiah(spent - budget.monthlyLimit)}" else "Sisa ${PdfReportGenerator.formatRupiah(remaining)}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = progressColor,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = "${(pct * 100).toInt()}% terpakai",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteBudget(budget) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Hapus Anggaran",
                                        tint = Color.White.copy(alpha = 0.45f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Thick Progress Bar with Transparent Track
                        LinearProgressIndicator(
                            progress = { pct.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = progressColor,
                            trackColor = Color.White.copy(alpha = 0.10f)
                        )

                        // Realisasi belanja footnote
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Terpakai: ${PdfReportGenerator.formatRupiah(spent)}",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            Text(
                                text = if (isOver) "Melebihi Batas!" else if (pct >= 0.8f) "Waspada Hampir Habis" else "Terkendali",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = progressColor
                            )
                        }
                    }
                }
            }
        }
    }

    if (showManageCategoriesDialog) {
        CategoryManagementDialog(
            categories = allCategories,
            onDismiss = { showManageCategoriesDialog = false },
            onAddCategory = { name, catType, colorHex, iconName ->
                onAddCustomCategory?.invoke(name, catType, colorHex, iconName)
            },
            onDeleteCategory = { id ->
                onDeleteCustomCategory?.invoke(id)
            }
        )
    }
}
