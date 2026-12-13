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
import kotlinx.coroutines.flow.flowOf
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

    // I generate a unique preference key using the user's ID.
    // This prevents different accounts from sharing the same theme preference.
    private fun themeModeKey(userId: String): Preferences.Key<String> {
        return stringPreferencesKey("theme_mode_$userId")
    }

    // This function observes the saved appearance of a specific user.
    fun observeThemeMode(userId: String?): Flow<ThemeMode> {
        // I use the system appearance when no user is logged in.
        if (userId.isNullOrBlank()) {
            return flowOf(ThemeMode.SYSTEM)
        }
        // Retrieves the preference key associated with the user's account.
        val key = themeModeKey(userId)

        return appContext.themeDataStore.data
            // Falls back to default preferences if a storage read error occurs.
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                // Retrieves the theme saved for this particular user.
                val savedMode = preferences[key]
                // Converts the stored string back to a ThemeMode.
                // New users default to the system appearance.
                ThemeMode.entries.find {
                    it.name == savedMode
                } ?: ThemeMode.SYSTEM
            }
    }

    // This function saves the selected appearance for a specific user.
    suspend fun saveThemeMode(
        userId: String,
        themeMode: ThemeMode
    ) {
        // Prevents preferences from being saved without a valid user ID.
        require(userId.isNotBlank()) {
            "User ID cannot be empty."
        }
        // Retrieves the key belonging to the current user.
        val key = themeModeKey(userId)

        appContext.themeDataStore.edit { preferences ->
            // Stores the selected theme without affecting other user accounts.
            preferences[key] = themeMode.name
        }
    }
}