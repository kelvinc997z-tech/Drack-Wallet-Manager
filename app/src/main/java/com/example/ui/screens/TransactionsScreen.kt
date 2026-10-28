package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.report.PdfReportGenerator
import com.example.ui.components.LuxuryWalletCard
import com.example.ui.components.MonthlyCashflowBarChart
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.ColorExpense
import com.example.ui.theme.ColorIncome
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.MonthFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionsScreen(
    currentFilter: MonthFilter,
    summary: FinancialSummary,
    transactions: List<TransactionItem>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetCurrentMonth: () -> Unit,
    onOpenVoiceInput: () -> Unit,
    onOpenManualInput: () -> Unit,
    onExportPdf: () -> Unit,
    onDeleteTransaction: (TransactionItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("Semua") }
    var transactionToDelete by remember { mutableStateOf<TransactionItem?>(null) }

    val filteredTransactions = transactions.filter { tx ->
        val matchesSearch = tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.category.contains(searchQuery, ignoreCase = true) ||
                tx.paymentMethod.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategoryFilter == "Semua" || tx.category == selectedCategoryFilter
        matchesSearch && matchesCategory
    }

    transactionToDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = { Text("Hapus Transaksi?", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin menghapus catatan \"${tx.title}\" senilai ${PdfReportGenerator.formatRupiah(tx.amount)}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(tx)
                        transactionToDelete = null
                    }
                ) {
                    Text("Hapus", color = ColorExpense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { transactionToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("transactions_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Sleek Modern Month Selector Pill Bar
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("btn_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Bulan Sebelumnya",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onResetCurrentMonth() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldPrimary.copy(alpha = 0.12f),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = currentFilter.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("btn_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Bulan Berikutnya",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Ultra-Luxury Digital Wallet Card (Hero)
        item {
            LuxuryWalletCard(
                totalBalance = summary.netBalance,
                totalIncome = summary.totalIncome,
                totalExpense = summary.totalExpense,
                savingsRate = summary.savingsPercentage,
                monthName = currentFilter.displayName
            )
        }

        // 3. Quick Action Floating Pill Island
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Voice Assistant (Main Glow CTA)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldPrimary,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .clickable { onOpenVoiceInput() }
                        .testTag("btn_voice_input")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Catat Suara",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }
                }

                // Manual Input
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onOpenManualInput() }
                        .testTag("btn_manual_input")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Manual",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // PDF Export
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onExportPdf() }
                        .testTag("btn_export_pdf_quick")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PDF",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = EmeraldPrimary
                        )
                    }
                }
            }
        }

        // 4. Interactive Daily Cashflow Bar Chart
        if (transactions.isNotEmpty()) {
            item {
                MonthlyCashflowBarChart(transactions = transactions)
            }
        }

        // 5. Search & Colorful Category Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari transaksi...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = EmeraldPrimary)
                    },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Filter Pills with colorful active state
                val categories = listOf("Semua") + transactions.map { it.category }.distinct()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategoryFilter == cat
                        val catColor = if (cat == "Semua") EmeraldPrimary else CategoryColors.getCategoryColor(cat)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) catColor else MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) catColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            ),
                            shadowElevation = if (isSelected) 2.dp else 0.dp,
                            modifier = Modifier.clickable { selectedCategoryFilter = cat }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isSelected && cat != "Semua") {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(catColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Riwayat Transaksi (${filteredTransactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 7. Transaction Cards List with Individual Color Badges
        if (filteredTransactions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 40.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldPrimary.copy(alpha = 0.1f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Belum Ada Catatan Transaksi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Gunakan tombol suara atau manual untuk mulai mencatat keuangan!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        FilledTonalButton(
                            onClick = onOpenManualInput,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Catat Transaksi Pertama", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(filteredTransactions, key = { it.id }) { item ->
                com.example.ui.components.RecentTransactionCard(
                    item = item,
                    onClick = {},
                    onDelete = { transactionToDelete = item }
                )
            }
        }
    }
}



fun getCategoryIcon(category: String, iconName: String? = null): ImageVector {
    val key = (iconName ?: "").lowercase()
    if (key.isNotBlank()) {
        when {
            key.contains("cafe") || key.contains("coffee") -> return Icons.Default.LocalCafe
            key.contains("shop") || key.contains("bag") -> return Icons.Default.ShoppingBag
            key.contains("food") || key.contains("eat") -> return Icons.Default.Fastfood
            key.contains("car") || key.contains("trans") -> return Icons.Default.DirectionsCar
            key.contains("bill") || key.contains("receipt") -> return Icons.Default.Receipt
            key.contains("sport") || key.contains("game") -> return Icons.Default.SportsEsports
            key.contains("fit") || key.contains("gym") -> return Icons.Default.FitnessCenter
            key.contains("pet") || key.contains("cat") || key.contains("dog") -> return Icons.Default.Pets
            key.contains("flight") || key.contains("travel") -> return Icons.Default.Flight
            key.contains("gift") -> return Icons.Default.CardGiftcard
            key.contains("atm") || key.contains("cash") || key.contains("money") -> return Icons.Default.LocalAtm
            key.contains("trend") || key.contains("invest") -> return Icons.Default.TrendingUp
            key.contains("home") || key.contains("house") -> return Icons.Default.Home
            key.contains("school") || key.contains("edu") -> return Icons.Default.School
            key.contains("hosp") || key.contains("health") -> return Icons.Default.LocalHospital
            key.contains("spa") || key.contains("beauty") -> return Icons.Default.Spa
            key.contains("work") -> return Icons.Default.Work
        }
    }

    return when {
        category.contains("Makan", ignoreCase = true) || category.contains("Minum", ignoreCase = true) -> Icons.Default.Fastfood
        category.contains("Kopi", ignoreCase = true) || category.contains("Kafe", ignoreCase = true) -> Icons.Default.LocalCafe
        category.contains("Transport", ignoreCase = true) || category.contains("Bensin", ignoreCase = true) -> Icons.Default.DirectionsCar
        category.contains("Belanja", ignoreCase = true) -> Icons.Default.ShoppingBag
        category.contains("Tagihan", ignoreCase = true) || category.contains("Listrik", ignoreCase = true) || category.contains("Air", ignoreCase = true) -> Icons.Default.Receipt
        category.contains("Gaji", ignoreCase = true) || category.contains("Bonus", ignoreCase = true) || category.contains("THR", ignoreCase = true) -> Icons.Default.LocalAtm
        category.contains("Investasi", ignoreCase = true) || category.contains("Bisnis", ignoreCase = true) -> Icons.Default.TrendingUp
        category.contains("Kesehatan", ignoreCase = true) || category.contains("Dokter", ignoreCase = true) || category.contains("Obat", ignoreCase = true) -> Icons.Default.LocalHospital
        category.contains("Pendidikan", ignoreCase = true) || category.contains("Sekolah", ignoreCase = true) || category.contains("Kursus", ignoreCase = true) -> Icons.Default.School
        category.contains("Hiburan", ignoreCase = true) || category.contains("Game", ignoreCase = true) || category.contains("Nonton", ignoreCase = true) -> Icons.Default.SportsEsports
        category.contains("Liburan", ignoreCase = true) || category.contains("Travel", ignoreCase = true) || category.contains("Tiket", ignoreCase = true) -> Icons.Default.Flight
        category.contains("Hadiah", ignoreCase = true) || category.contains("Sedekah", ignoreCase = true) || category.contains("Zakat", ignoreCase = true) -> Icons.Default.CardGiftcard
        category.contains("Hewan", ignoreCase = true) || category.contains("Kucing", ignoreCase = true) || category.contains("Pet", ignoreCase = true) -> Icons.Default.Pets
        category.contains("Gym", ignoreCase = true) || category.contains("Olahraga", ignoreCase = true) || category.contains("Fitness", ignoreCase = true) -> Icons.Default.FitnessCenter
        category.contains("Keluarga", ignoreCase = true) || category.contains("Rumah", ignoreCase = true) || category.contains("Anak", ignoreCase = true) -> Icons.Default.Home
        category.contains("Skincare", ignoreCase = true) || category.contains("Salon", ignoreCase = true) -> Icons.Default.Spa
        else -> Icons.Default.Receipt
    }
}
