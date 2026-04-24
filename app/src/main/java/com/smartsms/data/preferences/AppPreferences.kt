package com.smartsms.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smartsms_settings")

class AppPreferences(private val context: Context) {

    companion object {
        val KEY_DEFAULT_ALERT_MODE = stringPreferencesKey("default_alert_mode")
        val KEY_AUTO_START = booleanPreferencesKey("auto_start")
        val KEY_HISTORY_RETENTION_DAYS = stringPreferencesKey("history_retention_days")
    }

    val defaultAlertMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_ALERT_MODE] ?: "FLASH"
    }

    val autoStart: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_START] ?: true
    }

    val historyRetentionDays: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_HISTORY_RETENTION_DAYS] ?: "30"
    }

    suspend fun setDefaultAlertMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_ALERT_MODE] = mode
        }
    }

    suspend fun setAutoStart(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_START] = enabled
        }
    }

    suspend fun setHistoryRetentionDays(days: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HISTORY_RETENTION_DAYS] = days
        }
    }
}
