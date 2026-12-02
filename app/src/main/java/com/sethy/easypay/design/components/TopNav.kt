package com.sethy.easypay.design.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.sethy.easypay.design.Canvas
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopNav(
    title: String? = null,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier,
    containerColor: Color = Canvas,
    titleStyle: TextStyle = EasyPayTypography.pixelTitle,
    backEnabled: Boolean = true,
    contentColor: Color = Ink
) {
    TopAppBar(
        title = {
            if (title != null) {
                Text(
                    text = title,
                    style = titleStyle,
                    modifier = Modifier.semantics { heading() },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                EasyPayWordmark()
            }
        },
        navigationIcon = {
            if (showBackButton) {
                IconButton(onClick = onBackClick, enabled = backEnabled) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        tint = if (backEnabled) contentColor else Muted
                    )
                }
            }
        },
        actions = actions,
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            titleContentColor = contentColor,
            navigationIconContentColor = contentColor,
            actionIconContentColor = contentColor
        )
    )
}

@Preview
@Composable
private fun TopNavPreview() {
    EasyPayTheme {
        TopNav(title = "Profile", showBackButton = true)
    }
}
