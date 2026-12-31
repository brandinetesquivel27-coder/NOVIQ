package com.example.ui.components

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schema
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.PathParser
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object SvgSanitizer {
    const val MAX_SVG_LENGTH = 16_000
    private val FENCE_REGEX = Regex("```(?:svg|xml)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
    private val SVG_BLOCK_REGEX = Regex("<svg\\b[\\s\\S]*?</svg>", RegexOption.IGNORE_CASE)
    private val STRIP_COMMENTS_REGEX = Regex("<!--[\\s\\S]*?-->")
    private val STRIP_DECLARATION_REGEX = Regex("<\\?xml[\\s\\S]*?\\?>|<!DOCTYPE[\\s\\S]*?>", RegexOption.IGNORE_CASE)
    private val DANGEROUS_BLOCK_REGEX = Regex(
        "<\\s*(script|foreignObject|iframe|object|embed|style|animate|animateTransform|animateMotion|set)\\b[\\s\\S]*?<\\s*/\\s*\\1\\s*>",
        RegexOption.IGNORE_CASE
    )
    private val DANGEROUS_SELF_CLOSING_REGEX = Regex(
        "<\\s*(script|foreignObject|iframe|object|embed|image|style|animate|animateTransform|animateMotion|set|use)\\b[^>]*?/?>",
        RegexOption.IGNORE_CASE
    )
    private val EVENT_HANDLER_REGEX = Regex(
        "\\s+on[a-zA-Z]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)",
        RegexOption.IGNORE_CASE
    )
    private val EXTERNAL_HREF_REGEX = Regex(
        "\\s+(?:xlink:)?href\\s*=\\s*(?:\"(?!#)[^\"]*\"|'(?!#)[^']*')",
        RegexOption.IGNORE_CASE
    )
    private val UNSAFE_URL_SCHEME_REGEX = Regex(
        "(?:javascript:|vbscript:|data:|https?://(?!(?:www\\.)?w3\\.org/2000/svg\\b))",
        RegexOption.IGNORE_CASE
    )
    private val PRIMITIVE_TAG_REGEX = Regex(
        "<\\s*(?:rect|circle|ellipse|line|polyline|polygon|path|text)\\b",
        RegexOption.IGNORE_CASE
    )

    fun sanitize(raw: String): String? {
        if (raw.isBlank()) return null
        val unfenced = FENCE_REGEX.find(raw)?.groupValues?.getOrNull(1) ?: raw
        val extracted = SVG_BLOCK_REGEX.find(unfenced)?.value ?: return null
        if (extracted.length > MAX_SVG_LENGTH) return null

        var cleaned = extracted
            .replace(STRIP_DECLARATION_REGEX, "")
            .replace(STRIP_COMMENTS_REGEX, "")
            .replace(DANGEROUS_BLOCK_REGEX, "")
            .replace(DANGEROUS_SELF_CLOSING_REGEX, "")
            .replace(EVENT_HANDLER_REGEX, "")
            .replace(EXTERNAL_HREF_REGEX, "")
            .trim()

        if (!cleaned.startsWith("<svg", ignoreCase = true)) return null
        if (!cleaned.endsWith("</svg>", ignoreCase = true)) return null
        if (UNSAFE_URL_SCHEME_REGEX.containsMatchIn(cleaned)) {
            cleaned = cleaned.replace(UNSAFE_URL_SCHEME_REGEX, "")
        }
        if (!PRIMITIVE_TAG_REGEX.containsMatchIn(cleaned)) return null
        return cleaned.takeIf { it.length <= MAX_SVG_LENGTH }
    }
}

data class SvgViewBox(
    val minX: Float = 0f,
    val minY: Float = 0f,
    val width: Float = 400f,
    val height: Float = 280f
)

data class SvgStyle(
    val fill: Color? = Color(0xFF1E293B),
    val fillExplicitNone: Boolean = false,
    val fillGradientId: String? = null,
    val stroke: Color? = null,
    val strokeWidth: Float = 1.5f,
    val strokeDashArray: FloatArray? = null,
    val strokeLineCap: StrokeCap = StrokeCap.Round,
    val strokeLineJoin: StrokeJoin = StrokeJoin.Round,
    val opacity: Float = 1f,
    val fillOpacity: Float = 1f,
    val strokeOpacity: Float = 1f,
    val fontSize: Float = 13f,
    val fontBold: Boolean = false,
    val textAnchor: String = "start",
    val markerEndId: String? = null,
    val markerStartId: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SvgStyle) return false
        return fill == other.fill &&
            fillExplicitNone == other.fillExplicitNone &&
            fillGradientId == other.fillGradientId &&
            stroke == other.stroke &&
            strokeWidth == other.strokeWidth &&
            strokeDashArray.contentEquals(other.strokeDashArray) &&
            strokeLineCap == other.strokeLineCap &&
            strokeLineJoin == other.strokeLineJoin &&
            opacity == other.opacity &&
            fillOpacity == other.fillOpacity &&
            strokeOpacity == other.strokeOpacity &&
            fontSize == other.fontSize &&
            fontBold == other.fontBold &&
            textAnchor == other.textAnchor &&
            markerEndId == other.markerEndId &&
            markerStartId == other.markerStartId
    }

    override fun hashCode(): Int {
        var result = fill?.hashCode() ?: 0
        result = 31 * result + strokeWidth.hashCode()
        result = 31 * result + (strokeDashArray?.contentHashCode() ?: 0)
        return result
    }
}

sealed interface SvgNode {
    val style: SvgStyle
    val transform: Matrix?

    data class RectNode(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val rx: Float,
        val ry: Float,
        override val style: SvgStyle,
        override val transform: Matrix?
    ) : SvgNode

    data class CircleNode(
        val cx: Float,
        val cy: Float,
        val r: Float,
        override val style: SvgStyle,
        override val transform: Matrix?
    ) : SvgNode

    data class EllipseNode(
        val cx: Float,
        val cy: Float,
        val rx: Float,
        val ry: Float,
        override val style: SvgStyle,
        override val transform: Matrix?
    ) : SvgNode

    data class LineNode(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        override val style: SvgStyle,
        override val transform: Matrix?
    ) : SvgNode

    data class PolyNode(
        val points: List<Offset>,
        val closed: Boolean,
        override val style: SvgStyle,
        override val transform: Matrix?
    ) : SvgNode

    data class PathNode(
        val path: Path,
        override val style: SvgStyle,
        override val transform: Matrix?
    ) : SvgNode

    data class TextNode(
        val x: Float,
        val y: Float,
        val text: String,
        override val style: SvgStyle,
        override val transform: Matrix?
    ) : SvgNode
}

data class SvgGradientStop(val offset: Float, val color: Color)

data class SvgGradient(
    val id: String,
    val isRadial: Boolean,
    val x1: Float = 0f,
    val y1: Float = 0f,
    val x2: Float = 1f,
    val y2: Float = 0f,
    val stops: List<SvgGradientStop>
)

data class SvgMarker(
    val id: String,
    val refX: Float,
    val refY: Float,
    val markerWidth: Float,
    val markerHeight: Float,
    val fillColor: Color?
)

data class SvgDocument(
    val viewBox: SvgViewBox,
    val nodes: List<SvgNode>,
    val gradients: Map<String, SvgGradient>,
    val markers: Map<String, SvgMarker>
)

object SvgParser {
    private const val MAX_ELEMENTS = 260
    private const val MAX_DEPTH = 10

    private val ALLOWED_SHAPE_TAGS = setOf(
        "rect", "circle", "ellipse", "line", "polyline", "polygon", "path", "text"
    )
    private val URL_REF_REGEX = Regex("url\\(\\s*#([^)\\s]+)\\s*\\)", RegexOption.IGNORE_CASE)
    private val TRANSFORM_REGEX = Regex("([a-zA-Z]+)\\s*\\(([^)]*)\\)")
    private val NUMBER_REGEX = Regex("[-+]?(?:\\d+\\.\\d+|\\d+|\\.\\d+)(?:[eE][-+]?\\d+)?")
    private val RGB_REGEX = Regex("rgba?\\(([^)]+)\\)", RegexOption.IGNORE_CASE)

    private val NAMED_COLORS = mapOf(
        "white" to Color(0xFFFFFFFF),
        "black" to Color(0xFF0F172A),
        "slate" to Color(0xFF475569),
        "gray" to Color(0xFF64748B),
        "grey" to Color(0xFF64748B),
        "lightgray" to Color(0xFFE2E8F0),
        "lightgrey" to Color(0xFFE2E8F0),
        "silver" to Color(0xFFCBD5E1),
        "darkgray" to Color(0xFF334155),
        "darkgrey" to Color(0xFF334155),
        "red" to Color(0xFFEF4444),
        "crimson" to Color(0xFFDC2626),
        "coral" to Color(0xFFF97316),
        "orange" to Color(0xFFF59E0B),
        "amber" to Color(0xFFF59E0B),
        "yellow" to Color(0xFFEAB308),
        "gold" to Color(0xFFD97706),
        "green" to Color(0xFF10B981),
        "lime" to Color(0xFF84CC16),
        "emerald" to Color(0xFF059669),
        "teal" to Color(0xFF14B8A6),
        "cyan" to Color(0xFF06B6D4),
        "skyblue" to Color(0xFF38BDF8),
        "blue" to Color(0xFF2563EB),
        "royalblue" to Color(0xFF2563EB),
        "navy" to Color(0xFF1E3A8A),
        "indigo" to Color(0xFF4F46E5),
        "purple" to Color(0xFF7C3AED),
        "violet" to Color(0xFF8B5CF6),
        "pink" to Color(0xFFEC4899),
        "magenta" to Color(0xFFD946EF),
        "brown" to Color(0xFF92400E)
    )

    fun parse(rawSvg: String): SvgDocument? {
        val sanitized = SvgSanitizer.sanitize(rawSvg) ?: return null
        return runCatching { parseSanitized(sanitized) }.getOrNull()
    }

    private fun parseSanitized(xml: String): SvgDocument? {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
            isValidating = false
        }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var viewBox = SvgViewBox()
        val nodes = mutableListOf<SvgNode>()
        val gradients = mutableMapOf<String, SvgGradient>()
        val markers = mutableMapOf<String, SvgMarker>()

        val styleStack = ArrayDeque<SvgStyle>().apply { addLast(SvgStyle()) }
        val transformStack = ArrayDeque<Matrix?>().apply { addLast(null) }

        var inDefs = false
        var currentGradientId: String? = null
        var currentGradientRadial = false
        var gradCoords = floatArrayOf(0f, 0f, 1f, 0f)
        val gradStops = mutableListOf<SvgGradientStop>()

        var currentMarkerId: String? = null
        var markerRefX = 0f
        var markerRefY = 0f
        var markerW = 8f
        var markerH = 8f
        var markerFill: Color? = null

        var activeTextX = 0f
        var activeTextY = 0f
        var activeTextStyle: SvgStyle? = null
        var activeTextTransform: Matrix? = null
        var activeTextBuffer: StringBuilder? = null
        var depth = 0
        var elementsSeen = 0

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    depth++
                    if (depth > MAX_DEPTH || ++elementsSeen > MAX_ELEMENTS) {
                        eventType = parser.next()
                        continue
                    }
                    val tag = parser.name?.lowercase().orEmpty()
                    val attrs = readAttrs(parser)

                    when (tag) {
                        "svg" -> {
                            viewBox = parseViewBox(attrs)
                        }
                        "defs" -> {
                            inDefs = true
                        }
                        "lineargradient", "radialgradient" -> {
                            currentGradientId = attrs["id"]?.takeIf { it.isNotBlank() }
                            currentGradientRadial = tag == "radialgradient"
                            gradStops.clear()
                            gradCoords = floatArrayOf(
                                parseCoordFraction(attrs["x1"], 0f),
                                parseCoordFraction(attrs["y1"], 0f),
                                parseCoordFraction(attrs["x2"], 1f),
                                parseCoordFraction(attrs["y2"], 0f)
                            )
                        }
                        "stop" -> {
                            if (currentGradientId != null) {
                                val styleMap = parseInlineStyle(attrs["style"])
                                val offsetStr = attrs["offset"] ?: styleMap["offset"] ?: "0"
                                val offset = if (offsetStr.endsWith("%")) {
                                    (offsetStr.removeSuffix("%").toFloatOrNull() ?: 0f) / 100f
                                } else {
                                    offsetStr.toFloatOrNull() ?: 0f
                                }.coerceIn(0f, 1f)
                                val colorStr = attrs["stop-color"] ?: styleMap["stop-color"] ?: "#2563EB"
                                val opacity = (attrs["stop-opacity"] ?: styleMap["stop-opacity"])
                                    ?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
                                val baseColor = parseColor(colorStr) ?: Color(0xFF2563EB)
                                gradStops.add(SvgGradientStop(offset, baseColor.copy(alpha = baseColor.alpha * opacity)))
                            }
                        }
                        "marker" -> {
                            currentMarkerId = attrs["id"]?.takeIf { it.isNotBlank() }
                            markerRefX = parseFloat(attrs["refx"], 0f)
                            markerRefY = parseFloat(attrs["refy"], 0f)
                            markerW = parseFloat(attrs["markerwidth"], 8f).coerceIn(2f, 24f)
                            markerH = parseFloat(attrs["markerheight"], 8f).coerceIn(2f, 24f)
                            markerFill = parseColor(attrs["fill"])
                        }
                        "g" -> {
                            val mergedStyle = mergeStyle(styleStack.last(), attrs)
                            val mergedTransform = combineTransforms(transformStack.last(), parseTransform(attrs["transform"]))
                            styleStack.addLast(mergedStyle)
                            transformStack.addLast(mergedTransform)
                        }
                        in ALLOWED_SHAPE_TAGS -> {
                            val mergedStyle = mergeStyle(styleStack.last(), attrs)
                            val mergedTransform = combineTransforms(transformStack.last(), parseTransform(attrs["transform"]))
                            if (currentMarkerId != null && (tag == "path" || tag == "polygon" || tag == "polyline" || tag == "circle")) {
                                markerFill = markerFill ?: mergedStyle.fill ?: mergedStyle.stroke
                            } else if (!inDefs) {
                                when (tag) {
                                    "rect" -> {
                                        val w = parseFloat(attrs["width"], 0f)
                                        val h = parseFloat(attrs["height"], 0f)
                                        if (w > 0f && h > 0f) {
                                            val rx = parseFloat(attrs["rx"], parseFloat(attrs["ry"], 0f))
                                            val ry = parseFloat(attrs["ry"], rx)
                                            nodes.add(
                                                SvgNode.RectNode(
                                                    x = parseFloat(attrs["x"], 0f),
                                                    y = parseFloat(attrs["y"], 0f),
                                                    width = w,
                                                    height = h,
                                                    rx = rx.coerceAtLeast(0f),
                                                    ry = ry.coerceAtLeast(0f),
                                                    style = mergedStyle,
                                                    transform = mergedTransform
                                                )
                                            )
                                        }
                                    }
                                    "circle" -> {
                                        val r = parseFloat(attrs["r"], 0f)
                                        if (r > 0f) {
                                            nodes.add(
                                                SvgNode.CircleNode(
                                                    cx = parseFloat(attrs["cx"], 0f),
                                                    cy = parseFloat(attrs["cy"], 0f),
                                                    r = r,
                                                    style = mergedStyle,
                                                    transform = mergedTransform
                                                )
                                            )
                                        }
                                    }
                                    "ellipse" -> {
                                        val rx = parseFloat(attrs["rx"], 0f)
                                        val ry = parseFloat(attrs["ry"], 0f)
                                        if (rx > 0f && ry > 0f) {
                                            nodes.add(
                                                SvgNode.EllipseNode(
                                                    cx = parseFloat(attrs["cx"], 0f),
                                                    cy = parseFloat(attrs["cy"], 0f),
                                                    rx = rx,
                                                    ry = ry,
                                                    style = mergedStyle,
                                                    transform = mergedTransform
                                                )
                                            )
                                        }
                                    }
                                    "line" -> {
                                        nodes.add(
                                            SvgNode.LineNode(
                                                x1 = parseFloat(attrs["x1"], 0f),
                                                y1 = parseFloat(attrs["y1"], 0f),
                                                x2 = parseFloat(attrs["x2"], 0f),
                                                y2 = parseFloat(attrs["y2"], 0f),
                                                style = mergedStyle,
                                                transform = mergedTransform
                                            )
                                        )
                                    }
                                    "polyline", "polygon" -> {
                                        val pts = parsePoints(attrs["points"].orEmpty())
                                        if (pts.size >= 2) {
                                            nodes.add(
                                                SvgNode.PolyNode(
                                                    points = pts,
                                                    closed = tag == "polygon",
                                                    style = mergedStyle,
                                                    transform = mergedTransform
                                                )
                                            )
                                        }
                                    }
                                    "path" -> {
                                        val d = attrs["d"].orEmpty().trim()
                                        if (d.isNotBlank()) {
                                            val parsed = runCatching { PathParser.createPathFromPathData(d) }.getOrNull()
                                            if (parsed != null) {
                                                nodes.add(
                                                    SvgNode.PathNode(
                                                        path = parsed,
                                                        style = mergedStyle,
                                                        transform = mergedTransform
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    "text" -> {
                                        activeTextX = parseFloat(attrs["x"], 0f)
                                        activeTextY = parseFloat(attrs["y"], 0f)
                                        activeTextStyle = mergedStyle
                                        activeTextTransform = mergedTransform
                                        activeTextBuffer = StringBuilder()
                                    }
                                }
                            }
                        }
                        "tspan" -> {
                            val buf = activeTextBuffer
                            if (buf != null && buf.isNotEmpty() && !buf.endsWith(" ")) {
                                buf.append(' ')
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val buf = activeTextBuffer
                    if (buf != null) {
                        val txt = parser.text.orEmpty()
                        if (txt.isNotBlank()) {
                            buf.append(txt.replace(Regex("\\s+"), " "))
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name?.lowercase().orEmpty()
                    when (tag) {
                        "defs" -> inDefs = false
                        "lineargradient", "radialgradient" -> {
                            val id = currentGradientId
                            if (id != null && gradStops.size >= 2) {
                                gradients[id] = SvgGradient(
                                    id = id,
                                    isRadial = currentGradientRadial,
                                    x1 = gradCoords[0],
                                    y1 = gradCoords[1],
                                    x2 = gradCoords[2],
                                    y2 = gradCoords[3],
                                    stops = gradStops.sortedBy { it.offset }
                                )
                            }
                            currentGradientId = null
                            gradStops.clear()
                        }
                        "marker" -> {
                            val id = currentMarkerId
                            if (id != null) {
                                markers[id] = SvgMarker(
                                    id = id,
                                    refX = markerRefX,
                                    refY = markerRefY,
                                    markerWidth = markerW,
                                    markerHeight = markerH,
                                    fillColor = markerFill
                                )
                            }
                            currentMarkerId = null
                        }
                        "g" -> {
                            if (styleStack.size > 1) styleStack.removeLast()
                            if (transformStack.size > 1) transformStack.removeLast()
                        }
                        "text" -> {
                            val txt = activeTextBuffer?.toString()?.trim().orEmpty()
                            val st = activeTextStyle
                            if (txt.isNotBlank() && st != null && !inDefs) {
                                nodes.add(
                                    SvgNode.TextNode(
                                        x = activeTextX,
                                        y = activeTextY,
                                        text = txt.take(90),
                                        style = st,
                                        transform = activeTextTransform
                                    )
                                )
                            }
                            activeTextBuffer = null
                            activeTextStyle = null
                            activeTextTransform = null
                        }
                    }
                    depth = (depth - 1).coerceAtLeast(0)
                }
            }
            eventType = parser.next()
        }

        if (nodes.isEmpty()) return null
        val balancedNodes = resolveOverlappingTextLabels(nodes, viewBox)
        return SvgDocument(
            viewBox = viewBox,
            nodes = balancedNodes,
            gradients = gradients,
            markers = markers
        )
    }

    /**
     * Prevents overlapping SVG <text> labels (for example inside circles or tightly packed diagrams)
     * by estimating bounding boxes and nudging colliding labels vertically while keeping them inside
     * the viewBox safe bounds.
     */
    private fun resolveOverlappingTextLabels(
        nodes: List<SvgNode>,
        viewBox: SvgViewBox
    ): List<SvgNode> {
        data class TextBox(
            val nodeIndex: Int,
            var left: Float,
            var top: Float,
            var right: Float,
            var bottom: Float,
            var x: Float,
            var y: Float
        )

        val result = nodes.toMutableList()
        val placed = mutableListOf<TextBox>()
        val minY = viewBox.minY + 14f
        val maxY = viewBox.minY + viewBox.height - 8f
        val padX = 4f
        val padY = 3f

        for (i in result.indices) {
            val node = result[i] as? SvgNode.TextNode ?: continue
            if (node.transform != null) continue
            val fontSize = node.style.fontSize.coerceIn(8f, 36f)
            val estWidth = (node.text.length * fontSize * 0.54f).coerceAtLeast(fontSize * 0.8f)
            val estHeight = fontSize * 1.18f

            val baseLeft = when (node.style.textAnchor) {
                "middle" -> node.x - estWidth / 2f
                "end" -> node.x - estWidth
                else -> node.x
            }
            var box = TextBox(
                nodeIndex = i,
                left = baseLeft - padX,
                top = node.y - estHeight * 0.82f - padY,
                right = baseLeft + estWidth + padX,
                bottom = node.y + estHeight * 0.22f + padY,
                x = node.x,
                y = node.y
            )

            // Resolve collisions with previously placed text boxes (max 8 attempts per label)
            var adjusted = false
            for (attempt in 0 until 8) {
                val collider = placed.firstOrNull { other ->
                    box.left < other.right &&
                        box.right > other.left &&
                        box.top < other.bottom &&
                        box.bottom > other.top
                } ?: break

                val pushDown = (collider.bottom - box.top) + 2f
                val pushUp = (box.bottom - collider.top) + 2f
                val preferDown = (box.y + pushDown <= maxY) || (box.y - pushUp < minY)
                val deltaY = if (preferDown) pushDown else -pushUp
                box = box.copy(
                    top = box.top + deltaY,
                    bottom = box.bottom + deltaY,
                    y = (box.y + deltaY).coerceIn(minY, maxY)
                )
                adjusted = true
            }

            if (adjusted) {
                val finalY = box.y.coerceIn(minY, maxY)
                result[i] = node.copy(y = finalY)
                box = box.copy(
                    top = finalY - estHeight * 0.82f - padY,
                    bottom = finalY + estHeight * 0.22f + padY,
                    y = finalY
                )
            }
            placed.add(box)
        }
        return result
    }

    private fun readAttrs(parser: XmlPullParser): Map<String, String> {
        val count = parser.attributeCount
        if (count <= 0) return emptyMap()
        val map = LinkedHashMap<String, String>(count)
        for (i in 0 until count) {
            val name = parser.getAttributeName(i)?.lowercase() ?: continue
            val value = parser.getAttributeValue(i) ?: continue
            map[name] = value
        }
        return map
    }

    private fun parseViewBox(attrs: Map<String, String>): SvgViewBox {
        val vb = attrs["viewbox"]
        if (!vb.isNullOrBlank()) {
            val nums = NUMBER_REGEX.findAll(vb).mapNotNull { it.value.toFloatOrNull() }.toList()
            if (nums.size == 4 && nums[2] > 0f && nums[3] > 0f) {
                return SvgViewBox(nums[0], nums[1], nums[2], nums[3])
            }
        }
        val w = parseFloat(attrs["width"], 400f).coerceAtLeast(10f)
        val h = parseFloat(attrs["height"], 280f).coerceAtLeast(10f)
        return SvgViewBox(0f, 0f, w, h)
    }

    private fun parseInlineStyle(style: String?): Map<String, String> {
        if (style.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        style.split(';').forEach { decl ->
            val idx = decl.indexOf(':')
            if (idx > 0) {
                val key = decl.substring(0, idx).trim().lowercase()
                val value = decl.substring(idx + 1).trim()
                if (key.isNotBlank() && value.isNotBlank()) {
                    result[key] = value
                }
            }
        }
        return result
    }

    private fun mergeStyle(parent: SvgStyle, attrs: Map<String, String>): SvgStyle {
        val inline = parseInlineStyle(attrs["style"])
        fun prop(name: String): String? = inline[name] ?: attrs[name]

        var next = parent
        prop("fill")?.let { raw ->
            val lower = raw.trim().lowercase()
            when {
                lower == "none" || lower == "transparent" -> {
                    next = next.copy(fill = null, fillExplicitNone = true, fillGradientId = null)
                }
                lower.startsWith("url(") -> {
                    val id = URL_REF_REGEX.find(raw)?.groupValues?.getOrNull(1)
                    next = next.copy(fillGradientId = id, fillExplicitNone = false)
                }
                else -> {
                    val parsed = parseColor(raw)
                    if (parsed != null) {
                        next = next.copy(fill = parsed, fillExplicitNone = false, fillGradientId = null)
                    }
                }
            }
        }
        prop("stroke")?.let { raw ->
            val lower = raw.trim().lowercase()
            next = if (lower == "none" || lower == "transparent") {
                next.copy(stroke = null)
            } else {
                next.copy(stroke = parseColor(raw) ?: next.stroke)
            }
        }
        prop("stroke-width")?.let { raw ->
            next = next.copy(strokeWidth = parseFloat(raw, next.strokeWidth).coerceIn(0f, 32f))
        }
        prop("stroke-dasharray")?.let { raw ->
            val lower = raw.trim().lowercase()
            next = if (lower == "none") {
                next.copy(strokeDashArray = null)
            } else {
                val vals = NUMBER_REGEX.findAll(raw).mapNotNull { it.value.toFloatOrNull() }
                    .filter { it.isFinite() && it > 0f }.toList()
                val normalized = when {
                    vals.isEmpty() -> null
                    vals.size % 2 == 1 -> (vals + vals).toFloatArray()
                    else -> vals.toFloatArray()
                }
                next.copy(strokeDashArray = normalized)
            }
        }
        prop("stroke-linecap")?.let { raw ->
            next = next.copy(
                strokeLineCap = when (raw.trim().lowercase()) {
                    "square" -> StrokeCap.Square
                    "butt" -> StrokeCap.Butt
                    else -> StrokeCap.Round
                }
            )
        }
        prop("stroke-linejoin")?.let { raw ->
            next = next.copy(
                strokeLineJoin = when (raw.trim().lowercase()) {
                    "bevel" -> StrokeJoin.Bevel
                    "miter" -> StrokeJoin.Miter
                    else -> StrokeJoin.Round
                }
            )
        }
        prop("opacity")?.let { raw ->
            next = next.copy(opacity = (parent.opacity * parseFloat(raw, 1f).coerceIn(0f, 1f)))
        }
        prop("fill-opacity")?.let { raw ->
            next = next.copy(fillOpacity = parseFloat(raw, 1f).coerceIn(0f, 1f))
        }
        prop("stroke-opacity")?.let { raw ->
            next = next.copy(strokeOpacity = parseFloat(raw, 1f).coerceIn(0f, 1f))
        }
        prop("font-size")?.let { raw ->
            next = next.copy(fontSize = parseFloat(raw, next.fontSize).coerceIn(6f, 48f))
        }
        prop("font-weight")?.let { raw ->
            val lower = raw.trim().lowercase()
            val num = lower.toIntOrNull()
            next = next.copy(fontBold = lower == "bold" || lower == "bolder" || (num != null && num >= 600))
        }
        prop("text-anchor")?.let { raw ->
            next = next.copy(textAnchor = raw.trim().lowercase())
        }
        prop("marker-end")?.let { raw ->
            next = next.copy(markerEndId = URL_REF_REGEX.find(raw)?.groupValues?.getOrNull(1))
        }
        prop("marker-start")?.let { raw ->
            next = next.copy(markerStartId = URL_REF_REGEX.find(raw)?.groupValues?.getOrNull(1))
        }
        return next
    }

    private fun parseColor(raw: String?): Color? {
        if (raw.isNullOrBlank()) return null
        val s = raw.trim().lowercase()
        if (s == "none" || s == "transparent") return null
        NAMED_COLORS[s]?.let { return it }
        if (s.startsWith("#")) {
            val hex = s.removePrefix("#")
            return runCatching {
                when (hex.length) {
                    3 -> {
                        val r = "${hex[0]}${hex[0]}".toInt(16)
                        val g = "${hex[1]}${hex[1]}".toInt(16)
                        val b = "${hex[2]}${hex[2]}".toInt(16)
                        Color(r, g, b, 255)
                    }
                    6 -> Color(0xFF000000L or hex.toLong(16))
                    8 -> {
                        val r = hex.substring(0, 2).toInt(16)
                        val g = hex.substring(2, 4).toInt(16)
                        val b = hex.substring(4, 6).toInt(16)
                        val a = hex.substring(6, 8).toInt(16)
                        Color(r, g, b, a)
                    }
                    else -> null
                }
            }.getOrNull()
        }
        RGB_REGEX.find(s)?.let { match ->
            val parts = match.groupValues[1].split(',').map { it.trim() }
            if (parts.size >= 3) {
                val r = parts[0].toFloatOrNull()?.roundToInt()?.coerceIn(0, 255) ?: return null
                val g = parts[1].toFloatOrNull()?.roundToInt()?.coerceIn(0, 255) ?: return null
                val b = parts[2].toFloatOrNull()?.roundToInt()?.coerceIn(0, 255) ?: return null
                val a = if (parts.size >= 4) {
                    ((parts[3].toFloatOrNull() ?: 1f).coerceIn(0f, 1f) * 255f).roundToInt()
                } else 255
                return Color(r, g, b, a)
            }
        }
        return null
    }

    private fun parseFloat(raw: String?, defaultVal: Float): Float {
        if (raw.isNullOrBlank()) return defaultVal
        val cleaned = raw.trim().removeSuffix("px").removeSuffix("pt").removeSuffix("em").trim()
        return cleaned.toFloatOrNull() ?: NUMBER_REGEX.find(cleaned)?.value?.toFloatOrNull() ?: defaultVal
    }

    private fun parseCoordFraction(raw: String?, defaultVal: Float): Float {
        if (raw.isNullOrBlank()) return defaultVal
        val s = raw.trim()
        return if (s.endsWith("%")) {
            (s.removeSuffix("%").toFloatOrNull() ?: (defaultVal * 100f)) / 100f
        } else {
            s.toFloatOrNull() ?: defaultVal
        }
    }

    private fun parsePoints(raw: String): List<Offset> {
        val nums = NUMBER_REGEX.findAll(raw).mapNotNull { it.value.toFloatOrNull() }.toList()
        val result = ArrayList<Offset>(nums.size / 2)
        var i = 0
        while (i + 1 < nums.size) {
            result.add(Offset(nums[i], nums[i + 1]))
            i += 2
        }
        return result
    }

    private fun parseTransform(raw: String?): Matrix? {
        if (raw.isNullOrBlank()) return null
        val matrix = Matrix()
        var applied = false
        TRANSFORM_REGEX.findAll(raw).forEach { m ->
            val fn = m.groupValues[1].lowercase()
            val args = NUMBER_REGEX.findAll(m.groupValues[2]).mapNotNull { it.value.toFloatOrNull() }.toList()
            when (fn) {
                "translate" -> if (args.isNotEmpty()) {
                    matrix.preTranslate(args[0], args.getOrElse(1) { 0f })
                    applied = true
                }
                "scale" -> if (args.isNotEmpty()) {
                    val sx = args[0]
                    val sy = args.getOrElse(1) { sx }
                    matrix.preScale(sx, sy)
                    applied = true
                }
                "rotate" -> if (args.isNotEmpty()) {
                    val deg = args[0]
                    if (args.size >= 3) {
                        matrix.preRotate(deg, args[1], args[2])
                    } else {
                        matrix.preRotate(deg)
                    }
                    applied = true
                }
                "matrix" -> if (args.size == 6) {
                    val local = Matrix().apply {
                        setValues(
                            floatArrayOf(
                                args[0], args[2], args[4],
                                args[1], args[3], args[5],
                                0f, 0f, 1f
                            )
                        )
                    }
                    matrix.preConcat(local)
                    applied = true
                }
            }
        }
        return if (applied) matrix else null
    }

    private fun combineTransforms(parent: Matrix?, child: Matrix?): Matrix? {
        return when {
            parent == null && child == null -> null
            parent == null -> Matrix(child)
            child == null -> Matrix(parent)
            else -> Matrix(parent).apply { preConcat(child) }
        }
    }
}

private fun DrawScope.renderSvgDocument(
    doc: SvgDocument,
    revealProgress: Float = 1f,
    userZoom: Float = 1f,
    userPan: Offset = Offset.Zero
) {
    val vb = doc.viewBox
    if (vb.width <= 0f || vb.height <= 0f) return
    val baseScale = min(size.width / vb.width, size.height / vb.height)
    val offsetX = (size.width - vb.width * baseScale) / 2f
    val offsetY = (size.height - vb.height * baseScale) / 2f
    val centerX = size.width / 2f
    val centerY = size.height / 2f

    val totalNodes = doc.nodes.size.coerceAtLeast(1)
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isSubpixelText = true
    }

    withTransform({
        translate(left = centerX + userPan.x, top = centerY + userPan.y)
        scale(scaleX = userZoom, scaleY = userZoom, pivot = Offset.Zero)
        translate(left = -centerX, top = -centerY)
        translate(left = offsetX - vb.minX * baseScale, top = offsetY - vb.minY * baseScale)
        scale(scaleX = baseScale, scaleY = baseScale, pivot = Offset.Zero)
    }) {
        doc.nodes.forEachIndexed { index, node ->
            val startAt = (index.toFloat() / totalNodes) * 0.55f
            val localAlpha = if (revealProgress >= 0.999f) {
                1f
            } else {
                ((revealProgress - startAt) / 0.45f).coerceIn(0f, 1f)
            }
            if (localAlpha <= 0.01f) return@forEachIndexed

            val st = node.style
            val nodeOpacity = (st.opacity * localAlpha).coerceIn(0f, 1f)
            val fillColor = st.fill?.copy(alpha = (st.fill.alpha * st.fillOpacity * nodeOpacity).coerceIn(0f, 1f))
            val strokeColor = st.stroke?.copy(alpha = (st.stroke.alpha * st.strokeOpacity * nodeOpacity).coerceIn(0f, 1f))
            val strokeSpec = if (strokeColor != null && st.strokeWidth > 0f) {
                val safeDashEffect = st.strokeDashArray?.let { raw ->
                    val validEven = raw.size >= 2 && raw.size % 2 == 0 && raw.all { it.isFinite() && it > 0f }
                    val safeIntervals = if (validEven) {
                        raw
                    } else {
                        val clean = raw.filter { it.isFinite() && it > 0f }
                        if (clean.isEmpty()) null
                        else if (clean.size % 2 == 1) (clean + clean).toFloatArray()
                        else clean.toFloatArray()
                    }
                    safeIntervals?.takeIf { it.size >= 2 }?.let { PathEffect.dashPathEffect(it, 0f) }
                }
                Stroke(
                    width = st.strokeWidth,
                    cap = st.strokeLineCap,
                    join = st.strokeLineJoin,
                    pathEffect = safeDashEffect
                )
            } else null

            val drawBlock: DrawScope.() -> Unit = {
                when (node) {
                    is SvgNode.RectNode -> {
                        val topLeft = Offset(node.x, node.y)
                        val rectSize = Size(node.width, node.height)
                        val radius = CornerRadius(node.rx, node.ry)
                        val grad = st.fillGradientId?.let { doc.gradients[it] }
                        if (grad != null && !st.fillExplicitNone) {
                            val brush = buildGradientBrush(grad, topLeft, rectSize, st.fillOpacity * nodeOpacity)
                            drawRoundRect(brush = brush, topLeft = topLeft, size = rectSize, cornerRadius = radius)
                        } else if (fillColor != null && !st.fillExplicitNone) {
                            drawRoundRect(color = fillColor, topLeft = topLeft, size = rectSize, cornerRadius = radius)
                        }
                        if (strokeColor != null && strokeSpec != null) {
                            drawRoundRect(
                                color = strokeColor,
                                topLeft = topLeft,
                                size = rectSize,
                                cornerRadius = radius,
                                style = strokeSpec
                            )
                        }
                    }
                    is SvgNode.CircleNode -> {
                        val center = Offset(node.cx, node.cy)
                        val grad = st.fillGradientId?.let { doc.gradients[it] }
                        if (grad != null && !st.fillExplicitNone) {
                            val brush = buildGradientBrush(
                                grad,
                                Offset(node.cx - node.r, node.cy - node.r),
                                Size(node.r * 2f, node.r * 2f),
                                st.fillOpacity * nodeOpacity
                            )
                            drawCircle(brush = brush, radius = node.r, center = center)
                        } else if (fillColor != null && !st.fillExplicitNone) {
                            drawCircle(color = fillColor, radius = node.r, center = center)
                        }
                        if (strokeColor != null && strokeSpec != null) {
                            drawCircle(color = strokeColor, radius = node.r, center = center, style = strokeSpec)
                        }
                    }
                    is SvgNode.EllipseNode -> {
                        val topLeft = Offset(node.cx - node.rx, node.cy - node.ry)
                        val ovalSize = Size(node.rx * 2f, node.ry * 2f)
                        if (fillColor != null && !st.fillExplicitNone) {
                            drawOval(color = fillColor, topLeft = topLeft, size = ovalSize)
                        }
                        if (strokeColor != null && strokeSpec != null) {
                            drawOval(color = strokeColor, topLeft = topLeft, size = ovalSize, style = strokeSpec)
                        }
                    }
                    is SvgNode.LineNode -> {
                        if (strokeColor != null && st.strokeWidth > 0f) {
                            drawLine(
                                color = strokeColor,
                                start = Offset(node.x1, node.y1),
                                end = Offset(node.x2, node.y2),
                                strokeWidth = st.strokeWidth,
                                cap = st.strokeLineCap,
                                pathEffect = strokeSpec?.pathEffect
                            )
                            drawArrowMarkerIfPresent(
                                doc.markers, st.markerEndId,
                                from = Offset(node.x1, node.y1),
                                to = Offset(node.x2, node.y2),
                                fallbackColor = strokeColor,
                                fallbackWidth = st.strokeWidth
                            )
                            drawArrowMarkerIfPresent(
                                doc.markers, st.markerStartId,
                                from = Offset(node.x2, node.y2),
                                to = Offset(node.x1, node.y1),
                                fallbackColor = strokeColor,
                                fallbackWidth = st.strokeWidth
                            )
                        }
                    }
                    is SvgNode.PolyNode -> {
                        val androidPath = Path().apply {
                            moveTo(node.points.first().x, node.points.first().y)
                            for (i in 1 until node.points.size) {
                                lineTo(node.points[i].x, node.points[i].y)
                            }
                            if (node.closed) close()
                        }
                        val composePath = androidPath.asComposePath()
                        if (node.closed && fillColor != null && !st.fillExplicitNone) {
                            drawPath(path = composePath, color = fillColor)
                        }
                        if (strokeColor != null && strokeSpec != null) {
                            drawPath(path = composePath, color = strokeColor, style = strokeSpec)
                            if (!node.closed && node.points.size >= 2) {
                                drawArrowMarkerIfPresent(
                                    doc.markers, st.markerEndId,
                                    from = node.points[node.points.lastIndex - 1],
                                    to = node.points.last(),
                                    fallbackColor = strokeColor,
                                    fallbackWidth = st.strokeWidth
                                )
                                drawArrowMarkerIfPresent(
                                    doc.markers, st.markerStartId,
                                    from = node.points[1],
                                    to = node.points.first(),
                                    fallbackColor = strokeColor,
                                    fallbackWidth = st.strokeWidth
                                )
                            }
                        }
                    }
                    is SvgNode.PathNode -> {
                        val composePath = node.path.asComposePath()
                        if (fillColor != null && !st.fillExplicitNone) {
                            drawPath(path = composePath, color = fillColor)
                        }
                        if (strokeColor != null && strokeSpec != null) {
                            drawPath(path = composePath, color = strokeColor, style = strokeSpec)
                            if (st.markerEndId != null || st.markerStartId != null) {
                                val pm = PathMeasure(node.path, false)
                                val len = pm.length
                                if (len > 1f) {
                                    val pos = FloatArray(2)
                                    val tan = FloatArray(2)
                                    if (st.markerEndId != null && pm.getPosTan(len, pos, tan)) {
                                        drawArrowAtPoint(
                                            tip = Offset(pos[0], pos[1]),
                                            angleRad = atan2(tan[1], tan[0]),
                                            color = doc.markers[st.markerEndId]?.fillColor ?: strokeColor,
                                            size = max(7f, st.strokeWidth * 3.8f)
                                        )
                                    }
                                    if (st.markerStartId != null && pm.getPosTan(0f, pos, tan)) {
                                        drawArrowAtPoint(
                                            tip = Offset(pos[0], pos[1]),
                                            angleRad = atan2(-tan[1], -tan[0]),
                                            color = doc.markers[st.markerStartId]?.fillColor ?: strokeColor,
                                            size = max(7f, st.strokeWidth * 3.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is SvgNode.TextNode -> {
                        val tColor = fillColor ?: Color(0xFF0F172A).copy(alpha = nodeOpacity)
                        textPaint.color = tColor.toArgb()
                        textPaint.textSize = st.fontSize
                        textPaint.typeface = if (st.fontBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                        textPaint.textAlign = when (st.textAnchor) {
                            "middle" -> Paint.Align.CENTER
                            "end" -> Paint.Align.RIGHT
                            else -> Paint.Align.LEFT
                        }
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawText(node.text, node.x, node.y, textPaint)
                        }
                    }
                }
            }

            if (node.transform != null) {
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.save()
                    canvas.nativeCanvas.concat(node.transform)
                    drawBlock()
                    canvas.nativeCanvas.restore()
                }
            } else {
                drawBlock()
            }
        }
    }
}

private fun buildGradientBrush(
    gradient: SvgGradient,
    topLeft: Offset,
    size: Size,
    alphaMul: Float
): Brush {
    val stops = gradient.stops.map {
        it.offset to it.color.copy(alpha = (it.color.alpha * alphaMul).coerceIn(0f, 1f))
    }.toTypedArray()
    return if (gradient.isRadial) {
        Brush.radialGradient(
            colorStops = stops,
            center = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height * 0.5f),
            radius = max(size.width, size.height) * 0.55f
        )
    } else {
        Brush.linearGradient(
            colorStops = stops,
            start = Offset(topLeft.x + gradient.x1 * size.width, topLeft.y + gradient.y1 * size.height),
            end = Offset(topLeft.x + gradient.x2 * size.width, topLeft.y + gradient.y2 * size.height)
        )
    }
}

private fun DrawScope.drawArrowMarkerIfPresent(
    markers: Map<String, SvgMarker>,
    markerId: String?,
    from: Offset,
    to: Offset,
    fallbackColor: Color,
    fallbackWidth: Float
) {
    if (markerId == null) return
    val dx = to.x - from.x
    val dy = to.y - from.y
    if (hypot(dx.toDouble(), dy.toDouble()) < 0.5) return
    val marker = markers[markerId]
    val color = marker?.fillColor ?: fallbackColor
    val size = max(7f, fallbackWidth * 3.8f)
    drawArrowAtPoint(tip = to, angleRad = atan2(dy, dx), color = color, size = size)
}

private fun DrawScope.drawArrowAtPoint(
    tip: Offset,
    angleRad: Float,
    color: Color,
    size: Float
) {
    val wingAngle = (28.0 * PI / 180.0).toFloat()
    val p1 = Offset(
        tip.x - size * cos(angleRad - wingAngle),
        tip.y - size * sin(angleRad - wingAngle)
    )
    val p2 = Offset(
        tip.x - size * cos(angleRad + wingAngle),
        tip.y - size * sin(angleRad + wingAngle)
    )
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
fun SvgGeneratingBanner(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "svg_gen_transition")
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "svg_shimmer_x"
    )
    val drawPhase by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "svg_draw_phase"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("svg_generating_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = primaryColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Creando esquema vectorial SVG…",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Analizando si una referencia visual aporta claridad",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Animated drafting preview canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 20.dp.toPx()
                    var gx = step
                    while (gx < size.width) {
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(gx, 0f),
                            end = Offset(gx, size.height),
                            strokeWidth = 1f
                        )
                        gx += step
                    }
                    var gy = step
                    while (gy < size.height) {
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 1f
                        )
                        gy += step
                    }

                    val p = if (reduceMotion) 0.75f else drawPhase
                    val cy = size.height * 0.5f
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.35f),
                        radius = 16.dp.toPx() * p,
                        center = Offset(size.width * 0.22f, cy),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawLine(
                        color = secondaryColor.copy(alpha = 0.55f),
                        start = Offset(size.width * 0.34f, cy),
                        end = Offset(size.width * (0.34f + 0.24f * p), cy),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawRoundRect(
                        color = primaryColor.copy(alpha = 0.45f),
                        topLeft = Offset(size.width * 0.64f, cy - 12.dp.toPx()),
                        size = Size(54.dp.toPx() * p, 24.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )

                    if (!reduceMotion) {
                        val bandX = size.width * (shimmerX * 1.4f - 0.2f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.58f),
                                    Color.Transparent
                                ),
                                startX = bandX - 80.dp.toPx(),
                                endX = bandX + 80.dp.toPx()
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SvgDiagramCard(
    svgMarkup: String,
    caption: String,
    animateReveal: Boolean = false,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val doc = remember(svgMarkup) { SvgParser.parse(svgMarkup) } ?: return
    val aspectRatio = remember(doc.viewBox) {
        (doc.viewBox.width / doc.viewBox.height).coerceIn(1.05f, 2.0f)
    }
    var showZoomDialog by remember { mutableStateOf(false) }

    val reveal = remember(svgMarkup, animateReveal, reduceMotion) {
        Animatable(if (animateReveal && !reduceMotion) 0f else 1f)
    }
    LaunchedEffect(svgMarkup, animateReveal, reduceMotion) {
        if (animateReveal && !reduceMotion) {
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
    }

    val cardScale = 0.96f + 0.04f * reveal.value

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                alpha = 0.35f + 0.65f * reveal.value
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable { showZoomDialog = true }
            .testTag("svg_diagram_card")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio)
                    .heightIn(max = 280.dp)
                    .background(Color(0xFFF8FAFC))
                    .padding(6.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    renderSvgDocument(doc = doc, revealProgress = reveal.value)
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF0F172A).copy(alpha = 0.07f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Ampliar esquema SVG",
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFEFF6FF))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schema,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E3A8A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Toca para zoom",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF475569)
                )
            }
        }
    }

    SvgZoomDialog(
        visible = showZoomDialog,
        doc = doc,
        caption = caption,
        onDismiss = { showZoomDialog = false }
    )
}

@Composable
private fun SvgZoomDialog(
    visible: Boolean,
    doc: SvgDocument,
    caption: String,
    onDismiss: () -> Unit
) {
    var scale by remember(visible) { mutableFloatStateOf(1f) }
    var pan by remember(visible) { mutableStateOf(Offset.Zero) }

    NoviqAnimatedOverlayDialog(
        visible = visible,
        onDismissRequest = onDismiss
    ) { transitionState ->
        AnimatedVisibility(
            visibleState = transitionState,
            enter = fadeIn(tween(240, easing = ExpressiveMotion.EmphasizedDecelerate)) +
                scaleIn(initialScale = 0.92f, animationSpec = tween(250, easing = ExpressiveMotion.EmphasizedDecelerate)),
            exit = fadeOut(tween(180, easing = ExpressiveMotion.EmphasizedAccelerate)) +
                scaleOut(targetScale = 0.94f, animationSpec = tween(180, easing = ExpressiveMotion.EmphasizedAccelerate)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("svg_zoom_dialog")
            ) {
                // Zoomable & pannable true-vector canvas
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 82.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFFF8FAFC))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.25f) {
                                        scale = 1f
                                        pan = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, panChange, zoomChange, _ ->
                                val newScale = (scale * zoomChange).coerceIn(1f, 5f)
                                scale = newScale
                                pan = if (newScale <= 1.01f) {
                                    Offset.Zero
                                } else {
                                    val maxPanX = size.width * (newScale - 1f) * 0.55f
                                    val maxPanY = size.height * (newScale - 1f) * 0.55f
                                    Offset(
                                        x = (pan.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                        y = (pan.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                    )
                                }
                            }
                        }
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    ) {
                        renderSvgDocument(
                            doc = doc,
                            revealProgress = 1f,
                            userZoom = scale,
                            userPan = pan
                        )
                    }
                }

                // Top bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schema,
                            contentDescription = null,
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .background(Color.White.copy(alpha = 0.14f), CircleShape)
                            .testTag("svg_zoom_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar vista ampliada",
                            tint = Color.White
                        )
                    }
                }

                // Bottom zoom controls
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF0A1833).copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.34f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 22.dp)
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (scale - 0.5f).coerceAtLeast(1f)
                            scale = next
                            if (next <= 1.01f) pan = Offset.Zero
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("svg_zoom_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = "Alejar esquema",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "${(scale * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(
                        onClick = {
                            scale = (scale + 0.5f).coerceAtMost(5f)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("svg_zoom_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Acercar esquema",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            scale = 1f
                            pan = Offset.Zero
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("svg_zoom_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Restablecer zoom",
                            tint = Color(0xFF93C5FD)
                        )
                    }
                }
            }
        }
        }
    }
}
