package com.waleedahmedja.moneypit.domain

import java.math.BigDecimal
import java.math.MathContext

/**
 * One month's charity progress. All amounts are exact. [fraction] is for the progress bar only
 * (0..1) and is never used for money.
 */
data class CharityProgress(
    val target: BigDecimal,
    val donated: BigDecimal,
    /** What is still to give to reach the target; zero once reached. */
    val remaining: BigDecimal,
    /** How much was given beyond the target; zero until exceeded. */
    val extra: BigDecimal,
    val fraction: Float
) {
    /** A zero target means charity is not set up for this month. */
    val isConfigured: Boolean get() = target.signum() > 0
}

object CharityMath {

    /** Target = basis x percentage / 100. Exact: no rounding happens here. */
    fun target(basis: BigDecimal, percentage: BigDecimal): BigDecimal =
        basis.multiply(percentage).movePointLeft(2)

    fun progress(basis: BigDecimal, percentage: BigDecimal, donations: List<BigDecimal>): CharityProgress {
        val target = target(basis, percentage)
        val donated = Money.sum(donations)
        val remaining = target.subtract(donated).max(BigDecimal.ZERO)
        val extra = donated.subtract(target).max(BigDecimal.ZERO)
        val fraction = if (target.signum() <= 0) {
            0f // avoids dividing by zero
        } else {
            donated.divide(target, MathContext.DECIMAL32).toFloat().coerceIn(0f, 1f)
        }
        return CharityProgress(target, donated, remaining, extra, fraction)
    }
}
