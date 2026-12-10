package com.example.moneymanager

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.scale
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

/** Chip streak di beranda: jumlah hari beruntun + ajakan mencatat bila hari ini belum. Animasi mulai 7 hari. */
@Composable
fun StreakChip(streak: Streak, onClick: () -> Unit) {
    val active = streak.current > 0
    val tier = streakTier(streak.current)
    val next = STREAK_MILESTONES.firstOrNull { it > streak.current }
    val sub = when {
        streak.current == 0 && streak.best == 0 -> tr("Catat transaksi pertamamu")
        streak.current == 0 -> tr("Mulai lagi hari ini · rekor {0} hari", streak.best)
        next == null -> tr("Tonggak 100 hari tercapai · rekor {0} hari", streak.best)
        streak.loggedToday -> tr("Sudah dicatat hari ini · {0} hari lagi ke {1}", next - streak.current, next)
        else -> tr("Catat hari ini agar tidak putus")
    }
    val tr0 = rememberInfiniteTransition(label = "streak")
    val pulse by tr0.animateFloat(1f, if (tier >= 2) 1.28f else 1.16f, infiniteRepeatable(tween(if (tier >= 2) 650 else 900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val glow by tr0.animateFloat(0.15f, if (tier >= 2) 0.65f else 0.4f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "glow")
    val ring = if (tier >= 3) Brush.sweepGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF7043), Color(0xFFFFD54F))) else null
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Hairline.copy(alpha = 0.08f))
            .then(if (ring != null) Modifier.border(1.5.dp, ring, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp).testTag("streak_chip"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            if (tier >= 1) Box(Modifier.size(38.dp).alpha(glow).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFFFF9800), Color.Transparent))))
            Box(Modifier.then(if (tier >= 1) Modifier.scale(pulse) else Modifier)) { AppIcon(if (tier >= 3) "🏆" else if (active) "🔥" else "🌱", size = 26.dp) }
        }
        Column(Modifier.weight(1f)) {
            Text(if (active) tr("{0} hari beruntun", streak.current) else tr("Streak pencatatan"), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = Dim, fontSize = 12.sp, maxLines = 1)
            if (active && next != null) {
                val prev = STREAK_MILESTONES.lastOrNull { it <= streak.current } ?: 0
                Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Hairline.copy(alpha = 0.12f))) {
                    Box(Modifier.fillMaxWidth(((streak.current - prev).toFloat() / (next - prev)).coerceIn(0f, 1f)).fillMaxHeight().background(Color(0xFFFF9800)))
                }
            }
        }
    }
}
