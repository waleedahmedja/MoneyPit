package com.waleedahmedja.moneypit.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.domain.MonthTotal
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.ui.categories.CategoryIcons
import com.waleedahmedja.moneypit.ui.components.MonthSelector
import com.waleedahmedja.moneypit.ui.components.formatMonth
import com.waleedahmedja.moneypit.ui.theme.LocalMoneyColors
import com.waleedahmedja.moneypit.ui.transactions.TransactionRow
import java.math.BigDecimal
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val shortMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM")

@Composable
fun InsightsScreen(viewModel: InsightsViewModel, onEditClick: (String) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title") {
            Text(
                text = stringResource(R.string.nav_insights),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        item(key = "month") {
            MonthSelector(
                month = state.month,
                canGoPrevious = state.canGoPrevious,
                canGoNext = state.canGoNext,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth
            )
        }

        if (!state.isLoading) {
            item(key = "trend") {
                TrendCard(
                    trend = state.trend,
                    selected = state.month,
                    currencyCode = state.currencyCode,
                    onMonthClick = viewModel::selectMonth
                )
            }

            if (!state.hasSpending) {
                item(key = "no-spending") {
                    InsightCard {
                        Text(
                            text = stringResource(R.string.insights_no_spending, formatMonth(state.month)),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.insights_no_spending_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item(key = "daily") { DailyAverageCard(state) }
                state.largest?.let { largest ->
                    item(key = "largest") {
                        InsightCard {
                            Text(
                                text = stringResource(R.string.insights_largest),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TransactionRow(
                                transaction = largest.transaction,
                                categoryName = largest.categoryName,
                                currencyCode = state.currencyCode,
                                onClick = { onEditClick(largest.transaction.id) }
                            )
                        }
                    }
                }
                item(key = "categories") { CategoryCard(state) }
            }

            if (state.incomeEnabled && (state.income.signum() > 0 || state.spent.signum() > 0)) {
                item(key = "income") { IncomeCard(state) }
            }

            if (state.planned.signum() > 0) {
                item(key = "planned-note") {
                    Text(
                        text = stringResource(
                            R.string.insights_planned_note,
                            Money.format(state.planned, state.currencyCode)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

// ---------------------------------------------------------------------------------------------
// Monthly trend: a simple bar chart built from layout. Handles no data, one month, and huge values.
// Bar heights are drawing ratios only; no money is calculated with floating point here.
// ---------------------------------------------------------------------------------------------

private val BAR_AREA_HEIGHT = 120.dp

@Composable
private fun TrendCard(
    trend: List<MonthTotal>,
    selected: YearMonth,
    currencyCode: String,
    onMonthClick: (YearMonth) -> Unit
) {
    InsightCard {
        Text(
            text = stringResource(R.string.insights_trend_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (trend.isEmpty()) {
            Text(
                text = stringResource(R.string.insights_trend_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@InsightCard
        }
        val largest = trend.maxOf { it.total }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BAR_AREA_HEIGHT + 44.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            trend.forEach { item ->
                val fraction = fractionOf(item.total, largest)
                val isSelected = item.month == selected
                val description = "${formatMonth(item.month)}: ${Money.format(item.total, currencyCode)}"
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onMonthClick(item.month) }
                        .semantics(mergeDescendants = true) { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (item.total.signum() > 0) {
                        Text(
                            text = Money.formatCompact(item.total),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(if (item.total.signum() > 0) maxOf(3.dp, BAR_AREA_HEIGHT * fraction) else 2.dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = if (item.total.signum() > 0) 0.6f else 0.3f)
                            )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = shortMonthFormatter.format(item.month),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyAverageCard(state: InsightsUiState) {
    val average = remember(state.dailyAverage, state.currencyCode) {
        // Rounded for display only; the stored and calculated values stay exact.
        Money.format(
            Money.roundForDisplay(state.dailyAverage, Money.fractionDigits(state.currencyCode)),
            state.currencyCode
        )
    }
    InsightCard {
        Text(
            text = stringResource(R.string.insights_daily_average),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = average,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = stringResource(
                if (state.isCurrentMonth) R.string.insights_days_so_far else R.string.insights_days_all,
                state.daysCounted
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CategoryCard(state: InsightsUiState) {
    val total = remember(state.spent, state.currencyCode) { Money.format(state.spent, state.currencyCode) }
    InsightCard {
        Text(
            text = stringResource(R.string.insights_categories),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.insights_categories_total, total),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        state.categories.forEach { row ->
            CategoryBar(row, state.currencyCode)
        }
        if (state.uncategorised.signum() > 0) {
            // Reported as a plain note, never as an invented category.
            Text(
                text = stringResource(
                    R.string.insights_uncategorised,
                    Money.format(state.uncategorised, state.currencyCode)
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CategoryBar(row: CategoryRowUi, currencyCode: String) {
    val amount = remember(row.amount, currencyCode) { Money.format(row.amount, currencyCode) }
    val description = "${row.name}: $amount, ${row.percent}%"
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryIcons.forId(row.iconId),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = row.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            )
            Text(
                text = "$amount \u00B7 ${row.percent}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        ProportionBar(fraction = row.fraction, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ProportionBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}

@Composable
private fun IncomeCard(state: InsightsUiState) {
    val colors = LocalMoneyColors.current
    val bigger = if (state.income > state.spent) state.income else state.spent
    val difference = state.income.subtract(state.spent)
    InsightCard {
        Text(
            text = stringResource(R.string.insights_income_vs),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        ComparisonBar(stringResource(R.string.home_income), state.income, bigger, colors.income, state.currencyCode)
        ComparisonBar(stringResource(R.string.home_expenses), state.spent, bigger, colors.expense, state.currencyCode)
        Text(
            text = stringResource(R.string.home_difference) + ": " + Money.format(difference, state.currencyCode),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.home_difference_note),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ComparisonBar(label: String, amount: BigDecimal, largest: BigDecimal, color: Color, currencyCode: String) {
    val text = remember(amount, currencyCode) { Money.format(amount, currencyCode) }
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$label: $text" },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
        ProportionBar(fraction = fractionOf(amount, largest), color = color)
    }
}
