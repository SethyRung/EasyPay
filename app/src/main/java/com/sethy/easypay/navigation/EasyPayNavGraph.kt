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
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.core.view.WindowCompat
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.DefaultNavTransitions
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.FullScreenDialogSystemBars
import com.sethy.easypay.design.components.fullScreenDialogProperties
import com.sethy.easypay.ui.auth.LoginScreen
import com.sethy.easypay.ui.auth.SignupScreen
import com.sethy.easypay.ui.bridge.BridgeEventLogDialog
import com.sethy.easypay.ui.bridge.BridgeStoreDialog
import com.sethy.easypay.ui.calendar.CalendarDialog
import com.sethy.easypay.ui.home.HomeScreen
import com.sethy.easypay.ui.miniapps.MiniAppsDialog
import com.sethy.easypay.ui.notifications.NotificationsSheet
import com.sethy.easypay.ui.onboarding.OnboardingScreen
import com.sethy.easypay.ui.send.SendMoneyDialog
import com.sethy.easypay.ui.send.TransferSuccessDialog
import com.sethy.easypay.ui.settings.SettingsDialog
import com.sethy.easypay.ui.topup.TopUpDialog

private const val SLIDE_DURATION = 250
private const val SCALE_DURATION = 400

private val transferDialogProperties = fullScreenDialogProperties("Send money")

@Composable
fun EasyPayNavGraph(
    startDestination: String = Route.Login.route,
    onOpenOfflineReview: (suspend () -> Result<Unit>)? = null,
    onExitOfflineReview: (() -> Unit)? = null
) {
    val isOfflineReview = onExitOfflineReview != null
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val activeRoute = backStackEntry?.destination?.route ?: startDestination
    val entryRoute = activeRoute == Route.Onboarding.route ||
        activeRoute == Route.Login.route || activeRoute == Route.Signup.route
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !entryRoute
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.systemBars.only(
            if (entryRoute) WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
            else WindowInsetsSides.Horizontal
        ),
        containerColor = SurfaceCard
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

            dialog(
                route = Route.MiniApps.route,
                dialogProperties = fullScreenDialogProperties("Mini Apps")
            ) {
                FullScreenDialogSystemBars()
                MiniAppsDialog(
                    onBack = { navController.popBackStack() },
                    onOpenGlitchStore = {
                        navController.navigate(Route.Store.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            dialog(
                route = Route.Store.route,
                dialogProperties = fullScreenDialogProperties("Glitch Store")
            ) {
                BridgeStoreDialog(
                    onBackClick = { navController.popBackStack() },
                    isOfflineReview = isOfflineReview
                )
            }

            dialog(
                route = Route.TopUp.route,
                dialogProperties = fullScreenDialogProperties("Top up")
            ) {
                FullScreenDialogSystemBars()
                TopUpDialog(
                    onBackClick = { navController.popBackStack() },
                    onDone = { navController.popBackStack() }
                )
            }

            dialog(
                route = Route.BridgeEventLog.route,
                dialogProperties = fullScreenDialogProperties("Bridge event log")
            ) {
                FullScreenDialogSystemBars()
                BridgeEventLogDialog(
                    onBackClick = { navController.popBackStack() }
                )
            }

            dialog(
                route = Route.Sidebar.route,
                dialogProperties = fullScreenDialogProperties("Settings")
            ) {
                SettingsDialog(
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

            dialog(
                route = Route.SendMoney.route,
                dialogProperties = transferDialogProperties
            ) {
                FullScreenDialogSystemBars()
                SendMoneyDialog(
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

            dialog(
                route = Route.TransferSuccess.route,
                arguments = listOf(
                    navArgument("recipientPhone") { type = NavType.StringType },
                    navArgument("amount") { type = NavType.StringType },
                    navArgument("feeMinor") { type = NavType.LongType },
                    navArgument("totalDebitMinor") { type = NavType.LongType }
                ),
                dialogProperties = transferDialogProperties
            ) { backStackEntry ->
                FullScreenDialogSystemBars()
                val args = requireNotNull(backStackEntry.arguments)
                val recipientPhone = requireNotNull(args.getString("recipientPhone"))
                val amount = requireNotNull(args.getString("amount")).toDouble()
                TransferSuccessDialog(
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
                    },
                    modifier = Modifier.semantics { paneTitle = "Transfer successful" }
                )
            }

            dialog(
                route = Route.Calendar.route,
                dialogProperties = fullScreenDialogProperties("Calendar")
            ) {
                FullScreenDialogSystemBars()
                CalendarDialog(onBackClick = { navController.popBackStack() })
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
