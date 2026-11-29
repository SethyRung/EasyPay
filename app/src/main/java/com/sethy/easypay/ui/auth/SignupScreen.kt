package com.sethy.easypay.ui.auth

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.User
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.components.ButtonPrimary
import com.sethy.easypay.design.components.EasyPaySnackbarHost
import com.sethy.easypay.design.components.TextInput
import com.sethy.easypay.ui.components.AccountEntryScreen
import com.sethy.easypay.ui.components.AccountSwitchLink

@Composable
fun SignupScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onSignupSuccess: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.signupState.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.signupEffect.collect { effect ->
            when (effect) {
                SignupEffect.NavigateToHome -> onSignupSuccess()
                is SignupEffect.ShowError -> { /* Handled via state.errorMessage */ }
            }
        }
    }

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(message)
        if (result == SnackbarResult.Dismissed) {
            viewModel.onSignupEvent(SignupEvent.DismissError)
        }
    }

    AccountEntryScreen(
        title = "Create account",
        subtitle = "Set up your EasyPay wallet.",
        modifier = modifier,
        snackbarHost = { EasyPaySnackbarHost(hostState = snackbarHostState) },
        footer = {
            AccountSwitchLink(
                prompt = "Already have an account?",
                action = "Sign in",
                onClick = onLoginClick
            )
        }
    ) {
        TextInput(
            value = state.name,
            onValueChange = { viewModel.onSignupEvent(SignupEvent.NameChanged(it)) },
            label = "Full name",
            leadingIcon = { Icon(Lucide.User, contentDescription = null) },
            isError = state.nameError != null,
            errorMessage = state.nameError,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        TextInput(
            value = state.email,
            onValueChange = { viewModel.onSignupEvent(SignupEvent.EmailChanged(it)) },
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
            value = state.phone,
            onValueChange = { viewModel.onSignupEvent(SignupEvent.PhoneChanged(it)) },
            label = "Phone number",
            leadingIcon = { Icon(Lucide.Phone, contentDescription = null) },
            isError = state.phoneError != null,
            errorMessage = state.phoneError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )
        )

        TextInput(
            value = state.password,
            onValueChange = { viewModel.onSignupEvent(SignupEvent.PasswordChanged(it)) },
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
                imeAction = ImeAction.Next
            )
        )

        PasswordStrengthBar(
            strength = state.passwordStrength.takeIf { state.password.isNotEmpty() },
            requirements = state.passwordRequirements,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )

        TextInput(
            value = state.confirmPassword,
            onValueChange = { viewModel.onSignupEvent(SignupEvent.ConfirmPasswordChanged(it)) },
            label = "Confirm password",
            leadingIcon = { Icon(Lucide.LockKeyhole, contentDescription = null) },
            isError = state.confirmPasswordError != null,
            errorMessage = state.confirmPasswordError,
            visualTransformation = if (confirmPasswordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                    Icon(
                        imageVector = if (confirmPasswordVisible) Lucide.EyeOff else Lucide.Eye,
                        contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password"
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = state.termsAccepted,
                onCheckedChange = {
                    viewModel.onSignupEvent(SignupEvent.TermsAcceptedChanged(it))
                }
            )
            Text(
                text = "I agree to the Terms and Privacy Policy",
                style = EasyPayTypography.bodySM,
                color = Muted
            )
        }

        ButtonPrimary(
            text = if (state.isLoading) "Creating account…" else "Create account",
            onClick = { viewModel.onSignupEvent(SignupEvent.Submit) },
            enabled = !state.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        )

    }
}

@Preview
@Composable
private fun SignupScreenPreview() {
    EasyPayTheme {
        SignupScreen(
            onSignupSuccess = {},
            onLoginClick = {}
        )
    }
}
