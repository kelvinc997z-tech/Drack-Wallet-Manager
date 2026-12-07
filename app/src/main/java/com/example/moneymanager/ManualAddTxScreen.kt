package com.example.moneymanager

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ManualAddTxScreen(
    s: UiState,
    vm: MainViewModel,
    onBack: (() -> Unit)? = null,
    onSuccessSaved: (() -> Unit)? = null,
    onManageCategories: (() -> Unit)? = null,
    /** Tipe awal: 0 = Pengeluaran, 1 = Pemasukan, 2 = Transfer. */
    initialType: Int = 0,
    /** Rekening asal yang langsung terpilih (dari kartu rekening). */
    initialAccountId: Long? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // 0: Pengeluaran (OUT), 1: Pemasukan (IN), 2: Transfer (Rekening ke Rekening)
    var txTypeIndex by rememberSaveable(initialType) { mutableIntStateOf(initialType.coerceIn(0, 2)) }
    var amountString by rememberSaveable { mutableStateOf("") }
    // Pilihan rekening dipertahankan saat data rekening diperbarui (mis. sinkronisasi); hanya diisi ulang
    // bila rekening yang dipilih hilang/diarsipkan atau belum ada pilihan.
    var selectedFromAccountId by rememberSaveable { mutableStateOf(initialAccountId?.takeIf { id -> s.accounts.any { it.first.id == id } } ?: s.accounts.firstOrNull()?.first?.id) }
    var selectedToAccountId by rememberSaveable { mutableStateOf(s.accounts.getOrNull(1)?.first?.id ?: s.accounts.firstOrNull()?.first?.id) }
    LaunchedEffect(s.accounts) {
        val ids = s.accounts.map { it.first.id }
        if (selectedFromAccountId !in ids) selectedFromAccountId = ids.firstOrNull()
        if (selectedToAccountId !in ids) selectedToAccountId = ids.getOrNull(1) ?: ids.firstOrNull()
    }
    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var note by rememberSaveable { mutableStateOf("") }

    // Date selection: default to today (current time in millis)
    var selectedDateMillis by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showAddAccountDialog by remember { mutableStateOf(false) }

    // Recurring Transaction & Spend Limit
    val spendLimit by vm.spendLimit.collectAsState()
    var isRecurring by remember { mutableStateOf(false) }
    var recurringFrequency by remember { mutableStateOf("MONTHLY") } // "DAILY", "WEEKLY", "MONTHLY"
    var isUnlimitedRecurring by remember { mutableStateOf(true) }

    // Feedback message
    var successNotice by remember { mutableStateOf<String?>(null) }

    val amountLong = amountString.toLongOrNull() ?: 0L

    val isValid = amountLong > 0 && selectedFromAccountId != null && if (txTypeIndex == 2) {
        selectedToAccountId != null && selectedFromAccountId != selectedToAccountId
    } else {
        selectedCategoryId != null
    }

    val typeColor = when (txTypeIndex) {
        0 -> Coral
        1 -> Mint
        else -> Sky
    }

    val typeLabel = when (txTypeIndex) {
        0 -> tr("Pengeluaran")
        1 -> tr("Pemasukan")
        else -> tr("Transfer Rekening")
    }

    // Dibaca langsung dari CategoryRegistry (state) agar kategori yang baru diketik langsung muncul
    val availableCategories = CATEGORIES.filter { it.income == (txTypeIndex == 1) }
    // Kategori yang diketik sendiri: menyaring daftar, atau membuat kategori baru bila belum ada
    var categoryQuery by remember(txTypeIndex) { mutableStateOf("") }
    // Tekan lama kategori → hapus (bila tidak terpakai) atau arsipkan
    var longPressedCategory by remember { mutableStateOf<Category?>(null) }
    val haptic = LocalHapticFeedback.current
    val typedName = categoryQuery.trim()
    val shownCategories = if (typedName.isEmpty()) availableCategories
        else availableCategories.filter { it.name.contains(typedName, ignoreCase = true) }
    val exactMatch = availableCategories.firstOrNull { it.name.equals(typedName, ignoreCase = true) }
    fun useTypedCategory() {
        if (typedName.isEmpty()) return
        if (exactMatch != null) { selectedCategoryId = exactMatch.id; categoryQuery = ""; return }
        vm.categoryFromTyped(typedName, income = txTypeIndex == 1) { id -> selectedCategoryId = id; categoryQuery = "" }
    }

    // Auto-select first category if current is not in list
    LaunchedEffect(txTypeIndex) {
        if (txTypeIndex != 2) {
            if (selectedCategoryId == null || availableCategories.none { it.id == selectedCategoryId }) {
                selectedCategoryId = availableCategories.firstOrNull()?.id
            }
        } else {
            selectedCategoryId = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding() // kolom & tombol tidak tertutup keyboard (edge-to-edge)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        ScreenHeader(
            title = tr("Input Transaksi"),
            subtitle = tr("Tersimpan di HP & tersinkron ke akun Anda"),
            onBack = onBack
        )

        // Success notice if recently saved
        if (successNotice != null) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("success_notice")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = tr("Berhasil"),
                        tint = Mint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = successNotice.orEmpty(),
                        color = Ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 1. Transaction Type Toggle
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = tr("Jenis Transaksi"),
                color = Dim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Hairline.copy(alpha = 0.06f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val types = listOf(
                    Triple(0, tr("Pengeluaran"), Coral),
                    Triple(1, tr("Pemasukan"), Mint),
                    Triple(2, tr("Transfer"), Sky)
                )
                types.forEach { (index, title, color) ->
                    val isSelected = txTypeIndex == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) color.copy(alpha = 0.22f) else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) color.copy(alpha = 0.7f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                txTypeIndex = index
                            }
                            .padding(vertical = 10.dp)
                            .testTag("type_toggle_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TxGlyph(
                                kind = when (index) { 0 -> TxKind.EXPENSE; 1 -> TxKind.INCOME; else -> TxKind.TRANSFER },
                                tint = if (isSelected) color else Dim,
                                size = 15.dp
                            )
                            Text(
                                text = title,
                                color = if (isSelected) color else Dim,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (txTypeIndex != 2) VoiceEntryButton { v ->
            txTypeIndex = if (v.income) 1 else 0
            if (v.amount > 0) amountString = v.amount.toString()
            selectedCategoryId = matchVoiceCategory(v.category, CATEGORIES.filter { it.income == v.income }) { it.name }?.id
            note = v.title.take(100)
        }
        if (txTypeIndex == 0) ScanReceiptButton { r ->
            amountString = r.total.toString()
            matchReceiptCategory(r.category, CATEGORIES.filter { !it.income }) { it.name }?.let { selectedCategoryId = it.id }
            note = (listOf(r.merchant) + r.items.take(3)).filter { it.isNotBlank() }.joinToString(" · ").take(100)
            runCatching { java.time.LocalDate.parse(r.date).atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() }
                .getOrNull()?.takeIf { it <= System.currentTimeMillis() }?.let { selectedDateMillis = it }
        }

        // 2. Amount Input & Realtime Formatted Preview
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = tr("Nominal {0}", typeLabel),
                color = Dim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(4.dp))

            // Large Formatted Display
            Text(
                text = amountLong.idr(),
                color = if (amountLong > 0) typeColor else Ink.copy(alpha = 0.4f),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                textAlign = TextAlign.Start
            )

            // Direct input field
            OutlinedTextField(
                value = amountString,
                onValueChange = { input ->
                    amountString = input.filter { it.isDigit() }.take(12)
                },
                placeholder = { Text("0", color = Dim) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = {
                    Text(
                        "Rp",
                        color = typeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                },
                colors = appFieldColors(typeColor),
                shape = AppFieldShape
            )

            // Quick Amount Buttons (+10rb, +50rb, +100rb, +500rb, C)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val increments = listOf(10_000L to "+10rb", 50_000L to "+50rb", 100_000L to "+100rb", 500_000L to "+500rb")
                increments.forEach { (inc, label) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Hairline.copy(alpha = 0.08f))
                            .clickable {
                                val current = amountString.toLongOrNull() ?: 0L
                                amountString = (current + inc).toString()
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = Sky, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Coral.copy(alpha = 0.15f))
                        .clickable { amountString = "" }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("C", color = Coral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Realtime Spend Limit Warning / Indicator
        val currentLimit = spendLimit
        if (txTypeIndex == 0 && currentLimit != null && currentLimit.monthlyLimit > 0) {
            val currentExpense = s.expense
            val projectedExpense = currentExpense + amountLong
            val limit = currentLimit.monthlyLimit
            val isOverLimit = projectedExpense > limit
            val isNearLimit = !isOverLimit && (projectedExpense >= limit * 0.85f)
            val remainingAfter = (limit - projectedExpense).coerceAtLeast(0)
            val progress = (projectedExpense.toFloat() / limit).coerceIn(0f, 1f)

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (isOverLimit) Coral.copy(alpha = 0.8f) else if (isNearLimit) Warn.copy(alpha = 0.6f) else Hairline.copy(alpha = 0.12f),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("spend_limit_warning_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isOverLimit) "⚠️" else if (isNearLimit) "⚡" else "🛡️",
                            fontSize = 16.sp
                        )
                        Text(
                            text = tr("Batas Pengeluaran Bulanan"),
                            color = Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = tr("Limit: {0}", limit.rp()),
                        color = Sky,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Progress bar
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (isOverLimit) Coral else if (isNearLimit) Warn else Mint,
                    trackColor = Hairline.copy(alpha = 0.1f)
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr("Saat ini: {0}", currentExpense.rp()),
                        color = Dim,
                        fontSize = 11.sp
                    )
                    Text(
                        text = if (isOverLimit) {
                            tr("Lebih: {0}", (projectedExpense - limit).rp())
                        } else {
                            tr("Sisa: {0}", remainingAfter.rp())
                        },
                        color = if (isOverLimit) Coral else Mint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isOverLimit) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr("Peringatan: Nominal ini menyebabkan total pengeluaran melampaui batas anggaran bulanan!"),
                        color = Coral,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else if (isNearLimit) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr("Perhatian: Pengeluaran sudah mendekati batas anggaran bulanan ({0}% terpakai).", (progress * 100).toInt()),
                        color = Warn,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 3. Pilih rekening: satu baris dropdown (bukan deretan chip), tombol "+ Rekening Baru" ada di dalam menu
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            val accountTitle = when (txTypeIndex) {
                1 -> tr("Rekening Tujuan (Penerima Pemasukan)")
                2 -> tr("Dari Rekening (Sumber)")
                else -> tr("Rekening Sumber (Keluar dari)")
            }
            val accent = if (txTypeIndex == 1) Mint else Sky
            AccountDropdown(
                label = accountTitle, accounts = s.accounts, selectedId = selectedFromAccountId, accent = accent,
                onSelect = { selectedFromAccountId = it }, onAddAccount = { showAddAccountDialog = true },
                tag = "dd_account_from"
            )
            if (txTypeIndex == 2) {
                Spacer(Modifier.height(12.dp))
                AccountDropdown(
                    label = tr("Ke Rekening (Tujuan)"), accounts = s.accounts, selectedId = selectedToAccountId, accent = Mint,
                    onSelect = { selectedToAccountId = it }, onAddAccount = { showAddAccountDialog = true },
                    tag = "dd_account_to"
                )
                if (selectedFromAccountId != null && selectedFromAccountId == selectedToAccountId) {
                    Text(
                        text = tr("Rekening asal dan tujuan tidak boleh sama"),
                        color = Coral,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // 4. Category Grid (for Expense and Income)
        if (txTypeIndex != 2) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr("Pilih Kategori"),
                    color = Dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))

                // Ketik kategori sendiri
                OutlinedTextField(
                    colors = appFieldColors(),
                    value = categoryQuery,
                    onValueChange = { categoryQuery = it.take(60) },
                    singleLine = true,
                    placeholder = {
                        Text(if (txTypeIndex == 1) tr("Ketik kategori, mis. Gaji, Bonus, Jualan…") else tr("Ketik kategori, mis. Kopi, Bensin, Parkir…"), color = Dim, fontSize = 13.sp)
                    },
                    leadingIcon = { AppIcon("🔍", tint = Dim, size = 16.dp) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { useTypedCategory() }),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 14.sp),
                    shape = AppFieldShape,
                    modifier = Modifier.fillMaxWidth().testTag("input_category_typed")
                )
                if (typedName.isNotEmpty() && exactMatch == null) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(typeColor.copy(alpha = 0.14f))
                            .border(1.dp, typeColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { useTypedCategory() }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("btn_create_typed_category"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("＋", color = typeColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            tr("Pakai kategori baru \"{0}\"", typedName),
                            color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shownCategories.chunked(3).forEach { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowCats.forEach { cat ->
                                val isSelected = selectedCategoryId == cat.id
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) cat.color.copy(alpha = 0.25f) else Hairline.copy(alpha = 0.05f))
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) cat.color else Hairline.copy(alpha = 0.10f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .combinedClickable(
                                            onClick = { selectedCategoryId = cat.id; categoryQuery = "" },
                                            onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); longPressedCategory = cat }
                                        )
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(cat.color.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (cat.icon.isNotBlank()) {
                                                AppIcon(cat.icon, tint = cat.color, size = 16.dp)
                                            } else {
                                                Text(
                                                    text = cat.name.take(1),
                                                    color = cat.color,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                        Text(
                                            text = cat.name,
                                            color = if (isSelected) Ink else Dim,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            // Fill remaining slots if chunk < 3
                            repeat(3 - rowCats.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                longPressedCategory?.let { c ->
                    CategoryLongPressDialog(
                        category = c,
                        vm = vm,
                        onDismiss = { longPressedCategory = null },
                        onDeleted = { id ->
                            if (selectedCategoryId == id) {
                                selectedCategoryId = CATEGORIES.firstOrNull { it.income == (txTypeIndex == 1) && it.id != id }?.id
                            }
                        }
                    )
                }
                Text(tr("Tekan lama kategori untuk menghapus atau mengarsipkan."), color = Dim.copy(alpha = 0.8f), fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))

                // Subkategori Fold-Down Effect
                val allSubs by vm.subcategories.collectAsState()
                val currentCategorySubs = remember(selectedCategoryId, allSubs) {
                    allSubs.filter { it.parentCategoryId == selectedCategoryId }
                }

                AnimatedVisibility(
                    visible = selectedCategoryId != null && currentCategorySubs.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = tr("Pilih Subkategori (Efek Fold-Down):"),
                            color = Dim,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currentCategorySubs.forEach { sub ->
                                val isPicked = note.contains("[${sub.name}]")
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isPicked) Sky.copy(alpha = 0.25f) else Hairline.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (isPicked) Sky else Hairline.copy(alpha = 0.15f)),
                                    modifier = Modifier.clickable {
                                        if (isPicked) {
                                            note = note.replace("[${sub.name}]", "").trim()
                                        } else {
                                            val clean = note.replace(Regex("\\[[^\\]]+\\]"), "").trim()
                                            note = if (clean.isNotBlank()) "[${sub.name}] $clean" else "[${sub.name}]"
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppIcon(sub.displayIcon, tint = if (isPicked) Sky else categoryOf(sub.parentCategoryId).color, size = 13.dp)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = (if (isPicked) "✓ " else "") + sub.name,
                                            color = if (isPicked) Sky else Ink,
                                            fontSize = 11.sp,
                                            fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Date Selection with real DatePickerDialog
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDatePickerDialog = true }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tr("Tanggal Transaksi"),
                    color = Dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = tr("Pilih dari Kalender 📅"),
                    color = Sky,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))

            val currentLocalDate = remember(selectedDateMillis) {
                Instant.ofEpochMilli(selectedDateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            }
            val today = remember { LocalDate.now() }
            val isToday = currentLocalDate == today
            val isYesterday = currentLocalDate == today.minusDays(1)

            val displayDateText = when {
                isToday -> tr("Hari ini ({0})", selectedDateMillis.fmtDate())
                isYesterday -> tr("Kemarin ({0})", selectedDateMillis.fmtDate())
                else -> selectedDateMillis.fmtDate()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showDatePickerDialog = true }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Sky.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = tr("Pilih Tanggal Kalender"),
                            tint = Sky,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = displayDateText,
                            color = Ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr("Ketuk untuk membuka kalender"),
                            color = Dim,
                            fontSize = 10.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // -1 day button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Hairline.copy(alpha = 0.08f))
                            .clickable {
                                val prev = currentLocalDate.minusDays(1)
                                selectedDateMillis = prev.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(tr("-1 hari"), color = Dim, fontSize = 11.sp)
                    }

                    // Reset to today
                    if (!isToday) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Sky.copy(alpha = 0.15f))
                                .clickable {
                                    selectedDateMillis = System.currentTimeMillis()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(tr("Hari ini"), color = Sky, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 6. Recurring Transaction Setting (Transaksi Berulang)
        if (txTypeIndex != 2) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recurring_tx_card")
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
                                .background(if (isRecurring) Sky.copy(alpha = 0.2f) else Hairline.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (isRecurring) "🔄" else "⏱️", fontSize = 16.sp)
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(tr("Transaksi Berulang"), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                if (isRecurring) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Sky.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(tr("Rutin"), color = Sky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = if (isRecurring) tr("Disimpan sebagai transaksi berulang terstruktur") else tr("Tandai untuk pengeluaran/pemasukan rutin"),
                                color = Dim,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Switch(
                        checked = isRecurring,
                        onCheckedChange = { isRecurring = it },
                        modifier = Modifier.testTag("recurring_switch"),
                        colors = appSwitchColors(Sky)
                    )
                }

                if (isRecurring) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = tr("Frekuensi Pengulangan"),
                        color = Dim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Hairline.copy(alpha = 0.06f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val frequencies = listOf(
                            "DAILY" to "Harian",
                            "WEEKLY" to "Mingguan",
                            "MONTHLY" to "Bulanan"
                        )
                        frequencies.forEach { (freqKey, label) ->
                            val isSelected = recurringFrequency == freqKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Sky.copy(alpha = 0.25f) else Color.Transparent)
                                    .border(
                                        width = if (isSelected) 1.dp else 0.dp,
                                        color = if (isSelected) Sky.copy(alpha = 0.8f) else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { recurringFrequency = freqKey }
                                    .padding(vertical = 8.dp)
                                    .testTag("freq_$freqKey"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Sky else Dim,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    val nextDateMillis = remember(selectedDateMillis, recurringFrequency) {
                        val localDt = Instant.ofEpochMilli(selectedDateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                        val nextDt = when (recurringFrequency) {
                            "DAILY" -> localDt.plusDays(1)
                            "WEEKLY" -> localDt.plusWeeks(1)
                            else -> localDt.plusMonths(1)
                        }
                        nextDt.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tr("Jadwal berikutnya:"),
                            color = Dim,
                            fontSize = 11.sp
                        )
                        Text(
                            text = nextDateMillis.fmtDate(),
                            color = Sky,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Unlimited Recurring Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isUnlimitedRecurring) Mint.copy(alpha = 0.15f) else Hairline.copy(alpha = 0.05f))
                            .border(1.dp, if (isUnlimitedRecurring) Mint.copy(alpha = 0.4f) else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { isUnlimitedRecurring = !isUnlimitedRecurring }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppIcon("♾️", size = 18.dp)
                            Column {
                                Text(tr("Berulang Selamanya (Unlimited)"), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(tr("Otomatis ditambahkan setiap periode tanpa batas"), color = Dim, fontSize = 10.sp)
                            }
                        }
                        Switch(
                            checked = isUnlimitedRecurring,
                            onCheckedChange = { isUnlimitedRecurring = it },
                            colors = appSwitchColors(Mint, OnBright)
                        )
                    }
                }
            }
        }

        // 7. Notes Field
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = tr("Catatan Transaksi"),
                color = Dim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text(tr("Contoh: Makan siang, bayar wifi, kopi..."), color = Dim) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_input"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Catatan",
                        tint = Dim,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = appFieldColors(),
                shape = AppFieldShape
            )
        }

        // 8. Submit Action
        Button(
            onClick = {
                if (isValid) {
                    if (txTypeIndex == 2) {
                        vm.transfer(
                            from = selectedFromAccountId!!,
                            to = selectedToAccountId!!,
                            amount = amountLong,
                            date = selectedDateMillis,
                            note = note
                        )
                    } else {
                        val nextDateMillis = if (isRecurring) {
                            val localDt = Instant.ofEpochMilli(selectedDateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                            val nextDt = when (recurringFrequency) {
                                "DAILY" -> localDt.plusDays(1)
                                "WEEKLY" -> localDt.plusWeeks(1)
                                else -> localDt.plusMonths(1)
                            }
                            nextDt.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        } else null

                        val type = if (txTypeIndex == 1) TxType.IN else TxType.OUT
                        vm.addTx(
                            acc = selectedFromAccountId!!,
                            cat = selectedCategoryId!!,
                            amount = amountLong,
                            type = type,
                            note = note,
                            date = selectedDateMillis,
                            isRecurring = isRecurring,
                            recurringFrequency = if (isRecurring) recurringFrequency else null,
                            nextRecurringDate = nextDateMillis,
                            isUnlimitedRecurring = if (isRecurring) isUnlimitedRecurring else true
                        )
                    }

                    val catName = if (txTypeIndex == 2) tr("Transfer") else categoryOf(selectedCategoryId!!).name
                    val recurringSuffix = if (isRecurring && txTypeIndex != 2) " (Berulang ${if (isUnlimitedRecurring) "♾️ " else ""}$recurringFrequency)" else ""
                    successNotice = tr("✓ Transaksi {0} {1}{2} berhasil disimpan!", catName, amountLong.rp(), recurringSuffix)

                    // Reset fields
                    amountString = ""
                    note = ""
                    isRecurring = false

                    coroutineScope.launch {
                        delay(2500)
                        successNotice = null
                    }

                    onSuccessSaved?.invoke()
                }
            },
            enabled = isValid,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(AppButtonShape)
                .testTag("save_transaction_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = Sky,
                contentColor = OnSky,
                disabledContainerColor = Hairline.copy(alpha = 0.12f),
                disabledContentColor = Dim
            )
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = tr("Simpan Transaksi"),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        // Reset / Clear Button
        if (amountString.isNotEmpty() || note.isNotEmpty()) {
            OutlinedButton(
                onClick = {
                    amountString = ""
                    note = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppButtonHeight),
                shape = AppButtonShape,
                border = BorderStroke(1.dp, appOutline()),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Dim)
            ) {
                Text(tr("Bersihkan Form"), fontSize = 13.sp)
            }
        }
    }

    // Material 3 Date Picker Dialog
    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            selectedDateMillis = it
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text(tr("Pilih Tanggal"), color = Sky, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text(tr("Batal"), color = Dim)
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = DialogSurface
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = DialogSurface,
                    titleContentColor = Ink,
                    headlineContentColor = Ink,
                    weekdayContentColor = Dim,
                    subheadContentColor = Dim,
                    yearContentColor = Ink,
                    currentYearContentColor = Sky,
                    selectedYearContentColor = OnSky,
                    selectedYearContainerColor = Sky,
                    dayContentColor = Ink,
                    selectedDayContentColor = OnSky,
                    selectedDayContainerColor = Sky,
                    todayContentColor = Sky,
                    todayDateBorderColor = Sky
                )
            )
        }
    }

    // Quick Add Account Dialog
    if (showAddAccountDialog) {
        var newAccName by remember { mutableStateOf("") }
        var newAccInit by remember { mutableStateOf("0") }
        var newAccType by remember { mutableStateOf("BANK") }

        AlertDialog(
            onDismissRequest = { showAddAccountDialog = false },
            containerColor = DialogSurface,
            title = {
                Text(tr("Tambah Rekening Baru"), color = Ink, fontSize = AppType.dialogTitle, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(tr("Pilih Jenis Rekening:"), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AccountType.entries.forEach { at ->
                            val isSel = newAccType == at.name
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Sky.copy(alpha = 0.25f) else Hairline.copy(alpha = 0.08f))
                                    .border(1.dp, if (isSel) Sky else Hairline.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        newAccType = at.name
                                        if (newAccName.isBlank() || AccountType.entries.any { newAccName.contains(it.title, true) }) {
                                            newAccName = at.title
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AppIcon(at.icon, tint = if (isSel) Sky else Dim, size = 14.dp)
                                    Text(at.title, color = if (isSel) Sky else Ink, fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }

                    Text(tr("Preset Nama Cepat:"), color = Dim, fontSize = 11.sp)
                    val quickPresets = when (newAccType) {
                        "TUNAI" -> listOf(tr("Tunai / Kas"), tr("Dompet Fisik"), tr("Uang Saku"))
                        "EWALLET" -> listOf("GoPay", "OVO", "DANA", "ShopeePay")
                        "TABUNGAN" -> listOf(tr("Tabungan Utama"), tr("Celengan"), tr("Dana Darurat"))
                        "INVESTASI" -> listOf(tr("Bibit"), "Stockbit", tr("Logam Mulia"))
                        "KARTU_KREDIT" -> listOf(tr("Kartu Kredit BCA"), "PayLater")
                        else -> listOf(tr("Bank BCA"), tr("Bank Mandiri"), tr("Bank BRI"), tr("Bank BNI"), tr("Bank Jago"))
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPresets.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (newAccName.equals(preset, true)) Sky.copy(alpha = 0.25f) else Hairline.copy(alpha = 0.08f))
                                    .clickable { newAccName = preset }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(preset, color = if (newAccName.equals(preset, true)) Sky else Ink, fontSize = 11.sp)
                            }
                        }
                    }
                    OutlinedTextField(
                        colors = appFieldColors(),
                        shape = AppFieldShape,
                        value = newAccName,
                        onValueChange = { newAccName = it },
                        label = { Text(tr("Nama Rekening")) },
                        placeholder = { Text(tr("Contoh: Bank BCA, Tunai, Gopay")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        colors = appFieldColors(),
                        shape = AppFieldShape,
                        value = newAccInit,
                        onValueChange = { newAccInit = it.filter(Char::isDigit).take(12) },
                        label = { Text(tr("Saldo Awal (Rp)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val initBal = newAccInit.toLongOrNull() ?: 0L
                        if (newAccName.isNotBlank()) {
                            vm.addAccount(newAccName.trim(), initBal, newAccType)
                            showAddAccountDialog = false
                        }
                    },
                    enabled = newAccName.isNotBlank()
                ) {
                    Text(tr("Simpan"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAccountDialog = false }) {
                    Text(tr("Batal"), color = Dim)
                }
            }
        )
    }
}


/** Pilih rekening lewat satu baris dropdown: logo, nama, dan saldo; daftar lengkap dibuka saat diketuk. */
@Composable
internal fun AccountDropdown(
    label: String,
    accounts: List<Pair<AccountEntity, Long>>,
    selectedId: Long?,
    accent: Color,
    onSelect: (Long) -> Unit,
    onAddAccount: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val selected = accounts.firstOrNull { it.first.id == selectedId }
    Column(modifier.fillMaxWidth()) {
        Text(label, color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(AppFieldShape)
                    .background(Hairline.copy(alpha = 0.08f))
                    .border(1.dp, Hairline.copy(alpha = 0.15f), AppFieldShape)
                    .clickable(role = androidx.compose.ui.semantics.Role.DropdownList, onClickLabel = label) { open = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag(tag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selected != null) AccountLogo(selected.first, size = 22.dp, tint = accent)
                Column(Modifier.weight(1f)) {
                    Text(
                        selected?.first?.name ?: tr("+ Rekening Baru"),
                        color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    if (selected != null) Text(selected.second.rp(), color = Dim, fontSize = 12.sp, maxLines = 1)
                }
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Dim)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.widthIn(min = 260.dp)) {
                accounts.forEach { (acc, bal) ->
                    val isSelected = acc.id == selectedId
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(acc.name, color = Ink, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
                                Text(bal.rp(), color = Dim, fontSize = 12.sp)
                            }
                        },
                        leadingIcon = { AccountLogo(acc, size = 20.dp, tint = if (isSelected) accent else Dim) },
                        trailingIcon = { if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = accent) },
                        onClick = { onSelect(acc.id); open = false },
                        modifier = Modifier.heightIn(min = 52.dp)
                    )
                }
                Divider(color = Hairline.copy(alpha = 0.12f))
                DropdownMenuItem(
                    text = { Text(tr("+ Rekening Baru"), color = Sky, fontWeight = FontWeight.SemiBold) },
                    onClick = { open = false; onAddAccount() },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}
