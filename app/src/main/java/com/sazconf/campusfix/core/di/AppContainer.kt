package com.sazconf.campusfix.core.di

import android.content.Context
import com.sazconf.campusfix.core.network.AuthInterceptor
import com.sazconf.campusfix.core.network.NetworkClient
import com.sazconf.campusfix.core.network.TokenAuthenticator
import com.sazconf.campusfix.data.local.PreferencesManager
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.data.repository.AuthRepositoryImpl
import com.sazconf.campusfix.domain.repository.AuthRepository

class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val preferencesManager: PreferencesManager by lazy {
        PreferencesManager(appContext)
    }

    private val unauthenticatedOkHttpClient by lazy {
        NetworkClient.createOkHttpClient()
    }

    private val refreshApiService: ApiService by lazy {
        NetworkClient.createService(
            serviceClass = ApiService::class.java,
            okHttpClient = unauthenticatedOkHttpClient
        )
    }

    private val authenticatedOkHttpClient by lazy {
        NetworkClient.createOkHttpClient(
            authInterceptor = AuthInterceptor(preferencesManager),
            tokenAuthenticator = TokenAuthenticator(
                preferencesManager = preferencesManager,
                refreshApiService = refreshApiService
            )
        )
    }

    val apiService: ApiService by lazy {
        NetworkClient.createService(
            serviceClass = ApiService::class.java,
            okHttpClient = authenticatedOkHttpClient
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            apiService = apiService,
            preferencesManager = preferencesManager
        )
    }
}
