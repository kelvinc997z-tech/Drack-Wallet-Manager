package com.example.moneymanager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Accent bar yang muncul dari tombol + di Beranda: pintasan catat transaksi
 * dan menu DeFi Wallet (aksen ungu-biru).
 */
@Composable
fun QuickAccentBar(
    visible: Boolean,
    onDismiss: () -> Unit,
    onExpense: () -> Unit,
    onIncome: () -> Unit,
    onTransfer: () -> Unit,
    onDefi: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
            enter = fadeIn() + slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { it / 2 } + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + slideOutVertically { it / 3 } + scaleOut(targetScale = 0.95f)
        ) {
            Column(
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .shadow(24.dp, RoundedCornerShape(26.dp), spotColor = Color(0xFF7C3AED))
                    .clip(RoundedCornerShape(26.dp))
                    .background(DialogSurface)
                    .border(1.dp, Hairline.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                    .padding(12.dp)
                    .testTag("quick_accent_bar"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Menu utama: DeFi Wallet (accent bar bergradien)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFF2E9BEA), Color(0xFF34D3A0))))
                        .pressScale(onClick = onDefi)
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("menu_defi_wallet"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) { AppIcon("👛", tint = Color.White, size = 22.dp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("DeFi Wallet"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text(tr("Kripto: terima & kirim · seed phrase aman"), color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    }
                    Text(
                        "BARU", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickItem(tr("Pengeluaran"), "↗", Coral, Modifier.weight(1f), onExpense)
                    QuickItem(tr("Pemasukan"), "↙", Mint, Modifier.weight(1f), onIncome)
                    QuickItem(tr("Transfer"), "⇄", Sky, Modifier.weight(1f), onTransfer)
                }
            }
        }
    }
}

@Composable
private fun QuickItem(label: String, icon: String, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.12f))
            .pressScale(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(icon, tint = accent, size = 22.dp)
        Spacer(Modifier.height(4.dp))
        Text(label, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
