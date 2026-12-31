package com.noctuasilens.calculadora.data.storage

import android.content.Context
import androidx.core.util.AtomicFile
import com.noctuasilens.calculadora.domain.model.HistoryEntry
import com.noctuasilens.core.crypto.AndroidKeyStoreProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.crypto.SecretKey

/**
 * Local-only AES-256-GCM encrypted calculation history store backed by AndroidKeyStore.
 * Uses [AtomicFile] for crash-safe atomic writes and fails closed on decrypt/load errors
 * so unreadable history files are never silently overwritten until explicitly wiped.
 */
class EncryptedHistoryRepository(
    context: Context,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {
    private val historyFile = File(context.filesDir, HISTORY_FILE_NAME)
    private val backupFile = File(context.filesDir, "$HISTORY_FILE_NAME.bak")
    private val legacyTempFile = File(context.filesDir, "$HISTORY_FILE_NAME.tmp")
    private val atomicFile = AtomicFile(historyFile)

    @Volatile
    var lastLoadFailed: Boolean = false
        private set

    @Synchronized
    fun loadHistoryResult(): Result<List<HistoryEntry>> {
        if (!historyFile.exists() && !backupFile.exists()) {
            lastLoadFailed = false
            return Result.success(emptyList())
        }
        return try {
            val envelope = atomicFile.readFully()
            val key = getOrCreateKey()
            val entries = HistoryCodec.decryptAndDecode(envelope, key)
                .sortedByDescending { it.timestampMs }
                .take(maxEntries)
            lastLoadFailed = false
            Result.success(entries)
        } catch (e: Exception) {
            lastLoadFailed = true
            Result.failure(e)
        }
    }

    @Synchronized
    fun loadHistory(): List<HistoryEntry> =
        loadHistoryResult().getOrElse { emptyList() }

    @Synchronized
    fun saveHistory(entries: List<HistoryEntry>): Boolean {
        if (lastLoadFailed) {
            return false
        }
        val capped = entries.take(maxEntries)
        val key = getOrCreateKey()
        val envelope = HistoryCodec.encodeAndEncrypt(capped, key)
        var stream: FileOutputStream? = null
        try {
            stream = atomicFile.startWrite()
            stream.write(envelope)
            stream.flush()
            atomicFile.finishWrite(stream)
            stream = null
            return true
        } catch (e: IOException) {
            if (stream != null) {
                atomicFile.failWrite(stream)
            }
            throw e
        }
    }

    @Synchronized
    fun wipeAll() {
        if (legacyTempFile.exists()) legacyTempFile.delete()
        atomicFile.delete()
        lastLoadFailed = false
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
