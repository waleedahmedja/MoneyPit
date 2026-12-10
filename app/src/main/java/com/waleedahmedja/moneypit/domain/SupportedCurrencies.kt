package com.waleedahmedja.moneypit.domain

import java.util.Currency
import java.util.Locale

/**
 * The currencies offered in onboarding and Settings. Choosing one only changes how amounts are
 * DISPLAYED. Stored numbers are never converted, and no exchange rates are ever fetched.
 */
object SupportedCurrencies {
    /** PKR first (the default); the rest are common currencies in alphabetical order of code. */
    val codes: List<String> = listOf("PKR") + listOf(
        "AED", "AUD", "BDT", "BHD", "BRL", "CAD", "CHF", "CNY", "DKK", "EGP", "EUR", "GBP",
        "HKD", "IDR", "INR", "JPY", "KES", "KRW", "KWD", "LKR", "MXN", "MYR", "NGN", "NOK",
        "NPR", "NZD", "OMR", "PHP", "QAR", "SAR", "SEK", "SGD", "THB", "TRY", "USD", "ZAR"
    )

    /** For example "PKR \u2014 Pakistani Rupee", in the device's language. */
    fun label(code: String, locale: Locale = Locale.getDefault()): String {
        val name = runCatching { Currency.getInstance(code).getDisplayName(locale) }.getOrNull()
        return if (name.isNullOrBlank()) code else "$code \u2014 $name"
    }
}
