package com.example.moneymanager

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Switch "Pribadi | Pasangan" di bagian atas Beranda dan Ruang Pasangan.
 * Posisinya sama di kedua layar, jadi pindah ruang cukup satu ketukan tanpa membuka menu.
 * [couple] = ruang yang sedang tampil; [badge] = pesan pasangan yang belum dibaca.
 */
@Composable
fun SpaceSwitch(couple: Boolean, onPersonal: () -> Unit, onCouple: () -> Unit, modifier: Modifier = Modifier, badge: Int = 0, compact: Boolean = false) {
    // Tema bawaan gelap: indikator putih (seperti tombol Pengeluaran) agar teks tetap kontras
    val plainDark = ThemeState.theme == null && LocalIsDark.current
    val accent = if (plainDark) Color.White else ThemeState.theme?.accent ?: Sky
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0F172A) else Color.White
    // 0 = Pribadi, 1 = Pasangan. Animasi tombol selesai dulu, baru layar berpindah.
    val pos = remember { Animatable(if (couple) 1f else 0f) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(couple) { if (!running) pos.snapTo(if (couple) 1f else 0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    fun switchTo(toCouple: Boolean) {
        if (running) return
        val go = if (toCouple) onCouple else onPersonal
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (reduceMotion) { go(); return }
        running = true
        scope.launch {
            pos.animateTo(if (toCouple) 1f else 0f, tween((SPACE_SWITCH_MILLIS * AppPrefs.animScale).toInt(), easing = FastOutSlowInEasing))
            running = false
            go()
        }
    }
    val shape = RoundedCornerShape(50)
    val person = rememberVectorPainter(Icons.Filled.Person)
    val heart = rememberVectorPainter(Icons.Filled.Favorite)
    BoxWithConstraints(
        modifier
            .then(if (compact) Modifier.width(84.dp).height(36.dp) else Modifier.fillMaxWidth().height(40.dp))
            .glassSurface(shape)
            .padding(3.dp)
            .testTag("space_switch")
    ) {
        val half = maxWidth / 2
        val p = pos.value
        val target = if (running) pos.targetValue >= 0.5f else couple
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            listOf(false to tr("Pribadi"), true to tr("Pasangan")).forEach { (isCouple, label) ->
                val on = isCouple == target
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .clickable(enabled = !on && !running) { switchTo(isCouple) }
                        .semantics { role = Role.Tab; selected = on }
                        .testTag(if (isCouple) "space_switch_couple" else "space_switch_personal"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (compact) Icon(
                            if (isCouple) Icons.Filled.Favorite else Icons.Filled.Person,
                            contentDescription = label,
                            tint = appTextPrimary(),
                            // Ikon sisi yang ditinggalkan kenop baru muncul di akhir, agar tidak bertumpuk dengan ikon kenop
                            modifier = Modifier.size(18.dp).graphicsLayer { alpha = ss(0.6f, 1f, if (isCouple) 1f - p else p) }
                        ) else Text(label, color = appTextPrimary(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.graphicsLayer { alpha = ss(0.6f, 1f, if (isCouple) 1f - p else p) })
                        if (isCouple && badge > 0 && !on) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(Coral), contentAlignment = Alignment.Center) {
                                Text(if (badge > 9) "9+" else badge.toString(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        // Kenop di atas ikon dasar: menutupi ikon di bawahnya dan membawa ikon yang berubah bentuk
        Box(
            Modifier.offset(x = half * p).width(half).fillMaxHeight().clip(shape).background(accent),
            contentAlignment = Alignment.Center
        ) {
            if (compact) Canvas(Modifier.size(26.dp)) { drawSpaceMorph(p, person, heart, onAccent) }
            else Text(
                if (p < 0.5f) tr("Pribadi") else tr("Pasangan"),
                color = onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer { alpha = abs(p - 0.5f) * 2f }
            )
        }
    }
}

internal const val SPACE_SWITCH_MILLIS = 520

private fun ss(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }

/**
 * Ikon di kenop pada progres [p]: satu orang (0), lalu orang kedua muncul di sampingnya,
 * keduanya merapat dan menyatu jadi hati yang berdenyut sekali (1). Arah balik memakai urutan yang sama, terbalik.
 */
internal fun DrawScope.drawSpaceMorph(p: Float, person: VectorPainter, heart: VectorPainter, tint: Color) {
    val icon = 18.dp.toPx()
    val filter = ColorFilter.tint(tint)
    val split = ss(0.08f, 0.38f, p)            // orang kedua muncul, keduanya memisah
    val merge = ss(0.42f, 0.70f, p)            // keduanya merapat ke tengah dan mengecil
    val heartIn = ss(0.55f, 0.78f, p)
    val pulse = if (p > 0.78f) 1f + 0.22f * sin(((p - 0.78f) / 0.22f).coerceIn(0f, 1f) * PI.toFloat()) else 1f
    val gap = icon * 0.36f * split * (1f - merge)
    val pScale = lerp(1f, 0.82f, split) * (1f - 0.6f * merge)
    val pAlpha = 1f - heartIn
    fun drawPerson(dx: Float, a: Float) {
        if (a <= 0.01f) return
        val sz = icon * pScale
        translate(center.x + dx - sz / 2f, center.y - sz / 2f) { with(person) { draw(Size(sz, sz), alpha = a, colorFilter = filter) } }
    }
    drawPerson(-gap, pAlpha)
    drawPerson(gap, pAlpha * split)
    if (heartIn > 0.01f) {
        val sz = icon * lerp(0.5f, 1f, heartIn) * pulse
        translate(center.x - sz / 2f, center.y - sz / 2f) { with(heart) { draw(Size(sz, sz), alpha = heartIn, colorFilter = filter) } }
    }
}
