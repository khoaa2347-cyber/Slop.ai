package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FormulaMono

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class MathBlock(val expression: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class Bullet(val marker: String, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> i++
            // Display LaTeX block: $$ ... $$ (single-line or multi-line)
            trimmed.startsWith("$$") -> {
                if (trimmed.length > 4 && trimmed.endsWith("$$")) {
                    blocks.add(MdBlock.MathBlock(trimmed.substring(2, trimmed.length - 2).trim()))
                    i++
                } else {
                    val sb = StringBuilder()
                    val firstBody = trimmed.removePrefix("$$").trim()
                    if (firstBody.isNotEmpty()) sb.append(firstBody)
                    i++
                    while (i < lines.size && !lines[i].trim().endsWith("$$")) {
                        if (sb.isNotEmpty()) sb.append('\n')
                        sb.append(lines[i].trim())
                        i++
                    }
                    if (i < lines.size) {
                        val lastBody = lines[i].trim().removeSuffix("$$").trim()
                        if (lastBody.isNotEmpty()) {
                            if (sb.isNotEmpty()) sb.append('\n')
                            sb.append(lastBody)
                        }
                        i++
                    }
                    blocks.add(MdBlock.MathBlock(sb.toString().trim()))
                }
            }
            // Display LaTeX \[ ... \]
            trimmed.startsWith("\\[") -> {
                if (trimmed.endsWith("\\]") && trimmed.length > 4) {
                    blocks.add(MdBlock.MathBlock(trimmed.substring(2, trimmed.length - 2).trim()))
                    i++
                } else {
                    val sb = StringBuilder(trimmed.removePrefix("\\[").trim())
                    i++
                    while (i < lines.size && !lines[i].trim().endsWith("\\]")) {
                        if (sb.isNotEmpty()) sb.append('\n')
                        sb.append(lines[i].trim())
                        i++
                    }
                    if (i < lines.size) {
                        val lastBody = lines[i].trim().removeSuffix("\\]").trim()
                        if (lastBody.isNotEmpty()) {
                            if (sb.isNotEmpty()) sb.append('\n')
                            sb.append(lastBody)
                        }
                        i++
                    }
                    blocks.add(MdBlock.MathBlock(sb.toString().trim()))
                }
            }
            trimmed.startsWith("```") -> {
                val lang = trimmed.removePrefix("```").trim()
                val sb = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(lines[i])
                    i++
                }
                if (i < lines.size) i++ // consume closing ```
                val body = sb.toString().trimEnd()
                if (CasioMathParser.looksLikeMathBlock(lang, body)) {
                    blocks.add(MdBlock.MathBlock(body))
                } else {
                    blocks.add(MdBlock.CodeBlock(lang, body))
                }
            }
            trimmed.startsWith("### ") -> {
                blocks.add(MdBlock.Heading(3, trimmed.removePrefix("### ").trim()))
                i++
            }
            trimmed.startsWith("## ") -> {
                blocks.add(MdBlock.Heading(2, trimmed.removePrefix("## ").trim()))
                i++
            }
            trimmed.startsWith("# ") -> {
                blocks.add(MdBlock.Heading(1, trimmed.removePrefix("# ").trim()))
                i++
            }
            trimmed.startsWith("- ") || trimmed.startsWith("• ") || trimmed.startsWith("* ") -> {
                blocks.add(MdBlock.Bullet("•", trimmed.substring(2).trim()))
                i++
            }
            Regex("^\\d+\\.\\s+.*").matches(trimmed) -> {
                val dotIdx = trimmed.indexOf('.')
                val marker = trimmed.substring(0, dotIdx + 1)
                val body = trimmed.substring(dotIdx + 1).trim()
                blocks.add(MdBlock.Bullet(marker, body))
                i++
            }
            else -> {
                val para = StringBuilder(trimmed)
                i++
                while (i < lines.size) {
                    val next = lines[i].trim()
                    if (next.isEmpty() || next.startsWith("```") || next.startsWith("$$") ||
                        next.startsWith("\\[") || next.startsWith("#") ||
                        next.startsWith("- ") || next.startsWith("• ") || next.startsWith("* ") ||
                        Regex("^\\d+\\.\\s+.*").matches(next)
                    ) break
                    para.append('\n').append(next)
                    i++
                }
                blocks.add(MdBlock.Paragraph(para.toString()))
            }
        }
    }
    return blocks
}

private fun parseInlineMarkdown(
    text: String,
    codeBg: Color,
    codeFg: Color,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            // Bold **...**
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                    append(CasioMathParser.formatInlinePretty(text.substring(i + 2, end)))
                    pop()
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            // Inline LaTeX $...$
            text[i] == '$' && (i + 1 < text.length && text[i + 1] != '$') -> {
                val end = text.indexOf('$', i + 1)
                if (end > i + 1 && !text.substring(i + 1, end).contains('\n')) {
                    val pretty = CasioMathParser.formatInlinePretty(text.substring(i + 1, end))
                    pushStyle(
                        SpanStyle(
                            fontFamily = FormulaMono,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            background = codeBg,
                            color = codeFg,
                        )
                    )
                    append(" $pretty ")
                    pop()
                    i = end + 1
                } else {
                    append('$')
                    i++
                }
            }
            // Inline LaTeX \(...\)
            text.startsWith("\\(", i) -> {
                val end = text.indexOf("\\)", i + 2)
                if (end > i + 2) {
                    val pretty = CasioMathParser.formatInlinePretty(text.substring(i + 2, end))
                    pushStyle(
                        SpanStyle(
                            fontFamily = FormulaMono,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            background = codeBg,
                            color = codeFg,
                        )
                    )
                    append(" $pretty ")
                    pop()
                    i = end + 2
                } else {
                    append("\\(")
                    i += 2
                }
            }
            // Inline code/formula `...`
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    val rawInner = text.substring(i + 1, end)
                    val displayInner = CasioMathParser.formatInlinePretty(rawInner)
                    pushStyle(
                        SpanStyle(
                            fontFamily = FormulaMono,
                            fontSize = 13.5.sp,
                            background = codeBg,
                            color = codeFg,
                        )
                    )
                    append(" $displayInner ")
                    pop()
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            // Italic *...* (single asterisk)
            text[i] == '*' && (i + 1 < text.length && text[i + 1] != ' ' && text[i + 1] != '*') -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1 && text[end - 1] != ' ') {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('×')
                    i++
                }
            }
            // Italic _..._
            text[i] == '_' && (i == 0 || !text[i - 1].isLetterOrDigit()) -> {
                val end = text.indexOf('_', i + 1)
                if (end > i + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('_')
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val codeFg = MaterialTheme.colorScheme.primary
    val clipboard = LocalClipboardManager.current

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            blocks.forEach { block ->
                when (block) {
                    is MdBlock.Heading -> {
                        val style = when (block.level) {
                            1 -> MaterialTheme.typography.headlineSmall
                            2 -> MaterialTheme.typography.titleLarge
                            else -> MaterialTheme.typography.titleMedium
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = parseInlineMarkdown(block.text, codeBg, codeFg),
                            style = style,
                            color = textColor,
                        )
                    }
                    is MdBlock.Paragraph -> {
                        Text(
                            text = parseInlineMarkdown(block.text, codeBg, codeFg),
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor,
                        )
                    }
                    is MdBlock.Bullet -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = block.marker,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(if (block.marker.length > 1) 24.dp else 16.dp),
                            )
                            Text(
                                text = parseInlineMarkdown(block.text, codeBg, codeFg),
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    is MdBlock.MathBlock -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Calculate,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Công thức · Casio Display",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(block.expression)) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Sao chép công thức",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                CasioMathBlock(
                                    expression = block.expression,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    baseFontSize = 16.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                                )
                            }
                        }
                    }
                    is MdBlock.CodeBlock -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = when (block.language.lowercase()) {
                                            "text", "txt", "ocr" -> "Văn bản"
                                            "" -> "Nội dung"
                                            else -> block.language
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(block.code)) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Sao chép nội dung",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = block.code,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FormulaMono,
                                        lineHeight = 22.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
