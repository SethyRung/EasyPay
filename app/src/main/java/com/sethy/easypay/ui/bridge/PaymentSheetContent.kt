package com.sethy.easypay.ui.bridge

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Gamepad2
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Wallet
import com.sethy.easypay.bridge.PaymentSheetState
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.HairlineSoft
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.OnPrimarySoft
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.Success
import com.sethy.easypay.design.components.ButtonPrimary
import com.sethy.easypay.design.components.WalletAmountCard
import com.sethy.easypay.ui.components.WalletIcon
import com.sethy.easypay.ui.components.WalletPanel
import com.sethy.easypay.ui.components.WalletSectionTitle

@Composable
fun PaymentSheetContent(
    state: PaymentSheetState,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onTopUp: (Double) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val request = when (state) {
        is PaymentSheetState.Confirming -> state.request
        is PaymentSheetState.Processing -> state.request
        is PaymentSheetState.Success -> state.request
        is PaymentSheetState.InsufficientFunds -> state.request
        is PaymentSheetState.ToppingUp -> state.request
        is PaymentSheetState.Pending -> state.request
        is PaymentSheetState.Error -> state.request
        PaymentSheetState.Hidden -> return
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = EasyPaySpacing.md)
            .padding(top = EasyPaySpacing.md, bottom = EasyPaySpacing.lg),
        verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
    ) {
        WalletSectionTitle("Store checkout")
        WalletPanel {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
            ) {
                WalletIcon(Lucide.Gamepad2)
                Text(
                    request.items.firstOrNull()?.name?.ifBlank { null } ?: request.note,
                    style = EasyPayTypography.titleMD,
                    color = Ink
                )
            }
            HorizontalDivider(color = HairlineSoft)
            InfoRow("Merchant", request.billerCode.replaceFirstChar { it.uppercase() })
            InfoRow("Order reference", request.externalReference)
        }
        WalletAmountCard {
            Text("Total to pay", style = EasyPayTypography.caption, color = OnPrimarySoft)
            Text(
                formatMoney(request.amountMajor, request.currency),
                style = EasyPayTypography.pixelDisplay,
                color = OnPrimary
            )
        }

        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = {
                val enter = if (targetState is PaymentSheetState.Success) {
                    scaleIn(spring(dampingRatio = 0.68f, stiffness = 380f), initialScale = 0.86f)
                } else {
                    slideInVertically(tween(260)) { it / 5 }
                }
                (enter + fadeIn(tween(240))) togetherWith fadeOut(tween(120))
            },
            label = "Checkout status",
        ) { current ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
            ) {
                when (current) {
                    is PaymentSheetState.Confirming -> {
                        current.balance?.let { InfoRow("Wallet balance", formatMoney(it, "USD")) }
                        CheckoutButton("Confirm payment", onConfirm)
                        CheckoutLink("Cancel", onCancel)
                    }
                    is PaymentSheetState.Processing -> CheckoutProgress("Confirming payment")
                    is PaymentSheetState.ToppingUp -> CheckoutProgress("Adding to your wallet")
                    is PaymentSheetState.Success -> {
                        StatusCallout(Lucide.Check, "Payment confirmed", "Your receipt is ready in the Store.", Success)
                        CheckoutLink("View receipt", onDismiss)
                    }
                    is PaymentSheetState.InsufficientFunds -> {
                        StatusCallout(Lucide.Wallet, "Insufficient funds", "Top up, then review this order again.", Ink)
                        val balance = current.balance
                        balance?.let { InfoRow("Wallet balance", formatMoney(it, "USD")) }
                        val topUpAmount = if (balance == null) 25.0 else {
                            kotlin.math.ceil((current.request.amountMajor - balance) / 5).coerceAtLeast(1.0) * 5
                        }
                        if (current.topUpError != null) {
                            Text(current.topUpError, style = EasyPayTypography.bodySM, color = Error)
                        } else {
                            CheckoutButton("Add ${formatMoney(topUpAmount, "USD")}", { onTopUp(topUpAmount) })
                        }
                        CheckoutLink("Cancel", onCancel)
                    }
                    is PaymentSheetState.Pending -> {
                        StatusCallout(
                            Lucide.Wallet,
                            "Payment status pending",
                            "Check this order in the Store before trying another payment.",
                            Ink
                        )
                        CheckoutLink("Return to Store", onDismiss)
                    }
                    is PaymentSheetState.Error -> {
                        StatusCallout(Lucide.TriangleAlert, "Payment failed", current.message, Error)
                        CheckoutLink("Return to Store", onDismiss)
                    }
                    PaymentSheetState.Hidden -> Unit
                }
            }
        }
    }
}

@Composable
private fun CheckoutButton(label: String, onClick: () -> Unit) {
    ButtonPrimary(
        text = label,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp)
    )
}

@Composable
private fun CheckoutLink(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(label, style = EasyPayTypography.button, color = Ink)
    }
}

@Composable
private fun CheckoutProgress(label: String) {
    Row(
        modifier = Modifier.padding(EasyPaySpacing.md),
        horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Primary, strokeWidth = 2.dp)
        Text(label, style = EasyPayTypography.bodyMD, color = Ink)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = EasyPayTypography.bodySM,
            color = Muted
        )
        Text(
            text = value,
            style = EasyPayTypography.bodyMD.copy(fontWeight = FontWeight.Medium),
            color = Ink,
            modifier = Modifier.weight(1f).padding(start = EasyPaySpacing.sm),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

@Composable
private fun StatusCallout(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    tint: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(EasyPayRadius.md),
        color = tint.copy(alpha = 0.12f),
        contentColor = Ink
    ) {
        Row(
            modifier = Modifier.padding(EasyPaySpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = EasyPayTypography.titleSM.copy(fontWeight = FontWeight.SemiBold),
                    color = Ink
                )
                Text(
                    text = body,
                    style = EasyPayTypography.bodySM,
                    color = Ink
                )
            }
        }
    }
}

private fun formatMoney(amount: Double, currency: String): String =
    if (currency.equals("USD", ignoreCase = true)) "$%,.2f".format(amount) else "%.2f %s".format(amount, currency)
