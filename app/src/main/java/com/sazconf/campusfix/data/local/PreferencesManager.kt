package com.sazconf.campusfix.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sazconf.campusfix.domain.model.AuthSession
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "campusfix_prefs")

class PreferencesManager(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher = CryptoManager()
) {
    constructor(context: Context, tokenCipher: TokenCipher = CryptoManager()) : this(
        dataStore = context.applicationContext.dataStore,
        tokenCipher = tokenCipher
    )

    private val safePreferencesFlow: Flow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val authSessionFlow: Flow<AuthSession?> = safePreferencesFlow.map { prefs ->
        val encryptedAccess = prefs[AUTH_TOKEN_KEY] ?: return@map null
        val encryptedRefresh = prefs[REFRESH_TOKEN_KEY] ?: return@map null
        val userId = prefs[USER_ID_KEY] ?: return@map null
        val userName = prefs[USER_NAME_KEY] ?: return@map null
        val userEmail = prefs[USER_EMAIL_KEY] ?: return@map null
        val role = UserRole.fromApiValue(prefs[USER_ROLE_KEY]) ?: return@map null

        val accessToken = tokenCipher.decrypt(encryptedAccess) ?: return@map null
        val refreshToken = tokenCipher.decrypt(encryptedRefresh) ?: return@map null
        if (accessToken.isBlank() || refreshToken.isBlank()) return@map null

        AuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresIn = prefs[ACCESS_EXPIRES_IN_KEY] ?: 900L,
            refreshExpiresIn = prefs[REFRESH_EXPIRES_IN_KEY] ?: 604800L,
            user = User(
                id = userId,
                name = userName,
                email = userEmail,
                role = role,
                isActive = prefs[USER_ACTIVE_KEY] ?: true
            )
        )
    }

    val accessTokenFlow: Flow<String?> = authSessionFlow.map { it?.accessToken }

    val userRoleFlow: Flow<UserRole?> = authSessionFlow.map { it?.user?.role }

    val lastCategorySyncMillisFlow: Flow<Long?> = safePreferencesFlow.map { prefs ->
        prefs[CATEGORIES_LAST_SYNCED_AT_KEY]
    }

    suspend fun saveSession(session: AuthSession) {
        val encryptedAccess = tokenCipher.encrypt(session.accessToken)
        val encryptedRefresh = tokenCipher.encrypt(session.refreshToken)

        dataStore.edit { prefs ->
            prefs[AUTH_TOKEN_KEY] = encryptedAccess
            prefs[REFRESH_TOKEN_KEY] = encryptedRefresh
            prefs[USER_ID_KEY] = session.user.id
            prefs[USER_NAME_KEY] = session.user.name
            prefs[USER_EMAIL_KEY] = session.user.email
            prefs[USER_ROLE_KEY] = session.user.role.name
            prefs[USER_ACTIVE_KEY] = session.user.isActive
            prefs[ACCESS_EXPIRES_IN_KEY] = session.expiresIn
            prefs[REFRESH_EXPIRES_IN_KEY] = session.refreshExpiresIn
        }
    }

    suspend fun updateTokens(
        accessToken: String,
        refreshToken: String,
        expiresIn: Long,
        refreshExpiresIn: Long
    ) {
        val encryptedAccess = tokenCipher.encrypt(accessToken)
        val encryptedRefresh = tokenCipher.encrypt(refreshToken)

        dataStore.edit { prefs ->
            prefs[AUTH_TOKEN_KEY] = encryptedAccess
            prefs[REFRESH_TOKEN_KEY] = encryptedRefresh
            prefs[ACCESS_EXPIRES_IN_KEY] = expiresIn
            prefs[REFRESH_EXPIRES_IN_KEY] = refreshExpiresIn
        }
    }

    suspend fun getAccessToken(): String? = authSessionFlow.first()?.accessToken

    suspend fun getRefreshToken(): String? = authSessionFlow.first()?.refreshToken

    suspend fun clearSession() {
        dataStore.edit { prefs ->
            prefs.remove(AUTH_TOKEN_KEY)
            prefs.remove(REFRESH_TOKEN_KEY)
            prefs.remove(USER_ID_KEY)
            prefs.remove(USER_NAME_KEY)
            prefs.remove(USER_EMAIL_KEY)
            prefs.remove(USER_ROLE_KEY)
            prefs.remove(USER_ACTIVE_KEY)
            prefs.remove(ACCESS_EXPIRES_IN_KEY)
            prefs.remove(REFRESH_EXPIRES_IN_KEY)
        }
    }

    suspend fun recordCategorySyncTimestamp(timestampMillis: Long) {
        dataStore.edit { prefs ->
            prefs[CATEGORIES_LAST_SYNCED_AT_KEY] = timestampMillis
        }
    }

    suspend fun getLastCategorySyncMillis(): Long? = lastCategorySyncMillisFlow.first()

    companion object {
        val AUTH_TOKEN_KEY = stringPreferencesKey("auth_token")
        val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        val USER_ID_KEY = intPreferencesKey("user_id")
        val USER_NAME_KEY = stringPreferencesKey("user_name")
        val USER_EMAIL_KEY = stringPreferencesKey("user_email")
        val USER_ROLE_KEY = stringPreferencesKey("user_role")
        val USER_ACTIVE_KEY = booleanPreferencesKey("user_active")
        val ACCESS_EXPIRES_IN_KEY = longPreferencesKey("access_expires_in")
        val REFRESH_EXPIRES_IN_KEY = longPreferencesKey("refresh_expires_in")
        val CATEGORIES_LAST_SYNCED_AT_KEY = longPreferencesKey("categories_last_synced_at_ms")
    }
}
