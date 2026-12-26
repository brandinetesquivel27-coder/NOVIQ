package com.example.ui.components.whiteboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import com.example.core.haptics.LocalNoviqHaptics
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private enum class WhiteboardLabMode(val label: String) {
    PLOTTER("Graficador f(x)"),
    AREAS("Áreas"),
    VOLUMES("Volúmenes 3D"),
    ANGLES("Ángulos"),
    FREEHAND("Lienzo libre")
}

private data class FreehandStroke(
    val points: List<Offset>,
    val colorArgb: Long,
    val widthDp: Float
)

@Composable
fun WhiteboardInteractiveLabCard(
    accentColor: Color,
    reduceMotion: Boolean,
    onSendExpressionToChat: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current
    val glassEnabled = LocalLiquidGlassConfig.current.enabled
    val isDark = LocalIsDarkTheme.current
    val canvasBg = when {
        glassEnabled && isDark -> Color(0xFF0A1630).copy(alpha = 0.42f)
        glassEnabled -> Color.White.copy(alpha = 0.68f)
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    }
    val canvasBorder = when {
        glassEnabled && isDark -> Color.White.copy(alpha = 0.18f)
        glassEnabled -> Color.White.copy(alpha = 0.86f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    var mode by remember { mutableStateOf(WhiteboardLabMode.PLOTTER) }

    // Plotter state
    var exprInput by remember { mutableStateOf("0.5x^2 - 2") }
    var inspectX by remember { mutableFloatStateOf(1.4f) }
    val presets = remember {
        listOf(
            "0.5x^2 - 2",
            "x^3 - 3x",
            "sin(x) + 1.2",
            "e^(-0.3x^2)",
            "2x - 6 = 0"
        )
    }

    // Areas state
    var areaShapeIdx by remember { mutableIntStateOf(0) } // 0: Rect, 1: Tri, 2: Circ, 3: Trap
    var areaParamA by remember { mutableFloatStateOf(8f) }
    var areaParamB by remember { mutableFloatStateOf(5f) }
    var areaParamC by remember { mutableFloatStateOf(4f) }

    // Volumes 3D state
    var volShapeIdx by remember { mutableIntStateOf(0) } // 0: Esfera, 1: Cilindro, 2: Cono, 3: Cubo, 4: Piramide
    var volRadius by remember { mutableFloatStateOf(4f) }
    var volHeight by remember { mutableFloatStateOf(7f) }

    // Angles state
    var labAngleDeg by remember { mutableFloatStateOf(53f) }

    // Freehand sketch state
    val completedStrokes = remember { mutableStateListOf<FreehandStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val inkOptions = remember {
        listOf(0xFF38BDF8L, 0xFFEF4444L, 0xFF10B981L, 0xFFF59E0BL, 0xFFE2E8F0L)
    }
    var selectedInkIndex by remember { mutableIntStateOf(0) }
    var strokeThickness by remember { mutableFloatStateOf(4.2f) }

    WhiteboardCard(modifier = modifier.testTag("whiteboard_interactive_lab_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Laboratorio interactivo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = when (mode) {
                    WhiteboardLabMode.PLOTTER -> "Toca la gráfica"
                    WhiteboardLabMode.AREAS -> "Áreas y perímetros"
                    WhiteboardLabMode.VOLUMES -> "Sólidos 3D"
                    WhiteboardLabMode.ANGLES -> "Transportador vivo"
                    WhiteboardLabMode.FREEHAND -> "Dibuja libremente"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        WhiteboardChipSelector(
            items = WhiteboardLabMode.entries,
            selected = mode,
            labelOf = { it.label },
            onSelected = { mode = it },
            tagOf = { "whiteboard_lab_mode_${it.name.lowercase()}" }
        )

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                }
            },
            label = "whiteboard_lab_content"
        ) { activeMode ->
            when (activeMode) {
                WhiteboardLabMode.PLOTTER -> {
                    val analysisResult = remember(exprInput, inspectX) {
                        WhiteboardExpressionEngine.analyzeOrSolve(exprInput, inspectX.toDouble())
                    }
                    val analysis = analysisResult.getOrNull()
                    val errorMsg = analysisResult.exceptionOrNull()?.message

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhiteboardChipSelector(
                            items = presets,
                            selected = exprInput,
                            labelOf = { it },
                            onSelected = { exprInput = it }
                        )

                        OutlinedTextField(
                            value = exprInput,
                            onValueChange = { exprInput = it },
                            label = { Text("Función f(x) o ecuación (=)") },
                            placeholder = { Text("Ej: 0.5x^2 - 2  ó  2x - 6 = 0") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Functions, contentDescription = null)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {}),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("whiteboard_fx_input")
                        )

                        if (errorMsg != null) {
                            FormulaBadge(
                                text = errorMsg,
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        } else if (analysis != null) {
                            val summaryText = buildString {
                                append("x₀ = ${String.format(Locale.US, "%.2f", inspectX)}")
                                analysis.valueAtSample?.let { append("  |  f(x₀) = ${WhiteboardExpressionEngine.formatValue(it)}") }
                                analysis.derivativeAtSample?.let { append("  |  f'(x₀) = ${WhiteboardExpressionEngine.formatValue(it)}") }
                                analysis.integral0ToSample?.let { append("  |  ∫₀ˣ⁰ = ${WhiteboardExpressionEngine.formatValue(it)}") }
                            }
                            FormulaBadge(
                                text = summaryText,
                                containerColor = accentColor.copy(alpha = 0.14f)
                            )
                            if (analysis.equationSummary != null) {
                                FormulaBadge(
                                    text = "Solución: ${analysis.equationSummary}",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                )
                            } else if (analysis.equationRoots.isNotEmpty()) {
                                val rootsTxt = analysis.equationRoots.joinToString(", ") {
                                    WhiteboardExpressionEngine.formatValue(it)
                                }
                                FormulaBadge(
                                    text = "Raíces reales: x = $rootsTxt",
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                                )
                            }
                        }

                        val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        val xMin = -4.5f
                        val xMax = 4.5f

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = canvasBg,
                            border = BorderStroke(1.dp, canvasBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(215.dp)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(exprInput) {
                                        detectTapGestures { pos ->
                                            val mapped = xMin + (pos.x / size.width.coerceAtLeast(1)) * (xMax - xMin)
                                            inspectX = mapped.coerceIn(-4.2f, 4.2f)
                                        }
                                    }
                                    .pointerInput(exprInput) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val mapped = xMin + (change.position.x / size.width.coerceAtLeast(1)) * (xMax - xMin)
                                            inspectX = mapped.coerceIn(-4.2f, 4.2f)
                                        }
                                    }
                                    .testTag("whiteboard_fx_canvas")
                            ) {
                                val w = size.width
                                val h = size.height
                                val yMin = -4.5f
                                val yMax = 4.5f

                                fun toPx(x: Float, y: Float): Offset {
                                    val px = ((x - xMin) / (xMax - xMin)) * w
                                    val py = h - ((y - yMin) / (yMax - yMin)) * h
                                    return Offset(px, py)
                                }

                                // Coordinate grid
                                for (g in -4..4) {
                                    val gx = toPx(g.toFloat(), 0f).x
                                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                                    val gy = toPx(0f, g.toFloat()).y
                                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                                }

                                val origin = toPx(0f, 0f)
                                drawLine(axisColor, Offset(0f, origin.y), Offset(w, origin.y), 1.8.dp.toPx())
                                drawLine(axisColor, Offset(origin.x, 0f), Offset(origin.x, h), 1.8.dp.toPx())

                                if (analysis != null) {
                                    val expr = analysis.cleanExpression

                                    // Shaded integral [0, inspectX]
                                    if (!analysis.isEquation && abs(inspectX) > 0.05f) {
                                        val startX = minOf(0f, inspectX)
                                        val endX = maxOf(0f, inspectX)
                                        val areaPath = Path().apply {
                                            val p0 = toPx(startX, 0f)
                                            moveTo(p0.x, origin.y)
                                            for (i in 0..48) {
                                                val sx = startX + (endX - startX) * (i / 48f)
                                                val sy = WhiteboardExpressionEngine.evaluateAt(expr, sx.toDouble())?.toFloat()
                                                if (sy != null && abs(sy) < 25f) {
                                                    val pt = toPx(sx, sy.coerceIn(yMin - 2f, yMax + 2f))
                                                    lineTo(pt.x, pt.y)
                                                }
                                            }
                                            val pEnd = toPx(endX, 0f)
                                            lineTo(pEnd.x, origin.y)
                                            close()
                                        }
                                        drawPath(areaPath, accentColor.copy(alpha = 0.20f), style = Fill)
                                    }

                                    // Function curve
                                    val path = Path()
                                    var drawingSegment = false
                                    val samples = 130
                                    for (i in 0..samples) {
                                        val sx = xMin + (xMax - xMin) * (i / samples.toFloat())
                                        val sy = WhiteboardExpressionEngine.evaluateAt(expr, sx.toDouble())?.toFloat()
                                        if (sy != null && abs(sy) <= 18f) {
                                            val pt = toPx(sx, sy)
                                            if (!drawingSegment) {
                                                path.moveTo(pt.x, pt.y)
                                                drawingSegment = true
                                            } else {
                                                path.lineTo(pt.x, pt.y)
                                            }
                                        } else {
                                            drawingSegment = false
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = accentColor,
                                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )

                                    // Real roots markers on X-axis
                                    analysis.equationRoots.forEach { r ->
                                        if (r in xMin.toDouble()..xMax.toDouble()) {
                                            val rPt = toPx(r.toFloat(), 0f)
                                            drawCircle(Color(0xFF10B981), 6.dp.toPx(), rPt)
                                        }
                                    }

                                    // Inspection crosshair + tangent line
                                    val fy = analysis.valueAtSample?.toFloat()
                                    val df = analysis.derivativeAtSample?.toFloat()
                                    if (fy != null && abs(fy) <= 14f) {
                                        val samplePt = toPx(inspectX, fy)
                                        drawLine(
                                            color = Color(0xFFEF4444).copy(alpha = 0.42f),
                                            start = Offset(samplePt.x, 0f),
                                            end = Offset(samplePt.x, h),
                                            strokeWidth = 1.4.dp.toPx()
                                        )
                                        if (df != null && abs(df) <= 20f) {
                                            val tLeft = inspectX - 1.2f
                                            val tRight = inspectX + 1.2f
                                            val yLeft = fy + df * (tLeft - inspectX)
                                            val yRight = fy + df * (tRight - inspectX)
                                            drawLine(
                                                color = Color(0xFFEF4444),
                                                start = toPx(tLeft, yLeft),
                                                end = toPx(tRight, yRight),
                                                strokeWidth = 2.4.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        drawCircle(Color.White, 6.dp.toPx(), samplePt)
                                        drawCircle(Color(0xFFEF4444), 4.2.dp.toPx(), samplePt)
                                    }
                                }
                            }
                        }

                        if (onSendExpressionToChat != null && analysis != null) {
                            Button(
                                onClick = {
                                    haptics.confirm()
                                    val prompt = if (analysis.isEquation) {
                                        "En la Pizarra de Matemática grafiqué la ecuación «$exprInput» (${analysis.equationSummary ?: ""}). Explícame el procedimiento paso a paso."
                                    } else {
                                        "Analicé en Pizarra la función f(x) = ${analysis.cleanExpression} en x₀=${String.format(Locale.US, "%.2f", inspectX)}. Explícame su derivada f'(x₀) e integral."
                                    }
                                    onSendExpressionToChat(prompt)
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("whiteboard_send_fx_to_chat")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Explicar gráfica en el chat", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                WhiteboardLabMode.AREAS -> {
                    val shapeLabels = listOf("Rectángulo", "Triángulo", "Círculo", "Trapecio")
                    val a = areaParamA
                    val b = areaParamB
                    val h = areaParamC
                    val (areaVal, perimVal, formulaText) = when (areaShapeIdx) {
                        0 -> Triple(a * b, 2f * (a + b), "A = b·h = ${String.format(Locale.US, "%.1f", a * b)} u² | P = ${String.format(Locale.US, "%.1f", 2f * (a + b))} u")
                        1 -> {
                            val hyp = sqrt(a * a + b * b)
                            Triple(0.5f * a * b, a + b + hyp, "A = (b·h)/2 = ${String.format(Locale.US, "%.1f", 0.5f * a * b)} u² | P = ${String.format(Locale.US, "%.1f", a + b + hyp)} u")
                        }
                        2 -> {
                            val ar = (PI * a * a).toFloat()
                            val pe = (2.0 * PI * a).toFloat()
                            Triple(ar, pe, "A = π·r² = ${String.format(Locale.US, "%.2f", ar)} u² | L = 2πr = ${String.format(Locale.US, "%.2f", pe)} u")
                        }
                        else -> {
                            val ar = ((a + b) * h) / 2f
                            val leg = sqrt(((a - b) * 0.5f) * ((a - b) * 0.5f) + h * h)
                            val pe = a + b + 2f * leg
                            Triple(ar, pe, "A = (B+b)·h/2 = ${String.format(Locale.US, "%.1f", ar)} u² | P ≈ ${String.format(Locale.US, "%.1f", pe)} u")
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhiteboardChipSelector(
                            items = listOf(0, 1, 2, 3),
                            selected = areaShapeIdx,
                            labelOf = { shapeLabels[it] },
                            onSelected = { areaShapeIdx = it },
                            tagOf = { "whiteboard_area_shape_$it" }
                        )
                        FormulaBadge(formulaText, containerColor = accentColor.copy(alpha = 0.14f))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = canvasBg,
                            border = BorderStroke(1.dp, canvasBorder),
                            modifier = Modifier.fillMaxWidth().height(190.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width; val hh = size.height
                                val cx = w * 0.5f; val cy = hh * 0.5f
                                when (areaShapeIdx) {
                                    0 -> {
                                        val rw = (a / 12f) * (w * 0.68f)
                                        val rh = (b / 10f) * (hh * 0.68f)
                                        drawRect(accentColor.copy(alpha = 0.24f), Offset(cx - rw / 2f, cy - rh / 2f), Size(rw, rh))
                                        drawRect(accentColor, Offset(cx - rw / 2f, cy - rh / 2f), Size(rw, rh), style = Stroke(3.dp.toPx()))
                                    }
                                    1 -> {
                                        val bw = (a / 12f) * (w * 0.68f)
                                        val bh = (b / 10f) * (hh * 0.68f)
                                        val p1 = Offset(cx - bw / 2f, cy + bh / 2f)
                                        val p2 = Offset(cx + bw / 2f, cy + bh / 2f)
                                        val p3 = Offset(cx - bw / 2f, cy - bh / 2f)
                                        val path = Path().apply { moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close() }
                                        drawPath(path, accentColor.copy(alpha = 0.24f), style = Fill)
                                        drawPath(path, accentColor, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
                                    }
                                    2 -> {
                                        val rPx = ((a / 12f) * minOf(w, hh) * 0.42f).coerceAtLeast(18.dp.toPx())
                                        drawCircle(accentColor.copy(alpha = 0.22f), rPx, Offset(cx, cy))
                                        drawCircle(accentColor, rPx, Offset(cx, cy), style = Stroke(3.dp.toPx()))
                                        drawLine(Color(0xFFEF4444), Offset(cx, cy), Offset(cx + rPx, cy), 2.4.dp.toPx(), StrokeCap.Round)
                                    }
                                    else -> {
                                        val bigW = (maxOf(a, b) / 12f) * (w * 0.72f)
                                        val smallW = (minOf(a, b) / 12f) * (w * 0.56f)
                                        val th = (h / 10f) * (hh * 0.64f)
                                        val path = Path().apply {
                                            moveTo(cx - smallW / 2f, cy - th / 2f)
                                            lineTo(cx + smallW / 2f, cy - th / 2f)
                                            lineTo(cx + bigW / 2f, cy + th / 2f)
                                            lineTo(cx - bigW / 2f, cy + th / 2f)
                                            close()
                                        }
                                        drawPath(path, accentColor.copy(alpha = 0.22f), style = Fill)
                                        drawPath(path, accentColor, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
                                    }
                                }
                            }
                        }
                        WhiteboardSlider(if (areaShapeIdx == 2) "Radio (r)" else "Base mayor / b", "${String.format(Locale.US, "%.1f", a)} u", a, 2f..12f) { areaParamA = it }
                        if (areaShapeIdx != 2) {
                            WhiteboardSlider(if (areaShapeIdx == 3) "Base menor (b)" else "Altura (h)", "${String.format(Locale.US, "%.1f", b)} u", b, 2f..10f) { areaParamB = it }
                        }
                        if (areaShapeIdx == 3) {
                            WhiteboardSlider("Altura (h)", "${String.format(Locale.US, "%.1f", h)} u", h, 2f..10f) { areaParamC = it }
                        }
                        if (onSendExpressionToChat != null) {
                            Button(
                                onClick = {
                                    haptics.confirm()
                                    onSendExpressionToChat("Explícame paso a paso el cálculo de área y perímetro de un ${shapeLabels[areaShapeIdx]}: $formulaText (A=${String.format(Locale.US, "%.2f", areaVal)}, P=${String.format(Locale.US, "%.2f", perimVal)}).")
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Explicar figura en el chat", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                WhiteboardLabMode.VOLUMES -> {
                    val solidLabels = listOf("Esfera", "Cilindro", "Cono", "Cubo", "Pirámide")
                    val r = volRadius
                    val hh = volHeight
                    val summary = when (volShapeIdx) {
                        0 -> "V = (4/3)πr³ = ${String.format(Locale.US, "%.1f", (4.0 / 3.0) * PI * r * r * r)} u³ | A = 4πr² = ${String.format(Locale.US, "%.1f", 4.0 * PI * r * r)} u²"
                        1 -> "V = πr²h = ${String.format(Locale.US, "%.1f", PI * r * r * hh)} u³ | A_total = ${String.format(Locale.US, "%.1f", 2.0 * PI * r * (r + hh))} u²"
                        2 -> "V = (1/3)πr²h = ${String.format(Locale.US, "%.1f", (1.0 / 3.0) * PI * r * r * hh)} u³ | g = ${String.format(Locale.US, "%.2f", sqrt(r * r + hh * hh))} u"
                        3 -> "V = L³ = ${String.format(Locale.US, "%.1f", r * r * r)} u³ | A_total = 6L² = ${String.format(Locale.US, "%.1f", 6f * r * r)} u²"
                        else -> "V = (1/3)L²h = ${String.format(Locale.US, "%.1f", (r * r * hh) / 3f)} u³"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhiteboardChipSelector(
                            items = listOf(0, 1, 2, 3, 4),
                            selected = volShapeIdx,
                            labelOf = { solidLabels[it] },
                            onSelected = { volShapeIdx = it },
                            tagOf = { "whiteboard_vol_solid_$it" }
                        )
                        FormulaBadge(summary, containerColor = accentColor.copy(alpha = 0.14f))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = canvasBg,
                            border = BorderStroke(1.dp, canvasBorder),
                            modifier = Modifier.fillMaxWidth().height(195.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width; val ch = size.height
                                val cx = w * 0.5f; val cy = ch * 0.52f
                                val rPx = ((r / 8f) * minOf(w, ch) * 0.34f).coerceAtLeast(22.dp.toPx())
                                val hPx = ((hh / 12f) * (ch * 0.62f)).coerceAtLeast(28.dp.toPx())
                                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                when (volShapeIdx) {
                                    0 -> {
                                        drawCircle(accentColor.copy(alpha = 0.22f), rPx, Offset(cx, cy))
                                        drawCircle(accentColor, rPx, Offset(cx, cy), style = Stroke(2.6.dp.toPx()))
                                        drawOval(accentColor.copy(alpha = 0.65f), Offset(cx - rPx, cy - rPx * 0.28f), Size(rPx * 2f, rPx * 0.56f), style = Stroke(1.8.dp.toPx(), pathEffect = dash))
                                        drawLine(Color(0xFFEF4444), Offset(cx, cy), Offset(cx + rPx, cy), 2.4.dp.toPx(), StrokeCap.Round)
                                    }
                                    1 -> {
                                        val topY = cy - hPx / 2f
                                        drawOval(accentColor.copy(alpha = 0.24f), Offset(cx - rPx, topY - 11.dp.toPx()), Size(rPx * 2f, 22.dp.toPx()))
                                        drawOval(accentColor, Offset(cx - rPx, topY - 11.dp.toPx()), Size(rPx * 2f, 22.dp.toPx()), style = Stroke(2.4.dp.toPx()))
                                        drawOval(accentColor, Offset(cx - rPx, topY + hPx - 11.dp.toPx()), Size(rPx * 2f, 22.dp.toPx()), style = Stroke(2.4.dp.toPx()))
                                        drawLine(accentColor, Offset(cx - rPx, topY), Offset(cx - rPx, topY + hPx), 2.4.dp.toPx())
                                        drawLine(accentColor, Offset(cx + rPx, topY), Offset(cx + rPx, topY + hPx), 2.4.dp.toPx())
                                    }
                                    2 -> {
                                        val baseY = cy + hPx * 0.42f
                                        val apex = Offset(cx, baseY - hPx)
                                        drawOval(accentColor.copy(alpha = 0.20f), Offset(cx - rPx, baseY - 11.dp.toPx()), Size(rPx * 2f, 22.dp.toPx()))
                                        drawOval(accentColor, Offset(cx - rPx, baseY - 11.dp.toPx()), Size(rPx * 2f, 22.dp.toPx()), style = Stroke(2.2.dp.toPx()))
                                        drawLine(accentColor, apex, Offset(cx - rPx, baseY), 2.6.dp.toPx())
                                        drawLine(accentColor, apex, Offset(cx + rPx, baseY), 2.6.dp.toPx())
                                        drawLine(Color(0xFFEF4444), apex, Offset(cx, baseY), 1.8.dp.toPx(), pathEffect = dash)
                                    }
                                    3 -> {
                                        val s = rPx * 1.45f
                                        val dx = s * 0.34f; val dy = s * 0.26f
                                        val fl = Offset(cx - s * 0.62f, cy - s * 0.30f)
                                        drawRect(accentColor.copy(alpha = 0.20f), fl, Size(s, s))
                                        drawRect(accentColor, fl, Size(s, s), style = Stroke(2.4.dp.toPx()))
                                        drawRect(accentColor.copy(alpha = 0.72f), Offset(fl.x + dx, fl.y - dy), Size(s, s), style = Stroke(1.8.dp.toPx(), pathEffect = dash))
                                        listOf(Offset(0f, 0f), Offset(s, 0f), Offset(0f, s), Offset(s, s)).forEach { o ->
                                            drawLine(accentColor, fl + o, Offset(fl.x + o.x + dx, fl.y + o.y - dy), 1.8.dp.toPx())
                                        }
                                    }
                                    else -> {
                                        val baseY = cy + hPx * 0.42f
                                        val apex = Offset(cx, baseY - hPx)
                                        val fl = Offset(cx - rPx, baseY + 12.dp.toPx())
                                        val fr = Offset(cx + rPx * 0.72f, baseY + 12.dp.toPx())
                                        val br = Offset(cx + rPx * 1.12f, baseY - 12.dp.toPx())
                                        val bl = Offset(cx - rPx * 0.56f, baseY - 12.dp.toPx())
                                        val baseP = Path().apply { moveTo(fl.x, fl.y); lineTo(fr.x, fr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close() }
                                        drawPath(baseP, accentColor.copy(alpha = 0.22f), style = Fill)
                                        drawPath(baseP, accentColor, style = Stroke(2.2.dp.toPx()))
                                        listOf(fl, fr, br, bl).forEach { drawLine(accentColor, apex, it, 2.2.dp.toPx()) }
                                        drawLine(Color(0xFFEF4444), apex, Offset(cx, baseY), 1.8.dp.toPx(), pathEffect = dash)
                                    }
                                }
                            }
                        }
                        WhiteboardSlider(if (volShapeIdx == 3 || volShapeIdx == 4) "Arista / Base L" else "Radio (r)", "${String.format(Locale.US, "%.1f", r)} u", r, 1.5f..8f) { volRadius = it }
                        if (volShapeIdx != 0 && volShapeIdx != 3) {
                            WhiteboardSlider("Altura (h)", "${String.format(Locale.US, "%.1f", hh)} u", hh, 2f..12f) { volHeight = it }
                        }
                        if (onSendExpressionToChat != null) {
                            Button(
                                onClick = {
                                    haptics.confirm()
                                    onSendExpressionToChat("Explícame paso a paso el volumen y área del sólido ${solidLabels[volShapeIdx]}: $summary.")
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Explicar sólido en el chat", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                WhiteboardLabMode.ANGLES -> {
                    val notableAngles = listOf(30f, 37f, 45f, 53f, 60f, 90f, 120f, 180f)
                    val rad = labAngleDeg * PI.toFloat() / 180f
                    val kind = when {
                        labAngleDeg < 90f -> "Agudo"
                        abs(labAngleDeg - 90f) < 0.5f -> "Recto"
                        labAngleDeg < 180f -> "Obtuso"
                        else -> "Llano"
                    }
                    val tanTxt = if (abs(cos(rad)) < 0.02f) "∞" else String.format(Locale.US, "%.2f", tan(rad))
                    val summary = "θ = ${labAngleDeg.roundToInt()}° ($kind) · ${String.format(Locale.US, "%.2f", rad)} rad | sen=${String.format(Locale.US, "%.2f", sin(rad))} | cos=${String.format(Locale.US, "%.2f", cos(rad))} | tan=$tanTxt"
                    val axisBaseColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhiteboardChipSelector(
                            items = notableAngles,
                            selected = notableAngles.firstOrNull { abs(it - labAngleDeg) < 1f } ?: -1f,
                            labelOf = { "${it.roundToInt()}°" },
                            onSelected = { labAngleDeg = it }
                        )
                        FormulaBadge(summary, containerColor = accentColor.copy(alpha = 0.14f))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = canvasBg,
                            border = BorderStroke(1.dp, canvasBorder),
                            modifier = Modifier.fillMaxWidth().height(190.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width; val hh = size.height
                                val origin = Offset(w * 0.5f, hh * 0.80f)
                                val r = minOf(w * 0.40f, hh * 0.68f)
                                drawArc(
                                    color = accentColor.copy(alpha = 0.18f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(origin.x - r, origin.y - r),
                                    size = Size(r * 2f, r * 2f)
                                )
                                drawArc(
                                    color = Color(0xFF10B981).copy(alpha = 0.28f),
                                    startAngle = 0f,
                                    sweepAngle = -labAngleDeg,
                                    useCenter = true,
                                    topLeft = Offset(origin.x - r * 0.46f, origin.y - r * 0.46f),
                                    size = Size(r * 0.92f, r * 0.92f)
                                )
                                drawLine(axisBaseColor, Offset(origin.x - r, origin.y), Offset(origin.x + r, origin.y), 2.2.dp.toPx(), StrokeCap.Round)
                                val tip = Offset(origin.x + cos(rad) * r, origin.y - sin(rad) * r)
                                drawLine(accentColor, origin, tip, 3.4.dp.toPx(), StrokeCap.Round)
                                drawCircle(Color(0xFFEF4444), 6.dp.toPx(), tip)
                                drawCircle(accentColor, 5.dp.toPx(), origin)
                            }
                        }
                        WhiteboardSlider("Ángulo θ", "${labAngleDeg.roundToInt()}°", labAngleDeg, 0f..180f) { labAngleDeg = it }
                    }
                }

                WhiteboardLabMode.FREEHAND -> {
                    val activeColorArgb = inkOptions[selectedInkIndex]
                    val gridLine = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                inkOptions.forEachIndexed { idx, argb ->
                                    val selected = idx == selectedInkIndex
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.tap()
                                                selectedInkIndex = idx
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 26.dp else 20.dp)
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.tap()
                                        if (completedStrokes.isNotEmpty()) {
                                            completedStrokes.removeAt(completedStrokes.lastIndex)
                                        }
                                    },
                                    enabled = completedStrokes.isNotEmpty(),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("whiteboard_canvas_undo")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Deshacer trazo", modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.tap()
                                        completedStrokes.clear()
                                        activePoints = emptyList()
                                    },
                                    enabled = completedStrokes.isNotEmpty(),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("whiteboard_canvas_clear")
                                ) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Limpiar lienzo", modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = canvasBg,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(230.dp)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(selectedInkIndex, strokeThickness) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                down.consume()
                                                activePoints = listOf(down.position)
                                                var currentId = down.id
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == currentId }
                                                        ?: event.changes.firstOrNull()
                                                    if (change == null || !change.pressed) {
                                                        if (activePoints.size > 1) {
                                                            completedStrokes.add(
                                                                FreehandStroke(
                                                                    points = activePoints,
                                                                    colorArgb = activeColorArgb,
                                                                    widthDp = strokeThickness
                                                                )
                                                            )
                                                        }
                                                        activePoints = emptyList()
                                                        break
                                                    }
                                                    change.consume()
                                                    activePoints = activePoints + change.position
                                                    currentId = change.id
                                                }
                                            }
                                        }
                                        .testTag("whiteboard_freehand_canvas")
                                ) {
                                    // Subtle grid paper
                                    val cell = 24.dp.toPx()
                                    var gx = cell
                                    while (gx < size.width) {
                                        drawLine(gridLine, Offset(gx, 0f), Offset(gx, size.height), 1.dp.toPx())
                                        gx += cell
                                    }
                                    var gy = cell
                                    while (gy < size.height) {
                                        drawLine(gridLine, Offset(0f, gy), Offset(size.width, gy), 1.dp.toPx())
                                        gy += cell
                                    }

                                    fun drawStroke(pts: List<Offset>, color: Color, widthDp: Float) {
                                        if (pts.size < 2) return
                                        val path = Path().apply {
                                            moveTo(pts.first().x, pts.first().y)
                                            for (i in 1 until pts.size) {
                                                lineTo(pts[i].x, pts[i].y)
                                            }
                                        }
                                        drawPath(
                                            path = path,
                                            color = color,
                                            style = Stroke(
                                                width = widthDp.dp.toPx(),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }

                                    completedStrokes.forEach { st ->
                                        drawStroke(st.points, Color(st.colorArgb), st.widthDp)
                                    }
                                    drawStroke(activePoints, Color(activeColorArgb), strokeThickness)
                                }

                                if (completedStrokes.isEmpty() && activePoints.isEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Brush,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Traza fórmulas, triángulos o diagramas aquí",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.SansSerif,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                            }
                        }

                        WhiteboardSlider(
                            label = "Grosor del trazo",
                            valueText = "${String.format(Locale.US, "%.1f", strokeThickness)} dp",
                            value = strokeThickness,
                            range = 2f..10f
                        ) { strokeThickness = it }
                    }
                }
            }
        }
    }
}
