package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.NoviqAudioFeedback
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashEaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Optimized 60/120 Hz expanding luminous point splash animation using GPU-layer
 * graphicsLayer transforms and pre-allocated Paths to eliminate relayout/GC frames.
 */
@Composable
fun NoviqSplashMorphOverlay(
    visible: Boolean,
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speedMult = LocalLiquidGlassConfig.current.animationSpeed.durationMultiplier
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val reusableNPath = remember { Path() }

    LaunchedEffect(visible, reduceMotion) {
        if (!visible) return@LaunchedEffect
        if (reduceMotion) {
            progress.snapTo(1f)
            delay(180L)
            onSplashFinished()
        } else {
            launch { NoviqAudioFeedback.playStartupRhythmicChime() }
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (860 * speedMult).toInt().coerceIn(450, 1400),
                    easing = SplashEaseOutExpo
                )
            )
            delay((200 * speedMult).toLong().coerceIn(100L, 420L))
            onSplashFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(260, easing = SplashEaseOutExpo)),
        modifier = modifier
    ) {
        val neonCyan = Color(0xFF38BDF8)
        val neonIndigo = Color(0xFF818CF8)
        val bg = MaterialTheme.colorScheme.background
        val primary = MaterialTheme.colorScheme.primary

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            // Smooth GPU-backed radial glow backdrop without recreating Brush during layout
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = progress.value
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            neonCyan.copy(alpha = 0.16f * t),
                            neonIndigo.copy(alpha = 0.10f * t),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height * 0.46f),
                        radius = size.minDimension * 0.72f
                    )
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(176.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val t = progress.value
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val center = Offset(cx, cy)

                        val dotRadius = if (t < 0.35f) {
                            (size.minDimension * 0.03f) + (t / 0.35f) * (size.minDimension * 0.28f)
                        } else {
                            (size.minDimension * 0.31f) + ((t - 0.35f) / 0.65f) * (size.minDimension * 0.16f)
                        }

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    neonCyan.copy(alpha = (0.52f * (1f - t * 0.35f)).coerceIn(0f, 0.7f)),
                                    neonIndigo.copy(alpha = 0.24f * t),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = dotRadius * 1.45f
                            ),
                            center = center,
                            radius = dotRadius * 1.45f
                        )

                        drawCircle(
                            color = neonCyan.copy(alpha = (1f - t).coerceIn(0f, 0.75f)),
                            radius = (size.minDimension * 0.08f) + (size.minDimension * 0.42f * t),
                            style = Stroke(width = 3.dp.toPx())
                        )

                        val letterAlpha = ((t - 0.18f) / 0.38f).coerceIn(0f, 1f) *
                            (1f - ((t - 0.72f) / 0.28f).coerceIn(0f, 1f))
                        if (letterAlpha > 0.01f) {
                            val strokeW = 4.5.dp.toPx()
                            val nLeft = cx - 32.dp.toPx()
                            val nRight = cx - 4.dp.toPx()
                            val topY = cy - 18.dp.toPx()
                            val botY = cy + 18.dp.toPx()
                            reusableNPath.reset()
                            reusableNPath.moveTo(nLeft, botY)
                            reusableNPath.lineTo(nLeft, topY)
                            reusableNPath.lineTo(nRight, botY)
                            reusableNPath.lineTo(nRight, topY)

                            drawPath(
                                path = reusableNPath,
                                color = neonCyan.copy(alpha = letterAlpha),
                                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            val qCenter = Offset(cx + 21.dp.toPx(), cy)
                            drawCircle(
                                color = primary.copy(alpha = letterAlpha),
                                radius = 16.dp.toPx(),
                                center = qCenter,
                                style = Stroke(width = strokeW)
                            )
                            drawLine(
                                color = neonIndigo.copy(alpha = letterAlpha),
                                start = Offset(qCenter.x + 5.dp.toPx(), qCenter.y + 5.dp.toPx()),
                                end = Offset(qCenter.x + 17.dp.toPx(), qCenter.y + 17.dp.toPx()),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.graphicsLayer {
                            val badgeReveal = ((progress.value - 0.42f) / 0.58f).coerceIn(0f, 1f)
                            val scale = 0.70f + 0.30f * badgeReveal
                            scaleX = scale
                            scaleY = scale
                            alpha = badgeReveal
                        }
                    ) {
                        BreathingNoviqLogo(
                            variant = visualVariant,
                            iconStyle = iconStyle,
                            reduceMotion = reduceMotion,
                            size = 92.dp,
                            cornerRadius = 26.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "NOVIQ",
                    style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 5.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.graphicsLayer {
                        alpha = ((progress.value - 0.50f) / 0.50f).coerceIn(0f, 1f)
                    }
                )
                Text(
                    text = "Tutor educativo · v17.6.3 Onyx",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.graphicsLayer {
                        alpha = ((progress.value - 0.55f) / 0.45f).coerceIn(0f, 1f) * 0.9f
                    }
                )
            }
        }
    }
}

/**
 * Soft expanding concentric water-drop / luminous wave ripple animation
 * displayed while Noviq is thinking or receiving a response.
 */
@Composable
fun WaterDropRippleIndicator(
    isActive: Boolean,
    reduceMotion: Boolean,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val speedMult = LocalLiquidGlassConfig.current.animationSpeed.durationMultiplier
    val primary = MaterialTheme.colorScheme.primary
    val neonCyan = Color(0xFF38BDF8)

    val phase = if (!isActive || reduceMotion) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "water_drop_ripple")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1400 * speedMult).toInt().coerceIn(700, 2400),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "ripple_phase"
        )
        anim
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = this.size.minDimension / 2f
            val r1 = maxR * (0.28f + 0.72f * phase)
            val a1 = (1f - phase).coerceIn(0f, 1f) * 0.65f

            val phase2 = (phase + 0.5f) % 1f
            val r2 = maxR * (0.28f + 0.72f * phase2)
            val a2 = (1f - phase2).coerceIn(0f, 1f) * 0.50f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(neonCyan.copy(alpha = 0.24f), Color.Transparent)
                ),
                radius = maxR * 0.85f
            )
            drawCircle(
                color = neonCyan.copy(alpha = a1),
                radius = r1,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = primary.copy(alpha = a2),
                radius = r2,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = primary,
                radius = maxR * 0.24f
            )
        }
    }
}
