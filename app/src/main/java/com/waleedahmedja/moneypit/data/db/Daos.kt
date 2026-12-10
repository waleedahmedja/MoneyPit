package com.waleedahmedja.moneypit.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: String): CategoryEntity?

    @Query("SELECT * FROM categories ORDER BY isPredefined DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories WHERE name = :name COLLATE NOCASE AND id != :excludeId")
    suspend fun countWithName(name: String, excludeId: String): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countTransactions(categoryId: String): Int

    /** [typeName] is a TransactionType name: "EXPENSE" or "INCOME". */
    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId AND type = :typeName")
    suspend fun countTransactionsOfType(categoryId: String, typeName: String): Int
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    /** Inclusive date range. ISO dates sort correctly as text, so this is exact. */
    @Query(
        "SELECT * FROM transactions WHERE date >= :start AND date <= :end " +
            "ORDER BY date DESC, createdAt DESC"
    )
    fun observeBetween(start: LocalDate, end: LocalDate): Flow<List<TransactionEntity>>
}

@Dao
interface CharityDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMonth(month: CharityMonthEntity)

    @Update
    suspend fun updateMonth(month: CharityMonthEntity)

    @Query("SELECT * FROM charity_months WHERE yearMonth = :yearMonth")
    suspend fun getMonth(yearMonth: YearMonth): CharityMonthEntity?

    @Query("SELECT * FROM charity_months WHERE yearMonth = :yearMonth")
    fun observeMonth(yearMonth: YearMonth): Flow<CharityMonthEntity?>

    @Query("SELECT * FROM charity_months WHERE yearMonth < :yearMonth ORDER BY yearMonth DESC LIMIT 1")
    suspend fun getLatestMonthBefore(yearMonth: YearMonth): CharityMonthEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDonation(donation: CharityDonationEntity)

    @Update
    suspend fun updateDonation(donation: CharityDonationEntity)

    @Delete
    suspend fun deleteDonation(donation: CharityDonationEntity)

    @Query("SELECT * FROM charity_donations WHERE monthId = :monthId ORDER BY date DESC, createdAt DESC")
    fun observeDonations(monthId: String): Flow<List<CharityDonationEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReview(review: CharityMonthReviewEntity)

    @Query("SELECT * FROM charity_month_reviews WHERE monthId = :monthId")
    suspend fun getReview(monthId: String): CharityMonthReviewEntity?

    @Query("SELECT * FROM charity_month_reviews WHERE monthId = :monthId")
    fun observeReview(monthId: String): Flow<CharityMonthReviewEntity?>

    @Query("SELECT * FROM charity_donations WHERE monthId = :monthId")
    suspend fun getDonations(monthId: String): List<CharityDonationEntity>

    @Query("SELECT * FROM charity_months ORDER BY yearMonth ASC LIMIT 1")
    fun observeEarliestMonth(): Flow<CharityMonthEntity?>

    /** Months before [currentYearMonth] that have no completed review. */
    @Query(
        "SELECT m.* FROM charity_months m " +
            "LEFT JOIN charity_month_reviews r ON r.monthId = m.id " +
            "WHERE r.id IS NULL AND m.yearMonth < :currentYearMonth " +
            "ORDER BY m.yearMonth DESC"
    )
    fun observePendingReviews(currentYearMonth: YearMonth): Flow<List<CharityMonthEntity>>
}

/** Whole-table reads, wipes and bulk inserts used only by backup and restore. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM categories")
    suspend fun categories(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countTransactions(): Int

    @Query("SELECT COUNT(*) FROM charity_months")
    suspend fun countCharityMonths(): Int

    @Query("SELECT COUNT(*) FROM categories WHERE isPredefined = 0")
    suspend fun countCustomCategories(): Int

    @Query("SELECT * FROM transactions")
    suspend fun transactions(): List<TransactionEntity>

    @Query("SELECT * FROM charity_months")
    suspend fun charityMonths(): List<CharityMonthEntity>

    @Query("SELECT * FROM charity_donations")
    suspend fun charityDonations(): List<CharityDonationEntity>

    @Query("SELECT * FROM charity_month_reviews")
    suspend fun charityReviews(): List<CharityMonthReviewEntity>

    // Delete children before parents so foreign keys are never violated.
    @Query("DELETE FROM charity_month_reviews")
    suspend fun deleteCharityReviews()

    @Query("DELETE FROM charity_donations")
    suspend fun deleteCharityDonations()

    @Query("DELETE FROM charity_months")
    suspend fun deleteCharityMonths()

    @Query("DELETE FROM transactions")
    suspend fun deleteTransactions()

    @Query("DELETE FROM categories")
    suspend fun deleteCategories()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCharityMonths(items: List<CharityMonthEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransactions(items: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCharityDonations(items: List<CharityDonationEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCharityReviews(items: List<CharityMonthReviewEntity>)
}
