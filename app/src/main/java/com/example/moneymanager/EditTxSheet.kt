package com.example.moneymanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------------------------------------
// Pemilih tanggal & jam bersama (dipakai Ubah Transaksi dan Utang & Piutang)
// ---------------------------------------------------------------------------------------------

private val ID_LOCALE: Locale get() = I18n.locale

/** "Sen, 3 Nov 2026" dari epoch ms (zona perangkat). */
fun Long.fmtDayDate(): String = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
    .format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", ID_LOCALE))

/** "14:05" dari epoch ms (zona perangkat). */
fun Long.fmtTime(): String = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalTime()
    .format(DateTimeFormatter.ofPattern("HH:mm", ID_LOCALE))

/** Mengganti tanggal pada [millis] dengan [date], jam & menit tetap. */
fun replaceDate(millis: Long, date: LocalDate): Long {
    val zone = ZoneId.systemDefault()
    val time = Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
    return LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
}

/** Mengganti jam & menit pada [millis], tanggal tetap. */
fun replaceTime(millis: Long, hour: Int, minute: Int): Long {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    return LocalDateTime.of(date, LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()
}

/**
 * DatePickerDialog Material 3 (gaya sama dengan layar Catat Transaksi).
 * DatePicker bekerja dalam UTC tengah malam, jadi tanggal dikonversi dua arah agar tidak bergeser sehari.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialMillis: Long,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = tr("Pilih Tanggal")
) {
    val initialUtc = remember(initialMillis) {
        Instant.ofEpochMilli(initialMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { utc ->
                    onPick(Instant.ofEpochMilli(utc).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) { Text(confirmLabel, color = Sky, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal"), color = Dim) } },
        colors = DatePickerDefaults.colors(containerColor = DialogSurface)
    ) {
        DatePicker(
            state = state,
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

/** Membuka pemilih jam bawaan Android (format 24 jam). */
fun showAppTimePicker(context: android.content.Context, millis: Long, onPick: (Int, Int) -> Unit) {
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime()
    android.app.TimePickerDialog(context, { _, h, m -> onPick(h, m) }, t.hour, t.minute, true).show()
}

/** Chip kecil berlabel (ikon + teks) untuk pemilih tanggal/jam. */
@Composable
fun PickerChip(icon: String, text: String, modifier: Modifier = Modifier, accent: Color = Sky, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .pressScale(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon, tint = accent, size = 16.dp)
        Spacer(Modifier.width(8.dp))
        Text(text, color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Baris "Tanggal" + "Jam" yang mengubah satu nilai epoch ms. */
@Composable
fun DateTimePickerRow(millis: Long, onChange: (Long) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var pickingDate by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PickerChip("📅", millis.fmtDayDate(), Modifier.weight(1.4f).testTag("picker_date")) { pickingDate = true }
        PickerChip("⏰", millis.fmtTime(), Modifier.weight(1f).testTag("picker_time")) {
            showAppTimePicker(context, millis) { h, m -> onChange(replaceTime(millis, h, m)) }
        }
    }
    if (pickingDate) {
        AppDatePickerDialog(
            initialMillis = millis,
            onPick = { d -> onChange(replaceDate(millis, d)) },
            onDismiss = { pickingDate = false }
        )
    }
}

/** Judul kecil di atas kolom formulir. */
@Composable
fun FormLabel(text: String) {
    Text(text, color = appTextDim(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
}

// ---------------------------------------------------------------------------------------------
// Ubah Transaksi (dibuka dengan geser kanan pada baris transaksi)
// ---------------------------------------------------------------------------------------------

private val SUB_TAG = Regex("\\[([^\\]]+)\\]")

/** Memisahkan penanda subkategori "[Nama]" dari catatan: (subkategori terpilih, sisa catatan). */
private fun splitSubNote(note: String, subs: List<SubcategoryEntity>): Pair<SubcategoryEntity?, String> {
    for (m in SUB_TAG.findAll(note)) {
        val sub = subs.firstOrNull { it.name == m.groupValues[1] } ?: continue
        return sub to note.replaceFirst(m.value, "").replace(Regex("\\s{2,}"), " ").trim()
    }
    return null to note.trim()
}

/** true bila transaksi tidak boleh diubah lewat editor ini (transfer / gerakan kantong). */
val TxEntity.isLockedForEdit: Boolean get() = isTransfer || transferId != null || pocketId != null

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionSheet(
    tx: TxEntity,
    s: UiState,
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DialogSurface
    ) {
        if (tx.isLockedForEdit) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(tr("Ubah Transaksi"), color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    tr("Transfer/gerakan kantong tidak bisa diubah, hapus lalu catat ulang."),
                    color = appTextDim(), fontSize = 13.sp
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Sky, contentColor = OnSky)
                ) { Text(tr("Mengerti"), fontWeight = FontWeight.Bold) }
            }
        } else {
            EditTransactionForm(tx = tx, s = s, vm = vm, onDone = onDismiss)
        }
    }
}

@Composable
private fun EditTransactionForm(tx: TxEntity, s: UiState, vm: MainViewModel, onDone: () -> Unit) {
    val allSubs by vm.subcategories.collectAsState()
    var isIncome by remember(tx.id) { mutableStateOf(tx.type == TxType.IN) }
    var categoryId by remember(tx.id) { mutableStateOf(tx.categoryId) }
    var amountText by remember(tx.id) { mutableStateOf(tx.amount.toString()) }
    var accountId by remember(tx.id) { mutableLongStateOf(tx.accountId) }
    var dateMillis by remember(tx.id) { mutableLongStateOf(tx.date) }
    // Subkategori & catatan dipisah sekali di awal; disatukan lagi saat menyimpan ("[Sub] catatan")
    // (dihitung ulang sekali saat daftar subkategori selesai dimuat)
    val subsLoaded = allSubs.isNotEmpty()
    val initialSplit = remember(tx.id, subsLoaded) {
        splitSubNote(tx.note, allSubs.filter { it.parentCategoryId == tx.categoryId })
    }
    var subId by remember(tx.id, initialSplit) { mutableStateOf(initialSplit.first?.id) }
    var noteText by remember(tx.id, initialSplit) { mutableStateOf(initialSplit.second) }

    val amount = amountText.toLongOrNull() ?: 0L
    // Kategori aktif sesuai jenis, plus kategori lama transaksi bila sudah diarsipkan
    val categories = CATEGORIES.filter { it.income == isIncome } +
        listOf(categoryOf(tx.categoryId)).filter { it.archived && it.income == isIncome }
    val currentSubs = allSubs.filter { it.parentCategoryId == categoryId }
    val selectedSub = currentSubs.firstOrNull { it.id == subId }
    val selectedCat = categoryOf(categoryId)
    // Rekening aktif + rekening lama transaksi bila sudah diarsipkan
    val accountChoices = remember(s.accounts, s.archivedAccounts, tx.accountId) {
        s.accounts.map { it.first } + s.archivedAccounts.map { it.first }.filter { it.id == tx.accountId }
    }
    val valid = amount in 1..Ledger.MAX_AMOUNT && accountChoices.any { it.id == accountId } &&
        categories.any { it.id == categoryId }
    val accent = if (isIncome) appIncomeColor() else appExpenseColor()

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Sky.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { AppIcon("✏", tint = Sky, size = 18.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Ubah Transaksi"), color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(tr("Perubahan langsung memperbarui saldo & anggaran"), color = appTextDim(), fontSize = 11.sp)
            }
        }

        // Jenis
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to tr("Pengeluaran"), true to tr("Pemasukan")).forEach { (inc, label) ->
                FilterChip(
                    selected = isIncome == inc,
                    onClick = {
                        if (isIncome != inc) {
                            isIncome = inc
                            if (categoryOf(categoryId).income != inc) {
                                categoryId = CATEGORIES.firstOrNull { it.income == inc }?.id ?: categoryId
                                subId = null
                            }
                        }
                    },
                    label = { Text(label) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isIncome == inc)
                )
            }
        }

        // Nominal
        FormLabel(tr("Jumlah"))
        Text(amount.rp(), color = accent, fontSize = 26.sp, fontWeight = FontWeight.Black)
        OutlinedTextField(
            colors = appFieldColors(),
            value = amountText,
            onValueChange = { v -> amountText = v.filter { it.isDigit() }.take(15).trimStart('0') },
            singleLine = true,
            placeholder = { Text("0") },
            leadingIcon = { Text("Rp", color = accent, fontWeight = FontWeight.Bold) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("edit_tx_amount"),
            shape = AppFieldShape
        )

        // Kategori
        FormLabel(tr("Kategori"))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { c ->
                val sel = c.id == categoryId
                Row(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) c.color.copy(alpha = 0.22f) else Hairline.copy(alpha = 0.06f))
                        .border(1.dp, if (sel) c.color else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { if (!sel) { categoryId = c.id; subId = null } }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (c.icon.isNotBlank()) {
                        AppIcon(c.icon, tint = c.color, size = 15.dp)
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(c.name, color = if (sel) appTextPrimary() else appTextDim(), fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }

        // Subkategori
        if (currentSubs.isNotEmpty()) {
            FormLabel(tr("Subkategori (opsional)"))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                currentSubs.forEach { sub ->
                    val sel = sub.id == subId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) selectedCat.color.copy(alpha = 0.22f) else Hairline.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, if (sel) selectedCat.color else Hairline.copy(alpha = 0.12f)),
                        modifier = Modifier.clickable { subId = if (sel) null else sub.id }
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(sub.displayIcon, tint = selectedCat.color, size = 14.dp)
                            Spacer(Modifier.width(5.dp))
                            Text((if (sel) "✓ " else "") + sub.name, color = if (sel) appTextPrimary() else appTextDim(), fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        // Rekening
        FormLabel(tr("Rekening"))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            accountChoices.forEach { a ->
                val sel = a.id == accountId
                Row(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Sky.copy(alpha = 0.18f) else Hairline.copy(alpha = 0.06f))
                        .border(1.dp, if (sel) Sky else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { accountId = a.id }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(a.displayIcon, tint = if (sel) Sky else appTextDim(), size = 15.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(a.name + if (a.isArchived) " (arsip)" else "", color = if (sel) appTextPrimary() else appTextDim(), fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }

        // Tanggal & jam
        FormLabel(tr("Tanggal & Jam"))
        DateTimePickerRow(millis = dateMillis, onChange = { dateMillis = it })

        // Catatan
        OutlinedTextField(
            colors = appFieldColors(),
            value = noteText,
            onValueChange = { noteText = it.take(900) },
            label = { Text(tr("Catatan")) },
            placeholder = { Text(tr("Contoh: Makan siang kantor")) },
            modifier = Modifier.fillMaxWidth().testTag("edit_tx_note"),
            shape = AppFieldShape
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f).height(AppButtonHeight), shape = AppButtonShape) {
                Text(tr("Batal"), color = appTextDim())
            }
            Button(
                onClick = {
                    val clean = noteText.trim()
                    val finalNote = selectedSub?.let { if (clean.isNotBlank()) "${it.noteTag} $clean" else it.noteTag } ?: clean
                    vm.updateTx(
                        tx.copy(
                            accountId = accountId,
                            categoryId = categoryId,
                            amount = amount,
                            type = if (isIncome) TxType.IN else TxType.OUT,
                            note = finalNote,
                            date = dateMillis
                        )
                    )
                    onDone()
                },
                enabled = valid,
                modifier = Modifier.weight(1.4f).height(48.dp).testTag("btn_save_edit_tx"),
                shape = AppButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = Sky, contentColor = OnSky)
            ) { Text(tr("Simpan Perubahan"), fontWeight = FontWeight.Bold) }
        }
    }
}
