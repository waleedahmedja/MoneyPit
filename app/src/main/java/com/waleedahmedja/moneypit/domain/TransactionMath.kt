package com.waleedahmedja.moneypit.domain

import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.data.db.TransactionType
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Rules for what counts as "actual" versus "planned" money.
 * A transaction dated after today is PLANNED: it is stored and shown, but is never counted as
 * completed spending or income. Used by Home (Stage 5) and Insights (Stage 7).
 */
object TransactionMath {

    fun isPlanned(date: LocalDate, today: LocalDate = LocalDate.now()): Boolean = date.isAfter(today)

    fun actualExpenses(
        transactions: List<TransactionEntity>,
        today: LocalDate = LocalDate.now()
    ): BigDecimal = sumOf(transactions, TransactionType.EXPENSE, planned = false, today = today)

    fun plannedExpenses(
        transactions: List<TransactionEntity>,
        today: LocalDate = LocalDate.now()
    ): BigDecimal = sumOf(transactions, TransactionType.EXPENSE, planned = true, today = today)

    fun actualIncome(
        transactions: List<TransactionEntity>,
        today: LocalDate = LocalDate.now()
    ): BigDecimal = sumOf(transactions, TransactionType.INCOME, planned = false, today = today)

    private fun sumOf(
        transactions: List<TransactionEntity>,
        type: TransactionType,
        planned: Boolean,
        today: LocalDate
    ): BigDecimal = Money.sum(
        transactions
            .filter { it.type == type && isPlanned(it.date, today) == planned }
            .map { it.amount }
    )
}
