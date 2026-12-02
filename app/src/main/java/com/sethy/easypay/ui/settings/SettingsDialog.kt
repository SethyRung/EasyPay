package com.sethy.easypay.ui.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PhoneCall
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.UserRound
import com.composables.icons.lucide.X
import com.sethy.easypay.BuildConfig
import com.sethy.easypay.data.model.User
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.IconInk
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.PrimaryActive
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.FullScreenDialogSystemBars
import com.sethy.easypay.design.components.dotTexture
import kotlinx.coroutines.launch

private val SidebarSurface = Color(0xFFF2F2F2)
private val SidebarBlue = Color(0xFF103B5C)
private val SidebarPanelShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)

private enum class SidebarPage(val title: String) {
    Profile("My Profile"),
    Extras("Extras")
}

@Composable
fun SettingsDialog(
    onClose: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToBridgeEventLog: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
    bridgeSessionViewModel: BridgeSessionViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val bridgeSession by bridgeSessionViewModel.state.collectAsStateWithLifecycle()
    val user = state.user
    val menuScroll = rememberScrollState()
    var page by rememberSaveable { mutableStateOf<SidebarPage?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val dialogBackOwner = LocalView.current.findViewTreeOnBackPressedDispatcherOwner()
    val onUnavailable: (String) -> Unit = { message ->
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar(message) }
    }

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                ProfileEffect.NavigateToLogin -> onNavigateToLogin()
                ProfileEffect.NavigateBack -> onClose()
                is ProfileEffect.ShowError -> onUnavailable(effect.message)
            }
        }
    }

    if (dialogBackOwner != null) {
        CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides dialogBackOwner) {
            BackHandler(enabled = page != null) { page = null }
        }
    }

    val isProfile = page == SidebarPage.Profile
    FullScreenDialogSystemBars(darkStatusIcons = isProfile)
    Box(Modifier.fillMaxSize().then(if (isProfile) Modifier else Modifier.sidebarBackdrop())) {
        Column(Modifier.fillMaxSize()) {
            val selected = page
            if (selected == SidebarPage.Profile) {
                SidebarProfile(
                    title = selected.title,
                    state = state,
                    onBack = { page = null }
                )
                return@Column
            }

            SidebarToolbar(
                title = selected?.title ?: "Settings",
                showClose = selected == null,
                onBack = { if (selected == null) onClose() else page = null }
            )
            if (selected == null) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val viewportHeight = maxHeight
                    Column(Modifier.fillMaxSize().verticalScroll(menuScroll)) {
                        SidebarIdentity(user)
                        SidebarPanel(Modifier.heightIn(min = viewportHeight)) {
                            SidebarRow("My Profile", Lucide.UserRound) { page = SidebarPage.Profile }
                            SidebarRow("Security", Lucide.Lock) { onUnavailable("Security settings are unavailable") }
                            SidebarRow("Extras", Lucide.LayoutGrid) { page = SidebarPage.Extras }
                            SidebarRow("Language", Lucide.Globe, detail = "English") {
                                onUnavailable("English is the available language")
                            }
                            SidebarRow("Contact Us", Lucide.PhoneCall) { onUnavailable("Contact information is unavailable") }
                            SidebarRow("Terms & Conditions", Lucide.FileText) { onUnavailable("Terms & Conditions are unavailable") }
                            MerchantModeRow()
                            if (user != null) {
                                SidebarRow("Log out", Lucide.LogOut) { viewModel.onEvent(ProfileEvent.LogoutClicked) }
                            }
                            SidebarFooter(errorMessage = state.errorMessage)
                        }
                    }
                }
            } else {
                SidebarPanel(Modifier.fillMaxWidth().weight(1f), scrollable = true) {
                    SidebarRow("Calendar", Lucide.CalendarDays, onClick = onNavigateToCalendar)
                    SidebarRow("Payment methods", Lucide.CreditCard) {
                        onUnavailable("Payment methods are unavailable")
                    }
                    if (bridgeSession.eventCount > 0) {
                        SidebarRow("View bridge event log", Lucide.FileText, onClick = onNavigateToBridgeEventLog)
                    }
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    if (state.showLogoutDialog) {
        LogoutDialog(
            onConfirm = { viewModel.onEvent(ProfileEvent.ConfirmLogout) },
            onDismiss = { viewModel.onEvent(ProfileEvent.DismissLogout) }
        )
    }
}

@Composable
private fun SidebarToolbar(title: String, showClose: Boolean, onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    if (showClose) Lucide.X else Lucide.ArrowLeft,
                    contentDescription = if (showClose) "Close sidebar" else "Back",
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
            Text(
                title,
                style = EasyPayTypography.titleLG.copy(fontSize = 24.sp),
                color = Color.White,
                modifier = Modifier.semantics { heading() }
            )
        }
    }
}

@Composable
private fun SidebarIdentity(user: User?) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 45.dp, bottom = 43.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        SidebarPortrait(user)
        if (user != null) {
            Text(user.name, style = EasyPayTypography.titleLG, color = Color.White, textAlign = TextAlign.Center)
            Text("App ID: ${user.id}", style = EasyPayTypography.bodySM, color = Color.White, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SidebarPanel(
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier.fillMaxWidth().background(SidebarSurface, SidebarPanelShape)
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun SidebarRow(label: String, icon: ImageVector, detail: String? = null, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceCard,
        shape = RoundedCornerShape(17.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = IconInk, modifier = Modifier.size(22.dp))
            Text(label, style = EasyPayTypography.bodyMD, color = Ink, modifier = Modifier.weight(1f))
            if (detail != null) Text(detail, style = EasyPayTypography.bodySM, color = Muted)
            Icon(Lucide.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MerchantModeRow() {
    Surface(shape = RoundedCornerShape(17.dp), color = SurfaceCard, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).dotTexture().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(Lucide.Store, contentDescription = null, tint = IconInk, modifier = Modifier.size(22.dp))
            Text("Merchant Mode", style = EasyPayTypography.bodyMD, color = Ink, modifier = Modifier.weight(1f))
            Switch(
                checked = false,
                onCheckedChange = {},
                enabled = false,
                modifier = Modifier.semantics { contentDescription = "Merchant Mode" }
            )
        }
    }
}

@Composable
private fun SidebarFooter(errorMessage: String?) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text("App Version: ${BuildConfig.VERSION_NAME}", style = EasyPayTypography.bodySM, color = Muted)
        Text("🇰🇭  Proudly built in Cambodia", style = EasyPayTypography.titleSM, color = SidebarBlue)
        if (errorMessage != null) Text(errorMessage, style = EasyPayTypography.bodySM, color = Error)
    }
}

private fun Modifier.sidebarBackdrop() = drawWithCache {
    val base = Brush.horizontalGradient(listOf(PrimaryActive, Primary, PrimaryActive))
    val softLight = Brush.radialGradient(
        colors = listOf(Primary, Color.Transparent),
        center = Offset(size.width * 0.78f, size.height * 0.1f),
        radius = size.width * 0.72f
    )
    val softShade = Brush.radialGradient(
        colors = listOf(lerp(PrimaryActive, Ink, 0.4f), Color.Transparent),
        center = Offset(size.width * 0.83f, size.width * 0.99f),
        radius = size.width * 0.54f
    )
    onDrawBehind {
        drawRect(base)
        drawRect(softLight)
        drawRect(softShade)
    }
}
