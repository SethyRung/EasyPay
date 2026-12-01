package com.sethy.easypay.ui.transactions

import android.text.format.DateFormat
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Receipt
import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.data.model.TransactionStatus
import com.sethy.easypay.data.model.TransactionType
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.Hairline
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.PrimarySoft
import com.sethy.easypay.design.Success
import com.sethy.easypay.design.Warning
import com.sethy.easypay.design.components.WalletSheetBackground
import com.sethy.easypay.design.components.WalletSheetHandle
import com.sethy.easypay.design.components.WalletSheetScrim
import com.sethy.easypay.design.components.WalletSheetShape
import com.sethy.easypay.ui.components.WalletEmptyState
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Date
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionDetailSheet(
    transactionId: String,
    onDismissRequest: () -> Unit,
    viewModel: TransactionDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    LaunchedEffect(viewModel, transactionId) {
        viewModel.load(transactionId)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.semantics { paneTitle = "Transaction details" },
        sheetState = sheetState,
        shape = WalletSheetShape,
        containerColor = WalletSheetBackground,
        contentColor = Ink,
        scrimColor = WalletSheetScrim,
        dragHandle = { WalletSheetHandle() },
        properties = ModalBottomSheetProperties(
            isAppearanceLightStatusBars = false,
            isAppearanceLightNavigationBars = true
        )
    ) {
        val receipt = state
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EasyPaySpacing.md)
                .padding(top = EasyPaySpacing.sm, bottom = EasyPaySpacing.xl),
            verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.lg)
        ) {
            when {
                receipt.transactionId != transactionId || receipt.isLoading -> Box(
                    Modifier.fillMaxWidth().heightIn(min = 220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Primary)
                }
                receipt.transaction != null -> TransactionReceipt(receipt.transaction)
                else -> WalletEmptyState(
                    Lucide.Receipt,
                    "Transaction unavailable",
                    receipt.errorMessage
                )
            }
        }
    }
}

@Composable
private fun TransactionReceipt(transaction: Transaction) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val numberFormat = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }
    val feeFormat = remember(locale) {
        NumberFormat.getCurrencyInstance(locale).apply {
            currency = Currency.getInstance("USD")
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }
    val date = Date(transaction.timestamp)
    val dateTime = "${DateFormat.getMediumDateFormat(context).format(date)}, ${DateFormat.getTimeFormat(context).format(date)}"
    val name = transaction.recipientName.trim()
    val outgoing = transaction.type == TransactionType.SENT
    val counterparty = when {
        name.isEmpty() && outgoing -> "Money sent"
        name.isEmpty() -> "Money received"
        outgoing -> "Sent to $name"
        else -> "Received from $name"
    }
    val sign = if (outgoing) "−" else "+"
    val amount = numberFormat.format(abs(transaction.amount))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ReceiptAvatar(name, transaction.avatarUrl)
        Column(verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xxs)) {
            Text(
                text = buildAnnotatedString {
                    append("$sign$amount ")
                    withStyle(SpanStyle(color = Primary, fontSize = EasyPayTypography.titleSM.fontSize)) {
                        append("USD")
                    }
                },
                style = EasyPayTypography.displaySM,
                color = Ink
            )
            Text(counterparty, style = EasyPayTypography.bodySM, color = Ink)
        }
    }

    Box(
        Modifier.fillMaxWidth().height(1.dp).drawBehind {
            drawLine(
                color = Hairline,
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = size.height,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            )
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xxs)) {
        ReceiptRow("Status") { ReceiptStatus(transaction.status) }
        ReceiptRow("Date & time") { ReceiptValue(dateTime) }
        ReceiptRow("Fee") { ReceiptValue(feeFormat.format(BigDecimal.valueOf(transaction.feeMinor, 2))) }
        ReceiptRow("Reference") { ReceiptValue(transaction.id) }
    }
}

@Composable
private fun ReceiptAvatar(name: String, avatarUrl: String?) {
    val initials = name.split(Regex("\\s+"))
        .mapNotNull { word -> word.firstOrNull()?.takeIf(Char::isLetter)?.uppercaseChar() }
        .take(2)
        .joinToString("")
    Box(
        modifier = Modifier.size(48.dp).clip(CircleShape).background(PrimarySoft)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Text(initials.ifEmpty { "?" }, style = EasyPayTypography.titleMD, color = Primary)
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = EasyPayTypography.bodySM, color = Muted, modifier = Modifier.weight(1f))
        Box(Modifier.weight(2f), contentAlignment = Alignment.CenterEnd) {
            value()
        }
    }
}

@Composable
private fun ReceiptValue(value: String) {
    Text(
        value,
        style = EasyPayTypography.bodySM,
        fontWeight = FontWeight.SemiBold,
        color = Ink,
        textAlign = TextAlign.End
    )
}

@Composable
private fun ReceiptStatus(status: TransactionStatus) {
    val (label, tint) = when (status) {
        TransactionStatus.COMPLETED -> "Completed" to Success
        TransactionStatus.PENDING -> "Pending" to Warning
        TransactionStatus.FAILED -> "Failed" to Error
    }
    Row(
        modifier = Modifier.background(tint.copy(alpha = 0.10f), CircleShape)
            .padding(horizontal = EasyPaySpacing.sm, vertical = EasyPaySpacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).background(tint, CircleShape))
        Text(label, style = EasyPayTypography.button, color = tint)
    }
}
