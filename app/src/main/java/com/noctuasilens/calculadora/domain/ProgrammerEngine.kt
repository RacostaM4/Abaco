package com.noctuasilens.calculadora.domain

import java.math.BigInteger

/**
 * Pure-JVM 64/32/16/8-bit Programmer calculator engine.
 * Supports signed/unsigned HEX / DEC / OCT / BIN conversion and bitwise operations
 * with strict word-size masking.
 */
object ProgrammerEngine {

    enum class WordSize(val bits: Int, val label: String) {
        BITS_64(64, "QWORD · 64b"),
        BITS_32(32, "DWORD · 32b"),
        BITS_16(16, "WORD · 16b"),
        BITS_8(8, "BYTE · 8b");

        val mask: Long
            get() = if (bits == 64) -1L else (1L shl bits) - 1L
    }

    enum class NumberBase(val radix: Int, val label: String) {
        HEX(16, "HEX"),
        DEC(10, "DEC"),
        OCT(8, "OCT"),
        BIN(2, "BIN")
    }

    enum class BitwiseOp(val label: String) {
        AND("AND"),
        OR("OR"),
        XOR("XOR"),
        NOT("NOT"),
        SHL("SHL"),
        SHR("SHR")
    }

    fun maskValue(value: Long, wordSize: WordSize): Long = value and wordSize.mask

    /**
     * Sign-extends [value] from [wordSize] bits into a 64-bit signed [Long].
     */
    fun toSigned(value: Long, wordSize: WordSize): Long {
        val masked = maskValue(value, wordSize)
        return if (wordSize.bits == 64) {
            masked
        } else {
            val signBit = 1L shl (wordSize.bits - 1)
            if ((masked and signBit) != 0L) {
                masked or wordSize.mask.inv()
            } else {
                masked
            }
        }
    }

    /**
     * Parses a user-entered string in [base] and masks it to [wordSize].
     * Returns `null` if the string is invalid for the given base.
     */
    fun parseInput(raw: String, base: NumberBase, wordSize: WordSize): Long? {
        val cleaned = raw
            .trim()
            .replace(" ", "")
            .replace("_", "")
            .uppercase()
        if (cleaned.isEmpty() || cleaned == "-") return 0L

        return try {
            val parsed = when (base) {
                NumberBase.DEC -> {
                    val bi = BigInteger(cleaned, 10)
                    bi.toLong()
                }
                NumberBase.HEX -> {
                    val hexStr = cleaned.removePrefix("0X")
                    if (hexStr.isEmpty()) return 0L
                    BigInteger(hexStr, 16).toLong()
                }
                NumberBase.OCT -> {
                    val octStr = cleaned.removePrefix("0O")
                    if (octStr.isEmpty()) return 0L
                    BigInteger(octStr, 8).toLong()
                }
                NumberBase.BIN -> {
                    val binStr = cleaned.removePrefix("0B")
                    if (binStr.isEmpty()) return 0L
                    BigInteger(binStr, 2).toLong()
                }
            }
            maskValue(parsed, wordSize)
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Formats [value] in [base] under [wordSize] masking without spacing separators.
     */
    fun formatRaw(
        value: Long,
        base: NumberBase,
        wordSize: WordSize,
        signedDecimal: Boolean = true
    ): String {
        val masked = maskValue(value, wordSize)
        return when (base) {
            NumberBase.DEC -> {
                if (signedDecimal) {
                    toSigned(masked, wordSize).toString(10)
                } else {
                    masked.toULong().toString(10)
                }
            }
            NumberBase.HEX -> masked.toULong().toString(16).uppercase()
            NumberBase.OCT -> masked.toULong().toString(8)
            NumberBase.BIN -> masked.toULong().toString(2)
        }
    }

    /**
     * Formats [value] with readable grouping (4-char nibbles for HEX/BIN, 3-char for OCT).
     */
    fun formatGrouped(
        value: Long,
        base: NumberBase,
        wordSize: WordSize,
        signedDecimal: Boolean = true
    ): String {
        val raw = formatRaw(value, base, wordSize, signedDecimal)
        return when (base) {
            NumberBase.DEC -> raw
            NumberBase.HEX -> groupFromRight(raw, 4)
            NumberBase.OCT -> groupFromRight(raw, 3)
            NumberBase.BIN -> groupFromRight(raw, 4)
        }
    }

    /**
     * Zero-padded binary string grouped into 4-bit nibbles matching [wordSize].
     */
    fun formatPaddedBinary(value: Long, wordSize: WordSize): String {
        val raw = maskValue(value, wordSize).toULong().toString(2).padStart(wordSize.bits, '0')
        return groupFromRight(raw, 4)
    }

    /**
     * Executes a binary bitwise operation with strict [wordSize] masking.
     * For [BitwiseOp.SHL] and [BitwiseOp.SHR], shift amount is bounded to `0..63`.
     */
    fun applyBinaryOp(a: Long, b: Long, op: BitwiseOp, wordSize: WordSize): Long {
        val ma = maskValue(a, wordSize)
        val mb = maskValue(b, wordSize)
        val rawResult = when (op) {
            BitwiseOp.AND -> ma and mb
            BitwiseOp.OR -> ma or mb
            BitwiseOp.XOR -> ma xor mb
            BitwiseOp.NOT -> ma.inv()
            BitwiseOp.SHL -> {
                val shift = mb.toInt()
                if (shift < 0 || shift >= wordSize.bits) 0L else ma shl shift
            }
            BitwiseOp.SHR -> {
                val shift = mb.toInt()
                if (shift < 0 || shift >= wordSize.bits) 0L else ma ushr shift
            }
        }
        return maskValue(rawResult, wordSize)
    }

    /**
     * Executes bitwise NOT masked to [wordSize].
     */
    fun applyNot(a: Long, wordSize: WordSize): Long =
        maskValue(maskValue(a, wordSize).inv(), wordSize)

    /**
     * Returns whether bit [bitIndex] (0 = LSB) is set in [value].
     */
    fun getBit(value: Long, bitIndex: Int): Boolean {
        if (bitIndex !in 0..63) return false
        return ((value ushr bitIndex) and 1L) == 1L
    }

    /**
     * Flips bit [bitIndex] (0 = LSB) within [wordSize].
     */
    fun toggleBit(value: Long, bitIndex: Int, wordSize: WordSize): Long {
        if (bitIndex !in 0 until wordSize.bits) return maskValue(value, wordSize)
        return maskValue(value xor (1L shl bitIndex), wordSize)
    }

    private fun groupFromRight(input: String, groupSize: Int): String {
        if (input.length <= groupSize) return input
        val sb = StringBuilder(input.length + input.length / groupSize)
        var count = 0
        for (i in input.lastIndex downTo 0) {
            if (count > 0 && count % groupSize == 0) {
                sb.append(' ')
            }
            sb.append(input[i])
            count++
        }
        return sb.reverse().toString()
    }
}
