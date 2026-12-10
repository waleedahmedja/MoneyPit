package com.waleedahmedja.moneypit.data.backup

import androidx.room.withTransaction
import com.waleedahmedja.moneypit.data.db.MoneyPitDatabase
import com.waleedahmedja.moneypit.preferences.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class RestoreFailure { SNAPSHOT_FAILED, REPLACE_FAILED }

sealed interface RestoreOutcome {
    /** [preferencesApplied] is false only if the data was restored but the settings write failed. */
    data class Success(val preferencesApplied: Boolean) : RestoreOutcome
    data class Failed(val reason: RestoreFailure) : RestoreOutcome
}

/**
 * Creates backups and performs restores.
 *
 * Restore guarantees:
 *  - Replace only: all current records are removed and the backup's records are inserted. There is
 *    no merging.
 *  - Recoverable: before anything is touched, the current data is saved as a snapshot file in the
 *    app's private storage. If that snapshot cannot be saved, the restore does not happen.
 *  - Atomic: the swap happens inside ONE database transaction. If anything fails, the database is
 *    rolled back to exactly what it was.
 *  - One operation at a time: a lock stops two backups/restores from overlapping.
 *
 * Settings (theme, currency...) live in a separate store, so they are applied after the database
 * swap succeeds.
 */
class BackupService(
    private val database: MoneyPitDatabase,
    private val readPreferences: suspend () -> UserPreferences,
    private val applyPreferences: suspend (UserPreferences) -> Unit,
    private val snapshotDir: File,
    private val appVersion: String,
    private val now: () -> Instant = { Instant.now() }
) {
    private val lock = Mutex()

    /** Reads everything in one consistent database transaction. */
    suspend fun readCurrent(): BackupSnapshot {
        val preferences = readPreferences()
        return database.withTransaction {
            val dao = database.backupDao()
            BackupSnapshot(
                categories = dao.categories(),
                transactions = dao.transactions(),
                charityMonths = dao.charityMonths(),
                charityDonations = dao.charityDonations(),
                charityReviews = dao.charityReviews(),
                preferences = preferences
            )
        }
    }

    /** The full backup file contents as text. */
    suspend fun createBackupJson(): String = lock.withLock {
        BackupCodec.encode(readCurrent(), appVersion, now())
    }

    fun parse(text: String): DecodeResult = BackupCodec.decode(text)

    suspend fun restore(backup: ParsedBackup): RestoreOutcome = lock.withLock {
        // 1. Keep a way back. No snapshot, no restore.
        try {
            writeSnapshot(BackupCodec.encode(readCurrent(), appVersion, now()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return RestoreOutcome.Failed(RestoreFailure.SNAPSHOT_FAILED)
        }

        // 2. Replace everything in one transaction. An exception rolls it all back.
        try {
            database.withTransaction {
                val dao = database.backupDao()
                dao.deleteCharityReviews()
                dao.deleteCharityDonations()
                dao.deleteCharityMonths()
                dao.deleteTransactions()
                dao.deleteCategories()
                val data = backup.snapshot
                dao.insertCategories(data.categories)
                dao.insertCharityMonths(data.charityMonths)
                dao.insertTransactions(data.transactions)
                dao.insertCharityDonations(data.charityDonations)
                dao.insertCharityReviews(data.charityReviews)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return RestoreOutcome.Failed(RestoreFailure.REPLACE_FAILED)
        }

        // 3. Settings, separately (they are not in the database).
        val preferencesApplied = try {
            applyPreferences(backup.snapshot.preferences)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
        RestoreOutcome.Success(preferencesApplied)
    }

    // ---------------------------------------------------------------------------------------
    // Snapshots (the safety copy made before every restore)
    // ---------------------------------------------------------------------------------------

    /** Newest pre-restore snapshot, or null if there is none. */
    fun latestSnapshot(): File? = snapshotFiles().firstOrNull()

    fun readSnapshotText(): String? = latestSnapshot()?.let {
        try {
            it.readText(Charsets.UTF_8)
        } catch (e: IOException) {
            null
        }
    }

    private fun snapshotFiles(): List<File> =
        snapshotDir.listFiles { file ->
            file.isFile && file.name.startsWith(SNAPSHOT_PREFIX) && file.name.endsWith(SNAPSHOT_SUFFIX)
        }?.sortedByDescending { it.name } ?: emptyList()

    private fun writeSnapshot(json: String) {
        if (!snapshotDir.exists() && !snapshotDir.mkdirs()) throw IOException("Cannot create snapshot folder")
        val stamp = SNAPSHOT_STAMP.format(now().atZone(ZoneId.systemDefault()))
        val target = File(snapshotDir, "$SNAPSHOT_PREFIX$stamp$SNAPSHOT_SUFFIX")
        val temp = File(snapshotDir, "$SNAPSHOT_PREFIX$stamp.tmp")
        // Write to a temporary file first, so a half-written snapshot is never mistaken for a real one.
        temp.writeText(json, Charsets.UTF_8)
        if (!temp.renameTo(target)) {
            temp.delete()
            throw IOException("Cannot finalise snapshot")
        }
        // Keep only the newest few.
        snapshotFiles().drop(MAX_SNAPSHOTS).forEach { it.delete() }
    }

    companion object {
        private const val SNAPSHOT_PREFIX = "MoneyPit_PreRestore_"
        private const val SNAPSHOT_SUFFIX = ".json"
        private const val MAX_SNAPSHOTS = 3
        private val SNAPSHOT_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")
    }
}
