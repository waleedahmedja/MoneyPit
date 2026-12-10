package com.waleedahmedja.moneypit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import com.waleedahmedja.moneypit.preferences.ThemeMode
import com.waleedahmedja.moneypit.preferences.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** App-wide state. `preferences` is null only until the first DataStore read completes. */
class MainViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val hasUserData: suspend () -> Boolean
) : ViewModel() {

    val preferences: StateFlow<UserPreferences?> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val existingData = MutableStateFlow<Boolean?>(null)

    /**
     * Whether to show onboarding. Null until we know (the splash screen waits for this), so the
     * welcome flow never flashes up for someone who already has data.
     */
    val showOnboarding: StateFlow<Boolean?> = combine(preferences, existingData) { prefs, hasData ->
        if (prefs == null || hasData == null) null else !prefs.onboardingComplete && !hasData
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            val hasData = withContext(Dispatchers.IO) { runCatching { hasUserData() }.getOrDefault(false) }
            existingData.value = hasData
            // Someone who already has records does not need the welcome flow: mark it done quietly.
            val prefs = preferences.filterNotNull().first()
            if (hasData && !prefs.onboardingComplete) {
                runCatching { preferencesRepository.setOnboardingComplete(true) }
            }
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setTheme(mode) }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { preferencesRepository.setCurrency(code) }
    }

    fun setIncomeTrackingEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setIncomeTrackingEnabled(enabled) }
    }

    fun setCharityEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setCharityEnabled(enabled) }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { MainViewModel(container.preferencesRepository, container::hasUserData) }
        }
    }
}
