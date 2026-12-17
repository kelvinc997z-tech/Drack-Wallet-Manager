package com.example.moneymanager

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Rangkaian hari berturut-turut yang ada transaksinya. */
data class Streak(val current: Int, val best: Int, val loggedToday: Boolean)

/**
 * Streak dari tanggal transaksi (epoch ms). Rangkaian tetap hidup bila hari ini belum dicatat tetapi
 * kemarin sudah; putus bila kemarin pun kosong.
 */
fun computeStreak(dates: List<Long>, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): Streak {
    val days = dates.map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.filter { !it.isAfter(today) }.toSortedSet()
    if (days.isEmpty()) return Streak(0, 0, false)
    val loggedToday = today in days
    var cur = 0
    var d = if (loggedToday) today else today.minusDays(1)
    while (d in days) { cur++; d = d.minusDays(1) }
    var best = 0
    var run = 0
    var prev: LocalDate? = null
    for (x in days) {
        run = if (prev != null && prev.plusDays(1) == x) run + 1 else 1
        if (run > best) best = run
        prev = x
    }
    return Streak(cur, best, loggedToday)
}

/** Tonggak streak: 7, 14, 30, 50, 100 hari. Makin tinggi, nyala api makin hidup. */
val STREAK_MILESTONES = listOf(7, 14, 30, 50, 100)

/** Tingkat animasi: 0 = diam (<7), 1 = 7+, 2 = 30+, 3 = 100+. */
fun streakTier(days: Int): Int = when { days >= 100 -> 3; days >= 30 -> 2; days >= 7 -> 1; else -> 0 }

/** Berapa kali api berdenyut setiap kali lencana tampil, lalu diam (hemat baterai dan GPU; layar tidak digambar ulang terus). */
internal const val STREAK_PULSES = 3

/**
 * Lencana streak ringkas (api + jumlah hari) di sebelah nama dompet. Animasi mulai 7 hari; 100 hari jadi piala.
 * Bisa disembunyikan di Pengaturan > Tampilan (AppPrefs.showStreak).
 */
@Composable
fun StreakBadge(streak: Streak, modifier: Modifier = Modifier, tint: Color? = null) {
    if (!AppPrefs.showStreak) return
    val idle = streak.current <= 0 // belum ada rangkaian: tetap tampil, api abu-abu diam
    val tier = streakTier(streak.current)
    val reduceMotion = rememberReduceMotion()
    val big = tier >= 2
    // Denyut terbatas: nilai dibaca di graphicsLayer (fase gambar), jadi lencana tidak dikomposisi ulang tiap frame.
    val pulse = androidx.compose.runtime.remember { Animatable(1f) }
    val glow = androidx.compose.runtime.remember { Animatable(if (big) 0.4f else 0.28f) }
    androidx.compose.runtime.LaunchedEffect(tier, reduceMotion) {
        if (tier < 1 || reduceMotion) return@LaunchedEffect
        val peak = if (big) 1.3f else 1.18f
        val half = if (big) 600 else 900
        repeat(STREAK_PULSES) {
            kotlinx.coroutines.coroutineScope {
                launch { glow.animateTo(if (big) 0.7f else 0.45f, tween(half)); glow.animateTo(0.1f, tween(half)) }
                pulse.animateTo(peak, tween(half, easing = FastOutSlowInEasing)); pulse.animateTo(1f, tween(half, easing = FastOutSlowInEasing))
            }
        }
        glow.animateTo(if (big) 0.4f else 0.28f, tween(400))
    }
    val desc = if (idle) tr("Belum ada streak") else tr("{0} hari beruntun", streak.current)
    Row(
        modifier.semantics { contentDescription = desc }.testTag("streak_badge"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            if (tier >= 1) Box(Modifier.size(20.dp).graphicsLayer { alpha = glow.value }.clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFFFF9800), Color.Transparent))))
            Box(Modifier.then(if (tier >= 1) Modifier.graphicsLayer { scaleX = pulse.value; scaleY = pulse.value } else Modifier)) { AppIcon(if (tier >= 3) "🏆" else "🔥", size = 15.dp, tint = if (idle) (tint ?: Dim).copy(alpha = 0.45f) else Color.Unspecified) }
        }
        Text(streak.current.toString(), color = (tint ?: if (streak.loggedToday) Ink else Dim).copy(alpha = if (idle) 0.5f else if (streak.loggedToday) 1f else 0.7f), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
