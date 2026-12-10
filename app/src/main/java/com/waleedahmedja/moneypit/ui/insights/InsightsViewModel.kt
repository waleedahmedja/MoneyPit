package com.waleedahmedja.moneypit.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.data.db.TransactionType
import com.waleedahmedja.moneypit.data.repository.CategoryRepository
import com.waleedahmedja.moneypit.data.repository.TransactionRepository
import com.waleedahmedja.moneypit.domain.ActivityFilter
import com.waleedahmedja.moneypit.domain.InsightsCalculator
import com.waleedahmedja.moneypit.domain.MonthTotal
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.domain.SelectedMonthStore
import com.waleedahmedja.moneypit.domain.TransactionMath
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import com.waleedahmedja.moneypit.ui.activity.ActivityRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate
import java.time.YearMonth

data class CategoryRowUi(
    val name: String,
    val iconId: String,
    val amount: BigDecimal,
    val percent: Int,
    /** 0..1 share of the month's total, for drawing the bar only. */
    val fraction: Float
)

data class InsightsUiState(
    val isLoading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val canGoPrevious: Boolean = false,
    val canGoNext: Boolean = false,
    val isCurrentMonth: Boolean = true,
    val currencyCode: String = Money.DEFAULT_CURRENCY_CODE,
    val incomeEnabled: Boolean = false,
    val trend: List<MonthTotal> = emptyList(),
    /** Actual spending this month (dated today or earlier). */
    val spent: BigDecimal = BigDecimal.ZERO,
    val hasSpending: Boolean = false,
    /** Future-dated expenses this month: reported separately, never in the figures. */
    val planned: BigDecimal = BigDecimal.ZERO,
    val dailyAverage: BigDecimal = BigDecimal.ZERO,
    val daysCounted: Int = 0,
    val categories: List<CategoryRowUi> = emptyList(),
    val uncategorised: BigDecimal = BigDecimal.ZERO,
    val largest: ActivityRow? = null,
    val income: BigDecimal = BigDecimal.ZERO
)

class InsightsViewModel(
    transactions: TransactionRepository,
    categories: CategoryRepository,
    preferences: PreferencesRepository,
    private val selectedMonth: SelectedMonthStore
) : ViewModel() {

    val uiState: StateFlow<InsightsUiState> = combine(
        transactions.observeAll(),
        categories.observeAll(),
        preferences.preferences,
        selectedMonth.month
    ) { all, allCategories, prefs, month ->
        val today = LocalDate.now()
        val incomeEnabled = prefs.incomeTrackingEnabled
        val visibleAll = ActivityFilter.visible(all, incomeEnabled)
        val monthTransactions = ActivityFilter.inMonth(visibleAll, month)
        val names = allCategories.associateBy { it.id }

        val spent = TransactionMath.actualExpenses(monthTransactions, today)
        val breakdown = InsightsCalculator.categoryBreakdown(monthTransactions, today)
        val largest = InsightsCalculator.largestExpense(monthTransactions, today)
        val earliest = ActivityFilter.earliestMonth(visibleAll) ?: YearMonth.now()

        InsightsUiState(
            isLoading = false,
            month = month,
            canGoPrevious = month > earliest,
            canGoNext = month < YearMonth.now(),
            isCurrentMonth = month == YearMonth.now(),
            currencyCode = prefs.currencyCode,
            incomeEnabled = incomeEnabled,
            trend = InsightsCalculator.monthlyTrend(visibleAll, month, today),
            spent = spent,
            hasSpending = monthTransactions.any {
                it.type == TransactionType.EXPENSE && !TransactionMath.isPlanned(it.date, today)
            },
            planned = TransactionMath.plannedExpenses(monthTransactions, today),
            dailyAverage = InsightsCalculator.dailyAverage(spent, month, today),
            daysCounted = InsightsCalculator.daysCounted(month, today),
            categories = breakdown.categories.mapNotNull { row ->
                val category = names[row.categoryId] ?: return@mapNotNull null
                CategoryRowUi(
                    name = category.name,
                    iconId = category.iconId,
                    amount = row.amount,
                    percent = row.percent,
                    fraction = fractionOf(row.amount, breakdown.total)
                )
            },
            uncategorised = breakdown.uncategorised,
            largest = largest?.let { tx -> ActivityRow(tx, tx.categoryId?.let { names[it]?.name }) },
            income = TransactionMath.actualIncome(monthTransactions, today)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun previousMonth() {
        val state = uiState.value
        if (state.canGoPrevious) selectedMonth.select(state.month.minusMonths(1))
    }

    fun nextMonth() {
        val state = uiState.value
        if (state.canGoNext) selectedMonth.select(state.month.plusMonths(1))
    }

    /** Tapping a bar in the trend chart jumps to that month. */
    fun selectMonth(month: YearMonth) = selectedMonth.select(month)

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                InsightsViewModel(
                    transactions = container.transactionRepository,
                    categories = container.categoryRepository,
                    preferences = container.preferencesRepository,
                    selectedMonth = container.selectedMonth
                )
            }
        }
    }
}

/** A 0..1 ratio for drawing bars. Display only: never used for money. */
internal fun fractionOf(part: BigDecimal, whole: BigDecimal): Float =
    if (whole.signum() <= 0) 0f
    else part.divide(whole, MathContext.DECIMAL32).toFloat().coerceIn(0f, 1f)
