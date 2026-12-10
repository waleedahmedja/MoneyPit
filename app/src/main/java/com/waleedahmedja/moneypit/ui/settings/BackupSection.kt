package com.waleedahmedja.moneypit.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.data.backup.BackupError
import com.waleedahmedja.moneypit.data.backup.RestoreFailure
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val dateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

private fun formatMillis(millis: Long): String =
    dateTimeFormatter.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

/** Accepts the ISO time written in the file; falls back to the raw text if it cannot be read. */
private fun formatExportedAt(text: String): String =
    runCatching { dateTimeFormatter.format(Instant.parse(text).atZone(ZoneId.systemDefault())) }
        .getOrDefault(text)

/** Export / restore rows plus every dialog they need. Insert it under a section label in Settings. */
@Composable
fun BackupSection(viewModel: BackupViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportTo(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.chooseRestoreFile(uri) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            BackupRow(
                title = stringResource(R.string.backup_export_title),
                body = stringResource(R.string.backup_export_body),
                enabled = !state.isWorking,
                onClick = { exportLauncher.launch(viewModel.suggestedFileName()) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BackupRow(
                title = stringResource(R.string.backup_restore_title),
                body = stringResource(R.string.backup_restore_body),
                enabled = !state.isWorking,
                // Any file type is offered because some file managers label .json files unusually.
                // The file's CONTENT is what gets validated.
                onClick = { importLauncher.launch(arrayOf("*/*")) }
            )
            state.snapshotSavedAt?.let { savedAt ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BackupRow(
                    title = stringResource(R.string.backup_undo_title),
                    body = stringResource(R.string.backup_undo_body, formatMillis(savedAt)),
                    enabled = !state.isWorking,
                    onClick = viewModel::chooseSnapshot
                )
            }
        }
    }

    if (state.isWorking) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text(stringResource(R.string.backup_working)) },
            text = { CircularProgressIndicator() }
        )
    }

    state.pending?.let { pending ->
        val snapshot = pending.backup.snapshot
        AlertDialog(
            onDismissRequest = viewModel::cancelRestore,
            title = { Text(stringResource(R.string.backup_restore_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.backup_restore_confirm_body,
                        formatExportedAt(pending.backup.exportedAt),
                        snapshot.transactions.size,
                        snapshot.categories.size,
                        snapshot.charityDonations.size
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRestore) {
                    Text(stringResource(R.string.backup_replace), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelRestore) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    state.result?.let { result ->
        val (title, message, detail) = describe(result)
        AlertDialog(
            onDismissRequest = viewModel::dismissResult,
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(message)
                    if (detail != null) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissResult) { Text(stringResource(R.string.ok)) }
            }
        )
    }
}

@Composable
private fun BackupRow(title: String, body: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Title, message and optional technical detail for a finished operation. */
@Composable
private fun describe(result: BackupResult): Triple<String, String, String?> = when (result) {
    BackupResult.ExportDone -> Triple(
        stringResource(R.string.backup_export_done_title),
        stringResource(R.string.backup_export_done_body),
        null
    )
    BackupResult.ExportFailed -> Triple(
        stringResource(R.string.backup_export_failed_title),
        stringResource(R.string.backup_export_failed_body),
        null
    )
    is BackupResult.FileRejected -> Triple(
        stringResource(R.string.backup_rejected_title),
        stringResource(errorMessage(result.error)) + " " + stringResource(R.string.backup_existing_unchanged),
        result.detail
    )
    is BackupResult.RestoreDone -> Triple(
        stringResource(R.string.backup_restore_done_title),
        stringResource(
            if (result.preferencesApplied) R.string.backup_restore_done_body
            else R.string.backup_restore_done_prefs
        ),
        null
    )
    is BackupResult.RestoreFailed -> Triple(
        stringResource(R.string.backup_restore_failed_title),
        stringResource(
            when (result.reason) {
                RestoreFailure.SNAPSHOT_FAILED -> R.string.backup_restore_failed_snapshot
                RestoreFailure.REPLACE_FAILED -> R.string.backup_restore_failed_replace
            }
        ),
        null
    )
}

private fun errorMessage(error: BackupError): Int = when (error) {
    BackupError.EMPTY -> R.string.backup_error_empty
    BackupError.NOT_JSON -> R.string.backup_error_not_json
    BackupError.NOT_A_BACKUP -> R.string.backup_error_not_backup
    BackupError.NEWER_VERSION -> R.string.backup_error_newer
    BackupError.INVALID_FIELDS -> R.string.backup_error_fields
    BackupError.CHECKSUM_MISMATCH -> R.string.backup_error_checksum
    BackupError.INVALID_DATA -> R.string.backup_error_data
    BackupError.TOO_LARGE -> R.string.backup_error_large
    BackupError.FILE_UNREADABLE -> R.string.backup_error_unreadable
}
