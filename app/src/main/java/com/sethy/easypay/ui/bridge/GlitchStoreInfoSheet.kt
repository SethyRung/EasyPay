package com.sethy.easypay.ui.bridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Loader
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.sethy.easypay.bridge.BridgeStatus
import com.sethy.easypay.design.ControlOutline
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.Hairline
import com.sethy.easypay.design.HairlineSoft
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.OnDark
import com.sethy.easypay.design.OnDarkSoft
import com.sethy.easypay.design.Success
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.SurfaceDarkElevated
import com.sethy.easypay.design.SurfaceDarkSoft
import com.sethy.easypay.design.components.WalletSheetHandle
import com.sethy.easypay.design.components.WalletSheetScrim
import com.sethy.easypay.design.components.WalletSheetShape
import com.sethy.easypay.ui.components.WalletPanel
import com.sethy.easypay.ui.miniapps.GlitchStoreArtwork

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GlitchStoreInfoSheet(
    storeAddress: String,
    status: BridgeStatus,
    backgroundColor: Color,
    darkForeground: Boolean,
    onDismissRequest: () -> Unit
) {
    val darkTheme = !darkForeground
    val panelLabelColor = if (darkTheme) OnDarkSoft else Muted

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.semantics { paneTitle = "Glitch Store info" },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        shape = WalletSheetShape,
        containerColor = backgroundColor,
        contentColor = if (darkForeground) Color.Black else Color.White,
        scrimColor = WalletSheetScrim,
        dragHandle = { WalletSheetHandle(color = if (darkTheme) ControlOutline else Hairline) },
        properties = ModalBottomSheetProperties(
            isAppearanceLightStatusBars = false,
            isAppearanceLightNavigationBars = darkForeground
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = EasyPaySpacing.md)
                .padding(top = EasyPaySpacing.xs, bottom = EasyPaySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.md)
        ) {
            GlitchStoreArtwork(Modifier.clip(RoundedCornerShape(EasyPayRadius.md)))
            Column(verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xxs)) {
                Text(
                    "Glitch Store",
                    style = EasyPayTypography.titleLG,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    "Browse games and check out with your EasyPay wallet.",
                    style = EasyPayTypography.bodySM
                )
            }
            WalletPanel(
                containerColor = if (darkTheme) SurfaceDarkSoft else SurfaceCard,
                contentColor = if (darkTheme) OnDark else Ink
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Lucide.Globe, contentDescription = null, tint = panelLabelColor)
                    Column {
                        Text("Store address", style = EasyPayTypography.caption, color = panelLabelColor)
                        Text(storeAddress, style = EasyPayTypography.bodySM)
                    }
                }
                HorizontalDivider(color = if (darkTheme) ControlOutline else HairlineSoft)
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Connection", style = EasyPayTypography.bodySM, modifier = Modifier.weight(1f))
                    BridgeStatusChip(status, darkTheme)
                }
            }
        }
    }
}

@Composable
private fun BridgeStatusChip(status: BridgeStatus, darkTheme: Boolean) {
    val (label, bg, fg, icon) = when (status) {
        BridgeStatus.Initializing -> StatusVisuals(
            "Connecting…",
            if (darkTheme) SurfaceDarkElevated else SurfaceCard,
            Muted,
            Lucide.Loader
        )
        BridgeStatus.Online -> StatusVisuals("Connected", Success.copy(alpha = 0.16f), Success, Lucide.Check)
        is BridgeStatus.Offline -> StatusVisuals(
            "Bridge offline",
            Error.copy(alpha = 0.16f),
            Error,
            Lucide.TriangleAlert
        )
    }
    val contentColor = if (darkTheme) lerp(fg, Color.White, 0.65f) else fg

    Surface(
        shape = RoundedCornerShape(EasyPayRadius.pill),
        color = bg,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = EasyPaySpacing.sm, vertical = EasyPaySpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = EasyPayTypography.caption
            )
        }
    }
}

private data class StatusVisuals(
    val label: String,
    val background: Color,
    val foreground: Color,
    val icon: ImageVector
)
