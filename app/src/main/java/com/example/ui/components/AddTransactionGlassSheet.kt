package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.model.TransactionType
import com.example.report.PdfReportGenerator
import com.example.ui.screens.getCategoryIcon
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.GlassCoral
import com.example.ui.theme.GlassMint
import com.example.ui.theme.GlassTokens
import com.example.ui.theme.bounceClick
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Redesigned "Tambah Transaksi" as a Glass Bottom Sheet:
 * - Segmented toggle Income/Expense with animated indicator & accent changes
 * - Large nominal display in center with custom numeric keypad (1-9, 0, 000, ⌫)
 * - Category chip grid with icon in colored circle; last used category appears first
 * - Compact rows for Account, Date (default today + date picker), Notes
 * - Sticky bottom Save button disabled until nominal > 0 & category selected
 * - Haptic feedback on save + undo snackbar trigger
 * - Target <= 3 taps to record!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionGlassSheet(
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    availableAccounts: List<AccountEntity> = emptyList(),
    categories: List<CategoryEntity> = emptyList(),
    recentCategoryNames: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        type: TransactionType,
        accountId: Long,
        category: String,
        paymentMethod: String,
        dateMillis: Long,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var transactionType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var rawDigits by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    // Default account to first account or fallback
    val defaultAccount = availableAccounts.firstOrNull()
    var selectedAccount by remember(availableAccounts) {
        mutableStateOf(defaultAccount ?: AccountEntity(id = 1, name = "BCA", initialBalance = 0.0, colorHex = "#1D4ED8", iconName = "bank"))
    }
    var showAccountMenu by remember { mutableStateOf(false) }

    // Date state
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Notes state
    var notesText by remember { mutableStateOf("") }
    var showNotesDialog by remember { mutableStateOf(false) }

    // Filter categories by selected type and sort by last used
    val filteredCategories = remember(categories, transactionType, recentCategoryNames) {
        val targetTypeStr = if (transactionType == TransactionType.EXPENSE) "EXPENSE" else "INCOME"
        val typeList = categories.filter { it.type.equals(targetTypeStr, ignoreCase = true) }

        if (typeList.isEmpty()) {
            // Fallback default names
            if (transactionType == TransactionType.EXPENSE) {
                listOf(
                    CategoryEntity(id = 1, name = "Makanan", type = "EXPENSE", colorHex = "#EF4444", iconName = "fastfood"),
                    CategoryEntity(id = 2, name = "Transport", type = "EXPENSE", colorHex = "#F59E0B", iconName = "directions_car"),
                    CategoryEntity(id = 3, name = "Belanja", type = "EXPENSE", colorHex = "#EC4899", iconName = "shopping_bag"),
                    CategoryEntity(id = 4, name = "Tagihan", type = "EXPENSE", colorHex = "#8B5CF6", iconName = "receipt"),
                    CategoryEntity(id = 5, name = "Kopi & Kafe", type = "EXPENSE", colorHex = "#84CC16", iconName = "coffee"),
                    CategoryEntity(id = 6, name = "Hiburan", type = "EXPENSE", colorHex = "#3B82F6", iconName = "game")
                )
            } else {
                listOf(
                    CategoryEntity(id = 10, name = "Gaji", type = "INCOME", colorHex = "#10B981", iconName = "work"),
                    CategoryEntity(id = 11, name = "Bonus & THR", type = "INCOME", colorHex = "#06B6D4", iconName = "card_giftcard"),
                    CategoryEntity(id = 12, name = "Investasi", type = "INCOME", colorHex = "#8B5CF6", iconName = "trending_up"),
                    CategoryEntity(id = 13, name = "Bisnis", type = "INCOME", colorHex = "#F59E0B", iconName = "work")
                )
            }
        } else {
            // Sort so that last used category names appear first!
            typeList.sortedBy { cat ->
                val idx = recentCategoryNames.indexOf(cat.name)
                if (idx != -1) idx else 999
            }
        }
    }

    // Auto-select first category if none selected
    if (selectedCategory == null && filteredCategories.isNotEmpty()) {
        selectedCategory = filteredCategories.first().name
    }

    val accentColor by animateColorAsState(
        targetValue = if (transactionType == TransactionType.EXPENSE) GlassCoral else GlassMint,
        animationSpec = spring(),
        label = "sheet_accent_color"
    )

    val currentAmount = (rawDigits.toLongOrNull() ?: 0L).toDouble()
    val isSaveEnabled = currentAmount > 0 && !selectedCategory.isNullOrBlank()

    // Notes quick input dialog
    if (showNotesDialog) {
        var tempNotes by remember { mutableStateOf(notesText) }
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            title = { Text("Tambah Catatan", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempNotes,
                    onValueChange = { tempNotes = it },
                    placeholder = { Text("Contoh: Makan siang bersama tim") },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        notesText = tempNotes
                        showNotesDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotesDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Top Bar: Title & Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Catat Transaksi",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            // 2. Segmented Toggle Income/Expense with Animated Indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                    .padding(4.dp)
            ) {
                val isExpense = transactionType == TransactionType.EXPENSE

                Row(modifier = Modifier.fillMaxWidth()) {
                    // Pengeluaran Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isExpense) GlassCoral.copy(alpha = 0.25f) else Color.Transparent
                            )
                            .border(
                                width = if (isExpense) 1.dp else 0.dp,
                                color = if (isExpense) GlassCoral.copy(alpha = 0.8f) else Color.Transparent,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable {
                                transactionType = TransactionType.EXPENSE
                                selectedCategory = null
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = if (isExpense) GlassCoral else Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pengeluaran",
                                fontWeight = if (isExpense) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (isExpense) Color.White else Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }

                    // Pemasukan Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (!isExpense) GlassMint.copy(alpha = 0.25f) else Color.Transparent
                            )
                            .border(
                                width = if (!isExpense) 1.dp else 0.dp,
                                color = if (!isExpense) GlassMint.copy(alpha = 0.8f) else Color.Transparent,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable {
                                transactionType = TransactionType.INCOME
                                selectedCategory = null
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = if (!isExpense) GlassMint else Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pemasukan",
                                fontWeight = if (!isExpense) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (!isExpense) Color.White else Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            // 3. Large Nominal in Center with Real-time Thousand Formatting
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NOMINAL TRANSAKSI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                val formattedNominal = if (rawDigits.isEmpty()) {
                    "Rp 0"
                } else {
                    val num = rawDigits.toLongOrNull() ?: 0L
                    "Rp " + NumberFormat.getNumberInstance(Locale("id", "ID")).format(num)
                }

                Text(
                    text = formattedNominal,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 4. Category Selection: Chip Grid with Icon, Last-used First
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kategori",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    selectedCategory?.let {
                        Text(
                            text = it,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat.name
                        val catColor = CategoryColors.getCategoryColor(cat.name)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isSelected) catColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) catColor else Color.White.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable {
                                    selectedCategory = cat.name
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = catColor.copy(alpha = if (isSelected) 1f else 0.25f),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = getCategoryIcon(cat.name, cat.iconName),
                                            contentDescription = cat.name,
                                            tint = if (isSelected) Color.White else catColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = cat.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Compact Meta Row: Account, Date, Notes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Account Picker Pill
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .clickable { showAccountMenu = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = selectedAccount.name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    DropdownMenu(
                        expanded = showAccountMenu,
                        onDismissRequest = { showAccountMenu = false }
                    ) {
                        availableAccounts.ifEmpty {
                            listOf(selectedAccount)
                        }.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(acc.name, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    selectedAccount = acc
                                    showAccountMenu = false
                                }
                            )
                        }
                    }
                }

                // Date Picker Pill (Default Today)
                val dateLabel = remember(selectedDateMillis) {
                    val calNow = Calendar.getInstance()
                    val calSel = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                    if (calNow.get(Calendar.YEAR) == calSel.get(Calendar.YEAR) &&
                        calNow.get(Calendar.DAY_OF_YEAR) == calSel.get(Calendar.DAY_OF_YEAR)
                    ) {
                        "Hari Ini"
                    } else {
                        SimpleDateFormat("d MMM", Locale("id", "ID")).format(Date(selectedDateMillis))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .clickable {
                            val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val newCal = Calendar.getInstance().apply {
                                        set(Calendar.YEAR, y)
                                        set(Calendar.MONTH, m)
                                        set(Calendar.DAY_OF_MONTH, d)
                                    }
                                    selectedDateMillis = newCal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = dateLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                // Notes Pill
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .clickable { showNotesDialog = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (notesText.isBlank()) "Catatan" else notesText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 6. Custom Numeric Keypad (1-9, 0, 000, ⌫)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("000", "0", "DEL")
                )

                keys.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.07f))
                                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                                    .bounceClick(scaleDown = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when (key) {
                                            "DEL" -> {
                                                if (rawDigits.isNotEmpty()) {
                                                    rawDigits = rawDigits.dropLast(1)
                                                }
                                            }
                                            "000" -> {
                                                if (rawDigits.isNotEmpty() && rawDigits.length <= 9) {
                                                    rawDigits += "000"
                                                }
                                            }
                                            else -> {
                                                if (rawDigits.length <= 11) {
                                                    rawDigits += key
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (key == "DEL") {
                                    Icon(
                                        imageVector = Icons.Default.Backspace,
                                        contentDescription = "Hapus",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        fontSize = if (key == "000") 16.sp else 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Sticky Bottom Save Button with Haptic Feedback
            Button(
                onClick = {
                    if (isSaveEnabled && selectedCategory != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(
                            selectedCategory!!,
                            currentAmount,
                            transactionType,
                            selectedAccount.id,
                            selectedCategory!!,
                            selectedAccount.name,
                            selectedDateMillis,
                            notesText
                        )
                        onDismiss()
                    }
                },
                enabled = isSaveEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    disabledContainerColor = Color.White.copy(alpha = 0.15f)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .bounceClick(scaleDown = 0.98f)
                    .testTag("btn_save_glass_transaction")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isSaveEnabled) Color.White else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (currentAmount > 0) {
                            "Simpan Transaksi • ${PdfReportGenerator.formatRupiah(currentAmount)}"
                        } else {
                            "Masukkan Nominal"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSaveEnabled) Color.White else Color.White.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}
