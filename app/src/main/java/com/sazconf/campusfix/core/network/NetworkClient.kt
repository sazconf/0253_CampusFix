package com.sazconf.campusfix.core.network

import com.sazconf.campusfix.BuildConfig
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClient {
    val baseUrl: String = BuildConfig.API_BASE_URL

    fun createOkHttpClient(
        authInterceptor: Interceptor? = null,
        tokenAuthenticator: Authenticator? = null
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)

        if (authInterceptor != null) {
            builder.addInterceptor(authInterceptor)
        }
        if (tokenAuthenticator != null) {
            builder.authenticator(tokenAuthenticator)
        }

        builder.addInterceptor(HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        })

        return builder.build()
    }

    fun <T> createService(
        serviceClass: Class<T>,
        okHttpClient: OkHttpClient,
        apiBaseUrl: String = baseUrl
    ): T {
        return Retrofit.Builder()
            .baseUrl(apiBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(serviceClass)
    }
}
