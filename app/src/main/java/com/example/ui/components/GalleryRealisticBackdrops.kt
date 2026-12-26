package com.example.ui.components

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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.repository.WallpaperPreset
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawRealisticWallpaperPreset(
    preset: WallpaperPreset,
    phase: Float,
    isDark: Boolean,
    s: Float
) {
    val w = size.width
    val h = size.height
    val c1 = Color(preset.primaryHex)
    val c2 = Color(preset.secondaryHex)
    val c3 = Color(preset.accentHex)

    when (preset) {
        // --- 6 NOVIQ ---
        WallpaperPreset.NOVIQ_NEON_ORBIT -> drawNoviqOrbitRealistic(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.NOVIQ_GLASS_MONO -> drawNoviqGlassCubes(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.NOVIQ_CYBER_MINT -> drawNoviqCyberWaves(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.NOVIQ_AURORA_PULSE -> drawNoviqAuroraCurtains(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.NOVIQ_PRISM_LIGHT -> drawNoviqOpticalPrism(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.NOVIQ_DEEP_INK -> drawNoviqInkRipples(w, h, phase, c1, c2, c3, isDark, s)

        // --- 6 PAISAJES (Atmospheric & Semi-Realistic) ---
        WallpaperPreset.LANDSCAPE_ANDES_DAWN -> drawRealisticAndesDawn(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.LANDSCAPE_TURQUOISE_LAKE -> drawRealisticTurquoiseLake(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.LANDSCAPE_MIST_FOREST -> drawRealisticMistForest(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.LANDSCAPE_NIGHT_SKY -> drawRealisticNightSky(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.LANDSCAPE_GOLDEN_VALLEY -> drawRealisticGoldenValley(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.LANDSCAPE_PACIFIC_COAST -> drawRealisticPacificCoast(w, h, phase, c1, c2, c3, isDark, s)

        // --- 6 ARTE (Kinetic & Dynamic) ---
        WallpaperPreset.ART_INDIGO_WATERCOLOR -> drawDynamicWatercolor(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ART_GEOMETRIC_VITRAL -> drawDynamicVitral(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ART_MINIMAL_INK -> drawDynamicZenEnso(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ART_MODERN_TERRACOTTA -> drawDynamicBauhaus(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ART_CELESTE_OIL -> drawDynamicCelesteOil(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ART_PASTEL_PRISM -> drawDynamicPastelPrisms(w, h, phase, c1, c2, c3, isDark, s)

        // --- 6 ANIMALES (Organic Smooth Silhouettes, NO origami) ---
        WallpaperPreset.ANIMAL_NEON_HUMMINGBIRD -> drawOrganicHummingbird(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ANIMAL_ANDEAN_FOX -> drawOrganicAndeanFox(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ANIMAL_COSMIC_WHALE -> drawOrganicCosmicWhale(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ANIMAL_WISE_OWL -> drawOrganicWiseOwl(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ANIMAL_CRYSTAL_BUTTERFLY -> drawOrganicButterfly(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.ANIMAL_NIGHT_CONDOR -> drawOrganicCondor(w, h, phase, c1, c2, c3, isDark, s)

        // --- 6 MÚSICA (Lively Spectrums & Rhythmic Glows) ---
        WallpaperPreset.MUSIC_LOFI_WAVES -> drawKineticLofiBars(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.MUSIC_NIGHT_VINYL -> drawKineticVinyl(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.MUSIC_WARM_ACOUSTIC -> drawKineticAcousticStrings(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.MUSIC_NEON_SYNTH -> drawKineticSynthHorizon(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.MUSIC_MINIMAL_PIANO -> drawKineticPianoKeys(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.MUSIC_AMBIENT_ECHO -> drawKineticEchoRings(w, h, phase, c1, c2, c3, isDark, s)

        // --- 14 UNIVERSO (Solar System, Live Earth, Spaceship & Milky Way) ---
        WallpaperPreset.UNIVERSE_LIVE_EARTH -> drawLiveEarthPlanet(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_EARTH -> drawRealisticEarth(w, h, phase, c1, c2, c3, isDark, s, liveSunlightShift = null)
        WallpaperPreset.UNIVERSE_MOON -> drawRealisticMoon(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_MERCURY -> drawPlanetMercury(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_VENUS -> drawPlanetVenus(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_MARS -> drawPlanetMars(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_JUPITER -> drawRealisticJupiter(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_SATURN -> drawRealisticSaturn(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_URANUS -> drawRealisticUranus(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_NEPTUNE -> drawPlanetNeptune(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_PLUTO -> drawPlanetPluto(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_SUN -> drawSolarStar(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_SPACESHIP -> drawSpacecraftScene(w, h, phase, c1, c2, c3, isDark, s)
        WallpaperPreset.UNIVERSE_MILKY_WAY -> drawRealisticMilkyWay(w, h, phase, c1, c2, c3, isDark, s)
    }
}

private fun presetAlpha(isDark: Boolean, base: Float, scale: Float): Float =
    ((if (isDark) base else base * 0.78f) * scale).coerceAtMost(0.95f)

// =====================================================================
// 1. NOVIQ — Centered Realistic Orbital Atom + Enriched Glass Backdrops
// =====================================================================

private fun DrawScope.drawNoviqOrbitRealistic(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.30f
    val a = presetAlpha(isDark, 0.72f, s)

    drawCircle(
        brush = Brush.radialGradient(listOf(c1.copy(alpha = a * 0.42f), c2.copy(alpha = a * 0.22f), Color.Transparent)),
        radius = r * 1.45f,
        center = Offset(cx, cy)
    )
    listOf(-26f, 30f, 90f).forEachIndexed { idx, deg ->
        val col = if (idx == 0) c1 else if (idx == 1) c3 else c2
        rotate(degrees = deg + 8f * sin(phase * 0.5f), pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.sweepGradient(listOf(col.copy(alpha = a * 0.18f), Color.White.copy(alpha = a * 0.72f), col.copy(alpha = a * 0.42f)), Offset(cx, cy)),
                topLeft = Offset(cx - r, cy - r * 0.36f),
                size = Size(r * 2f, r * 0.72f),
                style = Stroke(2.2.dp.toPx())
            )
            val ang = phase * (1.15f + idx * 0.2f) + idx * 2.1f
            val ex = cx + r * cos(ang)
            val ey = cy + r * 0.36f * sin(ang)
            drawCircle(Color.White.copy(alpha = a), radius = 4.2.dp.toPx(), center = Offset(ex, ey))
        }
    }
    // Glowing Nucleus Center
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = a), c1.copy(alpha = a * 0.85f), c2.copy(alpha = a * 0.3f))),
        radius = r * 0.22f,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawNoviqGlassCubes(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.74f, s)
    listOf(
        Triple(w * 0.30f, h * (0.34f + 0.03f * sin(phase)), 0.30f),
        Triple(w * 0.68f, h * (0.50f - 0.03f * cos(phase)), 0.26f),
        Triple(w * 0.46f, h * (0.68f + 0.02f * sin(phase + 1f)), 0.22f)
    ).forEachIndexed { idx, (x, y, frac) ->
        val sz = minOf(w, h) * frac
        drawSemiRealisticGlassCard(
            center = Offset(x, y),
            cardSize = Size(sz, sz),
            cornerRadiusPx = sz * 0.24f,
            isDark = isDark,
            tintA = if (idx % 2 == 0) c3 else c1,
            tintB = c2,
            alphaScale = a,
            rotationDeg = 18f * idx + 8f * sin(phase + idx)
        )
    }
}

private fun DrawScope.drawNoviqCyberWaves(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.56f, s)
    for (row in 0..5) {
        val yBase = h * (0.26f + row * 0.11f)
        val p = Path()
        for (i in 0..28) {
            val x = w * (i / 28f)
            val y = yBase + 16.dp.toPx() * sin(i * 0.45f + phase * 1.4f + row * 0.7f)
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(
            p,
            brush = Brush.horizontalGradient(listOf(c1.copy(alpha = a * 0.4f), Color.White.copy(alpha = a * 0.85f), c3.copy(alpha = a * 0.5f))),
            style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawNoviqAuroraCurtains(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.48f, s)
    listOf(0.22f to c1, 0.50f to c2, 0.78f to c3).forEachIndexed { idx, (xf, col) ->
        val sx = w * (xf + 0.08f * sin(phase + idx))
        val path = Path().apply {
            moveTo(sx - w * 0.16f, 0f); lineTo(sx + w * 0.16f, 0f)
            lineTo(sx + w * 0.06f, h); lineTo(sx - w * 0.24f, h); close()
        }
        drawPath(path, Brush.verticalGradient(listOf(Color.Transparent, col.copy(alpha = a), Color.Transparent)))
    }
}

private fun DrawScope.drawNoviqOpticalPrism(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.64f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.25f
    val sway = 0.05f * sin(phase)
    listOf(c1 to -0.15f, c2 to 0f, c3 to 0.15f).forEach { (col, dy) ->
        val ray = Path().apply {
            moveTo(cx, cy); lineTo(w, cy + h * (dy + sway)); lineTo(w, cy + h * (dy + 0.08f + sway)); close()
        }
        drawPath(ray, Brush.horizontalGradient(listOf(col.copy(alpha = a * 0.8f), Color.Transparent), startX = cx, endX = w))
    }
    val prism = Path().apply {
        moveTo(cx, cy - r); lineTo(cx + r * 0.92f, cy + r * 0.72f); lineTo(cx - r * 0.92f, cy + r * 0.72f); close()
    }
    drawPath(prism, Brush.linearGradient(listOf(Color.White.copy(alpha = a * 0.42f), c1.copy(alpha = a * 0.55f))))
    drawPath(prism, color = Color.White.copy(alpha = a * 0.8f), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawNoviqInkRipples(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.58f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val maxR = minOf(w, h) * 0.52f
    drawCircle(Brush.radialGradient(listOf(c2.copy(alpha = a * 0.4f), Color.Transparent)), maxR * 0.7f, Offset(cx, cy))
    for (i in 0..4) {
        val p = ((phase / (2f * PI.toFloat())) + i * 0.2f) % 1f
        val r = maxR * (0.14f + p * 0.86f)
        drawCircle(
            color = (if (i % 2 == 0) c2 else c3).copy(alpha = a * (1f - p)),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(2.6.dp.toPx())
        )
    }
}

// =====================================================================
// 2. PAISAJES — Atmospheric Semi-Realistic Landscapes (No Origami)
// =====================================================================

private fun DrawScope.drawRealisticAndesDawn(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.68f, s)
    val sunCenter = Offset(w * 0.54f, h * (0.30f - 0.025f * sin(phase)))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFEF3C7).copy(alpha = a), c1.copy(alpha = a * 0.6f), Color.Transparent)),
        radius = minOf(w, h) * 0.40f,
        center = sunCenter
    )
    // Smooth organic mountain ridges with atmospheric mist gradient
    val backRidge = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.58f)
        cubicTo(w * 0.22f, h * 0.42f, w * 0.36f, h * 0.55f, w * 0.52f, h * 0.46f)
        cubicTo(w * 0.70f, h * 0.36f, w * 0.85f, h * 0.50f, w, h * 0.44f)
        lineTo(w, h); close()
    }
    val frontRidge = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.70f)
        cubicTo(w * 0.26f, h * 0.58f, w * 0.52f, h * 0.74f, w * 0.78f, h * 0.62f)
        quadraticTo(w * 0.90f, h * 0.58f, w, h * 0.64f)
        lineTo(w, h); close()
    }
    drawPath(backRidge, Brush.verticalGradient(listOf(c2.copy(alpha = a * 0.85f), c3.copy(alpha = a * 0.35f)), startY = h * 0.40f, endY = h))
    drawPath(frontRidge, Brush.verticalGradient(listOf(c3.copy(alpha = a * 0.92f), Color(0xFF020617).copy(alpha = a * 0.55f)), startY = h * 0.58f, endY = h))
}

private fun DrawScope.drawRealisticTurquoiseLake(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.72f, s)
    val horizon = h * 0.52f
    // Distant rounded alpine mountains + mirrored reflection on calm turquoise lake
    val ridge = Path().apply {
        moveTo(0f, horizon)
        cubicTo(w * 0.18f, horizon - h * 0.14f, w * 0.38f, horizon - h * 0.04f, w * 0.56f, horizon - h * 0.16f)
        cubicTo(w * 0.74f, horizon - h * 0.22f, w * 0.88f, horizon - h * 0.08f, w, horizon - h * 0.10f)
        lineTo(w, horizon); close()
    }
    val reflection = Path().apply {
        moveTo(0f, horizon)
        cubicTo(w * 0.18f, horizon + h * 0.12f, w * 0.38f, horizon + h * 0.04f, w * 0.56f, horizon + h * 0.14f)
        cubicTo(w * 0.74f, horizon + h * 0.18f, w * 0.88f, horizon + h * 0.07f, w, horizon + h * 0.09f)
        lineTo(w, horizon); close()
    }
    drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a * 0.85f), Color.Transparent)), minOf(w, h) * 0.24f, Offset(w * 0.28f, h * 0.24f))
    drawPath(ridge, Brush.verticalGradient(listOf(c2.copy(alpha = a * 0.85f), c1.copy(alpha = a * 0.35f)), startY = h * 0.28f, endY = horizon))
    drawPath(reflection, c2.copy(alpha = a * 0.36f))
    // Smooth water surface + shimmering horizontal light ripples
    drawRect(
        brush = Brush.verticalGradient(listOf(c1.copy(alpha = a * 0.35f), c2.copy(alpha = a * 0.72f))),
        topLeft = Offset(0f, horizon),
        size = Size(w, h - horizon)
    )
    for (i in 0..6) {
        val ry = horizon + (i + 1) * h * 0.06f
        val sway = 14.dp.toPx() * sin(phase + i * 0.9f)
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, c3.copy(alpha = a * (0.6f - i * 0.07f)), Color.Transparent)),
            start = Offset(w * 0.14f + sway, ry),
            end = Offset(w * 0.86f + sway, ry),
            strokeWidth = (1.5f + i * 0.3f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawRealisticMistForest(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.70f, s)
    // Soft sunbeams filtering through misty layered hills & organic rounded tree canopies
    val sway = 6.dp.toPx() * sin(phase)
    listOf(0.54f to c2, 0.66f to c1).forEachIndexed { idx, (yf, col) ->
        val hill = Path().apply {
            moveTo(0f, h); lineTo(0f, h * yf)
            cubicTo(w * 0.30f, h * (yf - 0.10f), w * 0.65f, h * (yf + 0.05f), w, h * (yf - 0.06f))
            lineTo(w, h); close()
        }
        drawPath(hill, col.copy(alpha = a * (0.52f + idx * 0.25f)))
    }
    // Rounded atmospheric forest crowns (organic ellipses, no harsh triangles)
    listOf(0.18f to 0.60f, 0.36f to 0.54f, 0.56f to 0.62f, 0.76f to 0.56f, 0.90f to 0.64f).forEachIndexed { idx, (xf, yf) ->
        val cx = w * xf + if (idx % 2 == 0) sway else -sway
        val rw = w * 0.16f
        val rh = h * 0.22f
        drawOval(
            brush = Brush.verticalGradient(listOf(c3.copy(alpha = a * 0.75f), c2.copy(alpha = a * 0.9f))),
            topLeft = Offset(cx - rw, h * yf),
            size = Size(rw * 2f, rh)
        )
    }
    // Rolling ground fog
    drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, c3.copy(alpha = a * 0.45f), Color.Transparent)),
        topLeft = Offset(0f, h * 0.62f),
        size = Size(w, h * 0.24f)
    )
}

private fun DrawScope.drawRealisticNightSky(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.76f, s)
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.85f)
    // Aurora ribbon above silhouette mountain range
    val aurora = Path().apply {
        moveTo(0f, h * 0.34f)
        cubicTo(w * 0.3f, h * (0.20f + 0.04f * sin(phase)), w * 0.7f, h * (0.42f - 0.04f * cos(phase)), w, h * 0.26f)
    }
    drawPath(aurora, Brush.horizontalGradient(listOf(Color.Transparent, c3.copy(alpha = a * 0.6f), c1.copy(alpha = a * 0.5f), Color.Transparent)), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
    val ridge = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.70f)
        cubicTo(w * 0.25f, h * 0.60f, w * 0.60f, h * 0.72f, w, h * 0.64f)
        lineTo(w, h); close()
    }
    drawPath(ridge, c2.copy(alpha = a))
}

private fun DrawScope.drawRealisticGoldenValley(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.72f, s)
    val sun = Offset(w * 0.70f, h * (0.26f + 0.02f * sin(phase)))
    drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a * 0.5f), Color.Transparent)), minOf(w, h) * 0.32f, sun)
    val dune1 = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.64f)
        cubicTo(w * 0.32f, h * 0.48f, w * 0.68f, h * 0.68f, w, h * 0.58f)
        lineTo(w, h); close()
    }
    val dune2 = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.76f)
        cubicTo(w * 0.42f, h * 0.62f, w * 0.78f, h * 0.80f, w, h * 0.70f)
        lineTo(w, h); close()
    }
    drawPath(dune1, Brush.verticalGradient(listOf(c1.copy(alpha = a), c2.copy(alpha = a * 0.7f)), startY = h * 0.5f, endY = h))
    drawPath(dune2, Brush.verticalGradient(listOf(c2.copy(alpha = a * 0.95f), Color(0xFF1E1002).copy(alpha = a * 0.6f)), startY = h * 0.64f, endY = h))
}

private fun DrawScope.drawRealisticPacificCoast(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.72f, s)
    drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), Color.Transparent)), minOf(w, h) * 0.32f, Offset(w * 0.50f, h * 0.34f))
    for (layer in 0..3) {
        val baseY = h * (0.54f + layer * 0.10f)
        val wave = Path().apply {
            moveTo(0f, h); lineTo(0f, baseY)
            for (i in 0..20) {
                val x = w * (i / 20f)
                val y = baseY + 12.dp.toPx() * sin(i * 0.52f + phase * 1.3f + layer * 1.2f)
                lineTo(x, y)
            }
            lineTo(w, h); close()
        }
        drawPath(wave, color = (if (layer % 2 == 0) c1 else c2).copy(alpha = a * (0.65f + layer * 0.08f)))
    }
}

// =====================================================================
// 3. ARTE — Highly Dynamic Kinetic Art Backdrops
// =====================================================================

private fun DrawScope.drawDynamicWatercolor(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.58f, s)
    val centers = listOf(
        Offset(w * (0.30f + 0.14f * cos(phase)), h * (0.32f + 0.08f * sin(phase))) to c1,
        Offset(w * (0.72f - 0.14f * sin(phase)), h * (0.52f + 0.08f * cos(phase))) to c2,
        Offset(w * (0.46f + 0.10f * sin(phase * 1.4f)), h * (0.68f - 0.07f * cos(phase))) to c3
    )
    centers.forEach { (pt, col) ->
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = a), Color.Transparent), pt, minOf(w, h) * 0.54f), minOf(w, h) * 0.54f, pt)
    }
    for (i in 0..2) {
        rotate(degrees = phase * (24f + i * 10f), pivot = Offset(w * 0.5f, h * 0.48f)) {
            drawArc(
                color = Color.White.copy(alpha = a * 0.45f),
                startAngle = i * 120f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.5f - minOf(w, h) * 0.28f, h * 0.48f - minOf(w, h) * 0.28f),
                size = Size(minOf(w, h) * 0.56f, minOf(w, h) * 0.56f),
                style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawDynamicVitral(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.62f, s)
    val cx = w * 0.5f
    val cy = h * 0.46f
    val u = minOf(w, h) * 0.34f
    val cols = listOf(c1, c2, c3)
    for (i in 0..7) {
        val pulse = 0.55f + 0.45f * sin(phase * 1.6f + i * 0.8f)
        rotate(degrees = 45f * i + phase * 18f, pivot = Offset(cx, cy)) {
            val petal = Path().apply {
                moveTo(cx, cy)
                cubicTo(cx + u * 0.35f, cy - u * 0.28f, cx + u * 0.78f, cy - u * 0.20f, cx + u, cy)
                cubicTo(cx + u * 0.78f, cy + u * 0.20f, cx + u * 0.35f, cy + u * 0.28f, cx, cy)
                close()
            }
            drawPath(petal, color = cols[i % 3].copy(alpha = a * pulse))
            drawPath(petal, color = Color.White.copy(alpha = a * 0.5f), style = Stroke(1.2.dp.toPx()))
        }
    }
}

private fun DrawScope.drawDynamicZenEnso(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.68f, s)
    val cx = w * 0.5f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.29f
    rotate(degrees = phase * 22f, pivot = Offset(cx, cy)) {
        drawArc(
            brush = Brush.sweepGradient(listOf(c2.copy(alpha = a), c1.copy(alpha = a), Color.Transparent), Offset(cx, cy)),
            startAngle = 20f,
            sweepAngle = 300f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
    drawSemiRealisticGlassCard(Offset(cx, cy + r * 0.14f), Size(r * 0.85f, r * 0.36f), r * 0.18f, isDark, c2, c3, a, rotationDeg = 4f * sin(phase))
}

private fun DrawScope.drawDynamicBauhaus(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.68f, s)
    val u = minOf(w, h) * 0.28f
    drawArc(
        color = c1.copy(alpha = a),
        startAngle = 180f + 16f * sin(phase),
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.20f, h * 0.32f),
        size = Size(u * 2f, u * 2f)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a * 0.6f))),
        radius = u * 0.48f,
        center = Offset(w * (0.68f + 0.08f * cos(phase * 1.4f)), h * (0.30f + 0.06f * sin(phase * 1.4f)))
    )
    drawSemiRealisticGlassCard(
        center = Offset(w * 0.50f, h * 0.62f),
        cardSize = Size(u * 1.7f, u * 0.72f),
        cornerRadiusPx = u * 0.36f,
        isDark = isDark,
        tintA = c2,
        tintB = c3,
        alphaScale = a,
        rotationDeg = -6f + 8f * sin(phase)
    )
}

private fun DrawScope.drawDynamicCelesteOil(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.68f, s)
    val cx = w * 0.50f
    val cy = h * 0.44f
    rotate(degrees = phase * 32f, pivot = Offset(cx, cy)) {
        listOf(0.14f to c3, 0.24f to c2, 0.35f to c1, 0.46f to c3).forEachIndexed { idx, (rf, col) ->
            val r = minOf(w, h) * rf
            drawArc(
                color = col.copy(alpha = a),
                startAngle = idx * 72f,
                sweepAngle = 235f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawDynamicPastelPrisms(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.68f, s)
    val gems = listOf(
        Triple(w * (0.32f + 0.05f * cos(phase)), h * (0.32f + 0.05f * sin(phase)), c1),
        Triple(w * (0.68f - 0.05f * sin(phase)), h * (0.46f - 0.04f * cos(phase)), c2),
        Triple(w * (0.46f + 0.04f * sin(phase * 1.3f)), h * (0.68f + 0.04f * cos(phase)), c3)
    )
    gems.forEachIndexed { idx, (gx, gy, col) ->
        val sz = minOf(w, h) * (0.20f - idx * 0.02f)
        drawSemiRealisticGlassCard(
            center = Offset(gx, gy),
            cardSize = Size(sz, sz),
            cornerRadiusPx = sz * 0.26f,
            isDark = isDark,
            tintA = col,
            tintB = Color.White,
            alphaScale = a,
            rotationDeg = 45f + phase * (16f + idx * 8f)
        )
    }
}

// =====================================================================
// 4. ANIMALES — Organic Smooth Silhouettes with Rim Shading (NO Origami)
// =====================================================================

private fun DrawScope.drawOrganicHummingbird(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.72f, s)
    val cx = w * 0.50f
    val cy = h * (0.47f + 0.03f * sin(phase * 2.2f))
    val u = minOf(w, h) * 0.30f
    val wingFlap = sin(phase * 4f)

    // Soft nectar bloom halo
    drawCircle(Brush.radialGradient(listOf(c2.copy(alpha = a * 0.35f), Color.Transparent)), u * 1.6f, Offset(cx, cy))

    // Smooth curved wings
    val wingBack = Path().apply {
        moveTo(cx - u * 0.04f, cy - u * 0.04f)
        cubicTo(cx - u * 0.45f, cy - u * (0.95f - 0.25f * wingFlap), cx + u * 0.15f, cy - u * (0.85f - 0.20f * wingFlap), cx + u * 0.12f, cy - u * 0.12f)
        close()
    }
    val wingFront = Path().apply {
        moveTo(cx, cy)
        cubicTo(cx - u * 0.92f, cy - u * (0.65f + 0.25f * wingFlap), cx - u * 0.65f, cy + u * 0.15f, cx - u * 0.10f, cy + u * 0.12f)
        close()
    }
    // Streamlined curved body & head + slender beak
    val body = Path().apply {
        moveTo(cx - u * 0.36f, cy + u * 0.46f)
        cubicTo(cx - u * 0.22f, cy + u * 0.02f, cx + u * 0.05f, cy - u * 0.24f, cx + u * 0.32f, cy - u * 0.24f)
        cubicTo(cx + u * 0.42f, cy - u * 0.24f, cx + u * 0.40f, cy - u * 0.05f, cx + u * 0.22f, cy + u * 0.10f)
        cubicTo(cx + u * 0.05f, cy + u * 0.26f, cx - u * 0.15f, cy + u * 0.42f, cx - u * 0.36f, cy + u * 0.46f)
        close()
    }
    val tail = Path().apply {
        moveTo(cx - u * 0.30f, cy + u * 0.38f)
        quadraticTo(cx - u * 0.85f, cy + u * 0.72f, cx - u * 0.48f, cy + u * 0.86f)
        quadraticTo(cx - u * 0.30f, cy + u * 0.62f, cx - u * 0.20f, cy + u * 0.44f)
        close()
    }
    drawPath(wingBack, c3.copy(alpha = a * 0.65f))
    drawPath(tail, c3.copy(alpha = a * 0.8f))
    drawPath(body, Brush.linearGradient(listOf(c1.copy(alpha = a), c2.copy(alpha = a))))
    drawPath(wingFront, Brush.linearGradient(listOf(c2.copy(alpha = a * 0.9f), c3.copy(alpha = a * 0.55f))))
    drawLine(c2.copy(alpha = a), Offset(cx + u * 0.36f, cy - u * 0.18f), Offset(cx + u * 0.96f, cy - u * 0.30f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawOrganicAndeanFox(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.74f, s)
    val cx = w * 0.50f
    val cy = h * (0.48f + 0.015f * sin(phase))
    val u = minOf(w, h) * 0.32f
    val tailWag = u * 0.12f * sin(phase * 1.4f)

    // Warm shadow beneath
    drawOval(Color.Black.copy(alpha = if (isDark) 0.28f else 0.10f), Offset(cx - u * 0.85f, cy + u * 0.75f), Size(u * 1.7f, u * 0.22f))

    // Plush curved tail with glowing cream tip
    val tail = Path().apply {
        moveTo(cx + u * 0.18f, cy + u * 0.62f)
        cubicTo(cx + u * 0.95f + tailWag, cy + u * 0.55f, cx + u * 1.05f + tailWag, cy + u * 0.15f, cx + u * 0.72f + tailWag * 0.6f, cy + u * 0.26f)
        cubicTo(cx + u * 0.52f, cy + u * 0.38f, cx + u * 0.38f, cy + u * 0.58f, cx + u * 0.18f, cy + u * 0.62f)
        close()
    }
    drawPath(tail, Brush.linearGradient(listOf(c1.copy(alpha = a), c3.copy(alpha = a * 0.95f))))

    // Smooth torso silhouette
    val torso = Path().apply {
        moveTo(cx - u * 0.24f, cy + u * 0.05f)
        cubicTo(cx - u * 0.42f, cy + u * 0.42f, cx - u * 0.44f, cy + u * 0.80f, cx - u * 0.12f, cy + u * 0.82f)
        lineTo(cx + u * 0.42f, cy + u * 0.80f)
        cubicTo(cx + u * 0.46f, cy + u * 0.44f, cx + u * 0.24f, cy + u * 0.12f, cx + u * 0.04f, cy + u * 0.05f)
        close()
    }
    drawPath(torso, Brush.verticalGradient(listOf(c1.copy(alpha = a), c2.copy(alpha = a))))

    // Rounded fox head + curved ears
    val earL = Path().apply {
        moveTo(cx - u * 0.38f, cy - u * 0.22f)
        quadraticTo(cx - u * 0.48f, cy - u * 0.70f, cx - u * 0.14f, cy - u * 0.34f)
        close()
    }
    val earR = Path().apply {
        moveTo(cx + u * 0.12f, cy - u * 0.34f)
        quadraticTo(cx + u * 0.44f, cy - u * 0.70f, cx + u * 0.36f, cy - u * 0.22f)
        close()
    }
    val head = Path().apply {
        moveTo(cx - u * 0.40f, cy - u * 0.24f)
        cubicTo(cx - u * 0.34f, cy - u * 0.44f, cx + u * 0.32f, cy - u * 0.44f, cx + u * 0.38f, cy - u * 0.22f)
        cubicTo(cx + u * 0.32f, cy + u * 0.06f, cx + u * 0.08f, cy + u * 0.22f, cx - u * 0.02f, cy + u * 0.22f)
        cubicTo(cx - u * 0.12f, cy + u * 0.22f, cx - u * 0.36f, cy + u * 0.04f, cx - u * 0.40f, cy - u * 0.24f)
        close()
    }
    drawPath(earL, c2.copy(alpha = a))
    drawPath(earR, c2.copy(alpha = a))
    drawPath(head, Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a))))
}

private fun DrawScope.drawOrganicCosmicWhale(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.74f, s)
    val cx = w * (0.50f + 0.05f * sin(phase))
    val cy = h * (0.46f + 0.03f * cos(phase))
    val u = minOf(w, h) * 0.35f
    val flukeWave = u * 0.16f * sin(phase * 1.5f)

    // Whale smooth arched body + curved tail fluke
    val whaleBody = Path().apply {
        moveTo(cx - u * 0.96f, cy + u * 0.08f)
        cubicTo(cx - u * 0.65f, cy - u * 0.42f, cx + u * 0.22f, cy - u * 0.28f, cx + u * 0.82f, cy + u * 0.06f)
        // Curved fluke
        cubicTo(cx + u * 1.04f, cy - u * 0.14f + flukeWave, cx + u * 1.14f, cy - u * 0.28f + flukeWave, cx + u * 1.08f, cy + u * 0.04f + flukeWave * 0.5f)
        cubicTo(cx + u * 1.14f, cy + u * 0.28f + flukeWave, cx + u * 0.96f, cy + u * 0.20f + flukeWave, cx + u * 0.80f, cy + u * 0.12f)
        cubicTo(cx + u * 0.15f, cy + u * 0.24f, cx - u * 0.52f, cy + u * 0.42f, cx - u * 0.96f, cy + u * 0.08f)
        close()
    }
    drawPath(whaleBody, Brush.linearGradient(listOf(c1.copy(alpha = a), c3.copy(alpha = a * 0.85f))))
    drawPath(whaleBody, color = c2.copy(alpha = a * 0.5f), style = Stroke(1.4.dp.toPx()))
    // Bioluminescent stardust stream
    for (i in 0..6) {
        val bx = cx - u * 0.65f + i * u * 0.22f
        val by = cy - u * 0.36f - ((phase * 22f + i * 24f) % (u * 0.7f))
        drawCircle(c2.copy(alpha = a * 0.75f), radius = (2.2f + (i % 3)).dp.toPx(), center = Offset(bx, by))
    }
}

private fun DrawScope.drawOrganicWiseOwl(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.76f, s)
    val cx = w * 0.50f
    val cy = h * (0.48f + 0.015f * sin(phase))
    val u = minOf(w, h) * 0.30f

    drawCircle(Brush.radialGradient(listOf(c2.copy(alpha = a * 0.36f), Color.Transparent)), u * 1.45f, Offset(cx, cy - u * 0.2f))
    // Smooth oval body + rounded head
    drawOval(
        brush = Brush.verticalGradient(listOf(c1.copy(alpha = a), c3.copy(alpha = a))),
        topLeft = Offset(cx - u * 0.52f, cy - u * 0.24f),
        size = Size(u * 1.04f, u * 1.16f)
    )
    drawCircle(c1.copy(alpha = a), radius = u * 0.44f, center = Offset(cx, cy - u * 0.32f))
    // Expressive glowing eyes
    val blink = 0.65f + 0.35f * abs(cos(phase * 0.9f))
    drawCircle(c2.copy(alpha = a * blink), radius = u * 0.14f, center = Offset(cx - u * 0.17f, cy - u * 0.34f))
    drawCircle(c2.copy(alpha = a * blink), radius = u * 0.14f, center = Offset(cx + u * 0.17f, cy - u * 0.34f))
    drawCircle(Color(0xFF0F172A).copy(alpha = a), radius = u * 0.06f, center = Offset(cx - u * 0.17f, cy - u * 0.34f))
    drawCircle(Color(0xFF0F172A).copy(alpha = a), radius = u * 0.06f, center = Offset(cx + u * 0.17f, cy - u * 0.34f))
}

private fun DrawScope.drawOrganicButterfly(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.74f, s)
    val cx = w * 0.50f
    val cy = h * (0.46f + 0.03f * sin(phase))
    val u = minOf(w, h) * 0.32f
    val flap = 0.45f + 0.55f * abs(cos(phase * 1.5f))

    listOf(-1f, 1f).forEach { dir ->
        val upperWing = Path().apply {
            moveTo(cx, cy)
            cubicTo(cx + dir * u * 0.45f * flap, cy - u * 0.85f, cx + dir * u * 1.15f * flap, cy - u * 0.60f, cx + dir * u * 0.88f * flap, cy + u * 0.06f)
            quadraticTo(cx + dir * u * 0.40f * flap, cy + u * 0.14f, cx, cy)
            close()
        }
        val lowerWing = Path().apply {
            moveTo(cx, cy + u * 0.04f)
            cubicTo(cx + dir * u * 0.85f * flap, cy + u * 0.12f, cx + dir * u * 0.75f * flap, cy + u * 0.78f, cx + dir * u * 0.25f * flap, cy + u * 0.72f)
            quadraticTo(cx + dir * u * 0.08f, cy + u * 0.42f, cx, cy + u * 0.04f)
            close()
        }
        drawPath(upperWing, Brush.radialGradient(listOf(c1.copy(alpha = a), c2.copy(alpha = a * 0.75f))))
        drawPath(lowerWing, Brush.radialGradient(listOf(c3.copy(alpha = a * 0.85f), c1.copy(alpha = a * 0.6f))))
        drawPath(upperWing, color = Color.White.copy(alpha = a * 0.45f), style = Stroke(1.2.dp.toPx()))
    }
    drawLine(c3.copy(alpha = a), Offset(cx, cy - u * 0.34f), Offset(cx, cy + u * 0.48f), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawOrganicCondor(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.72f, s)
    val gx = w * (0.50f + 0.04f * cos(phase))
    val gy = h * (0.43f + 0.03f * sin(phase))
    val u = minOf(w, h) * 0.36f
    // Soft mountain mist backdrop
    val mountain = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.76f)
        cubicTo(w * 0.34f, h * 0.62f, w * 0.68f, h * 0.74f, w, h * 0.60f)
        lineTo(w, h); close()
    }
    drawPath(mountain, c2.copy(alpha = a * 0.35f))

    rotate(degrees = 6f * sin(phase), pivot = Offset(gx, gy)) {
        val condor = Path().apply {
            moveTo(gx, gy - u * 0.14f)
            // Right sweeping wing
            cubicTo(gx + u * 0.42f, gy - u * 0.38f, gx + u * 0.92f, gy - u * 0.28f, gx + u * 1.16f, gy - u * 0.12f)
            cubicTo(gx + u * 0.85f, gy + u * 0.04f, gx + u * 0.38f, gy + u * 0.06f, gx + u * 0.12f, gy + u * 0.14f)
            // Rounded tail fan
            quadraticTo(gx, gy + u * 0.36f, gx - u * 0.12f, gy + u * 0.14f)
            // Left sweeping wing
            cubicTo(gx - u * 0.38f, gy + u * 0.06f, gx - u * 0.85f, gy + u * 0.04f, gx - u * 1.16f, gy - u * 0.12f)
            cubicTo(gx - u * 0.92f, gy - u * 0.28f, gx - u * 0.42f, gy - u * 0.38f, gx, gy - u * 0.14f)
            close()
        }
        drawPath(condor, Brush.verticalGradient(listOf(c3.copy(alpha = a * 0.95f), c1.copy(alpha = a))))
    }
}

// =====================================================================
// 5. MÚSICA — Kinetic, Radiant & Energetic Sound Visuals
// =====================================================================

private fun DrawScope.drawKineticLofiBars(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.72f, s)
    val bars = 11
    val bw = w / (bars * 2.1f)
    val gap = bw * 0.95f
    val sx = (w - (bars * bw + (bars - 1) * gap)) / 2f
    drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = a * 0.36f), Color.Transparent)), minOf(w, h) * 0.5f, Offset(w * 0.5f, h * 0.5f))
    for (i in 0 until bars) {
        val lvl = 0.25f + 0.75f * abs(sin(phase * 2.2f + i * 0.7f))
        val bh = h * 0.32f * lvl
        val col = when (i % 3) {
            0 -> c1; 1 -> c2; else -> c3
        }
        val bx = sx + i * (bw + gap)
        val by = h * 0.50f - bh / 2f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(col.copy(alpha = a), Color.White.copy(alpha = a * 0.75f), col.copy(alpha = a * 0.6f))),
            topLeft = Offset(bx, by),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(bw / 2f, bw / 2f)
        )
    }
}

private fun DrawScope.drawKineticVinyl(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.74f, s)
    val vc = Offset(w * 0.50f, h * 0.46f)
    val maxR = minOf(w, h) * 0.34f
    drawCircle(Brush.radialGradient(listOf(c2.copy(alpha = a * 0.35f), Color.Transparent)), maxR * 1.4f, vc)
    drawCircle(c1.copy(alpha = a * 0.85f), radius = maxR, center = vc)
    listOf(0.88f, 0.74f, 0.60f, 0.46f).forEach { f ->
        drawCircle(c3.copy(alpha = a * 0.40f), radius = maxR * f, center = vc, style = Stroke(1.3.dp.toPx()))
    }
    rotate(degrees = phase * 55f, pivot = vc) {
        drawArc(
            brush = Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = a * 0.65f), Color.Transparent), vc),
            startAngle = -30f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(vc.x - maxR * 0.75f, vc.y - maxR * 0.75f),
            size = Size(maxR * 1.5f, maxR * 1.5f),
            style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = a), c2.copy(alpha = a))), radius = maxR * 0.28f, center = vc)
    drawCircle(c1.copy(alpha = a), radius = maxR * 0.06f, center = vc)
}

private fun DrawScope.drawKineticAcousticStrings(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.72f, s)
    val center = Offset(w * 0.50f, h * 0.48f)
    drawCircle(Brush.radialGradient(listOf(c2.copy(alpha = a * 0.32f), Color.Transparent)), minOf(w, h) * 0.45f, center)
    drawCircle(c1.copy(alpha = a * 0.85f), radius = minOf(w, h) * 0.24f, center = center, style = Stroke(3.dp.toPx()))
    for (str in 0..5) {
        val x = w * (0.30f + str * 0.08f)
        val vib = 12.dp.toPx() * sin(phase * 3.5f + str * 1.2f)
        val p = Path().apply {
            moveTo(x, h * 0.14f); quadraticTo(x + vib, h * 0.50f, x, h * 0.86f)
        }
        drawPath(p, color = (if (str % 2 == 0) c2 else c3).copy(alpha = a), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawKineticSynthHorizon(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.72f, s)
    val horizon = h * 0.52f
    val sunCenter = Offset(w * 0.50f, horizon - minOf(w, h) * 0.10f)
    val sunR = minOf(w, h) * 0.23f
    drawCircle(Brush.verticalGradient(listOf(c2.copy(alpha = a), c1.copy(alpha = a * 0.8f))), radius = sunR, center = sunCenter)
    for (row in 0..6) {
        val t = ((phase / (2f * PI.toFloat())) * 1.6f + row * 0.14f) % 1f
        val y = horizon + t * t * (h * 0.44f)
        drawLine(c1.copy(alpha = a * (0.4f + t * 0.6f)), Offset(0f, y), Offset(w, y), strokeWidth = 1.8.dp.toPx())
    }
    for (col in -3..3) {
        drawLine(c3.copy(alpha = a * 0.45f), Offset(w * 0.5f + col * w * 0.05f, horizon), Offset(w * 0.5f + col * w * 0.24f, h), strokeWidth = 1.3.dp.toPx())
    }
}

private fun DrawScope.drawKineticPianoKeys(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.70f, s)
    val keys = 8
    val kw = (w * 0.74f) / keys
    val sx = w * 0.13f
    for (i in 0 until keys) {
        val wave = sin(phase * 2.2f + i * 0.75f)
        val lift = 14.dp.toPx() * wave
        val bh = h * (0.24f + 0.05f * abs(wave))
        drawRoundRect(
            brush = Brush.verticalGradient(listOf((if (i % 2 == 0) c2 else c3).copy(alpha = a), c1.copy(alpha = a * 0.55f))),
            topLeft = Offset(sx + i * kw + 3.dp.toPx(), h * 0.38f + lift),
            size = Size(kw - 6.dp.toPx(), bh),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
    }
}

private fun DrawScope.drawKineticEchoRings(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.68f, s)
    val cA = Offset(w * 0.40f, h * 0.42f)
    val cB = Offset(w * 0.62f, h * 0.56f)
    for (i in 0..3) {
        val p = ((phase / (2f * PI.toFloat())) * 1.4f + i * 0.25f) % 1f
        val r = minOf(w, h) * (0.08f + p * 0.38f)
        drawCircle(c1.copy(alpha = a * (1f - p)), radius = r, center = cA, style = Stroke(2.4.dp.toPx()))
        drawCircle(c2.copy(alpha = a * (1f - p)), radius = r * 0.88f, center = cB, style = Stroke(2.4.dp.toPx()))
    }
}

// =====================================================================
// 6. UNIVERSO — 14 Planets, Live Earth, Sun, Spaceship & Milky Way
// =====================================================================

private fun DrawScope.drawSpaceBackdropStars(
    w: Float, h: Float, phase: Float, starColor: Color, alphaBase: Float
) {
    val seeds = listOf(
        0.10f to 0.12f, 0.25f to 0.08f, 0.42f to 0.18f, 0.66f to 0.10f,
        0.84f to 0.16f, 0.16f to 0.36f, 0.78f to 0.38f, 0.12f to 0.66f,
        0.34f to 0.74f, 0.64f to 0.68f, 0.88f to 0.78f, 0.48f to 0.88f
    )
    seeds.forEachIndexed { idx, (xf, yf) ->
        val twinkle = 0.45f + 0.55f * ((sin(phase * (1f + idx * 0.12f) + idx) + 1f) / 2f)
        drawCircle(
            color = starColor.copy(alpha = alphaBase * twinkle),
            radius = (1.4f + (idx % 3) * 0.6f).dp.toPx(),
            center = Offset(w * xf, h * yf)
        )
    }
}

private fun DrawScope.drawLiveEarthPlanet(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    // Subsolar hour calculation synced with real UTC clock for authentic day/night terminator & city lights
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    val utcHour = utcCal.get(Calendar.HOUR_OF_DAY) + utcCal.get(Calendar.MINUTE) / 60f
    // Maps UTC hour across Earth hemisphere shadow orientation (-1f to +1f)
    val sunAngleRad = ((utcHour - 12f) / 12f) * PI.toFloat()
    drawRealisticEarth(w, h, phase, c1, c2, c3, isDark, s, liveSunlightShift = sunAngleRad)
}

private fun DrawScope.drawRealisticEarth(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float, liveSunlightShift: Float?
) {
    val a = presetAlpha(isDark, 0.80f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.28f

    drawSpaceBackdropStars(w, h, phase, c3, a * 0.65f)

    // Atmospheric Fresnel glow
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF38BDF8).copy(alpha = a * 0.46f), Color.Transparent), Offset(cx, cy), r * 1.48f),
        radius = r * 1.48f,
        center = Offset(cx, cy)
    )

    val lightX = if (liveSunlightShift != null) -cos(liveSunlightShift) * r * 0.44f else -r * 0.36f
    val lightY = if (liveSunlightShift != null) -sin(liveSunlightShift) * r * 0.22f - r * 0.14f else -r * 0.30f

    val earthClip = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r))
    }
    clipPath(earthClip) {
        // Deep ocean base
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38BDF8).copy(alpha = a), c1.copy(alpha = a), Color(0xFF062038).copy(alpha = a)),
                center = Offset(cx + lightX, cy + lightY),
                radius = r * 1.55f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        // Continents clipped cleanly to sphere
        val rotShift = if (liveSunlightShift != null) r * 0.18f * sin(liveSunlightShift) else r * 0.18f * sin(phase)
        val americas = Path().apply {
            moveTo(cx - r * 0.50f + rotShift, cy - r * 0.45f)
            cubicTo(cx - r * 0.18f + rotShift, cy - r * 0.62f, cx + r * 0.08f + rotShift, cy - r * 0.24f, cx - r * 0.08f + rotShift, cy + r * 0.06f)
            cubicTo(cx + r * 0.06f + rotShift, cy + r * 0.32f, cx - r * 0.18f + rotShift, cy + r * 0.62f, cx - r * 0.44f + rotShift, cy + r * 0.22f)
            close()
        }
        val africaEurasia = Path().apply {
            moveTo(cx + r * 0.16f + rotShift * 0.7f, cy - r * 0.42f)
            cubicTo(cx + r * 0.54f + rotShift * 0.7f, cy - r * 0.30f, cx + r * 0.68f + rotShift * 0.7f, cy + r * 0.18f, cx + r * 0.36f + rotShift * 0.7f, cy + r * 0.42f)
            quadraticTo(cx + r * 0.14f + rotShift * 0.7f, cy + r * 0.10f, cx + r * 0.16f + rotShift * 0.7f, cy - r * 0.42f)
            close()
        }
        drawPath(americas, c2.copy(alpha = a * 0.86f))
        drawPath(africaEurasia, c2.copy(alpha = a * 0.76f))

        // Cloud swirls
        drawArc(
            color = Color.White.copy(alpha = a * 0.38f),
            startAngle = 195f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.84f, cy - r * 0.68f),
            size = Size(r * 1.68f, r * 0.62f),
            style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Night hemisphere terminator shadow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, Color(0xFF020617).copy(alpha = a * 0.84f)),
                center = Offset(cx + lightX * 1.15f, cy + lightY * 1.15f),
                radius = r * 1.52f
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Golden City Lights on Night Hemisphere (especially rich in Live Earth)
        if (liveSunlightShift != null) {
            val nightSideDir = if (lightX < 0f) 1f else -1f
            val cityClusters = listOf(
                0.35f to -0.18f, 0.48f to -0.05f, 0.54f to 0.14f,
                0.26f to 0.22f, 0.62f to -0.22f, 0.42f to 0.34f
            )
            cityClusters.forEachIndexed { idx, (dx, dy) ->
                val pulse = 0.7f + 0.3f * sin(phase * 1.5f + idx)
                val cityPos = Offset(cx + r * dx * nightSideDir, cy + r * dy)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = a * pulse), Color.Transparent)),
                    radius = r * 0.085f,
                    center = cityPos
                )
                drawCircle(Color(0xFFFEF08A).copy(alpha = a * pulse), radius = 1.8.dp.toPx(), center = cityPos)
            }
        }
    }
    // Orbiting Moon
    drawCircle(Color(0xFFE2E8F0).copy(alpha = a * 0.9f), radius = r * 0.13f, center = Offset(cx + r * 1.35f * cos(phase), cy + r * 0.45f * sin(phase)))
}

private fun DrawScope.drawRealisticMoon(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.80f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.28f
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.65f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFF8FAFC).copy(alpha = a), c1.copy(alpha = a), Color(0xFF0F172A).copy(alpha = a)), Offset(cx - r * 0.35f, cy - r * 0.30f), r * 1.48f),
        radius = r,
        center = Offset(cx, cy)
    )
    listOf(Triple(-0.30f, -0.18f, 0.18f), Triple(0.22f, -0.32f, 0.13f), Triple(-0.08f, 0.24f, 0.22f), Triple(0.32f, 0.18f, 0.11f)).forEach { (ox, oy, cr) ->
        val cc = Offset(cx + r * ox, cy + r * oy)
        val rad = r * cr
        drawCircle(c2.copy(alpha = a * 0.45f), radius = rad, center = cc)
        drawArc(c3.copy(alpha = a * 0.5f), 35f, 150f, false, Offset(cc.x - rad, cc.y - rad), Size(rad * 2f, rad * 2f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawPlanetMercury(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.80f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.25f
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.65f)
    // Intense golden solar glare grazing Mercury's limb
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFEF08A).copy(alpha = a * 0.42f), Color.Transparent), Offset(cx - r * 0.9f, cy - r * 0.6f), r * 1.6f), r * 1.6f, Offset(cx - r * 0.9f, cy - r * 0.6f))
    drawCircle(
        brush = Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a), Color(0xFF1E293B).copy(alpha = a)), Offset(cx - r * 0.42f, cy - r * 0.28f), r * 1.45f),
        radius = r,
        center = Offset(cx, cy)
    )
    listOf(Triple(-0.22f, -0.20f, 0.14f), Triple(0.18f, 0.12f, 0.17f), Triple(-0.14f, 0.34f, 0.10f)).forEach { (ox, oy, cr) ->
        drawCircle(c2.copy(alpha = a * 0.5f), radius = r * cr, center = Offset(cx + r * ox, cy + r * oy))
    }
}

private fun DrawScope.drawPlanetVenus(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.80f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.28f
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.60f)
    drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = a * 0.36f), Color.Transparent)), r * 1.45f, Offset(cx, cy))
    val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r)) }
    clipPath(clip) {
        drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)), Offset(cx - r * 0.34f, cy - r * 0.28f), r * 1.48f), r, Offset(cx, cy))
        // Swirling golden sulfuric cloud bands
        for (i in -2..2) {
            val yOff = cy + i * r * 0.28f
            val wave = r * 0.12f * sin(phase + i)
            val band = Path().apply {
                moveTo(cx - r, yOff)
                cubicTo(cx - r * 0.3f, yOff + wave, cx + r * 0.3f, yOff - wave, cx + r, yOff)
            }
            drawPath(band, c3.copy(alpha = a * 0.34f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawPlanetMars(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.82f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.27f
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.65f)
    drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = a * 0.32f), Color.Transparent)), r * 1.45f, Offset(cx, cy))
    val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r)) }
    clipPath(clip) {
        drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a), Color(0xFF2B0909).copy(alpha = a)), Offset(cx - r * 0.34f, cy - r * 0.28f), r * 1.46f), r, Offset(cx, cy))
        // Dark basaltic plains (Syrtis Major / Valles Marineris) + northern polar ice cap
        val canyonShift = r * 0.18f * sin(phase)
        drawOval(c2.copy(alpha = a * 0.58f), Offset(cx - r * 0.46f + canyonShift, cy - r * 0.12f), Size(r * 0.82f, r * 0.34f))
        drawOval(Color(0xFFF8FAFC).copy(alpha = a * 0.82f), Offset(cx - r * 0.34f, cy - r * 1.02f), Size(r * 0.68f, r * 0.24f))
    }
    // Orbiting Phobos & Deimos moons
    val phobosPos = Offset(cx + r * 1.34f * cos(phase * 1.4f), cy + r * 0.36f * sin(phase * 1.4f))
    val deimosPos = Offset(cx + r * 1.62f * cos(-phase * 0.9f + 1.4f), cy + r * 0.52f * sin(-phase * 0.9f + 1.4f))
    drawCircle(Color(0xFFE2E8F0).copy(alpha = a * 0.88f), radius = r * 0.08f, center = phobosPos)
    drawCircle(Color(0xFFCBD5E1).copy(alpha = a * 0.78f), radius = r * 0.06f, center = deimosPos)
}

private fun DrawScope.drawRealisticJupiter(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.82f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.29f
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.60f)
    val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r)) }
    clipPath(clip) {
        drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)), Offset(cx - r * 0.34f, cy - r * 0.30f), r * 1.46f), r, Offset(cx, cy))
        listOf(-0.48f, -0.18f, 0.12f, 0.42f).forEachIndexed { idx, yf ->
            drawLine((if (idx % 2 == 0) c2 else c3).copy(alpha = a * 0.58f), Offset(cx - r, cy + r * yf), Offset(cx + r, cy + r * yf), strokeWidth = 6.dp.toPx())
        }
        val spotX = cx + r * (0.28f * sin(phase * 0.7f))
        drawOval(Color(0xFFDC2626).copy(alpha = a * 0.88f), Offset(spotX - r * 0.22f, cy + r * 0.14f), Size(r * 0.44f, r * 0.22f))
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF1C0A00).copy(alpha = a * 0.64f)), Offset(cx - r * 0.42f, cy - r * 0.38f), r * 1.4f), r, Offset(cx, cy))
    }
}

private fun DrawScope.drawRealisticSaturn(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.82f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.22f
    val tilt = -20f + 3f * sin(phase)
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.60f)

    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        listOf(1.94f to 0.50f, 1.48f to 0.55f).forEachIndexed { idx, (rw, m) ->
            drawArc((if (idx == 0) c3 else c1).copy(alpha = a * m), 180f, 180f, false, Offset(cx - r * rw, cy - r * rw * 0.26f), Size(r * rw * 2f, r * rw * 0.52f), style = Stroke(6.5.dp.toPx()))
        }
    }
    drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)), Offset(cx - r * 0.32f, cy - r * 0.28f), r * 1.45f), r, Offset(cx, cy))
    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        drawArc(c3.copy(alpha = a * 0.78f), 0f, 180f, false, Offset(cx - r * 1.94f, cy - r * 1.94f * 0.26f), Size(r * 3.88f, r * 3.88f * 0.26f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
        drawArc(c1.copy(alpha = a * 0.82f), 0f, 180f, false, Offset(cx - r * 1.48f, cy - r * 1.48f * 0.26f), Size(r * 2.96f, r * 2.96f * 0.26f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawRealisticUranus(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.80f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.24f
    val tilt = 76f + 3f * cos(phase)
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.60f)
    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        drawArc(c3.copy(alpha = a * 0.45f), 180f, 180f, false, Offset(cx - r * 1.68f, cy - r * 0.34f), Size(r * 3.36f, r * 0.68f), style = Stroke(3.2.dp.toPx()))
    }
    drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)), Offset(cx - r * 0.32f, cy - r * 0.28f), r * 1.42f), r, Offset(cx, cy))
    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        drawArc(c3.copy(alpha = a * 0.80f), 0f, 180f, false, Offset(cx - r * 1.68f, cy - r * 0.34f), Size(r * 3.36f, r * 0.68f), style = Stroke(3.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawPlanetNeptune(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.82f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.27f
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.65f)
    drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = a * 0.38f), Color.Transparent)), r * 1.48f, Offset(cx, cy))
    val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r)) }
    clipPath(clip) {
        drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)), Offset(cx - r * 0.34f, cy - r * 0.30f), r * 1.46f), r, Offset(cx, cy))
        // High-altitude methane cirrus streaks & Great Dark Spot
        drawOval(Color(0xFF0F172A).copy(alpha = a * 0.55f), Offset(cx - r * 0.32f + r * 0.2f * sin(phase), cy - r * 0.05f), Size(r * 0.42f, r * 0.22f))
        drawLine(Color.White.copy(alpha = a * 0.45f), Offset(cx - r * 0.7f, cy - r * 0.32f), Offset(cx + r * 0.6f, cy - r * 0.32f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
    }
    // Retrograde tilted orbit of Triton
    val triton = Offset(cx + r * 1.42f * cos(-phase), cy + r * 0.58f * sin(-phase))
    drawCircle(c3.copy(alpha = a * 0.90f), radius = r * 0.11f, center = triton)
}

private fun DrawScope.drawPlanetPluto(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.80f, s)
    val cx = w * 0.46f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.23f
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.70f)
    drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a)), Offset(cx - r * 0.30f, cy - r * 0.28f), r * 1.44f), r, Offset(cx, cy))
    // Tombaugh Regio bright nitrogen heart plain
    drawOval(Color(0xFFF8FAFC).copy(alpha = a * 0.48f), Offset(cx - r * 0.12f, cy - r * 0.12f), Size(r * 0.48f, r * 0.44f))
    // Binary companion Charon
    val chPos = Offset(cx + r * 1.62f * cos(phase), cy + r * 0.55f * sin(phase))
    drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = a), c2.copy(alpha = a))), radius = r * 0.38f, center = chPos)
}

private fun DrawScope.drawSolarStar(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.86f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val r = minOf(w, h) * 0.26f
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.5f)
    // Multi-layered Solar Corona
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = a * 0.9f), c3.copy(alpha = a * 0.65f), c1.copy(alpha = a * 0.34f), Color.Transparent), Offset(cx, cy), r * 2.1f),
        radius = r * 2.1f,
        center = Offset(cx, cy)
    )
    // Solar Flare Loops
    for (i in 0..3) {
        rotate(degrees = i * 90f + phase * 12f, pivot = Offset(cx, cy)) {
            drawArc(
                color = c3.copy(alpha = a * 0.72f),
                startAngle = -28f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = Offset(cx + r * 0.82f, cy - r * 0.24f),
                size = Size(r * 0.48f, r * 0.48f),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
    // Incandescent Photosphere
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF).copy(alpha = a), c3.copy(alpha = a), c1.copy(alpha = a), c2.copy(alpha = a))),
        radius = r,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawSpacecraftScene(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.82f, s)
    drawSpaceBackdropStars(w, h, phase, c3, a * 0.85f)
    // Distant planetary limb at bottom right
    drawCircle(
        brush = Brush.radialGradient(listOf(c1.copy(alpha = a * 0.55f), c2.copy(alpha = a * 0.75f), Color.Transparent)),
        radius = minOf(w, h) * 0.58f,
        center = Offset(w * 0.88f, h * 0.92f)
    )
    val shipCenter = Offset(w * 0.48f, h * (0.44f + 0.025f * sin(phase)))
    val u = minOf(w, h) * 0.22f
    rotate(degrees = -18f + 4f * sin(phase * 0.8f), pivot = shipCenter) {
        // Ion plasma exhaust trail
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, c1.copy(alpha = a * 0.85f), Color.White.copy(alpha = a))),
            start = Offset(shipCenter.x - u * 1.85f, shipCenter.y),
            end = Offset(shipCenter.x - u * 0.55f, shipCenter.y),
            strokeWidth = 7.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Swept wings + sleek glass cockpit fuselage
        val wings = Path().apply {
            moveTo(shipCenter.x - u * 0.15f, shipCenter.y - u * 0.85f)
            lineTo(shipCenter.x + u * 0.45f, shipCenter.y)
            lineTo(shipCenter.x - u * 0.15f, shipCenter.y + u * 0.85f)
            lineTo(shipCenter.x - u * 0.55f, shipCenter.y)
            close()
        }
        drawPath(wings, Brush.linearGradient(listOf(c3.copy(alpha = a * 0.90f), c2.copy(alpha = a))))
        drawOval(Brush.linearGradient(listOf(Color.White.copy(alpha = a), c1.copy(alpha = a))), Offset(shipCenter.x - u * 0.65f, shipCenter.y - u * 0.24f), Size(u * 1.65f, u * 0.48f))
        drawOval(c1.copy(alpha = a), Offset(shipCenter.x + u * 0.22f, shipCenter.y - u * 0.12f), Size(u * 0.48f, u * 0.24f))
    }
}

private fun DrawScope.drawRealisticMilkyWay(
    w: Float, h: Float, phase: Float, c1: Color, c2: Color, c3: Color, isDark: Boolean, s: Float
) {
    val a = presetAlpha(isDark, 0.78f, s)
    val cx = w * 0.50f
    val cy = h * 0.46f
    val unit = minOf(w, h)
    drawSpaceBackdropStars(w, h, phase, Color.White, a * 0.78f)
    rotate(degrees = -28f + 5f * sin(phase * 0.4f), pivot = Offset(cx, cy)) {
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0xFFFEF3C7).copy(alpha = a * 0.72f), c2.copy(alpha = a * 0.46f), c1.copy(alpha = a * 0.28f), Color.Transparent), Offset(cx, cy), unit * 0.64f),
            topLeft = Offset(cx - unit * 0.68f, cy - unit * 0.24f),
            size = Size(unit * 1.36f, unit * 0.48f)
        )
        drawArc(c3.copy(alpha = a * 0.55f), 15f, 165f, false, Offset(cx - unit * 0.46f, cy - unit * 0.16f), Size(unit * 0.92f, unit * 0.32f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        drawArc(c2.copy(alpha = a * 0.50f), 195f, 165f, false, Offset(cx - unit * 0.52f, cy - unit * 0.18f), Size(unit * 1.04f, unit * 0.36f), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    }
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFEF9C3).copy(alpha = a * 0.9f), c3.copy(alpha = a * 0.35f), Color.Transparent)), unit * 0.18f, Offset(cx, cy))
}
