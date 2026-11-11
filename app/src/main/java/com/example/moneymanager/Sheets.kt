package com.example.moneymanager

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun AccChips(s: UiState, selected: Long?, onPick: (Long) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        s.accounts.forEach { (a, _) ->
            val at = AccountType.from(a.type)
            FilterChip(
                selected = selected == a.id,
                onClick = { onPick(a.id) },
                label = { Text(a.name) },
                leadingIcon = { AppIcon(a.displayIcon, tint = if (selected == a.id) Sky else Dim, size = 16.dp) },
                colors = appFilterChipColors(),
                border = appFilterChipBorder(selected == a.id)
            )
        }
    }
}

@Composable
private fun AmountField(amount: String, label: String, onChange: (String) -> Unit) = OutlinedTextField(
    value = amount, onValueChange = { onChange(it.filter(Char::isDigit).take(12)) },
    label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    supportingText = { Text((amount.toLongOrNull() ?: 0L).rp()) }
)

@Composable
fun AddTxSheet(s: UiState, vm: MainViewModel, onDone: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var type by remember { mutableIntStateOf(0) }            // 0 keluar, 1 masuk, 2 transfer
    var amount by remember { mutableStateOf("") }
    var from by remember { mutableStateOf(s.accounts.firstOrNull()?.first?.id) }
    var to by remember { mutableStateOf(s.accounts.getOrNull(1)?.first?.id) }
    var cat by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val amt = amount.toLongOrNull() ?: 0L
    val ok = amt > 0 && from != null && if (type == 2) (to != null && from != to) else cat != null

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Tambah Transaksi", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Pengeluaran", "Pemasukan", "Transfer").forEachIndexed { i, l ->
                FilterChip(selected = type == i, onClick = { type = i; cat = null }, label = { Text(l) }, colors = appFilterChipColors(), border = appFilterChipBorder(type == i))
            }
        }
        AmountField(amount, "Nominal (Rp)") { amount = it }
        Text(if (type == 2) "Dari akun" else "Akun", color = Dim, fontSize = 12.sp)
        AccChips(s, from) { from = it }
        if (type == 2) {
            Text("Ke akun", color = Dim, fontSize = 12.sp)
            AccChips(s, to) { to = it }
            if (from == to) Text("Akun asal dan tujuan harus berbeda", color = Coral, fontSize = 12.sp)
        } else {
            Text("Kategori", color = Dim, fontSize = 12.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CATEGORIES.filter { it.income == (type == 1) }) { c ->
                    FilterChip(selected = cat == c.id, onClick = { cat = c.id }, label = { Text(c.name) }, colors = appFilterChipColors(), border = appFilterChipBorder(cat == c.id))
                }
            }
            OutlinedTextField(note, { note = it }, label = { Text("Catatan (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }

        // Date selection
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val localDate = java.time.Instant.ofEpochMilli(dateMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            val formattedDate = localDate.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale("id", "ID")))
            Text("Tanggal: $formattedDate", color = Ink, fontSize = 12.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Sky.copy(alpha = 0.15f))
                    .clickable {
                        val c = java.util.Calendar.getInstance()
                        c.timeInMillis = dateMillis
                        android.app.DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val cal = java.util.Calendar.getInstance()
                                cal.set(y, m, d)
                                dateMillis = cal.timeInMillis
                            },
                            c.get(java.util.Calendar.YEAR),
                            c.get(java.util.Calendar.MONTH),
                            c.get(java.util.Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Pilih Tanggal 📅", color = Sky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Button(
            enabled = ok, modifier = Modifier.fillMaxWidth().height(48.dp),
            onClick = {
                if (type == 2) {
                    vm.transfer(from!!, to!!, amt, dateMillis, note)
                } else {
                    val resolvedType = if (type == 1 || (cat != null && categoryOf(cat!!).income)) TxType.IN else TxType.OUT
                    vm.addTx(from!!, cat!!, amt, resolvedType, note, dateMillis)
                }
                onDone()
            }
        ) { Text("Simpan Transaksi") }
    }
}

/** mode: "new", "in" (setor), "out" (tarik) */
@Composable
fun PocketSheet(s: UiState, vm: MainViewModel, mode: String, pocket: PocketUi?, onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var acc by remember { mutableStateOf(s.accounts.firstOrNull()?.first?.id) }
    val amt = amount.toLongOrNull() ?: 0L
    val tooMuch = mode == "out" && pocket != null && amt > pocket.available
    val ok = when (mode) {
        "new" -> name.isNotBlank()
        else -> amt > 0 && acc != null && !tooMuch
    }
    val title = when (mode) { "new" -> "Kantong Baru"; "in" -> "Setor ke ${pocket?.p?.name}"; else -> "Tarik dari ${pocket?.p?.name}" }

    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (mode == "new") OutlinedTextField(name, { name = it }, label = { Text("Nama kantong") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (mode == "new") IconChoiceRow(icon = icon, fallbackIcon = "🐖", tint = Mint, onChange = { icon = it })
        AmountField(amount, if (mode == "new") "Target (Rp, opsional)" else "Nominal (Rp)") { amount = it }
        if (mode != "new") {
            Text(if (mode == "in") "Dari rekening" else "Ke rekening", color = Dim, fontSize = 12.sp)
            AccChips(s, acc) { acc = it }
        }
        if (tooMuch) Text("Saldo kantong tidak cukup (tersedia ${pocket!!.available.rp()})", color = Coral, fontSize = 12.sp)
        Button(
            enabled = ok, modifier = Modifier.fillMaxWidth().height(48.dp),
            onClick = {
                if (mode == "new") vm.addPocket(name, amt, icon) else vm.movePocket(pocket!!.p, acc!!, amt, mode == "in")
                onDone()
            }
        ) { Text("Simpan") }
    }
}

@Composable
fun AccountDetailSheet(
    account: AccountEntity,
    balance: Long,
    s: UiState,
    vm: MainViewModel,
    onEditAccount: () -> Unit,
    onDone: () -> Unit
) {
    val allDbTxs by vm.allTransactions.collectAsState()
    var viewAllTime by remember { mutableStateOf(false) } // false: bulan terpilih, true: semua di database
    var editingTx by remember { mutableStateOf<TxEntity?>(null) }
    editingTx?.let { et -> EditTransactionSheet(tx = et, s = s, vm = vm, onDismiss = { editingTx = null }) }

    val accountTxs = remember(viewAllTime, s.monthTx, allDbTxs, account.id) {
        val baseList = if (viewAllTime) allDbTxs else s.monthTx
        baseList.filter { it.accountId == account.id }
    }
    val totalIn = remember(accountTxs) {
        accountTxs.filter { it.type == TxType.IN }.sumOf { it.amount }
    }
    val totalOut = remember(accountTxs) {
        accountTxs.filter { it.type == TxType.OUT }.sumOf { it.amount }
    }
    val accType = AccountType.from(account.type)

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppIcon(account.displayIcon, tint = Sky, size = 22.dp)
                    Text(account.name, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Sky.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("Jenis: ${accType.title}", color = Sky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Hairline.copy(alpha = 0.08f))
                    .border(1.dp, Hairline.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                    .clickable {
                        onDone()
                        onEditAccount()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Ubah Rekening", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }

        // Summary Card
        GlassCard(Modifier.fillMaxWidth()) {
            Text("Saldo Saat Ini", color = Dim, fontSize = 11.sp)
            Text(balance.rp(), color = if (balance >= 0) Mint else Coral, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Saldo Awal", color = Dim, fontSize = 10.sp)
                    Text(account.initialBalance.rp(), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Tercatat di Database", color = Dim, fontSize = 10.sp)
                    val allCount = allDbTxs.count { it.accountId == account.id }
                    Text("$allCount transaksi total", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Masuk: + ${totalIn.rp()}", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Text("Total Keluar: - ${totalOut.rp()}", color = Coral, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }

        // Filter Toggle: Bulan Ini vs Semua Riwayat Database
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Riwayat Transaksi", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!viewAllTime) Sky.copy(alpha = 0.25f) else Hairline.copy(alpha = 0.08f))
                        .border(1.dp, if (!viewAllTime) Sky else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable { viewAllTime = false }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Bulan Ini", color = if (!viewAllTime) Sky else Dim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (viewAllTime) Sky.copy(alpha = 0.25f) else Hairline.copy(alpha = 0.08f))
                        .border(1.dp, if (viewAllTime) Sky else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable { viewAllTime = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Semua Database", color = if (viewAllTime) Sky else Dim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (accountTxs.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (viewAllTime) "Belum ada transaksi tersimpan untuk rekening ini di database"
                           else "Belum ada transaksi di bulan ini. Ketuk 'Semua Database' untuk melihat riwayat lengkap.",
                    color = Dim,
                    fontSize = 12.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accountTxs.take(30).forEach { t ->
                    TxRow(t = t, accountName = account.name, onEdit = { editingTx = t }) {
                        vm.deleteTx(t)
                    }
                }
            }
        }

        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BankBlue, contentColor = BankOnPrimary)
        ) {
            Text("Tutup", fontWeight = FontWeight.Bold)
        }
    }
}
