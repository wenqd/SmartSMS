package com.smartsms.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.smartsms.ui.screens.AlertHistoryScreen
import com.smartsms.ui.screens.RuleEditorScreen
import com.smartsms.ui.screens.RuleListScreen
import com.smartsms.ui.screens.SettingsScreen

sealed class Screen(val route: String) {
    data object RuleList : Screen("rule_list")
    data object RuleEditor : Screen("rule_editor")
    data object AlertHistory : Screen("alert_history")
    data object Settings : Screen("settings")
}

@Composable
fun SmartSMSNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.RuleList.route
) {
    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.RuleList.route) {
            RuleListScreen(
                onAddRule = { navController.navigate(Screen.RuleEditor.route) },
                onEditRule = { ruleId -> navController.navigate("${Screen.RuleEditor.route}/$ruleId") },
                onNavigateToHistory = { navController.navigate(Screen.AlertHistory.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        composable(Screen.RuleEditor.route) {
            RuleEditorScreen(
                ruleId = null,
                onBack = { navController.popBackStack() }
            )
        }
        composable("${Screen.RuleEditor.route}/{ruleId}") { backStackEntry ->
            val ruleId = backStackEntry.arguments?.getString("ruleId")?.toLongOrNull()
            RuleEditorScreen(
                ruleId = ruleId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.AlertHistory.route) {
            AlertHistoryScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
