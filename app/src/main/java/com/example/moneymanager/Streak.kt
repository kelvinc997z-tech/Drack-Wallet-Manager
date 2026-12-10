package com.example.moneymanager

import androidx.compose.foundation.background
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

/** Chip streak di beranda: jumlah hari beruntun + ajakan mencatat bila hari ini belum. */
@Composable
fun StreakChip(streak: Streak, onClick: () -> Unit) {
    val active = streak.current > 0
    val sub = when {
        streak.current == 0 && streak.best == 0 -> tr("Catat transaksi pertamamu")
        streak.current == 0 -> tr("Mulai lagi hari ini · rekor {0} hari", streak.best)
        streak.loggedToday -> tr("Sudah dicatat hari ini · rekor {0} hari", streak.best)
        else -> tr("Catat hari ini agar tidak putus")
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Hairline.copy(alpha = 0.08f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp).testTag("streak_chip"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppIcon(if (active) "🔥" else "🌱", size = 26.dp)
        Column(Modifier.weight(1f)) {
            Text(if (active) tr("{0} hari beruntun", streak.current) else tr("Streak pencatatan"), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = Dim, fontSize = 12.sp, maxLines = 1)
        }
    }
}
