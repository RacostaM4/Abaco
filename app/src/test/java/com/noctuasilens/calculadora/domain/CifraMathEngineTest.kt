package com.noctuasilens.calculadora.domain

import com.noctuasilens.calculadora.domain.model.AngleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import kotlin.math.abs

class CifraMathEngineTest {

    private fun evalOk(
        expr: String,
        angleMode: AngleMode = AngleMode.DEG,
        autoClose: Boolean = false
    ): EvalResult.Success {
        val result = CifraMathEngine.evaluate(expr, angleMode, autoClose)
        assertTrue("Expected success for '$expr', got $result", result is EvalResult.Success)
        return result as EvalResult.Success
    }

    private fun evalErr(
        expr: String,
        expected: MathErrorType,
        angleMode: AngleMode = AngleMode.DEG
    ) {
        val result = CifraMathEngine.evaluate(expr, angleMode)
        assertTrue("Expected error $expected for '$expr', got $result", result is EvalResult.Error)
        assertEquals(expected, (result as EvalResult.Error).type)
    }

    @Test
    fun exactDecimalArithmetic_avoidsFloatingPointDrift() {
        assertEquals("0.3", evalOk("0.1 + 0.2").formatted)
        assertEquals("0.0", evalOk("0.3 - 0.1 - 0.2").formatted.let { if (it == "0") "0.0" else it })
        assertEquals("0", evalOk("0.3 - 0.1 - 0.2").formatted)
        assertEquals("1.1", evalOk("1.05 + 0.05").formatted)
    }

    @Test
    fun operatorPrecedenceAndNestedParentheses() {
        assertEquals("14", evalOk("2 + 3 × 4").formatted)
        assertEquals("20", evalOk("(2 + 3) × 4").formatted)
        assertEquals("13", evalOk("((2 + 3) × (4 - 1)) - 2").formatted)
        assertEquals("512", evalOk("2^3^2").formatted) // right-associative: 2^(3^2) = 2^9 = 512
        assertEquals("-5", evalOk("−5").formatted)
        assertEquals("2", evalOk("−3 + 5").formatted)
        assertEquals("15", evalOk("−3 × −5").formatted)
    }

    @Test
    fun implicitMultiplicationWorksCleanly() {
        assertEquals("14", evalOk("2(3+4)").formatted)
        assertEquals("6", evalOk("(2)(3)").formatted)
        assertEquals("9", evalOk("3√9").formatted)
        val twoPi = evalOk("2π").value.toDouble()
        assertTrue(abs(twoPi - (2.0 * Math.PI)) < 1e-12)
        val twoSin30 = evalOk("2sin(30)", AngleMode.DEG).value.toDouble()
        assertTrue(abs(twoSin30 - 1.0) < 1e-12)
    }

    @Test
    fun contextualPercentagesWorkAsExpected() {
        assertEquals("0.5", evalOk("50%").formatted)
        assertEquals("220", evalOk("200 + 10%").formatted)
        assertEquals("180", evalOk("200 − 10%").formatted)
        assertEquals("20", evalOk("200 × 10%").formatted)
        assertEquals("2000", evalOk("200 ÷ 10%").formatted)
    }

    @Test
    fun squareRootNewtonRaphson_handlesExactIrrationalAndNegative() {
        assertEquals("0", evalOk("√0").formatted)
        assertEquals("3", evalOk("√9").formatted)
        assertEquals("12", evalOk("√(144)").formatted)
        assertEquals("2", evalOk("√√16").formatted)
        val sqrt2 = evalOk("√2").value.toDouble()
        assertTrue(abs(sqrt2 - kotlin.math.sqrt(2.0)) < 1e-14)
        // Very small & very large values test exponent normalization
        assertEquals("0.01", evalOk("√0.0001").formatted)
        assertEquals("100000", evalOk("√10000000000").formatted)
        evalErr("√(-4)", MathErrorType.DOMAIN_ERROR)
    }

    @Test
    fun factorialRespectsBoundsAndDomain() {
        assertEquals("1", evalOk("0!").formatted)
        assertEquals("1", evalOk("1!").formatted)
        assertEquals("120", evalOk("5!").formatted)
        assertEquals("3628800", evalOk("10!").formatted)
        evalErr("(-3)!", MathErrorType.DOMAIN_ERROR)
        evalErr("2.5!", MathErrorType.DOMAIN_ERROR)
        evalErr("171!", MathErrorType.OVERFLOW)
    }

    @Test
    fun trigonometryDegAndRad_withCanonicalValues() {
        assertEquals("0", evalOk("sin(0)", AngleMode.DEG).formatted)
        assertEquals("1", evalOk("sin(90)", AngleMode.DEG).formatted)
        assertEquals("0", evalOk("sin(180)", AngleMode.DEG).formatted)
        assertEquals("-1", evalOk("sin(270)", AngleMode.DEG).formatted)
        assertEquals("0", evalOk("sin(360)", AngleMode.DEG).formatted)

        assertEquals("1", evalOk("cos(0)", AngleMode.DEG).formatted)
        assertEquals("0", evalOk("cos(90)", AngleMode.DEG).formatted)
        assertEquals("-1", evalOk("cos(180)", AngleMode.DEG).formatted)
        assertEquals("0", evalOk("cos(270)", AngleMode.DEG).formatted)

        assertEquals("0", evalOk("tan(0)", AngleMode.DEG).formatted)
        assertEquals("1", evalOk("tan(45)", AngleMode.DEG).formatted)
        evalErr("tan(90)", MathErrorType.DOMAIN_ERROR, AngleMode.DEG)
        evalErr("tan(270)", MathErrorType.DOMAIN_ERROR, AngleMode.DEG)

        assertEquals("0.5", evalOk("sin(30)", AngleMode.DEG).formatted)
        assertEquals("0.5", evalOk("sin(30", AngleMode.DEG, autoClose = true).formatted)

        val sinPiOver2 = evalOk("sin(π/2)", AngleMode.RAD).value.toDouble()
        assertTrue(abs(sinPiOver2 - 1.0) < 1e-12)
        val cosPi = evalOk("cos(π)", AngleMode.RAD).value.toDouble()
        assertTrue(abs(cosPi - (-1.0)) < 1e-12)
    }

    @Test
    fun logarithmsAndConstants() {
        assertEquals("0", evalOk("ln(1)").formatted)
        assertEquals("1", evalOk("ln(e)").formatted)
        assertEquals("2", evalOk("log(100)").formatted)
        assertEquals("3", evalOk("log(1000)").formatted)
        evalErr("ln(0)", MathErrorType.DOMAIN_ERROR)
        evalErr("ln(-10)", MathErrorType.DOMAIN_ERROR)
        evalErr("log(0)", MathErrorType.DOMAIN_ERROR)
        evalErr("log(-5)", MathErrorType.DOMAIN_ERROR)
    }

    @Test
    fun errorsAndEdgeCases() {
        evalErr("10 ÷ 0", MathErrorType.DIVISION_BY_ZERO)
        evalErr("0 ^ (-2)", MathErrorType.DIVISION_BY_ZERO)
        evalErr("(-2) ^ 0.5", MathErrorType.DOMAIN_ERROR)
        evalErr("", MathErrorType.INVALID_EXPRESSION)
        evalErr("2 +", MathErrorType.INVALID_EXPRESSION)
        evalErr("2..3", MathErrorType.INVALID_EXPRESSION)
        evalErr("(2 + 3", MathErrorType.INVALID_EXPRESSION)
    }

    @Test
    fun formatResult_handlesLargeAndSmallNumbers() {
        assertEquals("0", CifraMathEngine.formatResult(BigDecimal("-0.0000")))
        assertEquals("42", CifraMathEngine.formatResult(BigDecimal("42.000000")))
        val sci = CifraMathEngine.formatResult(BigDecimal("1234567890123456789"))
        assertTrue("Expected scientific notation for large number, got $sci", sci.contains("E"))
    }

    @Test
    fun securityBounds_rejectsExcessiveLengthTokensAndDepthWithoutStackOverflow() {
        evalErr("(".repeat(500) + "1", MathErrorType.INVALID_EXPRESSION)
        evalErr("√".repeat(200) + "4", MathErrorType.INVALID_EXPRESSION)
        evalErr("-".repeat(200) + "1", MathErrorType.INVALID_EXPRESSION)
        evalErr("2^".repeat(200) + "2", MathErrorType.INVALID_EXPRESSION)

        // Length > 512
        evalErr("1+".repeat(300) + "1", MathErrorType.INVALID_EXPRESSION)
        // Length <= 512 but tokens > 256
        evalErr("1+".repeat(130) + "1", MathErrorType.INVALID_EXPRESSION)
        // Length <= 512 and tokens <= 256 but recursion depth > 64
        evalErr("2^".repeat(100) + "2", MathErrorType.INVALID_EXPRESSION)
        evalErr("sin ".repeat(100) + "1", MathErrorType.INVALID_EXPRESSION)
        val autoClosedDeep = CifraMathEngine.evaluate("(".repeat(100) + "1", AngleMode.DEG, autoCloseParens = true)
        assertEquals(EvalResult.Error(MathErrorType.INVALID_EXPRESSION), autoClosedDeep)

        // Reasonable nested expression continues to work
        assertEquals("3", evalOk("(".repeat(12) + "1+2" + ")".repeat(12)).formatted)
    }
}
