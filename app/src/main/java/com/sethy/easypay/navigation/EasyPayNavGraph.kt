@file:OptIn(ExperimentalMaterial3Api::class)

package com.sethy.easypay.navigation

import android.app.Activity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.DefaultNavTransitions
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sethy.easypay.design.Canvas
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.ui.auth.LoginScreen
import com.sethy.easypay.ui.auth.SignupScreen
import com.sethy.easypay.ui.home.HomeScreen
import com.sethy.easypay.ui.notifications.NotificationsSheet
import com.sethy.easypay.ui.onboarding.OnboardingScreen
import com.sethy.easypay.ui.screens.bridge.BridgeEventLogScreen
import com.sethy.easypay.ui.screens.bridge.BridgeStoreScreen
import com.sethy.easypay.ui.screens.calendar.CalendarScreen
import com.sethy.easypay.ui.screens.profile.ProfileScreen
import com.sethy.easypay.ui.send.SendMoneyScreen
import com.sethy.easypay.ui.send.TransferSuccessScreen
import com.sethy.easypay.ui.screens.settings.SettingsScreen
import com.sethy.easypay.ui.screens.transactions.TransactionDetailScreen
import com.sethy.easypay.ui.topup.TopUpScreen

private const val SLIDE_DURATION = 250
private const val SCALE_DURATION = 400

@Composable
fun EasyPayNavGraph(
    startDestination: String = Route.Login.route,
    onOpenOfflineReview: (suspend () -> Result<Unit>)? = null,
    onExitOfflineReview: (() -> Unit)? = null
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val activeRoute = currentRoute ?: startDestination
    val entryRoute = activeRoute == Route.Onboarding.route ||
        activeRoute == Route.Login.route || activeRoute == Route.Signup.route
    val transferRoute = activeRoute == Route.SendMoney.route || activeRoute == Route.TransferSuccess.route
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !entryRoute
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.systemBars.only(
            if (activeRoute == Route.Home.route) WindowInsetsSides.Horizontal
            else WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
        ),
        containerColor = if (entryRoute || transferRoute || activeRoute == Route.Home.route) SurfaceCard else Canvas
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            enterTransition = { defaultEnter() },
            exitTransition = { defaultExit() },
            popEnterTransition = { defaultPopEnter() },
            popExitTransition = { defaultPopExit() },
            predictivePopEnterTransition = { swipeEdge ->
                if (isSignupToLogin()) EnterTransition.None
                else DefaultNavTransitions.predictivePopEnterTransition(this, swipeEdge)
            },
            predictivePopExitTransition = { swipeEdge ->
                if (isSignupToLogin()) defaultPopExit()
                else DefaultNavTransitions.predictivePopExitTransition(this, swipeEdge)
            }
        ) {
            composable(
                route = Route.Onboarding.route,
                enterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                popExitTransition = { fadeOut(tween(SLIDE_DURATION)) }
            ) {
                OnboardingScreen(
                    modifier = Modifier.consumeWindowInsets(padding),
                    onNavigateToLogin = {
                        navController.navigate(Route.Login.route) {
                            popUpTo(Route.Onboarding.route) { inclusive = true }
                        }
                    },
                    onSignInClick = {
                        navController.navigate(Route.Login.route) {
                            popUpTo(Route.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Route.Login.route,
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { slideRightExit() }
            ) {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(Route.Home.route) {
                            popUpTo(Route.Login.route) { inclusive = true }
                        }
                    },
                    onSignupClick = { navController.navigate(Route.Signup.route) },
                    onOpenOfflineReview = onOpenOfflineReview
                )
            }

            composable(
                route = Route.Signup.route,
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { slideRightEnter() },
                popExitTransition = { defaultPopExit() }
            ) {
                SignupScreen(
                    onSignupSuccess = {
                        navController.navigate(Route.Home.route) {
                            popUpTo(Route.Login.route) { inclusive = true }
                        }
                    },
                    onLoginClick = { navController.popBackStack() }
                )
            }

            composable(
                route = Route.Home.route,
                enterTransition = { scaleFadeEnter() },
                exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                popEnterTransition = { scaleFadeEnter() },
                popExitTransition = { fadeOut(tween(SLIDE_DURATION)) }
            ) {
                var showNotifications by rememberSaveable { mutableStateOf(false) }
                HomeScreen(
                    isOfflineReview = onExitOfflineReview != null,
                    onNavigateToSendMoney = {
                        navController.navigate(Route.SendMoney.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToTransactionDetail = { id ->
                        navController.navigate(Route.TransactionDetail.create(id))
                    },
                    onNavigateToStore = {
                        navController.navigate(Route.Store.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToTopUp = {
                        navController.navigate(Route.TopUp.route)
                    },
                    onOpenSidebar = {
                        navController.navigate(Route.Settings.route)
                    },
                    onNavigateToNotifications = { showNotifications = true }
                )
                if (showNotifications && backStackEntry?.destination?.route == Route.Home.route) {
                    NotificationsSheet(
                        onDismissRequest = { showNotifications = false },
                        onNavigateToTransactionDetail = { id ->
                            showNotifications = false
                            navController.navigate(Route.TransactionDetail.create(id)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(
                route = Route.Store.route,
                enterTransition = { slideUpEnter() },
                exitTransition = { slideDownExit() },
                popEnterTransition = { slideUpEnter() },
                popExitTransition = { slideDownExit() }
            ) {
                BridgeStoreScreen(
                    isOfflineReview = onExitOfflineReview != null,
                    onBackClick = { navController.popBackStack() },
                    onNavigateToTopUp = {
                        navController.navigate(Route.TopUp.route)
                    }
                )
            }

            composable(
                route = Route.TopUp.route,
                enterTransition = { slideUpEnter() },
                exitTransition = { slideDownExit() },
                popEnterTransition = { slideUpEnter() },
                popExitTransition = { slideDownExit() }
            ) {
                TopUpScreen(
                    modifier = Modifier.consumeWindowInsets(padding),
                    onBackClick = { navController.popBackStack() },
                    onDone = { navController.popBackStack() }
                )
            }

            composable(
                route = Route.BridgeEventLog.route,
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { slideRightEnter() },
                popExitTransition = { slideRightExit() }
            ) {
                BridgeEventLogScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(
                route = Route.Profile.route,
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { slideRightEnter() },
                popExitTransition = { slideRightExit() }
            ) {
                ProfileScreen(
                    onNavigateToLogin = onExitOfflineReview ?: {
                        navController.navigate(Route.Login.route) {
                            popUpTo(Route.Home.route) { inclusive = true }
                        }
                    },
                    onNavigateToBridgeEventLog = {
                        navController.navigate(Route.BridgeEventLog.route)
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(
                route = Route.SendMoney.route,
                enterTransition = { slideUpEnter() },
                exitTransition = { slideDownExit() },
                popEnterTransition = { slideUpEnter() },
                popExitTransition = { slideDownExit() }
            ) {
                SendMoneyScreen(
                    modifier = Modifier.consumeWindowInsets(padding),
                    onNavigateToTransferSuccess = { transfer ->
                        navController.navigate(
                            Route.TransferSuccess.create(
                                transfer.recipientPhone, transfer.amount, transfer.feeMinor, transfer.totalDebitMinor
                            )
                        ) {
                            popUpTo(Route.SendMoney.route) { inclusive = true }
                        }
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(
                route = Route.TransferSuccess.route,
                arguments = listOf(
                    navArgument("recipientPhone") { type = NavType.StringType },
                    navArgument("amount") { type = NavType.StringType },
                    navArgument("feeMinor") { type = NavType.LongType },
                    navArgument("totalDebitMinor") { type = NavType.LongType }
                ),
                enterTransition = { scaleFadeEnter() },
                exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                popEnterTransition = { scaleFadeEnter() },
                popExitTransition = { fadeOut(tween(SLIDE_DURATION)) }
            ) { backStackEntry ->
                val args = requireNotNull(backStackEntry.arguments)
                val recipientPhone = requireNotNull(args.getString("recipientPhone"))
                val amount = requireNotNull(args.getString("amount")).toDouble()
                TransferSuccessScreen(
                    modifier = Modifier.consumeWindowInsets(padding),
                    recipientPhone = recipientPhone,
                    amount = amount,
                    feeMinor = args.getLong("feeMinor"),
                    totalDebitMinor = args.getLong("totalDebitMinor"),
                    onDone = {
                        navController.popBackStack(Route.Home.route, inclusive = false)
                    },
                    onTransferMore = {
                        navController.navigate(Route.SendMoney.route) {
                            popUpTo(Route.Home.route)
                        }
                    }
                )
            }

            composable(
                route = Route.TransactionDetail.route,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { slideRightEnter() },
                popExitTransition = { slideRightExit() }
            ) {
                TransactionDetailScreen(onBackClick = { navController.popBackStack() })
            }

            composable(
                route = Route.Settings.route,
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { slideRightEnter() },
                popExitTransition = { slideRightExit() }
            ) {
                SettingsScreen(
                    onBackClick = { navController.popBackStack() },
                    onNavigateToEditProfile = { navController.navigate(Route.Profile.route) },
                    onNavigateToCalendar = { navController.navigate(Route.Calendar.route) }
                )
            }

            composable(
                route = Route.Calendar.route,
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { slideRightEnter() },
                popExitTransition = { slideRightExit() }
            ) {
                CalendarScreen(onBackClick = { navController.popBackStack() })
            }
        }
    }
}

// ── Transitions ───────────────────────────────────────────────────────────────

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isSignupToLogin() =
    initialState.destination.route == Route.Signup.route && targetState.destination.route == Route.Login.route

private fun AnimatedContentTransitionScope<NavBackStackEntry>.defaultEnter() =
    fadeIn(tween(SLIDE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.defaultExit() =
    fadeOut(tween(SLIDE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.defaultPopEnter() =
    fadeIn(tween(SLIDE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.defaultPopExit() =
    fadeOut(tween(SLIDE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideLeftEnter() =
    slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Left,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    ) + fadeIn(tween(SLIDE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideLeftExit() =
    slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Left,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    ) + fadeOut(tween(SLIDE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideRightEnter() =
    slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Right,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    ) + fadeIn(tween(SLIDE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideRightExit() =
    slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Right,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    ) + fadeOut(tween(SLIDE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideUpEnter() =
    slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Up,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    ) + fadeIn(tween(350))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideDownExit() =
    slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Down,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    ) + fadeOut(tween(300))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.scaleFadeEnter() =
    scaleIn(
        initialScale = 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    ) + fadeIn(tween(SCALE_DURATION))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.scaleFadeExit() =
    scaleOut(
        targetScale = 1.05f,
        animationSpec = tween(300)
    ) + fadeOut(tween(300))