package com.example.moneymanager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class LiquidParticle(
    val initialX: Float,
    val initialY: Float,
    val angle: Double,
    val speed: Float,
    val color: Color,
    val radius: Float
)

/**
 * Liquid Delete Effect for Transactions.
 * When delete is initiated:
 * 1. Liquid jelly deformation (horizontal stretch, vertical squash)
 * 2. Suction into a central droplet
 * 3. Dynamic droplet splash / burst outward with colorful particles
 * 4. Smooth vertical collapse to 0dp before invoking onDeleted()
 */
@Composable
fun LiquidDeleteContainer(
    isDeleting: Boolean,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var animationStarted by remember { mutableStateOf(false) }

    // Liquid stretch / squash animatables
    val scaleX = remember { Animatable(1.0f) }
    val scaleY = remember { Animatable(1.0f) }
    val alpha = remember { Animatable(1.0f) }
    val particleProgress = remember { Animatable(0.0f) }
    var showParticles by remember { mutableStateOf(false) }

    // Particles list
    val particles = remember {
        List(24) {
            val angle = Random.nextDouble(0.0, Math.PI * 2)
            val speed = Random.nextFloat() * 140f + 60f
            val color = if (it % 2 == 0) Coral else BankBlue
            val radius = Random.nextFloat() * 4.5f + 2.5f
            LiquidParticle(0f, 0f, angle, speed, color, radius)
        }
    }

    LaunchedEffect(isDeleting) {
        if (isDeleting && !animationStarted) {
            animationStarted = true

            // Phase 1: Jelly stretch & squash
            launch {
                scaleX.animateTo(1.08f, tween(120, easing = FastOutSlowInEasing))
                scaleY.animateTo(0.72f, tween(120, easing = FastOutSlowInEasing))

                // Phase 2: Suction into liquid droplet
                scaleX.animateTo(0.25f, tween(180, easing = FastOutSlowInEasing))
                scaleY.animateTo(0.25f, tween(180, easing = FastOutSlowInEasing))
                alpha.animateTo(0f, tween(140))
            }

            // Phase 3: Particle splash burst
            launch {
                delay(180)
                showParticles = true
                particleProgress.animateTo(1.0f, tween(320, easing = FastOutSlowInEasing))
                showParticles = false

                // Phase 4: Notify deletion
                delay(80)
                onDeleted()
            }
        }
    }

    AnimatedVisibility(
        visible = !animationStarted || alpha.value > 0.05f || showParticles,
        exit = shrinkVertically(
            animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow)
        ),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    this.scaleX = scaleX.value
                    this.scaleY = scaleY.value
                    this.alpha = alpha.value
                },
            contentAlignment = Alignment.Center
        ) {
            content()

            if (showParticles) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { this.alpha = 1f - particleProgress.value * 0.7f }
                ) {
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    val progress = particleProgress.value

                    particles.forEach { p ->
                        val dist = p.speed * progress
                        val px = centerX + cos(p.angle).toFloat() * dist
                        val py = centerY + sin(p.angle).toFloat() * dist
                        val particleAlpha = (1f - progress).coerceIn(0f, 1f)

                        drawCircle(
                            color = p.color.copy(alpha = particleAlpha),
                            radius = p.radius * (1f - progress * 0.5f),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }
    }
}
