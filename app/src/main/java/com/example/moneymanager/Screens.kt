package com.example.moneymanager

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.PdfReportGenerator
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun Title(t: String) = Text(
    t, color = appTextPrimary(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
    modifier = Modifier.padding(start = 4.dp, top = 8.dp)
)

@Composable
fun MonthNav(s: UiState, vm: MainViewModel) {
    val label = s.month.month.getDisplayName(TextStyle.FULL, Locale("id", "ID"))
        .replaceFirstChar { it.uppercase() } + " " + s.month.year
    val isFuture = s.offset > 0
    val isPast = s.offset < 0

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        GlassIconButton("‹") { vm.shift(-1) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clickable { if (s.offset != 0) vm.resetToCurrentMonth() }
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(label, color = appTextPrimary(), fontWeight = FontWeight.SemiBold)
                if (isFuture) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Sky.copy(alpha = 0.25f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("Mendatang", color = Sky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (isPast) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (LocalIsDark.current) Color.White.copy(alpha = 0.1f) else Color(0xFFE2E8F0))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("Riwayat", color = appTextDim(), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            if (s.offset != 0) {
                Text("Ketuk untuk kembali ke bulan ini", color = Sky, fontSize = 10.sp)
            }
        }
        GlassIconButton("›") { vm.shift(1) }
    }
}

@Composable
fun TxRow(t: TxEntity, accountName: String? = null, onDelete: () -> Unit) {
    // key(t.id): state animasi Liquid Delete melekat pada transaksi, bukan pada posisi baris.
    // Tanpa ini, setelah satu baris terhapus, baris berikutnya mewarisi state "terhapus" dan ikut hilang.
    key(t.id) {
        TxRowContent(t = t, accountName = accountName, onDelete = onDelete)
    }
}

@Composable
private fun TxRowContent(t: TxEntity, accountName: String?, onDelete: () -> Unit) {
    var isDeleting by remember { mutableStateOf(false) }
    val c = categoryOf(t.categoryId)
    val out = t.type == TxType.OUT
    val isDark = LocalIsDark.current

    LiquidDeleteContainer(
        isDeleting = isDeleting,
        onDeleted = onDelete
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(c.color.copy(alpha = if (isDark) .22f else .15f)), contentAlignment = Alignment.Center) {
                if (c.icon.isNotBlank()) {
                    AppIcon(c.icon, tint = c.color, size = 20.dp)
                } else {
                    Text(c.name.take(1), color = c.color, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.note.ifBlank { c.name }, color = appTextPrimary(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (t.isRecurring) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Sky.copy(alpha = 0.2f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            val freqText = when (t.recurringFrequency?.uppercase()) {
                                "DAILY" -> "Harian"
                                "WEEKLY" -> "Mingguan"
                                "MONTHLY" -> "Bulanan"
                                else -> "Rutin"
                            }
                            val unlimitedBadge = if (t.isUnlimitedRecurring) " ♾️" else ""
                            Text("🔄 $freqText$unlimitedBadge", color = Sky, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                val accLabel = if (!accountName.isNullOrBlank()) " · 💳 $accountName" else ""
                Text("${c.name}$accLabel · ${t.date.fmtDate()}", color = appTextDim(), fontSize = 12.sp)
            }
            Text((if (out) "- " else "+ ") + t.amount.rp(), color = if (out) appExpenseColor() else appIncomeColor(), fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Coral.copy(alpha = 0.14f) else Color(0xFFFEE2E2))
                    .clickable(enabled = !isDeleting) { isDeleting = true }
                    .testTag("btn_delete_tx_${t.id}"),
                contentAlignment = Alignment.Center
            ) {
                AppIcon("💧", size = 16.dp)
            }
        }
    }
}

@Composable
fun HomeScreen(
    s: UiState,
    vm: MainViewModel,
    onNavigateToAuth: () -> Unit = {},
    onNavigateToAddTx: () -> Unit = {},
    /** Buka Catat Transaksi dengan tipe tertentu (0 = Pengeluaran, 1 = Pemasukan). */
    onNavigateToAddTxType: (Int) -> Unit = { onNavigateToAddTx() },
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {},
    onNavigateToCoupleSpace: () -> Unit = {},
    onOpenManageAccounts: () -> Unit = {},
    onOpenManageCategories: () -> Unit = {},
    onOpenAccountDetail: (AccountEntity, Long) -> Unit = { _, _ -> },
    onManageAccounts: () -> Unit = onOpenManageAccounts,
    onLockApp: () -> Unit = {},
    isDarkMode: Boolean = LocalIsDark.current,
    onToggleTheme: (Boolean) -> Unit = {}
) {
    var hide by remember { mutableStateOf(false) }
    val h: (Long) -> String = { if (hide) "Rp ••••••" else it.rp() }
    val user by vm.user.collectAsState()
    val trend30Days by vm.expenseTrend30Days.collectAsState()
    val spendLimit by vm.spendLimit.collectAsState()
    var showSetLimitDialog by remember { mutableStateOf(false) }
    var showRenameWallet by remember { mutableStateOf(false) }
    val walletCtx = LocalContext.current
    remember { WalletProfile.init(walletCtx) }
    var showCategoryLimitDialog by remember { mutableStateOf(false) }
    var selectedCategoryForEdit by remember { mutableStateOf<Category?>(null) }

    var selectedAssetTab by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // OKX Top Bar: Left Dompet Selector, Right Controls
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // OKX Wallet Selector Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isDarkMode) Color(0xFF1B212C) else Color(0xFFE2E8F0))
                        .border(1.dp, if (isDarkMode) Sky.copy(alpha = 0.4f) else Color(0xFFCBD5E1), RoundedCornerShape(20.dp))
                        .clickable { onOpenManageAccounts() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("okx_wallet_selector"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Mint))
                        Text(
                            WalletProfile.name,
                            color = appTextPrimary(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 130.dp)
                        )
                        // Tombol ubah nama dompet (pill sendiri tetap membuka Kelola Rekening)
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Hairline.copy(alpha = 0.08f))
                                .clickable { showRenameWallet = true }
                                .semantics { contentDescription = "Ubah nama dompet" }
                                .testTag("btn_edit_wallet_name"),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIcon("✎", tint = appTextDim(), size = 13.dp)
                        }
                        Text("▾", color = appTextDim(), fontSize = 12.sp)
                    }
                }
                if (showRenameWallet) {
                    EditWalletNameDialog(onDismiss = { showRenameWallet = false })
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Flip Knop Day & Night Toggle
                    FlipKnopDayNight(
                        isDark = isDarkMode,
                        onToggle = onToggleTheme
                    )

                    // Payment Reminder Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color(0xFFE2E8F0))
                            .border(1.dp, if (isDarkMode) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1), CircleShape)
                            .clickable { onNavigateToReminders() }
                            .testTag("btn_top_reminders"),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon("⏰", size = 16.dp)
                    }

                    val activeUser = user
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color(0xFFE2E8F0))
                            .border(1.dp, if (activeUser != null) Mint else (if (isDarkMode) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1)), CircleShape)
                            .clickable { onNavigateToAuth() }
                            .testTag("btn_top_profile"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activeUser != null) {
                            Text(
                                text = (activeUser.email?.take(1) ?: "U").uppercase(),
                                color = Mint,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        } else {
                            AppIcon("👤", size = 15.dp)
                        }
                    }
                }
            }
        }
        item {
            // OKX Balance Hero Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(26.dp), spotColor = BankBlue.copy(alpha = 0.35f))
                    .testTag("okx_balance_hero")
            ) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Total Nilai Aset", color = appTextDim(), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = if (hide) "👁️‍🗨️" else "👁️",
                                fontSize = 13.sp,
                                modifier = Modifier.clickable { hide = !hide }
                            )
                        }

                        val isSurplus = s.income >= s.expense
                        val cashflowDiff = s.income - s.expense
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background((if (isSurplus) Mint else Coral).copy(alpha = if (isDarkMode) 0.18f else 0.12f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = (if (isSurplus) "+ " else "- ") + kotlin.math.abs(cashflowDiff).rp() + " bulan ini",
                                color = if (isSurplus) appIncomeColor() else appExpenseColor(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = h(s.wealth),
                        color = appTextPrimary(),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp
                    )

                    Text(
                        text = "Rekening: ${h(s.accountTotal)}  ·  Kantong: ${h(s.pocketAllTime)}",
                        color = appTextDim(),
                        fontSize = 11.sp
                    )

                    Spacer(Modifier.height(4.dp))

                    // 4 OKX Circular Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OkxActionButton(
                            icon = "↗",
                            label = "Pengeluaran",
                            badgeColor = Coral,
                            onClick = { onNavigateToAddTxType(0) },
                            testTag = "okx_btn_send"
                        )
                        OkxActionButton(
                            icon = "↙",
                            label = "Pemasukan",
                            badgeColor = Mint,
                            onClick = { onNavigateToAddTxType(1) },
                            testTag = "okx_btn_receive"
                        )
                        OkxActionButton(
                            icon = "⇄",
                            label = "Pindah",
                            badgeColor = Sky,
                            onClick = { onOpenManageAccounts() },
                            testTag = "okx_btn_transfer"
                        )
                        OkxActionButton(
                            icon = "📊",
                            label = "Analisis",
                            badgeColor = BankBlue,
                            onClick = { onNavigateToAnalytics() },
                            testTag = "okx_btn_analytics"
                        )
                    }
                }
            }
        }
        item {
            // OKX Segmented Asset Tabs
            OkxSegmentedTabs(
                selectedTab = selectedAssetTab,
                onTabSelected = { selectedAssetTab = it },
                tabs = listOf("Rekening (${s.accounts.size})", "Kantong (${s.pockets.size})", "Mutasi", "Proporsi")
            )
        }
        item {
            // Dynamic content based on selected OKX tab
            when (selectedAssetTab) {
                0 -> {
                    // Token Asset Rows for Accounts
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        s.accounts.forEachIndexed { index, (acc, bal) ->
                            OkxTokenAssetRow(
                                account = acc,
                                balance = bal,
                                totalWealth = s.wealth,
                                index = index,
                                h = h,
                                onClick = { onOpenAccountDetail(acc, bal) }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDarkMode) Color.White.copy(alpha = 0.05f) else Color(0xFFE2E8F0))
                                .clickable { onOpenManageAccounts() }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+ Tambah / Kelola Rekening", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                1 -> {
                    // Kantong Vaults
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (s.pockets.isEmpty()) {
                            Text("Belum ada kantong tabungan aktif", color = appTextDim(), fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        s.pockets.forEachIndexed { index, p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .entrance(index)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isDarkMode) BankSurface.copy(alpha = 0.70f) else Color.White)
                                    .border(1.dp, if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(p.p.color).copy(alpha = 0.20f))
                                            .border(1.dp, Color(p.p.color).copy(alpha = 0.6f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppIcon("👛", size = 18.dp)
                                    }
                                    Column {
                                        Text(p.p.name, color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text("Target: " + (if (p.p.goal > 0) p.p.goal.rp() else "Bebas"), color = appTextDim(), fontSize = 11.sp)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(h(p.available), color = Mint, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Tersedia", color = appTextDim(), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Recent Transactions with Liquid Delete
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (s.recent.isEmpty()) {
                            Text("Belum ada transaksi di bulan ini", color = appTextDim(), fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        s.recent.forEach { t ->
                            val accName = s.accounts.firstOrNull { it.first.id == t.accountId }?.first?.name
                            TxRow(t = t, accountName = accName) { vm.deleteTx(t) }
                        }
                    }
                }
                3 -> {
                    // Liquid Financial Proportion
                    val catExpenses = s.monthTx.filter { it.type == TxType.OUT && !it.isTransfer }
                        .groupBy { it.categoryId }
                        .map { (catId, txList) ->
                            val cat = categoryOf(catId)
                            val amount = txList.sumOf { it.amount }
                            val percent = if (s.expense > 0) amount.toFloat() / s.expense else 0f
                            FinancialProportionItem(
                                categoryId = catId,
                                categoryName = cat.name,
                                icon = cat.icon.ifBlank { "🏷️" },
                                color = cat.color,
                                amount = amount,
                                percentage = percent
                            )
                        }
                        .sortedByDescending { it.amount }

                    LiquidFinancialProportionCard(
                        items = catExpenses,
                        totalExpense = s.expense,
                        isDark = isDarkMode
                    )
                }
            }
        }
        item { MonthNav(s, vm) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(Modifier.weight(1f)) { Text("Pemasukan", color = appTextDim(), fontSize = 12.sp); Text("+ " + h(s.income), color = appIncomeColor(), fontWeight = FontWeight.SemiBold) }
                GlassCard(Modifier.weight(1f)) { Text("Pengeluaran", color = appTextDim(), fontSize = 12.sp); Text("- " + h(s.expense), color = appExpenseColor(), fontWeight = FontWeight.SemiBold) }
            }
        }
        item {
            val catExpenses = s.monthTx.filter { it.type == TxType.OUT && !it.isTransfer }
                .groupBy { it.categoryId }
                .map { (catId, txList) ->
                    val cat = categoryOf(catId)
                    val amount = txList.sumOf { it.amount }
                    val percent = if (s.expense > 0) amount.toFloat() / s.expense else 0f
                    FinancialProportionItem(
                        categoryId = catId,
                        categoryName = cat.name,
                        icon = cat.icon.ifBlank { "🏷️" },
                        color = cat.color,
                        amount = amount,
                        percentage = percent
                    )
                }
                .sortedByDescending { it.amount }

            LiquidFinancialProportionCard(
                items = catExpenses,
                totalExpense = s.expense,
                isDark = isDarkMode
            )
        }
        item {
            // Spend Limit Card (Batas Pengeluaran Bulanan)
            val currentLimit = spendLimit
            val hasLimit = currentLimit != null && currentLimit.monthlyLimit > 0
            val limitAmount = currentLimit?.monthlyLimit ?: 0L
            val isOverLimit = hasLimit && s.expense > limitAmount
            val isNearLimit = hasLimit && !isOverLimit && (s.expense >= limitAmount * 0.85f)
            val percentUsed = if (hasLimit) ((s.expense.toFloat() / limitAmount) * 100).toInt() else 0
            val progress = if (hasLimit) (s.expense.toFloat() / limitAmount).coerceIn(0f, 1f) else 0f
            val remainingBudget = if (hasLimit) (limitAmount - s.expense).coerceAtLeast(0) else 0L

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (isOverLimit) Coral.copy(alpha = 0.7f)
                        else if (isNearLimit) Color(0xFFFBBF24).copy(alpha = 0.6f)
                        else if (hasLimit) Sky.copy(alpha = 0.35f)
                        else Color.White.copy(alpha = 0.10f),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("spend_limit_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isOverLimit) Coral.copy(alpha = 0.2f)
                                    else if (isNearLimit) Color(0xFFFBBF24).copy(alpha = 0.2f)
                                    else Sky.copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (isOverLimit) "⚠️" else if (isNearLimit) "⚡" else "🛡️", fontSize = 16.sp)
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Batas Pengeluaran", color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                if (hasLimit) {
                                    val badgeColor = if (isOverLimit) Coral else if (isNearLimit) Color(0xFFFBBF24) else Mint
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(badgeColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("$percentUsed% terpakai", color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = if (hasLimit) {
                                    if (isOverLimit) "Pengeluaran melampaui batas anggaran!"
                                    else if (isNearLimit) "Mendekati batas anggaran bulanan"
                                    else "Batas bulanan: ${limitAmount.rp()}"
                                } else "Kendalikan pengeluaran dengan limit bulanan",
                                color = if (isOverLimit) Coral else appTextDim(),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Sky.copy(alpha = 0.15f))
                            .border(1.dp, Sky.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable { showSetLimitDialog = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("btn_set_spend_limit"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (hasLimit) "Ubah ›" else "+ Atur Limit", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (hasLimit) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(3.5.dp)),
                        color = if (isOverLimit) Coral else if (isNearLimit) Color(0xFFFBBF24) else Mint,
                        trackColor = Color.White.copy(alpha = 0.1f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Pengeluaran Bulan Ini", color = appTextDim(), fontSize = 10.sp)
                            Text(h(s.expense), color = if (isOverLimit) Coral else appTextPrimary(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(if (isOverLimit) "Melebihi Limit" else "Sisa Anggaran", color = appTextDim(), fontSize = 10.sp)
                            Text(
                                text = if (isOverLimit) "+ ${(s.expense - limitAmount).rp()}" else h(remainingBudget),
                                color = if (isOverLimit) Coral else Mint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Visual Progress Bars per Category in the Budget Section
                val allLimits by vm.allSpendLimits.collectAsState()
                val categoryBreakdown = remember(s.monthTx, limitAmount, allLimits) {
                    vm.getCategoryBudgetBreakdown(s.monthTx, limitAmount, allLimits)
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0), thickness = 1.dp)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Pengeluaran per Kategori",
                            color = appTextPrimary(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (categoryBreakdown.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Sky.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "${categoryBreakdown.size} kategori",
                                    color = Sky,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Text(
                        text = "+ Atur Kategori",
                        color = Sky,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { showCategoryLimitDialog = true }
                            .padding(vertical = 2.dp)
                            .testTag("btn_add_category_limit")
                    )
                }

                if (categoryBreakdown.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (hasLimit) "Belum ada pengeluaran di bulan ini. Ketuk '+ Atur Kategori' untuk membatasi anggaran tiap kategori."
                               else "Belum ada pengeluaran tercatat di bulan ini.",
                        color = appTextDim(),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        categoryBreakdown.forEach { item ->
                            CategoryBudgetProgressRow(
                                item = item,
                                hideBalance = hide,
                                onEditLimit = {
                                    selectedCategoryForEdit = item.category
                                    showCategoryLimitDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
        item {
            // Interactive D3 / Recharts-style Line Chart for 30-Day Expense Trends
            ExpenseTrendLineChart(trends = trend30Days)
        }
        item {
            // Visualisasi & AI Analytics Banner Card
            val analyticsBg = if (isDarkMode) Color(0xFF1B212C).copy(alpha = 0.85f) else Color.White
            val analyticsBorder = if (isDarkMode) {
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Sky.copy(alpha = 0.6f), Color(0xFF8B5CF6).copy(alpha = 0.35f))
                )
            } else {
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFFBAE6FD), Color(0xFFDDD6FE))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .background(analyticsBg)
                    .border(1.dp, analyticsBorder, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .clickable { onNavigateToAnalytics() }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppIcon("📊", size = 16.dp)
                            Text("Visualisasi & AI Analisis", color = if (isDarkMode) Sky else Color(0xFF0284C7), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (s.expense > 0) "Diagram kategori pengeluaran dan evaluasi cerdas Gemini 3.8 Flash" else "Catat pengeluaran untuk melihat grafik donat & analisis AI",
                            color = appTextDim(),
                            fontSize = 11.sp,
                            maxLines = 2,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .background(Sky.copy(alpha = 0.15f))
                            .border(1.dp, Sky.copy(alpha = 0.4f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Buka ›", color = if (isDarkMode) Sky else Color(0xFF0284C7), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            // Payment Reminders Banner
            val remindersList by vm.reminders.collectAsState()
            val activeRemindersCount = remindersList.count { it.isEnabled }
            val reminderBg = if (isDarkMode) Color(0xFF1B212C).copy(alpha = 0.85f) else Color.White
            val reminderBorder = if (isDarkMode) {
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF38BDF8).copy(alpha = 0.45f), Color(0xFF818CF8).copy(alpha = 0.25f))
                )
            } else {
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFFBAE6FD), Color(0xFFC7D2FE))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .background(reminderBg)
                    .border(1.dp, reminderBorder, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .clickable { onNavigateToReminders() }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Sky.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIcon("⏰", size = 18.dp)
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Pengingat Pembayaran", color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                if (activeRemindersCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                                            .background(Mint.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("$activeRemindersCount aktif", color = if (isDarkMode) Mint else Color(0xFF059669), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = if (activeRemindersCount > 0) "Alarm rutin harian & mingguan aktif untuk tagihan" else "Atur jadwal harian/mingguan dari riwayat transaksi",
                                color = appTextDim(),
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .background(Sky.copy(alpha = 0.15f))
                            .border(1.dp, Sky.copy(alpha = 0.4f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Kelola ›", color = if (isDarkMode) Sky else Color(0xFF0284C7), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Ruang Pasangan (Suami - Istri) Banner Card
        item {
            val coupleBg = if (isDarkMode) Color(0xFF1E162B).copy(alpha = 0.88f) else Color.White
            val coupleBorder = if (isDarkMode) {
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFFEC4899).copy(alpha = 0.6f), Color(0xFF6366F1).copy(alpha = 0.35f))
                )
            } else {
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFFFBCFE8), Color(0xFFE0E7FF))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .background(coupleBg)
                    .border(1.dp, coupleBorder, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .clickable { onNavigateToCoupleSpace() }
                    .padding(16.dp)
                    .testTag("couple_space_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEC4899).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIcon("❤️", size = 23.dp)
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Ruang Suami - Istri", color = appTextPrimary(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                                        .background(Color(0xFFEC4899).copy(alpha = 0.25f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text("Undangan & Tautan", color = Color(0xFFF472B6), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = "Koneksi 2 akun via kode undangan & tautan. Split bill, belanjaan, dan tabungan bersama berdua.",
                                color = appTextDim(),
                                fontSize = 11.sp,
                                maxLines = 2,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .background(Color(0xFFEC4899).copy(alpha = 0.20f))
                            .border(1.dp, Color(0xFFEC4899).copy(alpha = 0.5f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Buka ›", color = Color(0xFFF472B6), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Langganan & Tagihan Rutin Otomatis (Room Database)
        item {
            val recurringList by vm.recurringTransactions.collectAsState()
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recurring_transactions_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Sky.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIcon("🔄", size = 18.dp)
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Tagihan Rutin Otomatis", color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                                        .background(if (recurringList.isNotEmpty()) Mint.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "${recurringList.size} aktif",
                                        color = if (recurringList.isNotEmpty()) Mint else Dim,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "Otomatis mencatat pengeluaran berkala (Harian, Mingguan, Bulanan) saat jatuh tempo",
                                color = appTextDim(),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .background(Sky.copy(alpha = 0.15f))
                            .border(1.dp, Sky.copy(alpha = 0.4f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .clickable { vm.triggerRecurringCheck() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("btn_process_recurring_now"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🔄 Proses", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (recurringList.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Belum ada tagihan rutin. Anda dapat mengaktifkan pengulangan saat menambahkan transaksi.",
                        color = appTextDim(),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recurringList.forEach { item ->
                            val c = categoryOf(item.categoryId)
                            val freqText = when (item.recurringFrequency?.uppercase()) {
                                "DAILY" -> "Harian"
                                "WEEKLY" -> "Mingguan"
                                "MONTHLY" -> "Bulanan"
                                else -> "Rutin"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(c.color.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(c.name.take(1), color = c.color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(item.note.ifBlank { c.name }, color = appTextPrimary(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Box(
                                            modifier = Modifier
                                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                                .background(Sky.copy(alpha = 0.2f))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(freqText, color = Sky, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    val nextDateStr = item.nextRecurringDate?.fmtDate() ?: "-"
                                    Text("Jatuh tempo berikutnya: $nextDateStr", color = appTextDim(), fontSize = 10.sp)
                                }
                                Text("- " + item.amount.rp(), color = Coral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Berhenti",
                                    color = appTextDim(),
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .clickable { vm.stopRecurring(item) }
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

    }

    if (showSetLimitDialog) {
        val currentLimit = spendLimit?.monthlyLimit ?: 0L
        var limitInput by remember { mutableStateOf(if (currentLimit > 0) currentLimit.toString() else "") }
        val limitParsed = limitInput.toLongOrNull() ?: 0L

        AlertDialog(
            onDismissRequest = { showSetLimitDialog = false },
            containerColor = if (isDarkMode) Color(0xFF161B24) else Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppIcon("🛡️", size = 21.dp)
                    Text("Atur Batas Pengeluaran", color = appTextPrimary(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Tentukan batas maksimal total pengeluaran per bulan. Anda akan diperingatkan saat input transaksi mendekati atau melebihi limit.",
                        color = appTextDim(),
                        fontSize = 12.sp
                    )

                    Text(
                        text = limitParsed.rp(),
                        color = if (limitParsed > 0) Sky else (if (isDarkMode) Color.White.copy(alpha = 0.4f) else Color(0xFF94A3B8)),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = limitInput,
                        onValueChange = { input -> limitInput = input.filter { it.isDigit() }.take(12) },
                        placeholder = { Text("Contoh: 3000000", color = appTextDim()) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("spend_limit_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = {
                            Text("Rp", color = Sky, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp))
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Sky,
                            unfocusedBorderColor = if (isDarkMode) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1),
                            focusedTextColor = appTextPrimary(),
                            unfocusedTextColor = appTextPrimary()
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Quick buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = listOf(1_000_000L to "1 Jt", 3_000_000L to "3 Jt", 5_000_000L to "5 Jt", 10_000_000L to "10 Jt")
                        presets.forEach { (amt, label) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9))
                                    .clickable { limitInput = amt.toString() }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = Sky, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.setSpendLimit(limitParsed)
                        showSetLimitDialog = false
                    },
                    enabled = limitParsed > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Sky, contentColor = OnSky),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("btn_save_spend_limit")
                ) {
                    Text("Simpan Limit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (currentLimit > 0) {
                        TextButton(
                            onClick = {
                                vm.removeSpendLimit()
                                showSetLimitDialog = false
                            }
                        ) {
                            Text("Hapus Limit", color = Coral)
                        }
                    }
                    TextButton(onClick = { showSetLimitDialog = false }) {
                        Text("Batal", color = appTextDim())
                    }
                }
            }
        )
    }

    if (showCategoryLimitDialog) {
        var selectedCat by remember {
            mutableStateOf(selectedCategoryForEdit ?: CATEGORIES.firstOrNull { it.income.not() } ?: CATEGORIES.first())
        }
        val allLimits by vm.allSpendLimits.collectAsState()
        val existingLimit = remember(selectedCat, allLimits) {
            allLimits.firstOrNull { it.categoryId == selectedCat.id }?.monthlyLimit ?: 0L
        }
        var limitInput by remember(selectedCat, existingLimit) {
            mutableStateOf(if (existingLimit > 0) existingLimit.toString() else "")
        }
        val limitParsed = limitInput.toLongOrNull() ?: 0L

        AlertDialog(
            onDismissRequest = {
                showCategoryLimitDialog = false
                selectedCategoryForEdit = null
            },
            containerColor = if (isDarkMode) Color(0xFF161B24) else Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppIcon("📊", size = 21.dp)
                    Text("Batas Anggaran Kategori", color = appTextPrimary(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pilih kategori dan tentukan batas maksimal pengeluaran bulanan khusus untuk kategori tersebut.",
                        color = appTextDim(),
                        fontSize = 12.sp
                    )

                    val expenseCategories = remember { CATEGORIES.filter { !it.income } }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        expenseCategories.forEach { c ->
                            val isSel = c.id == selectedCat.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) c.color.copy(alpha = 0.25f) else (if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)))
                                    .border(
                                        1.dp,
                                        if (isSel) c.color else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedCat = c }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = c.name,
                                    color = if (isSel) (if (isDarkMode) Color.White else c.color) else appTextDim(),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Text(
                        text = limitParsed.rp(),
                        color = if (limitParsed > 0) selectedCat.color else (if (isDarkMode) Color.White.copy(alpha = 0.4f) else Color(0xFF94A3B8)),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = limitInput,
                        onValueChange = { input -> limitInput = input.filter { it.isDigit() }.take(12) },
                        placeholder = { Text("Contoh: 1500000", color = appTextDim()) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("category_limit_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = {
                            Text("Rp", color = selectedCat.color, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp))
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = selectedCat.color,
                            unfocusedBorderColor = if (isDarkMode) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1),
                            focusedTextColor = appTextPrimary(),
                            unfocusedTextColor = appTextPrimary()
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = listOf(300_000L to "300rb", 500_000L to "500rb", 1_000_000L to "1 Jt", 2_000_000L to "2 Jt")
                        presets.forEach { (amt, label) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9))
                                    .clickable { limitInput = amt.toString() }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = Sky, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.setCategorySpendLimit(selectedCat.id, limitParsed)
                        showCategoryLimitDialog = false
                        selectedCategoryForEdit = null
                    },
                    enabled = limitParsed > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = selectedCat.color, contentColor = Color(0xFF04213B)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("btn_save_category_limit")
                ) {
                    Text("Simpan Limit ${selectedCat.name}", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (existingLimit > 0) {
                        TextButton(
                            onClick = {
                                vm.removeCategorySpendLimit(selectedCat.id)
                                showCategoryLimitDialog = false
                                selectedCategoryForEdit = null
                            }
                        ) {
                            Text("Hapus", color = Coral)
                        }
                    }
                    TextButton(
                        onClick = {
                            showCategoryLimitDialog = false
                            selectedCategoryForEdit = null
                        }
                    ) {
                        Text("Batal", color = appTextDim())
                    }
                }
            }
        )
    }
}

@Composable
fun CategoryBudgetProgressRow(
    item: MainViewModel.CategoryBudgetProgressItem,
    hideBalance: Boolean,
    onEditLimit: () -> Unit
) {
    val cat = item.category
    val barColor = when {
        item.isOverLimit -> Coral
        item.isNearLimit -> Color(0xFFFBBF24)
        else -> cat.color
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(
                1.dp,
                if (item.isOverLimit) Coral.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onEditLimit)
            .padding(10.dp)
            .testTag("budget_category_${cat.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(cat.color.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat.name.take(1),
                        color = cat.color,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = cat.name,
                            color = appTextPrimary(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (item.customLimit != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Sky.copy(alpha = 0.18f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("Limit Khusus", color = Sky, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        text = if (hideBalance) "Rp ••••••"
                        else if (item.customLimit != null) "${item.spent.rp()} / ${item.customLimit.rp()}"
                        else "${item.spent.rp()} (${item.percentFormatted})",
                        color = appTextDim(),
                        fontSize = 11.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(barColor.copy(alpha = 0.18f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (item.isOverLimit) "⚠️ ${item.percentFormatted}"
                           else if (item.isNearLimit) "⚡ ${item.percentFormatted}"
                           else item.percentFormatted,
                    color = barColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = item.progress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(barColor.copy(alpha = 0.8f), barColor)
                        )
                    )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (item.remaining != null) {
                    if (item.isOverLimit) "Melebihi limit: + ${(item.spent - item.customLimit!!).rp()}"
                    else "Sisa kategori: ${item.remaining.rp()}"
                } else {
                    "${item.txCount} transaksi"
                },
                color = if (item.isOverLimit) Coral else appTextDim(),
                fontSize = 10.sp,
                fontWeight = if (item.isOverLimit) FontWeight.SemiBold else FontWeight.Normal
            )

            Text(
                text = if (item.customLimit != null) "Ubah limit ›" else "+ Atur limit ›",
                color = Sky,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun MutasiScreen(s: UiState, vm: MainViewModel) {
    val allDbTxs by vm.allTransactions.collectAsState()
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var showAllTimeHistory by remember { mutableStateOf(false) }

    val activeTxSource = if (showAllTimeHistory) allDbTxs else s.monthTx
    val filteredTxs = remember(activeTxSource, selectedAccountId) {
        if (selectedAccountId == null) activeTxSource
        else activeTxSource.filter { it.accountId == selectedAccountId }
    }
    val selAcc = s.accounts.firstOrNull { it.first.id == selectedAccountId }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Mutasi Rekening", color = appTextPrimary(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!showAllTimeHistory) Sky.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (!showAllTimeHistory) Sky else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { showAllTimeHistory = false }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Bulan Ini", color = if (!showAllTimeHistory) Sky else appTextDim(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showAllTimeHistory) Sky.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (showAllTimeHistory) Sky else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { showAllTimeHistory = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Semua Database", color = if (showAllTimeHistory) Sky else appTextDim(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (!showAllTimeHistory) {
            item { MonthNav(s, vm) }
        }

        // Account Filter Chips
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val totalCount = activeTxSource.size
                FilterChip(
                    selected = selectedAccountId == null,
                    onClick = { selectedAccountId = null },
                    label = { Text("Semua Rekening ($totalCount)") }
                )
                s.accounts.forEach { (a, _) ->
                    val accType = AccountType.from(a.type)
                    val count = activeTxSource.count { it.accountId == a.id }
                    FilterChip(
                        selected = selectedAccountId == a.id,
                        onClick = { selectedAccountId = a.id },
                        label = { Text("${a.name} ($count)") },
                        leadingIcon = { AppIcon(accType.icon, tint = if (selectedAccountId == a.id) Sky else Dim, size = 16.dp) }
                    )
                }
            }
        }

        // Summary Card for filtered or total
        item {
            val totalIn = filteredTxs.filter { it.type == TxType.IN }.sumOf { it.amount }
            val totalOut = filteredTxs.filter { it.type == TxType.OUT }.sumOf { it.amount }

            if (selAcc != null) {
                val accType = AccountType.from(selAcc.first.type)
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AppIcon(accType.icon, tint = Sky, size = 18.dp)
                                Text("Database: ${selAcc.first.name}", color = Sky, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("Saldo: ${selAcc.second.rp()}", color = if (selAcc.second >= 0) Mint else Coral, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Saldo Awal: ${selAcc.first.initialBalance.rp()}", color = appTextDim(), fontSize = 11.sp)
                            val totalRecorded = allDbTxs.count { it.accountId == selAcc.first.id }
                            Text("$totalRecorded total di DB", color = Sky, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Masuk: + ${totalIn.rp()}", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("Total Keluar: - ${totalOut.rp()}", color = Coral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassCard(Modifier.weight(1f)) {
                        Text("Total masuk", color = appTextDim(), fontSize = 12.sp)
                        Text("+ " + totalIn.rp(), color = Mint, fontWeight = FontWeight.SemiBold)
                    }
                    GlassCard(Modifier.weight(1f)) {
                        Text("Total keluar", color = appTextDim(), fontSize = 12.sp)
                        Text("- " + totalOut.rp(), color = Coral, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (filteredTxs.isEmpty()) {
            item {
                Text(
                    text = if (selAcc != null) "Belum ada transaksi tercatat untuk rekening ${selAcc.first.name} pada cakupan ini."
                           else "Belum ada transaksi pada cakupan ini.",
                    color = appTextDim()
                )
            }
        }
        filteredTxs.groupBy { it.date.fmtDate() }.forEach { (date, list) ->
            item { Title(date) }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    list.forEach { t ->
                        val accName = s.accounts.firstOrNull { it.first.id == t.accountId }?.first?.name
                        TxRow(t = t, accountName = accName) { vm.deleteTx(t) }
                    }
                }
            }
        }
    }
}

@Composable
fun PocketScreen(s: UiState, vm: MainViewModel, onMove: (PocketUi, Boolean) -> Unit, onNew: () -> Unit) {
    val month = s.month.month.getDisplayName(TextStyle.FULL, Locale("id", "ID")).replaceFirstChar { it.uppercase() }
    fun sg(v: Long) = (if (v >= 0) "+ " else "- ") + kotlin.math.abs(v).rp()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Kantong", color = appTextPrimary(), fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        item { MonthNav(s, vm) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !s.allTime, onClick = { vm.setAllTime(false) }, label = { Text("Sampai akhir $month") })
                FilterChip(selected = s.allTime, onClick = { vm.setAllTime(true) }, label = { Text("Total keseluruhan") })
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Total semua kantong", color = appTextDim(), fontSize = 12.sp)
                Text(s.pocketTotal.rp(), color = appTextPrimary(), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Gerakan $month: ${sg(s.pocketMonthMove)}", color = if (s.pocketMonthMove >= 0) Mint else Coral, fontSize = 12.sp)
            }
        }
        items(s.pockets, key = { it.p.id }) { p ->
            val color = Color(p.p.color)
            val pct = if (p.p.goal > 0) (p.balance.toFloat() / p.p.goal).coerceIn(0f, 1f) else 0f
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(p.p.name, color = appTextPrimary(), fontWeight = FontWeight.SemiBold)
                    Text(if (p.p.goal > 0) "${(pct * 100).toInt()}%" else "Tanpa target", color = color, fontSize = 12.sp)
                }
                Text(p.balance.rp(), color = appTextPrimary(), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { pct }, color = color, trackColor = Color.White.copy(.12f),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(8.dp).clip(CircleShape))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (p.p.goal > 0) "Target ${p.p.goal.rp()}" else "", color = appTextDim(), fontSize = 12.sp)
                    Text("$month: ${sg(p.monthMove)}", color = appTextDim(), fontSize = 12.sp)
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ onMove(p, true) }, Modifier.weight(1f)) { Text("Setor") }
                    OutlinedButton({ onMove(p, false) }, Modifier.weight(1f)) { Text("Tarik") }
                }
            }
        }
        item { Button(onNew, Modifier.fillMaxWidth().height(48.dp)) { Text("Kantong baru") } }
    }
}
