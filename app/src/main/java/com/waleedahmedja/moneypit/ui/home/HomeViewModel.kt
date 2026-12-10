package com.waleedahmedja.moneypit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.data.repository.CategoryRepository
import com.waleedahmedja.moneypit.data.repository.CharityRepository
import com.waleedahmedja.moneypit.data.repository.TransactionRepository
import com.waleedahmedja.moneypit.domain.ActivityFilter
import com.waleedahmedja.moneypit.domain.ActivityFilters
import com.waleedahmedja.moneypit.domain.CharityProgress
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.domain.SelectedMonthStore
import com.waleedahmedja.moneypit.domain.TransactionMath
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import com.waleedahmedja.moneypit.ui.activity.ActivityRow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

data class HomeUiState(
    val isLoading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val canGoPrevious: Boolean = false,
    val canGoNext: Boolean = false,
    val currencyCode: String = Money.DEFAULT_CURRENCY_CODE,
    /** Ordinary expenses already happened (dated today or earlier). Never includes charity. */
    val spent: BigDecimal = BigDecimal.ZERO,
    /** Future-dated expenses in this month: shown separately, not counted in [spent]. */
    val planned: BigDecimal = BigDecimal.ZERO,
    val incomeEnabled: Boolean = false,
    val income: BigDecimal = BigDecimal.ZERO,
    /** income minus expenses: a calculated difference, never a bank balance. */
    val difference: BigDecimal = BigDecimal.ZERO,
    val charityEnabled: Boolean = true,
    val charity: CharityProgress? = null,
    val recent: List<ActivityRow> = emptyList(),
    val monthHasTransactions: Boolean = false
)

class HomeViewModel(
    transactions: TransactionRepository,
    categories: CategoryRepository,
    charity: CharityRepository,
    preferences: PreferencesRepository,
    private val selectedMonth: SelectedMonthStore
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val charityProgress = selectedMonth.month.flatMapLatest { charity.observeProgress(it) }

    val uiState: StateFlow<HomeUiState> = combine(
        transactions.observeAll(),
        categories.observeAll(),
        preferences.preferences,
        selectedMonth.month,
        charityProgress
    ) { all, allCategories, prefs, month, progress ->
        val incomeEnabled = prefs.incomeTrackingEnabled
        val visibleAll = ActivityFilter.visible(all, incomeEnabled)
        val monthTransactions = ActivityFilter.inMonth(visibleAll, month)
        val today = LocalDate.now()

        val spent = TransactionMath.actualExpenses(monthTransactions, today)
        val income = TransactionMath.actualIncome(monthTransactions, today)
        val names = allCategories.associate { it.id to it.name }
        val earliest = ActivityFilter.earliestMonth(visibleAll) ?: YearMonth.now()

        HomeUiState(
            isLoading = false,
            month = month,
            canGoPrevious = month > earliest,
            canGoNext = month < YearMonth.now(),
            currencyCode = prefs.currencyCode,
            spent = spent,
            planned = TransactionMath.plannedExpenses(monthTransactions, today),
            incomeEnabled = incomeEnabled,
            income = income,
            difference = income.subtract(spent),
            charityEnabled = prefs.charityEnabled,
            charity = progress,
            recent = ActivityFilter.apply(monthTransactions, ActivityFilters())
                .take(RECENT_COUNT)
                .map { tx -> ActivityRow(tx, tx.categoryId?.let(names::get)) },
            monthHasTransactions = monthTransactions.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        // New month: if charity was tracked before, start this month from the last month's settings.
        viewModelScope.launch { runCatching { charity.ensureCurrentMonthIfContinuing(YearMonth.now()) } }
    }

    fun previousMonth() {
        val state = uiState.value
        if (state.canGoPrevious) selectedMonth.select(state.month.minusMonths(1))
    }

    fun nextMonth() {
        val state = uiState.value
        if (state.canGoNext) selectedMonth.select(state.month.plusMonths(1))
    }

    companion object {
        private const val RECENT_COUNT = 5

        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                HomeViewModel(
                    transactions = container.transactionRepository,
                    categories = container.categoryRepository,
                    charity = container.charityRepository,
                    preferences = container.preferencesRepository,
                    selectedMonth = container.selectedMonth
                )
            }
        }
    }
}
