package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.repository.MotionLevel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlin.math.PI
import kotlin.math.sin

/**
 * Material Design 3 Expressive motion physics tokens for Noviq v15.1.
 */
object ExpressiveMotion {
    fun spatialFast() = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 720f
    )

    fun spatialDefault() = spring<Float>(
        dampingRatio = 0.76f,
        stiffness = 460f
    )

    fun spatialSlow() = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 300f
    )

    fun effectsFast() = tween<Float>(
        durationMillis = 160,
        easing = FastOutSlowInEasing
    )

    fun effectsDefault() = tween<Float>(
        durationMillis = 260,
        easing = FastOutSlowInEasing
    )
}

/**
 * Expressive spring press feedback scale using GPU graphicsLayer without relayout.
 */
@Composable
fun Modifier.expressivePressScale(
    pressed: Boolean,
    reduceMotion: Boolean = false
): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.965f else 1f,
        animationSpec = if (reduceMotion) tween(0) else ExpressiveMotion.spatialFast(),
        label = "expressive_press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Smooth progressive edge alpha mask so scrollable lists gently dissolve at top and bottom edges
 * instead of clipping abruptly against floating bars.
 */
fun Modifier.progressiveEdgeMask(
    topFadeDp: Dp = 26.dp,
    bottomFadeDp: Dp = 30.dp
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val height = size.height
        if (height > 1f) {
            val topFraction = (topFadeDp.toPx() / height).coerceIn(0f, 0.22f)
            val bottomFraction = (bottomFadeDp.toPx() / height).coerceIn(0f, 0.24f)
            if (topFraction > 0.002f || bottomFraction > 0.002f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        topFraction to Color.Black,
                        (1f - bottomFraction) to Color.Black,
                        1f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
        }
    }

/**
 * Progressive top/bottom soft blur haze backdrop placed behind floating headers or bottom docks.
 * Combines GPU RenderEffect blur (Android 12+) with a stepped frosted surface veil.
 */
@Composable
fun ProgressiveBlurScrim(
    isTop: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 84.dp
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceColor = MaterialTheme.colorScheme.background
    val accentColor = MaterialTheme.colorScheme.primary

    val gradientColors = if (isTop) {
        listOf(
            surfaceColor.copy(alpha = if (isDark) 0.94f else 0.96f),
            surfaceColor.copy(alpha = if (isDark) 0.72f else 0.78f),
            surfaceColor.copy(alpha = if (isDark) 0.26f else 0.30f),
            Color.Transparent
        )
    } else {
        listOf(
            Color.Transparent,
            surfaceColor.copy(alpha = if (isDark) 0.28f else 0.32f),
            surfaceColor.copy(alpha = if (isDark) 0.76f else 0.80f),
            surfaceColor.copy(alpha = if (isDark) 0.95f else 0.97f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height * 0.78f)
                    .blur(20.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = if (isTop) {
                                listOf(
                                    surfaceColor.copy(alpha = 0.62f),
                                    accentColor.copy(alpha = if (isDark) 0.08f else 0.05f),
                                    Color.Transparent
                                )
                            } else {
                                listOf(
                                    Color.Transparent,
                                    accentColor.copy(alpha = if (isDark) 0.08f else 0.05f),
                                    surfaceColor.copy(alpha = 0.64f)
                                )
                            }
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(gradientColors))
        )
    }
}

/**
 * Material Design 3 Expressive floating pill container for top bars and docked control bars.
 */
@Composable
fun ExpressiveFloatingPillBar(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(30.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedContentColor = if (containerColor.alpha >= 0.7f) {
        if (containerColor.luminance() > 0.45f) Color.Black else Color.White
    } else {
        if (isDark) Color.White else Color.Black
    }

    val effectiveAlpha = 0.96f
    val borderTop = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.96f)
    val borderBottom = if (isDark) {
        Color.Black.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Surface(
        shape = shape,
        color = containerColor.copy(alpha = effectiveAlpha),
        contentColor = resolvedContentColor,
        tonalElevation = 3.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(borderTop, borderBottom))
        ),
        modifier = modifier.shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = if (isDark) Color.Black.copy(alpha = 0.55f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            spotColor = Color.Black.copy(alpha = 0.22f)
        )
    ) {
        Box(content = content)
    }
}

/**
 * Material Design 3 Expressive wavy progress indicator (inspired by M3 Expressive Audio/Timer wave)
 * with pre-allocated Path for smooth 60/120 Hz rendering.
 */
@Composable
fun ExpressiveWavyLinearProgressBar(
    progress: Float,
    isWarning: Boolean = false,
    animateWave: Boolean = true,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp
) {
    val glass = LocalLiquidGlassConfig.current
    val effectiveReduce = reduceMotion || glass.motionLevel == MotionLevel.REDUCED
    val clampedProgress = progress.coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = if (effectiveReduce) tween(0) else ExpressiveMotion.spatialDefault(),
        label = "expressive_wavy_progress"
    )

    val phase = if (!animateWave || effectiveReduce || animatedProgress <= 0.01f) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "expressive_wave_phase")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase_angle"
        )
        value
    }

    val activeStart = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val activeEnd = if (isWarning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val dotColor = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    val reusablePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val centerY = size.height / 2f
        val strokePx = 4.dp.toPx()
        val pad = strokePx
        val usableWidth = (size.width - pad * 2f).coerceAtLeast(1f)
        val activeEndX = pad + usableWidth * animatedProgress

        // Inactive smooth track behind / after the active wave
        drawLine(
            color = trackColor,
            start = Offset(activeEndX.coerceAtLeast(pad), centerY),
            end = Offset(size.width - pad, centerY),
            strokeWidth = strokePx * 0.78f,
            cap = StrokeCap.Round
        )

        // End stop dot (M3 Expressive stop indicator)
        drawCircle(
            color = dotColor.copy(alpha = 0.55f),
            radius = strokePx * 0.52f,
            center = Offset(size.width - pad, centerY)
        )

        if (animatedProgress > 0.005f) {
            val amplitude = (size.height * 0.24f).coerceAtMost(3.4.dp.toPx())
            val waveLength = 22.dp.toPx()
            val step = 3.dp.toPx().coerceAtLeast(2f)

            reusablePath.reset()
            var x = pad
            var first = true
            while (x <= activeEndX) {
                val t = ((x - pad) / waveLength) * (2f * PI.toFloat())
                // Taper amplitude gently near ends for clean rounded connection
                val edgeTaper = ((activeEndX - x) / 10.dp.toPx()).coerceIn(0.25f, 1f)
                val y = centerY + sin(t - phase) * amplitude * edgeTaper
                if (first) {
                    reusablePath.moveTo(x, y)
                    first = false
                } else {
                    reusablePath.lineTo(x, y)
                }
                x += step
            }
            val finalY = centerY + sin((((activeEndX - pad) / waveLength) * (2f * PI.toFloat())) - phase) * amplitude * 0.25f
            reusablePath.lineTo(activeEndX, finalY)

            drawPath(
                path = reusablePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(activeStart, activeEnd),
                    startX = pad,
                    endX = (pad + usableWidth)
                ),
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Luminous head indicator
            drawCircle(
                color = activeEnd,
                radius = strokePx * 0.72f,
                center = Offset(activeEndX, finalY)
            )
        }
    }
}
