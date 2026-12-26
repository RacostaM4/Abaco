package com.noctuasilens.calculadora.data.storage

import com.noctuasilens.calculadora.domain.model.HistoryEntry
import com.noctuasilens.core.crypto.AesGcmCipher
import com.noctuasilens.core.crypto.CryptoWipe
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.crypto.SecretKey

/**
 * Pure JVM codec serializing calculation history to JSON and encrypting it inside
 * a versioned AES-256-GCM envelope with domain-bound AAD.
 */
object HistoryCodec {
    val HISTORY_AAD: ByteArray = "com.noctuasilens.calculadora:history:v1".toByteArray(Charsets.UTF_8)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeAndEncrypt(
        entries: List<HistoryEntry>,
        key: SecretKey,
        aad: ByteArray = HISTORY_AAD
    ): ByteArray {
        val rawBytes = json.encodeToString(entries).toByteArray(Charsets.UTF_8)
        return CryptoWipe.useAndWipe(rawBytes) { bytes ->
            AesGcmCipher.encrypt(bytes, key, aad)
        }
    }

    fun decryptAndDecode(
        envelope: ByteArray,
        key: SecretKey,
        aad: ByteArray = HISTORY_AAD
    ): List<HistoryEntry> {
        val plaintext = AesGcmCipher.decrypt(envelope, key, aad)
        return CryptoWipe.useAndWipe(plaintext) { bytes ->
            json.decodeFromString(String(bytes, Charsets.UTF_8))
        }
    }
}
