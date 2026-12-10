package com.waleedahmedja.moneypit.ui.settings

import androidx.annotation.StringRes
import com.waleedahmedja.moneypit.R

/** The documents bundled inside the app, so they work with no internet connection. */
enum class LegalDocument(val id: String, val assetPath: String, @StringRes val title: Int) {
    PRIVACY("privacy", "legal/privacy_policy.txt", R.string.legal_privacy),
    TERMS("terms", "legal/terms_of_use.txt", R.string.legal_terms),
    LICENSES("licenses", "legal/open_source_licenses.txt", R.string.legal_licenses);

    companion object {
        fun fromId(id: String?): LegalDocument? = entries.firstOrNull { it.id == id }
    }
}
