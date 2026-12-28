package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalActiveSpecialEvent
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * Vector programmatic representation of the official NOVIQ isotipo:
 * chunky rounded "N" fused smoothly into an outlined Q-speech bubble with bottom-right tail
 * and three centered dots inside a hollow chamber (`PathFillType.EvenOdd`).
 *
 * Includes morphing path-draw reveal, staggered 3-dot wave, and shimmer load sweep animations
 * with zero dependency on raster images.
 */
@Composable
fun NoviqOriginalEmblemVector(
    color: Color,
    accentColor: Color = color,
    dotColor: Color = color,
    shadowColor: Color? = null,
    shadowOffsetDp: Dp = 1.4.dp,
    animateEntrance: Boolean = false,
    animateLoop: Boolean = true,
    isThinking: Boolean = false,
    reduceMotion: Boolean = false,
    enableGlowAura: Boolean = false,
    enableShimmerSweep: Boolean = false,
    contentDescriptionText: String? = "Logotipo de Noviq",
    modifier: Modifier = Modifier
) {
    val shouldAnimateReveal = animateEntrance && !reduceMotion
    val revealAnim = remember { Animatable(if (shouldAnimateReveal) 0f else 1f) }

    LaunchedEffect(shouldAnimateReveal) {
        if (!shouldAnimateReveal) {
            revealAnim.snapTo(1f)
        } else {
            revealAnim.snapTo(0f)
            revealAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
            )
        }
    }

    val cyclePhase = if (reduceMotion || !animateLoop) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "noviq_emblem_cycle")
        val durationMs = if (isThinking) 1350 else 2800
        val phase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "emblem_wave_phase"
        )
        phase
    }

    val shimmerProgress = if (reduceMotion || (!enableShimmerSweep && !isThinking)) {
        -1f
    } else {
        val infinite = rememberInfiniteTransition(label = "noviq_emblem_shimmer")
        val s by infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isThinking) 1400 else 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "emblem_shimmer_x"
        )
        s
    }

    val outerPath = remember { Path() }
    val innerHolePath = remember { Path() }
    val combinedPath = remember { Path() }
    val tracePath = remember { Path() }
    val holeTracePath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    val semanticMod = if (contentDescriptionText != null) {
        modifier.semantics { contentDescription = contentDescriptionText }
    } else {
        modifier
    }

    Canvas(modifier = semanticMod) {
        val canvasW = size.width
        val canvasH = size.height
        if (canvasW <= 1f || canvasH <= 1f) return@Canvas

        // Maintain exact official glyph aspect ratio (100 x 68)
        val targetRatio = 100f / 68f
        val drawW = minOf(canvasW, canvasH * targetRatio)
        val drawH = drawW / targetRatio
        val ox = (canvasW - drawW) / 2f
        val oy = (canvasH - drawH) / 2f

        fun px(x: Float): Float = ox + (x / 100f) * drawW
        fun py(y: Float): Float = oy + (y / 68f) * drawH

        outerPath.reset()
        // Start at bottom of N left pillar
        outerPath.moveTo(px(12.5f), py(59.5f))
        outerPath.cubicTo(px(6.2f), py(59.5f), px(3.5f), py(54.8f), px(3.5f), py(48.0f))
        outerPath.lineTo(px(3.5f), py(16.0f))
        outerPath.cubicTo(px(3.5f), py(8.2f), px(8.2f), py(4.2f), px(14.8f), py(4.2f))
        outerPath.cubicTo(px(20.6f), py(4.2f), px(24.2f), py(8.0f), px(27.8f), py(13.0f))
        // Upper diagonal slope down into valley before Q bubble top
        outerPath.lineTo(px(39.0f), py(27.0f))
        // Q speech-bubble top dome
        outerPath.cubicTo(px(42.5f), py(12.2f), px(53.8f), py(3.8f), px(69.5f), py(3.8f))
        outerPath.cubicTo(px(86.4f), py(3.8f), px(96.6f), py(15.6f), px(96.6f), py(31.5f))
        outerPath.cubicTo(px(96.6f), py(39.2f), px(93.4f), py(46.2f), px(88.2f), py(51.2f))
        // Speech bubble pointed tail at ~5 o'clock
        outerPath.cubicTo(px(89.6f), py(56.5f), px(91.2f), py(61.4f), px(89.6f), py(64.0f))
        outerPath.cubicTo(px(88.0f), py(66.2f), px(84.4f), py(65.5f), px(80.4f), py(62.2f))
        outerPath.lineTo(px(75.5f), py(57.8f))
        // Bottom curve into N diagonal foot
        outerPath.cubicTo(px(68.8f), py(60.0f), px(61.0f), py(59.8f), px(54.8f), py(57.0f))
        outerPath.cubicTo(px(49.5f), py(60.2f), px(41.5f), py(60.0f), px(36.8f), py(54.0f))
        // Inner bottom diagonal face back to N's left vertical pillar
        outerPath.lineTo(px(22.6f), py(36.2f))
        outerPath.cubicTo(px(21.8f), py(35.0f), px(21.25f), py(35.8f), px(21.25f), py(38.2f))
        outerPath.lineTo(px(21.25f), py(50.5f))
        outerPath.cubicTo(px(21.25f), py(55.8f), px(17.8f), py(59.5f), px(12.5f), py(59.5f))
        outerPath.close()

        innerHolePath.reset()
        innerHolePath.moveTo(px(58.0f), py(14.0f))
        innerHolePath.cubicTo(px(57.2f), py(24.5f), px(57.2f), py(37.5f), px(58.0f), py(48.0f))
        innerHolePath.cubicTo(px(64.5f), py(51.5f), px(74.5f), py(51.2f), px(81.8f), py(45.8f))
        innerHolePath.cubicTo(px(86.8f), py(41.8f), px(87.8f), py(35.5f), px(87.2f), py(28.0f))
        innerHolePath.cubicTo(px(86.4f), py(18.8f), px(79.0f), py(12.2f), px(69.5f), py(12.0f))
        innerHolePath.cubicTo(px(64.2f), py(11.9f), px(60.2f), py(12.5f), px(58.0f), py(14.0f))
        innerHolePath.close()

        combinedPath.reset()
        combinedPath.fillType = PathFillType.EvenOdd
        combinedPath.addPath(outerPath)
        combinedPath.addPath(innerHolePath)

        val reveal = revealAnim.value.coerceIn(0f, 1f)
        val idleBreath = if (reduceMotion || !animateLoop) {
            1f
        } else {
            val amp = if (isThinking) 0.028f else 0.014f
            1f + sin(cyclePhase) * amp
        }

        val morphScale = if (reveal < 1f) {
            (0.86f + 0.14f * FastOutSlowInEasing.transform(reveal)) * idleBreath
        } else {
            idleBreath
        }

        // Optional ambient glow behind unframed hero
        if (enableGlowAura) {
            val auraPulse = if (reduceMotion) 0.5f else (0.5f + 0.5f * sin(cyclePhase))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = (0.26f + 0.12f * auraPulse) * reveal),
                        color.copy(alpha = (0.12f + 0.06f * auraPulse) * reveal),
                        Color.Transparent
                    ),
                    center = Offset(canvasW / 2f, canvasH / 2f),
                    radius = maxOf(canvasW, canvasH) * 0.62f
                ),
                radius = maxOf(canvasW, canvasH) * 0.62f,
                center = Offset(canvasW / 2f, canvasH / 2f)
            )
        }

        scale(scale = morphScale, pivot = Offset(canvasW / 2f, canvasH / 2f)) {
            // Optional 3D shadow depth (only once fill materializes)
            val fillReveal = ((reveal - 0.34f) / 0.54f).coerceIn(0f, 1f)
            val easedFillAlpha = FastOutSlowInEasing.transform(fillReveal)

            if (shadowColor != null && easedFillAlpha > 0.05f) {
                val shiftPx = shadowOffsetDp.toPx()
                val shadowPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addPath(combinedPath, Offset(shiftPx * 0.65f, shiftPx))
                }
                drawPath(
                    path = shadowPath,
                    color = shadowColor.copy(alpha = shadowColor.alpha * easedFillAlpha)
                )
            }

            // Phase 1 & morph transition: progressive luminous vector contour draw
            if (reveal < 0.99f) {
                val strokeProgress = (reveal / 0.66f).coerceIn(0f, 1f)
                val strokeFadeOut = if (reveal > 0.60f) {
                    (1f - ((reveal - 0.60f) / 0.39f)).coerceIn(0f, 1f)
                } else {
                    1f
                }
                if (strokeFadeOut > 0.01f) {
                    pathMeasure.setPath(outerPath, forceClosed = true)
                    val totalLen = pathMeasure.length
                    tracePath.reset()
                    pathMeasure.getSegment(0f, totalLen * strokeProgress, tracePath, startWithMoveTo = true)
                    val contourStrokeWidth = (drawW * 0.036f).coerceIn(1.6.dp.toPx(), 4.2.dp.toPx())
                    drawPath(
                        path = tracePath,
                        brush = Brush.linearGradient(
                            colors = listOf(color, accentColor, color),
                            start = Offset(ox, oy),
                            end = Offset(ox + drawW, oy + drawH)
                        ),
                        alpha = strokeFadeOut,
                        style = Stroke(
                            width = contourStrokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    val holeProgress = ((reveal - 0.22f) / 0.44f).coerceIn(0f, 1f)
                    if (holeProgress > 0f) {
                        pathMeasure.setPath(innerHolePath, forceClosed = true)
                        holeTracePath.reset()
                        pathMeasure.getSegment(0f, pathMeasure.length * holeProgress, holeTracePath, true)
                        drawPath(
                            path = holeTracePath,
                            color = accentColor.copy(alpha = 0.85f * strokeFadeOut),
                            style = Stroke(
                                width = contourStrokeWidth * 0.78f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }

            // Phase 2: Solid / Shimmer-Swept extracted EvenOdd silhouette
            if (easedFillAlpha > 0.01f) {
                val fillBrush = if (shimmerProgress >= -0.30f) {
                    val centerSweep = ox + drawW * shimmerProgress
                    val band = drawW * 0.28f
                    val highlight = lerp(color, Color.White, 0.58f)
                    Brush.linearGradient(
                        colors = listOf(color, highlight, accentColor, color),
                        start = Offset(centerSweep - band, oy),
                        end = Offset(centerSweep + band, oy + drawH)
                    )
                } else if (accentColor != color) {
                    Brush.linearGradient(
                        colors = listOf(color, lerp(color, accentColor, 0.35f)),
                        start = Offset(ox, oy),
                        end = Offset(ox + drawW, oy + drawH)
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(color, color),
                        start = Offset(ox, oy),
                        end = Offset(ox + drawW, oy + drawH)
                    )
                }

                drawPath(
                    path = combinedPath,
                    brush = fillBrush,
                    alpha = easedFillAlpha
                )

                // Soft thinking outline pulse around the glyph when actively processing
                if (isThinking && !reduceMotion) {
                    val pulseAlpha = 0.26f + 0.24f * (0.5f + 0.5f * sin(cyclePhase * 1.4f))
                    drawPath(
                        path = outerPath,
                        color = accentColor.copy(alpha = pulseAlpha),
                        style = Stroke(
                            width = (drawW * 0.022f).coerceIn(1.2.dp.toPx(), 3.dp.toPx()),
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            // 3 centered dots inside Q speech chamber with staggered reveal & live conversation wave
            val dotRadiusBase = drawW * 0.0285f
            val dotXs = listOf(64.0f, 72.4f, 80.8f)
            val dotYBase = py(31.8f)

            dotXs.forEachIndexed { idx, xNorm ->
                val dotStart = 0.48f + idx * 0.11f
                val dotReveal = ((reveal - dotStart) / 0.24f).coerceIn(0f, 1f)
                if (dotReveal > 0.01f) {
                    // Subtle elastic overshoot during entrance
                    val popScale = if (dotReveal < 1f) {
                        val s = FastOutSlowInEasing.transform(dotReveal)
                        if (s < 0.7f) (s / 0.7f) * 1.18f else 1.18f - ((s - 0.7f) / 0.3f) * 0.18f
                    } else {
                        1f
                    }
                    val waveAmp = when {
                        reduceMotion || !animateLoop -> 0f
                        isThinking -> drawH * 0.044f
                        else -> drawH * 0.016f
                    }
                    val waveSin = if (reduceMotion || !animateLoop) 0f else sin(cyclePhase - idx * 0.92f)
                    val dotY = dotYBase + waveSin * waveAmp
                    val dotPulseScale = if (reduceMotion || !animateLoop) {
                        1f
                    } else {
                        val pulseAmp = if (isThinking) 0.16f else 0.06f
                        1f + waveSin * pulseAmp
                    }
                    val cxDot = px(xNorm)

                    if (shadowColor != null) {
                        val shiftPx = shadowOffsetDp.toPx()
                        drawCircle(
                            color = shadowColor.copy(alpha = shadowColor.alpha * dotReveal),
                            radius = dotRadiusBase * popScale * dotPulseScale,
                            center = Offset(cxDot + shiftPx * 0.55f, dotY + shiftPx * 0.75f)
                        )
                    }

                    drawCircle(
                        color = dotColor.copy(alpha = dotReveal),
                        radius = dotRadiusBase * popScale * dotPulseScale,
                        center = Offset(cxDot, dotY)
                    )
                }
            }
        }
    }
}

@Composable
fun NoviqLogoBadge(
    @Suppress("UNUSED_PARAMETER") variant: VisualVariant,
    iconStyle: IconMonochromeStyle = IconMonochromeStyle.AUTOMATICO,
    isSelected: Boolean = false,
    reduceMotion: Boolean = false,
    respectSpecialEvent: Boolean = true,
    animateEntrance: Boolean = false,
    animateDots: Boolean = true,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp
) {
    val isDark = LocalIsDarkTheme.current
    val activeEvent = if (respectSpecialEvent) LocalActiveSpecialEvent.current else null

    val targetBorder = if (activeEvent != null) {
        activeEvent.primaryColor.copy(alpha = 0.85f)
    } else when (iconStyle) {
        IconMonochromeStyle.AUTOMATICO -> if (isDark) {
            if (isSelected) Color(0xFF7DD3FC) else Color(0xFF38BDF8).copy(alpha = 0.72f)
        } else {
            if (isSelected) Color(0xFF0284C7) else Color(0xFF38BDF8).copy(alpha = 0.65f)
        }
        IconMonochromeStyle.ICON_3D -> if (isSelected) Color.White else Color(0xFF60A5FA).copy(alpha = 0.85f)
        IconMonochromeStyle.CRISTAL -> if (isDark) Color(0xFF22D3EE).copy(alpha = 0.88f) else Color(0xFF0891B2).copy(alpha = 0.78f)
        IconMonochromeStyle.LIQUID_GLASS -> if (isSelected) Color.White else Color(0xFFE0F2FE).copy(alpha = 0.90f)
        IconMonochromeStyle.NEON -> if (isSelected) Color(0xFF00F5D4) else Color(0xFFF43F5E).copy(alpha = 0.88f)
        IconMonochromeStyle.GRADIENTE_NEGRO -> if (isSelected) Color(0xFFFBBF24) else Color(0xFF78716C).copy(alpha = 0.80f)
        IconMonochromeStyle.GRADIENTE_LUZ -> if (isSelected) Color(0xFFBE185D) else Color(0xFFF472B6).copy(alpha = 0.70f)
        IconMonochromeStyle.TREN_NEGRO -> if (isSelected) Color(0xFFF59E0B) else Color(0xFFD97706).copy(alpha = 0.65f)
        IconMonochromeStyle.TREN_BLANCO -> if (isSelected) Color(0xFF2563EB) else Color(0xFF60A5FA).copy(alpha = 0.70f)
        IconMonochromeStyle.CENIT_BLANCO -> if (isSelected) Color(0xFF059669) else Color(0xFF10B981).copy(alpha = 0.68f)
        IconMonochromeStyle.PERLA_AURORA -> if (isSelected) Color(0xFFA855F7) else Color(0xFFFDE68A).copy(alpha = 0.85f)
        IconMonochromeStyle.ESTATICO -> if (isSelected) Color(0xFF2DD4BF) else Color(0xFF14B8A6).copy(alpha = 0.65f)
        IconMonochromeStyle.CENIT_DARK -> if (isSelected) Color(0xFFA5B4FC) else Color(0xFF6366F1).copy(alpha = 0.75f)
        IconMonochromeStyle.SIMPLE -> if (isSelected) Color(0xFFA1A1AA) else Color(0xFF71717A).copy(alpha = 0.55f)
        IconMonochromeStyle.NEGRO_PURO -> if (isSelected) Color.White else Color(0xFF27272A)
        IconMonochromeStyle.BLANCO_PURO -> if (isSelected) Color.Black else Color(0xFFE4E4E7)
    }

    val targetEmblemTint = if (activeEvent != null) {
        Color.White
    } else when (iconStyle) {
        IconMonochromeStyle.AUTOMATICO -> if (isDark) Color(0xFFF0F9FF) else Color(0xFF0F172A)
        IconMonochromeStyle.ICON_3D -> Color.White
        IconMonochromeStyle.CRISTAL -> if (isDark) Color(0xFFE0F2FE) else Color(0xFF083344)
        IconMonochromeStyle.LIQUID_GLASS -> if (isDark) Color.White else Color(0xFF0F172A)
        IconMonochromeStyle.NEON -> Color(0xFF22D3EE)
        IconMonochromeStyle.GRADIENTE_NEGRO -> Color(0xFFFEF3C7)
        IconMonochromeStyle.GRADIENTE_LUZ -> Color(0xFF831843)
        IconMonochromeStyle.TREN_NEGRO -> Color.White
        IconMonochromeStyle.TREN_BLANCO -> Color(0xFF0F172A)
        IconMonochromeStyle.CENIT_BLANCO -> Color(0xFF111827)
        IconMonochromeStyle.PERLA_AURORA -> Color(0xFF312E81)
        IconMonochromeStyle.ESTATICO -> Color(0xFFECFDF5)
        IconMonochromeStyle.CENIT_DARK -> Color(0xFFE0E7FF)
        IconMonochromeStyle.SIMPLE -> if (isDark) Color(0xFFF4F4F5) else Color(0xFF27272A)
        IconMonochromeStyle.NEGRO_PURO -> Color.White
        IconMonochromeStyle.BLANCO_PURO -> Color.Black
    }

    val targetAccentTint = if (activeEvent != null) {
        activeEvent.tertiaryColor
    } else when (iconStyle) {
        IconMonochromeStyle.AUTOMATICO -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        IconMonochromeStyle.ICON_3D -> Color(0xFFBAE6FD)
        IconMonochromeStyle.CRISTAL -> if (isDark) Color(0xFF67E8F9) else Color(0xFF0891B2)
        IconMonochromeStyle.LIQUID_GLASS -> if (isDark) Color(0xFF7DD3FC) else Color(0xFF2563EB)
        IconMonochromeStyle.NEON -> Color(0xFFF472B6)
        IconMonochromeStyle.GRADIENTE_NEGRO -> Color(0xFFFBBF24)
        IconMonochromeStyle.GRADIENTE_LUZ -> Color(0xFFBE185D)
        IconMonochromeStyle.TREN_NEGRO -> Color(0xFFFBBF24)
        IconMonochromeStyle.TREN_BLANCO -> Color(0xFF2563EB)
        IconMonochromeStyle.CENIT_BLANCO -> Color(0xFF059669)
        IconMonochromeStyle.PERLA_AURORA -> Color(0xFF7C3AED)
        IconMonochromeStyle.ESTATICO -> Color(0xFF5EEAD4)
        IconMonochromeStyle.CENIT_DARK -> Color(0xFFA5B4FC)
        IconMonochromeStyle.SIMPLE -> targetEmblemTint
        IconMonochromeStyle.NEGRO_PURO -> Color.White
        IconMonochromeStyle.BLANCO_PURO -> Color.Black
    }

    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = if (reduceMotion) tween(0) else tween(260),
        label = "icon_border"
    )
    val emblemTint by animateColorAsState(
        targetValue = targetEmblemTint,
        animationSpec = if (reduceMotion) tween(0) else tween(260),
        label = "icon_emblem_tint"
    )
    val accentTint by animateColorAsState(
        targetValue = targetAccentTint,
        animationSpec = if (reduceMotion) tween(0) else tween(260),
        label = "icon_accent_tint"
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected && !reduceMotion) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (activeEvent != null) {
        Brush.linearGradient(
            colors = listOf(activeEvent.primaryColor, activeEvent.secondaryColor, activeEvent.tertiaryColor.copy(alpha = 0.85f)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
    } else when (iconStyle) {
        IconMonochromeStyle.AUTOMATICO -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF071022), Color(0xFF0F2042), Color(0xFF172554)),
                start = Offset.Zero,
                end = Offset(140f, 140f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF0F9FF), Color(0xFFBAE6FD)),
                start = Offset.Zero,
                end = Offset(140f, 140f)
            )
        }
        IconMonochromeStyle.ICON_3D -> Brush.linearGradient(
            colors = listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF38BDF8)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.CRISTAL -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF042F2E), Color(0xFF0E7490), Color(0xFF0284C7)),
                start = Offset.Zero,
                end = Offset(140f, 140f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFECFEFF), Color(0xFFA5F3FC), Color(0xFF38BDF8)),
                start = Offset.Zero,
                end = Offset(140f, 140f)
            )
        }
        IconMonochromeStyle.LIQUID_GLASS -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF0D1E3A).copy(alpha = 0.88f), Color(0xFF182C54).copy(alpha = 0.82f), Color(0xFF1E3A6E).copy(alpha = 0.88f)),
                start = Offset.Zero,
                end = Offset(140f, 140f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFF0F9FF).copy(alpha = 0.85f), Color(0xFFDBEAFE).copy(alpha = 0.80f), Color(0xFFE0E7FF).copy(alpha = 0.85f)),
                start = Offset.Zero,
                end = Offset(140f, 140f)
            )
        }
        IconMonochromeStyle.NEON -> Brush.linearGradient(
            colors = listOf(Color(0xFF05040F), Color(0xFF1A0B2E), Color(0xFF3B0764)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.GRADIENTE_NEGRO -> Brush.linearGradient(
            colors = listOf(Color(0xFF0C0A09), Color(0xFF292524), Color(0xFF44403C)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.GRADIENTE_LUZ -> Brush.linearGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFFE4E6), Color(0xFFF3E8FF)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.TREN_NEGRO -> Brush.verticalGradient(
            colors = listOf(Color(0xFF09090B), Color(0xFF18181B), Color(0xFF09090B))
        )
        IconMonochromeStyle.TREN_BLANCO -> Brush.verticalGradient(
            colors = listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFFF1F5F9))
        )
        IconMonochromeStyle.CENIT_BLANCO -> Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFC), Color(0xFFECFDF5))
        )
        IconMonochromeStyle.PERLA_AURORA -> Brush.linearGradient(
            colors = listOf(Color(0xFFFAF5FF), Color(0xFFE0F2FE), Color(0xFFFEF3C7)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.ESTATICO -> Brush.linearGradient(
            colors = listOf(Color(0xFF0F3D3E), Color(0xFF115E59))
        )
        IconMonochromeStyle.CENIT_DARK -> Brush.linearGradient(
            colors = listOf(Color(0xFF0A0D24), Color(0xFF1E1B4B), Color(0xFF312E81)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.SIMPLE -> if (isDark) {
            Brush.linearGradient(listOf(Color(0xFF3F3F46), Color(0xFF27272A)))
        } else {
            Brush.linearGradient(listOf(Color(0xFFF4F4F5), Color(0xFFD4D4D8)))
        }
        IconMonochromeStyle.NEGRO_PURO -> Brush.linearGradient(
            listOf(Color(0xFF000000), Color(0xFF000000))
        )
        IconMonochromeStyle.BLANCO_PURO -> Brush.linearGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF))
        )
    }

    val sheenBrush = when (iconStyle) {
        IconMonochromeStyle.AUTOMATICO -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.14f else 0.45f), Color.Transparent)
        )
        IconMonochromeStyle.CRISTAL -> Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = if (isDark) 0.26f else 0.52f), Color.Transparent, Color(0xFF22D3EE).copy(alpha = 0.18f)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.LIQUID_GLASS -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.30f else 0.72f), Color.White.copy(alpha = 0.08f), Color.Transparent)
        )
        IconMonochromeStyle.ICON_3D, IconMonochromeStyle.PERLA_AURORA -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.28f), Color.Transparent, Color.Black.copy(alpha = 0.14f))
        )
        IconMonochromeStyle.SIMPLE -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.10f else 0.45f), Color.Black.copy(alpha = 0.08f))
        )
        else -> null
    }

    val has3DReliefShadow = iconStyle == IconMonochromeStyle.SIMPLE ||
        iconStyle == IconMonochromeStyle.ICON_3D ||
        iconStyle == IconMonochromeStyle.LIQUID_GLASS ||
        iconStyle == IconMonochromeStyle.PERLA_AURORA ||
        iconStyle == IconMonochromeStyle.AUTOMATICO

    val reliefShadowColor = if (has3DReliefShadow) {
        Color.Black.copy(alpha = if (iconStyle == IconMonochromeStyle.SIMPLE) 0.24f else 0.32f)
    } else null

    val borderWidth = if (isSelected) 2.dp else 1.2.dp
    val effectiveBorderBrush: Brush = when {
        activeEvent != null -> Brush.linearGradient(listOf(borderColor, activeEvent.tertiaryColor))
        iconStyle == IconMonochromeStyle.LIQUID_GLASS -> Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.92f), Color(0xFF7DD3FC).copy(alpha = 0.78f), Color(0xFFC4B5FD).copy(alpha = 0.85f)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        iconStyle == IconMonochromeStyle.NEON -> Brush.linearGradient(
            colors = listOf(Color(0xFF00F5D4), Color(0xFF38BDF8), Color(0xFFF43F5E)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        else -> Brush.linearGradient(listOf(borderColor, borderColor))
    }

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .then(
                if (has3DReliefShadow) {
                    Modifier.shadow(
                        elevation = if (iconStyle == IconMonochromeStyle.ICON_3D) 6.dp else 3.dp,
                        shape = shape,
                        clip = false
                    )
                } else Modifier
            )
            .clip(shape)
            .background(bgBrush)
            .then(if (sheenBrush != null) Modifier.background(sheenBrush) else Modifier)
            .border(BorderStroke(borderWidth, effectiveBorderBrush), shape),
        contentAlignment = Alignment.Center
    ) {
        // Glassmorphism fluid caustic orbs & refractive lens for LIQUID_GLASS
        if (iconStyle == IconMonochromeStyle.LIQUID_GLASS && activeEvent == null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = if (isDark) 0.55f else 0.48f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.20f, h * 0.20f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w * 0.20f, h * 0.20f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFA78BFA).copy(alpha = if (isDark) 0.50f else 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.85f, h * 0.82f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.85f, h * 0.82f)
                )
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (isDark) 0.34f else 0.68f), Color.Transparent)
                    ),
                    topLeft = Offset(w * 0.12f, h * 0.06f),
                    size = androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.38f)
                )
            }
        }

        // Prismatic crystal facets for CRISTAL
        if (iconStyle == IconMonochromeStyle.CRISTAL && activeEvent == null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val facetPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.68f, 0f)
                    lineTo(0f, h * 0.72f)
                    close()
                }
                drawPath(
                    path = facetPath,
                    color = Color.White.copy(alpha = if (isDark) 0.14f else 0.35f)
                )
                drawLine(
                    color = Color.White.copy(alpha = if (isDark) 0.26f else 0.55f),
                    start = Offset(w * 0.68f, 0f),
                    end = Offset(0f, h * 0.72f),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }

        // Subtle day/night corner cue for AUTOMATICO
        if (iconStyle == IconMonochromeStyle.AUTOMATICO && activeEvent == null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (isDark) Color(0xFF38BDF8) else Color(0xFFF59E0B)).copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.84f, h * 0.18f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(w * 0.84f, h * 0.18f)
                )
            }
        }

        if (iconStyle == IconMonochromeStyle.TREN_NEGRO || iconStyle == IconMonochromeStyle.TREN_BLANCO) {
            val railColor = if (iconStyle == IconMonochromeStyle.TREN_NEGRO) {
                Color(0xFFF59E0B).copy(alpha = 0.45f)
            } else {
                Color(0xFF2563EB).copy(alpha = 0.35f)
            }
            val secondaryRailColor = if (iconStyle == IconMonochromeStyle.TREN_NEGRO) {
                Color.White.copy(alpha = 0.16f)
            } else {
                Color(0xFF0F172A).copy(alpha = 0.14f)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 1.8.dp.toPx()
                drawLine(secondaryRailColor, Offset(0f, this.size.height * 0.19f), Offset(this.size.width, this.size.height * 0.19f), strokeWidth = stroke)
                drawLine(railColor, Offset(0f, this.size.height * 0.25f), Offset(this.size.width, this.size.height * 0.25f), strokeWidth = stroke * 1.1f)
                drawLine(railColor, Offset(0f, this.size.height * 0.75f), Offset(this.size.width, this.size.height * 0.75f), strokeWidth = stroke * 1.1f)
                drawLine(secondaryRailColor, Offset(0f, this.size.height * 0.81f), Offset(this.size.width, this.size.height * 0.81f), strokeWidth = stroke)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding((size * 0.16f).coerceAtLeast(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            NoviqOriginalEmblemVector(
                color = emblemTint,
                accentColor = accentTint,
                dotColor = emblemTint,
                shadowColor = reliefShadowColor,
                shadowOffsetDp = 1.6.dp,
                animateEntrance = animateEntrance,
                animateLoop = animateDots && !reduceMotion,
                isThinking = isSelected,
                reduceMotion = reduceMotion,
                enableGlowAura = false,
                enableShimmerSweep = animateEntrance || isSelected,
                contentDescriptionText = "Logotipo de Noviq",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
