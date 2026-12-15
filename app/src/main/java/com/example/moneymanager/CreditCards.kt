@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.moneymanager

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Isian kartu kredit dari dialog rekening: limit, tanggal jatuh tempo (0 = tidak diatur). */
data class CreditInput(val limit: Long, val dueDay: Int)

/** Pemakaian limit satu kartu. [used] = utang kartu (liabilitas), [available] bisa negatif bila melewati limit. */
data class CreditUsage(val limit: Long, val used: Long, val available: Long) {
    val over: Boolean get() = limit > 0 && used > limit
    /** 0..1 untuk bilah; tanpa limit = 0. */
    val fraction: Float get() = if (limit <= 0) 0f else (used.toFloat() / limit).coerceIn(0f, 1f)
}

/** Logika murni kartu kredit & cicilan (dites tanpa UI). */
object CreditCards {
    const val MAX_MONTHS = 60
    const val MAX_LIMIT = 100_000_000_000L

    /** Saldo kartu negatif = terpakai. Saldo positif (kelebihan bayar) tidak mengurangi liabilitas. */
    fun usage(limit: Long, balance: Long): CreditUsage {
        val used = (-balance).coerceAtLeast(0L)
        return CreditUsage(limit, used, limit - used)
    }

    /** Tanggal jatuh tempo berikutnya (hari ini dihitung); tanggal 31 di bulan pendek jatuh ke akhir bulan. */
    fun nextDue(dueDay: Int, today: LocalDate): LocalDate? {
        if (dueDay !in 1..31) return null
        fun at(ym: YearMonth) = ym.atDay(dueDay.coerceAtMost(ym.lengthOfMonth()))
        val thisMonth = at(YearMonth.from(today))
        return if (!thisMonth.isBefore(today)) thisMonth else at(YearMonth.from(today).plusMonths(1))
    }

    /** Seluruh tanggal tagihan cicilan: awal + i bulan. */
    fun dueDates(i: InstallmentEntity, zone: ZoneId): List<LocalDate> {
        val start = Instant.ofEpochMilli(i.startDate).atZone(zone).toLocalDate()
        return (0 until i.months.coerceAtLeast(0)).map { start.plusMonths(it.toLong()) }
    }

    /** Jumlah tagihan yang sudah jatuh tempo sampai hari ini (maks. [InstallmentEntity.months]). */
    fun billed(i: InstallmentEntity, today: LocalDate, zone: ZoneId): Int = dueDates(i, zone).count { !it.isAfter(today) }

    fun remainingMonths(i: InstallmentEntity, today: LocalDate, zone: ZoneId): Int = (i.months - billed(i, today, zone)).coerceAtLeast(0)

    fun remainingAmount(i: InstallmentEntity, today: LocalDate, zone: ZoneId): Long = remainingMonths(i, today, zone) * i.monthlyAmount

    fun isActive(i: InstallmentEntity, today: LocalDate, zone: ZoneId): Boolean = remainingMonths(i, today, zone) > 0

    /** Tagihan cicilan yang jatuh pada bulan [ym] (tiap cicilan paling banyak sekali per bulan). */
    fun monthlyDue(list: List<InstallmentEntity>, ym: YearMonth, zone: ZoneId): Long =
        list.filter { i -> dueDates(i, zone).any { YearMonth.from(it) == ym } }.sumOf { it.monthlyAmount }

    fun remainingTotal(list: List<InstallmentEntity>, today: LocalDate, zone: ZoneId): Long = list.sumOf { remainingAmount(it, today, zone) }

    /** Satu tampilan ringkas: "ke-3 dari 12 · sisa 9 bulan"; "Lunas" bila selesai. */
    fun progressLabel(i: InstallmentEntity, today: LocalDate, zone: ZoneId): String {
        val b = billed(i, today, zone)
        return if (b >= i.months) tr("Lunas") else tr("Tagihan ke-{0} dari {1}", (b + 1).toString(), i.months.toString())
    }

    fun checkLimit(limit: Long): Check = when {
        limit <= 0 || limit > MAX_LIMIT -> Check.Error(tr("Limit kartu tidak valid"))
        else -> Check.Ok
    }

    fun checkInstallment(name: String, monthly: Long, months: Int): Check = when {
        name.isBlank() -> Check.Error(tr("Nama cicilan wajib diisi"))
        monthly <= 0 || monthly > Ledger.MAX_AMOUNT -> Check.Error(tr("Nominal cicilan tidak valid"))
        months !in 1..MAX_MONTHS -> Check.Error(tr("Tenor harus 1-{0} bulan", MAX_MONTHS.toString()))
        else -> Check.Ok
    }
}

/** Satu kartu kredit untuk tampilan: rekening, saldo, pengaturan (null = belum diisi limit). */
data class CreditCardUi(val account: AccountEntity, val balance: Long, val card: CreditCardEntity?)

private fun creditLine(c: CreditCardUi) = CreditCards.usage(c.card?.creditLimit ?: 0L, c.balance)

/** Ringkasan semua kartu kredit di tab Rekening: limit, liabilitas, sisa limit, cicilan bulanan. */
@Composable
fun CreditSummarySection(
    cards: List<CreditCardUi>, installments: List<InstallmentEntity>,
    today: LocalDate, zone: ZoneId, onOpen: (CreditCardUi) -> Unit
) {
    val usages = cards.map { creditLine(it) }
    val totalLimit = usages.sumOf { it.limit }
    val totalUsed = usages.sumOf { it.used }
    val withLimit = usages.filter { it.limit > 0 }
    val avail = withLimit.sumOf { it.available }
    val ids = cards.map { it.account.id }.toSet()
    val mine = installments.filter { it.accountId in ids }
    val monthDue = CreditCards.monthlyDue(mine, YearMonth.from(today), zone)
    val remain = CreditCards.remainingTotal(mine, today, zone)
    val dueWarn = Warn

    Column(Modifier.fillMaxWidth().themeScrim().testTag("credit_summary"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon("💳", tint = appExpenseColor(), size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Text(tr("Kartu Kredit"), color = appTextPrimary(), fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(tr("Liabilitas"), color = appTextDim(), fontSize = 11.sp)
        }
        Text(totalUsed.rp(), color = appExpenseColor(), fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.testTag("credit_total_used"))
        CreditBar(if (totalLimit > 0) CreditUsage(totalLimit, totalUsed, totalLimit - totalUsed).fraction else 0f, totalUsed > totalLimit && totalLimit > 0)
        Row(Modifier.fillMaxWidth()) {
            CreditStat(tr("Total limit"), if (totalLimit > 0) totalLimit.rp() else "-", Modifier.weight(1f))
            CreditStat(tr("Sisa limit"), if (withLimit.isNotEmpty()) avail.rp() else "-", Modifier.weight(1f), if (avail < 0) appExpenseColor() else Mint)
        }
        Row(Modifier.fillMaxWidth()) {
            CreditStat(tr("Cicilan bulan ini"), monthDue.rp(), Modifier.weight(1f), if (monthDue > 0) dueWarn else appTextPrimary())
            CreditStat(tr("Sisa cicilan"), remain.rp(), Modifier.weight(1f))
        }
        cards.forEach { c ->
            val u = creditLine(c)
            val due = c.card?.let { CreditCards.nextDue(it.dueDay, today) }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Hairline.copy(alpha = 0.06f))
                    .clickable { onOpen(c) }.padding(12.dp).testTag("credit_row_${c.account.id}"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.account.name, color = appTextPrimary(), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(tr("Atur"), color = Sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (u.limit > 0) {
                    CreditBar(u.fraction, u.over)
                    Row {
                        Text(tr("Terpakai {0}", u.used.rp()), color = appTextDim(), fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        Text(if (u.over) tr("Lewat {0}", (-u.available).rp()) else tr("Sisa {0}", u.available.rp()), color = if (u.over) appExpenseColor() else Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                } else {
                    Text(tr("Terpakai {0} · limit belum diisi", u.used.rp()), color = appTextDim(), fontSize = 12.sp)
                }
                if (due != null) Text(tr("Jatuh tempo {0}", due.dayOfMonth.toString() + " " + due.month.getDisplayName(java.time.format.TextStyle.SHORT, I18n.locale)), color = appTextDim(), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun CreditStat(label: String, value: String, modifier: Modifier = Modifier, color: Color = appTextPrimary()) {
    Column(modifier) {
        Text(label, color = appTextDim(), fontSize = 11.sp)
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CreditBar(fraction: Float, over: Boolean) {
    val c = when { over || fraction >= 0.9f -> appExpenseColor(); fraction >= 0.7f -> Warn; else -> Mint }
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Hairline.copy(alpha = 0.10f))) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(c))
    }
}

/** Lembar detail satu kartu: ringkasan limit + daftar cicilan + tambah cicilan. */
@Composable
fun CreditCardSheet(
    card: CreditCardUi, installments: List<InstallmentEntity>, today: LocalDate, zone: ZoneId,
    onDismiss: () -> Unit, onEdit: () -> Unit,
    onSaveInstallment: (name: String, monthly: Long, months: Int, startDate: Long) -> Unit,
    onDeleteInstallment: (Long) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = SheetSurface) {
        CreditCardSheetBody(card, installments, today, zone, onEdit, onSaveInstallment, onDeleteInstallment)
    }
}

/** Isi lembar kartu (dipisah dari ModalBottomSheet supaya bisa ditangkap di tes tampilan). */
@Composable
fun CreditCardSheetBody(
    card: CreditCardUi, installments: List<InstallmentEntity>, today: LocalDate, zone: ZoneId,
    onEdit: () -> Unit,
    onSaveInstallment: (name: String, monthly: Long, months: Int, startDate: Long) -> Unit,
    onDeleteInstallment: (Long) -> Unit,
    startAdding: Boolean = false
) {
    val u = creditLine(card)
    val mine = installments.filter { it.accountId == card.account.id }
    var adding by remember { mutableStateOf(startAdding) }
    var name by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf("") }
    var months by remember { mutableStateOf("") }
    val m = monthly.toLongOrNull() ?: 0L
    val n = months.toIntOrNull() ?: 0
    val err = (CreditCards.checkInstallment(name.trim(), m, n) as? Check.Error)?.message
    run {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.account.name, color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(tr("Ubah kartu"), color = Sky, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onEdit() }.padding(6.dp))
            }
            Text(u.used.rp(), color = appExpenseColor(), fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("credit_sheet_used"))
            Text(tr("Utang kartu saat ini"), color = appTextDim(), fontSize = 12.sp)
            if (u.limit > 0) {
                CreditBar(u.fraction, u.over)
                Row(Modifier.fillMaxWidth()) {
                    CreditStat(tr("Limit"), u.limit.rp(), Modifier.weight(1f))
                    CreditStat(if (u.over) tr("Lewat limit") else tr("Sisa limit"), (if (u.over) -u.available else u.available).rp(), Modifier.weight(1f), if (u.over) appExpenseColor() else Mint)
                }
            } else {
                Text(tr("Limit belum diisi. Ketuk Ubah kartu untuk mengisinya."), color = appTextDim(), fontSize = 12.sp)
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Cicilan"), color = appTextPrimary(), fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(if (adding) tr("Batal") else tr("+ Tambah"), color = Sky, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { adding = !adding }.padding(6.dp).testTag("btn_add_installment"))
            }
            if (adding) {
                OutlinedTextField(colors = appFieldColors(), shape = AppFieldShape, value = name, onValueChange = { name = it.take(60) }, singleLine = true,
                    placeholder = { Text(tr("Nama cicilan, mis. iPhone")) }, modifier = Modifier.fillMaxWidth().testTag("inst_name"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(colors = appFieldColors(), shape = AppFieldShape, value = monthly, onValueChange = { monthly = it.filter(Char::isDigit).take(12) }, singleLine = true,
                        placeholder = { Text(tr("Per bulan (Rp)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f).testTag("inst_monthly"))
                    OutlinedTextField(colors = appFieldColors(), shape = AppFieldShape, value = months, onValueChange = { months = it.filter(Char::isDigit).take(2) }, singleLine = true,
                        placeholder = { Text(tr("Tenor (bulan)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f).testTag("inst_months"))
                }
                if (err != null && (name.isNotBlank() || monthly.isNotBlank() || months.isNotBlank())) Text(err, color = appExpenseColor(), fontSize = 12.sp)
                Text(tr("Tagihan pertama hari ini, lalu tiap bulan. Pembelian pokoknya tetap dicatat sebagai pengeluaran di kartu."), color = appTextDim(), fontSize = 11.sp)
                Row(
                    Modifier.fillMaxWidth().height(AppButtonHeight).clip(RoundedCornerShape(50)).background(if (err == null) appTextPrimary() else Hairline.copy(alpha = 0.12f))
                        .clickable(enabled = err == null) {
                            val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
                            onSaveInstallment(name.trim(), m, n, start); name = ""; monthly = ""; months = ""; adding = false
                        }.testTag("btn_save_installment"),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) { Text(tr("Simpan cicilan"), color = if (err == null) inverseOnInk() else appTextDim(), fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            }
            if (mine.isEmpty() && !adding) Text(tr("Belum ada cicilan di kartu ini."), color = appTextDim(), fontSize = 12.sp)
            mine.forEach { i ->
                val rem = CreditCards.remainingMonths(i, today, zone)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Hairline.copy(alpha = 0.06f)).padding(12.dp).testTag("inst_row_${i.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(i.name, color = appTextPrimary(), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(i.monthlyAmount.rp() + " " + tr("/ bulan") + " · " + CreditCards.progressLabel(i, today, zone), color = appTextDim(), fontSize = 12.sp)
                        if (rem > 0) Text(tr("Sisa {0} ({1} bulan)", CreditCards.remainingAmount(i, today, zone).rp(), rem.toString()), color = appTextDim(), fontSize = 11.sp)
                    }
                    Text(tr("Hapus"), color = appExpenseColor(), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onDeleteInstallment(i.id) }.padding(6.dp))
                }
            }
        }
    }
}
