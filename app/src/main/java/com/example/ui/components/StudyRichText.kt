package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig

private sealed interface RichBlock {
    data class Heading(val level: Int, val text: String) : RichBlock
    data class Paragraph(val text: String) : RichBlock
    data class BulletItem(val text: String) : RichBlock
    data class OrderedItem(val number: String, val text: String) : RichBlock
    data class BlockQuote(val lines: List<String>) : RichBlock
    data class MathBlock(val formula: String) : RichBlock
    data class CodeBlock(val language: String, val code: String) : RichBlock
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : RichBlock
    data object Divider : RichBlock
}

/**
 * Rich Markdown + Math/Physics/Chemistry renderer for Noviq tutor messages & saved notes.
 * Supports headings, bold/italic, clickable source URLs and interactive concept terms,
 * lists, tables, callout quotes, code blocks, display math cards ($$...$$), and inline math.
 */
@Composable
fun StudyRichText(
    markdown: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onConceptClicked: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val blocks = remember(markdown) { parseRichBlocks(markdown) }
    val codeBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val mathBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
    val mathBorder = accentColor.copy(alpha = 0.28f)
    val quoteBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)

    val handleLink: (String, String) -> Unit = remember(uriHandler, onConceptClicked) {
        { label, target ->
            val trimmed = target.trim()
            if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                runCatching { uriHandler.openUri(trimmed) }
            } else {
                val cleanTerm = trimmed.removePrefix("noviq://concepto/").removePrefix("noviq://").ifBlank { label }
                onConceptClicked(cleanTerm)
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        blocks.forEachIndexed { blockIndex, block ->
            LyricRevealBlock(
                key = "${blockIndex}_${block.hashCode()}",
                delayMillis = (blockIndex * 55).coerceAtMost(480),
                durationMillis = 420,
                risePx = 12f
            ) {
            when (block) {
                is RichBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        3 -> MaterialTheme.typography.titleSmall
                        else -> MaterialTheme.typography.labelLarge
                    }
                    val color = if (block.level <= 2) accentColor else textColor
                    Text(
                        text = formatInlineRichText(
                            raw = block.text,
                            baseFontSize = style.fontSize,
                            accentColor = accentColor,
                            codeBackground = codeBg,
                            onLinkClick = handleLink
                        ),
                        style = style.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        modifier = Modifier.padding(top = if (block.level <= 2) 4.dp else 2.dp)
                    )
                }

                is RichBlock.Paragraph -> {
                    val bodyStyle = MaterialTheme.typography.bodyMedium
                    Text(
                        text = formatInlineRichText(
                            raw = block.text,
                            baseFontSize = bodyStyle.fontSize,
                            accentColor = accentColor,
                            codeBackground = codeBg,
                            onLinkClick = handleLink
                        ),
                        style = bodyStyle,
                        color = textColor,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is RichBlock.BulletItem -> {
                    val bodyStyle = MaterialTheme.typography.bodyMedium
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = bodyStyle.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        Text(
                            text = formatInlineRichText(
                                raw = block.text,
                                baseFontSize = bodyStyle.fontSize,
                                accentColor = accentColor,
                                codeBackground = codeBg,
                                onLinkClick = handleLink
                            ),
                            style = bodyStyle,
                            color = textColor,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is RichBlock.OrderedItem -> {
                    val bodyStyle = MaterialTheme.typography.bodyMedium
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = accentColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = block.number,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = formatInlineRichText(
                                raw = block.text,
                                baseFontSize = bodyStyle.fontSize,
                                accentColor = accentColor,
                                codeBackground = codeBg,
                                onLinkClick = handleLink
                            ),
                            style = bodyStyle,
                            color = textColor,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is RichBlock.BlockQuote -> {
                    val bodyStyle = MaterialTheme.typography.bodyMedium
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = quoteBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(accentColor)
                            )
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                block.lines.forEach { line ->
                                    Text(
                                        text = formatInlineRichText(
                                            raw = line,
                                            baseFontSize = bodyStyle.fontSize,
                                            accentColor = accentColor,
                                            codeBackground = codeBg,
                                            onLinkClick = handleLink
                                        ),
                                        style = bodyStyle,
                                        color = textColor,
                                        textAlign = TextAlign.Justify,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                is RichBlock.MathBlock -> {
                    val glassConfig = LocalLiquidGlassConfig.current
                    val isDark = LocalIsDarkTheme.current
                    val resolvedMathBg = if (glassConfig.enabled) {
                        if (isDark) Color(0xFF0F1D3A).copy(alpha = 0.50f) else Color.White.copy(alpha = 0.72f)
                    } else {
                        mathBg
                    }
                    val resolvedMathBorder = if (glassConfig.enabled) {
                        accentColor.copy(alpha = if (isDark) 0.45f else 0.38f)
                    } else {
                        mathBorder
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = resolvedMathBg,
                        border = BorderStroke(1.dp, resolvedMathBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accentColor.copy(alpha = 0.16f)
                                ) {
                                    val formulaBadge = when {
                                        block.formula.contains("\\ce{") || block.formula.contains("->") || block.formula.contains("→") || block.formula.contains("⇌") -> "Química"
                                        block.formula.contains("sin", ignoreCase = true) || block.formula.contains("sen", ignoreCase = true) ||
                                            block.formula.contains("cos", ignoreCase = true) || block.formula.contains("tan", ignoreCase = true) ||
                                            block.formula.contains("cateto", ignoreCase = true) || block.formula.contains("hipotenusa", ignoreCase = true) ||
                                            block.formula.contains("pitagoras", ignoreCase = true) || block.formula.contains("pitágoras", ignoreCase = true) -> "Trigonometría"
                                        block.formula.contains("m/s") || block.formula.contains("v_0") || block.formula.contains("kg") ||
                                            block.formula.contains("J") || block.formula.contains("N") || block.formula.contains("F =") ||
                                            block.formula.contains("v =") || block.formula.contains("a =") || block.formula.contains("E_") -> "Física"
                                        else -> "Fórmula"
                                    }
                                    Text(
                                        text = formulaBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                block.formula
                                    .split(Regex("""\\\\|\r?\n"""))
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                    .forEach { formulaLine ->
                                        MathFormulaLineView(
                                            formulaLine = formulaLine,
                                            textColor = textColor,
                                            accentColor = accentColor
                                        )
                                    }
                            }
                        }
                    }
                }

                is RichBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = codeBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (block.language.isNotBlank()) {
                                Text(
                                    text = block.language.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = textColor,
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                }

                is RichBlock.TableBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (block.headers.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    block.headers.forEach { h ->
                                        Text(
                                            text = formatInlineRichText(h, 13.sp, accentColor, codeBg, handleLink),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor,
                                            modifier = Modifier.width(120.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                            block.rows.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    row.forEach { cell ->
                                        Text(
                                            text = formatInlineRichText(cell, 13.sp, accentColor, codeBg, handleLink),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textColor,
                                            modifier = Modifier.width(120.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                RichBlock.Divider -> {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
            }
        }
    }
}

private fun parseRichBlocks(markdown: String): List<RichBlock> {
    val lines = markdown.replace("\r\n", "\n").lines()
    val blocks = mutableListOf<RichBlock>()
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            blocks.add(RichBlock.Paragraph(paragraphBuffer.joinToString("\n")))
            paragraphBuffer.clear()
        }
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.isEmpty()) {
            flushParagraph()
            i++
            continue
        }

        // Fenced code block ```
        if (trimmed.startsWith("```")) {
            flushParagraph()
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            blocks.add(RichBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        // Multi-line or single-line Display Math $$ ... $$ or \[ ... \]
        if (trimmed.startsWith("$$") || trimmed.startsWith("\\[")) {
            flushParagraph()
            val closeDelim = if (trimmed.startsWith("$$")) "$$" else "\\]"
            val openDelim = if (trimmed.startsWith("$$")) "$$" else "\\["
            val firstContent = trimmed.removePrefix(openDelim).trim()
            if (firstContent.endsWith(closeDelim) && firstContent.length > closeDelim.length) {
                blocks.add(RichBlock.MathBlock(firstContent.removeSuffix(closeDelim).trim()))
                i++
                continue
            }
            val mathLines = mutableListOf<String>()
            if (firstContent.isNotEmpty()) mathLines.add(firstContent)
            i++
            while (i < lines.size) {
                val cur = lines[i].trim()
                if (cur.endsWith(closeDelim)) {
                    val before = cur.removeSuffix(closeDelim).trim()
                    if (before.isNotEmpty()) mathLines.add(before)
                    i++
                    break
                } else {
                    mathLines.add(cur)
                }
                i++
            }
            blocks.add(RichBlock.MathBlock(mathLines.joinToString("\n")))
            continue
        }

        // Horizontal divider
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushParagraph()
            blocks.add(RichBlock.Divider)
            i++
            continue
        }

        // Markdown Heading (# .. ####)
        val headingMatch = Regex("^(#{1,4})\\s+(.+)$").find(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            val level = headingMatch.groupValues[1].length
            blocks.add(RichBlock.Heading(level, headingMatch.groupValues[2].trim()))
            i++
            continue
        }

        // Blockquote >
        if (trimmed.startsWith(">")) {
            flushParagraph()
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            blocks.add(RichBlock.BlockQuote(quoteLines))
            continue
        }

        // Markdown Table | a | b |
        if (trimmed.startsWith("|") && trimmed.endsWith("|") && i + 1 < lines.size &&
            lines[i + 1].trim().let { it.startsWith("|") && it.contains("---") }
        ) {
            flushParagraph()
            val headers = splitTableCells(trimmed)
            i += 2 // Skip header + separator
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().startsWith("|")) {
                rows.add(splitTableCells(lines[i].trim()))
                i++
            }
            blocks.add(RichBlock.TableBlock(headers, rows))
            continue
        }

        // Ordered list item (1. / 2) )
        val orderedMatch = Regex("^(\\d+)[.)]\\s+(.+)$").find(trimmed)
        if (orderedMatch != null) {
            flushParagraph()
            blocks.add(RichBlock.OrderedItem(orderedMatch.groupValues[1], orderedMatch.groupValues[2]))
            i++
            continue
        }

        // Unordered list item (- / * / •)
        val bulletMatch = Regex("^[-*•]\\s+(.+)$").find(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            blocks.add(RichBlock.BulletItem(bulletMatch.groupValues[1]))
            i++
            continue
        }

        paragraphBuffer.add(line)
        i++
    }

    flushParagraph()
    return blocks
}

private fun splitTableCells(row: String): List<String> =
    row.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

private fun formatInlineRichText(
    raw: String,
    baseFontSize: TextUnit,
    accentColor: Color,
    codeBackground: Color,
    onLinkClick: (String, String) -> Unit = { _, _ -> }
): AnnotatedString = buildAnnotatedString {
    var idx = 0
    val len = raw.length
    val scriptSize = (baseFontSize.value * 0.72f).sp

    while (idx < len) {
        // Markdown links: [label](url or noviq://concepto/...)
        if (raw[idx] == '[') {
            val closeBracket = raw.indexOf(']', idx + 1)
            if (closeBracket > idx + 1 && closeBracket + 1 < len && raw[closeBracket + 1] == '(') {
                val closeParen = raw.indexOf(')', closeBracket + 2)
                if (closeParen > closeBracket + 2) {
                    val label = raw.substring(idx + 1, closeBracket)
                    val target = raw.substring(closeBracket + 2, closeParen).trim()
                    val linkStyle = TextLinkStyles(
                        style = SpanStyle(
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = target,
                            styles = linkStyle
                        ) {
                            onLinkClick(label, target)
                        }
                    ) {
                        append(label)
                    }
                    idx = closeParen + 1
                    continue
                }
            }
        }

        // Bare URL: https://... or http://...
        if ((raw.startsWith("https://", idx) || raw.startsWith("http://", idx)) &&
            (idx == 0 || raw[idx - 1].isWhitespace() || raw[idx - 1] == '(' || raw[idx - 1] == ':')
        ) {
            var end = idx
            while (end < len && !raw[end].isWhitespace() && raw[end] != ')' && raw[end] != ']') {
                end++
            }
            val url = raw.substring(idx, end).trimEnd('.', ',', ';')
            if (url.length > 10) {
                val linkStyle = TextLinkStyles(
                    style = SpanStyle(
                        color = accentColor,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline
                    )
                )
                withLink(
                    LinkAnnotation.Clickable(
                        tag = url,
                        styles = linkStyle
                    ) {
                        onLinkClick(url, url)
                    }
                ) {
                    append(url)
                }
                idx += url.length
                continue
            }
        }

        // Inline Math: $...$ or \(...\)
        if (raw[idx] == '$' && idx + 1 < len && raw[idx + 1] != ' ') {
            val end = raw.indexOf('$', idx + 1)
            if (end > idx + 1) {
                val mathContent = raw.substring(idx + 1, end)
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        color = accentColor
                    )
                ) {
                    append(formatMathExpression(mathContent, baseFontSize, accentColor))
                }
                idx = end + 1
                continue
            }
        }
        if (raw.startsWith("\\(", idx)) {
            val end = raw.indexOf("\\)", idx + 2)
            if (end > idx + 2) {
                val mathContent = raw.substring(idx + 2, end)
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        color = accentColor
                    )
                ) {
                    append(formatMathExpression(mathContent, baseFontSize, accentColor))
                }
                idx = end + 2
                continue
            }
        }

        // Inline code: `...`
        if (raw[idx] == '`') {
            val end = raw.indexOf('`', idx + 1)
            if (end > idx + 1) {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBackground,
                        fontSize = (baseFontSize.value * 0.90f).sp
                    )
                ) {
                    append(" ${raw.substring(idx + 1, end)} ")
                }
                idx = end + 1
                continue
            }
        }

        // Bold + Italic: ***...***
        if (raw.startsWith("***", idx)) {
            val end = raw.indexOf("***", idx + 3)
            if (end > idx + 3) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                    append(formatInlineRichText(raw.substring(idx + 3, end), baseFontSize, accentColor, codeBackground, onLinkClick))
                }
                idx = end + 3
                continue
            }
        }

        // Bold: **...**
        if (raw.startsWith("**", idx)) {
            val end = raw.indexOf("**", idx + 2)
            if (end > idx + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(formatInlineRichText(raw.substring(idx + 2, end), baseFontSize, accentColor, codeBackground, onLinkClick))
                }
                idx = end + 2
                continue
            }
        }

        // Italic: *...*
        if (raw[idx] == '*' && idx + 1 < len && raw[idx + 1] != ' ' && raw[idx + 1] != '*') {
            val end = raw.indexOf('*', idx + 1)
            if (end > idx + 1) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(formatInlineRichText(raw.substring(idx + 1, end), baseFontSize, accentColor, codeBackground, onLinkClick))
                }
                idx = end + 1
                continue
            }
        }

        // Superscript outside math: ^{...} or ^2 / ^3 / ^n or degree ^o / ^\circ
        if (raw[idx] == '^' && idx > 0 && !raw[idx - 1].isWhitespace() && idx + 1 < len) {
            if (raw[idx + 1] == '{') {
                val close = raw.indexOf('}', idx + 2)
                if (close > idx + 2) {
                    val content = raw.substring(idx + 2, close)
                    if (content == "o" || content == "\\circ" || content == "\\degree") {
                        append("°")
                    } else {
                        withStyle(
                            SpanStyle(
                                baselineShift = BaselineShift.Superscript,
                                fontSize = scriptSize
                            )
                        ) {
                            append(replaceLatexTokens(content))
                        }
                    }
                    idx = close + 1
                    continue
                }
            } else if (raw[idx + 1] == 'o' && (idx + 2 >= len || !raw[idx + 2].isLetter())) {
                append("°")
                idx += 2
                continue
            } else if (raw.startsWith("^\\circ", idx)) {
                append("°")
                idx += 6
                continue
            } else if (raw[idx + 1].isLetterOrDigit() || raw[idx + 1] == '+' || raw[idx + 1] == '-') {
                var end = idx + 1
                while (end < len && (raw[end].isDigit() || raw[end] == '+' || raw[end] == '-' || (end == idx + 1 && raw[end].isLetter()))) {
                    end++
                }
                withStyle(
                    SpanStyle(
                        baselineShift = BaselineShift.Superscript,
                        fontSize = scriptSize
                    )
                ) {
                    append(raw.substring(idx + 1, end))
                }
                idx = end
                continue
            }
        }

        // Common Greek or math symbols outside of math mode (e.g. \theta, \alpha, \pi)
        if (raw[idx] == '\\' && idx + 1 < len && raw[idx + 1].isLetter()) {
            val potentialToken = raw.substring(idx).takeWhile { it == '\\' || it.isLetter() }
            val quickSymbol = when (potentialToken) {
                "\\theta", "\\vartheta" -> "θ"
                "\\alpha" -> "α"
                "\\beta" -> "β"
                "\\gamma" -> "γ"
                "\\delta" -> "δ"
                "\\Delta" -> "Δ"
                "\\pi" -> "π"
                "\\sigma" -> "σ"
                "\\omega" -> "ω"
                "\\Omega" -> "Ω"
                "\\lambda" -> "λ"
                "\\mu" -> "μ"
                "\\times" -> "×"
                "\\cdot" -> "·"
                "\\pm" -> "±"
                "\\approx" -> "≈"
                "\\ne", "\\neq" -> "≠"
                "\\le", "\\leq" -> "≤"
                "\\ge", "\\geq" -> "≥"
                "\\degree", "\\circ" -> "°"
                else -> null
            }
            if (quickSymbol != null) {
                append(quickSymbol)
                idx += potentialToken.length
                continue
            }
        }

        // Subscript outside math: _{...} or H_2O / v_0 / E_c
        if (raw[idx] == '_' && idx > 0 && raw[idx - 1].isLetterOrDigit() && idx + 1 < len) {
            if (raw[idx + 1] == '{') {
                val close = raw.indexOf('}', idx + 2)
                if (close > idx + 2) {
                    withStyle(
                        SpanStyle(
                            baselineShift = BaselineShift.Subscript,
                            fontSize = scriptSize
                        )
                    ) {
                        append(replaceLatexTokens(raw.substring(idx + 2, close)))
                    }
                    idx = close + 1
                    continue
                }
            } else if (raw[idx + 1].isLetterOrDigit()) {
                var end = idx + 1
                while (end < len && raw[end].isDigit()) {
                    end++
                }
                if (end == idx + 1 && raw[end].isLetter()) {
                    end++
                }
                withStyle(
                    SpanStyle(
                        baselineShift = BaselineShift.Subscript,
                        fontSize = scriptSize
                    )
                ) {
                    append(raw.substring(idx + 1, end))
                }
                idx = end
                continue
            }
        }

        // Chemistry / Physics arrows
        if (raw.startsWith("<->", idx)) {
            append("⇌")
            idx += 3
            continue
        }
        if (raw.startsWith("->", idx)) {
            append("→")
            idx += 2
            continue
        }

        append(raw[idx])
        idx++
    }
}

private fun formatMathExpression(
    expr: String,
    baseFontSize: TextUnit,
    accentColor: Color
): AnnotatedString = buildAnnotatedString {
    val clean = replaceLatexTokens(expr)
    val scriptSize = (baseFontSize.value * 0.72f).sp
    var i = 0
    while (i < clean.length) {
        when (val ch = clean[i]) {
            '^' -> {
                if (i + 1 < clean.length) {
                    if (clean[i + 1] == '{') {
                        val close = clean.indexOf('}', i + 2)
                        if (close > i + 2) {
                            withStyle(
                                SpanStyle(
                                    baselineShift = BaselineShift.Superscript,
                                    fontSize = scriptSize,
                                    color = accentColor
                                )
                            ) {
                                append(clean.substring(i + 2, close))
                            }
                            i = close + 1
                            continue
                        }
                    } else {
                        var end = i + 1
                        while (end < clean.length && (clean[end].isDigit() || clean[end] == '+' || clean[end] == '-' || (end == i + 1 && clean[end].isLetter()))) {
                            end++
                        }
                        if (end > i + 1) {
                            withStyle(
                                SpanStyle(
                                    baselineShift = BaselineShift.Superscript,
                                    fontSize = scriptSize,
                                    color = accentColor
                                )
                            ) {
                                append(clean.substring(i + 1, end))
                            }
                            i = end
                            continue
                        }
                    }
                }
                append(ch)
                i++
            }

            '_' -> {
                if (i + 1 < clean.length) {
                    if (clean[i + 1] == '{') {
                        val close = clean.indexOf('}', i + 2)
                        if (close > i + 2) {
                            withStyle(
                                SpanStyle(
                                    baselineShift = BaselineShift.Subscript,
                                    fontSize = scriptSize
                                )
                            ) {
                                append(clean.substring(i + 2, close))
                            }
                            i = close + 1
                            continue
                        }
                    } else {
                        var end = i + 1
                        while (end < clean.length && clean[end].isDigit()) {
                            end++
                        }
                        if (end == i + 1 && clean[end].isLetter()) {
                            end++
                        }
                        if (end > i + 1) {
                            withStyle(
                                SpanStyle(
                                    baselineShift = BaselineShift.Subscript,
                                    fontSize = scriptSize
                                )
                            ) {
                                append(clean.substring(i + 1, end))
                            }
                            i = end
                            continue
                        }
                    }
                }
                append(ch)
                i++
            }

            else -> {
                append(ch)
                i++
            }
        }
    }
}

@Composable
private fun MathFormulaLineView(
    formulaLine: String,
    textColor: Color,
    accentColor: Color
) {
    val cleanLine = formulaLine.trim()
    val parsedFrac = if (!cleanLine.contains("\\begin{cases}")) parseFirstFraction(cleanLine) else null
    if (parsedFrac != null) {
        val prefix = parsedFrac.prefix.trim()
        val num = parsedFrac.numerator.trim()
        val den = parsedFrac.denominator.trim()
        val suffix = parsedFrac.suffix.trim()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (prefix.isNotEmpty()) {
                Text(
                    text = formatMathExpression(prefix, 16.sp, accentColor),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium
                    ),
                    color = textColor
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(IntrinsicSize.Min)
                    .padding(horizontal = 2.dp)
            ) {
                val cleanNum = stripLatexFormattingCommands(num)
                val cleanDen = stripLatexFormattingCommands(den)
                Text(
                    text = formatMathExpression(cleanNum, 14.sp, accentColor),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = textColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(min = 32.dp)
                        .height(1.6.dp)
                        .background(accentColor.copy(alpha = 0.85f), RoundedCornerShape(1.dp))
                )
                Text(
                    text = formatMathExpression(cleanDen, 14.sp, accentColor),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = textColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
            if (suffix.isNotEmpty()) {
                MathFormulaLineView(
                    formulaLine = suffix,
                    textColor = textColor,
                    accentColor = accentColor
                )
            }
        }
    } else {
        Text(
            text = formatMathExpression(
                expr = cleanLine,
                baseFontSize = 16.sp,
                accentColor = accentColor
            ),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium
            ),
            color = textColor
        )
    }
}

private fun extractBracedGroup(s: String, startIdx: Int): Pair<String, Int>? {
    if (startIdx >= s.length || s[startIdx] != '{') return null
    var depth = 0
    val start = startIdx + 1
    for (i in startIdx until s.length) {
        if (s[i] == '{') depth++
        else if (s[i] == '}') {
            depth--
            if (depth == 0) {
                return Pair(s.substring(start, i), i + 1)
            }
        }
    }
    return null
}

private fun stripLatexFormattingCommands(input: String): String {
    val commands = listOf(
        "\\textnormal", "\\operatorname", "\\mathrm", "\\mathbf", "\\mathit",
        "\\textbf", "\\textit", "\\text", "\\mbox", "\\mathbb"
    )
    var s = input
    var changed = true
    var loops = 0
    while (changed && loops < 10) {
        changed = false
        loops++
        for (cmd in commands) {
            val idx = s.indexOf(cmd)
            if (idx != -1) {
                var braceIdx = idx + cmd.length
                while (braceIdx < s.length && s[braceIdx].isWhitespace()) braceIdx++
                if (braceIdx < s.length && s[braceIdx] == '{') {
                    val extracted = extractBracedGroup(s, braceIdx)
                    if (extracted != null) {
                        val (content, endIdx) = extracted
                        s = s.substring(0, idx) + content + s.substring(endIdx)
                        changed = true
                        break
                    }
                }
            }
        }
    }
    return s
}

private data class ParsedFraction(
    val prefix: String,
    val numerator: String,
    val denominator: String,
    val suffix: String
)

private fun parseFirstFraction(s: String): ParsedFraction? {
    val tags = listOf("\\dfrac", "\\cfrac", "\\frac")
    for (tag in tags) {
        val idx = s.indexOf(tag)
        if (idx != -1) {
            var cur = idx + tag.length
            while (cur < s.length && s[cur].isWhitespace()) cur++
            if (cur < s.length && s[cur] == '{') {
                val numRes = extractBracedGroup(s, cur)
                if (numRes != null) {
                    val (numContent, afterNum) = numRes
                    var curDen = afterNum
                    while (curDen < s.length && s[curDen].isWhitespace()) curDen++
                    if (curDen < s.length && s[curDen] == '{') {
                        val denRes = extractBracedGroup(s, curDen)
                        if (denRes != null) {
                            val (denContent, afterDen) = denRes
                            val prefix = s.substring(0, idx)
                            val suffix = s.substring(afterDen)
                            return ParsedFraction(prefix, numContent, denContent, suffix)
                        }
                    }
                }
            }
        }
    }
    return null
}

private fun replaceLatexTokens(input: String): String {
    // 0. Normalize escaped backslashes and degrees
    var out = input.trim()
        .replace("\\\\sin", "\\sin")
        .replace("\\\\cos", "\\cos")
        .replace("\\\\tan", "\\tan")
        .replace("\\\\theta", "\\theta")
        .replace("\\\\frac", "\\frac")
        .replace("\\\\dfrac", "\\dfrac")
        .replace("\\\\sqrt", "\\sqrt")
        .replace("\\\\text", "\\text")
        .replace("^o", "°")
        .replace("^{\\circ}", "°")
        .replace("^\\circ", "°")

    // 1. Chemistry \ce{...} notation: auto-convert arrows and numbers after elements into subscripts
    val ceRegex = Regex("""\\ce\{([^{}]+)\}""")
    out = ceRegex.replace(out) { match ->
        val chem = match.groupValues[1]
            .replace("<=>", "⇌")
            .replace("<->", "⇌")
            .replace("->", "→")
            .replace("^", "")
        chem.replace(Regex("""([A-Za-z)\]])(\d+)""")) { m -> "${m.groupValues[1]}_${m.groupValues[2]}" }
    }

    // 2. \begin{cases} ... \end{cases}
    val casesRegex = Regex("""\\begin\{cases\}([\s\S]*?)\\end\{cases\}""")
    out = casesRegex.replace(out) { match ->
        val rows = match.groupValues[1].split("\\\\").map { row ->
            row.replace("&", " ").trim()
        }.filter { it.isNotEmpty() }
        "{ " + rows.joinToString(" ;  ") + " }"
    }

    // 3. \xrightarrow{cond}
    val xarrowRegex = Regex("""\\xrightarrow\{([^{}]+)\}""")
    out = xarrowRegex.replace(out) { " —[${it.groupValues[1].trim()}]→ " }

    // 4. \binom{n}{k}
    val binomRegex = Regex("""\\binom\{([^{}]+)\}\{([^{}]+)\}""")
    out = binomRegex.replace(out) { "C(${it.groupValues[1].trim()}, ${it.groupValues[2].trim()})" }

    // 5. \lim_{...}
    val limRegex = Regex("""\\lim_\{([^{}]+)\}""")
    out = limRegex.replace(out) { "lím[${it.groupValues[1].trim()}]" }

    // 6. Bounds: \int_{a}^{b}, \sum_{a}^{b}, \prod_{a}^{b}
    val intBoundsRegex = Regex("""\\int_\{([^{}]+)\}\^\{([^{}]+)\}""")
    out = intBoundsRegex.replace(out) { "∫[${it.groupValues[1].trim()}→${it.groupValues[2].trim()}]" }
    val sumBoundsRegex = Regex("""\\sum_\{([^{}]+)\}\^\{([^{}]+)\}""")
    out = sumBoundsRegex.replace(out) { "∑[${it.groupValues[1].trim()}→${it.groupValues[2].trim()}]" }
    val prodBoundsRegex = Regex("""\\prod_\{([^{}]+)\}\^\{([^{}]+)\}""")
    out = prodBoundsRegex.replace(out) { "∏[${it.groupValues[1].trim()}→${it.groupValues[2].trim()}]" }

    // 7. Expand fractions for inline text using balanced braces
    var frac = parseFirstFraction(out)
    var fracLoops = 0
    while (frac != null && fracLoops < 8) {
        fracLoops++
        val cleanNum = stripLatexFormattingCommands(frac.numerator).trim()
        val cleanDen = stripLatexFormattingCommands(frac.denominator).trim()
        val numWrapped = if (cleanNum.contains(' ') || cleanNum.contains('+') || cleanNum.contains('-')) "($cleanNum)" else cleanNum
        val denWrapped = if (cleanDen.contains(' ') || cleanDen.contains('+') || cleanDen.contains('-')) "($cleanDen)" else cleanDen
        out = "${frac.prefix}$numWrapped / $denWrapped${frac.suffix}"
        frac = parseFirstFraction(out)
    }

    // 8. Square roots with balanced braces
    val nthRootRegex = Regex("""\\sqrt\[([^\[\]]+)\]\{([^{}]+)\}""")
    out = nthRootRegex.replace(out) { "${it.groupValues[1].trim()}√(${it.groupValues[2].trim()})" }

    var sqrtIdx = out.indexOf("\\sqrt{")
    var sqrtLoops = 0
    while (sqrtIdx != -1 && sqrtLoops < 8) {
        sqrtLoops++
        val braceIdx = sqrtIdx + 5
        val extracted = extractBracedGroup(out, braceIdx)
        if (extracted != null) {
            val (content, endIdx) = extracted
            out = out.substring(0, sqrtIdx) + "√($content)" + out.substring(endIdx)
            sqrtIdx = out.indexOf("\\sqrt{")
        } else {
            break
        }
    }

    // 9. Strip text/formatting wrappers
    out = stripLatexFormattingCommands(out)

    // 10. Vectors and accents
    val vecRegex = Regex("""\\vec\{([^{}]+)\}""")
    out = vecRegex.replace(out) { "${it.groupValues[1].trim()}⃗" }

    val hatRegex = Regex("""\\hat\{([^{}]+)\}""")
    out = hatRegex.replace(out) {
        when (it.groupValues[1].trim()) {
            "i" -> "î"
            "j" -> "ĵ"
            "k" -> "k̂"
            else -> "${it.groupValues[1].trim()}̂"
        }
    }

    val overlineRegex = Regex("""\\(?:overline|bar)\{([^{}]+)\}""")
    out = overlineRegex.replace(out) { "${it.groupValues[1].trim()}̄" }

    // 11. Comprehensive token replacements
    val replacements = listOf(
        // Trigonometry
        "\\arcsin" to "arcsen",
        "\\arcsen" to "arcsen",
        "\\arccos" to "arccos",
        "\\arctan" to "arctan",
        "\\arctg" to "arctan",
        "\\sinh" to "senh",
        "\\cosh" to "cosh",
        "\\tanh" to "tanh",
        "\\sin" to "sen",
        "\\sen" to "sen",
        "\\cos" to "cos",
        "\\tan" to "tan",
        "\\tg" to "tan",
        "\\cot" to "cot",
        "\\ctg" to "cot",
        "\\sec" to "sec",
        "\\csc" to "csc",
        "\\cosec" to "csc",

        // Functions & Calculus
        "\\ln" to "ln",
        "\\log" to "log",
        "\\exp" to "exp",
        "\\lim" to "lím",
        "\\det" to "det",
        "\\deg" to "°",

        // Arrows & Relations
        "\\rightleftharpoons" to "⇌",
        "\\longrightarrow" to "→",
        "\\rightarrow" to "→",
        "\\leftarrow" to "←",
        "\\to" to "→",
        "\\Rightarrow" to "⇒",
        "\\Leftrightarrow" to "⇔",
        "\\leftrightarrow" to "↔",
        "\\implies" to "⇒",
        "\\iff" to "⇔",

        // Math Operators & Comparison
        "\\times" to "×",
        "\\cdot" to "·",
        "\\div" to "÷",
        "\\pm" to "±",
        "\\mp" to "∓",
        "\\leq" to "≤",
        "\\geq" to "≥",
        "\\le" to "≤",
        "\\ge" to "≥",
        "\\neq" to "≠",
        "\\ne" to "≠",
        "\\approx" to "≈",
        "\\equiv" to "≡",
        "\\cong" to "≅",
        "\\sim" to "∼",
        "\\propto" to "∝",
        "\\infty" to "∞",
        "\\perp" to "⊥",
        "\\parallel" to "∥",
        "\\notin" to "∉",
        "\\in" to "∈",
        "\\subseteq" to "⊆",
        "\\subset" to "⊂",
        "\\cup" to "∪",
        "\\cap" to "∩",
        "\\emptyset" to "∅",
        "\\forall" to "∀",
        "\\exists" to "∃",
        "\\nabla" to "∇",
        "\\partial" to "∂",
        "\\hbar" to "ℏ",
        "\\circ" to "°",
        "\\degree" to "°",
        "\\angle" to "∠",
        "\\triangle" to "△",
        "\\sum" to "∑",
        "\\prod" to "∏",
        "\\int" to "∫",

        // Greek Lowercase
        "\\alpha" to "α",
        "\\beta" to "β",
        "\\gamma" to "γ",
        "\\delta" to "δ",
        "\\varepsilon" to "ε",
        "\\epsilon" to "ε",
        "\\zeta" to "ζ",
        "\\eta" to "η",
        "\\theta" to "θ",
        "\\vartheta" to "θ",
        "\\iota" to "ι",
        "\\kappa" to "κ",
        "\\lambda" to "λ",
        "\\mu" to "μ",
        "\\nu" to "ν",
        "\\xi" to "ξ",
        "\\pi" to "π",
        "\\rho" to "ρ",
        "\\varrho" to "ρ",
        "\\sigma" to "σ",
        "\\varsigma" to "σ",
        "\\tau" to "τ",
        "\\upsilon" to "υ",
        "\\varphi" to "φ",
        "\\phi" to "φ",
        "\\chi" to "χ",
        "\\psi" to "ψ",
        "\\omega" to "ω",

        // Greek Uppercase
        "\\Gamma" to "Γ",
        "\\Delta" to "Δ",
        "\\Theta" to "Θ",
        "\\Lambda" to "Λ",
        "\\Xi" to "Ξ",
        "\\Pi" to "Π",
        "\\Sigma" to "Σ",
        "\\Upsilon" to "Υ",
        "\\Phi" to "Φ",
        "\\Psi" to "Ψ",
        "\\Omega" to "Ω",

        // Dots & Ellipses
        "\\ldots" to "…",
        "\\cdots" to "⋯",
        "\\dots" to "…",

        // Delimiters & Spacing
        "\\left(" to "(",
        "\\right)" to ")",
        "\\left[" to "[",
        "\\right]" to "]",
        "\\left\\{" to "{",
        "\\right\\}" to "}",
        "\\left|" to "|",
        "\\right|" to "|",
        "\\{" to "{",
        "\\}" to "}",
        "\\ " to " ",
        "\\," to " ",
        "\\;" to " ",
        "\\:" to " ",
        "\\quad" to "  ",
        "\\qquad" to "   ",
        "\\!" to ""
    )
    replacements.forEach { (token, symbol) ->
        out = out.replace(token, symbol)
    }

    return out.replace("<->", "⇌").replace("->", "→")
}
