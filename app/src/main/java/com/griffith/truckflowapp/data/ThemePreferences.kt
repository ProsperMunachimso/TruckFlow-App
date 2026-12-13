package com.griffith.truckflowapp.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.griffith.truckflowapp.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// I use a separate DataStore to store the application's appearance preferences.
// This allows the selected theme to remain saved even after logout.
private val Context.themeDataStore: DataStore<Preferences> by
preferencesDataStore(name = "theme_preferences")

// This class manages the user's selected theme preference.
class ThemePreferences(context: Context) {
    // Uses the application context to avoid retaining an Activity reference.
    private val appContext = context.applicationContext
    companion object {
        // Defines the key used to store the selected theme mode.
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }

    // I use Flow to observe changes to the saved theme preference.
    val themeMode: Flow<ThemeMode> = appContext.themeDataStore.data

        // Falls back to default preferences if a storage read error occurs.
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            // Retrieves the stored theme mode.
            val savedMode = preferences[KEY_THEME_MODE]

            // Converts the stored string back to a ThemeMode.
            // System mode is used if no valid preference exists.
            ThemeMode.entries.find {
                it.name == savedMode
            } ?: ThemeMode.SYSTEM
        }

    // Saves the selected theme whenever the user changes their preference.
    suspend fun saveThemeMode(themeMode: ThemeMode) {
        appContext.themeDataStore.edit { preferences ->
            // Stores the enum name so it can be retrieved after restarting the app.
            preferences[KEY_THEME_MODE] = themeMode.name
        }
    }
}