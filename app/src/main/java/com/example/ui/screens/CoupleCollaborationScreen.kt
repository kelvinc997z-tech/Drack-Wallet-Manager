package com.example.ui.screens


import com.example.moneymanager.tr
import com.example.moneymanager.GooseyCenter
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConversationCard
import com.example.data.model.CoupleSpace
import com.example.data.model.FamilyGoal
import com.example.data.model.FinanceConstants
import com.example.data.model.FinancialHealthReport
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.report.PdfReportGenerator
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.ColorExpense
import com.example.ui.theme.ColorIncome
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SerumaRose

@OptIn(ExperimentalMaterial3Api::class)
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
    onAddReaction: (txId: String, emoji: String) -> Unit,
    onUpdateIncomes: (p1Income: Double, p2Income: Double) -> Unit,
    onAddGoal: (title: String, targetAmount: Double, category: String) -> Unit,
    onDepositGoal: (goalId: String, amount: Double) -> Unit,
    onAddGrocery: (String) -> Unit,
    onToggleGrocery: (String, Boolean) -> Unit,
    onDeleteGrocery: (String) -> Unit,
    onAnswerCard: (String) -> Unit,
    onInvitePartnerClick: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Keuangan & Split, 1 = Kesehatan Finansial, 2 = Kalkulator Fair Share, 3 = Target Impian, 4 = Belanjaan, 5 = Kartu Bicara

    // Dialog sheets
    var showAddTxSheet by remember { mutableStateOf(false) }
    var showAddGoalSheet by remember { mutableStateOf(false) }
    var depositGoalTarget by remember { mutableStateOf<FamilyGoal?>(null) }
    var newGroceryText by remember { mutableStateOf("") }
    var showLinkDialog by remember { mutableStateOf(false) }

    // 1. Add Shared Transaction Sheet
    if (showAddTxSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("EXPENSE") }
        var category by remember { mutableStateOf(tr("Makanan & Minuman")) }
        var wallet by remember { mutableStateOf(SerumaConstants.WALLETS.first()) }
        var splitType by remember { mutableStateOf(SerumaConstants.SPLIT_OPTIONS.first()) }
        var notes by remember { mutableStateOf("") }

        var categoryExpanded by remember { mutableStateOf(false) }
        var walletExpanded by remember { mutableStateOf(false) }
        var splitExpanded by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showAddTxSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = tr("Catat Transaksi Berdua"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )

                // Type Toggle (Pengeluaran vs Pemasukan)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (type == "EXPENSE") ColorExpense else Color.Transparent)
                            .clickable { type = "EXPENSE" }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = tr("Pengeluaran"),
                            fontWeight = FontWeight.Bold,
                            color = if (type == "EXPENSE") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (type == "INCOME") ColorIncome else Color.Transparent)
                            .clickable { type = "INCOME" }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = tr("Pemasukan"),
                            fontWeight = FontWeight.Bold,
                            color = if (type == "INCOME") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(tr("Deskripsi Transaksi")) },
                    placeholder = { Text(tr("cth: Belanja sayur mingguan, bayar listrik")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { char -> char.isDigit() } },
                    label = { Text(tr("Nominal (Rp)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Wallet Selection
                ExposedDropdownMenuBox(
                    expanded = walletExpanded,
                    onExpandedChange = { walletExpanded = !walletExpanded }
                ) {
                    OutlinedTextField(
                        value = wallet,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr("Sumber Kantong/Rekening")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = walletExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = walletExpanded,
                        onDismissRequest = { walletExpanded = false }
                    ) {
                        SerumaConstants.WALLETS.forEach { w ->
                            DropdownMenuItem(
                                text = { Text(w) },
                                onClick = {
                                    wallet = w
                                    walletExpanded = false
                                }
                            )
                        }
                    }
                }

                // Split Type Selection (Skema Patungan / Tanggungan)
                if (type == "EXPENSE") {
                    ExposedDropdownMenuBox(
                        expanded = splitExpanded,
                        onExpandedChange = { splitExpanded = !splitExpanded }
                    ) {
                        OutlinedTextField(
                            value = splitType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr("Skema Tanggungan (Split Bill)")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = splitExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = splitExpanded,
                            onDismissRequest = { splitExpanded = false }
                        ) {
                            SerumaConstants.SPLIT_OPTIONS.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt) },
                                    onClick = {
                                        splitType = opt
                                        splitExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val amount = amountText.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amount > 0) {
                            onAddSharedTransaction(title, amount, type, category, wallet, splitType, notes)
                            showAddTxSheet = false
                        } else {
                            GooseyCenter.toast(tr("Lengkapi deskripsi dan nominal transaksi"))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(tr("Simpan Transaksi Bersama"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // 2. Add Family Goal Sheet
    if (showAddGoalSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var goalTitle by remember { mutableStateOf("") }
        var targetAmountText by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(tr("Tabungan Impian")) }

        ModalBottomSheet(
            onDismissRequest = { showAddGoalSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(tr("Tambah Target Impian Bersama"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)

                OutlinedTextField(
                    value = goalTitle,
                    onValueChange = { goalTitle = it },
                    label = { Text(tr("Nama Impian")) },
                    placeholder = { Text(tr("cth: Rumah Idaman, DP Mobil, Umroh/Liburan, Dana Bayi")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = targetAmountText,
                    onValueChange = { targetAmountText = it.filter { char -> char.isDigit() } },
                    label = { Text(tr("Target Dana (Rp)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Button(
                    onClick = {
                        val target = targetAmountText.toDoubleOrNull() ?: 0.0
                        if (goalTitle.isNotBlank() && target > 0) {
                            onAddGoal(goalTitle, target, category)
                            showAddGoalSheet = false
                        } else {
                            GooseyCenter.toast(tr("Lengkapi nama dan target impian"))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(tr("Simpan Target Impian"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // 3. Deposit to Goal Dialog
    if (depositGoalTarget != null) {
        var depositText by remember { mutableStateOf("") }
        val goal = depositGoalTarget!!

        AlertDialog(
            onDismissRequest = { depositGoalTarget = null },
            title = { Text(tr("Setor ke {0}", goal.title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Terkumpul: {0} dari {1}", PdfReportGenerator.formatRupiah(goal.currentAmount), PdfReportGenerator.formatRupiah(goal.targetAmount)))
                    OutlinedTextField(
                        value = depositText,
                        onValueChange = { depositText = it.filter { c -> c.isDigit() } },
                        label = { Text(tr("Nominal Setoran (Rp)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = depositText.toDoubleOrNull() ?: 0.0
                        if (amount > 0) {
                            onDepositGoal(goal.id, amount)
                            depositGoalTarget = null
                            GooseyCenter.toast(tr("Berhasil menyetor {0} ke impian!", PdfReportGenerator.formatRupiah(amount)))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SerumaRose)
                ) {
                    Text(tr("Setor Dana"))
                }
            },
            dismissButton = {
                TextButton(onClick = { depositGoalTarget = null }) {
                    Text(tr("Batal"))
                }
            }
        )
    }

    // 4. Share Link Dialog
    if (showLinkDialog) {
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = SerumaRose)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Tautan Undangan Ruang"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Bagikan tautan ini ke pasangan kamu agar langsung terhubung dari akun Google miliknya:"))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = coupleSpace.inviteLink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Text(tr("Kode Ruang: {0}", coupleSpace.inviteCode), fontWeight = FontWeight.Bold, color = SerumaRose)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                tr("Hai sayang ❤️ Yuk kelola keuangan dan tabungan impian berdua di DrackWallet! Buka tautan ini untuk langsung terhubung: {0} atau gunakan kode kita: {1}", coupleSpace.inviteLink, coupleSpace.inviteCode)
                            )
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, tr("Bagikan Tautan ke Pasangan")))
                        showLinkDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SerumaRose)
                ) {
                    Text(tr("Kirim ke WhatsApp"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText(tr("Tautan Seruma"), coupleSpace.inviteLink)
                        clipboard.setPrimaryClip(clip)
                        GooseyCenter.toast(tr("Tautan berhasil disalin!"))
                        showLinkDialog = false
                    }
                ) {
                    Text(tr("Salin Tautan"))
                }
            }
        )
    }

    // Main Column
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Couple Status Banner
        CoupleStatusBar(
            coupleSpace = coupleSpace,
            myUid = myUid,
            onInvitePartnerClick = { showLinkDialog = true },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // Sub Tabs Row ala Seruma
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                tr("👛 Dompet & Split"),
                tr("🩺 Kesehatan Finansial"),
                tr("⚖️ Fair Share Gaji"),
                tr("🎯 Target Impian"),
                tr("🛒 Belanja Rumah"),
                tr("💬 Kartu Obrolan")
            )
            items(tabs.size) { idx ->
                val isSelected = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) SerumaRose else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { selectedTab = idx }
                ) {
                    Text(
                        text = tabs[idx],
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Tab Content
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    // TAB 0: Dompet, Ringkasan & Transaksi Bersama
                    SharedTransactionsView(
                        sharedTransactions = sharedTransactions,
                        myUid = myUid,
                        onAddTxClick = { showAddTxSheet = true },
                        onDeleteTx = onDeleteSharedTransaction,
                        onAddReaction = onAddReaction
                    )
                }
                1 -> {
                    // TAB 1: Financial Health Check-up Seruma
                    FinancialHealthView(
                        health = financialHealth,
                        transactions = sharedTransactions,
                        goals = familyGoals
                    )
                }
                2 -> {
                    // TAB 2: Fair Share Calculator (Rasio Gaji)
                    FairShareCalculatorView(
                        coupleSpace = coupleSpace,
                        onSaveIncomes = onUpdateIncomes
                    )
                }
                3 -> {
                    // TAB 3: Family Goals (Tabungan Impian)
                    FamilyGoalsView(
                        goals = familyGoals,
                        onAddGoalClick = { showAddGoalSheet = true },
                        onDepositClick = { depositGoalTarget = it }
                    )
                }
                4 -> {
                    // TAB 4: Grocery Checklist
                    GroceriesView(
                        groceries = groceries,
                        newGroceryText = newGroceryText,
                        onGroceryTextChange = { newGroceryText = it },
                        onAddGrocery = {
                            if (newGroceryText.isNotBlank()) {
                                onAddGrocery(newGroceryText.trim())
                                newGroceryText = ""
                            }
                        },
                        onToggle = onToggleGrocery,
                        onDelete = onDeleteGrocery
                    )
                }
                5 -> {
                    // TAB 5: Conversation Cards Berdua
                    ConversationCardsView(
                        cards = conversationCards,
                        onAnswer = onAnswerCard
                    )
                }
            }
        }
    }
}

/**
 * Tab 0: Shared Transactions List with Wallet breakdown & Love Reactions
 */
@Composable
fun SharedTransactionsView(
    sharedTransactions: List<SharedTransaction>,
    myUid: String,
    onAddTxClick: () -> Unit,
    onDeleteTx: (String) -> Unit,
    onAddReaction: (txId: String, emoji: String) -> Unit
) {
    val totalExpense = sharedTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val totalIncome = sharedTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(tr("Kas Bersama Rumah Tangga"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = PdfReportGenerator.formatRupiah(totalIncome - totalExpense),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(tr("Total Pemasukan"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(PdfReportGenerator.formatRupiah(totalIncome), fontWeight = FontWeight.Bold, color = ColorIncome, fontSize = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(tr("Total Pengeluaran"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(PdfReportGenerator.formatRupiah(totalExpense), fontWeight = FontWeight.Bold, color = ColorExpense, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("Transaksi Rumah Tangga"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = onAddTxClick,
                    colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr("Catat Berdua"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        if (sharedTransactions.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(tr("Belum ada transaksi bersama"), fontWeight = FontWeight.Bold)
                        Text(tr("Catat pengeluaran belanja atau kas bersama agar transparan."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(sharedTransactions, key = { it.id }) { tx ->
                SharedTransactionCard(
                    tx = tx,
                    myUid = myUid,
                    onDelete = { onDeleteTx(tx.id) },
                    onAddReaction = { emoji -> onAddReaction(tx.id, emoji) }
                )
            }
        }
    }
}

@Composable
fun SharedTransactionCard(
    tx: SharedTransaction,
    myUid: String,
    onDelete: () -> Unit,
    onAddReaction: (String) -> Unit
) {
    val isExpense = tx.type == "EXPENSE"
    val isMyTx = tx.paidByUid == myUid

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tr("Oleh {0} • {1}", tx.paidByName, tx.wallet),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "${if (isExpense) "-" else "+"}${PdfReportGenerator.formatRupiah(tx.amount)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = if (isExpense) ColorExpense else ColorIncome
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Split Badge & Reactions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = tx.splitType,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Love & Appreciation Reactions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("❤️", "👍", "👏").forEach { emoji ->
                        val hasMyReaction = tx.reactions[myUid] == emoji
                        Surface(
                            shape = CircleShape,
                            color = if (hasMyReaction) SerumaRose.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = if (hasMyReaction) androidx.compose.foundation.BorderStroke(1.dp, SerumaRose) else null,
                            modifier = Modifier
                                .clickable { onAddReaction(emoji) }
                                .padding(2.dp)
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = tr("Hapus"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

/**
 * Tab 1: Seruma Financial Health Check-up
 */
@Composable
fun FinancialHealthView(
    health: FinancialHealthReport,
    transactions: List<SharedTransaction>,
    goals: List<FamilyGoal>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(imageVector = Icons.Default.HealthAndSafety, contentDescription = null, tint = SerumaRose, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(tr("Skor Kesehatan Finansial Berdua"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { health.score / 100f },
                            modifier = Modifier.size(110.dp),
                            color = if (health.score >= 70) EmeraldPrimary else SerumaRose,
                            strokeWidth = 10.dp,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${health.score}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("/100", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SerumaRose.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = health.status,
                            color = SerumaRose,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Rekomendasi & Tips Harmonis Berdua"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    health.adviceList.forEach { tip ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tip, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab 2: Fair Share Calculator (Proporsional Berdasarkan Gaji)
 */
@Composable
fun FairShareCalculatorView(
    coupleSpace: CoupleSpace,
    onSaveIncomes: (Double, Double) -> Unit
) {
    val context = LocalContext.current
    var husbandIncomeText by remember { mutableStateOf(if (coupleSpace.partner1Income > 0) coupleSpace.partner1Income.toLong().toString() else "8000000") }
    var wifeIncomeText by remember { mutableStateOf(if (coupleSpace.partner2Income > 0) coupleSpace.partner2Income.toLong().toString() else "5000000") }
    var sharedExpenseText by remember { mutableStateOf("4500000") }

    val hIncome = husbandIncomeText.toDoubleOrNull() ?: 0.0
    val wIncome = wifeIncomeText.toDoubleOrNull() ?: 0.0
    val totalIncome = hIncome + wIncome

    val hRatio = if (totalIncome > 0) (hIncome / totalIncome) * 100.0 else 50.0
    val wRatio = if (totalIncome > 0) (wIncome / totalIncome) * 100.0 else 50.0

    val expenseAmount = sharedExpenseText.toDoubleOrNull() ?: 0.0
    val hShareAmount = (expenseAmount * (hRatio / 100.0))
    val wShareAmount = (expenseAmount * (wRatio / 100.0))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Calculate, contentDescription = null, tint = SerumaRose)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Kalkulator Pembagian Adil (Fair Share)"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }

                    Text(
                        text = tr("Metode paling populer di Seruma: pembagian uang belanja patungan disesuaikan dengan proporsi penghasilan masing-masing pasangan."),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = husbandIncomeText,
                        onValueChange = { husbandIncomeText = it.filter { c -> c.isDigit() } },
                        label = { Text(tr("Gaji / Pemasukan {0} ({1})", coupleSpace.partner1Name, coupleSpace.partner1Role)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = wifeIncomeText,
                        onValueChange = { wifeIncomeText = it.filter { c -> c.isDigit() } },
                        label = { Text(tr("Gaji / Pemasukan {0} ({1})", coupleSpace.partner2Name ?: "Pasangan", coupleSpace.partner2Role ?: "Istri")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = sharedExpenseText,
                        onValueChange = { sharedExpenseText = it.filter { c -> c.isDigit() } },
                        label = { Text(tr("Target Pengeluaran Bersama Bulanan (Rp)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            onSaveIncomes(hIncome, wIncome)
                            GooseyCenter.toast(tr("Data rasio gaji tersimpan di akun berdua!"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr("Simpan Rasio Gaji ke Ruang Berdua"))
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Hasil Pembagian Proporsional"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${coupleSpace.partner1Name} (${hRatio.toInt()}%)", fontWeight = FontWeight.SemiBold)
                        Text(PdfReportGenerator.formatRupiah(hShareAmount), fontWeight = FontWeight.Bold, color = SerumaRose)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${coupleSpace.partner2Name ?: "Pasangan"} (${wRatio.toInt()}%)", fontWeight = FontWeight.SemiBold)
                        Text(PdfReportGenerator.formatRupiah(wShareAmount), fontWeight = FontWeight.Bold, color = SerumaRose)
                    }

                    LinearProgressIndicator(
                        progress = { (hRatio / 100.0).toFloat() },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = SerumaRose,
                        trackColor = EmeraldPrimary
                    )
                }
            }
        }
    }
}

/**
 * Tab 3: Family Goals (Target Impian)
 */
@Composable
fun FamilyGoalsView(
    goals: List<FamilyGoal>,
    onAddGoalClick: () -> Unit,
    onDepositClick: (FamilyGoal) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("Target Impian Bersama"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = onAddGoalClick,
                    colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr("Target Baru"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        items(goals, key = { it.id }) { goal ->
            val progress = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(goal.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldPrimary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = EmeraldPrimary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(tr("Terkumpul"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(PdfReportGenerator.formatRupiah(goal.currentAmount), fontWeight = FontWeight.Bold, color = EmeraldPrimary, fontSize = 14.sp)
                        }
                        Button(
                            onClick = { onDepositClick(goal) },
                            colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Savings, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Setor Tabungan"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab 4: Groceries Checklist
 */
@Composable
fun GroceriesView(
    groceries: List<GroceryItem>,
    newGroceryText: String,
    onGroceryTextChange: (String) -> Unit,
    onAddGrocery: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newGroceryText,
                onValueChange = onGroceryTextChange,
                placeholder = { Text(tr("Tambah belanjaan (cth: Beras 5kg, Telur, Sabun)")) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Button(
                onClick = onAddGrocery,
                colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Text(tr("Tambah"), fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(groceries, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(
                                checked = item.isDone,
                                onCheckedChange = { onToggle(item.id, it) },
                                colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                            )
                            Text(
                                text = item.item,
                                fontWeight = if (item.isDone) FontWeight.Normal else FontWeight.SemiBold,
                                color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                style = if (item.isDone) MaterialTheme.typography.bodyMedium.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough) else MaterialTheme.typography.bodyMedium
                            )
                        }
                        IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = tr("Hapus"), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab 5: Conversation Cards Berdua
 */
@Composable
fun ConversationCardsView(
    cards: List<ConversationCard>,
    onAnswer: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = tr("Kartu Obrolan & Refleksi Berdua"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = tr("Fitur khas Seruma untuk mempererat komunikasi keuangan, impian, dan apresiasi antar pasangan."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(cards, key = { it.id }) { card ->
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SerumaRose.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = card.category,
                            color = SerumaRose,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = "\"${card.question}\"",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (card.answeredBy.isNotEmpty()) tr("Sudah dibicarakan ❤️") else tr("Belum dibahas"),
                            fontSize = 11.sp,
                            color = if (card.answeredBy.isNotEmpty()) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { onAnswer(card.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = SerumaRose),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(tr("Sudah Kami Diskusikan ❤️"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
