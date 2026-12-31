package com.noctuasilens.calculadora.domain

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure-JVM recursive-descent evaluator for graphing functions `f(x)`.
 * Supports `+ - * / ^`, parentheses, unary `+ -`, implicit multiplication,
 * variable `x`, constants `pi`/`π` and `e`, and functions `sin`, `cos`, `tan`,
 * `sqrt`, `abs`, `ln`, `log` (base 10).
 */
object FunctionExpressionEvaluator {

    const val MAX_EXPRESSION_LENGTH = 256
    const val MAX_TOKENS = 128
    const val MAX_AST_DEPTH = 48

    sealed interface Expr {
        fun eval(x: Double): Double

        data class Literal(val value: Double) : Expr {
            override fun eval(x: Double): Double = value
        }

        data object VariableX : Expr {
            override fun eval(x: Double): Double = x
        }

        data class UnaryNeg(val inner: Expr) : Expr {
            override fun eval(x: Double): Double = -inner.eval(x)
        }

        data class Binary(val op: Char, val left: Expr, val right: Expr) : Expr {
            override fun eval(x: Double): Double {
                val l = left.eval(x)
                val r = right.eval(x)
                return when (op) {
                    '+' -> l + r
                    '-' -> l - r
                    '*' -> l * r
                    '/' -> if (r == 0.0) Double.NaN else l / r
                    '^' -> l.pow(r)
                    else -> Double.NaN
                }
            }
        }

        data class Func(val name: String, val arg: Expr) : Expr {
            override fun eval(x: Double): Double {
                val v = arg.eval(x)
                if (!v.isFinite()) return Double.NaN
                return when (name) {
                    "sin" -> sin(v)
                    "cos" -> cos(v)
                    "tan" -> if (abs(cos(v)) < 1e-10) Double.NaN else tan(v)
                    "sqrt" -> if (v < 0.0) Double.NaN else sqrt(v)
                    "abs" -> abs(v)
                    "ln" -> if (v <= 0.0) Double.NaN else ln(v)
                    "log" -> if (v <= 0.0) Double.NaN else log10(v)
                    else -> Double.NaN
                }
            }
        }
    }

    class CompiledFunction internal constructor(private val root: Expr) {
        fun evaluateAt(x: Double): Double? {
            val result = root.eval(x)
            return if (result.isFinite()) result else null
        }
    }

    private sealed class Token {
        data class Num(val value: Double) : Token()
        data object VarX : Token()
        data class Const(val value: Double) : Token()
        data class Fn(val name: String) : Token()
        data class Op(val ch: Char) : Token()
        data object LParen : Token()
        data object RParen : Token()
    }

    /**
     * Parses [rawExpression] into a reusable [CompiledFunction], or returns `null` if invalid.
     */
    fun compile(rawExpression: String): CompiledFunction? {
        if (rawExpression.length > MAX_EXPRESSION_LENGTH) return null
        val cleaned = rawExpression.trim()
        if (cleaned.isEmpty()) return null
        return try {
            val rawTokens = tokenize(cleaned)
            if (rawTokens.isEmpty()) return null
            val tokens = insertImplicitMultiplication(appendMissingClosingParens(rawTokens))
            val parser = Parser(tokens)
            val ast = parser.parse()
            CompiledFunction(ast)
        } catch (_: NumberFormatException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /**
     * Evaluates [rawExpression] at [x]. Returns `null` on syntax error or non-finite value.
     */
    fun evaluate(rawExpression: String, x: Double): Double? =
        compile(rawExpression)?.evaluateAt(x)

    /**
     * Samples [rawExpression] across `[xMin, xMax]` into [samples] evenly spaced `(x, y?)` points.
     */
    fun sample(
        rawExpression: String,
        xMin: Double,
        xMax: Double,
        samples: Int = 240
    ): List<Pair<Double, Double?>> {
        val fn = compile(rawExpression) ?: return emptyList()
        if (samples < 2 || xMax <= xMin) return emptyList()
        val step = (xMax - xMin) / (samples - 1)
        return List(samples) { i ->
            val x = xMin + step * i
            x to fn.evaluateAt(x)
        }
    }

    private fun tokenize(input: String): List<Token> {
        val out = mutableListOf<Token>()
        fun addToken(token: Token) {
            if (out.size >= MAX_TOKENS) {
                throw IllegalArgumentException("Too many tokens")
            }
            out.add(token)
        }
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var dotSeen = false
                    while (i < n && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') {
                            if (dotSeen) throw IllegalArgumentException("Multiple decimals")
                            dotSeen = true
                        }
                        i++
                    }
                    // Support scientific notation literals (e.g., 1e-2) while rejecting non-finite overflows (e.g., 1e999999999)
                    if (i < n && (input[i] == 'E' || input[i] == 'e')) {
                        val lookahead = i + 1
                        val isSci = lookahead < n && (
                            input[lookahead].isDigit() ||
                                ((input[lookahead] == '+' || input[lookahead] == '-') &&
                                    lookahead + 1 < n && input[lookahead + 1].isDigit())
                            )
                        if (isSci) {
                            i++
                            if (input[i] == '+' || input[i] == '-') i++
                            while (i < n && input[i].isDigit()) i++
                        }
                    }
                    val numStr = input.substring(start, i)
                    if (numStr == ".") throw IllegalArgumentException("Invalid number")
                    val parsed = numStr.toDouble()
                    if (!parsed.isFinite()) throw IllegalArgumentException("Non-finite number")
                    addToken(Token.Num(parsed))
                }
                ch == '+' -> { addToken(Token.Op('+')); i++ }
                ch == '-' || ch == '−' -> { addToken(Token.Op('-')); i++ }
                ch == '*' || ch == '×' || ch == '·' -> { addToken(Token.Op('*')); i++ }
                ch == '/' || ch == '÷' -> { addToken(Token.Op('/')); i++ }
                ch == '^' -> { addToken(Token.Op('^')); i++ }
                ch == '√' -> { addToken(Token.Fn("sqrt")); i++ }
                ch == 'π' -> { addToken(Token.Const(Math.PI)); i++ }
                ch == '(' -> { addToken(Token.LParen); i++ }
                ch == ')' -> { addToken(Token.RParen); i++ }
                ch.isLetter() -> {
                    val start = i
                    while (i < n && input[i].isLetter()) i++
                    val word = input.substring(start, i).lowercase()
                    when (word) {
                        "x" -> addToken(Token.VarX)
                        "pi" -> addToken(Token.Const(Math.PI))
                        "e" -> addToken(Token.Const(Math.E))
                        "sin", "cos", "tan", "sqrt", "abs", "ln", "log" -> addToken(Token.Fn(word))
                        else -> throw IllegalArgumentException("Unknown token: $word")
                    }
                }
                else -> throw IllegalArgumentException("Unsupported char: $ch")
            }
        }
        return out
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
            throw IllegalArgumentException("Too many tokens")
        }
        return tokens + List(balance) { Token.RParen }
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        if (tokens.size < 2) return tokens
        val out = ArrayList<Token>(tokens.size + 4)
        for (i in tokens.indices) {
            val cur = tokens[i]
            if (i > 0) {
                val prev = tokens[i - 1]
                val prevEndsValue = prev is Token.Num || prev is Token.VarX || prev is Token.Const || prev is Token.RParen
                val curStartsValue = cur is Token.Num || cur is Token.VarX || cur is Token.Const || cur is Token.Fn || cur is Token.LParen
                if (prevEndsValue && curStartsValue) {
                    if (out.size >= MAX_TOKENS) {
                        throw IllegalArgumentException("Too many tokens")
                    }
                    out.add(Token.Op('*'))
                }
            }
            if (out.size >= MAX_TOKENS) {
                throw IllegalArgumentException("Too many tokens")
            }
            out.add(cur)
        }
        return out
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0
        private var depth = 0

        private inline fun <T> withDepth(block: () -> T): T {
            if (++depth > MAX_AST_DEPTH) {
                throw IllegalArgumentException("Expression depth exceeded")
            }
            return try {
                block()
            } finally {
                depth--
            }
        }

        private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null
        private fun consume(): Token = tokens[pos++]

        fun parse(): Expr {
            val expr = parseAddSub()
            if (pos != tokens.size) throw IllegalArgumentException("Trailing tokens")
            return expr
        }

        private fun parseAddSub(): Expr = withDepth {
            var left = parseMulDiv()
            while (true) {
                val next = peek()
                if (next is Token.Op && (next.ch == '+' || next.ch == '-')) {
                    consume()
                    val right = parseMulDiv()
                    left = Expr.Binary(next.ch, left, right)
                } else {
                    break
                }
            }
            left
        }

        private fun parseMulDiv(): Expr {
            var left = parseUnary()
            while (true) {
                val next = peek()
                if (next is Token.Op && (next.ch == '*' || next.ch == '/')) {
                    consume()
                    val right = parseUnary()
                    left = Expr.Binary(next.ch, left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): Expr {
            val next = peek() ?: throw IllegalArgumentException("Unexpected end")
            return when {
                next is Token.Op && next.ch == '+' -> {
                    consume()
                    withDepth { parseUnary() }
                }
                next is Token.Op && next.ch == '-' -> {
                    consume()
                    Expr.UnaryNeg(withDepth { parseUnary() })
                }
                else -> parsePower()
            }
        }

        private fun parsePower(): Expr {
            val base = parsePrimary()
            val next = peek()
            return if (next is Token.Op && next.ch == '^') {
                consume()
                val exp = withDepth { parseUnary() }
                Expr.Binary('^', base, exp)
            } else {
                base
            }
        }

        private fun parsePrimary(): Expr {
            val next = peek() ?: throw IllegalArgumentException("Unexpected end")
            return when (next) {
                is Token.Num -> { consume(); Expr.Literal(next.value) }
                Token.VarX -> { consume(); Expr.VariableX }
                is Token.Const -> { consume(); Expr.Literal(next.value) }
                is Token.Fn -> {
                    consume()
                    val arg = if (peek() == Token.LParen) {
                        consume()
                        val inner = parseAddSub()
                        if (peek() != Token.RParen) throw IllegalArgumentException("Missing ')'")
                        consume()
                        inner
                    } else {
                        withDepth { parseUnary() }
                    }
                    Expr.Func(next.name, arg)
                }
                Token.LParen -> {
                    consume()
                    val inner = parseAddSub()
                    if (peek() != Token.RParen) throw IllegalArgumentException("Missing ')'")
                    consume()
                    inner
                }
                else -> throw IllegalArgumentException("Unexpected token: $next")
            }
        }
    }
}
