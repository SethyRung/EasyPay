package com.sethy.easypay.ui.notifications

import android.text.format.DateFormat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Gift
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.TriangleAlert
import com.sethy.easypay.data.model.Notification
import com.sethy.easypay.data.model.NotificationType
import com.sethy.easypay.design.AccentAmber
import com.sethy.easypay.design.Body
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.MutedSoft
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.EasyPaySnackbarHost
import com.sethy.easypay.design.components.WalletSheetBackground
import com.sethy.easypay.design.components.WalletSheetHandle
import com.sethy.easypay.design.components.WalletSheetScrim
import com.sethy.easypay.design.components.WalletSheetShape
import com.sethy.easypay.ui.components.WalletEmptyState
import com.sethy.easypay.ui.transactions.TransactionDetailSheet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val TransactionBadgeColor = Color(0xFF075774)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsSheet(
    onDismissRequest: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val expanded by remember(sheetState) {
        derivedStateOf {
            sheetState.currentValue == SheetValue.Expanded &&
                sheetState.targetValue == SheetValue.Expanded &&
                sheetState.hasExpandedState &&
                sheetState.requireOffset() <= 1f
        }
    }
    val statusBars = WindowInsets.statusBars
    val scope = rememberCoroutineScope()
    val backProgress = remember { Animatable(0f) }
    val snackbarHostState = remember { SnackbarHostState() }
    var receiptId by rememberSaveable { mutableStateOf<String?>(null) }
    val dismiss: () -> Unit = {
        scope.launch {
            try {
                sheetState.hide()
                if (!sheetState.isVisible) onDismissRequest()
            } finally {
                if (sheetState.isVisible) scope.launch { backProgress.animateTo(0f) }
            }
        }
    }

    LaunchedEffect(viewModel, sheetState) {
        viewModel.onEvent(NotificationsEvent.Load)
        viewModel.effect.collect { effect ->
            when (effect) {
                is NotificationsEffect.NavigateToTransactionDetail -> {
                    if (receiptId == null && sheetState.targetValue != SheetValue.Hidden) {
                        sheetState.expand()
                        receiptId = effect.id
                    }
                }
            }
        }
    }

    LaunchedEffect(state.transientErrorMessage) {
        val message = state.transientErrorMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        if (snackbarHostState.showSnackbar(message) == SnackbarResult.Dismissed) {
            viewModel.onEvent(NotificationsEvent.DismissTransientError)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.drawBehind {
            if (expanded) {
                drawRect(WalletSheetBackground, size = Size(size.width, statusBars.getTop(this).toFloat()))
            }
        }.statusBarsPadding().graphicsLayer {
            translationY = 48.dp.toPx() * backProgress.value
        },
        sheetState = sheetState,
        shape = if (expanded) RectangleShape else WalletSheetShape,
        containerColor = WalletSheetBackground,
        contentColor = Body,
        scrimColor = WalletSheetScrim,
        dragHandle = if (expanded) null else { { WalletSheetHandle() } },
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = false,
            isAppearanceLightStatusBars = expanded,
            isAppearanceLightNavigationBars = true
        )
    ) {
        PredictiveBackHandler { progress ->
            try {
                progress.collect { backProgress.snapTo(it.progress) }
            } catch (cancelled: CancellationException) {
                scope.launch { backProgress.animateTo(0f) }
                throw cancelled
            }
            dismiss()
        }
        Box(
            Modifier.fillMaxSize()
                .layout { measurable, constraints ->
                    val offset = if (sheetState.currentValue == SheetValue.Hidden &&
                        sheetState.targetValue == SheetValue.Hidden
                    ) {
                        0
                    } else {
                        sheetState.requireOffset().roundToInt()
                    }
                    val visibleHeight = (constraints.maxHeight - offset).coerceIn(0, constraints.maxHeight)
                    val content = measurable.measure(
                        constraints.copy(minHeight = visibleHeight, maxHeight = visibleHeight)
                    )
                    // Keep the sheet's anchors fixed as its visible content area changes.
                    layout(content.width, constraints.maxHeight) { content.placeRelative(0, 0) }
                }
                .padding(horizontal = 16.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
                        exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start)
                    ) {
                        IconButton(
                            onClick = dismiss,
                            enabled = expanded
                        ) {
                            Icon(Lucide.ChevronLeft, contentDescription = "Close notifications")
                        }
                    }
                    Text(
                        text = "Notifications",
                        style = EasyPayTypography.titleLG,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                NotificationTabs(
                    selectedTab = state.selectedTab,
                    hasUnread = { tab ->
                        expanded && state.notifications.any { !it.isRead && it.type in tab.types }
                    },
                    onTabSelected = { viewModel.onEvent(NotificationsEvent.TabSelected(it)) }
                )

                val notifications = remember(state.notifications, state.selectedTab) {
                    state.notifications.filter { it.type in state.selectedTab.types }
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp)) {
                    when {
                        state.isLoading -> CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = Primary
                        )
                        state.errorMessage != null -> WalletEmptyState(
                            Lucide.Bell,
                            "Notifications unavailable",
                            state.errorMessage
                        )
                        notifications.isEmpty() -> EmptyNotifications(
                            Modifier.align(if (expanded) BiasAlignment(0f, -0.4f) else Alignment.Center)
                        )
                        else -> key(state.selectedTab) {
                            NotificationList(notifications) { id ->
                                if (sheetState.targetValue != SheetValue.Hidden) {
                                    viewModel.onEvent(NotificationsEvent.NotificationClicked(id))
                                }
                            }
                        }
                    }
                }
            }
            EasyPaySnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    receiptId?.let { id ->
        TransactionDetailSheet(transactionId = id, onDismissRequest = { receiptId = null })
    }
}

@Composable
private fun EmptyNotifications(modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier.fillMaxWidth()
            .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(68.dp).background(Color(0xFFE8E8E8), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.Bell,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = Color(0xFF7D7D7D)
            )
        }
        Text(
            text = "No Notifications",
            modifier = Modifier.padding(top = 16.dp),
            style = EasyPayTypography.titleLG,
            color = Color(0xFF646464),
            textAlign = TextAlign.Center
        )
        Text(
            text = "You have no new notifications here",
            modifier = Modifier.padding(top = 8.dp),
            style = EasyPayTypography.bodyMD,
            color = Color(0xFF6D6D6D),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NotificationTabs(
    selectedTab: NotificationTab,
    hasUnread: (NotificationTab) -> Boolean,
    onTabSelected: (NotificationTab) -> Unit
) {
    PrimaryTabRow(
        selectedTabIndex = selectedTab.ordinal,
        modifier = Modifier.clip(CircleShape).background(SurfaceCard).padding(5.dp),
        containerColor = SurfaceCard,
        indicator = {
            Spacer(
                Modifier.zIndex(-1f)
                    .tabIndicatorOffset(selectedTab.ordinal)
                    .fillMaxHeight()
                    .background(Primary, CircleShape)
            )
        },
        divider = {}
    ) {
        NotificationTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val unread = hasUnread(tab)
            Tab(
                selected = selected,
                onClick = { onTabSelected(tab) },
                modifier = Modifier.heightIn(min = 34.dp).clip(CircleShape).semantics {
                    if (unread) stateDescription = "Unread notifications"
                },
                selectedContentColor = OnPrimary,
                unselectedContentColor = MutedSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tab.label,
                        modifier = Modifier.weight(1f, fill = false),
                        style = EasyPayTypography.caption,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (unread) {
                        Box(Modifier.size(5.dp).background(if (selected) OnPrimary else Primary, CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationList(
    notifications: List<Notification>,
    onNotificationClick: (String) -> Unit
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMM uuuu", locale) }
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    val grouped = remember(notifications, zone) {
        notifications.sortedByDescending { it.timestamp }
            .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        grouped.forEach { (date, entries) ->
            item(key = date.toString()) {
                Text(
                    text = if (date == today) "TODAY" else date.format(dateFormat).uppercase(locale),
                    style = EasyPayTypography.titleSM,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 5.dp)
                        .semantics { heading() }
                )
            }
            items(entries, key = { it.id }) { notification ->
                NotificationItem(
                    notification = notification,
                    time = timeFormat.format(Date(notification.timestamp)),
                    onClick = { onNotificationClick(notification.id) }
                )
            }
        }
    }
}

@Composable
private fun NotificationItem(
    notification: Notification,
    time: String,
    onClick: () -> Unit
) {
    val (icon, tint) = when (notification.type) {
        NotificationType.ALERT -> Lucide.TriangleAlert to Error
        NotificationType.RECEIPT -> Lucide.Store to TransactionBadgeColor
        NotificationType.PROMO -> Lucide.Gift to AccentAmber
        NotificationType.INFO -> Lucide.Info to TransactionBadgeColor
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics {
            stateDescription = if (notification.isRead) "Read" else "Unread"
        },
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        contentColor = Body
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(tint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = OnPrimary, modifier = Modifier.size(21.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        modifier = Modifier.weight(1f),
                        style = EasyPayTypography.titleSM,
                        fontWeight = FontWeight.Bold
                    )
                    if (!notification.isRead) {
                        Box(Modifier.size(5.dp).background(Primary, CircleShape))
                    }
                    Text(time, style = EasyPayTypography.caption, color = MutedSoft)
                }
                Text(notification.body, style = EasyPayTypography.bodySM)
            }
        }
    }
}
