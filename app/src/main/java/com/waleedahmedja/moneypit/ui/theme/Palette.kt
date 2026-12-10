package com.waleedahmedja.moneypit.ui.theme

/**
 * Every colour in the app, as plain ARGB numbers, so a unit test can check their contrast.
 *
 * Design notes (checked against WCAG AA by ContrastTest):
 *  - Text needs 4.5:1; icons, bars and other graphics need 3:1.
 *  - In the light theme the brand yellow (ACCENT) is far too pale to be used as text or as a thin
 *    graphic on white, so text buttons, selected controls and bars use PRIMARY (a dark gold).
 *    ACCENT is kept only for filled surfaces that carry dark text (the add button, the selected
 *    navigation pill).
 */
internal object Palette {

    object Dark {
        const val BACKGROUND = 0xFF000000
        const val SURFACE = 0xFF171717
        const val SURFACE_VARIANT = 0xFF252525
        const val TEXT = 0xFFE5E5E5
        const val TEXT_SECONDARY = 0xFF8E8E8E
        const val DIVIDER = 0xFF303030
        const val PRIMARY = 0xFFFFD60A
        const val ON_PRIMARY = 0xFF000000
        const val ACCENT = 0xFFFFD60A
        const val ON_ACCENT = 0xFF000000
        const val PRIMARY_CONTAINER = 0xFF3D3400
        const val ON_PRIMARY_CONTAINER = 0xFFFFD60A
        const val INCOME = 0xFF269B72
        const val EXPENSE = 0xFFD66A6A
        const val ERROR = 0xFFD66A6A
        const val ON_ERROR = 0xFF000000
    }

    object Light {
        const val BACKGROUND = 0xFFF7F7F5
        const val SURFACE = 0xFFFFFFFF
        const val SURFACE_VARIANT = 0xFFEEEEEB
        const val TEXT = 0xFF181818
        const val TEXT_SECONDARY = 0xFF6B6B6B
        const val DIVIDER = 0xFFDADAD6
        const val PRIMARY = 0xFF7F6400
        const val ON_PRIMARY = 0xFFFFFFFF
        const val ACCENT = 0xFFE5B900
        const val ON_ACCENT = 0xFF181818
        const val PRIMARY_CONTAINER = 0xFFFFF1B8
        const val ON_PRIMARY_CONTAINER = 0xFF181818
        const val INCOME = 0xFF1B7A57
        const val EXPENSE = 0xFFB04A4A
        const val ERROR = 0xFFB04A4A
        const val ON_ERROR = 0xFFFFFFFF
    }
}
