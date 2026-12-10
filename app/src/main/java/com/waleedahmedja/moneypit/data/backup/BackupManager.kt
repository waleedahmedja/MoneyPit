package com.waleedahmedja.moneypit.data.backup

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

sealed interface ReadResult {
    data class Success(val text: String) : ReadResult
    data class Failure(val error: BackupError) : ReadResult
}

/**
 * Moves backup text in and out of files the user picks with Android's file picker (Storage Access
 * Framework). No storage permission is needed: the system grants access to just the chosen file.
 */
class BackupManager(
    private val context: Context,
    val service: BackupService
) {

    /** Writes a fresh backup to [uri]. Returns false if the file could not be written. */
    suspend fun export(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val json = service.createBackupJson()
            val stream = context.contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
            stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            true
        } catch (e: IOException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    /** Reads the chosen file as text, refusing anything over [BackupCodec.MAX_BYTES]. */
    suspend fun readText(uri: Uri): ReadResult = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext ReadResult.Failure(BackupError.FILE_UNREADABLE)
            stream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > BackupCodec.MAX_BYTES) {
                        return@withContext ReadResult.Failure(BackupError.TOO_LARGE)
                    }
                    out.write(buffer, 0, read)
                }
                ReadResult.Success(String(out.toByteArray(), Charsets.UTF_8))
            }
        } catch (e: IOException) {
            ReadResult.Failure(BackupError.FILE_UNREADABLE)
        } catch (e: SecurityException) {
            ReadResult.Failure(BackupError.FILE_UNREADABLE)
        }
    }

    /** Text of the newest pre-restore snapshot, for "Undo last restore". */
    suspend fun readSnapshot(): ReadResult = withContext(Dispatchers.IO) {
        service.readSnapshotText()?.let { ReadResult.Success(it) }
            ?: ReadResult.Failure(BackupError.FILE_UNREADABLE)
    }
}
