package com.example.moneymanager

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Geser ke kiri untuk menghapus, geser ke kanan untuk mengubah (opsional).
 *
 * - Geser kiri: latar coral dengan ikon tempat sampah muncul dari kanan.
 * - Geser kanan (hanya bila [onEditRequest] diisi): latar biru langit dengan ikon pensil "Ubah" muncul dari kiri.
 * - Melewati [thresholdFraction] lebar baris → getaran kecil (siap).
 * - Dilepas setelah melewati batas (atau dilempar cepat) → baris kembali ke tempatnya lalu
 *   [onDeleteRequest] / [onEditRequest] dipanggil (pemanggil menjalankan efek Liquid Delete / membuka editor).
 * - Dilepas sebelum batas → baris memantul kembali.
 * Aksi aksesibilitas "Hapus" dan "Ubah" juga tersedia untuk pembaca layar (TalkBack).
 */
@Composable
fun SwipeToDeleteRow(
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String = tr("Hapus"),
    thresholdFraction: Float = 0.35f,
    onEditRequest: (() -> Unit)? = null,
    editLabel: String = tr("Ubah"),
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val latest by rememberUpdatedState(onDeleteRequest)
    val latestEdit by rememberUpdatedState(onEditRequest)
    val offset = remember { Animatable(0f) }
    var widthPx by remember { mutableIntStateOf(1) }
    var armed by remember { mutableStateOf(false) }
    val threshold = widthPx * thresholdFraction
    val canEdit = onEditRequest != null

    val dragState = rememberDraggableState { delta ->
        scope.launch {
            val maxRight = if (latestEdit != null) widthPx * 0.85f else 0f
            val next = (offset.value + delta).coerceIn(-widthPx * 0.85f, maxRight)
            offset.snapTo(next)
            val nowArmed = kotlin.math.abs(next) >= threshold
            if (nowArmed != armed) {
                armed = nowArmed
                if (nowArmed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .semantics {
                if (enabled) {
                    val actions = mutableListOf(CustomAccessibilityAction(label) { latest(); true })
                    if (canEdit) actions += CustomAccessibilityAction(editLabel) { latestEdit?.invoke(); true }
                    customActions = actions
                }
            }
    ) {
        // Latar kanan (hapus) tersingkap saat digeser ke kiri, latar kiri (ubah) saat digeser ke kanan
        val revealed = -offset.value
        val revealedEdit = offset.value
        val progress = (revealed / threshold.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val editProgress = (revealedEdit / threshold.coerceAtLeast(1f)).coerceIn(0f, 1f)
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    val r = 14.dp.toPx()
                    if (revealed > 0.5f) {
                        drawRoundRect(
                            color = Coral.copy(alpha = 0.22f + 0.6f * progress),
                            topLeft = Offset(size.width - revealed, 2.dp.toPx()),
                            size = Size(revealed, size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(r, r)
                        )
                    } else if (revealedEdit > 0.5f) {
                        drawRoundRect(
                            color = Sky.copy(alpha = 0.22f + 0.6f * editProgress),
                            topLeft = Offset(0f, 2.dp.toPx()),
                            size = Size(revealedEdit, size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                },
            contentAlignment = Alignment.CenterEnd
        ) {
            if (revealed > 0.5f) {
                Row(
                    Modifier
                        .padding(end = 16.dp)
                        .graphicsLayer {
                            alpha = progress
                            val s = 0.7f + 0.3f * progress + (if (armed) 0.08f else 0f)
                            scaleX = s
                            scaleY = s
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon("🗑", tint = if (progress > 0.6f) Color.White else Coral, size = 20.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(label, color = if (progress > 0.6f) Color.White else Coral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else if (revealedEdit > 0.5f) {
                Row(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .graphicsLayer {
                            alpha = editProgress
                            val s = 0.7f + 0.3f * editProgress + (if (armed) 0.08f else 0f)
                            scaleX = s
                            scaleY = s
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val fg = if (editProgress > 0.6f) Color.White else Sky
                    AppIcon("✏", tint = fg, size = 20.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(editLabel, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    onDragStopped = { velocity ->
                        val left = -offset.value
                        val right = offset.value
                        val deletePassed = left >= threshold || (velocity < -2200f && left > threshold * 0.4f)
                        val editPassed = latestEdit != null &&
                            (right >= threshold || (velocity > 2200f && right > threshold * 0.4f))
                        armed = false
                        when {
                            deletePassed -> {
                                offset.animateTo(0f, tween(160))
                                latest()
                            }
                            editPassed -> {
                                offset.animateTo(0f, tween(160))
                                latestEdit?.invoke()
                            }
                            else -> offset.animateTo(0f, spring(dampingRatio = 0.6f))
                        }
                    }
                )
                .testTag("swipe_to_delete_row")
        ) {
            content()
        }
    }
}
