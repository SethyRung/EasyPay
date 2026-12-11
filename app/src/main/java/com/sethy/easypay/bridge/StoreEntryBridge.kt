package com.sethy.easypay.bridge

import com.sethy.easypay.BuildConfig
import com.sethy.easypay.data.auth.OfflineReviewSession
import com.sethy.easypay.data.source.WalletDataSource
import com.sethy.easypay.di.GlitchHost
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class StoreEntryBridge @Inject constructor(
    private val walletDataSource: Provider<WalletDataSource>,
    @param:GlitchHost private val glitchHost: String,
    private val offlineReview: OfflineReviewSession
) {

    suspend fun openStore(): Result<BridgeConsumeHandle> {
        if (offlineReview.isActive.value) {
            return Result.success(
                BridgeConsumeHandle(BuildConfig.OFFLINE_REVIEW_STORE_URL, ByteArray(0))
            )
        }

        return walletDataSource.get().issueBridgeTicket().mapCatching { ticket ->
            BridgeConsumeHandle(
                consumeUrl = "$glitchHost/api/bridge/consume",
                postBody = ("ticket=" + URLEncoder.encode(ticket, "UTF-8"))
                    .toByteArray(Charsets.UTF_8),
            )
        }
    }
}

data class BridgeConsumeHandle(
    val consumeUrl: String,
    val postBody: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BridgeConsumeHandle) return false
        return consumeUrl == other.consumeUrl && postBody.contentEquals(other.postBody)
    }

    override fun hashCode(): Int {
        var result = consumeUrl.hashCode()
        result = 31 * result + postBody.contentHashCode()
        return result
    }
}
