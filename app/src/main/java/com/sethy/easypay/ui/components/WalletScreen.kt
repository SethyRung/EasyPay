package com.sethy.easypay.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.sethy.easypay.design.Canvas
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.components.TopNav

@Composable
internal fun WalletScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: Boolean = true,
    snackbarHost: @Composable () -> Unit = {},
    footer: @Composable (ColumnScope.() -> Unit)? = null,
    containerColor: Color = Canvas,
    titleStyle: TextStyle? = null,
    backEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopNav(
                title = title,
                showBackButton = true,
                onBackClick = onBack,
                containerColor = containerColor,
                titleStyle = titleStyle,
                backEnabled = backEnabled
            )
        },
        snackbarHost = snackbarHost,
        containerColor = containerColor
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
