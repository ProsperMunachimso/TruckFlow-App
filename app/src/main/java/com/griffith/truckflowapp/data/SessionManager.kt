package com.griffith.truckflowapp.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.griffith.truckflowapp.model.User
import com.griffith.truckflowapp.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// I use DataStore to store the user's session so they remain
// logged in even after the application is closed.
private val Context.dataStore: DataStore<Preferences> by
preferencesDataStore(name = "session")

// This class represents the details of the currently logged-in user.
data class Session(
    val userId: String,
    val userName: String,
    val role: UserRole
)

// This class manages the user's login session using DataStore.
// It allows me to save, retrieve, validate and clear session details.
class SessionManager(private val context: Context) {

    companion object {

        // Defines the keys used to store the user's session details.
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_USER_ROLE = stringPreferencesKey("user_role")
    }

    // I use Flow to observe changes to the user's session.
    val session: Flow<Session?> = context.dataStore.data.map { prefs ->

        // Returns null if any required session details are missing.
        val id = prefs[KEY_USER_ID] ?: return@map null
        val name = prefs[KEY_USER_NAME] ?: return@map null
        val roleName = prefs[KEY_USER_ROLE] ?: return@map null

        // Checks that the stored role is still valid.
        val role = UserRole.entries.find {
            it.name == roleName
        } ?: return@map null

        // Recreates the session using the stored user details.
        Session(
            userId = id,
            userName = name,
            role = role
        )
    }

    // Saves the user's session after successful authentication.
    suspend fun saveSession(user: User) {
        context.dataStore.edit { prefs ->

            prefs[KEY_USER_ID] = user.id
            prefs[KEY_USER_NAME] = user.name

            // Stores the enum name as a string.
            prefs[KEY_USER_ROLE] = user.role.name
        }
    }

    // Clears the stored session when the user logs out.
    suspend fun clearSession() {
        context.dataStore.edit { it.clear() }
    }

    // Validates the saved session against the users stored in Room.
    suspend fun validateSession(userDao: UserDao): Session? {

        // Retrieves the currently saved session from DataStore.
        val savedSession = session.first()

        // Clears any incomplete or invalid session details.
        if (savedSession == null) {
            clearSession()
            return null
        }

        // Checks whether the user still exists in the Room database.
        val user = userDao.findById(savedSession.userId)

        // Clears the session if the user's account no longer exists.
        if (user == null) {
            clearSession()
            return null
        }

        // I update the saved session if the user's name or role
        // has changed since they last logged in.
        if (savedSession.userName != user.name ||
            savedSession.role != user.role
        ) {
            saveSession(user)
        }

        // Returns the user's current details from Room.
        return Session(
            userId = user.id,
            userName = user.name,
            role = user.role
        )
    }
}