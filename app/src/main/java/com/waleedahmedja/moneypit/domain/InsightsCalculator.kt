package com.waleedahmedja.moneypit.domain

import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.data.db.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

data class MonthTotal(val month: YearMonth, val total: BigDecimal)

data class CategoryAmount(val categoryId: String, val amount: BigDecimal, val percent: Int)

/**
 * [total] is ALL actual spending in the month, including [uncategorised] money. Uncategorised
 * spending is not turned into a category; it is only reported separately.
 */
data class CategoryBreakdown(
    val total: BigDecimal,
    val categories: List<CategoryAmount>,
    val uncategorised: BigDecimal
)

/**
 * All Insights figures, calculated locally from the transactions.
 * Every figure counts only ACTUAL spending: expenses dated today or earlier. Planned (future-dated)
 * expenses and charity donations are never included.
 */
object InsightsCalculator {
    const val TREND_MONTHS = 6

    private fun actualExpenses(list: List<TransactionEntity>, today: LocalDate) =
        list.filter { it.type == TransactionType.EXPENSE && !TransactionMath.isPlanned(it.date, today) }

    /**
     * Spending per month, oldest first, ending at [endMonth], for at most [maxMonths] months and
     * never before the first month that has any spending. Nothing is invented for months before
     * the user started recording. A month inside the range with no spending really is zero.
     */
    fun monthlyTrend(
        transactions: List<TransactionEntity>,
        endMonth: YearMonth,
        today: LocalDate = LocalDate.now(),
        maxMonths: Int = TREND_MONTHS
    ): List<MonthTotal> {
        val actual = actualExpenses(transactions, today)
        val earliest = actual.minOfOrNull { YearMonth.from(it.date) } ?: return emptyList()
        if (earliest > endMonth) return emptyList()
        val start = maxOf(earliest, endMonth.minusMonths((maxMonths - 1).toLong()))
        val byMonth = actual.groupBy { YearMonth.from(it.date) }
        return generateSequence(start) { it.plusMonths(1) }
            .takeWhile { it <= endMonth }
            .map { month -> MonthTotal(month, Money.sum((byMonth[month] ?: emptyList()).map { it.amount })) }
            .toList()
    }

    /** Spending by category for one month's transactions, biggest first. */
    fun categoryBreakdown(
        monthTransactions: List<TransactionEntity>,
        today: LocalDate = LocalDate.now()
    ): CategoryBreakdown {
        val actual = actualExpenses(monthTransactions, today)
        val total = Money.sum(actual.map { it.amount })
        val categories = actual
            .filter { it.categoryId != null }
            .groupBy { it.categoryId!! }
            .map { (id, list) ->
                val amount = Money.sum(list.map { it.amount })
                CategoryAmount(id, amount, percentOf(amount, total))
            }
            .sortedByDescending { it.amount }
        val uncategorised = Money.sum(actual.filter { it.categoryId == null }.map { it.amount })
        return CategoryBreakdown(total, categories, uncategorised)
    }

    /** Whole-number percentage of [total], for labels only. */
    fun percentOf(amount: BigDecimal, total: BigDecimal): Int =
        if (total.signum() <= 0) 0
        else amount.multiply(BigDecimal(100)).divide(total, 0, RoundingMode.HALF_UP).toInt()

    /**
     * How many days the daily average is divided by:
     *  - the current month: days elapsed so far, including today (future days are not counted),
     *  - a completed month: every day in that month,
     *  - a future month: 0 (it cannot be browsed).
     */
    fun daysCounted(month: YearMonth, today: LocalDate = LocalDate.now()): Int {
        val current = YearMonth.from(today)
        return when {
            month == current -> today.dayOfMonth
            month < current -> month.lengthOfMonth()
            else -> 0
        }
    }

    /** Total divided by [daysCounted]. Exact to 10 decimals; round only when displaying. */
    fun dailyAverage(total: BigDecimal, month: YearMonth, today: LocalDate = LocalDate.now()): BigDecimal {
        val days = daysCounted(month, today)
        return if (days == 0) BigDecimal.ZERO
        else total.divide(BigDecimal(days), 10, RoundingMode.HALF_UP)
    }

    /** The biggest single expense of the month (the latest one if amounts tie), or null if none. */
    fun largestExpense(
        monthTransactions: List<TransactionEntity>,
        today: LocalDate = LocalDate.now()
    ): TransactionEntity? =
        actualExpenses(monthTransactions, today)
            .maxWithOrNull(compareBy<TransactionEntity>({ it.amount }, { it.date }))
}
