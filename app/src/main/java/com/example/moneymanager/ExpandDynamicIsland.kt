package com.example.moneymanager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

data class IslandNotification(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val iconEmoji: String = "✨",
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

/**
 * Expand Dynamic Island Notification component.
 * Floats at the top of the screen beneath the status bar, dynamically expanding
 * with tactile spring physics when an event occurs, and smoothly contracting back.
 */
@Composable
fun ExpandDynamicIsland(
    notification: IslandNotification?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(notification?.id) {
        if (notification != null) {
            isExpanded = true
            delay(3800)
            isExpanded = false
            delay(300)
            onDismiss()
        } else {
            isExpanded = false
        }
    }

    val islandWidth by animateDpAsState(
        targetValue = if (isExpanded) 340.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "islandWidth"
    )

    val islandHeight by animateDpAsState(
        targetValue = if (isExpanded) 56.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "islandHeight"
    )

    val isDark = LocalIsDark.current

    if (notification != null && isExpanded) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 6.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .width(islandWidth)
                    .height(islandHeight)
                    .shadow(16.dp, RoundedCornerShape(28.dp), spotColor = Sky.copy(alpha = 0.4f))
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF060D1A).copy(alpha = 0.96f))
                    .border(
                        1.5.dp,
                        Brush.horizontalGradient(
                            listOf(
                                Sky.copy(alpha = 0.6f),
                                BankBlue.copy(alpha = 0.4f),
                                Mint.copy(alpha = 0.5f)
                            )
                        ),
                        RoundedCornerShape(28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isExpanded = false
                        onDismiss()
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Island Icon / Emoji badge with pulse
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Sky.copy(alpha = 0.20f))
                                .border(1.dp, Sky.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = notification.iconEmoji,
                                fontSize = 16.sp
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pemberitahuan",
                                color = Sky,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = notification.message,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right: Action button (if any) or quick dismiss pill
                    if (notification.actionLabel != null && notification.onAction != null) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Sky.copy(alpha = 0.22f))
                                .border(1.dp, Sky.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .clickable {
                                    notification.onAction.invoke()
                                    isExpanded = false
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("btn_island_action"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = notification.actionLabel,
                                color = Sky,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        // Subtle indicator dot
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Mint)
                        )
                    }
                }
            }
        }
    }
}
