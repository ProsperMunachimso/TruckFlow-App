package com.griffith.truckflowapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import com.griffith.truckflowapp.data.IdGenerator
import com.griffith.truckflowapp.data.PasswordHasher
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.data.SessionManager
import com.griffith.truckflowapp.model.User
import com.griffith.truckflowapp.model.UserRole
import kotlinx.coroutines.launch

// This screen allows new users to register and select their preferred role.
// I store their details in Room and create a session after successful registration.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    sessionManager: SessionManager,
    onRegisterSuccess: (UserRole) -> Unit,
    onNavigateToLogin: () -> Unit
) {

    // I use remember and mutableStateOf to retain the form values
    // and update the UI when the user enters new details.
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Sets Client as the default role during registration.
    var selectedRole by remember { mutableStateOf(UserRole.CLIENT) }

    // Controls whether the role dropdown is open or closed.
    var roleDropdownExpanded by remember { mutableStateOf(false) }

    // Stores any validation or registration errors.
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Tracks whether a registration attempt is currently in progress.
    var isRegistering by remember { mutableStateOf(false) }

    // I use a coroutine scope to perform suspend functions
    // such as database and DataStore operations.
    val scope = rememberCoroutineScope()

    // Validates the registration details and creates a new user account.
    fun attemptRegister() {

        // Clears any error from a previous registration attempt.
        errorMessage = null

        // Removes unnecessary spaces and converts the email to lowercase.
        // This keeps email addresses consistent during registration and login.
        val trimmedEmail = email.trim().lowercase()

        // Validates the form before performing any database operations.
        when {

            // Ensures the user has entered their name.
            name.isBlank() -> {
                errorMessage = "Name is required"
                return
            }

            // Ensures an email address has been provided.
            trimmedEmail.isBlank() -> {
                errorMessage = "Email is required"
                return
            }

            // Performs a basic check on the email format.
            !trimmedEmail.contains("@") -> {
                errorMessage = "Enter a valid email"
                return
            }

            // Enforces the minimum password length.
            password.length < 6 -> {
                errorMessage = "Password must be at least 6 characters"
                return
            }

            // Ensures both passwords match before creating the account.
            password != confirmPassword -> {
                errorMessage = "Passwords do not match"
                return
            }
        }

        // Updates the registration state after validation succeeds.
        isRegistering = true

        scope.launch {

            // Checks Room for an existing account with the same email.
            val existing = RepositoryProvider.users.findByEmail(trimmedEmail)

            // Prevents duplicate registration and displays a friendly error.
            // The unique email index in Room also prevents duplicate accounts.
            if (existing != null) {
                errorMessage = "An account with that email already exists"
                isRegistering = false
                return@launch
            }

            // Generates a unique random salt for the user's password.
            val salt = PasswordHasher.generateSalt()

            // I hash the password using PBKDF2 and the generated salt
            // so the original password is never stored in the database.
            val hash = PasswordHasher.hash(password, salt)

            // Creates a new User object using the validated details.
            val newUser = User(

                // Generates a unique ID instead of using an incrementing counter.
                id = IdGenerator.newUserId(),

                email = trimmedEmail,
                name = name.trim(),

                // Stores the hash and salt for future password verification.
                passwordHash = hash,
                salt = salt,

                // Stores the role that determines which dashboard the user can access.
                role = selectedRole
            )

            // Saves the new user permanently in the local Room database.
            RepositoryProvider.users.insert(newUser)

            // I automatically log the user in by saving their session in DataStore.
            // This allows them to remain logged in after restarting the application.
            sessionManager.saveSession(newUser)

            // Marks the registration process as complete.
            isRegistering = false

            // Passes the selected role to the navigation callback
            // so the appropriate dashboard can be opened.
            onRegisterSuccess(selectedRole)
        }
    }

    // Displays the registration form in a vertical layout.
    Column(
        modifier = Modifier
            .fillMaxSize()

            // Allows the user to scroll through the form on smaller screens.
            .verticalScroll(rememberScrollState())
            .padding(24.dp),

        // Centres the registration form on the screen.
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // Registration screen heading.
        Text(
            text = "Create Account",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Join TruckFlow",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Allows the user to enter their full name.
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it

                // Clears the error when the user updates their input.
                errorMessage = null
            },
            label = { Text("Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Allows the user to enter the email they will use during login.
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                errorMessage = null
            },
            label = { Text("Email") },
            singleLine = true,

            // Displays a keyboard suited to entering email addresses.
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Allows the user to create a password for their account.
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                errorMessage = null
            },
            label = { Text("Password (min 6 characters)") },
            singleLine = true,

            // Hides the password characters while the user is typing.
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Allows the user to confirm their password to avoid typing mistakes.
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                errorMessage = null
            },
            label = { Text("Confirm Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // I use a dropdown menu to allow users to select one of the three roles.
        ExposedDropdownMenuBox(
            expanded = roleDropdownExpanded,

            // Updates the dropdown state when the user interacts with it.
            onExpandedChange = { roleDropdownExpanded = it }
        ) {
            OutlinedTextField(

                // Converts the selected UserRole enum into a readable label.
                value = when (selectedRole) {
                    UserRole.CLIENT -> "Client"
                    UserRole.OWNER -> "Truck Owner"
                    UserRole.LABOURER -> "Labourer"
                },
                onValueChange = { },

                // Prevents users from manually entering an unsupported role.
                readOnly = true,
                label = { Text("Role") },

                // Displays an arrow indicating whether the dropdown is expanded.
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(
                        expanded = roleDropdownExpanded
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()

                    // Anchors the dropdown menu to the role input field.
                    .menuAnchor(
                        androidx.compose.material3.MenuAnchorType.PrimaryNotEditable
                    )
            )

            ExposedDropdownMenu(
                expanded = roleDropdownExpanded,

                // Closes the dropdown when the user dismisses it.
                onDismissRequest = { roleDropdownExpanded = false }
            ) {

                // Maps each supported role to its corresponding display label.
                listOf(
                    UserRole.CLIENT to "Client",
                    UserRole.OWNER to "Truck Owner",
                    UserRole.LABOURER to "Labourer"
                ).forEach { (role, label) ->

                    // Creates a selectable menu item for each role.
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {

                            // Stores the selected role and closes the dropdown.
                            selectedRole = role
                            roleDropdownExpanded = false
                        }
                    )
                }
            }
        }

        // Only displays the error message when a validation error exists.
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodySmall,

                // Uses the theme's error colour to distinguish validation messages.
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Starts the registration process when the user presses the button.
        Button(
            onClick = { attemptRegister() },

            // Prevents multiple registration attempts at the same time.
            enabled = !isRegistering,
            modifier = Modifier.fillMaxWidth()
        ) {

            // Changes the button text to indicate registration progress.
            Text(if (isRegistering) "Creating account…" else "Register")
        }

        // Allows users who already have an account to return to the login screen.
        TextButton(onClick = onNavigateToLogin) {
            Text("Already have an account? Sign in")
        }
    }
}