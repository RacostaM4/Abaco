package com.noctuasilens.calculadora.data.storage

import android.content.Context
import com.noctuasilens.calculadora.domain.model.HistoryEntry
import com.noctuasilens.core.crypto.AndroidKeyStoreProvider
import java.io.File
import java.io.IOException
import javax.crypto.SecretKey

/**
 * Local-only AES-256-GCM encrypted calculation history store backed by AndroidKeyStore.
 * Uses atomic temp-file replacement to prevent torn writes.
 */
class EncryptedHistoryRepository(
    context: Context,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {
    private val historyFile = File(context.filesDir, HISTORY_FILE_NAME)
    private val tempFile = File(context.filesDir, "$HISTORY_FILE_NAME.tmp")

    @Synchronized
    fun loadHistory(): List<HistoryEntry> {
        if (!historyFile.exists()) return emptyList()
        return try {
            val envelope = historyFile.readBytes()
            val key = getOrCreateKey()
            HistoryCodec.decryptAndDecode(envelope, key)
                .sortedByDescending { it.timestampMs }
                .take(maxEntries)
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun saveHistory(entries: List<HistoryEntry>) {
        val capped = entries.take(maxEntries)
        val key = getOrCreateKey()
        val envelope = HistoryCodec.encodeAndEncrypt(capped, key)
        tempFile.writeBytes(envelope)
        if (!tempFile.renameTo(historyFile)) {
            if (historyFile.exists() && !historyFile.delete()) {
                tempFile.delete()
                throw IOException("Failed to replace encrypted history file")
            }
            if (!tempFile.renameTo(historyFile)) {
                historyFile.writeBytes(envelope)
                tempFile.delete()
            }
        }
    }

    @Synchronized
    fun wipeAll() {
        if (tempFile.exists()) tempFile.delete()
        if (historyFile.exists()) historyFile.delete()
    }

    private fun getOrCreateKey(): SecretKey =
        AndroidKeyStoreProvider.getOrCreateAesKey(
            alias = KEY_ALIAS,
            requireUserAuth = false
        )

    companion object {
        private const val KEY_ALIAS = "cifra_history_master_v1"
        private const val HISTORY_FILE_NAME = "cifra_history.enc"
        const val DEFAULT_MAX_ENTRIES = 120
    }
}
