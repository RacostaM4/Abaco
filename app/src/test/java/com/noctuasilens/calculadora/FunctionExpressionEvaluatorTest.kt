package com.noctuasilens.calculadora

import com.noctuasilens.calculadora.domain.FunctionExpressionEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class FunctionExpressionEvaluatorTest {

    @Test
    fun `evaluates polynomial and implicit multiplication`() {
        assertEquals(13.0, FunctionExpressionEvaluator.evaluate("2x^2 + 3x - 1", 2.0)!!, 1e-9)
        assertEquals(0.0, FunctionExpressionEvaluator.evaluate("x(x - 3)", 3.0)!!, 1e-9)
        assertEquals(9.0, FunctionExpressionEvaluator.evaluate("(-3)^2", 0.0)!!, 1e-9)
    }

    @Test
    fun `evaluates trig constants and unary functions`() {
        assertEquals(0.0, FunctionExpressionEvaluator.evaluate("sin(pi)", 0.0)!!, 1e-9)
        assertEquals(-1.0, FunctionExpressionEvaluator.evaluate("cos(pi)", 0.0)!!, 1e-9)
        assertEquals(1.0, FunctionExpressionEvaluator.evaluate("ln(e)", 0.0)!!, 1e-9)
        assertEquals(2.0, FunctionExpressionEvaluator.evaluate("log(100)", 0.0)!!, 1e-9)
        assertEquals(5.0, FunctionExpressionEvaluator.evaluate("abs(-5)", 0.0)!!, 1e-9)
        assertEquals(4.0, FunctionExpressionEvaluator.evaluate("sqrt(x)", 16.0)!!, 1e-9)
        assertEquals(1.0, FunctionExpressionEvaluator.evaluate("sin(x)", PI / 2.0)!!, 1e-9)
    }

    @Test
    fun `returns null on domain singularities and invalid syntax`() {
        assertNull(FunctionExpressionEvaluator.evaluate("1/x", 0.0))
        assertNull(FunctionExpressionEvaluator.evaluate("sqrt(x)", -1.0))
        assertNull(FunctionExpressionEvaluator.evaluate("ln(x)", 0.0))
        assertNull(FunctionExpressionEvaluator.evaluate("tan(pi/2)", 0.0))
        assertNull(FunctionExpressionEvaluator.compile("foo(x)"))
        assertNull(FunctionExpressionEvaluator.compile("2 + * 3"))
        assertNull(FunctionExpressionEvaluator.compile("   "))
    }

    @Test
    fun `samples evenly across domain`() {
        val pts = FunctionExpressionEvaluator.sample("x^2", -2.0, 2.0, samples = 5)
        assertEquals(5, pts.size)
        assertEquals(-2.0, pts[0].first, 1e-9)
        assertEquals(4.0, pts[0].second!!, 1e-9)
        assertEquals(0.0, pts[2].first, 1e-9)
        assertEquals(0.0, pts[2].second!!, 1e-9)
        assertNotNull(pts[4].second)
        assertTrue(pts[4].second!! > 3.99)
    }
}
