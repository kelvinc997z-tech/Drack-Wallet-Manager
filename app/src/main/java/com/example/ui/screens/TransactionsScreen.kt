package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoupleSpace
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.report.PdfReportGenerator
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.GlassCoral
import com.example.ui.theme.GlassMint
import com.example.ui.theme.GlassTokens
import com.example.ui.theme.SerumaRose
import com.example.ui.theme.bounceClick
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.MonthFilter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Redesigned Home Screen with Glassmorphism:
 * - Hero Card: Very large total balance, smooth count-up animation on load, eye button to hide/reveal balance
 * - Side-by-side Cards: Income (Mint) & Expense (Coral) with directional arrows
 * - Grouped Transactions by Date: Group headers + Glass rows with colored icon circles & semantic amounts
 * - Swipe-to-delete with confirmation dialog
 * - Shimmer skeleton loading effect & illustrative empty state
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    currentFilter: MonthFilter,
    summary: FinancialSummary,
    transactions: List<TransactionItem>,
    coupleSpace: CoupleSpace? = null,
    isLoading: Boolean = false,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetCurrentMonth: () -> Unit,
    onOpenVoiceInput: () -> Unit,
    onOpenManualInput: () -> Unit,
    onExportPdf: () -> Unit,
    onDeleteTransaction: (TransactionItem) -> Unit,
    onEditTransaction: ((TransactionItem) -> Unit)? = null,
    onConnectPartnerClick: (() -> Unit)? = null,
    onSharePartnerLink: (() -> Unit)? = null
) {
    var isBalanceVisible by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("Semua") }
    var transactionToDelete by remember { mutableStateOf<TransactionItem?>(null) }

    // Count-up animation for hero card balance
    var countUpTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(summary.netBalance) {
        countUpTarget = summary.netBalance.toFloat()
    }
    val animatedBalance by animateFloatAsState(
        targetValue = countUpTarget,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "hero_count_up_balance"
    )

    // Filter transactions
    val filteredTransactions = remember(transactions, searchQuery, selectedCategoryFilter) {
        transactions.filter { tx ->
            val matchesSearch = tx.title.contains(searchQuery, ignoreCase = true) ||
                    tx.category.contains(searchQuery, ignoreCase = true) ||
                    tx.paymentMethod.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategoryFilter == "Semua" || tx.category == selectedCategoryFilter
            matchesSearch && matchesCategory
        }
    }

    // Group transactions by date
    val groupedTransactions = remember(filteredTransactions) {
        val formatHeader = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID"))
        val calNow = Calendar.getInstance()
        val calTx = Calendar.getInstance()

        filteredTransactions.groupBy { tx ->
            calTx.timeInMillis = tx.dateMillis
            val isSameYear = calNow.get(Calendar.YEAR) == calTx.get(Calendar.YEAR)
            val dayDiff = calNow.get(Calendar.DAY_OF_YEAR) - calTx.get(Calendar.DAY_OF_YEAR)

            when {
                isSameYear && dayDiff == 0 -> "Hari Ini • " + SimpleDateFormat("d MMMM", Locale("id", "ID")).format(Date(tx.dateMillis))
                isSameYear && dayDiff == 1 -> "Kemarin • " + SimpleDateFormat("d MMMM", Locale("id", "ID")).format(Date(tx.dateMillis))
                else -> formatHeader.format(Date(tx.dateMillis))
            }
        }
    }

    // Delete Confirmation Dialog
    transactionToDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = { Text("Hapus Transaksi?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Hapus catatan \"${tx.title}\" (${PdfReportGenerator.formatRupiah(tx.amount)})?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(tx)
                        transactionToDelete = null
                    }
                ) {
                    Text("Hapus", color = GlassCoral, fontWeight = FontWeight.Bold)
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Month Selector Glass Pill Bar
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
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
                            color = GlassMint.copy(alpha = 0.20f),
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = GlassMint,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = currentFilter.displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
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
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 2. Hero Card: Very Large Balance with Count-up Animation & Eye Button
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.White.copy(alpha = 0.05f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.40f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        ),
                        RoundedCornerShape(28.dp)
                    )
                    .padding(24.dp)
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
                                color = GlassMint.copy(alpha = 0.20f),
                                modifier = Modifier.size(10.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TOTAL SALDO BERSIH",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = Color.White.copy(alpha = 0.70f)
                            )
                        }

                        IconButton(
                            onClick = { isBalanceVisible = !isBalanceVisible },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("btn_toggle_balance_visibility")
                        ) {
                            Icon(
                                imageVector = if (isBalanceVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (isBalanceVisible) "Sembunyikan Saldo" else "Tampilkan Saldo",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Balance Display with Tabular Figures
                    val displayBalance = if (isBalanceVisible) {
                        PdfReportGenerator.formatRupiah(animatedBalance.toDouble())
                    } else {
                        "Rp •••••••••"
                    }

                    Text(
                        text = displayBalance,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Buku Kas: ${currentFilter.displayName}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.60f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GlassMint.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Tabungan ${summary.savingsPercentage.toInt()}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassMint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Two Side-by-Side Small Cards: Income (Mint) & Expense (Coral)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Income Card (Mint)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, GlassMint.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pemasukan",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = GlassMint.copy(alpha = 0.20f),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = null,
                                        tint = GlassMint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isBalanceVisible) PdfReportGenerator.formatRupiah(summary.totalIncome) else "Rp •••••",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GlassMint,
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Expense Card (Coral)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, GlassCoral.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pengeluaran",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = GlassCoral.copy(alpha = 0.20f),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = null,
                                        tint = GlassCoral,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isBalanceVisible) PdfReportGenerator.formatRupiah(summary.totalExpense) else "Rp •••••",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GlassCoral,
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Couple Connection & Share Link Glass Banner (Soft UI Integration)
        item {
            val isPaired = coupleSpace != null && coupleSpace.isPaired
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, SerumaRose.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
                    .testTag("partner_connection_banner")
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
                                color = SerumaRose.copy(alpha = 0.20f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = SerumaRose,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isPaired) "Kantong Bersama Pasangan ❤️" else "Koneksi Pasangan & Tautan",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isPaired) {
                                        "${coupleSpace!!.partner1Name} ❤️ ${coupleSpace.partner2Name} • Dual Sync Aktif"
                                    } else if (coupleSpace != null) {
                                        "Menunggu Pasangan • Kode: ${coupleSpace.inviteCode}"
                                    } else {
                                        "Koneksikan 2 akun untuk sinkronisasi anggaran berdua"
                                    },
                                    fontSize = 11.sp,
                                    color = if (isPaired) GlassMint else Color.White.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }

                    // Share and Connect Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SerumaRose)
                                .bounceClick { onSharePartnerLink?.invoke() }
                                .testTag("btn_share_partner_link"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kirim Tautan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(12.dp))
                                .bounceClick { onConnectPartnerClick?.invoke() }
                                .testTag("btn_open_couple_vault"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = GlassMint, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPaired) "Buka Ruang" else "Tautkan Akun",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Search & Category Filter Pills
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari catatan transaksi...", color = Color.White.copy(alpha = 0.4f)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = GlassMint)
                    },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val categories = listOf("Semua") + transactions.map { it.category }.distinct()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategoryFilter == cat
                        val catColor = if (cat == "Semua") GlassMint else CategoryColors.getCategoryColor(cat)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isSelected) catColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) catColor else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { selectedCategoryFilter = cat }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.75f)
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
                    text = "Riwayat Transaksi",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "${filteredTransactions.size} Transaksi",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }

        // 7. Loading Skeleton or Illustrative Empty State or Grouped Transactions
        if (isLoading) {
            items(5) {
                ShimmerSkeletonRow()
            }
        } else if (filteredTransactions.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GlassMint.copy(alpha = 0.15f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = null,
                                    tint = GlassMint,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = "Belum Ada Transaksi",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Ketuk tombol + di bawah atau gunakan suara untuk menambahkan transaksi pertama Anda.",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        } else {
            // Grouped by Date
            groupedTransactions.forEach { (dateHeader, txsInGroup) ->
                item(key = "header_$dateHeader") {
                    Text(
                        text = dateHeader,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp)
                    )
                }

                items(txsInGroup, key = { it.id }) { tx ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                transactionToDelete = tx
                                false
                            } else false
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(GlassCoral.copy(alpha = 0.85f))
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Hapus",
                                    tint = Color.White
                                )
                            }
                        }
                    ) {
                        GlassTransactionRow(
                            item = tx,
                            onClick = { onEditTransaction?.invoke(tx) },
                            onDelete = { transactionToDelete = tx }
                        )
                    }
                }
            }
        }
    }
}

/**
 * High-performance semi-transparent glass row for LazyColumn list items.
 * Avoids active blur per row to guarantee 60fps scrolling while matching glass aesthetics.
 */
@Composable
fun GlassTransactionRow(
    item: TransactionItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isExpense = item.type == TransactionType.EXPENSE
    val amountPrefix = if (isExpense) "- " else "+ "
    val amountColor = if (isExpense) GlassCoral else GlassMint
    val catColor = CategoryColors.getCategoryColor(item.category)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            .bounceClick(scaleDown = 0.98f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Category icon in colored circle
                Surface(
                    shape = CircleShape,
                    color = catColor.copy(alpha = 0.20f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = getCategoryIcon(item.category),
                            contentDescription = item.category,
                            tint = catColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.category} • ${item.paymentMethod}",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.60f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right-aligned semantic nominal (+/-)
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$amountPrefix${PdfReportGenerator.formatRupiah(item.amount)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = amountColor,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

/**
 * Shimmer skeleton row for loading state
 */
@Composable
fun ShimmerSkeletonRow() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = alpha))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.3f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                )
            }
            Box(
                modifier = Modifier
                    .width(70.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.15f))
            )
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

