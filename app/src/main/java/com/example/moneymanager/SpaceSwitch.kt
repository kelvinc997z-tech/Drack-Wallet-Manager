package com.example.moneymanager

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Switch "Pribadi | Pasangan" di bagian atas Beranda dan Ruang Pasangan.
 * Posisinya sama di kedua layar, jadi pindah ruang cukup satu ketukan tanpa membuka menu.
 * [couple] = ruang yang sedang tampil; [badge] = pesan pasangan yang belum dibaca.
 */
@Composable
fun SpaceSwitch(
    couple: Boolean, onPersonal: () -> Unit, onCouple: () -> Unit, modifier: Modifier = Modifier,
    badge: Int = 0, compact: Boolean = false, transitionPosition: State<Float>? = null
) {
    // Tema bawaan gelap: indikator putih (seperti tombol Pengeluaran) agar teks tetap kontras
    val plainDark = ThemeState.theme == null && LocalIsDark.current
    val accent = if (plainDark) Color.White else ThemeState.theme?.accent ?: Sky
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF161A17) else Color.White
    val position = transitionPosition ?: animateFloatAsState(
        if (couple) 1f else 0f, tween(if (rememberReduceMotion()) 0 else 260, easing = EaseInOutMove), label = "space"
    )
    val shape = RoundedCornerShape(50)
    BoxWithConstraints(
        modifier
            .then(if (compact) Modifier.width(84.dp).height(36.dp) else Modifier.fillMaxWidth().height(40.dp))
            .glassSurface(shape)
            .padding(3.dp)
            .testTag("space_switch")
    ) {
        val half = maxWidth / 2
        // Saat berpindah, indikator memanjang jadi kapsul di tengah dan memunculkan ikon dua orang; ujung kiri dan kanan tetap Pribadi / Pasangan.
        val stretch = sin(PI.toFloat() * position.value.coerceIn(0f, 1f))
        val indicatorWidth = half * (1f + 0.3f * stretch)
        // Ikon biasa memudar sebelum ikon dua orang muncul, supaya tidak bertumpuk
        val baseAlpha = (1f - 1.8f * stretch).coerceIn(0f, 1f)
        val mergeAlpha = ((stretch - 0.55f) / 0.45f).coerceIn(0f, 1f)
        Box(
            Modifier
                .offset { IntOffset(((maxWidth - half) * position.value - (indicatorWidth - half) / 2).roundToPx(), 0) }
                .width(indicatorWidth).fillMaxHeight().clip(shape).background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Group, contentDescription = null, tint = onAccent,
                modifier = Modifier.size(if (compact) 20.dp else 22.dp).alpha(mergeAlpha).testTag("space_switch_merge")
            )
        }
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            listOf(false to tr("Pribadi"), true to tr("Pasangan")).forEach { (isCouple, label) ->
                val on = isCouple == couple
                val selectedFraction = if (isCouple) position.value else 1f - position.value
                val contentColor = lerp(appTextPrimary(), onAccent, selectedFraction)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .clickable(enabled = !on) { if (isCouple) onCouple() else onPersonal() }
                        .semantics { role = Role.Tab; selected = on }
                        .testTag(if (isCouple) "space_switch_couple" else "space_switch_personal"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(Modifier.alpha(baseAlpha), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (compact) Icon(
                            if (isCouple) Icons.Filled.Favorite else Icons.Filled.Person,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        ) else Text(label, color = contentColor, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold)
                        if (isCouple && badge > 0 && !on) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(Coral), contentAlignment = Alignment.Center) {
                                Text(if (badge > 9) "9+" else badge.toString(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
