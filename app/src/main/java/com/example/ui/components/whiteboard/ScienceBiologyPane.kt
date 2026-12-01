package com.example.ui.components.whiteboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class BiologySubBranch(val label: String) {
    SYSTEMS("Sistemas del cuerpo"),
    GENETICS("Genética (Mendel y Post)")
}

private enum class HumanSystem(val label: String, val parts: List<Pair<String, String>>) {
    CIRCULATORY(
        "Circulatorio",
        listOf(
            "Corazón" to "Bomba muscular de 4 cavidades que impulsa sangre oxigenada y venosa.",
            "Arterias" to "Vasos de paredes gruesas que llevan sangre oxigenada hacia los tejidos.",
            "Venas" to "Retornan sangre con CO₂ al corazón mediante válvulas unidireccionales.",
            "Capilares" to "Red microscópica donde ocurre el intercambio de O₂, nutrientes y desechos."
        )
    ),
    RESPIRATORY(
        "Respiratorio",
        listOf(
            "Tráquea" to "Conducto cartilaginoso que filtra y conduce el aire hacia los bronquios.",
            "Bronquios" to "Ramificaciones que distribuyen el aire dentro de ambos pulmones.",
            "Pulmones y Alvéolos" to "Sacos microscópicos donde se realiza la hematosis (O₂ ↔ CO₂).",
            "Diafragma" to "Músculo en cúpula que se contrae al inhalar y se relaja al exhalar."
        )
    ),
    NERVOUS(
        "Nervioso",
        listOf(
            "Encéfalo" to "Centro integrador del pensamiento, memoria, sentidos y control motor.",
            "Médula espinal" to "Vía de conducción rápida entre el encéfalo y los reflejos periféricos.",
            "Neurona (Axón)" to "Célula excitable que propaga impulsos eléctricos saltatorios.",
            "Sinapsis" to "Unión química donde los neurotransmisores transmiten la señal."
        )
    ),
    DIGESTIVE(
        "Digestivo",
        listOf(
            "Esófago" to "Tubo muscular que transporta el bolo alimenticio mediante peristalsis.",
            "Estómago" to "Cámara ácida con pepsina que descompone proteínas en quimo.",
            "Hígado y Páncreas" to "Glándulas anexas que aportan bilis y enzimas digestivas.",
            "Intestinos" to "Absorción de nutrientes en vellosidades (delgado) y agua (grueso)."
        )
    )
}

private enum class GeneticsMode(val label: String, val ruleDesc: String) {
    MENDEL_1("1ª Ley: Uniformidad", "Cruce de líneas puras: la F1 expresa 100% el fenotipo dominante."),
    MENDEL_2("2ª Ley: Segregación", "Los alelos se separan al formar gametos; F2 clásica 3:1 en fenotipo."),
    MENDEL_3("3ª Ley: Dihíbrido", "Herencia independiente de 2 rasgos (color y forma): proporción 9:3:3:1."),
    INCOMPLETE("Dominancia incompleta", "El heterocigoto muestra un fenotipo intermedio (ej. Rojo × Blanco → Rosado)."),
    CODOMINANCE("Codominancia", "Ambos alelos se expresan simultáneamente en puntos o manchas duales."),
    MULTIPLE_ALLELES("Alelos múltiples (ABO)", "Los alelos Iᴬ y Iᴮ son codominantes entre sí y dominan sobre i (grupo O).")
}

private enum class ProgenyShape { CIRCLE, DIAMOND, STAR, SPLIT_CIRCLE }

private data class OffspringNode(
    val genotype: String,
    val phenotype: String,
    val primaryColor: Color,
    val secondaryColor: Color? = null,
    val shape: ProgenyShape = ProgenyShape.CIRCLE
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScienceBiologyPane(
    grade: GradeLevel,
    reduceMotion: Boolean,
    onPromptChanged: (String) -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    var subBranch by remember { mutableStateOf(BiologySubBranch.SYSTEMS) }

    // Human systems state
    var activeSystem by remember { mutableStateOf(HumanSystem.CIRCULATORY) }
    var selectedPartIndex by remember(activeSystem) { mutableIntStateOf(0) }

    // Genetics state
    var geneticsMode by remember { mutableStateOf(GeneticsMode.MENDEL_2) }
    var parent1 by remember(geneticsMode) {
        mutableStateOf(
            when (geneticsMode) {
                GeneticsMode.MENDEL_1 -> "AA"
                GeneticsMode.MENDEL_2 -> "Aa"
                GeneticsMode.MENDEL_3 -> "AaBb"
                GeneticsMode.INCOMPLETE -> "CᴿCᴿ"
                GeneticsMode.CODOMINANCE -> "CᴿCᴮ"
                GeneticsMode.MULTIPLE_ALLELES -> "Iᴬi"
            }
        )
    }
    var parent2 by remember(geneticsMode) {
        mutableStateOf(
            when (geneticsMode) {
                GeneticsMode.MENDEL_1 -> "aa"
                GeneticsMode.MENDEL_2 -> "Aa"
                GeneticsMode.MENDEL_3 -> "AaBb"
                GeneticsMode.INCOMPLETE -> "CᴮCᴮ"
                GeneticsMode.CODOMINANCE -> "CᴿCᴮ"
                GeneticsMode.MULTIPLE_ALLELES -> "Iᴮi"
            }
        )
    }
    var selectedPhenotypeFilter by remember(geneticsMode, parent1, parent2) { mutableStateOf<String?>(null) }

    val pulse = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "bio_motion")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
            label = "bio_phase"
        )
        anim
    }

    val breath = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "bio_breath")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bio_breath_phase"
        )
        anim
    }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WhiteboardChipSelector(
            items = BiologySubBranch.entries,
            selected = subBranch,
            labelOf = { it.label },
            onSelected = { subBranch = it }
        )

        if (subBranch == BiologySubBranch.SYSTEMS) {
            val activePart = activeSystem.parts[selectedPartIndex.coerceIn(0, activeSystem.parts.lastIndex)]
            LaunchedEffect(grade, activeSystem, activePart) {
                onPromptChanged(
                    "En Ciencia y Tecnología (${grade.fullLabel} · Biología · Sistema ${activeSystem.label}), explícame la función anatómica de: ${activePart.first}."
                )
            }

            WhiteboardCard {
                Text("Sistemas del Cuerpo Humano", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                WhiteboardChipSelector(
                    items = HumanSystem.entries,
                    selected = activeSystem,
                    labelOf = { it.label },
                    onSelected = { activeSystem = it }
                )

                // Animated representation ONLY with highlighted parts
                Canvas(modifier = Modifier.fillMaxWidth().height(215.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.5f

                    when (activeSystem) {
                        HumanSystem.CIRCULATORY -> {
                            val heartScale = 1f + 0.14f * breath
                            val arterial = Color(0xFFEF4444)
                            val venous = Color(0xFF3B82F6)
                            val capColor = Color(0xFFA855F7)

                            // Systemic & pulmonary loops
                            drawOval(
                                color = arterial.copy(alpha = if (selectedPartIndex == 1) 0.95f else 0.45f),
                                topLeft = Offset(cx - w * 0.30f, cy - h * 0.34f),
                                size = Size(w * 0.30f, h * 0.68f),
                                style = Stroke(if (selectedPartIndex == 1) 4.5.dp.toPx() else 2.5.dp.toPx())
                            )
                            drawOval(
                                color = venous.copy(alpha = if (selectedPartIndex == 2) 0.95f else 0.45f),
                                topLeft = Offset(cx, cy - h * 0.34f),
                                size = Size(w * 0.30f, h * 0.68f),
                                style = Stroke(if (selectedPartIndex == 2) 4.5.dp.toPx() else 2.5.dp.toPx())
                            )
                            // Capillary beds top & bottom
                            listOf(cy - h * 0.34f, cy + h * 0.34f).forEach { yBed ->
                                drawCircle(
                                    color = capColor.copy(alpha = if (selectedPartIndex == 3) 0.95f else 0.45f),
                                    radius = if (selectedPartIndex == 3) 14.dp.toPx() else 9.dp.toPx(),
                                    center = Offset(cx, yBed),
                                    style = Stroke(2.4.dp.toPx())
                                )
                            }
                            // Animated flowing blood corpuscles
                            for (i in 0 until 6) {
                                val angle = (pulse + i / 6f) * 2f * PI.toFloat()
                                val ax = cx - w * 0.15f + cos(angle) * (w * 0.15f)
                                val ay = cy + sin(angle) * (h * 0.34f)
                                drawCircle(arterial, 4.5.dp.toPx(), Offset(ax, ay))
                                val vx = cx + w * 0.15f - cos(angle) * (w * 0.15f)
                                val vy = cy + sin(angle) * (h * 0.34f)
                                drawCircle(venous, 4.5.dp.toPx(), Offset(vx, vy))
                            }
                            // Beating Heart
                            drawCircle(
                                color = arterial.copy(alpha = if (selectedPartIndex == 0) 0.95f else 0.72f),
                                radius = 22.dp.toPx() * heartScale,
                                center = Offset(cx, cy)
                            )
                            if (selectedPartIndex == 0) {
                                drawCircle(Color.White.copy(alpha = 0.7f), 26.dp.toPx() * heartScale, Offset(cx, cy), style = Stroke(2.dp.toPx()))
                            }
                        }

                        HumanSystem.RESPIRATORY -> {
                            val airColor = Color(0xFF38BDF8)
                            val lungColor = Color(0xFFFB7185)
                            val diaColor = Color(0xFF10B981)
                            val expand = 1f + 0.16f * breath

                            // Trachea
                            drawLine(
                                color = airColor.copy(alpha = if (selectedPartIndex == 0) 1f else 0.6f),
                                start = Offset(cx, h * 0.08f),
                                end = Offset(cx, h * 0.36f),
                                strokeWidth = if (selectedPartIndex == 0) 10.dp.toPx() else 7.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            // Bronchi
                            drawLine(airColor, Offset(cx, h * 0.36f), Offset(cx - w * 0.14f, h * 0.48f), strokeWidth = if (selectedPartIndex == 1) 7.dp.toPx() else 4.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(airColor, Offset(cx, h * 0.36f), Offset(cx + w * 0.14f, h * 0.48f), strokeWidth = if (selectedPartIndex == 1) 7.dp.toPx() else 4.dp.toPx(), cap = StrokeCap.Round)

                            // Lungs & Alveoli
                            val lungW = w * 0.22f * expand
                            val lungH = h * 0.42f * expand
                            drawOval(
                                color = lungColor.copy(alpha = if (selectedPartIndex == 2) 0.38f else 0.22f),
                                topLeft = Offset(cx - w * 0.06f - lungW, h * 0.34f),
                                size = Size(lungW, lungH)
                            )
                            drawOval(
                                color = lungColor,
                                topLeft = Offset(cx - w * 0.06f - lungW, h * 0.34f),
                                size = Size(lungW, lungH),
                                style = Stroke(if (selectedPartIndex == 2) 3.5.dp.toPx() else 2.dp.toPx())
                            )
                            drawOval(
                                color = lungColor.copy(alpha = if (selectedPartIndex == 2) 0.38f else 0.22f),
                                topLeft = Offset(cx + w * 0.06f, h * 0.34f),
                                size = Size(lungW, lungH)
                            )
                            drawOval(
                                color = lungColor,
                                topLeft = Offset(cx + w * 0.06f, h * 0.34f),
                                size = Size(lungW, lungH),
                                style = Stroke(if (selectedPartIndex == 2) 3.5.dp.toPx() else 2.dp.toPx())
                            )

                            // Animated airflow particles
                            val flowY = h * 0.10f + pulse * (h * 0.30f)
                            drawCircle(Color(0xFF0EA5E9), 4.dp.toPx(), Offset(cx, flowY))

                            // Diaphragm arc
                            val diaPath = Path().apply {
                                val yBase = h * 0.84f + 8.dp.toPx() * breath
                                moveTo(cx - w * 0.28f, yBase)
                                quadraticTo(cx, yBase - 18.dp.toPx() * (1f - breath * 0.5f), cx + w * 0.28f, yBase)
                            }
                            drawPath(diaPath, diaColor, style = Stroke(if (selectedPartIndex == 3) 5.dp.toPx() else 3.dp.toPx(), cap = StrokeCap.Round))
                        }

                        HumanSystem.NERVOUS -> {
                            val nerveGold = Color(0xFFF59E0B)
                            val somaPos = Offset(w * 0.22f, cy)
                            val synPos = Offset(w * 0.80f, cy)

                            // Brain / Soma cluster
                            drawCircle(
                                color = primary.copy(alpha = if (selectedPartIndex == 0) 0.45f else 0.22f),
                                radius = if (selectedPartIndex == 0) 32.dp.toPx() else 26.dp.toPx(),
                                center = somaPos
                            )
                            drawCircle(primary, 26.dp.toPx(), somaPos, style = Stroke(2.5.dp.toPx()))

                            // Spinal cord / Axon line with myelin segments
                            drawLine(
                                color = primary.copy(alpha = if (selectedPartIndex == 1 || selectedPartIndex == 2) 0.9f else 0.55f),
                                start = Offset(somaPos.x + 26.dp.toPx(), cy),
                                end = Offset(synPos.x - 16.dp.toPx(), cy),
                                strokeWidth = if (selectedPartIndex == 1) 6.dp.toPx() else 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            for (m in 0..3) {
                                val mx = w * 0.36f + m * (w * 0.10f)
                                drawRoundRect(
                                    color = tertiary.copy(alpha = if (selectedPartIndex == 2) 0.95f else 0.5f),
                                    topLeft = Offset(mx, cy - 8.dp.toPx()),
                                    size = Size(22.dp.toPx(), 16.dp.toPx()),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }

                            // Action potential spark traveling down axon
                            val impulseX = somaPos.x + 26.dp.toPx() + pulse * (synPos.x - somaPos.x - 42.dp.toPx())
                            drawCircle(nerveGold, 7.dp.toPx(), Offset(impulseX, cy))
                            drawCircle(nerveGold.copy(alpha = 0.28f), 15.dp.toPx(), Offset(impulseX, cy))

                            // Synapse terminal & neurotransmitters
                            drawCircle(
                                color = nerveGold.copy(alpha = if (selectedPartIndex == 3) 0.95f else 0.45f),
                                radius = if (selectedPartIndex == 3) 18.dp.toPx() else 12.dp.toPx(),
                                center = synPos,
                                style = Stroke(2.5.dp.toPx())
                            )
                            for (d in -1..1) {
                                val nx = synPos.x + 18.dp.toPx() + (pulse * 12.dp.toPx())
                                val ny = cy + d * 12.dp.toPx()
                                drawCircle(nerveGold, 3.dp.toPx(), Offset(nx, ny))
                            }
                        }

                        HumanSystem.DIGESTIVE -> {
                            val tractColor = Color(0xFFEC4899)
                            val liverColor = Color(0xFFB45309)
                            val bolusColor = Color(0xFF22C55E)

                            // Esophagus -> Stomach -> Intestines path
                            val esoStart = Offset(cx, h * 0.08f)
                            val esoEnd = Offset(cx, h * 0.34f)
                            drawLine(tractColor, esoStart, esoEnd, strokeWidth = if (selectedPartIndex == 0) 9.dp.toPx() else 6.dp.toPx(), cap = StrokeCap.Round)

                            // Stomach pouch
                            drawOval(
                                color = tractColor.copy(alpha = if (selectedPartIndex == 1) 0.45f else 0.22f),
                                topLeft = Offset(cx - 8.dp.toPx(), h * 0.32f),
                                size = Size(48.dp.toPx(), 36.dp.toPx())
                            )
                            drawOval(tractColor, Offset(cx - 8.dp.toPx(), h * 0.32f), Size(48.dp.toPx(), 36.dp.toPx()), style = Stroke(2.5.dp.toPx()))

                            // Liver & Pancreas
                            drawOval(
                                color = liverColor.copy(alpha = if (selectedPartIndex == 2) 0.85f else 0.45f),
                                topLeft = Offset(cx - 56.dp.toPx(), h * 0.30f),
                                size = Size(40.dp.toPx(), 24.dp.toPx())
                            )

                            // Coiled intestines
                            val coilPath = Path().apply {
                                moveTo(cx + 10.dp.toPx(), h * 0.50f)
                                for (row in 0..2) {
                                    val y = h * (0.55f + row * 0.11f)
                                    val dir = if (row % 2 == 0) -1f else 1f
                                    lineTo(cx + dir * 36.dp.toPx(), y)
                                }
                            }
                            drawPath(
                                coilPath,
                                tractColor.copy(alpha = if (selectedPartIndex == 3) 1f else 0.65f),
                                style = Stroke(if (selectedPartIndex == 3) 8.dp.toPx() else 5.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Animated food bolus peristalsis
                            val bolusY = h * 0.10f + pulse * (h * 0.72f)
                            val bolusX = cx + sin(pulse * 4f * PI.toFloat()) * 16.dp.toPx() * (if (pulse > 0.45f) 1f else 0.1f)
                            drawCircle(bolusColor, 6.5.dp.toPx(), Offset(bolusX, bolusY))
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeSystem.parts.forEachIndexed { idx, (partName, _) ->
                        FilterChip(
                            selected = selectedPartIndex == idx,
                            onClick = {
                                haptics.tap()
                                selectedPartIndex = idx
                            },
                            label = { Text(partName, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                FormulaBadge("${activePart.first}: ${activePart.second}")
            }
        } else {
            // GENETICS: Mendelian & Post-Mendelian with interactive dots & shapes
            val parentChoices = remember(geneticsMode) {
                when (geneticsMode) {
                    GeneticsMode.MENDEL_1, GeneticsMode.MENDEL_2 -> listOf("AA", "Aa", "aa")
                    GeneticsMode.MENDEL_3 -> listOf("AABB", "AaBb", "Aabb", "aaBb", "aabb")
                    GeneticsMode.INCOMPLETE, GeneticsMode.CODOMINANCE -> listOf("CᴿCᴿ", "CᴿCᴮ", "CᴮCᴮ")
                    GeneticsMode.MULTIPLE_ALLELES -> listOf("IᴬIᴬ", "Iᴬi", "IᴮIᴮ", "Iᴮi", "IᴬIᴮ", "ii")
                }
            }

            val offspring = remember(geneticsMode, parent1, parent2) {
                computeOffspring(geneticsMode, parent1, parent2)
            }
            val phenoCounts = remember(offspring) {
                offspring.groupingBy { it.phenotype }.eachCount()
            }
            val genoCounts = remember(offspring) {
                offspring.groupingBy { it.genotype }.eachCount()
            }
            val genoSummary = genoCounts.entries.joinToString(" · ") {
                "${it.key}: ${(it.value * 100f / offspring.size).toInt()}%"
            }
            val phenoSummary = phenoCounts.entries.joinToString(" · ") {
                "${it.key}: ${(it.value * 100f / offspring.size).toInt()}%"
            }

            LaunchedEffect(grade, geneticsMode, parent1, parent2, phenoSummary) {
                onPromptChanged(
                    "En Ciencia y Tecnología (${grade.fullLabel} · Genética · ${geneticsMode.label}), explícame paso a paso el cruce $parent1 × $parent2 y sus resultados ($phenoSummary)."
                )
            }

            WhiteboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Genética Mendeliana y Post-Mendeliana", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    FilledTonalButton(
                        onClick = {
                            haptics.tap()
                            val modes = GeneticsMode.entries
                            val nextMode = modes[Random.nextInt(modes.size)]
                            geneticsMode = nextMode
                            val opts = when (nextMode) {
                                GeneticsMode.MENDEL_1, GeneticsMode.MENDEL_2 -> listOf("AA", "Aa", "aa")
                                GeneticsMode.MENDEL_3 -> listOf("AABB", "AaBb", "Aabb", "aaBb", "aabb")
                                GeneticsMode.INCOMPLETE, GeneticsMode.CODOMINANCE -> listOf("CᴿCᴿ", "CᴿCᴮ", "CᴮCᴮ")
                                GeneticsMode.MULTIPLE_ALLELES -> listOf("IᴬIᴬ", "Iᴬi", "IᴮIᴮ", "Iᴮi", "IᴬIᴮ", "ii")
                            }
                            parent1 = opts.random()
                            parent2 = opts.random()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ejercicio", style = MaterialTheme.typography.labelMedium)
                    }
                }

                WhiteboardChipSelector(
                    items = GeneticsMode.entries,
                    selected = geneticsMode,
                    labelOf = { it.label },
                    onSelected = { geneticsMode = it }
                )

                Text(geneticsMode.ruleDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Text("Progenitor 1 ($parent1)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                WhiteboardChipSelector(
                    items = parentChoices,
                    selected = parent1,
                    labelOf = { it },
                    onSelected = { parent1 = it }
                )

                Text("Progenitor 2 ($parent2)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                WhiteboardChipSelector(
                    items = parentChoices,
                    selected = parent2,
                    labelOf = { it },
                    onSelected = { parent2 = it }
                )

                // Interactive Dots & Shapes Canvas reacting to Genotype & Phenotype
                Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    val w = size.width
                    val h = size.height
                    val cols = if (offspring.size <= 4) 2 else 4
                    val rows = (offspring.size + cols - 1) / cols
                    val cellW = w / cols
                    val cellH = h / rows

                    offspring.forEachIndexed { idx, node ->
                        val col = idx % cols
                        val row = idx / cols
                        val cx = cellW * (col + 0.5f)
                        val cy = cellH * (row + 0.5f)
                        val dimmed = selectedPhenotypeFilter != null && selectedPhenotypeFilter != node.phenotype
                        val alpha = if (dimmed) 0.20f else 1f
                        val rBase = (minOf(cellW, cellH) * 0.30f).coerceAtMost(24.dp.toPx())
                        val pop = if (!dimmed) 1f + 0.06f * sin(pulse * 2f * PI.toFloat() + idx * 0.4f) else 0.92f
                        val r = rBase * pop

                        when (node.shape) {
                            ProgenyShape.CIRCLE -> {
                                drawCircle(node.primaryColor.copy(alpha = alpha), r, Offset(cx, cy))
                                drawCircle(Color.White.copy(alpha = 0.55f * alpha), r, Offset(cx, cy), style = Stroke(1.8.dp.toPx()))
                            }
                            ProgenyShape.DIAMOND -> {
                                val d = Path().apply {
                                    moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
                                }
                                drawPath(d, node.primaryColor.copy(alpha = alpha), style = Fill)
                                drawPath(d, Color.White.copy(alpha = 0.6f * alpha), style = Stroke(1.8.dp.toPx()))
                            }
                            ProgenyShape.STAR -> {
                                val s = Path()
                                for (k in 0 until 8) {
                                    val rad = if (k % 2 == 0) r else r * 0.52f
                                    val ang = k * PI.toFloat() / 4f
                                    val px = cx + cos(ang) * rad
                                    val py = cy + sin(ang) * rad
                                    if (k == 0) s.moveTo(px, py) else s.lineTo(px, py)
                                }
                                s.close()
                                drawPath(s, node.primaryColor.copy(alpha = alpha), style = Fill)
                            }
                            ProgenyShape.SPLIT_CIRCLE -> {
                                // Dual-expressed codominance dot with speckled secondary spots
                                drawCircle(node.primaryColor.copy(alpha = alpha), r, Offset(cx, cy))
                                val sec = node.secondaryColor ?: Color.White
                                drawArc(
                                    color = sec.copy(alpha = alpha),
                                    startAngle = -90f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(cx - r, cy - r),
                                    size = Size(r * 2f, r * 2f)
                                )
                                drawCircle(Color.White.copy(alpha = 0.7f * alpha), r * 0.25f, Offset(cx - r * 0.35f, cy - r * 0.2f))
                                drawCircle(Color.White.copy(alpha = 0.7f * alpha), r * 0.22f, Offset(cx + r * 0.32f, cy + r * 0.25f))
                                drawCircle(Color.White.copy(alpha = 0.6f * alpha), r, Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
                            }
                        }
                    }
                }

                // Tappable Phenotype legend chips that filter/highlight dots & shapes
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    phenoCounts.forEach { (pheno, count) ->
                        val sample = offspring.first { it.phenotype == pheno }
                        val pct = (count * 100f / offspring.size).toInt()
                        val selected = selectedPhenotypeFilter == pheno
                        Surface(
                            onClick = {
                                haptics.tap()
                                selectedPhenotypeFilter = if (selected) null else pheno
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = sample.primaryColor.copy(alpha = if (selected) 0.28f else 0.14f),
                            border = BorderStroke(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = sample.primaryColor.copy(alpha = if (selected) 1f else 0.55f)
                            )
                        ) {
                            Text(
                                text = "$pheno ($pct%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                FormulaBadge("Genotipo: $genoSummary\nFenotipo: $phenoSummary")
            }
        }
    }
}

private fun gametesFor(genotype: String, mode: GeneticsMode): List<String> = when (mode) {
    GeneticsMode.MENDEL_1, GeneticsMode.MENDEL_2 -> listOf(genotype[0].toString(), genotype[1].toString())
    GeneticsMode.MENDEL_3 -> {
        val g = genotype.padEnd(4, 'a')
        listOf("${g[0]}${g[2]}", "${g[0]}${g[3]}", "${g[1]}${g[2]}", "${g[1]}${g[3]}")
    }
    GeneticsMode.INCOMPLETE, GeneticsMode.CODOMINANCE -> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < genotype.length) {
            if (i + 1 < genotype.length && genotype[i] == 'C') {
                tokens.add(genotype.substring(i, i + 2))
                i += 2
            } else {
                tokens.add(genotype[i].toString())
                i++
            }
        }
        if (tokens.size >= 2) tokens.take(2) else listOf("Cᴿ", "Cᴮ")
    }
    GeneticsMode.MULTIPLE_ALLELES -> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < genotype.length) {
            if (i + 1 < genotype.length && genotype[i] == 'I') {
                tokens.add(genotype.substring(i, i + 2))
                i += 2
            } else {
                tokens.add(genotype[i].toString())
                i++
            }
        }
        if (tokens.size >= 2) tokens.take(2) else listOf("i", "i")
    }
}

private fun computeOffspring(mode: GeneticsMode, p1: String, p2: String): List<OffspringNode> {
    val g1 = gametesFor(p1, mode)
    val g2 = gametesFor(p2, mode)
    val list = mutableListOf<OffspringNode>()

    for (a in g1) {
        for (b in g2) {
            when (mode) {
                GeneticsMode.MENDEL_1, GeneticsMode.MENDEL_2 -> {
                    val sorted = listOf(a, b).sorted().joinToString("") // "A" < "a"
                    val isDom = sorted.contains('A')
                    list.add(
                        OffspringNode(
                            genotype = sorted,
                            phenotype = if (isDom) "Dominante" else "Recesivo",
                            primaryColor = if (isDom) Color(0xFF7C3AED) else Color(0xFFF59E0B),
                            shape = if (isDom) ProgenyShape.CIRCLE else ProgenyShape.DIAMOND
                        )
                    )
                }
                GeneticsMode.MENDEL_3 -> {
                    val traitA = listOf(a[0], b[0]).sorted().joinToString("")
                    val traitB = listOf(a[1], b[1]).sorted().joinToString("")
                    val domA = traitA.contains('A')
                    val domB = traitB.contains('B')
                    val pheno = when {
                        domA && domB -> "Amarillo Liso"
                        domA && !domB -> "Amarillo Rugoso"
                        !domA && domB -> "Verde Liso"
                        else -> "Verde Rugoso"
                    }
                    list.add(
                        OffspringNode(
                            genotype = "$traitA$traitB",
                            phenotype = pheno,
                            primaryColor = if (domA) Color(0xFFEAB308) else Color(0xFF10B981),
                            shape = if (domB) ProgenyShape.CIRCLE else ProgenyShape.STAR
                        )
                    )
                }
                GeneticsMode.INCOMPLETE -> {
                    val pair = listOf(a, b).sorted()
                    val geno = pair.joinToString("")
                    val hasR = pair.count { it == "Cᴿ" }
                    val (pheno, col, sh) = when (hasR) {
                        2 -> Triple("Rojo puro", Color(0xFFEF4444), ProgenyShape.CIRCLE)
                        1 -> Triple("Rosado intermedio", Color(0xFFF472B6), ProgenyShape.DIAMOND)
                        else -> Triple("Blanco puro", Color(0xFF94A3B8), ProgenyShape.CIRCLE)
                    }
                    list.add(OffspringNode(geno, pheno, col, shape = sh))
                }
                GeneticsMode.CODOMINANCE -> {
                    val pair = listOf(a, b).sorted()
                    val geno = pair.joinToString("")
                    val hasR = pair.count { it == "Cᴿ" }
                    list.add(
                        when (hasR) {
                            2 -> OffspringNode(geno, "Rojo sólido", Color(0xFFEF4444), shape = ProgenyShape.CIRCLE)
                            1 -> OffspringNode(geno, "Moteado Rojo+Blanco", Color(0xFFEF4444), secondaryColor = Color(0xFFE2E8F0), shape = ProgenyShape.SPLIT_CIRCLE)
                            else -> OffspringNode(geno, "Blanco sólido", Color(0xFF94A3B8), shape = ProgenyShape.CIRCLE)
                        }
                    )
                }
                GeneticsMode.MULTIPLE_ALLELES -> {
                    val pair = listOf(a, b).sorted()
                    val geno = pair.joinToString("")
                    val hasA = pair.contains("Iᴬ")
                    val hasB = pair.contains("Iᴮ")
                    list.add(
                        when {
                            hasA && hasB -> OffspringNode(geno, "Grupo AB", Color(0xFF3B82F6), secondaryColor = Color(0xFF10B981), shape = ProgenyShape.SPLIT_CIRCLE)
                            hasA -> OffspringNode(geno, "Grupo A", Color(0xFF3B82F6), shape = ProgenyShape.CIRCLE)
                            hasB -> OffspringNode(geno, "Grupo B", Color(0xFF10B981), shape = ProgenyShape.DIAMOND)
                            else -> OffspringNode(geno, "Grupo O", Color(0xFFF97316), shape = ProgenyShape.STAR)
                        }
                    )
                }
            }
        }
    }
    return list
}
