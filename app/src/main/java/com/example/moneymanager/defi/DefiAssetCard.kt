package com.example.moneymanager.defi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneymanager.Sky
import com.example.moneymanager.ThemeState
import com.example.moneymanager.appCardBorder
import com.example.moneymanager.appSurfaceColor
import com.example.moneymanager.appTextDim
import com.example.moneymanager.appTextPrimary
import com.example.moneymanager.tr

/**
 * Kartu "Dompet DeFi" ([uid] = akun DRACK yang masuk, null bila belum masuk) di layar Rekening & Kantong: jalan masuk ke DeFi Wallet di samping aset lain.
 * Hanya membaca data publik yang tersimpan (ada dompet atau tidak, alamat utama); tidak memanggil jaringan
 * dan tidak membuka kunci, jadi aman dirender setiap kali layar Aset dibuka.
 */
@Composable
fun DefiAssetCard(uid: String?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val vault = remember(uid) { uid?.let { SecureVault(ctx, it) } }
    val has = vault?.hasWallet == true
    val addr = vault?.address
    val nets = remember { Chains.all.filter { !it.isTestnet } }
    val accent = ThemeState.theme?.accent ?: Sky
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(appSurfaceColor().copy(alpha = 0.92f))
            .border(1.dp, appCardBorder(), shape)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("defi_asset_card"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tumpukan logo jaringan yang didukung
        Box(Modifier.width((26 + 16 * 3).dp)) {
            nets.take(4).forEachIndexed { i, ch ->
                Box(Modifier.offset(x = (16 * i).dp).border(2.dp, appSurfaceColor(), CircleShape)) { ChainLogo(ch, size = 26.dp) }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Dompet DeFi"), color = appTextPrimary(), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                when {
                    uid == null -> tr("Masuk akun DRACK untuk memakai dompet kripto")
                    has && addr != null -> tr("{0} · {1} jaringan", addr.take(6) + "…" + addr.takeLast(4), nets.size)
                    else -> tr("Buat atau impor dompet kripto")
                },
                color = appTextDim(), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            if (has) tr("Buka dompet") else if (uid == null) tr("Masuk") else tr("Buat dompet"),
            color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.12f)).padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
