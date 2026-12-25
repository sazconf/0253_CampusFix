package com.sazconf.campusfix.core.di

import android.content.Context
import com.sazconf.campusfix.core.network.AndroidConnectivityMonitor
import com.sazconf.campusfix.core.network.AuthInterceptor
import com.sazconf.campusfix.core.network.ConnectivityMonitor
import com.sazconf.campusfix.core.network.NetworkClient
import com.sazconf.campusfix.core.network.TokenAuthenticator
import com.sazconf.campusfix.data.local.AppPrivatePhotoStorage
import com.sazconf.campusfix.data.local.CampusFixSqliteHelper
import com.sazconf.campusfix.data.local.CategoryLocalDataSource
import com.sazconf.campusfix.data.local.DraftLocalDataSource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.data.local.PreferencesManager
import com.sazconf.campusfix.data.local.SqliteCategoryLocalDataSource
import com.sazconf.campusfix.data.local.SqliteDraftLocalDataSource
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.data.repository.AuthRepositoryImpl
import com.sazconf.campusfix.data.repository.CategoryRepositoryImpl
import com.sazconf.campusfix.data.repository.ComplaintRepositoryImpl
import com.sazconf.campusfix.data.repository.DraftRepositoryImpl
import com.sazconf.campusfix.data.repository.NotificationRepositoryImpl
import com.sazconf.campusfix.data.repository.TechnicianRepositoryImpl
import com.sazconf.campusfix.data.repository.UserRepositoryImpl
import com.sazconf.campusfix.data.sync.OfflineSyncManager
import com.sazconf.campusfix.domain.repository.AuthRepository
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.DraftRepository
import com.sazconf.campusfix.domain.repository.NotificationRepository
import com.sazconf.campusfix.domain.repository.TechnicianRepository
import com.sazconf.campusfix.domain.repository.UserRepository

class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val connectivityMonitor: ConnectivityMonitor by lazy {
        AndroidConnectivityMonitor(appContext)
    }

    val preferencesManager: PreferencesManager by lazy {
        PreferencesManager(appContext)
    }

    private val sqliteHelper: CampusFixSqliteHelper by lazy {
        CampusFixSqliteHelper(appContext)
    }

    private val categoryLocalDataSource: CategoryLocalDataSource by lazy {
        SqliteCategoryLocalDataSource(sqliteHelper)
    }

    private val draftLocalDataSource: DraftLocalDataSource by lazy {
        SqliteDraftLocalDataSource(sqliteHelper)
    }

    val localPhotoStorage: LocalPhotoStorage by lazy {
        AppPrivatePhotoStorage(appContext)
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

    val categoryRepository: CategoryRepository by lazy {
        CategoryRepositoryImpl(
            apiService = apiService,
            localDataSource = categoryLocalDataSource,
            onCategoriesSynced = { timestamp ->
                preferencesManager.recordCategorySyncTimestamp(timestamp)
            }
        )
    }

    val complaintRepository: ComplaintRepository by lazy {
        ComplaintRepositoryImpl(
            apiService = apiService,
            localPhotoStorage = localPhotoStorage
        )
    }

    val draftRepository: DraftRepository by lazy {
        DraftRepositoryImpl(
            draftLocalDataSource = draftLocalDataSource,
            categoryLocalDataSource = categoryLocalDataSource,
            complaintRepository = complaintRepository,
            localPhotoStorage = localPhotoStorage
        )
    }

    val notificationRepository: NotificationRepository by lazy {
        NotificationRepositoryImpl(apiService = apiService)
    }

    val userRepository: UserRepository by lazy {
        UserRepositoryImpl(apiService = apiService)
    }

    val technicianRepository: TechnicianRepository by lazy {
        TechnicianRepositoryImpl(
            apiService = apiService,
            localPhotoStorage = localPhotoStorage
        )
    }

    val offlineSyncManager: OfflineSyncManager by lazy {
        OfflineSyncManager(
            connectivityMonitor = connectivityMonitor,
            categoryRepository = categoryRepository,
            draftRepository = draftRepository,
            draftLocalDataSource = draftLocalDataSource,
            localPhotoStorage = localPhotoStorage
        )
    }
}
