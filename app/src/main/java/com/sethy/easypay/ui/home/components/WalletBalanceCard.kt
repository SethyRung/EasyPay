package com.sethy.easypay.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.ChartNoAxesColumnIncreasing
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.OnPrimarySoft
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.WalletAmountCard
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun WalletBalanceCard(
    balance: Double?,
    balanceVisible: Boolean,
    balanceRefreshFailed: Boolean,
    isLoading: Boolean,
    onToggleBalance: () -> Unit,
    onTopUpClick: () -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale.US).apply { minimumFractionDigits = 0 }
    }
    val amountBackground = OnPrimary.copy(alpha = 0.14f)

    WalletAmountCard(
        modifier = modifier,
        contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (balance == null) {
                Text(
                    text = if (isLoading) "Loading balance…" else "Balance unavailable",
                    style = EasyPayTypography.bodyMD,
                    color = OnPrimary
                )
            } else if (balanceVisible) {
                Text(
                    text = currency.format(balance),
                    style = EasyPayTypography.homeDisplay,
                    color = OnPrimary,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 34.sp),
                    modifier = Modifier.weight(1f, fill = false)
                )
            } else {
                Text(
                    text = "•••••",
                    color = OnPrimary,
                    style = EasyPayTypography.homeDisplay.copy(fontSize = 24.sp, lineHeight = 26.sp),
                    maxLines = 1,
                    modifier = Modifier
                        .background(amountBackground, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .clearAndSetSemantics { contentDescription = "Balance hidden" }
                )
            }
            if (balance != null) {
                IconButton(onClick = onToggleBalance) {
                    Icon(
                        imageVector = if (balanceVisible) Lucide.EyeOff else Lucide.Eye,
                        contentDescription = if (balanceVisible) "Hide balance" else "Show balance",
                        tint = OnPrimary,
                        modifier = Modifier.size(32.dp)
                            .background(amountBackground, RoundedCornerShape(8.dp))
                            .padding(6.dp)
                    )
                }
            }
        }
        if (balance != null && balanceRefreshFailed) {
            Text("Couldn't refresh balance", style = EasyPayTypography.bodySM, color = OnPrimary)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "Default",
                style = EasyPayTypography.bodySM.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = Ink,
                modifier = Modifier.background(SurfaceCard, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            )
            Text("Savings", style = EasyPayTypography.bodyMD, color = OnPrimarySoft)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            WalletAction("Top up", Lucide.Plus, Modifier.weight(1f), onTopUpClick)
            WalletAction("Send", Lucide.ArrowUpRight, Modifier.weight(1f), onSendClick)
            WalletAction("Analytics", Lucide.ChartNoAxesColumnIncreasing, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WalletAction(label: String, icon: ImageVector, modifier: Modifier, onClick: (() -> Unit)? = null) {
    val interaction = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Row(
        modifier = modifier.heightIn(min = 48.dp).then(interaction),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = OnPrimary, modifier = Modifier.size(17.dp))
        Text(label, style = EasyPayTypography.button, fontSize = 15.sp, color = OnPrimary)
    }
}
