package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.remote.LiveDayWeatherRepository
import com.example.data.repository.LanguageBackdropStyle
import com.example.data.repository.MathBackdropStyle
import com.example.data.repository.ScienceBackdropStyle
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared semi-realistic frosted glass pane helper inspired by layered 3D glassmorphism cards.
 */
internal fun DrawScope.drawSemiRealisticGlassCard(
    center: Offset,
    cardSize: Size,
    cornerRadiusPx: Float,
    isDark: Boolean,
    tintA: Color,
    tintB: Color,
    alphaScale: Float = 1f,
    rotationDeg: Float = 0f
) {
    val topLeft = Offset(center.x - cardSize.width / 2f, center.y - cardSize.height / 2f)
    rotate(degrees = rotationDeg, pivot = center) {
        // Soft shadow depth beneath glass pane
        drawRoundRect(
            color = Color.Black.copy(alpha = (if (isDark) 0.34f else 0.12f) * alphaScale.coerceAtMost(1.2f)),
            topLeft = Offset(topLeft.x + 2.dp.toPx(), topLeft.y + 8.dp.toPx()),
            size = cardSize,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
        )
        // Translucent frosted glass fill with diagonal specular sheen
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (isDark) 0.16f else 0.36f) * alphaScale),
                    tintA.copy(alpha = (if (isDark) 0.12f else 0.16f) * alphaScale),
                    tintB.copy(alpha = (if (isDark) 0.08f else 0.11f) * alphaScale),
                    Color.White.copy(alpha = (if (isDark) 0.06f else 0.22f) * alphaScale)
                ),
                start = topLeft,
                end = Offset(topLeft.x + cardSize.width, topLeft.y + cardSize.height)
            ),
            topLeft = topLeft,
            size = cardSize,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
        )
        // Specular rim border
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (isDark) 0.36f else 0.65f) * alphaScale),
                    tintA.copy(alpha = (if (isDark) 0.22f else 0.32f) * alphaScale),
                    Color.White.copy(alpha = (if (isDark) 0.14f else 0.28f) * alphaScale)
                ),
                start = topLeft,
                end = Offset(topLeft.x + cardSize.width, topLeft.y + cardSize.height)
            ),
            topLeft = topLeft,
            size = cardSize,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            style = Stroke(width = 1.25.dp.toPx())
        )
    }
}

private fun DrawScope.drawGlassSphereOrb(
    center: Offset,
    radius: Float,
    highlight: Color,
    bodyColor: Color,
    isDark: Boolean,
    alphaScale: Float = 1f
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = (if (isDark) 0.56f else 0.72f) * alphaScale),
                highlight.copy(alpha = (if (isDark) 0.42f else 0.36f) * alphaScale),
                bodyColor.copy(alpha = (if (isDark) 0.22f else 0.18f) * alphaScale),
                Color.Transparent
            ),
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
            radius = radius * 1.4f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = (if (isDark) 0.28f else 0.48f) * alphaScale),
        radius = radius,
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )
}

// =========================================================================
// 1. MATEMÁTICAS — 7 Centered Semi-Realistic Glassmorphism Themes
// =========================================================================

@Composable
fun MathGlassBackdropCanvas(
    style: MathBackdropStyle,
    phase: Float,
    isDark: Boolean,
    primary: Color,
    tertiary: Color,
    baseBackground: Color,
    isModerate: Boolean = false,
    isThumbnail: Boolean = false,
    modifier: Modifier = Modifier
) {
    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val alphaScale = if (isThumbnail) 1.38f else 1f
        val cx = w * 0.50f
        val cy = h * if (isThumbnail) 0.50f else 0.46f
        val unit = minOf(w, h)

        val deepTint = if (isDark) Color(0xFF040B1A) else baseBackground
        val glowBlue = primary
        val glowCyan = tertiary

        // Ambient 3D gradient base
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowBlue.copy(alpha = (if (isDark) 0.24f else 0.14f) * alphaScale),
                    glowCyan.copy(alpha = (if (isDark) 0.10f else 0.06f) * alphaScale),
                    deepTint
                ),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.78f
            )
        )

        // Background glowing 3D spheres behind frosted pane
        drawGlassSphereOrb(
            center = Offset(cx - unit * 0.22f, cy - unit * 0.22f),
            radius = unit * 0.19f,
            highlight = glowCyan,
            bodyColor = glowBlue,
            isDark = isDark,
            alphaScale = 0.75f * alphaScale
        )
        drawGlassSphereOrb(
            center = Offset(cx + unit * 0.24f, cy + unit * 0.20f),
            radius = unit * 0.15f,
            highlight = glowBlue,
            bodyColor = glowCyan,
            isDark = isDark,
            alphaScale = 0.65f * alphaScale
        )

        // Centered translucent Glassmorphism showcase card
        val cardW = unit * (if (isThumbnail) 0.80f else 0.74f)
        val cardH = unit * (if (isThumbnail) 0.72f else 0.64f)
        drawSemiRealisticGlassCard(
            center = Offset(cx, cy),
            cardSize = Size(cardW, cardH),
            cornerRadiusPx = (if (isThumbnail) 14.dp else 28.dp).toPx(),
            isDark = isDark,
            tintA = glowBlue,
            tintB = glowCyan,
            alphaScale = 0.92f * alphaScale
        )

        val fgAlpha = (if (isDark) 0.58f else 0.44f) * alphaScale
        val strokeW = (if (isThumbnail) 1.4.dp else 2.2.dp).toPx()
        val fineW = (if (isThumbnail) 0.9.dp else 1.25.dp).toPx()

        when (style) {
            MathBackdropStyle.GEOMETRIA -> {
                // Rotating 3D Octahedron + compass arc + inscribed circle
                val r = cardW * 0.30f
                val yaw = phase
                val tilt = 0.42f + 0.12f * sin(phase * 0.7f)
                val top = Offset(cx, cy - r * 1.05f)
                val bottom = Offset(cx, cy + r * 1.05f)
                val ringPts = (0..3).map { idx ->
                    val ang = yaw + idx * (PI.toFloat() / 2f)
                    Offset(cx + r * cos(ang), cy + r * tilt * sin(ang))
                }
                // Lit glass facets
                for (i in 0..3) {
                    val pA = ringPts[i]
                    val pB = ringPts[(i + 1) % 4]
                    val face = Path().apply {
                        moveTo(top.x, top.y); lineTo(pA.x, pA.y); lineTo(pB.x, pB.y); close()
                    }
                    drawPath(face, color = (if (i % 2 == 0) glowBlue else glowCyan).copy(alpha = fgAlpha * 0.28f))
                    drawPath(face, color = Color.White.copy(alpha = fgAlpha * 0.65f), style = Stroke(fineW))
                    val low = Path().apply {
                        moveTo(bottom.x, bottom.y); lineTo(pA.x, pA.y); lineTo(pB.x, pB.y); close()
                    }
                    drawPath(low, color = glowBlue.copy(alpha = fgAlpha * 0.16f))
                    drawPath(low, color = glowCyan.copy(alpha = fgAlpha * 0.50f), style = Stroke(fineW))
                }
                drawCircle(
                    color = glowCyan.copy(alpha = fgAlpha * 0.38f),
                    radius = r * 1.18f,
                    center = Offset(cx, cy),
                    style = Stroke(fineW)
                )
            }

            MathBackdropStyle.TRIGONOMETRIA -> {
                // Unit circle with sweeping angle vector & projecting sin/cos waves
                val r = cardW * 0.26f
                val circleCenter = Offset(cx - cardW * 0.16f, cy)
                drawLine(
                    color = Color.White.copy(alpha = fgAlpha * 0.34f),
                    start = Offset(cx - cardW * 0.44f, cy),
                    end = Offset(cx + cardW * 0.44f, cy),
                    strokeWidth = fineW
                )
                drawLine(
                    color = Color.White.copy(alpha = fgAlpha * 0.34f),
                    start = Offset(circleCenter.x, cy - cardH * 0.38f),
                    end = Offset(circleCenter.x, cy + cardH * 0.38f),
                    strokeWidth = fineW
                )
                drawCircle(
                    color = glowBlue.copy(alpha = fgAlpha * 0.85f),
                    radius = r,
                    center = circleCenter,
                    style = Stroke(strokeW)
                )
                val px = circleCenter.x + r * cos(phase)
                val py = circleCenter.y - r * sin(phase)
                // Right triangle highlight inside unit circle
                fillPath.reset()
                fillPath.moveTo(circleCenter.x, circleCenter.y)
                fillPath.lineTo(px, circleCenter.y)
                fillPath.lineTo(px, py)
                fillPath.close()
                drawPath(fillPath, color = glowCyan.copy(alpha = fgAlpha * 0.32f))
                drawLine(glowCyan.copy(alpha = fgAlpha), circleCenter, Offset(px, py), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawCircle(Color.White.copy(alpha = fgAlpha), radius = (if (isThumbnail) 3.dp else 5.dp).toPx(), center = Offset(px, py))

                // Sine wave propagating right from the circle
                linePath.reset()
                val waveStartX = circleCenter.x + r * 1.1f
                val waveEndX = cx + cardW * 0.44f
                val steps = 28
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val wx = waveStartX + (waveEndX - waveStartX) * t
                    val wy = cy - r * sin(phase - t * 2.2f * PI.toFloat())
                    if (i == 0) linePath.moveTo(wx, wy) else linePath.lineTo(wx, wy)
                }
                drawPath(linePath, color = glowCyan.copy(alpha = fgAlpha * 0.85f), style = Stroke(strokeW, cap = StrokeCap.Round))
            }

            MathBackdropStyle.ARITMETICA -> {
                // Proportional golden glass blocks & balanced ratio arcs
                val barCount = 5
                val barW = cardW * 0.10f
                val gap = cardW * 0.055f
                val startX = cx - ((barCount * barW + (barCount - 1) * gap) / 2f)
                val baseY = cy + cardH * 0.28f
                val ratios = listOf(0.24f, 0.38f, 0.56f, 0.74f, 0.92f)
                ratios.forEachIndexed { idx, frac ->
                    val pulse = 1f + 0.08f * sin(phase + idx * 0.7f)
                    val bh = cardH * 0.54f * frac * pulse
                    val bx = startX + idx * (barW + gap)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                (if (idx % 2 == 0) glowCyan else glowBlue).copy(alpha = fgAlpha * 0.75f),
                                glowBlue.copy(alpha = fgAlpha * 0.25f)
                            )
                        ),
                        topLeft = Offset(bx, baseY - bh),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW * 0.35f, barW * 0.35f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = fgAlpha * 0.55f),
                        topLeft = Offset(bx, baseY - bh),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW * 0.35f, barW * 0.35f),
                        style = Stroke(fineW)
                    )
                }
                // Connecting proportion curve
                linePath.reset()
                ratios.forEachIndexed { idx, frac ->
                    val px = startX + idx * (barW + gap) + barW / 2f
                    val py = baseY - cardH * 0.54f * frac
                    if (idx == 0) linePath.moveTo(px, py) else linePath.lineTo(px, py)
                }
                drawPath(linePath, color = Color.White.copy(alpha = fgAlpha * 0.75f), style = Stroke(strokeW, cap = StrokeCap.Round))
            }

            MathBackdropStyle.ESTADISTICA -> {
                // Smooth Gaussian Bell Curve + frosted distribution area + scatter points
                val left = cx - cardW * 0.40f
                val right = cx + cardW * 0.40f
                val baseY = cy + cardH * 0.26f
                val peakH = cardH * 0.50f
                val shift = 0.08f * sin(phase * 0.8f)

                // Shaded histogram pillars behind bell curve
                val cols = 7
                val colW = (right - left) / (cols + 1.5f)
                for (i in 0 until cols) {
                    val u = ((i + 0.5f) / cols - 0.5f) * 3.6f - shift * 3f
                    val g = exp(-0.5f * u * u)
                    val ch = peakH * g * 0.88f
                    val x = left + (i + 0.75f) * ((right - left) / cols) - colW / 2f
                    drawRoundRect(
                        color = glowBlue.copy(alpha = fgAlpha * 0.30f),
                        topLeft = Offset(x, baseY - ch),
                        size = Size(colW, ch),
                        cornerRadius = CornerRadius(colW * 0.3f, colW * 0.3f)
                    )
                }

                linePath.reset()
                fillPath.reset()
                fillPath.moveTo(left, baseY)
                val samples = 36
                for (i in 0..samples) {
                    val t = i / samples.toFloat()
                    val u = (t - 0.5f - shift) * 4.2f
                    val g = exp(-0.5f * u * u)
                    val px = left + (right - left) * t
                    val py = baseY - peakH * g
                    if (i == 0) linePath.moveTo(px, py) else linePath.lineTo(px, py)
                    fillPath.lineTo(px, py)
                }
                fillPath.lineTo(right, baseY)
                fillPath.close()

                drawPath(
                    fillPath,
                    brush = Brush.verticalGradient(
                        listOf(glowCyan.copy(alpha = fgAlpha * 0.42f), Color.Transparent)
                    )
                )
                drawPath(linePath, color = glowCyan.copy(alpha = fgAlpha), style = Stroke(strokeW, cap = StrokeCap.Round))
            }

            MathBackdropStyle.CALCULO -> {
                // Smooth cubic curve with Riemann integral rectangles & sliding tangent vector
                val left = cx - cardW * 0.40f
                val right = cx + cardW * 0.40f
                val zeroY = cy + cardH * 0.20f
                val scaleY = cardH * 0.46f

                fun fn(xNorm: Float): Float {
                    // Smooth S-curve peaking nicely in card
                    val u = (xNorm - 0.5f) * 2.2f
                    return (0.48f + 0.32f * sin(u * 2.1f) + 0.14f * u).coerceIn(0.08f, 0.92f)
                }

                // Riemann rectangles
                val rectCount = if (isModerate) 5 else 8
                val stepW = (right - left) / rectCount
                for (i in 0 until rectCount) {
                    val tMid = (i + 0.5f) / rectCount
                    val fh = scaleY * fn(tMid)
                    drawRect(
                        color = glowBlue.copy(alpha = fgAlpha * 0.24f),
                        topLeft = Offset(left + i * stepW + 1.5.dp.toPx(), zeroY - fh),
                        size = Size(stepW - 3.dp.toPx(), fh)
                    )
                    drawRect(
                        color = glowCyan.copy(alpha = fgAlpha * 0.40f),
                        topLeft = Offset(left + i * stepW + 1.5.dp.toPx(), zeroY - fh),
                        size = Size(stepW - 3.dp.toPx(), fh),
                        style = Stroke(fineW * 0.8f)
                    )
                }

                // Function curve
                linePath.reset()
                for (i in 0..32) {
                    val t = i / 32f
                    val px = left + (right - left) * t
                    val py = zeroY - scaleY * fn(t)
                    if (i == 0) linePath.moveTo(px, py) else linePath.lineTo(px, py)
                }
                drawPath(linePath, color = Color.White.copy(alpha = fgAlpha * 0.92f), style = Stroke(strokeW, cap = StrokeCap.Round))

                // Sliding tangent line at x = tFocus
                val tFocus = 0.22f + 0.56f * ((sin(phase) + 1f) / 2f)
                val eps = 0.01f
                val fx = fn(tFocus)
                val slopePx = (fn(tFocus + eps) - fn(tFocus - eps)) / (2f * eps)
                val pt = Offset(left + (right - left) * tFocus, zeroY - scaleY * fx)
                val dx = cardW * 0.14f
                val dy = -(scaleY / (right - left)) * slopePx * dx
                drawLine(
                    color = Color(0xFFFDE047).copy(alpha = fgAlpha),
                    start = Offset(pt.x - dx, pt.y - dy),
                    end = Offset(pt.x + dx, pt.y + dy),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawCircle(Color(0xFFFDE047).copy(alpha = fgAlpha), radius = (if (isThumbnail) 3.dp else 5.dp).toPx(), center = pt)
            }

            MathBackdropStyle.NUMEROS -> {
                // Golden Phyllotaxis / Prime Number Spiral radiating from center
                val count = if (isThumbnail) 34 else 64
                val maxR = minOf(cardW, cardH) * 0.42f
                val goldenAngle = 2.3999632f // radians (~137.5 deg)
                drawCircle(
                    brush = Brush.radialGradient(listOf(glowCyan.copy(alpha = fgAlpha * 0.45f), Color.Transparent)),
                    radius = maxR * 0.55f,
                    center = Offset(cx, cy)
                )
                for (n in 1..count) {
                    val frac = n / count.toFloat()
                    val radius = maxR * sqrt(frac)
                    val angle = n * goldenAngle + phase * 0.35f
                    val pos = Offset(cx + radius * cos(angle), cy + radius * sin(angle))
                    val isPrimeHighlight = n in setOf(2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53, 59, 61)
                    val dotR = (if (isPrimeHighlight) 3.8f else 2.1f) * (if (isThumbnail) 0.6f else 1f)
                    drawCircle(
                        color = (if (isPrimeHighlight) Color.White else glowCyan).copy(alpha = fgAlpha * (if (isPrimeHighlight) 0.95f else 0.55f)),
                        radius = dotR.dp.toPx(),
                        center = pos
                    )
                }
            }

            MathBackdropStyle.ALGEBRA -> {
                // Centered Cartesian plane with dynamic parabola y = a(x-h)^2 + k & root rings
                val left = cx - cardW * 0.40f
                val right = cx + cardW * 0.40f
                val axisY = cy + cardH * 0.08f
                drawLine(Color.White.copy(alpha = fgAlpha * 0.35f), Offset(left, axisY), Offset(right, axisY), strokeWidth = fineW)
                drawLine(Color.White.copy(alpha = fgAlpha * 0.35f), Offset(cx, cy - cardH * 0.38f), Offset(cx, cy + cardH * 0.38f), strokeWidth = fineW)

                val shiftX = 0.14f * sin(phase)
                val shiftY = 0.08f * cos(phase * 1.2f)
                linePath.reset()
                val steps = 36
                for (i in 0..steps) {
                    val t = (i / steps.toFloat()) * 2f - 1f
                    val px = cx + t * cardW * 0.36f
                    val u = t - shiftX
                    val yVal = (u * u * 1.35f - 0.58f + shiftY)
                    val py = axisY - yVal * cardH * 0.42f
                    if (i == 0) linePath.moveTo(px, py) else linePath.lineTo(px, py)
                }
                drawPath(linePath, color = glowCyan.copy(alpha = fgAlpha * 0.95f), style = Stroke(strokeW, cap = StrokeCap.Round))

                // Real roots x1, x2 illuminated along x-axis
                val rootDelta = sqrt(((0.58f - shiftY) / 1.35f).coerceAtLeast(0.02f))
                listOf(shiftX - rootDelta, shiftX + rootDelta).forEach { rx ->
                    val rootX = cx + rx * cardW * 0.36f
                    drawCircle(
                        color = Color(0xFF38BDF8).copy(alpha = fgAlpha),
                        radius = (if (isThumbnail) 3.5.dp else 5.5.dp).toPx(),
                        center = Offset(rootX, axisY)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = fgAlpha * 0.85f),
                        radius = (if (isThumbnail) 1.5.dp else 2.6.dp).toPx(),
                        center = Offset(rootX, axisY)
                    )
                }
            }
        }
    }
}

// =========================================================================
// 2. CIENCIAS — Centered Rotating Atomic Core + Chemistry, Physics, Biology
// =========================================================================

@Composable
fun ScienceGlassBackdropCanvas(
    style: ScienceBackdropStyle,
    phase: Float,
    isDark: Boolean,
    primary: Color,
    tertiary: Color,
    baseBackground: Color,
    isModerate: Boolean = false,
    isThumbnail: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val alphaScale = if (isThumbnail) 1.38f else 1f
        val cx = w * 0.50f
        val cy = h * if (isThumbnail) 0.50f else 0.45f
        val unit = minOf(w, h)
        val teal = Color(0xFF14B8A6)
        val cyan = Color(0xFF38BDF8)

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    teal.copy(alpha = (if (isDark) 0.22f else 0.13f) * alphaScale),
                    primary.copy(alpha = (if (isDark) 0.12f else 0.06f) * alphaScale),
                    if (isDark) Color(0xFF030B16) else baseBackground
                ),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.78f
            )
        )

        val fgAlpha = (if (isDark) 0.72f else 0.56f) * alphaScale
        val cardW = unit * (if (isThumbnail) 0.80f else 0.72f)
        val cardH = unit * (if (isThumbnail) 0.72f else 0.62f)

        drawSemiRealisticGlassCard(
            center = Offset(cx, cy),
            cardSize = Size(cardW, cardH),
            cornerRadiusPx = (if (isThumbnail) 14.dp else 28.dp).toPx(),
            isDark = isDark,
            tintA = teal,
            tintB = cyan,
            alphaScale = 0.86f * alphaScale
        )

        when (style) {
            ScienceBackdropStyle.ATOM_CORE -> {
                val r = cardW * 0.42f
                val strokeW = (if (isThumbnail) 1.4.dp else 2.2.dp).toPx()

                // Luminous radial aura behind nucleus
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF7DD3FC).copy(alpha = fgAlpha * 0.52f),
                            teal.copy(alpha = fgAlpha * 0.26f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = r * 0.92f
                    ),
                    radius = r * 0.92f,
                    center = Offset(cx, cy)
                )

                // 3 Tilted 3D Elliptical Shells + Electron Particles
                val shellAngles = listOf(-28f, 32f, 90f)
                shellAngles.forEachIndexed { idx, deg ->
                    val shellCol = when (idx) {
                        0 -> cyan
                        1 -> teal
                        else -> primary
                    }
                    rotate(degrees = deg, pivot = Offset(cx, cy)) {
                        drawOval(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    shellCol.copy(alpha = fgAlpha * 0.24f),
                                    Color.White.copy(alpha = fgAlpha * 0.72f),
                                    shellCol.copy(alpha = fgAlpha * 0.45f),
                                    shellCol.copy(alpha = fgAlpha * 0.24f)
                                ),
                                center = Offset(cx, cy)
                            ),
                            topLeft = Offset(cx - r, cy - r * 0.36f),
                            size = Size(r * 2f, r * 0.72f),
                            style = Stroke(width = strokeW)
                        )
                        val eAngle = phase * (1.2f + idx * 0.25f) + idx * 2.1f
                        val ex = cx + r * cos(eAngle)
                        val ey = cy + r * 0.36f * sin(eAngle)
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color.White.copy(alpha = fgAlpha), shellCol.copy(alpha = fgAlpha * 0.4f), Color.Transparent)),
                            radius = (if (isThumbnail) 5.dp else 10.dp).toPx(),
                            center = Offset(ex, ey)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = fgAlpha),
                            radius = (if (isThumbnail) 2.5.dp else 4.2.dp).toPx(),
                            center = Offset(ex, ey)
                        )
                    }
                }

                // Centered Glowing Nucleus with Rotating Protons & Neutrons
                val nucleonOrbitR = r * 0.14f
                val nucleonRadius = (if (isThumbnail) 4.2.dp else 7.2.dp).toPx()
                val nucleonSpin = phase * 1.6f
                // Core central bloom
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White.copy(alpha = fgAlpha * 0.9f), cyan.copy(alpha = fgAlpha * 0.5f), Color.Transparent)),
                    radius = nucleonRadius * 3.1f,
                    center = Offset(cx, cy)
                )
                val nucleons = listOf(
                    Triple(0f, 1.0f, true),
                    Triple(1.05f, 0.92f, false),
                    Triple(2.10f, 1.05f, true),
                    Triple(3.15f, 0.88f, false),
                    Triple(4.20f, 1.02f, true),
                    Triple(5.24f, 0.95f, false)
                )
                nucleons.forEachIndexed { idx, (offsetAng, distMult, isProton) ->
                    val ang = nucleonSpin + offsetAng
                    val depth = sin(ang)
                    val px = cx + nucleonOrbitR * distMult * cos(ang)
                    val py = cy + nucleonOrbitR * distMult * 0.72f * sin(ang + idx * 0.3f)
                    val baseColor = if (isProton) Color(0xFFFB7185) else Color(0xFF38BDF8)
                    val nRad = nucleonRadius * (0.85f + 0.20f * depth)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = fgAlpha),
                                baseColor.copy(alpha = fgAlpha * 0.92f),
                                baseColor.copy(alpha = fgAlpha * 0.45f)
                            ),
                            center = Offset(px - nRad * 0.3f, py - nRad * 0.3f),
                            radius = nRad * 1.3f
                        ),
                        radius = nRad,
                        center = Offset(px, py)
                    )
                }
            }

            ScienceBackdropStyle.QUIMICA -> {
                // Interlocking aromatic benzene hexagon + glass lab spheres & rising bubbles
                val r = cardW * 0.24f
                val strokeW = (if (isThumbnail) 1.5.dp else 2.5.dp).toPx()
                val hexCenter = Offset(cx, cy)

                rotate(degrees = 10f * sin(phase * 0.7f), pivot = hexCenter) {
                    val hexPath = Path()
                    val pts = (0..5).map { i ->
                        val a = i * (PI.toFloat() / 3f) - PI.toFloat() / 6f
                        Offset(hexCenter.x + r * cos(a), hexCenter.y + r * sin(a))
                    }
                    pts.forEachIndexed { idx, p -> if (idx == 0) hexPath.moveTo(p.x, p.y) else hexPath.lineTo(p.x, p.y) }
                    hexPath.close()

                    drawPath(hexPath, color = teal.copy(alpha = fgAlpha * 0.20f))
                    drawPath(hexPath, color = cyan.copy(alpha = fgAlpha * 0.85f), style = Stroke(strokeW, join = StrokeJoin.Round))
                    drawCircle(color = Color.White.copy(alpha = fgAlpha * 0.65f), radius = r * 0.56f, center = hexCenter, style = Stroke(strokeW * 0.8f))

                    // Molecular bonds & glowing atom spheres at vertices
                    pts.forEachIndexed { idx, p ->
                        val ext = Offset(
                            hexCenter.x + r * 1.48f * cos(idx * (PI.toFloat() / 3f) - PI.toFloat() / 6f),
                            hexCenter.y + r * 1.48f * sin(idx * (PI.toFloat() / 3f) - PI.toFloat() / 6f)
                        )
                        if (idx % 2 == 0) {
                            drawLine(Color.White.copy(alpha = fgAlpha * 0.6f), p, ext, strokeWidth = strokeW * 0.85f)
                            drawGlassSphereOrb(
                                center = ext,
                                radius = (if (isThumbnail) 4.dp else 8.dp).toPx(),
                                highlight = if (idx == 0) Color(0xFF34D399) else cyan,
                                bodyColor = teal,
                                isDark = isDark,
                                alphaScale = alphaScale
                            )
                        }
                        drawCircle(Color.White.copy(alpha = fgAlpha * 0.9f), radius = (if (isThumbnail) 2.5.dp else 4.dp).toPx(), center = p)
                    }
                }
            }

            ScienceBackdropStyle.FISICA -> {
                // Symmetric Dipole Magnetic Field Lines + harmonic traveling wave
                val leftPole = Offset(cx - cardW * 0.18f, cy)
                val rightPole = Offset(cx + cardW * 0.18f, cy)
                val strokeW = (if (isThumbnail) 1.3.dp else 2.dp).toPx()

                for (loop in 1..3) {
                    val arcH = cardH * (0.14f * loop)
                    val topLoop = Path().apply {
                        moveTo(leftPole.x, leftPole.y)
                        cubicTo(leftPole.x, cy - arcH * 1.25f, rightPole.x, cy - arcH * 1.25f, rightPole.x, rightPole.y)
                    }
                    val botLoop = Path().apply {
                        moveTo(leftPole.x, leftPole.y)
                        cubicTo(leftPole.x, cy + arcH * 1.25f, rightPole.x, cy + arcH * 1.25f, rightPole.x, rightPole.y)
                    }
                    val col = if (loop % 2 == 0) cyan else teal
                    drawPath(topLoop, color = col.copy(alpha = fgAlpha * 0.68f), style = Stroke(strokeW, cap = StrokeCap.Round))
                    drawPath(botLoop, color = col.copy(alpha = fgAlpha * 0.68f), style = Stroke(strokeW, cap = StrokeCap.Round))

                    // Animated magnetic flux pulse gliding along loop
                    val t = ((phase / (2f * PI.toFloat())) + loop * 0.25f) % 1f
                    val px = leftPole.x + (rightPole.x - leftPole.x) * t
                    val py = cy - sin(t * PI.toFloat()) * arcH * 0.94f
                    drawCircle(Color.White.copy(alpha = fgAlpha * 0.9f), radius = (if (isThumbnail) 2.2.dp else 3.8.dp).toPx(), center = Offset(px, py))
                }
                drawGlassSphereOrb(leftPole, (if (isThumbnail) 6.dp else 12.dp).toPx(), Color(0xFFFB7185), primary, isDark, alphaScale)
                drawGlassSphereOrb(rightPole, (if (isThumbnail) 6.dp else 12.dp).toPx(), cyan, teal, isDark, alphaScale)
            }

            ScienceBackdropStyle.BIOLOGIA -> {
                // Rotating 3D DNA Double Helix in Glassmorphism
                val helixTop = cy - cardH * 0.36f
                val helixBot = cy + cardH * 0.36f
                val amp = cardW * 0.16f
                val rungs = if (isThumbnail) 8 else 12
                val strokeW = (if (isThumbnail) 1.5.dp else 2.5.dp).toPx()

                val strandA = Path()
                val strandB = Path()
                for (i in 0..32) {
                    val t = i / 32f
                    val y = helixTop + (helixBot - helixTop) * t
                    val ang = t * 2.4f * PI.toFloat() + phase
                    val xA = cx + amp * sin(ang)
                    val xB = cx - amp * sin(ang)
                    if (i == 0) {
                        strandA.moveTo(xA, y)
                        strandB.moveTo(xB, y)
                    } else {
                        strandA.lineTo(xA, y)
                        strandB.lineTo(xB, y)
                    }
                }
                for (r in 1 until rungs) {
                    val t = r / rungs.toFloat()
                    val y = helixTop + (helixBot - helixTop) * t
                    val ang = t * 2.4f * PI.toFloat() + phase
                    val depth = cos(ang)
                    val xA = cx + amp * sin(ang)
                    val xB = cx - amp * sin(ang)
                    val rungAlpha = (0.35f + 0.50f * abs(depth)) * fgAlpha
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(cyan.copy(alpha = rungAlpha), Color(0xFF34D399).copy(alpha = rungAlpha))),
                        start = Offset(xA, y),
                        end = Offset(xB, y),
                        strokeWidth = strokeW * 0.85f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(Color.White.copy(alpha = rungAlpha), radius = (if (isThumbnail) 2.2.dp else 3.8.dp).toPx(), center = Offset(xA, y))
                    drawCircle(teal.copy(alpha = rungAlpha), radius = (if (isThumbnail) 2.2.dp else 3.8.dp).toPx(), center = Offset(xB, y))
                }
                drawPath(strandA, color = cyan.copy(alpha = fgAlpha * 0.9f), style = Stroke(strokeW, cap = StrokeCap.Round))
                drawPath(strandB, color = Color(0xFF34D399).copy(alpha = fgAlpha * 0.9f), style = Stroke(strokeW, cap = StrokeCap.Round))
            }
        }
    }
}

// =========================================================================
// 3. LENGUAJE — Glassmorphism Voice Waves, Poetry & Grammar Constellations
// =========================================================================

@Composable
fun LanguageGlassBackdropCanvas(
    style: LanguageBackdropStyle,
    phase: Float,
    isDark: Boolean,
    primary: Color,
    tertiary: Color,
    baseBackground: Color,
    isModerate: Boolean = false,
    isThumbnail: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val alphaScale = if (isThumbnail) 1.38f else 1f
        val cx = w * 0.50f
        val cy = h * if (isThumbnail) 0.50f else 0.45f
        val unit = minOf(w, h)
        val violet = Color(0xFFA855F7)
        val rose = Color(0xFFF472B6)
        val sky = Color(0xFF38BDF8)

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    violet.copy(alpha = (if (isDark) 0.24f else 0.14f) * alphaScale),
                    sky.copy(alpha = (if (isDark) 0.11f else 0.06f) * alphaScale),
                    if (isDark) Color(0xFF0A0618) else baseBackground
                ),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.78f
            )
        )

        val cardW = unit * (if (isThumbnail) 0.80f else 0.72f)
        val cardH = unit * (if (isThumbnail) 0.72f else 0.62f)
        drawSemiRealisticGlassCard(
            center = Offset(cx, cy),
            cardSize = Size(cardW, cardH),
            cornerRadiusPx = (if (isThumbnail) 14.dp else 28.dp).toPx(),
            isDark = isDark,
            tintA = violet,
            tintB = sky,
            alphaScale = 0.88f * alphaScale
        )

        val fgAlpha = (if (isDark) 0.68f else 0.52f) * alphaScale
        val strokeW = (if (isThumbnail) 1.4.dp else 2.2.dp).toPx()

        when (style) {
            LanguageBackdropStyle.VOICE_WAVES -> {
                // Multi-ribbon vocal acoustic waveform + center voice resonance pulse
                val waveSpan = cardW * 0.82f
                val startX = cx - waveSpan / 2f
                val harmonics = if (isModerate) 2 else 4
                for (band in 0 until harmonics) {
                    val path = Path()
                    val col = when (band % 3) {
                        0 -> sky
                        1 -> violet
                        else -> rose
                    }
                    val steps = 34
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val envelope = sin(t * PI.toFloat()).pow(1.4f)
                        val px = startX + waveSpan * t
                        val py = cy + envelope * cardH * 0.24f * sin(t * (7f + band * 2f) + phase * (1.2f + band * 0.3f) + band)
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(path, color = col.copy(alpha = fgAlpha * (0.85f - band * 0.14f)), style = Stroke(strokeW, cap = StrokeCap.Round))
                }
                // Central frosted microphone halo
                drawGlassSphereOrb(
                    center = Offset(cx, cy),
                    radius = (if (isThumbnail) 9.dp else 18.dp).toPx(),
                    highlight = Color.White,
                    bodyColor = violet,
                    isDark = isDark,
                    alphaScale = 0.9f * alphaScale
                )
            }

            LanguageBackdropStyle.POETRY_LETTERS -> {
                // Flowing calligraphic stanza ribbons inside manuscript lines + golden quill sparks
                val lineCount = 5
                for (i in 0 until lineCount) {
                    val y = cy - cardH * 0.22f + i * cardH * 0.11f
                    val len = cardW * (0.52f + 0.16f * sin(i * 1.4f + phase * 0.6f))
                    val sway = 6.dp.toPx() * sin(phase + i * 0.9f)
                    val p = Path().apply {
                        moveTo(cx - len / 2f, y)
                        quadraticTo(cx, y + sway, cx + len / 2f, y)
                    }
                    drawPath(
                        p,
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = fgAlpha * 0.78f), rose.copy(alpha = fgAlpha * 0.75f), Color.Transparent)),
                        style = Stroke(width = strokeW * (if (i == 1) 1.3f else 0.9f), cap = StrokeCap.Round)
                    )
                }
                // Sweeping quill flourish
                val quill = Path().apply {
                    moveTo(cx - cardW * 0.28f, cy + cardH * 0.24f)
                    cubicTo(cx - cardW * 0.08f, cy - cardH * 0.28f, cx + cardW * 0.22f, cy + cardH * 0.24f, cx + cardW * 0.30f, cy - cardH * 0.14f)
                }
                drawPath(quill, color = Color(0xFFFDE047).copy(alpha = fgAlpha * 0.72f), style = Stroke(strokeW * 1.2f, cap = StrokeCap.Round))
            }

            LanguageBackdropStyle.GRAMMAR_RHETORIC -> {
                // Connected syntax constellation nodes representing clauses & arguments
                val nodes = listOf(
                    Offset(cx - cardW * 0.28f, cy - cardH * 0.14f),
                    Offset(cx, cy - cardH * 0.22f),
                    Offset(cx + cardW * 0.26f, cy - cardH * 0.06f),
                    Offset(cx - cardW * 0.12f, cy + cardH * 0.18f),
                    Offset(cx + cardW * 0.18f, cy + cardH * 0.20f)
                )
                val links = listOf(0 to 1, 1 to 2, 0 to 3, 1 to 3, 3 to 4, 2 to 4)
                links.forEach { (a, b) ->
                    drawLine(
                        brush = Brush.linearGradient(listOf(sky.copy(alpha = fgAlpha * 0.6f), violet.copy(alpha = fgAlpha * 0.6f))),
                        start = nodes[a],
                        end = nodes[b],
                        strokeWidth = strokeW * 0.85f
                    )
                }
                nodes.forEachIndexed { idx, p ->
                    val pulse = 1f + 0.15f * sin(phase * 1.5f + idx)
                    drawGlassSphereOrb(
                        center = p,
                        radius = (if (isThumbnail) 5.dp else 11.dp).toPx() * pulse,
                        highlight = if (idx % 2 == 0) sky else rose,
                        bodyColor = violet,
                        isDark = isDark,
                        alphaScale = alphaScale
                    )
                }
            }
        }
    }
}

// =========================================================================
// 4. TEMA ANDROID — Interactive Google Pixel / Material 3 Expressive Shapes
// =========================================================================

@Composable
fun SystemAndroidInteractiveBackdrop(
    phase: Float,
    isDark: Boolean,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    baseBackground: Color,
    touchPos: Offset?,
    touchPulse: Float,
    isThumbnail: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val alphaScale = if (isThumbnail) 1.35f else 1f
        val unit = minOf(w, h)

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    primary.copy(alpha = (if (isDark) 0.24f else 0.15f) * alphaScale),
                    baseBackground,
                    secondary.copy(alpha = (if (isDark) 0.15f else 0.09f) * alphaScale),
                    tertiary.copy(alpha = (if (isDark) 0.20f else 0.12f) * alphaScale)
                )
            )
        )

        // Touch repel impulse factor
        fun repelOffset(shapeCenter: Offset): Offset {
            if (touchPos == null || touchPulse <= 0.005f) return Offset.Zero
            val dx = shapeCenter.x - touchPos.x
            val dy = shapeCenter.y - touchPos.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val reach = unit * 0.72f
            if (dist > reach) return Offset.Zero
            val strength = ((1f - dist / reach) * touchPulse * 24.dp.toPx())
            return Offset((dx / dist) * strength, (dy / dist) * strength)
        }

        // Shape 1: Expressive M3 Scallop Clover (Top-Left)
        val cloverBase = Offset(w * 0.24f + unit * 0.04f * cos(phase), h * 0.26f + unit * 0.03f * sin(phase))
        val cloverCenter = cloverBase + repelOffset(cloverBase)
        val cloverR = unit * (if (isThumbnail) 0.16f else 0.19f)
        val cloverRot = phase * 14f + touchPulse * 28f
        rotate(degrees = cloverRot, pivot = cloverCenter) {
            val petalOffset = cloverR * 0.42f
            listOf(
                Offset(-petalOffset, -petalOffset),
                Offset(petalOffset, -petalOffset),
                Offset(petalOffset, petalOffset),
                Offset(-petalOffset, petalOffset)
            ).forEach { off ->
                drawCircle(
                    color = primary.copy(alpha = (if (isDark) 0.22f else 0.18f) * alphaScale),
                    radius = cloverR * 0.56f,
                    center = cloverCenter + off
                )
            }
            drawCircle(
                color = Color.White.copy(alpha = (if (isDark) 0.24f else 0.45f) * alphaScale),
                radius = cloverR * 0.68f,
                center = cloverCenter,
                style = Stroke(1.3.dp.toPx())
            )
        }

        // Shape 2: Pixel Floating Glass Pill Capsule (Center-Right)
        val pillBase = Offset(w * 0.74f - unit * 0.04f * sin(phase), h * 0.48f + unit * 0.04f * cos(phase))
        val pillCenter = pillBase + repelOffset(pillBase)
        val pillSize = Size(unit * 0.40f, unit * 0.20f)
        drawSemiRealisticGlassCard(
            center = pillCenter,
            cardSize = pillSize,
            cornerRadiusPx = pillSize.height / 2f,
            isDark = isDark,
            tintA = tertiary,
            tintB = primary,
            alphaScale = 0.92f * alphaScale,
            rotationDeg = -22f + 5f * sin(phase) - touchPulse * 18f
        )

        // Shape 3: M3 Expressive Squircle (Bottom-Left)
        val sqBase = Offset(w * 0.28f + unit * 0.03f * sin(phase * 1.2f), h * 0.74f - unit * 0.03f * cos(phase))
        val sqCenter = sqBase + repelOffset(sqBase)
        val sqSide = unit * 0.28f
        drawSemiRealisticGlassCard(
            center = sqCenter,
            cardSize = Size(sqSide, sqSide),
            cornerRadiusPx = sqSide * 0.34f,
            isDark = isDark,
            tintA = secondary,
            tintB = tertiary,
            alphaScale = 0.88f * alphaScale,
            rotationDeg = 16f - 6f * cos(phase) + touchPulse * 22f
        )

        // Interactive M3 Glass Touch Ripples
        if (touchPos != null && touchPulse > 0.005f && !isThumbnail) {
            val expand = 1f - touchPulse
            listOf(0.18f, 0.34f).forEachIndexed { idx, radiusMult ->
                val ringR = unit * (0.06f + expand * radiusMult)
                drawCircle(
                    color = (if (idx == 0) primary else tertiary).copy(alpha = touchPulse * 0.55f),
                    radius = ringR,
                    center = touchPos,
                    style = Stroke(width = (2.4f - idx * 0.8f).dp.toPx())
                )
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = touchPulse * 0.38f), Color.Transparent)),
                radius = unit * 0.14f * (0.5f + expand),
                center = touchPos
            )
        }
    }
}

// =========================================================================
// 5. UNIVERSO — Interactive Deep Space + Live Sky Constellations & Meteors
// =========================================================================

private data class StarPoint(val x: Float, val y: Float, val r: Float, val depth: Float, val speed: Float)

private val deepSpaceStars = listOf(
    StarPoint(0.08f, 0.10f, 1.4f, 0.3f, 1.0f),
    StarPoint(0.18f, 0.22f, 2.3f, 0.7f, 1.3f),
    StarPoint(0.27f, 0.08f, 1.6f, 0.4f, 1.6f),
    StarPoint(0.36f, 0.18f, 2.5f, 0.9f, 0.8f),
    StarPoint(0.49f, 0.12f, 1.5f, 0.5f, 1.2f),
    StarPoint(0.61f, 0.21f, 2.2f, 0.8f, 1.1f),
    StarPoint(0.73f, 0.09f, 1.8f, 0.6f, 1.4f),
    StarPoint(0.86f, 0.16f, 2.4f, 0.9f, 0.9f),
    StarPoint(0.12f, 0.38f, 1.9f, 0.6f, 1.2f),
    StarPoint(0.24f, 0.44f, 1.3f, 0.3f, 1.5f),
    StarPoint(0.42f, 0.35f, 2.1f, 0.8f, 1.0f),
    StarPoint(0.58f, 0.41f, 1.7f, 0.5f, 1.3f),
    StarPoint(0.78f, 0.33f, 2.2f, 0.9f, 0.7f),
    StarPoint(0.92f, 0.46f, 1.5f, 0.4f, 1.1f),
    StarPoint(0.09f, 0.62f, 2.0f, 0.7f, 0.9f),
    StarPoint(0.31f, 0.59f, 1.6f, 0.4f, 1.4f),
    StarPoint(0.51f, 0.67f, 2.4f, 0.8f, 1.0f),
    StarPoint(0.69f, 0.56f, 1.8f, 0.6f, 1.2f),
    StarPoint(0.84f, 0.69f, 2.1f, 0.9f, 0.8f),
    StarPoint(0.17f, 0.82f, 1.9f, 0.7f, 1.1f),
    StarPoint(0.40f, 0.86f, 1.4f, 0.3f, 1.5f),
    StarPoint(0.64f, 0.81f, 2.3f, 0.8f, 0.9f),
    StarPoint(0.89f, 0.88f, 1.7f, 0.5f, 1.3f)
)

fun currentLiveNightSkySummary(tzId: String = TimeZone.getDefault().id): String {
    val (lat, _) = LiveDayWeatherRepository.coordinatesForTimeZone(tzId)
    val hemisphere = if (lat >= 0.0) "Hemisferio Norte" else "Hemisferio Sur"
    val cal = Calendar.getInstance()
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val constellation = when {
        lat < 0.0 && hour in 18..23 -> "Cruz del Sur y Escorpio"
        lat < 0.0 -> "Orión Austral y Centauro"
        hour in 18..23 -> "Osa Mayor y Casiopea"
        else -> "Orión y Cygnus"
    }
    return "Cielo en vivo ($hemisphere · $constellation)"
}

@Composable
fun UniverseInteractiveBackdrop(
    phase: Float,
    isDark: Boolean,
    primary: Color,
    baseBackground: Color,
    panOffset: Offset,
    isModerate: Boolean = false,
    isThumbnail: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (lat, lon) = remember {
        LiveDayWeatherRepository.coordinatesForTimeZone(TimeZone.getDefault().id)
    }
    val localSiderealRotation = remember(phase, lat, lon) {
        val cal = Calendar.getInstance()
        val hourF = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
        // Live rotation based on local hour + longitude + slow drift
        ((hourF / 24f) * 360f + lon.toFloat() * 0.25f) % 360f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val alphaScale = if (isThumbnail) 1.32f else 1f

        val nebulaViolet = Color(0xFF7C3AED)
        val nebulaBlue = Color(0xFF0EA5E9)
        val spaceBg = if (isDark) Color(0xFF040612) else baseBackground

        drawRect(
            brush = Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(Color(0xFF030510), Color(0xFF0A1026), spaceBg)
                } else {
                    listOf(nebulaBlue.copy(alpha = 0.24f), baseBackground, nebulaViolet.copy(alpha = 0.14f))
                }
            )
        )

        // Interactive pan offset normalized with gentle wrap parallax
        val pxShift = panOffset.x
        val pyShift = panOffset.y

        // 1. Diagonal Milky Way Galactic Dust Band
        val mwCenter = Offset(w * 0.50f + pxShift * 0.25f, h * 0.44f + pyShift * 0.25f)
        rotate(degrees = -32f + localSiderealRotation * 0.04f, pivot = mwCenter) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFEF3C7).copy(alpha = (if (isDark) 0.16f else 0.10f) * alphaScale),
                        nebulaViolet.copy(alpha = (if (isDark) 0.22f else 0.13f) * alphaScale),
                        nebulaBlue.copy(alpha = (if (isDark) 0.14f else 0.08f) * alphaScale),
                        Color.Transparent
                    ),
                    center = mwCenter,
                    radius = maxOf(w, h) * 0.68f
                ),
                topLeft = Offset(mwCenter.x - w * 0.9f, mwCenter.y - h * 0.22f),
                size = Size(w * 1.8f, h * 0.44f)
            )
        }

        // 2. Parallax Multi-depth Stars
        val stars = if (isModerate) deepSpaceStars.take(14) else deepSpaceStars
        stars.forEach { star ->
            val sx = ((w * star.x + pxShift * star.depth) % w + w) % w
            val sy = ((h * star.y + pyShift * star.depth) % h + h) % h
            val twinkle = 0.42f + 0.58f * ((sin(phase * star.speed + star.x * 12f) + 1f) / 2f)
            val starColor = if (isDark) Color.White else primary
            drawCircle(
                color = starColor.copy(alpha = twinkle * (if (isDark) 0.82f else 0.44f) * alphaScale),
                radius = (star.r * (if (isThumbnail) 0.6f else 0.95f)).dp.toPx(),
                center = Offset(sx, sy)
            )
        }

        // 3. Live Location-Synced Night Sky Constellation Dome (rotates by timezone & local hour)
        val domeCenter = Offset(w * 0.50f + pxShift * 0.45f, h * 0.36f + pyShift * 0.45f)
        val skyScale = minOf(w, h) * 0.28f
        val constellationNodes = if (lat < 0.0) {
            // Southern Cross (Crux) + Centauri pointers
            listOf(
                Offset(0f, -0.75f),
                Offset(0f, 0.72f),
                Offset(-0.48f, -0.14f),
                Offset(0.46f, -0.06f),
                Offset(0.95f, 0.44f),
                Offset(1.26f, 0.28f)
            )
        } else {
            // Big Dipper / Cassiopeia Northern Asterism
            listOf(
                Offset(-1.05f, -0.20f),
                Offset(-0.62f, -0.35f),
                Offset(-0.22f, -0.18f),
                Offset(0.18f, -0.04f),
                Offset(0.24f, 0.42f),
                Offset(0.78f, 0.48f),
                Offset(0.84f, 0.02f)
            )
        }
        val links = if (lat < 0.0) listOf(0 to 1, 2 to 3, 4 to 5) else listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 3)
        rotate(degrees = localSiderealRotation * 0.22f, pivot = domeCenter) {
            val mapped = constellationNodes.map { Offset(domeCenter.x + it.x * skyScale, domeCenter.y + it.y * skyScale) }
            links.forEach { (a, b) ->
                drawLine(
                    color = Color(0xFF7DD3FC).copy(alpha = (if (isDark) 0.34f else 0.26f) * alphaScale),
                    start = mapped[a],
                    end = mapped[b],
                    strokeWidth = 1.1.dp.toPx()
                )
            }
            mapped.forEachIndexed { idx, pt ->
                drawCircle(
                    color = Color(0xFFE0F2FE).copy(alpha = (if (isDark) 0.88f else 0.62f) * alphaScale),
                    radius = (if (idx == 0) 3.4.dp else 2.5.dp).toPx() * (if (isThumbnail) 0.6f else 1f),
                    center = pt
                )
            }
        }

        // 4. Distant Atmospheric Exoplanet & Ringed Giant
        val planetCenter = Offset(w * 0.78f + pxShift * 0.6f, h * 0.26f + pyShift * 0.6f)
        val pR = minOf(w, h) * 0.072f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF7DD3FC).copy(alpha = 0.85f), Color(0xFF1D4ED8).copy(alpha = 0.75f), Color(0xFF020617)),
                center = Offset(planetCenter.x - pR * 0.3f, planetCenter.y - pR * 0.3f),
                radius = pR * 1.4f
            ),
            radius = pR,
            center = planetCenter
        )
        rotate(degrees = -22f, pivot = planetCenter) {
            drawOval(
                color = Color(0xFFBAE6FD).copy(alpha = 0.45f),
                topLeft = Offset(planetCenter.x - pR * 1.75f, planetCenter.y - pR * 0.34f),
                size = Size(pR * 3.5f, pR * 0.68f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // 5. Asteroid Belt / Orbiting Meteorites
        val meteorRockCount = if (isModerate || isThumbnail) 4 else 8
        for (m in 0 until meteorRockCount) {
            val t = ((phase / (2f * PI.toFloat())) + m * 0.13f) % 1f
            val rx = ((w * (0.12f + t * 0.85f) + pxShift * 0.7f) % w + w) % w
            val ry = h * (0.64f + 0.10f * sin(m * 1.9f + t * 6f)) + pyShift * 0.7f
            val rockR = (2.4f + (m % 3) * 1.3f).dp.toPx() * (if (isThumbnail) 0.6f else 1f)
            drawCircle(color = Color(0xFF94A3B8).copy(alpha = 0.62f * alphaScale), radius = rockR, center = Offset(rx, ry))
            drawCircle(color = Color(0xFFF8FAFC).copy(alpha = 0.35f * alphaScale), radius = rockR * 0.45f, center = Offset(rx - rockR * 0.25f, ry - rockR * 0.25f))
        }

        // 6. Active Meteor Shower + Periodic Shooting Stars
        if (!isModerate) {
            val showerCount = if (isThumbnail) 2 else 4
            val cycle = phase / (2f * PI.toFloat())
            for (s in 0 until showerCount) {
                val progress = ((cycle * 1.8f) + s * 0.27f) % 1f
                if (progress < 0.68f) {
                    val norm = progress / 0.68f
                    val startX = w * (0.15f + s * 0.22f) + w * 0.36f * norm
                    val startY = h * (0.06f + s * 0.12f) + h * 0.26f * norm
                    val tailLen = minOf(w, h) * 0.12f
                    val fade = sin(norm * PI.toFloat()).coerceIn(0f, 1f)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color(0xFF38BDF8).copy(alpha = 0.65f * fade), Color.White.copy(alpha = 0.92f * fade)),
                            start = Offset(startX - tailLen, startY - tailLen * 0.72f),
                            end = Offset(startX, startY)
                        ),
                        start = Offset(startX - tailLen, startY - tailLen * 0.72f),
                        end = Offset(startX, startY),
                        strokeWidth = (if (s == 0) 2.2.dp else 1.5.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.9f * fade),
                        radius = (if (isThumbnail) 1.5.dp else 2.6.dp).toPx(),
                        center = Offset(startX, startY)
                    )
                }
            }
        }
    }
}
