package com.sethy.easypay.ui.send

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.User
import com.composables.icons.lucide.Wallet
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.Hairline
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.OnPrimarySoft
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.PrimarySoft
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.ButtonPrimary
import com.sethy.easypay.design.components.TextInput
import com.sethy.easypay.design.components.WalletAmountCard
import com.sethy.easypay.ui.components.WalletScreen
import java.util.Locale

@Composable
fun SendMoneyScreen(
    onNavigateToTransferSuccess: (TransferCompleted) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SendMoneyViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigateToSuccess by rememberUpdatedState(onNavigateToTransferSuccess)

    BackHandler(enabled = state.isLoading) {}

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { transfer ->
            navigateToSuccess(transfer)
        }
    }

    SendMoneyContent(state, viewModel::onEvent, onBackClick, modifier)
}

@Composable
private fun SendMoneyContent(
    state: SendMoneyUiState,
    onEvent: (SendMoneyEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var choosingRecipient by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    if (choosingRecipient) {
        RecipientPicker(
            currentPhone = state.recipientPhone,
            onDismiss = { choosingRecipient = false },
            onSelect = { phone ->
                onEvent(SendMoneyEvent.RecipientSelected(phone))
                choosingRecipient = false
            },
            modifier = modifier
        )
        return
    }

    WalletScreen(
        title = "Send money",
        onBack = onBackClick,
        modifier = modifier,
        containerColor = SurfaceCard,
        titleStyle = EasyPayTypography.homeDisplay.copy(fontSize = 25.sp),
        backEnabled = !state.isLoading,
        footer = {
            state.errorMessage?.let {
                Text(it, style = EasyPayTypography.bodySM, color = Error)
            }
            if (state.feeMinor == null && !state.isFeeLoading) {
                TextButton(onClick = { onEvent(SendMoneyEvent.RefreshFee) }) { Text("Reload transfer details") }
            }
            ButtonPrimary(
                text = when {
                    state.isLoading -> "Sending…"
                    state.isAwaitingRetry -> "Retry transfer"
                    else -> "Send"
                },
                onClick = {
                    focusManager.clearFocus()
                    onEvent(SendMoneyEvent.Send)
                },
                enabled = state.canSend,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            )
        }
    ) {
        SourceBalance(state.balance, state.isBalanceLoading)

        Surface(
            onClick = { choosingRecipient = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading && !state.isAwaitingRetry,
            shape = RoundedCornerShape(EasyPayRadius.lg),
            color = SurfaceCard,
            contentColor = Ink,
            border = BorderStroke(1.dp, Hairline)
        ) {
            TransferRecipient(state.recipientPhone, showChevron = true, modifier = Modifier.padding(EasyPaySpacing.sm))
        }

        val amountStyle = EasyPayTypography.homeDisplay.copy(fontSize = 30.sp)
        OutlinedTextField(
            value = state.amount,
            onValueChange = { onEvent(SendMoneyEvent.AmountChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Amount", style = EasyPayTypography.bodySM) },
            placeholder = { Text("0.00", style = amountStyle) },
            prefix = { Text("\$", style = amountStyle) },
            suffix = { Text("USD", style = EasyPayTypography.button) },
            supportingText = state.amountError?.let { error ->
                {
                    Text(error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            },
            enabled = !state.isLoading && !state.isAwaitingRetry,
            isError = state.amountError != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            shape = RoundedCornerShape(EasyPayRadius.lg),
            textStyle = amountStyle,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Primary, unfocusedBorderColor = Primary)
        )

        val total = state.amountMinor.takeIf { it > 0 }?.let { it + (state.feeMinor ?: 0) }
        TransferFeeSummary(state.feeMinor, total, state.isFeeLoading)
    }
}

@Composable
private fun SourceBalance(balance: Double?, isLoading: Boolean) {
    WalletAmountCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
        ) {
            Icon(Lucide.Wallet, contentDescription = null, modifier = Modifier.size(26.dp))
            VerticalDivider(Modifier.height(36.dp), color = OnPrimarySoft)
            Column(Modifier.weight(1f)) {
                Text("From", style = EasyPayTypography.caption, color = OnPrimarySoft)
                Text("Savings", style = EasyPayTypography.titleSM, color = OnPrimary)
            }
            if (balance != null) {
                Text(
                    formatTransferUsd(balance),
                    modifier = Modifier.weight(1.25f),
                    style = EasyPayTypography.homeDisplay,
                    color = OnPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 26.sp)
                )
            } else {
                Text(
                    if (isLoading) "Loading balance…" else "Balance unavailable",
                    modifier = Modifier.weight(1.25f),
                    style = EasyPayTypography.bodySM,
                    color = OnPrimary,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
internal fun TransferRecipient(
    phone: String?,
    modifier: Modifier = Modifier,
    showChevron: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(PrimarySoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Lucide.User, contentDescription = null, tint = Primary, modifier = Modifier.size(24.dp))
        }
        VerticalDivider(Modifier.height(38.dp), color = Hairline)
        Column(Modifier.weight(1f)) {
            Text("To", style = EasyPayTypography.caption, color = Muted)
            Text(
                phone ?: "Choose recipient",
                style = EasyPayTypography.titleSM.copy(textDirection = TextDirection.Ltr),
                color = Ink
            )
        }
        if (showChevron) {
            Icon(Lucide.ChevronRight, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun RecipientPicker(
    currentPhone: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by rememberSaveable { mutableStateOf(currentPhone.orEmpty()) }
    val phone = transferPhoneNumber(input)
    val focusRequester = remember { FocusRequester() }

    BackHandler(onBack = onDismiss)

    WalletScreen(
        title = "Choose recipient",
        onBack = onDismiss,
        modifier = modifier,
        containerColor = SurfaceCard,
        titleStyle = EasyPayTypography.homeDisplay.copy(fontSize = 25.sp),
        footer = {
            ButtonPrimary(
                text = "Use this number",
                onClick = { phone?.let(onSelect) },
                enabled = phone != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            )
        }
    ) {
        TextInput(
            value = input,
            onValueChange = { input = it },
            label = "Phone number",
            placeholder = "+855",
            modifier = Modifier.focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { phone?.let(onSelect) })
        )
        Text(
            "Enter the phone number registered to the recipient’s EasyPay account.",
            style = EasyPayTypography.bodySM,
            color = Muted
        )
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
}

@Composable
internal fun TransferFeeSummary(feeMinor: Long?, totalMinor: Long?, isLoading: Boolean = false) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xxs)) {
        if (feeMinor == null) {
            Text(if (isLoading) "Loading transfer fee…" else "Transfer fee unavailable")
        } else {
            Text("Transfer fee: ${formatTransferUsd(feeMinor / 100.0)}", style = EasyPayTypography.bodySM)
            if (totalMinor != null) {
                Text("Total debit: ${formatTransferUsd(totalMinor / 100.0)}", style = EasyPayTypography.button)
            }
        }
    }
}

internal fun formatTransferUsd(amount: Double): String = String.format(Locale.US, "$%,.2f", amount)

@Preview
@Composable
private fun SendMoneyScreenPreview() {
    EasyPayTheme {
        SendMoneyContent(
            state = SendMoneyUiState(amount = "25.00", balance = 947.0, feeMinor = 200, isFeeLoading = false),
            onEvent = {},
            onBackClick = {}
        )
    }
}
