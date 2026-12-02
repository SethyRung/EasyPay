package com.sethy.easypay.ui.send

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Hairline
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.OverlayBackground
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.ButtonPrimary
import com.sethy.easypay.design.components.ButtonSecondary
import com.sethy.easypay.design.components.PulsingCheckIcon

@Composable
fun TransferSuccessDialog(
    recipientPhone: String,
    amount: Double,
    feeMinor: Long,
    totalDebitMinor: Long,
    onDone: () -> Unit,
    onTransferMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(modifier = modifier, containerColor = OverlayBackground) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.weight(1f).widthIn(max = 520.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = EasyPaySpacing.md)
                    .padding(top = EasyPaySpacing.xl, bottom = EasyPaySpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.md)
            ) {
                PulsingCheckIcon(size = 72.dp, iconSize = 36.dp)
                Text(
                    "Transfer successful",
                    modifier = Modifier.fillMaxWidth().semantics { heading() },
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
                        Text("Amount sent", style = EasyPayTypography.bodyMD, color = Ink)
                        Text(
                            formatTransferUsd(amount),
                            style = EasyPayTypography.homeDisplay,
                            color = Primary,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 42.sp)
                        )
                        HorizontalDivider(color = Hairline)
                        TransferRecipient(recipientPhone)
                        HorizontalDivider(color = Hairline)
                        TransferFeeSummary(feeMinor, totalDebitMinor)
                    }
                }
            }
            Column(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(EasyPaySpacing.md),
                verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xs)
            ) {
                ButtonPrimary(text = "Done", onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp))
                ButtonSecondary(
                    text = "Transfer more",
                    onClick = onTransferMore,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    borderColor = Primary
                )
            }
        }
    }
}

@Preview
@Composable
private fun TransferSuccessDialogPreview() {
    EasyPayTheme {
        TransferSuccessDialog(
            recipientPhone = "+12025550104",
            amount = 25.0,
            feeMinor = 200,
            totalDebitMinor = 2700,
            onDone = {},
            onTransferMore = {}
        )
    }
}
