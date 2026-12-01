package com.sazconf.campusfix.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "campusfix_prefs")

class PreferencesManager(private val context: Context) {
    companion object {
        val AUTH_TOKEN_KEY = stringPreferencesKey("auth_token")
        val USER_ROLE_KEY = stringPreferencesKey("user_role")
    }
}
