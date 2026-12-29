package com.noctuasilens.calculadora

import com.noctuasilens.calculadora.domain.ProgrammerEngine
import com.noctuasilens.calculadora.domain.ProgrammerEngine.BitwiseOp
import com.noctuasilens.calculadora.domain.ProgrammerEngine.NumberBase
import com.noctuasilens.calculadora.domain.ProgrammerEngine.WordSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgrammerEngineTest {

    @Test
    fun `converts across hex dec oct bin accurately`() {
        val value = 255L
        assertEquals("FF", ProgrammerEngine.formatRaw(value, NumberBase.HEX, WordSize.BITS_8))
        assertEquals("-1", ProgrammerEngine.formatRaw(value, NumberBase.DEC, WordSize.BITS_8, signedDecimal = true))
        assertEquals("255", ProgrammerEngine.formatRaw(value, NumberBase.DEC, WordSize.BITS_8, signedDecimal = false))
        assertEquals("377", ProgrammerEngine.formatRaw(value, NumberBase.OCT, WordSize.BITS_8))
        assertEquals("11111111", ProgrammerEngine.formatRaw(value, NumberBase.BIN, WordSize.BITS_8))
        assertEquals("1111 1111", ProgrammerEngine.formatPaddedBinary(value, WordSize.BITS_8))
    }

    @Test
    fun `masks values strictly by word size`() {
        val big = 0x1234_5678_9ABC_DEF0L
        assertEquals(0xF0L, ProgrammerEngine.maskValue(big, WordSize.BITS_8))
        assertEquals(0xDEF0L, ProgrammerEngine.maskValue(big, WordSize.BITS_16))
        assertEquals(0x9ABC_DEF0L, ProgrammerEngine.maskValue(big, WordSize.BITS_32))
        assertEquals(big, ProgrammerEngine.maskValue(big, WordSize.BITS_64))
    }

    @Test
    fun `parses valid inputs and rejects invalid ones`() {
        assertEquals(0xDEADL, ProgrammerEngine.parseInput("0xDEAD", NumberBase.HEX, WordSize.BITS_16))
        assertEquals(0b1010L, ProgrammerEngine.parseInput("1010", NumberBase.BIN, WordSize.BITS_8))
        assertEquals(64L, ProgrammerEngine.parseInput("100", NumberBase.OCT, WordSize.BITS_16))
        assertEquals(214L, ProgrammerEngine.parseInput("-42", NumberBase.DEC, WordSize.BITS_8))
        assertNull(ProgrammerEngine.parseInput("2", NumberBase.BIN, WordSize.BITS_8))
        assertNull(ProgrammerEngine.parseInput("8", NumberBase.OCT, WordSize.BITS_8))
        assertNull(ProgrammerEngine.parseInput("GHI", NumberBase.HEX, WordSize.BITS_16))
    }

    @Test
    fun `bitwise ops respect word size masking`() {
        assertEquals(0x0FL, ProgrammerEngine.applyBinaryOp(0xFFL, 0x0FL, BitwiseOp.AND, WordSize.BITS_8))
        assertEquals(0xFFL, ProgrammerEngine.applyBinaryOp(0xF0L, 0x0FL, BitwiseOp.OR, WordSize.BITS_8))
        assertEquals(0xA5L, ProgrammerEngine.applyBinaryOp(0xFFL, 0x5AL, BitwiseOp.XOR, WordSize.BITS_8))
        assertEquals(0x0FL, ProgrammerEngine.applyNot(0xF0L, WordSize.BITS_8))
        assertEquals(0xF0L, ProgrammerEngine.applyBinaryOp(0x0FL, 4L, BitwiseOp.SHL, WordSize.BITS_8))
        assertEquals(0x00L, ProgrammerEngine.applyBinaryOp(0x0FL, 8L, BitwiseOp.SHL, WordSize.BITS_8))
        assertEquals(0x0FL, ProgrammerEngine.applyBinaryOp(0xF0L, 4L, BitwiseOp.SHR, WordSize.BITS_8))
    }

    @Test
    fun `toggleBit and getBit work on LSB and MSB`() {
        val v = 0L
        val withBit3 = ProgrammerEngine.toggleBit(v, 3, WordSize.BITS_8)
        assertEquals(8L, withBit3)
        assertTrue(ProgrammerEngine.getBit(withBit3, 3))
        assertFalse(ProgrammerEngine.getBit(withBit3, 2))
        // Out of range bit index ignored
        assertEquals(withBit3, ProgrammerEngine.toggleBit(withBit3, 8, WordSize.BITS_8))
    }
}
