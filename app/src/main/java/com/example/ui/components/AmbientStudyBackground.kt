package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.WallpaperPreset
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalVariantPalette
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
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
    val motionConfig = LocalLiquidGlassConfig.current

    val effectiveReduced = reduceMotion || motionLevel == MotionLevel.REDUCED
    val isModerate = motionLevel == MotionLevel.MODERATE
    val speedMult = motionConfig.animationSpeed.durationMultiplier

    val phase = if (effectiveReduced || backgroundStyle == BackgroundStyle.SOLID_CLEAN) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "study_ambient_motion")
        val baseDuration = if (isModerate) 26000 else 16000
        val duration = (baseDuration * speedMult).toInt().coerceIn(6500, 38000)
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Crossfade(
            targetState = backgroundStyle to wallpaperPreset,
            animationSpec = if (effectiveReduced) tween(0) else tween(360),
            label = "background_style_crossfade"
        ) { (activeStyle, activePreset) ->
            when (activeStyle) {
                BackgroundStyle.SOLID_CLEAN -> Unit

                BackgroundStyle.NOVIQ_NATIVE -> {
                    val primary = colorScheme.primary
                    val tertiary = colorScheme.tertiary
                    val neonCyan = Color(0xFF38BDF8)
                    val neonIndigo = Color(0xFF6366F1)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val c1 = Offset(w * (0.26f + 0.05f * cos(phase)), h * (0.20f + 0.04f * sin(phase)))
                        val c2 = Offset(w * (0.76f - 0.05f * sin(phase)), h * (0.76f + 0.04f * cos(phase)))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    neonCyan.copy(alpha = if (isDark) 0.14f else 0.10f),
                                    primary.copy(alpha = 0.07f),
                                    Color.Transparent
                                ),
                                center = c1,
                                radius = w * 0.68f
                            ),
                            center = c1,
                            radius = w * 0.68f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    neonIndigo.copy(alpha = if (isDark) 0.14f else 0.08f),
                                    tertiary.copy(alpha = 0.06f),
                                    Color.Transparent
                                ),
                                center = c2,
                                radius = w * 0.65f
                            ),
                            center = c2,
                            radius = w * 0.65f
                        )
                    }
                }

                BackgroundStyle.PRELOADED_GALLERY -> {
                    PreloadedWallpaperCanvas(
                        preset = activePreset,
                        phase = phase,
                        isDark = isDark,
                        baseBackground = colorScheme.background
                    )
                }

                BackgroundStyle.SYSTEM_ANDROID -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f),
                                        colorScheme.background,
                                        colorScheme.secondary.copy(alpha = if (isDark) 0.14f else 0.08f),
                                        colorScheme.tertiary.copy(alpha = if (isDark) 0.16f else 0.10f)
                                    )
                                )
                            )
                    )
                }

                BackgroundStyle.UNIVERSE -> {
                    val nebulaViolet = Color(0xFF7C3AED)
                    val nebulaBlue = Color(0xFF0EA5E9)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        if (isDark) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF060816), Color(0xFF0B1026), colorScheme.background)
                                )
                            )
                        } else {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        palette.ambientTop.copy(alpha = 0.26f),
                                        colorScheme.background,
                                        nebulaViolet.copy(alpha = 0.08f)
                                    )
                                )
                            )
                        }

                        val neb1 = Offset(w * (0.28f + 0.07f * cos(phase)), h * (0.25f + 0.05f * sin(phase)))
                        val neb2 = Offset(w * (0.74f - 0.06f * sin(phase)), h * (0.68f + 0.05f * cos(phase)))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(nebulaViolet.copy(alpha = if (isDark) 0.22f else 0.12f), Color.Transparent),
                                center = neb1,
                                radius = w * 0.65f
                            ),
                            center = neb1,
                            radius = w * 0.65f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(nebulaBlue.copy(alpha = if (isDark) 0.18f else 0.10f), Color.Transparent),
                                center = neb2,
                                radius = w * 0.60f
                            ),
                            center = neb2,
                            radius = w * 0.60f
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
                                colors = listOf(teal.copy(alpha = if (isDark) 0.16f else 0.10f), Color.Transparent),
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
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Fondo personalizado",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        colorScheme.background.copy(
                                            alpha = if (isDark) 0.58f else 0.54f
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }

        content()
    }
}

/**
 * Clean, crisp procedural origami & sculptural wallpaper renderer.
 * Every preset renders its own distinct geometric figure, 3D shadow/highlight facets,
 * and tailored kinetic motion without any muddy glass blur.
 */
@Composable
fun PreloadedWallpaperCanvas(
    preset: WallpaperPreset,
    phase: Float,
    isDark: Boolean,
    baseBackground: Color,
    isThumbnail: Boolean = false,
    modifier: Modifier = Modifier
) {
    val c1 = Color(preset.primaryHex)
    val c2 = Color(preset.secondaryHex)
    val c3 = Color(preset.accentHex)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val bgAlpha = when {
            isThumbnail -> if (isDark) 0.46f else 0.34f
            isDark -> 0.22f
            else -> 0.13f
        }

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    c1.copy(alpha = bgAlpha),
                    baseBackground,
                    c2.copy(alpha = bgAlpha * 0.85f)
                )
            )
        )

        val alphaScale = if (isThumbnail) 1.55f else 1f
        when (preset) {
            // --- 6 ANIMALES (Unique 3D Faceted Origami Creatures) ---
            WallpaperPreset.ANIMAL_ANDEAN_FOX -> drawOrigamiFox(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ANIMAL_COSMIC_WHALE -> drawOrigamiWhale(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ANIMAL_NEON_HUMMINGBIRD -> drawOrigamiHummingbird(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ANIMAL_WISE_OWL -> drawOrigamiOwl(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ANIMAL_CRYSTAL_BUTTERFLY -> drawOrigamiButterfly(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ANIMAL_NIGHT_CONDOR -> drawOrigamiCondor(w, h, phase, c1, c2, c3, isDark, alphaScale)

            // --- 6 NOVIQ ---
            WallpaperPreset.NOVIQ_NEON_ORBIT -> drawNoviqOrbit(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.NOVIQ_GLASS_MONO -> drawIsometricPrisms3D(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.NOVIQ_CYBER_MINT -> drawCyberWaveGrid(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.NOVIQ_AURORA_PULSE -> drawAuroraCurtains(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.NOVIQ_PRISM_LIGHT -> drawOpticalPrism(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.NOVIQ_DEEP_INK -> drawInkRipples(w, h, phase, c1, c2, c3, isDark, alphaScale)

            // --- 6 PAISAJES ---
            WallpaperPreset.LANDSCAPE_ANDES_DAWN -> drawAndesDawn(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.LANDSCAPE_TURQUOISE_LAKE -> drawTurquoiseLake(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.LANDSCAPE_MIST_FOREST -> drawMistForest(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.LANDSCAPE_NIGHT_SKY -> drawNightConstellations(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.LANDSCAPE_GOLDEN_VALLEY -> drawGoldenDunes(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.LANDSCAPE_PACIFIC_COAST -> drawPacificWaves(w, h, phase, c1, c2, c3, isDark, alphaScale)

            // --- 6 ARTE ---
            WallpaperPreset.ART_INDIGO_WATERCOLOR -> drawWatercolorBlooms(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ART_GEOMETRIC_VITRAL -> drawVitralMosaic(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ART_MINIMAL_INK -> drawZenEnsoAndCairn(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ART_MODERN_TERRACOTTA -> drawBauhausArches(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ART_CELESTE_OIL -> drawStarryVortex(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.ART_PASTEL_PRISM -> drawOrigamiDiamonds(w, h, phase, c1, c2, c3, isDark, alphaScale)

            // --- 6 MÚSICA ---
            WallpaperPreset.MUSIC_LOFI_WAVES -> drawLofiEqualizer(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.MUSIC_NIGHT_VINYL -> drawSpinningVinyl(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.MUSIC_WARM_ACOUSTIC -> drawAcousticStrings(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.MUSIC_NEON_SYNTH -> drawSynthHorizon(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.MUSIC_MINIMAL_PIANO -> drawPianoWave(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.MUSIC_AMBIENT_ECHO -> drawEchoRings(w, h, phase, c1, c2, c3, isDark, alphaScale)

            // --- 6 UNIVERSO (Planetas realistas y Vía Láctea) ---
            WallpaperPreset.UNIVERSE_EARTH -> drawPlanetEarth(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.UNIVERSE_MOON -> drawPlanetMoon(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.UNIVERSE_SATURN -> drawPlanetSaturn(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.UNIVERSE_JUPITER -> drawPlanetJupiter(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.UNIVERSE_URANUS -> drawPlanetUranus(w, h, phase, c1, c2, c3, isDark, alphaScale)
            WallpaperPreset.UNIVERSE_MILKY_WAY -> drawMilkyWayGalaxy(w, h, phase, c1, c2, c3, isDark, alphaScale)
        }
    }
}

private fun facetAlpha(isDark: Boolean, base: Float, scale: Float): Float =
    ((if (isDark) base else base * 0.72f) * scale).coerceAtMost(0.88f)

// =====================================================================
// 1. ANIMALES — 6 Distinct Origami Figures in Motion
// =====================================================================

private fun DrawScope.drawOrigamiFox(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.52f
    val cy = h * (0.48f + 0.018f * sin(phase))
    val unit = minOf(w, h) * 0.34f
    val tailWag = unit * 0.14f * sin(phase * 1.4f)
    val a1 = facetAlpha(isDark, 0.34f, s)
    val a2 = facetAlpha(isDark, 0.24f, s)
    val a3 = facetAlpha(isDark, 0.40f, s)

    // Soft 3D cast shadow underneath
    drawOval(
        color = Color.Black.copy(alpha = if (isDark) 0.28f else 0.10f),
        topLeft = Offset(cx - unit * 0.9f, cy + unit * 0.92f),
        size = Size(unit * 1.8f, unit * 0.24f)
    )

    // Bushy Origami Tail (swaying smoothly)
    val tail = Path().apply {
        moveTo(cx + unit * 0.25f, cy + unit * 0.75f)
        lineTo(cx + unit * 1.05f + tailWag, cy + unit * 0.30f)
        lineTo(cx + unit * 0.92f + tailWag * 0.6f, cy + unit * 0.85f)
        close()
    }
    drawPath(tail, color = c1.copy(alpha = a1))
    val tailTip = Path().apply {
        moveTo(cx + unit * 0.72f + tailWag * 0.6f, cy + unit * 0.49f)
        lineTo(cx + unit * 1.05f + tailWag, cy + unit * 0.30f)
        lineTo(cx + unit * 0.92f + tailWag * 0.6f, cy + unit * 0.85f)
        close()
    }
    drawPath(tailTip, color = c3.copy(alpha = a3))

    // Folded Torso
    val bodyLeft = Path().apply {
        moveTo(cx - unit * 0.05f, cy + unit * 0.10f)
        lineTo(cx - unit * 0.42f, cy + unit * 0.88f)
        lineTo(cx + unit * 0.16f, cy + unit * 0.88f)
        close()
    }
    val bodyRight = Path().apply {
        moveTo(cx - unit * 0.05f, cy + unit * 0.10f)
        lineTo(cx + unit * 0.16f, cy + unit * 0.88f)
        lineTo(cx + unit * 0.56f, cy + unit * 0.86f)
        close()
    }
    drawPath(bodyLeft, color = c1.copy(alpha = a1))
    drawPath(bodyRight, color = c2.copy(alpha = a2))

    // Origami Fox Head + Pointed Ears
    val earL = Path().apply {
        moveTo(cx - unit * 0.44f, cy - unit * 0.22f)
        lineTo(cx - unit * 0.54f, cy - unit * 0.72f)
        lineTo(cx - unit * 0.18f, cy - unit * 0.34f)
        close()
    }
    val earR = Path().apply {
        moveTo(cx + unit * 0.14f, cy - unit * 0.34f)
        lineTo(cx + unit * 0.46f, cy - unit * 0.70f)
        lineTo(cx + unit * 0.38f, cy - unit * 0.20f)
        close()
    }
    drawPath(earL, color = c2.copy(alpha = a3))
    drawPath(earR, color = c1.copy(alpha = a3))

    val snoutTop = Path().apply {
        moveTo(cx - unit * 0.44f, cy - unit * 0.22f)
        lineTo(cx + unit * 0.38f, cy - unit * 0.20f)
        lineTo(cx - unit * 0.04f, cy + unit * 0.22f)
        close()
    }
    val cheekL = Path().apply {
        moveTo(cx - unit * 0.44f, cy - unit * 0.22f)
        lineTo(cx - unit * 0.04f, cy + unit * 0.22f)
        lineTo(cx - unit * 0.24f, cy + unit * 0.14f)
        close()
    }
    val cheekR = Path().apply {
        moveTo(cx + unit * 0.38f, cy - unit * 0.20f)
        lineTo(cx + unit * 0.20f, cy + unit * 0.14f)
        lineTo(cx - unit * 0.04f, cy + unit * 0.22f)
        close()
    }
    drawPath(snoutTop, color = c1.copy(alpha = a3))
    drawPath(cheekL, color = c3.copy(alpha = a3))
    drawPath(cheekR, color = c3.copy(alpha = a2))

    // Crisp origami fold lines + floating embers
    drawPath(snoutTop, color = c3.copy(alpha = a3 * 0.7f), style = Stroke(1.3.dp.toPx()))
    for (i in 0..4) {
        val t = phase + i * 1.3f
        val mx = w * (0.18f + 0.16f * i) + 12.dp.toPx() * cos(t)
        val my = h * (0.28f + 0.10f * (i % 3)) - 14.dp.toPx() * sin(t)
        drawCircle(color = c3.copy(alpha = a2), radius = 2.6.dp.toPx(), center = Offset(mx, my))
    }
}

private fun DrawScope.drawOrigamiWhale(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val swimX = w * (0.50f + 0.06f * sin(phase))
    val swimY = h * (0.46f + 0.03f * cos(phase * 1.2f))
    val unit = minOf(w, h) * 0.36f
    val flukeLift = unit * 0.16f * sin(phase * 1.6f)
    val a1 = facetAlpha(isDark, 0.34f, s)
    val a2 = facetAlpha(isDark, 0.26f, s)
    val a3 = facetAlpha(isDark, 0.38f, s)

    // Cosmic current waves
    for (band in 0..2) {
        val wave = Path()
        val yBase = h * (0.34f + band * 0.16f)
        for (i in 0..24) {
            val px = w * (i / 24f)
            val py = yBase + 10.dp.toPx() * sin(i * 0.45f + phase + band)
            if (i == 0) wave.moveTo(px, py) else wave.lineTo(px, py)
        }
        drawPath(wave, color = c2.copy(alpha = a2 * 0.55f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    }

    // Origami Whale Main Body Facets
    val dorsal = Path().apply {
        moveTo(swimX - unit * 1.05f, swimY + unit * 0.05f)
        lineTo(swimX - unit * 0.45f, swimY - unit * 0.36f)
        lineTo(swimX + unit * 0.32f, swimY - unit * 0.22f)
        lineTo(swimX + unit * 0.82f, swimY + unit * 0.10f)
        lineTo(swimX - unit * 0.10f, swimY + unit * 0.12f)
        close()
    }
    val belly = Path().apply {
        moveTo(swimX - unit * 1.05f, swimY + unit * 0.05f)
        lineTo(swimX - unit * 0.10f, swimY + unit * 0.12f)
        lineTo(swimX + unit * 0.82f, swimY + unit * 0.10f)
        lineTo(swimX - unit * 0.35f, swimY + unit * 0.36f)
        close()
    }
    val fin = Path().apply {
        moveTo(swimX - unit * 0.22f, swimY + unit * 0.18f)
        lineTo(swimX + unit * 0.10f, swimY + unit * 0.48f)
        lineTo(swimX + unit * 0.18f, swimY + unit * 0.16f)
        close()
    }
    // Hinged Origami Tail Fluke
    val flukeTop = Path().apply {
        moveTo(swimX + unit * 0.78f, swimY + unit * 0.08f)
        lineTo(swimX + unit * 1.15f, swimY - unit * 0.24f + flukeLift)
        lineTo(swimX + unit * 1.02f, swimY + unit * 0.08f + flukeLift * 0.5f)
        close()
    }
    val flukeBottom = Path().apply {
        moveTo(swimX + unit * 0.78f, swimY + unit * 0.08f)
        lineTo(swimX + unit * 1.02f, swimY + unit * 0.08f + flukeLift * 0.5f)
        lineTo(swimX + unit * 1.12f, swimY + unit * 0.34f + flukeLift)
        close()
    }
    drawPath(dorsal, color = c1.copy(alpha = a1))
    drawPath(belly, color = c2.copy(alpha = a3))
    drawPath(fin, color = c3.copy(alpha = a3))
    drawPath(flukeTop, color = c3.copy(alpha = a1))
    drawPath(flukeBottom, color = c1.copy(alpha = a2))
    drawPath(dorsal, color = c2.copy(alpha = a3 * 0.6f), style = Stroke(1.3.dp.toPx()))

    // Rising bioluminescent bubbles
    for (i in 0..5) {
        val bx = swimX - unit * 0.65f + i * unit * 0.25f
        val by = swimY - unit * 0.45f - ((phase * 18f + i * 24f) % (unit * 0.75f))
        drawCircle(color = c2.copy(alpha = a3 * 0.7f), radius = (2.2f + (i % 3)).dp.toPx(), center = Offset(bx, by))
    }
}

private fun DrawScope.drawOrigamiHummingbird(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.52f
    val cy = h * (0.46f + 0.03f * sin(phase * 2f))
    val unit = minOf(w, h) * 0.32f
    val wingFlap = sin(phase * 3f)
    val a1 = facetAlpha(isDark, 0.36f, s)
    val a2 = facetAlpha(isDark, 0.28f, s)
    val a3 = facetAlpha(isDark, 0.42f, s)

    // Back & front fluttering wings
    val wingBack = Path().apply {
        moveTo(cx, cy - unit * 0.05f)
        lineTo(cx - unit * 0.55f, cy - unit * (0.85f - 0.25f * wingFlap))
        lineTo(cx + unit * 0.22f, cy - unit * (0.55f - 0.15f * wingFlap))
        close()
    }
    val wingFront = Path().apply {
        moveTo(cx + unit * 0.04f, cy)
        lineTo(cx - unit * 0.85f, cy - unit * (0.55f + 0.28f * wingFlap))
        lineTo(cx - unit * 0.24f, cy + unit * 0.10f)
        close()
    }
    val torso = Path().apply {
        moveTo(cx - unit * 0.28f, cy + unit * 0.42f)
        lineTo(cx + unit * 0.06f, cy - unit * 0.18f)
        lineTo(cx + unit * 0.34f, cy + unit * 0.12f)
        close()
    }
    val headAndBeak = Path().apply {
        moveTo(cx + unit * 0.06f, cy - unit * 0.18f)
        lineTo(cx + unit * 0.34f, cy - unit * 0.34f)
        lineTo(cx + unit * 1.06f, cy - unit * 0.42f)
        lineTo(cx + unit * 0.34f, cy - unit * 0.08f)
        close()
    }
    val tailFan = Path().apply {
        moveTo(cx - unit * 0.28f, cy + unit * 0.42f)
        lineTo(cx - unit * 0.88f, cy + unit * 0.82f)
        lineTo(cx - unit * 0.44f, cy + unit * 0.90f)
        close()
    }

    drawPath(wingBack, color = c3.copy(alpha = a2))
    drawPath(torso, color = c1.copy(alpha = a1))
    drawPath(wingFront, color = c2.copy(alpha = a3))
    drawPath(headAndBeak, color = c1.copy(alpha = a3))
    drawPath(tailFan, color = c3.copy(alpha = a1))
}

private fun DrawScope.drawOrigamiOwl(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.50f
    val cy = h * (0.48f + 0.015f * sin(phase))
    val unit = minOf(w, h) * 0.32f
    val a1 = facetAlpha(isDark, 0.34f, s)
    val a2 = facetAlpha(isDark, 0.26f, s)
    val a3 = facetAlpha(isDark, 0.44f, s)

    // Luminous moon disc behind owl
    drawCircle(
        brush = Brush.radialGradient(listOf(c2.copy(alpha = a2), Color.Transparent)),
        center = Offset(cx, cy - unit * 0.35f),
        radius = unit * 1.2f
    )

    // Folded wings + diamond breast
    val leftWing = Path().apply {
        moveTo(cx - unit * 0.44f, cy - unit * 0.25f)
        lineTo(cx - unit * 0.62f, cy + unit * 0.52f)
        lineTo(cx - unit * 0.16f, cy + unit * 0.84f)
        close()
    }
    val rightWing = Path().apply {
        moveTo(cx + unit * 0.44f, cy - unit * 0.25f)
        lineTo(cx + unit * 0.62f, cy + unit * 0.52f)
        lineTo(cx + unit * 0.16f, cy + unit * 0.84f)
        close()
    }
    val breast = Path().apply {
        moveTo(cx, cy - unit * 0.18f)
        lineTo(cx + unit * 0.34f, cy + unit * 0.26f)
        lineTo(cx, cy + unit * 0.86f)
        lineTo(cx - unit * 0.34f, cy + unit * 0.26f)
        close()
    }
    val crown = Path().apply {
        moveTo(cx - unit * 0.46f, cy - unit * 0.64f)
        lineTo(cx, cy - unit * 0.40f)
        lineTo(cx + unit * 0.46f, cy - unit * 0.64f)
        lineTo(cx + unit * 0.36f, cy - unit * 0.18f)
        lineTo(cx, cy - unit * 0.04f)
        lineTo(cx - unit * 0.36f, cy - unit * 0.18f)
        close()
    }
    drawPath(leftWing, color = c1.copy(alpha = a1))
    drawPath(rightWing, color = c1.copy(alpha = a2))
    drawPath(breast, color = c3.copy(alpha = a2))
    drawPath(crown, color = c1.copy(alpha = a3))

    // Glowing golden owl eyes subtly blinking
    val blink = 0.6f + 0.4f * abs(cos(phase * 0.8f))
    drawCircle(color = c2.copy(alpha = a3 * blink), radius = unit * 0.08f, center = Offset(cx - unit * 0.16f, cy - unit * 0.32f))
    drawCircle(color = c2.copy(alpha = a3 * blink), radius = unit * 0.08f, center = Offset(cx + unit * 0.16f, cy - unit * 0.32f))
}

private fun DrawScope.drawOrigamiButterfly(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.50f
    val cy = h * (0.46f + 0.03f * sin(phase))
    val unit = minOf(w, h) * 0.34f
    val fold = 0.42f + 0.58f * abs(cos(phase * 1.4f))
    val a1 = facetAlpha(isDark, 0.34f, s)
    val a2 = facetAlpha(isDark, 0.28f, s)
    val a3 = facetAlpha(isDark, 0.42f, s)

    // Upper Left & Right Faceted Wings (3D foreshortened)
    val upperL = Path().apply {
        moveTo(cx, cy)
        lineTo(cx - unit * 1.05f * fold, cy - unit * 0.68f)
        lineTo(cx - unit * 0.86f * fold, cy + unit * 0.06f)
        close()
    }
    val upperR = Path().apply {
        moveTo(cx, cy)
        lineTo(cx + unit * 1.05f * fold, cy - unit * 0.68f)
        lineTo(cx + unit * 0.86f * fold, cy + unit * 0.06f)
        close()
    }
    val lowerL = Path().apply {
        moveTo(cx, cy + unit * 0.06f)
        lineTo(cx - unit * 0.80f * fold, cy + unit * 0.14f)
        lineTo(cx - unit * 0.42f * fold, cy + unit * 0.72f)
        close()
    }
    val lowerR = Path().apply {
        moveTo(cx, cy + unit * 0.06f)
        lineTo(cx + unit * 0.80f * fold, cy + unit * 0.14f)
        lineTo(cx + unit * 0.42f * fold, cy + unit * 0.72f)
        close()
    }
    drawPath(upperL, color = c1.copy(alpha = a1))
    drawPath(upperR, color = c2.copy(alpha = a1))
    drawPath(lowerL, color = c3.copy(alpha = a3))
    drawPath(lowerR, color = c1.copy(alpha = a2))

    // Crystal veins + central diamond body
    drawPath(upperL, color = c3.copy(alpha = a3), style = Stroke(1.2.dp.toPx()))
    drawPath(upperR, color = c3.copy(alpha = a3), style = Stroke(1.2.dp.toPx()))
    drawLine(
        color = c3.copy(alpha = a3),
        start = Offset(cx, cy - unit * 0.34f),
        end = Offset(cx, cy + unit * 0.44f),
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawOrigamiCondor(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val glideX = w * (0.50f + 0.04f * cos(phase))
    val glideY = h * (0.43f + 0.03f * sin(phase))
    val tilt = 6f * sin(phase)
    val unit = minOf(w, h) * 0.38f
    val a1 = facetAlpha(isDark, 0.34f, s)
    val a2 = facetAlpha(isDark, 0.24f, s)
    val a3 = facetAlpha(isDark, 0.38f, s)

    // Distant thermal mountain line
    val thermal = Path().apply {
        moveTo(0f, h * 0.78f)
        lineTo(w * 0.32f, h * 0.64f)
        lineTo(w * 0.68f, h * 0.74f)
        lineTo(w, h * 0.60f)
    }
    drawPath(thermal, color = c2.copy(alpha = a2), style = Stroke(1.6.dp.toPx()))

    rotate(degrees = tilt, pivot = Offset(glideX, glideY)) {
        val leftWing = Path().apply {
            moveTo(glideX, glideY)
            lineTo(glideX - unit * 1.15f, glideY - unit * 0.34f)
            lineTo(glideX - unit * 0.92f, glideY + unit * 0.04f)
            lineTo(glideX - unit * 0.25f, glideY + unit * 0.14f)
            close()
        }
        val rightWing = Path().apply {
            moveTo(glideX, glideY)
            lineTo(glideX + unit * 1.15f, glideY - unit * 0.34f)
            lineTo(glideX + unit * 0.92f, glideY + unit * 0.04f)
            lineTo(glideX + unit * 0.25f, glideY + unit * 0.14f)
            close()
        }
        val collar = Path().apply {
            moveTo(glideX, glideY - unit * 0.22f)
            lineTo(glideX + unit * 0.14f, glideY + unit * 0.02f)
            lineTo(glideX, glideY + unit * 0.36f)
            lineTo(glideX - unit * 0.14f, glideY + unit * 0.02f)
            close()
        }
        drawPath(leftWing, color = c1.copy(alpha = a1))
        drawPath(rightWing, color = c2.copy(alpha = a1))
        drawPath(collar, color = c3.copy(alpha = a3))
    }
}

// =====================================================================
// 2. NOVIQ — 6 Distinct Geometric Signatures
// =====================================================================

private fun DrawScope.drawNoviqOrbit(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.5f
    val cy = h * 0.44f
    val r = minOf(w, h) * 0.30f
    val a = facetAlpha(isDark, 0.28f, s)
    rotate(degrees = (phase * 18f), pivot = Offset(cx, cy)) {
        drawOval(
            color = c1.copy(alpha = a),
            topLeft = Offset(cx - r, cy - r * 0.38f),
            size = Size(r * 2f, r * 0.76f),
            style = Stroke(2.dp.toPx())
        )
        drawOval(
            color = c3.copy(alpha = a),
            topLeft = Offset(cx - r * 0.38f, cy - r),
            size = Size(r * 0.76f, r * 2f),
            style = Stroke(2.dp.toPx())
        )
    }
    drawCircle(
        color = c1.copy(alpha = a * 1.4f),
        radius = 5.dp.toPx(),
        center = Offset(cx + r * cos(phase), cy + r * 0.38f * sin(phase))
    )
    drawCircle(
        color = c2.copy(alpha = a * 1.2f),
        radius = r * 0.24f,
        center = Offset(cx, cy),
        style = Stroke(2.5.dp.toPx())
    )
}

private fun DrawScope.drawIsometricPrisms3D(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a1 = facetAlpha(isDark, 0.30f, s)
    val a2 = facetAlpha(isDark, 0.20f, s)
    val a3 = facetAlpha(isDark, 0.36f, s)
    val centers = listOf(
        Offset(w * 0.30f, h * (0.32f + 0.025f * sin(phase))),
        Offset(w * 0.68f, h * (0.48f - 0.025f * cos(phase))),
        Offset(w * 0.42f, h * (0.68f + 0.02f * sin(phase + 1f)))
    )
    centers.forEachIndexed { idx, c ->
        val sz = minOf(w, h) * (0.14f - idx * 0.018f)
        val topFace = Path().apply {
            moveTo(c.x, c.y - sz)
            lineTo(c.x + sz * 0.86f, c.y - sz * 0.45f)
            lineTo(c.x, c.y + sz * 0.08f)
            lineTo(c.x - sz * 0.86f, c.y - sz * 0.45f)
            close()
        }
        val leftFace = Path().apply {
            moveTo(c.x - sz * 0.86f, c.y - sz * 0.45f)
            lineTo(c.x, c.y + sz * 0.08f)
            lineTo(c.x, c.y + sz)
            lineTo(c.x - sz * 0.86f, c.y + sz * 0.45f)
            close()
        }
        val rightFace = Path().apply {
            moveTo(c.x, c.y + sz * 0.08f)
            lineTo(c.x + sz * 0.86f, c.y - sz * 0.45f)
            lineTo(c.x + sz * 0.86f, c.y + sz * 0.45f)
            lineTo(c.x, c.y + sz)
            close()
        }
        drawPath(topFace, color = c3.copy(alpha = a3))
        drawPath(leftFace, color = c1.copy(alpha = a1))
        drawPath(rightFace, color = c2.copy(alpha = a2))
    }
}

private fun DrawScope.drawCyberWaveGrid(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.24f, s)
    for (row in 0..5) {
        val yBase = h * (0.28f + row * 0.11f)
        val p = Path()
        for (i in 0..20) {
            val x = w * (i / 20f)
            val y = yBase + 14.dp.toPx() * sin(i * 0.4f + phase + row * 0.6f)
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(p, color = (if (row % 2 == 0) c1 else c3).copy(alpha = a), style = Stroke(1.6.dp.toPx()))
    }
}

private fun DrawScope.drawAuroraCurtains(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.28f, s)
    listOf(0.22f to c1, 0.50f to c2, 0.78f to c3).forEachIndexed { idx, (xf, col) ->
        val path = Path().apply {
            val sx = w * (xf + 0.06f * sin(phase + idx))
            moveTo(sx - w * 0.14f, 0f)
            lineTo(sx + w * 0.14f, 0f)
            lineTo(sx + w * 0.06f, h)
            lineTo(sx - w * 0.22f, h)
            close()
        }
        drawPath(
            path,
            brush = Brush.verticalGradient(listOf(Color.Transparent, col.copy(alpha = a), Color.Transparent))
        )
    }
}

private fun DrawScope.drawOpticalPrism(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.26f
    val a = facetAlpha(isDark, 0.34f, s)

    // Refracted rays fanning softly
    val sway = 0.04f * sin(phase)
    listOf(c1 to -0.14f, c2 to 0f, c3 to 0.14f).forEach { (col, dy) ->
        val ray = Path().apply {
            moveTo(cx, cy)
            lineTo(w, cy + h * (dy + sway))
            lineTo(w, cy + h * (dy + 0.06f + sway))
            close()
        }
        drawPath(ray, color = col.copy(alpha = a * 0.65f))
    }

    val prism = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r * 0.9f, cy + r * 0.7f)
        lineTo(cx - r * 0.9f, cy + r * 0.7f)
        close()
    }
    drawPath(prism, color = c1.copy(alpha = a))
    drawPath(prism, color = c3.copy(alpha = a * 1.1f), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawInkRipples(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.52f
    val cy = h * 0.48f
    val maxR = minOf(w, h) * 0.55f
    val a = facetAlpha(isDark, 0.26f, s)
    for (i in 0..3) {
        val progress = ((phase / (2f * PI.toFloat())) + i * 0.25f) % 1f
        val r = maxR * (0.18f + progress * 0.82f)
        val fade = (1f - progress).coerceIn(0f, 1f)
        drawCircle(
            color = (if (i % 2 == 0) c2 else c3).copy(alpha = a * fade),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(2.4.dp.toPx())
        )
    }
}

// =====================================================================
// 3. PAISAJES — 6 Distinct Animated Landscapes
// =====================================================================

private fun DrawScope.drawAndesDawn(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.30f, s)
    val sunY = h * (0.28f - 0.025f * sin(phase))
    drawCircle(
        brush = Brush.radialGradient(listOf(c1.copy(alpha = a * 1.2f), Color.Transparent)),
        center = Offset(w * 0.55f, sunY),
        radius = minOf(w, h) * 0.36f
    )
    val peakBack = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.64f); lineTo(w * 0.28f, h * 0.44f); lineTo(w * 0.58f, h * 0.60f)
        lineTo(w * 0.84f, h * 0.42f); lineTo(w, h * 0.58f); lineTo(w, h); close()
    }
    val peakFront = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.76f); lineTo(w * 0.40f, h * 0.58f); lineTo(w * 0.72f, h * 0.74f)
        lineTo(w, h * 0.62f); lineTo(w, h); close()
    }
    drawPath(peakBack, color = c2.copy(alpha = a))
    drawPath(peakFront, color = c3.copy(alpha = a * 0.9f))
}

private fun DrawScope.drawTurquoiseLake(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.30f, s)
    val horizon = h * 0.56f
    // Origami paper boat gliding gently across lake
    val bx = w * (0.50f + 0.16f * sin(phase))
    val by = horizon - 4.dp.toPx()
    val u = minOf(w, h) * 0.12f
    val boatHull = Path().apply {
        moveTo(bx - u, by); lineTo(bx + u, by); lineTo(bx + u * 0.65f, by + u * 0.42f); lineTo(bx - u * 0.65f, by + u * 0.42f); close()
    }
    val sail = Path().apply {
        moveTo(bx, by - u * 1.15f); lineTo(bx + u * 0.75f, by - u * 0.05f); lineTo(bx - u * 0.25f, by - u * 0.05f); close()
    }
    drawPath(boatHull, color = c2.copy(alpha = a * 1.3f))
    drawPath(sail, color = c3.copy(alpha = a * 1.3f))

    // Lake ripples
    for (i in 0..4) {
        val ry = horizon + (i + 1) * h * 0.075f
        val shift = 14.dp.toPx() * sin(phase + i)
        drawLine(
            color = c1.copy(alpha = a * (0.9f - i * 0.14f)),
            start = Offset(w * 0.16f + shift, ry),
            end = Offset(w * 0.84f + shift, ry),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMistForest(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.32f, s)
    val sway = w * 0.015f * sin(phase)
    listOf(0.18f to 0.52f, 0.46f to 0.44f, 0.78f to 0.50f).forEachIndexed { idx, (xf, topF) ->
        val tx = w * xf + if (idx % 2 == 0) sway else -sway
        val tree = Path().apply {
            moveTo(tx, h * topF)
            lineTo(tx + w * 0.16f, h * 0.86f)
            lineTo(tx - w * 0.16f, h * 0.86f)
            close()
        }
        drawPath(tree, color = (if (idx == 1) c1 else c2).copy(alpha = a))
    }
    drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, c3.copy(alpha = a * 0.65f), Color.Transparent)),
        topLeft = Offset(0f, h * 0.64f),
        size = Size(w, h * 0.20f)
    )
}

private fun DrawScope.drawNightConstellations(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.34f, s)
    val pts = listOf(
        Offset(w * 0.18f, h * 0.24f),
        Offset(w * 0.38f, h * 0.18f),
        Offset(w * 0.58f, h * 0.30f),
        Offset(w * 0.78f, h * 0.22f),
        Offset(w * 0.66f, h * 0.48f)
    )
    for (i in 0 until pts.lastIndex) {
        drawLine(color = c3.copy(alpha = a * 0.6f), start = pts[i], end = pts[i + 1], strokeWidth = 1.4.dp.toPx())
    }
    pts.forEachIndexed { idx, p ->
        val tw = 0.55f + 0.45f * sin(phase * 1.5f + idx)
        drawCircle(color = c3.copy(alpha = a * 1.4f * tw), radius = 3.5.dp.toPx(), center = p)
    }
}

private fun DrawScope.drawGoldenDunes(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.30f, s)
    val sun = Offset(w * 0.72f, h * (0.26f + 0.02f * sin(phase)))
    drawCircle(color = c3.copy(alpha = a), radius = minOf(w, h) * 0.16f, center = sun)
    val dune1 = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.66f)
        quadraticTo(w * 0.35f, h * 0.50f, w * 0.72f, h * 0.68f)
        lineTo(w, h * 0.62f); lineTo(w, h); close()
    }
    val dune2 = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.78f)
        quadraticTo(w * 0.56f, h * 0.62f, w, h * 0.78f)
        lineTo(w, h); close()
    }
    drawPath(dune1, color = c1.copy(alpha = a))
    drawPath(dune2, color = c2.copy(alpha = a))
}

private fun DrawScope.drawPacificWaves(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.30f, s)
    drawCircle(
        brush = Brush.radialGradient(listOf(c3.copy(alpha = a * 1.1f), Color.Transparent)),
        center = Offset(w * 0.50f, h * 0.32f),
        radius = minOf(w, h) * 0.28f
    )
    for (layer in 0..2) {
        val wave = Path().apply {
            val baseY = h * (0.58f + layer * 0.11f)
            moveTo(0f, h)
            lineTo(0f, baseY)
            for (i in 0..16) {
                val x = w * (i / 16f)
                val y = baseY + 14.dp.toPx() * sin(i * 0.55f + phase + layer * 1.4f)
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(wave, color = (if (layer % 2 == 0) c1 else c2).copy(alpha = a))
    }
}

// =====================================================================
// 4. ARTE — 6 Distinct Geometric Art Compositions
// =====================================================================

private fun DrawScope.drawWatercolorBlooms(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.28f, s)
    val o1 = Offset(w * (0.28f + 0.08f * cos(phase)), h * 0.28f)
    val o2 = Offset(w * (0.72f - 0.08f * sin(phase)), h * 0.56f)
    drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = a), Color.Transparent), center = o1, radius = w * 0.55f), w * 0.55f, o1)
    drawCircle(Brush.radialGradient(listOf(c2.copy(alpha = a), Color.Transparent), center = o2, radius = w * 0.52f), w * 0.52f, o2)
    drawCircle(color = c3.copy(alpha = a), radius = minOf(w, h) * 0.22f, center = Offset(w * 0.5f, h * 0.44f), style = Stroke(2.dp.toPx()))
}

private fun DrawScope.drawVitralMosaic(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.30f, s)
    val cx = w * 0.5f
    val cy = h * 0.45f
    val u = minOf(w, h) * 0.30f
    val cols = listOf(c1, c2, c3)
    for (i in 0..3) {
        val pulse = 0.65f + 0.35f * sin(phase + i * 1.2f)
        rotate(degrees = 45f * i, pivot = Offset(cx, cy)) {
            val kite = Path().apply {
                moveTo(cx, cy); lineTo(cx + u * 0.55f, cy - u * 0.55f); lineTo(cx + u, cy); lineTo(cx + u * 0.55f, cy + u * 0.55f); close()
            }
            drawPath(kite, color = cols[i % 3].copy(alpha = a * pulse))
        }
    }
}

private fun DrawScope.drawZenEnsoAndCairn(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.5f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.28f
    val a = facetAlpha(isDark, 0.34f, s)
    drawArc(
        color = c1.copy(alpha = a),
        startAngle = 35f + 12f * sin(phase),
        sweepAngle = 295f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
    )
    drawOval(color = c2.copy(alpha = a), topLeft = Offset(cx - r * 0.36f, cy + r * 0.16f), size = Size(r * 0.72f, r * 0.28f))
    drawOval(color = c3.copy(alpha = a * 0.9f), topLeft = Offset(cx - r * 0.24f, cy - r * 0.08f), size = Size(r * 0.48f, r * 0.20f))
}

private fun DrawScope.drawBauhausArches(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.32f, s)
    val u = minOf(w, h) * 0.26f
    drawArc(
        color = c1.copy(alpha = a),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.22f, h * 0.34f),
        size = Size(u * 2f, u * 2f)
    )
    drawCircle(
        color = c3.copy(alpha = a * 1.1f),
        radius = u * 0.44f,
        center = Offset(w * (0.68f + 0.04f * cos(phase)), h * (0.30f + 0.03f * sin(phase)))
    )
    drawRoundRect(
        color = c2.copy(alpha = a),
        topLeft = Offset(w * 0.32f, h * 0.56f),
        size = Size(u * 1.6f, u * 0.75f),
        cornerRadius = CornerRadius(u * 0.4f, u * 0.4f)
    )
}

private fun DrawScope.drawStarryVortex(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.32f, s)
    val cx = w * 0.5f
    val cy = h * 0.44f
    rotate(degrees = phase * 12f, pivot = Offset(cx, cy)) {
        listOf(0.16f to c3, 0.28f to c2, 0.40f to c1).forEachIndexed { i, (rf, col) ->
            val r = minOf(w, h) * rf
            drawArc(
                color = col.copy(alpha = a),
                startAngle = i * 90f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawOrigamiDiamonds(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.32f, s)
    val gems = listOf(
        Triple(w * 0.32f, h * (0.32f + 0.03f * sin(phase)), c1),
        Triple(w * 0.68f, h * (0.44f - 0.03f * cos(phase)), c2),
        Triple(w * 0.46f, h * (0.66f + 0.025f * sin(phase + 1.5f)), c3)
    )
    gems.forEachIndexed { idx, (gx, gy, col) ->
        val sz = minOf(w, h) * (0.14f - idx * 0.015f)
        val p = Path().apply {
            moveTo(gx, gy - sz); lineTo(gx + sz * 0.8f, gy); lineTo(gx, gy + sz); lineTo(gx - sz * 0.8f, gy); close()
        }
        drawPath(p, color = col.copy(alpha = a))
        drawLine(color = Color.White.copy(alpha = a * 0.6f), start = Offset(gx, gy - sz), end = Offset(gx, gy + sz), strokeWidth = 1.2.dp.toPx())
    }
}

// =====================================================================
// 5. MÚSICA — 6 Distinct Acoustic & Rhythmic Visuals
// =====================================================================

private fun DrawScope.drawLofiEqualizer(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.30f, s)
    val barCount = 9
    val barW = w / (barCount * 2.2f)
    val gap = barW * 1.1f
    val startX = (w - (barCount * barW + (barCount - 1) * gap)) / 2f
    for (i in 0 until barCount) {
        val level = 0.25f + 0.75f * abs(sin(phase * 1.4f + i * 0.65f))
        val bh = h * 0.28f * level
        val col = if (i % 3 == 0) c1 else if (i % 3 == 1) c2 else c3
        drawRoundRect(
            color = col.copy(alpha = a),
            topLeft = Offset(startX + i * (barW + gap), h * 0.54f - bh / 2f),
            size = Size(barW, bh),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
    }
}

private fun DrawScope.drawSpinningVinyl(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.32f, s)
    val vc = Offset(w * 0.56f, h * 0.44f)
    val maxR = minOf(w, h) * 0.34f
    listOf(0.32f, 0.52f, 0.74f, 0.96f).forEachIndexed { idx, factor ->
        drawCircle(
            color = (if (idx == 0) c2 else c3).copy(alpha = a * 0.85f),
            radius = maxR * factor,
            center = vc,
            style = Stroke(width = if (idx == 0) 4.dp.toPx() else 1.6.dp.toPx())
        )
    }
    rotate(degrees = phase * 28f, pivot = vc) {
        drawArc(
            color = c2.copy(alpha = a),
            startAngle = -20f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(vc.x - maxR * 0.65f, vc.y - maxR * 0.65f),
            size = Size(maxR * 1.3f, maxR * 1.3f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawAcousticStrings(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.30f, s)
    drawCircle(
        color = c1.copy(alpha = a * 0.8f),
        radius = minOf(w, h) * 0.24f,
        center = Offset(w * 0.5f, h * 0.48f),
        style = Stroke(width = 2.5.dp.toPx())
    )
    for (str in 0..4) {
        val x = w * (0.34f + str * 0.08f)
        val vib = 8.dp.toPx() * sin(phase * 2.4f + str * 1.1f)
        val p = Path().apply {
            moveTo(x, h * 0.14f)
            quadraticTo(x + vib, h * 0.50f, x, h * 0.86f)
        }
        drawPath(p, color = (if (str % 2 == 0) c2 else c3).copy(alpha = a), style = Stroke(1.8.dp.toPx()))
    }
}

private fun DrawScope.drawSynthHorizon(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.30f, s)
    val horizon = h * 0.52f
    drawCircle(
        brush = Brush.verticalGradient(listOf(c2.copy(alpha = a), c1.copy(alpha = a * 0.6f))),
        radius = minOf(w, h) * 0.22f,
        center = Offset(w * 0.5f, horizon - minOf(w, h) * 0.10f)
    )
    for (row in 0..4) {
        val offset = ((phase / (2f * PI.toFloat())) + row * 0.2f) % 1f
        val y = horizon + offset * offset * (h * 0.42f)
        drawLine(color = c1.copy(alpha = a), start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1.6.dp.toPx())
    }
}

private fun DrawScope.drawPianoWave(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.28f, s)
    val keys = 7
    val kw = (w * 0.72f) / keys
    val sx = w * 0.14f
    for (i in 0 until keys) {
        val lift = 10.dp.toPx() * sin(phase * 1.5f + i * 0.8f)
        drawRoundRect(
            color = (if (i % 2 == 0) c2 else c3).copy(alpha = a),
            topLeft = Offset(sx + i * kw + 3.dp.toPx(), h * 0.42f + lift),
            size = Size(kw - 6.dp.toPx(), h * 0.24f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
    }
}

private fun DrawScope.drawEchoRings(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.28f, s)
    val cA = Offset(w * 0.36f, h * 0.38f)
    val cB = Offset(w * 0.64f, h * 0.60f)
    for (i in 0..2) {
        val p = ((phase / (2f * PI.toFloat())) + i * 0.33f) % 1f
        val r = minOf(w, h) * (0.10f + p * 0.34f)
        drawCircle(color = c1.copy(alpha = a * (1f - p)), radius = r, center = cA, style = Stroke(2.dp.toPx()))
        drawCircle(color = c2.copy(alpha = a * (1f - p)), radius = r * 0.85f, center = cB, style = Stroke(2.dp.toPx()))
    }
}

// =====================================================================
// 6. UNIVERSO — 6 Realistic-Styled Planets & Milky Way
// =====================================================================

private fun DrawScope.drawSpaceBackdropStars(
    w: Float, h: Float, phase: Float, starColor: Color, alphaBase: Float
) {
    universeStars.forEachIndexed { idx, star ->
        val twinkle = 0.45f + 0.55f * ((sin(phase * star.speed + idx * 1.1f) + 1f) / 2f)
        drawCircle(
            color = starColor.copy(alpha = alphaBase * twinkle),
            radius = star.r.dp.toPx() * 0.72f,
            center = Offset(w * star.x, h * star.y)
        )
    }
}

private fun DrawScope.drawPlanetEarth(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.72f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.28f

    drawSpaceBackdropStars(w, h, phase, c3, a * 0.55f)

    // Atmospheric halo glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF38BDF8).copy(alpha = a * 0.42f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.48f
        ),
        radius = r * 1.48f,
        center = Offset(cx, cy)
    )

    // 3D Lit Ocean Sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF38BDF8).copy(alpha = a), c1.copy(alpha = a), Color(0xFF082F49).copy(alpha = a)),
            center = Offset(cx - r * 0.34f, cy - r * 0.32f),
            radius = r * 1.45f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Drifting continents (soft organic polygons masked inside Earth radius)
    val drift = r * 0.20f * sin(phase)
    val americas = Path().apply {
        moveTo(cx - r * 0.45f + drift, cy - r * 0.40f)
        lineTo(cx - r * 0.08f + drift, cy - r * 0.52f)
        lineTo(cx + r * 0.06f + drift, cy - r * 0.04f)
        lineTo(cx - r * 0.16f + drift, cy + r * 0.46f)
        lineTo(cx - r * 0.48f + drift, cy + r * 0.12f)
        close()
    }
    val eurasia = Path().apply {
        moveTo(cx + r * 0.18f + drift * 0.7f, cy - r * 0.36f)
        lineTo(cx + r * 0.62f + drift * 0.7f, cy - r * 0.18f)
        lineTo(cx + r * 0.46f + drift * 0.7f, cy + r * 0.30f)
        lineTo(cx + r * 0.14f + drift * 0.7f, cy + r * 0.14f)
        close()
    }
    drawPath(americas, color = c2.copy(alpha = a * 0.85f))
    drawPath(eurasia, color = c2.copy(alpha = a * 0.72f))

    // Cloud bands + night-side terminator shadow
    drawArc(
        color = Color.White.copy(alpha = a * 0.36f),
        startAngle = 200f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.78f, cy - r * 0.68f),
        size = Size(r * 1.56f, r * 0.55f),
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color(0xFF020617).copy(alpha = a * 0.68f)),
            center = Offset(cx - r * 0.45f, cy - r * 0.40f),
            radius = r * 1.38f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Orbiting Moon
    val mx = cx + r * 1.36f * cos(phase)
    val my = cy + r * 0.48f * sin(phase)
    drawCircle(color = c3.copy(alpha = a * 0.90f), radius = r * 0.14f, center = Offset(mx, my))
}

private fun DrawScope.drawPlanetMoon(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.74f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.29f

    drawSpaceBackdropStars(w, h, phase, c3, a * 0.6f)

    // Lunar regolith sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF8FAFC).copy(alpha = a), c1.copy(alpha = a), Color(0xFF1E293B).copy(alpha = a)),
            center = Offset(cx - r * 0.36f, cy - r * 0.30f),
            radius = r * 1.48f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Maria (dark basalt plains) & realistic shadowed craters
    val craters = listOf(
        Triple(-0.32f, -0.18f, 0.18f),
        Triple(0.20f, -0.34f, 0.14f),
        Triple(-0.08f, 0.24f, 0.22f),
        Triple(0.34f, 0.18f, 0.12f),
        Triple(-0.42f, 0.30f, 0.09f)
    )
    craters.forEach { (ox, oy, cr) ->
        val center = Offset(cx + r * ox, cy + r * oy)
        val rad = r * cr
        drawCircle(color = c2.copy(alpha = a * 0.42f), radius = rad, center = center)
        drawArc(
            color = c3.copy(alpha = a * 0.48f),
            startAngle = 35f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(center.x - rad, center.y - rad),
            size = Size(rad * 2f, rad * 2f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Gentle orbital shimmer arc
    rotate(degrees = -18f + 4f * sin(phase), pivot = Offset(cx, cy)) {
        drawArc(
            color = c3.copy(alpha = a * 0.28f),
            startAngle = 210f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.28f, cy - r * 1.28f),
            size = Size(r * 2.56f, r * 2.56f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawPlanetSaturn(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.76f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.22f
    val tilt = -20f + 3f * sin(phase)

    drawSpaceBackdropStars(w, h, phase, c3, a * 0.55f)

    // Back half of Saturn's ring system
    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        listOf(1.95f to 0.48f, 1.68f to 0.36f, 1.44f to 0.52f).forEachIndexed { idx, (rw, alphaMult) ->
            drawArc(
                color = (if (idx == 1) c2 else c3).copy(alpha = a * alphaMult),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - r * rw, cy - r * rw * 0.26f),
                size = Size(r * rw * 2f, r * rw * 0.52f),
                style = Stroke(width = (if (idx == 0) 7.dp else 4.dp).toPx())
            )
        }
    }

    // Saturn golden banded gas sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)),
            center = Offset(cx - r * 0.32f, cy - r * 0.30f),
            radius = r * 1.45f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    drawLine(
        color = c2.copy(alpha = a * 0.35f),
        start = Offset(cx - r * 0.88f, cy - r * 0.16f),
        end = Offset(cx + r * 0.88f, cy - r * 0.16f),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Front half of Saturn's rings (with Cassini division contrast)
    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        drawArc(
            color = c3.copy(alpha = a * 0.72f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.92f, cy - r * 1.92f * 0.26f),
            size = Size(r * 3.84f, r * 3.84f * 0.26f),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = c1.copy(alpha = a * 0.78f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.48f, cy - r * 1.48f * 0.26f),
            size = Size(r * 2.96f, r * 2.96f * 0.26f),
            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawPlanetJupiter(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.76f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.29f

    drawSpaceBackdropStars(w, h, phase, c3, a * 0.55f)

    // Gas Giant Base Sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)),
            center = Offset(cx - r * 0.34f, cy - r * 0.30f),
            radius = r * 1.45f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Cloud Storm Belts across Jupiter
    listOf(-0.46f to 0.80f, -0.18f to 0.94f, 0.12f to 0.96f, 0.42f to 0.84f).forEachIndexed { idx, (yf, halfSpan) ->
        drawLine(
            color = (if (idx % 2 == 0) c2 else c3).copy(alpha = a * 0.56f),
            start = Offset(cx - r * halfSpan, cy + r * yf),
            end = Offset(cx + r * halfSpan, cy + r * yf),
            strokeWidth = (if (idx == 1 || idx == 2) 7.dp else 4.5.dp).toPx(),
            cap = StrokeCap.Round
        )
    }

    // Great Red Spot gently drifting
    val spotX = cx + r * (0.28f * sin(phase * 0.7f))
    val spotY = cy + r * 0.24f
    drawOval(
        color = Color(0xFFDC2626).copy(alpha = a * 0.85f),
        topLeft = Offset(spotX - r * 0.22f, spotY - r * 0.11f),
        size = Size(r * 0.44f, r * 0.22f)
    )

    // Limb shadow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color(0xFF1C0A00).copy(alpha = a * 0.58f)),
            center = Offset(cx - r * 0.42f, cy - r * 0.38f),
            radius = r * 1.38f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawPlanetUranus(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.74f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.24f
    val tilt = 76f + 3f * cos(phase)

    drawSpaceBackdropStars(w, h, phase, c3, a * 0.55f)

    // Ice-giant glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c1.copy(alpha = a * 0.35f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.55f
        ),
        radius = r * 1.55f,
        center = Offset(cx, cy)
    )

    // Back side of Uranus's near-vertical ring
    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        drawArc(
            color = c3.copy(alpha = a * 0.45f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.68f, cy - r * 0.34f),
            size = Size(r * 3.36f, r * 0.68f),
            style = Stroke(width = 3.2.dp.toPx())
        )
    }

    // Cyan-turquoise methane sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)),
            center = Offset(cx - r * 0.32f, cy - r * 0.30f),
            radius = r * 1.42f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Front side of Uranus's vertical ring
    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        drawArc(
            color = c3.copy(alpha = a * 0.78f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.68f, cy - r * 0.34f),
            size = Size(r * 3.36f, r * 0.68f),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawMilkyWayGalaxy(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = facetAlpha(isDark, 0.72f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val unit = minOf(w, h)

    drawSpaceBackdropStars(w, h, phase, Color.White, a * 0.65f)

    rotate(degrees = -28f + 5f * sin(phase * 0.4f), pivot = Offset(cx, cy)) {
        // Galactic spiral band
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFEF3C7).copy(alpha = a * 0.65f),
                    c2.copy(alpha = a * 0.42f),
                    c1.copy(alpha = a * 0.25f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = unit * 0.62f
            ),
            topLeft = Offset(cx - unit * 0.65f, cy - unit * 0.22f),
            size = Size(unit * 1.30f, unit * 0.44f)
        )
        // Spiral nebula arm arcs
        drawArc(
            color = c3.copy(alpha = a * 0.48f),
            startAngle = 15f,
            sweepAngle = 165f,
            useCenter = false,
            topLeft = Offset(cx - unit * 0.45f, cy - unit * 0.16f),
            size = Size(unit * 0.90f, unit * 0.32f),
            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = c2.copy(alpha = a * 0.45f),
            startAngle = 195f,
            sweepAngle = 165f,
            useCenter = false,
            topLeft = Offset(cx - unit * 0.50f, cy - unit * 0.18f),
            size = Size(unit * 1.0f, unit * 0.36f),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Bright Galactic Core
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFEF9C3).copy(alpha = a * 0.85f), c3.copy(alpha = a * 0.30f), Color.Transparent),
            center = Offset(cx, cy),
            radius = unit * 0.18f
        ),
        radius = unit * 0.18f,
        center = Offset(cx, cy)
    )
}

