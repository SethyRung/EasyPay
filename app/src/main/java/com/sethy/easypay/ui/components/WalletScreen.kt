package com.sethy.easypay.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.sethy.easypay.design.Canvas
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.IconInk
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.OverlayBackground
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.TopNav
import com.sethy.easypay.design.components.dotTexture

@Composable
internal fun WalletScreen(
    title: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: Boolean = true,
    snackbarHost: @Composable () -> Unit = {},
    footer: @Composable (ColumnScope.() -> Unit)? = null,
    titleStyle: TextStyle = EasyPayTypography.pixelTitle,
    backEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            if (title != null) {
                TopNav(
                    title = title,
                    showBackButton = true,
                    onBackClick = onBack,
                    containerColor = OverlayBackground,
                    titleStyle = titleStyle,
                    backEnabled = backEnabled
                )
            }
        },
        snackbarHost = snackbarHost,
        containerColor = OverlayBackground
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.weight(1f).widthIn(max = 520.dp).fillMaxWidth()
                    .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = EasyPaySpacing.md, vertical = EasyPaySpacing.sm),
                verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.md),
                content = content
            )
            if (footer != null) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
                        .padding(horizontal = EasyPaySpacing.md, vertical = EasyPaySpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xs),
                    content = footer
                )
            }
        }
    }
}

@Composable
internal fun WalletPanel(
    modifier: Modifier = Modifier,
    textured: Boolean = false,
    containerColor: Color = SurfaceCard,
    contentColor: Color = Ink,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(EasyPayRadius.lg),
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .then(if (textured) Modifier.dotTexture() else Modifier)
                .padding(EasyPaySpacing.md),
            verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
            content = content
        )
    }
}

@Composable
internal fun WalletSectionTitle(title: String) {
    Text(title, style = EasyPayTypography.pixelTitle, color = Ink, modifier = Modifier.semantics { heading() })
}

@Composable
internal fun WalletIcon(icon: ImageVector, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(44.dp).clip(RoundedCornerShape(EasyPayRadius.md))
            .background(Canvas).dotTexture(),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = IconInk, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun WalletEmptyState(icon: ImageVector, title: String, detail: String? = null) {
    WalletPanel {
        WalletIcon(icon)
        WalletSectionTitle(title)
        if (detail != null) Text(detail, style = EasyPayTypography.bodySM, color = Muted)
    }
}
