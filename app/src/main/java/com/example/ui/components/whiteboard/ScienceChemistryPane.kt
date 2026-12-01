package com.example.ui.components.whiteboard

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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class ChemistrySubBranch(val label: String) {
    INORGANICA("Química Inorgánica"),
    ORGANICA("Química Orgánica")
}

private data class ChemSpecies(
    val formula: String,
    val name: String,
    val atoms: Map<String, Int>,
    val expectedCoeff: Int
)

private data class ChemEquation(
    val id: String,
    val subBranch: ChemistrySubBranch,
    val topic: String,
    val reactants: List<ChemSpecies>,
    val products: List<ChemSpecies>
)

private val chemistryEquations = listOf(
    // Química Inorgánica
    ChemEquation(
        id = "inorg_h2o",
        subBranch = ChemistrySubBranch.INORGANICA,
        topic = "Síntesis del agua",
        reactants = listOf(
            ChemSpecies("H₂", "Hidrógeno", mapOf("H" to 2), 2),
            ChemSpecies("O₂", "Oxígeno", mapOf("O" to 2), 1)
        ),
        products = listOf(
            ChemSpecies("H₂O", "Agua", mapOf("H" to 2, "O" to 1), 2)
        )
    ),
    ChemEquation(
        id = "inorg_fe2o3",
        subBranch = ChemistrySubBranch.INORGANICA,
        topic = "Oxidación del hierro",
        reactants = listOf(
            ChemSpecies("Fe", "Hierro", mapOf("Fe" to 1), 4),
            ChemSpecies("O₂", "Oxígeno", mapOf("O" to 2), 3)
        ),
        products = listOf(
            ChemSpecies("Fe₂O₃", "Óxido férrico", mapOf("Fe" to 2, "O" to 3), 2)
        )
    ),
    ChemEquation(
        id = "inorg_zn_hcl",
        subBranch = ChemistrySubBranch.INORGANICA,
        topic = "Desplazamiento simple",
        reactants = listOf(
            ChemSpecies("Zn", "Zinc", mapOf("Zn" to 1), 1),
            ChemSpecies("HCl", "Ácido clorhídrico", mapOf("H" to 1, "Cl" to 1), 2)
        ),
        products = listOf(
            ChemSpecies("ZnCl₂", "Cloruro de zinc", mapOf("Zn" to 1, "Cl" to 2), 1),
            ChemSpecies("H₂", "Hidrógeno", mapOf("H" to 2), 1)
        )
    ),
    ChemEquation(
        id = "inorg_nh3",
        subBranch = ChemistrySubBranch.INORGANICA,
        topic = "Síntesis de Haber (Amoníaco)",
        reactants = listOf(
            ChemSpecies("N₂", "Nitrógeno", mapOf("N" to 2), 1),
            ChemSpecies("H₂", "Hidrógeno", mapOf("H" to 2), 3)
        ),
        products = listOf(
            ChemSpecies("NH₃", "Amoníaco", mapOf("N" to 1, "H" to 3), 2)
        )
    ),
    ChemEquation(
        id = "inorg_kclo3",
        subBranch = ChemistrySubBranch.INORGANICA,
        topic = "Descomposición térmica",
        reactants = listOf(
            ChemSpecies("KClO₃", "Clorato de potasio", mapOf("K" to 1, "Cl" to 1, "O" to 3), 2)
        ),
        products = listOf(
            ChemSpecies("KCl", "Cloruro de potasio", mapOf("K" to 1, "Cl" to 1), 2),
            ChemSpecies("O₂", "Oxígeno", mapOf("O" to 2), 3)
        )
    ),
    // Química Orgánica
    ChemEquation(
        id = "org_ch4",
        subBranch = ChemistrySubBranch.ORGANICA,
        topic = "Combustión del metano (Alcano)",
        reactants = listOf(
            ChemSpecies("CH₄", "Metano", mapOf("C" to 1, "H" to 4), 1),
            ChemSpecies("O₂", "Oxígeno", mapOf("O" to 2), 2)
        ),
        products = listOf(
            ChemSpecies("CO₂", "Dióxido de carbono", mapOf("C" to 1, "O" to 2), 1),
            ChemSpecies("H₂O", "Agua", mapOf("H" to 2, "O" to 1), 2)
        )
    ),
    ChemEquation(
        id = "org_c2h6",
        subBranch = ChemistrySubBranch.ORGANICA,
        topic = "Combustión del etano",
        reactants = listOf(
            ChemSpecies("C₂H₆", "Etano", mapOf("C" to 2, "H" to 6), 2),
            ChemSpecies("O₂", "Oxígeno", mapOf("O" to 2), 7)
        ),
        products = listOf(
            ChemSpecies("CO₂", "Dióxido de carbono", mapOf("C" to 1, "O" to 2), 4),
            ChemSpecies("H₂O", "Agua", mapOf("H" to 2, "O" to 1), 6)
        )
    ),
    ChemEquation(
        id = "org_c2h4_br2",
        subBranch = ChemistrySubBranch.ORGANICA,
        topic = "Halogenación del eteno (Alqueno)",
        reactants = listOf(
            ChemSpecies("C₂H₄", "Eteno", mapOf("C" to 2, "H" to 4), 1),
            ChemSpecies("Br₂", "Bromo", mapOf("Br" to 2), 1)
        ),
        products = listOf(
            ChemSpecies("C₂H₄Br₂", "Dibromoetano", mapOf("C" to 2, "H" to 4, "Br" to 2), 1)
        )
    ),
    ChemEquation(
        id = "org_etanol",
        subBranch = ChemistrySubBranch.ORGANICA,
        topic = "Combustión del etanol (Alcohol)",
        reactants = listOf(
            ChemSpecies("C₂H₅OH", "Etanol", mapOf("C" to 2, "H" to 6, "O" to 1), 1),
            ChemSpecies("O₂", "Oxígeno", mapOf("O" to 2), 3)
        ),
        products = listOf(
            ChemSpecies("CO₂", "Dióxido de carbono", mapOf("C" to 1, "O" to 2), 2),
            ChemSpecies("H₂O", "Agua", mapOf("H" to 2, "O" to 1), 3)
        )
    ),
    ChemEquation(
        id = "org_ferm",
        subBranch = ChemistrySubBranch.ORGANICA,
        topic = "Fermentación alcohólica de glucosa",
        reactants = listOf(
            ChemSpecies("C₆H₁₂O₆", "Glucosa", mapOf("C" to 6, "H" to 12, "O" to 6), 1)
        ),
        products = listOf(
            ChemSpecies("C₂H₅OH", "Etanol", mapOf("C" to 2, "H" to 6, "O" to 1), 2),
            ChemSpecies("CO₂", "Dióxido de carbono", mapOf("C" to 1, "O" to 2), 2)
        )
    )
)

private fun elementColor(symbol: String): Color = when (symbol) {
    "H" -> Color(0xFF38BDF8)
    "C" -> Color(0xFF475569)
    "O" -> Color(0xFFEF4444)
    "N" -> Color(0xFF6366F1)
    "Fe" -> Color(0xFFD97706)
    "Cl" -> Color(0xFF10B981)
    "Zn" -> Color(0xFF64748B)
    "K" -> Color(0xFFA855F7)
    "Br" -> Color(0xFF9F1239)
    else -> Color(0xFF0EA5E9)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScienceChemistryPane(
    grade: GradeLevel,
    reduceMotion: Boolean,
    onPromptChanged: (String) -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    var subBranch by remember { mutableStateOf(ChemistrySubBranch.INORGANICA) }
    val branchEquations = remember(subBranch) { chemistryEquations.filter { it.subBranch == subBranch } }
    var equationIndex by remember(subBranch) { mutableIntStateOf(0) }
    val eq = branchEquations[equationIndex % branchEquations.size]

    val totalSpecies = eq.reactants.size + eq.products.size
    val coeffs = remember(eq.id) {
        mutableStateListOf<Int>().apply { repeat(totalSpecies) { add(1) } }
    }

    val reactantAtoms = remember(eq.id, coeffs.toList()) {
        val map = linkedMapOf<String, Int>()
        eq.reactants.forEachIndexed { idx, sp ->
            val c = coeffs.getOrElse(idx) { 1 }
            sp.atoms.forEach { (el, cnt) -> map[el] = (map[el] ?: 0) + cnt * c }
        }
        map
    }
    val productAtoms = remember(eq.id, coeffs.toList()) {
        val map = linkedMapOf<String, Int>()
        eq.products.forEachIndexed { idx, sp ->
            val c = coeffs.getOrElse(eq.reactants.size + idx) { 1 }
            sp.atoms.forEach { (el, cnt) -> map[el] = (map[el] ?: 0) + cnt * c }
        }
        map
    }
    val allElements = remember(reactantAtoms, productAtoms) {
        (reactantAtoms.keys + productAtoms.keys).distinct()
    }
    val isBalanced = allElements.all { (reactantAtoms[it] ?: 0) == (productAtoms[it] ?: 0) }

    val equationString = remember(eq.id, coeffs.toList()) {
        val left = eq.reactants.mapIndexed { i, sp -> "${coeffs.getOrElse(i) { 1 }} ${sp.formula}" }.joinToString(" + ")
        val right = eq.products.mapIndexed { i, sp -> "${coeffs.getOrElse(eq.reactants.size + i) { 1 }} ${sp.formula}" }.joinToString(" + ")
        "$left → $right"
    }

    LaunchedEffect(grade, subBranch, eq.id, equationString, isBalanced) {
        onPromptChanged(
            "En Ciencia y Tecnología (${grade.fullLabel} · ${subBranch.label} · ${eq.topic}), ayúdame a balancear paso a paso la ecuación química: $equationString."
        )
    }

    val phase = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "chem_atom_flow")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
            label = "chem_phase"
        )
        anim
    }

    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WhiteboardChipSelector(
            items = ChemistrySubBranch.entries,
            selected = subBranch,
            labelOf = { it.label },
            onSelected = { subBranch = it }
        )

        WhiteboardCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(eq.topic, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(subBranch.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                FilledTonalButton(
                    onClick = {
                        haptics.tap()
                        var next = Random.nextInt(branchEquations.size)
                        if (branchEquations.size > 1 && next == equationIndex) {
                            next = (next + 1) % branchEquations.size
                        }
                        equationIndex = next
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Al azar", style = MaterialTheme.typography.labelMedium)
                }
            }

            FormulaBadge(
                text = equationString,
                containerColor = if (isBalanced) Color(0xFF10B981).copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            )

            // Dynamic Molecular Interaction Canvas
            Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                val w = size.width
                val h = size.height
                val midX = w * 0.5f

                // Reaction zone glow & arrow
                drawCircle(
                    color = (if (isBalanced) Color(0xFF10B981) else primary).copy(alpha = 0.14f + 0.08f * sin(phase * 2f * PI.toFloat())),
                    radius = 28.dp.toPx(),
                    center = Offset(midX, h * 0.5f)
                )
                drawLine(
                    color = if (isBalanced) Color(0xFF10B981) else primary,
                    start = Offset(midX - 18.dp.toPx(), h * 0.5f),
                    end = Offset(midX + 18.dp.toPx(), h * 0.5f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = if (isBalanced) Color(0xFF10B981) else primary,
                    start = Offset(midX + 10.dp.toPx(), h * 0.5f - 7.dp.toPx()),
                    end = Offset(midX + 18.dp.toPx(), h * 0.5f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = if (isBalanced) Color(0xFF10B981) else primary,
                    start = Offset(midX + 10.dp.toPx(), h * 0.5f + 7.dp.toPx()),
                    end = Offset(midX + 18.dp.toPx(), h * 0.5f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Draw Reactant molecules colliding toward center
                val leftWidth = w * 0.40f
                val reactantMolecules = eq.reactants.flatMapIndexed { spIdx, sp ->
                    val count = coeffs.getOrElse(spIdx) { 1 }.coerceAtMost(4)
                    List(count) { sp }
                }
                reactantMolecules.forEachIndexed { mIdx, sp ->
                    val rows = reactantMolecules.size.coerceAtLeast(1)
                    val baseY = h * ((mIdx + 1f) / (rows + 1f))
                    val drift = sin(phase * 2f * PI.toFloat() + mIdx * 0.9f) * 14.dp.toPx()
                    val cx = leftWidth * 0.52f + drift
                    drawMoleculeCluster(sp.atoms, Offset(cx, baseY), phase + mIdx * 0.3f, outline)
                }

                // Draw Product molecules emerging on the right
                val rightStart = w * 0.60f
                val rightWidth = w * 0.38f
                val productMolecules = eq.products.flatMapIndexed { spIdx, sp ->
                    val count = coeffs.getOrElse(eq.reactants.size + spIdx) { 1 }.coerceAtMost(4)
                    List(count) { sp }
                }
                productMolecules.forEachIndexed { mIdx, sp ->
                    val rows = productMolecules.size.coerceAtLeast(1)
                    val baseY = h * ((mIdx + 1f) / (rows + 1f))
                    val drift = cos(phase * 2f * PI.toFloat() + mIdx * 0.7f) * 12.dp.toPx()
                    val cx = rightStart + rightWidth * 0.48f + drift
                    drawMoleculeCluster(sp.atoms, Offset(cx, baseY), phase + mIdx * 0.4f, outline)
                }
            }

            // Element Legend + Balance Check
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allElements.forEach { el ->
                    val lCount = reactantAtoms[el] ?: 0
                    val rCount = productAtoms[el] ?: 0
                    val ok = lCount == rCount
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (ok) Color(0xFF10B981) else elementColor(el)).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, (if (ok) Color(0xFF10B981) else elementColor(el)).copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(el, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = elementColor(el))
                            Text("$lCount → $rCount ${if (ok) "✓" else "≠"}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Coefficient steppers
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (eq.reactants + eq.products).forEachIndexed { idx, sp ->
                    val sideTag = if (idx < eq.reactants.size) "Reactivo" else "Producto"
                    val currentVal = coeffs.getOrElse(idx) { 1 }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Column {
                                Text(sp.formula, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                Text(sideTag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.tap()
                                    if (currentVal > 1) coeffs[idx] = currentVal - 1
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(30.dp)
                            ) { Text("-") }
                            Text("$currentVal", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            OutlinedButton(
                                onClick = {
                                    haptics.tap()
                                    if (currentVal < 9) coeffs[idx] = currentVal + 1
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(30.dp)
                            ) { Text("+") }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isBalanced) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isBalanced) "¡Ecuación balanceada!" else "Ajusta los coeficientes",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isBalanced) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = {
                        haptics.confirm()
                        eq.reactants.forEachIndexed { idx, sp -> coeffs[idx] = sp.expectedCoeff }
                        eq.products.forEachIndexed { idx, sp -> coeffs[eq.reactants.size + idx] = sp.expectedCoeff }
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Resolver", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMoleculeCluster(
    atoms: Map<String, Int>,
    center: Offset,
    phase: Float,
    bondColor: Color
) {
    val expanded = mutableListOf<Color>()
    atoms.forEach { (el, cnt) ->
        repeat(cnt.coerceAtMost(6)) { expanded.add(elementColor(el)) }
    }
    if (expanded.isEmpty()) return
    val count = expanded.size
    val radiusOrb = if (count == 1) 0f else 11.dp.toPx()
    val atomOffsets = expanded.mapIndexed { idx, _ ->
        val angle = (idx.toFloat() / count) * 2f * PI.toFloat() + phase * 1.6f
        Offset(center.x + cos(angle) * radiusOrb, center.y + sin(angle) * radiusOrb)
    }
    for (i in 1 until atomOffsets.size) {
        drawLine(bondColor.copy(alpha = 0.65f), atomOffsets[0], atomOffsets[i], strokeWidth = 2.dp.toPx())
    }
    atomOffsets.forEachIndexed { idx, pos ->
        drawCircle(expanded[idx], radius = 7.dp.toPx(), center = pos)
        drawCircle(Color.White.copy(alpha = 0.35f), radius = 7.dp.toPx(), center = pos, style = Stroke(1.2.dp.toPx()))
    }
}
