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
    val container = if (lux) (if (isDark) Fresh.DarkCard.copy(alpha = 0.58f) else Fresh.Ivory.copy(alpha = 0.62f))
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
        // Tema bawaan terang: lensa berwarna sesuai palet aktif (Peach Daun: salem). Gelap dan tema kustom: kilau putih.
        lensTint = if (lux && !isDark) Fresh.navLens(false) else Color.Transparent
    ) {
        items.forEachIndexed { i, it ->
            LiquidBottomTab(onClick = { pick(i) }, modifier = Modifier.testTag("nav_item_${it.label.lowercase()}")) {
                Icon(it.icon, contentDescription = tr(it.label), tint = inactive, modifier = Modifier.size(24.dp))
                Text(
                    if (lux) freshLabel(tr(it.label)) else tr(it.label), color = inactive,
                    fontSize = if (lux && Fresh.CapsLabels) 9.5.sp else 11.sp,
                    letterSpacing = if (lux) (freshLabelTracking(0f) / 2f).sp else androidx.compose.ui.unit.TextUnit.Unspecified,
                    fontWeight = if (lux && Fresh.CapsLabels) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
                    maxLines = 1
                )
            }
        }
    }
}
