package com.sazconf.campusfix.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.sazconf.campusfix.domain.model.AuthSession
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class PreferencesManagerTest {

    private fun createManager(cipher: TokenCipher = ReversibleCipher()): PreferencesManager {
        val tempFile = File.createTempFile("campusfix_prefs_unit_", ".preferences_pb").apply {
            delete()
            deleteOnExit()
        }
        val store = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            produceFile = { tempFile }
        )
        return PreferencesManager(dataStore = store, tokenCipher = cipher)
    }

    private fun sampleSession() = AuthSession(
        accessToken = "access-abc",
        refreshToken = "refresh-xyz",
        expiresIn = 900L,
        refreshExpiresIn = 604800L,
        user = User(
            id = 42,
            name = "Budi Tech",
            email = "budi@umy.ac.id",
            role = UserRole.TECHNICIAN,
            isActive = true
        )
    )

    @Test
    fun saveUpdateAndClearSession_preservesCategorySyncTimestamp() = runTest {
        val manager = createManager()

        manager.saveSession(sampleSession())
        manager.recordCategorySyncTimestamp(1_760_000_000_000L)

        val restored = manager.authSessionFlow.first()
        assertNotNull(restored)
        assertEquals("access-abc", restored!!.accessToken)
        assertEquals("refresh-xyz", restored.refreshToken)
        assertEquals(UserRole.TECHNICIAN, restored.user.role)
        assertEquals(1_760_000_000_000L, manager.getLastCategorySyncMillis())

        manager.updateTokens(
            accessToken = "access-rotated",
            refreshToken = "refresh-rotated",
            expiresIn = 1200L,
            refreshExpiresIn = 604800L
        )
        assertEquals("access-rotated", manager.getAccessToken())
        assertEquals("refresh-rotated", manager.getRefreshToken())

        // Clearing session wipes auth credentials but retains global category sync timestamp
        manager.clearSession()
        assertNull(manager.authSessionFlow.first())
        assertEquals(1_760_000_000_000L, manager.getLastCategorySyncMillis())
    }

    @Test
    fun corruptedCiphertext_emitsNullSessionSafely() = runTest {
        val failingCipher = object : TokenCipher {
            override fun encrypt(plainText: String): String = "corrupt::$plainText"
            override fun decrypt(encodedCipherText: String): String? = null
        }
        val manager = createManager(cipher = failingCipher)
        manager.saveSession(sampleSession())

        assertNull(manager.authSessionFlow.first())
        assertNull(manager.getAccessToken())
    }

    private class ReversibleCipher : TokenCipher {
        override fun encrypt(plainText: String): String = "cipher::$plainText"
        override fun decrypt(encodedCipherText: String): String? =
            if (encodedCipherText.startsWith("cipher::")) {
                encodedCipherText.removePrefix("cipher::")
            } else {
                null
            }
    }
}
