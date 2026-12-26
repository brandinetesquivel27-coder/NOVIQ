package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.audio.NoviqAudioFeedback
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashEaseOutSilk = CubicBezierEasing(0.19f, 1f, 0.22f, 1f)

/**
 * Optimized 60/120 Hz clean luminous breath splash animation using GPU-layer
 * graphicsLayer transforms — zero colliding vector letters or jagged strokes.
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

    LaunchedEffect(visible, reduceMotion) {
        if (!visible) return@LaunchedEffect
        if (reduceMotion) {
            progress.snapTo(1f)
            delay(120L)
            onSplashFinished()
        } else {
            launch { NoviqAudioFeedback.playStartupRhythmicChime() }
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (640 * speedMult).toInt().coerceIn(360, 1050),
                    easing = SplashEaseOutSilk
                )
            )
            delay((110 * speedMult).toLong().coerceIn(60L, 220L))
            onSplashFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)),
        exit = androidx.compose.animation.scaleOut(
            targetScale = 1.12f,
            animationSpec = tween(380, easing = SplashEaseOutSilk)
        ) + fadeOut(tween(360, easing = SplashEaseOutSilk)),
        modifier = modifier.testTag("noviq_splash_overlay")
    ) {
        val primary = MaterialTheme.colorScheme.primary
        val tertiary = MaterialTheme.colorScheme.tertiary
        val bg = MaterialTheme.colorScheme.background

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            // Smooth GPU-backed atmospheric halo backdrop
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = progress.value
                val center = Offset(size.width * 0.5f, size.height * 0.46f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.20f * t),
                            tertiary.copy(alpha = 0.11f * t),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * (0.45f + 0.42f * t)
                    ),
                    center = center,
                    radius = size.minDimension * (0.45f + 0.42f * t)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val t = progress.value
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension * 0.48f

                        // Soft inner luminous bloom behind logo
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primary.copy(alpha = 0.34f * t),
                                    tertiary.copy(alpha = 0.16f * t),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = maxR * (0.55f + 0.45f * t)
                            ),
                            center = center,
                            radius = maxR * (0.55f + 0.45f * t)
                        )

                        // Single silk ripple ring that fades cleanly without visual clutter
                        val ringAlpha = (1f - t).coerceIn(0f, 1f) * 0.55f
                        if (ringAlpha > 0.01f) {
                            drawCircle(
                                color = primary.copy(alpha = ringAlpha),
                                radius = size.minDimension * (0.16f + 0.32f * t),
                                center = center,
                                style = Stroke(width = (2.6f - 1.4f * t).dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.graphicsLayer {
                            val t = progress.value
                            val reveal = ((t - 0.12f) / 0.68f).coerceIn(0f, 1f)
                            val eased = FastOutSlowInEasing.transform(reveal)
                            val scale = 0.82f + 0.18f * eased
                            scaleX = scale
                            scaleY = scale
                            alpha = eased
                        }
                    ) {
                        BreathingNoviqLogo(
                            variant = visualVariant,
                            iconStyle = iconStyle,
                            reduceMotion = reduceMotion,
                            size = 94.dp,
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
                        val reveal = ((progress.value - 0.28f) / 0.62f).coerceIn(0f, 1f)
                        alpha = reveal
                        translationY = (1f - reveal) * 14f
                    }
                )
                Text(
                    text = "Tutor educativo · v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.graphicsLayer {
                        val reveal = ((progress.value - 0.36f) / 0.60f).coerceIn(0f, 1f)
                        alpha = reveal * 0.90f
                        translationY = (1f - reveal) * 10f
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
