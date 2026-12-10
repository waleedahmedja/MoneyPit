package com.waleedahmedja.moneypit.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.data.repository.CharityRepository
import com.waleedahmedja.moneypit.domain.CharityInput
import com.waleedahmedja.moneypit.domain.Parsed
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.YearMonth

class OnboardingViewModel(
    private val preferences: PreferencesRepository,
    private val charity: CharityRepository
) : ViewModel() {

    /**
     * Saves the charity choice and marks onboarding done. The currency and theme were already saved
     * as the person picked them. [onResult] is true on success. On success the app switches to the
     * main screens by itself (it watches the "onboarding complete" setting).
     */
    fun finish(
        charityEnabled: Boolean,
        basisText: String,
        percentText: String,
        fractionDigits: Int,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val ok = try {
                preferences.setCharityEnabled(charityEnabled)
                if (charityEnabled) {
                    val basis = (CharityInput.basis(basisText.ifBlank { "0" }, fractionDigits) as? Parsed.Ok)?.value
                        ?: BigDecimal.ZERO
                    val percent = (CharityInput.percentage(percentText) as? Parsed.Ok)?.value
                        ?: CharityRepository.DEFAULT_PERCENTAGE
                    charity.updateSettings(YearMonth.now(), basis, percent)
                }
                preferences.setOnboardingComplete(true)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            onResult(ok)
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { OnboardingViewModel(container.preferencesRepository, container.charityRepository) }
        }
    }
}
