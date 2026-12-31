package com.noctuasilens.calculadora.ui.converter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noctuasilens.calculadora.domain.UnitAndFinanceEngine
import com.noctuasilens.calculadora.domain.UnitAndFinanceEngine.UnitCategory
import com.noctuasilens.calculadora.domain.model.CifraLanguage
import com.noctuasilens.calculadora.ui.i18n.LocalCifraLanguage
import com.noctuasilens.calculadora.ui.i18n.ctr
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaGroupedSurface
import com.noctuasilens.core.design.designsystem.NoctuaMonoFontFamily
import com.noctuasilens.core.design.designsystem.NoctuaPanel
import com.noctuasilens.core.design.designsystem.NoctuaSectionHeader
import com.noctuasilens.core.design.designsystem.NoctuaSegmentedFilter
import com.noctuasilens.core.design.designsystem.NoctuaSurfaceDivider
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics
import java.math.BigDecimal

@Composable
fun ConverterFinanceScreen(
    modifier: Modifier = Modifier
) {
    val haptics = rememberNoctuaHaptics()
    var subTab by remember { mutableIntStateOf(0) } // 0 = Units, 1 = Finance

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NoctuaSegmentedFilter(
            options = listOf(
                ctr("Unidades", "Units"),
                ctr("Finanzas", "Finance")
            ),
            selectedIndex = subTab,
            onOptionSelected = {
                haptics.subtlePress()
                subTab = it
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (subTab == 0) {
            UnitConverterSection()
        } else {
            FinanceSection()
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun UnitConverterSection() {
    val colors = NoctuaThemeTokens.colors
    val shapes = NoctuaThemeTokens.shapes
    val language = LocalCifraLanguage.current
    val haptics = rememberNoctuaHaptics()

    val categories = remember { UnitCategory.entries }
    var selectedCategory by remember { mutableStateOf(UnitCategory.LENGTH) }
    val units = remember(selectedCategory) { UnitAndFinanceEngine.unitsFor(selectedCategory) }
    var fromIndex by remember(selectedCategory) { mutableIntStateOf(2.coerceAtMost(units.lastIndex)) }
    var toIndex by remember(selectedCategory) { mutableIntStateOf(3.coerceAtMost(units.lastIndex)) }
    var inputText by remember { mutableStateOf("1") }

    val fromUnit = units.getOrElse(fromIndex) { units.first() }
    val toUnit = units.getOrElse(toIndex) { units.last() }

    val parsedInput = remember(inputText) {
        inputText.trim().replace(",", ".").toBigDecimalOrNull()
    }
    val converted = remember(parsedInput, fromUnit, toUnit) {
        if (parsedInput == null) null
        else runCatching { UnitAndFinanceEngine.convertUnit(parsedInput, fromUnit, toUnit) }.getOrNull()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Category chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                val active = cat == selectedCategory
                Surface(
                    modifier = Modifier
                        .clip(shapes.indicator)
                        .clickable {
                            haptics.subtlePress()
                            selectedCategory = cat
                        },
                    shape = shapes.indicator,
                    color = if (active) colors.primary.copy(alpha = 0.16f) else colors.surface,
                    border = BorderStroke(1.dp, if (active) colors.primary else colors.border)
                ) {
                    Text(
                        text = if (language == CifraLanguage.EN) cat.labelEn else cat.labelEs,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (active) colors.primary else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Input & Result Panel
        NoctuaPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = {
                        Text("${fromUnit.symbol} · ${if (language == CifraLanguage.EN) fromUnit.labelEn else fromUnit.labelEs}")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedLabelColor = colors.primary,
                        unfocusedLabelColor = colors.textSecondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (converted != null) {
                            "${UnitAndFinanceEngine.formatDecimal(converted)} ${toUnit.symbol}"
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = NoctuaMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.primary,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            haptics.subtlePress()
                            val tmp = fromIndex
                            fromIndex = toIndex
                            toIndex = tmp
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = ctr("Intercambiar", "Swap"),
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // From Unit selector
        NoctuaSectionHeader(title = ctr("Desde", "From"))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            units.forEachIndexed { idx, u ->
                val active = idx == fromIndex
                UnitChip(label = u.symbol, active = active) {
                    haptics.subtlePress()
                    fromIndex = idx
                }
            }
        }

        // To Unit selector
        NoctuaSectionHeader(title = ctr("Hacia", "To"))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            units.forEachIndexed { idx, u ->
                val active = idx == toIndex
                UnitChip(label = u.symbol, active = active) {
                    haptics.subtlePress()
                    toIndex = idx
                }
            }
        }

        // Quick table of all equivalents
        if (parsedInput != null) {
            NoctuaSectionHeader(title = ctr("Equivalencias exactas", "Exact equivalents"))
            NoctuaGroupedSurface {
                units.forEachIndexed { idx, target ->
                    if (idx > 0) NoctuaSurfaceDivider()
                    val valOut = runCatching {
                        UnitAndFinanceEngine.convertUnit(parsedInput, fromUnit, target)
                    }.getOrNull()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.subtlePress()
                                toIndex = idx
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (language == CifraLanguage.EN) target.labelEn else target.labelEs,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = valOut?.let { "${UnitAndFinanceEngine.formatDecimal(it, 6)} ${target.symbol}" } ?: "—",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = NoctuaMonoFontFamily,
                                fontWeight = if (idx == toIndex) FontWeight.Bold else FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (idx == toIndex) colors.primary else colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitChip(label: String, active: Boolean, onClick: () -> Unit) {
    val colors = NoctuaThemeTokens.colors
    val shapes = NoctuaThemeTokens.shapes
    Surface(
        modifier = Modifier
            .clip(shapes.control)
            .clickable(onClick = onClick),
        shape = shapes.control,
        color = if (active) colors.primary else colors.surface,
        border = BorderStroke(1.dp, if (active) colors.primary else colors.border)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = NoctuaMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = if (active) colors.background else colors.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun FinanceSection() {
    val haptics = rememberNoctuaHaptics()
    var finMode by remember { mutableIntStateOf(0) } // 0 = Compound, 1 = Loan, 2 = Discount/Tax/Tip

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NoctuaSegmentedFilter(
            options = listOf(
                ctr("Interés", "Compound"),
                ctr("Préstamo", "Loan"),
                ctr("IVA/Propina", "Tax & Tip")
            ),
            selectedIndex = finMode,
            onOptionSelected = {
                haptics.subtlePress()
                finMode = it
            },
            modifier = Modifier.fillMaxWidth()
        )

        when (finMode) {
            0 -> CompoundInterestCard()
            1 -> LoanAmortizationCard()
            else -> DiscountTaxTipCard()
        }
    }
}

@Composable
private fun CompoundInterestCard() {
    val colors = NoctuaThemeTokens.colors
    var principalStr by remember { mutableStateOf("10000") }
    var rateStr by remember { mutableStateOf("8") }
    var yearsStr by remember { mutableStateOf("10") }
    var compStr by remember { mutableStateOf("12") }

    val result = remember(principalStr, rateStr, yearsStr, compStr) {
        val p = principalStr.toBigDecimalOrNull()
            ?.takeIf { it.abs() <= UnitAndFinanceEngine.MAX_FINANCIAL_MAGNITUDE }
            ?: return@remember null
        val r = rateStr.toBigDecimalOrNull()
            ?.takeIf { it.abs() <= UnitAndFinanceEngine.MAX_FINANCIAL_MAGNITUDE }
            ?: return@remember null
        val y = yearsStr.toIntOrNull()?.coerceIn(0, 100) ?: return@remember null
        val n = compStr.toIntOrNull()?.coerceIn(1, 365) ?: return@remember null
        runCatching { UnitAndFinanceEngine.calculateCompoundInterest(p, r, y, n) }.getOrNull()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NoctuaPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinanceField(
                        value = principalStr,
                        onValueChange = { principalStr = it },
                        label = ctr("Capital inicial", "Principal"),
                        modifier = Modifier.weight(1f)
                    )
                    FinanceField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = ctr("Tasa anual %", "Annual rate %"),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinanceField(
                        value = yearsStr,
                        onValueChange = { yearsStr = it },
                        label = ctr("Años", "Years"),
                        modifier = Modifier.weight(1f)
                    )
                    FinanceField(
                        value = compStr,
                        onValueChange = { compStr = it },
                        label = ctr("Cap./año", "Comp./year"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (result != null) {
            NoctuaGroupedSurface {
                FinanceResultRow(
                    label = ctr("Monto final", "Final amount"),
                    value = UnitAndFinanceEngine.formatMoney(result.finalAmount),
                    highlight = true
                )
                NoctuaSurfaceDivider()
                FinanceResultRow(
                    label = ctr("Interés ganado", "Total interest"),
                    value = UnitAndFinanceEngine.formatMoney(result.totalInterest)
                )
                NoctuaSurfaceDivider()
                FinanceResultRow(
                    label = ctr("Tasa efectiva anual (TEA)", "Effective annual rate"),
                    value = "${result.effectiveAnnualRatePct.toPlainString()}%",
                    muted = true
                )
            }
        }
    }
}

@Composable
private fun LoanAmortizationCard() {
    val colors = NoctuaThemeTokens.colors
    var principalStr by remember { mutableStateOf("15000") }
    var rateStr by remember { mutableStateOf("12") }
    var monthsStr by remember { mutableStateOf("24") }

    val result = remember(principalStr, rateStr, monthsStr) {
        val p = principalStr.toBigDecimalOrNull()
            ?.takeIf { it > BigDecimal.ZERO && it.abs() <= UnitAndFinanceEngine.MAX_FINANCIAL_MAGNITUDE }
            ?: return@remember null
        val r = rateStr.toBigDecimalOrNull()
            ?.takeIf { it >= BigDecimal.ZERO && it.abs() <= UnitAndFinanceEngine.MAX_FINANCIAL_MAGNITUDE }
            ?: return@remember null
        val m = monthsStr.toIntOrNull()?.coerceIn(1, 600) ?: return@remember null
        runCatching { UnitAndFinanceEngine.calculateLoanAmortization(p, r, m) }.getOrNull()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NoctuaPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FinanceField(
                    value = principalStr,
                    onValueChange = { principalStr = it },
                    label = ctr("Monto del préstamo", "Loan amount"),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinanceField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = ctr("Tasa anual %", "Annual rate %"),
                        modifier = Modifier.weight(1f)
                    )
                    FinanceField(
                        value = monthsStr,
                        onValueChange = { monthsStr = it },
                        label = ctr("Plazo (meses)", "Term (months)"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (result != null) {
            NoctuaGroupedSurface {
                FinanceResultRow(
                    label = ctr("Cuota mensual", "Monthly payment"),
                    value = UnitAndFinanceEngine.formatMoney(result.monthlyPayment),
                    highlight = true
                )
                NoctuaSurfaceDivider()
                FinanceResultRow(
                    label = ctr("Total intereses", "Total interest"),
                    value = UnitAndFinanceEngine.formatMoney(result.totalInterest)
                )
                NoctuaSurfaceDivider()
                FinanceResultRow(
                    label = ctr("Total pagado", "Total paid"),
                    value = UnitAndFinanceEngine.formatMoney(result.totalPayment)
                )
            }

            NoctuaSectionHeader(title = ctr("Tabla de amortización (inicio / fin)", "Amortization table (first / last)"))
            NoctuaGroupedSurface {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    TableHeaderCell("#", Modifier.weight(0.5f), TextAlign.Start)
                    TableHeaderCell(ctr("Capital", "Prin."), Modifier.weight(1f), TextAlign.End)
                    TableHeaderCell(ctr("Interés", "Int."), Modifier.weight(1f), TextAlign.End)
                    TableHeaderCell(ctr("Saldo", "Bal."), Modifier.weight(1.1f), TextAlign.End)
                }
                NoctuaSurfaceDivider()

                result.firstRows.forEach { row ->
                    AmortizationRowView(row)
                    NoctuaSurfaceDivider()
                }
                if (result.lastRows.isNotEmpty() && result.schedule.size > 6) {
                    Text(
                        text = "· · ·",
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                    NoctuaSurfaceDivider()
                }
                result.lastRows.forEachIndexed { idx, row ->
                    AmortizationRowView(row)
                    if (idx < result.lastRows.lastIndex) NoctuaSurfaceDivider()
                }
            }
        }
    }
}

@Composable
private fun AmortizationRowView(row: UnitAndFinanceEngine.AmortizationRow) {
    val colors = NoctuaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = "${row.month}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = NoctuaMonoFontFamily),
            color = colors.textSecondary,
            modifier = Modifier.weight(0.5f)
        )
        Text(
            text = UnitAndFinanceEngine.formatMoney(row.principalPaid),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = NoctuaMonoFontFamily, fontFeatureSettings = "tnum"),
            color = colors.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = UnitAndFinanceEngine.formatMoney(row.interestPaid),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = NoctuaMonoFontFamily, fontFeatureSettings = "tnum"),
            color = colors.warning,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = UnitAndFinanceEngine.formatMoney(row.remainingBalance),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = NoctuaMonoFontFamily, fontFeatureSettings = "tnum"),
            color = colors.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.1f)
        )
    }
}

@Composable
private fun TableHeaderCell(text: String, modifier: Modifier, align: TextAlign) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = NoctuaThemeTokens.colors.textSecondary,
        textAlign = align,
        modifier = modifier
    )
}

@Composable
private fun DiscountTaxTipCard() {
    var priceStr by remember { mutableStateOf("100") }
    var discountStr by remember { mutableStateOf("15") }
    var taxStr by remember { mutableStateOf("16") }
    var tipStr by remember { mutableStateOf("10") }

    val result = remember(priceStr, discountStr, taxStr, tipStr) {
        val price = priceStr.toBigDecimalOrNull()
            ?.takeIf { it.abs() <= UnitAndFinanceEngine.MAX_FINANCIAL_MAGNITUDE }
            ?: return@remember null
        val disc = if (discountStr.isBlank()) {
            BigDecimal.ZERO
        } else {
            discountStr.toBigDecimalOrNull()
                ?.takeIf { it.abs() <= UnitAndFinanceEngine.MAX_FINANCIAL_MAGNITUDE }
                ?: return@remember null
        }
        val tax = if (taxStr.isBlank()) {
            BigDecimal.ZERO
        } else {
            taxStr.toBigDecimalOrNull()
                ?.takeIf { it.abs() <= UnitAndFinanceEngine.MAX_FINANCIAL_MAGNITUDE }
                ?: return@remember null
        }
        val tip = if (tipStr.isBlank()) {
            BigDecimal.ZERO
        } else {
            tipStr.toBigDecimalOrNull()
                ?.takeIf { it.abs() <= UnitAndFinanceEngine.MAX_FINANCIAL_MAGNITUDE }
                ?: return@remember null
        }
        runCatching { UnitAndFinanceEngine.calculateDiscountTaxTip(price, disc, tax, tip) }.getOrNull()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NoctuaPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinanceField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = ctr("Precio base", "Base price"),
                        modifier = Modifier.weight(1f)
                    )
                    FinanceField(
                        value = discountStr,
                        onValueChange = { discountStr = it },
                        label = ctr("Descuento %", "Discount %"),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinanceField(
                        value = taxStr,
                        onValueChange = { taxStr = it },
                        label = ctr("IVA / Imp. %", "Tax / VAT %"),
                        modifier = Modifier.weight(1f)
                    )
                    FinanceField(
                        value = tipStr,
                        onValueChange = { tipStr = it },
                        label = ctr("Propina %", "Tip %"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (result != null) {
            NoctuaGroupedSurface {
                FinanceResultRow(
                    label = ctr("Total final", "Final total"),
                    value = UnitAndFinanceEngine.formatMoney(result.finalTotal),
                    highlight = true
                )
                NoctuaSurfaceDivider()
                FinanceResultRow(
                    label = ctr("Descuento ahorrado", "Discount saved"),
                    value = "-${UnitAndFinanceEngine.formatMoney(result.discountAmount)}"
                )
                NoctuaSurfaceDivider()
                FinanceResultRow(
                    label = ctr("Precio con descuento", "After discount"),
                    value = UnitAndFinanceEngine.formatMoney(result.discountedPrice)
                )
                NoctuaSurfaceDivider()
                FinanceResultRow(
                    label = ctr("IVA / Impuesto", "Tax / VAT"),
                    value = "+${UnitAndFinanceEngine.formatMoney(result.taxAmount)}"
                )
                NoctuaSurfaceDivider()
                FinanceResultRow(
                    label = ctr("Propina", "Tip"),
                    value = "+${UnitAndFinanceEngine.formatMoney(result.tipAmount)}"
                )
            }
        }
    }
}

@Composable
private fun FinanceField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = NoctuaThemeTokens.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.border,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.textSecondary
        ),
        modifier = modifier
    )
}

@Composable
private fun FinanceResultRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    muted: Boolean = false
) {
    val colors = NoctuaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (muted) colors.textSecondary else colors.textPrimary
        )
        Text(
            text = value,
            style = (if (highlight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge).copy(
                fontFamily = NoctuaMonoFontFamily,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) colors.primary else colors.textPrimary
        )
    }
}
