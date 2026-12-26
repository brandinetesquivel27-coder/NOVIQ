package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.repository.AnimationSpeed
import com.example.data.repository.MotionLevel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlin.math.PI
import kotlin.math.sin

/**
 * Material Design 3 Expressive motion physics & easing curves for Noviq v17.6.5+.
 */
object ExpressiveMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.70f, 0.10f, 1.00f)
    val EmphasizedAccelerate = CubicBezierEasing(0.30f, 0.00f, 0.80f, 0.15f)

    fun spatialFast(speedMultiplier: Float = 1f) = spring<Float>(
        dampingRatio = 0.70f,
        stiffness = 740f * speedMultiplier
    )

    fun spatialDefault(speedMultiplier: Float = 1f) = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = 300f * speedMultiplier
    )

    fun spatialIntOffset(speedMultiplier: Float = 1f) = spring<IntOffset>(
        dampingRatio = 0.88f,
        stiffness = 280f * speedMultiplier
    )

    fun spatialSlow() = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 220f
    )

    fun effectsFast() = tween<Float>(
        durationMillis = 160,
        easing = EmphasizedDecelerate
    )

    fun effectsDefault() = tween<Float>(
        durationMillis = 280,
        easing = EmphasizedDecelerate
    )

    /**
     * Unified M3 Expressive Shared-Axis X + subtle depth scale transition for destinations & sub-tabs.
     */
    fun <S> sharedAxisHorizontal(
        forward: Boolean,
        reduceMotion: Boolean,
        speed: AnimationSpeed = AnimationSpeed.FLUID
    ): ContentTransform {
        if (reduceMotion) {
            return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
        }
        val durationScale = when (speed) {
            AnimationSpeed.FAST -> 0.78f
            AnimationSpeed.FLUID -> 1.0f
            AnimationSpeed.SLOW -> 1.24f
        }
        val enterDur = (300 * durationScale).toInt().coerceIn(160, 460)
        val exitDur = (190 * durationScale).toInt().coerceIn(110, 320)

        val enter = slideInHorizontally(
            initialOffsetX = { if (forward) (it / 10).coerceAtLeast(24) else -(it / 10).coerceAtLeast(24) },
            animationSpec = tween(durationMillis = enterDur, easing = EmphasizedDecelerate)
        ) + fadeIn(
            animationSpec = tween(durationMillis = enterDur, easing = EmphasizedDecelerate)
        ) + scaleIn(
            initialScale = 0.968f,
            animationSpec = tween(durationMillis = enterDur, easing = EmphasizedDecelerate)
        )

        val exit = slideOutHorizontally(
            targetOffsetX = { if (forward) -(it / 12).coerceAtLeast(18) else (it / 12).coerceAtLeast(18) },
            animationSpec = tween(durationMillis = exitDur, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = exitDur, easing = EmphasizedAccelerate)
        ) + scaleOut(
            targetScale = 0.985f,
            animationSpec = tween(durationMillis = exitDur, easing = EmphasizedAccelerate)
        )

        return enter togetherWith exit
    }

    /**
     * Fluid liquid-drop horizontal transition with gentle stretch/depth momentum and silky settle.
     */
    fun <S> liquidDropHorizontal(
        forward: Boolean,
        reduceMotion: Boolean,
        speed: AnimationSpeed = AnimationSpeed.FLUID
    ): ContentTransform {
        if (reduceMotion) {
            return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
        }
        val durationScale = when (speed) {
            AnimationSpeed.FAST -> 0.78f
            AnimationSpeed.FLUID -> 1.0f
            AnimationSpeed.SLOW -> 1.24f
        }
        val enterDur = (340 * durationScale).toInt().coerceIn(180, 500)
        val exitDur = (210 * durationScale).toInt().coerceIn(120, 340)

        val enter = slideInHorizontally(
            initialOffsetX = { if (forward) (it / 7).coerceAtLeast(32) else -(it / 7).coerceAtLeast(32) },
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = if (speed == AnimationSpeed.FAST) 420f else if (speed == AnimationSpeed.SLOW) 220f else 310f
            )
        ) + fadeIn(
            animationSpec = tween(durationMillis = enterDur, easing = EmphasizedDecelerate)
        ) + scaleIn(
            initialScale = 0.942f,
            animationSpec = tween(durationMillis = enterDur, easing = EmphasizedDecelerate)
        )

        val exit = slideOutHorizontally(
            targetOffsetX = { if (forward) -(it / 10).coerceAtLeast(20) else (it / 10).coerceAtLeast(20) },
            animationSpec = tween(durationMillis = exitDur, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = exitDur, easing = EmphasizedAccelerate)
        ) + scaleOut(
            targetScale = 0.972f,
            animationSpec = tween(durationMillis = exitDur, easing = EmphasizedAccelerate)
        )

        return enter togetherWith exit
    }
}

/**
 * Expressive spring press feedback scale using GPU graphicsLayer without relayout.
 */
@Composable
fun Modifier.expressivePressScale(
    pressed: Boolean,
    reduceMotion: Boolean = false,
    pressedScale: Float = 0.965f
): Modifier {
    val glass = LocalLiquidGlassConfig.current
    val effectiveReduce = reduceMotion || glass.motionLevel == MotionLevel.REDUCED
    val scale by animateFloatAsState(
        targetValue = if (pressed && !effectiveReduce) pressedScale else 1f,
        animationSpec = if (effectiveReduce) tween(0) else ExpressiveMotion.spatialFast(),
        label = "expressive_press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * High-craft tactile clickable modifier combining Material ripple feedback with
 * spring GPU press compression — zero layout jitter.
 */
fun Modifier.noviqTactileClickable(
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
    pressedScale: Float = 0.962f,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    this
        .expressivePressScale(
            pressed = pressed && enabled,
            reduceMotion = reduceMotion,
            pressedScale = pressedScale
        )
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            enabled = enabled,
            role = role,
            onClick = onClick
        )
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
 * Seamless edge-to-edge progressive atmospheric fade framing floating header and footer chrome.
 * Uses a smooth multi-stop transparent gradient with zero bounded blur box artifacts.
 */
@Composable
fun ProgressiveBlurScrim(
    isTop: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 72.dp,
    alphaMultiplier: Float = 1f
) {
    val isDark = LocalIsDarkTheme.current
    val base = if (isDark) Color(0xFF01040D) else MaterialTheme.colorScheme.background
    val a = alphaMultiplier.coerceIn(0f, 1f)
    if (a <= 0.01f) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                brush = Brush.verticalGradient(
                    colorStops = if (isTop) {
                        arrayOf(
                            0.0f to Color.Transparent,
                            0.20f to base.copy(alpha = 0.42f * a),
                            0.55f to base.copy(alpha = 0.18f * a),
                            1.0f to Color.Transparent
                        )
                    } else {
                        arrayOf(
                            0.0f to Color.Transparent,
                            0.45f to base.copy(alpha = 0.16f * a),
                            0.80f to base.copy(alpha = 0.38f * a),
                            1.0f to Color.Transparent
                        )
                    }
                )
            )
    )
}

/**
 * Floating pill container adapting seamlessly between clean Material 3 Expressive (default)
 * and frosted Glassmorphism when Liquid Glass mode is enabled.
 */
@Composable
fun ExpressiveFloatingPillBar(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val glassEnabled = LocalLiquidGlassConfig.current.enabled

    val resolvedBg = if (glassEnabled) {
        if (isDark) Color(0xFF0B1C3D).copy(alpha = 0.46f) else Color.White.copy(alpha = 0.68f)
    } else {
        containerColor.copy(alpha = 0.94f)
    }
    val resolvedContentColor = if (glassEnabled) {
        if (isDark) Color.White else Color.Black
    } else {
        if (containerColor.alpha >= 0.7f) {
            if (containerColor.luminance() > 0.45f) Color.Black else Color.White
        } else {
            if (isDark) Color.White else Color.Black
        }
    }
    val rimBorder = if (glassEnabled) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(
                        Color.White.copy(alpha = 0.32f),
                        Color(0xFF7DD3FC).copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.10f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color(0xFF93C5FD).copy(alpha = 0.38f),
                        Color.White.copy(alpha = 0.64f)
                    )
                }
            )
        )
    } else {
        BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f)
        )
    }

    Surface(
        shape = shape,
        color = resolvedBg,
        contentColor = resolvedContentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = rimBorder,
        modifier = modifier.clip(shape)
    ) {
        if (glassEnabled) {
            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.10f else 0.35f),
                            Color.Transparent
                        )
                    )
                ),
                content = content
            )
        } else {
            Box(content = content)
        }
    }
}

/**
 * Silky orbital gradient loader for high-end loading states across Noviq.
 */
@Composable
fun NoviqFluidLoader(
    label: String? = null,
    reduceMotion: Boolean = false,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassConfig.current
    val effectiveReduce = reduceMotion || glass.motionLevel == MotionLevel.REDUCED
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val rotation: Float
    val pulse: Float
    if (effectiveReduce) {
        rotation = 45f
        pulse = 0.5f
    } else {
        val inf = rememberInfiniteTransition(label = "noviq_fluid_loader")
        val r by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "loader_spin"
        )
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "loader_pulse"
        )
        rotation = r
        pulse = p
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = (this.size.minDimension * 0.13f).coerceAtLeast(2.5.dp.toPx())
            drawCircle(
                color = primary.copy(alpha = 0.14f),
                style = Stroke(width = strokePx)
            )
            rotate(degrees = rotation) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            primary.copy(alpha = 0.55f),
                            tertiary,
                            primary
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 250f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            drawCircle(
                color = primary.copy(alpha = 0.35f + 0.45f * pulse),
                radius = this.size.minDimension * (0.11f + 0.04f * pulse)
            )
        }
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Fluid M3 shimmer skeleton block for silky async content loading.
 */
@Composable
fun NoviqShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    reduceMotion: Boolean = false
) {
    val glass = LocalLiquidGlassConfig.current
    val effectiveReduce = reduceMotion || glass.motionLevel == MotionLevel.REDUCED
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    val sweep: Float = if (effectiveReduce) {
        0.5f
    } else {
        val inf = rememberInfiniteTransition(label = "noviq_shimmer")
        val s by inf.animateFloat(
            initialValue = -0.3f,
            targetValue = 1.3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_offset"
        )
        s
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(sweep * 600f, 0f),
                    end = Offset((sweep + 0.45f) * 600f, 220f)
                )
            )
    )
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
