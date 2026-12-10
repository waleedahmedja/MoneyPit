package com.waleedahmedja.moneypit.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.data.db.CategoryEntity
import com.waleedahmedja.moneypit.data.db.CategoryType
import com.waleedahmedja.moneypit.data.repository.CategoryError
import com.waleedahmedja.moneypit.data.repository.CategoryException
import com.waleedahmedja.moneypit.data.repository.CategoryRepository
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val categories: List<CategoryEntity> = emptyList(),
    val incomeEnabled: Boolean = false
)

class CategoriesViewModel(
    private val categories: CategoryRepository,
    preferences: PreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<CategoriesUiState> = combine(
        categories.observeAll(), preferences.preferences
    ) { all, prefs ->
        CategoriesUiState(
            isLoading = false,
            // With income tracking off, income-only categories are hidden (and kept).
            categories = if (prefs.incomeTrackingEnabled) all else all.filter { it.type != CategoryType.INCOME },
            incomeEnabled = prefs.incomeTrackingEnabled
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    /** Adds ([editing] == null) or edits a category. [onResult] gets null on success. */
    fun save(
        editing: CategoryEntity?,
        name: String,
        type: CategoryType,
        iconId: String,
        onResult: (CategoryError?) -> Unit
    ) {
        viewModelScope.launch {
            val error = try {
                if (editing == null) categories.add(name, type, iconId)
                else categories.update(editing, name, type, iconId)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: CategoryException) {
                e.error
            } catch (e: Exception) {
                CategoryError.SAVE_FAILED
            }
            onResult(error)
        }
    }

    fun countUsage(categoryId: String, onResult: (Int) -> Unit) {
        viewModelScope.launch { onResult(runCatching { categories.countTransactions(categoryId) }.getOrDefault(0)) }
    }

    fun delete(category: CategoryEntity) {
        viewModelScope.launch { runCatching { categories.delete(category) } }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                CategoriesViewModel(container.categoryRepository, container.preferencesRepository)
            }
        }
    }
}
