package com.noctuasilens.calculadora.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure-JVM offline unit converter and financial calculator engine backed by [BigDecimal].
 * API 26 compatible (zero `BigDecimal.sqrt`, zero network calls).
 */
object UnitAndFinanceEngine {

    val MC: MathContext = MathContext.DECIMAL128
    val MAX_FINANCIAL_MAGNITUDE: BigDecimal = BigDecimal("1E18")
    private val HUNDRED = BigDecimal("100")

    enum class UnitCategory(val labelEs: String, val labelEn: String) {
        LENGTH("Longitud", "Length"),
        MASS("Masa", "Mass"),
        TEMPERATURE("Temperatura", "Temperature"),
        DATA("Datos", "Data"),
        SPEED("Velocidad", "Speed")
    }

    data class UnitDef(
        val id: String,
        val symbol: String,
        val labelEs: String,
        val labelEn: String,
        val category: UnitCategory,
        val factorToBase: BigDecimal
    )

    val LENGTH_UNITS: List<UnitDef> = listOf(
        UnitDef("mm", "mm", "Milímetros", "Millimeters", UnitCategory.LENGTH, BigDecimal("0.001")),
        UnitDef("cm", "cm", "Centímetros", "Centimeters", UnitCategory.LENGTH, BigDecimal("0.01")),
        UnitDef("m", "m", "Metros", "Meters", UnitCategory.LENGTH, BigDecimal.ONE),
        UnitDef("km", "km", "Kilómetros", "Kilometers", UnitCategory.LENGTH, BigDecimal("1000")),
        UnitDef("in", "in", "Pulgadas", "Inches", UnitCategory.LENGTH, BigDecimal("0.0254")),
        UnitDef("ft", "ft", "Pies", "Feet", UnitCategory.LENGTH, BigDecimal("0.3048")),
        UnitDef("yd", "yd", "Yardas", "Yards", UnitCategory.LENGTH, BigDecimal("0.9144")),
        UnitDef("mi", "mi", "Millas", "Miles", UnitCategory.LENGTH, BigDecimal("1609.344"))
    )

    val MASS_UNITS: List<UnitDef> = listOf(
        UnitDef("mg", "mg", "Miligramos", "Milligrams", UnitCategory.MASS, BigDecimal("0.000001")),
        UnitDef("g", "g", "Gramos", "Grams", UnitCategory.MASS, BigDecimal("0.001")),
        UnitDef("kg", "kg", "Kilogramos", "Kilograms", UnitCategory.MASS, BigDecimal.ONE),
        UnitDef("t", "t", "Toneladas", "Metric tons", UnitCategory.MASS, BigDecimal("1000")),
        UnitDef("oz", "oz", "Onzas", "Ounces", UnitCategory.MASS, BigDecimal("0.028349523125")),
        UnitDef("lb", "lb", "Libras", "Pounds", UnitCategory.MASS, BigDecimal("0.45359237"))
    )

    val TEMPERATURE_UNITS: List<UnitDef> = listOf(
        UnitDef("c", "°C", "Celsius", "Celsius", UnitCategory.TEMPERATURE, BigDecimal.ONE),
        UnitDef("f", "°F", "Fahrenheit", "Fahrenheit", UnitCategory.TEMPERATURE, BigDecimal.ONE),
        UnitDef("k", "K", "Kelvin", "Kelvin", UnitCategory.TEMPERATURE, BigDecimal.ONE)
    )

    val DATA_UNITS: List<UnitDef> = listOf(
        UnitDef("b", "B", "Bytes", "Bytes", UnitCategory.DATA, BigDecimal.ONE),
        UnitDef("kb", "KB", "Kilobytes (10³)", "Kilobytes (10³)", UnitCategory.DATA, BigDecimal("1000")),
        UnitDef("mb", "MB", "Megabytes (10⁶)", "Megabytes (10⁶)", UnitCategory.DATA, BigDecimal("1000000")),
        UnitDef("gb", "GB", "Gigabytes (10⁹)", "Gigabytes (10⁹)", UnitCategory.DATA, BigDecimal("1000000000")),
        UnitDef("tb", "TB", "Terabytes (10¹²)", "Terabytes (10¹²)", UnitCategory.DATA, BigDecimal("1000000000000")),
        UnitDef("kib", "KiB", "Kibibytes (2¹⁰)", "Kibibytes (2¹⁰)", UnitCategory.DATA, BigDecimal("1024")),
        UnitDef("mib", "MiB", "Mebibytes (2²⁰)", "Mebibytes (2²⁰)", UnitCategory.DATA, BigDecimal("1048576")),
        UnitDef("gib", "GiB", "Gibibytes (2³⁰)", "Gibibytes (2³⁰)", UnitCategory.DATA, BigDecimal("1073741824")),
        UnitDef("tib", "TiB", "Tebibytes (2⁴⁰)", "Tebibytes (2⁴⁰)", UnitCategory.DATA, BigDecimal("1099511627776"))
    )

    val SPEED_UNITS: List<UnitDef> = listOf(
        UnitDef("mps", "m/s", "Metros / s", "Meters / s", UnitCategory.SPEED, BigDecimal.ONE),
        UnitDef("kmh", "km/h", "Kilómetros / h", "Kilometers / h", UnitCategory.SPEED, BigDecimal("0.2777777777777778")),
        UnitDef("mph", "mph", "Millas / h", "Miles / h", UnitCategory.SPEED, BigDecimal("0.44704")),
        UnitDef("kn", "kn", "Nudos", "Knots", UnitCategory.SPEED, BigDecimal("0.5144444444444445"))
    )

    fun unitsFor(category: UnitCategory): List<UnitDef> = when (category) {
        UnitCategory.LENGTH -> LENGTH_UNITS
        UnitCategory.MASS -> MASS_UNITS
        UnitCategory.TEMPERATURE -> TEMPERATURE_UNITS
        UnitCategory.DATA -> DATA_UNITS
        UnitCategory.SPEED -> SPEED_UNITS
    }

    /**
     * Exact base-10 conversion between two units in the same [UnitCategory].
     */
    fun convertUnit(value: BigDecimal, from: UnitDef, to: UnitDef): BigDecimal {
        require(from.category == to.category) {
            "Cannot convert between ${from.category} and ${to.category}"
        }
        if (from.id == to.id) return value

        if (from.category == UnitCategory.TEMPERATURE) {
            val kelvinOffset = BigDecimal("273.15")
            val thirtyTwo = BigDecimal("32")
            val five = BigDecimal("5")
            val nine = BigDecimal("9")

            val celsius = when (from.id) {
                "c" -> value
                "f" -> value.subtract(thirtyTwo, MC).multiply(five, MC).divide(nine, MC)
                "k" -> value.subtract(kelvinOffset, MC)
                else -> throw IllegalArgumentException("Unknown temperature unit: ${from.id}")
            }
            return when (to.id) {
                "c" -> celsius
                "f" -> celsius.multiply(nine, MC).divide(five, MC).add(thirtyTwo, MC)
                "k" -> celsius.add(kelvinOffset, MC)
                else -> throw IllegalArgumentException("Unknown temperature unit: ${to.id}")
            }
        }

        val baseValue = value.multiply(from.factorToBase, MC)
        return baseValue.divide(to.factorToBase, MC)
    }

    fun formatDecimal(value: BigDecimal, maxDecimals: Int = 8): String {
        val cleaned = if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
        }
        val absVal = cleaned.abs()
        return if (absVal.compareTo(BigDecimal.ZERO) == 0) {
            "0"
        } else if (absVal < BigDecimal("1E-7") || absVal >= BigDecimal("1E15")) {
            value.round(MathContext(8, RoundingMode.HALF_UP)).stripTrailingZeros().toString().replace("E+", "E")
        } else {
            cleaned.toPlainString()
        }
    }

    fun formatMoney(value: BigDecimal): String {
        val rounded = value.setScale(2, RoundingMode.HALF_UP)
        return rounded.toPlainString()
    }

    // --- Financial Calculators ---

    data class CompoundInterestResult(
        val principal: BigDecimal,
        val totalInterest: BigDecimal,
        val finalAmount: BigDecimal,
        val effectiveAnnualRatePct: BigDecimal
    )

    /**
     * Computes compound interest: `A = P * (1 + r / n)^(n * t)`.
     */
    fun calculateCompoundInterest(
        principal: BigDecimal,
        annualRatePct: BigDecimal,
        years: Int,
        compoundsPerYear: Int = 12
    ): CompoundInterestResult {
        require(principal >= BigDecimal.ZERO) { "Principal must be non-negative" }
        require(principal.abs() <= MAX_FINANCIAL_MAGNITUDE) { "Principal exceeds safe limit" }
        require(annualRatePct.abs() <= MAX_FINANCIAL_MAGNITUDE) { "Annual rate exceeds safe limit" }
        require(years in 0..1000) { "Years must be in 0..1000" }
        require(compoundsPerYear in 1..3650) { "Compounds per year must be in 1..3650" }

        val rate = annualRatePct.divide(HUNDRED, MC)
        val n = BigDecimal.valueOf(compoundsPerYear.toLong())
        val periodRate = rate.divide(n, MC)
        val totalPeriods = Math.multiplyExact(compoundsPerYear, years)

        val growthFactor = if (totalPeriods == 0) {
            BigDecimal.ONE
        } else {
            BigDecimal.ONE.add(periodRate, MC).pow(totalPeriods, MC)
        }

        val finalAmount = principal.multiply(growthFactor, MC).setScale(2, RoundingMode.HALF_UP)
        val totalInterest = finalAmount.subtract(principal, MC).setScale(2, RoundingMode.HALF_UP)

        val ear = BigDecimal.ONE.add(periodRate, MC)
            .pow(compoundsPerYear, MC)
            .subtract(BigDecimal.ONE, MC)
            .multiply(HUNDRED, MC)
            .setScale(4, RoundingMode.HALF_UP)

        return CompoundInterestResult(
            principal = principal.setScale(2, RoundingMode.HALF_UP),
            totalInterest = totalInterest,
            finalAmount = finalAmount,
            effectiveAnnualRatePct = ear
        )
    }

    data class AmortizationRow(
        val month: Int,
        val payment: BigDecimal,
        val principalPaid: BigDecimal,
        val interestPaid: BigDecimal,
        val remainingBalance: BigDecimal
    )

    data class LoanAmortizationResult(
        val monthlyPayment: BigDecimal,
        val totalPayment: BigDecimal,
        val totalInterest: BigDecimal,
        val schedule: List<AmortizationRow>
    ) {
        val firstRows: List<AmortizationRow>
            get() = schedule.take(3)

        val lastRows: List<AmortizationRow>
            get() = if (schedule.size <= 3) emptyList() else schedule.takeLast(3)
    }

    /**
     * Computes fixed-rate monthly loan amortization table using exact `BigDecimal`.
     */
    fun calculateLoanAmortization(
        principal: BigDecimal,
        annualRatePct: BigDecimal,
        termMonths: Int
    ): LoanAmortizationResult {
        require(principal > BigDecimal.ZERO) { "Principal must be > 0" }
        require(principal.abs() <= MAX_FINANCIAL_MAGNITUDE) { "Principal exceeds safe limit" }
        require(annualRatePct >= BigDecimal.ZERO) { "Annual rate must be >= 0" }
        require(annualRatePct.abs() <= MAX_FINANCIAL_MAGNITUDE) { "Annual rate exceeds safe limit" }
        require(termMonths in 1..600) { "Term months must be in 1..600" }

        val monthlyRate = annualRatePct.divide(HUNDRED, MC).divide(BigDecimal("12"), MC)
        val monthlyPaymentRaw = if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            principal.divide(BigDecimal.valueOf(termMonths.toLong()), MC)
        } else {
            val factor = BigDecimal.ONE.add(monthlyRate, MC).pow(termMonths, MC)
            val numerator = principal.multiply(monthlyRate, MC).multiply(factor, MC)
            val denominator = factor.subtract(BigDecimal.ONE, MC)
            numerator.divide(denominator, MC)
        }
        val monthlyPayment = monthlyPaymentRaw.setScale(2, RoundingMode.HALF_UP)

        var balance = principal.setScale(2, RoundingMode.HALF_UP)
        var totalPaid = BigDecimal.ZERO
        var totalInterest = BigDecimal.ZERO
        val rows = ArrayList<AmortizationRow>(termMonths)

        for (month in 1..termMonths) {
            val interest = balance.multiply(monthlyRate, MC).setScale(2, RoundingMode.HALF_UP)
            val isLastMonth = month == termMonths
            val principalPaid = if (isLastMonth) {
                balance
            } else {
                monthlyPayment.subtract(interest, MC).coerceAtMost(balance)
            }
            val payment = principalPaid.add(interest, MC)
            balance = balance.subtract(principalPaid, MC).max(BigDecimal.ZERO)

            totalPaid = totalPaid.add(payment, MC)
            totalInterest = totalInterest.add(interest, MC)

            rows.add(
                AmortizationRow(
                    month = month,
                    payment = payment,
                    principalPaid = principalPaid,
                    interestPaid = interest,
                    remainingBalance = balance
                )
            )
        }

        return LoanAmortizationResult(
            monthlyPayment = monthlyPayment,
            totalPayment = totalPaid.setScale(2, RoundingMode.HALF_UP),
            totalInterest = totalInterest.setScale(2, RoundingMode.HALF_UP),
            schedule = rows
        )
    }

    data class DiscountTaxTipResult(
        val originalPrice: BigDecimal,
        val discountAmount: BigDecimal,
        val discountedPrice: BigDecimal,
        val taxAmount: BigDecimal,
        val subtotalWithTax: BigDecimal,
        val tipAmount: BigDecimal,
        val finalTotal: BigDecimal
    )

    /**
     * Computes discount -> tax/IVA -> tip (applied on post-discount pre-tax subtotal).
     */
    fun calculateDiscountTaxTip(
        price: BigDecimal,
        discountPct: BigDecimal,
        taxPct: BigDecimal,
        tipPct: BigDecimal
    ): DiscountTaxTipResult {
        require(price.abs() <= MAX_FINANCIAL_MAGNITUDE) { "Price exceeds safe limit" }
        require(discountPct.abs() <= MAX_FINANCIAL_MAGNITUDE) { "Discount exceeds safe limit" }
        require(taxPct.abs() <= MAX_FINANCIAL_MAGNITUDE) { "Tax exceeds safe limit" }
        require(tipPct.abs() <= MAX_FINANCIAL_MAGNITUDE) { "Tip exceeds safe limit" }
        val original = price.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val discountAmt = original.multiply(discountPct.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        val afterDiscount = original.subtract(discountAmt, MC).max(BigDecimal.ZERO)
        val taxAmt = afterDiscount.multiply(taxPct.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        val subtotalWithTax = afterDiscount.add(taxAmt, MC)
        val tipAmt = afterDiscount.multiply(tipPct.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        val finalTotal = subtotalWithTax.add(tipAmt, MC)

        return DiscountTaxTipResult(
            originalPrice = original,
            discountAmount = discountAmt,
            discountedPrice = afterDiscount,
            taxAmount = taxAmt,
            subtotalWithTax = subtotalWithTax,
            tipAmount = tipAmt,
            finalTotal = finalTotal
        )
    }
}
