@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.example.moneymanager

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CategoryPalette: List<Long> = listOf(
    0xFFF87171, 0xFFFB923C, 0xFFFBBF24, 0xFFA3E635, 0xFF34D399, 0xFF2DD4BF,
    0xFF5AA9F0, 0xFF818CF8, 0xFFA78BFA, 0xFFE879F9, 0xFFF472B6, 0xFF94A3B8
)

@Composable
private fun ManageRow(
    initial: String,
    color: Color,
    title: String,
    subtitle: String,
    account: AccountEntity? = null,
    typeTitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Hairline.copy(alpha = .06f)).pressScale(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = .22f)), contentAlignment = Alignment.Center) {
            if (account != null) {
                AccountLogo(account, size = if (BrandLogos.find(account.icon) != null) 40.dp else 20.dp)
            } else {
                Text(initial, color = color, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = Ink, fontWeight = FontWeight.SemiBold)
                if (typeTitle != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(color.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(typeTitle, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(subtitle, color = Dim, fontSize = 12.sp)
        }
        Text(tr("Ubah"), color = Sky, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- Rekening

@Composable
fun ManageAccountsSheet(s: UiState, vm: MainViewModel, onClose: () -> Unit) {
    var editing by remember { mutableStateOf<AccountEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    val cards by vm.creditCards.collectAsState()
    val allNames = (s.accounts + s.archivedAccounts).map { it.first.name }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tr("Kelola Rekening"), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(tr("Tutup"), color = Dim, fontSize = 13.sp, modifier = Modifier.clickable { onClose() })
        }
        Text(tr("Atur jenis rekening: Bank, E-Wallet, Tunai/Kas, Tabungan, atau Investasi:"), color = Dim, fontSize = 12.sp)

        s.accounts.forEach { (a, bal) ->
            val accType = AccountType.from(a.type)
            val typeCol = accountTypeColor(accType)
            ManageRow(
                initial = a.name.take(1),
                color = typeCol,
                title = a.name,
                subtitle = tr("Saldo: {0} · Saldo awal: {1}", bal.rp(), a.initialBalance.rp()),
                account = a,
                typeTitle = accType.title
            ) { editing = a }
        }
        if (s.archivedAccounts.isNotEmpty()) {
            Text(tr("Diarsipkan"), color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            s.archivedAccounts.forEach { (a, bal) ->
                val accType = AccountType.from(a.type)
                ManageRow(
                    initial = a.name.take(1),
                    color = Dim,
                    title = a.name,
                    subtitle = bal.rp(),
                    account = a,
                    typeTitle = accType.title
                ) { editing = a }
            }
        }
        Button({ adding = true }, Modifier.fillMaxWidth().height(48.dp)) { Text(tr("+ Tambah Rekening Baru")) }
    }

    if (adding) AccountDialog(
        existing = null, otherNames = allNames,
        onDismiss = { adding = false },
        onSave = { name, init, type, icon, cr -> vm.addAccount(name, init, type, icon, cr); adding = false },
        onArchiveToggle = {}, onDelete = {}
    )
    editing?.let { acc ->
        AccountDialog(
            existing = acc, otherNames = allNames.filter { !it.equals(acc.name, true) },
            onDismiss = { editing = null },
            onSave = { name, init, type, icon, cr -> vm.updateAccount(acc.id, name, init, type, icon, cr); editing = null },
            existingCard = cards.firstOrNull { it.accountId == acc.id },
            onArchiveToggle = { vm.setAccountArchived(acc.id, !acc.isArchived); editing = null },
            onDelete = { vm.deleteAccount(acc.id); editing = null }
        )
    }
}

/** Slider dengan jalur bergradien warna sesungguhnya, supaya terlihat hasil geserannya. */
@Composable
private fun GradientSlider(value: Float, range: ClosedFloatingPointRange<Float>, stops: List<Color>, tag: String, onChange: (Float) -> Unit) {
    Box(Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().height(14.dp).clip(CircleShape)
                .background(Brush.horizontalGradient(stops))
                .border(1.dp, Hairline.copy(alpha = 0.4f), CircleShape)
        )
        Slider(
            value, onChange, valueRange = range, modifier = Modifier.fillMaxWidth().testTag(tag),
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent)
        )
    }
}

/** Warna ARGB (Long, sama bentuknya dengan AccountCards.PALETTE) dari hue 0–360, saturasi dan kecerahan 0–1. */
private fun hsvColor(h: Float, s: Float, v: Float): Long = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL

/** Warna aksen per jenis rekening (kartu jenis & label). */
fun accountTypeColor(t: AccountType): Color = when (t) {
    AccountType.TUNAI -> Mint
    AccountType.BANK -> Sky
    AccountType.EWALLET -> Color(0xFFA78BFA)
    AccountType.TABUNGAN -> Color(0xFFFBBF24)
    AccountType.INVESTASI -> Color(0xFF34D399)
    AccountType.KARTU_KREDIT -> Coral
    else -> Color(0xFF94A3B8)
}

/**
 * Tambah/ubah rekening: pilih jenis → pilih logo (dicari, difilter per jenis) → pratinjau langsung, nama, saldo awal.
 * Logo disimpan di kolom icon sebagai kunci pendek (lihat BrandLogos); emoji lama tetap berlaku.
 */
@Composable
fun AccountDialog(
    existing: AccountEntity?, otherNames: List<String>, onDismiss: () -> Unit,
    onSave: (String, Long, String, String, CreditInput?) -> Unit, onArchiveToggle: () -> Unit, onDelete: () -> Unit,
    initialType: String = "BANK",
    existingCard: CreditCardEntity? = null,
    /** false di Ruang Pasangan: dompet bersama belum mendukung limit & cicilan. */
    creditEnabled: Boolean = true
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: "") }
    var initial by remember { mutableStateOf(existing?.initialBalance?.toString() ?: "0") }
    var selectedType by remember { mutableStateOf(existing?.type ?: initialType) }
    // Kartu kredit: "saldo awal" = pemakaian saat ini (disimpan sebagai saldo negatif), plus limit & jatuh tempo
    val startUsed = existing?.let { (-it.initialBalance).coerceAtLeast(0L).toString() } ?: "0"
    var used by remember { mutableStateOf(startUsed) }
    var limitText by remember { mutableStateOf(existingCard?.creditLimit?.takeIf { it > 0 }?.toString() ?: "") }
    var dueText by remember { mutableStateOf(existingCard?.dueDay?.takeIf { it > 0 }?.toString() ?: "") }
    var query by remember { mutableStateOf("") }
    var cardColor by remember { mutableStateOf(existing?.let { AppPrefs.cardColors[it.id] }) }
    var cardTpl by remember { mutableStateOf(existing?.let { AppPrefs.cardTemplates[it.id] }) }
    var confirmDelete by remember { mutableStateOf(false) }
    var mixing by remember { mutableStateOf(false) }
    val startHsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV((cardColor ?: 0xFF3B82F6L).toInt(), it) } }
    var hue by remember { mutableStateOf(startHsv[0]) }
    var sat by remember { mutableStateOf(startHsv[1]) }
    var bri by remember { mutableStateOf(startHsv[2]) }
    val type = AccountType.from(selectedType)
    val isCard = creditEnabled && type == AccountType.KARTU_KREDIT
    val usedAmt = used.toLongOrNull() ?: 0L
    val limit = limitText.toLongOrNull() ?: 0L
    val dueDay = dueText.toIntOrNull() ?: 0
    // Pemakaian tak diubah → pertahankan saldo awal lama (mis. kartu lama yang bersaldo positif)
    val init = if (isCard) (if (existing != null && used == startUsed) existing.initialBalance else -usedAmt) else (initial.toLongOrNull() ?: 0L)
    val nameCheck = Ledger.checkName(tr("Nama rekening"), name, otherNames)
    val balCheck = Ledger.checkInitialBalance(init, allowNegative = isCard)
    val limitCheck = if (isCard && limitText.isNotBlank()) CreditCards.checkLimit(limit) else Check.Ok
    val dueCheck = if (isCard && dueText.isNotBlank() && dueDay !in 1..31) Check.Error(tr("Tanggal jatuh tempo 1-31")) else Check.Ok
    val err = (nameCheck as? Check.Error)?.message ?: (balCheck as? Check.Error)?.message
        ?: (limitCheck as? Check.Error)?.message ?: (dueCheck as? Check.Error)?.message
    // Nama boleh diganti otomatis bila masih kosong atau masih berupa nama jenis / nama logo bawaan.
    fun autoName() = name.isBlank() || AccountType.entries.any { name.equals(it.title, true) } || BrandLogos.all.any { name.equals(it.name, true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = { DialogTitle(if (existing == null) tr("Rekening Baru") else tr("Ubah Rekening")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Pratinjau langsung
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(accountTypeColor(type).copy(alpha = 0.12f))
                        .border(1.dp, accountTypeColor(type).copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(12.dp).testTag("account_preview"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { AccountLogo(icon, selectedType, size = if (BrandLogos.find(icon) != null) 44.dp else 26.dp, tint = accountTypeColor(type)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name.ifBlank { tr("Nama rekening") }, color = if (name.isBlank()) Dim else Ink, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(tr(type.title), color = Dim, fontSize = 11.sp)
                    }
                    Text(if (isCard) usedAmt.idr() else init.idr(), color = if (isCard) Coral else Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Text(tr("Jenis apa?"), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                AccountType.entries.chunked(4).forEach { rowTypes ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowTypes.forEach { at ->
                            val sel = type == at
                            val c = accountTypeColor(at)
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) c.copy(alpha = 0.22f) else Hairline.copy(alpha = 0.06f))
                                    .border(1.dp, if (sel) c else Hairline.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (autoName() && BrandLogos.find(icon) == null) name = tr(at.title)
                                        if (BrandLogos.find(icon) != null && BrandLogos.forType(at.name).none { it.key == icon }) { if (autoName()) name = tr(at.title); icon = "" }
                                        selectedType = at.name
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("acc_type_${at.name}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AppIcon(at.icon, tint = if (sel) c else Dim, size = 18.dp)
                                Text(tr(at.title), color = if (sel) Ink else Dim, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                            }
                        }
                        repeat(4 - rowTypes.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                // Logo
                val brands = BrandLogos.forType(selectedType)
                val glyphs = if (type == AccountType.INVESTASI) BrandLogos.investGlyphs else emptyList()
                if (brands.isNotEmpty()) {
                    Text(tr("Logo"), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        colors = appFieldColors(), shape = AppFieldShape, value = query, onValueChange = { query = it.take(30) },
                        placeholder = { Text(tr("Cari logo…")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("logo_search")
                    )
                }
                val q = query.trim()
                // Pilihan: tanpa logo (ikon jenis), ikon generik investasi, lalu logo merek yang cocok dengan pencarian.
                val cells: List<Triple<String, String, @Composable () -> Unit>> = buildList {
                    if (q.isEmpty()) add(Triple("", tr("Tanpa logo")) { AppIcon(type.icon, tint = accountTypeColor(type), size = 22.dp) })
                    glyphs.filter { q.isEmpty() || tr(it.second).contains(q, true) }.forEach { (e, label) -> add(Triple(e, tr(label)) { AppIcon(e, tint = accountTypeColor(type), size = 22.dp) }) }
                    brands.filter { q.isEmpty() || it.name.contains(q, true) || it.short.contains(q, true) }.forEach { b -> add(Triple(b.key, b.name) { BrandBadge(b, 36.dp) }) }
                }
                if (brands.isNotEmpty() && cells.isEmpty()) Text(tr("Logo tidak ditemukan"), color = Dim, fontSize = 12.sp)
                cells.chunked(4).forEach { rowCells ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowCells.forEach { (key, label, glyph) ->
                            val sel = icon == key
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) Sky.copy(alpha = 0.18f) else Color.Transparent)
                                    .border(1.dp, if (sel) Sky else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable {
                                        val b = BrandLogos.find(key)
                                        if (autoName()) name = b?.name ?: tr(type.title)
                                        icon = key
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("logo_${key.ifBlank { "none" }}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { glyph() }
                                Text(label, color = if (sel) Ink else Dim, fontSize = 11.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        }
                        repeat(4 - rowCells.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                // Emoji bebas tetap bisa dipilih (data lama memakai emoji).
                IconChoiceRow(icon = if (BrandLogos.find(icon) != null) "" else icon, fallbackIcon = type.icon, tint = Sky, onChange = { icon = it })

                // Template kartu bank: produk nyata bank terpilih (mis. Mandiri Gold). Hanya rekening yang sudah ada.
                val tplList = BankSkins.variantsOf(BrandLogos.find(icon)?.key)
                if (existing != null && tplList.isNotEmpty()) {
                    Text(tr("Template kartu"), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tplList.forEachIndexed { i, t ->
                            val sel = (cardTpl ?: tplList.first().id) == t.id
                            Column(
                                Modifier.width(96.dp).clip(RoundedCornerShape(10.dp)).pressScale { cardTpl = if (i == 0) null else t.id }
                                    .testTag("card_tpl_${t.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(t.skin.colors))
                                        .border(if (sel) 3.dp else 1.dp, if (sel) Ink else Hairline.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                )
                                Text(t.name, color = if (sel) Ink else Dim, fontSize = 11.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                    }
                }

                // Warna kartu: hanya untuk rekening yang sudah ada (id baru ada setelah disimpan); tersimpan di perangkat ini.
                if (existing != null) {
                    Text(tr("Warna kartu"), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Hairline.copy(alpha = 0.12f))
                                .border(if (cardColor == null) 3.dp else 0.dp, Ink, CircleShape)
                                .pressScale { cardColor = null }.testTag("card_color_default"),
                            contentAlignment = Alignment.Center
                        ) { Text(tr("Auto"), color = Dim, fontSize = 11.sp) }
                        AccountCards.PALETTE.forEach { c ->
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                                    .border(if (cardColor == c) 3.dp else 0.dp, Ink, CircleShape)
                                    .pressScale { cardColor = c }
                            )
                        }
                        val custom = cardColor?.let { it !in AccountCards.PALETTE } == true
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .background(if (custom) Color(cardColor!!) else Hairline.copy(alpha = 0.12f))
                                .border(if (custom || mixing) 3.dp else 0.dp, Ink, CircleShape)
                                .pressScale { mixing = !mixing; if (mixing && cardColor == null) cardColor = hsvColor(hue, sat, bri) }
                                .testTag("card_color_mix"),
                            contentAlignment = Alignment.Center
                        ) { if (!custom) Text("+", color = Dim, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    }
                    if (mixing) {
                        fun mix(h: Float = hue, s: Float = sat, b: Float = bri) { hue = h; sat = s; bri = b; cardColor = hsvColor(h, s, b) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(Color(hsvColor(hue, sat, bri))).border(1.dp, Hairline.copy(alpha = 0.4f), CircleShape).testTag("mix_preview"))
                            Text(tr("Racik warna sendiri"), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        fun stops(f: (Float) -> Long) = (0..12).map { Color(f(it / 12f)) }
                        GradientSlider(hue, 0f..360f, stops { hsvColor(it * 360f, sat, bri) }, "mix_hue") { mix(h = it) }
                        GradientSlider(sat, 0f..1f, stops { hsvColor(hue, it, bri) }, "mix_sat") { mix(s = it) }
                        GradientSlider(bri, 0.2f..1f, stops { hsvColor(hue, sat, 0.2f + it * 0.8f) }, "mix_bri") { mix(b = it) }
                    }
                }

                OutlinedTextField(
                    colors = appFieldColors(),
                    shape = AppFieldShape,
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Nama rekening")) },
                    placeholder = { Text(tr("Contoh: BCA, Mandiri, GoPay, Tunai")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isCard) {
                    OutlinedTextField(
                        colors = appFieldColors(), shape = AppFieldShape, value = limitText,
                        onValueChange = { limitText = it.filter(Char::isDigit).take(12) },
                        label = { Text(tr("Limit kartu (Rp)")) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("card_limit"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = { Text(limit.idr()) }
                    )
                    OutlinedTextField(
                        colors = appFieldColors(), shape = AppFieldShape, value = used,
                        onValueChange = { used = it.filter(Char::isDigit).take(12) },
                        label = { Text(tr("Terpakai saat ini (Rp)")) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("card_used"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = { Text(tr("Utang kartu sekarang. Belanja berikutnya menambah, pembayaran menguranginya.")) }
                    )
                    OutlinedTextField(
                        colors = appFieldColors(), shape = AppFieldShape, value = dueText,
                        onValueChange = { dueText = it.filter(Char::isDigit).take(2) },
                        label = { Text(tr("Tanggal jatuh tempo (1-31)")) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("card_due"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else OutlinedTextField(
                    colors = appFieldColors(),
                    shape = AppFieldShape,
                    value = initial,
                    onValueChange = { initial = it.filter(Char::isDigit).take(12) },
                    label = { Text(tr("Saldo awal (Rp)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text(init.idr()) }
                )
                if (err != null && name.isNotEmpty()) Text(err, color = appExpenseColor(), fontSize = 12.sp)
                if (existing != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onArchiveToggle, Modifier.weight(1f)) { Text(if (existing.isArchived) tr("Aktifkan") else tr("Arsipkan")) }
                        OutlinedButton({ confirmDelete = true }, Modifier.weight(1f).testTag("btn_delete_account")) { Text(tr("Hapus"), color = appExpenseColor()) }
                    }
                }
            }
        },
        confirmButton = { TextButton({ existing?.let { AppPrefs.setCardColor(it.id, cardColor); AppPrefs.setCardTemplate(it.id, cardTpl?.takeIf { t -> BankSkins.variantsOf(BrandLogos.find(icon)?.key).any { v -> v.id == t } }) }; onSave(name, init, selectedType, icon, if (isCard) CreditInput(limit, dueDay) else null) }, enabled = err == null) { Text(tr("Simpan"), color = if (err == null) appTextPrimary() else Dim, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Batal"), color = appTextDim(), fontWeight = FontWeight.SemiBold) } }
    )
    if (confirmDelete && existing != null) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        containerColor = DialogSurface,
        title = { DialogTitle(tr("Hapus \"{0}\"?", existing.name)) },
        text = { Text(tr("Rekening dihapus dari HP ini dan dari akun Anda. Tindakan ini tidak bisa dibatalkan."), color = Dim, fontSize = 13.sp) },
        confirmButton = { TextButton({ confirmDelete = false; onDelete() }, modifier = Modifier.testTag("btn_confirm_delete_account")) { Text(tr("Ya, hapus"), color = appExpenseColor(), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text(tr("Batal"), color = Dim) } }
    )
}

// ---------------------------------------------------------------- Kategori

/**
 * Menu tekan lama pada kategori: Hapus (bila tidak terpakai) atau Arsipkan/Aktifkan.
 * Kategori yang sudah dipakai transaksi/pengingat tidak bisa dihapus agar riwayat tetap utuh — cukup diarsipkan
 * (hilang dari pilihan, riwayat tetap terbaca).
 */
@Composable
fun CategoryLongPressDialog(
    category: Category,
    vm: MainViewModel,
    onDismiss: () -> Unit,
    onDeleted: (String) -> Unit = {}
) {
    var usage by remember(category.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(category.id) { usage = runCatching { vm.categoryUsage(category.id) }.getOrDefault(0 to 0) }
    var confirm by remember { mutableStateOf(false) }
    var pickingIcon by remember { mutableStateOf(false) }
    val u = usage
    val unused = u != null && u.first == 0 && u.second == 0
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = { DialogTitle(if (confirm) tr("Hapus \"{0}\"?", category.name) else category.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    u == null -> Text(tr("Memeriksa pemakaian kategori…"), color = Dim, fontSize = 13.sp)
                    confirm -> Text(tr("Kategori dan subkategorinya dihapus dari HP ini dan dari akun Anda. Tindakan ini tidak bisa dibatalkan."), color = Dim, fontSize = 13.sp)
                    unused -> Text(tr("Kategori ini tidak dipakai transaksi atau pengingat, jadi bisa dihapus."), color = Dim, fontSize = 13.sp)
                    else -> Text(
                        tr("Dipakai {0} transaksi", u.first) + (if (u.second > 0) tr(" dan {0} pengingat", u.second) else "") +
                            tr(", jadi tidak bisa dihapus agar riwayat tetap utuh. Arsipkan saja: kategori hilang dari pilihan, riwayat tetap ada."),
                        color = Dim, fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!confirm) TextButton(onClick = { pickingIcon = true }) { Text(tr("Ganti ikon"), color = Sky) }
                if (!confirm) TextButton(
                    onClick = { vm.setCategoryArchived(category.id, !category.archived); onDismiss() },
                    enabled = u != null
                ) { Text(if (category.archived) tr("Aktifkan") else tr("Arsipkan"), color = Sky) }
                if (unused) TextButton(
                    onClick = {
                        if (!confirm) confirm = true
                        else { vm.deleteCategory(category.id) { onDeleted(category.id) }; onDismiss() }
                    },
                    modifier = Modifier.testTag("btn_delete_category")
                ) { Text(if (confirm) tr("Ya, hapus") else tr("Hapus"), color = appExpenseColor(), fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal"), color = Dim) } }
    )
    if (pickingIcon) {
        CategoryIconPickerSheet(
            selectedIcon = category.icon,
            onSelectIcon = { vm.setCategoryIcon(category.id, it); pickingIcon = false; onDismiss() },
            onDismiss = { pickingIcon = false }
        )
    }
}

@Composable
fun CategoryFoldDownRow(
    category: Category,
    subcategories: List<SubcategoryEntity>,
    onEditCategory: () -> Unit,
    /** (nama, ikon) — ikon kosong = ikon kategori induk. */
    onAddSubcategory: (String, String) -> Unit,
    onDeleteSubcategory: (String) -> Unit,
    /** (id, nama, ikon) — ikon kosong = ikon kategori induk. */
    onEditSubcategory: (String, String, String) -> Unit = { _, _, _ -> },
    onLongPress: () -> Unit = {},
    initiallyExpanded: Boolean = false
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var renaming by remember { mutableStateOf<SubcategoryEntity?>(null) }
    var newSubName by remember { mutableStateOf("") }
    var newSubIcon by remember { mutableStateOf("") }
    var pickingNewIcon by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(if (expanded) 180f else 0f, tween(260), label = "arrowRot")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Hairline.copy(alpha = 0.06f))
            .border(
                1.dp,
                if (expanded) category.color.copy(alpha = 0.5f) else Hairline.copy(alpha = 0.08f),
                RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
    ) {
        // Header Row (Clickable to fold down)
        val haptic = LocalHapticFeedback.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { expanded = !expanded },
                    onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLongPress() }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(category.color.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                if (category.icon.isNotBlank()) {
                    AppIcon(category.icon, tint = category.color, size = 22.dp)
                } else {
                    Text(category.name.take(1), color = category.color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(category.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    if (category.archived) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Hairline.copy(alpha = 0.1f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(tr("Arsip"), color = Dim, fontSize = 11.sp)
                        }
                    }
                }
                Text(
                    text = tr("{0} subkategori • Ketuk untuk {1}", subcategories.size, if (expanded) "menutup" else "membuka"),
                    color = Dim,
                    fontSize = 11.sp
                )
            }

            IconButton(
                onClick = onEditCategory,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = tr("Ubah Kategori"), tint = Sky, modifier = Modifier.size(16.dp))
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) tr("Tutup") else tr("Buka"),
                tint = if (expanded) category.color else Dim,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(arrowRotation)
            )
        }

        // Fold Down Body (Effect Fold Down)
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(280)) + fadeIn(animationSpec = tween(200)),
            exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(150))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Divider(color = Hairline.copy(alpha = 0.1f))

                Text(
                    text = tr("Subkategori di dalam {0}:", category.name),
                    color = Dim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                if (subcategories.isEmpty()) {
                    Text(
                        text = tr("Belum ada subkategori kustom. Buat subkategori di bawah."),
                        color = Dim.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                } else {
                    subcategories.chunked(2).forEach { rowSubs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSubs.forEach { sub ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = category.color.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, category.color.copy(alpha = 0.35f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        AppIcon(
                                            sub.icon.ifBlank { category.icon.ifBlank { "🏷️" } },
                                            tint = category.color.copy(alpha = if (sub.icon.isBlank()) 0.55f else 1f),
                                            size = 14.dp,
                                            modifier = Modifier.clickable { renaming = sub }
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = sub.name,
                                            color = Ink,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f).clickable { renaming = sub }
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = tr("Ubah {0}", sub.name),
                                            tint = Sky,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { renaming = sub }
                                                .padding(2.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = tr("Hapus"),
                                            tint = Coral.copy(alpha = 0.8f),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onDeleteSubcategory(sub.id) }
                                                .padding(2.dp)
                                        )
                                    }
                                }
                            }
                            if (rowSubs.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Inline Add Subcategory
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Ikon subkategori baru (kosong = ikon kategori induk)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(category.color.copy(alpha = 0.16f))
                            .border(1.dp, category.color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable { pickingNewIcon = true }
                            .testTag("btn_pick_sub_icon_${category.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon(
                            newSubIcon.ifBlank { category.icon.ifBlank { "🏷️" } },
                            tint = category.color.copy(alpha = if (newSubIcon.isBlank()) 0.55f else 1f),
                            size = 20.dp,
                            contentDescription = tr("Pilih ikon subkategori")
                        )
                    }
                    OutlinedTextField(
                        colors = appFieldColors(),
                        value = newSubName,
                        onValueChange = { newSubName = it },
                        placeholder = { Text(tr("Nama subkategori baru..."), fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = AppFieldShape
                    )
                    Button(
                        onClick = {
                            if (newSubName.isNotBlank()) {
                                onAddSubcategory(newSubName.trim(), newSubIcon)
                                newSubName = ""
                                newSubIcon = ""
                            }
                        },
                        enabled = newSubName.isNotBlank(),
                        shape = AppButtonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = category.color)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Tambah"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    if (pickingNewIcon) {
        CategoryIconPickerSheet(
            selectedIcon = newSubIcon.ifBlank { category.icon },
            onSelectIcon = { newSubIcon = it; pickingNewIcon = false },
            onDismiss = { pickingNewIcon = false }
        )
    }
    renaming?.let { sub ->
        SubcategoryEditDialog(
            sub = sub,
            category = category,
            onDismiss = { renaming = null },
            onSave = { name, icon -> onEditSubcategory(sub.id, name, icon); renaming = null }
        )
    }
}

/** Dialog ubah subkategori: nama + ikon (kosong = ikon kategori induk). */
@Composable
private fun SubcategoryEditDialog(
    sub: SubcategoryEntity,
    category: Category,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(sub.id) { mutableStateOf(sub.name) }
    var icon by remember(sub.id) { mutableStateOf(sub.icon) }
    var pickingIcon by remember { mutableStateOf(false) }
    val shownIcon = icon.ifBlank { category.icon.ifBlank { "🏷️" } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = { DialogTitle(tr("Ubah subkategori")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Pratinjau
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = category.color.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, category.color.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(category.color.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) { AppIcon(shownIcon, tint = category.color, size = 21.dp) }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(name.ifBlank { tr("Nama subkategori") }, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(tr("di dalam {0}", category.name), color = Dim, fontSize = 11.sp)
                        }
                    }
                }
                OutlinedTextField(
                    colors = appFieldColors(),
                    value = name,
                    onValueChange = { name = it.take(60) },
                    singleLine = true,
                    label = { Text(tr("Nama subkategori")) },
                    shape = AppFieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("Ikon"), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (icon.isNotBlank()) {
                            TextButton(onClick = { icon = "" }) { Text(tr("Pakai ikon kategori"), fontSize = 11.sp, color = Dim) }
                        }
                        OutlinedButton(
                            onClick = { pickingIcon = true },
                            shape = AppButtonShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            AppIcon(shownIcon, tint = Sky, size = 18.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Pilih"), fontSize = 12.sp, color = Sky)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), icon) }, enabled = name.isNotBlank()) {
                Text(tr("Simpan"), color = Sky, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal"), color = Dim) } }
    )
    if (pickingIcon) {
        CategoryIconPickerSheet(
            selectedIcon = shownIcon,
            onSelectIcon = { icon = it; pickingIcon = false },
            onDismiss = { pickingIcon = false }
        )
    }
}

@Composable
fun ManageCategoriesSheet(vm: MainViewModel, onClose: () -> Unit) {
    var income by remember { mutableStateOf(false) }
    var longPressed by remember { mutableStateOf<Category?>(null) }
    var editing by remember { mutableStateOf<Category?>(null) }
    var adding by remember { mutableStateOf(false) }
    val all = CategoryRegistry.all
    val list = all.filter { it.income == income }
    val sameTypeNames = list.map { it.name }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tr("Kategori & Subkategori"), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(tr("Tutup"), color = Dim, fontSize = 13.sp, modifier = Modifier.clickable { onClose() })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!income, { income = false }, label = { Text(tr("Pengeluaran")) }, colors = appFilterChipColors(), border = appFilterChipBorder(!income))
            FilterChip(income, { income = true }, label = { Text(tr("Pemasukan")) }, colors = appFilterChipColors(), border = appFilterChipBorder(income))
        }
        Text(tr("Ketuk kategori untuk melihat atau menambah subkategori beserta ikonnya. Ketuk subkategori untuk mengubah nama & ikon. Tekan lama kategori untuk mengganti ikon, menghapus, atau mengarsipkan."), color = Dim, fontSize = 12.sp)

        val allSubs by vm.subcategories.collectAsState()

        list.forEach { c ->
            val subs = allSubs.filter { it.parentCategoryId == c.id }
            CategoryFoldDownRow(
                category = c,
                subcategories = subs,
                onEditCategory = { editing = c },
                onAddSubcategory = { subName, subIcon -> vm.addSubcategory(c.id, subName, subIcon) },
                onDeleteSubcategory = { subId -> vm.deleteSubcategory(subId) },
                onEditSubcategory = { subId, newName, newIcon -> vm.updateSubcategory(subId, newName, newIcon) },
                onLongPress = { longPressed = c }
            )
        }
        Button({ adding = true }, Modifier.fillMaxWidth().height(48.dp)) { Text(tr("+ Tambah Kategori Baru")) }
    }

    longPressed?.let { c -> CategoryLongPressDialog(category = c, vm = vm, onDismiss = { longPressed = null }) }

    if (adding) CategoryDialog(
        existing = null, otherNames = sameTypeNames,
        onDismiss = { adding = false },
        onSave = { name, color, icon -> vm.addCategory(name, income, color, icon); adding = false },
        onArchiveToggle = {}, onDelete = {}
    )
    editing?.let { c ->
        CategoryDialog(
            existing = c, otherNames = sameTypeNames.filter { !it.equals(c.name, true) },
            onDismiss = { editing = null },
            onSave = { name, color, icon -> vm.updateCategory(c.id, name, color, icon); editing = null },
            onArchiveToggle = { vm.setCategoryArchived(c.id, !c.archived); editing = null },
            onDelete = { vm.deleteCategory(c.id); editing = null }
        )
    }
}

@Composable
private fun CategoryDialog(
    existing: Category?,
    otherNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, Long, String) -> Unit,
    onArchiveToggle: () -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: "🏷️") }
    val palette = EXTENDED_CATEGORY_PALETTE
    var picked by remember {
        mutableStateOf(
            palette.indexOfFirst { Color(it) == existing?.color }.takeIf { it >= 0 } ?: 0
        )
    }
    var showIconPicker by remember { mutableStateOf(false) }

    val nameCheck = Ledger.checkName(tr("Nama kategori"), name, otherNames)
    val err = (nameCheck as? Check.Error)?.message
    val selectedColor = Color(palette[picked])

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = {
            Text(if (existing == null) tr("Kategori Baru") else tr("Ubah Kategori"), color = Ink, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Preview Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = selectedColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.5.dp, selectedColor.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(selectedColor.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (icon.isNotBlank()) AppIcon(icon, tint = selectedColor, size = 24.dp) else Text(name.take(1), fontSize = 22.sp, color = selectedColor, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name.ifBlank { tr("Nama Kategori") },
                                color = Ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = tr("Pratinjau Tampilan Kategori"),
                                color = Dim,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Name Input
                OutlinedTextField(
                    colors = appFieldColors(),
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Nama kategori")) },
                    placeholder = { Text(tr("Contoh: Kopi & Cafe, Asuransi, dll")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppFieldShape
                )
                if (err != null && name.isNotEmpty()) {
                    Text(err, color = appExpenseColor(), fontSize = 12.sp)
                }

                // Icon / Logo Selection Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("Logo & Ikon Kategori"), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(
                        onClick = { showIconPicker = true },
                        shape = AppButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        AppIcon(icon, tint = Sky, size = 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Pilih Ikon"), fontSize = 12.sp, color = Sky)
                    }
                }

                // Color Palette Picker
                Text(tr("Pilihan Warna Kategori"), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    palette.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    if (picked == i) 3.dp else 0.dp,
                                    Ink,
                                    CircleShape
                                )
                                .pressScale { picked = i }
                        )
                    }
                }

                if (existing != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onArchiveToggle, Modifier.weight(1f)) {
                            Text(if (existing.archived) tr("Aktifkan") else tr("Arsipkan"))
                        }
                        OutlinedButton(onDelete, Modifier.weight(1f)) {
                            Text(tr("Hapus"), color = appExpenseColor())
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, palette[picked], icon) },
                enabled = err == null && name.isNotBlank()
            ) {
                Text(tr("Simpan"), fontWeight = FontWeight.Bold, color = Sky)
            }
        },
        dismissButton = {
            TextButton(onDismiss) { Text(tr("Batal"), color = Dim) }
        }
    )

    if (showIconPicker) {
        CategoryIconPickerSheet(
            selectedIcon = icon,
            onSelectIcon = { selected ->
                icon = selected
                showIconPicker = false
            },
            onDismiss = { showIconPicker = false }
        )
    }
}
