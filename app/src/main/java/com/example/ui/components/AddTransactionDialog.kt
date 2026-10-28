package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.FinanceConstants
import com.example.data.model.TransactionType
import com.example.ui.theme.ColorExpense
import com.example.ui.theme.ColorIncome
import com.example.ui.theme.EmeraldPrimary

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Surface

import com.example.data.local.CategoryEntity
import com.example.ui.screens.getCategoryIcon
import com.example.ui.theme.CategoryColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
    onDismiss: () -> Unit,
    allCategories: List<CategoryEntity> = emptyList(),
    expenseCategories: List<String> = FinanceConstants.EXPENSE_CATEGORIES,
    incomeCategories: List<String> = FinanceConstants.INCOME_CATEGORIES,
    onAddCustomCategory: ((name: String, type: String, colorHex: String, iconName: String) -> Unit)? = null,
    onDeleteCustomCategory: ((Long) -> Unit)? = null,
    onSave: (title: String, amount: Double, type: TransactionType, category: String, paymentMethod: String, notes: String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(if (expenseCategories.isNotEmpty()) expenseCategories.first() else "Makanan & Minuman") }
    var paymentMethod by remember { mutableStateOf(FinanceConstants.PAYMENT_METHODS.first()) }
    var notes by remember { mutableStateOf("") }

    val currentCategories = if (type == TransactionType.INCOME) incomeCategories else expenseCategories

    var categoryExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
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
                Text(
                    text = "Catat Transaksi Baru",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            // Type Toggle (Pengeluaran / Pemasukan)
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
                        .clip(RoundedCornerShape(8.dp))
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
                        .clip(RoundedCornerShape(8.dp))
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

            // Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Keterangan Transaksi") },
                placeholder = { Text(if (type == TransactionType.EXPENSE) "cth: Makan Siang Nasi Padang" else "cth: Gaji Pokok Kantor") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_title_input"),
                shape = RoundedCornerShape(10.dp),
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
                shape = RoundedCornerShape(10.dp),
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
                    shape = RoundedCornerShape(10.dp)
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
                    shape = RoundedCornerShape(10.dp)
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
                shape = RoundedCornerShape(10.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Save Button
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (title.isBlank() || amount <= 0.0) {
                        Toast.makeText(context, "Harap isi keterangan dan nominal transaksi", Toast.LENGTH_SHORT).show()
                    } else {
                        onSave(title, amount, type, category, paymentMethod, notes)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_manual_transaction_button")
            ) {
                Text("Simpan Transaksi", fontWeight = FontWeight.Bold, fontSize = 16.sp)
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
