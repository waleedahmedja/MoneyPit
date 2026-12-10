package com.waleedahmedja.moneypit.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

enum class TransactionType { EXPENSE, INCOME }

enum class CategoryType { EXPENSE, INCOME, BOTH }

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: CategoryType,
    /** Key into the app's predefined icon collection (mapped to real icons in a later stage). */
    val iconId: String,
    val isPredefined: Boolean,
    val createdAt: Long
)

/**
 * Deleting a category sets categoryId to NULL on its transactions (ON DELETE SET NULL),
 * so the transactions survive and simply become uncategorised.
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId"), Index("date")]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    /** Exact amount, always > 0. The sign is carried by [type]. */
    val amount: BigDecimal,
    val description: String?,
    val categoryId: String?,
    /** The transaction's own calendar date. This, not the entry time, decides its month. */
    val date: LocalDate,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * One row per calendar month. Basis and percentage are stored per month so editing November never
 * touches October. The target is derived exactly: basis x percentage / 100 (see CharityMath, Stage 6).
 */
@Entity(
    tableName = "charity_months",
    indices = [Index(value = ["yearMonth"], unique = true)]
)
data class CharityMonthEntity(
    @PrimaryKey val id: String,
    val yearMonth: YearMonth,
    val basis: BigDecimal,
    val percentage: BigDecimal,
    val createdAt: Long,
    val updatedAt: Long
)

/** Donations are a separate table from transactions, so they can never leak into expense totals. */
@Entity(
    tableName = "charity_donations",
    foreignKeys = [
        ForeignKey(
            entity = CharityMonthEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("monthId"), Index("date")]
)
data class CharityDonationEntity(
    @PrimaryKey val id: String,
    val monthId: String,
    val amount: BigDecimal,
    val description: String?,
    val date: LocalDate,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * A row exists only once a month has been reviewed, so "pending review" is derived
 * (a past month with no review row). At most one review per month.
 */
@Entity(
    tableName = "charity_month_reviews",
    foreignKeys = [
        ForeignKey(
            entity = CharityMonthEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["monthId"], unique = true)]
)
data class CharityMonthReviewEntity(
    @PrimaryKey val id: String,
    val monthId: String,
    val finalBasis: BigDecimal,
    val finalPercentage: BigDecimal,
    val finalTarget: BigDecimal,
    val totalDonated: BigDecimal,
    val unfulfilledAmount: BigDecimal,
    val extraAmount: BigDecimal,
    /** The user's own note or decision about an unfulfilled amount. A reminder, never a debt. */
    val note: String?,
    val completedAt: Long
)
