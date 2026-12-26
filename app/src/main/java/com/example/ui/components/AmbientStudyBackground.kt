package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.remote.LiveDayWeatherState
import com.example.data.remote.LiveWeatherCondition
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.GlassmorphismPreset
import com.example.data.repository.LanguageBackdropStyle
import com.example.data.repository.MathBackdropStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.ScienceBackdropStyle
import com.example.data.repository.WallpaperPreset
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalVariantPalette
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.launch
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
    glassmorphismPreset: GlassmorphismPreset = GlassmorphismPreset.GLASS_NOCHE,
    mathBackdropStyle: MathBackdropStyle = MathBackdropStyle.GEOMETRIA,
    scienceBackdropStyle: ScienceBackdropStyle = ScienceBackdropStyle.ATOM_CORE,
    languageBackdropStyle: LanguageBackdropStyle = LanguageBackdropStyle.VOICE_WAVES,
    liveDayWeather: LiveDayWeatherState = LiveDayWeatherState(),
    customBackgroundPath: String = "",
    customImageGlassEnabled: Boolean = true,
    backdropBlurDp: Dp = 0.dp,
    frostedVeilAlpha: Float = 0f,
    motionLevel: MotionLevel = MotionLevel.FULL,
    reduceMotion: Boolean = motionLevel == MotionLevel.REDUCED,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val palette = LocalVariantPalette.current
    val isDark = LocalIsDarkTheme.current
    val motionConfig = LocalLiquidGlassConfig.current
    val interactionScope = rememberCoroutineScope()

    val effectiveReduced = reduceMotion || motionLevel == MotionLevel.REDUCED
    val isModerate = motionLevel == MotionLevel.MODERATE
    val speedMult = motionConfig.animationSpeed.durationMultiplier

    var androidTouchPos by remember { mutableStateOf<Offset?>(null) }
    val androidTouchPulse = remember { Animatable(0f) }
    var universePanOffset by remember { mutableStateOf(Offset.Zero) }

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

    val passiveBackdropTouchModifier = if (
        !effectiveReduced &&
        (backgroundStyle == BackgroundStyle.SYSTEM_ANDROID || backgroundStyle == BackgroundStyle.UNIVERSE)
    ) {
        Modifier.pointerInput(backgroundStyle) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val downChange = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                    if (downChange != null && backgroundStyle == BackgroundStyle.SYSTEM_ANDROID) {
                        androidTouchPos = downChange.position
                        interactionScope.launch {
                            androidTouchPulse.snapTo(1f)
                            androidTouchPulse.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                    if (backgroundStyle == BackgroundStyle.UNIVERSE) {
                        val moveChange = event.changes.firstOrNull { it.pressed && it.previousPressed }
                        if (moveChange != null) {
                            val delta = moveChange.position - moveChange.previousPosition
                            if (delta != Offset.Zero) {
                                universePanOffset = Offset(
                                    x = (universePanOffset.x + delta.x * 0.65f).coerceIn(-600f, 600f),
                                    y = (universePanOffset.y + delta.y * 0.65f).coerceIn(-600f, 600f)
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .then(passiveBackdropTouchModifier)
    ) {
        val backdropBlurModifier = if (backdropBlurDp > 0.5.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(radius = backdropBlurDp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
        } else {
            Modifier
        }

        Crossfade(
            targetState = Triple(backgroundStyle, wallpaperPreset, glassmorphismPreset),
            animationSpec = if (effectiveReduced) tween(0) else tween(360),
            label = "background_style_crossfade",
            modifier = backdropBlurModifier
        ) { (activeStyle, activePreset, activeGlassPreset) ->
            when (activeStyle) {
                BackgroundStyle.SOLID_CLEAN -> Unit

                BackgroundStyle.NOVIQ_NATIVE -> {
                    val primary = colorScheme.primary
                    val tertiary = colorScheme.tertiary
                    AuroraDynamicBackdropCanvas(
                        phase = phase,
                        isDark = isDark,
                        primary = primary,
                        tertiary = tertiary,
                        isModerate = isModerate,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                BackgroundStyle.GLASS_NOCHE -> {
                    val primary = colorScheme.primary
                    val tertiary = colorScheme.tertiary
                    GlassNocheBackdropCanvas(
                        phase = phase,
                        isDark = isDark,
                        primary = primary,
                        tertiary = tertiary,
                        preset = activeGlassPreset,
                        isModerate = isModerate,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                BackgroundStyle.LIVE_DAY -> {
                    LiveDayBackdropCanvas(
                        phase = phase,
                        weather = liveDayWeather,
                        isModerate = isModerate,
                        modifier = Modifier.fillMaxSize()
                    )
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
                    SystemAndroidInteractiveBackdrop(
                        phase = phase,
                        isDark = isDark,
                        primary = colorScheme.primary,
                        secondary = colorScheme.secondary,
                        tertiary = colorScheme.tertiary,
                        baseBackground = colorScheme.background,
                        touchPos = androidTouchPos,
                        touchPulse = androidTouchPulse.value
                    )
                }

                BackgroundStyle.UNIVERSE -> {
                    UniverseInteractiveBackdrop(
                        phase = phase,
                        isDark = isDark,
                        primary = colorScheme.primary,
                        baseBackground = colorScheme.background,
                        panOffset = universePanOffset,
                        isModerate = isModerate
                    )
                }

                BackgroundStyle.MATHEMATICS -> {
                    MathGlassBackdropCanvas(
                        style = mathBackdropStyle,
                        phase = phase,
                        isDark = isDark,
                        primary = colorScheme.primary,
                        tertiary = colorScheme.tertiary,
                        baseBackground = colorScheme.background,
                        isModerate = isModerate
                    )
                }

                BackgroundStyle.SCIENCE -> {
                    ScienceGlassBackdropCanvas(
                        style = scienceBackdropStyle,
                        phase = phase,
                        isDark = isDark,
                        primary = colorScheme.primary,
                        tertiary = colorScheme.tertiary,
                        baseBackground = colorScheme.background,
                        isModerate = isModerate
                    )
                }

                BackgroundStyle.LANGUAGE -> {
                    LanguageGlassBackdropCanvas(
                        style = languageBackdropStyle,
                        phase = phase,
                        isDark = isDark,
                        primary = colorScheme.primary,
                        tertiary = colorScheme.tertiary,
                        baseBackground = colorScheme.background,
                        isModerate = isModerate
                    )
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
                        val usePhotoGlass = customImageGlassEnabled
                        val frostRadius = (12f + 10f * motionConfig.blurIntensity.coerceIn(0.2f, 1f)).dp
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Fondo personalizado",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { m ->
                                        if (usePhotoGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            m.blur(frostRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                                        } else {
                                            m
                                        }
                                    }
                            )
                            if (usePhotoGlass) {
                                // Frosted glassmorphism tint & delicate specular sheen matching .glass-card
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = if (isDark) {
                                                    listOf(
                                                        Color(0xFF040B1C).copy(alpha = 0.56f),
                                                        Color(0xFF0A1D42).copy(alpha = 0.36f),
                                                        Color(0xFF01040C).copy(alpha = 0.62f)
                                                    )
                                                } else {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.54f),
                                                        Color(0xFFEAF2FF).copy(alpha = 0.38f),
                                                        Color.White.copy(alpha = 0.58f)
                                                    )
                                                }
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = if (isDark) 0.12f else 0.28f),
                                                    Color.Transparent
                                                ),
                                                radius = 900f
                                            )
                                        )
                                )
                            } else {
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
        }

        if (frostedVeilAlpha > 0.01f) {
            val clamped = frostedVeilAlpha.coerceIn(0f, 1f)
            val veilColors = if (isDark) {
                listOf(
                    Color(0xFF061024).copy(alpha = 0.56f * clamped),
                    Color(0xFF0B1C3D).copy(alpha = 0.64f * clamped),
                    Color(0xFF050E20).copy(alpha = 0.72f * clamped)
                )
            } else {
                listOf(
                    Color(0xFFF3F7FF).copy(alpha = 0.62f * clamped),
                    Color(0xFFEAF2FF).copy(alpha = 0.70f * clamped),
                    Color(0xFFF8FAFF).copy(alpha = 0.74f * clamped)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors = veilColors))
            )
        }

        content()
    }
}

/**
 * Clean, normal theme-adaptive dynamic illumination backdrop (DEFAULT for NOVIQ_NATIVE).
 * Gently breathes with the active Material 3 light or dark palette for calm, high-contrast focus.
 */
@Composable
fun AuroraDynamicBackdropCanvas(
    phase: Float,
    isDark: Boolean,
    primary: Color,
    tertiary: Color,
    isModerate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgBase = if (isDark) Color(0xFF050811) else Color(0xFFF6F8FC)
    val bgMid = if (isDark) Color(0xFF0A1020) else Color(0xFFEDF2FA)
    val poolA = if (isDark) primary.copy(alpha = 0.22f) else primary.copy(alpha = 0.12f)
    val poolB = if (isDark) tertiary.copy(alpha = 0.16f) else tertiary.copy(alpha = 0.09f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Clean vertical atmospheric illumination matching light or dark theme
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to bgBase,
                0.55f to bgMid,
                1.0f to bgBase
            )
        )

        val c1 = Offset(w * (0.24f + 0.10f * cos(phase)), h * (0.18f + 0.06f * sin(phase * 0.8f)))
        val c2 = Offset(w * (0.78f - 0.10f * sin(phase * 0.85f)), h * (0.72f + 0.06f * cos(phase)))

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(poolA, Color.Transparent),
                center = c1,
                radius = w * 0.82f
            ),
            center = c1,
            radius = w * 0.82f
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(poolB, Color.Transparent),
                center = c2,
                radius = w * 0.78f
            ),
            center = c2,
            radius = w * 0.78f
        )

        if (!isModerate) {
            val c3 = Offset(w * (0.52f + 0.12f * sin(phase * 0.65f)), h * (0.44f - 0.05f * cos(phase)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = if (isDark) 0.10f else 0.06f), Color.Transparent),
                    center = c3,
                    radius = w * 0.64f
                ),
                center = c3,
                radius = w * 0.64f
            )
        }
    }
}

/**
 * Glassmorphism backdrop supporting 6 sculptural 3D-lit glass designs (Glass Noche + 5 distinct themes):
 * Cristal Aurora, Prisma Violeta, Esmeralda Abisal, Ámbar Solar, and Platino Ártico.
 */
@Composable
fun GlassNocheBackdropCanvas(
    phase: Float,
    isDark: Boolean,
    primary: Color,
    tertiary: Color,
    preset: GlassmorphismPreset = GlassmorphismPreset.GLASS_NOCHE,
    isModerate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val deepBase = if (isDark) Color(preset.baseHex) else Color(0xFFEAF2FF)
    val midBase = if (isDark) Color(preset.deepHex) else Color(preset.primarySphereHex).copy(alpha = 0.22f)
    val royalGlow = Color(preset.secondarySphereHex)
    val primaryGlow = Color(preset.primarySphereHex)
    val highlight = Color(preset.primarySphereHex)
    val iceHighlight = if (isDark) Color(0xFFF0F9FF) else Color.White

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // 1. Base sculptural gradient
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to deepBase,
                0.32f to (if (isDark) midBase else Color(0xFFF2F7FF)),
                0.70f to (if (isDark) deepBase.copy(alpha = 0.92f) else highlight.copy(alpha = 0.20f)),
                0.92f to royalGlow.copy(alpha = if (isDark) 0.48f else 0.26f),
                1.0f to primaryGlow.copy(alpha = if (isDark) 0.42f else 0.30f)
            )
        )

        val driftX = cos(phase)
        val driftY = sin(phase * 0.85f)
        val drift2X = sin(phase * 0.72f)
        val drift2Y = cos(phase * 0.90f)

        // 2. Atmospheric luminance pools
        val heroCenter = Offset(w * (0.28f + 0.06f * driftX), h * (0.24f + 0.04f * driftY))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = if (isDark) 0.46f else 0.26f),
                    royalGlow.copy(alpha = if (isDark) 0.24f else 0.14f),
                    Color.Transparent
                ),
                center = heroCenter,
                radius = w * 0.88f
            ),
            center = heroCenter,
            radius = w * 0.88f
        )

        val rightCenter = Offset(w * (0.82f - 0.07f * drift2X), h * (0.30f + 0.05f * drift2Y))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    highlight.copy(alpha = if (isDark) 0.34f else 0.24f),
                    primaryGlow.copy(alpha = if (isDark) 0.18f else 0.10f),
                    Color.Transparent
                ),
                center = rightCenter,
                radius = w * 0.64f
            ),
            center = rightCenter,
            radius = w * 0.64f
        )

        val midCenter = Offset(w * (0.40f + 0.08f * drift2X), h * (0.60f - 0.04f * driftY))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    royalGlow.copy(alpha = if (isDark) 0.36f else 0.18f),
                    primary.copy(alpha = if (isDark) 0.12f else 0.07f),
                    Color.Transparent
                ),
                center = midCenter,
                radius = w * 0.72f
            ),
            center = midCenter,
            radius = w * 0.72f
        )

        // Bottom horizon reflection bounce
        val floorCenter = Offset(w * (0.48f + 0.08f * driftX), h * 1.02f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    iceHighlight.copy(alpha = if (isDark) 0.24f else 0.34f),
                    highlight.copy(alpha = if (isDark) 0.28f else 0.22f),
                    royalGlow.copy(alpha = if (isDark) 0.14f else 0.08f),
                    Color.Transparent
                ),
                center = floorCenter,
                radius = w * 0.92f
            ),
            topLeft = Offset(floorCenter.x - w * 0.92f, h * 0.78f),
            size = Size(w * 1.84f, h * 0.44f)
        )

        // 3. Preset-specific sculptural 3D glass forms
        when (preset) {
            GlassmorphismPreset.GLASS_NOCHE -> {
                val topSphereCenter = Offset(w * (0.24f + 0.03f * driftX), h * (0.19f + 0.025f * driftY))
                val topSphereRadius = minOf(w, h) * 0.34f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            iceHighlight.copy(alpha = if (isDark) 0.32f else 0.52f),
                            highlight.copy(alpha = if (isDark) 0.40f else 0.34f),
                            primaryGlow.copy(alpha = if (isDark) 0.46f else 0.28f),
                            royalGlow.copy(alpha = if (isDark) 0.24f else 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(topSphereCenter.x - topSphereRadius * 0.48f, topSphereCenter.y - topSphereRadius * 0.22f),
                        radius = topSphereRadius * 1.48f
                    ),
                    center = topSphereCenter,
                    radius = topSphereRadius
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            iceHighlight.copy(alpha = if (isDark) 0.46f else 0.65f),
                            highlight.copy(alpha = if (isDark) 0.30f else 0.40f),
                            Color.Transparent,
                            Color.Transparent
                        ),
                        center = topSphereCenter
                    ),
                    startAngle = 140f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(topSphereCenter.x - topSphereRadius, topSphereCenter.y - topSphereRadius),
                    size = Size(topSphereRadius * 2f, topSphereRadius * 2f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
                if (!isModerate) {
                    val discCenter = Offset(w * (0.26f + 0.025f * driftX), h * (0.86f - 0.015f * driftY))
                    rotate(degrees = 16f, pivot = discCenter) {
                        drawOval(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    iceHighlight.copy(alpha = if (isDark) 0.30f else 0.48f),
                                    highlight.copy(alpha = if (isDark) 0.26f else 0.28f),
                                    royalGlow.copy(alpha = if (isDark) 0.38f else 0.20f),
                                    deepBase.copy(alpha = if (isDark) 0.55f else 0.05f)
                                ),
                                start = Offset(discCenter.x - w * 0.38f, discCenter.y - h * 0.05f),
                                end = Offset(discCenter.x + w * 0.38f, discCenter.y + h * 0.07f)
                            ),
                            topLeft = Offset(discCenter.x - w * 0.42f, discCenter.y - h * 0.055f),
                            size = Size(w * 0.84f, h * 0.11f)
                        )
                    }
                }
            }

            GlassmorphismPreset.GLASS_CRISTAL_AURORA -> {
                // Sculpted frosted aurora ribbon + twin frost spheres
                val ribbon = Path().apply {
                    moveTo(-w * 0.1f, h * (0.42f + 0.04f * driftY))
                    cubicTo(
                        w * 0.28f, h * (0.24f - 0.05f * driftX),
                        w * 0.68f, h * (0.64f + 0.05f * drift2Y),
                        w * 1.1f, h * (0.36f - 0.04f * drift2X)
                    )
                }
                drawPath(
                    path = ribbon,
                    brush = Brush.horizontalGradient(
                        listOf(
                            primaryGlow.copy(alpha = if (isDark) 0.38f else 0.26f),
                            highlight.copy(alpha = if (isDark) 0.45f else 0.32f),
                            iceHighlight.copy(alpha = if (isDark) 0.30f else 0.40f)
                        )
                    ),
                    style = Stroke(width = minOf(w, h) * 0.22f, cap = StrokeCap.Round)
                )
                val sCenter = Offset(w * (0.70f - 0.04f * drift2X), h * (0.25f + 0.03f * driftY))
                val sRad = minOf(w, h) * 0.22f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(iceHighlight.copy(alpha = 0.42f), highlight.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(sCenter.x - sRad * 0.35f, sCenter.y - sRad * 0.3f),
                        radius = sRad * 1.4f
                    ),
                    center = sCenter,
                    radius = sRad
                )
                drawCircle(
                    color = iceHighlight.copy(alpha = 0.38f),
                    center = sCenter,
                    radius = sRad,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            GlassmorphismPreset.GLASS_PRISMA_VIOLETA -> {
                // Tilted faceted frosted prisms & amethyst orb
                val prismCenter = Offset(w * (0.50f + 0.03f * driftX), h * (0.48f + 0.03f * driftY))
                listOf(-22f to 0.56f, 18f to 0.44f).forEachIndexed { idx, (deg, widthScale) ->
                    rotate(degrees = deg + 4f * drift2X, pivot = prismCenter) {
                        val pw = w * widthScale
                        val ph = h * (if (idx == 0) 0.34f else 0.26f)
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    iceHighlight.copy(alpha = if (isDark) 0.26f else 0.42f),
                                    highlight.copy(alpha = if (isDark) 0.30f else 0.24f),
                                    royalGlow.copy(alpha = if (isDark) 0.34f else 0.16f)
                                )
                            ),
                            topLeft = Offset(prismCenter.x - pw / 2f, prismCenter.y - ph / 2f),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(38.dp.toPx(), 38.dp.toPx())
                        )
                        drawRoundRect(
                            color = iceHighlight.copy(alpha = if (isDark) 0.30f else 0.55f),
                            topLeft = Offset(prismCenter.x - pw / 2f, prismCenter.y - ph / 2f),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(38.dp.toPx(), 38.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }

            GlassmorphismPreset.GLASS_ESMERALDA_ABISAL -> {
                // Concentric luminous glass rings + deep jade glass sphere
                val ringCenter = Offset(w * (0.48f + 0.04f * driftX), h * (0.44f + 0.03f * driftY))
                val baseR = minOf(w, h) * 0.26f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            highlight.copy(alpha = if (isDark) 0.40f else 0.30f),
                            primaryGlow.copy(alpha = if (isDark) 0.38f else 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(ringCenter.x - baseR * 0.3f, ringCenter.y - baseR * 0.3f),
                        radius = baseR * 1.4f
                    ),
                    center = ringCenter,
                    radius = baseR
                )
                listOf(1.22f, 1.56f).forEachIndexed { idx, mult ->
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                iceHighlight.copy(alpha = if (idx == 0) 0.44f else 0.28f),
                                highlight.copy(alpha = 0.34f),
                                Color.Transparent
                            ),
                            center = ringCenter
                        ),
                        center = ringCenter,
                        radius = baseR * mult,
                        style = Stroke(width = (if (idx == 0) 14.dp else 7.dp).toPx())
                    )
                }
            }

            GlassmorphismPreset.GLASS_AMBAR_SOLAR -> {
                // Molten amber solar sphere + floating warm glass lens
                val sunCenter = Offset(w * (0.36f + 0.04f * driftX), h * (0.32f + 0.03f * driftY))
                val sunR = minOf(w, h) * 0.30f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFEF3C7).copy(alpha = if (isDark) 0.46f else 0.62f),
                            highlight.copy(alpha = if (isDark) 0.42f else 0.34f),
                            primaryGlow.copy(alpha = if (isDark) 0.34f else 0.20f),
                            Color.Transparent
                        ),
                        center = Offset(sunCenter.x - sunR * 0.25f, sunCenter.y - sunR * 0.2f),
                        radius = sunR * 1.5f
                    ),
                    center = sunCenter,
                    radius = sunR * 1.15f
                )
                val cardCenter = Offset(w * (0.62f - 0.03f * drift2X), h * (0.66f - 0.02f * drift2Y))
                rotate(degrees = -12f, pivot = cardCenter) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFEF3C7).copy(alpha = if (isDark) 0.24f else 0.45f),
                                highlight.copy(alpha = if (isDark) 0.22f else 0.25f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset(cardCenter.x - w * 0.32f, cardCenter.y - h * 0.12f),
                        size = Size(w * 0.64f, h * 0.24f),
                        cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFFFDE68A).copy(alpha = 0.36f),
                        topLeft = Offset(cardCenter.x - w * 0.32f, cardCenter.y - h * 0.12f),
                        size = Size(w * 0.64f, h * 0.24f),
                        cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }

            GlassmorphismPreset.GLASS_PLATINO_ARTICO -> {
                // Sleek arctic monochrome silver glass cylinders & horizon prism
                val unit = minOf(w, h)
                val cA = Offset(w * (0.30f + 0.04f * driftX), h * (0.30f + 0.03f * driftY))
                val cB = Offset(w * (0.72f - 0.04f * drift2X), h * (0.66f - 0.03f * drift2Y))
                listOf(cA to 0.28f, cB to 0.22f).forEach { (center, scale) ->
                    val rad = unit * scale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.38f else 0.62f),
                                highlight.copy(alpha = if (isDark) 0.34f else 0.36f),
                                royalGlow.copy(alpha = if (isDark) 0.28f else 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(center.x - rad * 0.36f, center.y - rad * 0.34f),
                            radius = rad * 1.45f
                        ),
                        center = center,
                        radius = rad
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = if (isDark) 0.34f else 0.66f),
                        center = center,
                        radius = rad,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }

        // 4. Subtle vignette framing so foreground glass surfaces pop vividly
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    deepBase.copy(alpha = if (isDark) 0.44f else 0.14f)
                ),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = maxOf(w, h) * 0.78f
            )
        )
    }
}

/**
 * Real-time Ocean & Skyscape backdrop synced with the device clock and local weather
 * (Dawn, Morning, Noon, Golden Sunset, Dusk, Moonlit Night + Clear/Cloudy/Rainy skies).
 */
@Composable
fun LiveDayBackdropCanvas(
    phase: Float,
    weather: LiveDayWeatherState = LiveDayWeatherState(),
    localHourOverride: Float? = null,
    isModerate: Boolean = false,
    isThumbnail: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hourFloat = localHourOverride ?: remember(phase) {
        val cal = Calendar.getInstance()
        cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val horizonY = h * 0.58f
        val isNight = hourFloat < 5.3f || hourFloat >= 19.2f
        val isDawn = hourFloat in 5.3f..7.6f
        val isSunset = hourFloat in 16.8f..19.2f
        val isRain = weather.condition == LiveWeatherCondition.RAINY
        val isCloudy = weather.condition == LiveWeatherCondition.CLOUDY || isRain

        val (skyTop, skyMid, skyHorizon) = when {
            isNight && isRain -> Triple(Color(0xFF040812), Color(0xFF0C1829), Color(0xFF1A293F))
            isNight && isCloudy -> Triple(Color(0xFF050B18), Color(0xFF0E1C36), Color(0xFF1B3156))
            isNight -> Triple(Color(0xFF020617), Color(0xFF0A193A), Color(0xFF183666))
            isDawn && isRain -> Triple(Color(0xFF28344B), Color(0xFF475569), Color(0xFF8C7A82))
            isDawn -> Triple(Color(0xFF1E2B58), Color(0xFFB45A7C), Color(0xFFFCA572))
            isSunset && isRain -> Triple(Color(0xFF2B2C45), Color(0xFF574A60), Color(0xFF9E6B6B))
            isSunset -> Triple(Color(0xFF23194D), Color(0xFFC2415E), Color(0xFFFB923C))
            isRain -> Triple(Color(0xFF263547), Color(0xFF475C70), Color(0xFF6E8396))
            isCloudy -> Triple(Color(0xFF335B82), Color(0xFF6389AC), Color(0xFFB2CADC))
            hourFloat in 7.6f..11.5f -> Triple(Color(0xFF0D4E9C), Color(0xFF3890DE), Color(0xFFA7DCF8))
            else -> Triple(Color(0xFF09428C), Color(0xFF217CD1), Color(0xFF8CD3F8))
        }

        // 1. Atmospheric Sky Gradient extending softly past horizon for seamless blending
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to skyTop,
                0.34f to skyMid,
                0.76f to skyHorizon,
                1.0f to skyHorizon,
                startY = 0f,
                endY = horizonY + h * 0.14f
            ),
            size = Size(w, horizonY + h * 0.14f)
        )

        // 2. Celestial Body (Solar arc with atmospheric scattering, or Crescent Moon + stars at night)
        if (isNight) {
            val starAlphaMult = when {
                isRain -> 0.14f
                isCloudy -> 0.32f
                else -> 0.88f
            }
            val stars = if (isModerate || isThumbnail) universeStars.take(8) else universeStars
            stars.forEachIndexed { idx, star ->
                if (star.y < 0.54f) {
                    val twinkle = 0.45f + 0.55f * ((sin(phase * star.speed + idx) + 1f) / 2f)
                    drawCircle(
                        color = Color(0xFFF8FAFC).copy(alpha = starAlphaMult * twinkle),
                        radius = (star.r * (if (isThumbnail) 0.55f else 0.75f)).dp.toPx(),
                        center = Offset(w * star.x, h * star.y)
                    )
                }
            }
            val moonProgress = (((hourFloat + 5f) % 24f) / 10f).coerceIn(0.15f, 0.85f)
            val moonX = w * (0.20f + 0.60f * moonProgress)
            val moonY = horizonY * (0.34f - 0.10f * sin(moonProgress * PI).toFloat())
            val moonR = minOf(w, h) * (if (isThumbnail) 0.085f else 0.055f)
            val moonVisibility = if (isRain) 0.35f else if (isCloudy) 0.62f else 1f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE0F2FE).copy(alpha = 0.38f * moonVisibility),
                        Color(0xFF93C5FD).copy(alpha = 0.16f * moonVisibility),
                        Color.Transparent
                    ),
                    center = Offset(moonX, moonY),
                    radius = moonR * 3.8f
                ),
                center = Offset(moonX, moonY),
                radius = moonR * 3.8f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF8FAFC).copy(alpha = 0.96f * moonVisibility),
                        Color(0xFFCBD5E1).copy(alpha = 0.88f * moonVisibility)
                    ),
                    center = Offset(moonX - moonR * 0.2f, moonY - moonR * 0.2f),
                    radius = moonR * 1.3f
                ),
                center = Offset(moonX, moonY),
                radius = moonR
            )
        } else {
            val dayT = ((hourFloat - 5.3f) / (19.2f - 5.3f)).coerceIn(0f, 1f)
            val sunX = w * (0.14f + 0.72f * dayT)
            val elevation = sin(dayT * PI).toFloat().coerceIn(0.05f, 1f)
            val sunY = horizonY - (horizonY * 0.68f * elevation)
            val sunRadius = minOf(w, h) * (if (isThumbnail) 0.095f else 0.064f)
            val sunVisibility = if (isRain) 0.28f else if (isCloudy) 0.56f else 1f
            val warmColor = when {
                isDawn -> Color(0xFFFDBA74)
                isSunset -> Color(0xFFFB7185)
                else -> Color(0xFFFEF08A)
            }
            // Wide atmospheric corona bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f * sunVisibility),
                        warmColor.copy(alpha = 0.44f * sunVisibility),
                        skyHorizon.copy(alpha = 0.22f * sunVisibility),
                        Color.Transparent
                    ),
                    center = Offset(sunX, sunY),
                    radius = sunRadius * 5.2f
                ),
                center = Offset(sunX, sunY),
                radius = sunRadius * 5.2f
            )
            // Crisp glowing solar disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.98f * sunVisibility),
                        warmColor.copy(alpha = 0.90f * sunVisibility),
                        warmColor.copy(alpha = 0f)
                    ),
                    center = Offset(sunX, sunY),
                    radius = sunRadius * 1.45f
                ),
                center = Offset(sunX, sunY),
                radius = sunRadius * 1.45f
            )
        }

        // 3. Weather Cloud Layers
        if (isCloudy && !isThumbnail) {
            val cloudTone = when {
                isNight && isRain -> Color(0xFF1E293B)
                isNight -> Color(0xFF334155)
                isRain -> Color(0xFF64748B)
                isDawn || isSunset -> Color(0xFFE29587)
                else -> Color(0xFFF1F5F9)
            }
            val cloudCount = if (isRain) 5 else 3
            for (i in 0 until cloudCount) {
                val shift = ((phase / (2f * PI.toFloat())) * 0.22f + i * 0.24f) % 1.2f - 0.1f
                val cx = w * shift
                val cy = horizonY * (0.22f + (i % 3) * 0.16f)
                val cw = w * (0.48f + (i % 2) * 0.18f)
                val ch = h * 0.085f
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(
                            cloudTone.copy(alpha = if (isRain) 0.72f else 0.56f),
                            cloudTone.copy(alpha = 0.18f)
                        )
                    ),
                    topLeft = Offset(cx - cw / 2f, cy - ch / 2f),
                    size = Size(cw, ch)
                )
            }
        }

        // 4. Layered Ocean Surface with Seamless Atmospheric Horizon Blend
        val (seaTop, seaDeep) = when {
            isNight -> Color(0xFF0A244D) to Color(0xFF020714)
            isDawn -> Color(0xFF3B4D7A) to Color(0xFF091A38)
            isSunset -> Color(0xFF69355D) to Color(0xFF0F1B3A)
            isRain -> Color(0xFF28475C) to Color(0xFF0C1C2B)
            else -> Color(0xFF0E7490) to Color(0xFF062547)
        }
        val oceanBlendStart = horizonY - h * 0.06f
        val horizonMistColor = lerp(skyHorizon, seaTop, 0.36f)
        val seaMidColor = lerp(seaTop, seaDeep, 0.45f)
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to skyHorizon.copy(alpha = 0f),
                0.10f to horizonMistColor.copy(alpha = 0.72f),
                0.24f to lerp(horizonMistColor, seaTop, 0.72f).copy(alpha = 0.96f),
                0.48f to seaMidColor,
                1.00f to seaDeep,
                startY = oceanBlendStart,
                endY = h
            ),
            topLeft = Offset(0f, oceanBlendStart),
            size = Size(w, h - oceanBlendStart)
        )

        // Soft atmospheric horizon mist veil erasing any sharp sky/ocean seam
        val mistBandTop = horizonY - h * 0.085f
        val mistBandBottom = horizonY + h * 0.095f
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.46f to horizonMistColor.copy(alpha = 0.42f),
                1.0f to Color.Transparent,
                startY = mistBandTop,
                endY = mistBandBottom
            ),
            topLeft = Offset(0f, mistBandTop),
            size = Size(w, mistBandBottom - mistBandTop)
        )

        // Reflected sky light column on water
        val reflectX = if (isNight) {
            val moonProgress = (((hourFloat + 5f) % 24f) / 10f).coerceIn(0.15f, 0.85f)
            w * (0.20f + 0.60f * moonProgress)
        } else {
            val dayT = ((hourFloat - 5.3f) / (19.2f - 5.3f)).coerceIn(0f, 1f)
            w * (0.14f + 0.72f * dayT)
        }
        val reflectTint = when {
            isRain -> Color(0xFFCBD5E1).copy(alpha = 0.14f)
            isNight -> Color(0xFFBAE6FD).copy(alpha = 0.24f)
            isSunset -> Color(0xFFFB923C).copy(alpha = 0.34f)
            isDawn -> Color(0xFFFDE68A).copy(alpha = 0.32f)
            else -> Color(0xFFFEF9C3).copy(alpha = 0.32f)
        }
        val waveRows = if (isThumbnail) 5 else 11
        for (row in 0 until waveRows) {
            val frac = (row + 1).toFloat() / waveRows.toFloat()
            val y = horizonY + h * 0.025f + (h - horizonY) * (frac * frac * 0.90f)
            val waveLen = (1f - frac * 0.4f)
            val sway = sin(phase * 1.4f + row * 1.2f) * 14.dp.toPx() * waveLen
            val halfSpan = w * (0.04f + 0.14f * frac)
            val horizonFade = (frac * 2.2f).coerceIn(0f, 1f)
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, reflectTint.copy(alpha = reflectTint.alpha * horizonFade), Color.Transparent),
                    startX = reflectX + sway - halfSpan,
                    endX = reflectX + sway + halfSpan
                ),
                start = Offset(reflectX + sway - halfSpan, y),
                end = Offset(reflectX + sway + halfSpan, y),
                strokeWidth = (1.2f + frac * 2.4f).dp.toPx(),
                cap = StrokeCap.Round
            )
            // Subtle horizontal ocean wave swells
            val swellPath = Path()
            val steps = 18
            for (s in 0..steps) {
                val sx = w * (s.toFloat() / steps)
                val sy = y + sin((s * 0.55f) + phase + row) * (2.5f + frac * 3f).dp.toPx()
                if (s == 0) swellPath.moveTo(sx, sy) else swellPath.lineTo(sx, sy)
            }
            drawPath(
                path = swellPath,
                color = Color.White.copy(alpha = horizonFade * (0.035f + 0.055f * (1f - frac)) * (if (isRain) 1.25f else 1f)),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // 5. Slanted rain streaks when condition == RAINY
        if (isRain && !isModerate) {
            val dropCount = if (isThumbnail) 12 else 28
            val fallProgress = (phase / (2f * PI.toFloat()))
            for (d in 0 until dropCount) {
                val rx = (((d * 0.173f) + fallProgress * 0.25f) % 1.05f) * w
                val ry = (((d * 0.291f) + fallProgress * 2.2f) % 1.0f) * h
                val len = if (isThumbnail) 8.dp.toPx() else 16.dp.toPx()
                drawLine(
                    color = Color(0xFFBAE6FD).copy(alpha = 0.34f),
                    start = Offset(rx, ry),
                    end = Offset(rx - len * 0.22f, ry + len),
                    strokeWidth = 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Unified Gallery Wallpaper renderer delegating to semi-realistic, atmospheric & kinetic drawers
 * across all 44 presets in Noviq, Paisajes, Arte, Animales, Música, and Universo.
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

    Canvas(modifier = modifier.fillMaxSize()) {
        val bgAlpha = when {
            isThumbnail -> if (isDark) 0.48f else 0.36f
            isDark -> 0.24f
            else -> 0.14f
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
        drawRealisticWallpaperPreset(
            preset = preset,
            phase = phase,
            isDark = isDark,
            s = alphaScale
        )
    }
}


