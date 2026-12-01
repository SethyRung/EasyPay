package com.sethy.easypay.ui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.Lucide
import com.sethy.easypay.ui.components.WalletEmptyState
import com.sethy.easypay.ui.components.WalletScreen

@Composable
fun CalendarScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WalletScreen(title = "Calendar", onBack = onBackClick, modifier = modifier) {
        WalletEmptyState(
            icon = Lucide.CalendarDays,
            title = "Transaction calendar",
            detail = "Transaction history will be available here in a future update."
        )
    }
}
