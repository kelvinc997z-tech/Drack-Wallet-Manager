package com.example.moneymanager

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.TextStyle
import java.util.Locale

/**
 * Menu gabungan "Rekening & Kantong".
 * Satu tempat untuk seluruh aset, dengan pemisah di dalamnya:
 * - Rekening: daftar rekening + saldo, rekening diarsipkan, tambah/kelola rekening.
 * - Kantong: tabungan bertarget, setor/tarik, kantong baru (seluruh fungsi layar Kantong lama).
 */
@Composable
fun AssetsScreen(
    s: UiState,
    vm: MainViewModel,
    onMove: (PocketUi, Boolean) -> Unit,
    onNew: () -> Unit,
    onOpenAccountDetail: (AccountEntity, Long) -> Unit,
    onOpenManageAccounts: () -> Unit
) {
    var segment by rememberSaveable { mutableIntStateOf(0) }
    // Kantong yang ikonnya sedang diganti (ketuk ikon di kartu kantong)
    var iconFor by remember { mutableStateOf<PocketUi?>(null) }
    iconFor?.let { pk ->
        CategoryIconPickerSheet(
            selectedIcon = pk.p.displayIcon,
            onSelectIcon = { vm.setPocketIcon(pk.p.id, it); iconFor = null },
            onDismiss = { iconFor = null }
        )
    }
    var showArchived by rememberSaveable { mutableStateOf(false) }
    val month = s.month.month.getDisplayName(TextStyle.FULL, Locale("id", "ID")).replaceFirstChar { it.uppercase() }
    fun sg(v: Long) = (if (v >= 0) "+ " else "- ") + kotlin.math.abs(v).rp()

    LazyColumn(
        Modifier.fillMaxSize().testTag("assets_screen"),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(Modifier.padding(start = 4.dp, top = 4.dp)) {
                Text("Rekening & Kantong", color = appTextPrimary(), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("Semua aset Anda dalam satu tempat", color = appTextDim(), fontSize = 12.sp)
            }
        }

        item { AssetSummaryCard(accountTotal = s.accountTotal, pocketTotal = s.pocketAllTime, wealth = s.wealth) }

        item {
            OkxSegmentedTabs(
                selectedTab = segment,
                onTabSelected = { segment = it },
                tabs = listOf("Rekening (${s.accounts.size})", "Kantong (${s.pockets.size})"),
                modifier = Modifier.testTag("assets_segment_tabs")
            )
        }

        if (segment == 0) {
            // ---------------- REKENING ----------------
            if (s.accounts.isEmpty()) {
                item { AssetEmptyState("🏦", "Belum ada rekening aktif", "Tambahkan rekening bank, e-wallet, atau tunai.") }
            }
            items(s.accounts, key = { "acc_${it.first.id}" }) { (acc, bal) ->
                OkxTokenAssetRow(
                    account = acc,
                    balance = bal,
                    totalWealth = s.wealth,
                    index = s.accounts.indexOfFirst { it.first.id == acc.id },
                    h = { it.rp() },
                    onClick = { onOpenAccountDetail(acc, bal) }
                )
            }
            if (s.archivedAccounts.isNotEmpty()) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showArchived = !showArchived }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon("📦", tint = appTextDim(), size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Diarsipkan (${s.archivedAccounts.size})", color = appTextDim(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(if (showArchived) "Sembunyikan" else "Tampilkan", color = Sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (showArchived) {
                    items(s.archivedAccounts, key = { "arc_${it.first.id}" }) { (acc, bal) ->
                        Box(Modifier.graphicsLayer { alpha = 0.6f }) {
                            OkxTokenAssetRow(
                                account = acc, balance = bal, totalWealth = s.wealth, index = 0,
                                h = { it.rp() }, onClick = { onOpenAccountDetail(acc, bal) }
                            )
                        }
                    }
                }
            }
            item {
                AssetActionButton(text = "Tambah / Kelola Rekening", icon = "🏦", onClick = onOpenManageAccounts, testTag = "btn_manage_accounts")
            }
        } else {
            // ---------------- KANTONG ----------------
            item { MonthNav(s, vm) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !s.allTime, onClick = { vm.setAllTime(false) }, label = { Text("Sampai akhir $month") })
                    FilterChip(selected = s.allTime, onClick = { vm.setAllTime(true) }, label = { Text("Total keseluruhan") })
                }
            }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Mint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                            AppIcon("🐖", tint = Mint, size = 19.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Total semua kantong", color = appTextDim(), fontSize = 12.sp)
                            Text(s.pocketTotal.rp(), color = appTextPrimary(), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Gerakan $month: ${sg(s.pocketMonthMove)}",
                        color = if (s.pocketMonthMove >= 0) appIncomeColor() else appExpenseColor(), fontSize = 12.sp
                    )
                }
            }
            if (s.pockets.isEmpty()) {
                item { AssetEmptyState("🐖", "Belum ada kantong", "Buat kantong untuk menabung dengan target, mis. Dana Darurat atau Liburan.") }
            }
            items(s.pockets, key = { "pk_${it.p.id}" }) { p -> PocketCard(p = p, month = month, sg = ::sg, onMove = onMove, onIcon = { iconFor = it }) }
            item { AssetActionButton(text = "Kantong Baru", icon = "🐖", onClick = onNew, testTag = "btn_new_pocket") }
        }
    }
}

/** Ringkasan total aset + bar proporsi Rekening vs Kantong. */
@Composable
private fun AssetSummaryCard(accountTotal: Long, pocketTotal: Long, wealth: Long) {
    val acc = accountTotal.coerceAtLeast(0)
    val pk = pocketTotal.coerceAtLeast(0)
    val sum = (acc + pk).coerceAtLeast(1)
    val target = acc.toFloat() / sum
    val split = remember { Animatable(0f) }
    LaunchedEffect(target) { split.animateTo(target, tween(800, easing = FastOutSlowInEasing)) }

    GlassCard(Modifier.fillMaxWidth().testTag("assets_summary_card")) {
        Text("Total Nilai Aset", color = appTextDim(), fontSize = 12.sp)
        AnimatedRp(value = wealth, hide = false, color = appTextPrimary(), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Hairline.copy(alpha = 0.06f))
        ) {
            val a = split.value.coerceIn(0f, 1f)
            if (a > 0f) Box(Modifier.weight(a.coerceAtLeast(0.001f)).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFF2563EB), Sky))))
            if (a < 1f) Box(Modifier.weight((1f - a).coerceAtLeast(0.001f)).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFF34D3A0), Mint))))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            AssetLegend("Rekening", accountTotal, Sky, Modifier.weight(1f))
            AssetLegend("Kantong", pocketTotal, Mint, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AssetLegend(label: String, value: Long, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Column {
            Text(label, color = appTextDim(), fontSize = 11.sp)
            Text(value.rp(), color = appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Kartu satu kantong: saldo, progres target, gerakan bulan ini, tombol Setor/Tarik. */
@Composable
private fun PocketCard(p: PocketUi, month: String, sg: (Long) -> String, onMove: (PocketUi, Boolean) -> Unit, onIcon: (PocketUi) -> Unit = {}) {
    val color = Color(p.p.color)
    val pct = if (p.p.goal > 0) (p.balance.toFloat() / p.p.goal).coerceIn(0f, 1f) else 0f
    val fill = remember { Animatable(0f) }
    LaunchedEffect(pct) { fill.animateTo(pct, tween(900, easing = FastOutSlowInEasing)) }

    GlassCard(Modifier.fillMaxWidth().testTag("pocket_card_${p.p.id}")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.16f))
                    .clickable { onIcon(p) }.testTag("pocket_icon_${p.p.id}"),
                contentAlignment = Alignment.Center
            ) {
                AppIcon(p.p.displayIcon, tint = color, size = 20.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.p.name, color = appTextPrimary(), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (p.p.goal > 0) "Target ${p.p.goal.rp()}" else "Tanpa target", color = appTextDim(), fontSize = 11.sp)
            }
            if (p.p.goal > 0) {
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.15f)).padding(horizontal = 8.dp, vertical = 3.dp)
                ) { Text("${(pct * 100).toInt()}%", color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(p.balance.rp(), color = appTextPrimary(), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (p.p.goal > 0) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Hairline.copy(alpha = 0.08f))) {
                Box(Modifier.fillMaxWidth(fill.value).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("$month: ${sg(p.monthMove)}", color = appTextDim(), fontSize = 12.sp)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssetPillButton("Setor", "↙", Mint, Modifier.weight(1f)) { onMove(p, true) }
            AssetPillButton("Tarik", "↗", Coral, Modifier.weight(1f)) { onMove(p, false) }
        }
    }
}

@Composable
private fun AssetPillButton(text: String, icon: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .pressScale(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon, tint = color, size = 16.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AssetActionButton(text: String, icon: String, onClick: () -> Unit, testTag: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Sky.copy(alpha = 0.10f))
            .border(1.dp, Sky.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .pressScale(onClick = onClick)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon, tint = Sky, size = 16.dp)
        Spacer(Modifier.width(8.dp))
        Text("+ $text", color = Sky, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AssetEmptyState(icon: String, title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppIcon(icon, tint = appTextDim(), size = 30.dp)
        Text(title, color = appTextPrimary(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = appTextDim(), fontSize = 12.sp)
    }
}
