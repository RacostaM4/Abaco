package com.noctuasilens.calculadora.domain

import com.noctuasilens.calculadora.domain.model.AngleMode
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class MathErrorType {
    DIVISION_BY_ZERO,
    INVALID_EXPRESSION,
    DOMAIN_ERROR,
    OVERFLOW
}

sealed class EvalResult {
    data class Success(
        val value: BigDecimal,
        val formatted: String
    ) : EvalResult()

    data class Error(
        val type: MathErrorType
    ) : EvalResult()
}

private class CalcMathException(val errorType: MathErrorType) : RuntimeException(errorType.name)

/**
 * Pure Kotlin recursive-descent calculator engine backed by [BigDecimal] ([MathContext.DECIMAL128]).
 * Guarantees exact base-10 arithmetic (e.g., `0.1 + 0.2 == 0.3`) and API 26 compatibility
 * (uses a custom Newton-Raphson square root instead of API 33 `BigDecimal.sqrt`).
 */
object CifraMathEngine {

    val MC: MathContext = MathContext.DECIMAL128

    val PI: BigDecimal = BigDecimal("3.14159265358979323846264338327950288")
    val E: BigDecimal = BigDecimal("2.71828182845904523536028747135266250")
    private val HUNDRED = BigDecimal("100")
    private val NINETY = BigDecimal("90")
    private val ONE_EIGHTY = BigDecimal("180")
    private val TWO_SEVENTY = BigDecimal("270")
    private val THREE_SIXTY = BigDecimal("360")
    private val TWO = BigDecimal("2")
    private val ZERO_EPSILON = BigDecimal("1E-25")
    private val MIN_PLAIN = BigDecimal("1E-9")
    private val MAX_PLAIN = BigDecimal("1E15")

    private const val MAX_FACTORIAL = 170
    private const val MAX_EXACT_INT_POWER = 9999
    const val MAX_EXPRESSION_LENGTH = 512
    const val MAX_TOKENS = 256
    const val MAX_RECURSION_DEPTH = 64

    private sealed class Token {
        data class NumberToken(val value: BigDecimal) : Token()
        data class ConstantToken(val name: String) : Token()
        data class FunctionToken(val name: String) : Token()
        data class OperatorToken(val op: Char) : Token() // +, -, *, /, ^
        data object PercentToken : Token()
        data object FactorialToken : Token()
        data object SqrtToken : Token()
        data object LParen : Token()
        data object RParen : Token()
    }

    fun evaluate(
        rawExpression: String,
        angleMode: AngleMode = AngleMode.DEG,
        autoCloseParens: Boolean = false
    ): EvalResult {
        if (rawExpression.length > MAX_EXPRESSION_LENGTH) {
            return EvalResult.Error(MathErrorType.INVALID_EXPRESSION)
        }
        val cleaned = rawExpression.trim()
        if (cleaned.isEmpty()) return EvalResult.Error(MathErrorType.INVALID_EXPRESSION)

        return try {
            val rawTokens = tokenize(cleaned)
            if (rawTokens.isEmpty()) return EvalResult.Error(MathErrorType.INVALID_EXPRESSION)

            val tokens = insertImplicitMultiplication(
                if (autoCloseParens) appendMissingClosingParens(rawTokens) else rawTokens
            )

            val parser = Parser(tokens, angleMode)
            val result = parser.parse()
            val normalized = normalizeZero(result)
            EvalResult.Success(
                value = normalized,
                formatted = formatResult(normalized)
            )
        } catch (e: CalcMathException) {
            EvalResult.Error(e.errorType)
        } catch (_: ArithmeticException) {
            EvalResult.Error(MathErrorType.OVERFLOW)
        } catch (_: NumberFormatException) {
            EvalResult.Error(MathErrorType.INVALID_EXPRESSION)
        }
    }

    fun formatResult(value: BigDecimal): String {
        val cleanZero = normalizeZero(value)
        if (cleanZero.compareTo(BigDecimal.ZERO) == 0) return "0"

        val absVal = cleanZero.abs()
        val displayVal = if (absVal < ZERO_EPSILON) {
            return "0"
        } else {
            // Round to 15 significant digits when transcendental functions introduce tiny noise
            val rounded15 = cleanZero.round(MathContext(15, RoundingMode.HALF_UP))
            val diff = cleanZero.subtract(rounded15).abs()
            val relTol = absVal.multiply(BigDecimal("1E-12"), MC)
            if (diff <= relTol) rounded15.stripTrailingZeros() else cleanZero.stripTrailingZeros()
        }

        val finalZeroCheck = normalizeZero(displayVal)
        if (finalZeroCheck.compareTo(BigDecimal.ZERO) == 0) return "0"

        val finalAbs = finalZeroCheck.abs()
        return if (finalAbs >= MIN_PLAIN && finalAbs < MAX_PLAIN) {
            finalZeroCheck.toPlainString()
        } else {
            // Clean scientific notation: strip trailing zeros in mantissa and remove redundant '+'
            val eng = finalZeroCheck.round(MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros().toString()
            eng.replace("E+", "E")
        }
    }

    /**
     * API 26 safe pure BigDecimal Newton-Raphson square root.
     */
    fun bigDecimalSqrt(value: BigDecimal, mc: MathContext = MC): BigDecimal {
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw CalcMathException(MathErrorType.DOMAIN_ERROR)
        }
        if (value.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO
        }

        val workMc = MathContext(mc.precision + 8, RoundingMode.HALF_UP)

        // Normalize value into [1, 100) * 10^(2*k) so Double initial guess never overflows/underflows
        val normalizedScale = value.scale() - value.precision() + 1
        val shiftExp = if (normalizedScale % 2 == 0) -normalizedScale else -(normalizedScale - 1)
        val scaled = value.movePointRight(shiftExp)
        val doubleGuess = sqrt(scaled.toDouble())
        val initial = if (doubleGuess.isFinite() && doubleGuess > 0.0) {
            BigDecimal.valueOf(doubleGuess).movePointLeft(shiftExp / 2)
        } else {
            BigDecimal.ONE.movePointLeft(shiftExp / 2)
        }

        var x = initial
        val eps = BigDecimal.ONE.movePointLeft(mc.precision + 4)
        var iterations = 0
        while (iterations < 64) {
            val quotient = value.divide(x, workMc)
            val next = x.add(quotient, workMc).divide(TWO, workMc)
            if (next.compareTo(x) == 0) {
                x = next
                break
            }
            val relDiff = next.subtract(x, workMc).abs().divide(next.abs(), workMc)
            x = next
            if (relDiff < eps) break
            iterations++
        }

        return x.round(mc).stripTrailingZeros()
    }

    private fun normalizeZero(value: BigDecimal): BigDecimal =
        if (value.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else value

    private fun tokenize(expr: String): List<Token> {
        val tokens = mutableListOf<Token>()
        fun addToken(token: Token) {
            if (tokens.size >= MAX_TOKENS) {
                throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            }
            tokens.add(token)
        }
        var i = 0
        val n = expr.length

        while (i < n) {
            val ch = expr[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var seenDot = false
                    while (i < n && (expr[i].isDigit() || expr[i] == '.')) {
                        if (expr[i] == '.') {
                            if (seenDot) throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
                            seenDot = true
                        }
                        i++
                    }
                    // Support scientific notation literals like 1e-5 or 2.5E10 only when followed by digit or +/-digit
                    if (i < n && (expr[i] == 'E' || expr[i] == 'e')) {
                        val lookahead = i + 1
                        val isSci = lookahead < n && (
                            expr[lookahead].isDigit() ||
                                ((expr[lookahead] == '+' || expr[lookahead] == '-') &&
                                    lookahead + 1 < n && expr[lookahead + 1].isDigit())
                            )
                        if (isSci) {
                            i++
                            if (expr[i] == '+' || expr[i] == '-') i++
                            while (i < n && expr[i].isDigit()) i++
                        }
                    }
                    val numStr = expr.substring(start, i)
                    if (numStr == ".") throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
                    addToken(Token.NumberToken(BigDecimal(numStr, MC)))
                }
                ch == '+' -> {
                    addToken(Token.OperatorToken('+'))
                    i++
                }
                ch == '-' || ch == '−' -> {
                    addToken(Token.OperatorToken('-'))
                    i++
                }
                ch == '*' || ch == '×' || ch == '·' -> {
                    addToken(Token.OperatorToken('*'))
                    i++
                }
                ch == '/' || ch == '÷' -> {
                    addToken(Token.OperatorToken('/'))
                    i++
                }
                ch == '^' -> {
                    addToken(Token.OperatorToken('^'))
                    i++
                }
                ch == '%' -> {
                    addToken(Token.PercentToken)
                    i++
                }
                ch == '!' -> {
                    addToken(Token.FactorialToken)
                    i++
                }
                ch == '√' -> {
                    addToken(Token.SqrtToken)
                    i++
                }
                ch == 'π' -> {
                    addToken(Token.ConstantToken("pi"))
                    i++
                }
                ch == '(' -> {
                    addToken(Token.LParen)
                    i++
                }
                ch == ')' -> {
                    addToken(Token.RParen)
                    i++
                }
                ch.isLetter() -> {
                    val start = i
                    while (i < n && expr[i].isLetter()) i++
                    val word = expr.substring(start, i).lowercase()
                    when (word) {
                        "sin", "cos", "tan", "ln", "log" -> addToken(Token.FunctionToken(word))
                        "sqrt" -> addToken(Token.SqrtToken)
                        "pi" -> addToken(Token.ConstantToken("pi"))
                        "e" -> addToken(Token.ConstantToken("e"))
                        else -> throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
                    }
                }
                else -> throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            }
        }
        return tokens
    }

    private fun appendMissingClosingParens(tokens: List<Token>): List<Token> {
        var balance = 0
        for (t in tokens) {
            when (t) {
                Token.LParen -> balance++
                Token.RParen -> if (balance > 0) balance--
                else -> {}
            }
        }
        if (balance <= 0) return tokens
        if (tokens.size + balance > MAX_TOKENS) {
            throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
        }
        return tokens + List(balance) { Token.RParen }
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        if (tokens.size < 2) return tokens
        val out = ArrayList<Token>(tokens.size + 4)
        for (i in tokens.indices) {
            val current = tokens[i]
            if (i > 0) {
                val prev = tokens[i - 1]
                val prevEndsValue = prev is Token.NumberToken ||
                    prev is Token.ConstantToken ||
                    prev is Token.RParen ||
                    prev is Token.PercentToken ||
                    prev is Token.FactorialToken
                val currentStartsValue = current is Token.NumberToken ||
                    current is Token.ConstantToken ||
                    current is Token.FunctionToken ||
                    current is Token.SqrtToken ||
                    current is Token.LParen
                if (prevEndsValue && currentStartsValue) {
                    if (out.size >= MAX_TOKENS) {
                        throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
                    }
                    out.add(Token.OperatorToken('*'))
                }
            }
            if (out.size >= MAX_TOKENS) {
                throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            }
            out.add(current)
        }
        return out
    }

    private data class TermValue(
        val value: BigDecimal,
        val isDirectPercent: Boolean
    )

    private class Parser(
        private val tokens: List<Token>,
        private val angleMode: AngleMode
    ) {
        private var pos = 0
        private var depth = 0

        private inline fun <T> withDepth(block: () -> T): T {
            if (++depth > MAX_RECURSION_DEPTH) {
                throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            }
            return try {
                block()
            } finally {
                depth--
            }
        }

        private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null

        private fun consume(): Token = tokens[pos++]

        fun parse(): BigDecimal {
            val value = parseExpression()
            if (pos != tokens.size) {
                throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            }
            return value
        }

        // expression := term ( ('+' | '-') term )*
        private fun parseExpression(): BigDecimal = withDepth {
            var left = parseTerm().value
            while (true) {
                val next = peek()
                if (next is Token.OperatorToken && (next.op == '+' || next.op == '-')) {
                    consume()
                    val right = parseTerm()
                    val delta = if (right.isDirectPercent) {
                        // Contextual percentage: 200 + 10% -> 200 + (200 * 0.10) = 220
                        left.multiply(right.value, MC)
                    } else {
                        right.value
                    }
                    left = if (next.op == '+') {
                        left.add(delta, MC)
                    } else {
                        left.subtract(delta, MC)
                    }
                } else {
                    break
                }
            }
            left
        }

        // term := unary ( ('*' | '/') unary )*
        private fun parseTerm(): TermValue {
            val first = parseUnary()
            var acc = first.value
            var hasMore = false
            while (true) {
                val next = peek()
                if (next is Token.OperatorToken && (next.op == '*' || next.op == '/')) {
                    hasMore = true
                    consume()
                    val right = parseUnary().value
                    acc = if (next.op == '*') {
                        acc.multiply(right, MC)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw CalcMathException(MathErrorType.DIVISION_BY_ZERO)
                        }
                        acc.divide(right, MC)
                    }
                } else {
                    break
                }
            }
            return TermValue(
                value = acc,
                isDirectPercent = !hasMore && first.isDirectPercent
            )
        }

        // unary := ('+' | '-') unary | '√' unary | power
        private fun parseUnary(): TermValue {
            val next = peek() ?: throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            return when {
                next is Token.OperatorToken && next.op == '+' -> {
                    consume()
                    withDepth { parseUnary() }
                }
                next is Token.OperatorToken && next.op == '-' -> {
                    consume()
                    val operand = withDepth { parseUnary() }
                    TermValue(operand.value.negate(), operand.isDirectPercent)
                }
                next is Token.SqrtToken -> {
                    consume()
                    val operand = withDepth { parseUnary() }.value
                    TermValue(bigDecimalSqrt(operand, MC), false)
                }
                else -> parsePower()
            }
        }

        // power := postfix ( '^' unary )?  (right-associative)
        private fun parsePower(): TermValue {
            val base = parsePostfix()
            val next = peek()
            return if (next is Token.OperatorToken && next.op == '^') {
                consume()
                val exponent = withDepth { parseUnary() }.value
                TermValue(computePower(base.value, exponent), false)
            } else {
                base
            }
        }

        // postfix := primary ( '%' | '!' )*
        private fun parsePostfix(): TermValue {
            var value = parsePrimary()
            var isDirectPercent = false
            while (true) {
                when (peek()) {
                    Token.PercentToken -> {
                        consume()
                        value = value.divide(HUNDRED, MC)
                        isDirectPercent = true
                    }
                    Token.FactorialToken -> {
                        consume()
                        value = computeFactorial(value)
                        isDirectPercent = false
                    }
                    else -> break
                }
            }
            return TermValue(value, isDirectPercent)
        }

        private fun parsePrimary(): BigDecimal {
            val next = peek() ?: throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            return when (next) {
                is Token.NumberToken -> {
                    consume()
                    next.value
                }
                is Token.ConstantToken -> {
                    consume()
                    if (next.name == "pi") PI else E
                }
                is Token.FunctionToken -> {
                    consume()
                    val arg = if (peek() == Token.LParen) {
                        consume()
                        val inner = parseExpression()
                        if (peek() != Token.RParen) {
                            throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
                        }
                        consume()
                        inner
                    } else {
                        withDepth { parseUnary() }.value
                    }
                    applyFunction(next.name, arg)
                }
                Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() != Token.RParen) {
                        throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
                    }
                    consume()
                    inner
                }
                else -> throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            }
        }

        private fun applyFunction(name: String, arg: BigDecimal): BigDecimal {
            return when (name) {
                "sin" -> computeTrig(arg, TrigOp.SIN)
                "cos" -> computeTrig(arg, TrigOp.COS)
                "tan" -> computeTrig(arg, TrigOp.TAN)
                "ln" -> {
                    if (arg.compareTo(BigDecimal.ZERO) <= 0) {
                        throw CalcMathException(MathErrorType.DOMAIN_ERROR)
                    }
                    val d = arg.toDouble()
                    if (!d.isFinite() || d <= 0.0) throw CalcMathException(MathErrorType.OVERFLOW)
                    BigDecimal.valueOf(ln(d))
                }
                "log" -> {
                    if (arg.compareTo(BigDecimal.ZERO) <= 0) {
                        throw CalcMathException(MathErrorType.DOMAIN_ERROR)
                    }
                    val d = arg.toDouble()
                    if (!d.isFinite() || d <= 0.0) throw CalcMathException(MathErrorType.OVERFLOW)
                    BigDecimal.valueOf(log10(d))
                }
                else -> throw CalcMathException(MathErrorType.INVALID_EXPRESSION)
            }
        }

        private enum class TrigOp { SIN, COS, TAN }

        private fun computeTrig(arg: BigDecimal, op: TrigOp): BigDecimal {
            if (angleMode == AngleMode.DEG) {
                var norm = arg.remainder(THREE_SIXTY, MC)
                if (norm.compareTo(BigDecimal.ZERO) < 0) {
                    norm = norm.add(THREE_SIXTY, MC)
                }
                // Canonical exact values for cardinal angles
                if (norm.compareTo(BigDecimal.ZERO) == 0 || norm.compareTo(THREE_SIXTY) == 0) {
                    return when (op) {
                        TrigOp.SIN -> BigDecimal.ZERO
                        TrigOp.COS -> BigDecimal.ONE
                        TrigOp.TAN -> BigDecimal.ZERO
                    }
                }
                if (norm.compareTo(NINETY) == 0) {
                    return when (op) {
                        TrigOp.SIN -> BigDecimal.ONE
                        TrigOp.COS -> BigDecimal.ZERO
                        TrigOp.TAN -> throw CalcMathException(MathErrorType.DOMAIN_ERROR)
                    }
                }
                if (norm.compareTo(ONE_EIGHTY) == 0) {
                    return when (op) {
                        TrigOp.SIN -> BigDecimal.ZERO
                        TrigOp.COS -> BigDecimal.ONE.negate()
                        TrigOp.TAN -> BigDecimal.ZERO
                    }
                }
                if (norm.compareTo(TWO_SEVENTY) == 0) {
                    return when (op) {
                        TrigOp.SIN -> BigDecimal.ONE.negate()
                        TrigOp.COS -> BigDecimal.ZERO
                        TrigOp.TAN -> throw CalcMathException(MathErrorType.DOMAIN_ERROR)
                    }
                }

                val rad = norm.multiply(PI, MC).divide(ONE_EIGHTY, MC).toDouble()
                val raw = when (op) {
                    TrigOp.SIN -> sin(rad)
                    TrigOp.COS -> cos(rad)
                    TrigOp.TAN -> tan(rad)
                }
                if (!raw.isFinite()) throw CalcMathException(MathErrorType.DOMAIN_ERROR)
                return if (abs(raw) < 1e-15) BigDecimal.ZERO else BigDecimal.valueOf(raw)
            } else {
                val rad = arg.toDouble()
                if (!rad.isFinite()) throw CalcMathException(MathErrorType.OVERFLOW)
                val raw = when (op) {
                    TrigOp.SIN -> sin(rad)
                    TrigOp.COS -> cos(rad)
                    TrigOp.TAN -> {
                        if (abs(cos(rad)) < 1e-15) {
                            throw CalcMathException(MathErrorType.DOMAIN_ERROR)
                        }
                        tan(rad)
                    }
                }
                if (!raw.isFinite()) throw CalcMathException(MathErrorType.DOMAIN_ERROR)
                return if (abs(raw) < 1e-15) BigDecimal.ZERO else BigDecimal.valueOf(raw)
            }
        }

        private fun computePower(base: BigDecimal, exponent: BigDecimal): BigDecimal {
            if (exponent.compareTo(BigDecimal.ZERO) == 0) {
                return BigDecimal.ONE
            }
            if (base.compareTo(BigDecimal.ZERO) == 0) {
                return if (exponent.compareTo(BigDecimal.ZERO) < 0) {
                    throw CalcMathException(MathErrorType.DIVISION_BY_ZERO)
                } else {
                    BigDecimal.ZERO
                }
            }

            // Fast exact BigDecimal.pow for integer exponents within safe bounds
            val isInt = try {
                exponent.stripTrailingZeros().scale() <= 0
            } catch (_: ArithmeticException) {
                false
            }
            if (isInt) {
                val intExp = try {
                    exponent.intValueExact()
                } catch (_: ArithmeticException) {
                    throw CalcMathException(MathErrorType.OVERFLOW)
                }
                if (intExp in -MAX_EXACT_INT_POWER..MAX_EXACT_INT_POWER) {
                    return base.pow(intExp, MC)
                }
                throw CalcMathException(MathErrorType.OVERFLOW)
            }

            if (base.compareTo(BigDecimal.ZERO) < 0) {
                throw CalcMathException(MathErrorType.DOMAIN_ERROR)
            }

            val result = exp(exponent.toDouble() * ln(base.toDouble()))
            if (!result.isFinite()) throw CalcMathException(MathErrorType.OVERFLOW)
            return BigDecimal.valueOf(result)
        }

        private fun computeFactorial(value: BigDecimal): BigDecimal {
            val normalized = value.stripTrailingZeros()
            if (normalized.scale() > 0 || normalized.compareTo(BigDecimal.ZERO) < 0) {
                throw CalcMathException(MathErrorType.DOMAIN_ERROR)
            }
            val n = try {
                normalized.intValueExact()
            } catch (_: ArithmeticException) {
                throw CalcMathException(MathErrorType.OVERFLOW)
            }
            if (n > MAX_FACTORIAL) {
                throw CalcMathException(MathErrorType.OVERFLOW)
            }
            var acc = BigDecimal.ONE
            for (k in 2..n) {
                acc = acc.multiply(BigDecimal.valueOf(k.toLong()), MC)
            }
            return acc
        }
    }
}
