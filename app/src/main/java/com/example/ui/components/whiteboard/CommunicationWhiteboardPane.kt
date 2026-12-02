package com.example.ui.components.whiteboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics

private enum class CommunicationBranch(val label: String, val subtopics: List<String>) {
    LENGUAJE("Lenguaje", listOf("Circuito comunicativo", "Funciones del lenguaje", "Planos y niveles del habla")),
    GRAMATICA("Gramática", listOf("Sujeto y predicado", "Categorías gramaticales", "Oración compuesta")),
    ORTOGRAFIA("Ortografía", listOf("Acentuación (AG/GR/ES)", "Tilde diacrítica", "Grafías y puntuación")),
    RAZONAMIENTO("Razonamiento Verbal", listOf("Analogías verbales", "Conectores lógicos", "Organizador tesis-argumentos")),
    LITERATURA("Literatura", listOf("Arco narrativo de Freytag", "Figuras retóricas", "Géneros y métrica"))
}

private data class JakobsonFunction(val name: String, val factor: String, val example: String, val focusDesc: String)
private val jakobsonFunctions = listOf(
    JakobsonFunction("Referencial", "Contexto", "La Tierra gira alrededor del Sol.", "Informa hechos objetivos de la realidad."),
    JakobsonFunction("Emotiva", "Emisor", "¡Qué alegría verte triunfar hoy!", "Expresa sentimientos o actitud del hablante."),
    JakobsonFunction("Apelativa", "Receptor", "Cierra la puerta y revisa tus apuntes.", "Busca influir o generar respuesta en el oyente."),
    JakobsonFunction("Fática", "Canal", "¿Aló? ¿Me escuchas con claridad?", "Verifica, inicia o mantiene abierto el canal."),
    JakobsonFunction("Metalingüística", "Código", "El sustantivo nombra seres, objetos o ideas.", "Usa el lenguaje para explicar el propio código."),
    JakobsonFunction("Poética", "Mensaje", "Tus ojos son dos luceros en la noche.", "Embellece la forma y sonoridad del mensaje.")
)

private data class GrammarSample(val sentence: String, val subject: String, val verb: String, val complement: String)
private val grammarSamples = listOf(
    GrammarSample("Los estudiantes analizan el gráfico.", "Los estudiantes", "analizan", "el gráfico (OD)"),
    GrammarSample("Noviq explica las leyes físicas hoy.", "Noviq", "explica", "las leyes físicas (OD) + hoy (CC)"),
    GrammarSample("María redactó un ensayo excelente.", "María", "redactó", "un ensayo excelente (OD)")
)

private data class LiteraryFigure(val name: String, val formula: String, val example: String)
private val literaryFigures = listOf(
    LiteraryFigure("Metáfora", "Identificación directa A = B", "\"Las perlas de tu boca iluminan el alba\"."),
    LiteraryFigure("Símil", "Comparación explícita (como / cual)", "\"Sus pasos resonaban firmes como un tambor\"."),
    LiteraryFigure("Hipérbole", "Exageración expresiva intensa", "\"Lloré un río entero al despedirnos\"."),
    LiteraryFigure("Anáfora", "Repetición al inicio de versos", "\"Temprano levantó la muerte el vuelo, temprano madrugó la madrugada\"."),
    LiteraryFigure("Personificación", "Cualidades humanas a objetos/seres", "\"El viento susurraba secretos entre los pinos\".")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunicationWhiteboardPane(
    studentGradeLevel: String,
    onPromptChanged: (String) -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    var grade by remember { mutableStateOf(GradeLevel.fromRaw(studentGradeLevel)) }
    var branch by remember { mutableStateOf(CommunicationBranch.LENGUAJE) }
    var activeSubtopic by remember(branch) { mutableStateOf(branch.subtopics.first()) }

    var selectedFunctionIdx by remember { mutableIntStateOf(0) }
    var selectedGrammarIdx by remember { mutableIntStateOf(0) }
    var orthoWord by remember { mutableStateOf("matemática") }
    var rvThesis by remember { mutableStateOf("La lectura diaria fortalece el pensamiento crítico.") }
    var rvArg1 by remember { mutableStateOf("Amplía el vocabulario y la comprensión.") }
    var rvArg2 by remember { mutableStateOf("Mejora la redacción argumentativa.") }
    var selectedFigureIdx by remember { mutableIntStateOf(0) }
    var freytagStage by remember { mutableIntStateOf(2) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GradeLevelSelectorBar(selectedGrade = grade, onGradeChange = { grade = it })

        WhiteboardChipSelector(
            items = CommunicationBranch.entries,
            selected = branch,
            labelOf = { it.label },
            onSelected = { branch = it },
            tagOf = { "comm_branch_${it.name.lowercase()}" }
        )

        WhiteboardChipSelector(
            items = branch.subtopics,
            selected = activeSubtopic,
            labelOf = { it },
            onSelected = { activeSubtopic = it }
        )

        when (branch) {
            CommunicationBranch.LENGUAJE -> {
                val fn = jakobsonFunctions[selectedFunctionIdx]
                LaunchedEffect(grade, branch, activeSubtopic, fn) {
                    onPromptChanged("En Comunicación (${grade.fullLabel} · Lenguaje · $activeSubtopic), explícame con ejemplos la función ${fn.name} (${fn.factor}).")
                }
                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    WhiteboardChipSelector(
                        items = jakobsonFunctions.indices.toList(),
                        selected = selectedFunctionIdx,
                        labelOf = { jakobsonFunctions[it].name },
                        onSelected = { selectedFunctionIdx = it }
                    )
                    Canvas(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                        val w = size.width
                        val h = size.height
                        val nodes = listOf(
                            "Emisor" to Offset(w * 0.14f, h * 0.52f),
                            "Contexto" to Offset(w * 0.50f, h * 0.18f),
                            "Mensaje" to Offset(w * 0.50f, h * 0.52f),
                            "Canal" to Offset(w * 0.34f, h * 0.84f),
                            "Código" to Offset(w * 0.66f, h * 0.84f),
                            "Receptor" to Offset(w * 0.86f, h * 0.52f)
                        )
                        drawLine(grid, nodes[0].second, nodes[2].second, 2.dp.toPx())
                        drawLine(grid, nodes[2].second, nodes[5].second, 2.dp.toPx())
                        drawLine(grid, nodes[1].second, nodes[2].second, 2.dp.toPx())
                        drawLine(grid, nodes[3].second, nodes[2].second, 2.dp.toPx())
                        drawLine(grid, nodes[4].second, nodes[2].second, 2.dp.toPx())

                        nodes.forEach { (factorName, pos) ->
                            val active = factorName.equals(fn.factor, ignoreCase = true)
                            drawCircle(
                                color = if (active) Color(0xFF10B981) else primary.copy(alpha = 0.25f),
                                radius = if (active) 22.dp.toPx() else 15.dp.toPx(),
                                center = pos
                            )
                            drawCircle(
                                color = if (active) Color(0xFF10B981) else primary,
                                radius = if (active) 22.dp.toPx() else 15.dp.toPx(),
                                center = pos,
                                style = Stroke(2.dp.toPx())
                            )
                        }
                    }
                    FormulaBadge("Función ${fn.name} (Factor: ${fn.factor})\nEjemplo: \"${fn.example}\"\n${fn.focusDesc}")
                }
            }

            CommunicationBranch.GRAMATICA -> {
                val sample = grammarSamples[selectedGrammarIdx]
                LaunchedEffect(grade, branch, activeSubtopic, sample) {
                    onPromptChanged("En Comunicación (${grade.fullLabel} · Gramática · $activeSubtopic), realiza el análisis sintáctico paso a paso de: \"${sample.sentence}\".")
                }
                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    WhiteboardChipSelector(
                        items = grammarSamples.indices.toList(),
                        selected = selectedGrammarIdx,
                        labelOf = { "Oración ${it + 1}" },
                        onSelected = { selectedGrammarIdx = it }
                    )
                    Text(sample.sentence, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Canvas(modifier = Modifier.fillMaxWidth().height(125.dp)) {
                        val w = size.width
                        val root = Offset(w * 0.5f, 18.dp.toPx())
                        val sn = Offset(w * 0.25f, 68.dp.toPx())
                        val sv = Offset(w * 0.72f, 68.dp.toPx())
                        val nv = Offset(w * 0.56f, 106.dp.toPx())
                        val od = Offset(w * 0.86f, 106.dp.toPx())
                        drawLine(grid, root, sn, 2.dp.toPx())
                        drawLine(grid, root, sv, 2.dp.toPx())
                        drawLine(grid, sv, nv, 2.dp.toPx())
                        drawLine(grid, sv, od, 2.dp.toPx())
                        drawCircle(primary, 9.dp.toPx(), root)
                        drawCircle(Color(0xFF38BDF8), 9.dp.toPx(), sn)
                        drawCircle(Color(0xFFF59E0B), 9.dp.toPx(), sv)
                        drawCircle(Color(0xFFEF4444), 7.dp.toPx(), nv)
                        drawCircle(Color(0xFF10B981), 7.dp.toPx(), od)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF38BDF8).copy(alpha = 0.16f)) {
                            Text("Sujeto: ${sample.subject}", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFEF4444).copy(alpha = 0.16f)) {
                            Text("Verbo: ${sample.verb}", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF10B981).copy(alpha = 0.16f)) {
                            Text("Comp.: ${sample.complement}", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            CommunicationBranch.ORTOGRAFIA -> {
                val presets = listOf("matemática", "camión", "árbol", "corazón", "música", "cántaro", "examen")
                val analysis = remember(orthoWord) { analyzeSpanishStress(orthoWord) }
                LaunchedEffect(grade, branch, activeSubtopic, orthoWord, analysis) {
                    onPromptChanged("En Comunicación (${grade.fullLabel} · Ortografía · $activeSubtopic), explícame las reglas de acentuación para \"$orthoWord\" (${analysis.classification}).")
                }
                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    WhiteboardChipSelector(
                        items = presets,
                        selected = orthoWord,
                        labelOf = { it },
                        onSelected = { orthoWord = it }
                    )
                    OutlinedTextField(
                        value = orthoWord,
                        onValueChange = { if (it.length <= 24) orthoWord = it },
                        label = { Text("Escribe una palabra para analizar sílabas") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        analysis.syllables.forEachIndexed { idx, syl ->
                            val isTonic = idx == analysis.tonicIndex
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isTonic) Color(0xFF10B981).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (isTonic) 2.dp else 1.dp, if (isTonic) Color(0xFF10B981) else grid),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(syl, fontWeight = if (isTonic) FontWeight.Bold else FontWeight.Medium)
                                    Text(
                                        text = if (isTonic) "TÓNICA" else "Átona",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isTonic) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    FormulaBadge("Clasificación: ${analysis.classification}\nRegla: ${analysis.rule}")
                }
            }

            CommunicationBranch.RAZONAMIENTO -> {
                LaunchedEffect(grade, branch, activeSubtopic, rvThesis, rvArg1, rvArg2) {
                    onPromptChanged("En Comunicación (${grade.fullLabel} · Razonamiento Verbal · $activeSubtopic), ayuda a mejorar mi esquema con tesis \"$rvThesis\" y conectores lógicos.")
                }
                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Canvas(modifier = Modifier.fillMaxWidth().height(125.dp)) {
                        val topBox = Offset(size.width * 0.25f, 10.dp.toPx())
                        val topSize = Size(size.width * 0.50f, 34.dp.toPx())
                        val leftBox = Offset(size.width * 0.06f, 76.dp.toPx())
                        val rightBox = Offset(size.width * 0.54f, 76.dp.toPx())
                        val subSize = Size(size.width * 0.40f, 34.dp.toPx())

                        drawLine(grid, Offset(size.width * 0.5f, 44.dp.toPx()), Offset(leftBox.x + subSize.width * 0.5f, leftBox.y), 2.dp.toPx())
                        drawLine(grid, Offset(size.width * 0.5f, 44.dp.toPx()), Offset(rightBox.x + subSize.width * 0.5f, rightBox.y), 2.dp.toPx())

                        drawRoundRect(primary.copy(alpha = 0.22f), topBox, topSize, CornerRadius(10.dp.toPx(), 10.dp.toPx()))
                        drawRoundRect(primary, topBox, topSize, CornerRadius(10.dp.toPx(), 10.dp.toPx()), style = Stroke(2.dp.toPx()))
                        drawRoundRect(secondary.copy(alpha = 0.20f), leftBox, subSize, CornerRadius(10.dp.toPx(), 10.dp.toPx()))
                        drawRoundRect(secondary, leftBox, subSize, CornerRadius(10.dp.toPx(), 10.dp.toPx()), style = Stroke(2.dp.toPx()))
                        drawRoundRect(secondary.copy(alpha = 0.20f), rightBox, subSize, CornerRadius(10.dp.toPx(), 10.dp.toPx()))
                        drawRoundRect(secondary, rightBox, subSize, CornerRadius(10.dp.toPx(), 10.dp.toPx()), style = Stroke(2.dp.toPx()))
                    }
                    OutlinedTextField(value = rvThesis, onValueChange = { rvThesis = it }, label = { Text("Tesis o idea principal") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rvArg1, onValueChange = { rvArg1 = it }, label = { Text("Argumento 1 (porque / dado que)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rvArg2, onValueChange = { rvArg2 = it }, label = { Text("Argumento 2 (además / en consecuencia)") }, modifier = Modifier.fillMaxWidth())
                }
            }

            CommunicationBranch.LITERATURA -> {
                val stages = listOf("Exposición", "Incidente", "Clímax", "Caída", "Desenlace")
                val stageHints = listOf(
                    "Presenta personajes, lugar y tiempo inicial de la obra.",
                    "Detona el conflicto principal que rompe el equilibrio.",
                    "Punto de máxima tensión narrativa donde se decide el rumbo.",
                    "Consecuencias directas tras el clímax.",
                    "Resolución final del conflicto."
                )
                val fig = literaryFigures[selectedFigureIdx]
                LaunchedEffect(grade, branch, activeSubtopic, freytagStage, fig) {
                    onPromptChanged("En Comunicación (${grade.fullLabel} · Literatura · $activeSubtopic), explícame ${stages[freytagStage]} y la figura ${fig.name}.")
                }
                WhiteboardCard {
                    Text("$activeSubtopic (${grade.shortLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Canvas(modifier = Modifier.fillMaxWidth().height(135.dp)) {
                        val pts = listOf(
                            Offset(size.width * 0.08f, size.height * 0.80f),
                            Offset(size.width * 0.28f, size.height * 0.62f),
                            Offset(size.width * 0.50f, size.height * 0.20f),
                            Offset(size.width * 0.72f, size.height * 0.56f),
                            Offset(size.width * 0.92f, size.height * 0.76f)
                        )
                        val arc = Path().apply {
                            moveTo(pts[0].x, pts[0].y)
                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(arc, primary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                        pts.forEachIndexed { idx, pt ->
                            val sel = idx == freytagStage
                            drawCircle(if (sel) Color(0xFFEF4444) else secondary, if (sel) 9.dp.toPx() else 6.dp.toPx(), pt)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        stages.forEachIndexed { idx, st ->
                            FilterChip(
                                selected = freytagStage == idx,
                                onClick = {
                                    haptics.tap()
                                    freytagStage = idx
                                },
                                label = { Text(st, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    FormulaBadge("${stages[freytagStage]}: ${stageHints[freytagStage]}")

                    Text("Taller de Figuras Retóricas", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    WhiteboardChipSelector(
                        items = literaryFigures.indices.toList(),
                        selected = selectedFigureIdx,
                        labelOf = { literaryFigures[it].name },
                        onSelected = { selectedFigureIdx = it }
                    )
                    FormulaBadge("${fig.name} (${fig.formula})\n${fig.example}")
                }
            }
        }
    }
}

private data class OrthoAnalysis(val syllables: List<String>, val tonicIndex: Int, val classification: String, val rule: String)

private fun analyzeSpanishStress(raw: String): OrthoAnalysis {
    val clean = raw.trim().lowercase().ifBlank { "noviq" }
    val vowels = "aeiouáéíóúü"
    val accented = "áéíóú"
    val syllables = mutableListOf<String>()
    val current = StringBuilder()
    for (i in clean.indices) {
        val ch = clean[i]
        current.append(ch)
        if (ch in vowels) {
            val next = clean.getOrNull(i + 1)
            val next2 = clean.getOrNull(i + 2)
            if (next != null && next !in vowels) {
                if (next2 != null && next2 in vowels) {
                    syllables.add(current.toString())
                    current.clear()
                }
            } else if (next == null) {
                syllables.add(current.toString())
                current.clear()
            }
        }
    }
    if (current.isNotEmpty()) {
        if (syllables.isEmpty()) syllables.add(current.toString())
        else syllables[syllables.lastIndex] = syllables.last() + current.toString()
    }
    if (syllables.isEmpty()) syllables.add(clean)

    val accentedIdx = syllables.indexOfFirst { s -> s.any { it in accented } }
    val tonicIdx = if (accentedIdx >= 0) {
        accentedIdx
    } else if (syllables.size == 1) {
        0
    } else {
        val lastChar = clean.last()
        if (lastChar in vowels || lastChar == 'n' || lastChar == 's') syllables.lastIndex - 1 else syllables.lastIndex
    }.coerceIn(0, syllables.lastIndex)

    val distFromEnd = syllables.lastIndex - tonicIdx
    return when (distFromEnd) {
        0 -> OrthoAnalysis(syllables, tonicIdx, "Aguda", "Lleva tilde si termina en n, s o vocal.")
        1 -> OrthoAnalysis(syllables, tonicIdx, "Grave / Llana", "Lleva tilde cuando NO termina en n, s ni vocal.")
        2 -> OrthoAnalysis(syllables, tonicIdx, "Esdrújula", "Siempre lleva tilde en la antepenúltima sílaba.")
        else -> OrthoAnalysis(syllables, tonicIdx, "Sobresdrújula", "Siempre lleva tilde antes de la antepenúltima sílaba.")
    }
}
