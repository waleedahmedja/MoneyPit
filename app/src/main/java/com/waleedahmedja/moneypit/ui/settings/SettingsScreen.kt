package com.waleedahmedja.moneypit.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.domain.SupportedCurrencies
import com.waleedahmedja.moneypit.preferences.ThemeMode
import com.waleedahmedja.moneypit.preferences.UserPreferences

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onThemeChange: (ThemeMode) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onIncomeTrackingChange: (Boolean) -> Unit,
    onCharityEnabledChange: (Boolean) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenCharity: () -> Unit,
    onOpenAbout: () -> Unit,
    backupViewModel: BackupViewModel
) {
    var showCurrencyPicker by rememberSaveable { mutableStateOf(false) }
    val currencyLabel = remember(preferences.currencyCode) { SupportedCurrencies.label(preferences.currencyCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        SectionLabel(stringResource(R.string.settings_appearance))
        SettingsCard {
            ThemeOptions(selected = preferences.theme, onSelect = onThemeChange)
        }

        SectionLabel(stringResource(R.string.settings_currency))
        SettingsCard {
            NavRow(
                title = currencyLabel,
                body = stringResource(R.string.currency_no_conversion),
                onClick = { showCurrencyPicker = true }
            )
        }

        SectionLabel(stringResource(R.string.settings_transactions))
        SettingsCard {
            ToggleRow(
                title = stringResource(R.string.income_tracking_title),
                body = stringResource(R.string.income_tracking_body),
                checked = preferences.incomeTrackingEnabled,
                onCheckedChange = onIncomeTrackingChange
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavRow(
                title = stringResource(R.string.categories_manage),
                body = stringResource(R.string.categories_manage_body),
                onClick = onOpenCategories
            )
        }

        SectionLabel(stringResource(R.string.settings_charity))
        SettingsCard {
            ToggleRow(
                title = stringResource(R.string.charity_tracking_title),
                body = stringResource(R.string.charity_tracking_body),
                checked = preferences.charityEnabled,
                onCheckedChange = onCharityEnabledChange
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavRow(
                title = stringResource(R.string.charity_open_title),
                body = stringResource(R.string.charity_open_body),
                onClick = onOpenCharity
            )
        }

        SectionLabel(stringResource(R.string.settings_backup))
        BackupSection(backupViewModel)

        SectionLabel(stringResource(R.string.settings_about))
        SettingsCard {
            NavRow(
                title = stringResource(R.string.about_title),
                body = stringResource(R.string.about_row_body),
                onClick = onOpenAbout
            )
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selected = preferences.currencyCode,
            onSelect = {
                onCurrencyChange(it)
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp)
    )
}

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column { content() }
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    body: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch)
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
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun NavRow(title: String, body: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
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
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The three appearance choices. Shared with onboarding. */
@Composable
internal fun ThemeOptions(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Column(Modifier.selectableGroup()) {
        ThemeOption(R.string.theme_dark, ThemeMode.DARK, selected, onSelect)
        ThemeOption(R.string.theme_light, ThemeMode.LIGHT, selected, onSelect)
        ThemeOption(R.string.theme_system, ThemeMode.SYSTEM, selected, onSelect)
    }
}

@Composable
private fun ThemeOption(
    labelRes: Int,
    mode: ThemeMode,
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                role = Role.RadioButton
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = mode == selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}
