package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "privacy_lab_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val CORRELATION_WINDOW_SEC = intPreferencesKey("correlation_window_sec")
        val DEMO_INITIALIZED = booleanPreferencesKey("demo_initialized")
    }

    val languageCodeFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE_CODE] ?: "ar"
    }

    val correlationWindowSecFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.CORRELATION_WINDOW_SEC] ?: 180
    }

    val demoInitializedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEMO_INITIALIZED] ?: false
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = if (code == "en") "en" else "ar"
        }
    }

    suspend fun setCorrelationWindowSec(seconds: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CORRELATION_WINDOW_SEC] = seconds.coerceIn(30, 3600)
        }
    }

    suspend fun setDemoInitialized(initialized: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEMO_INITIALIZED] = initialized
        }
    }
}
