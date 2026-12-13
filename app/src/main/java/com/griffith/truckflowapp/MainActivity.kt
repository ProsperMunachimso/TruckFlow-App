package com.griffith.truckflowapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.griffith.truckflowapp.model.UserRole
import com.griffith.truckflowapp.navigation.NavRoutes
import com.griffith.truckflowapp.screens.ClientTruckListScreen
import com.griffith.truckflowapp.screens.CreateBookingScreen
import com.griffith.truckflowapp.screens.MyBookingsScreen
import com.griffith.truckflowapp.screens.TrackShipmentScreen
import com.griffith.truckflowapp.ui.theme.TruckFlowAppTheme
import com.griffith.truckflowapp.screens.TruckOwnerDashboardScreen
import androidx.compose.ui.platform.LocalContext
import com.griffith.truckflowapp.screens.AddTruckScreen
import com.griffith.truckflowapp.screens.MyTrucksScreen
import com.griffith.truckflowapp.ui.theme.ThemeMode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.data.SessionManager
import com.griffith.truckflowapp.screens.BookingRequestsScreen
import com.griffith.truckflowapp.screens.LabourerDashboardScreen
import com.griffith.truckflowapp.screens.LoginScreen
import com.griffith.truckflowapp.screens.RegisterScreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.Session
import com.griffith.truckflowapp.data.ThemePreferences
import com.griffith.truckflowapp.screens.InvoiceDetailsScreen
import com.griffith.truckflowapp.screens.InvoiceListScreen
import com.griffith.truckflowapp.screens.MyQuotesScreen
import com.griffith.truckflowapp.screens.OwnerAssignmentsScreen
import com.griffith.truckflowapp.screens.SubmitQuoteScreen
import com.griffith.truckflowapp.screens.ViewQuotesScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import com.griffith.truckflowapp.screens.SettingsScreen
import androidx.compose.runtime.key
import com.griffith.truckflowapp.screens.StartupScreen
import com.griffith.truckflowapp.screens.WelcomeScreen
import com.griffith.truckflowapp.screens.StartupErrorScreen

// This class is for starting the application and setting up the main layout.
// I used a single Activity with Compose Navigation to manage the different screens.

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // I use enableEdgeToEdge to allow the app to draw behind the system bars.
        enableEdgeToEdge()
        // I initialise the repositories before loading the UI so all screens can access the Room database through the RepositoryProvider.
        RepositoryProvider.initialize(applicationContext)

        // I use ThemePreferences to retrieve and save the selected appearance.
        val themePreferences = ThemePreferences(applicationContext)

        // I use SessionManager to identify whose appearance preference should be loaded.
        val sessionManager = SessionManager(applicationContext)

        // This sets up the application's interface using Jetpack Compose.
        setContent {
            // Observes the current session to detect login, logout and account changes.
            val currentSession by sessionManager.session.collectAsStateWithLifecycle(initialValue = null)

            // Retrieves the ID of the currently authenticated user.
            val userId = currentSession?.userId

            // I use key to reset the appearance state whenever the active account changes.
            // This prevents a new user from temporarily inheriting the previous user's theme.
            val themeMode = key(userId) {
                // Creates a new preference Flow whenever the user changes.
                val themeModeFlow = remember(userId) {
                    themePreferences.observeThemeMode(userId)
                }
                // Observes the appearance saved for the current account.
                val selectedMode by themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
                selectedMode
            }

            // Stores the latest ambient light reading for the Settings screen.
            var ambientLux by remember(userId)// Resets the settings screen when account changes
            {
                mutableStateOf<Float?>(null)
            }

            // I use a coroutine scope because DataStore writes are suspend operations.
            val themeScope = rememberCoroutineScope()
            // Saves the selected theme preference to DataStore.
            val onThemeModeChanged: (ThemeMode) -> Unit = { selectedMode ->
                // Prevents appearance preferences from being saved without a user account.
                if (!userId.isNullOrBlank()) {
                    themeScope.launch {
                        try {
                            // Saves the preference using the user's unique ID.
                            themePreferences.saveThemeMode(
                                userId = userId,
                                themeMode = selectedMode
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // Informs the user if their appearance could not be saved.
                            Toast.makeText(
                                this@MainActivity,
                                "Unable to save theme preference",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

            // This applies the selected theme throughout TruckFlow.
            TruckFlowAppTheme(
                themeMode = themeMode,
                // Receives sensor readings without registering another listener.
                onAmbientLuxChanged = { lux -> ambientLux = lux }
            ) {
                // Scaffold provides the main layout for the application.
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->

                    TruckFlowApp(
                        themeMode = themeMode,
                        ambientLux = ambientLux,
                        onThemeModeChanged = onThemeModeChanged,
                        modifier = Modifier.padding(innerPadding)
                            .consumeWindowInsets(innerPadding) // Consumes the Scaffold insets to prevent screensfrom applying the system bar padding twice.
                    )
                }
            }
        }
    }
}


// This function is for managing navigation between the different screens.
// I separated it from MainActivity to keep the navigation code organised.
// I also check the saved session before displaying the appropriate screen.
@Composable
fun TruckFlowApp(
    themeMode: ThemeMode,
    ambientLux: Float?,
    onThemeModeChanged: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    // I use rememberNavController to manage navigation and the back stack.
    val navController = rememberNavController()
    val context = LocalContext.current

    // Creates a SessionManager instance to manage user sessions.
    val sessionManager = remember {
        SessionManager(context.applicationContext)
    }
    // I observe the current session to retrieve the logged-in user's details.
    val currentSession by sessionManager.session.collectAsStateWithLifecycle(initialValue = null)

    // Stores the validated session and tracks the initial session check.
    var session by remember { mutableStateOf<Session?>(null) }
    var isCheckingSession by remember { mutableStateOf(true) }
    var sessionError by remember { mutableStateOf(false) }

    // I use this counter to restart session validation when the user retries.
    var sessionRetryCount by remember {
        mutableStateOf(0)
    }

    // Validates the session during startup and whenever a retry is requested.
    LaunchedEffect(sessionRetryCount) {
        // Resets the previous state before attempting validation.
        isCheckingSession = true
        sessionError = false
        try {
            session = sessionManager.validateSession(RepositoryProvider.users)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            session = null
            sessionError = true
        } finally {
            isCheckingSession = false
        }
    }

    // Displays the branded startup screen while validation is in progress.
    if (isCheckingSession) {
        StartupScreen(modifier = modifier)
        return
    }

    // Allows the user to retry if session validation fails.
    if (sessionError) {
        StartupErrorScreen(
            modifier = modifier,
            onRetry = {
                // Immediately restores the loading screen.
                isCheckingSession = true
                sessionError = false
                // Changing the counter restarts the LaunchedEffect.
                sessionRetryCount++
            }
        )
        return
    }
    // Determines which dashboard corresponds to the user's role.
    fun dashboardRoute(role: UserRole): String {
        return when (role) {
            UserRole.CLIENT -> NavRoutes.CLIENT_TRUCKS
            UserRole.OWNER -> NavRoutes.OWNER_DASHBOARD
            UserRole.LABOURER -> NavRoutes.LABOURER_DASHBOARD
        }
    }

    // Opens the user's dashboard if a valid session exists.
    // Otherwise, the application opens the login screen.
    val startDestination = remember {
        session?.role?.let { dashboardRoute(it) } ?: NavRoutes.WELCOME
    }

    // I use a shared coroutine scope to handle logout from all three dashboards.
    val logoutScope = rememberCoroutineScope()

    // This function clears the user's session and returns them to the login screen.
    val performLogout: () -> Unit = {
        logoutScope.launch {
            // Removes the saved session from DataStore.
            sessionManager.clearSession()
            session = null
            navController.navigate(NavRoutes.WELCOME) {
                // Clears the navigation back stack so the user cannot return to the dashboard after logging out.
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true // Prevents multiple instances of the login screen.
            }
        }
    }

    // NavHost displays the current screen based on its navigation route.
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        // This route displays the welcome screen for unauthenticated users.
        composable(NavRoutes.WELCOME) {
            WelcomeScreen(
                // Opens the login screen for existing users.
                onNavigateToLogin = {
                    navController.navigate(NavRoutes.LOGIN) {
                        launchSingleTop = true
                    }
                },
                // Opens the registration screen when Get Started is selected.
                onNavigateToRegister = {
                    navController.navigate(NavRoutes.REGISTER) {
                        launchSingleTop = true
                    }
                }
            )
        }

        // This route displays the shared appearance settings for all user roles.
        composable(NavRoutes.SETTINGS) {
            SettingsScreen(
                // Passes the currently saved theme preference.
                themeMode = themeMode,
                // Provides the latest reading from the ambient light sensor.
                ambientLux = ambientLux,
                // Saves the selected theme through ThemePreferences.
                onThemeModeChanged = onThemeModeChanged,
                // Returns the user to their respective dashboard.
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // This route displays the login screen for registered users.
        composable(NavRoutes.LOGIN) {
            LoginScreen(
                sessionManager = sessionManager,
                // Returns the user to the welcome screen.
                onNavigateBack = {
                    navController.popBackStack()
                },

                // Navigates to the appropriate dashboard after successful login.
                onLoginSuccess = { role ->
                    navController.navigate(dashboardRoute(role)) {

                        // Removes all previous authentication screens so the user cannot return to them after logging in.
                        popUpTo(navController.graph.id) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },

                // Opens the registration screen for new users.
                onNavigateToRegister = {
                    navController.navigate(NavRoutes.REGISTER) {
                        // Removes the login screen while keeping the welcome screen.
                        popUpTo(NavRoutes.WELCOME) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            )
        }

        // This route displays the registration screen for new users.
        composable(NavRoutes.REGISTER) {
            RegisterScreen(
                sessionManager = sessionManager,

                // Returns the user to the welcome screen.
                onNavigateBack = {
                    navController.popBackStack()
                },
                // Opens the dashboard associated with the newly registered user's role.
                onRegisterSuccess = { role ->
                    navController.navigate(dashboardRoute(role)) {

                        // Clears the welcome and authentication screens so the user cannot return to them after registration.
                        popUpTo(navController.graph.id) {
                            inclusive = true
                        }

                        launchSingleTop = true
                    }
                },
                // Opens the login screen if the user already has an account.
                onNavigateToLogin = {
                    navController.navigate(NavRoutes.LOGIN) {
                        // Removes the registration screen while keeping the welcome screen in the back stack.
                        popUpTo(NavRoutes.WELCOME) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            )
        }

        // This route displays the client dashboard.
        composable(NavRoutes.CLIENT_TRUCKS) {
            ClientTruckListScreen(
                // Navigate to the booking form when the user selects Book a Truck.
                onNavigateToCreateBooking = {
                    navController.navigate(NavRoutes.CREATE_BOOKING)
                },
                // I used the booking ID to open the tracking screen
                // for the booking selected by the user.
                onNavigateToTrackShipment = { bookingId ->
                    navController.navigate(
                        NavRoutes.trackShipmentRoute(bookingId)
                    )
                },
                // Navigate to My Bookings to view all bookings.
                onNavigateToMyBookings = {
                    navController.navigate(NavRoutes.MY_BOOKINGS)
                },
                // Opens the client's invoice list and payment history.
                onNavigateToInvoices = {
                    navController.navigate(NavRoutes.INVOICE_LIST)
                },
                // Opens the application's appearance settings from the client dashboard.
                onNavigateToSettings = {
                    navController.navigate(NavRoutes.SETTINGS) {
                        launchSingleTop = true
                    }
                },
                // Clears the session and returns the client to the login screen.
                onLogout = performLogout,
                // I capitalise the first letter of each word in the user's name.
                userName = currentSession?.userName
                    ?.trim()
                    ?.split(" ")
                    ?.joinToString(" ") { word ->
                        word.replaceFirstChar { it.uppercase() }
                    } ?: "User",
                // Passes the client's ID to retrieve their own bookings.
                userId = currentSession?.userId ?: ""
            )
        }

        // This route displays the form for creating a booking.
        composable(NavRoutes.CREATE_BOOKING) {
            CreateBookingScreen(
                // Return to the previous screen when the back button is pressed.
                onNavigateBack = {
                    navController.popBackStack()
                },
                // Passes the client's ID so new bookings are associated with their account.
                userId = currentSession?.userId ?:""
            )
        }

        // This route displays the tracking screen for a specific booking.
        composable(
            route = NavRoutes.TRACK_SHIPMENT_PATTERN,
            arguments = listOf(
                // I used a String argument to pass the booking ID between screens.
                navArgument(NavRoutes.TRACK_SHIPMENT_ARG) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->

            // Get the booking ID from the route.
            // If it is missing, an empty string is used instead.
            val bookingId = backStackEntry.arguments?.getString(NavRoutes.TRACK_SHIPMENT_ARG) ?: ""
            TrackShipmentScreen(
                bookingId = bookingId,

                // I only pass the user ID if the authenticated user is a client.
                // The ViewModel uses this ID to validate booking ownership.
                clientId = if (currentSession?.role == UserRole.CLIENT) {
                    currentSession?.userId ?: ""
                } else {
                    ""
                },
                // Return to the previous screen.
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // This route displays the client's upcoming and past bookings.
        composable(NavRoutes.MY_BOOKINGS) {
            MyBookingsScreen(
                // Return to the client dashboard.
                onNavigateBack = {
                    navController.popBackStack()
                },
                // Open the tracking screen for the selected booking.
                onNavigateToTrackShipment = { bookingId ->
                    navController.navigate(
                        NavRoutes.trackShipmentRoute(bookingId)
                    )
                },
                // Opens the quotes submitted by truck owners for the selected booking.
                onNavigateToViewQuotes = { bookingId ->
                    navController.navigate(
                        NavRoutes.viewQuotesRoute(bookingId)
                    )
                },
                // Passes the client's ID to display their booking history.
                userId = currentSession?.userId ?: ""
            )
        }

        // This route allows clients to view and respond to quotes for a booking.
        composable(
            route = NavRoutes.VIEW_QUOTES_PATTERN,
            arguments = listOf(
                // I use a String argument to pass the selected booking ID.
                navArgument(NavRoutes.VIEW_QUOTES_ARG) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->

            // Retrieves the booking ID passed through the navigation route.
            val bookingId = backStackEntry.arguments
                ?.getString(NavRoutes.VIEW_QUOTES_ARG) ?: ""
            ViewQuotesScreen(
                bookingId = bookingId,

                // Passes the authenticated client's ID to verify booking ownership.
                clientId = currentSession?.userId ?: "",

                // Returns the client to My Bookings.
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // This route opens the Truck Owner dashboard.
        composable(NavRoutes.OWNER_DASHBOARD) {
            TruckOwnerDashboardScreen(
//                // This takes the user back to the previous screen.
//                onNavigateBack = {
//                    navController.popBackStack()
//                },

                // I used Toast messages temporarily because these
                // screens have not been implemented yet.

                // Displays a message when Add New Truck is clicked.
                onNavigateToAddTruck = {
                    navController.navigate(NavRoutes.ADD_TRUCK)
//                    android.widget.Toast.makeText(
//                        context,
//                        "Add Truck screen coming next",
//                        android.widget.Toast.LENGTH_SHORT
//                    ).show()
                },

                // Displays a message when View My Trucks is clicked.
                onNavigateToMyTrucks = {
                    navController.navigate(NavRoutes.MY_TRUCKS)
//                    android.widget.Toast.makeText(
//                        context,
//                        "My Trucks screen coming soon",
//                        android.widget.Toast.LENGTH_SHORT
//                    ).show()
                },

                // Navigates the available booking requests so the truck owner can see them and accept requests.
                onNavigateToBookingRequests = {
                    navController.navigate(NavRoutes.BOOKING_REQUESTS)
//                    android.widget.Toast.makeText(
//                        context,
//                        "Booking Requests screen coming in Milestone 3",
//                        android.widget.Toast.LENGTH_SHORT
//                    ).show()
                },
                // Opens the owner's active quotes and quote history.
                onNavigateToMyQuotes = {
                    navController.navigate(NavRoutes.MY_QUOTES)
                },
                // Opens the owner's invoices and bookings awaiting invoice generation.
                onNavigateToInvoices = {
                    navController.navigate(NavRoutes.INVOICE_LIST)
                },
                // Opens the owner's assigned bookings and shipment management screen.
                onNavigateToAssignments = {
                    navController.navigate(NavRoutes.OWNER_ASSIGNMENTS)
                },
                // Allows the truck owner to access the shared appearance settings.
                onNavigateToSettings = {
                    navController.navigate(NavRoutes.SETTINGS) {
                        launchSingleTop = true
                    }
                },
                // Clears the session and returns the client to the login screen.
                onLogout = performLogout,
                // Passes the logged-in user's name to the dashboard.
                // I capitalise the first letter of each word in the user's name.
                // If no session is available, the name defaults to "User".
                userName = currentSession?.userName
                    ?.trim()
                    ?.split(" ")
                    ?.joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() }
                    } ?: "User",
                // Passes the owner's ID to retrieve their own trucks.
                userId = currentSession?.userId ?: ""
            )
        }
        // This route opens the Add Truck screen.
        // I use popBackStack() to return to the Truck Owner dashboard.
        composable(NavRoutes.ADD_TRUCK) {
            AddTruckScreen(
                onNavigateBack = { navController.popBackStack() },
                // Passes the owner's ID so new trucks are associated with their account.
                userId = currentSession?.userId ?: ""
            )
        }

        // This route opens the My Trucks screen.
        // I use popBackStack() to return to the Truck Owner dashboard.
        composable(NavRoutes.MY_TRUCKS) {
            MyTrucksScreen(
                onNavigateBack = { navController.popBackStack() },
                // Passes the owner's ID to display only their truck listings.
                userId = currentSession?.userId ?: ""
            )
        }

        // This route opens the Booking requests screen.
        // I use popBackStack() to return to the Truck Owner dashboard.
        composable(NavRoutes.BOOKING_REQUESTS) {
            // Display the booking requests screen when this navigation route is selected.
            BookingRequestsScreen(
                onNavigateBack = {
                    navController.popBackStack() // Return to the previous screen when the back button is pressed.
                },
                onBookingClick = { bookingId ->
                    // Pass the selected booking ID to BookingDetailsActivity using an explicit Intent.
                    val intent = Intent(context, BookingDetailsActivity::class.java).apply {
                        putExtra(BookingDetailsActivity.EXTRA_BOOKING_ID, bookingId) // Attach the selected booking ID as an Intent extra.
                    }
                    context.startActivity(intent) // Start the booking details activity
                },
                onSubmitQuote = { bookingId ->
                    // Opens the quote submission screen for the selected booking.
                    navController.navigate(
                        NavRoutes.submitQuoteRoute(bookingId)
                    )
                }
            )
        }

        // Handles navigation to the quote submission screen.
        composable(
            route = NavRoutes.SUBMIT_QUOTE_PATTERN,
            arguments = listOf(
                navArgument(NavRoutes.SUBMIT_QUOTE_ARG) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->

            // Retrieves the booking ID passed through the navigation route.
            val bookingId = backStackEntry.arguments
                ?.getString(NavRoutes.SUBMIT_QUOTE_ARG)
                ?: ""

            SubmitQuoteScreen(
                bookingId = bookingId,

                // Uses the authenticated owner's ID when submitting the quote.
                ownerId = currentSession?.userId ?: "",

                onNavigateBack = { navController.popBackStack() }
            )
        }

        // This route allows truck owners to view and manage their submitted quotes.
        composable(NavRoutes.MY_QUOTES) {
            MyQuotesScreen(

                // Passes the authenticated owner's ID to retrieve their own quotes.
                ownerId = currentSession?.userId ?: "",

                // Returns the owner to their dashboard.
                onNavigateBack = {
                    navController.popBackStack()
                },

                // I reuse the quote submission screen when an owner revises a quote.
                // The booking ID identifies the booking associated with the quote.
                onReviseQuote = { bookingId ->
                    navController.navigate(
                        NavRoutes.submitQuoteRoute(bookingId)
                    )
                }
            )
        }
        // This route allows truck owners to view their assigned bookings and update the status of their shipments.
        composable(NavRoutes.OWNER_ASSIGNMENTS) {
            OwnerAssignmentsScreen(
                // Passes the authenticated owner's ID to retrieve their assigned bookings.
                ownerId = currentSession?.userId ?: "",

                // Returns the owner to their dashboard.
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // This route allows clients and truck owners to view their invoices.
        composable(NavRoutes.INVOICE_LIST) {
            InvoiceListScreen(
                // Passes the authenticated user's ID to retrieve their invoices.
                userId = currentSession?.userId ?: "",

                // Determines which invoices and actions are displayed based on the user's role.
                userRole = currentSession?.role ?: UserRole.CLIENT,

                // Returns the user to their dashboard.
                onNavigateBack = {
                    navController.popBackStack()
                },
                // Opens the details screen for the selected invoice.
                onInvoiceClick = { invoiceId ->
                    navController.navigate(
                        NavRoutes.invoiceDetailsRoute(invoiceId)
                    )
                }
            )
        }

        // This route displays the details and payment history of a selected invoice.
        composable(
            route = NavRoutes.INVOICE_DETAILS_PATTERN,
            arguments = listOf(
                // I use a String argument to pass the invoice ID between screens.
                navArgument(NavRoutes.INVOICE_DETAILS_ARG) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->

            // Retrieves the invoice ID passed through the navigation route.
            val invoiceId = backStackEntry.arguments
                ?.getString(NavRoutes.INVOICE_DETAILS_ARG) ?: ""

            InvoiceDetailsScreen(
                invoiceId = invoiceId,

                // Passes the client's ID for payment ownership validation.
                clientId = if (currentSession?.role == UserRole.CLIENT) {
                    currentSession?.userId ?: ""
                } else {
                    ""
                },
                // Only clients can make payments towards their invoices.
                // Truck owners can view invoice details and payment history.
                canRecordPayment = currentSession?.role == UserRole.CLIENT,

                // Returns the user to the invoice list.
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // This route opens the Labourer Dashboard screen.
        // I use popBackStack() to return to the Truck Owner dashboard.
        composable(NavRoutes.LABOURER_DASHBOARD) {
            LabourerDashboardScreen(
                // Opens the shared Settings screen from the labourer dashboard.
                onNavigateToSettings = {
                    navController.navigate(NavRoutes.SETTINGS) {
                        launchSingleTop = true
                    }
                },
                // Clears the session and returns the labourer to the login screen.
                onLogout = performLogout,
                // Passes the authenticated labourer's ID to manage their own jobs.
                userId = if (currentSession?.role == UserRole.LABOURER) {
                    currentSession?.userId ?: ""
                } else {
                    ""
                }
            )
        }

    }
}
