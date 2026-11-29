package com.sethy.easypay.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.PrimaryActive
import com.sethy.easypay.design.SurfaceCard

private val EntryHeaderBackground = Brush.horizontalGradient(listOf(Primary, PrimaryActive))

@Composable
internal fun AccountEntryScreen(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    snackbarHost: @Composable () -> Unit = {},
    pinFooter: Boolean = false,
    headerControls: (@Composable () -> Unit)? = null,
    scrollState: ScrollState = rememberScrollState(),
    footer: @Composable () -> Unit,
    form: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        modifier = modifier,
        containerColor = SurfaceCard,
        topBar = {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(EntryHeaderBackground)
            )
        },
        snackbarHost = snackbarHost
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(Modifier.fillMaxWidth().background(EntryHeaderBackground)) {
                    EntryHeader(title, headerControls)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                SurfaceCard,
                                RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (subtitle != null) {
                                Text(subtitle, style = EasyPayTypography.titleSM, color = Ink)
                            }
                            form()
                            if (!pinFooter) footer()
                        }
                    }
                }
            }
            if (pinFooter) {
                Box(
                    Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    footer()
                }
            }
        }
    }
}

@Composable
private fun EntryHeader(title: String, headerControls: (@Composable () -> Unit)?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawWithCache {
                val step = 10.dp.toPx()
                val fadeWidth = 155.dp.toPx()
                val dots = Path()
                var y = step / 2
                while (y < size.height) {
                    var x = size.width - step / 2
                    while (x > (size.width - fadeWidth).coerceAtLeast(0f)) {
                        val strength = (1f - (size.width - x) / fadeWidth) * (y / size.height)
                        val radius = step * 0.4f * strength
                        dots.addOval(Rect(Offset(x, y), radius))
                        x -= step
                    }
                    y += step
                }
                onDrawBehind { drawPath(dots, OnPrimary.copy(alpha = 0.22f)) }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            headerControls?.invoke()
            Text(
                text = title,
                style = EasyPayTypography.homeDisplay.copy(fontSize = 30.sp, lineHeight = 36.sp),
                color = OnPrimary,
                modifier = Modifier.padding(vertical = 18.dp).semantics { heading() }
            )
        }
    }
}

@Composable
internal fun AccountSwitchLink(
    prompt: String,
    action: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = buildAnnotatedString {
                append(prompt)
                append(" ")
                withStyle(SpanStyle(color = if (enabled) Primary else Muted)) { append(action) }
            },
            style = EasyPayTypography.button,
            color = if (enabled) Ink else Muted,
            textAlign = TextAlign.Center
        )
    }
}
