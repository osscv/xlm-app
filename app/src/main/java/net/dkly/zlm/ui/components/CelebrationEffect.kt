package net.dkly.zlm.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    val startX: Float,
    val startY: Float,
    val velocityX: Float,
    val velocityY: Float,
    val color: Color,
    val size: Float,
    val rotation: Float
)

@Composable
fun CelebrationEffect(
    isVisible: Boolean,
    color: Color,
    onAnimationEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val animationProgress = remember { Animatable(0f) }
    val particles = remember {
        List(50) {
            val angle = Random.nextFloat() * 2 * Math.PI.toFloat()
            val speed = Random.nextFloat() * 800 + 400
            Particle(
                startX = 0.5f,
                startY = 0.5f,
                velocityX = cos(angle) * speed,
                velocityY = sin(angle) * speed - 200, // Bias upward
                color = listOf(
                    color,
                    color.copy(alpha = 0.8f),
                    Color(0xFFFFD700), // Gold
                    Color(0xFFFF6B6B), // Coral
                    Color(0xFF4ECDC4), // Teal
                    Color(0xFFFFE66D), // Yellow
                ).random(),
                size = Random.nextFloat() * 12 + 6,
                rotation = Random.nextFloat() * 360
            )
        }
    }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            animationProgress.snapTo(0f)
            animationProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 1500,
                    easing = LinearEasing
                )
            )
            onAnimationEnd()
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val progress = animationProgress.value
        val gravity = 1500f
        val time = progress * 1.5f

        particles.forEach { particle ->
            val x = size.width * particle.startX + particle.velocityX * time
            val y = size.height * particle.startY + particle.velocityY * time + 0.5f * gravity * time * time

            // Fade out as animation progresses
            val alpha = (1f - progress).coerceIn(0f, 1f)

            if (y < size.height + 50 && y > -50 && x > -50 && x < size.width + 50) {
                drawCircle(
                    color = particle.color.copy(alpha = alpha * particle.color.alpha),
                    radius = particle.size * (1f - progress * 0.5f),
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
fun ConfettiEffect(
    isVisible: Boolean,
    color: Color,
    onAnimationEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val animationProgress = remember { Animatable(0f) }
    val confetti = remember {
        List(30) {
            ConfettiPiece(
                startX = Random.nextFloat(),
                delay = Random.nextFloat() * 0.3f,
                speed = Random.nextFloat() * 300 + 200,
                wobble = Random.nextFloat() * 100 + 50,
                wobbleSpeed = Random.nextFloat() * 10 + 5,
                color = listOf(
                    color,
                    color.copy(alpha = 0.7f),
                    Color(0xFFFFD700),
                    Color(0xFFFF6B6B),
                    Color(0xFF4ECDC4),
                    Color(0xFFFFE66D),
                    Color(0xFFFF9FF3),
                ).random(),
                size = Random.nextFloat() * 10 + 5
            )
        }
    }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            animationProgress.snapTo(0f)
            animationProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 2000,
                    easing = LinearEasing
                )
            )
            onAnimationEnd()
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val progress = animationProgress.value

        confetti.forEach { piece ->
            val adjustedProgress = ((progress - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
            if (adjustedProgress > 0f) {
                val y = -50f + adjustedProgress * (size.height + 100)
                val wobbleOffset = sin(adjustedProgress * piece.wobbleSpeed * Math.PI.toFloat()) * piece.wobble
                val x = size.width * piece.startX + wobbleOffset

                val alpha = if (adjustedProgress > 0.7f) {
                    (1f - (adjustedProgress - 0.7f) / 0.3f)
                } else 1f

                drawRect(
                    color = piece.color.copy(alpha = alpha),
                    topLeft = Offset(x - piece.size / 2, y - piece.size / 2),
                    size = androidx.compose.ui.geometry.Size(piece.size, piece.size * 1.5f)
                )
            }
        }
    }
}

private data class ConfettiPiece(
    val startX: Float,
    val delay: Float,
    val speed: Float,
    val wobble: Float,
    val wobbleSpeed: Float,
    val color: Color,
    val size: Float
)

@Composable
fun ScaleInEffect(
    isVisible: Boolean,
    onAnimationEnd: () -> Unit,
    content: @Composable () -> Unit
) {
    val scale = remember { Animatable(0f) }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            launch {
                scale.snapTo(0f)
                scale.animateTo(
                    targetValue = 1.2f,
                    animationSpec = tween(200, easing = FastOutSlowInEasing)
                )
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(100, easing = FastOutSlowInEasing)
                )
                onAnimationEnd()
            }
        }
    }

    if (isVisible || scale.value > 0f) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
            ) {
                content()
            }
        }
    }
}
