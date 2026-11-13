package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CycleDay
import com.example.data.model.CycleForecast
import com.example.data.model.CycleMath
import com.example.data.model.CyclePhase
import com.example.data.model.CycleSettings
import com.example.data.model.CycleShare
import com.example.data.model.CycleUiState
import com.example.data.model.Regularity
import com.example.moneymanager.AppChipShape
import com.example.moneymanager.AppFieldShape
import com.example.moneymanager.AppPrimaryButton
import com.example.moneymanager.AppSpace
import com.example.moneymanager.AppTonalButton
import com.example.moneymanager.AppType
import com.example.moneymanager.Coral
import com.example.moneymanager.DialogSurface
import com.example.moneymanager.Dim
import com.example.moneymanager.FormLabel
import com.example.moneymanager.GlassCard
import com.example.moneymanager.I18n
import com.example.moneymanager.ImeFirstBack
import com.example.moneymanager.ImeFirstSheetProperties
import com.example.moneymanager.Ink
import com.example.moneymanager.LocalIsDark
import com.example.moneymanager.SectionTitle
import com.example.moneymanager.Sky
import com.example.moneymanager.appFieldColors
import com.example.moneymanager.appSubtleFill
import com.example.moneymanager.appSwitchColors
import com.example.moneymanager.appTextDim
import com.example.moneymanager.appTextPrimary
import com.example.moneymanager.tr
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** Aksi tab Siklus. Setiap aksi tulis memanggil `done(true)` bila berhasil, `done(false)` bila gagal (isian tidak boleh hilang). */
class CycleActions(
    val onOpen: () -> Unit = {},
    val onLeave: () -> Unit = {},
    val onSaveDay: (CycleDay, done: (Boolean) -> Unit) -> Unit = { _, done -> done(true) },
    val onDeleteDay: (LocalDate, done: (Boolean) -> Unit) -> Unit = { _, done -> done(true) },
    val onSaveSettings: (CycleSettings, done: (Boolean) -> Unit) -> Unit = { _, done -> done(true) },
    val onDeleteAll: (done: (Boolean) -> Unit) -> Unit = { it(true) },
    val onSetPartnerNotify: (Boolean) -> Unit = {},
)

/** Kunci gejala/suasana hati yang disimpan (stabil, tidak tergantung bahasa) dan label tampilannya. */
private val SYMPTOMS = listOf(
    "cramps" to "Kram perut", "headache" to "Sakit kepala", "bloating" to "Kembung", "breast_pain" to "Nyeri payudara",
    "acne" to "Jerawat", "fatigue" to "Lelah", "nausea" to "Mual", "back_pain" to "Nyeri punggung",
    "appetite" to "Nafsu makan naik", "insomnia" to "Susah tidur",
)
private val MOODS = listOf("happy" to "Senang", "neutral" to "Biasa", "sad" to "Sedih", "irritable" to "Mudah marah", "anxious" to "Cemas")
private val FLOWS = listOf(0 to "Tidak ada", 1 to "Ringan", 2 to "Sedang", 3 to "Deras")

private val SYMPTOM_LABEL get() = SYMPTOMS.associate { (k, v) -> k to tr(v) }

private fun phaseLabel(p: CyclePhase) = when (p) {
    CyclePhase.MENSTRUASI -> tr("menstruasi")
    CyclePhase.FOLIKULAR -> tr("folikular")
    CyclePhase.OVULASI -> tr("perkiraan ovulasi")
    CyclePhase.LUTEAL -> tr("luteal")
}

private fun regularityLabel(r: Regularity) = when (r) {
    Regularity.TERATUR -> tr("Teratur")
    Regularity.CUKUP_TERATUR -> tr("Cukup teratur")
    Regularity.TIDAK_TERATUR -> tr("Tidak teratur")
    Regularity.BELUM_CUKUP_DATA -> tr("Belum cukup data")
}

private fun dayMonth(d: LocalDate) = d.format(DateTimeFormatter.ofPattern("d MMMM", I18n.locale))
private fun fullDate(d: LocalDate) = d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", I18n.locale))

private val RoseColor: Color @Composable get() = if (LocalIsDark.current) Color(0xFFFF8FAB) else Color(0xFFC2185B)
private val OnRose: Color @Composable get() = if (LocalIsDark.current) Color(0xFF3A0A1B) else Color.White
private val TealColor: Color @Composable get() = if (LocalIsDark.current) Color(0xFF5EEAD4) else Color(0xFF0F766E)

private const val DISCLAIMER =
    "Perkiraan berdasarkan rata-rata catatan Anda. Bukan alat kontrasepsi dan bukan diagnosis medis. Konsultasikan ke tenaga kesehatan bila siklus tidak teratur atau ada keluhan."

/** Chip dengan area ketuk minimal 48dp; bentuk tampil sama dengan AppChip. */
@Composable
private fun TapChip(text: String, selected: Boolean, tag: String, accent: Color = Sky, onClick: () -> Unit) {
    Box(
        Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics { this.selected = selected }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .clip(AppChipShape)
                .background(if (selected) accent.copy(alpha = 0.18f) else appSubtleFill())
                .border(1.dp, if (selected) accent else Color.Transparent, AppChipShape)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text, color = if (selected) accent else Dim, fontSize = AppType.label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab
// ---------------------------------------------------------------------------------------------

@Composable
fun CycleTab(
    state: CycleUiState,
    actions: CycleActions,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    val onOpen by rememberUpdatedState(actions.onOpen)
    val onLeave by rememberUpdatedState(actions.onLeave)
    LaunchedEffect(Unit) { onOpen() }
    DisposableEffect(Unit) { onDispose { onLeave() } }

    var viewPartner by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var sheetDay by rememberSaveable { mutableStateOf<String?>(null) }
    val partner = state.partnerShare
    val showingPartner = viewPartner && partner != null
    val forecast = remember(state.days, state.settings, today) { CycleMath.forecast(state.days.values, state.settings, today) }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(PaddingValues(start = AppSpace.screen, top = 4.dp, end = AppSpace.screen, bottom = AppSpace.bottomBar))
            .testTag("couple_tab_cycle"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (partner != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TapChip(tr("Saya"), selected = !showingPartner, tag = "cycle_seg_me") { viewPartner = false }
                TapChip(tr("Pasangan"), selected = showingPartner, tag = "cycle_seg_partner") { viewPartner = true }
            }
        }

        if (showingPartner && partner != null) {
            PartnerSummary(partner, today)
        } else when {
            state.loadFailed -> GlassCard(Modifier.fillMaxWidth()) {
                Text(tr("Data siklus belum bisa dimuat."), color = Ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                AppTonalButton(tr("Coba lagi"), onClick = actions.onOpen, modifier = Modifier.testTag("cycle_retry"))
            }
            !state.loaded -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = RoseColor) }
            else -> {
                StatusCard(forecast, today, state.days[today], actions)
                CalendarCard(state, forecast, today) { sheetDay = it.toString() }
                InsightsCard(forecast)
                AppTonalButton(
                    tr("Pengaturan siklus"), onClick = { showSettings = true },
                    modifier = Modifier.fillMaxWidth().testTag("cycle_open_settings")
                )
            }
        }
        Text(
            tr(DISCLAIMER), color = Dim, fontSize = AppType.caption, lineHeight = 15.sp,
            modifier = Modifier.testTag("cycle_disclaimer")
        )
    }

    sheetDay?.let { iso ->
        val day = remember(iso) { LocalDate.parse(iso) }
        DaySheet(day, today, state.days[day], forecast, actions, onDismiss = { sheetDay = null })
    }
    if (showSettings) SettingsSheet(state.settings, actions, state.partnerShare != null, state.partnerNotify, onDismiss = { showSettings = false })
}

// ---------------------------------------------------------------------------------------------
// Kartu status & ringkasan pasangan
// ---------------------------------------------------------------------------------------------

@Composable
private fun StatusCard(f: CycleForecast, today: LocalDate, todayEntry: CycleDay?, actions: CycleActions) {
    val inPeriodToday = (todayEntry?.flow ?: 0) > 0
    GlassCard(Modifier.fillMaxWidth().testTag("cycle_status_card")) {
        val phase = CycleMath.statusPhase(f, today)
        val day = CycleMath.cycleDay(f, today)
        if (phase == null || day == null) {
            Text(tr("Belum ada catatan haid"), color = Ink, fontSize = AppType.sectionTitle, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                tr("Ketuk tombol di bawah saat haid dimulai, atau ketuk tanggal di kalender untuk mencatat hari-hari sebelumnya. Perkiraan muncul setelah ada catatan."),
                color = Dim, fontSize = AppType.label, lineHeight = 17.sp
            )
        } else {
            Text(
                tr("Hari ke-{0} siklus · Fase {1}", day, phaseLabel(phase)),
                color = Ink, fontSize = AppType.sectionTitle, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("cycle_status_title")
            )
            Spacer(Modifier.height(4.dp))
            val until = CycleMath.daysUntilNext(f, today)!!
            val next = dayMonth(f.nextStart!!)
            Text(
                when {
                    until > 0 -> tr("Haid berikutnya diperkirakan {0} ({1} hari lagi)", next, until)
                    until == 0 -> tr("Haid berikutnya diperkirakan hari ini ({0})", next)
                    else -> tr("Haid terlambat {0} hari dari perkiraan ({1})", -until, next)
                },
                color = appTextDim(), fontSize = AppType.body, lineHeight = 19.sp,
                modifier = Modifier.testTag("cycle_status_next")
            )
        }
        Spacer(Modifier.height(12.dp))
        AppPrimaryButton(
            text = if (inPeriodToday) tr("Haid selesai hari ini") else tr("Haid mulai hari ini"),
            onClick = {
                val e = todayEntry ?: CycleDay(today)
                actions.onSaveDay(if (inPeriodToday) e.copy(flow = 0) else e.copy(flow = 2)) {}
            },
            containerColor = RoseColor, contentColor = OnRose,
            modifier = Modifier.fillMaxWidth().testTag("cycle_btn_toggle")
        )
    }
}

@Composable
private fun PartnerSummary(s: CycleShare, today: LocalDate) {
    GlassCard(Modifier.fillMaxWidth().testTag("cycle_partner_card")) {
        Text(
            tr("Pasangan sedang di fase {0}", phaseLabel(s.phase)),
            color = Ink, fontSize = AppType.sectionTitle, fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Text(tr("Hari ke-{0} siklus", s.cycleDay), color = appTextDim(), fontSize = AppType.body)
        val until = java.time.temporal.ChronoUnit.DAYS.between(today, s.nextPeriodStart).toInt()
        Text(
            when {
                until > 0 -> tr("Haid berikutnya diperkirakan {0} ({1} hari lagi)", dayMonth(s.nextPeriodStart), until)
                until == 0 -> tr("Haid berikutnya diperkirakan hari ini ({0})", dayMonth(s.nextPeriodStart))
                else -> tr("Haid terlambat {0} hari dari perkiraan ({1})", -until, dayMonth(s.nextPeriodStart))
            },
            color = appTextDim(), fontSize = AppType.body, lineHeight = 19.sp
        )
        runCatching { java.time.Instant.parse(s.updatedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }.getOrNull()
            ?.takeIf { it != today }?.let {
                Text(tr("Diperbarui {0}", dayMonth(it)), color = Dim, fontSize = AppType.caption, modifier = Modifier.padding(top = 2.dp))
            }
        Spacer(Modifier.height(10.dp))
        Text(
            tr("Hanya ringkasan ini yang dibagikan. Catatan harian, gejala, dan suasana hati pasangan tetap pribadi."),
            color = Dim, fontSize = AppType.label, lineHeight = 17.sp
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Kalender
// ---------------------------------------------------------------------------------------------

@Composable
private fun CalendarCard(state: CycleUiState, f: CycleForecast, today: LocalDate, onDayClick: (LocalDate) -> Unit) {
    var monthStr by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = remember(monthStr) { YearMonth.parse(monthStr) }
    val minMonth = YearMonth.from(today).minusMonths(12)
    val maxMonth = maxOf(YearMonth.from(today).plusMonths(1), YearMonth.from(f.predicted.lastOrNull()?.periodEnd ?: today))
    GlassCard(Modifier.fillMaxWidth().testTag("cycle_calendar")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { monthStr = month.minusMonths(1).toString() }, enabled = month > minMonth, modifier = Modifier.testTag("cycle_prev_month")) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, tr("Bulan sebelumnya"), tint = Ink)
            }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", I18n.locale)),
                color = Ink, fontSize = AppType.sectionTitle, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).testTag("cycle_month_title")
            )
            IconButton(onClick = { monthStr = month.plusMonths(1).toString() }, enabled = month < maxMonth, modifier = Modifier.testTag("cycle_next_month")) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, tr("Bulan berikutnya"), tint = Ink)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { dow ->
                Text(
                    dow.getDisplayName(TextStyle.SHORT, I18n.locale), color = Dim, fontSize = AppType.caption, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                )
            }
        }
        val lead = month.atDay(1).dayOfWeek.value - 1 // Senin = 0
        val cells = lead + month.lengthOfMonth()
        for (row in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val n = row * 7 + col - lead + 1
                    if (n < 1 || n > month.lengthOfMonth()) Spacer(Modifier.weight(1f).height(48.dp))
                    else {
                        val d = month.atDay(n)
                        DayCell(d, today, state.days[d], f, Modifier.weight(1f), onClick = { onDayClick(d) })
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Legend()
    }
}

@Composable
private fun DayCell(d: LocalDate, today: LocalDate, entry: CycleDay?, f: CycleForecast, modifier: Modifier, onClick: () -> Unit) {
    val loggedRun = CycleMath.isInLoggedPeriod(f, d)
    val predicted = !loggedRun && CycleMath.isPredictedPeriod(f, d)
    val fertile = CycleMath.isFertile(f, d)
    val ovulation = CycleMath.isOvulation(f, d)
    val hasEntry = entry != null && (entry.symptoms.isNotEmpty() || !entry.mood.isNullOrEmpty() || !entry.note.isNullOrBlank())
    val isToday = d == today
    val rose = RoseColor; val teal = TealColor; val sky = Sky
    val density = LocalDensity.current
    val desc = buildString {
        append(dayMonth(d))
        if (loggedRun) append(", ").append(tr("haid"))
        if (predicted) append(", ").append(tr("perkiraan haid"))
        if (fertile) append(", ").append(tr("perkiraan masa subur"))
        if (ovulation) append(", ").append(tr("perkiraan ovulasi"))
        if (hasEntry) append(", ").append(tr("ada catatan"))
        if (isToday) append(", ").append(tr("hari ini"))
    }
    Box(
        modifier
            .height(48.dp)
            .semantics(mergeDescendants = true) { contentDescription = desc; role = Role.Button }
            .clickable(onClick = onClick)
            .testTag("cycle_day_$d")
            .drawBehind {
                val c = center
                val r = with(density) { 18.dp.toPx() }
                if (fertile) drawRoundRect(teal.copy(alpha = 0.20f), Offset(2.dp.toPx(), 4.dp.toPx()), Size(size.width - 4.dp.toPx(), size.height - 8.dp.toPx()), CornerRadius(12.dp.toPx()))
                if (loggedRun) drawCircle(rose, r, c)
                if (predicted) drawCircle(rose, r, c, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
                if (isToday) drawCircle(sky, r + 3.dp.toPx(), c, style = Stroke(1.5.dp.toPx()))
                if (ovulation) {
                    val oc = Offset(size.width - 9.dp.toPx(), 9.dp.toPx())
                    drawCircle(teal, 4.dp.toPx(), oc)
                    drawCircle(Color.White.copy(alpha = 0.9f), 1.5.dp.toPx(), oc)
                }
                if (hasEntry) drawCircle(if (loggedRun) Color.White else sky, 2.5.dp.toPx(), Offset(c.x, size.height - 4.dp.toPx()))
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            d.dayOfMonth.toString(),
            color = if (loggedRun) OnRose else appTextPrimary(),
            fontSize = 14.sp, fontWeight = if (isToday || loggedRun) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("cycle_legend")) {
        val rose = RoseColor; val teal = TealColor; val sky = Sky
        LegendItem(tr("Haid tercatat")) { Box(Modifier.size(14.dp).clip(CircleShape).background(rose)) }
        LegendItem(tr("Perkiraan haid")) {
            Box(Modifier.size(14.dp).drawBehind {
                drawCircle(rose, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))))
            })
        }
        LegendItem(tr("Perkiraan masa subur")) { Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(teal.copy(alpha = 0.30f))) }
        LegendItem(tr("Perkiraan ovulasi")) { Box(Modifier.size(9.dp).clip(CircleShape).background(teal)) }
        LegendItem(tr("Ada catatan")) { Box(Modifier.size(6.dp).clip(CircleShape).background(sky)) }
    }
}

@Composable
private fun LegendItem(label: String, marker: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) { marker() }
        Spacer(Modifier.width(5.dp))
        Text(label, color = Dim, fontSize = AppType.caption)
    }
}

// ---------------------------------------------------------------------------------------------
// Wawasan
// ---------------------------------------------------------------------------------------------

@Composable
private fun InsightsCard(f: CycleForecast) {
    GlassCard(Modifier.fillMaxWidth().testTag("cycle_insights")) {
        SectionTitle(tr("Wawasan"))
        Spacer(Modifier.height(8.dp))
        InsightRow(
            tr("Rata-rata siklus"),
            if (f.usesDefaultCycle) tr("{0} hari (dari pengaturan)", f.avgCycle) else tr("{0} hari", f.avgCycle)
        )
        InsightRow(
            tr("Rata-rata lama haid"),
            if (f.usesDefaultPeriod) tr("{0} hari (dari pengaturan)", f.avgPeriod) else tr("{0} hari", f.avgPeriod)
        )
        InsightRow(tr("Keteraturan"), regularityLabel(f.regularity), tag = "cycle_regularity")
        val bars = f.cycleLengths.takeLast(6)
        if (bars.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(tr("Panjang siklus terakhir (hari)"), color = Dim, fontSize = AppType.caption, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            val max = (bars.max()).coerceAtLeast(1)
            val rose = RoseColor
            Row(
                Modifier.fillMaxWidth().height(96.dp)
                    .semantics(mergeDescendants = true) { contentDescription = tr("Panjang siklus terakhir: {0} hari", bars.joinToString(", ")) }
                    .testTag("cycle_bars"),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { v ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text(v.toString(), color = appTextPrimary(), fontSize = AppType.caption, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Box(Modifier.fillMaxWidth().height((70.dp * v / max).coerceAtLeast(6.dp)).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(rose))
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightRow(label: String, value: String, tag: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Dim, fontSize = AppType.body, modifier = Modifier.weight(1f))
        Text(value, color = Ink, fontSize = AppType.body, fontWeight = FontWeight.SemiBold, modifier = if (tag != null) Modifier.testTag(tag) else Modifier)
    }
}

// ---------------------------------------------------------------------------------------------
// Lembar hari
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DaySheet(
    day: LocalDate, today: LocalDate, entry: CycleDay?, f: CycleForecast, actions: CycleActions, onDismiss: () -> Unit
) {
    val future = day.isAfter(today)
    var flow by rememberSaveable(day) { mutableIntStateOf(entry?.flow ?: 0) }
    var symptoms by rememberSaveable(day) { mutableStateOf(entry?.symptoms.orEmpty().joinToString("|")) }
    var mood by rememberSaveable(day) { mutableStateOf(entry?.mood.orEmpty()) }
    var note by rememberSaveable(day) { mutableStateOf(entry?.note.orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    val chosen = symptoms.split("|").filter { it.isNotEmpty() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ImeFirstSheetProperties,
        containerColor = DialogSurface
    ) {
        ImeFirstBack(onDismiss)
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding()
                .testTag("cycle_day_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(fullDate(day), color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            val tags = listOfNotNull(
                tr("Haid tercatat").takeIf { CycleMath.isInLoggedPeriod(f, day) || (entry?.flow ?: 0) > 0 },
                tr("Perkiraan haid").takeIf { !CycleMath.isInLoggedPeriod(f, day) && CycleMath.isPredictedPeriod(f, day) },
                tr("Perkiraan masa subur").takeIf { CycleMath.isFertile(f, day) },
                tr("Perkiraan ovulasi").takeIf { CycleMath.isOvulation(f, day) },
            )
            if (tags.isNotEmpty()) Text(tags.joinToString(" · "), color = RoseColor, fontSize = AppType.label, fontWeight = FontWeight.SemiBold)
            if (future) {
                Text(tr("Hari yang belum tiba tidak bisa dicatat. Anda bisa mencatatnya setelah harinya tiba."), color = Dim, fontSize = AppType.body)
                AppTonalButton(tr("Tutup"), onClick = onDismiss, modifier = Modifier.fillMaxWidth().testTag("cycle_day_close"))
                return@Column
            }
            FormLabel(tr("Aliran"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FLOWS.forEach { (v, label) -> TapChip(tr(label), flow == v, "cycle_flow_$v", RoseColor) { flow = v } }
            }
            FormLabel(tr("Gejala"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SYMPTOMS.forEach { (k, label) ->
                    TapChip(tr(label), k in chosen, "cycle_sym_$k") {
                        symptoms = (if (k in chosen) chosen - k else chosen + k).take(CycleMath.MAX_SYMPTOMS).joinToString("|")
                    }
                }
            }
            FormLabel(tr("Suasana hati"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MOODS.forEach { (k, label) -> TapChip(tr(label), mood == k, "cycle_mood_$k") { mood = if (mood == k) "" else k } }
            }
            OutlinedTextField(
                value = note, onValueChange = { note = it.take(CycleMath.MAX_NOTE) },
                label = { Text(tr("Catatan")) },
                supportingText = { Text("${note.length}/${CycleMath.MAX_NOTE}", color = Dim) },
                minLines = 2, maxLines = 4, colors = appFieldColors(), shape = AppFieldShape,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().testTag("cycle_note")
            )
            AppPrimaryButton(
                text = tr("Simpan"), loading = busy,
                onClick = {
                    busy = true
                    actions.onSaveDay(
                        CycleDay(day, flow, chosen.filter { k -> SYMPTOMS.any { it.first == k } }, mood.ifEmpty { null }, note.trim().ifEmpty { null })
                    ) { ok -> busy = false; if (ok) onDismiss() }
                },
                modifier = Modifier.fillMaxWidth().testTag("cycle_btn_save_day")
            )
            if (entry != null) {
                TextButton(
                    onClick = { busy = true; actions.onDeleteDay(day) { ok -> busy = false; if (ok) onDismiss() } },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("cycle_btn_delete_day")
                ) { Text(tr("Hapus catatan hari ini"), color = Coral, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Lembar pengaturan
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(
    settings: CycleSettings, actions: CycleActions, partnerSharing: Boolean, partnerNotify: Boolean, onDismiss: () -> Unit
) {
    var cycle by rememberSaveable { mutableIntStateOf(settings.cycleLength.coerceIn(21, 45)) }
    var period by rememberSaveable { mutableIntStateOf(settings.periodLength.coerceIn(2, 10)) }
    var share by rememberSaveable { mutableStateOf(settings.shareWithPartner) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ImeFirstSheetProperties,
        containerColor = DialogSurface
    ) {
        ImeFirstBack(onDismiss)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding()
                .testTag("cycle_settings_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(tr("Pengaturan siklus"), color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                tr("Dipakai sebagai perkiraan awal sampai ada cukup catatan."),
                color = Dim, fontSize = AppType.label
            )
            Stepper(tr("Panjang siklus"), cycle, 21, 45, "cycle_len") { cycle = it }
            Stepper(tr("Lama haid"), period, 2, 10, "period_len") { period = it }

            Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Bagikan ringkasan ke pasangan"), color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Switch(
                    checked = share, onCheckedChange = { share = it }, colors = appSwitchColors(),
                    modifier = Modifier.testTag("cycle_share_switch")
                )
            }
            Text(
                tr("Bila dinyalakan, pasangan hanya melihat ringkasan: fase, hari ke berapa, dan perkiraan tanggal haid berikutnya. Catatan harian, gejala, suasana hati, dan catatan Anda tetap pribadi dan tidak pernah terlihat oleh pasangan. Ringkasan dihapus saat Anda mematikan berbagi.") + " " +
                    tr("Bila pasangan menyalakannya, pasangan bisa mendapat pengingat di perangkatnya berdasarkan ringkasan ini."),
                color = Dim, fontSize = AppType.label, lineHeight = 17.sp
            )
            Text(tr(DISCLAIMER), color = Dim, fontSize = AppType.caption, lineHeight = 15.sp, modifier = Modifier.testTag("cycle_settings_disclaimer"))
            if (partnerSharing) PartnerNotifySection(partnerNotify, actions.onSetPartnerNotify)
            AppPrimaryButton(
                text = tr("Simpan"), loading = busy,
                onClick = {
                    busy = true
                    actions.onSaveSettings(CycleSettings(cycle, period, share)) { ok -> busy = false; if (ok) onDismiss() }
                },
                modifier = Modifier.fillMaxWidth().testTag("cycle_btn_save_settings")
            )
            if (!confirmDelete) {
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("cycle_btn_delete_all")
                ) { Text(tr("Hapus semua data siklus"), color = Coral, fontWeight = FontWeight.Bold) }
            } else {
                Text(
                    tr("Semua catatan siklus Anda akan dihapus permanen, pengaturan dikembalikan, dan ringkasan untuk pasangan dihapus. Ini tidak bisa dibatalkan."),
                    color = Coral, fontSize = AppType.label, lineHeight = 17.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTonalButton(tr("Batal"), onClick = { confirmDelete = false }, modifier = Modifier.weight(1f).testTag("cycle_btn_delete_all_cancel"))
                    AppTonalButton(
                        tr("Ya, hapus semua"), accent = Coral, modifier = Modifier.weight(1f).testTag("cycle_btn_delete_all_confirm"),
                        onClick = { if (!busy) { busy = true; actions.onDeleteAll { ok -> busy = false; if (ok) onDismiss() else confirmDelete = false } } }
                    )
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, min: Int, max: Int, tag: String, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        StepButton("−", tr("Kurangi {0}", label), value > min, "${tag}_minus") { onChange(value - 1) }
        Text(
            tr("{0} hari", value), color = Ink, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.width(72.dp).testTag("${tag}_value")
        )
        StepButton("+", tr("Tambah {0}", label), value < max, "${tag}_plus") { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(sign: String, desc: String, enabled: Boolean, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = desc }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(appSubtleFill()), contentAlignment = Alignment.Center) {
            Text(sign, color = if (enabled) Sky else Dim.copy(alpha = 0.4f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Pengingat dari pasangan: pilihan lokal perangkat ini; minta izin notifikasi (Android 13+) saat dinyalakan. */
@Composable
private fun PartnerNotifySection(enabled: Boolean, onSet: (Boolean) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var denied by remember { mutableStateOf(false) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) { denied = false; onSet(true) } else denied = true }
    Spacer(Modifier.height(4.dp))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("cycle_notify_section")) {
        Text(tr("Notifikasi dari pasangan"), color = Ink, fontSize = AppType.sectionTitle, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Ingatkan saya"), color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Switch(
                checked = enabled, colors = appSwitchColors(), modifier = Modifier.testTag("cycle_notify_switch"),
                onCheckedChange = { on ->
                    if (!on) { denied = false; onSet(false) }
                    else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                        androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    else { denied = false; onSet(true) }
                }
            )
        }
        Text(
            tr("Terima pengingat di perangkat ini dari ringkasan yang dibagikan pasangan: 2 hari sebelum perkiraan haid, pada hari perkiraan, dan saat pasangan baru mulai haid. Pengingat dibuat di perangkat ini dan bisa terlambat sampai sekitar 6 jam."),
            color = Dim, fontSize = AppType.label, lineHeight = 17.sp
        )
        if (denied) Text(tr("Izin notifikasi belum diberikan, jadi pengingat tidak aktif. Aktifkan di pengaturan perangkat."), color = Coral, fontSize = AppType.label, lineHeight = 17.sp, modifier = Modifier.testTag("cycle_notify_denied"))
    }
}
