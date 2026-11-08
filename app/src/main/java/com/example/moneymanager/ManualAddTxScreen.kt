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
    initialType: Int = 0
) {
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // 0: Pengeluaran (OUT), 1: Pemasukan (IN), 2: Transfer (Rekening ke Rekening)
    var txTypeIndex by remember(initialType) { mutableIntStateOf(initialType.coerceIn(0, 2)) }
    var amountString by remember { mutableStateOf("") }
    var selectedFromAccountId by remember(s.accounts) {
        mutableStateOf(s.accounts.firstOrNull()?.first?.id)
    }
    var selectedToAccountId by remember(s.accounts) {
        mutableStateOf(s.accounts.getOrNull(1)?.first?.id ?: s.accounts.firstOrNull()?.first?.id)
    }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }

    // Date selection: default to today (current time in millis)
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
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
        0 -> "Pengeluaran"
        1 -> "Pemasukan"
        else -> "Transfer Rekening"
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
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Hairline.copy(alpha = 0.10f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Ink
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Column {
                    Text(
                        text = "Input Transaksi",
                        color = Ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tersimpan di HP & tersinkron ke akun Anda",
                        color = Dim,
                        fontSize = 12.sp
                    )
                }
            }

        }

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
                        contentDescription = "Berhasil",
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
                text = "Jenis Transaksi",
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
                    Triple(0, "Pengeluaran", Coral),
                    Triple(1, "Pemasukan", Mint),
                    Triple(2, "Transfer", Sky)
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

        // 2. Amount Input & Realtime Formatted Preview
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Nominal $typeLabel",
                color = Dim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(4.dp))

            // Large Formatted Display
            Text(
                text = amountLong.rp(),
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
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = typeColor,
                    unfocusedBorderColor = Hairline.copy(alpha = 0.2f),
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink
                ),
                shape = RoundedCornerShape(14.dp)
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
                        if (isOverLimit) Coral.copy(alpha = 0.8f) else if (isNearLimit) Color(0xFFFBBF24).copy(alpha = 0.6f) else Hairline.copy(alpha = 0.12f),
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
                            text = "Batas Pengeluaran Bulanan",
                            color = Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Limit: ${limit.rp()}",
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
                    color = if (isOverLimit) Coral else if (isNearLimit) Color(0xFFFBBF24) else Mint,
                    trackColor = Hairline.copy(alpha = 0.1f)
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Saat ini: ${currentExpense.rp()}",
                        color = Dim,
                        fontSize = 11.sp
                    )
                    Text(
                        text = if (isOverLimit) {
                            "Lebih: ${(projectedExpense - limit).rp()}"
                        } else {
                            "Sisa: ${remainingAfter.rp()}"
                        },
                        color = if (isOverLimit) Coral else Mint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isOverLimit) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Peringatan: Nominal ini menyebabkan total pengeluaran melampaui batas anggaran bulanan!",
                        color = Coral,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else if (isNearLimit) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Perhatian: Pengeluaran sudah mendekati batas anggaran bulanan (${(progress * 100).toInt()}% terpakai).",
                        color = Color(0xFFFBBF24),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 3. Account Selection
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            val accountTitle = when (txTypeIndex) {
                1 -> "Rekening Tujuan (Penerima Pemasukan)"
                2 -> "Dari Rekening (Sumber)"
                else -> "Rekening Sumber (Keluar dari)"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = accountTitle,
                    color = Dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "+ Rekening Baru",
                    color = Sky,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showAddAccountDialog = true }
                )
            }
            Spacer(Modifier.height(4.dp))
            if (txTypeIndex == 1) {
                Text(
                    text = "✓ Pemasukan akan menambah (+) saldo rekening yang dipilih",
                    color = Mint,
                    fontSize = 11.sp
                )
            } else if (txTypeIndex == 0) {
                Text(
                    text = "Pengeluaran akan memotong (-) saldo rekening yang dipilih",
                    color = Coral.copy(alpha = 0.9f),
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                s.accounts.forEach { (acc, bal) ->
                    val isSelected = selectedFromAccountId == acc.id
                    val accType = AccountType.from(acc.type)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFromAccountId = acc.id },
                        label = {
                            Text("${acc.name} (${bal.rp()})")
                        },
                        leadingIcon = { AppIcon(acc.displayIcon, tint = if (isSelected) (if (txTypeIndex == 1) Mint else Sky) else Dim, size = 16.dp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (txTypeIndex == 1) Mint.copy(alpha = 0.25f) else Sky.copy(alpha = 0.25f),
                            selectedLabelColor = if (txTypeIndex == 1) Mint else Sky,
                            labelColor = Ink
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = if (isSelected) (if (txTypeIndex == 1) Mint else Sky) else Hairline.copy(alpha = 0.15f)
                        )
                    )
                }
            }

            if (txTypeIndex == 2) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Ke Rekening (Tujuan)",
                    color = Dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    s.accounts.forEach { (acc, bal) ->
                        val isSelected = selectedToAccountId == acc.id
                        val accType = AccountType.from(acc.type)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedToAccountId = acc.id },
                            label = {
                                Text("${acc.name} (${bal.rp()})")
                            },
                            leadingIcon = { AppIcon(acc.displayIcon, tint = if (isSelected) Mint else Dim, size = 16.dp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Mint.copy(alpha = 0.25f),
                                selectedLabelColor = Mint,
                                labelColor = Ink
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) Mint else Hairline.copy(alpha = 0.15f)
                            )
                        )
                    }
                }

                if (selectedFromAccountId != null && selectedFromAccountId == selectedToAccountId) {
                    Text(
                        text = "Rekening asal dan tujuan tidak boleh sama",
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
                    text = "Pilih Kategori",
                    color = Dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))

                // Ketik kategori sendiri
                OutlinedTextField(
                    value = categoryQuery,
                    onValueChange = { categoryQuery = it.take(60) },
                    singleLine = true,
                    placeholder = {
                        Text(if (txTypeIndex == 1) "Ketik kategori, mis. Gaji, Bonus, Jualan…" else "Ketik kategori, mis. Kopi, Bensin, Parkir…", color = Dim, fontSize = 13.sp)
                    },
                    leadingIcon = { AppIcon("🔍", tint = Dim, size = 16.dp) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { useTypedCategory() }),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 14.sp),
                    shape = RoundedCornerShape(12.dp),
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
                            "Pakai kategori baru \"$typedName\"",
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
                Text("Tekan lama kategori untuk menghapus atau mengarsipkan.", color = Dim.copy(alpha = 0.8f), fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))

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
                            text = "Pilih Subkategori (Efek Fold-Down):",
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
                    text = "Tanggal Transaksi",
                    color = Dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Pilih dari Kalender 📅",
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
                isToday -> "Hari ini (${selectedDateMillis.fmtDate()})"
                isYesterday -> "Kemarin (${selectedDateMillis.fmtDate()})"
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
                            contentDescription = "Pilih Tanggal Kalender",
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
                            text = "Ketuk untuk membuka kalender",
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
                        Text("-1 hari", color = Dim, fontSize = 11.sp)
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
                            Text("Hari ini", color = Sky, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
                                Text("Transaksi Berulang", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                if (isRecurring) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Sky.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("Rutin", color = Sky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = if (isRecurring) "Disimpan sebagai transaksi berulang terstruktur" else "Tandai untuk pengeluaran/pemasukan rutin",
                                color = Dim,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Switch(
                        checked = isRecurring,
                        onCheckedChange = { isRecurring = it },
                        modifier = Modifier.testTag("recurring_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF04213B),
                            checkedTrackColor = Sky,
                            uncheckedThumbColor = Dim,
                            uncheckedTrackColor = Hairline.copy(alpha = 0.1f)
                        )
                    )
                }

                if (isRecurring) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Frekuensi Pengulangan",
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
                            text = "Jadwal berikutnya:",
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
                                Text("Berulang Selamanya (Unlimited)", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Otomatis ditambahkan setiap periode tanpa batas", color = Dim, fontSize = 10.sp)
                            }
                        }
                        Switch(
                            checked = isUnlimitedRecurring,
                            onCheckedChange = { isUnlimitedRecurring = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF04213B),
                                checkedTrackColor = Mint
                            )
                        )
                    }
                }
            }
        }

        // 7. Notes Field
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Catatan Transaksi",
                color = Dim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Contoh: Makan siang, bayar wifi, kopi...", color = Dim) },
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
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sky,
                    unfocusedBorderColor = Hairline.copy(alpha = 0.2f),
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink
                ),
                shape = RoundedCornerShape(14.dp)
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

                    val catName = if (txTypeIndex == 2) "Transfer" else categoryOf(selectedCategoryId!!).name
                    val recurringSuffix = if (isRecurring && txTypeIndex != 2) " (Berulang ${if (isUnlimitedRecurring) "♾️ " else ""}$recurringFrequency)" else ""
                    successNotice = "✓ Transaksi $catName ${amountLong.rp()}$recurringSuffix berhasil disimpan!"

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
                .clip(RoundedCornerShape(16.dp))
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
                text = "Simpan Transaksi",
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
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Hairline.copy(alpha = 0.2f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Dim)
            ) {
                Text("Bersihkan Form", fontSize = 13.sp)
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
                    Text("Pilih Tanggal", color = Sky, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Batal", color = Dim)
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
                Text("Tambah Rekening Baru", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Pilih Jenis Rekening:", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

                    Text("Preset Nama Cepat:", color = Dim, fontSize = 11.sp)
                    val quickPresets = when (newAccType) {
                        "TUNAI" -> listOf("Tunai / Kas", "Dompet Fisik", "Uang Saku")
                        "EWALLET" -> listOf("GoPay", "OVO", "DANA", "ShopeePay")
                        "TABUNGAN" -> listOf("Tabungan Utama", "Celengan", "Dana Darurat")
                        "INVESTASI" -> listOf("Bibit", "Stockbit", "Logam Mulia")
                        "KARTU_KREDIT" -> listOf("Kartu Kredit BCA", "PayLater")
                        else -> listOf("Bank BCA", "Bank Mandiri", "Bank BRI", "Bank BNI", "Bank Jago")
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
                        value = newAccName,
                        onValueChange = { newAccName = it },
                        label = { Text("Nama Rekening") },
                        placeholder = { Text("Contoh: Bank BCA, Tunai, Gopay") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newAccInit,
                        onValueChange = { newAccInit = it.filter(Char::isDigit).take(12) },
                        label = { Text("Saldo Awal (Rp)") },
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
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAccountDialog = false }) {
                    Text("Batal", color = Dim)
                }
            }
        )
    }
}
