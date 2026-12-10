package com.waleedahmedja.moneypit.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.waleedahmedja.moneypit.AppContainer
import com.waleedahmedja.moneypit.preferences.ThemeMode
import com.waleedahmedja.moneypit.preferences.UserPreferences
import com.waleedahmedja.moneypit.ui.activity.ActivityScreen
import com.waleedahmedja.moneypit.ui.activity.ActivityViewModel
import com.waleedahmedja.moneypit.ui.categories.CategoriesScreen
import com.waleedahmedja.moneypit.ui.charity.CharityScreen
import com.waleedahmedja.moneypit.ui.charity.CharityViewModel
import com.waleedahmedja.moneypit.ui.categories.CategoriesViewModel
import com.waleedahmedja.moneypit.ui.home.HomeScreen
import com.waleedahmedja.moneypit.ui.home.HomeViewModel
import com.waleedahmedja.moneypit.ui.insights.InsightsScreen
import com.waleedahmedja.moneypit.ui.insights.InsightsViewModel
import com.waleedahmedja.moneypit.ui.onboarding.OnboardingScreen
import com.waleedahmedja.moneypit.ui.onboarding.OnboardingViewModel
import com.waleedahmedja.moneypit.ui.settings.AboutScreen
import com.waleedahmedja.moneypit.ui.settings.BackupViewModel
import com.waleedahmedja.moneypit.ui.settings.LegalDocument
import com.waleedahmedja.moneypit.ui.settings.LegalScreen
import com.waleedahmedja.moneypit.ui.settings.SettingsScreen
import com.waleedahmedja.moneypit.ui.theme.LocalMoneyColors
import com.waleedahmedja.moneypit.ui.transactions.TransactionFormScreen
import com.waleedahmedja.moneypit.ui.transactions.TransactionFormViewModel

@Composable
fun MoneyPitRoot(
    container: AppContainer,
    preferences: UserPreferences,
    showOnboarding: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onIncomeTrackingChange: (Boolean) -> Unit,
    onCharityEnabledChange: (Boolean) -> Unit
) {
    if (showOnboarding) {
        val onboardingViewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.factory(container))
        OnboardingScreen(
            preferences = preferences,
            onThemeChange = onThemeChange,
            onCurrencyChange = onCurrencyChange,
            viewModel = onboardingViewModel
        )
    } else {
        MoneyPitMain(
            container = container,
            preferences = preferences,
            onThemeChange = onThemeChange,
            onCurrencyChange = onCurrencyChange,
            onIncomeTrackingChange = onIncomeTrackingChange,
            onCharityEnabledChange = onCharityEnabledChange
        )
    }
}

@Composable
private fun MoneyPitMain(
    container: AppContainer,
    preferences: UserPreferences,
    onThemeChange: (ThemeMode) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onIncomeTrackingChange: (Boolean) -> Unit,
    onCharityEnabledChange: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // Full-screen screens (such as the transaction form) hide the bottom bar.
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { if (showBottomBar) MoneyPitBottomBar(navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            // consumeWindowInsets lets imePadding() inside screens work without double spacing.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(TopLevelDestination.HOME.route) {
                val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
                HomeScreen(
                    viewModel = viewModel,
                    onAddClick = { navController.navigate(Routes.transactionForm()) },
                    onEditClick = { id -> navController.navigate(Routes.transactionForm(id)) },
                    onViewAllClick = { navController.navigateToTopLevel(TopLevelDestination.ACTIVITY.route) },
                    onCharityClick = { navController.navigate(Routes.CHARITY) }
                )
            }

            composable(TopLevelDestination.ACTIVITY.route) {
                val viewModel: ActivityViewModel = viewModel(factory = ActivityViewModel.factory(container))
                ActivityScreen(
                    viewModel = viewModel,
                    onAddClick = { navController.navigate(Routes.transactionForm()) },
                    onEditClick = { id -> navController.navigate(Routes.transactionForm(id)) }
                )
            }

            composable(TopLevelDestination.INSIGHTS.route) {
                val viewModel: InsightsViewModel = viewModel(factory = InsightsViewModel.factory(container))
                InsightsScreen(
                    viewModel = viewModel,
                    onEditClick = { id -> navController.navigate(Routes.transactionForm(id)) }
                )
            }

            composable(TopLevelDestination.SETTINGS.route) {
                val backupViewModel: BackupViewModel = viewModel(factory = BackupViewModel.factory(container))
                SettingsScreen(
                    preferences = preferences,
                    onThemeChange = onThemeChange,
                    onCurrencyChange = onCurrencyChange,
                    onIncomeTrackingChange = onIncomeTrackingChange,
                    onCharityEnabledChange = onCharityEnabledChange,
                    onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                    onOpenCharity = { navController.navigate(Routes.CHARITY) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    backupViewModel = backupViewModel
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDocument = { document -> navController.navigate(Routes.legal(document.id)) }
                )
            }

            composable(
                route = Routes.LEGAL_PATTERN,
                arguments = listOf(navArgument(Routes.ARG_DOCUMENT) { type = NavType.StringType })
            ) { entry ->
                val document = LegalDocument.fromId(entry.arguments?.getString(Routes.ARG_DOCUMENT))
                if (document != null) {
                    LegalScreen(document = document, onBack = { navController.popBackStack() })
                }
            }

            composable(Routes.CHARITY) {
                val viewModel: CharityViewModel = viewModel(factory = CharityViewModel.factory(container))
                CharityScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CATEGORIES) {
                val viewModel: CategoriesViewModel =
                    viewModel(factory = CategoriesViewModel.factory(container))
                CategoriesScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.TRANSACTION_FORM_PATTERN,
                arguments = listOf(
                    navArgument(Routes.ARG_TRANSACTION_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                val viewModel: TransactionFormViewModel =
                    viewModel(factory = TransactionFormViewModel.factory(container))
                TransactionFormScreen(
                    viewModel = viewModel,
                    onClose = { navController.popBackStack() }
                )
            }
        }
    }
}

/** Switches tab, keeping each tab's state and avoiding stacked duplicate screens. */
private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun MoneyPitBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = { navController.navigateToTopLevel(destination.route) },
                modifier = Modifier.testTag("nav_${destination.route}"),
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = LocalMoneyColors.current.onAccent,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = LocalMoneyColors.current.accent,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
