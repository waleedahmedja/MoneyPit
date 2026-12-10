package com.waleedahmedja.moneypit.data.repository

import androidx.room.withTransaction
import com.waleedahmedja.moneypit.data.db.CharityDao
import com.waleedahmedja.moneypit.data.db.CharityDonationEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthReviewEntity
import com.waleedahmedja.moneypit.data.db.MoneyPitDatabase
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.domain.CharityMath
import com.waleedahmedja.moneypit.domain.CharityProgress
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

/** Everything the Charity screen needs about one month. [record] is null if the month has none yet. */
data class MonthDetail(
    val record: CharityMonthEntity?,
    val progress: CharityProgress?,
    val donations: List<CharityDonationEntity>,
    val review: CharityMonthReviewEntity?
)

/** A past month that still needs its month-end review, with its live figures. */
data class PendingReview(val month: CharityMonthEntity, val progress: CharityProgress)

/**
 * Charity data rules.
 *  - Each month has its own basis and percentage; editing one month never touches another.
 *  - A new month copies the most recent earlier month's settings and starts with no donations.
 *  - Donations live in their own table and never become expense transactions.
 *  - A month-end review is a snapshot, completed at most once per month. A shortfall is only a
 *    reminder: nothing is ever carried into another month.
 */
class CharityRepository(private val database: MoneyPitDatabase) {
    private val dao = database.charityDao()

    fun observeMonth(month: YearMonth): Flow<CharityMonthEntity?> = dao.observeMonth(month)

    /**
     * Live progress for [month], or null when that month has no charity record yet.
     * Read-only: browsing a month never creates a record.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeProgress(month: YearMonth): Flow<CharityProgress?> =
        dao.observeMonth(month).flatMapLatest { record ->
            if (record == null) {
                flowOf(null)
            } else {
                dao.observeDonations(record.id).map { donations ->
                    CharityMath.progress(record.basis, record.percentage, donations.map { it.amount })
                }
            }
        }

    fun observeDonations(monthId: String): Flow<List<CharityDonationEntity>> =
        dao.observeDonations(monthId)

    /**
     * Returns the record for [month], creating it on first use. A new month starts from the most
     * recent earlier month's basis and percentage (or zero basis and 5% if there is none) and has
     * no donations. Existing months are never modified.
     */
    suspend fun ensureMonth(month: YearMonth): CharityMonthEntity = database.withTransaction {
        dao.getMonth(month) ?: run {
            val previous = dao.getLatestMonthBefore(month)
            val now = System.currentTimeMillis()
            val created = CharityMonthEntity(
                id = UUID.randomUUID().toString(),
                yearMonth = month,
                basis = previous?.basis ?: BigDecimal.ZERO,
                percentage = previous?.percentage ?: DEFAULT_PERCENTAGE,
                createdAt = now,
                updatedAt = now
            )
            dao.insertMonth(created)
            created
        }
    }

    /**
     * Records a donation in the month of its own date. Donations are never added to ordinary
     * expense transactions.
     */
    suspend fun addDonation(
        amount: BigDecimal,
        description: String?,
        date: LocalDate
    ): CharityDonationEntity = database.withTransaction {
        require(Money.isValidTransactionAmount(amount)) { "Amount must be greater than zero" }
        val month = ensureMonth(YearMonth.from(date))
        val now = System.currentTimeMillis()
        val donation = CharityDonationEntity(
            id = UUID.randomUUID().toString(),
            monthId = month.id,
            amount = amount,
            description = description?.trim()?.ifBlank { null },
            date = date,
            createdAt = now,
            updatedAt = now
        )
        dao.insertDonation(donation)
        donation
    }

    fun observeEarliestMonth(): Flow<YearMonth?> = dao.observeEarliestMonth().map { it?.yearMonth }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMonthDetail(month: YearMonth): Flow<MonthDetail> =
        dao.observeMonth(month).flatMapLatest { record ->
            if (record == null) {
                flowOf(MonthDetail(null, null, emptyList(), null))
            } else {
                combine(dao.observeDonations(record.id), dao.observeReview(record.id)) { donations, review ->
                    MonthDetail(
                        record = record,
                        progress = CharityMath.progress(
                            record.basis, record.percentage, donations.map { it.amount }
                        ),
                        donations = donations,
                        review = review
                    )
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observePendingReviews(currentMonth: YearMonth): Flow<List<PendingReview>> =
        dao.observePendingReviews(currentMonth).flatMapLatest { months ->
            if (months.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(
                    months.map { m ->
                        dao.observeDonations(m.id).map { donations ->
                            PendingReview(
                                m,
                                CharityMath.progress(m.basis, m.percentage, donations.map { it.amount })
                            )
                        }
                    }
                ) { it.toList() }
            }
        }

    /**
     * Called when the app opens: if charity was already being tracked in an earlier month but the
     * current month has no record yet, create it (copying the previous settings).
     */
    suspend fun ensureCurrentMonthIfContinuing(currentMonth: YearMonth) {
        database.withTransaction {
            if (dao.getMonth(currentMonth) == null && dao.getLatestMonthBefore(currentMonth) != null) {
                ensureMonth(currentMonth)
            }
        }
    }

    /** Changes one month's calculation amount and percentage. Donations are never touched. */
    suspend fun updateSettings(
        month: YearMonth,
        basis: BigDecimal,
        percentage: BigDecimal
    ): CharityMonthEntity = database.withTransaction {
        require(basis.signum() >= 0) { "Calculation amount cannot be negative" }
        require(percentage.signum() >= 0 && percentage <= BigDecimal("100")) { "Percentage must be 0 to 100" }
        val updated = ensureMonth(month).copy(
            basis = basis,
            percentage = percentage,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateMonth(updated)
        updated
    }

    /**
     * Edits a donation. It stays in its own month, so the new date must be in the same month
     * (to move a donation to another month, delete it and add it again).
     */
    suspend fun updateDonation(
        donation: CharityDonationEntity,
        amount: BigDecimal,
        description: String?,
        date: LocalDate
    ) {
        require(Money.isValidTransactionAmount(amount)) { "Amount must be greater than zero" }
        require(YearMonth.from(date) == YearMonth.from(donation.date)) {
            "A donation cannot be moved to a different month"
        }
        dao.updateDonation(
            donation.copy(
                amount = amount,
                description = description?.trim()?.ifBlank { null },
                date = date,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteDonation(donation: CharityDonationEntity) = dao.deleteDonation(donation)

    /** "Undo" after deleting: puts the exact same donation back. */
    suspend fun restoreDonation(donation: CharityDonationEntity) = dao.insertDonation(donation)

    /**
     * Completes the month-end review: saves a snapshot of the month's final figures plus the
     * user's optional note. Only past months can be reviewed. Calling it again for a month that is
     * already reviewed returns the existing review unchanged.
     */
    suspend fun completeReview(
        month: CharityMonthEntity,
        note: String?,
        currentMonth: YearMonth = YearMonth.now()
    ): CharityMonthReviewEntity = database.withTransaction {
        require(month.yearMonth < currentMonth) { "Only a month that has ended can be reviewed" }
        dao.getReview(month.id) ?: run {
            val latest = dao.getMonth(month.yearMonth) ?: month
            val progress = CharityMath.progress(
                latest.basis,
                latest.percentage,
                dao.getDonations(latest.id).map { it.amount }
            )
            val review = CharityMonthReviewEntity(
                id = UUID.randomUUID().toString(),
                monthId = latest.id,
                finalBasis = latest.basis,
                finalPercentage = latest.percentage,
                finalTarget = progress.target,
                totalDonated = progress.donated,
                unfulfilledAmount = progress.remaining,
                extraAmount = progress.extra,
                note = note?.trim()?.ifBlank { null },
                completedAt = System.currentTimeMillis()
            )
            dao.insertReview(review)
            review
        }
    }

    companion object {
        val DEFAULT_PERCENTAGE = BigDecimal("5")
    }
}
