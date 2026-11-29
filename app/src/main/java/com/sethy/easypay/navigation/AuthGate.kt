package com.sethy.easypay.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sethy.easypay.BuildConfig

@Composable
fun AuthGate(viewModel: AppSessionViewModel = hiltViewModel()) {
    val isAuthenticated by viewModel.isAuthenticated.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.isOnboardingCompleted.collectAsStateWithLifecycle()
    val isOfflineReview by viewModel.isOfflineReview.collectAsStateWithLifecycle()
    val showLoading = isAuthenticated == null || onboardingCompleted == null
    val showOnboarding = !showLoading && onboardingCompleted == false

    if (showLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    key(isOfflineReview) {
        EasyPayNavGraph(
            startDestination = when {
                isOfflineReview -> Route.Home.route
                showOnboarding -> Route.Onboarding.route
                isAuthenticated == false -> Route.Login.route
                else -> Route.Home.route
            },
            onOpenOfflineReview = if (BuildConfig.DEBUG && !isOfflineReview) viewModel::openOfflineReview else null,
            onExitOfflineReview = if (isOfflineReview) viewModel::exitOfflineReview else null
        )
    }
}
