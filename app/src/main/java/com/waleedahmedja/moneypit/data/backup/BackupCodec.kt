package com.waleedahmedja.moneypit.data.backup

import com.waleedahmedja.moneypit.data.db.CategoryEntity
import com.waleedahmedja.moneypit.data.db.CategoryType
import com.waleedahmedja.moneypit.data.db.CharityDonationEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthReviewEntity
import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.data.db.TransactionType
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.preferences.ThemeMode
import com.waleedahmedja.moneypit.preferences.UserPreferences
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.math.BigDecimal
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.Currency

/**
 * Turns the app's data into a backup file and back again, and refuses anything suspicious.
 *
 * Pure Kotlin (no Android classes), so every rule here is covered by plain unit tests.
 *
 * Reading a file is a strict, ordered pipeline. The first problem found stops it, and nothing is
 * ever written to the database from this class:
 *  1. not empty  2. valid JSON  3. is a Money Pit backup  4. format version supported
 *  5. required fields present  6. checksum matches  7. every record is valid and consistent.
 */
object BackupCodec {
    const val FORMAT = "MoneyPitBackup"
    const val CURRENT_VERSION = 1

    /** Largest file we are willing to read, to stay safe on low-memory devices. */
    const val MAX_BYTES = 25 * 1024 * 1024

    private const val MAX_SCALE = 30

    /** Used only to compute the checksum, so it must never change. */
    private val canonicalJson = Json { encodeDefaults = true }

    /** The human-readable file. Unknown keys are ignored so small additions stay compatible. */
    private val fileJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    // ---------------------------------------------------------------------------------------
    // Encode
    // ---------------------------------------------------------------------------------------

    fun encode(snapshot: BackupSnapshot, appVersion: String, exportedAt: Instant): String {
        val data = toData(snapshot)
        val file = BackupFile(
            format = FORMAT,
            formatVersion = CURRENT_VERSION,
            appVersion = appVersion,
            exportedAt = exportedAt.toString(),
            checksum = checksum(data),
            data = data
        )
        return fileJson.encodeToString(BackupFile.serializer(), file)
    }

    private fun toData(s: BackupSnapshot) = BackupData(
        preferences = PreferencesDto(
            theme = s.preferences.theme.name,
            currencyCode = s.preferences.currencyCode,
            incomeTrackingEnabled = s.preferences.incomeTrackingEnabled,
            charityEnabled = s.preferences.charityEnabled
        ),
        categories = s.categories.sortedBy { it.id }.map {
            CategoryDto(it.id, it.name, it.type.name, it.iconId, it.isPredefined, it.createdAt)
        },
        transactions = s.transactions.sortedBy { it.id }.map {
            TransactionDto(
                it.id, it.type.name, it.amount.toPlainString(), it.description, it.categoryId,
                it.date.toString(), it.createdAt, it.updatedAt
            )
        },
        charityMonths = s.charityMonths.sortedBy { it.id }.map {
            CharityMonthDto(
                it.id, it.yearMonth.toString(), it.basis.toPlainString(),
                it.percentage.toPlainString(), it.createdAt, it.updatedAt
            )
        },
        charityDonations = s.charityDonations.sortedBy { it.id }.map {
            CharityDonationDto(
                it.id, it.monthId, it.amount.toPlainString(), it.description,
                it.date.toString(), it.createdAt, it.updatedAt
            )
        },
        charityReviews = s.charityReviews.sortedBy { it.id }.map {
            CharityReviewDto(
                it.id, it.monthId, it.finalBasis.toPlainString(), it.finalPercentage.toPlainString(),
                it.finalTarget.toPlainString(), it.totalDonated.toPlainString(),
                it.unfulfilledAmount.toPlainString(), it.extraAmount.toPlainString(),
                it.note, it.completedAt
            )
        }
    )

    fun checksum(data: BackupData): String {
        val canonical = canonicalJson.encodeToString(BackupData.serializer(), data)
        return MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    // ---------------------------------------------------------------------------------------
    // Decode
    // ---------------------------------------------------------------------------------------

    fun decode(text: String): DecodeResult {
        if (text.isBlank()) return DecodeResult.Failure(BackupError.EMPTY)

        val root = try {
            Json.parseToJsonElement(text)
        } catch (e: Exception) {
            return DecodeResult.Failure(BackupError.NOT_JSON)
        }
        if (root !is JsonObject) return DecodeResult.Failure(BackupError.NOT_A_BACKUP)
        if ((root["format"] as? JsonPrimitive)?.contentOrNull != FORMAT) {
            return DecodeResult.Failure(BackupError.NOT_A_BACKUP)
        }

        // Checked before decoding the rest: a newer file may be shaped differently.
        val version = (root["formatVersion"] as? JsonPrimitive)?.intOrNull
            ?: return DecodeResult.Failure(BackupError.INVALID_FIELDS, "formatVersion")
        if (version > CURRENT_VERSION) return DecodeResult.Failure(BackupError.NEWER_VERSION)
        if (version < 1) return DecodeResult.Failure(BackupError.INVALID_FIELDS, "formatVersion")
        // When format 2 exists, older versions are upgraded here before the steps below.

        val file = try {
            fileJson.decodeFromJsonElement(BackupFile.serializer(), root)
        } catch (e: Exception) {
            return DecodeResult.Failure(BackupError.INVALID_FIELDS, e.message?.lineSequence()?.firstOrNull())
        }

        if (!checksum(file.data).equals(file.checksum, ignoreCase = true)) {
            return DecodeResult.Failure(BackupError.CHECKSUM_MISMATCH)
        }

        val snapshot = try {
            toSnapshot(file.data)
        } catch (e: Invalid) {
            return DecodeResult.Failure(BackupError.INVALID_DATA, e.message)
        }
        return DecodeResult.Success(ParsedBackup(snapshot, version, file.appVersion, file.exportedAt))
    }

    // ---------------------------------------------------------------------------------------
    // Validation: every record must be well formed and every reference must point somewhere real.
    // ---------------------------------------------------------------------------------------

    private class Invalid(message: String) : Exception(message)

    private fun fail(message: String): Nothing = throw Invalid(message)

    private fun toSnapshot(data: BackupData): BackupSnapshot {
        requireUnique(data.categories.map { it.id }, "category")
        requireUnique(data.transactions.map { it.id }, "transaction")
        requireUnique(data.charityMonths.map { it.id }, "charity month")
        requireUnique(data.charityDonations.map { it.id }, "donation")
        requireUnique(data.charityReviews.map { it.id }, "review")

        val categories = data.categories.map { c ->
            if (c.id.isBlank()) fail("A category has no id")
            if (c.name.isBlank()) fail("Category ${c.id} has no name")
            requireTimestamp(c.createdAt, "category ${c.id}")
            CategoryEntity(
                id = c.id,
                name = c.name,
                type = enumValue<CategoryType>(c.type, "category ${c.id} type"),
                iconId = c.iconId,
                isPredefined = c.isPredefined,
                createdAt = c.createdAt
            )
        }
        val categoryIds = categories.map { it.id }.toSet()

        val transactions = data.transactions.map { t ->
            if (t.id.isBlank()) fail("A transaction has no id")
            if (t.categoryId != null && t.categoryId !in categoryIds) {
                fail("Transaction ${t.id} uses a category that is not in the backup")
            }
            requireTimestamp(t.createdAt, "transaction ${t.id}")
            requireTimestamp(t.updatedAt, "transaction ${t.id}")
            TransactionEntity(
                id = t.id,
                type = enumValue<TransactionType>(t.type, "transaction ${t.id} type"),
                amount = money(t.amount, "transaction ${t.id}", positive = true),
                description = t.description,
                categoryId = t.categoryId,
                date = date(t.date, "transaction ${t.id}"),
                createdAt = t.createdAt,
                updatedAt = t.updatedAt
            )
        }

        val months = data.charityMonths.map { m ->
            if (m.id.isBlank()) fail("A charity month has no id")
            val percentage = money(m.percentage, "charity month ${m.id} percentage", positive = false)
            if (percentage > BigDecimal(100)) fail("Charity month ${m.id} percentage is above 100")
            requireTimestamp(m.createdAt, "charity month ${m.id}")
            requireTimestamp(m.updatedAt, "charity month ${m.id}")
            CharityMonthEntity(
                id = m.id,
                yearMonth = yearMonth(m.yearMonth, "charity month ${m.id}"),
                basis = money(m.basis, "charity month ${m.id} basis", positive = false),
                percentage = percentage,
                createdAt = m.createdAt,
                updatedAt = m.updatedAt
            )
        }
        requireUnique(months.map { it.yearMonth.toString() }, "charity month (calendar month)")
        val monthsById = months.associateBy { it.id }

        val donations = data.charityDonations.map { d ->
            if (d.id.isBlank()) fail("A donation has no id")
            val month = monthsById[d.monthId] ?: fail("Donation ${d.id} belongs to a month that is not in the backup")
            val donationDate = date(d.date, "donation ${d.id}")
            if (YearMonth.from(donationDate) != month.yearMonth) {
                fail("Donation ${d.id} is dated outside its month")
            }
            requireTimestamp(d.createdAt, "donation ${d.id}")
            requireTimestamp(d.updatedAt, "donation ${d.id}")
            CharityDonationEntity(
                id = d.id,
                monthId = d.monthId,
                amount = money(d.amount, "donation ${d.id}", positive = true),
                description = d.description,
                date = donationDate,
                createdAt = d.createdAt,
                updatedAt = d.updatedAt
            )
        }

        val reviews = data.charityReviews.map { r ->
            if (r.id.isBlank()) fail("A review has no id")
            if (r.monthId !in monthsById) fail("Review ${r.id} belongs to a month that is not in the backup")
            requireTimestamp(r.completedAt, "review ${r.id}")
            CharityMonthReviewEntity(
                id = r.id,
                monthId = r.monthId,
                finalBasis = money(r.finalBasis, "review ${r.id}", positive = false),
                finalPercentage = money(r.finalPercentage, "review ${r.id}", positive = false),
                finalTarget = money(r.finalTarget, "review ${r.id}", positive = false),
                totalDonated = money(r.totalDonated, "review ${r.id}", positive = false),
                unfulfilledAmount = money(r.unfulfilledAmount, "review ${r.id}", positive = false),
                extraAmount = money(r.extraAmount, "review ${r.id}", positive = false),
                note = r.note,
                completedAt = r.completedAt
            )
        }
        requireUnique(reviews.map { it.monthId }, "review for the same month")

        val p = data.preferences
        if (runCatching { Currency.getInstance(p.currencyCode) }.isFailure) {
            fail("Unknown currency \"${p.currencyCode}\"")
        }
        val preferences = UserPreferences(
            theme = enumValue<ThemeMode>(p.theme, "theme"),
            currencyCode = p.currencyCode,
            incomeTrackingEnabled = p.incomeTrackingEnabled,
            charityEnabled = p.charityEnabled
        )

        return BackupSnapshot(categories, transactions, months, donations, reviews, preferences)
    }

    private fun requireUnique(ids: List<String>, what: String) {
        val seen = HashSet<String>()
        for (id in ids) if (!seen.add(id)) fail("Duplicate $what: $id")
    }

    private fun requireTimestamp(value: Long, what: String) {
        if (value < 0) fail("Invalid timestamp in $what")
    }

    private fun money(text: String, what: String, positive: Boolean): BigDecimal {
        val value = Money.parse(text, MAX_SCALE) ?: fail("Invalid amount \"$text\" in $what")
        if (positive && !Money.isValidTransactionAmount(value)) fail("Amount in $what must be greater than zero")
        return value
    }

    private fun date(text: String, what: String): LocalDate =
        runCatching { LocalDate.parse(text) }.getOrNull() ?: fail("Invalid date \"$text\" in $what")

    private fun yearMonth(text: String, what: String): YearMonth =
        runCatching { YearMonth.parse(text) }.getOrNull() ?: fail("Invalid month \"$text\" in $what")

    private inline fun <reified E : Enum<E>> enumValue(text: String, what: String): E =
        runCatching { enumValueOf<E>(text) }.getOrNull() ?: fail("Unknown value \"$text\" for $what")
}
