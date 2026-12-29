package com.noctuasilens.calculadora.ui.programmer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noctuasilens.calculadora.domain.ProgrammerEngine
import com.noctuasilens.calculadora.domain.ProgrammerEngine.BitwiseOp
import com.noctuasilens.calculadora.domain.ProgrammerEngine.NumberBase
import com.noctuasilens.calculadora.domain.ProgrammerEngine.WordSize
import com.noctuasilens.calculadora.ui.i18n.ctr
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaMonoFontFamily
import com.noctuasilens.core.design.designsystem.NoctuaPanel
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import com.noctuasilens.core.design.designsystem.NoctuaSegmentedFilter
import com.noctuasilens.core.design.designsystem.noctuaPressScale
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics

@Composable
fun ProgrammerScreen(
    modifier: Modifier = Modifier
) {
    val colors = NoctuaThemeTokens.colors
    val shapes = NoctuaThemeTokens.shapes
    val personality = NoctuaThemeTokens.personality
    val haptics = rememberNoctuaHaptics()

    var wordSize by remember { mutableStateOf(WordSize.BITS_32) }
    var activeBase by remember { mutableStateOf(NumberBase.DEC) }
    var signedDecimal by remember { mutableStateOf(true) }
    var currentValue by remember { mutableLongStateOf(0L) }
    var pendingOperand by remember { mutableStateOf<Long?>(null) }
    var pendingOp by remember { mutableStateOf<BitwiseOp?>(null) }
    var clearOnNextDigit by remember { mutableStateOf(false) }

    val wordSizes = remember { WordSize.entries }
    val baseOptions = remember { NumberBase.entries }

    fun applyMask(newSize: WordSize) {
        wordSize = newSize
        currentValue = ProgrammerEngine.maskValue(currentValue, newSize)
        pendingOperand = pendingOperand?.let { ProgrammerEngine.maskValue(it, newSize) }
    }

    fun appendSymbol(sym: String) {
        val raw = if (clearOnNextDigit) {
            clearOnNextDigit = false
            sym
        } else {
            val baseStr = ProgrammerEngine.formatRaw(currentValue, activeBase, wordSize, signedDecimal = false)
            if (baseStr == "0") sym else baseStr + sym
        }
        val parsed = ProgrammerEngine.parseInput(raw, activeBase, wordSize)
        if (parsed != null) {
            currentValue = parsed
        }
    }

    fun backspace() {
        val raw = ProgrammerEngine.formatRaw(currentValue, activeBase, wordSize, signedDecimal = false)
        val trimmed = raw.dropLast(1)
        currentValue = if (trimmed.isEmpty() || trimmed == "-") 0L
        else ProgrammerEngine.parseInput(trimmed, activeBase, wordSize) ?: 0L
    }

    fun toggleSign() {
        if (activeBase == NumberBase.DEC) {
            currentValue = ProgrammerEngine.maskValue(-currentValue, wordSize)
        }
    }

    fun applyBitwise(op: BitwiseOp) {
        if (op == BitwiseOp.NOT) {
            currentValue = ProgrammerEngine.applyNot(currentValue, wordSize)
            clearOnNextDigit = true
            return
        }
        val prev = pendingOperand
        val prevOp = pendingOp
        if (prev != null && prevOp != null && !clearOnNextDigit) {
            currentValue = ProgrammerEngine.applyBinaryOp(prev, currentValue, prevOp, wordSize)
        }
        pendingOperand = currentValue
        pendingOp = op
        clearOnNextDigit = true
    }

    fun evaluatePending() {
        val prev = pendingOperand
        val prevOp = pendingOp
        if (prev != null && prevOp != null) {
            currentValue = ProgrammerEngine.applyBinaryOp(prev, currentValue, prevOp, wordSize)
            pendingOperand = null
            pendingOp = null
            clearOnNextDigit = true
        }
    }

    fun isDigitEnabled(ch: String): Boolean {
        val valDigit = ch.toIntOrNull(16) ?: return false
        return valDigit < activeBase.radix
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Word size & signed/unsigned row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoctuaSegmentedFilter(
                options = listOf("64b", "32b", "16b", "8b"),
                selectedIndex = wordSizes.indexOf(wordSize),
                onOptionSelected = { idx ->
                    haptics.subtlePress()
                    applyMask(wordSizes[idx])
                },
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier
                    .clip(shapes.indicator)
                    .clickable {
                        haptics.subtlePress()
                        signedDecimal = !signedDecimal
                    },
                shape = shapes.indicator,
                color = if (signedDecimal) colors.primary.copy(alpha = 0.14f) else colors.surface,
                border = BorderStroke(1.dp, if (signedDecimal) colors.primary else colors.border)
            ) {
                Text(
                    text = if (signedDecimal) ctr("SIG", "SIG") else ctr("UNS", "UNS"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = NoctuaMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (signedDecimal) colors.primary else colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                )
            }
        }

        // Base Readouts Panel
        NoctuaPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pendingOp != null && pendingOperand != null) {
                    Text(
                        text = "${ProgrammerEngine.formatGrouped(pendingOperand!!, activeBase, wordSize, signedDecimal)} ${pendingOp!!.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = NoctuaMonoFontFamily),
                        color = colors.textSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                baseOptions.forEach { base ->
                    val isSelected = base == activeBase
                    val formatted = ProgrammerEngine.formatGrouped(currentValue, base, wordSize, signedDecimal)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.control)
                            .background(
                                if (isSelected) colors.primary.copy(alpha = 0.12f)
                                else colors.surface.copy(alpha = 0.01f)
                            )
                            .clickable {
                                haptics.subtlePress()
                                activeBase = base
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = base.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = NoctuaMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isSelected) colors.primary else colors.textSecondary
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                                .horizontalScroll(rememberScrollState()),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = NoctuaMonoFontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Bitwise Operations Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BitwiseOp.entries.forEach { op ->
                val isActive = pendingOp == op && clearOnNextDigit
                ProgKey(
                    label = op.label,
                    enabled = true,
                    accent = isActive,
                    modifier = Modifier.weight(1f),
                    heightDp = 42
                ) {
                    haptics.subtlePress()
                    applyBitwise(op)
                }
            }
        }

        // Interactive Padded Binary Readout (toggle low 16 bits in 8/16b or view all)
        NoctuaPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${wordSize.label} · ${ctr("BITS", "BITS")}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = NoctuaMonoFontFamily),
                    color = colors.textSecondary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = ProgrammerEngine.formatPaddedBinary(currentValue, wordSize),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = NoctuaMonoFontFamily,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.primary,
                        maxLines = 1
                    )
                }
            }
        }

        // Hex Keypad (A-F + 0-9 + Actions)
        val rows = listOf(
            listOf("A", "B", "C", "D", "E", "F"),
            listOf("7", "8", "9", "AC"),
            listOf("4", "5", "6", "DEL"),
            listOf("1", "2", "3", "±"),
            listOf("0", "00", "FF", "=")
        )

        rows.forEachIndexed { rowIdx, rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowKeys.forEach { key ->
                    val enabled = when (key) {
                        "AC", "DEL", "=" -> true
                        "±" -> activeBase == NumberBase.DEC
                        "00" -> true
                        "FF" -> activeBase == NumberBase.HEX
                        else -> isDigitEnabled(key)
                    }
                    val isAccent = key == "="
                    val isDanger = key == "AC"
                    ProgKey(
                        label = key,
                        enabled = enabled,
                        accent = isAccent,
                        danger = isDanger,
                        modifier = Modifier.weight(1f),
                        heightDp = if (rowIdx == 0) 42 else 50
                    ) {
                        haptics.subtlePress()
                        when (key) {
                            "AC" -> {
                                currentValue = 0L
                                pendingOperand = null
                                pendingOp = null
                                clearOnNextDigit = false
                            }
                            "DEL" -> backspace()
                            "±" -> toggleSign()
                            "=" -> evaluatePending()
                            "00" -> {
                                appendSymbol("0")
                                appendSymbol("0")
                            }
                            "FF" -> {
                                appendSymbol("F")
                                appendSymbol("F")
                            }
                            else -> appendSymbol(key)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun ProgKey(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    danger: Boolean = false,
    heightDp: Int = 48,
    onClick: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val personality = NoctuaThemeTokens.personality
    val corner = when (personality) {
        NoctuaPersonality.CLASSIC -> 10.dp
        NoctuaPersonality.MANGA -> 3.dp
        NoctuaPersonality.TACTICAL -> 12.dp
    }
    val shape = RoundedCornerShape(corner)
    val bg = when {
        accent -> colors.primary
        !enabled -> colors.surface.copy(alpha = 0.35f)
        else -> colors.surface
    }
    val fg = when {
        accent -> colors.background
        danger -> colors.warning
        !enabled -> colors.textSecondary.copy(alpha = 0.35f)
        else -> colors.textPrimary
    }
    val borderCol = when {
        accent -> colors.primary
        personality == NoctuaPersonality.MANGA && enabled -> colors.textPrimary.copy(alpha = 0.45f)
        else -> colors.textSecondary.copy(alpha = if (enabled) 0.25f else 0.1f)
    }

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .noctuaPressScale(enabled = enabled, pressedScale = 0.94f)
            .clip(shape)
            .background(bg)
            .border(if (personality == NoctuaPersonality.MANGA) 1.5.dp else 1.dp, borderCol, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = NoctuaMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = fg,
            maxLines = 1
        )
    }
}
