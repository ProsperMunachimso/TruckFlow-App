package com.griffith.truckflowapp.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.griffith.truckflowapp.R
import com.griffith.truckflowapp.ui.theme.TruckFlowAppTheme
import com.griffith.truckflowapp.ui.theme.ThemeMode
import kotlinx.coroutines.delay

// This function displays the welcome screen for unauthenticated users.
// I provide callbacks to navigate to the login and registration screens.
@Composable
fun WelcomeScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Controls the entrance animations for the different sections.
    var showBrand by remember { mutableStateOf(false) }
    var showHero by remember { mutableStateOf(false) }
    var showIntroduction by remember { mutableStateOf(false) }
    var showFeatures by remember { mutableStateOf(false) }

    // I introduce each section gradually to create a smooth entrance.
    LaunchedEffect(Unit) {
        showBrand = true
        delay(100)

        showHero = true
        delay(100)

        showIntroduction = true
        delay(100)

        showFeatures = true
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .fillMaxSize()
            // Creates a gradient that adapts to the current appearance.
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        backgroundColor,
                        surfaceColor,
                        backgroundColor
                    )
                )
            )
            // Prevents the content from overlapping the system bars.
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        // I make the content scrollable to accommodate smaller screens
        // and devices using larger accessibility font sizes.
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 24.dp,
                    vertical = 16.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Displays the brand using a fade-in animation.
            AnimatedVisibility(
                visible = showBrand,
                enter = fadeIn(
                    animationSpec = tween(400)
                )
            ) {
                WelcomeBrand()
            }

            // Slides the hero illustration into position.
            AnimatedVisibility(
                visible = showHero,
                enter = fadeIn(tween(500)) +
                        slideInVertically(
                            initialOffsetY = { it / 4 },
                            animationSpec = tween(500)
                        )
            ) {
                WelcomeHero()
            }

            AnimatedVisibility(
                visible = showIntroduction,
                enter = fadeIn(tween(400)) +
                        slideInVertically(
                            initialOffsetY = { it / 4 }
                        )
            ) {
                WelcomeIntroduction()
            }

            AnimatedVisibility(
                visible = showFeatures,
                enter = fadeIn(tween(400))
            ) {
                WelcomeFeatures()
            }

            // Keeps the authentication buttons available
            // without waiting for the animations to finish.
            WelcomeActions(
                onNavigateToLogin = onNavigateToLogin,
                onNavigateToRegister = onNavigateToRegister
            )
        }
    }
}

// This function displays the existing TruckFlow logo and brand name.
@Composable
private fun WelcomeBrand() {
    val textColor = MaterialTheme.colorScheme.onBackground
    val accentColor = Color(0xFFE8A33D)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Reuses the existing TruckFlow image resource.
        Image(
            painter = painterResource(
                id = R.drawable.truckflow_app_icon
            ),
            contentDescription = "TruckFlow logo",
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
        )

        Spacer(modifier = Modifier.width(12.dp))

        // I use AnnotatedString to apply separate colours
        // to the two parts of the brand name.
        Text(
            text = buildAnnotatedString {
                withStyle(
                    style = SpanStyle(color = textColor)
                ) {
                    append("Truck")
                }

                withStyle(
                    style = SpanStyle(color = accentColor)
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

// This function displays the decorative logistics illustration.
// I use Canvas to draw the truck, road and shipment route
// instead of displaying the application logo a second time.
@Composable
private fun WelcomeHero() {
    val routeColor = MaterialTheme.colorScheme.onSurfaceVariant
    val containerColor = MaterialTheme.colorScheme.surfaceVariant

    val amber = Color(0xFFE8A33D)
    val navy = Color(0xFF1A2A4A)
    val white = Color(0xFFF7F8FA)
    val windowColor = Color(0xFF334B68)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            // Uses proportional coordinates so the illustration
            // scales according to the available Canvas dimensions.
            val w = size.width
            val h = size.height

            // Creates a subtle circular background behind the truck.
            drawCircle(
                color = containerColor,
                radius = h * 0.46f,
                center = Offset(
                    x = w * 0.5f,
                    y = h * 0.5f
                )
            )

            drawCircle(
                color = amber.copy(alpha = 0.06f),
                radius = h * 0.49f,
                center = Offset(
                    x = w * 0.5f,
                    y = h * 0.5f
                )
            )

            // Defines the pickup and delivery points.
            val start = Offset(
                x = w * 0.12f,
                y = h * 0.40f
            )

            val end = Offset(
                x = w * 0.88f,
                y = h * 0.23f
            )

            // I use a cubic curve to connect the two locations.
            val route = Path().apply {
                moveTo(start.x, start.y)

                cubicTo(
                    w * 0.28f,
                    h * 0.02f,
                    w * 0.65f,
                    h * 0.02f,
                    end.x,
                    end.y
                )
            }

            // Draws a dashed route behind the truck.
            drawPath(
                path = route,
                color = routeColor.copy(alpha = 0.65f),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(
                            7.dp.toPx(),
                            5.dp.toPx()
                        )
                    )
                )
            )

            drawCircle(
                color = amber,
                radius = 5.dp.toPx(),
                center = start
            )

            drawCircle(
                color = amber,
                radius = 5.dp.toPx(),
                center = end
            )

            // Draws the curved road beneath the truck.
            val road = Path().apply {
                moveTo(w * 0.06f, h * 0.77f)

                cubicTo(
                    w * 0.38f,
                    h * 0.65f,
                    w * 0.70f,
                    h * 0.75f,
                    w * 0.96f,
                    h * 0.94f
                )

                lineTo(w * 0.69f, h * 0.94f)

                cubicTo(
                    w * 0.48f,
                    h * 0.79f,
                    w * 0.25f,
                    h * 0.75f,
                    w * 0.06f,
                    h * 0.77f
                )

                close()
            }

            drawPath(
                path = road,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        amber.copy(alpha = 0.5f),
                        amber,
                        Color(0xFFFF8C00)
                    )
                )
            )

            // Adds a curved lane marking to the road.
            val laneMarking = Path().apply {
                moveTo(w * 0.34f, h * 0.76f)

                quadraticBezierTo(
                    w * 0.64f,
                    h * 0.79f,
                    w * 0.84f,
                    h * 0.92f
                )
            }

            drawPath(
                path = laneMarking,
                color = white,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(
                            14.dp.toPx(),
                            9.dp.toPx()
                        )
                    )
                )
            )

            // Draws motion lines behind the truck.
            // These represent movement and reflect the existing logo.
            repeat(3) { index ->
                val y = h * (0.40f + index * 0.09f)

                drawLine(
                    color = amber.copy(
                        alpha = 1f - index * 0.15f
                    ),
                    start = Offset(
                        x = w * (0.04f + index * 0.025f),
                        y = y
                    ),
                    end = Offset(
                        x = w * 0.27f,
                        y = y
                    ),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Draws the main cargo compartment.
            drawRoundRect(
                color = navy,
                topLeft = Offset(
                    x = w * 0.22f,
                    y = h * 0.28f
                ),
                size = Size(
                    width = w * 0.40f,
                    height = h * 0.40f
                ),
                cornerRadius = CornerRadius(
                    8.dp.toPx()
                )
            )

            // Adds the amber cargo panel inside the compartment.
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFF8C00),
                        amber
                    )
                ),
                topLeft = Offset(
                    x = w * 0.24f,
                    y = h * 0.30f
                ),
                size = Size(
                    width = w * 0.36f,
                    height = h * 0.34f
                ),
                cornerRadius = CornerRadius(
                    5.dp.toPx()
                )
            )

            // Draws a diagonal highlight across the cargo panel.
            val cargoHighlight = Path().apply {
                moveTo(w * 0.27f, h * 0.60f)
                lineTo(w * 0.55f, h * 0.32f)
                lineTo(w * 0.59f, h * 0.32f)
                lineTo(w * 0.38f, h * 0.60f)
                close()
            }

            drawPath(
                path = cargoHighlight,
                color = white.copy(alpha = 0.25f)
            )

            // I use a custom path to form the truck cabin.
            val cabin = Path().apply {
                moveTo(w * 0.62f, h * 0.36f)
                lineTo(w * 0.73f, h * 0.36f)

                quadraticBezierTo(
                    w * 0.77f,
                    h * 0.36f,
                    w * 0.79f,
                    h * 0.42f
                )

                lineTo(w * 0.86f, h * 0.53f)
                lineTo(w * 0.86f, h * 0.68f)
                lineTo(w * 0.62f, h * 0.68f)
                close()
            }

            drawPath(
                path = cabin,
                color = white
            )

            // Outlines the cabin so it remains visible in light mode.
            drawPath(
                path = cabin,
                color = navy,
                style = Stroke(
                    width = 2.dp.toPx()
                )
            )

            // Draws the cabin window.
            val window = Path().apply {
                moveTo(w * 0.65f, h * 0.39f)
                lineTo(w * 0.73f, h * 0.39f)
                lineTo(w * 0.81f, h * 0.51f)
                lineTo(w * 0.65f, h * 0.51f)
                close()
            }

            drawPath(
                path = window,
                color = windowColor
            )

            // Adds the door handle.
            drawLine(
                color = navy,
                start = Offset(
                    w * 0.66f,
                    h * 0.56f
                ),
                end = Offset(
                    w * 0.70f,
                    h * 0.56f
                ),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Draws the chassis connecting the cargo compartment
            // and cabin to the wheels.
            drawRoundRect(
                color = navy,
                topLeft = Offset(
                    x = w * 0.20f,
                    y = h * 0.65f
                ),
                size = Size(
                    width = w * 0.68f,
                    height = h * 0.065f
                ),
                cornerRadius = CornerRadius(
                    4.dp.toPx()
                )
            )

            // Adds the front headlight.
            drawRoundRect(
                color = amber,
                topLeft = Offset(
                    x = w * 0.82f,
                    y = h * 0.58f
                ),
                size = Size(
                    width = w * 0.035f,
                    height = h * 0.035f
                ),
                cornerRadius = CornerRadius(
                    2.dp.toPx()
                )
            )

            // I reuse the same drawing logic for each wheel.
            val wheelPositions = listOf(
                w * 0.31f,
                w * 0.53f,
                w * 0.76f
            )

            wheelPositions.forEach { x ->
                val wheelCentre = Offset(
                    x = x,
                    y = h * 0.71f
                )

                // Outer tyre.
                drawCircle(
                    color = Color(0xFF101820),
                    radius = h * 0.075f,
                    center = wheelCentre
                )

                // Wheel rim.
                drawCircle(
                    color = Color(0xFF94A3B8),
                    radius = h * 0.041f,
                    center = wheelCentre
                )

                // Centre of the wheel.
                drawCircle(
                    color = navy,
                    radius = h * 0.018f,
                    center = wheelCentre
                )
            }
        }

        // Displays the pickup marker above the beginning of the route.
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = amber,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = 10.dp,
                    top = 36.dp
                )
                .size(36.dp)
        )

        // Displays the delivery marker at the end of the route.
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = amber,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    end = 10.dp,
                    top = 4.dp
                )
                .size(36.dp)
        )
    }
}

// This function introduces the purpose of the application.
@Composable
private fun WelcomeIntroduction() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Connecting people.\nMoving goods.",
            style = MaterialTheme.typography.headlineLarge,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Book trucks, manage your fleet and find labour " +
                    "opportunities — all in one place.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 23.sp
        )
    }
}

// This function highlights the main features of TruckFlow.
@Composable
private fun WelcomeFeatures() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // I use equal weights to maintain consistent card widths.
        WelcomeFeatureItem(
            icon = Icons.Filled.LocalShipping,
            label = "Book\nTrucks",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )

        WelcomeFeatureItem(
            icon = Icons.Filled.LocationOn,
            label = "Track\nShipments",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )

        WelcomeFeatureItem(
            icon = Icons.Filled.Groups,
            label = "Work\nTogether",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

// I reuse this composable to maintain a consistent feature card design.
@Composable
private fun WelcomeFeatureItem(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),

        // Uses the current theme to maintain consistent card colours.
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),

        // Provides a subtle border to distinguish each feature.
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 8.dp,
                    vertical = 12.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// This function provides navigation to the authentication screens.
@Composable
private fun WelcomeActions(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Registration is presented as the primary action for new users.
        Button(
            onClick = onNavigateToRegister,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                text = "Get Started",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.width(12.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null
            )
        }

        // Returning users can navigate directly to the login screen.
        OutlinedButton(
            onClick = onNavigateToLogin,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(16.dp),

            // I use the primary colour to maintain a visible
            // button outline in both light and dark appearances.
            border = BorderStroke(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.primary
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text(
                text = "Log In",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// I use separate previews to review the screen in both appearances.
@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun WelcomeScreenLightPreview() {
    TruckFlowAppTheme(
        themeMode = ThemeMode.LIGHT
    ) {
        WelcomeScreen(
            onNavigateToLogin = {},
            onNavigateToRegister = {}
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun WelcomeScreenDarkPreview() {
    TruckFlowAppTheme(
        themeMode = ThemeMode.DARK
    ) {
        WelcomeScreen(
            onNavigateToLogin = {},
            onNavigateToRegister = {}
        )
    }
}