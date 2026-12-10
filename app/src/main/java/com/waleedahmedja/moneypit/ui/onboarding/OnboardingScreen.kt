package com.waleedahmedja.moneypit.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.domain.CharityInput
import com.waleedahmedja.moneypit.domain.CharityInputError
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.domain.Parsed
import com.waleedahmedja.moneypit.domain.SupportedCurrencies
import com.waleedahmedja.moneypit.preferences.ThemeMode
import com.waleedahmedja.moneypit.preferences.UserPreferences
import com.waleedahmedja.moneypit.ui.settings.CurrencyPickerDialog
import com.waleedahmedja.moneypit.ui.settings.ThemeOptions
import com.waleedahmedja.moneypit.ui.settings.ToggleRow

private const val LAST_STEP = 2

/**
 * A short welcome: preferences, optional charity, then a quick orientation. Nothing here is
 * mandatory beyond tapping through, and everything can be changed later in Settings.
 */
@Composable
fun OnboardingScreen(
    preferences: UserPreferences,
    onThemeChange: (ThemeMode) -> Unit,
    onCurrencyChange: (String) -> Unit,
    viewModel: OnboardingViewModel
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var charityOn by rememberSaveable { mutableStateOf(true) }
    var basis by rememberSaveable { mutableStateOf("") }
    var percent by rememberSaveable { mutableStateOf("5") }
    var showCurrency by rememberSaveable { mutableStateOf(false) }
    var finishing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val digits = Money.fractionDigits(preferences.currencyCode)
    // The calculation amount is optional (it can be set later); the percentage always needs to be valid.
    val basisError = if (charityOn && basis.isNotBlank()) {
        (CharityInput.basis(basis, digits) as? Parsed.Err)?.error
    } else null
    val percentError = if (charityOn) (CharityInput.percentage(percent) as? Parsed.Err)?.error else null
    val canContinue = step != 1 || (basisError == null && percentError == null)

    BackHandler(enabled = step > 0 && !finishing) { step-- }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_step, step + 1, LAST_STEP + 1),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (step) {
                    0 -> PreferencesStep(
                        preferences = preferences,
                        onThemeChange = onThemeChange,
                        onChooseCurrency = { showCurrency = true }
                    )
                    1 -> CharityStep(
                        enabled = charityOn,
                        onEnabledChange = { charityOn = it },
                        basis = basis,
                        onBasisChange = { text -> CharityInput.sanitizeDecimal(text)?.let { basis = it } },
                        percent = percent,
                        onPercentChange = { text -> CharityInput.sanitizeDecimal(text, maxLength = 6)?.let { percent = it } },
                        currencyCode = preferences.currencyCode,
                        basisError = basisError,
                        percentError = percentError,
                        fractionDigits = digits
                    )
                    else -> ReadyStep()
                }
                if (failed) {
                    Text(
                        text = stringResource(R.string.error_save_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    TextButton(onClick = { step-- }, enabled = !finishing) {
                        Text(stringResource(R.string.back))
                    }
                }
                Spacer(Modifier.weight(1f))
                if (step == 1) {
                    TextButton(onClick = {
                        charityOn = false
                        step++
                    }) { Text(stringResource(R.string.onboarding_skip_charity)) }
                }
                Button(
                    enabled = canContinue && !finishing,
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        if (step < LAST_STEP) {
                            step++
                        } else {
                            finishing = true
                            failed = false
                            viewModel.finish(charityOn, basis, percent, digits) { ok ->
                                // On success the whole screen is replaced, so only failure needs handling.
                                if (!ok) {
                                    finishing = false
                                    failed = true
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        stringResource(
                            if (step == LAST_STEP) R.string.onboarding_start else R.string.onboarding_next
                        )
                    )
                }
            }
        }
    }

    if (showCurrency) {
        CurrencyPickerDialog(
            selected = preferences.currencyCode,
            onSelect = {
                onCurrencyChange(it)
                showCurrency = false
            },
            onDismiss = { showCurrency = false }
        )
    }
}

@Composable
private fun PreferencesStep(
    preferences: UserPreferences,
    onThemeChange: (ThemeMode) -> Unit,
    onChooseCurrency: () -> Unit
) {
    Text(
        text = stringResource(R.string.onboarding_welcome),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Text(
        text = stringResource(R.string.tagline),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Text(
        text = stringResource(R.string.settings_currency),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedButton(
        onClick = onChooseCurrency,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) { Text(SupportedCurrencies.label(preferences.currencyCode)) }
    Text(
        text = stringResource(R.string.currency_no_conversion),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Text(
        text = stringResource(R.string.settings_appearance),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        ThemeOptions(selected = preferences.theme, onSelect = onThemeChange)
    }
}

@Composable
private fun CharityStep(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    basis: String,
    onBasisChange: (String) -> Unit,
    percent: String,
    onPercentChange: (String) -> Unit,
    currencyCode: String,
    basisError: CharityInputError?,
    percentError: CharityInputError?,
    fractionDigits: Int
) {
    Text(
        text = stringResource(R.string.onboarding_charity_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Text(
        text = stringResource(R.string.onboarding_charity_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        ToggleRow(
            title = stringResource(R.string.charity_tracking_title),
            body = stringResource(R.string.charity_tracking_body),
            checked = enabled,
            onCheckedChange = onEnabledChange
        )
    }
    if (enabled) {
        val basisMessage = when (basisError) {
            CharityInputError.BASIS_INVALID -> stringResource(R.string.error_amount_invalid)
            CharityInputError.BASIS_TOO_MANY_DECIMALS ->
                if (fractionDigits == 0) stringResource(R.string.error_amount_whole)
                else stringResource(R.string.error_amount_decimals, fractionDigits)
            else -> null
        }
        OutlinedTextField(
            value = basis,
            onValueChange = onBasisChange,
            label = { Text(stringResource(R.string.charity_basis_label)) },
            prefix = { Text(currencyCode) },
            singleLine = true,
            isError = basisMessage != null,
            supportingText = {
                Text(basisMessage ?: stringResource(R.string.onboarding_basis_hint))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        val percentMessage = when (percentError) {
            CharityInputError.PERCENT_INVALID -> stringResource(R.string.charity_error_percent_invalid)
            CharityInputError.PERCENT_TOO_MANY_DECIMALS -> stringResource(R.string.charity_error_percent_decimals)
            CharityInputError.PERCENT_TOO_HIGH -> stringResource(R.string.charity_error_percent_high)
            else -> null
        }
        OutlinedTextField(
            value = percent,
            onValueChange = onPercentChange,
            label = { Text(stringResource(R.string.charity_percent_label)) },
            suffix = { Text("%") },
            singleLine = true,
            isError = percentMessage != null,
            supportingText = percentMessage?.let { message -> { Text(message) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ReadyStep() {
    Text(
        text = stringResource(R.string.onboarding_ready_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
    ReadyPoint(R.string.onboarding_ready_add)
    ReadyPoint(R.string.onboarding_ready_totals)
    ReadyPoint(R.string.onboarding_ready_local)
}

@Composable
private fun ReadyPoint(textRes: Int) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 8.dp, end = 12.dp)
                .heightIn(min = 6.dp)
        ) {
            Text(
                text = "\u2022",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
