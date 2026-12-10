package com.waleedahmedja.moneypit.domain

import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.data.db.TransactionType
import java.time.LocalDate
import java.time.YearMonth

enum class TypeFilter { ALL, EXPENSE, INCOME }

data class ActivityFilters(
    val query: String = "",
    val type: TypeFilter = TypeFilter.ALL,
    val categoryId: String? = null
) {
    val isActive: Boolean get() = query.isNotBlank() || type != TypeFilter.ALL || categoryId != null
}

/** Pure list logic for the Activity screen, kept separate from the UI so it can be unit tested. */
object ActivityFilter {

    /** With income tracking off, income is hidden everywhere (but never deleted). */
    fun visible(all: List<TransactionEntity>, incomeEnabled: Boolean): List<TransactionEntity> =
        if (incomeEnabled) all else all.filter { it.type == TransactionType.EXPENSE }

    /** A transaction belongs to the month of its own date, including future-dated (planned) ones. */
    fun inMonth(list: List<TransactionEntity>, month: YearMonth): List<TransactionEntity> =
        list.filter { YearMonth.from(it.date) == month }

    /** Search (description, case-insensitive), type and category. Newest first within a date. */
    fun apply(list: List<TransactionEntity>, filters: ActivityFilters): List<TransactionEntity> {
        val query = filters.query.trim().lowercase()
        return list
            .asSequence()
            .filter {
                when (filters.type) {
                    TypeFilter.ALL -> true
                    TypeFilter.EXPENSE -> it.type == TransactionType.EXPENSE
                    TypeFilter.INCOME -> it.type == TransactionType.INCOME
                }
            }
            .filter { filters.categoryId == null || it.categoryId == filters.categoryId }
            .filter { query.isEmpty() || it.description?.lowercase()?.contains(query) == true }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })
            .toList()
    }

    /** Groups an already-sorted list by calendar date, keeping the order. */
    fun groupByDate(list: List<TransactionEntity>): List<Pair<LocalDate, List<TransactionEntity>>> =
        list.groupBy { it.date }.toList()

    /** The oldest month that has a transaction, or null if there are none. */
    fun earliestMonth(list: List<TransactionEntity>): YearMonth? =
        list.minOfOrNull { it.date }?.let { YearMonth.from(it) }
}
