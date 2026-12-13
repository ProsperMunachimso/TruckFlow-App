package com.griffith.truckflowapp.screens

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.data.IdGenerator
import com.griffith.truckflowapp.data.PasswordHasher
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.data.SessionManager
import com.griffith.truckflowapp.model.User
import com.griffith.truckflowapp.model.UserRole
import com.griffith.truckflowapp.screens.components.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// This screen allows new users to create an account and select their preferred role.
// I store their details in Room and create a session after successful registration.
@Composable
fun RegisterScreen(
    sessionManager: SessionManager,
    onRegisterSuccess: (UserRole) -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateBack: () -> Unit
) {
    // Stores the user's registration details during recomposition.
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Sets Client as the default role during registration.
    var selectedRole by remember {
        mutableStateOf(UserRole.CLIENT)
    }

    // Stores individual validation errors for each input field.
    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember {
        mutableStateOf<String?>(null)
    }

    // Stores general errors that occur during registration.
    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    // Tracks whether a registration attempt is in progress.
    var isRegistering by remember {
        mutableStateOf(false)
    }

    // I use a coroutine scope to perform database and session operations.
    val scope = rememberCoroutineScope()

    // Allows me to dismiss the keyboard when the form is submitted.
    val focusManager = LocalFocusManager.current

    // Prevents the user from leaving during a registration operation.
    BackHandler(enabled = isRegistering) {}

    // Validates the registration details and creates a new user account.
    fun attemptRegister() {

        // Prevents multiple registration attempts at the same time.
        if (isRegistering) return

        // Clears errors from previous registration attempts.
        nameError = null
        emailError = null
        passwordError = null
        confirmPasswordError = null
        errorMessage = null

        // Normalises the user's details before validation and storage.
        val trimmedName = name.trim()
        val trimmedEmail = email.trim().lowercase()

        // Ensures the user has entered their name.
        nameError = if (trimmedName.isBlank()) {
            "Name is required"
        } else {
            null
        }

        // I use Android's email pattern to validate the email address.
        emailError = when {
            trimmedEmail.isBlank() ->
                "Email is required"

            !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() ->
                "Enter a valid email address"

            else -> null
        }

        // Checks that the password meets the minimum length requirement.
        passwordError = when {
            password.isBlank() ->
                "Password is required"

            password.length < 6 ->
                "Password must be at least 6 characters"

            else -> null
        }

        // Ensures the user has confirmed their password correctly.
        confirmPasswordError = when {
            confirmPassword.isBlank() ->
                "Please confirm your password"

            password != confirmPassword ->
                "Passwords do not match"

            else -> null
        }

        // Stops registration if any of the input fields contain errors.
        if (
            nameError != null ||
            emailError != null ||
            passwordError != null ||
            confirmPasswordError != null
        ) {
            return
        }

        // Removes focus from the input fields and dismisses the keyboard.
        focusManager.clearFocus()

        // Disables form interactions while registration is in progress.
        isRegistering = true

        // Captures the selected role and password before starting the coroutine.
        val registrationRole = selectedRole
        val enteredPassword = password

        scope.launch {
            try {
                // Checks Room for an existing account with the same email.
                val existingUser = RepositoryProvider.users
                    .findByEmail(trimmedEmail)

                // Prevents multiple accounts from using the same email address.
                if (existingUser != null) {
                    emailError = "An account with that email already exists"
                    return@launch
                }

                // Password hashing is computationally expensive.
                // I perform it on a background dispatcher to keep the UI responsive.
                val (salt, hash) = withContext(Dispatchers.Default) {

                    // Generates a unique random salt for the new account.
                    val generatedSalt = PasswordHasher.generateSalt()

                    // Hashes the password so the original password is never
                    // stored in the database.
                    val generatedHash = PasswordHasher.hash(
                        enteredPassword,
                        generatedSalt
                    )

                    // Returns both values to the registration coroutine.
                    Pair(generatedSalt, generatedHash)
                }

                // Creates a new user using the validated registration details.
                val newUser = User(

                    // Generates a unique identifier for the account.
                    id = IdGenerator.newUserId(),

                    email = trimmedEmail,
                    name = trimmedName,

                    // Stores the hash and salt for future password verification.
                    passwordHash = hash,
                    salt = salt,

                    // Determines which dashboard the user can access.
                    role = registrationRole
                )

                // Saves the new account permanently in the local Room database.
                RepositoryProvider.users.insert(newUser)

                // Automatically logs the user in by saving their session in DataStore.
                sessionManager.saveSession(newUser)

                // Passes the registered user's role to the navigation callback.
                onRegisterSuccess(newUser.role)

            } catch (e: CancellationException) {

                // Allows coroutine cancellation to propagate correctly.
                throw e

            } catch (e: Exception) {

                // Displays a friendly error if registration or session storage fails.
                errorMessage =
                    "Unable to complete registration. Please try again."

            } finally {

                // Restores the form interactions when the operation finishes.
                isRegistering = false
            }
        }
    }

    // I reuse the authentication layout to maintain the same background,
    // branding and navigation design as the login screen.
    AuthLayout(
        onNavigateBack = onNavigateBack,
        enabled = !isRegistering
    ) {
        AuthHeading(
            title = "Create your account",
            description = "Join TruckFlow and start moving forward."
        )

        // Allows the user to select their role before entering their details.
        RegisterRoleSelection(
            selectedRole = selectedRole,
            onRoleSelected = {
                selectedRole = it
                errorMessage = null
            },
            enabled = !isRegistering
        )

        // Displays the user's full name input.
        AuthTextField(
            value = name,
            onValueChange = {
                name = it

                // Clears the validation error when the user corrects their input.
                nameError = null
                errorMessage = null
            },
            label = "Full name",
            placeholder = "Enter your full name",
            icon = Icons.Default.Person,
            enabled = !isRegistering,
            error = nameError,
            imeAction = ImeAction.Next
        )

        // Displays the email address that will be used during login.
        AuthTextField(
            value = email,
            onValueChange = {
                email = it
                emailError = null
                errorMessage = null
            },
            label = "Email address",
            placeholder = "Enter your email",
            icon = Icons.Default.Email,
            enabled = !isRegistering,
            error = emailError,

            // Displays a keyboard suitable for entering email addresses.
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        )

        // Allows the user to create and optionally reveal their password.
        AuthPasswordField(
            value = password,
            onValueChange = {
                password = it
                passwordError = null

                // Changing the password can affect the confirmation field.
                confirmPasswordError = null
                errorMessage = null
            },
            label = "Password",
            placeholder = "At least 6 characters",
            enabled = !isRegistering,
            error = passwordError,
            imeAction = ImeAction.Next
        )

        // Allows the user to confirm their password before registration.
        AuthPasswordField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                confirmPasswordError = null
                errorMessage = null
            },
            label = "Confirm password",
            placeholder = "Re-enter your password",
            enabled = !isRegistering,
            error = confirmPasswordError,
            imeAction = ImeAction.Done,

            // Allows the user to submit the registration form using the keyboard.
            keyboardActions = KeyboardActions(
                onDone = { attemptRegister() }
            )
        )

        // Displays general registration errors when necessary.
        errorMessage?.let { message ->
            AuthErrorMessage(message)
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Displays the registration button and its loading state.
        AuthButton(
            text = "Create Account",
            loadingText = "Creating account...",
            isLoading = isRegistering,
            onClick = { attemptRegister() }
        )

        // Allows existing users to navigate directly to the login screen.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(
                onClick = onNavigateToLogin,
                enabled = !isRegistering
            ) {
                Text(
                    text = "Sign In",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// This composable allows users to choose between the three supported roles.
// I use selectable cards instead of a dropdown to make the options more visible.
@Composable
private fun RegisterRoleSelection(
    selectedRole: UserRole,
    onRoleSelected: (UserRole) -> Unit,
    enabled: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "I want to join as",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()

                // Identifies the cards as a group of mutually exclusive options.
                .selectableGroup()

                // Allows all three cards to maintain the same height.
                .height(IntrinsicSize.Min),

            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Displays the client role for users who want to book trucks.
            RegisterRoleCard(
                title = "Client",
                icon = Icons.Default.Inventory2,
                selected = selectedRole == UserRole.CLIENT,
                enabled = enabled,
                onClick = {
                    onRoleSelected(UserRole.CLIENT)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            // Displays the truck owner role for users managing their fleet.
            RegisterRoleCard(
                title = "Truck\nOwner",
                icon = Icons.Default.LocalShipping,
                selected = selectedRole == UserRole.OWNER,
                enabled = enabled,
                onClick = {
                    onRoleSelected(UserRole.OWNER)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            // Displays the labourer role for users looking for available jobs.
            RegisterRoleCard(
                title = "Labourer",
                icon = Icons.Default.Engineering,
                selected = selectedRole == UserRole.LABOURER,
                enabled = enabled,
                onClick = {
                    onRoleSelected(UserRole.LABOURER)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Changes the description according to the currently selected role.
        // This helps new users understand which account type suits them.
        Text(
            text = when (selectedRole) {
                UserRole.CLIENT ->
                    "Book trucks and manage your shipments."

                UserRole.OWNER ->
                    "Manage your fleet and respond to booking requests."

                UserRole.LABOURER ->
                    "Find available jobs and manage your assignments."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Provides a reusable selectable card for each registration role.
@Composable
private fun RegisterRoleCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    // Changes the content colour depending on whether the card is selected.
    val contentColor = if (selected) {
        colors.primary
    } else {
        colors.onSurfaceVariant
    }

    OutlinedCard(
        modifier = modifier

            // I use selectable instead of clickable so accessibility services
            // can identify the card's selection state.
            .selectable(
                selected = selected,
                enabled = enabled,
                onClick = onClick,
                role = Role.RadioButton
            ),

        shape = RoundedCornerShape(16.dp),

        // Highlights the selected card using the current theme's primary colour.
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                colors.primary
            } else {
                colors.outlineVariant
            }
        ),

        // Uses a subtle background highlight for the selected role.
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) {
                colors.primary.copy(alpha = 0.10f)
            } else {
                colors.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 6.dp,
                    vertical = 14.dp
                ),

            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Displays an icon representing the account type.
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(32.dp)
            )

            // Displays the role name using a consistent minimum height.
            Box(
                modifier = Modifier.heightIn(min = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    },
                    color = contentColor,
                    textAlign = TextAlign.Center
                )
            }

            // Provides an additional visual indication of the selected role.
            Icon(
                imageVector = if (selected) {
                    Icons.Default.CheckCircle
                } else {
                    Icons.Default.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}