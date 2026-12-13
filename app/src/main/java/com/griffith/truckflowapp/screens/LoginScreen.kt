package com.griffith.truckflowapp.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.data.PasswordHasher
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.data.SessionManager
import com.griffith.truckflowapp.model.UserRole
import com.griffith.truckflowapp.screens.components.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// This screen allows registered users to log into the application.
// I verify their credentials against Room and save their session using DataStore.
// I also reuse the shared authentication components to maintain a consistent design.
@Composable
fun LoginScreen(
    sessionManager: SessionManager,
    onLoginSuccess: (UserRole) -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateBack: () -> Unit
) {
    // I use mutable state to store the user's credentials
    // and update the interface when their input changes.
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // Stores validation errors for each input field separately.
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    // Stores general authentication errors such as incorrect credentials.
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Tracks whether a login attempt is currently in progress.
    var isLoggingIn by remember { mutableStateOf(false) }

    // I use a coroutine scope to perform database and session operations.
    val scope = rememberCoroutineScope()

    // Allows me to remove focus from the input fields when submitting the form.
    val focusManager = LocalFocusManager.current

    // Intercepts the system back action while authentication is in progress.
    // This prevents the user from leaving before the operation finishes.
    BackHandler(enabled = isLoggingIn) {}

    // Validates the user's credentials and creates a login session.
    fun attemptLogin() {

        // Prevents another login attempt if one is already in progress.
        if (isLoggingIn) return

        // Clears errors from previous login attempts.
        emailError = null
        passwordError = null
        errorMessage = null

        // Removes unnecessary spaces and converts the email to lowercase.
        // This matches the email format used during registration.
        val trimmedEmail = email.trim().lowercase()

        // Validates the email before accessing the database.
        emailError = when {
            trimmedEmail.isBlank() -> "Email is required"

            // I use Android's email pattern to check the format of the address.
            !android.util.Patterns.EMAIL_ADDRESS
                .matcher(trimmedEmail).matches() ->
                "Enter a valid email address"

            // No error is returned if the email passes validation.
            else -> null
        }

        // Ensures that the user has entered their password.
        passwordError = if (password.isBlank()) {
            "Password is required"
        } else {
            null
        }

        // Stops the login attempt if either field contains a validation error.
        if (emailError != null || passwordError != null) {
            return
        }

        // Removes focus from the input fields and dismisses the keyboard.
        focusManager.clearFocus()

        // Updates the UI to display the loading state and disable form interactions.
        isLoggingIn = true

        // Captures the password before starting the asynchronous operation.
        val enteredPassword = password

        scope.launch {
            try {
                // Retrieves the registered user from Room using their email address.
                val user = RepositoryProvider.users
                    .findByEmail(trimmedEmail)

                // Stops authentication if no matching account exists.
                if (user == null) {
                    // I use a general error message to avoid revealing
                    // whether an email address is registered.
                    errorMessage = "Incorrect email or password"
                    return@launch
                }

                // Password verification is a computationally expensive operation.
                // I use Dispatchers.Default to prevent it from blocking the main UI thread.
                val passwordOk = withContext(Dispatchers.Default) {

                    // Compares the entered password against the stored hash
                    // using the salt generated during registration.
                    PasswordHasher.verify(
                        enteredPassword,
                        user.salt,
                        user.passwordHash
                    )
                }

                // Prevents access to the application if the password is incorrect.
                if (!passwordOk) {
                    errorMessage = "Incorrect email or password"
                    return@launch
                }

                // Saves the authenticated user's session in DataStore.
                // This allows the user to remain logged in after restarting the application.
                sessionManager.saveSession(user)

                // Passes the authenticated user's role to MainActivity
                // so the appropriate dashboard can be opened.
                onLoginSuccess(user.role)

            } catch (e: CancellationException) {

                // Allows coroutine cancellation to propagate correctly.
                throw e

            } catch (e: Exception) {

                // Displays a friendly error if authentication or session storage fails.
                errorMessage = "Unable to sign in. Please try again."

            } finally {

                // Resets the loading state regardless of whether authentication succeeds or fails.
                isLoggingIn = false
            }
        }
    }

    // I use the shared authentication layout for the background,
    // branding, scrolling behaviour and back navigation.
    AuthLayout(
        onNavigateBack = onNavigateBack,

        // Disables the back arrow during authentication.
        enabled = !isLoggingIn
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Displays the login screen's heading and introductory message.
        AuthHeading(
            title = "Welcome back",
            description = "Sign in to continue your TruckFlow journey."
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Displays the email input using the shared authentication field.
        AuthTextField(
            value = email,

            // Updates the email state whenever the user changes their input.
            onValueChange = {
                email = it

                // Clears previous errors so the user can correct their details.
                emailError = null
                errorMessage = null
            },

            label = "Email address",
            placeholder = "Enter your email",
            icon = Icons.Default.Email,

            // Prevents changes to the email during authentication.
            enabled = !isLoggingIn,

            // Passes the email validation error to the reusable input field.
            error = emailError,

            // Displays a keyboard suitable for entering email addresses.
            keyboardType = KeyboardType.Email,

            // Allows the user to move to the password field using the keyboard.
            imeAction = ImeAction.Next
        )

        // Displays the reusable password field with its visibility toggle.
        AuthPasswordField(
            value = password,

            // Updates the password state and clears previous errors.
            onValueChange = {
                password = it
                passwordError = null
                errorMessage = null
            },

            enabled = !isLoggingIn,
            error = passwordError,

            // Displays the Done action because this is the final input field.
            imeAction = ImeAction.Done,

            // I allow users to submit the form using the keyboard
            // instead of having to press the Sign In button.
            keyboardActions = KeyboardActions(
                onDone = { attemptLogin() }
            )
        )

        // Only displays the general error card when an authentication error exists.
        errorMessage?.let { message ->
            AuthErrorMessage(message)
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Displays the shared authentication button.
        AuthButton(
            text = "Sign In",

            // Changes the button text while the credentials are being verified.
            loadingText = "Signing in...",

            // Passes the current authentication state to control the loading indicator.
            isLoading = isLoggingIn,

            // Starts the login process when the user presses the button.
            onClick = { attemptLogin() }
        )

        // Places the registration prompt and Sign Up button beside each other.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Don't have an account?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Allows new users to navigate to the registration screen.
            TextButton(
                onClick = onNavigateToRegister,

                // Prevents navigation while the login operation is in progress.
                enabled = !isLoggingIn
            ) {
                Text(
                    text = "Sign Up",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Displays information about how the application stores authentication details.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Uses a shield icon to visually represent the authentication information.
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Informs the user that their credentials are stored on the device.
            Text(
                text = "Your credentials are stored locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}