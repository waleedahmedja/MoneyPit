package com.waleedahmedja.moneypit.ui.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.data.db.CategoryEntity
import com.waleedahmedja.moneypit.data.db.CategoryType
import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.data.db.TransactionType
import com.waleedahmedja.moneypit.data.repository.CategoryRepository
import com.waleedahmedja.moneypit.data.repository.TransactionRepository
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.navigation.Routes
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AmountError { INVALID, TOO_MANY_DECIMALS, NOT_POSITIVE }

data class FormUiState(
    val isLoading: Boolean = true,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val description: String = "",
    val categoryId: String? = null,
    /** Only categories that apply to the selected type (expense, income or both). */
    val categories: List<CategoryEntity> = emptyList(),
    val date: LocalDate = LocalDate.now(),
    val incomeEnabled: Boolean = false,
    val currencyCode: String = Money.DEFAULT_CURRENCY_CODE,
    val fractionDigits: Int = 2,
    val amountError: AmountError? = null,
    val saveFailed: Boolean = false,
    val finished: Boolean = false
)

private data class Fields(
    val type: String,
    val amount: String,
    val description: String,
    val categoryId: String?,
    val dateIso: String
)

private data class Status(
    val loading: Boolean,
    val saving: Boolean = false,
    val amountError: AmountError? = null,
    val saveFailed: Boolean = false,
    val finished: Boolean = false
)

/**
 * Drives the full-screen add/edit form. What the user has typed lives in [SavedStateHandle], so it
 * survives rotation and Android recreating the process.
 */
class TransactionFormViewModel(
    private val handle: SavedStateHandle,
    private val transactions: TransactionRepository,
    categories: CategoryRepository,
    preferences: PreferencesRepository
) : ViewModel() {

    private val editingId: String? = handle[Routes.ARG_TRANSACTION_ID]
    private var original: TransactionEntity? = null

    private val typeName = handle.getStateFlow(KEY_TYPE, TransactionType.EXPENSE.name)
    private val amountText = handle.getStateFlow(KEY_AMOUNT, "")
    private val description = handle.getStateFlow(KEY_DESCRIPTION, "")
    private val categoryId = handle.getStateFlow<String?>(KEY_CATEGORY, null)
    private val dateIso = handle.getStateFlow(KEY_DATE, LocalDate.now().toString())
    private val status = MutableStateFlow(Status(loading = editingId != null))

    private val fields = combine(typeName, amountText, description, categoryId, dateIso) { t, a, d, c, dt ->
        Fields(t, a, d, c, dt)
    }

    val uiState: StateFlow<FormUiState> = combine(
        fields, categories.observeAll(), preferences.preferences, status
    ) { f, allCategories, prefs, s ->
        val type = runCatching { TransactionType.valueOf(f.type) }.getOrDefault(TransactionType.EXPENSE)
        val visible = allCategories.filter { it.type == CategoryType.BOTH || it.type.name == type.name }
        FormUiState(
            isLoading = s.loading,
            isEditing = editingId != null,
            isSaving = s.saving,
            type = type,
            amountText = f.amount,
            description = f.description,
            // A previously chosen category that no longer applies (type switched, or deleted) is ignored.
            categoryId = f.categoryId?.takeIf { id -> visible.any { it.id == id } },
            categories = visible,
            date = runCatching { LocalDate.parse(f.dateIso) }.getOrDefault(LocalDate.now()),
            incomeEnabled = prefs.incomeTrackingEnabled,
            currencyCode = prefs.currencyCode,
            fractionDigits = Money.fractionDigits(prefs.currencyCode),
            amountError = s.amountError,
            saveFailed = s.saveFailed,
            finished = s.finished
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FormUiState())

    init {
        val id = editingId
        if (id != null) {
            viewModelScope.launch {
                val tx = transactions.get(id)
                if (tx == null) {
                    // The transaction no longer exists (for example deleted elsewhere): just close.
                    status.update { it.copy(loading = false, finished = true) }
                    return@launch
                }
                original = tx
                // Fill the form from the database only once; later edits live in the saved state.
                if (handle.get<Boolean>(KEY_LOADED) != true) {
                    handle[KEY_TYPE] = tx.type.name
                    handle[KEY_AMOUNT] = tx.amount.toPlainString()
                    handle[KEY_DESCRIPTION] = tx.description.orEmpty()
                    handle[KEY_CATEGORY] = tx.categoryId
                    handle[KEY_DATE] = tx.date.toString()
                    handle[KEY_LOADED] = true
                }
                status.update { it.copy(loading = false) }
            }
        }
    }

    fun onTypeChange(type: TransactionType) {
        handle[KEY_TYPE] = type.name
    }

    fun onAmountChange(raw: String) {
        val cleaned = raw.replace(',', '.')
        val acceptable = cleaned.length <= MAX_AMOUNT_CHARS &&
            cleaned.all { it in '0'..'9' || it == '.' } &&
            cleaned.count { it == '.' } <= 1
        if (!acceptable) return
        handle[KEY_AMOUNT] = cleaned
        status.update { it.copy(amountError = null, saveFailed = false) }
    }

    fun onDescriptionChange(text: String) {
        handle[KEY_DESCRIPTION] = text.take(MAX_DESCRIPTION_CHARS)
    }

    fun onCategorySelected(id: String?) {
        handle[KEY_CATEGORY] = id
    }

    fun onDateChange(date: LocalDate) {
        handle[KEY_DATE] = date.toString()
    }

    fun save() {
        val state = uiState.value
        if (state.isLoading || state.isSaving) return

        // Distinguish "not a number" from "too many decimals" so the message can be specific.
        val anyScale = Money.parse(state.amountText, VALIDATION_SCALE)
        // An untouched amount is always accepted, even if the display currency now has fewer decimals.
        val unchanged = original?.amount?.takeIf { anyScale != null && anyScale.compareTo(it) == 0 }
        val amount = unchanged ?: anyScale?.let { Money.parse(state.amountText, state.fractionDigits) }
        val error = when {
            anyScale == null -> AmountError.INVALID
            amount == null -> AmountError.TOO_MANY_DECIMALS
            !Money.isValidTransactionAmount(amount) -> AmountError.NOT_POSITIVE
            else -> null
        }
        if (error != null || amount == null) {
            status.update { it.copy(amountError = error) }
            return
        }

        status.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                if (editingId == null) {
                    transactions.add(state.type, amount, state.description, state.categoryId, state.date)
                } else {
                    val base = original
                    if (base == null) {
                        status.update { it.copy(saving = false, finished = true) }
                        return@launch
                    }
                    transactions.update(
                        base.copy(
                            type = state.type,
                            amount = amount,
                            description = state.description,
                            categoryId = state.categoryId,
                            date = state.date
                        )
                    )
                }
                status.update { it.copy(saving = false, finished = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }

    /** Called after the user confirms deletion in the dialog (the form cannot offer Undo). */
    fun delete() {
        val base = original ?: return
        viewModelScope.launch {
            try {
                transactions.delete(base)
                status.update { it.copy(finished = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status.update { it.copy(saveFailed = true) }
            }
        }
    }

    companion object {
        private const val KEY_TYPE = "form_type"
        private const val KEY_AMOUNT = "form_amount"
        private const val KEY_DESCRIPTION = "form_description"
        private const val KEY_CATEGORY = "form_category"
        private const val KEY_DATE = "form_date"
        private const val KEY_LOADED = "form_loaded"
        private const val MAX_AMOUNT_CHARS = 24
        private const val MAX_DESCRIPTION_CHARS = 200
        private const val VALIDATION_SCALE = 30

        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                TransactionFormViewModel(
                    handle = createSavedStateHandle(),
                    transactions = container.transactionRepository,
                    categories = container.categoryRepository,
                    preferences = container.preferencesRepository
                )
            }
        }
    }
}
