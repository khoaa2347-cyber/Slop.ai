package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FormulaMono

/**
 * AST nodes for Casio Natural-V.P.A.M. style mathematical rendering in pure Jetpack Compose.
 * Works 100% offline with zero WebView overhead and adapts to light/dark themes.
 */
sealed interface CasioMathNode {
    data class RowSeq(val items: List<CasioMathNode>) : CasioMathNode
    data class TextLeaf(
        val text: String,
        val isItalicVar: Boolean = false,
        val isBold: Boolean = false,
    ) : CasioMathNode
    data class Operator(val symbol: String) : CasioMathNode
    data class Fraction(val numerator: CasioMathNode, val denominator: CasioMathNode) : CasioMathNode
    data class Radical(val radicand: CasioMathNode, val index: CasioMathNode? = null) : CasioMathNode
    data class SupSub(
        val base: CasioMathNode,
        val sup: CasioMathNode? = null,
        val sub: CasioMathNode? = null,
    ) : CasioMathNode
    data class BigOp(
        val symbol: String,
        val lower: CasioMathNode? = null,
        val upper: CasioMathNode? = null,
    ) : CasioMathNode
    data class Bracketed(
        val inner: CasioMathNode,
        val left: String = "(",
        val right: String = ")",
    ) : CasioMathNode
}

object CasioMathParser {
    private val knownFunctions = setOf(
        "sin", "cos", "tan", "cot", "sec", "csc",
        "arcsin", "arccos", "arctan", "log", "ln", "lg", "exp", "lim", "mod",
        "UCLN", "BCNN", "gcd", "lcm", "abs",
    )

    private val unicodeSupMap = mapOf(
        '⁰' to '0', '¹' to '1', '²' to '2', '³' to '3', '⁴' to '4',
        '⁵' to '5', '⁶' to '6', '⁷' to '7', '⁸' to '8', '⁹' to '9',
        '⁺' to '+', '⁻' to '-', 'ⁿ' to 'n', 'ⁱ' to 'i',
    )

    private val unicodeSubMap = mapOf(
        '₀' to '0', '₁' to '1', '₂' to '2', '₃' to '3', '₄' to '4',
        '₅' to '5', '₆' to '6', '₇' to '7', '₈' to '8', '₉' to '9',
        '₊' to '+', '₋' to '-', 'ₙ' to 'n', 'ᵢ' to 'i', 'ₓ' to 'x',
    )

    private val latexSymbols = mapOf(
        "times" to "×",
        "cdot" to "·",
        "div" to "÷",
        "pm" to "±",
        "mp" to "∓",
        "le" to "≤",
        "leq" to "≤",
        "ge" to "≥",
        "geq" to "≥",
        "ne" to "≠",
        "neq" to "≠",
        "approx" to "≈",
        "equiv" to "≡",
        "sim" to "∼",
        "propto" to "∝",
        "to" to "→",
        "rightarrow" to "→",
        "leftarrow" to "←",
        "Rightarrow" to "⇒",
        "Leftarrow" to "⇐",
        "Leftrightarrow" to "⇔",
        "iff" to "⇔",
        "infty" to "∞",
        "pi" to "π",
        "Delta" to "Δ",
        "delta" to "δ",
        "alpha" to "α",
        "beta" to "β",
        "gamma" to "γ",
        "theta" to "θ",
        "lambda" to "λ",
        "omega" to "ω",
        "Omega" to "Ω",
        "mu" to "μ",
        "sigma" to "σ",
        "Sigma" to "Σ",
        "phi" to "φ",
        "varphi" to "φ",
        "rho" to "ρ",
        "varepsilon" to "ε",
        "epsilon" to "ε",
        "degree" to "°",
        "circ" to "°",
        "angle" to "∠",
        "perp" to "⊥",
        "parallel" to "∥",
        "triangle" to "△",
        "forall" to "∀",
        "exists" to "∃",
        "in" to "∈",
        "notin" to "∉",
        "subset" to "⊂",
        "cup" to "∪",
        "cap" to "∩",
        "emptyset" to "∅",
        "quad" to "  ",
        "qquad" to "   ",
        "," to " ",
        ";" to " ",
        "!" to "",
    )

    private val prettySupDigits = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', 'n' to 'ⁿ', 'i' to 'ⁱ',
    )

    private val prettySubDigits = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', 'n' to 'ₙ', 'i' to 'ᵢ', 'x' to 'ₓ',
    )

    /**
     * Heuristic check for whether a fenced code block contains math formulas worth rendering
     * in Casio Natural Display rather than raw monospace code/OCR text.
     */
    fun looksLikeMathBlock(language: String, content: String): Boolean {
        val lang = language.trim().lowercase()
        if (lang in setOf("math", "latex", "tex", "casio", "formula")) return true
        if (lang in setOf("text", "txt", "ocr", "json", "kotlin", "python", "java", "xml", "bash", "sh", "sql")) {
            return false
        }
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return false
        val mathSignals = listOf(
            "\\frac", "\\sqrt", "\\int", "\\sum", "\\Delta", "\\pi",
            "sqrt(", "cbrt(", "√", "∛", "∫", "∑", "±", "×", "÷", "Δ", "π",
            "²", "³", "⁴", "≤", "≥", "≠", "≈", "→", "⇒", "⇔",
            "^", " = ", "/",
        )
        val hasSignal = mathSignals.any { it in trimmed }
        if (!hasSignal) return false
        // Avoid turning long Vietnamese prose paragraphs into math blocks
        val lines = trimmed.lines().filter { it.isNotBlank() }
        return lines.size <= 14 && lines.none { it.length > 140 }
    }

    /**
     * Converts inline LaTeX / plain ASCII math snippets into clean Unicode Casio-style text
     * for inline embedding inside Vietnamese sentences.
     */
    fun formatInlinePretty(raw: String): String {
        var s = raw.trim()
        s = s.replace("\\left", "").replace("\\right", "")
        s = Regex("\\\\text\\{([^}]*)\\}").replace(s) { it.groupValues[1] }
        s = Regex("\\\\(?:d|t)?frac\\{([^{}]+)\\}\\{([^{}]+)\\}").replace(s) { m ->
            val n = m.groupValues[1].trim()
            val d = m.groupValues[2].trim()
            val ns = if (n.any { it == '+' || it == '-' || it == ' ' }) "($n)" else n
            val ds = if (d.any { it == '+' || it == '-' || it == ' ' }) "($d)" else d
            "$ns/$ds"
        }
        s = Regex("\\\\sqrt\\[([^\\]]+)\\]\\{([^{}]+)\\}").replace(s) { m ->
            val idx = m.groupValues[1].trim().map { prettySupDigits[it] ?: it }.joinToString("")
            "${idx}√(${m.groupValues[2].trim()})"
        }
        s = Regex("\\\\sqrt\\{([^{}]+)\\}").replace(s) { m ->
            val inner = m.groupValues[1].trim()
            if (inner.length == 1 && inner[0].isLetterOrDigit()) "√$inner" else "√($inner)"
        }
        s = Regex("\\\\([A-Za-z]+)").replace(s) { m ->
            val cmd = m.groupValues[1]
            latexSymbols[cmd] ?: if (cmd in knownFunctions) cmd else cmd
        }
        s = s.replace("\\,", " ").replace("\\;", " ").replace("\\!", "")
        s = Regex("\\^\\{([^{}]+)\\}").replace(s) { m ->
            val exp = m.groupValues[1]
            if (exp.all { it in prettySupDigits }) exp.map { prettySupDigits[it]!! }.joinToString("")
            else "^($exp)"
        }
        s = Regex("\\^([0-9n\\-]+)").replace(s) { m ->
            val exp = m.groupValues[1]
            if (exp.all { it in prettySupDigits }) exp.map { prettySupDigits[it]!! }.joinToString("")
            else "^$exp"
        }
        s = Regex("_\\{([^{}]+)\\}").replace(s) { m ->
            val sub = m.groupValues[1]
            if (sub.all { it in prettySubDigits }) sub.map { prettySubDigits[it]!! }.joinToString("")
            else "_$sub"
        }
        s = Regex("_([0-9nix]+)").replace(s) { m ->
            val sub = m.groupValues[1]
            if (sub.all { it in prettySubDigits }) sub.map { prettySubDigits[it]!! }.joinToString("")
            else "_$sub"
        }
        s = s.replace("sqrt(", "√(")
            .replace("cbrt(", "∛(")
            .replace("+-", "±")
            .replace("<=", "≤")
            .replace(">=", "≥")
            .replace("!=", "≠")
            .replace("<=>", "⇔")
            .replace("=>", "⇒")
            .replace("->", "→")
            .replace(" * ", " × ")
            .replace("*", "×")
        return s.replace("{", "").replace("}", "")
    }

    /**
     * Parses a single line of mathematical expression (plain ASCII, Casio Unicode, or LaTeX)
     * into a CasioMathNode tree.
     */
    fun parseLine(rawLine: String): CasioMathNode {
        val normalized = preprocessLine(rawLine)
        val cursor = Cursor(normalized)
        val nodes = cursor.parseExpression(stopChars = emptySet())
        return wrapSeq(nodes)
    }

    private fun preprocessLine(input: String): String {
        var s = input.trim()
        // Strip outer $ / $$ delimiters if present
        if (s.startsWith("$$") && s.endsWith("$$") && s.length > 4) {
            s = s.substring(2, s.length - 2).trim()
        } else if (s.startsWith("$") && s.endsWith("$") && s.length > 2) {
            s = s.substring(1, s.length - 1).trim()
        }
        // Convert runs of Unicode superscripts/subscripts into explicit ^{...} / _{...}
        val sb = StringBuilder(s.length + 8)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c in unicodeSupMap -> {
                    sb.append("^{")
                    while (i < s.length && s[i] in unicodeSupMap) {
                        sb.append(unicodeSupMap[s[i]])
                        i++
                    }
                    sb.append('}')
                }
                c in unicodeSubMap -> {
                    sb.append("_{")
                    while (i < s.length && s[i] in unicodeSubMap) {
                        sb.append(unicodeSubMap[s[i]])
                        i++
                    }
                    sb.append('}')
                }
                else -> {
                    sb.append(c)
                    i++
                }
            }
        }
        return sb.toString()
            .replace("\\left", "")
            .replace("\\right", "")
            .replace("+-", "±")
            .replace("<=>", "⇔")
            .replace("=>", "⇒")
            .replace("->", "→")
            .replace("<=", "≤")
            .replace(">=", "≥")
            .replace("!=", "≠")
    }

    private fun wrapSeq(items: List<CasioMathNode>): CasioMathNode = when (items.size) {
        0 -> CasioMathNode.TextLeaf("")
        1 -> items.first()
        else -> CasioMathNode.RowSeq(items)
    }

    private fun stripOuterParens(node: CasioMathNode): CasioMathNode =
        if (node is CasioMathNode.Bracketed && node.left == "(" && node.right == ")") node.inner else node

    private class Cursor(private val s: String) {
        var pos = 0

        fun eof() = pos >= s.length
        fun peek(): Char = s[pos]
        fun skipSpaces() {
            while (!eof() && s[pos] == ' ') pos++
        }

        fun parseExpression(stopChars: Set<Char>): List<CasioMathNode> {
            val result = mutableListOf<CasioMathNode>()
            while (!eof()) {
                skipSpaces()
                if (eof() || peek() in stopChars) break

                val c = peek()
                // Relation / binary operator
                if (c in setOf('=', '≈', '≡', '≤', '≥', '≠', '→', '←', '⇒', '⇐', '⇔', '+', '±', '∓', '×', '÷', '·', '*', '−')) {
                    pos++
                    val sym = when (c) {
                        '*' -> "×"
                        else -> c.toString()
                    }
                    result.add(CasioMathNode.Operator(sym))
                    continue
                }
                if (c == '-') {
                    pos++
                    val prev = result.lastOrNull()
                    val isUnary = prev == null || prev is CasioMathNode.Operator
                    if (isUnary) {
                        result.add(CasioMathNode.TextLeaf("−"))
                    } else {
                        result.add(CasioMathNode.Operator("−"))
                    }
                    continue
                }
                if (c == ',' || c == ';' || c == ':' || c == '|') {
                    pos++
                    result.add(CasioMathNode.TextLeaf("$c "))
                    continue
                }

                // Inline fraction bar '/' binding immediately preceding atom/term to next atom/term
                if (c == '/') {
                    pos++
                    skipSpaces()
                    val prev = result.removeLastOrNull()
                    val rhs = parseAtomWithScripts()
                    if (prev != null && rhs != null) {
                        // Do not convert unit ratios like km/h, m/s unless inside numeric/formula expression
                        val isShortUnit = prev is CasioMathNode.TextLeaf &&
                            rhs is CasioMathNode.TextLeaf &&
                            prev.text.lowercase() in setOf("km", "m", "cm", "kg", "g", "mol", "j", "w", "v", "rad") &&
                            rhs.text.lowercase() in setOf("h", "s", "min", "l", "mol", "kg", "m")
                        if (isShortUnit) {
                            result.add(prev)
                            result.add(CasioMathNode.TextLeaf("/"))
                            result.add(rhs)
                        } else {
                            result.add(
                                CasioMathNode.Fraction(
                                    numerator = stripOuterParens(prev),
                                    denominator = stripOuterParens(rhs),
                                )
                            )
                        }
                    } else {
                        if (prev != null) result.add(prev)
                        result.add(CasioMathNode.Operator("÷"))
                        if (rhs != null) result.add(rhs)
                    }
                    continue
                }

                val atom = parseAtomWithScripts()
                if (atom != null) {
                    result.add(atom)
                } else {
                    pos++
                }
            }
            return result
        }

        private fun parseAtomWithScripts(): CasioMathNode? {
            skipSpaces()
            if (eof()) return null
            val base = parsePrimaryAtom() ?: return null

            var sup: CasioMathNode? = null
            var sub: CasioMathNode? = null

            while (!eof()) {
                val c = peek()
                if (c == '^' && sup == null) {
                    pos++
                    sup = parseScriptArg()
                } else if (c == '_' && sub == null) {
                    pos++
                    sub = parseScriptArg()
                } else {
                    break
                }
            }

            if (base is CasioMathNode.BigOp && (sup != null || sub != null)) {
                return base.copy(lower = sub ?: base.lower, upper = sup ?: base.upper)
            }
            return if (sup != null || sub != null) {
                CasioMathNode.SupSub(base = base, sup = sup, sub = sub)
            } else {
                base
            }
        }

        private fun parseScriptArg(): CasioMathNode {
            skipSpaces()
            if (eof()) return CasioMathNode.TextLeaf("")
            return when (peek()) {
                '{' -> parseBraceGroup()
                '(' -> stripOuterParens(parseParenGroup('(', ')'))
                '\\' -> parseLatexCommand()
                else -> {
                    val start = pos
                    if (peek() == '-' || peek() == '+') pos++
                    if (!eof() && peek().isDigit()) {
                        while (!eof() && (peek().isDigit() || peek() == '.')) pos++
                    } else if (!eof() && peek().isLetter()) {
                        pos++
                    }
                    CasioMathNode.TextLeaf(s.substring(start, pos).replace('-', '−'))
                }
            }
        }

        private fun parsePrimaryAtom(): CasioMathNode? {
            skipSpaces()
            if (eof()) return null
            val c = peek()
            return when {
                c == '\\' -> parseLatexCommand()
                c == '{' -> parseBraceGroup()
                c == '(' -> parseParenGroup('(', ')')
                c == '[' -> parseParenGroup('[', ']')
                c == '√' -> {
                    pos++
                    val arg = parseRadicalArg()
                    CasioMathNode.Radical(arg)
                }
                c == '∛' -> {
                    pos++
                    val arg = parseRadicalArg()
                    CasioMathNode.Radical(arg, index = CasioMathNode.TextLeaf("3"))
                }
                c == '∫' || c == '∑' || c == '∏' -> {
                    pos++
                    CasioMathNode.BigOp(c.toString())
                }
                c.isDigit() -> {
                    val start = pos
                    while (!eof() && (peek().isDigit() || peek() == '.')) pos++
                    CasioMathNode.TextLeaf(s.substring(start, pos))
                }
                c.isLetter() -> parseWordOrFunction()
                else -> {
                    pos++
                    CasioMathNode.TextLeaf(c.toString())
                }
            }
        }

        private fun parseRadicalArg(): CasioMathNode {
            skipSpaces()
            if (eof()) return CasioMathNode.TextLeaf("□")
            return when (peek()) {
                '(' -> stripOuterParens(parseParenGroup('(', ')'))
                '{' -> parseBraceGroup()
                else -> parseAtomWithScripts() ?: CasioMathNode.TextLeaf("□")
            }
        }

        private fun parseWordOrFunction(): CasioMathNode {
            val start = pos
            while (!eof() && (peek().isLetter() || peek() == '°')) pos++
            val word = s.substring(start, pos)
            val lower = word.lowercase()

            return when (lower) {
                "sqrt" -> {
                    val arg = parseRadicalArg()
                    CasioMathNode.Radical(arg)
                }
                "cbrt" -> {
                    val arg = parseRadicalArg()
                    CasioMathNode.Radical(arg, index = CasioMathNode.TextLeaf("3"))
                }
                "pi" -> CasioMathNode.TextLeaf("π")
                "delta" -> CasioMathNode.TextLeaf(if (word.first().isUpperCase()) "Δ" else "δ")
                "infty" -> CasioMathNode.TextLeaf("∞")
                "int" -> CasioMathNode.BigOp("∫")
                "sum" -> CasioMathNode.BigOp("∑")
                else -> {
                    val isSingleVar = word.length == 1 && word[0] in 'a'..'z'
                    val isFn = word in knownFunctions || lower in knownFunctions
                    // Split implicit coefficient/variable combos like "xy" stays crisp, normal words un-italicized
                    CasioMathNode.TextLeaf(
                        text = if (isFn) word else word,
                        isItalicVar = isSingleVar && !isFn,
                    )
                }
            }
        }

        private fun parseLatexCommand(): CasioMathNode {
            pos++ // skip '\'
            if (eof()) return CasioMathNode.TextLeaf("\\")
            val first = peek()
            if (!first.isLetter()) {
                pos++
                return CasioMathNode.TextLeaf(latexSymbols[first.toString()] ?: first.toString())
            }
            val start = pos
            while (!eof() && peek().isLetter()) pos++
            val cmd = s.substring(start, pos)

            return when (cmd) {
                "frac", "dfrac", "tfrac" -> {
                    val num = parseBraceOrSingle()
                    val den = parseBraceOrSingle()
                    CasioMathNode.Fraction(num, den)
                }
                "sqrt" -> {
                    skipSpaces()
                    val index = if (!eof() && peek() == '[') {
                        pos++
                        val idxNodes = parseExpression(setOf(']'))
                        if (!eof() && peek() == ']') pos++
                        wrapSeq(idxNodes)
                    } else null
                    val rad = parseBraceOrSingle()
                    CasioMathNode.Radical(rad, index)
                }
                "int", "iint", "oint" -> CasioMathNode.BigOp(if (cmd == "oint") "∮" else "∫")
                "sum" -> CasioMathNode.BigOp("∑")
                "prod" -> CasioMathNode.BigOp("∏")
                "lim" -> CasioMathNode.BigOp("lim")
                "text", "mathrm", "mathbf" -> {
                    skipSpaces()
                    val content = if (!eof() && peek() == '{') {
                        pos++
                        val sb = StringBuilder()
                        var depth = 1
                        while (!eof() && depth > 0) {
                            val ch = s[pos++]
                            if (ch == '{') depth++
                            else if (ch == '}') depth--
                            if (depth > 0) sb.append(ch)
                        }
                        sb.toString()
                    } else ""
                    CasioMathNode.TextLeaf(content, isBold = cmd == "mathbf")
                }
                "vec", "overrightarrow" -> {
                    val inner = parseBraceOrSingle()
                    CasioMathNode.SupSub(base = inner, sup = CasioMathNode.TextLeaf("→"))
                }
                "overline", "bar" -> parseBraceOrSingle()
                else -> {
                    val mapped = latexSymbols[cmd]
                    when {
                        mapped != null && mapped in setOf("×", "·", "÷", "±", "∓", "≤", "≥", "≠", "≈", "≡", "→", "←", "⇒", "⇐", "⇔") ->
                            CasioMathNode.Operator(mapped)
                        mapped != null -> CasioMathNode.TextLeaf(mapped)
                        cmd in knownFunctions -> CasioMathNode.TextLeaf(cmd)
                        else -> CasioMathNode.TextLeaf(cmd)
                    }
                }
            }
        }

        private fun parseBraceOrSingle(): CasioMathNode {
            skipSpaces()
            if (eof()) return CasioMathNode.TextLeaf("□")
            return if (peek() == '{') parseBraceGroup()
            else parsePrimaryAtom() ?: CasioMathNode.TextLeaf("□")
        }

        private fun parseBraceGroup(): CasioMathNode {
            pos++ // consume '{'
            val items = parseExpression(setOf('}'))
            if (!eof() && peek() == '}') pos++
            return wrapSeq(items)
        }

        private fun parseParenGroup(open: Char, close: Char): CasioMathNode {
            pos++ // consume open
            val items = parseExpression(setOf(close))
            if (!eof() && peek() == close) pos++
            return CasioMathNode.Bracketed(wrapSeq(items), left = open.toString(), right = close.toString())
        }
    }
}

/**
 * Renders a multi-line mathematical formula block in Casio Natural-V.P.A.M. style.
 */
@Composable
fun CasioMathBlock(
    expression: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    baseFontSize: TextUnit = 16.sp,
    modifier: Modifier = Modifier,
) {
    val lines = remember(expression) {
        expression.replace("\r\n", "\n")
            .split('\n')
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .map { CasioMathParser.parseLine(it) }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        lines.forEach { ast ->
            CasioMathNodeView(
                node = ast,
                color = color,
                fontSize = baseFontSize,
            )
        }
    }
}

@Composable
fun CasioMathNodeView(
    node: CasioMathNode,
    color: Color,
    fontSize: TextUnit,
) {
    when (node) {
        is CasioMathNode.RowSeq -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                node.items.forEach { child ->
                    CasioMathNodeView(node = child, color = color, fontSize = fontSize)
                }
            }
        }

        is CasioMathNode.TextLeaf -> {
            if (node.text.isNotEmpty()) {
                Text(
                    text = node.text,
                    color = color,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.25f,
                    fontFamily = FormulaMono,
                    fontStyle = if (node.isItalicVar) FontStyle.Italic else FontStyle.Normal,
                    fontWeight = if (node.isBold) FontWeight.Bold else FontWeight.Medium,
                    softWrap = false,
                )
            }
        }

        is CasioMathNode.Operator -> {
            Text(
                text = node.symbol,
                color = color,
                fontSize = fontSize,
                lineHeight = fontSize * 1.25f,
                fontFamily = FormulaMono,
                fontWeight = FontWeight.Normal,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        is CasioMathNode.Fraction -> {
            val childSize = (fontSize.value * 0.84f).coerceAtLeast(10.5f).sp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 3.dp, vertical = 1.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    CasioMathNodeView(node = node.numerator, color = color, fontSize = childSize)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(min = 16.dp)
                        .height(2.5.dp),
                ) {
                    val y = size.height / 2f
                    drawLine(
                        color = color,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.35.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    CasioMathNodeView(node = node.denominator, color = color, fontSize = childSize)
                }
            }
        }

        is CasioMathNode.Radical -> {
            val indexSize = (fontSize.value * 0.58f).coerceAtLeast(8.5f).sp
            val innerSize = (fontSize.value * 0.94f).coerceAtLeast(11f).sp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 2.dp),
            ) {
                if (node.index != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Top)
                            .padding(end = 0.dp, top = 0.dp),
                    ) {
                        CasioMathNodeView(node = node.index, color = color, fontSize = indexSize)
                    }
                }
                // Crisp vector radical hook '√'
                Canvas(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .padding(vertical = 1.dp),
                ) {
                    val strokePx = 1.4.dp.toPx()
                    val path = Path().apply {
                        moveTo(0f, size.height * 0.56f)
                        lineTo(size.width * 0.28f, size.height * 0.48f)
                        lineTo(size.width * 0.52f, size.height * 0.92f)
                        lineTo(size.width, strokePx / 2f)
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
                // Horizontal overline (vinculum) stretching across full radicand width
                Column(
                    modifier = Modifier.width(IntrinsicSize.Max),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                    ) {
                        drawLine(
                            color = color,
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.35.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    Box(
                        modifier = Modifier.padding(start = 3.dp, end = 4.dp, top = 1.dp, bottom = 1.dp),
                    ) {
                        CasioMathNodeView(node = node.radicand, color = color, fontSize = innerSize)
                    }
                }
            }
        }

        is CasioMathNode.SupSub -> {
            val scriptSize = (fontSize.value * 0.68f).coerceAtLeast(9.5f).sp
            Row(verticalAlignment = Alignment.CenterVertically) {
                CasioMathNodeView(node = node.base, color = color, fontSize = fontSize)
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.padding(start = 1.dp),
                ) {
                    if (node.sup != null) {
                        Box(modifier = Modifier.padding(bottom = if (node.sub != null) 2.dp else (fontSize.value * 0.34f).dp)) {
                            CasioMathNodeView(node = node.sup, color = color, fontSize = scriptSize)
                        }
                    }
                    if (node.sub != null) {
                        Box(modifier = Modifier.padding(top = if (node.sup != null) 2.dp else (fontSize.value * 0.30f).dp)) {
                            CasioMathNodeView(node = node.sub, color = color, fontSize = scriptSize)
                        }
                    }
                }
            }
        }

        is CasioMathNode.BigOp -> {
            val limitSize = (fontSize.value * 0.62f).coerceAtLeast(9f).sp
            val opSize = if (node.symbol == "lim") fontSize else (fontSize.value * 1.42f).sp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 3.dp),
            ) {
                if (node.upper != null) {
                    CasioMathNodeView(node = node.upper, color = color, fontSize = limitSize)
                }
                Text(
                    text = node.symbol,
                    color = color,
                    fontSize = opSize,
                    lineHeight = opSize * 1.0f,
                    fontFamily = FormulaMono,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    softWrap = false,
                )
                if (node.lower != null) {
                    CasioMathNodeView(node = node.lower, color = color, fontSize = limitSize)
                }
            }
        }

        is CasioMathNode.Bracketed -> {
            val hasTallChild = containsTallNode(node.inner)
            val parenSize = if (hasTallChild) (fontSize.value * 1.38f).sp else fontSize
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = node.left,
                    color = color,
                    fontSize = parenSize,
                    fontFamily = FormulaMono,
                    fontWeight = FontWeight.Light,
                    softWrap = false,
                )
                CasioMathNodeView(node = node.inner, color = color, fontSize = fontSize)
                Text(
                    text = node.right,
                    color = color,
                    fontSize = parenSize,
                    fontFamily = FormulaMono,
                    fontWeight = FontWeight.Light,
                    softWrap = false,
                )
            }
        }
    }
}

private fun containsTallNode(node: CasioMathNode): Boolean = when (node) {
    is CasioMathNode.Fraction -> true
    is CasioMathNode.BigOp -> node.upper != null || node.lower != null
    is CasioMathNode.RowSeq -> node.items.any { containsTallNode(it) }
    is CasioMathNode.Radical -> containsTallNode(node.radicand)
    is CasioMathNode.Bracketed -> containsTallNode(node.inner)
    else -> false
}
