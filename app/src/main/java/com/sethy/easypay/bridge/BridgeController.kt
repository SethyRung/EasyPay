package com.sethy.easypay.bridge

import android.webkit.WebView
import com.sethy.easypay.data.dto.ApiResponseCode
import com.sethy.easypay.data.model.User
import com.sethy.easypay.data.repository.BaseRepository
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.GetCurrentUserUseCase
import com.sethy.easypay.domain.usecase.PayBillUseCase
import com.sethy.easypay.domain.usecase.TopUpUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import top.sunhy.component.jsbridge.IBridgeHandler
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BridgeController @Inject constructor(
    private val getCurrentUser: GetCurrentUserUseCase,
    private val getBalance: GetBalanceUseCase,
    private val payBill: PayBillUseCase,
    private val topUp: TopUpUseCase,
    private val handlerFactory: BridgeHandlerFactory
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _status = MutableStateFlow<BridgeStatus>(BridgeStatus.Initializing)
    val status: StateFlow<BridgeStatus> = _status.asStateFlow()

    private val _events = MutableSharedFlow<BridgeEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<BridgeEvent> = _events.asSharedFlow()

    private val _closeRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val closeRequests: SharedFlow<Unit> = _closeRequests.asSharedFlow()

    private val _eventLog = MutableStateFlow<List<BridgeEvent>>(emptyList())
    val eventLog: StateFlow<List<BridgeEvent>> = _eventLog.asStateFlow()

    private val _sessionStartedAt = MutableStateFlow<Long?>(null)
    val sessionStartedAt: StateFlow<Long?> = _sessionStartedAt.asStateFlow()

    private val _pendingPayment = MutableStateFlow<BridgePaymentRequest?>(null)
    val pendingPayment: StateFlow<BridgePaymentRequest?> = _pendingPayment.asStateFlow()

    private val _paymentSheetState = MutableStateFlow<PaymentSheetState>(PaymentSheetState.Hidden)
    val paymentSheetState: StateFlow<PaymentSheetState> = _paymentSheetState.asStateFlow()

    private var handler: IBridgeHandler? = null
    private var webHandlesExit = false
    private var exitRequestId: String? = null
    private var pendingPaymentCallback: ((String) -> Unit)? = null
    private var currentRequestId: String? = null
    private val submittedOrders = mutableSetOf<String>()

    fun attach(webView: WebView) {
        if (handler != null) return
        try {
            val bridge = handlerFactory.create().also { handler = it }
            bridge.attach(webView)

            registerHandlers(bridge)

            _status.value = BridgeStatus.Online
            if (_sessionStartedAt.value == null) {
                _sessionStartedAt.value = System.currentTimeMillis()
            }
        } catch (t: Throwable) {
            android.util.Log.e("BridgeController", "attach failed", t)
            handler?.detach()
            handler = null
            _status.value = BridgeStatus.Offline(t.message ?: t::class.java.simpleName)
        }
    }

    private fun registerHandlers(bridge: IBridgeHandler) {
        bridge.registerBridger(GET_USER) { _, callback ->
            record(BridgeEvent.Received(GET_USER, null))
            scope.launch {
                val user = getCurrentUser().getOrNull()
                if (user != null) {
                    val payload = encodeBridgeUser(user)
                    record(BridgeEvent.Replied(GET_USER, true))
                    callback?.invoke(payload)
                } else {
                    record(BridgeEvent.Failed(GET_USER, "No user"))
                    callback?.invoke(failurePayload("UNAUTHORIZED", "No user"))
                }
            }
        }

        bridge.registerBridger(GET_BALANCE) { _, callback ->
            record(BridgeEvent.Received(GET_BALANCE, null))
            scope.launch {
                val result = getBalance()
                result.fold(
                    onSuccess = { balance ->
                        val payload = encodeBridgeBalance(balance)
                        record(BridgeEvent.Replied(GET_BALANCE, true))
                        callback?.invoke(payload)
                    },
                    onFailure = { e ->
                        record(BridgeEvent.Failed(GET_BALANCE, e.message ?: "Unknown"))
                        callback?.invoke(failurePayload("INTERNAL_ERROR", e.message))
                    }
                )
            }
        }

        bridge.registerBridger(REQUEST_PAYMENT) { data, callback ->
            record(BridgeEvent.Received(REQUEST_PAYMENT, data))
            if (_pendingPayment.value != null) {
                android.util.Log.w(
                    "BridgeController",
                    "Ignoring REQUEST_PAYMENT: another payment is already in flight"
                )
                record(BridgeEvent.Failed(REQUEST_PAYMENT, "Another payment in progress"))
                callback?.invoke(failurePayload("DUPLICATE_REQUEST", "Another payment in progress"))
                return@registerBridger
            }
            val request = parsePaymentRequest(data)
            if (request == null) {
                callback?.invoke(failurePayload("INVALID_REQUEST", "Bad payload"))
                record(BridgeEvent.Failed(REQUEST_PAYMENT, "Invalid payload"))
                return@registerBridger
            }
            if (request.orderGroupId in submittedOrders) {
                callback?.invoke(
                    failurePayload(
                        "DUPLICATE_REQUEST",
                        "Check the Store for the payment status"
                    )
                )
                return@registerBridger
            }
            if (callback == null) return@registerBridger
            currentRequestId = UUID.randomUUID().toString()
            pendingPaymentCallback = callback
            _pendingPayment.value = request
            _paymentSheetState.value = PaymentSheetState.Confirming(request)
        }

        bridge.registerBridger(SHOW_TOAST) { data, callback ->
            record(BridgeEvent.Received(SHOW_TOAST, data))
            callback?.invoke("""{"ok":true}""")
        }

        bridge.registerBridger(EXIT_READY) { _, _ ->
            webHandlesExit = true
        }

        bridge.registerBridger(CLOSE) { data, _ ->
            val requestId =
                data?.let { runCatching { JSONObject(it).optString("requestId") }.getOrNull() }
            if (requestId.isNullOrEmpty() || requestId != exitRequestId) return@registerBridger
            exitRequestId = null
            record(BridgeEvent.Received(CLOSE, null))
            _closeRequests.tryEmit(Unit)
        }
    }

    fun onDocumentStarted() {
        webHandlesExit = false
        exitRequestId = null
    }

    fun requestExit(action: BridgeExitAction, canGoBack: Boolean): Boolean {
        val bridge = handler ?: return false
        if (!webHandlesExit || status.value != BridgeStatus.Online) return false

        val requestId = UUID.randomUUID().toString()
        exitRequestId = requestId
        bridge.callBridger(
            REQUEST_EXIT,
            mapOf("requestId" to requestId, "action" to action.wireValue, "canGoBack" to canGoBack)
        )
        return true
    }

    fun detach() {
        handler?.detach()
        handler = null
        onDocumentStarted()
        _status.value = BridgeStatus.Initializing
        _sessionStartedAt.value = null
        _eventLog.value = emptyList()
        clearPendingPayment()
        _paymentSheetState.value = PaymentSheetState.Hidden
    }

    fun markOffline(reason: String) {
        _status.value = BridgeStatus.Offline(reason)
    }

    fun confirmPayment() {
        val review = _paymentSheetState.value as? PaymentSheetState.Confirming ?: return
        val requestId = currentRequestId ?: return
        val request = review.request
        _paymentSheetState.value = PaymentSheetState.Processing(request)
        submittedOrders += request.orderGroupId

        scope.launch {
            val result = payBill(
                billerCode = request.billerCode,
                accountNumber = request.accountNumber,
                amountMajor = request.amountMajor,
                note = request.note,
                requestId = requestId,
                orderId = request.orderGroupId
            )
            val error = result.exceptionOrNull()
            val failure = error?.let(::classifyPaymentFailure)
            val uncertain = failure?.first == "INTERNAL_ERROR"
            if (failure != null && !uncertain) submittedOrders -= request.orderGroupId
            if (currentRequestId != requestId) return@launch

            result.fold(
                onSuccess = { payment ->
                    _paymentSheetState.value = PaymentSheetState.Success(request)
                    finishPayment(
                        encodePaymentSuccess(request, payment.transactionId, requestId),
                        true
                    )
                },
                onFailure = {
                    val (code, message) = checkNotNull(failure)
                    when {
                        code == "INSUFFICIENT_BALANCE" -> {
                            val balance = getBalance().getOrNull()
                            if (currentRequestId == requestId) {
                                _paymentSheetState.value =
                                    PaymentSheetState.InsufficientFunds(request, balance)
                            }
                        }

                        uncertain -> _paymentSheetState.value = PaymentSheetState.Pending(request)
                        else -> {
                            _paymentSheetState.value = PaymentSheetState.Error(request, message)
                            finishPayment(failurePayload(code, message), false)
                        }
                    }
                }
            )
        }
    }

    fun topUpPayment(amount: Double) {
        val state = _paymentSheetState.value as? PaymentSheetState.InsufficientFunds ?: return
        val requestId = currentRequestId ?: return
        if (!amount.isFinite() || amount <= 0) return
        _paymentSheetState.value = PaymentSheetState.ToppingUp(state.request)
        scope.launch {
            val result = topUp(amount)
            if (currentRequestId != requestId) return@launch
            _paymentSheetState.value = result.fold(
                onSuccess = {
                    PaymentSheetState.Confirming(
                        state.request,
                        it.balanceAfterMinor / 100.0
                    )
                },
                onFailure = { state.copy(topUpError = "Check your wallet balance in Home before trying another top-up.") }
            )
        }
    }

    fun declinePayment(code: String = "USER_CANCELLED", message: String = "Cancelled by user") {
        when (_paymentSheetState.value) {
            is PaymentSheetState.Confirming, is PaymentSheetState.InsufficientFunds -> {
                _paymentSheetState.value = PaymentSheetState.Hidden
                finishPayment(failurePayload(code, message), false)
            }

            else -> Unit
        }
    }

    fun dismissPaymentSheet() {
        when (_paymentSheetState.value) {
            is PaymentSheetState.Success, is PaymentSheetState.Error ->
                _paymentSheetState.value = PaymentSheetState.Hidden

            is PaymentSheetState.Confirming, is PaymentSheetState.InsufficientFunds -> declinePayment()
            is PaymentSheetState.Pending -> _paymentSheetState.value = PaymentSheetState.Hidden
            else -> Unit
        }
    }

    private fun finishPayment(payload: String, success: Boolean) {
        val callback = pendingPaymentCallback
        clearPendingPayment()
        if (callback != null) {
            record(BridgeEvent.Replied(REQUEST_PAYMENT, success))
            callback(payload)
        }
    }

    private fun clearPendingPayment() {
        pendingPaymentCallback = null
        currentRequestId = null
        _pendingPayment.value = null
    }

    private fun record(event: BridgeEvent) {
        scope.launch {
            _events.emit(event)
            _eventLog.update { (it + event).takeLast(MAX_LOG_ENTRIES) }
        }
    }

    private fun classifyPaymentFailure(error: Throwable): Pair<String, String> {
        val message = error.message.orEmpty()
        val code = (error as? BaseRepository.ApiException)?.code
        val insufficientBalance = code == ApiResponseCode.InsufficientBalance.value ||
                error is IllegalStateException && message == "Insufficient balance"
        return when {
            insufficientBalance -> "INSUFFICIENT_BALANCE" to message
            code == ApiResponseCode.Unauthorized.value -> "UNAUTHORIZED" to message
            code in definitiveRejectionCodes -> "PAYMENT_DECLINED" to message
            code == ApiResponseCode.UserCancelled.value -> "USER_CANCELLED" to message
            else -> "INTERNAL_ERROR" to message
        }
    }

    companion object {
        const val BRIDGE_NAME = "WKWebViewJavascriptBridge"

        const val GET_USER = "wallet.getUser"
        const val GET_BALANCE = "wallet.getBalance"
        const val REQUEST_PAYMENT = "wallet.requestPayment"
        const val SHOW_TOAST = "wallet.showToast"
        const val EXIT_READY = "wallet.exitReady"
        const val REQUEST_EXIT = "wallet.requestExit"
        const val CLOSE = "wallet.close"

        const val MAX_LOG_ENTRIES = 200
        private const val DEFAULT_BILLER_CODE = "glitch-store"

        private val definitiveRejectionCodes = setOf(
            ApiResponseCode.Forbidden.value,
            ApiResponseCode.InvalidRequest.value,
            ApiResponseCode.NotFound.value,
            ApiResponseCode.PaymentDeclined.value,
            ApiResponseCode.ValidationError.value
        )

        internal fun parsePaymentRequest(raw: String?): BridgePaymentRequest? {
            val payload = raw?.takeIf { it.isNotBlank() } ?: return null
            return runCatching {
                val json = JSONObject(payload)
                val externalReference =
                    json.optString("externalReference").takeIf { it.isNotBlank() }
                        ?: return@runCatching null
                val orderGroupId = json.optString("orderGroupId").ifBlank { externalReference }
                val purchaseId = json.optString("purchaseId")
                val merchant = json.optJSONObject("merchant")
                val billerCode =
                    merchant?.optString("code", DEFAULT_BILLER_CODE)?.ifBlank { DEFAULT_BILLER_CODE }
                        ?: DEFAULT_BILLER_CODE
                val accountNumber = json.optString("accountNumber").ifBlank { orderGroupId }
                val amountMajor = json.optString("total").toDoubleOrNull()
                    ?.takeIf { it.isFinite() && it > 0 } ?: return@runCatching null
                val currency = json.optString("currency", "USD").ifBlank { "USD" }
                if (!currency.equals("USD", ignoreCase = true)) return@runCatching null
                val note = json.optString("note").ifBlank { externalReference }
                val itemsArray = json.optJSONArray("items")
                val items = if (itemsArray != null) parsePaymentItems(itemsArray) else emptyList()
                BridgePaymentRequest(
                    externalReference = externalReference,
                    orderGroupId = orderGroupId,
                    purchaseId = purchaseId,
                    billerCode = billerCode,
                    accountNumber = accountNumber,
                    amountMajor = amountMajor,
                    currency = currency,
                    note = note,
                    items = items
                )
            }.getOrNull()
        }

        internal fun parsePaymentItems(array: JSONArray): List<BridgePaymentItem> = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i)
                if (obj == null) {
                    android.util.Log.w("BridgeController", "Skipping malformed item at index $i")
                    continue
                }
                add(
                    BridgePaymentItem(
                        gameId = obj.optString("gameId"),
                        name = obj.optString("name"),
                        imageUrl = obj.optString("imageUrl").takeIf { it.isNotBlank() },
                        qty = obj.optInt("qty", 1),
                        lineTotal = obj.optString("lineTotal", "0").toDoubleOrNull() ?: 0.0
                    )
                )
            }
        }

        internal fun encodeBridgeUser(user: User): String =
            JSONObject()
                .put("id", user.id)
                .put("name", user.name)
                .put("email", user.email)
                .toString()

        internal fun encodeBridgeBalance(balance: Double): String {
            val minor = kotlin.math.round(balance * 100).toLong()
            return JSONObject()
                .put("currency", "USD")
                .put("balanceMinor", minor)
                .put("balance", balance)
                .toString()
        }

        internal fun encodePaymentSuccess(
            request: BridgePaymentRequest,
            transactionId: String,
            requestId: String
        ): String {
            val data = JSONObject()
                .put("transactionId", transactionId)
                .put("externalReference", request.externalReference)
            return JSONObject()
                .put(
                    "status", JSONObject()
                        .put("code", "SUCCESS")
                        .put("message", "Payment confirmed")
                        .put("requestId", requestId)
                        .put("requestTime", System.currentTimeMillis())
                )
                .put("data", data)
                .toString()
        }

        internal fun failurePayload(code: String, message: String?): String =
            JSONObject()
                .put(
                    "status", JSONObject()
                        .put("code", code)
                        .put("message", message ?: "Unknown error")
                        .put("requestId", "")
                        .put("requestTime", System.currentTimeMillis())
                )
                .put("data", null)
                .toString()
    }
}
