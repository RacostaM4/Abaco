package com.noctuasilens.calculadora

import com.noctuasilens.calculadora.domain.UnitAndFinanceEngine
import com.noctuasilens.calculadora.domain.UnitAndFinanceEngine.UnitCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class UnitAndFinanceEngineTest {

    private fun unit(category: UnitCategory, id: String) =
        UnitAndFinanceEngine.unitsFor(category).first { it.id == id }

    @Test
    fun `converts length mass and speed accurately`() {
        val kmToM = UnitAndFinanceEngine.convertUnit(
            BigDecimal("2.5"),
            unit(UnitCategory.LENGTH, "km"),
            unit(UnitCategory.LENGTH, "m")
        )
        assertEquals("2500", UnitAndFinanceEngine.formatDecimal(kmToM))

        val inToCm = UnitAndFinanceEngine.convertUnit(
            BigDecimal("10"),
            unit(UnitCategory.LENGTH, "in"),
            unit(UnitCategory.LENGTH, "cm")
        )
        assertEquals("25.4", UnitAndFinanceEngine.formatDecimal(inToCm))

        val kgToLb = UnitAndFinanceEngine.convertUnit(
            BigDecimal("1"),
            unit(UnitCategory.MASS, "kg"),
            unit(UnitCategory.MASS, "lb")
        )
        assertEquals(2.20462, kgToLb.toDouble(), 0.0001)

        val msToKmh = UnitAndFinanceEngine.convertUnit(
            BigDecimal("10"),
            unit(UnitCategory.SPEED, "mps"),
            unit(UnitCategory.SPEED, "kmh")
        )
        assertEquals(36.0, msToKmh.toDouble(), 0.001)
    }

    @Test
    fun `converts temperature affine formulas accurately`() {
        val cToF = UnitAndFinanceEngine.convertUnit(
            BigDecimal("100"),
            unit(UnitCategory.TEMPERATURE, "c"),
            unit(UnitCategory.TEMPERATURE, "f")
        )
        assertEquals("212", UnitAndFinanceEngine.formatDecimal(cToF))

        val fToC = UnitAndFinanceEngine.convertUnit(
            BigDecimal("32"),
            unit(UnitCategory.TEMPERATURE, "f"),
            unit(UnitCategory.TEMPERATURE, "c")
        )
        assertEquals("0", UnitAndFinanceEngine.formatDecimal(fToC))

        val cToK = UnitAndFinanceEngine.convertUnit(
            BigDecimal("0"),
            unit(UnitCategory.TEMPERATURE, "c"),
            unit(UnitCategory.TEMPERATURE, "k")
        )
        assertEquals("273.15", UnitAndFinanceEngine.formatDecimal(cToK))
    }

    @Test
    fun `distinguishes decimal KB and binary KiB data units`() {
        val kbToB = UnitAndFinanceEngine.convertUnit(
            BigDecimal("1"),
            unit(UnitCategory.DATA, "kb"),
            unit(UnitCategory.DATA, "b")
        )
        val kibToB = UnitAndFinanceEngine.convertUnit(
            BigDecimal("1"),
            unit(UnitCategory.DATA, "kib"),
            unit(UnitCategory.DATA, "b")
        )
        assertEquals("1000", UnitAndFinanceEngine.formatDecimal(kbToB))
        assertEquals("1024", UnitAndFinanceEngine.formatDecimal(kibToB))

        val gibToMib = UnitAndFinanceEngine.convertUnit(
            BigDecimal("1"),
            unit(UnitCategory.DATA, "gib"),
            unit(UnitCategory.DATA, "mib")
        )
        assertEquals("1024", UnitAndFinanceEngine.formatDecimal(gibToMib))
    }

    @Test
    fun `calculates compound interest accurately`() {
        val result = UnitAndFinanceEngine.calculateCompoundInterest(
            principal = BigDecimal("1000"),
            annualRatePct = BigDecimal("10"),
            years = 2,
            compoundsPerYear = 1
        )
        assertEquals("1210.00", result.finalAmount.toPlainString())
        assertEquals("210.00", result.totalInterest.toPlainString())
    }

    @Test
    fun `calculates loan amortization table terminating at zero balance`() {
        val loan = UnitAndFinanceEngine.calculateLoanAmortization(
            principal = BigDecimal("12000"),
            annualRatePct = BigDecimal("12"),
            termMonths = 12
        )
        assertEquals(12, loan.schedule.size)
        assertEquals("1066.19", loan.monthlyPayment.toPlainString())
        assertEquals("0.00", loan.schedule.last().remainingBalance.toPlainString())
        assertEquals(3, loan.firstRows.size)
        assertEquals(3, loan.lastRows.size)
    }

    @Test
    fun `calculates discount tax and tip accurately`() {
        val res = UnitAndFinanceEngine.calculateDiscountTaxTip(
            price = BigDecimal("200"),
            discountPct = BigDecimal("10"),
            taxPct = BigDecimal("16"),
            tipPct = BigDecimal("10")
        )
        assertEquals("20.00", res.discountAmount.toPlainString())
        assertEquals("180.00", res.discountedPrice.toPlainString())
        assertEquals("28.80", res.taxAmount.toPlainString())
        assertEquals("18.00", res.tipAmount.toPlainString())
        assertEquals("226.80", res.finalTotal.toPlainString())
    }
}
