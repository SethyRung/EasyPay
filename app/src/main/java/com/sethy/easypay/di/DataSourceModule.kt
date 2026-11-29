package com.sethy.easypay.di

import android.content.Context
import com.sethy.easypay.data.api.AuthApi
import com.sethy.easypay.data.auth.AuthSessionNotifier
import com.sethy.easypay.data.auth.OfflineReviewSession
import com.sethy.easypay.data.source.AuthDataSource
import com.sethy.easypay.data.source.MockAuthDataSource
import com.sethy.easypay.data.source.MockDataLoader
import com.sethy.easypay.data.source.MockWalletDataSource
import com.sethy.easypay.data.source.RemoteAuthDataSource
import com.sethy.easypay.data.source.RemoteWalletDataSource
import com.sethy.easypay.data.source.WalletDataSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataSourceModule {

    @Provides
    fun provideWalletDataSource(
        mockWallet: Provider<MockWalletDataSource>,
        remoteWallet: Provider<RemoteWalletDataSource>,
        offlineReview: OfflineReviewSession
    ): WalletDataSource = if (offlineReview.isActive.value) {
        mockWallet.get()
    } else {
        remoteWallet.get()
    }

    @Provides
    @Singleton
    fun provideMockAuthDataSource(@ApplicationContext context: Context): MockAuthDataSource =
        MockAuthDataSource(seed = { MockDataLoader.loadUser(context) })

    @Provides
    @Singleton
    fun provideAuthDataSource(
        authApi: AuthApi,
        authSessionNotifier: AuthSessionNotifier,
        json: Json
    ): AuthDataSource = RemoteAuthDataSource(authApi, authSessionNotifier, json)
}
