package com.example.ui.components

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.WallpaperCategory
import com.example.data.repository.WallpaperPreset
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalVariantPalette
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarSeed(val x: Float, val y: Float, val r: Float, val speed: Float)

private val universeStars = listOf(
    StarSeed(0.12f, 0.14f, 2.2f, 1.0f),
    StarSeed(0.28f, 0.09f, 1.5f, 1.4f),
    StarSeed(0.45f, 0.19f, 2.5f, 0.8f),
    StarSeed(0.67f, 0.11f, 1.8f, 1.2f),
    StarSeed(0.84f, 0.17f, 2.4f, 0.9f),
    StarSeed(0.18f, 0.34f, 1.6f, 1.3f),
    StarSeed(0.56f, 0.31f, 2.1f, 1.1f),
    StarSeed(0.79f, 0.39f, 1.7f, 1.5f),
    StarSeed(0.09f, 0.55f, 2.0f, 0.7f),
    StarSeed(0.36f, 0.58f, 1.4f, 1.2f),
    StarSeed(0.63f, 0.52f, 2.3f, 1.0f),
    StarSeed(0.91f, 0.61f, 1.9f, 1.3f),
    StarSeed(0.22f, 0.76f, 2.2f, 0.9f),
    StarSeed(0.48f, 0.82f, 1.6f, 1.1f),
    StarSeed(0.74f, 0.78f, 2.5f, 0.8f),
    StarSeed(0.88f, 0.89f, 1.8f, 1.4f)
)

@Composable
fun AmbientStudyBackground(
    backgroundStyle: BackgroundStyle,
    wallpaperPreset: WallpaperPreset = WallpaperPreset.NOVIQ_NEON_ORBIT,
    customBackgroundPath: String = "",
    motionLevel: MotionLevel = MotionLevel.FULL,
    reduceMotion: Boolean = motionLevel == MotionLevel.REDUCED,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val palette = LocalVariantPalette.current
    val isDark = LocalIsDarkTheme.current
    val glass = LocalLiquidGlassConfig.current

    val effectiveReduced = reduceMotion || motionLevel == MotionLevel.REDUCED
    val isModerate = motionLevel == MotionLevel.MODERATE
    val speedMult = glass.animationSpeed.durationMultiplier

    val phase = if (effectiveReduced || backgroundStyle == BackgroundStyle.SOLID_CLEAN) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "study_ambient_motion")
        val baseDuration = if (isModerate) 28000 else 18000
        val duration = (baseDuration * speedMult).toInt().coerceIn(7000, 42000)
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ambient_phase"
        )
        animated
    }

    val targetBlurDp = if (glass.enabled) (glass.blurIntensity * 22f) else 0f
    val animatedBlurDp by animateFloatAsState(
        targetValue = targetBlurDp,
        animationSpec = if (effectiveReduced) tween(0) else tween(320),
        label = "bg_blur_dp"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Crossfade(
            targetState = backgroundStyle to wallpaperPreset,
            animationSpec = if (effectiveReduced) tween(0) else tween(380),
            label = "background_style_crossfade"
        ) { (activeStyle, activePreset) ->
            when (activeStyle) {
                BackgroundStyle.SOLID_CLEAN -> Unit

                BackgroundStyle.NOVIQ_NATIVE -> {
                    val neonCyan = Color(0xFF38BDF8)
                    val neonIndigo = Color(0xFF6366F1)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val c1 = Offset(w * (0.24f + 0.05f * cos(phase)), h * (0.18f + 0.04f * sin(phase)))
                        val c2 = Offset(w * (0.78f - 0.05f * sin(phase)), h * (0.78f + 0.04f * cos(phase)))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    neonCyan.copy(alpha = if (isDark) 0.16f else 0.12f),
                                    colorScheme.primary.copy(alpha = 0.09f),
                                    Color.Transparent
                                ),
                                center = c1,
                                radius = w * 0.72f
                            ),
                            center = c1,
                            radius = w * 0.72f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    neonIndigo.copy(alpha = if (isDark) 0.16f else 0.10f),
                                    colorScheme.tertiary.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = c2,
                                radius = w * 0.68f
                            ),
                            center = c2,
                            radius = w * 0.68f
                        )
                    }
                }

                BackgroundStyle.PRELOADED_GALLERY -> {
                    PreloadedWallpaperCanvas(
                        preset = activePreset,
                        phase = phase,
                        isDark = isDark,
                        baseBackground = colorScheme.background,
                        blurDp = if (glass.enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) (animatedBlurDp * 0.25f) else 0f
                    )
                }

                BackgroundStyle.SYSTEM_ANDROID -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f),
                                        colorScheme.background,
                                        colorScheme.secondary.copy(alpha = if (isDark) 0.16f else 0.10f),
                                        colorScheme.tertiary.copy(alpha = if (isDark) 0.18f else 0.12f)
                                    )
                                )
                            )
                    )
                }

                BackgroundStyle.UNIVERSE -> {
                    val cosmicDeep = if (isDark) Color(0xFF060816) else Color(0xFF101836)
                    val nebulaViolet = Color(0xFF7C3AED)
                    val nebulaBlue = Color(0xFF0EA5E9)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        if (isDark) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(cosmicDeep, Color(0xFF0B1026), colorScheme.background)
                                )
                            )
                        } else {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        palette.ambientTop.copy(alpha = 0.28f),
                                        colorScheme.background,
                                        nebulaViolet.copy(alpha = 0.09f)
                                    )
                                )
                            )
                        }

                        val neb1 = Offset(w * (0.28f + 0.07f * cos(phase)), h * (0.25f + 0.05f * sin(phase)))
                        val neb2 = Offset(w * (0.74f - 0.06f * sin(phase)), h * (0.68f + 0.05f * cos(phase)))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(nebulaViolet.copy(alpha = if (isDark) 0.24f else 0.14f), Color.Transparent),
                                center = neb1,
                                radius = w * 0.68f
                            ),
                            center = neb1,
                            radius = w * 0.68f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(nebulaBlue.copy(alpha = if (isDark) 0.20f else 0.12f), Color.Transparent),
                                center = neb2,
                                radius = w * 0.64f
                            ),
                            center = neb2,
                            radius = w * 0.64f
                        )

                        val stars = if (isModerate) universeStars.take(9) else universeStars
                        stars.forEach { star ->
                            val twinkle = 0.4f + 0.6f * ((sin(phase * star.speed + star.x * 10f) + 1f) / 2f)
                            val starColor = if (isDark) Color.White else colorScheme.primary
                            drawCircle(
                                color = starColor.copy(alpha = twinkle * (if (isDark) 0.72f else 0.35f)),
                                radius = star.r.dp.toPx(),
                                center = Offset(w * star.x, h * star.y)
                            )
                        }
                    }
                }

                BackgroundStyle.MATHEMATICS -> {
                    val accent = colorScheme.primary
                    val secondary = colorScheme.tertiary
                    val wavePath = remember { Path() }
                    val wave2 = remember { Path() }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val step = 42.dp.toPx()
                        val gridAlpha = if (isDark) 0.07f else 0.05f
                        var x = 0f
                        while (x < w) {
                            drawLine(
                                color = accent.copy(alpha = gridAlpha),
                                start = Offset(x, 0f),
                                end = Offset(x, h),
                                strokeWidth = 1.dp.toPx()
                            )
                            x += step
                        }
                        var y = 0f
                        while (y < h) {
                            drawLine(
                                color = accent.copy(alpha = gridAlpha),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            y += step
                        }

                        wavePath.reset()
                        val waveMidY = h * 0.34f
                        val amp = 26.dp.toPx()
                        val steps = 40
                        for (i in 0..steps) {
                            val px = w * (i.toFloat() / steps)
                            val py = waveMidY + amp * sin((i * 0.28f) + phase)
                            if (i == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
                        }
                        drawPath(
                            path = wavePath,
                            color = accent.copy(alpha = if (isDark) 0.18f else 0.14f),
                            style = Stroke(width = 2.dp.toPx())
                        )

                        wave2.reset()
                        val wave2Y = h * 0.74f
                        for (i in 0..steps) {
                            val px = w * (i.toFloat() / steps)
                            val py = wave2Y + (amp * 0.8f) * cos((i * 0.24f) - phase)
                            if (i == 0) wave2.moveTo(px, py) else wave2.lineTo(px, py)
                        }
                        drawPath(
                            path = wave2,
                            color = secondary.copy(alpha = if (isDark) 0.16f else 0.12f),
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }
                }

                BackgroundStyle.SCIENCE -> {
                    val primary = colorScheme.primary
                    val teal = Color(0xFF14B8A6)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val atomCenter = Offset(w * 0.52f, h * 0.42f)
                        val r = w * 0.34f
                        val orbitAlpha = if (isDark) 0.18f else 0.13f

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(teal.copy(alpha = if (isDark) 0.18f else 0.12f), Color.Transparent),
                                center = atomCenter,
                                radius = w * 0.55f
                            ),
                            center = atomCenter,
                            radius = w * 0.55f
                        )

                        drawOval(
                            color = primary.copy(alpha = orbitAlpha),
                            topLeft = Offset(atomCenter.x - r, atomCenter.y - r * 0.42f),
                            size = Size(r * 2f, r * 0.84f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        drawOval(
                            color = teal.copy(alpha = orbitAlpha),
                            topLeft = Offset(atomCenter.x - r * 0.42f, atomCenter.y - r),
                            size = Size(r * 0.84f, r * 2f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )

                        val e1 = Offset(
                            atomCenter.x + r * cos(phase),
                            atomCenter.y + (r * 0.42f) * sin(phase)
                        )
                        val e2 = Offset(
                            atomCenter.x + (r * 0.42f) * sin(-phase),
                            atomCenter.y + r * cos(-phase)
                        )
                        drawCircle(color = primary.copy(alpha = 0.55f), radius = 4.5.dp.toPx(), center = e1)
                        drawCircle(color = teal.copy(alpha = 0.55f), radius = 4.5.dp.toPx(), center = e2)
                    }
                }

                BackgroundStyle.CUSTOM_IMAGE -> {
                    val bitmap = remember(customBackgroundPath) {
                        if (customBackgroundPath.isNotBlank() && File(customBackgroundPath).exists()) {
                            runCatching { BitmapFactory.decodeFile(customBackgroundPath) }.getOrNull()
                        } else {
                            null
                        }
                    }
                    if (bitmap != null) {
                        val imageModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && animatedBlurDp > 0.5f) {
                            Modifier.fillMaxSize().blur(animatedBlurDp.dp)
                        } else {
                            Modifier.fillMaxSize()
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Fondo personalizado",
                                contentScale = ContentScale.Crop,
                                modifier = imageModifier
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        colorScheme.background.copy(
                                            alpha = if (isDark) 0.56f else 0.52f
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }

        if (glass.enabled && backgroundStyle != BackgroundStyle.SOLID_CLEAN && backgroundStyle != BackgroundStyle.CUSTOM_IMAGE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.ambientTop.copy(alpha = if (isDark) 0.05f else 0.06f),
                                Color.Transparent,
                                palette.ambientBottom.copy(alpha = if (isDark) 0.05f else 0.04f)
                            )
                        )
                    )
            )
        }

        content()
    }
}

@Composable
fun PreloadedWallpaperCanvas(
    preset: WallpaperPreset,
    phase: Float,
    isDark: Boolean,
    baseBackground: Color,
    blurDp: Float = 0f,
    modifier: Modifier = Modifier
) {
    val c1 = Color(preset.primaryHex)
    val c2 = Color(preset.secondaryHex)
    val c3 = Color(preset.accentHex)
    val mod = if (blurDp > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        modifier.fillMaxSize().blur(blurDp.dp)
    } else {
        modifier.fillMaxSize()
    }

    Canvas(modifier = mod) {
        val w = size.width
        val h = size.height
        val alphaBoost = if (isDark) 0.24f else 0.16f

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    c1.copy(alpha = alphaBoost),
                    baseBackground,
                    c2.copy(alpha = alphaBoost * 0.85f)
                )
            )
        )

        when (preset.category) {
            WallpaperCategory.NOVIQ -> drawNoviqMotif(w, h, phase, c1, c2, c3, isDark)
            WallpaperCategory.PAISAJES -> drawLandscapeMotif(w, h, phase, c1, c2, c3, isDark)
            WallpaperCategory.ARTE -> drawArtMotif(w, h, phase, c1, c2, c3, isDark)
            WallpaperCategory.ANIMALES -> drawAnimalMotif(w, h, phase, c1, c2, c3, isDark)
            WallpaperCategory.MUSICA -> drawMusicMotif(w, h, phase, c1, c2, c3, isDark)
        }
    }
}

private fun DrawScope.drawNoviqMotif(
    w: Float,
    h: Float,
    phase: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    isDark: Boolean
) {
    val center = Offset(w * (0.5f + 0.06f * cos(phase)), h * (0.38f + 0.04f * sin(phase)))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c1.copy(alpha = if (isDark) 0.24f else 0.16f), Color.Transparent),
            center = center,
            radius = w * 0.65f
        ),
        center = center,
        radius = w * 0.65f
    )
    // Translucent N + Q geometric watermark
    val stroke = 3.dp.toPx()
    val nPath = Path().apply {
        moveTo(w * 0.26f, h * 0.56f)
        lineTo(w * 0.26f, h * 0.36f)
        lineTo(w * 0.44f, h * 0.56f)
        lineTo(w * 0.44f, h * 0.36f)
    }
    drawPath(nPath, color = c1.copy(alpha = 0.18f), style = Stroke(width = stroke, cap = StrokeCap.Round))
    val qCenter = Offset(w * 0.66f, h * 0.46f)
    drawCircle(color = c3.copy(alpha = 0.18f), radius = w * 0.11f, center = qCenter, style = Stroke(width = stroke))
    drawLine(
        color = c2.copy(alpha = 0.22f),
        start = Offset(qCenter.x + w * 0.04f, qCenter.y + w * 0.04f),
        end = Offset(qCenter.x + w * 0.13f, qCenter.y + w * 0.13f),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawLandscapeMotif(
    w: Float,
    h: Float,
    phase: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    isDark: Boolean
) {
    // Sun/moon glow
    val sunCenter = Offset(w * 0.72f, h * (0.24f + 0.02f * sin(phase)))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c1.copy(alpha = if (isDark) 0.32f else 0.26f), Color.Transparent),
            center = sunCenter,
            radius = w * 0.35f
        ),
        center = sunCenter,
        radius = w * 0.35f
    )
    // Layered mountain silhouettes
    val ridge1 = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.68f)
        lineTo(w * 0.28f, h * 0.52f)
        lineTo(w * 0.58f, h * 0.65f)
        lineTo(w * 0.84f, h * 0.48f)
        lineTo(w, h * 0.60f)
        lineTo(w, h)
        close()
    }
    drawPath(ridge1, color = c2.copy(alpha = if (isDark) 0.24f else 0.14f))

    val ridge2 = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.78f)
        lineTo(w * 0.36f, h * 0.66f)
        lineTo(w * 0.70f, h * 0.76f)
        lineTo(w, h * 0.68f)
        lineTo(w, h)
        close()
    }
    drawPath(ridge2, color = c3.copy(alpha = if (isDark) 0.26f else 0.16f))
}

private fun DrawScope.drawArtMotif(
    w: Float,
    h: Float,
    phase: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    isDark: Boolean
) {
    val a = if (isDark) 0.22f else 0.15f
    drawCircle(
        brush = Brush.radialGradient(listOf(c1.copy(alpha = a), Color.Transparent)),
        center = Offset(w * (0.2f + 0.08f * cos(phase)), h * 0.25f),
        radius = w * 0.55f
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(c2.copy(alpha = a), Color.Transparent)),
        center = Offset(w * (0.8f - 0.08f * sin(phase)), h * 0.55f),
        radius = w * 0.52f
    )
    drawCircle(
        color = c3.copy(alpha = a * 0.7f),
        radius = w * 0.26f,
        center = Offset(w * 0.5f, h * 0.76f),
        style = Stroke(width = 2.dp.toPx())
    )
}

private fun DrawScope.drawAnimalMotif(
    w: Float,
    h: Float,
    phase: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    isDark: Boolean
) {
    val cx = w * 0.5f
    val cy = h * 0.45f
    val wingAlpha = if (isDark) 0.22f else 0.14f
    val flap = 0.04f * sin(phase)
    // Symmetrical geometric wing/silhouette origami motif
    val leftWing = Path().apply {
        moveTo(cx, cy)
        lineTo(cx - w * 0.34f, cy - h * (0.16f + flap))
        lineTo(cx - w * 0.24f, cy + h * 0.10f)
        close()
    }
    val rightWing = Path().apply {
        moveTo(cx, cy)
        lineTo(cx + w * 0.34f, cy - h * (0.16f + flap))
        lineTo(cx + w * 0.24f, cy + h * 0.10f)
        close()
    }
    drawPath(leftWing, color = c1.copy(alpha = wingAlpha))
    drawPath(rightWing, color = c3.copy(alpha = wingAlpha))
    drawCircle(
        brush = Brush.radialGradient(listOf(c2.copy(alpha = wingAlpha), Color.Transparent)),
        center = Offset(cx, cy),
        radius = w * 0.45f
    )
}

private fun DrawScope.drawMusicMotif(
    w: Float,
    h: Float,
    phase: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    isDark: Boolean
) {
    val lineAlpha = if (isDark) 0.24f else 0.16f
    // Vinyl concentric rings + acoustic soundwave
    val vinylCenter = Offset(w * 0.76f, h * 0.28f)
    listOf(0.14f, 0.22f, 0.30f).forEachIndexed { idx, factor ->
        drawCircle(
            color = (if (idx % 2 == 0) c1 else c3).copy(alpha = lineAlpha * 0.75f),
            radius = w * factor,
            center = vinylCenter,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
    val wave = Path()
    val midY = h * 0.70f
    val amp = 22.dp.toPx()
    val steps = 36
    for (i in 0..steps) {
        val px = w * (i.toFloat() / steps)
        val py = midY + amp * sin(i * 0.35f + phase) * cos(i * 0.12f)
        if (i == 0) wave.moveTo(px, py) else wave.lineTo(px, py)
    }
    drawPath(wave, color = c2.copy(alpha = lineAlpha), style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
}
