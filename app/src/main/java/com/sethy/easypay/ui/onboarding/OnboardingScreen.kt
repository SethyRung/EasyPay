package com.sethy.easypay.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.CirclePlus
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Gamepad2
import com.composables.icons.lucide.List
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wallet
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.components.ButtonPrimary
import com.sethy.easypay.design.components.ButtonTextLink
import com.sethy.easypay.ui.components.AccountEntryScreen
import com.sethy.easypay.ui.components.AccountSwitchLink

private val OnboardingPages = listOf(
    OnboardingPage(
        title = "Welcome to\nEasyPay",
        body = "Pay anyone, anywhere — straight from your phone.",
        shortcuts = listOf(
            "Send" to Lucide.ArrowUpRight,
            "Top up" to Lucide.CirclePlus,
            "Transfers" to Lucide.ArrowLeftRight
        )
    ),
    OnboardingPage(
        title = "All your money\nin one place",
        body = "Manage your wallet right from Home.",
        shortcuts = listOf(
            "Balance" to Lucide.Wallet,
            "Top up" to Lucide.CirclePlus,
            "Activity" to Lucide.List
        )
    ),
    OnboardingPage(
        title = "Shop the\nGlitch Store",
        body = "Browse games in EasyPay and approve purchases with your wallet.",
        shortcuts = listOf(
            "Games" to Lucide.Gamepad2,
            "Checkout" to Lucide.ClipboardList,
            "Pay" to Lucide.CreditCard
        )
    )
)

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel(),
    onNavigateToLogin: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                OnboardingEffect.NavigateToLogin -> onNavigateToLogin()
            }
        }
    }

    OnboardingContent(
        currentStep = state.currentStep,
        onNext = { viewModel.onEvent(OnboardingEvent.Next) },
        onSkip = { viewModel.onEvent(OnboardingEvent.Skip) },
        onSignIn = onSignInClick,
        modifier = modifier
    )
}

@Composable
private fun OnboardingContent(
    currentStep: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = key(currentStep) { rememberScrollState() }
    AccountEntryScreen(
        title = OnboardingPages[currentStep].title,
        modifier = modifier,
        pinFooter = true,
        scrollState = scrollState,
        headerControls = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PageIndicator(currentStep, OnboardingPages.size)
                ButtonTextLink(text = "Skip", onClick = onSkip, contentColor = OnPrimary)
            }
        },
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ButtonPrimary(
                    text = if (currentStep == OnboardingPages.lastIndex) "Get started" else "Next",
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                )
                AccountSwitchLink(
                    prompt = "Already have an account?",
                    action = "Sign in",
                    onClick = onSignIn
                )
            }
        }
    ) {
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(300)) { width -> direction * width / 4 } + fadeIn(tween(300)))
                    .togetherWith(
                        slideOutHorizontally(tween(300)) { width -> -direction * width / 4 } + fadeOut(tween(300))
                    )
            },
            label = "onboardingPage",
            modifier = Modifier.fillMaxWidth()
        ) { step ->
            OnboardingPageContent(page = OnboardingPages[step])
        }
    }
}

@Composable
private fun PageIndicator(currentStep: Int, totalSteps: Int) {
    Row(
        modifier = Modifier.semantics { contentDescription = "Page ${currentStep + 1} of $totalSteps" },
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        repeat(totalSteps) { index ->
            val opacity = when {
                index == currentStep -> 1f
                index < currentStep -> 0.68f
                else -> 0.38f
            }
            Box(
                Modifier.width(if (index == currentStep) 28.dp else 18.dp)
                    .height(3.dp)
                    .background(OnPrimary.copy(alpha = opacity), CircleShape)
            )
        }
    }
}

@Preview
@Composable
private fun OnboardingScreenPreview() {
    EasyPayTheme {
        OnboardingContent(currentStep = 1, onNext = {}, onSkip = {}, onSignIn = {})
    }
}
