package com.sethy.easypay.data.auth

import com.sethy.easypay.BuildConfig
import com.sethy.easypay.data.source.MockAuthDataSource
import com.sethy.easypay.data.source.MockWalletDataSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class OfflineReviewSession @Inject constructor(
    private val auth: Provider<MockAuthDataSource>,
    private val wallet: Provider<MockWalletDataSource>
) {
    private val active = MutableStateFlow(false)
    val isActive = active.asStateFlow()

    suspend fun open(): Result<Unit> {
        check(BuildConfig.DEBUG)
        return try {
            val account = auth.get().loginSeededAccount().getOrThrow()
            val reviewWallet = wallet.get()
            reviewWallet.resetDemo()
            reviewWallet.setCurrentUser(account.user)
            active.value = true
            Result.success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    fun close() {
        active.value = false
    }
}
