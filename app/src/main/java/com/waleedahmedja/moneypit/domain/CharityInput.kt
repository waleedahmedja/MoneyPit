package com.waleedahmedja.moneypit.domain

import java.math.BigDecimal

enum class CharityInputError {
    BASIS_INVALID,
    BASIS_TOO_MANY_DECIMALS,
    PERCENT_INVALID,
    PERCENT_TOO_MANY_DECIMALS,
    PERCENT_TOO_HIGH,
    AMOUNT_INVALID,
    AMOUNT_TOO_MANY_DECIMALS,
    AMOUNT_NOT_POSITIVE,
    SAVE_FAILED
}

sealed interface Parsed<out T> {
    data class Ok<T>(val value: T) : Parsed<T>
    data class Err(val error: CharityInputError) : Parsed<Nothing>
}

/** Validation of what the user types on the Charity screen. Pure, so it is unit tested. */
object CharityInput {
    private const val ANY_SCALE = 30
    private const val PERCENT_SCALE = 2
    private val MAX_PERCENT = BigDecimal("100")

    /**
     * The calculation amount: zero is allowed (it means "not set up"), negatives are not.
     * [unchanged] is the amount already saved. If the text still equals it, it is accepted as is, even
     * when the display currency now has fewer decimals (so an untouched value never blocks saving).
     */
    fun basis(text: String, fractionDigits: Int, unchanged: BigDecimal? = null): Parsed<BigDecimal> {
        val typed = Money.parse(text, ANY_SCALE) ?: return Parsed.Err(CharityInputError.BASIS_INVALID)
        if (unchanged != null && typed.compareTo(unchanged) == 0) return Parsed.Ok(unchanged)
        val value = Money.parse(text, fractionDigits)
            ?: return Parsed.Err(CharityInputError.BASIS_TOO_MANY_DECIMALS)
        return Parsed.Ok(value)
    }

    /** 0 to 100 inclusive, at most two decimal places. */
    fun percentage(text: String): Parsed<BigDecimal> {
        Money.parse(text, ANY_SCALE) ?: return Parsed.Err(CharityInputError.PERCENT_INVALID)
        val value = Money.parse(text, PERCENT_SCALE)
            ?: return Parsed.Err(CharityInputError.PERCENT_TOO_MANY_DECIMALS)
        if (value > MAX_PERCENT) return Parsed.Err(CharityInputError.PERCENT_TOO_HIGH)
        return Parsed.Ok(value)
    }

    /** A donation amount must be greater than zero. [unchanged] works as in [basis]. */
    fun donationAmount(text: String, fractionDigits: Int, unchanged: BigDecimal? = null): Parsed<BigDecimal> {
        val typed = Money.parse(text, ANY_SCALE) ?: return Parsed.Err(CharityInputError.AMOUNT_INVALID)
        if (unchanged != null && typed.compareTo(unchanged) == 0 && Money.isValidTransactionAmount(unchanged)) {
            return Parsed.Ok(unchanged)
        }
        val value = Money.parse(text, fractionDigits)
            ?: return Parsed.Err(CharityInputError.AMOUNT_TOO_MANY_DECIMALS)
        if (!Money.isValidTransactionAmount(value)) return Parsed.Err(CharityInputError.AMOUNT_NOT_POSITIVE)
        return Parsed.Ok(value)
    }

    /** Keeps only digits and one decimal point (a comma is treated as a point). Null = reject the change. */
    fun sanitizeDecimal(raw: String, maxLength: Int = 24): String? {
        val cleaned = raw.replace(',', '.')
        val acceptable = cleaned.length <= maxLength &&
            cleaned.all { it in '0'..'9' || it == '.' } &&
            cleaned.count { it == '.' } <= 1
        return if (acceptable) cleaned else null
    }
}
