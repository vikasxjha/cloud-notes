package com.vikas.cloudnotes.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.vikas.cloudnotes.utils.AppLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class ThemeDataStore(private val context: Context) {

    companion object {
        private val DARK_THEME_KEY = booleanPreferencesKey("dark_theme")
        private const val TAG = "ThemeDataStore"
    }

    init {
        AppLogger.d(TAG, "ThemeDataStore initialized")
    }

    val isDarkTheme: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            val isDark = preferences[DARK_THEME_KEY] ?: false
            AppLogger.v(TAG, "Theme preference read: isDark=$isDark")
            isDark
        }

    suspend fun toggleTheme() {
        AppLogger.logMethodEntry(TAG, "toggleTheme")

        try {
            context.dataStore.edit { preferences ->
                val currentTheme = preferences[DARK_THEME_KEY] ?: false
                val newTheme = !currentTheme

                AppLogger.d(TAG, "Toggling theme: $currentTheme -> $newTheme")
                preferences[DARK_THEME_KEY] = newTheme

                AppLogger.logUI(TAG, "Theme toggled", "newTheme=${if (newTheme) "DARK" else "LIGHT"}")
            }

            AppLogger.logMethodExit(TAG, "toggleTheme", "Success")
        } catch (e: Exception) {
            AppLogger.e(TAG, "Error toggling theme", e)
            throw e
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        AppLogger.logMethodEntry(TAG, "setDarkTheme", "isDark" to isDark)

        try {
            context.dataStore.edit { preferences ->
                AppLogger.d(TAG, "Setting theme preference: isDark=$isDark")
                preferences[DARK_THEME_KEY] = isDark

                AppLogger.logUI(TAG, "Theme set", "theme=${if (isDark) "DARK" else "LIGHT"}")
            }

            AppLogger.logMethodExit(TAG, "setDarkTheme", "Success")
        } catch (e: Exception) {
            AppLogger.e(TAG, "Error setting theme preference", e)
            throw e
        }
    }
}
