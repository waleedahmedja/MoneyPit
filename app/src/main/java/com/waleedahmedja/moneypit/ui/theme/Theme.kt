package com.waleedahmedja.moneypit.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColors = darkColorScheme(
    primary = Color(Palette.Dark.PRIMARY),
    onPrimary = Color(Palette.Dark.ON_PRIMARY),
    primaryContainer = Color(Palette.Dark.PRIMARY_CONTAINER),
    onPrimaryContainer = Color(Palette.Dark.ON_PRIMARY_CONTAINER),
    secondary = Color(Palette.Dark.PRIMARY),
    onSecondary = Color(Palette.Dark.ON_PRIMARY),
    secondaryContainer = Color(Palette.Dark.PRIMARY_CONTAINER),
    onSecondaryContainer = Color(Palette.Dark.ON_PRIMARY_CONTAINER),
    inverseSurface = Color(0xFFE5E5E5),
    inverseOnSurface = Color(0xFF171717),
    inversePrimary = Color(0xFF7A6500),
    surfaceTint = Color(Palette.Dark.SURFACE),
    background = Color(Palette.Dark.BACKGROUND),
    onBackground = Color(Palette.Dark.TEXT),
    surface = Color(Palette.Dark.SURFACE),
    onSurface = Color(Palette.Dark.TEXT),
    surfaceVariant = Color(Palette.Dark.SURFACE_VARIANT),
    onSurfaceVariant = Color(Palette.Dark.TEXT_SECONDARY),
    surfaceContainerLowest = Color(Palette.Dark.BACKGROUND),
    surfaceContainerLow = Color(Palette.Dark.SURFACE),
    surfaceContainer = Color(Palette.Dark.SURFACE),
    surfaceContainerHigh = Color(Palette.Dark.SURFACE_VARIANT),
    surfaceContainerHighest = Color(Palette.Dark.SURFACE_VARIANT),
    outline = Color(Palette.Dark.TEXT_SECONDARY),
    outlineVariant = Color(Palette.Dark.DIVIDER),
    error = Color(Palette.Dark.ERROR),
    onError = Color(Palette.Dark.ON_ERROR)
)

private val LightColors = lightColorScheme(
    primary = Color(Palette.Light.PRIMARY),
    onPrimary = Color(Palette.Light.ON_PRIMARY),
    primaryContainer = Color(Palette.Light.PRIMARY_CONTAINER),
    onPrimaryContainer = Color(Palette.Light.ON_PRIMARY_CONTAINER),
    secondary = Color(Palette.Light.PRIMARY),
    onSecondary = Color(Palette.Light.ON_PRIMARY),
    secondaryContainer = Color(Palette.Light.PRIMARY_CONTAINER),
    onSecondaryContainer = Color(Palette.Light.ON_PRIMARY_CONTAINER),
    inverseSurface = Color(0xFF252525),
    inverseOnSurface = Color(0xFFF7F7F5),
    inversePrimary = Color(0xFFFFD60A),
    surfaceTint = Color(Palette.Light.SURFACE),
    background = Color(Palette.Light.BACKGROUND),
    onBackground = Color(Palette.Light.TEXT),
    surface = Color(Palette.Light.SURFACE),
    onSurface = Color(Palette.Light.TEXT),
    surfaceVariant = Color(Palette.Light.SURFACE_VARIANT),
    onSurfaceVariant = Color(Palette.Light.TEXT_SECONDARY),
    surfaceContainerLowest = Color(Palette.Light.SURFACE),
    surfaceContainerLow = Color(Palette.Light.SURFACE),
    surfaceContainer = Color(Palette.Light.SURFACE),
    surfaceContainerHigh = Color(Palette.Light.SURFACE_VARIANT),
    surfaceContainerHighest = Color(Palette.Light.SURFACE_VARIANT),
    outline = Color(Palette.Light.TEXT_SECONDARY),
    outlineVariant = Color(Palette.Light.DIVIDER),
    error = Color(Palette.Light.ERROR),
    onError = Color(Palette.Light.ON_ERROR)
)

/**
 * Colours Material has no slot for. [accent] is the brand yellow for FILLED surfaces (the add
 * button, the selected navigation pill) and [onAccent] is the dark text/icon colour used on it.
 */
@Immutable
data class MoneyColors(val income: Color, val expense: Color, val accent: Color, val onAccent: Color)

private val DarkMoneyColors = MoneyColors(
    income = Color(Palette.Dark.INCOME),
    expense = Color(Palette.Dark.EXPENSE),
    accent = Color(Palette.Dark.ACCENT),
    onAccent = Color(Palette.Dark.ON_ACCENT)
)
private val LightMoneyColors = MoneyColors(
    income = Color(Palette.Light.INCOME),
    expense = Color(Palette.Light.EXPENSE),
    accent = Color(Palette.Light.ACCENT),
    onAccent = Color(Palette.Light.ON_ACCENT)
)

val LocalMoneyColors = staticCompositionLocalOf { DarkMoneyColors }

private val MoneyPitShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun MoneyPitTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalMoneyColors provides if (darkTheme) DarkMoneyColors else LightMoneyColors
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = MoneyPitTypography,
            shapes = MoneyPitShapes,
            content = content
        )
    }
}
