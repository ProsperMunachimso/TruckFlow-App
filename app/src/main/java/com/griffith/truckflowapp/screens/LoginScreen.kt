package com.griffith.truckflowapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.data.PasswordHasher
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.data.SessionManager
import com.griffith.truckflowapp.model.UserRole
import kotlinx.coroutines.launch

// This screen allows registered users to log into the application.
// I verify their credentials against Room and save their session using DataStore.
@Composable
fun LoginScreen(
    sessionManager: SessionManager,
    onLoginSuccess: (UserRole) -> Unit,
    onNavigateToRegister: () -> Unit
) {

    // Stores the user's login details and the current state of the form.
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoggingIn by remember { mutableStateOf(false) }

    // I use a coroutine scope to perform database and session operations.
    val scope = rememberCoroutineScope()

    // Validates the user's credentials and creates a login session.
    fun attemptLogin() {
        errorMessage = null

        // Checks that both fields have been completed.
        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Email and password are required"
            return
        }

        isLoggingIn = true

        scope.launch {

            // Retrieves the user from Room using their email address.
            val user = RepositoryProvider.users.findByEmail(email.trim().lowercase())

            if (user == null) {
                errorMessage = "No account with that email"
                isLoggingIn = false
                return@launch
            }

            // Verifies the entered password using the user's stored salt and hash.
            val passwordOk = PasswordHasher.verify(password, user.salt, user.passwordHash)

            if (!passwordOk) {
                errorMessage = "Incorrect password"
                isLoggingIn = false
                return@launch
            }

            // Saves the session so the user remains logged in after restarting the app.
            sessionManager.saveSession(user)
            isLoggingIn = false

            // Navigates to the dashboard associated with the user's role.
            onLoginSuccess(user.role)
        }
    }

    // Displays the login form in the centre of the screen.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "TruckFlow",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Sign in to continue",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Email input field with an email-specific keyboard.
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Hides the password characters while the user is typing.
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        // Displays an error message if the login attempt fails.
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Disables the button while a login attempt is in progress.
        Button(
            onClick = { attemptLogin() },
            enabled = !isLoggingIn,
            modifier = Modifier.fillMaxWidth()
        ) {

            // Displays a loading indicator while verifying the user's credentials.
            if (isLoggingIn) {
                CircularProgressIndicator(modifier = Modifier.height(20.dp))
            } else {
                Text("Sign In")
            }
        }

        // Allows new users to navigate to the registration screen.
        TextButton(onClick = onNavigateToRegister) {
            Text("Don't have an account? Register")
        }
    }
}