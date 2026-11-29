package com.sethy.easypay.ui.onboarding

data class OnboardingUiState(
    val currentStep: Int = 0,
    val totalSteps: Int = 3
) {
    val isLastStep: Boolean get() = currentStep == totalSteps - 1
}

sealed interface OnboardingEvent {
    data object Next : OnboardingEvent
    data object Skip : OnboardingEvent
}

sealed interface OnboardingEffect {
    data object NavigateToLogin : OnboardingEffect
}
