package com.example.xpay.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.xpay.R
import com.example.xpay.ui.analytics.AnalyticsScreen
import com.example.xpay.ui.cards.CardsScreen
import com.example.xpay.ui.components.NotificationScreen
import com.example.xpay.ui.transactions.AllTransactionsScreen
import com.example.xpay.ui.home.HomeScreen
import com.example.xpay.ui.settings.SettingsScreen
import com.example.xpay.ui.settings.SmsConnection

@Composable
fun Navigation(navController: NavHostController) {
    val items = remember {
        listOf(
            BottomMenuContent("Home", R.drawable.ic_house_simple, R.drawable.ic_house_simple_fill),
            BottomMenuContent("Cards", R.drawable.ic_cardholder, R.drawable.ic_cardholder_fill),
            BottomMenuContent("Analytics", R.drawable.ic_chart_bar, R.drawable.ic_chart_bar_fill),
            BottomMenuContent("Settings", R.drawable.ic_gear_six, R.drawable.ic_gear_six_fill),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val bottomBarRoutes = remember { setOf("Home", "Cards", "Analytics", "Settings") }
    val isBottomBarVisible = currentRoute in bottomBarRoutes

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "Home",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable("Home") {
                HomeScreen(
                    onSeeAllClick = { navController.navigate("AllTransactions") },
                    onNotificationClick = { navController.navigate("Notifications")}
                )
            }
            composable("Cards") {
                CardsScreen(onSeeAllClick = { navController.navigate("AllTransactions") })
            }
            composable("Analytics") {
                AnalyticsScreen()
            }
            composable("Settings") {
                SettingsScreen(
                    onBackClick = { navController.popBackStack() },
                    onSmsClick = { navController.navigate("SmsPermission") }
                )
            }
            composable("SmsPermission") {
                SmsConnection(onBackClick = { navController.popBackStack() })
            }
            composable("AllTransactions") {
                AllTransactionsScreen(onBackClick = { navController.popBackStack() })
            }
            composable("Notifications") {
                NotificationScreen(onBackClick = { navController.popBackStack()})
            }
        }

        // Global Floating Bottom Navigation Bar (Optimized for instant switching)
        if (isBottomBarVisible) {
            BottomMenu(
                items = items,
                navController = navController,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
                onItemClick = { item ->
                    if (navController.currentDestination?.route != item.route) {
                        navController.navigate(item.route) {
                            // Pop up to the start destination to prevent backstack growth
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            // Prevent duplicate instances when tapping the same tab
                            launchSingleTop = true
                            // Restore screen state instantly without re-measuring
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}
