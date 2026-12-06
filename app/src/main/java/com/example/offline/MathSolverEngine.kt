package com.example.offline

import com.example.core.TextNormalizer
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object MathSolverEngine {

    /**
     * Attempts to solve a math problem, equation, derivative, combinatorics, unit conversion,
     * or scientific numeric expression locally without internet. Returns a formatted Vietnamese
     * step-by-step markdown solution, or null if the input is not recognized as a math query.
     */
    fun trySolve(rawInput: String): String? {
        val cleaned = rawInput
            .replace('×', '*')
            .replace('·', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace('–', '-')
            .replace("π", "pi")
            .replace("⁰", "^0")
            .replace("¹", "^1")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("⁴", "^4")
            .replace("⁵", "^5")
            .replace("⁶", "^6")
            .replace("⁷", "^7")
            .replace("⁸", "^8")
            .replace("⁹", "^9")
            .replace("∛", "cbrt")
            .replace("√", "sqrt")
            .replace(',', '.')
            .trim()

        val norm = TextNormalizer.normalize(cleaned)

        // 1. GCD / LCM
        Regex("(?:ucln|gcd)\\s*\\(?\\s*(\\d+)\\s*[;. ]+\\s*(\\d+)\\s*\\)?").find(norm)?.let { m ->
            val a = m.groupValues[1].toLongOrNull() ?: return@let
            val b = m.groupValues[2].toLongOrNull() ?: return@let
            if (a > 0 && b > 0) {
                val g = gcd(a, b)
                val l = (a / g) * b
                return buildString {
                    appendLine("### Kết quả ƯCLN & BCNN")
                    appendLine("- Hai số: **$a** và **$b**")
                    appendLine("- **ƯCLN($a, $b) = $g** (thuật toán Euclid)")
                    appendLine("- **BCNN($a, $b) = ($a × $b) / $g = $l**")
                }.trim()
            }
        }

        Regex("(?:bcnn|lcm)\\s*\\(?\\s*(\\d+)\\s*[;. ]+\\s*(\\d+)\\s*\\)?").find(norm)?.let { m ->
            val a = m.groupValues[1].toLongOrNull() ?: return@let
            val b = m.groupValues[2].toLongOrNull() ?: return@let
            if (a > 0 && b > 0) {
                val g = gcd(a, b)
                val l = (a / g) * b
                return buildString {
                    appendLine("### Kết quả BCNN & ƯCLN")
                    appendLine("- **BCNN($a, $b) = $l**")
                    appendLine("- **ƯCLN($a, $b) = $g**")
                }.trim()
            }
        }

        // 2. Prime factorization
        if (norm.contains("thua so nguyen to") || norm.contains("phan tich so")) {
            val num = Regex("\\b(\\d{2,12})\\b").find(norm)?.groupValues?.get(1)?.toLongOrNull()
            if (num != null && num >= 2) {
                val factors = primeFactors(num)
                val formatted = factors.entries.joinToString(" × ") { (p, e) ->
                    if (e == 1) "$p" else "$p^$e"
                }
                return buildString {
                    appendLine("### Phân tích thừa số nguyên tố")
                    appendLine("```")
                    appendLine("$num = $formatted")
                    appendLine("```")
                    if (factors.size == 1 && factors.values.first() == 1) {
                        appendLine("👉 **$num** là **số nguyên tố**.")
                    } else {
                        val divisorCount = factors.values.fold(1L) { acc, e -> acc * (e + 1) }
                        appendLine("- Tổng số ước nguyên dương: **$divisorCount**")
                    }
                }.trim()
            }
        }

        // 3. Combinatorics C(n, k) or A(n, k)
        Regex("\\b([ca])\\s*\\(\\s*(\\d+)\\s*[;. ]+\\s*(\\d+)\\s*\\)").find(norm)?.let { m ->
            val type = m.groupValues[1]
            val n = m.groupValues[2].toIntOrNull() ?: return@let
            val k = m.groupValues[3].toIntOrNull() ?: return@let
            if (n in 0..20 && k in 0..n) {
                return if (type == "c") {
                    val res = combination(n, k)
                    buildString {
                        appendLine("### Tổ hợp C($n, $k)")
                        appendLine("```")
                        appendLine("C($n, $k) = $n! / ($k! × ${n - k}!) = $res")
                        appendLine("```")
                    }.trim()
                } else {
                    val res = permutation(n, k)
                    buildString {
                        appendLine("### Chỉnh hợp A($n, $k)")
                        appendLine("```")
                        appendLine("A($n, $k) = $n! / ${n - k}! = $res")
                        appendLine("```")
                    }.trim()
                }
            }
        }

        // 4. Unit conversion: km/h <-> m/s, C <-> K <-> F
        tryUnitConversion(cleaned)?.let { return it }

        // 5. Polynomial derivative: "dao ham ..."
        if (norm.contains("dao ham") || norm.startsWith("d/dx")) {
            val exprPart = cleaned
                .replace(Regex("(?i)(tính|tinh|tìm|tim)?\\s*(đạo hàm|dao ham|của|cua|y\\s*=|f\\(x\\)\\s*=|d/dx)"), "")
                .replace(" ", "")
                .trim()
            if (exprPart.contains('x', ignoreCase = true)) {
                tryPolynomialDerivative(exprPart)?.let { return it }
            }
        }

        // 6. Linear or Quadratic equation containing '=' and 'x'
        val eqCandidate = extractEquationCandidate(cleaned)
        if (eqCandidate != null && eqCandidate.contains('=') && eqCandidate.contains('x', ignoreCase = true)) {
            solvePolynomialEquation(eqCandidate)?.let { return it }
        }

        // 7. Standalone numeric expression evaluation
        val exprCandidate = extractNumericExpression(cleaned)
        if (exprCandidate != null) {
            val value = runCatching { ExpressionParser(exprCandidate).parse() }.getOrNull()
            if (value != null && value.isFinite()) {
                val formatted = formatNumber(value)
                return buildString {
                    appendLine("### Kết quả tính toán")
                    appendLine("```")
                    appendLine("$exprCandidate = $formatted")
                    appendLine("```")
                    appendLine("_Đã tính trực tiếp trên thiết bị (chế độ ngoại tuyến)._")
                }.trim()
            }
        }

        return null
    }

    private fun tryUnitConversion(input: String): String? {
        val lower = input.lowercase()
        Regex("(-?\\d+(?:\\.\\d+)?)\\s*km/h").find(lower)?.let { m ->
            val v = m.groupValues[1].toDouble()
            return "### Quy đổi vận tốc\n- **${formatNumber(v)} km/h** = **${formatNumber(v / 3.6)} m/s** _(chia cho 3,6)_"
        }
        Regex("(-?\\d+(?:\\.\\d+)?)\\s*m/s\\s*(?:=|->|sang|ra)\\s*km/h").find(lower)?.let { m ->
            val v = m.groupValues[1].toDouble()
            return "### Quy đổi vận tốc\n- **${formatNumber(v)} m/s** = **${formatNumber(v * 3.6)} km/h** _(nhân với 3,6)_"
        }
        Regex("(-?\\d+(?:\\.\\d+)?)\\s*°?c\\s*(?:=|->|sang|ra)\\s*(k|°?f)").find(lower)?.let { m ->
            val c = m.groupValues[1].toDouble()
            val target = m.groupValues[2]
            return if (target == "k") {
                "### Quy đổi nhiệt độ\n- **${formatNumber(c)} °C** = **${formatNumber(c + 273.15)} K** _(T = t + 273,15)_"
            } else {
                "### Quy đổi nhiệt độ\n- **${formatNumber(c)} °C** = **${formatNumber(c * 9.0 / 5.0 + 32.0)} °F** _(F = 1,8·C + 32)_"
            }
        }
        return null
    }

    private fun extractEquationCandidate(input: String): String? {
        val stripped = input
            .replace(Regex("(?i)(giải|giai|phương trình|phuong trinh|tìm x|tim x|pt|:)"), " ")
            .trim()
        val match = Regex("[0-9xX+\\-*/^(). ]+=[0-9xX+\\-*/^(). ]+").find(stripped)
        return match?.value?.replace(" ", "")?.lowercase()
    }

    /**
     * Parses polynomial terms up to degree 2 on LHS = RHS and solves ax^2 + bx + c = 0.
     */
    private fun solvePolynomialEquation(eq: String): String? {
        val parts = eq.split('=')
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null

        val lhs = parsePolyUpToDegree2(parts[0]) ?: return null
        val rhs = parsePolyUpToDegree2(parts[1]) ?: return null

        val a = lhs[2] - rhs[2]
        val b = lhs[1] - rhs[1]
        val c = lhs[0] - rhs[0]

        val eps = 1e-10
        return buildString {
            appendLine("### Lời giải chi tiết phương trình")
            appendLine("```")
            appendLine(eq.replace("=", " = "))
            appendLine("```")
            appendLine("**Bước 1 — Đưa về dạng chuẩn:**")
            appendLine("`${formatPoly(a, b, c)} = 0`")
            appendLine()

            if (abs(a) < eps) {
                if (abs(b) < eps) {
                    if (abs(c) < eps) {
                        appendLine("**Kết luận:** Phương trình có **vô số nghiệm** (đúng với mọi x ∈ ℝ).")
                    } else {
                        appendLine("**Kết luận:** Phương trình **vô nghiệm** (${formatNumber(c)} ≠ 0).")
                    }
                } else {
                    val x = -c / b
                    appendLine("**Bước 2 — Giải phương trình bậc nhất:**")
                    appendLine("- Hệ số: `a = ${formatNumber(b)}`, `b = ${formatNumber(c)}`")
                    appendLine("- `x = -(${formatNumber(c)}) / ${formatNumber(b)}`")
                    appendLine()
                    appendLine("**Kết luận:** `x = ${formatNumber(x)}`")
                }
            } else {
                val delta = b * b - 4 * a * c
                appendLine("**Bước 2 — Tính biệt thức Δ = b² - 4ac:**")
                appendLine("- Hệ số: `a = ${formatNumber(a)}`, `b = ${formatNumber(b)}`, `c = ${formatNumber(c)}`")
                appendLine("- `Δ = (${formatNumber(b)})² - 4·(${formatNumber(a)})·(${formatNumber(c)}) = ${formatNumber(delta)}`")
                appendLine()
                appendLine("**Bước 3 — Tìm nghiệm:**")
                when {
                    delta > eps -> {
                        val sqrtD = sqrt(delta)
                        val x1 = (-b - sqrtD) / (2 * a)
                        val x2 = (-b + sqrtD) / (2 * a)
                        appendLine("Vì `Δ > 0`, phương trình có **2 nghiệm thực phân biệt**:")
                        appendLine("- **x₁ = ${formatNumber(x1)}**")
                        appendLine("- **x₂ = ${formatNumber(x2)}**")
                        appendLine()
                        appendLine("_Kiểm tra Vi-ét: x₁ + x₂ = ${formatNumber(-b / a)}, x₁·x₂ = ${formatNumber(c / a)}_")
                    }
                    abs(delta) <= eps -> {
                        val x = -b / (2 * a)
                        appendLine("Vì `Δ = 0`, phương trình có **nghiệm kép**:")
                        appendLine("- **x₁ = x₂ = ${formatNumber(x)}**")
                    }
                    else -> {
                        val real = -b / (2 * a)
                        val imag = sqrt(-delta) / (2 * abs(a))
                        appendLine("Vì `Δ < 0`, phương trình **vô nghiệm thực** (trên ℝ).")
                        appendLine("Trên tập số phức ℂ, có 2 nghiệm phức liên hợp:")
                        appendLine("- **z₁ = ${formatNumber(real)} - ${formatNumber(imag)}i**")
                        appendLine("- **z₂ = ${formatNumber(real)} + ${formatNumber(imag)}i**")
                    }
                }
            }
        }.trim()
    }

    private fun parsePolyUpToDegree2(side: String): DoubleArray? {
        val coeffs = DoubleArray(3) // [c, b, a]
        val normalized = side.replace("*", "")
        val termRegex = Regex("([+-]?(?:\\d+(?:\\.\\d+)?(?:x(?:\\^\\d+)?)?|x(?:\\^\\d+)?))")
        val matches = termRegex.findAll(normalized).filter { it.value.isNotEmpty() }.toList()
        if (matches.joinToString("") { it.value } != normalized) return null

        for (m in matches) {
            val t = m.value
            if (!t.contains('x')) {
                coeffs[0] += t.toDoubleOrNull() ?: return null
            } else {
                val xIdx = t.indexOf('x')
                val coeffStr = t.substring(0, xIdx)
                val c = when (coeffStr) {
                    "", "+" -> 1.0
                    "-" -> -1.0
                    else -> coeffStr.toDoubleOrNull() ?: return null
                }
                val degree = if (xIdx == t.lastIndex) {
                    1
                } else {
                    val rest = t.substring(xIdx + 1)
                    if (!rest.startsWith("^")) return null
                    rest.substring(1).toIntOrNull() ?: return null
                }
                if (degree !in 0..2) return null
                coeffs[degree] += c
            }
        }
        return coeffs
    }

    private fun tryPolynomialDerivative(expr: String): String? {
        val normalized = expr.lowercase().replace("*", "")
        val termRegex = Regex("([+-]?(?:\\d+(?:\\.\\d+)?(?:x(?:\\^\\d+)?)?|x(?:\\^\\d+)?))")
        val matches = termRegex.findAll(normalized).filter { it.value.isNotEmpty() }.toList()
        if (matches.isEmpty() || matches.joinToString("") { it.value } != normalized) return null

        val derivedTerms = mutableListOf<String>()
        val steps = mutableListOf<String>()
        for (m in matches) {
            val t = m.value
            if (!t.contains('x')) {
                steps.add("`($t)' = 0`")
            } else {
                val xIdx = t.indexOf('x')
                val coeffStr = t.substring(0, xIdx)
                val c = when (coeffStr) {
                    "", "+" -> 1.0
                    "-" -> -1.0
                    else -> coeffStr.toDoubleOrNull() ?: return null
                }
                val deg = if (xIdx == t.lastIndex) 1 else t.substring(xIdx + 2).toIntOrNull() ?: return null
                val newC = c * deg
                val newDeg = deg - 1
                val formattedTerm = when (newDeg) {
                    0 -> formatNumber(newC)
                    1 -> "${formatCoeff(newC)}x"
                    else -> "${formatCoeff(newC)}x^$newDeg"
                }
                steps.add("`($t)' = $formattedTerm`")
                if (abs(newC) > 1e-10) {
                    derivedTerms.add(if (derivedTerms.isNotEmpty() && newC > 0) "+ $formattedTerm" else formattedTerm.replace("-", "- ").trim())
                }
            }
        }
        val result = if (derivedTerms.isEmpty()) "0" else derivedTerms.joinToString(" ")
        return buildString {
            appendLine("### Tính đạo hàm đa thức")
            appendLine("Áp dụng công thức `(xⁿ)' = n·xⁿ⁻¹` và `(C)' = 0`:")
            steps.forEach { appendLine("- $it") }
            appendLine()
            appendLine("```")
            appendLine("y' = $result")
            appendLine("```")
        }.trim()
    }

    private fun formatCoeff(c: Double): String = when {
        abs(c - 1.0) < 1e-10 -> ""
        abs(c + 1.0) < 1e-10 -> "-"
        else -> formatNumber(c)
    }

    private fun formatPoly(a: Double, b: Double, c: Double): String {
        val parts = mutableListOf<String>()
        if (abs(a) > 1e-10) parts.add("${formatCoeff(a)}x²")
        if (abs(b) > 1e-10) {
            val sign = if (parts.isEmpty()) (if (b < 0) "-" else "") else (if (b < 0) " - " else " + ")
            val mag = abs(b)
            parts.add("$sign${if (abs(mag - 1.0) < 1e-10) "" else formatNumber(mag)}x")
        }
        if (abs(c) > 1e-10 || parts.isEmpty()) {
            val sign = if (parts.isEmpty()) (if (c < 0) "-" else "") else (if (c < 0) " - " else " + ")
            parts.add("$sign${formatNumber(abs(c))}")
        }
        return parts.joinToString("")
    }

    private fun extractNumericExpression(input: String): String? {
        val stripped = input
            .replace(Regex("(?i)(tính|tinh|bằng bao nhiêu|bang bao nhieu|kết quả|ket qua|\\?|=)"), " ")
            .trim()
        val hasOperatorOrFunc = stripped.any { it in "+-*/^!" } ||
            Regex("(?i)\\b(sqrt|sin|cos|tan|log|ln|abs)\\b").containsMatchIn(stripped)
        if (!hasOperatorOrFunc) return null
        val allowed = Regex("^[0-9.+\\-*/^()%!°\\s]+$|(?i)^[0-9.+\\-*/^()%!°\\s(sqrt)(sin)(cos)(tan)(log)(ln)(abs)(pi)(e)]+$")
        if (!allowed.matches(stripped)) return null
        // Must contain at least one digit
        if (stripped.none { it.isDigit() }) return null
        return stripped.replace(Regex("\\s+"), "")
    }

    private fun gcd(a: Long, b: Long): Long {
        var x = a
        var y = b
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return x
    }

    private fun primeFactors(n: Long): LinkedHashMap<Long, Int> {
        val map = LinkedHashMap<Long, Int>()
        var rem = n
        var d = 2L
        while (d * d <= rem) {
            while (rem % d == 0L) {
                map[d] = (map[d] ?: 0) + 1
                rem /= d
            }
            d = if (d == 2L) 3L else d + 2L
        }
        if (rem > 1L) map[rem] = (map[rem] ?: 0) + 1
        return map
    }

    private fun factorial(n: Int): Double {
        var r = 1.0
        for (i in 2..n) r *= i
        return r
    }

    private fun permutation(n: Int, k: Int): Long {
        var r = 1L
        for (i in 0 until k) r *= (n - i)
        return r
    }

    private fun combination(n: Int, k: Int): Long {
        val kk = minOf(k, n - k)
        var r = 1L
        for (i in 1..kk) {
            r = r * (n - kk + i) / i
        }
        return r
    }

    fun formatNumber(value: Double): String {
        if (abs(value) < 1e-10) return "0"
        val roundedLong = value.toLong()
        if (abs(value - roundedLong) < 1e-9 && abs(value) < 1e15) {
            return roundedLong.toString()
        }
        return BigDecimal.valueOf(value)
            .setScale(6, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    /**
     * Recursive-descent parser supporting +, -, *, /, ^, %, !, parentheses, constants (pi, e),
     * degree suffix (°), and scientific functions (sqrt, sin, cos, tan, log, ln, abs).
     */
    private class ExpressionParser(private val s: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < s.length) s[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < s.length) throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (abs(d) < 1e-15) throw ArithmeticException("Chia cho 0")
                        x / d
                    }
                    eat('%'.code) -> x % parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            when {
                eat('('.code) -> {
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
                }
                ch in '0'.code..'9'.code || ch == '.'.code -> {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = s.substring(startPos, pos).toDouble()
                }
                ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code -> {
                    while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                    val name = s.substring(startPos, pos).lowercase()
                    x = when (name) {
                        "pi" -> PI
                        "e" -> kotlin.math.E
                        else -> {
                            val arg = parseFactor()
                            when (name) {
                                "sqrt" -> sqrt(arg)
                                "abs" -> abs(arg)
                                "sin" -> sin(arg)
                                "cos" -> cos(arg)
                                "tan" -> tan(arg)
                                "log" -> log10(arg)
                                "ln" -> ln(arg)
                                else -> throw IllegalArgumentException("Unknown function: $name")
                            }
                        }
                    }
                }
                else -> throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            }

            if (eat('°'.code)) x = Math.toRadians(x)
            if (eat('!'.code)) {
                val n = x.toInt()
                if (n < 0 || n > 170) throw IllegalArgumentException("Invalid factorial")
                x = factorial(n)
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
