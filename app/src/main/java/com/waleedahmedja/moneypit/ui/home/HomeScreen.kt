package com.waleedahmedja.moneypit.ui.home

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.domain.CharityProgress
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.ui.components.MonthSelector
import com.waleedahmedja.moneypit.ui.components.formatMonth
import com.waleedahmedja.moneypit.ui.theme.LocalMoneyColors
import com.waleedahmedja.moneypit.ui.transactions.TransactionRow
import java.math.BigDecimal

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onViewAllClick: () -> Unit,
    onCharityClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Insets are already handled by the outer scaffold, so this one adds none.
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = LocalMoneyColors.current.accent,
                contentColor = LocalMoneyColors.current.onAccent
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_transaction))
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "identity") { Identity() }
            item(key = "month") {
                MonthSelector(
                    month = state.month,
                    canGoPrevious = state.canGoPrevious,
                    canGoNext = state.canGoNext,
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth
                )
            }
            item(key = "spent") { SpentBlock(state) }
            if (state.incomeEnabled) {
                item(key = "income") { IncomeCard(state) }
            }
            if (state.charityEnabled) {
                item(key = "charity") { CharityCard(state.charity, state.currencyCode, onCharityClick) }
            }
            item(key = "recent-header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_recent),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.recent.isNotEmpty()) {
                        TextButton(onClick = onViewAllClick) {
                            Text(stringResource(R.string.home_view_all))
                        }
                    }
                }
            }
            if (!state.isLoading) {
                if (state.recent.isEmpty()) {
                    item(key = "recent-empty") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(
                                        R.string.activity_empty_month_title,
                                        formatMonth(state.month)
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.activity_empty_month_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.recent, key = { it.transaction.id }) { row ->
                        TransactionRow(
                            transaction = row.transaction,
                            categoryName = row.categoryName,
                            currencyCode = state.currencyCode,
                            onClick = { onEditClick(row.transaction.id) },
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Identity() {
    Column(Modifier.padding(top = 16.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Shrinks the big figure for very large amounts so it never overflows or wraps. */
private fun figureSize(textLength: Int): TextUnit = when {
    textLength <= 14 -> 44.sp
    textLength <= 18 -> 34.sp
    textLength <= 24 -> 26.sp
    else -> 20.sp
}

@Composable
private fun SpentBlock(state: HomeUiState) {
    val spentText = remember(state.spent, state.currencyCode) {
        Money.format(state.spent, state.currencyCode)
    }
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(
            text = stringResource(R.string.home_total_expenses),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = spentText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = figureSize(spentText.length),
                lineHeight = TextUnit.Unspecified
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        if (state.planned.signum() > 0) {
            val plannedText = remember(state.planned, state.currencyCode) {
                Money.format(state.planned, state.currencyCode)
            }
            Text(
                text = stringResource(R.string.home_planned, plannedText),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun IncomeCard(state: HomeUiState) {
    val colors = LocalMoneyColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmountRow(stringResource(R.string.home_income), state.income, state.currencyCode, colors.income)
            AmountRow(
                stringResource(R.string.home_expenses),
                state.spent,
                state.currencyCode,
                MaterialTheme.colorScheme.onSurface
            )
            val differenceColor = when {
                state.difference.signum() > 0 -> colors.income
                state.difference.signum() < 0 -> colors.expense
                else -> MaterialTheme.colorScheme.onSurface
            }
            AmountRow(stringResource(R.string.home_difference), state.difference, state.currencyCode, differenceColor)
            Text(
                text = stringResource(R.string.home_difference_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AmountRow(label: String, amount: BigDecimal, currencyCode: String, color: Color) {
    val text = remember(amount, currencyCode) { Money.format(amount, currencyCode) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(text = text, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1)
    }
}

/** Small, quiet charity summary. Tapping it opens the Charity screen. */
@Composable
private fun CharityCard(progress: CharityProgress?, currencyCode: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.home_charity_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (progress == null || !progress.isConfigured) {
                Text(
                    text = stringResource(R.string.home_charity_not_set),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val donated = remember(progress.donated, currencyCode) { Money.format(progress.donated, currencyCode) }
                val target = remember(progress.target, currencyCode) { Money.format(progress.target, currencyCode) }
                Text(
                    text = stringResource(R.string.home_charity_donated, donated, target),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                val detail = if (progress.extra.signum() > 0) {
                    stringResource(R.string.home_charity_extra, Money.format(progress.extra, currencyCode))
                } else {
                    stringResource(R.string.home_charity_remaining, Money.format(progress.remaining, currencyCode))
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
