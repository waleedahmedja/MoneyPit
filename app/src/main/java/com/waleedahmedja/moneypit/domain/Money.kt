package com.waleedahmedja.moneypit.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Money rules for the whole app.
 *
 * Policy (see PROJECT_STATUS.md):
 *  - Amounts are always [BigDecimal]. Never Float or Double.
 *  - Amounts are stored exactly as entered. Rounding happens only when displaying.
 *  - Display rounding is HALF_UP to the currency's standard number of fraction digits.
 *  - Totals are summed in Kotlin with [sum], never with SQL SUM() (SQLite would use floating point).
 *  - Changing currency never converts values; it only changes how they are displayed.
 */
object Money {
    const val DEFAULT_CURRENCY_CODE = "PKR"

    /** Largest number of digits allowed before the decimal point. Keeps amounts displayable. */
    const val MAX_INTEGER_DIGITS = 15

    private val INPUT_PATTERN = Regex("^\\d*\\.?\\d*$")

    /** Number of decimal places the currency normally uses (PKR/USD = 2, JPY = 0, KWD = 3). */
    fun fractionDigits(currencyCode: String): Int =
        runCatching { Currency.getInstance(currencyCode).defaultFractionDigits }
            .getOrDefault(2)
            .coerceAtLeast(0)

    /**
     * Parses what the user typed. Returns null when the text is not a valid amount, or when it has
     * more decimal places than [maxFractionDigits] (we reject instead of silently rounding).
     * Does not check that the amount is positive; use [isValidTransactionAmount] for that.
     */
    fun parse(input: String, maxFractionDigits: Int): BigDecimal? {
        val text = input.trim()
        if (text.isEmpty() || text == "." || !INPUT_PATTERN.matches(text)) return null
        val value = runCatching { BigDecimal(text) }.getOrNull() ?: return null
        if (value.stripTrailingZeros().scale() > maxFractionDigits) return null
        if (value.precision() - value.scale() > MAX_INTEGER_DIGITS) return null
        return value
    }

    /** Transaction and donation amounts must be strictly greater than zero. */
    fun isValidTransactionAmount(value: BigDecimal): Boolean = value.signum() > 0

    /** Exact sum. Returns zero for an empty collection. */
    fun sum(values: Iterable<BigDecimal>): BigDecimal =
        values.fold(BigDecimal.ZERO) { acc, v -> acc.add(v) }

    /** Rounds for display only. Never use the result to overwrite a stored value. */
    fun roundForDisplay(value: BigDecimal, fractionDigits: Int): BigDecimal =
        value.setScale(fractionDigits, RoundingMode.HALF_UP)

    /**
     * Short label for chart bars: 999 -> "999", 12345 -> "12.3K", 1500000 -> "1.5M".
     * Display only. Never use the result for calculations.
     */
    fun formatCompact(amount: BigDecimal): String {
        var scaled = amount
        var tier = 0
        while (tier < COMPACT_SUFFIXES.lastIndex && scaled.abs().setScale(1, RoundingMode.HALF_UP) >= THOUSAND) {
            scaled = scaled.movePointLeft(3)
            tier++
        }
        val text = if (tier == 0) {
            scaled.setScale(0, RoundingMode.HALF_UP).toPlainString()
        } else {
            scaled.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
        return text + COMPACT_SUFFIXES[tier]
    }

    private val THOUSAND = BigDecimal("1000")
    private val COMPACT_SUFFIXES = listOf("", "K", "M", "B")

    /** Formats an amount using the given currency, e.g. "Rs. 1,234.50" or "$1,234.50". */
    fun format(
        amount: BigDecimal,
        currencyCode: String,
        locale: Locale = Locale.getDefault()
    ): String {
        val formatter = NumberFormat.getCurrencyInstance(locale)
        runCatching { Currency.getInstance(currencyCode) }.getOrNull()?.let { formatter.currency = it }
        formatter.roundingMode = RoundingMode.HALF_UP
        if (currencyCode == "PKR" && formatter is DecimalFormat) {
            val symbols = formatter.decimalFormatSymbols
            symbols.currencySymbol = "Rs. "
            formatter.decimalFormatSymbols = symbols
        }
        return formatter.format(amount)
    }
}
