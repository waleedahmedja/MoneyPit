package com.waleedahmedja.moneypit

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleedahmedja.moneypit.navigation.MoneyPitRoot
import com.waleedahmedja.moneypit.preferences.ThemeMode
import com.waleedahmedja.moneypit.preferences.UserPreferences
import com.waleedahmedja.moneypit.ui.theme.MoneyPitTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory((application as MoneyPitApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // The splash stays only until saved settings are read (a few milliseconds), so the first
        // frame uses the right theme instead of flashing the wrong one. No artificial delay.
        splashScreen.setKeepOnScreenCondition { viewModel.showOnboarding.value == null }

        setContent {
            val loaded by viewModel.preferences.collectAsStateWithLifecycle()
            val onboarding by viewModel.showOnboarding.collectAsStateWithLifecycle()
            val preferences = loaded ?: UserPreferences()
            val darkTheme = when (preferences.theme) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            // Keep status/navigation bar icons readable for the app's chosen theme,
            // which may differ from the system theme.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT, Color.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.argb(0xE6, 0xFF, 0xFF, 0xFF),
                        Color.argb(0x80, 0x1B, 0x1B, 0x1B)
                    ) { darkTheme }
                )
                onDispose { }
            }

            MoneyPitTheme(darkTheme = darkTheme) {
                MoneyPitRoot(
                    container = (application as MoneyPitApplication).container,
                    preferences = preferences,
                    showOnboarding = onboarding == true,
                    onThemeChange = viewModel::setTheme,
                    onCurrencyChange = viewModel::setCurrency,
                    onIncomeTrackingChange = viewModel::setIncomeTrackingEnabled,
                    onCharityEnabledChange = viewModel::setCharityEnabled
                )
            }
        }
    }
}
