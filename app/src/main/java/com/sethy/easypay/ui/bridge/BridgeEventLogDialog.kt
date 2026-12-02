package com.sethy.easypay.ui.bridge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.List
import com.composables.icons.lucide.Loader
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.sethy.easypay.bridge.BridgeEvent
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.Success
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.ui.components.WalletEmptyState
import com.sethy.easypay.ui.components.WalletIcon
import com.sethy.easypay.ui.components.WalletPanel
import com.sethy.easypay.ui.components.WalletScreen
import com.sethy.easypay.ui.components.WalletSectionTitle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BridgeEventLogDialog(
    viewModel: BridgeEventLogViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val events by viewModel.events.collectAsStateWithLifecycle()
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    WalletScreen(title = "Bridge event log", onBack = onBackClick, modifier = modifier, scroll = false) {
        if (events.isEmpty()) {
            WalletEmptyState(Lucide.List, "No bridge events yet", "Open the Glitch Store to start a session.")
        } else {
            WalletPanel(textured = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm)
                ) {
                    WalletIcon(Lucide.List)
                    WalletSectionTitle(if (events.size == 1) "1 event" else "${events.size} events")
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xs)
            ) {
                items(items = events.asReversed(), key = { it.id }) { event ->
                    EventRow(event = event, timeFormat = timeFormat, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun EventRow(event: BridgeEvent, timeFormat: SimpleDateFormat, modifier: Modifier = Modifier) {
    val (icon, tint, statusText) = when (event) {
        is BridgeEvent.Received -> Triple(Lucide.Loader, Primary, "Called")
        is BridgeEvent.Replied -> if (event.ok) {
            Triple(Lucide.Check, Success, "Succeeded")
        } else {
            Triple(Lucide.TriangleAlert, Error, "Failed")
        }
        is BridgeEvent.Failed -> Triple(Lucide.TriangleAlert, Error, "Error")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceCard, MaterialTheme.shapes.large)
            .padding(EasyPaySpacing.md),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.size(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconDot(icon = icon, tint = tint)
        }
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(EasyPaySpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = event.method,
                    style = EasyPayTypography.bodyMD.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = timeFormat.format(Date(event.timestampMillis)),
                    style = EasyPayTypography.caption,
                    color = Muted
                )
            }
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(2.dp))
            Text(
                text = statusText,
                style = EasyPayTypography.caption,
                color = tint
            )
            if (event is BridgeEvent.Received && event.payload != null) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = event.payload,
                    style = EasyPayTypography.caption,
                    color = Muted,
                    maxLines = 2
                )
            }
            if (event is BridgeEvent.Failed) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = event.reason,
                    style = EasyPayTypography.caption,
                    color = Error,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun IconDot(icon: ImageVector, tint: Color) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Preview
@Composable
private fun BridgeEventLogDialogPreview() {
    EasyPayTheme {
        BridgeEventLogDialog(onBackClick = {})
    }
}
