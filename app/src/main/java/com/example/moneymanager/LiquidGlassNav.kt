package com.example.moneymanager

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneymanager.lg.LiquidBottomTab
import com.example.moneymanager.lg.LiquidBottomTabs
import com.kyant.backdrop.Backdrop

/**
 * Bilah navigasi bawah gaya Liquid Glass: kapsul kaca buram dengan "lensa" kaca yang bergeser
 * dan membiaskan ikon/label di bawahnya. Lensa bisa diseret dan meluncur dengan pegas antar tab.
 */
@Composable
fun LiquidGlassNav(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    menuOpen: Boolean,
    onMenuClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    data class Item(val label: String, val icon: ImageVector, val target: Int)
    val items = remember {
        listOf(
            Item("Beranda", Ph.House, 0),
            Item("Mutasi", Ph.Receipt, 1),
            Item("Aset", Ph.Wallet, 3),
            Item("Utang", Ph.Handshake, 10)
        )
    }
    val menuIndex = items.lastIndex
    val tabIndex = items.indexOfFirst { it.target == currentTab }
    val selected = if (menuOpen || tabIndex < 0) menuIndex else tabIndex
    val isDark = LocalIsDark.current
    // Tema bawaan (Embun): ikon di bawah lensa tinta penuh, ikon lain redup, kaca grafit/putih; tema kustom: palet lama
    val lux = ThemeState.theme == null
    val gold = if (lux) (if (isDark) Fresh.DarkInk else Fresh.LightInk) else if (isDark) Color(0xFFE8C468) else Color(0xFFB8892B)
    val inactive = if (lux) (if (isDark) Fresh.DarkDim else Fresh.LightDim) else if (isDark) Color(0xFFD8DEE9) else Color(0xFF1E293B)
    // Efek kaca: blur kuat supaya teks di balik bilah tidak terbaca. Android di bawah 12 tidak punya blur, jadi kacanya dibuat lebih pekat.
    val strongGlass = lux && AppPrefs.glassFx
    // Mode ringan (HP lemah): tanpa blur, kaca dibuat pekat supaya teks di belakang tetap tidak mengganggu.
    val lite = Perf.lite
    val navAlpha = if (lite || (strongGlass && android.os.Build.VERSION.SDK_INT < 31)) 0.94f else if (strongGlass) 0.80f else 0.72f
    val container = if (lux) (if (isDark) Fresh.DarkCard.copy(alpha = navAlpha) else Color.White.copy(alpha = navAlpha))
        else if (isDark) Color(0xFF1B2230).copy(alpha = 0.60f) else Color.White.copy(alpha = 0.62f)

    // Lambda harus stabil: komponen kaca memantau selectedTabIndex lewat snapshotFlow; lambda baru tiap recompose memutus animasi lensa.
    val selectedState = rememberUpdatedState(selected)
    val onTab = rememberUpdatedState(onTabSelected)
    val onMenu = rememberUpdatedState(onMenuClick)
    val selectedIndexProvider = remember { { selectedState.value } }
    val pick = remember { { i: Int -> if (i != selectedState.value) { val t = items[i].target; if (t == NAV_MENU_TAB) onMenu.value() else onTab.value(t) } } }
    LiquidBottomTabs(
        selectedTabIndex = selectedIndexProvider,
        // Dipanggil juga saat pilihan berubah dari luar; abaikan bila sama agar tombol Menu tidak menutup dirinya sendiri.
        onTabSelected = pick,
        backdrop = backdrop,
        tabsCount = items.size,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp).testTag("liquid_glass_nav"),
        accentColor = gold,
        containerColor = container,
        isLightTheme = !isDark,
        // Tema bawaan: lensa diberi warna skema aktif (Netral: abu-abu hangat, jadi tab aktif tampak sebagai pil lebih gelap).
        lensTint = if (lux) Fresh.navLens(isDark) else Color.Transparent,
        blurRadius = if (lite) 0f else if (strongGlass) 30f else 14f
    ) {
        items.forEachIndexed { i, it ->
            LiquidBottomTab(onClick = { pick(i) }, modifier = Modifier.testTag("nav_item_${it.label.lowercase()}")) {
                Icon(it.icon, contentDescription = tr(it.label), tint = inactive, modifier = Modifier.size(24.dp))
                Text(tr(it.label), color = inactive, fontSize = 11.sp, fontWeight = if (lux) androidx.compose.ui.text.font.FontWeight.SemiBold else null, maxLines = 1)
            }
        }
    }
}
