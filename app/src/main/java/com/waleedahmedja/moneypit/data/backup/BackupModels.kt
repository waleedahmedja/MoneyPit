package com.waleedahmedja.moneypit.data.backup

import com.waleedahmedja.moneypit.data.db.CategoryEntity
import com.waleedahmedja.moneypit.data.db.CharityDonationEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthReviewEntity
import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.preferences.UserPreferences
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------------------------
// The JSON file format (see BACKUP_FORMAT.md). These "Dto" classes ARE the file format: renaming
// a property here changes the format and needs a new formatVersion. Money is stored as exact
// decimal text, dates as ISO text, so nothing is lost to floating point.
// ---------------------------------------------------------------------------------------------

@Serializable
data class BackupFile(
    val format: String,
    val formatVersion: Int,
    val appVersion: String,
    val exportedAt: String,
    /** SHA-256 (hex) of the canonical JSON of [data]. Detects damage and accidental edits. */
    val checksum: String,
    val data: BackupData
)

@Serializable
data class BackupData(
    val preferences: PreferencesDto,
    val categories: List<CategoryDto>,
    val transactions: List<TransactionDto>,
    val charityMonths: List<CharityMonthDto>,
    val charityDonations: List<CharityDonationDto>,
    val charityReviews: List<CharityReviewDto>
)

@Serializable
data class PreferencesDto(
    val theme: String,
    val currencyCode: String,
    val incomeTrackingEnabled: Boolean,
    val charityEnabled: Boolean
)

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val type: String,
    val iconId: String,
    val isPredefined: Boolean,
    val createdAt: Long
)

@Serializable
data class TransactionDto(
    val id: String,
    val type: String,
    val amount: String,
    val description: String? = null,
    val categoryId: String? = null,
    val date: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class CharityMonthDto(
    val id: String,
    val yearMonth: String,
    val basis: String,
    val percentage: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class CharityDonationDto(
    val id: String,
    val monthId: String,
    val amount: String,
    val description: String? = null,
    val date: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class CharityReviewDto(
    val id: String,
    val monthId: String,
    val finalBasis: String,
    val finalPercentage: String,
    val finalTarget: String,
    val totalDonated: String,
    val unfulfilledAmount: String,
    val extraAmount: String,
    val note: String? = null,
    val completedAt: Long
)

// ---------------------------------------------------------------------------------------------
// In-app representation: real entities, ready to be written to the database.
// ---------------------------------------------------------------------------------------------

/** All user data. [preferences] never includes the onboarding flag. */
data class BackupSnapshot(
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val charityMonths: List<CharityMonthEntity>,
    val charityDonations: List<CharityDonationEntity>,
    val charityReviews: List<CharityMonthReviewEntity>,
    val preferences: UserPreferences
)

/** A backup that passed every check, plus the file's own details for showing to the user. */
data class ParsedBackup(
    val snapshot: BackupSnapshot,
    val formatVersion: Int,
    val appVersion: String,
    val exportedAt: String
)

enum class BackupError {
    EMPTY,
    NOT_JSON,
    NOT_A_BACKUP,
    NEWER_VERSION,
    INVALID_FIELDS,
    CHECKSUM_MISMATCH,
    INVALID_DATA,
    TOO_LARGE,
    FILE_UNREADABLE
}

sealed interface DecodeResult {
    data class Success(val backup: ParsedBackup) : DecodeResult

    /** [detail] is a short technical hint (for example which record is wrong), not user-facing prose. */
    data class Failure(val error: BackupError, val detail: String? = null) : DecodeResult
}
