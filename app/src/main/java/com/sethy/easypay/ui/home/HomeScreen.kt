package com.sethy.easypay.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sethy.easypay.design.Canvas
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.SurfaceSoft
import com.sethy.easypay.ui.components.TransactionItem
import com.sethy.easypay.ui.home.components.HomeProfileAvatar
import com.sethy.easypay.ui.home.components.HomePromotions
import com.sethy.easypay.ui.home.components.HomeToolbar
import com.sethy.easypay.ui.home.components.HomeToolbarHeight
import com.sethy.easypay.ui.home.components.WalletBalanceCard
import com.sethy.easypay.ui.home.components.WalletGreeting
import com.sethy.easypay.ui.home.components.rememberHomeFlingBehavior
import com.sethy.easypay.ui.home.components.WalletShortcuts

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onNavigateToSendMoney: () -> Unit,
    onNavigateToTransactionDetail: (String) -> Unit,
    onNavigateToStore: () -> Unit,
    onNavigateToTopUp: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onOpenSidebar: () -> Unit,
    modifier: Modifier = Modifier,
    isOfflineReview: Boolean = false
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(HomeEvent.Refresh)
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                HomeEffect.NavigateToStore -> onNavigateToStore()
                HomeEffect.NavigateToSendMoney -> onNavigateToSendMoney()
                is HomeEffect.NavigateToTransactionDetail -> onNavigateToTransactionDetail(effect.id)
            }
        }
    }

    val openStore = { viewModel.onEvent(HomeEvent.StoreClick) }
    val sendMoney = { viewModel.onEvent(HomeEvent.SendMoneyClick) }
    var balanceVisible by rememberSaveable { mutableStateOf(true) }
    var showMessages by rememberSaveable { mutableStateOf(false) }
    var showActivity by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    var greetingHeightPx by remember { mutableIntStateOf(0) }
    val flingBehavior = rememberHomeFlingBehavior(scrollState) { greetingHeightPx }
    val greetingHeight = with(LocalDensity.current) { greetingHeightPx.toDp() }
    val collapseProgress by remember(scrollState) {
        derivedStateOf { (scrollState.value.toFloat() / greetingHeightPx.coerceAtLeast(1)).coerceIn(0f, 1f) }
    }

    Box(
        modifier = modifier.fillMaxSize().background(Canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        BoxWithConstraints(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxSize()
                .padding(top = maxOf(statusBar, 48.dp))
        ) {
            val minContentHeight = (maxHeight - HomeToolbarHeight).coerceAtLeast(0.dp) + greetingHeight
            Column(Modifier.fillMaxSize()) {
                HomeToolbar(
                    onMessages = { showMessages = true },
                    onNotifications = onNavigateToNotifications,
                    onOpenSidebar = onOpenSidebar
                )
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f)
                        .verticalScroll(state = scrollState, flingBehavior = flingBehavior)
                        .heightIn(min = minContentHeight).padding(bottom = navigationBar)
                ) {
                    val panelShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                    Column(
                        modifier = Modifier.fillMaxWidth().shadow(1.dp, panelShape)
                            .background(Brush.verticalGradient(listOf(Canvas, SurfaceSoft)))
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 18.dp)
                    ) {
                        WalletGreeting(
                            user = state.user,
                            collapseProgress = { collapseProgress },
                            modifier = Modifier.onSizeChanged { greetingHeightPx = it.height }
                        )
                        WalletBalanceCard(
                            balance = state.balance,
                            balanceVisible = balanceVisible,
                            balanceRefreshFailed = state.balanceRefreshFailed,
                            isLoading = state.isLoading,
                            onToggleBalance = { balanceVisible = !balanceVisible },
                            onTopUpClick = onNavigateToTopUp,
                            onSendClick = sendMoney,
                            onAnalyticsClick = { showActivity = true },
                            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)
                        )
                        WalletShortcuts(onMiniApps = openStore)
                        Box(
                            Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp)
                                .size(width = 48.dp, height = 4.dp).background(Color(0xFF79777B), CircleShape)
                        )
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 20.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WalletHeading("News & Promotions")
                        HomePromotions(
                            onOpenMiniApps = openStore,
                            onTopUp = onNavigateToTopUp,
                            onSendMoney = sendMoney
                        )
                    }
                    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                        WalletHeading("Favorites")
                        Text(
                            "No favorites yet",
                            style = EasyPayTypography.bodyMD,
                            color = Muted,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
            HomeProfileAvatar(
                avatarUrl = state.user?.avatarUrl,
                greetingHeight = greetingHeight,
                collapseProgress = { collapseProgress },
                onClick = onOpenSidebar
            )
        }
    }

    if (showMessages) {
        AlertDialog(
            onDismissRequest = { showMessages = false },
            title = { Text("Messages") },
            text = {
                Column {
                    TextButton(onClick = { showMessages = false; sendMoney() }) { Text("Send money") }
                    TextButton(onClick = { showMessages = false; showActivity = true }) { Text("View activity") }
                    TextButton(onClick = { showMessages = false; openStore() }) { Text("Open Mini Apps") }
                    TextButton(onClick = { showMessages = false; onOpenSidebar() }) { Text("Settings") }
                    if (isOfflineReview) {
                        TextButton(onClick = { showMessages = false; viewModel.resetDemo() }, enabled = !state.isLoading) {
                            Text("Reset offline wallet")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMessages = false }) { Text("Close") } }
        )
    }

    if (showActivity) {
        AlertDialog(
            onDismissRequest = { showActivity = false },
            title = { Text("Recent activity") },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.transactionsError?.let { message ->
                        item { Text(message, style = EasyPayTypography.bodySM, color = Error) }
                    }
                    if (state.transactions.isEmpty() && !state.isLoading && state.transactionsError == null) {
                        item { Text("No transactions yet", style = EasyPayTypography.bodyMD, color = Muted) }
                    }
                    items(state.transactions, key = { it.id }) { transaction ->
                        TransactionItem(transaction, onClick = {
                            showActivity = false
                            viewModel.onEvent(HomeEvent.TransactionClick(transaction.id))
                        })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showActivity = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun WalletHeading(label: String) {
    Text(
        text = label,
        style = EasyPayTypography.homeDisplay.copy(fontSize = 20.sp, lineHeight = 26.sp),
        color = Ink,
        modifier = Modifier.semantics { heading() }
    )
}
