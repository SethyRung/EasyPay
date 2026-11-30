package com.sethy.easypay.navigation

import android.net.Uri

sealed class Route(val route: String) {
    data object Onboarding : Route("onboarding")
    data object Login : Route("login")
    data object Signup : Route("signup")
    data object Home : Route("home")
    data object Notifications : Route("notifications")
    data object Profile : Route("profile")
    data object Store : Route("store")
    data object TopUp : Route("topUp")
    data object BridgeEventLog : Route("bridgeEventLog")

    data object SendMoney : Route("sendMoney")

    data object TransferSuccess :
        Route("transferSuccess?recipientPhone={recipientPhone}&amount={amount}&feeMinor={feeMinor}&totalDebitMinor={totalDebitMinor}") {
        fun create(recipientPhone: String, amount: Double, feeMinor: Long, totalDebitMinor: Long) =
            "transferSuccess?recipientPhone=${Uri.encode(recipientPhone)}&amount=$amount&feeMinor=$feeMinor&totalDebitMinor=$totalDebitMinor"
    }

    data object TransactionDetail : Route("transactionDetail/{id}") {
        fun create(id: String) = "transactionDetail/$id"
    }

    data object Settings : Route("settings")
    data object Calendar : Route("calendar")
}
