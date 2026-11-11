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
import androidx.compose.ui.graphics.graphicsLayer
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
fun TxRow(t: TxEntity, accountName: String? = null, onEdit: (() -> Unit)? = null, onDelete: () -> Unit) {
    // key(t.id): state animasi Liquid Delete melekat pada transaksi, bukan pada posisi baris.
    // Tanpa ini, setelah satu baris terhapus, baris berikutnya mewarisi state "terhapus" dan ikut hilang.
    key(t.id) {
        TxRowContent(t = t, accountName = accountName, onEdit = onEdit, onDelete = onDelete)
    }
}

@Composable
private fun TxRowContent(t: TxEntity, accountName: String?, onEdit: (() -> Unit)?, onDelete: () -> Unit) {
    var isDeleting by remember { mutableStateOf(false) }
    val c = categoryOf(t.categoryId)
    val out = t.type == TxType.OUT
    val isDark = LocalIsDark.current

    LiquidDeleteContainer(
        isDeleting = isDeleting,
        onDeleted = onDelete
    ) {
      // Geser ke kiri untuk menghapus → efek Liquid Delete; geser ke kanan untuk mengubah
      SwipeToDeleteRow(
          onDeleteRequest = { isDeleting = true },
          enabled = !isDeleting,
          label = "Hapus",
          onEditRequest = onEdit,
          modifier = Modifier.testTag("tx_row_${t.id}")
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
        }
      }
    }
}

/** Petunjuk kecil di atas daftar transaksi. */
@Composable
fun SwipeDeleteHint(modifier: Modifier = Modifier) {
    Row(modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIcon("↙", tint = appTextDim(), size = 12.dp, modifier = Modifier.graphicsLayer { rotationZ = 45f })
        Spacer(Modifier.width(4.dp))
        Text("Geser kiri untuk menghapus · kanan untuk mengubah", color = appTextDim(), fontSize = 11.sp)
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
    /** Buka tab Mutasi (daftar transaksi lengkap). */
    onNavigateToMutasi: () -> Unit = {},
    /** Buka menu Rekening & Kantong. */
    onNavigateToAssets: () -> Unit = {},
    /** Buka layar Utang & Piutang. */
    onNavigateToDebts: () -> Unit = {},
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
    val spendLimit by vm.spendLimit.collectAsState()
    var showSetLimitDialog by remember { mutableStateOf(false) }
    var showRenameWallet by remember { mutableStateOf(false) }
    val walletCtx = LocalContext.current
    remember { WalletProfile.init(walletCtx) }
    var showCategoryLimitDialog by remember { mutableStateOf(false) }
    var selectedCategoryForEdit by remember { mutableStateOf<Category?>(null) }
    var selectedSubForEdit by remember { mutableStateOf<String?>(null) }
    var editingTx by remember { mutableStateOf<TxEntity?>(null) }
    val budgetSubs by vm.subcategories.collectAsState()
    val debtList by vm.debts.collectAsState()
    val debtEntryList by vm.debtEntries.collectAsState()

    editingTx?.let { et -> EditTransactionSheet(tx = et, s = s, vm = vm, onDismiss = { editingTx = null }) }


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
            // Kartu saldo 3D "Tilt & Parallax": miring mengikuti kemiringan HP & sentuhan,
            // isi berlapis (koin → teks → tombol kaca) dengan kedalaman berbeda.
            val isSurplus = s.income >= s.expense
            val cashflowDiff = s.income - s.expense
            TiltParallaxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("okx_balance_hero"),
                background = Brush.linearGradient(
                    listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF2E9BEA), Color(0xFF34D3A0))
                ),
                glowColor = Color(0xFF2E9BEA)
            ) {
                TiltCoinDecoration()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.parallax(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Total Nilai Aset", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                AppIcon(
                                    emoji = if (hide) "🙈" else "👁",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    size = 16.dp,
                                    contentDescription = if (hide) "Tampilkan saldo" else "Sembunyikan saldo",
                                    modifier = Modifier.clip(CircleShape).clickable { hide = !hide }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIcon(if (isSurplus) "📈" else "📉", tint = Color.White, size = 12.dp)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = (if (isSurplus) "+ " else "- ") + kotlin.math.abs(cashflowDiff).rp() + " bulan ini",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = h(s.wealth),
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "Rekening: ${h(s.accountTotal)}  ·  Kantong: ${h(s.pocketAllTime)}",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    // Tombol aksi kaca — lapisan terdepan
                    Row(
                        modifier = Modifier.fillMaxWidth().parallax(12.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TxActionTile(TxKind.EXPENSE, "Pengeluaran", highlighted = true, onClick = { onNavigateToAddTxType(0) }, testTag = "okx_btn_send", tileSize = 50.dp)
                        TxActionTile(TxKind.INCOME, "Pemasukan", highlighted = false, onClick = { onNavigateToAddTxType(1) }, testTag = "okx_btn_receive", tileSize = 50.dp)
                        TxActionTile(TxKind.TRANSFER, "Transfer", highlighted = false, onClick = { onNavigateToAddTxType(2) }, testTag = "okx_btn_transfer", tileSize = 50.dp)
                        GlassActionButton(icon = "📊", label = "Analisis", onClick = { onNavigateToAnalytics() }, testTag = "okx_btn_analytics")
                    }
                }
            }
        }
        item {
            // Pintasan ringkas — menggantikan banner besar Analisis AI, Pengingat, dan Ruang Pasangan
            val remindersList by vm.reminders.collectAsState()
            val activeRemindersCount = remindersList.count { it.isEnabled }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeShortcut(
                    icon = "⏰", title = "Pengingat",
                    subtitle = if (activeRemindersCount > 0) "$activeRemindersCount aktif" else "Atur jadwal",
                    accent = Amber, onClick = onNavigateToReminders,
                    modifier = Modifier.weight(1f).testTag("shortcut_reminders")
                )
                HomeShortcut(
                    icon = "✨", title = "Analisis AI", subtitle = "Grafik & insight",
                    accent = Sky, onClick = onNavigateToAnalytics,
                    modifier = Modifier.weight(1f).testTag("shortcut_analytics")
                )
                HomeShortcut(
                    icon = "❤", title = "Pasangan", subtitle = "Ruang berdua",
                    accent = Color(0xFFF472B6), onClick = onNavigateToCoupleSpace,
                    modifier = Modifier.weight(1f).testTag("shortcut_couple")
                )
            }
        }
        item {
            // Utang & Piutang: ringkasan aktif + pintasan ke layar lengkap
            val activeDebts = debtList.filter { !it.isSettled }
            val owe = activeDebts.filter { it.isDebt }.sumOf { it.remainingOf(debtEntryList) }
            val owed = activeDebts.filter { !it.isDebt }.sumOf { it.remainingOf(debtEntryList) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Hairline.copy(alpha = 0.05f))
                    .border(1.dp, Hairline.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
                    .pressScale(onClick = onNavigateToDebts)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("shortcut_debts"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFA78BFA).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) { AppIcon("🤝", tint = Color(0xFFA78BFA), size = 18.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Utang & Piutang", color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (activeDebts.isEmpty()) "Catat pinjaman ke/dari teman dengan rekening, tanggal & jam"
                        else "Utang ${h(owe)} · Piutang ${h(owed)}",
                        color = appTextDim(), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeDebts.isNotEmpty()) {
                    Box(
                        Modifier.clip(RoundedCornerShape(8.dp)).background(Amber.copy(alpha = 0.16f)).padding(horizontal = 7.dp, vertical = 2.dp)
                    ) { Text("${activeDebts.size} aktif", color = Amber, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(6.dp))
                }
                Text("›", color = appTextDim(), fontSize = 20.sp)
            }
        }
        item {
            // Ringkasan bulan: navigasi bulan + pemasukan & pengeluaran dalam satu kartu
            GlassCard(Modifier.fillMaxWidth().testTag("home_month_summary")) {
                MonthNav(s, vm)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon("↙", tint = appIncomeColor(), size = 14.dp)
                            Spacer(Modifier.width(4.dp))
                            Text("Pemasukan", color = appTextDim(), fontSize = 12.sp)
                        }
                        Text("+ " + h(s.income), color = appIncomeColor(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Box(Modifier.width(1.dp).height(34.dp).background(Hairline.copy(alpha = 0.08f)))
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon("↗", tint = appExpenseColor(), size = 14.dp)
                            Spacer(Modifier.width(4.dp))
                            Text("Pengeluaran", color = appTextDim(), fontSize = 12.sp)
                        }
                        Text("- " + h(s.expense), color = appExpenseColor(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Transaksi Terbaru", color = appTextPrimary(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("Rekening & Kantong ›", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onNavigateToAssets() }.padding(4.dp).testTag("btn_home_to_assets"))
            }
        }
        item {
                // Transaksi terbaru (Liquid Delete); daftar lengkap ada di tab Mutasi
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (s.recent.isEmpty()) {
                        Text("Belum ada transaksi di bulan ini", color = appTextDim(), fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                    } else {
                        SwipeDeleteHint()
                    }
                    s.recent.forEach { t ->
                        val accName = s.accounts.firstOrNull { it.first.id == t.accountId }?.first?.name
                        TxRow(t = t, accountName = accName, onEdit = { editingTx = t }) { vm.deleteTx(t) }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Hairline.copy(alpha = 0.05f))
                            .clickable { onNavigateToMutasi() }
                            .padding(vertical = 12.dp)
                            .testTag("btn_see_all_tx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Lihat semua di Mutasi ›", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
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
                val categoryBreakdown = remember(s.monthTx, limitAmount, allLimits, budgetSubs) {
                    vm.getCategoryBudgetBreakdown(s.monthTx, limitAmount, allLimits, budgetSubs)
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
                                    text = "${categoryBreakdown.count { it.subcategory == null }} kategori",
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
                                    selectedSubForEdit = item.subcategory?.id
                                    showCategoryLimitDialog = true
                                }
                            )
                        }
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
        // null = batas untuk seluruh kategori; selain itu ID subkategori (disimpan di SpendLimitEntity.categoryId)
        var selectedSubId by remember { mutableStateOf(selectedSubForEdit) }
        val catSubs = budgetSubs.filter { it.parentCategoryId == selectedCat.id }
        val selectedSub = catSubs.firstOrNull { it.id == selectedSubId }
        val targetId = selectedSub?.id ?: selectedCat.id
        val targetName = selectedSub?.let { "${selectedCat.name} › ${it.name}" } ?: selectedCat.name
        val allLimits by vm.allSpendLimits.collectAsState()
        val existingLimit = remember(targetId, allLimits) {
            allLimits.firstOrNull { it.categoryId == targetId }?.monthlyLimit ?: 0L
        }
        val closeLimitDialog = {
            showCategoryLimitDialog = false
            selectedCategoryForEdit = null
            selectedSubForEdit = null
        }
        var limitInput by remember(targetId, existingLimit) {
            mutableStateOf(if (existingLimit > 0) existingLimit.toString() else "")
        }
        val limitParsed = limitInput.toLongOrNull() ?: 0L

        AlertDialog(
            onDismissRequest = closeLimitDialog,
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
                        "Pilih kategori (atau salah satu subkategorinya) lalu tentukan batas maksimal pengeluaran bulanannya.",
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
                                    .clickable { if (c.id != selectedCat.id) { selectedCat = c; selectedSubId = null } }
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

                    if (catSubs.isNotEmpty()) {
                        Text("Berlaku untuk", color = appTextDim(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("category_limit_sub_chips"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val chipBg = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
                            val allSel = selectedSubId == null
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (allSel) selectedCat.color.copy(alpha = 0.25f) else chipBg)
                                    .border(1.dp, if (allSel) selectedCat.color else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable { selectedSubId = null }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectedCat.icon.isNotBlank()) {
                                    AppIcon(selectedCat.icon, tint = selectedCat.color, size = 13.dp)
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    "Semua ${selectedCat.name}",
                                    color = if (allSel) appTextPrimary() else appTextDim(),
                                    fontSize = 11.sp,
                                    fontWeight = if (allSel) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                            catSubs.forEach { sub ->
                                val isSel = sub.id == selectedSubId
                                val hasLimit = allLimits.any { it.categoryId == sub.id && it.monthlyLimit > 0 }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) selectedCat.color.copy(alpha = 0.25f) else chipBg)
                                        .border(1.dp, if (isSel) selectedCat.color else Color.Transparent, RoundedCornerShape(8.dp))
                                        .clickable { selectedSubId = sub.id }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppIcon(sub.displayIcon, tint = selectedCat.color, size = 13.dp)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        sub.name + if (hasLimit) " •" else "",
                                        color = if (isSel) appTextPrimary() else appTextDim(),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                        if (selectedSub != null) {
                            Text(
                                "Dihitung dari transaksi ${selectedCat.name} yang memakai subkategori ${selectedSub.name}.",
                                color = appTextDim(), fontSize = 10.sp
                            )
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
                        vm.setCategorySpendLimit(targetId, limitParsed)
                        closeLimitDialog()
                    },
                    enabled = limitParsed > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = selectedCat.color, contentColor = Color(0xFF04213B)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("btn_save_category_limit")
                ) {
                    Text("Simpan Limit ${selectedSub?.name ?: selectedCat.name}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (existingLimit > 0) {
                        TextButton(
                            onClick = {
                                vm.removeCategorySpendLimit(targetId)
                                closeLimitDialog()
                            }
                        ) {
                            Text("Hapus", color = Coral)
                        }
                    }
                    TextButton(onClick = closeLimitDialog) {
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
            .padding(start = if (item.subcategory != null) 22.dp else 10.dp, top = 10.dp, end = 10.dp, bottom = 10.dp)
            .testTag("budget_category_${item.limitTargetId}"),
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
                    val rowIcon = item.displayIcon
                    if (rowIcon.isNotBlank()) {
                        AppIcon(rowIcon, tint = cat.color, size = 15.dp)
                    } else {
                        Text(
                            text = cat.name.take(1),
                            color = cat.color,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = item.displayName,
                            color = appTextPrimary(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.customLimit != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Sky.copy(alpha = 0.18f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(if (item.subcategory != null) "Subkategori" else "Limit Khusus", color = Sky, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
                    else "Sisa ${if (item.subcategory != null) "subkategori" else "kategori"}: ${item.remaining.rp()}"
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
    var editingTx by remember { mutableStateOf<TxEntity?>(null) }
    editingTx?.let { et -> EditTransactionSheet(tx = et, s = s, vm = vm, onDismiss = { editingTx = null }) }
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
                        leadingIcon = { AppIcon(a.displayIcon, tint = if (selectedAccountId == a.id) Sky else Dim, size = 16.dp) }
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
                                AppIcon(selAcc.first.displayIcon, tint = Sky, size = 18.dp)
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
        } else {
            item { SwipeDeleteHint() }
        }
        filteredTxs.groupBy { it.date.fmtDate() }.forEach { (date, list) ->
            item { Title(date) }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    list.forEach { t ->
                        val accName = s.accounts.firstOrNull { it.first.id == t.accountId }?.first?.name
                        TxRow(t = t, accountName = accName, onEdit = { editingTx = t }) { vm.deleteTx(t) }
                    }
                }
            }
        }
    }
}

/** Kartu pintasan kecil di Beranda. */
@Composable
fun HomeShortcut(
    icon: String,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Hairline.copy(alpha = 0.05f))
            .border(1.dp, Hairline.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
            .pressScale(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) { AppIcon(icon, tint = accent, size = 17.dp) }
        Spacer(Modifier.height(10.dp))
        Text(title, color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(subtitle, color = appTextDim(), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
