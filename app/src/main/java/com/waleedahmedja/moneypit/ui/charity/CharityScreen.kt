package com.waleedahmedja.moneypit.ui.charity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.data.db.CharityDonationEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthReviewEntity
import com.waleedahmedja.moneypit.data.repository.PendingReview
import com.waleedahmedja.moneypit.domain.CharityInput
import com.waleedahmedja.moneypit.domain.CharityInputError
import com.waleedahmedja.moneypit.domain.CharityProgress
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.ui.components.MonthSelector
import com.waleedahmedja.moneypit.ui.components.formatMonth
import com.waleedahmedja.moneypit.ui.theme.LocalMoneyColors
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

private fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toPickerDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun percentText(value: BigDecimal): String = value.stripTrailingZeros().toPlainString()

@Composable
fun CharityScreen(viewModel: CharityViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.charity_donation_deleted)
    val undoLabel = stringResource(R.string.undo)

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var settingsError by remember { mutableStateOf<CharityInputError?>(null) }
    // Held while the "you are changing a past month" confirmation is open.
    var pendingBasis by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPercent by rememberSaveable { mutableStateOf<String?>(null) }

    var showDonationDialog by rememberSaveable { mutableStateOf(false) }
    var editingDonationId by rememberSaveable { mutableStateOf<String?>(null) }
    var reviewMonthId by rememberSaveable { mutableStateOf<String?>(null) }

    val record = state.record

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            // Donations can always be added, even after the target is reached.
            if (record != null) {
                FloatingActionButton(
                    onClick = {
                        editingDonationId = null
                        showDonationDialog = true
                    },
                    containerColor = LocalMoneyColors.current.accent,
                    contentColor = LocalMoneyColors.current.onAccent
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.charity_add_donation))
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Text(
                    text = stringResource(R.string.charity_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "month") {
                    MonthSelector(
                        month = state.month,
                        canGoPrevious = state.canGoPrevious,
                        canGoNext = state.canGoNext,
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth
                    )
                }

                // A quiet reminder, never a popup: tap to review a month that has ended.
                items(state.pendingReviews, key = { "pending-${it.month.id}" }) { pending ->
                    PendingReviewBanner(pending) { reviewMonthId = pending.month.id }
                }

                if (!state.isLoading) {
                    if (record == null) {
                        item(key = "no-record") {
                            NoRecordCard(month = state.month, onSetUp = viewModel::setUpMonth)
                        }
                    } else {
                        item(key = "summary") {
                            SummaryCard(
                                record = record,
                                progress = state.progress,
                                currencyCode = state.currencyCode,
                                onEdit = {
                                    settingsError = null
                                    showSettings = true
                                }
                            )
                        }
                        state.review?.let { review ->
                            item(key = "review") { ReviewCard(review, state.currencyCode) }
                        }
                        item(key = "donations-header") {
                            Text(
                                text = stringResource(R.string.charity_donations),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                        if (state.donations.isEmpty()) {
                            item(key = "no-donations") {
                                Text(
                                    text = stringResource(R.string.charity_no_donations),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(state.donations, key = { it.id }) { donation ->
                                DonationRow(
                                    donation = donation,
                                    currencyCode = state.currencyCode,
                                    onClick = {
                                        editingDonationId = donation.id
                                        showDonationDialog = true
                                    },
                                    onDelete = {
                                        viewModel.deleteDonation(donation)
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val result = snackbarHostState.showSnackbar(
                                                message = deletedMessage,
                                                actionLabel = undoLabel,
                                                duration = SnackbarDuration.Long
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.undoDeleteDonation(donation)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- Settings (calculation amount + percentage for the selected month) ----
    if (showSettings && record != null) {
        CharitySettingsDialog(
            record = record,
            month = state.month,
            error = settingsError,
            onDismiss = { showSettings = false },
            onSave = { basis, percent ->
                val invalid = viewModel.validateSettings(basis, percent)
                if (invalid != null) {
                    settingsError = invalid
                } else if (state.isPastMonth) {
                    pendingBasis = basis
                    pendingPercent = percent
                } else {
                    viewModel.saveSettings(basis, percent) { result ->
                        if (result == null) showSettings = false else settingsError = result
                    }
                }
            }
        )
    }
    val confirmBasis = pendingBasis
    val confirmPercent = pendingPercent
    if (confirmBasis != null && confirmPercent != null) {
        AlertDialog(
            onDismissRequest = {
                pendingBasis = null
                pendingPercent = null
            },
            title = { Text(stringResource(R.string.charity_past_title)) },
            text = { Text(stringResource(R.string.charity_past_body, formatMonth(state.month))) },
            confirmButton = {
                TextButton(onClick = {
                    pendingBasis = null
                    pendingPercent = null
                    viewModel.saveSettings(confirmBasis, confirmPercent) { result ->
                        if (result == null) showSettings = false else settingsError = result
                    }
                }) { Text(stringResource(R.string.charity_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingBasis = null
                    pendingPercent = null
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    // ---- Add / edit donation ----
    if (showDonationDialog && record != null) {
        val editing = state.donations.firstOrNull { it.id == editingDonationId }
        var donationError by remember(showDonationDialog, editingDonationId) {
            mutableStateOf<CharityInputError?>(null)
        }
        DonationDialog(
            initial = editing,
            month = state.month,
            fractionDigits = state.fractionDigits,
            currencyCode = state.currencyCode,
            error = donationError,
            onDismiss = { showDonationDialog = false },
            onSave = { amount, description, date ->
                viewModel.saveDonation(editing, amount, description, date) { result ->
                    if (result == null) showDonationDialog = false else donationError = result
                }
            }
        )
    }

    // ---- Month-end review (only when the user opens it) ----
    val reviewing = state.pendingReviews.firstOrNull { it.month.id == reviewMonthId }
    if (reviewing != null) {
        ReviewDialog(
            pending = reviewing,
            currencyCode = state.currencyCode,
            onDismiss = { reviewMonthId = null },
            onComplete = { note ->
                viewModel.completeReview(reviewing.month, note) { reviewMonthId = null }
            }
        )
    }
}

@Composable
private fun PendingReviewBanner(pending: PendingReview, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.charity_review_ready, formatMonth(pending.month.yearMonth)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.charity_review_action),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun NoRecordCard(month: YearMonth, onSetUp: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.charity_no_record_title, formatMonth(month)),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.charity_no_record_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onSetUp) { Text(stringResource(R.string.charity_setup)) }
        }
    }
}

@Composable
private fun SummaryCard(
    record: CharityMonthEntity,
    progress: CharityProgress?,
    currencyCode: String,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.charity_target),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (progress == null || !progress.isConfigured) {
                Text(
                    text = stringResource(R.string.charity_set_amount_prompt),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                val target = remember(progress.target, currencyCode) { Money.format(progress.target, currencyCode) }
                val donated = remember(progress.donated, currencyCode) { Money.format(progress.donated, currencyCode) }
                Text(
                    text = target,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = stringResource(R.string.charity_donated, donated),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (progress.extra.signum() > 0) {
                        stringResource(R.string.charity_extra, Money.format(progress.extra, currencyCode))
                    } else if (progress.remaining.signum() > 0) {
                        stringResource(R.string.charity_remaining, Money.format(progress.remaining, currencyCode))
                    } else {
                        stringResource(R.string.charity_target_reached)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val basisText = remember(record.basis, currencyCode) { Money.format(record.basis, currencyCode) }
                Text(
                    text = stringResource(R.string.charity_basis_line, percentText(record.percentage) + "%", basisText),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onEdit) {
                    Text(
                        stringResource(
                            if (progress == null || !progress.isConfigured) R.string.charity_set_amount
                            else R.string.charity_edit
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(review: CharityMonthReviewEntity, currencyCode: String) {
    val reviewedOn = remember(review.completedAt) {
        dateFormatter.format(Instant.ofEpochMilli(review.completedAt).atZone(ZoneId.systemDefault()).toLocalDate())
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.charity_reviewed_on, reviewedOn),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            ReviewFigures(
                basis = review.finalBasis,
                percentage = review.finalPercentage,
                target = review.finalTarget,
                donated = review.totalDonated,
                unfulfilled = review.unfulfilledAmount,
                extra = review.extraAmount,
                currencyCode = currencyCode
            )
            review.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Text(
                text = stringResource(R.string.charity_reviewed_after),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ReviewFigures(
    basis: BigDecimal,
    percentage: BigDecimal,
    target: BigDecimal,
    donated: BigDecimal,
    unfulfilled: BigDecimal,
    extra: BigDecimal,
    currencyCode: String
) {
    fun money(v: BigDecimal) = Money.format(v, currencyCode)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.charity_basis_line, percentText(percentage) + "%", money(basis)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FigureLine(stringResource(R.string.charity_target), money(target))
        FigureLine(stringResource(R.string.charity_review_donated), money(donated))
        when {
            unfulfilled.signum() > 0 -> FigureLine(stringResource(R.string.charity_review_unfulfilled), money(unfulfilled))
            extra.signum() > 0 -> FigureLine(stringResource(R.string.charity_review_extra), money(extra))
            else -> Text(
                text = stringResource(R.string.charity_target_reached),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FigureLine(label: String, value: String) {
    Row {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun DonationRow(
    donation: CharityDonationEntity,
    currencyCode: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val amount = remember(donation.amount, currencyCode) { Money.format(donation.amount, currencyCode) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = donation.description ?: stringResource(R.string.charity_donation_default),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = dateFormatter.format(donation.date),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
        }
    }
}

@Composable
private fun CharitySettingsDialog(
    record: CharityMonthEntity,
    month: YearMonth,
    error: CharityInputError?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var basis by rememberSaveable(record.id) {
        mutableStateOf(if (record.basis.signum() == 0) "" else record.basis.stripTrailingZeros().toPlainString())
    }
    var percent by rememberSaveable(record.id) { mutableStateOf(percentText(record.percentage)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.charity_settings_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = basis,
                    onValueChange = { text -> CharityInput.sanitizeDecimal(text)?.let { basis = it } },
                    label = { Text(stringResource(R.string.charity_basis_label)) },
                    singleLine = true,
                    isError = error == CharityInputError.BASIS_INVALID || error == CharityInputError.BASIS_TOO_MANY_DECIMALS,
                    supportingText = charityErrorFor(error, basisField = true)?.let { message -> { Text(message) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = percent,
                    onValueChange = { text -> CharityInput.sanitizeDecimal(text, maxLength = 6)?.let { percent = it } },
                    label = { Text(stringResource(R.string.charity_percent_label)) },
                    suffix = { Text("%") },
                    singleLine = true,
                    isError = error == CharityInputError.PERCENT_INVALID ||
                        error == CharityInputError.PERCENT_TOO_MANY_DECIMALS ||
                        error == CharityInputError.PERCENT_TOO_HIGH,
                    supportingText = charityErrorFor(error, basisField = false)?.let { message -> { Text(message) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error == CharityInputError.SAVE_FAILED) {
                    Text(
                        text = stringResource(R.string.error_save_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    text = stringResource(R.string.charity_settings_note, formatMonth(month)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(basis, percent) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** Error text for one of the two settings fields, or null if the error belongs to the other field. */
@Composable
private fun charityErrorFor(error: CharityInputError?, basisField: Boolean): String? = when (error) {
    CharityInputError.BASIS_INVALID -> if (basisField) stringResource(R.string.error_amount_invalid) else null
    CharityInputError.BASIS_TOO_MANY_DECIMALS -> if (basisField) stringResource(R.string.error_amount_decimals, 2) else null
    CharityInputError.PERCENT_INVALID -> if (!basisField) stringResource(R.string.charity_error_percent_invalid) else null
    CharityInputError.PERCENT_TOO_MANY_DECIMALS -> if (!basisField) stringResource(R.string.charity_error_percent_decimals) else null
    CharityInputError.PERCENT_TOO_HIGH -> if (!basisField) stringResource(R.string.charity_error_percent_high) else null
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DonationDialog(
    initial: CharityDonationEntity?,
    month: YearMonth,
    fractionDigits: Int,
    currencyCode: String,
    error: CharityInputError?,
    onDismiss: () -> Unit,
    onSave: (String, String, LocalDate) -> Unit
) {
    val today = LocalDate.now()
    // A donation belongs to the month being viewed, and cannot be dated in the future.
    val defaultDate = initial?.date ?: if (month == YearMonth.from(today)) today else month.atEndOfMonth()

    var amount by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.amount?.toPlainString() ?: "")
    }
    var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description ?: "") }
    var dateIso by rememberSaveable(initial?.id) { mutableStateOf(defaultDate.toString()) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val date = runCatching { LocalDate.parse(dateIso) }.getOrDefault(defaultDate)

    val amountMessage = when (error) {
        CharityInputError.AMOUNT_INVALID -> stringResource(R.string.error_amount_invalid)
        CharityInputError.AMOUNT_TOO_MANY_DECIMALS ->
            if (fractionDigits == 0) stringResource(R.string.error_amount_whole)
            else stringResource(R.string.error_amount_decimals, fractionDigits)
        CharityInputError.AMOUNT_NOT_POSITIVE -> stringResource(R.string.error_amount_positive)
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (initial == null) R.string.charity_add_donation else R.string.charity_edit_donation))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { text -> CharityInput.sanitizeDecimal(text)?.let { amount = it } },
                    label = { Text(stringResource(R.string.amount_label)) },
                    prefix = { Text(currencyCode) },
                    singleLine = true,
                    isError = amountMessage != null,
                    supportingText = amountMessage?.let { message -> { Text(message) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text(stringResource(R.string.description_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { showPicker = true }) { Text(dateFormatter.format(date)) }
                if (error == CharityInputError.SAVE_FAILED) {
                    Text(
                        text = stringResource(R.string.error_save_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(amount, description, date) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )

    if (showPicker) {
        val selectable = remember(month) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = utcTimeMillis.toPickerDate()
                    return YearMonth.from(d) == month && !d.isAfter(LocalDate.now())
                }

                override fun isSelectableYear(year: Int): Boolean = year == month.year
            }
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.toPickerMillis(),
            selectableDates = selectable
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { dateIso = it.toPickerDate().toString() }
                    showPicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun ReviewDialog(
    pending: PendingReview,
    currencyCode: String,
    onDismiss: () -> Unit,
    onComplete: (String) -> Unit
) {
    var note by rememberSaveable(pending.month.id) { mutableStateOf("") }
    val month = pending.month
    val progress = pending.progress

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.charity_review_title, formatMonth(month.yearMonth))) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReviewFigures(
                    basis = month.basis,
                    percentage = month.percentage,
                    target = progress.target,
                    donated = progress.donated,
                    unfulfilled = progress.remaining,
                    extra = progress.extra,
                    currencyCode = currencyCode
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(stringResource(R.string.charity_review_note_label)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                // Never framed as a debt, and never carried into another month.
                Text(
                    text = stringResource(R.string.charity_review_reminder),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onComplete(note) }) { Text(stringResource(R.string.charity_review_complete)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.charity_review_later)) } }
    )
}
