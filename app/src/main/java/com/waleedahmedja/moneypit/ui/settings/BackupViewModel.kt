package com.waleedahmedja.moneypit.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.data.backup.BackupError
import com.waleedahmedja.moneypit.data.backup.BackupManager
import com.waleedahmedja.moneypit.data.backup.DecodeResult
import com.waleedahmedja.moneypit.data.backup.ParsedBackup
import com.waleedahmedja.moneypit.data.backup.ReadResult
import com.waleedahmedja.moneypit.data.backup.RestoreFailure
import com.waleedahmedja.moneypit.data.backup.RestoreOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** A backup that passed validation and is waiting for the user to confirm replacing their data. */
data class PendingRestore(val backup: ParsedBackup, val fromSnapshot: Boolean)

sealed interface BackupResult {
    data object ExportDone : BackupResult
    data object ExportFailed : BackupResult
    data class FileRejected(val error: BackupError, val detail: String?) : BackupResult
    data class RestoreDone(val preferencesApplied: Boolean) : BackupResult
    data class RestoreFailed(val reason: RestoreFailure) : BackupResult
}

data class BackupUiState(
    val isWorking: Boolean = false,
    val pending: PendingRestore? = null,
    val result: BackupResult? = null,
    /** When the "undo last restore" snapshot was saved (epoch millis), or null if none exists. */
    val snapshotSavedAt: Long? = null
)

class BackupViewModel(private val manager: BackupManager) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState(snapshotSavedAt = snapshotTime()))
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    fun suggestedFileName(): String = "MoneyPit_Backup_${LocalDate.now()}.json"

    fun exportTo(uri: Uri) {
        if (_state.value.isWorking) return
        _state.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val ok = manager.export(uri)
            _state.update {
                it.copy(isWorking = false, result = if (ok) BackupResult.ExportDone else BackupResult.ExportFailed)
            }
        }
    }

    /** Reads and fully validates the chosen file. Nothing is changed yet. */
    fun chooseRestoreFile(uri: Uri) {
        if (_state.value.isWorking) return
        _state.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            handleRead(manager.readText(uri), fromSnapshot = false)
        }
    }

    /** "Undo last restore": validates the safety snapshot exactly like any other backup. */
    fun chooseSnapshot() {
        if (_state.value.isWorking) return
        _state.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            handleRead(manager.readSnapshot(), fromSnapshot = true)
        }
    }

    private suspend fun handleRead(read: ReadResult, fromSnapshot: Boolean) {
        when (read) {
            is ReadResult.Failure -> finishWith(BackupResult.FileRejected(read.error, null))
            is ReadResult.Success -> {
                val decoded = withContext(Dispatchers.Default) { manager.service.parse(read.text) }
                when (decoded) {
                    is DecodeResult.Failure ->
                        finishWith(BackupResult.FileRejected(decoded.error, decoded.detail))
                    is DecodeResult.Success ->
                        _state.update {
                            it.copy(isWorking = false, pending = PendingRestore(decoded.backup, fromSnapshot))
                        }
                }
            }
        }
    }

    fun confirmRestore() {
        val pending = _state.value.pending ?: return
        if (_state.value.isWorking) return
        _state.update { it.copy(isWorking = true, pending = null) }
        viewModelScope.launch {
            val result = when (val outcome = manager.service.restore(pending.backup)) {
                is RestoreOutcome.Success -> BackupResult.RestoreDone(outcome.preferencesApplied)
                is RestoreOutcome.Failed -> BackupResult.RestoreFailed(outcome.reason)
            }
            _state.update { it.copy(isWorking = false, result = result, snapshotSavedAt = snapshotTime()) }
        }
    }

    fun cancelRestore() = _state.update { it.copy(pending = null) }

    fun dismissResult() = _state.update { it.copy(result = null) }

    private fun finishWith(result: BackupResult) = _state.update { it.copy(isWorking = false, result = result) }

    private fun snapshotTime(): Long? = manager.service.latestSnapshot()?.lastModified()

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { BackupViewModel(container.backupManager) }
        }
    }
}
