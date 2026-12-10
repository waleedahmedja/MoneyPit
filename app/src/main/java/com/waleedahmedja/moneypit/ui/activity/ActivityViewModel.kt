package com.waleedahmedja.moneypit.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.data.db.CategoryEntity
import com.waleedahmedja.moneypit.data.db.CategoryType
import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.data.repository.CategoryRepository
import com.waleedahmedja.moneypit.data.repository.TransactionRepository
import com.waleedahmedja.moneypit.domain.ActivityFilter
import com.waleedahmedja.moneypit.domain.ActivityFilters
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.domain.SelectedMonthStore
import com.waleedahmedja.moneypit.domain.TypeFilter
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class ActivityRow(val transaction: TransactionEntity, val categoryName: String?)

data class DayGroup(val date: LocalDate, val rows: List<ActivityRow>)

data class ActivityUiState(
    val isLoading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val canGoPrevious: Boolean = false,
    val canGoNext: Boolean = false,
    val filters: ActivityFilters = ActivityFilters(),
    val incomeEnabled: Boolean = false,
    /** Categories offered in the filter menu (match the selected type filter). */
    val categoryOptions: List<CategoryEntity> = emptyList(),
    val groups: List<DayGroup> = emptyList(),
    /** True if the month has any transactions before search/filters are applied. */
    val monthHasTransactions: Boolean = false,
    val currencyCode: String = Money.DEFAULT_CURRENCY_CODE
)

class ActivityViewModel(
    private val transactions: TransactionRepository,
    categories: CategoryRepository,
    preferences: PreferencesRepository,
    private val selectedMonth: SelectedMonthStore
) : ViewModel() {

    private val filters = MutableStateFlow(ActivityFilters())

    val uiState: StateFlow<ActivityUiState> = combine(
        transactions.observeAll(),
        categories.observeAll(),
        preferences.preferences,
        selectedMonth.month,
        filters
    ) { all, allCategories, prefs, month, rawFilters ->
        val incomeEnabled = prefs.incomeTrackingEnabled
        val visibleAll = ActivityFilter.visible(all, incomeEnabled)

        val effectiveType = if (incomeEnabled) rawFilters.type else TypeFilter.ALL
        val options = allCategories.filter { category ->
            (incomeEnabled || category.type != CategoryType.INCOME) && when (effectiveType) {
                TypeFilter.ALL -> true
                TypeFilter.EXPENSE -> category.type != CategoryType.INCOME
                TypeFilter.INCOME -> category.type != CategoryType.EXPENSE
            }
        }
        // A chosen category that no longer exists or no longer fits the type filter is ignored.
        val effective = rawFilters.copy(
            type = effectiveType,
            categoryId = rawFilters.categoryId?.takeIf { id -> options.any { it.id == id } }
        )

        val monthTransactions = ActivityFilter.inMonth(visibleAll, month)
        val shown = ActivityFilter.apply(monthTransactions, effective)
        val names = allCategories.associate { it.id to it.name }
        val groups = ActivityFilter.groupByDate(shown).map { (date, list) ->
            DayGroup(date, list.map { tx -> ActivityRow(tx, tx.categoryId?.let(names::get)) })
        }
        val earliest = ActivityFilter.earliestMonth(visibleAll) ?: YearMonth.now()

        ActivityUiState(
            isLoading = false,
            month = month,
            canGoPrevious = month > earliest,
            canGoNext = month < YearMonth.now(),
            filters = effective,
            incomeEnabled = incomeEnabled,
            categoryOptions = options,
            groups = groups,
            monthHasTransactions = monthTransactions.isNotEmpty(),
            currencyCode = prefs.currencyCode
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActivityUiState())

    fun previousMonth() {
        val state = uiState.value
        if (state.canGoPrevious) selectedMonth.select(state.month.minusMonths(1))
    }

    fun nextMonth() {
        val state = uiState.value
        if (state.canGoNext) selectedMonth.select(state.month.plusMonths(1))
    }

    fun onQueryChange(query: String) = filters.update { it.copy(query = query.take(100)) }

    fun onTypeFilter(type: TypeFilter) = filters.update { it.copy(type = type) }

    fun onCategoryFilter(categoryId: String?) = filters.update { it.copy(categoryId = categoryId) }

    fun clearFilters() {
        filters.value = ActivityFilters()
    }

    fun delete(transaction: TransactionEntity) {
        viewModelScope.launch { runCatching { transactions.delete(transaction) } }
    }

    fun undoDelete(transaction: TransactionEntity) {
        viewModelScope.launch { runCatching { transactions.restore(transaction) } }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                ActivityViewModel(
                    transactions = container.transactionRepository,
                    categories = container.categoryRepository,
                    preferences = container.preferencesRepository,
                    selectedMonth = container.selectedMonth
                )
            }
        }
    }
}
