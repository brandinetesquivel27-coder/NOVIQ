package com.example.ui.components.whiteboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private enum class MathBranch(val label: String) {
    ARITMETICA("Aritmética"),
    ALGEBRA("Álgebra"),
    GEOMETRIA("Geometría"),
    TRIGONOMETRIA("Trigonometría"),
    ESTADISTICA("Estadística"),
    CALCULO("Cálculo")
}

private fun subtopicsFor(branch: MathBranch, grade: GradeLevel): List<String> = when (branch) {
    MathBranch.ARITMETICA -> when (grade) {
        GradeLevel.FIRST -> listOf("Razones y proporciones", "Fracciones equivalentes", "Divisibilidad y MCM/MCD")
        GradeLevel.SECOND -> listOf("Porcentajes y descuentos", "Regla de tres simple", "Proporcionalidad directa")
        GradeLevel.THIRD -> listOf("Interés simple", "Progresión aritmética", "Reparto proporcional")
        GradeLevel.FOURTH -> listOf("Interés compuesto", "Progresión geométrica", "Mezclas y aleaciones")
        GradeLevel.FIFTH -> listOf("Aritmética modular", "Combinatoria aplicada", "Series numéricas")
    }
    MathBranch.ALGEBRA -> when (grade) {
        GradeLevel.FIRST -> listOf("Ecuaciones lineales ax+b=c", "Valor numérico", "Expresiones algebraicas")
        GradeLevel.SECOND -> listOf("Función lineal y=mx+b", "Inecuaciones de 1° grado", "Productos notables")
        GradeLevel.THIRD -> listOf("Función cuadrática y=ax²+bx+c", "Factorización y raíces", "Sistemas 2×2")
        GradeLevel.FOURTH -> listOf("Discriminante y vértice", "Ecuación exponencial", "Logaritmos básicos")
        GradeLevel.FIFTH -> listOf("Polinomios cúbicos", "Programación lineal", "Números complejos")
    }
    MathBranch.GEOMETRIA -> when (grade) {
        GradeLevel.FIRST -> listOf("Triángulos y ángulos", "Perímetro y área", "Rectas paralelas")
        GradeLevel.SECOND -> listOf("Teorema de Pitágoras", "Polígonos regulares", "Área de regiones planas")
        GradeLevel.THIRD -> listOf("Semejanza de triángulos", "Círculo y longitud de arco", "Pirámide cuadrangular")
        GradeLevel.FOURTH -> listOf("Relaciones métricas", "Cilindro y cono", "Geometría analítica (distancia)")
        GradeLevel.FIFTH -> listOf("Esfera y sólidos de revolución", "Ecuación de la circunferencia", "Parábola y elipse")
    }
    MathBranch.TRIGONOMETRIA -> when (grade) {
        GradeLevel.FIRST -> listOf("Medida angular (grados)", "Triángulo notable 30°-60°", "Triángulo 45°-45°")
        GradeLevel.SECOND -> listOf("Razones trigonométricas", "Triángulo notable 37°-53°", "Ángulos verticales")
        GradeLevel.THIRD -> listOf("Circunferencia trigonométrica", "Seno, coseno y tangente", "Conversión a radianes")
        GradeLevel.FOURTH -> listOf("Identidades pitagóricas", "Ángulos compuestos", "Ley de senos y cosenos")
        GradeLevel.FIFTH -> listOf("Funciones trigonométricas", "Ecuaciones trigonométricas", "Amplitud y período")
    }
    MathBranch.ESTADISTICA -> when (grade) {
        GradeLevel.FIRST -> listOf("Tabla de frecuencias", "Gráfico de barras", "Media aritmética")
        GradeLevel.SECOND -> listOf("Media, mediana y moda", "Frecuencia relativa %", "Probabilidad simple")
        GradeLevel.THIRD -> listOf("Histogramas agrupados", "Medidas de tendencia central", "Espacio muestral")
        GradeLevel.FOURTH -> listOf("Varianza y desviación", "Coeficiente de variación", "Probabilidad condicional")
        GradeLevel.FIFTH -> listOf("Distribución normal", "Puntaje Z y percentiles", "Regresión lineal")
    }
    MathBranch.CALCULO -> when (grade) {
        GradeLevel.FIRST -> listOf("Patrones de cambio", "Tasa de variación media", "Sucesiones crecientes")
        GradeLevel.SECOND -> listOf("Pendiente como razón de cambio", "Recta secante", "Límite intuitivo")
        GradeLevel.THIRD -> listOf("Límites laterales", "Aproximación de tangente", "Área bajo recta")
        GradeLevel.FOURTH -> listOf("Derivada como pendiente", "Máximos y mínimos", "Suma de Riemann")
        GradeLevel.FIFTH -> listOf("Derivada f'(x) instantánea", "Integral definida ∫f(x)dx", "Optimización aplicada")
    }
}

@Composable
fun MathWhiteboardPane(
    studentGradeLevel: String,
    onPromptChanged: (String) -> Unit
) {
    val grade = remember(studentGradeLevel) { GradeLevel.fromRaw(studentGradeLevel) }
    var branch by remember { mutableStateOf(MathBranch.ALGEBRA) }
    val subtopics = remember(branch, grade) { subtopicsFor(branch, grade) }
    var activeSubtopic by remember(branch, grade) { mutableStateOf(subtopics.first()) }

    // Aritmetica state
    var arithBase by remember { mutableFloatStateOf(120f) }
    var arithRate by remember { mutableFloatStateOf(25f) }
    var arithSteps by remember { mutableIntStateOf(5) }

    // Algebra state
    var algA by remember { mutableFloatStateOf(1f) }
    var algB by remember { mutableFloatStateOf(-2f) }
    var algC by remember { mutableFloatStateOf(-3f) }
    var algD by remember { mutableFloatStateOf(2f) }

    // Geometria state
    var geomShape by remember { mutableIntStateOf(0) } // 0: Triangulo, 1: Piramide, 2: Cilindro
    var geomBase by remember { mutableFloatStateOf(6f) }
    var geomHeight by remember { mutableFloatStateOf(8f) }

    // Trigonometria state
    var trigAngle by remember { mutableFloatStateOf(45f) }

    // Estadistica state
    var statF1 by remember { mutableFloatStateOf(4f) }
    var statF2 by remember { mutableFloatStateOf(7f) }
    var statF3 by remember { mutableFloatStateOf(10f) }
    var statF4 by remember { mutableFloatStateOf(6f) }
    var statF5 by remember { mutableFloatStateOf(3f) }

    // Calculo state
    var calcFunc by remember { mutableIntStateOf(0) } // 0: cuadrática, 1: cúbica, 2: seno
    var calcX0 by remember { mutableFloatStateOf(1.5f) }

    LaunchedEffect(activeSubtopic, grade) {
        when (branch) {
            MathBranch.GEOMETRIA -> {
                geomShape = when {
                    activeSubtopic.contains("Pirámide", ignoreCase = true) -> 1
                    activeSubtopic.contains("Círculo", ignoreCase = true) ||
                        activeSubtopic.contains("Cilindro", ignoreCase = true) ||
                        activeSubtopic.contains("Esfera", ignoreCase = true) -> 2
                    else -> 0
                }
            }
            MathBranch.ALGEBRA -> {
                when {
                    activeSubtopic.contains("Sistema", ignoreCase = true) || activeSubtopic.contains("2×2", ignoreCase = true) -> {
                        algA = 1f; algB = 1f; algC = -1f; algD = 3f
                    }
                    activeSubtopic.contains("Productos notables", ignoreCase = true) -> {
                        algA = 4f; algB = 2.5f
                    }
                    activeSubtopic.contains("Inecuaci", ignoreCase = true) -> {
                        algA = 0f; algB = 1f; algC = -1f
                    }
                    activeSubtopic.contains("Factoriz", ignoreCase = true) -> {
                        algA = 1f; algB = -2f; algC = -3f
                    }
                    grade.levelNumber <= 2 || activeSubtopic.contains("lineal", ignoreCase = true) -> {
                        algA = 0f
                        if (algB == 0f) algB = 2f
                    }
                    else -> {
                        if (algA == 0f) algA = 1f
                    }
                }
            }
            else -> Unit
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GradeReadOnlyBadge(grade = grade)

        WhiteboardChipSelector(
            items = MathBranch.entries,
            selected = branch,
            labelOf = { it.label },
            onSelected = { branch = it },
            tagOf = { "math_branch_${it.name.lowercase()}" }
        )

        WhiteboardChipSelector(
            items = subtopics,
            selected = activeSubtopic,
            labelOf = { it },
            onSelected = { activeSubtopic = it }
        )

        when (branch) {
            MathBranch.ARITMETICA -> {
                val isProgressions = activeSubtopic.contains("Progresi", ignoreCase = true) ||
                    activeSubtopic.contains("Series", ignoreCase = true) ||
                    activeSubtopic.contains("Patrones", ignoreCase = true)
                val partValue = arithBase * (arithRate / 100f)
                val totalWithRate = arithBase + partValue
                val seqValues = remember(arithBase, arithRate, arithSteps, isProgressions) {
                    (0 until arithSteps).map { idx ->
                        if (activeSubtopic.contains("geométrica", ignoreCase = true)) {
                            arithBase * Math.pow((1f + arithRate / 100f).toDouble(), idx.toDouble()).toFloat()
                        } else {
                            arithBase + idx * (arithRate * 2f)
                        }
                    }
                }
                val formula = if (isProgressions) {
                    "aₙ: ${seqValues.joinToString(" → ") { it.roundToInt().toString() }} | r/d = ${arithRate.roundToInt()}"
                } else {
                    "${arithRate.roundToInt()}% de ${arithBase.roundToInt()} = ${String.format(Locale.US, "%.1f", partValue)} | Total +aumento = ${String.format(Locale.US, "%.1f", totalWithRate)}"
                }
                LaunchedEffect(grade, branch, activeSubtopic, arithBase, arithRate, arithSteps) {
                    onPromptChanged("En Matemática (${grade.fullLabel} · Aritmética · $activeSubtopic), ayúdame paso a paso con: $formula.")
                }

                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FormulaBadge(formula)
                    Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                        val w = size.width
                        val h = size.height
                        if (isProgressions) {
                            val maxVal = (seqValues.maxOrNull() ?: 1f).coerceAtLeast(1f)
                            val barW = (w - 40.dp.toPx()) / seqValues.size.coerceAtLeast(1)
                            seqValues.forEachIndexed { i, v ->
                                val barH = ((v / maxVal) * (h * 0.72f)).coerceAtLeast(8.dp.toPx())
                                val left = 20.dp.toPx() + i * barW + 4.dp.toPx()
                                val top = h * 0.86f - barH
                                drawRoundRect(
                                    color = if (i % 2 == 0) primary else secondary,
                                    topLeft = Offset(left, top),
                                    size = Size((barW - 8.dp.toPx()).coerceAtLeast(6.dp.toPx()), barH),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }
                            drawLine(gridColor, Offset(12.dp.toPx(), h * 0.86f), Offset(w - 12.dp.toPx(), h * 0.86f), 2.dp.toPx())
                        } else {
                            // Proportional 100% + Rate visual bar
                            val barLeft = 20.dp.toPx()
                            val barMaxW = w - 40.dp.toPx()
                            val baseW = barMaxW * 0.65f
                            val extraW = (barMaxW * 0.35f) * (arithRate / 100f)
                            drawRoundRect(
                                color = primary.copy(alpha = 0.25f),
                                topLeft = Offset(barLeft, h * 0.25f),
                                size = Size(barMaxW, 38.dp.toPx()),
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                            )
                            drawRoundRect(
                                color = primary,
                                topLeft = Offset(barLeft, h * 0.25f),
                                size = Size(baseW * (arithRate / 100f), 38.dp.toPx()),
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                            )
                            drawRoundRect(
                                color = secondary,
                                topLeft = Offset(barLeft, h * 0.62f),
                                size = Size((baseW + extraW).coerceAtMost(barMaxW), 30.dp.toPx()),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                    }
                    WhiteboardSlider("Valor base / primer término", arithBase.roundToInt().toString(), arithBase, 20f..300f) { arithBase = it }
                    WhiteboardSlider("Tasa % / diferencia", "${arithRate.roundToInt()}%", arithRate, 5f..100f) { arithRate = it }
                    if (isProgressions) {
                        WhiteboardSlider("Cantidad de términos (n)", "$arithSteps", arithSteps.toFloat(), 3f..8f) {
                            arithSteps = it.roundToInt().coerceIn(3, 8)
                        }
                    }
                }
            }

            MathBranch.ALGEBRA -> {
                val isSystem = activeSubtopic.contains("Sistema", ignoreCase = true) || activeSubtopic.contains("2×2", ignoreCase = true)
                val isInequality = activeSubtopic.contains("Inecuaci", ignoreCase = true)
                val isNotableProduct = activeSubtopic.contains("Productos notables", ignoreCase = true)
                val isFactoring = activeSubtopic.contains("Factoriz", ignoreCase = true)
                val isLinear = !isSystem && !isNotableProduct && (isInequality || abs(algA) < 0.1f)
                val disc = algB * algB - 4f * algA * algC

                when {
                    isSystem -> {
                        val m1 = if (abs(algA) < 0.1f) 1f else algA
                        val b1 = algB
                        val m2 = if (abs(algC) < 0.1f) -1f else algC
                        val b2 = algD
                        val parallel = abs(m1 - m2) < 0.05f
                        val ix = if (parallel) Float.NaN else (b2 - b1) / (m1 - m2)
                        val iy = if (parallel) Float.NaN else m1 * ix + b1
                        val summary = if (parallel) {
                            "Rectas paralelas (sin intersección) · m₁=${String.format(Locale.US, "%.1f", m1)}, m₂=${String.format(Locale.US, "%.1f", m2)}"
                        } else {
                            "L₁: y=${String.format(Locale.US, "%.1f", m1)}x+${String.format(Locale.US, "%.1f", b1)} | L₂: y=${String.format(Locale.US, "%.1f", m2)}x+${String.format(Locale.US, "%.1f", b2)} → P(${String.format(Locale.US, "%.2f", ix)}, ${String.format(Locale.US, "%.2f", iy)})"
                        }
                        LaunchedEffect(grade, branch, activeSubtopic, m1, b1, m2, b2) {
                            onPromptChanged("En Matemática (${grade.fullLabel} · Álgebra · $activeSubtopic), resuelve paso a paso este sistema 2×2: $summary.")
                        }
                        WhiteboardCard {
                            Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FormulaBadge(summary)
                            Canvas(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                                val w = size.width; val h = size.height
                                val cx = w * 0.5f; val cy = h * 0.55f
                                val scale = minOf(w, h) / 14f
                                for (g in -6..6) {
                                    val gx = cx + g * scale; val gy = cy - g * scale
                                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                                    if (gy in 0f..h) drawLine(gridColor, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                                }
                                drawLine(onSurface.copy(alpha = 0.7f), Offset(0f, cy), Offset(w, cy), 1.8.dp.toPx())
                                drawLine(onSurface.copy(alpha = 0.7f), Offset(cx, 0f), Offset(cx, h), 1.8.dp.toPx())
                                val xL = -6.5f; val xR = 6.5f
                                drawLine(primary, Offset(cx + xL * scale, cy - (m1 * xL + b1) * scale), Offset(cx + xR * scale, cy - (m1 * xR + b1) * scale), 3.dp.toPx(), StrokeCap.Round)
                                drawLine(secondary, Offset(cx + xL * scale, cy - (m2 * xL + b2) * scale), Offset(cx + xR * scale, cy - (m2 * xR + b2) * scale), 3.dp.toPx(), StrokeCap.Round)
                                if (!parallel) {
                                    val p = Offset(cx + ix * scale, cy - iy * scale)
                                    drawCircle(Color(0xFF10B981).copy(alpha = 0.28f), 14.dp.toPx(), p)
                                    drawCircle(Color(0xFF10B981), 6.5.dp.toPx(), p)
                                    drawCircle(Color.White, 2.5.dp.toPx(), p)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) {
                                    WhiteboardSlider("Pendiente m₁", String.format(Locale.US, "%.1f", m1), algA, -3f..3f) { algA = (it * 2).roundToInt() / 2f }
                                    WhiteboardSlider("Corte b₁", String.format(Locale.US, "%.1f", b1), algB, -4f..4f) { algB = (it * 2).roundToInt() / 2f }
                                }
                                Column(Modifier.weight(1f)) {
                                    WhiteboardSlider("Pendiente m₂", String.format(Locale.US, "%.1f", m2), algC, -3f..3f) { algC = (it * 2).roundToInt() / 2f }
                                    WhiteboardSlider("Corte b₂", String.format(Locale.US, "%.1f", b2), algD, -4f..4f) { algD = (it * 2).roundToInt() / 2f }
                                }
                            }
                        }
                    }
                    isNotableProduct -> {
                        val sideA = algA.coerceIn(1.5f, 5f)
                        val sideB = algB.coerceIn(1f, 3.5f)
                        val total = sideA + sideB
                        val summary = "(a+b)² = a² + 2ab + b² → (${String.format(Locale.US, "%.1f", sideA)}+${String.format(Locale.US, "%.1f", sideB)})² = ${String.format(Locale.US, "%.2f", sideA * sideA)} + ${String.format(Locale.US, "%.2f", 2 * sideA * sideB)} + ${String.format(Locale.US, "%.2f", sideB * sideB)} = ${String.format(Locale.US, "%.2f", total * total)}"
                        LaunchedEffect(grade, branch, activeSubtopic, sideA, sideB) {
                            onPromptChanged("En Matemática (${grade.fullLabel} · Álgebra · $activeSubtopic), explícame geométricamente: $summary.")
                        }
                        WhiteboardCard {
                            Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FormulaBadge(summary)
                            Canvas(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                                val boxSize = minOf(size.width * 0.72f, size.height * 0.84f)
                                val left = (size.width - boxSize) / 2f
                                val top = (size.height - boxSize) / 2f
                                val aPx = boxSize * (sideA / total)
                                val bPx = boxSize - aPx
                                // a²
                                drawRect(primary.copy(alpha = 0.34f), Offset(left, top), Size(aPx, aPx))
                                drawRect(primary, Offset(left, top), Size(aPx, aPx), style = Stroke(2.dp.toPx()))
                                // ab (top-right)
                                drawRect(secondary.copy(alpha = 0.28f), Offset(left + aPx, top), Size(bPx, aPx))
                                drawRect(secondary, Offset(left + aPx, top), Size(bPx, aPx), style = Stroke(2.dp.toPx()))
                                // ab (bottom-left)
                                drawRect(secondary.copy(alpha = 0.28f), Offset(left, top + aPx), Size(aPx, bPx))
                                drawRect(secondary, Offset(left, top + aPx), Size(aPx, bPx), style = Stroke(2.dp.toPx()))
                                // b²
                                drawRect(Color(0xFF10B981).copy(alpha = 0.36f), Offset(left + aPx, top + aPx), Size(bPx, bPx))
                                drawRect(Color(0xFF10B981), Offset(left + aPx, top + aPx), Size(bPx, bPx), style = Stroke(2.dp.toPx()))
                            }
                            Text(
                                text = "Azul: a² · Acento: ab + ab = 2ab · Verde: b²",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            WhiteboardSlider("Lado a", String.format(Locale.US, "%.1f", sideA), sideA, 1.5f..5f) { algA = (it * 2).roundToInt() / 2f }
                            WhiteboardSlider("Lado b", String.format(Locale.US, "%.1f", sideB), sideB, 1f..3.5f) { algB = (it * 2).roundToInt() / 2f }
                        }
                    }
                    else -> {
                        val summary = if (isLinear) {
                            val m = if (abs(algB) < 0.2f) 1f else algB
                            val root = -algC / m
                            val op = if (isInequality) "≥" else "="
                            "y $op ${String.format(Locale.US, "%.1f", m)}x ${if (algC >= 0) "+" else ""} ${String.format(Locale.US, "%.1f", algC)} | Corte x = ${String.format(Locale.US, "%.2f", root)}"
                        } else if (isFactoring && disc >= 0f) {
                            val r1 = (-algB - sqrt(disc)) / (2f * algA)
                            val r2 = (-algB + sqrt(disc)) / (2f * algA)
                            "y = ${String.format(Locale.US, "%.1f", algA)}(x ${if (r1 >= 0) "-" else "+"} ${String.format(Locale.US, "%.1f", abs(r1))})(x ${if (r2 >= 0) "-" else "+"} ${String.format(Locale.US, "%.1f", abs(r2))}) | Δ=${String.format(Locale.US, "%.1f", disc)}"
                        } else {
                            val vx = -algB / (2f * algA)
                            val vy = algA * vx * vx + algB * vx + algC
                            "y = ${String.format(Locale.US, "%.1f", algA)}x² ${if (algB >= 0) "+" else ""} ${String.format(Locale.US, "%.1f", algB)}x ${if (algC >= 0) "+" else ""} ${String.format(Locale.US, "%.1f", algC)} | V(${String.format(Locale.US, "%.1f", vx)}, ${String.format(Locale.US, "%.1f", vy)}) | Δ=${String.format(Locale.US, "%.1f", disc)}"
                        }
                        LaunchedEffect(grade, branch, activeSubtopic, algA, algB, algC) {
                            onPromptChanged("En Matemática (${grade.fullLabel} · Álgebra · $activeSubtopic), explícame paso a paso: $summary.")
                        }

                        WhiteboardCard {
                            Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FormulaBadge(summary)
                            Canvas(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                                val w = size.width
                                val h = size.height
                                val cx = w * 0.5f
                                val cy = h * 0.55f
                                val scale = minOf(w, h) / 14f
                                for (g in -6..6) {
                                    val gx = cx + g * scale
                                    val gy = cy - g * scale
                                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                                    if (gy in 0f..h) drawLine(gridColor, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                                }
                                drawLine(onSurface.copy(alpha = 0.7f), Offset(0f, cy), Offset(w, cy), 1.8.dp.toPx())
                                drawLine(onSurface.copy(alpha = 0.7f), Offset(cx, 0f), Offset(cx, h), 1.8.dp.toPx())

                                if (isInequality) {
                                    val m = if (abs(algB) < 0.2f) 1f else algB
                                    val xL = -6.5f; val xR = 6.5f
                                    val region = Path().apply {
                                        moveTo(cx + xL * scale, 0f)
                                        lineTo(cx + xR * scale, 0f)
                                        lineTo(cx + xR * scale, cy - (m * xR + algC) * scale)
                                        lineTo(cx + xL * scale, cy - (m * xL + algC) * scale)
                                        close()
                                    }
                                    drawPath(region, primary.copy(alpha = 0.20f), style = Fill)
                                }

                                val path = Path()
                                var started = false
                                for (pxStep in 0..100) {
                                    val x = -6.5f + (pxStep / 100f) * 13f
                                    val y = if (isLinear) {
                                        val m = if (abs(algB) < 0.2f) 1f else algB
                                        m * x + algC
                                    } else {
                                        algA * x * x + algB * x + algC
                                    }
                                    val px = cx + x * scale
                                    val py = cy - y * scale
                                    if (py in -30f..(h + 30f)) {
                                        if (!started) {
                                            path.moveTo(px, py)
                                            started = true
                                        } else {
                                            path.lineTo(px, py)
                                        }
                                    } else {
                                        started = false
                                    }
                                }
                                drawPath(path, primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                                if (!isLinear) {
                                    val vx = -algB / (2f * algA)
                                    val vy = algA * vx * vx + algB * vx + algC
                                    drawCircle(secondary, 6.dp.toPx(), Offset(cx + vx * scale, cy - vy * scale))
                                    if (disc >= 0f) {
                                        val r1 = (-algB - sqrt(disc)) / (2f * algA)
                                        val r2 = (-algB + sqrt(disc)) / (2f * algA)
                                        drawCircle(Color(0xFF10B981), if (isFactoring) 7.5.dp.toPx() else 5.dp.toPx(), Offset(cx + r1 * scale, cy))
                                        drawCircle(Color(0xFF10B981), if (isFactoring) 7.5.dp.toPx() else 5.dp.toPx(), Offset(cx + r2 * scale, cy))
                                    }
                                } else {
                                    val m = if (abs(algB) < 0.2f) 1f else algB
                                    val root = -algC / m
                                    drawCircle(Color(0xFF10B981), 5.5.dp.toPx(), Offset(cx + root * scale, cy))
                                }
                            }
                            if (!isInequality) {
                                WhiteboardSlider("Coeficiente a (0 = lineal)", String.format(Locale.US, "%.1f", algA), algA, -2f..2f) { algA = (it * 2).roundToInt() / 2f }
                            }
                            WhiteboardSlider("Coeficiente b (pendiente / lineal)", String.format(Locale.US, "%.1f", algB), algB, -5f..5f) { algB = (it * 2).roundToInt() / 2f }
                            WhiteboardSlider("Término independiente c", String.format(Locale.US, "%.1f", algC), algC, -5f..5f) { algC = (it * 2).roundToInt() / 2f }
                        }
                    }
                }
            }

            MathBranch.GEOMETRIA -> {
                val hyp = sqrt(geomBase * geomBase + geomHeight * geomHeight)
                val area = 0.5f * geomBase * geomHeight
                val pyrVol = (geomBase * geomBase * geomHeight) / 3f
                val cylVol = (PI * (geomBase * 0.5) * (geomBase * 0.5) * geomHeight).toFloat()
                val formula = when (geomShape) {
                    0 -> "Triángulo: b=${geomBase.roundToInt()} · h=${geomHeight.roundToInt()} · hip=${String.format(Locale.US, "%.2f", hyp)} · Área=${String.format(Locale.US, "%.1f", area)} u²"
                    1 -> "Pirámide: base L=${geomBase.roundToInt()} · h=${geomHeight.roundToInt()} · V = L²·h/3 = ${String.format(Locale.US, "%.1f", pyrVol)} u³"
                    else -> "Cilindro: d=${geomBase.roundToInt()} (r=${String.format(Locale.US, "%.1f", geomBase / 2f)}) · h=${geomHeight.roundToInt()} · V = ${String.format(Locale.US, "%.1f", cylVol)} u³"
                }
                LaunchedEffect(grade, branch, activeSubtopic, geomShape, geomBase, geomHeight) {
                    onPromptChanged("En Matemática (${grade.fullLabel} · Geometría · $activeSubtopic), explícame cómo calcular: $formula.")
                }

                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    WhiteboardChipSelector(
                        items = listOf(0, 1, 2),
                        selected = geomShape,
                        labelOf = { when (it) { 0 -> "Triángulo"; 1 -> "Pirámide 3D"; else -> "Cilindro / Círculo" } },
                        onSelected = { geomShape = it }
                    )
                    FormulaBadge(formula)
                    Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                        val w = size.width
                        val h = size.height
                        when (geomShape) {
                            0 -> {
                                val p1 = Offset(w * 0.24f, h * 0.84f)
                                val p2 = Offset(p1.x + (geomBase / 12f) * (w * 0.56f), h * 0.84f)
                                val p3 = Offset(p1.x, p1.y - (geomHeight / 12f) * (h * 0.68f))
                                val tri = Path().apply {
                                    moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close()
                                }
                                drawPath(tri, primary.copy(alpha = 0.18f), style = Fill)
                                drawPath(tri, primary, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
                                drawRect(secondary, Offset(p1.x, p1.y - 12.dp.toPx()), Size(12.dp.toPx(), 12.dp.toPx()), style = Stroke(2.dp.toPx()))
                            }
                            1 -> {
                                val bw = (geomBase / 12f) * (w * 0.44f)
                                val bh = (geomHeight / 12f) * (h * 0.58f)
                                val baseY = h * 0.80f
                                val apex = Offset(w * 0.50f, baseY - bh)
                                val fl = Offset(w * 0.50f - bw * 0.60f, baseY + 12.dp.toPx())
                                val fr = Offset(w * 0.50f + bw * 0.40f, baseY + 12.dp.toPx())
                                val bl = Offset(w * 0.50f - bw * 0.28f, baseY - 14.dp.toPx())
                                val br = Offset(w * 0.50f + bw * 0.68f, baseY - 14.dp.toPx())
                                val basePath = Path().apply {
                                    moveTo(fl.x, fl.y); lineTo(fr.x, fr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
                                }
                                drawPath(basePath, primary.copy(alpha = 0.20f), style = Fill)
                                drawPath(basePath, primary, style = Stroke(2.2.dp.toPx()))
                                listOf(fl, fr, br, bl).forEach { corner ->
                                    drawLine(primary, apex, corner, strokeWidth = 2.4.dp.toPx())
                                }
                                drawLine(
                                    secondary,
                                    apex,
                                    Offset(w * 0.50f, baseY - 1.dp.toPx()),
                                    strokeWidth = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                )
                            }
                            else -> {
                                val rPx = ((geomBase / 12f) * (w * 0.24f)).coerceAtLeast(18.dp.toPx())
                                val cylH = ((geomHeight / 12f) * (h * 0.56f)).coerceAtLeast(24.dp.toPx())
                                val topY = h * 0.5f - cylH * 0.5f
                                val cx = w * 0.5f
                                drawOval(
                                    color = primary.copy(alpha = 0.22f),
                                    topLeft = Offset(cx - rPx, topY - 12.dp.toPx()),
                                    size = Size(rPx * 2f, 24.dp.toPx())
                                )
                                drawOval(
                                    color = primary,
                                    topLeft = Offset(cx - rPx, topY - 12.dp.toPx()),
                                    size = Size(rPx * 2f, 24.dp.toPx()),
                                    style = Stroke(2.4.dp.toPx())
                                )
                                drawOval(
                                    color = primary,
                                    topLeft = Offset(cx - rPx, topY + cylH - 12.dp.toPx()),
                                    size = Size(rPx * 2f, 24.dp.toPx()),
                                    style = Stroke(2.4.dp.toPx())
                                )
                                drawLine(primary, Offset(cx - rPx, topY), Offset(cx - rPx, topY + cylH), 2.4.dp.toPx())
                                drawLine(primary, Offset(cx + rPx, topY), Offset(cx + rPx, topY + cylH), 2.4.dp.toPx())
                                drawLine(secondary, Offset(cx, topY), Offset(cx + rPx, topY), 2.2.dp.toPx())
                            }
                        }
                    }
                    WhiteboardSlider("Base / diámetro", "${geomBase.roundToInt()} u", geomBase, 3f..12f) { geomBase = it }
                    WhiteboardSlider("Altura (h)", "${geomHeight.roundToInt()} u", geomHeight, 3f..12f) { geomHeight = it }
                }
            }

            MathBranch.TRIGONOMETRIA -> {
                val rad = trigAngle * PI.toFloat() / 180f
                val sVal = sin(rad)
                val cVal = cos(rad)
                val tVal = if (abs(cVal) < 0.02f) Float.NaN else tan(rad)
                val tanLabel = if (tVal.isNaN()) "∞" else String.format(Locale.US, "%.2f", tVal)
                val formula = "θ=${trigAngle.roundToInt()}° (${String.format(Locale.US, "%.2f", rad)} rad) | sen=${String.format(Locale.US, "%.2f", sVal)} | cos=${String.format(Locale.US, "%.2f", cVal)} | tan=$tanLabel"
                LaunchedEffect(grade, branch, activeSubtopic, trigAngle) {
                    onPromptChanged("En Matemática (${grade.fullLabel} · Trigonometría · $activeSubtopic), explícame paso a paso: $formula.")
                }

                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FormulaBadge(formula)
                    Canvas(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                        val w = size.width
                        val h = size.height
                        val center = Offset(w * 0.34f, h * 0.50f)
                        val r = minOf(w * 0.25f, h * 0.38f)

                        drawCircle(gridColor, r, center, style = Stroke(2.dp.toPx()))
                        drawLine(gridColor, Offset(center.x - r - 12.dp.toPx(), center.y), Offset(center.x + r + 12.dp.toPx(), center.y), 1.4.dp.toPx())
                        drawLine(gridColor, Offset(center.x, center.y - r - 12.dp.toPx()), Offset(center.x, center.y + r + 12.dp.toPx()), 1.4.dp.toPx())

                        val pt = Offset(center.x + cVal * r, center.y - sVal * r)
                        val cosEnd = Offset(pt.x, center.y)
                        drawLine(Color(0xFF0EA5E9), center, cosEnd, 3.2.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(0xFFEF4444), cosEnd, pt, 3.2.dp.toPx(), StrokeCap.Round)
                        drawLine(primary, center, pt, 3.dp.toPx(), StrokeCap.Round)
                        drawCircle(secondary, 5.5.dp.toPx(), pt)

                        // Sine wave on right half
                        val waveLeft = w * 0.64f
                        val waveW = w * 0.32f
                        drawLine(gridColor, Offset(waveLeft, center.y), Offset(waveLeft + waveW, center.y), 1.4.dp.toPx())
                        val wavePath = Path()
                        for (i in 0..48) {
                            val u = i / 48f
                            val px = waveLeft + u * waveW
                            val py = center.y - sin(u * 2f * PI.toFloat()) * r * 0.72f
                            if (i == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
                        }
                        drawPath(wavePath, primary.copy(alpha = 0.75f), style = Stroke(2.4.dp.toPx()))
                        val markerX = waveLeft + (trigAngle / 360f) * waveW
                        val markerY = center.y - sVal * r * 0.72f
                        drawCircle(Color(0xFFEF4444), 5.dp.toPx(), Offset(markerX, markerY))
                    }
                    WhiteboardSlider("Ángulo θ (grados)", "${trigAngle.roundToInt()}°", trigAngle, 0f..360f) { trigAngle = it }
                }
            }

            MathBranch.ESTADISTICA -> {
                val freqs = listOf(statF1, statF2, statF3, statF4, statF5).map { it.roundToInt().coerceAtLeast(1) }
                val totalN = freqs.sum()
                val mean = freqs.average().toFloat()
                val sorted = freqs.sorted()
                val median = sorted[sorted.size / 2]
                val variance = freqs.map { (it - mean) * (it - mean) }.average().toFloat()
                val stdDev = sqrt(variance)
                val formula = "Datos=${freqs} | n=$totalN | Media=${String.format(Locale.US, "%.1f", mean)} | Mediana=$median | σ=${String.format(Locale.US, "%.2f", stdDev)}"
                LaunchedEffect(grade, branch, activeSubtopic, freqs) {
                    onPromptChanged("En Matemática (${grade.fullLabel} · Estadística · $activeSubtopic), analiza paso a paso este conjunto de frecuencias: $formula.")
                }

                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FormulaBadge(formula)
                    Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                        val w = size.width
                        val h = size.height
                        val maxF = 15f
                        val barSlot = (w - 36.dp.toPx()) / freqs.size
                        freqs.forEachIndexed { idx, f ->
                            val bh = (f / maxF) * (h * 0.74f)
                            val left = 18.dp.toPx() + idx * barSlot + 6.dp.toPx()
                            val top = h * 0.86f - bh
                            drawRoundRect(
                                color = if (f >= mean) primary else secondary.copy(alpha = 0.78f),
                                topLeft = Offset(left, top),
                                size = Size((barSlot - 12.dp.toPx()).coerceAtLeast(10.dp.toPx()), bh),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }
                        val meanY = h * 0.86f - (mean / maxF) * (h * 0.74f)
                        drawLine(
                            Color(0xFFEF4444),
                            Offset(14.dp.toPx(), meanY),
                            Offset(w - 14.dp.toPx(), meanY),
                            strokeWidth = 2.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                        drawLine(gridColor, Offset(14.dp.toPx(), h * 0.86f), Offset(w - 14.dp.toPx(), h * 0.86f), 2.dp.toPx())
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            WhiteboardSlider("Clase 1", "${freqs[0]}", statF1, 1f..15f) { statF1 = it }
                            WhiteboardSlider("Clase 2", "${freqs[1]}", statF2, 1f..15f) { statF2 = it }
                            WhiteboardSlider("Clase 3", "${freqs[2]}", statF3, 1f..15f) { statF3 = it }
                        }
                        Column(Modifier.weight(1f)) {
                            WhiteboardSlider("Clase 4", "${freqs[3]}", statF4, 1f..15f) { statF4 = it }
                            WhiteboardSlider("Clase 5", "${freqs[4]}", statF5, 1f..15f) { statF5 = it }
                        }
                    }
                }
            }

            MathBranch.CALCULO -> {
                fun f(x: Float): Float = when (calcFunc) {
                    0 -> 0.45f * x * x
                    1 -> 0.14f * x * x * x + 1.2f
                    else -> sin(x) + 1.6f
                }
                fun df(x: Float): Float = when (calcFunc) {
                    0 -> 0.90f * x
                    1 -> 0.42f * x * x
                    else -> cos(x)
                }
                fun integralFrom0(x: Float): Float = when (calcFunc) {
                    0 -> 0.15f * x * x * x
                    1 -> 0.035f * x * x * x * x + 1.2f * x
                    else -> -cos(x) + 1f + 1.6f * x
                }
                val fx0 = f(calcX0)
                val slope = df(calcX0)
                val area = integralFrom0(calcX0)
                val fnLabel = when (calcFunc) { 0 -> "0.45x²"; 1 -> "0.14x³+1.2"; else -> "sen(x)+1.6" }
                val formula = "f(x)=$fnLabel | x₀=${String.format(Locale.US, "%.2f", calcX0)} | f'(x₀)=${String.format(Locale.US, "%.2f", slope)} | ∫₀ˣ⁰=${String.format(Locale.US, "%.2f", area)}"
                LaunchedEffect(grade, branch, activeSubtopic, calcFunc, calcX0) {
                    onPromptChanged("En Matemática (${grade.fullLabel} · Cálculo · $activeSubtopic), explícame paso a paso la derivada e integral para: $formula.")
                }

                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    WhiteboardChipSelector(
                        items = listOf(0, 1, 2),
                        selected = calcFunc,
                        labelOf = { when (it) { 0 -> "Parábola 0.45x²"; 1 -> "Cúbica"; else -> "Senoidal" } },
                        onSelected = { calcFunc = it }
                    )
                    FormulaBadge(formula)
                    Canvas(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                        val w = size.width
                        val h = size.height
                        val origin = Offset(w * 0.22f, h * 0.80f)
                        val sx = (w * 0.68f) / 3.5f
                        val sy = (h * 0.64f) / 4.5f

                        drawLine(onSurface.copy(alpha = 0.65f), Offset(0f, origin.y), Offset(w, origin.y), 1.8.dp.toPx())
                        drawLine(onSurface.copy(alpha = 0.65f), Offset(origin.x, 0f), Offset(origin.x, h), 1.8.dp.toPx())

                        // Shaded definite integral [0, x0]
                        if (calcX0 > 0.05f) {
                            val areaPath = Path().apply {
                                moveTo(origin.x, origin.y)
                                for (i in 0..40) {
                                    val x = (i / 40f) * calcX0
                                    lineTo(origin.x + x * sx, origin.y - f(x) * sy)
                                }
                                lineTo(origin.x + calcX0 * sx, origin.y)
                                close()
                            }
                            drawPath(areaPath, primary.copy(alpha = 0.22f), style = Fill)
                        }

                        // Curve
                        val curvePath = Path()
                        for (i in 0..80) {
                            val x = -0.6f + (i / 80f) * 3.8f
                            val px = origin.x + x * sx
                            val py = origin.y - f(x) * sy
                            if (i == 0) curvePath.moveTo(px, py) else curvePath.lineTo(px, py)
                        }
                        drawPath(curvePath, primary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))

                        // Tangent line at x0
                        val xLeft = calcX0 - 0.9f
                        val xRight = calcX0 + 0.9f
                        val yLeft = fx0 + slope * (xLeft - calcX0)
                        val yRight = fx0 + slope * (xRight - calcX0)
                        drawLine(
                            color = Color(0xFFEF4444),
                            start = Offset(origin.x + xLeft * sx, origin.y - yLeft * sy),
                            end = Offset(origin.x + xRight * sx, origin.y - yRight * sy),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(secondary, 6.dp.toPx(), Offset(origin.x + calcX0 * sx, origin.y - fx0 * sy))
                    }
                    WhiteboardSlider("Punto de evaluación x₀", String.format(Locale.US, "%.2f", calcX0), calcX0, 0.2f..2.8f) { calcX0 = it }
                }
            }
        }
    }
}
