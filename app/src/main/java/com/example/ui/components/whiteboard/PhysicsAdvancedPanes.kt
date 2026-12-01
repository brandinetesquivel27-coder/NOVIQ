package com.example.ui.components.whiteboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class ModernPhysicsBranch(val label: String, val subtopics: List<String>) {
    CUANTICA("Mecánica Cuántica", listOf("Pozo de potencial infinito", "Dualidad onda-partícula", "Probabilidad |ψ|²")),
    RELATIVIDAD("Relatividad", listOf("Dilatación temporal", "Contracción de longitud", "Equivalencia E=mc²")),
    ATOMICA("Física Atómica", listOf("Modelo de Bohr", "Saltos cuánticos (fotones)", "Espectros de emisión")),
    NUCLEAR("Física Nuclear", listOf("Decaimiento radiactivo", "Vida media T₁/₂", "Fisión y fusión nuclear")),
    PARTICULAS("Física de Partículas", listOf("Modelo Estándar", "Trayectorias en campo B", "Quarks y leptones"))
}

enum class InterPhysicsBranch(val label: String, val subtopics: List<String>) {
    ASTROFISICA("Astrofísica", listOf("Leyes de Kepler", "Velocidad orbital", "Evolución estelar")),
    COSMOLOGIA("Cosmología", listOf("Expansión de Hubble", "Corrimiento al rojo (Redshift)", "Fondo cósmico")),
    GEOFISICA("Geofísica", listOf("Ondas sísmicas P y S", "Capas de la Tierra", "Campo geomagnético")),
    BIOFISICA("Biofísica", listOf("Potencial de acción neuronal", "Biomecánica de palancas", "Fluido hemodinámico")),
    ESTADO_SOLIDO("Estado Sólido", listOf("Red cristalina y vibración", "Bandas de energía", "Semiconductores"))
}

@Composable
fun ModernPhysicsBoard(
    grade: GradeLevel,
    branch: ModernPhysicsBranch,
    subtopic: String,
    phase: Float,
    onPromptChanged: (String) -> Unit
) {
    var quantumN by remember { mutableIntStateOf(2) }
    var betaSpeed by remember { mutableFloatStateOf(0.60f) }
    var atomNi by remember { mutableIntStateOf(3) }
    var halfLife by remember { mutableFloatStateOf(4f) }
    var bField by remember { mutableFloatStateOf(1.5f) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    when (branch) {
        ModernPhysicsBranch.CUANTICA -> {
            val energyRel = quantumN * quantumN
            val formula = "n = $quantumN | Eₙ = $energyRel·E₁ | nodos = ${quantumN - 1} | ∫|ψₙ(x)|² dx = 1"
            LaunchedEffect(grade, branch, subtopic, quantumN) {
                onPromptChanged("En Física Moderna (${grade.fullLabel} · Mecánica Cuántica · $subtopic), explícame qué significa: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    val w = size.width
                    val h = size.height
                    val left = 24.dp.toPx()
                    val right = w - 24.dp.toPx()
                    val span = right - left
                    // Potential well walls
                    drawLine(primary, Offset(left, h * 0.12f), Offset(left, h * 0.88f), 3.dp.toPx())
                    drawLine(primary, Offset(right, h * 0.12f), Offset(right, h * 0.88f), 3.dp.toPx())
                    drawLine(grid, Offset(left, h * 0.50f), Offset(right, h * 0.50f), 1.5.dp.toPx())

                    val osc = cos(phase * 2f * PI.toFloat())
                    val psiPath = Path()
                    val probPath = Path()
                    for (i in 0..80) {
                        val u = i / 80f
                        val x = left + u * span
                        val s = sin(quantumN * PI.toFloat() * u)
                        val pyPsi = h * 0.50f - s * osc * (h * 0.28f)
                        val pyProb = h * 0.86f - (s * s) * (h * 0.34f)
                        if (i == 0) {
                            psiPath.moveTo(x, pyPsi)
                            probPath.moveTo(x, pyProb)
                        } else {
                            psiPath.lineTo(x, pyPsi)
                            probPath.lineTo(x, pyProb)
                        }
                    }
                    drawPath(psiPath, primary, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(probPath, secondary, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                }
                WhiteboardSlider("Número cuántico principal (n)", "n = $quantumN", quantumN.toFloat(), 1f..4f) {
                    quantumN = it.roundToInt().coerceIn(1, 4)
                }
            }
        }

        ModernPhysicsBranch.RELATIVIDAD -> {
            val gamma = 1f / sqrt((1f - betaSpeed * betaSpeed).coerceAtLeast(0.02f))
            val tPrime = 10f / gamma
            val formula = "v/c = ${String.format(Locale.US, "%.2f", betaSpeed)} | γ = ${String.format(Locale.US, "%.2f", gamma)} | 10 años Tierra = ${String.format(Locale.US, "%.2f", tPrime)} años nave"
            LaunchedEffect(grade, branch, subtopic, betaSpeed) {
                onPromptChanged("En Física Moderna (${grade.fullLabel} · Relatividad · $subtopic), explícame paso a paso: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    val w = size.width
                    val h = size.height
                    val cEarth = Offset(w * 0.28f, h * 0.50f)
                    val cShip = Offset(w * 0.72f, h * 0.50f)
                    val r = 46.dp.toPx()

                    // Twin Clocks: Earth ticks fast, Ship ticks slower by 1/gamma
                    drawCircle(grid, r, cEarth, style = Stroke(2.5.dp.toPx()))
                    val angEarth = phase * 2f * PI.toFloat() - PI.toFloat() / 2f
                    drawLine(primary, cEarth, Offset(cEarth.x + cos(angEarth) * r * 0.78f, cEarth.y + sin(angEarth) * r * 0.78f), 3.dp.toPx(), StrokeCap.Round)

                    drawCircle(secondary.copy(alpha = 0.55f), r, cShip, style = Stroke(2.5.dp.toPx()))
                    val angShip = (phase / gamma) * 2f * PI.toFloat() - PI.toFloat() / 2f
                    drawLine(secondary, cShip, Offset(cShip.x + cos(angShip) * r * 0.78f, cShip.y + sin(angShip) * r * 0.78f), 3.dp.toPx(), StrokeCap.Round)
                }
                WhiteboardSlider("Velocidad relativa (v / c)", "${(betaSpeed * 100).roundToInt()}% c", betaSpeed, 0.1f..0.96f) { betaSpeed = it }
            }
        }

        ModernPhysicsBranch.ATOMICA -> {
            val deltaE = 13.6f * (1f - 1f / (atomNi * atomNi))
            val formula = "Transición n=$atomNi → n=1 | ΔE = ${String.format(Locale.US, "%.2f", deltaE)} eV | hν = Eᵢ - E₁"
            LaunchedEffect(grade, branch, subtopic, atomNi) {
                onPromptChanged("En Física Moderna (${grade.fullLabel} · Física Atómica · $subtopic), explícame la emisión cuántica: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(195.dp)) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxR = minOf(size.width, size.height) * 0.42f
                    for (n in 1..4) {
                        val rOrbit = maxR * (n / 4f)
                        drawCircle(
                            color = if (n == atomNi) primary else grid,
                            radius = rOrbit,
                            center = c,
                            style = Stroke(if (n == atomNi) 2.2.dp.toPx() else 1.2.dp.toPx())
                        )
                    }
                    drawCircle(Color(0xFFEF4444), 10.dp.toPx(), c)
                    val eRadius = maxR * (atomNi / 4f)
                    val angle = phase * 2f * PI.toFloat()
                    val ePos = Offset(c.x + cos(angle) * eRadius, c.y + sin(angle) * eRadius)
                    drawCircle(Color(0xFF38BDF8), 6.dp.toPx(), ePos)
                    // Emitted photon wave packet moving outward
                    val photStart = c.x + 18.dp.toPx() + phase * (size.width * 0.35f)
                    val photPath = Path()
                    for (i in 0..20) {
                        val u = i / 20f
                        val px = photStart + u * 28.dp.toPx()
                        val py = c.y + sin(u * 4f * PI.toFloat()) * 6.dp.toPx()
                        if (i == 0) photPath.moveTo(px, py) else photPath.lineTo(px, py)
                    }
                    drawPath(photPath, Color(0xFFF59E0B), style = Stroke(2.2.dp.toPx()))
                }
                WhiteboardSlider("Nivel orbital inicial (nᵢ)", "n = $atomNi", atomNi.toFloat(), 2f..4f) {
                    atomNi = it.roundToInt().coerceIn(2, 4)
                }
            }
        }

        ModernPhysicsBranch.NUCLEAR -> {
            val remainingAt10 = 100f * 0.5f.pow(10f / halfLife)
            val formula = "N(t) = N₀·(½)^(t/T½) | T½ = ${String.format(Locale.US, "%.1f", halfLife)} s | En t=10s queda ${String.format(Locale.US, "%.1f", remainingAt10)}%"
            LaunchedEffect(grade, branch, subtopic, halfLife) {
                onPromptChanged("En Física Moderna (${grade.fullLabel} · Física Nuclear · $subtopic), explícame la desintegración radiactiva: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(185.dp)) {
                    val w = size.width
                    val h = size.height
                    val origin = Offset(24.dp.toPx(), h * 0.84f)
                    val plotW = w - 48.dp.toPx()
                    val plotH = h * 0.68f
                    drawLine(grid, origin, Offset(origin.x + plotW, origin.y), 2.dp.toPx())
                    drawLine(grid, origin, Offset(origin.x, origin.y - plotH), 2.dp.toPx())

                    val decayPath = Path()
                    for (i in 0..50) {
                        val u = i / 50f
                        val t = u * 12f
                        val frac = 0.5f.pow(t / halfLife)
                        val px = origin.x + u * plotW
                        val py = origin.y - frac * plotH
                        if (i == 0) decayPath.moveTo(px, py) else decayPath.lineTo(px, py)
                    }
                    drawPath(decayPath, Color(0xFF10B981), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))

                    val tNow = phase * 12f
                    val fracNow = 0.5f.pow(tNow / halfLife)
                    drawCircle(Color(0xFFEF4444), 6.dp.toPx(), Offset(origin.x + phase * plotW, origin.y - fracNow * plotH))
                }
                WhiteboardSlider("Vida media T½", "${String.format(Locale.US, "%.1f", halfLife)} s", halfLife, 1.5f..8f) { halfLife = it }
            }
        }

        ModernPhysicsBranch.PARTICULAS -> {
            val formula = "r = m·v / (|q|·B) | Campo B = ${String.format(Locale.US, "%.1f", bField)} T | Quarks + Leptones + Bosones"
            LaunchedEffect(grade, branch, subtopic, bField) {
                onPromptChanged("En Física Moderna (${grade.fullLabel} · Física de Partículas · $subtopic), explícame cómo curva la trayectoria el campo magnético: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    // Collision vertex
                    drawCircle(Color(0xFFF59E0B), 7.dp.toPx(), center)
                    // Curved particle tracks in B-field (radius inversely proportional to B)
                    val curFactor = 1f / bField
                    listOf(Color(0xFF38BDF8) to 1f, Color(0xFFEF4444) to -1f, Color(0xFF10B981) to 0.6f).forEachIndexed { idx, (col, dir) ->
                        val track = Path().apply {
                            moveTo(center.x, center.y)
                            for (s in 1..30) {
                                val u = s / 30f
                                val ang = dir * u * (2.6f / curFactor) + idx * 1.4f
                                val rad = u * minOf(size.width, size.height) * 0.42f
                                lineTo(center.x + cos(ang) * rad, center.y + sin(ang) * rad)
                            }
                        }
                        drawPath(track, col, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                        val tipAng = dir * phase * (2.6f / curFactor) + idx * 1.4f
                        val tipRad = phase * minOf(size.width, size.height) * 0.42f
                        drawCircle(col, 4.5.dp.toPx(), Offset(center.x + cos(tipAng) * tipRad, center.y + sin(tipAng) * tipRad))
                    }
                }
                WhiteboardSlider("Intensidad del campo magnético B", "${String.format(Locale.US, "%.1f", bField)} T", bField, 0.7f..3.0f) { bField = it }
            }
        }
    }
}

@Composable
fun InterdisciplinaryPhysicsBoard(
    grade: GradeLevel,
    branch: InterPhysicsBranch,
    subtopic: String,
    phase: Float,
    onPromptChanged: (String) -> Unit
) {
    var eccentricity by remember { mutableFloatStateOf(0.45f) }
    var hubbleExpand by remember { mutableFloatStateOf(1.5f) }
    var seismicSpeed by remember { mutableFloatStateOf(6.0f) }
    var bioStimulus by remember { mutableFloatStateOf(1.2f) }
    var crystalTemp by remember { mutableFloatStateOf(300f) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    when (branch) {
        InterPhysicsBranch.ASTROFISICA -> {
            val formula = "Excentricidad e = ${String.format(Locale.US, "%.2f", eccentricity)} | T² = k·a³ (3ª Ley de Kepler)"
            LaunchedEffect(grade, branch, subtopic, eccentricity) {
                onPromptChanged("En Física Interdisciplinaria (${grade.fullLabel} · Astrofísica · $subtopic), explícame las leyes de Kepler con: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val a = size.width * 0.38f
                    val b = a * sqrt((1f - eccentricity * eccentricity).coerceAtLeast(0.15f))
                    val cFocus = a * eccentricity
                    drawOval(
                        color = grid,
                        topLeft = Offset(cx - a, cy - b),
                        size = Size(a * 2f, b * 2f),
                        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    )
                    // Focal star
                    drawCircle(Color(0xFFF59E0B), 13.dp.toPx(), Offset(cx + cFocus, cy))
                    // Orbiting planet
                    val ang = phase * 2f * PI.toFloat()
                    val px = cx + cos(ang) * a
                    val py = cy + sin(ang) * b
                    drawLine(primary.copy(alpha = 0.55f), Offset(cx + cFocus, cy), Offset(px, py), 1.8.dp.toPx())
                    drawCircle(Color(0xFF38BDF8), 8.dp.toPx(), Offset(px, py))
                }
                WhiteboardSlider("Excentricidad orbital (e)", String.format(Locale.US, "%.2f", eccentricity), eccentricity, 0f..0.78f) { eccentricity = it }
            }
        }

        InterPhysicsBranch.COSMOLOGIA -> {
            val vHubble = 70f * hubbleExpand
            val formula = "v = H₀·d | H₀ ≈ 70 km/s/Mpc | Escala = ${String.format(Locale.US, "%.1f", hubbleExpand)}x → v ≈ ${vHubble.roundToInt()} km/s"
            LaunchedEffect(grade, branch, subtopic, hubbleExpand) {
                onPromptChanged("En Física Interdisciplinaria (${grade.fullLabel} · Cosmología · $subtopic), explícame la expansión del universo: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    drawCircle(primary, 6.dp.toPx(), center)
                    for (g in 0 until 8) {
                        val ang = g * (2f * PI.toFloat() / 8f)
                        val dist = (26.dp.toPx() + (g % 2) * 14.dp.toPx()) * hubbleExpand * (0.65f + 0.35f * phase)
                        val gx = center.x + cos(ang) * dist
                        val gy = center.y + sin(ang) * dist
                        val col = if (hubbleExpand > 1.8f) Color(0xFFEF4444) else Color(0xFF818CF8)
                        drawLine(col.copy(alpha = 0.45f), center, Offset(gx, gy), 1.5.dp.toPx())
                        drawCircle(col, 6.dp.toPx(), Offset(gx, gy))
                    }
                }
                WhiteboardSlider("Factor de expansión cósmica", "${String.format(Locale.US, "%.1f", hubbleExpand)}x", hubbleExpand, 1f..2.8f) { hubbleExpand = it }
            }
        }

        InterPhysicsBranch.GEOFISICA -> {
            val vs = seismicSpeed * 0.58f
            val formula = "Onda P (primaria): ${String.format(Locale.US, "%.1f", seismicSpeed)} km/s | Onda S (secundaria): ${String.format(Locale.US, "%.1f", vs)} km/s"
            LaunchedEffect(grade, branch, subtopic, seismicSpeed) {
                onPromptChanged("En Física Interdisciplinaria (${grade.fullLabel} · Geofísica · $subtopic), explícame cómo viajan las ondas sísmicas P y S: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    val center = Offset(size.width * 0.5f, size.height * 0.52f)
                    val maxR = minOf(size.width, size.height) * 0.44f
                    drawCircle(Color(0xFF0EA5E9).copy(alpha = 0.25f), maxR, center)
                    drawCircle(Color(0xFFF97316).copy(alpha = 0.35f), maxR * 0.65f, center)
                    drawCircle(Color(0xFFEAB308).copy(alpha = 0.65f), maxR * 0.30f, center)
                    val epi = Offset(center.x, center.y - maxR * 0.72f)
                    drawCircle(Color(0xFFEF4444), 5.dp.toPx(), epi)
                    val rP = ((phase * seismicSpeed / 8f) % 1f) * maxR * 1.4f
                    val rS = ((phase * vs / 8f) % 1f) * maxR * 1.4f
                    drawCircle(Color(0xFF38BDF8), rP, epi, style = Stroke(2.2.dp.toPx()))
                    drawCircle(Color(0xFFEF4444), rS, epi, style = Stroke(2.2.dp.toPx()))
                }
                WhiteboardSlider("Velocidad de onda P", "${String.format(Locale.US, "%.1f", seismicSpeed)} km/s", seismicSpeed, 4f..8.5f) { seismicSpeed = it }
            }
        }

        InterPhysicsBranch.BIOFISICA -> {
            val peakMv = -70f + bioStimulus * 65f
            val fires = bioStimulus >= 1f
            val formula = if (fires) "Estímulo umbral superado (${String.format(Locale.US, "%.1f", bioStimulus)}×) → Potencial de acción (+${peakMv.roundToInt()} mV)"
            else "Estímulo subumbral (${String.format(Locale.US, "%.1f", bioStimulus)}×) → Potencial en reposo (-70 mV)"
            LaunchedEffect(grade, branch, subtopic, bioStimulus) {
                onPromptChanged("En Física Interdisciplinaria (${grade.fullLabel} · Biofísica · $subtopic), explícame el potencial bioeléctrico: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                    val w = size.width
                    val h = size.height
                    val baseLine = h * 0.72f
                    drawLine(grid, Offset(16.dp.toPx(), h * 0.56f), Offset(w - 16.dp.toPx(), h * 0.56f), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                    val path = Path()
                    for (i in 0..80) {
                        val u = i / 80f
                        val x = 16.dp.toPx() + u * (w - 32.dp.toPx())
                        val y = if (fires) {
                            val d = (u - 0.35f) * 10f
                            val spike = kotlin.math.exp(-d * d) * (h * 0.58f)
                            val dip = kotlin.math.exp(-((u - 0.55f) * 8f).pow(2)) * (h * 0.12f)
                            baseLine - spike + dip
                        } else {
                            val bump = kotlin.math.exp(-((u - 0.35f) * 8f).pow(2)) * (h * 0.12f * bioStimulus)
                            baseLine - bump
                        }
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, if (fires) Color(0xFF10B981) else primary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                WhiteboardSlider("Intensidad de estímulo (umbral = 1.0×)", "${String.format(Locale.US, "%.1f", bioStimulus)}×", bioStimulus, 0.3f..1.8f) { bioStimulus = it }
            }
        }

        InterPhysicsBranch.ESTADO_SOLIDO -> {
            val formula = "T = ${crystalTemp.roundToInt()} K | Energía térmica kB·T | Vibración fonónica de la red cristalina"
            LaunchedEffect(grade, branch, subtopic, crystalTemp) {
                onPromptChanged("En Física Interdisciplinaria (${grade.fullLabel} · Estado Sólido / Materia Condensada · $subtopic), explícame qué ocurre con la red cristalina a ${crystalTemp.roundToInt()} K.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(185.dp)) {
                    val cols = 5
                    val rows = 3
                    val amp = (crystalTemp / 800f) * 9.dp.toPx()
                    val stepX = (size.width - 80.dp.toPx()) / (cols - 1)
                    val stepY = (size.height - 60.dp.toPx()) / (rows - 1)
                    val pts = Array(rows) { r ->
                        Array(cols) { c ->
                            val jitterX = sin(phase * 2f * PI.toFloat() + r * 1.1f + c * 1.7f) * amp
                            val jitterY = cos(phase * 2f * PI.toFloat() + r * 1.5f + c * 0.9f) * amp
                            Offset(40.dp.toPx() + c * stepX + jitterX, 30.dp.toPx() + r * stepY + jitterY)
                        }
                    }
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            if (c + 1 < cols) drawLine(grid, pts[r][c], pts[r][c + 1], 1.8.dp.toPx())
                            if (r + 1 < rows) drawLine(grid, pts[r][c], pts[r + 1][c], 1.8.dp.toPx())
                        }
                    }
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            drawCircle(if ((r + c) % 2 == 0) primary else secondary, 7.dp.toPx(), pts[r][c])
                        }
                    }
                }
                WhiteboardSlider("Temperatura del cristal (K)", "${crystalTemp.roundToInt()} K", crystalTemp, 50f..900f) { crystalTemp = it }
            }
        }
    }
}
