package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.repository.AnimeCompanionPose
import com.example.data.repository.AnimeSceneStyle
import com.example.data.repository.DailyAnimeCompanion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val OrganicBreathEasing = CubicBezierEasing(0.37f, 0.0f, 0.63f, 1.0f)

/**
 * High-detail Live2D-inspired anime stage powered by full cel-shaded studio portraits
 * (zero basic geometric character shapes), organic non-harmonic breathing & 3D head sway,
 * calibrated feathered natural blinking and occasional winking, luminous atmospheric bokeh,
 * and integrated top/bottom scene blur framing.
 */
@Composable
fun AnimeMotivationCanvas(
    companion: DailyAnimeCompanion,
    pose: AnimeCompanionPose,
    sceneStyle: AnimeSceneStyle,
    reduceMotion: Boolean,
    tapReactionNonce: Int,
    modifier: Modifier = Modifier
) {
    val loopPhase: Float
    val breathPhase: Float
    val swayPhase: Float
    val sheenPhase: Float

    if (reduceMotion) {
        loopPhase = 0.12f
        breathPhase = 0.5f
        swayPhase = 0.5f
        sheenPhase = 0.5f
    } else {
        val inf = rememberInfiniteTransition(label = "noviq_anime_live2d_stage")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8300, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "live2d_eye_particle_loop"
        )
        val b by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3300, easing = OrganicBreathEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "live2d_organic_breath"
        )
        val s by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5300, easing = OrganicBreathEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "live2d_organic_sway"
        )
        val l by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "live2d_rim_sheen"
        )
        loopPhase = p
        breathPhase = b
        swayPhase = s
        sheenPhase = l
    }

    val tapBurst = remember { Animatable(0f) }
    LaunchedEffect(tapReactionNonce, reduceMotion) {
        if (tapReactionNonce > 0 && !reduceMotion) {
            tapBurst.snapTo(1f)
            tapBurst.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 240f)
            )
        }
    }

    // Smooth Pose-Driven Camera & Posture Expression Targets
    val poseZoomTarget = when (pose) {
        AnimeCompanionPose.WARM_GREETING -> 1.02f
        AnimeCompanionPose.PLAYFUL_WINK -> 1.035f
        AnimeCompanionPose.ENCOURAGING_FIST -> 1.055f
        AnimeCompanionPose.HAND_OVER_HEART -> 1.025f
        AnimeCompanionPose.SERENE_FOCUS -> 1.0f
    }
    val poseTiltDegTarget = when (pose) {
        AnimeCompanionPose.WARM_GREETING -> -0.9f
        AnimeCompanionPose.PLAYFUL_WINK -> 1.6f
        AnimeCompanionPose.ENCOURAGING_FIST -> -1.4f
        AnimeCompanionPose.HAND_OVER_HEART -> 0.8f
        AnimeCompanionPose.SERENE_FOCUS -> 0.0f
    }
    val poseYawDegTarget = when (pose) {
        AnimeCompanionPose.WARM_GREETING -> -2.2f
        AnimeCompanionPose.PLAYFUL_WINK -> 2.8f
        AnimeCompanionPose.ENCOURAGING_FIST -> -1.8f
        AnimeCompanionPose.HAND_OVER_HEART -> 1.6f
        AnimeCompanionPose.SERENE_FOCUS -> 0.0f
    }

    val poseZoom by animateFloatAsState(
        targetValue = poseZoomTarget,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.78f, stiffness = 280f),
        label = "pose_zoom"
    )
    val poseTiltDeg by animateFloatAsState(
        targetValue = poseTiltDegTarget,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.76f, stiffness = 260f),
        label = "pose_tilt"
    )
    val poseYawDeg by animateFloatAsState(
        targetValue = poseYawDegTarget,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.76f, stiffness = 260f),
        label = "pose_yaw"
    )

    // Calibrated smooth blink & occasional wink curves (0f open -> 1f softly closed)
    val blinkClosure = remember(loopPhase, reduceMotion) {
        if (reduceMotion) 0f else computeSmoothEyePulse(loopPhase, start = 0.24f, peak = 0.256f, end = 0.274f)
    }
    val periodicWinkClosure = remember(loopPhase, reduceMotion, pose, tapBurst.value) {
        if (reduceMotion) {
            0f
        } else {
            val cycleWink = computeSmoothEyePulse(loopPhase, start = 0.62f, peak = 0.675f, end = 0.735f)
            val tapWink = (tapBurst.value * 1.15f).coerceIn(0f, 1f)
            val poseWink = if (pose == AnimeCompanionPose.PLAYFUL_WINK) {
                computeSmoothEyePulse(loopPhase, start = 0.06f, peak = 0.13f, end = 0.20f)
                    .coerceAtLeast(cycleWink)
            } else {
                cycleWink
            }
            max(poseWink, tapWink)
        }
    }

    val density = LocalDensity.current
    val painter = painterResource(id = companion.portraitRes)
    val lashPathLeft = remember { Path() }
    val lashPathRight = remember { Path() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("anime_motivation_scene")
    ) {
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val aspect = companion.portraitAspectRatio.coerceIn(0.5f, 1.0f)

        // Exact ContentScale.Crop dimensions anchored cleanly so head + Noviq chest logo remain ideal
        val drawWidth: Float
        val drawHeight: Float
        if (containerW / containerH > aspect) {
            drawWidth = containerW
            drawHeight = containerW / aspect
        } else {
            drawHeight = containerH
            drawWidth = containerH * aspect
        }
        val drawLeft = (containerW - drawWidth) * 0.5f
        // Slight upper focal bias (~18% from top crop) keeps hair crown & upper chest Noviq emblem balanced above subtitle
        val drawTop = (containerH - drawHeight) * 0.18f

        val breathWave = sin(breathPhase * PI).toFloat()
        val swayWave = (swayPhase - 0.5f) * 2f
        val sheenWave = (sheenPhase - 0.5f) * 2f
        val harmonicNod = sin((loopPhase * 2f + 0.2f) * PI).toFloat()

        val liveScaleX = poseZoom * (1f + breathWave * 0.011f + tapBurst.value * 0.028f)
        val liveScaleY = poseZoom * (1f + breathWave * 0.018f + tapBurst.value * 0.032f)
        val liveTranslationY = if (reduceMotion) 0f else {
            (-breathWave * 5.2f - tapBurst.value * 11f) * density.density
        }
        val liveTranslationX = if (reduceMotion) 0f else {
            (swayWave * 3.8f + harmonicNod * 1.4f) * density.density
        }
        val liveRotZ = if (reduceMotion) poseTiltDeg else poseTiltDeg + swayWave * 1.45f + tapBurst.value * 2.1f
        val liveRotY = if (reduceMotion) poseYawDeg else poseYawDeg + sheenWave * 2.6f
        val liveRotX = if (reduceMotion) 0f else breathWave * 1.15f + tapBurst.value * 2.2f

        // Layer 0: Studio Atmospheric Backdrop + Ambient Radial Glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(sceneStyle.backdropTop, sceneStyle.backdropBottom)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        sceneStyle.primaryGlow.copy(alpha = 0.30f + 0.08f * breathWave + tapBurst.value * 0.14f),
                        sceneStyle.secondaryGlow.copy(alpha = 0.15f + 0.05f * sheenPhase),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.40f),
                    radius = size.minDimension * 0.68f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.40f),
                radius = size.minDimension * 0.68f
            )
        }

        // Layer 1: Rim-Lit Soft Backlight Silhouette Aura behind hero portrait (GPU Blur API 31+)
        val rimModifier = Modifier
            .requiredSize(
                width = with(density) { (drawWidth * 1.045f).toDp() },
                height = with(density) { (drawHeight * 1.045f).toDp() }
            )
            .offset {
                IntOffset(
                    x = (drawLeft - drawWidth * 0.0225f).roundToInt(),
                    y = (drawTop - drawHeight * 0.0225f).roundToInt()
                )
            }
            .graphicsLayer {
                scaleX = liveScaleX * 1.02f
                scaleY = liveScaleY * 1.02f
                translationX = liveTranslationX
                translationY = liveTranslationY
                rotationZ = liveRotZ
                rotationX = liveRotX
                transformOrigin = TransformOrigin(0.5f, 0.72f)
            }
            .alpha(0.32f + 0.10f * breathWave + tapBurst.value * 0.18f)
            .let { base ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    base.blur(18.dp)
                } else {
                    base
                }
            }

        Image(
            painter = painter,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(sceneStyle.primaryGlow, BlendMode.SrcAtop),
            modifier = rimModifier
        )

        // Layer 2: Coordinate-Locked Live2D Illustrated Character + Feathered Eye Blink/Wink
        Box(
            modifier = Modifier
                .requiredSize(
                    width = with(density) { drawWidth.toDp() },
                    height = with(density) { drawHeight.toDp() }
                )
                .offset {
                    IntOffset(drawLeft.roundToInt(), drawTop.roundToInt())
                }
                .graphicsLayer {
                    scaleX = liveScaleX
                    scaleY = liveScaleY
                    translationX = liveTranslationX
                    translationY = liveTranslationY
                    rotationZ = liveRotZ
                    rotationY = liveRotY
                    rotationX = liveRotX
                    cameraDistance = 18f * density.density
                    transformOrigin = TransformOrigin(0.5f, 0.76f)
                }
        ) {
            Image(
                painter = painter,
                contentDescription = "${companion.displayName}, compañero anime de Noviq",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Exact image-space calibrated organic blink & wink (invisible when eyes are open)
            if (blinkClosure > 0.02f || periodicWinkClosure > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftClosure = blinkClosure
                    val rightClosure = max(blinkClosure, periodicWinkClosure)
                    val cal = companion.eyeCalibration
                    val eyeSpanPx = size.width * cal.eyeWidthNorm

                    if (leftClosure > 0.02f) {
                        drawFeatheredAnimeEyelid(
                            cx = size.width * cal.leftEyeX,
                            cy = size.height * cal.leftEyeY,
                            eyeSpanPx = eyeSpanPx,
                            closure = leftClosure,
                            skinColor = cal.eyelidSkinColor,
                            lashColor = cal.lashColor,
                            lashPath = lashPathLeft,
                            isHappyWink = false
                        )
                    }
                    if (rightClosure > 0.02f) {
                        drawFeatheredAnimeEyelid(
                            cx = size.width * cal.rightEyeX,
                            cy = size.height * cal.rightEyeY,
                            eyeSpanPx = eyeSpanPx,
                            closure = rightClosure,
                            skinColor = cal.eyelidSkinColor,
                            lashColor = cal.lashColor,
                            lashPath = lashPathRight,
                            isHappyWink = periodicWinkClosure > blinkClosure
                        )
                    }
                }
            }
        }

        // Layer 3: Soft Atmospheric Studio Light Sweep + Luminous Bokeh Motes (no rigid shapes)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            // Subtle diagonal ambient light sweep across hair/shoulders
            val beamShift = sheenWave * w * 0.16f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        sceneStyle.primaryGlow.copy(alpha = 0.07f + tapBurst.value * 0.08f),
                        Color.White.copy(alpha = 0.045f + tapBurst.value * 0.06f),
                        Color.Transparent
                    ),
                    start = Offset(cx - w * 0.45f + beamShift, 0f),
                    end = Offset(cx + w * 0.35f + beamShift, h * 0.72f)
                )
            )

            // Soft radial glowing atmospheric motes (zero squares/rectangles)
            for (i in 0 until 12) {
                val sp = (loopPhase + i * 0.083f) % 1f
                val px = cx + cos(i * 1.37f + loopPhase * 1.6f) * size.minDimension * (0.30f + (i % 3) * 0.11f)
                val py = h * 0.88f - sp * h * 0.76f
                val alpha = sin(sp * PI).toFloat().coerceIn(0f, 1f) * (0.48f + tapBurst.value * 0.38f)
                val glowR = size.minDimension * (0.016f + (i % 4) * 0.005f)
                val tint = if (i % 2 == 0) sceneStyle.primaryGlow else sceneStyle.secondaryGlow

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = alpha * 0.90f),
                            tint.copy(alpha = alpha * 0.48f),
                            Color.Transparent
                        ),
                        center = Offset(px, py),
                        radius = glowR
                    ),
                    radius = glowR,
                    center = Offset(px, py)
                )
            }

            // Extra gentle interactive sparkle glint ring on tap
            if (tapBurst.value > 0.04f) {
                val burstR = size.minDimension * (0.28f + (1f - tapBurst.value) * 0.22f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            sceneStyle.primaryGlow.copy(alpha = tapBurst.value * 0.26f),
                            Color.Transparent
                        ),
                        center = Offset(cx, h * 0.36f),
                        radius = burstR
                    ),
                    radius = burstR,
                    center = Offset(cx, h * 0.36f)
                )
            }
        }

        // Layer 4: Integrated Top & Bottom Scene Blur + Smooth Gradient Vignette Framing
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(92.dp)
                .let { mod ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        mod.blur(10.dp)
                    } else {
                        mod
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            sceneStyle.backdropTop.copy(alpha = 0.78f),
                            sceneStyle.backdropTop.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(176.dp)
                .let { mod ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        mod.blur(12.dp)
                    } else {
                        mod
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            sceneStyle.backdropBottom.copy(alpha = 0.56f),
                            sceneStyle.backdropBottom.copy(alpha = 0.92f)
                        )
                    )
                )
            }
        }
    }
}

private fun computeSmoothEyePulse(
    phase: Float,
    start: Float,
    peak: Float,
    end: Float
): Float {
    if (phase <= start || phase >= end) return 0f
    val norm = if (phase < peak) {
        (phase - start) / (peak - start).coerceAtLeast(0.001f)
    } else {
        1f - ((phase - peak) / (end - peak).coerceAtLeast(0.001f))
    }
    val clamped = norm.coerceIn(0f, 1f)
    return sin(clamped * PI * 0.5).toFloat()
}

private fun DrawScope.drawFeatheredAnimeEyelid(
    cx: Float,
    cy: Float,
    eyeSpanPx: Float,
    closure: Float,
    skinColor: Color,
    lashColor: Color,
    lashPath: Path,
    isHappyWink: Boolean
) {
    val c = closure.coerceIn(0f, 1f)
    // Soft skin-tone radial feather confined tightly over the open eye iris without spilling over hair bangs
    val veilRadius = eyeSpanPx * (0.52f + 0.16f * c)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                skinColor.copy(alpha = c * 0.97f),
                skinColor.copy(alpha = c * 0.88f),
                skinColor.copy(alpha = c * 0.42f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = veilRadius
        ),
        radius = veilRadius,
        center = Offset(cx, cy)
    )

    if (c > 0.25f) {
        val lineAlpha = ((c - 0.25f) / 0.75f).coerceIn(0f, 1f)
        val halfW = eyeSpanPx * 0.44f
        val archLift = if (isHappyWink) -eyeSpanPx * 0.20f else eyeSpanPx * 0.08f
        lashPath.reset()
        lashPath.moveTo(cx - halfW, cy + eyeSpanPx * 0.02f)
        lashPath.quadraticTo(
            cx,
            cy + archLift,
            cx + halfW,
            cy + eyeSpanPx * 0.02f
        )
        drawPath(
            path = lashPath,
            color = lashColor.copy(alpha = lineAlpha * 0.92f),
            style = Stroke(
                width = (eyeSpanPx * 0.075f).coerceIn(2.0f, 4.4f),
                cap = StrokeCap.Round
            )
        )
    }
}
