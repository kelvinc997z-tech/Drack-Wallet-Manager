package com.example.moneymanager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Baris preferensi: ikon bulat di kiri, judul + subjudul, isi di kanan atau di bawah. */
@Composable
private fun PrefRow(icon: String, accent: Color, title: String, subtitle: String?, tag: String, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null, below: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick).semantics { role = Role.Button } else Modifier)
            .padding(vertical = 10.dp).testTag(tag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) { AppIcon(icon, tint = accent, size = 19.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Text(subtitle, color = Dim, fontSize = 11.sp, lineHeight = 15.sp)
            }
            trailing?.invoke()
        }
        if (below != null) { Spacer(Modifier.height(10.dp)); below() }
    }
}

/** Pilihan bersegmen kecil (Indonesia/English, Bergeser/Diam, …). */
@Composable
fun PrefSegmented(options: List<Pair<String, String>>, selected: String, tag: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().glassSurface(RoundedCornerShape(50)).padding(4.dp).testTag(tag), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (v, label) ->
            val on = v == selected
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(50)).background(if (on) Ink else Color.Transparent)
                    .clickable { onSelect(v) }.semantics { role = Role.RadioButton; this.selected = on }.testTag("${tag}_$v"),
                contentAlignment = Alignment.Center
            ) { Text(label, color = if (on) (inverseOnInk()) else Dim, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium) }
        }
    }
}

/** Kartu pratinjau mini tema: latar + kartu hero + dua baris. */
@Composable
private fun ThemeCard(mode: String, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val (bg, hero, line) = when (mode) {
        "light" -> Triple(Fresh.LightBg, Fresh.LightSurface, Fresh.LightInk)
        "twotone" -> Triple(Fresh.LightBg, Color(0xFF111114), Fresh.LightOutline)
        else -> Triple(Fresh.DarkBg, Fresh.DarkCard, Fresh.DarkInk)
    }
    Column(modifier.semantics { role = Role.RadioButton; this.selected = selected }.testTag("theme_$mode"), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(14.dp)).background(bg)
                .border(if (selected) 2.5.dp else 1.dp, if (selected) Sky else Hairline.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                .clickable(onClick = onClick).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(8.dp)).background(hero).border(0.5.dp, line, RoundedCornerShape(8.dp)))
            Box(Modifier.fillMaxWidth(0.8f).height(6.dp).clip(CircleShape).background(line))
            Box(Modifier.fillMaxWidth(0.55f).height(6.dp).clip(CircleShape).background(line))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = if (selected) Ink else Dim, fontSize = 12.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal)
    }
}

/** Pratinjau tema kustom: latar, kartu utama, baris kartu, maskot (tema karakter), label Pro bila terkunci. */
@Composable
private fun CustomThemeCard(t: ThemeDef, selected: Boolean, locked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.semantics { role = Role.RadioButton; this.selected = selected }.testTag("theme_${t.id}")) {
        Box(
            Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(12.dp)).background(if (t.fx == "flowers" && !t.dark) Color(0xFFF6DCE1) else t.bg)
                .then(if (t.fx == "dotmatrix") Modifier.drawBehind { drawDotGrid(t.dark) } else Modifier)
                .border(if (selected) 2.5.dp else 1.dp, if (selected) Ink else Hairline.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
        ) {
            Box(Modifier.padding(6.dp).fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)).then(
                when (t.fx) { "rainbow" -> Modifier.background(androidx.compose.ui.graphics.Brush.horizontalGradient(RAINBOW)); "glass" -> Modifier.background(Color.White.copy(alpha = 0.6f)); "liquid" -> Modifier.background(Color.White.copy(alpha = 0.12f)); "flowers" -> Modifier.background(androidx.compose.ui.graphics.lerp(t.hero, t.ink, 0.18f)); "frost" -> Modifier.background(t.hero.copy(alpha = 0.85f)); "gradient" -> Modifier.background(androidx.compose.ui.graphics.Brush.horizontalGradient(t.grad!!)); "dotmatrix" -> Modifier.background(t.accent); else -> Modifier.background(t.hero) }))
            Row(Modifier.align(Alignment.BottomStart).padding(6.dp).fillMaxWidth(0.7f).height(16.dp).clip(RoundedCornerShape(6.dp)).background(t.card).padding(horizontal = 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(t.accent))
                Box(Modifier.weight(2f).height(4.dp).clip(CircleShape).background(t.dim.copy(alpha = 0.5f)))
            }
            t.mascot?.let { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(it), null, Modifier.align(Alignment.BottomEnd).size(34.dp)) }
            if (locked) Text("Pro", color = Color(0xFF1A0E00), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).clip(CircleShape).background(Color(0xFFFFB547)).padding(horizontal = 5.dp, vertical = 1.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(tr(t.name), color = if (selected) Ink else Dim, fontSize = 11.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal, maxLines = 2, lineHeight = 13.sp)
    }
}

private fun timeOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM HH:mm", I18n.locale))

/**
 * Pengaturan → "DRACK Pro": status + kode akun (RPC my_pro, migrasi 0010).
 * Sengaja tanpa tombol / tautan pembelian: aplikasi Play Store tidak boleh mengarahkan ke pembayaran di luar Play.
 */
@Composable
fun ProSection() {
    val ctx = LocalContext.current
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    val user = Supa.currentUser()
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) { if (tick > 0) Pro.load(ctx, user?.uid) }
    val state = if (Pro.loaded) Triple(Pro.isPro, Pro.source, Pro.code) else null
    val failed = false
    ProRows(state, failed, onRetry = { tick++ }, onCopy = { clip.setText(androidx.compose.ui.text.AnnotatedString(it)) })
}

/** Isi kartu Pro tanpa jaringan: state = (pro, sumber, kode akun) atau null saat memuat. */
@Composable
fun ProRows(st: Triple<Boolean, String?, String>?, failed: Boolean, onRetry: () -> Unit, onCopy: (String) -> Unit) {
    SettingsSection(tr("DRACK Pro"), Modifier.testTag("pro_section")) {
        when {
            failed -> PrefRow("⭐", Color(0xFFFFB547), tr("Status Pro belum bisa dimuat"), null, "pro_retry", onClick = onRetry, trailing = { Text(tr("Cek status"), color = Sky, fontSize = 13.sp, fontWeight = FontWeight.Bold) })
            st == null -> PrefRow("⭐", Color(0xFFFFB547), tr("DRACK Pro"), "…", "pro_loading")
            st.first -> PrefRow("⭐", Color(0xFF5BE6A8), if (st.second == "early") tr("Pro aktif · early adopter") else tr("Pro aktif"), tr("Sekali bayar, semua fitur selamanya"), "pro_active")
            else -> PrefRow("⭐", Color(0xFFFFB547), tr("Belum Pro"), tr("Kode akun") + ": " + st.third, "pro_code",
                onClick = { onCopy(st.third) },
                trailing = { Text(tr("Salin"), color = Sky, fontSize = 13.sp, fontWeight = FontWeight.Bold) })
        }
    }
}

/** Pengaturan → "Tampilan & preferensi" (tema, bahasa, suara, mata uang, pita harga, bilah navigasi, animasi). */
@Composable
fun PreferencesSection(onPickLanguage: () -> Unit) {
    val ctx = LocalContext.current
    var pickCurrency by remember { mutableStateOf(false) }
    var pickCustom by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    SettingsSection(tr("Tampilan & preferensi"), Modifier.testTag("prefs_section")) {
        val mode = ThemeState.mode
        val custom = ThemeState.theme
        PrefRow("🎨", Sky, tr("Tema"), when (mode) { "custom" -> tr("Tema {n}").replace("{n}", tr(custom?.name.orEmpty())); "light" -> tr("Terang, bersih untuk siang hari"); "twotone" -> tr("Latar terang dengan kartu utama gelap"); else -> tr("Serba gelap, nyaman di malam hari") }, "pref_theme", below = {
          Column {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("light" to tr("Terang"), "twotone" to tr("Dua nada"), "dark" to tr("Gelap")).forEach { (m, l) ->
                    ThemeCard(m, l, mode == m, Modifier.weight(1f)) { ThemeState.setMode(ctx, m) }
                }
            }
            // Warna tema bawaan (terang dan gelap): netral, atau warna aksen pilihan
            if (custom == null) {
                Text(tr("Warna"), color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                PrefSegmented(FreshSchemes.choices.map { (id, n) -> id to tr(n) }, FreshSchemes.active.id, "palette") { AppPrefs.choosePalette(it) }
                // Material You butuh Android 12; di versi lama pilihannya disembunyikan dengan catatan singkat
                Text(
                    if (FreshSchemes.youSupported) tr("Material You mengikuti warna wallpaper kamu") else tr("Material You butuh Android 12 ke atas"),
                    color = Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp).testTag("palette_note")
                )
                // Efek kaca: latar blur lembut dan kartu kaca beku; mati = tampilan datar
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp))
                        .clickable(role = androidx.compose.ui.semantics.Role.Switch) { AppPrefs.chooseGlassFx(!AppPrefs.glassFx) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Efek kaca"), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(tr("Latar blur lembut dan kartu kaca"), color = Dim, fontSize = 12.sp)
                    }
                    AppSwitch(checked = AppPrefs.glassFx, onCheckedChange = { AppPrefs.chooseGlassFx(it) }, modifier = Modifier.testTag("pref_glass_switch"))
                }
            }
            // Tema kustom: satu tema gratis per grup, sisanya DRACK Pro
            listOf("Lucu", "Karakter", "Alam", "Kaca", "Minimal").forEach { g ->
                Text(tr(g), color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                // Satu baris geser per grup (lebih ringkas); Thumbelina Malam tidak ditampilkan karena sudah berpindah lewat tombol terang/gelap
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    THEMES.filter { it.group == g && it.id in KEPT_THEME_IDS && it.id != "thumbelinamalam" && it.id != NATURE_NIGHT_ID }.forEach { t ->
                        val isSel = custom?.id == t.id || (t.id == "thumbelina" && custom?.id == "thumbelinamalam") || (t.id == NATURE_DAY_ID && custom?.id == NATURE_NIGHT_ID)
                        CustomThemeCard(t, isSel, !t.free && !Pro.isPro, Modifier.width(84.dp)) { if (t.free || Pro.allow("Tema kustom")) { ThemeState.setCustom(ctx, t); if (t.id == NATURE_DAY_ID) (ctx as? android.app.Activity)?.let { a -> if (a.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) a.requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION), 7711) } } }
                    }
                    // Tema kustom (pemilih warna sendiri) di sebelah Thumbelina
                    if (g == "Karakter") {
                        val cust = remember(CustomThemeState.accent, CustomThemeState.bg) { buildCustomTheme(CustomThemeState.accent, CustomThemeState.bg) }
                        CustomThemeCard(cust, custom?.id == CUSTOM_THEME_ID, !Pro.isPro, Modifier.width(84.dp)) { if (Pro.allow("Tema kustom")) pickCustom = true }
                    }
                }
            }
          }
        })
        SettingsDivider()
        PrefRow("🌐", Sky, tr("Bahasa"), I18n.lang.label, "btn_settings_language", onClick = onPickLanguage, trailing = { Text("›", color = Dim, fontSize = 22.sp) })
        SettingsDivider()
        PrefRow("🎙", Color(0xFFF472B6), tr("Bahasa suara"), tr("Untuk mencatat transaksi dengan suara"), "pref_voice", below = {
            PrefSegmented(listOf("id" to "Indonesia", "en" to "English"), AppPrefs.voiceLang, "voice") { AppPrefs.chooseVoiceLang(it) }
        })
        SettingsDivider()
        val cur = AppPrefs.currency
        PrefRow("💱", Mint, tr("Mata uang"),
            if (cur == "IDR") tr("Rupiah · data disimpan dalam rupiah")
            else if (AppPrefs.fxAt > 0 && AppPrefs.fxRates[cur] != null) tr("Kurs terakhir diperbarui {0}", timeOf(AppPrefs.fxAt))
            else tr("Kurs belum tersedia · tampil dalam rupiah"),
            "pref_currency", onClick = { pickCurrency = true },
            trailing = { Text(cur, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp); Text("  ›", color = Dim, fontSize = 22.sp) })
        SettingsDivider()
        PrefRow("📈", Amber, tr("Pita harga pasar"), tr("Harga kripto, emas, kurs, dan aset Anda di Beranda"), "pref_ticker",
            trailing = { AppSwitch(checked = AppPrefs.tickerOn, onCheckedChange = { AppPrefs.chooseTickerOn(it) }, modifier = Modifier.testTag("pref_ticker_switch")) })
        SettingsDivider()
        PrefRow("↔", Amber, tr("Gerak pita"), if (AppPrefs.tickerMove) tr("Pita harga bergeser perlahan") else tr("Pita harga diam, bisa digeser manual"), "pref_ticker_motion", below = {
            PrefSegmented(listOf("move" to tr("Bergeser"), "still" to tr("Diam")), if (AppPrefs.tickerMove) "move" else "still", "ticker_motion") { AppPrefs.chooseTickerMove(it == "move") }
        })
        SettingsDivider()
        PrefRow("🧭", Sky, tr("Gaya bilah navigasi"), if (AppPrefs.navGlass) tr("Kaca tembus pandang dengan kilau") else tr("Solid, kontras paling jelas"), "pref_nav", below = {
            PrefSegmented(listOf("default" to tr("Bawaan"), "glass" to tr("Kaca")), if (AppPrefs.navGlass) "glass" else "default", "nav_style") { AppPrefs.chooseNavGlass(it == "glass") }
        })
        SettingsDivider()
        PrefRow("✨", Coral, tr("Animasi"), when (AppPrefs.animation) { "off" -> tr("Tanpa animasi"); "fast" -> tr("Animasi singkat"); else -> tr("Animasi penuh") } + if (rememberReduceMotion() && AppPrefs.animation != "off") " · " + tr("sistem: kurangi gerakan") else "", "pref_anim", below = {
            PrefSegmented(listOf("off" to tr("Mati"), "fast" to tr("Cepat"), "full" to tr("Penuh")), AppPrefs.animation, "anim") { AppPrefs.chooseAnimation(it) }
        })
    }
    if (pickCustom) CustomThemeDialog(
        onDismiss = { pickCustom = false },
        onApply = { a, b -> CustomThemeState.save(ctx, a, b); ThemeState.setCustom(ctx, buildCustomTheme(a, b)); pickCustom = false }
    )
    if (pickCurrency) {
        AlertDialog(
            onDismissRequest = { pickCurrency = false },
            containerColor = DialogSurface,
            title = { DialogTitle(tr("Mata uang tampilan")) },
            text = {
                Column {
                    Money.CURRENCIES.forEach { c ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                pickCurrency = false
                                AppPrefs.chooseCurrency(c)
                                if (c != "IDR") scope.launch { runCatching { Holdings.fetch(ctx, listOf("fx:$c")) }.onSuccess { (q, at) -> AppPrefs.saveFx(q, at) } }
                            }.padding(vertical = 10.dp, horizontal = 8.dp).testTag("cur_$c"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = c == AppPrefs.currency, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Text("$c · ${Money.symbol(c)}", color = Ink, fontSize = 15.sp)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(tr("Hanya tampilan yang dikonversi. Data dan input nominal tetap dalam rupiah."), color = Dim, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { pickCurrency = false }) { Text(tr("Tutup")) } }
        )
    }
}
