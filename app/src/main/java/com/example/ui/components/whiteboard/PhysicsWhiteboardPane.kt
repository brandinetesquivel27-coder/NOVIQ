package com.example.ui.components.whiteboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableStateOf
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
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private enum class PhysicsDivision(val label: String) {
    CLASSICAL("Física Clásica"),
    MODERN("Física Moderna"),
    INTERDISCIPLINARY("Ramas Interdisciplinarias")
}

private enum class ClassicalPhysicsBranch(val label: String, val subtopics: List<String>) {
    MECANICA("Mecánica Clásica", listOf("Cinemática MRU / MRUV", "Leyes de Newton y fuerzas", "Trabajo y energía")),
    TERMODINAMICA("Termodinámica", listOf("Gas ideal PV = nRT", "Primera ley (ΔU = Q - W)", "Dilatación térmica")),
    ELECTROMAGNETISMO("Electromagnetismo", listOf("Ley de Ohm V = I·R", "Campo magnético y corriente", "Ley de Coulomb")),
    OPTICA("Óptica", listOf("Ley de Snell (Refracción)", "Reflexión en espejos", "Lentes convergentes")),
    ACUSTICA("Acústica", listOf("Onda sonora v = λ·f", "Frecuencia y tono", "Efecto Doppler"))
}

@Composable
fun PhysicsWhiteboardPane(
    studentGradeLevel: String,
    reduceMotion: Boolean,
    onPromptChanged: (String) -> Unit
) {
    var grade by remember { mutableStateOf(GradeLevel.fromRaw(studentGradeLevel)) }
    var division by remember { mutableStateOf(PhysicsDivision.CLASSICAL) }

    var classicalBranch by remember { mutableStateOf(ClassicalPhysicsBranch.MECANICA) }
    var modernBranch by remember { mutableStateOf(ModernPhysicsBranch.CUANTICA) }
    var interBranch by remember { mutableStateOf(InterPhysicsBranch.ASTROFISICA) }

    val subtopics = when (division) {
        PhysicsDivision.CLASSICAL -> classicalBranch.subtopics
        PhysicsDivision.MODERN -> modernBranch.subtopics
        PhysicsDivision.INTERDISCIPLINARY -> interBranch.subtopics
    }
    var activeSubtopic by remember(division, classicalBranch, modernBranch, interBranch) {
        mutableStateOf(subtopics.first())
    }

    val phase = if (reduceMotion) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "phys_motion")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
            label = "phys_phase"
        )
        anim
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GradeLevelSelectorBar(selectedGrade = grade, onGradeChange = { grade = it })

        WhiteboardChipSelector(
            items = PhysicsDivision.entries,
            selected = division,
            labelOf = { it.label },
            onSelected = { division = it },
            tagOf = { "physics_division_${it.name.lowercase()}" }
        )

        when (division) {
            PhysicsDivision.CLASSICAL -> {
                WhiteboardChipSelector(
                    items = ClassicalPhysicsBranch.entries,
                    selected = classicalBranch,
                    labelOf = { it.label },
                    onSelected = { classicalBranch = it }
                )
                WhiteboardChipSelector(
                    items = subtopics,
                    selected = activeSubtopic,
                    labelOf = { it },
                    onSelected = { activeSubtopic = it }
                )
                ClassicalPhysicsBoard(
                    grade = grade,
                    branch = classicalBranch,
                    subtopic = activeSubtopic,
                    phase = phase,
                    onPromptChanged = onPromptChanged
                )
            }

            PhysicsDivision.MODERN -> {
                WhiteboardChipSelector(
                    items = ModernPhysicsBranch.entries,
                    selected = modernBranch,
                    labelOf = { it.label },
                    onSelected = { modernBranch = it }
                )
                WhiteboardChipSelector(
                    items = subtopics,
                    selected = activeSubtopic,
                    labelOf = { it },
                    onSelected = { activeSubtopic = it }
                )
                ModernPhysicsBoard(
                    grade = grade,
                    branch = modernBranch,
                    subtopic = activeSubtopic,
                    phase = phase,
                    onPromptChanged = onPromptChanged
                )
            }

            PhysicsDivision.INTERDISCIPLINARY -> {
                WhiteboardChipSelector(
                    items = InterPhysicsBranch.entries,
                    selected = interBranch,
                    labelOf = { it.label },
                    onSelected = { interBranch = it }
                )
                WhiteboardChipSelector(
                    items = subtopics,
                    selected = activeSubtopic,
                    labelOf = { it },
                    onSelected = { activeSubtopic = it }
                )
                InterdisciplinaryPhysicsBoard(
                    grade = grade,
                    branch = interBranch,
                    subtopic = activeSubtopic,
                    phase = phase,
                    onPromptChanged = onPromptChanged
                )
            }
        }
    }
}

@Composable
private fun ClassicalPhysicsBoard(
    grade: GradeLevel,
    branch: ClassicalPhysicsBranch,
    subtopic: String,
    phase: Float,
    onPromptChanged: (String) -> Unit
) {
    var v0 by remember { mutableFloatStateOf(10f) }
    var accel by remember { mutableFloatStateOf(3f) }
    var tempK by remember { mutableFloatStateOf(350f) }
    var volL by remember { mutableFloatStateOf(4f) }
    var voltage by remember { mutableFloatStateOf(12f) }
    var resistance by remember { mutableFloatStateOf(4f) }
    var angleInc by remember { mutableFloatStateOf(40f) }
    var n2 by remember { mutableFloatStateOf(1.5f) }
    var freqHz by remember { mutableFloatStateOf(440f) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    when (branch) {
        ClassicalPhysicsBranch.MECANICA -> {
            val tMax = 4f
            val dist = v0 * tMax + 0.5f * accel * tMax * tMax
            val vf = v0 + accel * tMax
            val formula = "v₀=${v0.roundToInt()} m/s | a=${accel.roundToInt()} m/s² | t=4s → d=${dist.roundToInt()} m, vf=${vf.roundToInt()} m/s"
            LaunchedEffect(grade, branch, subtopic, v0, accel) {
                onPromptChanged("En Física Clásica (${grade.fullLabel} · Mecánica Clásica · $subtopic), resuelve paso a paso: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                    val w = size.width
                    val h = size.height
                    val groundY = h * 0.72f
                    drawLine(grid, Offset(18.dp.toPx(), groundY), Offset(w - 18.dp.toPx(), groundY), 2.5.dp.toPx())
                    val tNow = phase * tMax
                    val dNow = v0 * tNow + 0.5f * accel * tNow * tNow
                    val frac = (dNow / dist.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val bx = 32.dp.toPx() + frac * (w - 64.dp.toPx())
                    drawRoundRect(primary, Offset(bx - 18.dp.toPx(), groundY - 26.dp.toPx()), Size(36.dp.toPx(), 22.dp.toPx()), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                    val vLen = ((v0 + accel * tNow) / 60f) * 70.dp.toPx()
                    drawLine(Color(0xFFEF4444), Offset(bx + 18.dp.toPx(), groundY - 15.dp.toPx()), Offset(bx + 18.dp.toPx() + vLen, groundY - 15.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                }
                WhiteboardSlider("Velocidad inicial v₀", "${v0.roundToInt()} m/s", v0, 0f..25f) { v0 = it }
                WhiteboardSlider("Aceleración a", "${accel.roundToInt()} m/s²", accel, 0f..10f) { accel = it }
            }
        }

        ClassicalPhysicsBranch.TERMODINAMICA -> {
            val pressure = (1f * 0.082f * tempK) / volL
            val formula = "P = nRT/V | T=${tempK.roundToInt()} K · V=${String.format(Locale.US, "%.1f", volL)} L → P = ${String.format(Locale.US, "%.2f", pressure)} atm"
            LaunchedEffect(grade, branch, subtopic, tempK, volL) {
                onPromptChanged("En Física Clásica (${grade.fullLabel} · Termodinámica · $subtopic), explícame el comportamiento del gas ideal: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(185.dp)) {
                    val w = size.width
                    val h = size.height
                    val left = w * 0.25f
                    val boxW = w * 0.50f
                    val pistonTop = h * (0.14f + ((10f - volL) / 10f) * 0.42f)
                    drawRect(primary.copy(alpha = 0.14f), Offset(left, pistonTop), Size(boxW, h * 0.88f - pistonTop))
                    drawRect(primary, Offset(left, h * 0.14f), Size(boxW, h * 0.74f), style = Stroke(2.5.dp.toPx()))
                    drawLine(secondary, Offset(left, pistonTop), Offset(left + boxW, pistonTop), 6.dp.toPx())
                    val speed = sqrt(tempK / 200f)
                    for (p in 0 until 8) {
                        val px = left + 14.dp.toPx() + ((p * 37 + phase * 180f * speed) % (boxW - 28.dp.toPx()))
                        val py = pistonTop + 14.dp.toPx() + ((p * 23 + phase * 120f * speed) % (h * 0.86f - pistonTop - 20.dp.toPx()).coerceAtLeast(10f))
                        drawCircle(if (tempK > 450f) Color(0xFFEF4444) else primary, 4.5.dp.toPx(), Offset(px, py))
                    }
                }
                WhiteboardSlider("Temperatura T (K)", "${tempK.roundToInt()} K", tempK, 200f..700f) { tempK = it }
                WhiteboardSlider("Volumen V (L)", "${String.format(Locale.US, "%.1f", volL)} L", volL, 2f..8f) { volL = it }
            }
        }

        ClassicalPhysicsBranch.ELECTROMAGNETISMO -> {
            val currentI = voltage / resistance
            val powerW = voltage * currentI
            val formula = "V = ${voltage.roundToInt()} V | R = ${resistance.roundToInt()} Ω → I = V/R = ${String.format(Locale.US, "%.2f", currentI)} A | P = ${String.format(Locale.US, "%.1f", powerW)} W"
            LaunchedEffect(grade, branch, subtopic, voltage, resistance) {
                onPromptChanged("En Física Clásica (${grade.fullLabel} · Electromagnetismo · $subtopic), resuelve paso a paso este circuito: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                    val left = size.width * 0.20f
                    val right = size.width * 0.80f
                    val top = size.height * 0.22f
                    val bottom = size.height * 0.78f
                    drawRect(grid, Offset(left, top), Size(right - left, bottom - top), style = Stroke(3.dp.toPx()))
                    // Battery on left & resistor on right
                    drawLine(Color(0xFFEF4444), Offset(left - 12.dp.toPx(), size.height * 0.44f), Offset(left + 12.dp.toPx(), size.height * 0.44f), 4.dp.toPx())
                    drawLine(primary, Offset(left - 7.dp.toPx(), size.height * 0.56f), Offset(left + 7.dp.toPx(), size.height * 0.56f), 4.dp.toPx())
                    drawRoundRect(secondary, Offset(right - 10.dp.toPx(), size.height * 0.36f), Size(20.dp.toPx(), 42.dp.toPx()), CornerRadius(6.dp.toPx(), 6.dp.toPx()))

                    // Animated current charges along top wire
                    val speed = (currentI / 4f).coerceIn(0.4f, 3f)
                    for (c in 0..4) {
                        val u = (phase * speed + c / 5f) % 1f
                        drawCircle(Color(0xFF38BDF8), 5.dp.toPx(), Offset(left + u * (right - left), top))
                    }
                }
                WhiteboardSlider("Voltaje V", "${voltage.roundToInt()} V", voltage, 3f..24f) { voltage = it }
                WhiteboardSlider("Resistencia R", "${resistance.roundToInt()} Ω", resistance, 1f..12f) { resistance = it }
            }
        }

        ClassicalPhysicsBranch.OPTICA -> {
            val rad1 = angleInc * PI.toFloat() / 180f
            val sin2 = (1.0f * sin(rad1) / n2).coerceIn(-0.99f, 0.99f)
            val angle2 = asin(sin2) * 180f / PI.toFloat()
            val formula = "n₁·sen(θ₁) = n₂·sen(θ₂) | θ₁=${angleInc.roundToInt()}° · n₂=${String.format(Locale.US, "%.2f", n2)} → θ₂=${String.format(Locale.US, "%.1f", angle2)}°"
            LaunchedEffect(grade, branch, subtopic, angleInc, n2) {
                onPromptChanged("En Física Clásica (${grade.fullLabel} · Óptica · $subtopic), explícame la refracción de Snell: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    drawRect(Color(0xFF38BDF8).copy(alpha = 0.18f), Offset(0f, cy), Size(size.width, cy))
                    drawLine(grid, Offset(0f, cy), Offset(size.width, cy), 2.dp.toPx())
                    drawLine(grid, Offset(cx, 10.dp.toPx()), Offset(cx, size.height - 10.dp.toPx()), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                    val len = size.height * 0.44f
                    val rad2 = angle2 * PI.toFloat() / 180f
                    drawLine(Color(0xFFEF4444), Offset(cx - sin(rad1) * len, cy - cos(rad1) * len), Offset(cx, cy), 3.2.dp.toPx(), StrokeCap.Round)
                    drawLine(Color(0xFF10B981), Offset(cx, cy), Offset(cx + sin(rad2) * len, cy + cos(rad2) * len), 3.2.dp.toPx(), StrokeCap.Round)
                }
                WhiteboardSlider("Ángulo de incidencia θ₁", "${angleInc.roundToInt()}°", angleInc, 10f..75f) { angleInc = it }
                WhiteboardSlider("Índice de refracción n₂", String.format(Locale.US, "%.2f", n2), n2, 1.0f..2.2f) { n2 = it }
            }
        }

        ClassicalPhysicsBranch.ACUSTICA -> {
            val vSound = 340f
            val lambda = vSound / freqHz
            val formula = "v = 340 m/s | f = ${freqHz.roundToInt()} Hz → λ = v/f = ${String.format(Locale.US, "%.2f", lambda)} m"
            LaunchedEffect(grade, branch, subtopic, freqHz) {
                onPromptChanged("En Física Clásica (${grade.fullLabel} · Acústica · $subtopic), explícame la relación frecuencia-longitud de onda: $formula.")
            }
            WhiteboardCard {
                Text("$subtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FormulaBadge(formula)
                Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.48f
                    val cycles = (freqHz / 150f).coerceIn(1.5f, 7f)
                    val wave = Path()
                    for (i in 0..90) {
                        val u = i / 90f
                        val x = 16.dp.toPx() + u * (w - 32.dp.toPx())
                        val y = cy - sin(u * cycles * 2f * PI.toFloat() - phase * 2f * PI.toFloat()) * (h * 0.28f)
                        if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
                    }
                    drawPath(wave, primary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    // Longitudinal compression dots at bottom
                    for (d in 0..16) {
                        val u = d / 16f
                        val shift = sin(u * cycles * 2f * PI.toFloat() - phase * 2f * PI.toFloat()) * 10.dp.toPx()
                        drawCircle(secondary, 4.dp.toPx(), Offset(24.dp.toPx() + u * (w - 48.dp.toPx()) + shift, h * 0.86f))
                    }
                }
                WhiteboardSlider("Frecuencia sonora (f)", "${freqHz.roundToInt()} Hz", freqHz, 150f..950f) { freqHz = it }
            }
        }
    }
}
