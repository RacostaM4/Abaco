package com.noctuasilens.calculadora.data

import com.noctuasilens.calculadora.data.storage.HistoryCodec
import com.noctuasilens.calculadora.domain.model.HistoryEntry
import com.noctuasilens.core.crypto.AesGcmCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import javax.crypto.AEADBadTagException

class EncryptedHistoryCodecTest {

    @Test
    fun roundTrip_encryptsAndDecryptsHistoryAccurately() {
        val key = AesGcmCipher.generateKey()
        val entries = listOf(
            HistoryEntry(id = "1", expression = "0.1 + 0.2", result = "0.3", timestampMs = 1700000000000L),
            HistoryEntry(id = "2", expression = "200 + 10%", result = "220", timestampMs = 1700000005000L)
        )

        val envelope = HistoryCodec.encodeAndEncrypt(entries, key)
        // Ensure ciphertext envelope does not leak plaintext expression
        val asRawString = String(envelope, Charsets.ISO_8859_1)
        assertFalse(asRawString.contains("200 + 10%"))
        assertFalse(asRawString.contains("0.1 + 0.2"))

        val decoded = HistoryCodec.decryptAndDecode(envelope, key)
        assertEquals(entries, decoded)
    }

    @Test(expected = AEADBadTagException::class)
    fun decrypt_failsWithWrongAad() {
        val key = AesGcmCipher.generateKey()
        val entries = listOf(
            HistoryEntry(id = "1", expression = "5 × 5", result = "25", timestampMs = 1700000000000L)
        )
        val envelope = HistoryCodec.encodeAndEncrypt(entries, key)
        val wrongAad = "com.noctuasilens.calculadora:other:v1".toByteArray(Charsets.UTF_8)
        HistoryCodec.decryptAndDecode(envelope, key, wrongAad)
    }

    @Test(expected = AEADBadTagException::class)
    fun decrypt_failsWhenCiphertextIsTampered() {
        val key = AesGcmCipher.generateKey()
        val entries = listOf(
            HistoryEntry(id = "1", expression = "100 ÷ 4", result = "25", timestampMs = 1700000000000L)
        )
        val envelope = HistoryCodec.encodeAndEncrypt(entries, key)
        val tampered = envelope.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        HistoryCodec.decryptAndDecode(tampered, key)
    }

    @Test(expected = AEADBadTagException::class)
    fun decrypt_failsWithWrongKey() {
        val keyA = AesGcmCipher.generateKey()
        val keyB = AesGcmCipher.generateKey()
        val entries = listOf(
            HistoryEntry(id = "1", expression = "9!", result = "362880", timestampMs = 1700000000000L)
        )
        val envelope = HistoryCodec.encodeAndEncrypt(entries, keyA)
        HistoryCodec.decryptAndDecode(envelope, keyB)
    }
}
