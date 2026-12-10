package com.waleedahmedja.moneypit.ui.charity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.data.db.CharityDonationEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthEntity
import com.waleedahmedja.moneypit.data.db.CharityMonthReviewEntity
import com.waleedahmedja.moneypit.data.repository.CharityRepository
import com.waleedahmedja.moneypit.data.repository.PendingReview
import com.waleedahmedja.moneypit.domain.CharityInput
import com.waleedahmedja.moneypit.domain.CharityInputError
import com.waleedahmedja.moneypit.domain.CharityProgress
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.domain.Parsed
import com.waleedahmedja.moneypit.domain.SelectedMonthStore
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CharityUiState(
    val isLoading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val canGoPrevious: Boolean = false,
    val canGoNext: Boolean = false,
    val isPastMonth: Boolean = false,
    val currencyCode: String = Money.DEFAULT_CURRENCY_CODE,
    val fractionDigits: Int = 2,
    /** Null when this month has no charity record yet. */
    val record: CharityMonthEntity? = null,
    val progress: CharityProgress? = null,
    val donations: List<CharityDonationEntity> = emptyList(),
    /** The completed review for this month, if any. */
    val review: CharityMonthReviewEntity? = null,
    /** Every past month still waiting for its review (shown as a quiet banner, never a popup). */
    val pendingReviews: List<PendingReview> = emptyList()
)

class CharityViewModel(
    private val charity: CharityRepository,
    preferences: PreferencesRepository,
    private val selectedMonth: SelectedMonthStore
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val detail = selectedMonth.month.flatMapLatest { charity.observeMonthDetail(it) }

    val uiState: StateFlow<CharityUiState> = combine(
        detail,
        selectedMonth.month,
        preferences.preferences,
        charity.observeEarliestMonth(),
        charity.observePendingReviews(YearMonth.now())
    ) { monthDetail, month, prefs, earliest, pending ->
        val now = YearMonth.now()
        CharityUiState(
            isLoading = false,
            month = month,
            canGoPrevious = month > (earliest ?: now),
            canGoNext = month < now,
            isPastMonth = month < now,
            currencyCode = prefs.currencyCode,
            fractionDigits = Money.fractionDigits(prefs.currencyCode),
            record = monthDetail.record,
            progress = monthDetail.progress,
            donations = monthDetail.donations,
            review = monthDetail.review,
            pendingReviews = pending
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CharityUiState())

    init {
        // Opening Charity on the current month always makes sure it has a record to work with.
        viewModelScope.launch {
            selectedMonth.month.collect { month ->
                if (month == YearMonth.now()) {
                    try {
                        charity.ensureMonth(month)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Not fatal: the screen simply offers "Set up this month".
                    }
                }
            }
        }
    }

    fun previousMonth() {
        val state = uiState.value
        if (state.canGoPrevious) selectedMonth.select(state.month.minusMonths(1))
    }

    fun nextMonth() {
        val state = uiState.value
        if (state.canGoNext) selectedMonth.select(state.month.plusMonths(1))
    }

    /** For a past month with no record: creates it (copying the previous month's settings). */
    fun setUpMonth() {
        val month = uiState.value.month
        viewModelScope.launch { runCatching { charity.ensureMonth(month) } }
    }

    /** Checks the settings text without saving, so the UI can ask for confirmation first. */
    fun validateSettings(basisText: String, percentText: String): CharityInputError? {
        val state = uiState.value
        return (CharityInput.basis(basisText, state.fractionDigits, state.record?.basis) as? Parsed.Err)?.error
            ?: (CharityInput.percentage(percentText) as? Parsed.Err)?.error
    }

    fun saveSettings(basisText: String, percentText: String, onResult: (CharityInputError?) -> Unit) {
        val state = uiState.value
        val basis = when (val result = CharityInput.basis(basisText, state.fractionDigits, state.record?.basis)) {
            is Parsed.Err -> return onResult(result.error)
            is Parsed.Ok -> result.value
        }
        val percent = when (val result = CharityInput.percentage(percentText)) {
            is Parsed.Err -> return onResult(result.error)
            is Parsed.Ok -> result.value
        }
        viewModelScope.launch {
            onResult(attempt { charity.updateSettings(state.month, basis, percent) })
        }
    }

    /** Adds a donation ([editing] == null) or edits one. [onResult] gets null on success. */
    fun saveDonation(
        editing: CharityDonationEntity?,
        amountText: String,
        description: String,
        date: LocalDate,
        onResult: (CharityInputError?) -> Unit
    ) {
        val digits = uiState.value.fractionDigits
        val amount = when (val result = CharityInput.donationAmount(amountText, digits, editing?.amount)) {
            is Parsed.Err -> return onResult(result.error)
            is Parsed.Ok -> result.value
        }
        viewModelScope.launch {
            onResult(
                attempt {
                    if (editing == null) charity.addDonation(amount, description, date)
                    else charity.updateDonation(editing, amount, description, date)
                }
            )
        }
    }

    fun deleteDonation(donation: CharityDonationEntity) {
        viewModelScope.launch { runCatching { charity.deleteDonation(donation) } }
    }

    fun undoDeleteDonation(donation: CharityDonationEntity) {
        viewModelScope.launch { runCatching { charity.restoreDonation(donation) } }
    }

    fun completeReview(month: CharityMonthEntity, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { charity.completeReview(month, note) }
            onDone()
        }
    }

    private suspend fun attempt(block: suspend () -> Unit): CharityInputError? = try {
        block()
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        CharityInputError.SAVE_FAILED
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                CharityViewModel(
                    charity = container.charityRepository,
                    preferences = container.preferencesRepository,
                    selectedMonth = container.selectedMonth
                )
            }
        }
    }
}
