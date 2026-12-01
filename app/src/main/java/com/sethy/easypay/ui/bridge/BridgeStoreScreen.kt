package com.sethy.easypay.ui.bridge

import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.sethy.easypay.BuildConfig
import com.sethy.easypay.bridge.BridgeController
import com.sethy.easypay.bridge.BridgeExitAction
import com.sethy.easypay.bridge.PaymentSheetState
import com.sethy.easypay.design.Canvas
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.EasyPayErrorBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BridgeStoreScreen(
    viewModel: BridgeStoreViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOfflineReview: Boolean = false
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val consumeHandle by viewModel.consumeHandle.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val paymentSheetState by viewModel.paymentSheetState.collectAsStateWithLifecycle()
    val bridgeController = viewModel.bridgeController
    val closeStore by rememberUpdatedState(onBackClick)
    var isClosing by remember { mutableStateOf(false) }
    var showInfo by rememberSaveable { mutableStateOf(false) }
    val trustedStore = remember(isOfflineReview) {
        Uri.parse(if (isOfflineReview) BuildConfig.OFFLINE_REVIEW_STORE_URL else BuildConfig.GLITCH_HOST)
    }
    var toolbarColor by remember(trustedStore) { mutableStateOf(Primary) }
    val webView = rememberBridgeWebView(
        bridgeController = bridgeController,
        trustedStore = trustedStore,
        acceptThirdPartyCookies = !isOfflineReview,
        onLoaded = viewModel::onLoaded,
        onError = viewModel::onLoadError,
        onToolbarColorChanged = { toolbarColor = it }
    )

    fun exitStore() {
        if (isClosing) return
        isClosing = true
        viewModel.declinePayment()
        closeStore()
    }

    fun requestExit(action: BridgeExitAction) {
        if (isClosing) return
        val canGoBack = action == BridgeExitAction.Back && webView.canGoBackToStorePage(trustedStore)
        if (bridgeController.requestExit(action, canGoBack)) return
        if (canGoBack) webView.goBack() else exitStore()
    }

    BackHandler { requestExit(BridgeExitAction.Back) }

    LaunchedEffect(bridgeController) {
        bridgeController.closeRequests.collect { exitStore() }
    }

    LaunchedEffect(webView, consumeHandle) {
        val handle = consumeHandle ?: return@LaunchedEffect
        if (handle.postBody.isEmpty()) webView.loadUrl(handle.consumeUrl)
        else webView.postUrl(handle.consumeUrl, handle.postBody)
    }

    Column(modifier = modifier.fillMaxSize().background(Canvas), horizontalAlignment = Alignment.CenterHorizontally) {
        BridgeStoreToolbar(
            background = toolbarColor,
            onBack = { requestExit(BridgeExitAction.Back) },
            onInfo = { showInfo = true },
            onClose = { requestExit(BridgeExitAction.Close) }
        )

        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).imePadding()
                .background(SurfaceCard)
        ) {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { webView })

            androidx.compose.animation.AnimatedVisibility(visible = isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            errorMessage?.let { message ->
                EasyPayErrorBanner(
                    message = message,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(EasyPaySpacing.xl)
                        .fillMaxWidth()
                )
            }
        }
    }

    if (paymentSheetState !is PaymentSheetState.Hidden) {
        val busy = paymentSheetState is PaymentSheetState.Processing ||
            paymentSheetState is PaymentSheetState.ToppingUp
        val preventDismiss by rememberUpdatedState(busy)
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden || !preventDismiss }
        )
        LaunchedEffect(paymentSheetState is PaymentSheetState.Success) {
            if (paymentSheetState is PaymentSheetState.Success) {
                Animatable(0f).animateTo(1f, tween(1150))
                sheetState.hide()
                viewModel.onPaymentSheetDismissed()
            }
        }
        ModalBottomSheet(
            onDismissRequest = viewModel::onPaymentSheetDismissed,
            sheetState = sheetState,
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !busy),
            containerColor = Canvas
        ) {
            PaymentSheetContent(
                state = paymentSheetState,
                onConfirm = viewModel::confirmPayment,
                onCancel = viewModel::declinePayment,
                onTopUp = viewModel::topUpPayment,
                onDismiss = viewModel::onPaymentSheetDismissed
            )
        }
    }

    if (showInfo) {
        GlitchStoreInfoSheet(
            storeAddress = trustedStore.authority.orEmpty(),
            status = status,
            onDismissRequest = { showInfo = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BridgeStoreToolbar(
    background: Color,
    onBack: () -> Unit,
    onInfo: () -> Unit,
    onClose: () -> Unit
) {
    val window = LocalActivity.current?.window
    val view = LocalView.current
    val insets = remember(window, view) { window?.let { WindowCompat.getInsetsController(it, view) } }
    // Black and white have equal contrast at this background luminance.
    val useDarkIcons = background.luminance() > 0.179f
    val foreground = if (useDarkIcons) Color.Black else OnPrimary
    DisposableEffect(insets) {
        val previouslyLight = insets?.isAppearanceLightStatusBars
        onDispose {
            if (previouslyLight != null) insets.isAppearanceLightStatusBars = previouslyLight
        }
    }
    SideEffect { insets?.isAppearanceLightStatusBars = useDarkIcons }

    TopAppBar(
        title = { Text("Glitch Store", style = EasyPayTypography.titleLG) },
        navigationIcon = {
            IconButton(onClick = onBack) { Icon(Lucide.ArrowLeft, contentDescription = "Back") }
        },
        actions = {
            IconButton(onClick = onInfo) { Icon(Lucide.Info, contentDescription = "Store info") }
            IconButton(onClick = onClose) { Icon(Lucide.X, contentDescription = "Close store") }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = background,
            navigationIconContentColor = foreground,
            titleContentColor = foreground,
            actionIconContentColor = foreground
        )
    )
}

@Composable
private fun rememberBridgeWebView(
    bridgeController: BridgeController,
    trustedStore: Uri,
    acceptThirdPartyCookies: Boolean,
    onLoaded: () -> Unit,
    onError: (String) -> Unit,
    onToolbarColorChanged: (Color) -> Unit
): WebView {
    val context = LocalContext.current
    val onPageLoaded by rememberUpdatedState(onLoaded)
    val onLoadError by rememberUpdatedState(onError)
    val onThemeColorChanged by rememberUpdatedState(onToolbarColorChanged)
    val toolbarTheme = remember(context, trustedStore) {
        StoreToolbarTheme(trustedStore) { color -> onThemeColorChanged(color) }
    }
    val webView = remember(context, bridgeController, trustedStore, acceptThirdPartyCookies) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                allowFileAccess = false
                @Suppress("DEPRECATION")
                setAllowFileAccessFromFileURLs(false)
                @Suppress("DEPRECATION")
                setAllowUniversalAccessFromFileURLs(false)
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, acceptThirdPartyCookies)
            webViewClient = object : android.webkit.WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    return !request.url.hasSameOriginAs(trustedStore)
                }

                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    toolbarTheme.disconnect()
                    bridgeController.onDocumentStarted()
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    onPageLoaded()
                    if (view != null && url == view.url) toolbarTheme.observe(view)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: android.webkit.WebResourceRequest?,
                    error: android.webkit.WebResourceError?
                ) {
                    val code = error?.errorCode ?: -1
                    val desc = error?.description?.toString() ?: "Unknown error"
                    val url = request?.url?.toString() ?: "?"
                    android.util.Log.w(
                        "BridgeStoreScreen",
                        "WebView error code=$code url=$url desc=$desc"
                    )
                    if (request?.isForMainFrame != false) {
                        onLoadError("$desc ($code)")
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: android.webkit.WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    val code = errorResponse?.statusCode ?: -1
                    val url = request?.url?.toString() ?: "?"
                    android.util.Log.w(
                        "BridgeStoreScreen",
                        "WebView HTTP error code=$code url=$url"
                    )
                    if (request?.isForMainFrame != false && code in 400..599) {
                        onLoadError("HTTP $code")
                    }
                }
            }
        }
    }

    DisposableEffect(webView) {
        bridgeController.attach(webView)
        onDispose {
            toolbarTheme.disconnect()
            bridgeController.detach()
            webView.destroy()
        }
    }
    return webView
}

private fun WebView.canGoBackToStorePage(trustedStore: Uri): Boolean {
    val history = copyBackForwardList()
    if (history.currentIndex <= 0) return false
    val previousPage = Uri.parse(history.getItemAtIndex(history.currentIndex - 1).url)
    return previousPage.hasSameOriginAs(trustedStore) &&
        previousPage.path != "/api/bridge/consume"
}

internal fun Uri.hasSameOriginAs(other: Uri): Boolean =
    scheme == other.scheme && host == other.host && port == other.port

@Preview
@Composable
private fun BridgeStoreScreenPreview() {
    EasyPayTheme {
        BridgeStoreScreen(onBackClick = {})
    }
}
