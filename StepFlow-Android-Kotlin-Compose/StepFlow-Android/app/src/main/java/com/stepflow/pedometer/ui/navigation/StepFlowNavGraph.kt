package com.stepflow.pedometer.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.stepflow.pedometer.ui.components.HiddenDataConfigSheet
import com.stepflow.pedometer.ui.screens.HomeScreen
import com.stepflow.pedometer.ui.screens.SettingsScreen
import com.stepflow.pedometer.ui.screens.StatsScreen
import com.stepflow.pedometer.ui.theme.LocalStepFlowColors
import com.stepflow.pedometer.ui.viewmodel.PedometerViewModel

sealed class StepFlowTab(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    data object Home : StepFlowTab("home", "Главная", Icons.Rounded.Home)
    data object Stats : StepFlowTab("stats", "Статистика", Icons.Rounded.BarChart)
}

private const val SETTINGS_ROUTE = "settings"

private val bottomTabs = listOf(
    StepFlowTab.Home,
    StepFlowTab.Stats
)

@Composable
fun StepFlowAppRoot(viewModel: PedometerViewModel) {
    val colors = LocalStepFlowColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var showHiddenConfigSheet by remember { mutableStateOf(false) }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSettings() {
        navController.navigate(SETTINGS_ROUTE) {
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (currentRoute != SETTINGS_ROUTE) {
                androidx.compose.foundation.layout.Column {
                    HorizontalDivider(thickness = 1.dp, color = colors.border)
                    NavigationBar(
                        containerColor = colors.card,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.title
                                    )
                                },
                                label = { Text(text = tab.title) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.accentPrimary,
                                    selectedTextColor = colors.accentPrimary,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary,
                                    indicatorColor = colors.accentPrimary.copy(alpha = 0.14f)
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = StepFlowTab.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(StepFlowTab.Home.route) {
                HomeScreen(
                    uiState = uiState,
                    shareSummaryProvider = viewModel::buildShareSummary,
                    onSelectPeriod = viewModel::selectHomePeriod,
                    onOpenProfile = ::openSettings,
                    onTriggerHiddenConfig = { showHiddenConfigSheet = true }
                )
            }
            composable(StepFlowTab.Stats.route) {
                StatsScreen(
                    uiState = uiState,
                    onSelectMyDayTab = viewModel::selectMyDayTab,
                    onSelectDynamicsRange = viewModel::selectDynamicsRange,
                    onOpenProfile = ::openSettings
                )
            }
            composable(SETTINGS_ROUTE) {
                SettingsScreen(
                    preferences = uiState.preferences,
                    onClose = { navController.popBackStack() },
                    onSelectTheme = viewModel::setThemeMode,
                    onSelectAccent = viewModel::setAccentPreset,
                    onUpdateDailyGoal = viewModel::setDailyGoal,
                    onUpdateUserName = viewModel::setUserName,
                    onUpdateBodyMetrics = viewModel::updateBodyMetrics,
                    onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                    onResetAllSteps = viewModel::resetAllSteps
                )
            }
        }
    }

    if (showHiddenConfigSheet) {
        HiddenDataConfigSheet(
            todaySteps = uiState.todaySteps,
            last14Days = uiState.last14DaysRecords,
            onApplyTodaySteps = viewModel::updateTodaySteps,
            onUpdateDaySteps = viewModel::updateDaySteps,
            onRegenerate14Days = viewModel::regenerate14Days,
            onDismiss = { showHiddenConfigSheet = false }
        )
    }
}
