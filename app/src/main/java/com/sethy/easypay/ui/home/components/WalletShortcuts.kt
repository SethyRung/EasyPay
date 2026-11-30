package com.sethy.easypay.ui.home.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.CircleDollarSign
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Gift
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wallet
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Hairline
import com.sethy.easypay.design.IconInk
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.dotTexture
import com.sethy.easypay.ui.components.WalletShortcutTile

@Composable
internal fun WalletShortcuts(onMiniApps: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WalletShortcutTile("Accounts", Lucide.Wallet, Modifier.weight(1f))
            WalletShortcutTile("Cards", Lucide.CreditCard, Modifier.weight(1f))
            WalletShortcutTile("Payments", Lucide.CircleDollarSign, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WalletShortcutTile("Mini Apps", Lucide.LayoutGrid, Modifier.weight(1f), onClick = onMiniApps)
            WalletShortcutTile("Favorites", Lucide.Heart, Modifier.weight(1f))
            WalletShortcutTile("Transfers", Lucide.ArrowLeftRight, Modifier.weight(1f))
        }
        HorizontalDivider(color = Hairline)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShortcutChip("Gift Zone", Lucide.Gift)
            ShortcutChip("Auto-Payments", Lucide.CalendarDays)
            ShortcutChip("Calendar", Lucide.CalendarDays)
        }
    }
}

@Composable
private fun ShortcutChip(label: String, icon: ImageVector) {
    Surface(shape = RoundedCornerShape(EasyPayRadius.tile), color = SurfaceCard) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).dotTexture()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = IconInk, modifier = Modifier.size(24.dp))
            Text(label, style = EasyPayTypography.bodySM, color = IconInk)
        }
    }
}
