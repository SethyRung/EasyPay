package com.sethy.easypay.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.LockKeyhole
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mail
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.components.ButtonPrimary
import com.sethy.easypay.design.components.ButtonTextLink
import com.sethy.easypay.design.components.EasyPaySnackbarHost
import com.sethy.easypay.design.components.TextInput
import com.sethy.easypay.ui.components.AccountEntryScreen
import com.sethy.easypay.ui.components.AccountSwitchLink
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onLoginSuccess: () -> Unit,
    onSignupClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenOfflineReview: (suspend () -> Result<Unit>)? = null
) {
    val state by viewModel.loginState.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }
    var openingOfflineReview by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loginEffect.collect { effect ->
            when (effect) {
                LoginEffect.NavigateToHome -> onLoginSuccess()
                is LoginEffect.ShowError -> { /* Handled via state.errorMessage */ }
            }
        }
    }

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(message)
        if (result == SnackbarResult.Dismissed) {
            viewModel.onLoginEvent(LoginEvent.DismissError)
        }
    }

    AccountEntryScreen(
        title = "Sign in",
        subtitle = "Open your EasyPay wallet.",
        modifier = modifier,
        pinFooter = true,
        snackbarHost = { EasyPaySnackbarHost(hostState = snackbarHostState) },
        footer = {
            AccountSwitchLink(
                prompt = "New to EasyPay?",
                action = "Sign up",
                onClick = onSignupClick,
                enabled = !openingOfflineReview
            )
        }
    ) {
        TextInput(
            value = state.email,
            onValueChange = { viewModel.onLoginEvent(LoginEvent.EmailChanged(it)) },
            label = "Email",
            leadingIcon = { Icon(Lucide.Mail, contentDescription = null) },
            isError = state.emailError != null,
            errorMessage = state.emailError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            )
        )

        TextInput(
            value = state.password,
            onValueChange = { viewModel.onLoginEvent(LoginEvent.PasswordChanged(it)) },
            label = "Password",
            leadingIcon = { Icon(Lucide.LockKeyhole, contentDescription = null) },
            isError = state.passwordError != null,
            errorMessage = state.passwordError,
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Lucide.EyeOff else Lucide.Eye,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            )
        )

        ButtonPrimary(
            text = if (state.isLoading) "Signing in…" else "Sign in",
            onClick = { viewModel.onLoginEvent(LoginEvent.Submit) },
            enabled = !state.isLoading && !openingOfflineReview,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        )

        if (onOpenOfflineReview != null) {
            ButtonTextLink(
                text = "Use offline account",
                contentColor = Primary,
                enabled = !state.isLoading && !openingOfflineReview,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    openingOfflineReview = true
                    scope.launch {
                        try {
                            if (onOpenOfflineReview().isFailure) {
                                snackbarHostState.showSnackbar("Couldn’t open the offline wallet.")
                            }
                        } finally {
                            openingOfflineReview = false
                        }
                    }
                }
            )
        }

    }
}

@Preview
@Composable
private fun LoginScreenPreview() {
    EasyPayTheme {
        LoginScreen(
            onLoginSuccess = {},
            onSignupClick = {}
        )
    }
}
