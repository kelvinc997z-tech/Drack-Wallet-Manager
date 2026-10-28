package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.OutlinedButton
import com.example.data.local.CategoryEntity
import com.example.data.model.BudgetItem
import com.example.data.model.FinanceConstants
import com.example.data.model.TransactionItem
import com.example.report.PdfReportGenerator
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryManagementDialog
import com.example.ui.components.RechartsBudgetOverviewChart
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.ColorExpense
import com.example.ui.theme.ColorIncome
import com.example.ui.theme.ColorWarning
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassmorphicBackgroundOrbs
import com.example.ui.theme.GlassmorphicBadge
import com.example.ui.theme.GlassmorphicCard
import com.example.ui.theme.GlassmorphismDefaults
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.MonthFilter

data class FinancialGoal(
    val id: String,
    val title: String,
    val targetAmount: Double,
    var currentAmount: Double,
    val category: String,
    val iconName: String = "SAVINGS"
)

enum class BudgetViewTab(val label: String) {
    OVERVIEW("Ikhtisar Recharts"),
    GOALS("Target Impian"),
    CATEGORIES("Batas Kategori")
}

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
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var selectedViewTab by remember { mutableStateOf(BudgetViewTab.OVERVIEW) }

    // In-memory persistent goals list for financial tracking
    val financialGoals = remember {
        mutableStateListOf(
            FinancialGoal("g1", "Dana Darurat 6 Bulan", 25000000.0, 15500000.0, "Keamanan"),
            FinancialGoal("g2", "DP Rumah Impian", 100000000.0, 32000000.0, "Investasi"),
            FinancialGoal("g3", "Liburan Akhir Tahun", 8000000.0, 5200000.0, "Gaya Hidup"),
            FinancialGoal("g4", "Investasi Reksadana & Saham", 20000000.0, 8400000.0, "Masa Depan")
        )
    }

    var selectedGoalForDeposit by remember { mutableStateOf<FinancialGoal?>(null) }

    // Glassmorphic Modal Bottom Sheet for Adding/Editing Budget Limits
    if (showAddBudgetDialog) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var selectedCategory by remember { mutableStateOf("Semua Kategori") }
        var limitText by remember { mutableStateOf("") }
        var categoryDropdownExpanded by remember { mutableStateOf(false) }

        val allAvailableCategories = listOf("Semua Kategori") + expenseCategories

        ModalBottomSheet(
            onDismissRequest = { showAddBudgetDialog = false },
            sheetState = sheetState,
            dragHandle = null,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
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
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Periode ${currentFilter.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showAddBudgetDialog = false }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = categoryDropdownExpanded,
                    onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pilih Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false }
                    ) {
                        allAvailableCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Batas Maksimal (Rp)") },
                    placeholder = { Text("Contoh: 1500000") },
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary.copy(alpha = 0.10f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { limitText = preset.toLong().toString() }
                        ) {
                            Text(
                                text = PdfReportGenerator.formatRupiah(preset).replace("Rp ", "").replace(",00", ""),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = TextAlign.Center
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
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_save_budget_submit")
                ) {
                    Text("Simpan Anggaran", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Dialog for adding a new financial goal
    if (showAddGoalDialog) {
        var goalTitle by remember { mutableStateOf("") }
        var goalTargetText by remember { mutableStateOf("") }
        var goalCategory by remember { mutableStateOf("Tabungan") }

        AlertDialog(
            onDismissRequest = { showAddGoalDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = GlassmorphismDefaults.RechartsGoal)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Target Finansial Baru")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Buat target impian masa depan untuk dilacak dari surplus anggaran bulanan.")
                    OutlinedTextField(
                        value = goalTitle,
                        onValueChange = { goalTitle = it },
                        label = { Text("Nama Target Impian") },
                        placeholder = { Text("Contoh: Beli Laptop Baru") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = goalTargetText,
                        onValueChange = { goalTargetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Target Nominal (Rp)") },
                        placeholder = { Text("Contoh: 15000000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = goalTargetText.toDoubleOrNull() ?: 0.0
                        if (goalTitle.isNotBlank() && target > 0) {
                            financialGoals.add(
                                FinancialGoal(
                                    id = "g_${System.currentTimeMillis()}",
                                    title = goalTitle,
                                    targetAmount = target,
                                    currentAmount = 0.0,
                                    category = goalCategory
                                )
                            )
                            showAddGoalDialog = false
                            Toast.makeText(context, "Target impian berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Harap lengkapi nama dan target nominal", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassmorphismDefaults.RechartsGoal)
                ) {
                    Text("Simpan Target")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddGoalDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog to add deposit to a financial goal
    selectedGoalForDeposit?.let { goal ->
        var depositAmountText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { selectedGoalForDeposit = null },
            title = {
                Text("Tambah Tabungan ke ${goal.title}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Target: ${PdfReportGenerator.formatRupiah(goal.targetAmount)} • Terkumpul: ${PdfReportGenerator.formatRupiah(goal.currentAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = depositAmountText,
                        onValueChange = { depositAmountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nominal Tabungan (Rp)") },
                        placeholder = { Text("Contoh: 500000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = depositAmountText.toDoubleOrNull() ?: 0.0
                        if (amount > 0) {
                            goal.currentAmount += amount
                            selectedGoalForDeposit = null
                            Toast.makeText(context, "Berhasil menambah tabungan!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Setor Tabungan")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedGoalForDeposit = null }) {
                    Text("Batal")
                }
            }
        )
    }

    // Ambient Glassmorphic Canvas Wrapper with Glowing Orbs
    GlassmorphicBackgroundOrbs {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("budget_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header Bar with Glassmorphic Title & Add Budget Action
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Budget & Goal Overview",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Pantau batas pengeluaran & target impian Anda",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showManageCategoriesDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("btn_manage_categories_budget")
                        ) {
                            Text("🏷️ Kategori", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { showAddBudgetDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("btn_add_budget")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Atur Batas", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Glassmorphic View Switcher Tabs (Recharts Overview vs Target Impian vs Batas Kategori)
            item {
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    borderWidth = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BudgetViewTab.values().forEach { tab ->
                            val isSelected = selectedViewTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) {
                                            Brush.linearGradient(
                                                listOf(
                                                    EmeraldPrimary.copy(alpha = 0.25f),
                                                    GlassmorphismDefaults.RechartsLimit.copy(alpha = 0.20f)
                                                )
                                            )
                                        } else {
                                            SolidColor(Color.Transparent)
                                        }
                                    )
                                    .clickable { selectedViewTab = tab }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Glassmorphic Overall Master Budget KPI Card
            item {
                val totalLimit = summary.totalBudgetLimit
                val totalSpent = summary.totalBudgetSpent
                val remaining = (totalLimit - totalSpent).coerceAtLeast(0.0)
                val usagePercent = if (totalLimit > 0) (totalSpent / totalLimit).toFloat() else 0f
                val isOverBudget = totalSpent > totalLimit && totalLimit > 0

                val statusColor = when {
                    isOverBudget -> ColorExpense
                    usagePercent >= 0.8f -> ColorWarning
                    else -> EmeraldPrimary
                }

                val statusText = when {
                    totalLimit <= 0.0 -> "Belum ada anggaran keseluruhan yang diatur"
                    isOverBudget -> "Over Budget! Melebihi ${PdfReportGenerator.formatRupiah(totalSpent - totalLimit)}"
                    usagePercent >= 0.8f -> "Waspada! Sisa anggaran ${((1f - usagePercent) * 100).toInt()}% lagi"
                    else -> "Aman! Pengeluaran terkendali (${(usagePercent * 100).toInt()}% terpakai)"
                }

                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowColor = statusColor
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Total Batas Anggaran Bulanan",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentFilter.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            GlassmorphicBadge(accentColor = statusColor) {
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
                                        text = "${(usagePercent * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                }
                            }
                        }

                        // Progress Track with Glowing Rounded Caps
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { usagePercent.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = statusColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }

                        // Glassmorphic Metric Pods
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    RoundedCornerShape(16.dp)
                                )
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.15f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Realisasi Belanja", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    PdfReportGenerator.formatRupiah(totalSpent),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GlassmorphismDefaults.RechartsSpending
                                )
                            }
                            Column {
                                Text("Sisa Kuota", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    PdfReportGenerator.formatRupiah(remaining),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldPrimary
                                )
                            }
                            Column {
                                Text("Batas Maksimal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    PdfReportGenerator.formatRupiah(totalLimit),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GlassmorphismDefaults.RechartsLimit
                                )
                            }
                        }
                    }
                }
            }

            // 4. Recharts Visualization Section (Visible in OVERVIEW & CATEGORIES tabs)
            if (selectedViewTab == BudgetViewTab.OVERVIEW || selectedViewTab == BudgetViewTab.CATEGORIES) {
                item {
                    RechartsBudgetOverviewChart(
                        budgets = budgets,
                        categoryExpenses = summary.categoryExpenses,
                        totalBudgetLimit = summary.totalBudgetLimit,
                        totalBudgetSpent = summary.totalBudgetSpent
                    )
                }
            }

            // 5. Financial Goals Tracking Section (Visible in OVERVIEW & GOALS tabs)
            if (selectedViewTab == BudgetViewTab.OVERVIEW || selectedViewTab == BudgetViewTab.GOALS) {
                item {
                    val totalTarget = financialGoals.sumOf { it.targetAmount }
                    val totalCollected = financialGoals.sumOf { it.currentAmount }
                    val overallGoalProgress = if (totalTarget > 0) (totalCollected / totalTarget).toFloat() else 0f
                    val monthlySurplus = (summary.totalIncome - summary.totalExpense).coerceAtLeast(0.0)

                    GlassmorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("financial_goals_section"),
                        glowColor = GlassmorphismDefaults.RechartsGoal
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(GlassmorphismDefaults.RechartsGoal.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Flag,
                                            contentDescription = null,
                                            tint = GlassmorphismDefaults.RechartsGoal,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Pelacak Target Finansial",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${financialGoals.size} Impian Aktif • ${(overallGoalProgress * 100).toInt()}% Terkumpul",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Button(
                                    onClick = { showAddGoalDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = GlassmorphismDefaults.RechartsGoal),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tambah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Surplus Banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                EmeraldPrimary.copy(alpha = 0.15f),
                                                GlassmorphismDefaults.RechartsLimit.copy(alpha = 0.12f)
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        EmeraldPrimary.copy(alpha = 0.3f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "Surplus Anggaran Bulan Ini",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = PdfReportGenerator.formatRupiah(monthlySurplus),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldPrimary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Siap Ditabung",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary
                                    )
                                }
                            }

                            // Goals List
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                financialGoals.forEach { goal ->
                                    val pct = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat() else 0f
                                    val isCompleted = goal.currentAmount >= goal.targetAmount

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                            .padding(12.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = goal.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${goal.category} • Target: ${PdfReportGenerator.formatRupiah(goal.targetAmount)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }

                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "${(pct * 100).toInt()}%",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isCompleted) EmeraldPrimary else GlassmorphismDefaults.RechartsGoal
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    IconButton(
                                                        onClick = { selectedGoalForDeposit = goal },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.MonetizationOn,
                                                            contentDescription = "Setor Tabungan",
                                                            tint = EmeraldPrimary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            LinearProgressIndicator(
                                                progress = { pct.coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                color = if (isCompleted) EmeraldPrimary else GlassmorphismDefaults.RechartsGoal,
                                                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Terkumpul: ${PdfReportGenerator.formatRupiah(goal.currentAmount)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = EmeraldPrimary
                                                )
                                                Text(
                                                    text = if (isCompleted) "Tercapai 🎉" else "Kurang ${PdfReportGenerator.formatRupiah((goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0))}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

            // 6. Category Allocation List in Glassmorphism (Visible in OVERVIEW & CATEGORIES tabs)
            if (selectedViewTab == BudgetViewTab.OVERVIEW || selectedViewTab == BudgetViewTab.CATEGORIES) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Batas Anggaran per Kategori (${budgets.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                if (budgets.isEmpty()) {
                    item {
                        GlassmorphicCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PieChart,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Belum Ada Batas Kategori Ditetapkan", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Tekan tombol 'Atur Batas' di atas untuk mengontrol batas belanja per pos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(budgets, key = { it.id }) { budget ->
                        val spent = if (budget.category == "Semua Kategori") {
                            summary.totalExpense
                        } else {
                            summary.categoryExpenses[budget.category] ?: 0.0
                        }
                        val pct = if (budget.monthlyLimit > 0) (spent / budget.monthlyLimit).toFloat() else 0f
                        val isOver = spent > budget.monthlyLimit
                        val categoryColor = CategoryColors.getCategoryColor(budget.category)

                        val progressColor = when {
                            isOver -> ColorExpense
                            pct >= 0.8f -> ColorWarning
                            else -> categoryColor
                        }

                        GlassmorphicCard(
                            modifier = Modifier.fillMaxWidth(),
                            glowColor = progressColor
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(categoryColor.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = getCategoryIcon(budget.category),
                                                contentDescription = null,
                                                tint = categoryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = budget.category,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${(pct * 100).toInt()}% dari ${PdfReportGenerator.formatRupiah(budget.monthlyLimit)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = PdfReportGenerator.formatRupiah(spent),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = progressColor
                                        )
                                        IconButton(
                                            onClick = { onDeleteBudget(budget) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Hapus Anggaran",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { pct.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = progressColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }

            // 7. Financial Wisdom / Allocation Rule Advice
            item {
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowColor = EmeraldPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Formula Alokasi Finansial Sehat 50-30-20",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                "Alokasikan 50% pendapatan untuk Kebutuhan Pokok, 30% untuk Keinginan, dan 20% langsung dialokasikan ke Target Impian & Dana Darurat di awal bulan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
