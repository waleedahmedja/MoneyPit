package com.waleedahmedja.moneypit.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.YearMonth

/**
 * The month the user is browsing, shared by Home, Activity, Insights and Charity for the current
 * session. It lives only in memory, so a fresh app launch always starts on the current month.
 * Future months cannot be selected.
 */
class SelectedMonthStore(private val currentMonth: () -> YearMonth = { YearMonth.now() }) {
    private val _month = MutableStateFlow(currentMonth())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    fun select(month: YearMonth) {
        _month.value = month.coerceAtMost(currentMonth())
    }
}
