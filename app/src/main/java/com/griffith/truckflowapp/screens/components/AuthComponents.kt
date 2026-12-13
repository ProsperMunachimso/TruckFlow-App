package com.griffith.truckflowapp.screens.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.griffith.truckflowapp.R

// This file contains reusable components for the login and registration screens.
// I separated these components to maintain a consistent design and avoid duplicating code.

// Provides a shared layout for the authentication screens.
@Composable
fun AuthLayout(
    onNavigateBack: () -> Unit,
    enabled: Boolean = true,
    // Allows each authentication screen to provide its own form content.
    content: @Composable ColumnScope.() -> Unit
) {
    // Retrieves the colours from the application's current theme.
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()

            // I use a vertical gradient to match the welcome screen's background.
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.background,
                        colors.surfaceVariant,
                        colors.background
                    )
                )
            )

            // Prevents content from overlapping the system bars.
            .safeDrawingPadding()

            // Adjusts the available space when the keyboard appears.
            .imePadding(),

        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier

                // Limits the width of the form on larger devices.
                .widthIn(max = 480.dp)
                .fillMaxSize()

                // Allows users to scroll when the screen or keyboard limits the available space.
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),

            // Maintains consistent spacing between the form components.
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Returns the user to the previous screen.
            IconButton(
                onClick = onNavigateBack,

                // Disables navigation during authentication.
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Go back",
                    tint = colors.primary
                )
            }

            // Displays the same branding on both authentication screens.
            AuthBrand()
            // Displays the content supplied by the login or registration screen.
            content()
        }
    }
}

// This composable displays the TruckFlow logo and styled application name.
@Composable
fun AuthBrand() {
    val colors = MaterialTheme.colorScheme

    // Places the logo and application name beside each other.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Retrieves the existing TruckFlow logo from the drawable resources.
        Image(
            painter = painterResource(R.drawable.truckflow_app_icon),
            contentDescription = "TruckFlow logo",
            modifier = Modifier
                .size(56.dp)
                // Gives the logo rounded corners.
                .clip(RoundedCornerShape(14.dp))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            // I use an annotated string to apply different colours
            // to the two parts of the application name.
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(color = colors.onBackground)
                ) {
                    append("Truck")
                }

                // Uses the primary theme colour to distinguish Flow.
                withStyle(
                    SpanStyle(color = colors.primary)
                ) {
                    append("Flow")
                }
            },
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic
        )
    }
}

// Provides consistent headings and descriptions for both authentication screens.
@Composable
fun AuthHeading(
    title: String,
    description: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Displays the main heading supplied by the screen.
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Displays a smaller description beneath the heading.
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// I reuse this input field for details such as the user's name and email address.
@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: ImageVector,
    enabled: Boolean = true,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        // Receives the current input and passes changes back to the parent screen.
        value = value,
        onValueChange = onValueChange,

        // The label identifies the field while the placeholder guides the user.
        label = { Text(label) },
        placeholder = { Text(placeholder) },

        // Displays an icon appropriate to the type of information being entered.
        leadingIcon = {
            Icon(
                imageVector = icon,

                // The field label already describes its purpose for accessibility.
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },

        // Changes the field's appearance when a validation error exists.
        isError = error != null,

        // Displays the validation message directly beneath the affected field.
        supportingText = if (error != null) {
            { Text(error) }
        } else {
            null
        },

        // Prevents the user from editing the field during authentication.
        enabled = enabled,

        // Prevents input from extending onto multiple lines.
        singleLine = true,
        shape = RoundedCornerShape(16.dp),

        // Allows the parent screen to specify the appropriate keyboard type and action.
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),

        // Handles keyboard actions such as moving between fields or submitting the form.
        keyboardActions = keyboardActions,
        modifier = Modifier.fillMaxWidth()
    )
}

// Provides a reusable password field with a visibility toggle.
@Composable
fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String = "Password",
    placeholder: String = "Enter your password",
    enabled: Boolean = true,
    error: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    // I use remember to retain the password visibility state during recomposition.
    // The password remains hidden by default.
    var passwordVisible by remember {
        mutableStateOf(false)
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },

        // Displays a lock icon to identify the password field.
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },

        // Provides a button for showing or hiding the entered password.
        trailingIcon = {
            IconButton(
                onClick = {
                    // Reverses the current visibility state when the icon is pressed.
                    passwordVisible = !passwordVisible
                },
                enabled = enabled
            ) {
                Icon(
                    // Changes the icon depending on the current visibility state.
                    imageVector = if (passwordVisible) {
                        Icons.Default.VisibilityOff
                    } else {
                        Icons.Default.Visibility
                    },

                    // Describes the action available to accessibility services.
                    contentDescription = if (passwordVisible) {
                        "Hide password"
                    } else {
                        "Show password"
                    }
                )
            }
        },

        // I use visual transformation to change how the password is displayed
        // without modifying the actual password entered by the user.
        visualTransformation = if (passwordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        // Highlights the password field when validation fails.
        isError = error != null,

        // Displays the relevant password validation message.
        supportingText = if (error != null) {
            { Text(error) }
        } else {
            null
        },

        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),

        // Displays a keyboard suitable for entering passwords.
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),

        // Allows the screen to respond to the keyboard's action button.
        keyboardActions = keyboardActions,
        modifier = Modifier.fillMaxWidth()
    )
}

// This composable provides a consistent submission button for authentication.
@Composable
fun AuthButton(
    text: String,
    loadingText: String,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Button(
        // Executes the authentication function supplied by the parent screen.
        onClick = onClick,
        // Prevents multiple submissions while an operation is in progress.
        enabled = !isLoading,

        modifier = Modifier
            .fillMaxWidth()

            // Maintains a consistent minimum button height.
            .heightIn(min = 56.dp),

        shape = RoundedCornerShape(16.dp)
    ) {
        // Changes the button's content based on the authentication state.
        if (isLoading) {

            // Displays a progress indicator while authentication is in progress.
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Informs the user that their request is being processed.
            Text(loadingText)

        } else {
            // Displays the normal button label when no operation is in progress.
            Text(
                text = text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.width(8.dp))
            // Indicates that the button progresses the authentication process.
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null
            )
        }
    }
}

// Displays general authentication errors separately from input validation errors.
@Composable
fun AuthErrorMessage(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),

        // I use the theme's error container colours to distinguish error messages from the rest of the form.
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        // Places the error icon beside the corresponding message.
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                // Allows longer error messages to wrap within the available space.
                modifier = Modifier.weight(1f)
            )
        }
    }
}