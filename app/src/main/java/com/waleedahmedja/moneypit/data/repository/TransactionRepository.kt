package com.waleedahmedja.moneypit.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.waleedahmedja.moneypit.data.db.TransactionDao
import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.data.db.TransactionType
import com.waleedahmedja.moneypit.domain.Money
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class TransactionRepository(private val dao: TransactionDao) {

    fun observeAll(): Flow<List<TransactionEntity>> = dao.observeAll()

    /** All transactions whose own date falls in [month] (including future-dated ones). */
    fun observeMonth(month: YearMonth): Flow<List<TransactionEntity>> =
        dao.observeBetween(month.atDay(1), month.atEndOfMonth())

    suspend fun get(id: String): TransactionEntity? = dao.getById(id)

    suspend fun add(
        type: TransactionType,
        amount: BigDecimal,
        description: String?,
        categoryId: String?,
        date: LocalDate
    ): TransactionEntity {
        require(Money.isValidTransactionAmount(amount)) { "Amount must be greater than zero" }
        val now = System.currentTimeMillis()
        val entity = TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = type,
            amount = amount,
            description = description?.trim()?.ifBlank { null },
            categoryId = categoryId,
            date = date,
            createdAt = now,
            updatedAt = now
        )
        dao.insert(entity)
        return entity
    }

    suspend fun update(updated: TransactionEntity) {
        require(Money.isValidTransactionAmount(updated.amount)) { "Amount must be greater than zero" }
        dao.update(
            updated.copy(
                description = updated.description?.trim()?.ifBlank { null },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun delete(transaction: TransactionEntity) = dao.delete(transaction)

    /**
     * Used by "Undo" after a delete: puts the exact same record back. If its category was deleted
     * in the meantime, the transaction is restored as uncategorised rather than lost.
     */
    suspend fun restore(transaction: TransactionEntity) {
        try {
            dao.insert(transaction)
        } catch (e: SQLiteConstraintException) {
            if (transaction.categoryId == null) throw e
            dao.insert(transaction.copy(categoryId = null))
        }
    }
}
