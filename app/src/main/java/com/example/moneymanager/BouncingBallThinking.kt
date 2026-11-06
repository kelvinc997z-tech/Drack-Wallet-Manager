package com.example.moneymanager

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Bouncing Ball Thinking Effect for AI and Gemini loading states.
 * Simulates real gravity acceleration, squash & stretch upon floor impact,
 * and dynamic floor shadow expansion.
 */
@Composable
fun BouncingBallThinking(
    modifier: Modifier = Modifier,
    title: String = "Gemini sedang berpikir...",
    subtitle: String = "Menganalisis pola pengeluaran, rasio tabungan, dan rekomendasi hemat..."
) {
    val ballColors = listOf(
        BankBlue,
        Mint,
        Coral,
        Sky
    )

    val transition = rememberInfiniteTransition(label = "bouncingBallTransition")

    // Master phase angle [0 .. 2PI]
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phaseAngle"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
            .testTag("bouncing_ball_thinking"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Bouncing Balls Stage
        Box(
            modifier = Modifier
                .height(64.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                ballColors.forEachIndexed { index, color ->
                    // Offset phase for wave-like bouncing
                    val ballPhase = phase + (index * 0.52f)
                    val sine = sin(ballPhase)

                    // Normalized bounce height [0f at floor .. 1f at apex]
                    val bounceNorm = abs(sine)
                    val bounceHeightDp = (bounceNorm * 36f)

                    // Squash & stretch physics
                    // When near floor (bounceNorm < 0.15f), squash: wide and flat
                    // When airborne, stretch: narrow and tall
                    val scaleX = if (bounceNorm < 0.18f) 1.35f - (bounceNorm * 1.5f) else 0.88f + (bounceNorm * 0.12f)
                    val scaleY = if (bounceNorm < 0.18f) 0.68f + (bounceNorm * 1.5f) else 1.16f - (bounceNorm * 0.16f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(28.dp)
                    ) {
                        // Bouncing Ball with squash & stretch
                        Box(
                            modifier = Modifier
                                .offset(y = (-bounceHeightDp).dp)
                                .scale(scaleX, scaleY)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color.White,
                                            color,
                                            color.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )

                        // Floor Shadow directly below the ball
                        val shadowScale = (1.2f - (bounceNorm * 0.65f)).coerceIn(0.4f, 1.4f)
                        val shadowAlpha = (0.55f - (bounceNorm * 0.40f)).coerceIn(0.1f, 0.6f)

                        Canvas(
                            modifier = Modifier
                                .size(width = 24.dp, height = 6.dp)
                                .scale(shadowScale, 1f)
                        ) {
                            drawOval(
                                color = Color.Black.copy(alpha = shadowAlpha),
                                size = size
                            )
                        }
                    }
                }
            }
        }

        // Thinking Text Info
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = subtitle,
                color = Dim,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}
