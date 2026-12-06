package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FormulaMono

/**
 * Definition of a Casio-style symbol key with smart cursor placement after insertion.
 * [cursorOffsetFromEnd] = how many characters back from the end of [insertText] to place the cursor.
 */
data class CasioKey(
    val id: String,
    val label: String,
    val insertText: String,
    val cursorOffsetFromEnd: Int = 0,
    val accent: Boolean = false,
)

private val basicCasioKeys = listOf(
    CasioKey("frac", "a/b", "()/()", cursorOffsetFromEnd = 4, accent = true),
    CasioKey("sqrt", "√□", "√()", cursorOffsetFromEnd = 1, accent = true),
    CasioKey("cbrt", "∛□", "∛()", cursorOffsetFromEnd = 1, accent = true),
    CasioKey("sq", "x²", "²"),
    CasioKey("pow", "xⁿ", "^()", cursorOffsetFromEnd = 1, accent = true),
    CasioKey("sub", "xₙ", "_()", cursorOffsetFromEnd = 1),
    CasioKey("mul", "×", "×"),
    CasioKey("div", "÷", "÷"),
    CasioKey("pm", "±", "±"),
    CasioKey("parens", "( )", "()", cursorOffsetFromEnd = 1),
    CasioKey("eq", "=", " = "),
    CasioKey("var_x", "x", "x"),
    CasioKey("var_y", "y", "y"),
)

private val advancedCasioKeys = listOf(
    CasioKey("pi", "π", "π"),
    CasioKey("delta", "Δ", "Δ"),
    CasioKey("le", "≤", " ≤ "),
    CasioKey("ge", "≥", " ≥ "),
    CasioKey("ne", "≠", " ≠ "),
    CasioKey("approx", "≈", " ≈ "),
    CasioKey("arrow", "→", " → "),
    CasioKey("deg", "°", "°"),
    CasioKey("inf", "∞", "∞"),
    CasioKey("sin", "sin", "sin()", cursorOffsetFromEnd = 1),
    CasioKey("cos", "cos", "cos()", cursorOffsetFromEnd = 1),
    CasioKey("tan", "tan", "tan()", cursorOffsetFromEnd = 1),
    CasioKey("log", "log", "log()", cursorOffsetFromEnd = 1),
    CasioKey("ln", "ln", "ln()", cursorOffsetFromEnd = 1),
    CasioKey("int", "∫", "∫_{}^{}", cursorOffsetFromEnd = 4),
    CasioKey("sum", "∑", "∑_{}^{}", cursorOffsetFromEnd = 4),
    CasioKey("sub2", "₂", "₂"),
    CasioKey("sub3", "₃", "₃"),
    CasioKey("sub4", "₄", "₄"),
)

private fun shouldShowMathPreview(input: String): Boolean {
    val trimmed = input.trim()
    if (trimmed.length < 2 || trimmed.length > 100) return false
    return listOf("/", "√", "∛", "^", "_", "sqrt(", "\\frac", "\\sqrt", "∫", "∑", "²", "³", "±", "Δ", "π")
        .any { it in trimmed }
}

/**
 * Collapsible Casio fx-style math symbol keypad docked above the chat composer,
 * complete with a live Natural-V.P.A.M. formula preview strip.
 */
@Composable
fun CasioSymbolKeypad(
    currentInput: String,
    onInsertKey: (CasioKey) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .testTag("casio_symbol_keypad"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Header + Close & Backspace controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bàn phím Casio fx · Ký hiệu toán",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBackspace,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("casio_backspace_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                            contentDescription = "Xóa 1 ký tự",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("casio_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Đóng bàn phím Casio",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Live Casio Natural Display preview when typing math
            if (shouldShowMathPreview(currentInput)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CasioMathBlock(
                            expression = currentInput,
                            color = MaterialTheme.colorScheme.onSurface,
                            baseFontSize = 15.sp,
                        )
                    }
                }
            }

            // Row 1: Core Casio operators (fractions, roots, powers, × ÷ ±)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(basicCasioKeys, key = { it.id }) { key ->
                    CasioKeyButton(
                        key = key,
                        onClick = { onInsertKey(key) },
                    )
                }
            }

            // Row 2: Greek symbols, inequalities, trig, log, calculus, chemistry subscripts
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(advancedCasioKeys, key = { it.id }) { key ->
                    CasioKeyButton(
                        key = key,
                        onClick = { onInsertKey(key) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CasioKeyButton(
    key: CasioKey,
    onClick: () -> Unit,
) {
    val bg = if (key.accent) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val fg = if (key.accent) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (key.accent) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .height(40.dp)
            .widthIn(min = 44.dp)
            .testTag("casio_key_${key.id}"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Text(
                text = key.label,
                color = fg,
                fontFamily = FormulaMono,
                fontSize = 14.sp,
                fontWeight = if (key.accent) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}
