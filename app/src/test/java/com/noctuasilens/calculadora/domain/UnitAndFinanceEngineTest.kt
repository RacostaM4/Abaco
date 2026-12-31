package com.noctuasilens.calculadora.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class UnitAndFinanceEngineTest {

    @Test(expected = IllegalArgumentException::class)
    fun compoundInterest_intMaxYears_throwsIllegalArgumentException() {
        UnitAndFinanceEngine.calculateCompoundInterest(
            principal = BigDecimal("100"),
            annualRatePct = BigDecimal("5"),
            years = Int.MAX_VALUE,
            compoundsPerYear = 12
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun compoundInterest_yearsAboveBound_throwsIllegalArgumentException() {
        UnitAndFinanceEngine.calculateCompoundInterest(
            principal = BigDecimal("100"),
            annualRatePct = BigDecimal("5"),
            years = 1001,
            compoundsPerYear = 12
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun compoundInterest_compoundsAboveBound_throwsIllegalArgumentException() {
        UnitAndFinanceEngine.calculateCompoundInterest(
            principal = BigDecimal("100"),
            annualRatePct = BigDecimal("5"),
            years = 10,
            compoundsPerYear = 3651
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun compoundInterest_principalAboveMagnitudeCap_throwsIllegalArgumentException() {
        UnitAndFinanceEngine.calculateCompoundInterest(
            principal = BigDecimal("1E19"),
            annualRatePct = BigDecimal("5"),
            years = 10,
            compoundsPerYear = 12
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun compoundInterest_rateAboveMagnitudeCap_throwsIllegalArgumentException() {
        UnitAndFinanceEngine.calculateCompoundInterest(
            principal = BigDecimal("100"),
            annualRatePct = BigDecimal("1E19"),
            years = 10,
            compoundsPerYear = 12
        )
    }

    @Test
    fun compoundInterest_upperValidBoundary_computesCleanly() {
        val result = UnitAndFinanceEngine.calculateCompoundInterest(
            principal = BigDecimal("1000"),
            annualRatePct = BigDecimal("10"),
            years = 1000,
            compoundsPerYear = 3650
        )
        assertTrue(result.finalAmount > result.principal)
        assertEquals(BigDecimal("1000.00"), result.principal)
    }

    @Test(expected = IllegalArgumentException::class)
    fun discountTaxTip_priceAboveMagnitudeCap_throwsIllegalArgumentException() {
        UnitAndFinanceEngine.calculateDiscountTaxTip(
            price = BigDecimal("1E19"),
            discountPct = BigDecimal("10"),
            taxPct = BigDecimal("16"),
            tipPct = BigDecimal("10")
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun loanAmortization_principalAboveMagnitudeCap_throwsIllegalArgumentException() {
        UnitAndFinanceEngine.calculateLoanAmortization(
            principal = BigDecimal("1E19"),
            annualRatePct = BigDecimal("12"),
            termMonths = 24
        )
    }
}
