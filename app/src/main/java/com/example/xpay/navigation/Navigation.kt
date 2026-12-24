package com.example.xpay.navigation

import android.content.Context
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.xpay.R
import com.example.xpay.XpayApp
import com.example.xpay.data.local.DatabaseSeeder
import com.example.xpay.ui.analytics.AnalyticsScreen
import com.example.xpay.ui.cards.CardsScreen
import com.example.xpay.ui.components.NotificationScreen
import com.example.xpay.ui.home.HomeScreen
import com.example.xpay.ui.registration.Login
import com.example.xpay.ui.settings.SettingsScreen
import com.example.xpay.ui.settings.SmsConnection
import com.example.xpay.ui.transactions.AllTransactionsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun Navigation(navController: NavHostController) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("xpay_prefs", Context.MODE_PRIVATE) }
    val isOnboarded = remember { prefs.getBoolean("is_onboarded", false) }
    val startDestination = remember { if (isOnboarded) "Home" else "Login" }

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
            startDestination = startDestination,
            enterTransition = { fadeIn(animationSpec = tween(300))},
            exitTransition = { fadeOut(animationSpec = tween(300))},
            popEnterTransition = { fadeIn(animationSpec = tween(300))},
            popExitTransition = { fadeOut(animationSpec = tween(300))}
        ) {
            composable("Login") {
                val scope = rememberCoroutineScope()
                Login(
                    onGetStartedClick = { userName ->
                        prefs.edit { putBoolean("is_onboarded", true) }
                        if (userName.isNotBlank()) {
                            scope.launch(Dispatchers.IO) {
                                val app = context.applicationContext as? XpayApp
                                if (app != null) {
                                    val existingAccount = app.accountRepository.getAccountById(DatabaseSeeder.ACCOUNT_ID)
                                    if (existingAccount != null) {
                                        app.accountRepository.insertAccount(existingAccount.copy(name = userName))
                                    }
                                    app.cardRepository.updateHolderName(DatabaseSeeder.ACCOUNT_ID, userName)
                                }
                            }
                        }
                        navController.navigate("Home") {
                            popUpTo("Login") { inclusive = true }
                        }
                    }
                )
            }
            composable("Home") {
                HomeScreen(
                    onSeeAllClick = { navController.navigate("AllTransactions") },
                    onNotificationClick = { navController.navigate("Notifications")},
                    onCardClick = { navController.navigate("Cards") {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    } }
                )
            }
            composable("Cards") {
                CardsScreen(
                    onSeeAllClick = { navController.navigate("AllTransactions") },
                    onBackClick = { navController.popBackStack() }
                )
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
                NotificationScreen(onBackClick = { navController.popBackStack() })
            }
        }

        // Global Floating Bottom Navigation Bar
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
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}
