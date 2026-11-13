package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConversationCard
import com.example.data.model.CoupleSpace
import com.example.data.model.CoupleWallet
import com.example.data.model.walletNameProblem
import com.example.data.model.FamilyGoal
import com.example.data.model.FinancialHealthReport
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.moneymanager.AppBadgeShape
import com.example.moneymanager.SwipeToDeleteRow
import com.example.moneymanager.IconChoiceRow
import com.example.moneymanager.AppIcon
import com.example.moneymanager.BankBlueDeep
import com.example.moneymanager.BankBlueMid
import com.example.moneymanager.AppChip
import com.example.moneymanager.AppFieldShape
import com.example.moneymanager.AppPrimaryButton
import com.example.moneymanager.AppSpace
import com.example.moneymanager.AppTonalButton
import com.example.moneymanager.AppType
import com.example.moneymanager.Coral
import com.example.moneymanager.DialogSurface
import com.example.moneymanager.DialogTitle
import com.example.moneymanager.Dim
import com.example.moneymanager.EmptyState
import com.example.moneymanager.FormLabel
import com.example.moneymanager.GlassCard
import com.example.moneymanager.GooseyCenter
import com.example.moneymanager.I18n
import com.example.moneymanager.ImeFirstBack
import com.example.moneymanager.ImeFirstSheetProperties
import com.example.moneymanager.Hairline
import com.example.moneymanager.Ink
import com.example.moneymanager.OnSky
import com.example.moneymanager.SectionTitle
import com.example.moneymanager.Sky
import com.example.moneymanager.StatusBadge
import com.example.moneymanager.Warn
import com.example.moneymanager.appExpenseColor
import com.example.moneymanager.appFieldColors
import com.example.moneymanager.appIncomeColor
import com.example.moneymanager.appTextDim
import com.example.moneymanager.appTextPrimary
import com.example.moneymanager.appTrackColor
import com.example.moneymanager.rp
import com.example.moneymanager.fmtDate
import com.example.moneymanager.LocalIsDark
import com.example.moneymanager.tr

/** Ruang bawah daftar agar isi terakhir tidak tertutup tab bar. */
private val ListPadding = PaddingValues(start = AppSpace.screen, top = 4.dp, end = AppSpace.screen, bottom = AppSpace.bottomBar)

/** Kategori cepat transaksi bersama (disimpan apa adanya, ditampilkan lewat tr()). */
private val EXPENSE_CATEGORIES = listOf("Makanan & Minuman", "Kebutuhan Rumah Tangga", "Tagihan", "Transportasi", "Kesehatan", "Hiburan", "Lainnya")
private val INCOME_CATEGORIES = listOf("Gaji", "Bonus", "Usaha", "Lainnya")

/** Kode patungan lama ("50_50" dst.) ke label yang terbaca; label dari form dipakai apa adanya. */
private fun splitLabel(code: String): String = when (code) {
    "50_50" -> tr("Patungan 50:50")
    "100_PAID_BY_ME", "100_PAID_BY_PARTNER" -> tr("Dibayar penuh satu orang")
    "FAIR_SHARE" -> tr("Proporsional gaji")
    else -> tr(code)
}

/** Saring daftar transaksi: 0 semua, 1 pengeluaran, 2 pemasukan. */
internal fun filterTransactions(txs: List<SharedTransaction>, filter: Int): List<SharedTransaction> = when (filter) {
    1 -> txs.filter { it.type == "EXPENSE" }
    2 -> txs.filter { it.type == "INCOME" }
    else -> txs
}

/** Kelompokkan per bulan (urutan masuk dipertahankan, jadi bulan terbaru dulu bila daftar sudah terurut). */
internal fun groupByMonth(txs: List<SharedTransaction>, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): List<Pair<java.time.YearMonth, List<SharedTransaction>>> =
    txs.groupBy { java.time.YearMonth.from(java.time.Instant.ofEpochMilli(it.dateMillis).atZone(zone)) }.toList()

private fun monthLabel(ym: java.time.YearMonth): String =
    ym.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.forLanguageTag(I18n.lang.code)))

/** Sisa hari ke tenggat (negatif bila lewat); null bila tanpa tenggat. */
internal fun goalDaysLeft(targetDateMillis: Long?, nowMillis: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Int? {
    if (targetDateMillis == null || targetDateMillis <= 0) return null
    val to = java.time.Instant.ofEpochMilli(targetDateMillis).atZone(zone).toLocalDate()
    val from = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    return java.time.temporal.ChronoUnit.DAYS.between(from, to).toInt()
}

/** Setoran per bulan agar target tercapai sebelum tenggat (paling sedikit 1 bulan). */
internal fun goalMonthlyNeed(goal: FamilyGoal, daysLeft: Int): Double {
    val months = kotlin.math.ceil(daysLeft / 30.0).toInt().coerceAtLeast(1)
    return (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0) / months
}

/** Titik ribuan saat mengetik angka ("1250000" tampil "1.250.000"); nilai yang disimpan tetap digit saja. */
internal object ThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val d = text.text
        val n = d.length
        val sb = StringBuilder()
        d.forEachIndexed { i, c -> if (i > 0 && (n - i) % 3 == 0) sb.append('.'); sb.append(c) }
        val tm = IntArray(n + 1) { o -> o + (1 until o).count { (n - it) % 3 == 0 } }
        return TransformedText(AnnotatedString(sb.toString()), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = tm[offset.coerceIn(0, n)]
            override fun transformedToOriginal(offset: Int) = tm.indexOfLast { it <= offset }.coerceAtLeast(0)
        })
    }
}

private fun Double.rupiah(): String = kotlin.math.round(this).toLong().rp()

@Composable
fun CoupleCollaborationScreen(
    coupleSpace: CoupleSpace,
    myUid: String,
    sharedTransactions: List<SharedTransaction>,
    familyGoals: List<FamilyGoal>,
    groceries: List<GroceryItem>,
    conversationCards: List<ConversationCard>,
    financialHealth: FinancialHealthReport,
    onAddSharedTransaction: (title: String, amount: Double, type: String, category: String, wallet: String, splitType: String, notes: String) -> Unit,
    onDeleteSharedTransaction: (String) -> Unit,
    onEditSharedTransaction: (txId: String, title: String, amount: Double, type: String, category: String, wallet: String, splitType: String, notes: String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onAddReaction: (txId: String, emoji: String) -> Unit,
    onUpdateIncomes: (p1Income: Double, p2Income: Double) -> Unit,
    onAddGoal: (title: String, targetAmount: Double, category: String, targetDateMillis: Long?) -> Unit,
    onEditGoal: (goalId: String, title: String, targetAmount: Double, targetDateMillis: Long?) -> Unit = { _, _, _, _ -> },
    onDeleteGoal: (String) -> Unit = {},
    onDepositGoal: (goalId: String, amount: Double) -> Unit,
    onAddGrocery: (String) -> Unit,
    onToggleGrocery: (String, Boolean) -> Unit,
    onDeleteGrocery: (String) -> Unit,
    onClearBoughtGroceries: (List<String>) -> Unit = {},
    onAnswerCard: (String) -> Unit,
    onInvitePartnerClick: () -> Unit,
    onJoinWithCodeClick: () -> Unit = {},
    wallets: List<CoupleWallet> = SerumaConstants.DEFAULT_WALLETS.mapIndexed { i, (n, ic) -> CoupleWallet("w_default_$i", n, ic, i) },
    onSaveWallet: (id: String?, name: String, icon: String) -> Unit = { _, _, _ -> },
    onDeleteWallet: (String) -> Unit = {},
    cycleState: com.example.data.model.CycleUiState = com.example.data.model.CycleUiState(loaded = true),
    cycleActions: CycleActions = CycleActions(),
    cycleToday: java.time.LocalDate = java.time.LocalDate.now()
) {
    var showWallets by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddTxSheet by remember { mutableStateOf(false) }
    var showAddGoalSheet by remember { mutableStateOf(false) }
    var depositGoalTarget by remember { mutableStateOf<FamilyGoal?>(null) }
    var editTx by remember { mutableStateOf<SharedTransaction?>(null) }
    var editGoal by remember { mutableStateOf<FamilyGoal?>(null) }
    var confirmDeleteGoal by remember { mutableStateOf<FamilyGoal?>(null) }
    var confirmDeleteTx by remember { mutableStateOf<SharedTransaction?>(null) }

    val tabs = listOf(
        tr("Kas Bersama"),
        tr("Kesehatan"),
        tr("Bagi Adil"),
        tr("Impian"),
        tr("Belanja"),
        tr("Kartu Obrolan"),
        tr("Siklus")
    )

    Column(Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().testTag("couple_tabs"),
            contentPadding = PaddingValues(horizontal = AppSpace.screen, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(tabs) { idx, label ->
                AppChip(text = label, selected = selectedTab == idx, onClick = { selectedTab = idx })
            }
        }

        Text(
            when (selectedTab) {
                0 -> tr("Catat uang masuk dan keluar berdua. Ketuk transaksi untuk mengubah atau menghapusnya.")
                1 -> tr("Skor kesehatan keuangan dari transaksi bersama, beserta saran perbaikannya.")
                2 -> tr("Hitung porsi patungan yang adil sesuai penghasilan masing-masing.")
                3 -> tr("Buat target tabungan bersama dan isi setorannya sedikit demi sedikit.")
                4 -> tr("Daftar belanja bersama. Centang barang yang sudah dibeli, lalu bersihkan sekaligus.")
                5 -> tr("Ketuk kartu untuk membuka pertanyaan, bahas berdua, lalu ambil kartu lain.")
                else -> tr("Catat haid dan lihat perkiraan siklus berikutnya. Catatan harian hanya Anda yang bisa melihat.")
            },
            color = Dim, fontSize = AppType.label,
            modifier = Modifier.padding(horizontal = AppSpace.screen).padding(bottom = 4.dp).testTag("couple_tab_hint")
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> SharedTransactionsView(
                    coupleSpace = coupleSpace,
                    sharedTransactions = sharedTransactions,
                    myUid = myUid,
                    onAddTxClick = { showAddTxSheet = true },
                    onManageWallets = { showWallets = true },
                    onEditTx = { editTx = it },
                    onAddReaction = onAddReaction,
                    onInvitePartnerClick = onInvitePartnerClick,
                    onJoinWithCodeClick = onJoinWithCodeClick
                )
                1 -> FinancialHealthView(health = financialHealth)
                2 -> FairShareCalculatorView(coupleSpace = coupleSpace, sharedTransactions = sharedTransactions, onSaveIncomes = onUpdateIncomes)
                3 -> FamilyGoalsView(
                    goals = familyGoals,
                    onAddGoalClick = { showAddGoalSheet = true },
                    onDepositClick = { depositGoalTarget = it },
                    onEditClick = { editGoal = it }
                )
                4 -> GroceriesView(
                    groceries = groceries,
                    onAddGrocery = onAddGrocery,
                    onToggle = onToggleGrocery,
                    onDelete = onDeleteGrocery,
                    onClearBought = onClearBoughtGroceries
                )
                5 -> ConversationCardsView(cards = conversationCards, onAnswer = onAnswerCard)
                6 -> CycleTab(state = cycleState, actions = cycleActions, today = cycleToday, modifier = Modifier.fillMaxSize())
            }
        }
    }

    if (showAddTxSheet) {
        AddSharedTransactionSheet(
            wallets = wallets,
            onDismiss = { showAddTxSheet = false },
            onSave = { title, amount, type, category, wallet, split, notes ->
                onAddSharedTransaction(title, amount, type, category, wallet, split, notes)
                showAddTxSheet = false
            }
        )
    }

    if (showWallets) WalletManagerSheet(wallets = wallets, onSave = onSaveWallet, onDelete = onDeleteWallet, onDismiss = { showWallets = false })

    editTx?.let { tx ->
        AddSharedTransactionSheet(
            wallets = wallets,
            initial = tx,
            onDismiss = { editTx = null },
            onSave = { title, amount, type, category, wallet, split, notes ->
                onEditSharedTransaction(tx.id, title, amount, type, category, wallet, split, notes)
                editTx = null
            },
            onDelete = { editTx = null; confirmDeleteTx = tx }
        )
    }

    if (showAddGoalSheet) {
        GoalSheet(
            initial = null,
            onDismiss = { showAddGoalSheet = false },
            onSave = { title, target, date ->
                onAddGoal(title, target, "Tabungan Bersama", date)
                showAddGoalSheet = false
            }
        )
    }

    editGoal?.let { goal ->
        GoalSheet(
            initial = goal,
            onDismiss = { editGoal = null },
            onSave = { title, target, date ->
                onEditGoal(goal.id, title, target, date)
                editGoal = null
            },
            onDelete = { editGoal = null; confirmDeleteGoal = goal }
        )
    }

    confirmDeleteGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { confirmDeleteGoal = null },
            containerColor = DialogSurface,
            title = { DialogTitle(tr("Hapus target?")) },
            text = {
                Text(
                    tr("{0} dan setoran {1} akan hilang untuk kalian berdua.", goal.title, goal.currentAmount.rupiah()),
                    color = appTextDim(), fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { onDeleteGoal(goal.id); confirmDeleteGoal = null }) {
                    Text(tr("Hapus"), color = Coral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteGoal = null }) { Text(tr("Batal"), color = Dim) } }
        )
    }

    depositGoalTarget?.let { goal ->
        DepositGoalDialog(
            goal = goal,
            onDismiss = { depositGoalTarget = null },
            onDeposit = { amount ->
                onDepositGoal(goal.id, amount)
                depositGoalTarget = null
                val reached = goal.targetAmount > 0 && goal.currentAmount < goal.targetAmount && goal.currentAmount + amount >= goal.targetAmount
                GooseyCenter.toast(if (reached) tr("Selamat, {0} tercapai! 🎉", goal.title) else tr("{0} masuk ke {1}", amount.rupiah(), goal.title))
            }
        )
    }

    confirmDeleteTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTx = null },
            containerColor = DialogSurface,
            title = { DialogTitle(tr("Hapus transaksi?")) },
            text = {
                Text(
                    tr("{0} ({1}) akan hilang dari ruang ini untuk kalian berdua.", tx.title, tx.amount.rupiah()),
                    color = appTextDim(), fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { onDeleteSharedTransaction(tx.id); confirmDeleteTx = null }) {
                    Text(tr("Hapus"), color = Coral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteTx = null }) { Text(tr("Batal"), color = Dim) } }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Status pasangan
// ---------------------------------------------------------------------------------------------

/** Kartu undangan untuk pembuat ruang selama pasangan belum bergabung. */
@Composable
fun InvitePartnerCard(
    coupleSpace: CoupleSpace,
    onShare: () -> Unit,
    onJoinWithCodeClick: () -> Unit
) {
    val context = LocalContext.current
    GlassCard(Modifier.fillMaxWidth().testTag("card_invite_partner")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Menunggu pasangan bergabung"), color = Ink, fontSize = AppType.sectionTitle, fontWeight = FontWeight.SemiBold)
                Text(coupleSpace.coupleName, color = Dim, fontSize = AppType.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusBadge(tr("Menunggu"), Warn)
        }
        Spacer(Modifier.height(14.dp))
        Text(tr("Kode undangan"), color = Dim, fontSize = AppType.caption, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(AppFieldShape)
                .background(Sky.copy(alpha = 0.10f))
                .border(1.dp, Sky.copy(alpha = 0.35f), AppFieldShape)
                .clickable { copyCoupleText(context, coupleSpace.inviteCode, tr("Kode undangan disalin")) }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                coupleSpace.inviteCode,
                color = Sky, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp,
                modifier = Modifier.testTag("text_invite_code")
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            tr("Kirim kode atau tautan ini ke pasangan. Sambil menunggu, Anda sudah bisa mencatat di sini."),
            color = Dim, fontSize = AppType.label, lineHeight = 17.sp
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppPrimaryButton(
                text = tr("Bagikan"),
                onClick = onShare,
                modifier = Modifier.weight(1f).testTag("btn_share_invite")
            )
            AppTonalButton(
                text = tr("Salin tautan"),
                onClick = { copyCoupleText(context, coupleSpace.inviteLink, tr("Tautan undangan disalin")) },
                modifier = Modifier.weight(1f).testTag("btn_copy_invite")
            )
        }
        TextButton(onClick = onJoinWithCodeClick, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(tr("Punya kode dari pasangan? Gabung"), color = Sky, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Ringkas: dua anggota ruang dengan perannya. */
@Composable
private fun PairedCard(coupleSpace: CoupleSpace, myUid: String) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeartBadgeSmall()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(coupleSpace.coupleName, color = Ink, fontSize = AppType.sectionTitle, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val me = if (myUid == coupleSpace.partner1Uid) 1 else 2
                Text(
                    memberLine(coupleSpace.partner1Name, coupleSpace.partner1Role, me == 1) + "  ·  " +
                        memberLine(coupleSpace.partner2Name.orEmpty(), coupleSpace.partner2Role ?: "Pasangan", me == 2),
                    color = Dim, fontSize = AppType.label, maxLines = 2
                )
            }
            StatusBadge(tr("Terhubung"), appIncomeColor())
        }
    }
}

private fun memberLine(name: String, role: String, isMe: Boolean): String =
    if (isMe) tr("{0} ({1}, Anda)", name, tr(role)) else tr("{0} ({1})", name, tr(role))

// ---------------------------------------------------------------------------------------------
// Tab 0: kas bersama
// ---------------------------------------------------------------------------------------------

@Composable
fun SharedTransactionsView(
    coupleSpace: CoupleSpace,
    sharedTransactions: List<SharedTransaction>,
    myUid: String,
    onAddTxClick: () -> Unit,
    onManageWallets: () -> Unit = {},
    onEditTx: (SharedTransaction) -> Unit,
    onAddReaction: (txId: String, emoji: String) -> Unit,
    onInvitePartnerClick: () -> Unit,
    onJoinWithCodeClick: () -> Unit
) {
    val totalExpense = sharedTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val totalIncome = sharedTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val balance = totalIncome - totalExpense
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val groups = remember(sharedTransactions, filter) { groupByMonth(filterTransactions(sharedTransactions, filter)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("couple_tab_cash"),
        contentPadding = ListPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (coupleSpace.isPaired) PairedCard(coupleSpace, myUid)
            else InvitePartnerCard(coupleSpace, onShare = onInvitePartnerClick, onJoinWithCodeClick = onJoinWithCodeClick)
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(tr("Saldo kas bersama"), color = appTextDim(), fontSize = AppType.label)
                Text(
                    (if (balance < 0) "- " else "") + kotlin.math.abs(balance).rupiah(),
                    color = if (balance < 0) appExpenseColor() else appTextPrimary(),
                    fontSize = 24.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Pemasukan"), color = appTextDim(), fontSize = AppType.caption)
                        Text(totalIncome.rupiah(), color = appIncomeColor(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(tr("Pengeluaran"), color = appTextDim(), fontSize = AppType.caption)
                        Text(totalExpense.rupiah(), color = appExpenseColor(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            SectionTitle(tr("Transaksi bersama"), modifier = Modifier.padding(top = 4.dp)) {
                AppTonalButton(
                    text = tr("Kantong"),
                    onClick = onManageWallets,
                    height = 36.dp,
                    modifier = Modifier.padding(start = 8.dp).testTag("btn_manage_wallets")
                )
                AppTonalButton(
                    text = tr("Catat"),
                    onClick = onAddTxClick,
                    height = 36.dp,
                    modifier = Modifier.padding(start = 8.dp).testTag("btn_add_shared_tx")
                )
            }
        }

        if (sharedTransactions.isEmpty()) {
            item {
                EmptyState(
                    icon = "👛",
                    title = tr("Belum ada transaksi bersama"),
                    subtitle = tr("Catat belanja atau tagihan rumah agar kalian berdua bisa melihatnya.")
                )
            }
        } else {
            item {
                Row(Modifier.testTag("tx_filter"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(tr("Semua"), tr("Pengeluaran"), tr("Pemasukan")).forEachIndexed { i, label ->
                        AppChip(text = label, selected = filter == i, onClick = { filter = i })
                    }
                }
            }
            if (groups.isEmpty()) {
                item { EmptyState(icon = "🔍", title = tr("Tidak ada transaksi di pilihan ini")) }
            }
            groups.forEach { (month, list) ->
                item(key = "month_$month") {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(monthLabel(month), color = Ink, fontSize = AppType.label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        val out = list.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                        if (out > 0) Text(tr("Keluar {0}", out.rupiah()), color = Dim, fontSize = AppType.caption)
                    }
                }
                items(list, key = { it.id }) { tx ->
                    SharedTransactionCard(
                        tx = tx,
                        myUid = myUid,
                        onClick = { onEditTx(tx) },
                        onAddReaction = { emoji -> onAddReaction(tx.id, emoji) }
                    )
                }
            }
        }
    }
}

@Composable
fun SharedTransactionCard(
    tx: SharedTransaction,
    myUid: String,
    onClick: () -> Unit,
    onAddReaction: (String) -> Unit
) {
    val isExpense = tx.type == "EXPENSE"
    GlassCard(Modifier.fillMaxWidth().testTag("tx_card"), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(tx.title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    tr("Oleh {0}", tx.paidByName.ifBlank { tr("Pasangan") }) + " · " + tr(tx.wallet) +
                        if (tx.dateMillis > 0) " · " + tx.dateMillis.fmtDate() else "",
                    color = Dim, fontSize = AppType.caption, maxLines = 2
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                (if (isExpense) "- " else "+ ") + tx.amount.rupiah(),
                color = if (isExpense) appExpenseColor() else appIncomeColor(),
                fontSize = 15.sp, fontWeight = FontWeight.Bold
            )
        }
        if (tx.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tx.notes, color = Dim, fontSize = AppType.label, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isExpense && tx.splitType.isNotBlank()) {
                Text(
                    splitLabel(tx.splitType), color = Dim, fontSize = AppType.badge, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(AppBadgeShape)
                        .background(Hairline.copy(alpha = 0.07f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            listOf("❤️", "👍", "👏").forEach { emoji ->
                val mine = tx.reactions[myUid] == emoji
                val count = tx.reactions.values.count { it == emoji }
                // Area ketuk 48dp, tampilan lingkaran tetap ringkas
                Box(
                    Modifier.clickable { onAddReaction(emoji) }.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (mine) Sky.copy(alpha = 0.18f) else Hairline.copy(alpha = 0.06f))
                            .border(1.dp, if (mine) Sky else Color.Transparent, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (count > 1) "$emoji $count" else emoji, fontSize = 13.sp, color = Ink)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 1: kesehatan keuangan
// ---------------------------------------------------------------------------------------------

@Composable
fun FinancialHealthView(health: FinancialHealthReport) {
    val good = health.score >= 70
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("couple_tab_health"),
        contentPadding = ListPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { health.score / 100f },
                            modifier = Modifier.size(92.dp),
                            color = if (good) Sky else Warn,
                            strokeWidth = 9.dp,
                            trackColor = appTrackColor()
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${health.score}", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Black)
                            Text("/100", color = Dim, fontSize = AppType.caption)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("Skor keuangan berdua"), color = Dim, fontSize = AppType.label)
                        Text(tr(health.status), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr("Dihitung dari transaksi dan target impian di ruang ini."),
                            color = Dim, fontSize = AppType.caption, lineHeight = 15.sp
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(tr("Pemasukan"), health.incomeTotal.rupiah(), appIncomeColor(), Modifier.weight(1f))
                StatTile(tr("Pengeluaran"), health.expensesTotal.rupiah(), appExpenseColor(), Modifier.weight(1f))
            }
        }
        item {
            StatTile(tr("Bagian yang ditabung"), "${health.savingsRatio.toInt()}%", Sky, Modifier.fillMaxWidth())
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle(tr("Saran"))
                Spacer(Modifier.height(8.dp))
                health.adviceList.forEach { tip ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier.padding(top = 6.dp).size(6.dp).clip(CircleShape).background(Sky)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(tr(tip), color = Ink, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier) {
        Text(label, color = appTextDim(), fontSize = AppType.caption)
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 2: bagi adil sesuai penghasilan
// ---------------------------------------------------------------------------------------------

@Composable
fun FairShareCalculatorView(
    coupleSpace: CoupleSpace,
    sharedTransactions: List<SharedTransaction>,
    onSaveIncomes: (Double, Double) -> Unit
) {
    val focus = LocalFocusManager.current
    val name1 = coupleSpace.partner1Name.ifBlank { tr("Pasangan 1") }
    val name2 = coupleSpace.partner2Name?.takeIf { it.isNotBlank() } ?: tr("Pasangan 2")
    // Pengeluaran bersama bulan ini sebagai isian awal
    val monthExpense = remember(sharedTransactions) {
        val start = java.time.LocalDate.now().withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        sharedTransactions.filter { it.type == "EXPENSE" && it.dateMillis >= start }.sumOf { it.amount }
    }
    var income1Text by rememberSaveable(coupleSpace.id) { mutableStateOf(coupleSpace.partner1Income.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var income2Text by rememberSaveable(coupleSpace.id) { mutableStateOf(coupleSpace.partner2Income.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var expenseText by rememberSaveable(coupleSpace.id) { mutableStateOf(monthExpense.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }

    val i1 = income1Text.toDoubleOrNull() ?: 0.0
    val i2 = income2Text.toDoubleOrNull() ?: 0.0
    val total = i1 + i2
    val ratio1 = if (total > 0) i1 / total else 0.5
    val expense = expenseText.toDoubleOrNull() ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding().testTag("couple_tab_fairshare"),
        contentPadding = ListPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle(tr("Bagi adil sesuai penghasilan"))
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("Yang penghasilannya lebih besar menanggung bagian lebih besar dari pengeluaran bersama."),
                    color = Dim, fontSize = AppType.label, lineHeight = 17.sp
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoneyField(income1Text, { income1Text = it }, tr("Penghasilan {0} per bulan", name1), "input_income_1")
                    MoneyField(income2Text, { income2Text = it }, tr("Penghasilan {0} per bulan", name2), "input_income_2")
                    MoneyField(expenseText, { expenseText = it }, tr("Pengeluaran bersama per bulan"), "input_shared_expense", ImeAction.Done) { focus.clearFocus() }
                    AppPrimaryButton(
                        text = tr("Simpan penghasilan"),
                        enabled = total > 0,
                        onClick = {
                            focus.clearFocus()
                            onSaveIncomes(i1, i2)
                            GooseyCenter.toast(tr("Penghasilan disimpan"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("btn_save_incomes")
                    )
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle(tr("Hasil"))
                Spacer(Modifier.height(10.dp))
                if (total <= 0 || expense <= 0) {
                    Text(tr("Isi penghasilan dan pengeluaran bersama untuk melihat pembagiannya."), color = Dim, fontSize = AppType.label)
                } else {
                    ShareRow(name1, ratio1, expense * ratio1)
                    Spacer(Modifier.height(8.dp))
                    ShareRow(name2, 1 - ratio1, expense * (1 - ratio1))
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { ratio1.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Sky,
                        trackColor = appIncomeColor().copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareRow(name: String, ratio: Double, amount: Double) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("$name (${kotlin.math.round(ratio * 100).toInt()}%)", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(amount.rupiah(), color = Sky, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 3: target impian
// ---------------------------------------------------------------------------------------------

@Composable
fun FamilyGoalsView(
    goals: List<FamilyGoal>,
    onAddGoalClick: () -> Unit,
    onDepositClick: (FamilyGoal) -> Unit,
    onEditClick: (FamilyGoal) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("couple_tab_goals"),
        contentPadding = ListPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionTitle(tr("Target impian bersama")) {
                AppTonalButton(
                    text = tr("Target baru"),
                    onClick = onAddGoalClick,
                    height = 36.dp,
                    modifier = Modifier.padding(start = 8.dp).testTag("btn_add_goal")
                )
            }
        }
        if (goals.isEmpty()) {
            item {
                EmptyState(
                    icon = "🎯",
                    title = tr("Belum ada target impian"),
                    subtitle = tr("Contoh: dana darurat, DP rumah, atau liburan berdua.")
                )
            }
        }
        items(goals, key = { it.id }) { goal ->
            val progress = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
            val done = progress >= 1f
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(goal.title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    StatusBadge(if (done) tr("Tercapai") else "${(progress * 100).toInt()}%", if (done) appIncomeColor() else Sky)
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (done) appIncomeColor() else Sky,
                    trackColor = appTrackColor()
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Terkumpul"), color = appTextDim(), fontSize = AppType.caption)
                        Text(
                            tr("{0} dari {1}", goal.currentAmount.rupiah(), goal.targetAmount.rupiah()),
                            color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = { onEditClick(goal) }, modifier = Modifier.testTag("btn_edit_goal")) {
                        Icon(Icons.Default.Edit, contentDescription = tr("Ubah"), tint = Dim, modifier = Modifier.size(20.dp))
                    }
                    AppTonalButton(
                        text = tr("Setor"),
                        onClick = { onDepositClick(goal) },
                        height = 36.dp,
                        modifier = Modifier.testTag("btn_deposit_goal")
                    )
                }
                val daysLeft = goalDaysLeft(goal.targetDateMillis, System.currentTimeMillis())
                if (done) {
                    Spacer(Modifier.height(8.dp))
                    Text(tr("Impian tercapai, selamat berdua! 🎉"), color = appIncomeColor(), fontSize = AppType.label, fontWeight = FontWeight.SemiBold)
                } else if (daysLeft != null) {
                    Spacer(Modifier.height(8.dp))
                    val date = goal.targetDateMillis!!.fmtDate()
                    if (daysLeft < 0) {
                        Text(tr("Tenggat {0} sudah lewat. Ubah tenggat bila perlu.", date), color = Warn, fontSize = AppType.label)
                    } else {
                        Text(tr("Tenggat {0}, {1} hari lagi", date, daysLeft), color = Dim, fontSize = AppType.label)
                        Text(tr("Perlu menyetor sekitar {0} per bulan", goalMonthlyNeed(goal, daysLeft).rupiah()), color = Dim, fontSize = AppType.label)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 4: daftar belanja
// ---------------------------------------------------------------------------------------------

@Composable
fun GroceriesView(
    groceries: List<GroceryItem>,
    onAddGrocery: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onClearBought: (List<String>) -> Unit = {}
) {
    var text by rememberSaveable { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    val submit = {
        val item = text.trim()
        if (item.isNotEmpty()) {
            onAddGrocery(item)
            text = ""
        }
    }
    val doneCount = groceries.count { it.isDone }
    // Yang belum dibeli di atas; urutan tambah dipertahankan di tiap kelompok
    val sorted = remember(groceries) { groceries.sortedBy { it.isDone } }

    if (confirmClear) {
        ClearBoughtDialog(
            count = doneCount,
            onDismiss = { confirmClear = false },
            onConfirm = { onClearBought(groceries.filter { it.isDone }.map { it.id }); confirmClear = false }
        )
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding().testTag("couple_tab_groceries"),
        contentPadding = ListPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(120) },
                    placeholder = { Text(tr("Tambah barang, contoh: beras 5 kg")) },
                    singleLine = true,
                    colors = appFieldColors(),
                    shape = AppFieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.weight(1f).testTag("input_grocery")
                )
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(AppFieldShape)
                        .background(if (text.isBlank()) Hairline.copy(alpha = 0.10f) else Sky)
                        .clickable(enabled = text.isNotBlank()) { submit() }
                        .testTag("btn_add_grocery"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = tr("Tambah"), tint = if (text.isBlank()) Dim else OnSky)
                }
            }
        }
        if (groceries.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("{0} dari {1} sudah dibeli", doneCount, groceries.size), color = Dim, fontSize = AppType.label, modifier = Modifier.weight(1f))
                    if (doneCount > 0) {
                        TextButton(onClick = { confirmClear = true }, modifier = Modifier.testTag("btn_clear_bought")) {
                            Text(tr("Hapus yang sudah dibeli"), color = Coral, fontSize = AppType.label, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (groceries.isEmpty()) {
            item {
                EmptyState(
                    icon = "🛒",
                    title = tr("Daftar belanja masih kosong"),
                    subtitle = tr("Barang yang ditambahkan langsung terlihat oleh pasangan.")
                )
            }
        }
        items(sorted, key = { it.id }) { item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(AppFieldShape)
                    .background(Hairline.copy(alpha = 0.05f))
                    .border(1.dp, Hairline.copy(alpha = 0.08f), AppFieldShape)
                    .clickable { onToggle(item.id, !item.isDone) }
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.isDone,
                    onCheckedChange = { onToggle(item.id, it) },
                    colors = CheckboxDefaults.colors(checkedColor = Sky, checkmarkColor = OnSky, uncheckedColor = Dim)
                )
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(
                        item.item,
                        color = if (item.isDone) Dim else Ink,
                        fontSize = 14.sp,
                        fontWeight = if (item.isDone) FontWeight.Normal else FontWeight.SemiBold,
                        textDecoration = if (item.isDone) TextDecoration.LineThrough else null
                    )
                    if (item.addedByName.isNotBlank()) {
                        Text(tr("Ditambahkan {0}", item.addedByName), color = Dim, fontSize = AppType.caption)
                    }
                }
                IconButton(onClick = { onDelete(item.id) }) {
                    Icon(Icons.Default.Close, contentDescription = tr("Hapus"), tint = Dim, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ClearBoughtDialog(count: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = { DialogTitle(tr("Hapus yang sudah dibeli?")) },
        text = { Text(tr("{0} barang yang sudah dicentang akan hilang dari daftar kalian berdua.", count), color = appTextDim(), fontSize = 13.sp) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(tr("Hapus"), color = Coral, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal"), color = Dim) } }
    )
}

// ---------------------------------------------------------------------------------------------
// Tab 5: kartu obrolan
// ---------------------------------------------------------------------------------------------

@Composable
fun ConversationCardsView(
    cards: List<ConversationCard>,
    @Suppress("UNUSED_PARAMETER") onAnswer: (String) -> Unit
) {
    // Dek = pertanyaan bawaan + kartu yang tersimpan di ruang pasangan (tanpa duplikat)
    val deck = remember(cards) {
        (SerumaConstants.CONVERSATION_DECK + cards.map { it.category to it.question })
            .filter { it.second.isNotBlank() }.distinctBy { it.second }
    }
    var index by rememberSaveable { mutableIntStateOf(-1) }
    var flipped by rememberSaveable { mutableStateOf(false) }
    if (index !in deck.indices && deck.isNotEmpty()) index = deck.indices.random()
    val rotation by animateFloatAsState(if (flipped) 180f else 0f, tween(450), label = "flip")
    val density = LocalDensity.current.density

    fun nextCard() {
        if (deck.size > 1) index = (deck.indices - index).random()
        flipped = false
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ListPadding).testTag("couple_tab_cards"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (deck.isEmpty()) {
            EmptyState(icon = "💬", title = tr("Belum ada kartu obrolan"))
            return@Column
        }
        val (category, question) = deck[index]
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.72f)
                .graphicsLayer { rotationY = rotation; cameraDistance = 14f * density }
                .clip(RoundedCornerShape(28.dp))
                .background(if (rotation <= 90f) Brush.linearGradient(listOf(BankBlueMid, BankBlueDeep)) else Brush.linearGradient(listOf(DialogSurface, DialogSurface)))
                .border(1.dp, Sky.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                .clickable { flipped = !flipped }
                .testTag("flip_card"),
            contentAlignment = Alignment.Center
        ) {
            if (rotation <= 90f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("💬", fontSize = 56.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(tr("Ketuk untuk membuka"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Column(
                    Modifier.graphicsLayer { rotationY = 180f }.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StatusBadge(tr(category), Sky)
                    Spacer(Modifier.height(20.dp))
                    Text(tr(question), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp, textAlign = TextAlign.Center)
                }
            }
        }
        AppPrimaryButton(text = tr("Kartu lain"), onClick = ::nextCard, modifier = Modifier.fillMaxWidth().testTag("btn_next_card"))
    }
}

// ---------------------------------------------------------------------------------------------
// Lembar & dialog
// ---------------------------------------------------------------------------------------------

/** Kode patungan lama ke label pilihan di form (label baru dipakai apa adanya). */
private fun splitOptionOf(code: String): String = when (code) {
    "50_50" -> SerumaConstants.SPLIT_OPTIONS[0]
    "100_PAID_BY_ME" -> SerumaConstants.SPLIT_OPTIONS[1]
    "100_PAID_BY_PARTNER" -> SerumaConstants.SPLIT_OPTIONS[2]
    "FAIR_SHARE" -> SerumaConstants.SPLIT_OPTIONS[3]
    "" -> SerumaConstants.SPLIT_OPTIONS[0]
    else -> code
}

/** Lembar catat transaksi; dengan [initial] jadi lembar ubah, lengkap dengan tombol hapus. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddSharedTransactionSheet(
    wallets: List<CoupleWallet>,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Double, type: String, category: String, wallet: String, splitType: String, notes: String) -> Unit,
    initial: SharedTransaction? = null,
    onDelete: (() -> Unit)? = null
) {
    var type by rememberSaveable { mutableStateOf(initial?.type ?: "EXPENSE") }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by rememberSaveable { mutableStateOf(initial?.amount?.let { kotlin.math.round(it).toLong().toString() }.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.category ?: EXPENSE_CATEGORIES.first()) }
    var wallet by rememberSaveable { mutableStateOf(initial?.wallet ?: wallets.firstOrNull()?.name ?: SerumaConstants.WALLETS.first()) }
    var split by rememberSaveable { mutableStateOf(initial?.let { splitOptionOf(it.splitType) } ?: SerumaConstants.SPLIT_OPTIONS.first()) }
    var notes by rememberSaveable { mutableStateOf(initial?.notes.orEmpty()) }
    // Kantong, pembagian dan catatan jarang diubah: tersembunyi saat mencatat baru supaya lembar singkat
    var showMore by rememberSaveable { mutableStateOf(initial != null) }
    var tried by remember { mutableStateOf(false) }
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val isExpense = type == "EXPENSE"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ImeFirstSheetProperties,
        containerColor = DialogSurface
    ) {
        ImeFirstBack(onDismiss)
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (initial == null) tr("Catat transaksi bersama") else tr("Ubah transaksi"),
                color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold
            )

            CoupleSegmented(
                options = listOf(tr("Pengeluaran"), tr("Pemasukan")),
                selected = if (isExpense) 0 else 1,
                onSelect = {
                    type = if (it == 0) "EXPENSE" else "INCOME"
                    category = if (it == 0) EXPENSE_CATEGORIES.first() else INCOME_CATEGORIES.first()
                },
                modifier = Modifier.fillMaxWidth(),
                accentFor = { if (it == 0) appExpenseColor() else appIncomeColor() },
                onAccentFor = { if (LocalIsDark.current) Color(0xFF14111F) else Color.White }
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text(tr("Keterangan")) },
                placeholder = { Text(if (isExpense) tr("Contoh: belanja mingguan") else tr("Contoh: gaji bulan ini")) },
                singleLine = true,
                isError = tried && title.isBlank(),
                colors = appFieldColors(),
                shape = AppFieldShape,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth().testTag("input_shared_tx_title")
            )

            MoneyField(amountText, { amountText = it }, tr("Jumlah"), "input_shared_tx_amount", ImeAction.Done, isError = tried && amount <= 0)

            FormLabel(tr("Kategori"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (if (isExpense) EXPENSE_CATEGORIES else INCOME_CATEGORIES).forEach { c ->
                    AppChip(text = tr(c), selected = category == c, onClick = { category = c })
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(AppFieldShape)
                    .clickable { showMore = !showMore }
                    .testTag("btn_tx_more"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Opsi lainnya"), color = Sky, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (!showMore) Text(
                        tr(wallet) + if (isExpense) " · " + splitLabel(split) else "",
                        color = Dim, fontSize = AppType.caption, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Text(if (showMore) "▲" else "▼", color = Dim, fontSize = 12.sp)
            }

            if (showMore) {
                FormLabel(tr("Kantong"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Kantong yang sudah dihapus tetap tampil bila transaksi ini masih memakainya
                    val choices = wallets.map { it.name to it.icon } + (if (wallets.none { it.name == wallet }) listOf(wallet to "") else emptyList())
                    choices.forEach { (name, icon) ->
                        AppChip(text = (if (icon.isNotBlank()) "$icon " else "") + tr(name), selected = wallet == name, onClick = { wallet = name })
                    }
                }

                if (isExpense) {
                    FormLabel(tr("Siapa yang menanggung"))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SerumaConstants.SPLIT_OPTIONS.forEach { o ->
                            AppChip(text = tr(o), selected = split == o, onClick = { split = o })
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text(tr("Catatan (opsional)")) },
                    colors = appFieldColors(),
                    shape = AppFieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (tried && (title.isBlank() || amount <= 0)) InlineError(tr("Isi keterangan dan jumlah."))

            AppPrimaryButton(
                text = if (initial == null) tr("Simpan") else tr("Simpan perubahan"),
                onClick = {
                    tried = true
                    if (title.isNotBlank() && amount > 0) {
                        onSave(title.trim(), amount, type, category, wallet, if (isExpense) split else "", notes.trim())
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("btn_save_shared_tx")
            )
            if (onDelete != null) {
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("btn_delete_shared_tx")) {
                    Text(tr("Hapus transaksi"), color = Coral, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Lembar target impian baru; dengan [initial] jadi lembar ubah (nama, target dana, tenggat) dengan tombol hapus. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GoalSheet(
    initial: FamilyGoal?,
    onDismiss: () -> Unit,
    onSave: (title: String, target: Double, targetDateMillis: Long?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val existingDate = initial?.targetDateMillis?.takeIf { it > 0 }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var targetText by rememberSaveable { mutableStateOf(initial?.targetAmount?.let { kotlin.math.round(it).toLong().toString() }.orEmpty()) }
    // Tenggat: 0 = tanpa tenggat, -1 = tetap tenggat lama, selain itu jumlah bulan dari hari ini
    var months by rememberSaveable { mutableIntStateOf(if (existingDate != null) -1 else 0) }
    var tried by remember { mutableStateOf(false) }
    val target = targetText.toDoubleOrNull() ?: 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ImeFirstSheetProperties,
        containerColor = DialogSurface
    ) {
        ImeFirstBack(onDismiss)
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (initial == null) tr("Target impian baru") else tr("Ubah target impian"),
                color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text(tr("Nama target")) },
                placeholder = { Text(tr("Contoh: DP rumah")) },
                singleLine = true,
                isError = tried && title.isBlank(),
                colors = appFieldColors(),
                shape = AppFieldShape,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth().testTag("input_goal_title")
            )
            MoneyField(targetText, { targetText = it }, tr("Target dana"), "input_goal_target", ImeAction.Done, isError = tried && target <= 0)
            FormLabel(tr("Tenggat (opsional)"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppChip(text = tr("Tanpa tenggat"), selected = months == 0, onClick = { months = 0 })
                if (existingDate != null) AppChip(text = existingDate.fmtDate(), selected = months == -1, onClick = { months = -1 })
                listOf(3, 6, 12, 24).forEach { m ->
                    AppChip(text = if (m % 12 == 0) tr("{0} tahun", m / 12) else tr("{0} bulan", m), selected = months == m, onClick = { months = m })
                }
            }
            if (tried && (title.isBlank() || target <= 0)) InlineError(tr("Isi nama dan target dana."))
            AppPrimaryButton(
                text = if (initial == null) tr("Simpan") else tr("Simpan perubahan"),
                onClick = {
                    tried = true
                    if (title.isNotBlank() && target > 0) {
                        val date = when {
                            months == 0 -> null
                            months == -1 -> existingDate
                            else -> java.time.LocalDate.now().plusMonths(months.toLong()).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        }
                        onSave(title.trim(), target, date)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("btn_save_goal")
            )
            if (onDelete != null) {
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("btn_delete_goal")) {
                    Text(tr("Hapus target"), color = Coral, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DepositGoalDialog(goal: FamilyGoal, onDismiss: () -> Unit, onDeposit: (Double) -> Unit) {
    var amountText by rememberSaveable { mutableStateOf("") }
    val amount = amountText.toDoubleOrNull() ?: 0.0
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = { DialogTitle(tr("Setor ke {0}", goal.title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr("Terkumpul {0} dari {1}", goal.currentAmount.rupiah(), goal.targetAmount.rupiah()),
                    color = appTextDim(), fontSize = 13.sp
                )
                MoneyField(amountText, { amountText = it }, tr("Jumlah setoran"), "input_goal_deposit", ImeAction.Done)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (amount > 0) onDeposit(amount) }, enabled = amount > 0) {
                Text(tr("Setor"), color = if (amount > 0) Sky else Dim, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal"), color = Dim) } }
    )
}

@Composable
private fun MoneyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String,
    imeAction: ImeAction = ImeAction.Next,
    isError: Boolean = false,
    onDone: () -> Unit = {}
) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onValueChange(v.filter { it.isDigit() }.take(13).trimStart('0')) },
        label = { Text(label) },
        leadingIcon = { Text("Rp", color = Sky, fontWeight = FontWeight.Bold) },
        visualTransformation = ThousandsTransformation,
        singleLine = true,
        isError = isError,
        colors = appFieldColors(),
        shape = AppFieldShape,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    )
}


// ---------------------------------------------------------------------------------------------
// Kelola kantong: tambah, ubah nama/ikon, hapus (geser)
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletManagerSheet(
    wallets: List<CoupleWallet>,
    onSave: (id: String?, name: String, icon: String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    // null = tertutup; kantong kosong (id "") = kantong baru
    var editing by remember { mutableStateOf<CoupleWallet?>(null) }
    var confirmDelete by remember { mutableStateOf<CoupleWallet?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DialogSurface,
        properties = ImeFirstSheetProperties
    ) {
        ImeFirstBack(onDismiss)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding().testTag("wallet_manager"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(tr("Kantong bersama"), color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(tr("Atur jenis kantong untuk mencatat uang berdua. Geser kanan untuk mengubah, geser kiri untuk menghapus."), color = appTextDim(), fontSize = 13.sp)
            editing?.let { w ->
                WalletEditor(
                    wallet = w, others = wallets,
                    onSave = { name, icon -> onSave(w.id.ifEmpty { null }, name, icon); editing = null },
                    onCancel = { editing = null }
                )
            }
            wallets.forEach { w ->
                SwipeToDeleteRow(
                    onDeleteRequest = {
                        if (wallets.size <= 1) GooseyCenter.toast(tr("Minimal harus ada satu kantong")) else confirmDelete = w
                    },
                    onEditRequest = { editing = w },
                    modifier = Modifier.testTag("wallet_row_${w.id}")
                ) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(DialogSurface)
                            .border(1.dp, Hairline.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .defaultMinSize(minHeight = 56.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Sky.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            AppIcon(w.icon.ifBlank { "👛" }, tint = Sky, size = 20.dp)
                        }
                        Text(tr(w.name), color = appTextPrimary(), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            AppPrimaryButton(text = tr("+ Kantong baru"), onClick = { editing = CoupleWallet(id = "", name = "", icon = "") }, modifier = Modifier.fillMaxWidth().testTag("btn_new_wallet"))
        }
    }

    confirmDelete?.let { w ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = DialogSurface,
            title = { DialogTitle(tr("Hapus kantong \"{0}\"?", tr(w.name))) },
            text = { Text(tr("Transaksi lama tetap tercatat dengan nama kantong ini."), color = appTextDim(), fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = { onDelete(w.id); confirmDelete = null }, modifier = Modifier.testTag("btn_confirm_delete_wallet")) {
                    Text(tr("Hapus"), color = Coral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text(tr("Batal"), color = Dim) } }
        )
    }
}

/** Isian kantong di dalam lembar (bukan dialog bertumpuk): nama, ikon, simpan/batal. */
@Composable
private fun WalletEditor(wallet: CoupleWallet, others: List<CoupleWallet>, onSave: (name: String, icon: String) -> Unit, onCancel: () -> Unit) {
    val isNew = wallet.id.isEmpty()
    var name by remember(wallet.id) { mutableStateOf(if (isNew) "" else wallet.name) }
    var icon by remember(wallet.id) { mutableStateOf(wallet.icon) }
    val problem = if (name.isBlank()) null else walletNameProblem(name, others, wallet.id.ifEmpty { null })
    GlassCard(Modifier.fillMaxWidth().testTag("wallet_editor")) {
        Text(if (isNew) tr("Kantong baru") else tr("Ubah kantong"), color = appTextPrimary(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it.take(40) }, singleLine = true,
            label = { Text(tr("Nama kantong")) }, placeholder = { Text(tr("Contoh: Dana Liburan")) },
            isError = problem != null, colors = appFieldColors(), shape = AppFieldShape,
            modifier = Modifier.fillMaxWidth().testTag("wallet_name_input")
        )
        problem?.let { Text(tr(it), color = Coral, fontSize = AppType.caption, modifier = Modifier.padding(top = 4.dp)) }
        Spacer(Modifier.height(10.dp))
        IconChoiceRow(icon = icon, fallbackIcon = "👛", tint = Sky, onChange = { icon = it })
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(tr("Batal"), color = Dim) }
            AppPrimaryButton(text = tr("Simpan"), onClick = { onSave(name, icon) }, enabled = name.isNotBlank() && problem == null, modifier = Modifier.weight(1.4f).testTag("btn_save_wallet"))
        }
    }
}
