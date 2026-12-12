package com.example.moneymanager

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Konfirmasi simpan ala perbankan: lingkaran tergambar, centang tergambar, lalu nominal memudar naik.
 * Total sekitar 0,65 detik (hormati pengaturan Animasi); ketuk untuk melewati. Memanggil [onDone] sekali.
 */
@Composable
fun SaveDoneOverlay(title: String, detail: String, onDone: () -> Unit) {
    val ring = remember { Animatable(0f) }
    val tick = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val ripple = remember { Animatable(0f) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val latest = rememberUpdatedState(onDone)
    var fired by remember { androidx.compose.runtime.mutableStateOf(false) }
    val finish: () -> Unit = { if (!fired) { fired = true; latest.value() } }
    val k = AppPrefs.animScale
    LaunchedEffect(Unit) {
        ring.animateTo(1f, tween((260 * k).toInt().coerceAtLeast(1), easing = EaseOutEntrance))
        tick.animateTo(1f, tween((180 * k).toInt().coerceAtLeast(1), easing = EaseOutEntrance))
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm)
        kotlinx.coroutines.coroutineScope {
            launch { ripple.animateTo(1f, tween((360 * k).toInt().coerceAtLeast(1), easing = EaseOutEntrance)) }
            text.animateTo(1f, tween((140 * k).toInt().coerceAtLeast(1), easing = EaseOutEntrance))
        }
        kotlinx.coroutines.delay((260 * k).toLong())
        finish()
    }
    val tone = appIncomeColor()
    Box(
        Modifier.fillMaxSize().background(SheetSurface.copy(alpha = 0.985f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() }
            .testTag("save_done_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Canvas(Modifier.size(84.dp)) {
                val w = 4.dp.toPx()
                if (ripple.value > 0f && ripple.value < 1f) drawCircle(tone.copy(alpha = 0.35f * (1f - ripple.value)), radius = size.minDimension / 2f * (1f + 0.45f * ripple.value), style = Stroke(width = 2.dp.toPx()))
                val inset = w / 2
                drawArc(
                    color = tone, startAngle = -90f, sweepAngle = 360f * ring.value, useCenter = false,
                    topLeft = Offset(inset, inset), size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    style = Stroke(width = w, cap = StrokeCap.Round)
                )
                val p = Path().apply {
                    moveTo(size.width * 0.28f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.67f)
                    lineTo(size.width * 0.73f, size.height * 0.36f)
                }
                val seg = Path()
                val m = PathMeasure().apply { setPath(p, false) }
                m.getSegment(0f, m.length * tick.value, seg, true)
                drawPath(seg, tone, style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.graphicsLayer { alpha = text.value; translationY = (1f - text.value) * 10.dp.toPx() }
            ) {
                Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(detail, color = Dim, fontSize = 14.sp)
            }
        }
    }
}
