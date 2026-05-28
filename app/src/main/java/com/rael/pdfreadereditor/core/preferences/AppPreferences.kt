package com.rael.pdfreadereditor.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_preferences")

class AppPreferences(private val context: Context) {

    private object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode")        // SYSTEM | LIGHT | DARK
        val REMEMBER_LAST_PAGE = booleanPreferencesKey("remember_last_page")
        val DEFAULT_RENDER_QUALITY = stringPreferencesKey("render_quality")  // NORMAL | HIGH
        val KEEP_HISTORY = booleanPreferencesKey("keep_history")
    }

    val darkMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: "SYSTEM"
    }

    val rememberLastPage: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.REMEMBER_LAST_PAGE] ?: true
    }

    val renderQuality: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_RENDER_QUALITY] ?: "NORMAL"
    }

    val keepHistory: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEEP_HISTORY] ?: true
    }

    suspend fun setDarkMode(value: String) {
        context.dataStore.edit { it[Keys.DARK_MODE] = value }
    }

    suspend fun setRememberLastPage(value: Boolean) {
        context.dataStore.edit { it[Keys.REMEMBER_LAST_PAGE] = value }
    }

    suspend fun setRenderQuality(value: String) {
        context.dataStore.edit { it[Keys.DEFAULT_RENDER_QUALITY] = value }
    }

    suspend fun setKeepHistory(value: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_HISTORY] = value }
    }
}
