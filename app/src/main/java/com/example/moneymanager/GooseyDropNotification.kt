package com.example.moneymanager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class GooseyNotification(
    val id: Long = System.currentTimeMillis(),
    val title: String = "Pemberitahuan",
    val message: String,
    val iconEmoji: String = "💧",
    val accentColor: Color = Sky,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

/**
 * Organic "Goosey Drop" liquid notification effect.
 * Features realistic fluid gravity drop from above the screen, jelly vertical elongation
 * during descent, horizontal bounce squish upon arrival, and elastic settling.
 */
@Composable
fun GooseyDropNotification(
    notification: GooseyNotification?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (notification == null) return

    val coroutineScope = rememberCoroutineScope()
    val isDark = LocalIsDark.current

    // Physics animatables
    val dropY = remember { Animatable(-140f) }
    val scaleX = remember { Animatable(0.92f) }
    val scaleY = remember { Animatable(1.30f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(notification.id) {
        dropY.snapTo(-140f)
        scaleX.snapTo(0.88f)
        scaleY.snapTo(1.32f)
        isDismissing = false

        // Phase 1: High velocity drop down with vertical stretch
        launch {
            dropY.animateTo(
                targetValue = 26f, // overshoot
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
            // Phase 2: Bottom bounce & settle with spring
            dropY.animateTo(
                targetValue = 10f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
            )
        }

        launch {
            delay(280)
            // Splat & squish horizontally upon arrival
            scaleX.animateTo(1.18f, tween(110))
            scaleY.animateTo(0.86f, tween(110))
            // Rebound back to normal with organic wobble
            scaleX.animateTo(1.0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
        }

        launch {
            delay(390)
            scaleY.animateTo(1.0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
        }

        // Auto dismiss after 4 seconds
        delay(4200)
        if (!isDismissing) {
            isDismissing = true
            // Fluid upward snap
            scaleX.animateTo(0.85f, tween(180))
            scaleY.animateTo(1.25f, tween(180))
            dropY.animateTo(-160f, tween(240, easing = FastOutSlowInEasing))
            onDismiss()
        }
    }

    val dismissNow: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                dropY.animateTo(-160f, tween(200))
                onDismiss()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .offset(y = dropY.value.dp)
            .graphicsLayer {
                this.scaleX = scaleX.value
                this.scaleY = scaleY.value
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val bgGradient = if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF0C192E).copy(alpha = 0.98f),
                    Color(0xFF060E1A).copy(alpha = 0.96f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    Color(0xFFF8FAFC).copy(alpha = 0.96f)
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(26.dp),
                    spotColor = notification.accentColor.copy(alpha = if (isDark) 0.5f else 0.35f)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(bgGradient)
                .border(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            notification.accentColor.copy(alpha = 0.8f),
                            Sky.copy(alpha = 0.5f),
                            notification.accentColor.copy(alpha = 0.8f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    dismissNow()
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("goosey_drop_notification"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Droplet Emoji badge with pulse
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(4.dp, CircleShape, spotColor = notification.accentColor)
                            .clip(CircleShape)
                            .background(notification.accentColor.copy(alpha = if (isDark) 0.22f else 0.15f))
                            .border(1.5.dp, notification.accentColor.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = notification.iconEmoji,
                            fontSize = 18.sp
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = notification.title,
                                color = notification.accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(notification.accentColor)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = notification.message,
                            color = if (isDark) Color.White else Color(0xFF0F172A),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right: Optional Action Button (e.g. Urungkan)
                if (notification.actionLabel != null && notification.onAction != null) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(notification.accentColor.copy(alpha = if (isDark) 0.25f else 0.18f))
                            .border(1.dp, notification.accentColor.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                            .clickable {
                                notification.onAction.invoke()
                                dismissNow()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("btn_goosey_action"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = notification.actionLabel,
                            color = if (isDark) notification.accentColor else Color(0xFF0369A1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
