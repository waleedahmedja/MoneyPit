package com.waleedahmedja.moneypit.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesRepository(private val store: DataStore<Preferences>) {

    val preferences: Flow<UserPreferences> = store.data
        .catch { error ->
            // An unreadable settings file falls back to defaults rather than crashing the app.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it.toUserPreferences() }

    /** The current settings, read once. */
    suspend fun current(): UserPreferences = preferences.first()

    /**
     * Applies settings from a restored backup in one atomic write. The "onboarding complete" flag
     * is deliberately left alone: a restore must not replay or skip the welcome flow.
     */
    suspend fun applyBackup(restored: UserPreferences) {
        store.edit {
            it[Keys.THEME] = restored.theme.name
            it[Keys.CURRENCY] = restored.currencyCode
            it[Keys.INCOME_TRACKING] = restored.incomeTrackingEnabled
            it[Keys.CHARITY] = restored.charityEnabled
        }
    }

    suspend fun setTheme(mode: ThemeMode) = store.edit { it[Keys.THEME] = mode.name }

    suspend fun setCurrency(code: String) = store.edit { it[Keys.CURRENCY] = code }

    suspend fun setIncomeTrackingEnabled(enabled: Boolean) =
        store.edit { it[Keys.INCOME_TRACKING] = enabled }

    suspend fun setCharityEnabled(enabled: Boolean) = store.edit { it[Keys.CHARITY] = enabled }

    suspend fun setOnboardingComplete(complete: Boolean) =
        store.edit { it[Keys.ONBOARDING] = complete }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val defaults = UserPreferences()
        return UserPreferences(
            theme = runCatching { ThemeMode.valueOf(this[Keys.THEME] ?: "") }
                .getOrDefault(defaults.theme),
            currencyCode = this[Keys.CURRENCY] ?: defaults.currencyCode,
            incomeTrackingEnabled = this[Keys.INCOME_TRACKING] ?: defaults.incomeTrackingEnabled,
            charityEnabled = this[Keys.CHARITY] ?: defaults.charityEnabled,
            onboardingComplete = this[Keys.ONBOARDING] ?: defaults.onboardingComplete
        )
    }

    companion object {
        /** The app's real settings file. Tests pass their own throw-away DataStore instead. */
        fun create(context: Context) = PreferencesRepository(context.applicationContext.settingsDataStore)
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val CURRENCY = stringPreferencesKey("currency")
        val INCOME_TRACKING = booleanPreferencesKey("income_tracking_enabled")
        val CHARITY = booleanPreferencesKey("charity_enabled")
        val ONBOARDING = booleanPreferencesKey("onboarding_complete")
    }
}
