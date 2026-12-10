package com.waleedahmedja.moneypit.data.repository

import com.waleedahmedja.moneypit.data.db.CategoryDao
import com.waleedahmedja.moneypit.data.db.CategoryEntity
import com.waleedahmedja.moneypit.data.db.CategoryType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

enum class CategoryError { BLANK_NAME, DUPLICATE_NAME, TYPE_IN_USE, NOT_EDITABLE, SAVE_FAILED }

class CategoryException(val error: CategoryError) : Exception(error.name)

class CategoryRepository(private val dao: CategoryDao) {

    fun observeAll(): Flow<List<CategoryEntity>> = dao.observeAll()

    /** @throws CategoryException for a blank or duplicate (case-insensitive) name. */
    suspend fun add(name: String, type: CategoryType, iconId: String): CategoryEntity {
        val cleaned = validName(name, excludeId = "")
        val entity = CategoryEntity(
            id = UUID.randomUUID().toString(),
            name = cleaned,
            type = type,
            iconId = iconId,
            isPredefined = false,
            createdAt = System.currentTimeMillis()
        )
        dao.insert(entity)
        return entity
    }

    /**
     * Edits a custom category. Default categories cannot be edited.
     * A category cannot be narrowed to one type while existing transactions of the other type use it,
     * because that would leave those transactions pointing at a category that no longer applies.
     */
    suspend fun update(category: CategoryEntity, name: String, type: CategoryType, iconId: String) {
        if (category.isPredefined) throw CategoryException(CategoryError.NOT_EDITABLE)
        val cleaned = validName(name, excludeId = category.id)
        if (type != category.type) {
            val blockedBy = when (type) {
                CategoryType.EXPENSE -> "INCOME"
                CategoryType.INCOME -> "EXPENSE"
                CategoryType.BOTH -> null
            }
            if (blockedBy != null && dao.countTransactionsOfType(category.id, blockedBy) > 0) {
                throw CategoryException(CategoryError.TYPE_IN_USE)
            }
        }
        dao.update(category.copy(name = cleaned, type = type, iconId = iconId))
    }

    /** Transactions in this category are kept and become uncategorised (database foreign key). */
    suspend fun delete(category: CategoryEntity) = dao.delete(category)

    /** How many transactions currently use this category (shown in the delete confirmation). */
    suspend fun countTransactions(categoryId: String): Int = dao.countTransactions(categoryId)

    private suspend fun validName(name: String, excludeId: String): String {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) throw CategoryException(CategoryError.BLANK_NAME)
        if (dao.countWithName(cleaned, excludeId) > 0) throw CategoryException(CategoryError.DUPLICATE_NAME)
        return cleaned
    }
}
