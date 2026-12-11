package com.sethy.easypay.bridge

import com.sethy.easypay.data.model.User
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for JSON payload construction inside [BridgeController].
 *
 * The controller hand-builds JSON that gets parsed by Glitch's WebViewJavascriptBridge.
 * Any failure to escape user-controlled values (name, email, note, externalReference,
 * error message) is a JSON-injection vector. These tests verify that
 * payloads round-trip through [JSONObject] without throwing and preserve
 * the original Unicode/control-character content.
 *
 * The encode/failure-payload helpers are exposed as `internal` on
 * [BridgeController] purely so they can be unit-tested without going
 * through the suspend / WebView plumbing of the public handler flow.
 */
class BridgeJsonEncodingTest {

    @Test
    fun encodeBridgeUser_escapesDoubleQuoteInName() {
        val payload = BridgeController.encodeBridgeUser(
            User(id = "u1", name = """evil"name""", email = "e@x.com")
        )

        val parsed = JSONObject(payload)
        assertEquals("u1", parsed.getString("id"))
        assertEquals("""evil"name""", parsed.getString("name"))
        assertEquals("e@x.com", parsed.getString("email"))
    }

    @Test
    fun encodeBridgeUser_preservesNewlineAndTab() {
        val payload = BridgeController.encodeBridgeUser(
            User(id = "u1", name = "line1\nline2\ttabbed", email = "e@x.com")
        )

        val parsed = JSONObject(payload)
        assertEquals("line1\nline2\ttabbed", parsed.getString("name"))
    }

    @Test
    fun encodeBridgeUser_escapesBackslash() {
        val payload = BridgeController.encodeBridgeUser(
            User(id = "u1", name = """evil\name""", email = "e@x.com")
        )

        val parsed = JSONObject(payload)
        assertEquals("""evil\name""", parsed.getString("name"))
    }

    @Test
    fun encodeBridgeUser_preservesUnicodeAndEmoji() {
        val payload = BridgeController.encodeBridgeUser(
            User(id = "u1", name = "Séthy 🎮 Player", email = "e@x.com")
        )

        val parsed = JSONObject(payload)
        assertEquals("Séthy 🎮 Player", parsed.getString("name"))
    }

    // --- failurePayload (ApiResponse error shape) ---

    @Test
    fun failurePayload_returnsApiResponseErrorShape() {
        val payload = BridgeController.failurePayload(
            code = "INSUFFICIENT_BALANCE",
            message = "Not enough funds"
        )

        val parsed = JSONObject(payload)
        val status = parsed.getJSONObject("status")
        assertEquals("INSUFFICIENT_BALANCE", status.getString("code"))
        assertEquals("Not enough funds", status.getString("message"))
        assertTrue(status.has("requestId"))
        assertTrue(status.has("requestTime"))
        assertNull(parsed.opt("data"))
    }

    @Test
    fun failurePayload_escapesDoubleQuoteInErrorMessage() {
        val payload = BridgeController.failurePayload(
            code = "INTERNAL_ERROR",
            message = """boom "quoted" message"""
        )

        val parsed = JSONObject(payload)
        val message = parsed.getJSONObject("status").getString("message")
        assertEquals("""boom "quoted" message""", message)
    }

    @Test
    fun failurePayload_neutralisesScriptInjectionAttempt() {
        val payload = BridgeController.failurePayload(
            code = "INTERNAL_ERROR",
            message = "</script><script>alert(1)</script>"
        )

        val parsed = JSONObject(payload)
        val message = parsed.getJSONObject("status").getString("message")
        assertEquals("</script><script>alert(1)</script>", message)
    }

    // --- encodePaymentSuccess (ApiResponse success shape) ---

    @Test
    fun encodePaymentSuccess_returnsApiResponseSuccessShape() {
        val request = BridgePaymentRequest(
            externalReference = "order-grp-123",
            orderGroupId = "order-grp-123",
            purchaseId = "purch-456",
            billerCode = "glitch",
            accountNumber = "order-grp-123",
            amountMajor = 12.5,
            currency = "USD",
            note = "order-grp-123",
            items = emptyList()
        )

        val payload = BridgeController.encodePaymentSuccess(
            request = request,
            transactionId = "txn-abc",
            requestId = "req-uuid-001"
        )

        val parsed = JSONObject(payload)
        val status = parsed.getJSONObject("status")
        assertEquals("SUCCESS", status.getString("code"))
        assertEquals("Payment confirmed", status.getString("message"))
        assertEquals("req-uuid-001", status.getString("requestId"))
        assertTrue(status.has("requestTime"))

        val data = parsed.getJSONObject("data")
        assertEquals("txn-abc", data.getString("transactionId"))
        assertEquals("order-grp-123", data.getString("externalReference"))
    }

    @Test
    fun encodePaymentSuccess_escapesExternalReference() {
        val request = BridgePaymentRequest(
            externalReference = """evil"ref\here""",
            orderGroupId = "og-1",
            purchaseId = "p-1",
            billerCode = "glitch",
            accountNumber = "og-1",
            amountMajor = 1.0,
            currency = "USD",
            note = "og-1",
            items = emptyList()
        )

        val payload = BridgeController.encodePaymentSuccess(
            request = request,
            transactionId = """tx"id""",
            requestId = "req-1"
        )

        val parsed = JSONObject(payload)
        val data = parsed.getJSONObject("data")
        assertEquals("""evil"ref\here""", data.getString("externalReference"))
        assertEquals("""tx"id""", data.getString("transactionId"))
    }

    // --- parsePaymentRequest field mapping (Glitch → EasyPay) ---

    private fun glitchPayload(
        externalReference: String = "order-grp-1",
        orderGroupId: String = "order-grp-1",
        purchaseId: String = "purch-1",
        total: String = "12.99",
        currency: String = "USD",
        items: JSONArray? = null,
        merchantCode: String = "glitch-store",
        merchantName: String = "Glitch Store"
    ): String {
        val json = JSONObject()
        json.put("orderGroupId", orderGroupId)
        json.put("purchaseId", purchaseId)
        json.put("currency", currency)
        json.put("total", total)
        json.put("externalReference", externalReference)
        json.put("merchant", JSONObject().put("code", merchantCode).put("name", merchantName))
        if (items != null) json.put("items", items)
        return json.toString()
    }

    private fun glitchItems(vararg items: Triple<String, String, String>): JSONArray {
        val arr = JSONArray()
        for ((gameId, name, lineTotal) in items) {
            arr.put(
                JSONObject()
                    .put("gameId", gameId)
                    .put("name", name)
                    .put("qty", 1)
                    .put("lineTotal", lineTotal)
            )
        }
        return arr
    }

    @Test
    fun parsePaymentRequest_mapsGlitchFieldNames() {
        val raw = glitchPayload(
            total = "29.99",
            items = glitchItems(
                Triple("game-1", "Celeste", "29.99")
            )
        )

        val request = BridgeController.parsePaymentRequest(raw)!!

        assertEquals("order-grp-1", request.externalReference)
        assertEquals("order-grp-1", request.orderGroupId)
        assertEquals("purch-1", request.purchaseId)
        assertEquals(29.99, request.amountMajor, 0.001)
        assertEquals("USD", request.currency)
        assertEquals("glitch-store", request.billerCode)
        assertEquals("order-grp-1", request.accountNumber)
        assertEquals("order-grp-1", request.note)
        assertEquals(1, request.items.size)
        assertEquals("game-1", request.items.first().gameId)
        assertEquals("Celeste", request.items.first().name)
        assertEquals(1, request.items.first().qty)
        assertEquals(29.99, request.items.first().lineTotal, 0.001)
    }

    @Test
    fun parsePaymentRequest_returnsNullWhenExternalReferenceMissing() {
        val raw = JSONObject()
            .put("orderGroupId", "og-1")
            .put("total", "12.99")
            .put("currency", "USD")
            .toString()

        assertNull(BridgeController.parsePaymentRequest(raw))
    }

    @Test
    fun parsePaymentRequest_returnsNullOnEmptyInput() {
        assertNull(BridgeController.parsePaymentRequest(null))
        assertNull(BridgeController.parsePaymentRequest(""))
        assertNull(BridgeController.parsePaymentRequest("   "))
    }

    @Test
    fun parsePaymentRequest_defaultsOrderGroupIdToExternalReference() {
        val raw = JSONObject()
            .put("externalReference", "ref-abc")
            .put("total", "5.00")
            .put("currency", "USD")
            .put("merchant", JSONObject().put("code", "glitch-store").put("name", "Glitch"))
            .toString()

        val request = BridgeController.parsePaymentRequest(raw)

        assertEquals("ref-abc", request?.externalReference)
        assertEquals("ref-abc", request?.orderGroupId)
        assertEquals("ref-abc", request?.accountNumber)
        assertEquals("ref-abc", request?.note)
    }

    @Test
    fun parsePaymentRequest_defaultsBillerCodeToGlitchStoreWhenMerchantMissing() {
        val raw = JSONObject()
            .put("externalReference", "ref-no-merchant")
            .put("total", "5.00")
            .put("currency", "USD")
            .toString()

        val request = BridgeController.parsePaymentRequest(raw)

        assertEquals("glitch-store", request?.billerCode)
    }

    @Test
    fun parsePaymentRequest_defaultsBillerCodeToGlitchStoreWhenMerchantCodeBlank() {
        val raw = JSONObject()
            .put("externalReference", "ref-blank-code")
            .put("total", "5.00")
            .put("currency", "USD")
            .put("merchant", JSONObject().put("code", "   ").put("name", "Glitch"))
            .toString()

        val request = BridgeController.parsePaymentRequest(raw)

        assertEquals("glitch-store", request?.billerCode)
    }

    // --- round-trip: parse → encode ---

    @Test
    fun roundTrip_parseThenEncode_preservesExternalReference() {
        val raw = glitchPayload(
            externalReference = "rt-ref-001",
            total = "9.99",
            items = glitchItems(Triple("g1", "Game One", "9.99"))
        )

        val request = BridgeController.parsePaymentRequest(raw)!!
        val encoded = BridgeController.encodePaymentSuccess(
            request = request,
            transactionId = "txn-rt-1",
            requestId = "req-rt-1"
        )

        val parsed = JSONObject(encoded)
        assertEquals("SUCCESS", parsed.getJSONObject("status").getString("code"))
        assertEquals("rt-ref-001", parsed.getJSONObject("data").getString("externalReference"))
        assertEquals("txn-rt-1", parsed.getJSONObject("data").getString("transactionId"))
    }

    // --- helpers ---

    private fun newBridgeController(): BridgeController {
        return BridgeController(
            getCurrentUser = com.sethy.easypay.domain.usecase.GetCurrentUserUseCase(mock()),
            getBalance = com.sethy.easypay.domain.usecase.GetBalanceUseCase(mock()),
            payBill = com.sethy.easypay.domain.usecase.PayBillUseCase(mock()),
            topUp = com.sethy.easypay.domain.usecase.TopUpUseCase(mock()),
            handlerFactory = mock()
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> mock(): T = org.mockito.kotlin.mock()
}