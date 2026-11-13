package com.example.moneymanager

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.MutatorMutex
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
 * Geser baris untuk memunculkan tombol aksi yang tetap terbuka: "Ubah" dan "Hapus" (atau hanya "Hapus"
 * bila [onEditRequest] kosong).
 *
 * - Geser ke kiri membuka panel di sisi kanan; geser ke kanan membuka panel di sisi kiri (hanya bila ada
 *   [onEditRequest]). Isi panelnya sama: Ubah lalu Hapus.
 * - Dilepas setelah melewati separuh panel (atau dilempar cepat) → panel terbuka dan menetap; kurang dari itu → menutup lagi.
 * - Baris tidak melakukan apa-apa sendiri: aksi baru berjalan saat tombolnya diketuk. Mengetuk baris, menggeser
 *   balik, atau mengetuk salah satu tombol menutup panel.
 * - Posisi baris disimpan di state biasa yang diubah langsung oleh gerakan jari; animasi hanya dijalankan setelah
 *   jari dilepas lewat [MutatorMutex], sehingga tidak ada pacuan yang membuat baris macet di tengah jalan.
 * Aksi aksesibilitas "Hapus" dan "Ubah" juga tersedia untuk pembaca layar (TalkBack).
 */
@Composable
fun SwipeToDeleteRow(
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String = tr("Hapus"),
    @Suppress("UNUSED_PARAMETER") thresholdFraction: Float = 0.35f,
    onEditRequest: (() -> Unit)? = null,
    editLabel: String = tr("Ubah"),
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val latestDelete by rememberUpdatedState(onDeleteRequest)
    val latestEdit by rememberUpdatedState(onEditRequest)
    val canEdit = onEditRequest != null
    val actionPx = with(LocalDensity.current) { 76.dp.toPx() }
    val panelPx = actionPx * (if (canEdit) 2 else 1)
    var offsetPx by remember { mutableFloatStateOf(0f) } // negatif = terbuka ke kiri, positif = terbuka ke kanan
    var armed by remember { mutableStateOf(false) }
    val animLock = remember { MutatorMutex() }

    fun settle(target: Float) {
        scope.launch {
            animLock.mutate {
                animate(offsetPx, target, animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f)) { v, _ -> offsetPx = v }
            }
        }
    }

    LaunchedEffect(enabled) { if (!enabled) offsetPx = 0f }

    val dragState = rememberDraggableState { delta ->
        val next = (offsetPx + delta).coerceIn(-panelPx, if (canEdit) panelPx else 0f)
        offsetPx = next
        val nowArmed = kotlin.math.abs(next) >= panelPx * 0.5f
        if (nowArmed != armed) {
            armed = nowArmed
            if (nowArmed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .semantics {
                if (enabled) {
                    val actions = mutableListOf(CustomAccessibilityAction(label) { latestDelete(); true })
                    if (canEdit) actions += CustomAccessibilityAction(editLabel) { latestEdit?.invoke(); true }
                    customActions = actions
                }
            }
    ) {
        // Panel tombol di belakang baris: kanan saat digeser ke kiri, kiri saat digeser ke kanan
        val shown = kotlin.math.abs(offsetPx)
        if (shown > 0.5f) {
            val onRight = offsetPx < 0f
            Row(
                Modifier
                    .matchParentSize()
                    .padding(vertical = 2.dp)
                    .alpha((shown / (panelPx * 0.5f)).coerceIn(0f, 1f)),
                horizontalArrangement = if (onRight) Arrangement.End else Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canEdit) SwipeAction("✏", editLabel, Sky, "swipe_btn_edit") { settle(0f); latestEdit?.invoke() }
                SwipeAction("🗑", label, Coral, "swipe_btn_delete") { settle(0f); latestDelete() }
            }
        }

        Box(
            Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    onDragStarted = { animLock.mutate { } }, // hentikan animasi yang masih berjalan
                    onDragStopped = { velocity ->
                        armed = false
                        val open = kotlin.math.abs(offsetPx)
                        val target = when {
                            offsetPx < 0f && (open >= panelPx * 0.5f || velocity < -900f) -> -panelPx
                            canEdit && offsetPx > 0f && (open >= panelPx * 0.5f || velocity > 900f) -> panelPx
                            else -> 0f
                        }
                        animLock.mutate {
                            animate(offsetPx, target, animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f)) { v, _ -> offsetPx = v }
                        }
                    }
                )
                .testTag("swipe_to_delete_row")
        ) {
            content()
            // Saat terbuka, ketuk di baris hanya menutup panel (isi baris tidak ikut terpicu)
            if (shown > 0.5f) {
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { settle(0f) }
                        .testTag("swipe_close_overlay")
                )
            }
        }
    }
}

@Composable
private fun SwipeAction(icon: String, text: String, color: Color, tag: String, onClick: () -> Unit) {
    Column(
        Modifier
            .width(76.dp)
            .fillMaxHeight()
            .padding(horizontal = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.22f))
            .clickable(role = Role.Button, onClickLabel = text, onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppIcon(icon, tint = color, size = 20.dp)
        Spacer(Modifier.height(4.dp))
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
