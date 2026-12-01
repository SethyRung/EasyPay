@file:OptIn(ExperimentalMaterial3Api::class)

package com.sethy.easypay.navigation

import android.app.Activity
import androidx.activity.BackEventCompat
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.LinearEasing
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
import androidx.navigation.FloatingWindow
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.DefaultNavTransitions
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sethy.easypay.design.Canvas
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.FullScreenDialogSystemBars
import com.sethy.easypay.design.components.fullScreenDialogProperties
import com.sethy.easypay.ui.auth.LoginScreen
import com.sethy.easypay.ui.auth.SignupScreen
import com.sethy.easypay.ui.bridge.BridgeEventLogScreen
import com.sethy.easypay.ui.bridge.BridgeStoreScreen
import com.sethy.easypay.ui.calendar.CalendarScreen
import com.sethy.easypay.ui.home.HomeScreen
import com.sethy.easypay.ui.miniapps.MiniAppsScreen
import com.sethy.easypay.ui.notifications.NotificationsSheet
import com.sethy.easypay.ui.onboarding.OnboardingScreen
import com.sethy.easypay.ui.send.SendMoneyScreen
import com.sethy.easypay.ui.send.TransferSuccessScreen
import com.sethy.easypay.ui.settings.AppSidebar
import com.sethy.easypay.ui.topup.TopUpScreen

private const val SLIDE_DURATION = 250
private const val SCALE_DURATION = 400

@Composable
fun EasyPayNavGraph(
    startDestination: String = Route.Login.route,
    onOpenOfflineReview: (suspend () -> Result<Unit>)? = null,
    onExitOfflineReview: (() -> Unit)? = null
) {
    val isOfflineReview = onExitOfflineReview != null
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val activeRoute = currentRoute ?: startDestination
    val entryRoute = activeRoute == Route.Onboarding.route ||
        activeRoute == Route.Login.route || activeRoute == Route.Signup.route
    val transferRoute = activeRoute == Route.SendMoney.route || activeRoute == Route.TransferSuccess.route
    val view = LocalView.current
    SideEffect {
        if (activeRoute == Route.Store.route) return@SideEffect
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !entryRoute
    }
    val handlesBottomInset =
        activeRoute == Route.Home.route || activeRoute == Route.MiniApps.route ||
            backStackEntry?.destination is FloatingWindow

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.systemBars.only(
            if (handlesBottomInset) WindowInsetsSides.Horizontal
            else WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
        ),
        containerColor = if (entryRoute || transferRoute || activeRoute == Route.Home.route) SurfaceCard else Canvas
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            enterTransition = { defaultEnter() },
            exitTransition = { defaultExit() },
            popEnterTransition = { defaultPopEnter() },
            popExitTransition = { defaultPopExit() },
            predictivePopEnterTransition = { swipeEdge ->
                if (isSignupToLogin() || isMiniAppsToHome()) EnterTransition.None
                else DefaultNavTransitions.predictivePopEnterTransition(this, swipeEdge)
            },
            predictivePopExitTransition = { swipeEdge ->
                when {
                    isSignupToLogin() -> defaultPopExit()
                    isMiniAppsToHome() -> slideOutOfContainer(
                        towards = if (swipeEdge == BackEventCompat.EDGE_RIGHT) {
                            AnimatedContentTransitionScope.SlideDirection.Left
                        } else {
                            AnimatedContentTransitionScope.SlideDirection.Right
                        },
                        animationSpec = tween(SLIDE_DURATION, easing = LinearEasing)
                    )
                    else -> DefaultNavTransitions.predictivePopExitTransition(this, swipeEdge)
                }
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
                    isOfflineReview = isOfflineReview,
                    onNavigateToSendMoney = {
                        navController.navigate(Route.SendMoney.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToMiniApps = {
                        navController.navigate(Route.MiniApps.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToTopUp = {
                        navController.navigate(Route.TopUp.route)
                    },
                    onNavigateToNotifications = { showNotifications = true },
                    onOpenSidebar = {
                        navController.navigate(Route.Sidebar.route) {
                            launchSingleTop = true
                        }
                    }
                )
                if (showNotifications && backStackEntry?.destination?.route == Route.Home.route) {
                    NotificationsSheet(onDismissRequest = { showNotifications = false })
                }
            }

            composable(
                route = Route.MiniApps.route,
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { slideRightEnter() },
                popExitTransition = { slideRightExit() }
            ) {
                MiniAppsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenGlitchStore = {
                        navController.navigate(Route.Store.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(
                route = Route.Store.route,
                enterTransition = { slideLeftEnter() },
                exitTransition = { slideLeftExit() },
                popEnterTransition = { slideRightEnter() },
                popExitTransition = { slideRightExit() }
            ) {
                BridgeStoreScreen(
                    onBackClick = { navController.popBackStack() },
                    isOfflineReview = isOfflineReview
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
                    onBackClick = { navController.popBackStack() },
                    onDone = { navController.popBackStack() }
                )
            }

            dialog(
                route = Route.BridgeEventLog.route,
                dialogProperties = fullScreenDialogProperties("Bridge event log")
            ) {
                FullScreenDialogSystemBars()
                BridgeEventLogScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            dialog(
                route = Route.Sidebar.route,
                dialogProperties = fullScreenDialogProperties("Settings")
            ) {
                AppSidebar(
                    onNavigateToLogin = onExitOfflineReview ?: {
                        navController.navigate(Route.Login.route) {
                            popUpTo(Route.Home.route) { inclusive = true }
                        }
                    },
                    onNavigateToBridgeEventLog = {
                        navController.navigate(Route.BridgeEventLog.route)
                    },
                    onNavigateToCalendar = { navController.navigate(Route.Calendar.route) },
                    onClose = { navController.popBackStack() }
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

            dialog(
                route = Route.Calendar.route,
                dialogProperties = fullScreenDialogProperties("Calendar")
            ) {
                FullScreenDialogSystemBars()
                CalendarScreen(onBackClick = { navController.popBackStack() })
            }
        }
    }
}

// ── Transitions ───────────────────────────────────────────────────────────────

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isSignupToLogin() =
    initialState.destination.route == Route.Signup.route && targetState.destination.route == Route.Login.route

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isMiniAppsToHome() =
    initialState.destination.route == Route.MiniApps.route && targetState.destination.route == Route.Home.route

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
