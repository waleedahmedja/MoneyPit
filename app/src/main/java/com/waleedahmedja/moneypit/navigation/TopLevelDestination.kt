package com.waleedahmedja.moneypit.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.waleedahmedja.moneypit.R

/** The four bottom-navigation destinations. Charity gets its own full-screen route in Stage 6. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home),
    ACTIVITY("activity", R.string.nav_activity, Icons.AutoMirrored.Filled.List),
    INSIGHTS("insights", R.string.nav_insights, InsightsIcon),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings)
}

/** Simple three-bar chart icon (the core icon set has no bar chart, and the extended set is large). */
private val InsightsIcon: ImageVector = ImageVector.Builder(
    name = "Insights",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).path(fill = SolidColor(Color.Black)) {
    moveTo(5f, 12f); horizontalLineTo(8f); verticalLineTo(20f); horizontalLineTo(5f); close()
    moveTo(10.5f, 4f); horizontalLineTo(13.5f); verticalLineTo(20f); horizontalLineTo(10.5f); close()
    moveTo(16f, 9f); horizontalLineTo(19f); verticalLineTo(20f); horizontalLineTo(16f); close()
}.build()
