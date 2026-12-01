package com.sethy.easypay.ui.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Receipt
import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.design.Body
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.HairlineSoft
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.OnPrimarySoft
import com.sethy.easypay.design.components.AmountDisplay
import com.sethy.easypay.design.components.ButtonPrimary
import com.sethy.easypay.design.components.ButtonTextLink
import com.sethy.easypay.design.components.WalletAmountCard
import com.sethy.easypay.ui.components.WalletEmptyState
import com.sethy.easypay.ui.components.WalletPanel
import com.sethy.easypay.ui.components.WalletScreen
import com.sethy.easypay.ui.components.WalletSectionTitle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionDetailScreen(
    viewModel: TransactionDetailViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentState = state

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                TransactionDetailEffect.NavigateBack -> onBackClick()
                is TransactionDetailEffect.ShowError -> { /* Handled via state.errorMessage */ }
                TransactionDetailEffect.ShareReceipt -> { /* TODO */ }
            }
        }
    }

    WalletScreen(
        title = "Transaction",
        onBack = { viewModel.onEvent(TransactionDetailEvent.Back) },
        modifier = modifier,
        footer = if (currentState.transaction != null) {
            {
                ButtonPrimary(
                    text = "Share receipt",
                    onClick = { viewModel.onEvent(TransactionDetailEvent.ShareReceipt) },
                    modifier = Modifier.fillMaxWidth()
                )
                ButtonTextLink(
                    text = "Report issue",
                    onClick = { viewModel.onEvent(TransactionDetailEvent.ReportIssue) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else null
    ) {
        when {
            currentState.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            currentState.transaction != null -> TransactionDetailContent(currentState.transaction)
            else -> WalletEmptyState(Lucide.Receipt, currentState.errorMessage ?: "Transaction not found")
        }
    }
}

@Composable
private fun TransactionDetailContent(transaction: Transaction) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()) }
    val dateStr = dateFormat.format(Date(transaction.timestamp))

    WalletAmountCard {
        Text(
            transaction.type.name.lowercase().replaceFirstChar { it.titlecase() },
            style = EasyPayTypography.caption,
            color = OnPrimarySoft
        )
        AmountDisplay(
            amount = String.format("%.2f", transaction.amount),
            textStyle = EasyPayTypography.pixelDisplay,
            color = OnPrimary
        )
        Text(dateStr, style = EasyPayTypography.caption, color = OnPrimarySoft)
    }

    WalletPanel {
        WalletSectionTitle("Receipt details")
        InfoRow("Recipient", transaction.recipientName)
        HorizontalDivider(color = HairlineSoft)
        InfoRow("Status", transaction.status.name.lowercase().replaceFirstChar { it.titlecase() })
        HorizontalDivider(color = HairlineSoft)
        InfoRow("Fee", "$0.00")
        HorizontalDivider(color = HairlineSoft)
        InfoRow("Reference", transaction.id)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
    ) {
        Text(label, style = EasyPayTypography.bodySM, color = Body)
        Text(
            text = value,
            style = EasyPayTypography.bodySM,
            color = Ink,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End
        )
    }
}

@Preview
@Composable
private fun TransactionDetailScreenPreview() {
    EasyPayTheme {
        TransactionDetailScreen(onBackClick = {})
    }
}
