package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.model.FinanceConstants
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.screens.getCategoryIcon
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.ColorExpense
import com.example.ui.theme.ColorIncome
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.SoftUiInsetLight
import com.example.ui.theme.isNeumorphicDark
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
    onDismiss: () -> Unit,
    transactionToEdit: TransactionItem? = null,
    allCategories: List<CategoryEntity> = emptyList(),
    expenseCategories: List<String> = FinanceConstants.EXPENSE_CATEGORIES,
    incomeCategories: List<String> = FinanceConstants.INCOME_CATEGORIES,
    onAddCustomCategory: ((name: String, type: String, colorHex: String, iconName: String) -> Unit)? = null,
    onDeleteCustomCategory: ((Long) -> Unit)? = null,
    onSave: (
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        paymentMethod: String,
        dateMillis: Long,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isEditing = transactionToEdit != null
    var type by remember { mutableStateOf(transactionToEdit?.type ?: TransactionType.EXPENSE) }
    var title by remember { mutableStateOf(transactionToEdit?.title ?: "") }
    var amountText by remember {
        mutableStateOf(if (transactionToEdit != null) transactionToEdit.amount.toLong().toString() else "")
    }
    var category by remember {
        mutableStateOf(
            transactionToEdit?.category ?: if (type == TransactionType.INCOME) {
                incomeCategories.firstOrNull() ?: "Gaji & Upah"
            } else {
                expenseCategories.firstOrNull() ?: "Makanan & Minuman"
            }
        )
    }
    var paymentMethod by remember {
        mutableStateOf(transactionToEdit?.paymentMethod ?: FinanceConstants.PAYMENT_METHODS.first())
    }
    var dateMillis by remember {
        mutableLongStateOf(transactionToEdit?.dateMillis ?: System.currentTimeMillis())
    }
    var notes by remember { mutableStateOf(transactionToEdit?.notes ?: "") }

    var categoryExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("EEEE, dd MMMM yyyy • HH:mm", Locale("id", "ID")) }

    // DatePicker and TimePicker helpers
    fun showDatePicker() {
        val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val updatedCal = Calendar.getInstance().apply {
                    timeInMillis = dateMillis
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                dateMillis = updatedCal.timeInMillis
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun showTimePicker() {
        val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val updatedCal = Calendar.getInstance().apply {
                    timeInMillis = dateMillis
                    set(Calendar.HOUR_OF_DAY, hourOfDay)
                    set(Calendar.MINUTE, minute)
                }
                dateMillis = updatedCal.timeInMillis
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isEditing) "Sesuaikan Transaksi" else "Catat Transaksi Baru",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isEditing) "Sesuaikan tanggal, nominal, dan detail transaksi" else "Pilih tanggal dan sesuaikan rincian keuangan Anda",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            // Neomorphic Tactile Type Toggle (Pengeluaran / Pemasukan)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (type == TransactionType.EXPENSE) ColorExpense else Color.Transparent)
                        .clickable {
                            type = TransactionType.EXPENSE
                            category = expenseCategories.firstOrNull() ?: "Makanan & Minuman"
                        }
                        .padding(vertical = 10.dp)
                        .testTag("tab_expense")
                ) {
                    Text(
                        text = "Pengeluaran",
                        fontWeight = FontWeight.Bold,
                        color = if (type == TransactionType.EXPENSE) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (type == TransactionType.INCOME) ColorIncome else Color.Transparent)
                        .clickable {
                            type = TransactionType.INCOME
                            category = incomeCategories.firstOrNull() ?: "Gaji & Upah"
                        }
                        .padding(vertical = 10.dp)
                        .testTag("tab_income")
                ) {
                    Text(
                        text = "Pemasukan",
                        fontWeight = FontWeight.Bold,
                        color = if (type == TransactionType.INCOME) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // DATE & TIME PICKER SECTION (Feature request: "pemasukan bisa di pilih tanggal nya dan juga bisa sesuaikan")
            NeumorphicCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = if (type == TransactionType.INCOME) ColorIncome else EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tanggal & Waktu Transaksi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (type == TransactionType.INCOME) ColorIncome else EmeraldPrimary).copy(alpha = 0.12f),
                            modifier = Modifier.clickable { showDatePicker() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditCalendar,
                                    contentDescription = "Pilih Kalender",
                                    tint = if (type == TransactionType.INCOME) ColorIncome else EmeraldPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Ubah Tanggal",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (type == TransactionType.INCOME) ColorIncome else EmeraldPrimary
                                )
                            }
                        }
                    }

                    // Display Formatted Date & Time
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDatePicker() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateFormat.format(Date(dateMillis)),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { showTimePicker() },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = "Atur Jam",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Quick Date Chips: Hari Ini, Kemarin, Lusa, dll.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isToday = remember(dateMillis) {
                            val today = Calendar.getInstance()
                            val selected = Calendar.getInstance().apply { timeInMillis = dateMillis }
                            today.get(Calendar.YEAR) == selected.get(Calendar.YEAR) &&
                                    today.get(Calendar.DAY_OF_YEAR) == selected.get(Calendar.DAY_OF_YEAR)
                        }
                        val isYesterday = remember(dateMillis) {
                            val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                            val selected = Calendar.getInstance().apply { timeInMillis = dateMillis }
                            yesterday.get(Calendar.YEAR) == selected.get(Calendar.YEAR) &&
                                    yesterday.get(Calendar.DAY_OF_YEAR) == selected.get(Calendar.DAY_OF_YEAR)
                        }

                        // Hari Ini Chip
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isToday) (if (type == TransactionType.INCOME) ColorIncome else EmeraldPrimary) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val now = Calendar.getInstance()
                                    val current = Calendar.getInstance().apply { timeInMillis = dateMillis }
                                    current.set(Calendar.YEAR, now.get(Calendar.YEAR))
                                    current.set(Calendar.MONTH, now.get(Calendar.MONTH))
                                    current.set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH))
                                    dateMillis = current.timeInMillis
                                }
                        ) {
                            Text(
                                text = "Hari Ini",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isToday) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }

                        // Kemarin Chip
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isYesterday) (if (type == TransactionType.INCOME) ColorIncome else EmeraldPrimary) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                                    val current = Calendar.getInstance().apply { timeInMillis = dateMillis }
                                    current.set(Calendar.YEAR, yesterday.get(Calendar.YEAR))
                                    current.set(Calendar.MONTH, yesterday.get(Calendar.MONTH))
                                    current.set(Calendar.DAY_OF_MONTH, yesterday.get(Calendar.DAY_OF_MONTH))
                                    dateMillis = current.timeInMillis
                                }
                        ) {
                            Text(
                                text = "Kemarin",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isYesterday) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }

                        // Pilih Kalender Button
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1.3f)
                                .clickable { showDatePicker() }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Pilih Kalender...",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Keterangan Transaksi") },
                placeholder = { Text(if (type == TransactionType.EXPENSE) "cth: Makan Siang Nasi Padang" else "cth: Gaji Pokok Kantor") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_title_input"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Amount
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                label = { Text("Nominal (Rupiah)") },
                prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_amount_input"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Category Dropdown
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Kategori") },
                    leadingIcon = {
                        val icon = getCategoryIcon(category)
                        val color = CategoryColors.getCategoryColor(category)
                        Surface(shape = CircleShape, color = color.copy(alpha = 0.2f), modifier = Modifier.size(28.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    val catList = if (type == TransactionType.INCOME)
                        incomeCategories
                    else
                        expenseCategories

                    catList.forEach { cat ->
                        val catIcon = getCategoryIcon(cat)
                        val catColor = CategoryColors.getCategoryColor(cat)
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(imageVector = catIcon, contentDescription = null, tint = catColor, modifier = Modifier.size(20.dp))
                            },
                            text = { Text(cat, fontWeight = if (cat == category) FontWeight.Bold else FontWeight.Normal) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                            }
                        )
                    }

                    // Shortcut to manage / add custom category
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                        },
                        text = {
                            Text(
                                text = "+ Kelola / Tambah Kategori",
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        onClick = {
                            categoryExpanded = false
                            showManageCategoriesDialog = true
                        }
                    )
                }
            }

            // Payment Method Dropdown
            ExposedDropdownMenuBox(
                expanded = methodExpanded,
                onExpandedChange = { methodExpanded = !methodExpanded }
            ) {
                OutlinedTextField(
                    value = paymentMethod,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Metode Pembayaran") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = methodExpanded,
                    onDismissRequest = { methodExpanded = false }
                ) {
                    FinanceConstants.PAYMENT_METHODS.forEach { method ->
                        DropdownMenuItem(
                            text = { Text(method) },
                            onClick = {
                                paymentMethod = method
                                methodExpanded = false
                            }
                        )
                    }
                }
            }

            // Optional Note
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan Tambahan (Opsional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Save / Update Button
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (title.isBlank() || amount <= 0.0) {
                        Toast.makeText(context, "Harap isi keterangan dan nominal transaksi", Toast.LENGTH_SHORT).show()
                    } else {
                        onSave(title, amount, type, category, paymentMethod, dateMillis, notes)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (type == TransactionType.INCOME) ColorIncome else EmeraldPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_manual_transaction_button")
            ) {
                Text(
                    text = if (isEditing) "Perbarui Transaksi" else "Simpan Transaksi",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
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
            },
            onCategoryCreated = { newCategory ->
                category = newCategory
            }
        )
    }
}
