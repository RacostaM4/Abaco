package com.noctuasilens.calculadora.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class FunctionExpressionEvaluatorTest {

    @Test
    fun basicFunctionsAndImplicitMultiplication() {
        val poly = FunctionExpressionEvaluator.evaluate("x^2 - 2", 3.0)
        assertNotNull(poly)
        assertTrue(abs(poly!! - 7.0) < 1e-12)

        val linear = FunctionExpressionEvaluator.evaluate("2x + 1", 4.0)
        assertNotNull(linear)
        assertTrue(abs(linear!! - 9.0) < 1e-12)

        val sciSmall = FunctionExpressionEvaluator.evaluate("1e-2", 0.0)
        assertNotNull(sciSmall)
        assertTrue(abs(sciSmall!! - 0.01) < 1e-12)

        val twoE = FunctionExpressionEvaluator.evaluate("2e", 0.0)
        assertNotNull(twoE)
        assertTrue(abs(twoE!! - (2.0 * Math.E)) < 1e-12)

        val nested = FunctionExpressionEvaluator.evaluate("(".repeat(10) + "x" + ")".repeat(10), 5.0)
        assertEquals(5.0, nested!!, 1e-12)
    }

    @Test
    fun securityBounds_rejectsDeepOversizedAndNonFiniteExpressions() {
        assertNull(FunctionExpressionEvaluator.compile("(".repeat(400) + "x"))
        assertNull(FunctionExpressionEvaluator.compile("sin(".repeat(200) + "x"))
        assertNull(FunctionExpressionEvaluator.compile("1e999999999"))
        assertNull(FunctionExpressionEvaluator.compile("1e309"))

        // Within length and token limits, but exceeding MAX_AST_DEPTH = 48
        assertNull(FunctionExpressionEvaluator.compile("(".repeat(60) + "x"))
        assertNull(FunctionExpressionEvaluator.compile("sin(".repeat(50) + "x"))
        assertNull(FunctionExpressionEvaluator.compile("-".repeat(60) + "x"))

        // Within length limit, but exceeding MAX_TOKENS = 128
        assertNull(FunctionExpressionEvaluator.compile("1+".repeat(70) + "x"))
    }
}
