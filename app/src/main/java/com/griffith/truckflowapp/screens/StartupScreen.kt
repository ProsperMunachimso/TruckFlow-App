package com.griffith.truckflowapp.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.griffith.truckflowapp.R

// This screen is displayed while the application validates the user's saved session.
// I use the TruckFlow branding and animations to improve the startup experience.
@Composable
fun StartupScreen(
    modifier: Modifier = Modifier
) {
    // Retrieves the colours associated with the current application theme.
    val colors = MaterialTheme.colorScheme

    // I use Animatable to control the opacity and scale of the logo.
    // Remember retains the animation objects during recomposition.

    // The logo is initially transparent.
    val logoAlpha = remember { Animatable(0f) }

    // The logo initially appears at 85% of its original size.
    val logoScale = remember { Animatable(0.85f) }

    // Starts the fade-in animation when the screen enters composition.
    LaunchedEffect(Unit) {

        // Gradually increases the opacity until the logo is fully visible.
        logoAlpha.animateTo(
            targetValue = 1f,

            // Completes the fade-in animation over 400 milliseconds.
            animationSpec = tween(durationMillis = 400)
        )
    }

    // Runs the scale animation independently of the fade-in animation.
    LaunchedEffect(Unit) {

        // Gradually increases the logo to its original size.
        logoScale.animateTo(
            targetValue = 1f,

            // Completes the scaling animation over 500 milliseconds.
            animationSpec = tween(durationMillis = 500)
        )
    }

    // I reuse the startup layout to maintain a consistent background
    // and positioning between the loading and error screens.
    StartupLayout(modifier = modifier) {

        // Retrieves the existing TruckFlow logo from the drawable resources.
        Image(
            painter = painterResource(R.drawable.truckflow_app_icon),

            // Provides a description of the image for accessibility services.
            contentDescription = "TruckFlow logo",

            modifier = Modifier
                .size(96.dp)

                // Applies the animated opacity and scale values to the logo.
                // This changes its visual appearance without resizing the layout.
                .graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                }

                // Gives the logo rounded corners to match the application design.
                .clip(RoundedCornerShape(24.dp))
        )

        // Displays the application name beneath the animated logo.
        Text(
            // I use an annotated string to apply different colours
            // to individual parts of the application name.
            text = buildAnnotatedString {

                // Uses the background's contrasting text colour for Truck.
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

            // Maintains the same branding style used on the authentication screens.
            fontSize = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic
        )

        // Displays the TruckFlow tagline beneath the application name.
        Text(
            text = "Connecting people. Moving goods.",
            style = MaterialTheme.typography.bodyMedium,

            // Uses a secondary text colour to distinguish the tagline
            // from the main application name.
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // Separates the branding from the loading indicator.
        Spacer(modifier = Modifier.height(24.dp))

        // I use an indeterminate progress indicator because the exact duration of session validation is not known.
        CircularProgressIndicator(
            modifier = Modifier.size(36.dp),

            // Uses the primary colour so the indicator adapts to the current theme.
            color = colors.primary,

            // Defines the background track behind the animated indicator.
            trackColor = colors.surfaceVariant,

            // Controls the thickness of the circular indicator.
            strokeWidth = 3.dp
        )

        // Informs the user that the application is preparing their session.
        // The screen is removed by MainActivity once validation finishes.
        Text(
            text = "Getting things ready...",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
    }
}

// This screen is displayed when the application cannot validate the saved session.
// I provide a retry option so the user does not need to restart the application.
@Composable
fun StartupErrorScreen(

    // Receives the retry function from MainActivity.
    onRetry: () -> Unit,

    modifier: Modifier = Modifier
) {
    // Retrieves the current theme colours for the error screen.
    val colors = MaterialTheme.colorScheme

    // Reuses the same layout as the startup loading screen.
    StartupLayout(modifier = modifier) {

        // Provides a background container for the error icon.
        Surface(
            modifier = Modifier.size(88.dp),
            shape = RoundedCornerShape(24.dp),

            // I use the theme's error container and its corresponding
            // content colour to maintain contrast in both appearances.
            color = colors.errorContainer,
            contentColor = colors.onErrorContainer
        ) {
            // Centres the error icon inside the surface.
            Box(
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,

                    // The heading already explains the error to accessibility services.
                    contentDescription = null,

                    modifier = Modifier.size(44.dp)
                )
            }
        }

        // Displays the main heading when session validation fails.
        Text(
            text = "Something went wrong",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground,
            textAlign = TextAlign.Center
        )

        // Provides a friendly error message without exposing internal database or session storage details.
        Text(
            text = "We couldn't initialise TruckFlow. Please try again.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // Provides additional spacing before the retry button.
        Spacer(modifier = Modifier.height(12.dp))

        // Allows the user to attempt session validation again.
        Button(

            // Invokes the retry callback supplied by MainActivity.
            // The validation logic remains outside this composable.
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                // Maintains a minimum button height for easier interaction.
                .heightIn(min = 56.dp),

            // Matches the rounded buttons used on the authentication screens.
            shape = RoundedCornerShape(16.dp)
        ) {
            // Displays a refresh icon to represent the retry action.
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null
            )

            // Separates the refresh icon from the button text.
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Try Again",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// This composable provides a shared layout for the startup and error screens.
// I separated the layout to avoid duplicating the background, alignment and scrolling behaviour.
@Composable
private fun StartupLayout(
    modifier: Modifier = Modifier,
    // Allows each startup screen to supply its own content while sharing the same surrounding layout.
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // Provides the main container for the startup screens.
    Box(
        modifier = modifier

            // Occupies the available space provided by the parent composable.
            .fillMaxSize()

            // I use a vertical gradient to maintain the same visual identityas the welcome and authentication screens.
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        // Defines the colour at the top of the screen.
                        colors.background,

                        // Introduces a subtle colour variation in the middle.
                        colors.surfaceVariant,

                        // Returns to the background colour at the bottom.
                        colors.background
                    )
                )
            )

            // Prevents the content from overlapping the system statusand navigation bars.
            .safeDrawingPadding(),

        // Positions the startup content in the centre of the screen.
        contentAlignment = Alignment.Center
    ) {
        // Arranges the startup components vertically.
        Column(
            modifier = Modifier
                // Limits the content width to prevent excessive stretchingon tablets and larger devices.
                .widthIn(max = 400.dp)
                // Occupies the available width within the specified limit.
                .fillMaxWidth()

                // Allows the content to scroll if the available screen spaceis reduced or the user increases their accessibility font size.
                .verticalScroll(rememberScrollState())
                // Maintains spacing between the content and screen edges.
                .padding(24.dp),

            // Centres the individual components horizontally.
            horizontalAlignment = Alignment.CenterHorizontally,
            // Maintains consistent vertical spacing between components.
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Displays the content supplied by either StartupScreen
            // or StartupErrorScreen within this shared layout.
            content()
        }
    }
}