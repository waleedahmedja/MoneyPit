package com.waleedahmedja.moneypit.preferences

import com.waleedahmedja.moneypit.domain.Money

enum class ThemeMode { DARK, LIGHT, SYSTEM }

/** Lightweight settings only. Financial records live in Room, never here. */
data class UserPreferences(
    val theme: ThemeMode = ThemeMode.DARK,
    val currencyCode: String = Money.DEFAULT_CURRENCY_CODE,
    val incomeTrackingEnabled: Boolean = false,
    val charityEnabled: Boolean = true,
    val onboardingComplete: Boolean = false
)
