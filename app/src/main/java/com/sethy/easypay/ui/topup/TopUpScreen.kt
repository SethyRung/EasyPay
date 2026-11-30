package com.sethy.easypay.ui.topup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wallet
import com.sethy.easypay.data.source.TopUp
import com.sethy.easypay.design.EasyPayDimens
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
import com.sethy.easypay.design.components.PulsingCheckIcon
import com.sethy.easypay.design.components.WalletAmountCard
import com.sethy.easypay.ui.components.WalletScreen
import java.math.BigDecimal
import java.util.Locale

@Composable
fun TopUpScreen(
    viewModel: TopUpViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TopUpContent(state, viewModel.presetAmounts, viewModel::onEvent, onBackClick, onDone, modifier)
}

@Composable
private fun TopUpContent(
    state: TopUpUiState,
    presetAmounts: List<Int>,
    onEvent: (TopUpEvent) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val amount = state.amountMajor
    val completed = state.completedTopUp

    BackHandler(enabled = state.isLoading) {}
    WalletScreen(
        title = if (completed == null) "Top up" else null,
        onBack = onBack,
        backEnabled = !state.isLoading,
        modifier = modifier,
        containerColor = SurfaceCard,
        titleStyle = EasyPayTypography.homeDisplay.copy(fontSize = 25.sp),
        footer = {
            state.errorMessage?.let {
                Text(
                    it,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = EasyPayTypography.bodySM,
                    color = Error
                )
            }
            ButtonPrimary(
                text = when {
                    completed != null -> "Back to Home"
                    state.isLoading -> "Adding to wallet…"
                    amount != null -> "Add ${formatUsd(amount)}"
                    else -> "Add to wallet"
                },
                onClick = {
                    if (completed != null) {
                        onDone()
                    } else {
                        focusManager.clearFocus()
                        onEvent(TopUpEvent.Confirm)
                    }
                },
                enabled = completed != null || (!state.isLoading && amount != null),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            )
        }
    ) {
        if (completed != null) {
            TopUpReceipt(completed)
        } else {
            BalanceCard(state.balance, state.isBalanceLoading)
            Text(
                "Demo only. No payment is collected. Real top-ups require a verified payment.",
                style = EasyPayTypography.bodySM,
                color = Muted
            )

            val amountStyle = EasyPayTypography.homeDisplay.copy(fontSize = 30.sp)
            OutlinedTextField(
                value = state.amountInput,
                onValueChange = { onEvent(TopUpEvent.AmountChanged(it)) },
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
                enabled = !state.isLoading,
                isError = state.amountError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(EasyPayRadius.lg),
                textStyle = amountStyle,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Primary, unfocusedBorderColor = Primary)
            )

            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.xs)
            ) {
                presetAmounts.forEach { preset ->
                    AmountTile(
                        amount = preset,
                        selected = amount == preset.toDouble(),
                        enabled = !state.isLoading,
                        onClick = {
                            focusManager.clearFocus()
                            onEvent(TopUpEvent.AmountChanged("$preset.00"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            val balance = state.balance
            if (amount != null && balance != null) {
                BalanceRow("Balance after top up", formatUsd(balance + amount))
            }
        }
    }
}

@Composable
private fun BalanceCard(balance: Double?, loading: Boolean) {
    WalletAmountCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Lucide.Wallet, contentDescription = null, modifier = Modifier.size(26.dp))
            VerticalDivider(Modifier.height(36.dp), color = OnPrimarySoft)
            Text("Current balance", modifier = Modifier.weight(1f), style = EasyPayTypography.bodyMD)
            Text(
                balance?.let(::formatUsd) ?: if (loading) "Loading…" else "Unavailable",
                modifier = Modifier.weight(1.25f),
                style = if (balance != null) EasyPayTypography.homeDisplay else EasyPayTypography.bodySM,
                color = OnPrimary,
                textAlign = TextAlign.End,
                maxLines = 1,
                autoSize = if (balance != null) TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 26.sp) else null
            )
        }
    }
}

@Composable
private fun TopUpReceipt(topUp: TopUp) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = EasyPaySpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.md)
    ) {
        PulsingCheckIcon(size = 72.dp, iconSize = 36.dp)
        Text(
            "Demo top up complete",
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = EasyPayTypography.homeDisplay.copy(fontSize = 26.sp),
            color = Ink,
            textAlign = TextAlign.Center
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(EasyPayRadius.lg),
            color = SurfaceCard,
            border = BorderStroke(1.dp, Hairline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(EasyPaySpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
            ) {
                Text("Amount added", style = EasyPayTypography.bodyMD, color = Ink)
                Text(
                    "+${formatUsdMinor(topUp.amountMinor)}",
                    style = EasyPayTypography.homeDisplay,
                    color = Primary,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 42.sp)
                )
                HorizontalDivider(color = Hairline)
                BalanceRow("New wallet balance", formatUsdMinor(topUp.balanceAfterMinor))
            }
        }
    }
}

@Composable
private fun BalanceRow(label: String, amount: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = EasyPayTypography.bodyMD, color = Ink)
        Text(amount, style = EasyPayTypography.button, color = Ink, textAlign = TextAlign.End)
    }
}

@Composable
private fun AmountTile(
    amount: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(EasyPayRadius.md)
    Box(
        modifier = modifier
            .heightIn(min = EasyPayDimens.touchTarget)
            .clip(shape)
            .background(if (selected) PrimarySoft else SurfaceCard)
            .border(1.dp, if (selected) Primary else Hairline, shape)
            .selectable(selected = selected, enabled = enabled, onClick = onClick, role = Role.RadioButton),
        contentAlignment = Alignment.Center
    ) {
        Text("\$$amount", style = EasyPayTypography.button, color = if (selected) Primary else Ink)
    }
}

private fun formatUsd(amount: Double): String = String.format(Locale.US, "$%,.2f", amount)

private fun formatUsdMinor(amount: Long): String = String.format(Locale.US, "$%,.2f", BigDecimal.valueOf(amount, 2))

@Preview
@Composable
private fun TopUpScreenPreview() {
    EasyPayTheme {
        TopUpContent(TopUpUiState(balance = 240.0, amountInput = "25.00"), listOf(10, 25, 50, 100), {}, {}, {})
    }
}

@Preview
@Composable
private fun TopUpValidationPreview() {
    EasyPayTheme {
        TopUpContent(TopUpUiState(balance = 240.0, amountInput = "0.00"), listOf(10, 25, 50, 100), {}, {}, {})
    }
}

@Preview
@Composable
private fun TopUpSuccessPreview() {
    EasyPayTheme {
        TopUpContent(
            TopUpUiState(completedTopUp = TopUp("preview", "wallet", 26500, 2500)),
            emptyList(),
            {},
            {},
            {}
        )
    }
}
