package com.example.moneymanager

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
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
 * dan membiaskan ikon/label di bawahnya. Palet pastel dengan sentuhan emas.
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
            Item("Beranda", Icons.Filled.Home, 0),
            Item("Mutasi", Icons.AutoMirrored.Filled.ReceiptLong, 1),
            Item("Aset", Icons.Filled.AccountBalanceWallet, 3),
            Item("Utang", Icons.Filled.Handshake, 10)
        )
    }
    val menuIndex = items.lastIndex
    val tabIndex = items.indexOfFirst { it.target == currentTab }
    val selected = if (menuOpen || tabIndex < 0) menuIndex else tabIndex
    val isDark = LocalIsDark.current
    // Tema bawaan (Ivory & Onyx): lensa sampanye, ikon tinta, kaca arang/gading; tema kustom: palet lama
    val lux = ThemeState.theme == null
    val gold = if (lux) (if (isDark) Lux.OnyxAccent else Lux.IvoryAccent) else if (isDark) Color(0xFFE8C468) else Color(0xFFB8892B)
    val inactive = if (lux) (if (isDark) Lux.OnyxInk else Lux.IvoryInk) else if (isDark) Color(0xFFD8DEE9) else Color(0xFF1E293B)
    val container = if (lux) (if (isDark) Lux.OnyxCard.copy(alpha = 0.58f) else Color.White.copy(alpha = 0.58f))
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
        isLightTheme = !isDark
    ) {
        items.forEachIndexed { i, it ->
            LiquidBottomTab(onClick = { pick(i) }) {
                Icon(it.icon, contentDescription = tr(it.label), tint = inactive, modifier = Modifier.size(24.dp))
                Text(tr(it.label), color = inactive, fontSize = 11.sp)
            }
        }
    }
}
