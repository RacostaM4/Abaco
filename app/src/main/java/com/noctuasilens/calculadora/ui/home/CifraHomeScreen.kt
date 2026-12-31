package com.noctuasilens.calculadora.ui.home

import android.widget.Toast
import com.noctuasilens.core.security.SensitiveClipboardHelper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noctuasilens.calculadora.domain.model.AbacoMode
import com.noctuasilens.calculadora.domain.model.AngleMode
import com.noctuasilens.calculadora.ui.converter.ConverterFinanceScreen
import com.noctuasilens.calculadora.ui.graph.FunctionGrapherScreen
import com.noctuasilens.calculadora.ui.i18n.LocalCifraLanguage
import com.noctuasilens.calculadora.ui.i18n.ctr
import com.noctuasilens.calculadora.ui.i18n.mathErrorLabel
import com.noctuasilens.calculadora.ui.programmer.ProgrammerScreen
import com.noctuasilens.calculadora.ui.viewmodel.CifraUiState
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaHalftoneBackground
import com.noctuasilens.core.design.designsystem.NoctuaMonoFontFamily
import com.noctuasilens.core.design.designsystem.NoctuaPanel
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import com.noctuasilens.core.design.designsystem.noctuaHardShadow
import com.noctuasilens.core.design.designsystem.noctuaPressScale
import com.noctuasilens.core.design.designsystem.noctuaSpotlightTarget
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics

private enum class CalcKeyStyle {
    DIGIT,
    OPERATOR,
    ACTION,
    EQUALS,
    SCIENTIFIC
}

@Composable
fun CifraHomeScreen(
    uiState: CifraUiState,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (String) -> Unit,
    onPercent: () -> Unit,
    onSmartParen: () -> Unit,
    onFunction: (String) -> Unit,
    onSymbol: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Boolean,
    onCopyResult: () -> String,
    onToggleScientific: () -> Unit,
    onToggleAngleMode: () -> Unit,
    onSelectMode: (AbacoMode) -> Unit = {},
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctuaThemeTokens.colors
    val shapes = NoctuaThemeTokens.shapes
    val personality = NoctuaThemeTokens.personality
    val haptics = rememberNoctuaHaptics()
    val context = LocalContext.current
    val language = LocalCifraLanguage.current

    val exprScroll = rememberScrollState()
    LaunchedEffect(uiState.expression) {
        exprScroll.scrollTo(exprScroll.maxValue)
    }

    val errorMessage = uiState.errorType?.let { mathErrorLabel(it, language) }
    val canCopy = uiState.expression.isNotEmpty() && uiState.errorType == null
    val copiedToast = ctr("Resultado copiado", "Result copied")

    NoctuaHalftoneBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Quiet Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ábaco",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                    if (uiState.activeMode == AbacoMode.SCIENTIFIC || uiState.activeMode == AbacoMode.BASIC && uiState.settings.scientificExpanded) {
                        AngleModePill(
                            angleMode = uiState.settings.angleMode,
                            onClick = {
                                haptics.subtlePress()
                                onToggleAngleMode()
                            }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.subtlePress()
                            onOpenHistory()
                        },
                        modifier = Modifier.noctuaSpotlightTarget("cifra_history")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = ctr("Historial", "History"),
                            tint = colors.textSecondary
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.subtlePress()
                            onOpenSettings()
                        },
                        modifier = Modifier.noctuaSpotlightTarget("cifra_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = ctr("Ajustes", "Settings"),
                            tint = colors.textSecondary
                        )
                    }
                }
            }

            // Mode selector strip (Basic / Sci / Prog / Conv+Fin / Graph)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val modes = listOf(
                    AbacoMode.BASIC to ctr("Básica", "Basic"),
                    AbacoMode.SCIENTIFIC to ctr("Científica", "Sci"),
                    AbacoMode.PROGRAMMER to ctr("Prog 64b", "Prog"),
                    AbacoMode.CONVERTER_FINANCE to ctr("Conv+Fin", "Conv+Fin"),
                    AbacoMode.GRAPH to ctr("Gráfica", "Graph")
                )
                modes.forEach { (mode, label) ->
                    val selected = uiState.activeMode == mode
                    Surface(
                        modifier = Modifier
                            .noctuaPressScale(pressedScale = 0.95f)
                            .clip(shapes.indicator)
                            .clickable {
                                haptics.subtlePress()
                                onSelectMode(mode)
                            },
                        shape = shapes.indicator,
                        color = if (selected) colors.primary else colors.surface,
                        border = BorderStroke(
                            width = if (personality == NoctuaPersonality.MANGA) 1.5.dp else 1.dp,
                            color = if (selected) colors.primary else colors.border
                        )
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) colors.background else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            when (uiState.activeMode) {
                AbacoMode.PROGRAMMER -> {
                    ProgrammerScreen(modifier = Modifier.weight(1f))
                }
                AbacoMode.CONVERTER_FINANCE -> {
                    ConverterFinanceScreen(modifier = Modifier.weight(1f))
                }
                AbacoMode.GRAPH -> {
                    FunctionGrapherScreen(modifier = Modifier.weight(1f))
                }
                AbacoMode.BASIC, AbacoMode.SCIENTIFIC -> {

            // 2. Generous Tabular-Nums Display Panel
            NoctuaPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 148.dp)
                    .noctuaSpotlightTarget("cifra_display")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top action bar inside display: Copy Result pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.settings.scientificExpanded) {
                                uiState.settings.angleMode.name
                            } else {
                                "DECIMAL128"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = NoctuaMonoFontFamily,
                                letterSpacing = 0.8.sp
                            ),
                            color = colors.textMuted
                        )

                        Surface(
                            modifier = Modifier
                                .noctuaSpotlightTarget("cifra_copy")
                                .noctuaPressScale(enabled = canCopy, pressedScale = 0.94f)
                                .clip(shapes.pill)
                                .clickable(enabled = canCopy) {
                                    val value = onCopyResult()
                                    if (value.isNotEmpty()) {
                                        SensitiveClipboardHelper.copySensitive(
                                            context = context,
                                            label = "Ábaco",
                                            secret = value
                                        )
                                        haptics.securityConfirm()
                                        Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                                    }
                                },
                            shape = shapes.pill,
                            color = if (canCopy) colors.primarySubtle else colors.surfaceElevated,
                            border = BorderStroke(
                                width = if (personality == NoctuaPersonality.MANGA) 1.5.dp else 1.dp,
                                color = if (canCopy) colors.primary.copy(alpha = 0.55f) else colors.border
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = ctr("Copiar resultado", "Copy result"),
                                    tint = if (canCopy) colors.primary else colors.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = ctr("Copiar", "Copy"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canCopy) colors.primary else colors.textMuted
                                )
                            }
                        }
                    }

                    // Bottom-aligned expression + live preview
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val displayExpr = uiState.expression.ifEmpty { "0" }
                        val exprFontSize = when {
                            displayExpr.length > 22 -> 28.sp
                            displayExpr.length > 15 -> 34.sp
                            displayExpr.length > 10 -> 40.sp
                            else -> 48.sp
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(exprScroll),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = displayExpr,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = NoctuaMonoFontFamily,
                                    fontSize = exprFontSize,
                                    lineHeight = (exprFontSize.value + 6).sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (uiState.errorType != null) colors.danger else colors.textPrimary,
                                maxLines = 1,
                                textAlign = TextAlign.End
                            )
                        }

                        val subText = when {
                            errorMessage != null -> errorMessage
                            uiState.previewResult.isNotEmpty() -> "= ${uiState.previewResult}"
                            else -> ""
                        }

                        Text(
                            text = subText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = if (errorMessage != null) MaterialTheme.typography.bodyMedium.fontFamily else NoctuaMonoFontFamily,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Medium
                            ),
                            color = if (errorMessage != null) colors.danger else colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 28.dp)
                        )
                    }
                }
            }

            // 3. 1-Tap Basic / Scientific Toggle Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .noctuaSpotlightTarget("cifra_scientific"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .noctuaPressScale(pressedScale = 0.96f)
                        .clip(shapes.pill)
                        .clickable {
                            haptics.subtlePress()
                            onToggleScientific()
                        },
                    shape = shapes.pill,
                    color = if (uiState.settings.scientificExpanded) colors.primarySubtle else colors.surface,
                    border = BorderStroke(
                        width = if (personality == NoctuaPersonality.MANGA) 1.5.dp else 1.dp,
                        color = if (uiState.settings.scientificExpanded) colors.primary else colors.border
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (uiState.settings.scientificExpanded) {
                                ctr("Científica", "Scientific")
                            } else {
                                ctr("Básica · Científica", "Basic · Scientific")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (uiState.settings.scientificExpanded) colors.primary else colors.textSecondary
                        )
                        Icon(
                            imageVector = if (uiState.settings.scientificExpanded) {
                                Icons.Rounded.KeyboardArrowDown
                            } else {
                                Icons.Rounded.KeyboardArrowUp
                            },
                            contentDescription = null,
                            tint = if (uiState.settings.scientificExpanded) colors.primary else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (uiState.settings.scientificExpanded) {
                    AngleModePill(
                        angleMode = uiState.settings.angleMode,
                        onClick = {
                            haptics.subtlePress()
                            onToggleAngleMode()
                        }
                    )
                }
            }

            // 4. Collapsible Scientific Keys Row Grid
            AnimatedVisibility(
                visible = uiState.settings.scientificExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcKey("sin", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onFunction("sin")
                        }
                        CalcKey("cos", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onFunction("cos")
                        }
                        CalcKey("tan", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onFunction("tan")
                        }
                        CalcKey("ln", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onFunction("ln")
                        }
                        CalcKey("log", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onFunction("log")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcKey("√", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onSymbol("√")
                        }
                        CalcKey("^", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onOperator("^")
                        }
                        CalcKey("π", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onSymbol("π")
                        }
                        CalcKey("e", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onSymbol("e")
                        }
                        CalcKey("!", CalcKeyStyle.SCIENTIFIC, Modifier.weight(1f)) {
                            haptics.subtlePress(); onSymbol("!")
                        }
                    }
                }
            }

            // 5. Primary Thumb-Zone Keypad (all keys >= 56.dp tall)
            val keySpacing = 10.dp
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keySpacing)
                ) {
                    CalcKey("AC", CalcKeyStyle.ACTION, Modifier.weight(1f), isDanger = true) {
                        haptics.subtlePress(); onClear()
                    }
                    CalcKey("( )", CalcKeyStyle.ACTION, Modifier.weight(1f)) {
                        haptics.subtlePress(); onSmartParen()
                    }
                    CalcKey("%", CalcKeyStyle.ACTION, Modifier.weight(1f)) {
                        haptics.subtlePress(); onPercent()
                    }
                    CalcKey("÷", CalcKeyStyle.OPERATOR, Modifier.weight(1f)) {
                        haptics.subtlePress(); onOperator("÷")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keySpacing)
                ) {
                    CalcKey("7", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("7") }
                    CalcKey("8", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("8") }
                    CalcKey("9", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("9") }
                    CalcKey("×", CalcKeyStyle.OPERATOR, Modifier.weight(1f)) { haptics.subtlePress(); onOperator("×") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keySpacing)
                ) {
                    CalcKey("4", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("4") }
                    CalcKey("5", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("5") }
                    CalcKey("6", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("6") }
                    CalcKey("−", CalcKeyStyle.OPERATOR, Modifier.weight(1f)) { haptics.subtlePress(); onOperator("−") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keySpacing)
                ) {
                    CalcKey("1", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("1") }
                    CalcKey("2", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("2") }
                    CalcKey("3", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("3") }
                    CalcKey("+", CalcKeyStyle.OPERATOR, Modifier.weight(1f)) { haptics.subtlePress(); onOperator("+") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keySpacing)
                ) {
                    CalcKey("0", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDigit("0") }
                    CalcKey(".", CalcKeyStyle.DIGIT, Modifier.weight(1f)) { haptics.subtlePress(); onDecimal() }
                    CalcIconKey(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = ctr("Borrar", "Backspace"),
                        modifier = Modifier.weight(1f)
                    ) {
                        haptics.subtlePress()
                        onBackspace()
                    }
                    CalcKey("=", CalcKeyStyle.EQUALS, Modifier.weight(1f)) {
                        val ok = onEvaluate()
                        if (ok) haptics.securityConfirm() else haptics.caution()
                    }
                }
            }
                }
            }
        }
    }
}

@Composable
private fun AngleModePill(
    angleMode: AngleMode,
    onClick: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val shapes = NoctuaThemeTokens.shapes
    Surface(
        modifier = Modifier
            .noctuaPressScale(pressedScale = 0.94f)
            .clip(shapes.pill)
            .clickable(onClick = onClick),
        shape = shapes.pill,
        color = colors.primarySubtle,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.6f))
    ) {
        Text(
            text = angleMode.name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = NoctuaMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = colors.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun CalcKey(
    label: String,
    style: CalcKeyStyle,
    modifier: Modifier = Modifier,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val personality = NoctuaThemeTokens.personality
    val surfaceStyle = NoctuaThemeTokens.surfaceStyle

    val keyCorner = when (personality) {
        NoctuaPersonality.CLASSIC -> 14.dp
        NoctuaPersonality.MANGA -> 4.dp
        NoctuaPersonality.TACTICAL -> 16.dp
    }
    val keyShape = RoundedCornerShape(keyCorner)
    val keyHeight = if (style == CalcKeyStyle.SCIENTIFIC) 48.dp else 62.dp

    val containerColor = when (style) {
        CalcKeyStyle.DIGIT -> colors.surface
        CalcKeyStyle.ACTION -> colors.surfaceElevated
        CalcKeyStyle.OPERATOR -> colors.primarySubtle
        CalcKeyStyle.EQUALS -> colors.primary
        CalcKeyStyle.SCIENTIFIC -> colors.surfaceElevated.copy(alpha = 0.85f)
    }

    val contentColor = when {
        isDanger -> colors.danger
        style == CalcKeyStyle.EQUALS -> colors.onPrimary
        style == CalcKeyStyle.OPERATOR -> colors.primary
        style == CalcKeyStyle.SCIENTIFIC -> colors.textSecondary
        else -> colors.textPrimary
    }

    val borderColor = when {
        personality == NoctuaPersonality.MANGA -> colors.border
        style == CalcKeyStyle.EQUALS && personality == NoctuaPersonality.TACTICAL -> colors.primary
        style == CalcKeyStyle.OPERATOR -> colors.primary.copy(alpha = 0.35f)
        else -> colors.border
    }

    val borderWidth = if (personality == NoctuaPersonality.MANGA) 2.dp else 1.dp

    val shadowModifier = if (surfaceStyle.hasHardShadow) {
        Modifier.noctuaHardShadow(
            offsetX = 2.dp,
            offsetY = 2.dp,
            cornerRadius = keyCorner,
            color = colors.border
        )
    } else {
        Modifier
    }

    val tacticalGlow = if (personality == NoctuaPersonality.TACTICAL && style == CalcKeyStyle.EQUALS) {
        Modifier.border(2.dp, colors.primary.copy(alpha = 0.45f), keyShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .height(keyHeight)
            .noctuaPressScale(pressedScale = 0.94f)
            .then(shadowModifier)
            .clip(keyShape)
            .background(containerColor)
            .border(borderWidth, borderColor, keyShape)
            .then(tacticalGlow)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val fontSize = when (style) {
            CalcKeyStyle.SCIENTIFIC -> 14.sp
            CalcKeyStyle.OPERATOR, CalcKeyStyle.EQUALS -> 26.sp
            CalcKeyStyle.ACTION -> 19.sp
            CalcKeyStyle.DIGIT -> 23.sp
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = if (style == CalcKeyStyle.DIGIT) NoctuaMonoFontFamily else MaterialTheme.typography.titleLarge.fontFamily,
                fontSize = fontSize,
                fontWeight = if (style == CalcKeyStyle.EQUALS || style == CalcKeyStyle.OPERATOR) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun CalcIconKey(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val personality = NoctuaThemeTokens.personality
    val surfaceStyle = NoctuaThemeTokens.surfaceStyle

    val keyCorner = when (personality) {
        NoctuaPersonality.CLASSIC -> 14.dp
        NoctuaPersonality.MANGA -> 4.dp
        NoctuaPersonality.TACTICAL -> 16.dp
    }
    val keyShape = RoundedCornerShape(keyCorner)

    val shadowModifier = if (surfaceStyle.hasHardShadow) {
        Modifier.noctuaHardShadow(
            offsetX = 2.dp,
            offsetY = 2.dp,
            cornerRadius = keyCorner,
            color = colors.border
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .height(62.dp)
            .noctuaPressScale(pressedScale = 0.94f)
            .then(shadowModifier)
            .clip(keyShape)
            .background(colors.surfaceElevated)
            .border(
                width = if (personality == NoctuaPersonality.MANGA) 2.dp else 1.dp,
                color = if (personality == NoctuaPersonality.MANGA) colors.border else colors.border,
                shape = keyShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textSecondary,
            modifier = Modifier.size(22.dp)
        )
    }
}
