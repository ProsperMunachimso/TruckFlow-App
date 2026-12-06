package com.griffith.truckflowapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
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
import com.griffith.truckflowapp.screens.RoleSelectionScreen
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
import com.griffith.truckflowapp.screens.BookingRequestsScreen
import com.griffith.truckflowapp.screens.LabourerDashboardScreen

// This class is for starting the application and setting up the main layout.
// I used a single Activity with Compose Navigation to manage the different screens.

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // I use enableEdgeToEdge to allow the app to draw behind the system bars.
        enableEdgeToEdge()
        // I initialise the repositories before loading the UI so all screens can access the Room database through the RepositoryProvider.
        RepositoryProvider.initialize(applicationContext)

        // This sets up the application's interface using Jetpack Compose.
        setContent {
            // I keep the selected theme here so it stays the same
            // when the user navigates between different screens.
            var themeMode by remember {
                mutableStateOf(ThemeMode.SYSTEM)
            }
            // This applies the selected theme throughout TruckFlow.
            TruckFlowAppTheme(themeMode = themeMode) {
                // Scaffold provides the main layout for the application.
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->

                    TruckFlowApp(
                        themeMode = themeMode,
                        // I use this function to switch between the four theme modes.
                        onCycleThemeMode = {

                            // This cycles through System, Light, Dark and Ambient.
                            themeMode = when (themeMode) {
                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.AUTO_AMBIENT
                                ThemeMode.AUTO_AMBIENT -> ThemeMode.SYSTEM
                            }
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}


// This function is for managing navigation between the different screens.
// I separated it from MainActivity to keep the navigation code organised.
// I also pass the selected theme to the Role Selection screen.
@Composable
fun TruckFlowApp(
    themeMode: ThemeMode,
    onCycleThemeMode: () -> Unit,
    modifier: Modifier = Modifier
) {

    // I used rememberNavController to manage navigation and the back stack.
    val navController = rememberNavController()
    val context = LocalContext.current
    // NavHost displays the current screen based on its route.
    // The role selection screen is the first screen shown when the app opens.
    NavHost(
        navController = navController,
        startDestination = NavRoutes.ROLE_SELECTION,
        modifier = modifier
    ) {

        // This route displays the role selection screen.
        // I pass the current theme and the function used to change it.
        composable(NavRoutes.ROLE_SELECTION) {
            RoleSelectionScreen(
                // This shows the currently selected theme mode.
                currentThemeMode = themeMode,
                // This allows the user to switch between theme modes.
                onCycleThemeMode = onCycleThemeMode,

                onRoleSelected = { role ->
                    // I use when to navigate based on the selected role.
                    when (role) {
                        // Opens the Client dashboard.
                        UserRole.CLIENT ->
                            navController.navigate(NavRoutes.CLIENT_TRUCKS)

                        // Opens the Truck Owner dashboard.
                        UserRole.OWNER ->
                            navController.navigate(NavRoutes.OWNER_DASHBOARD)

                        // Opens the LAbourer Dashboard.
                        UserRole.LABOURER ->
                            navController.navigate(NavRoutes.LABOURER_DASHBOARD)
//                            android.widget.Toast.makeText(
//                                context,
//                                "Labourer dashboard coming soon",
//                                android.widget.Toast.LENGTH_SHORT
//                            ).show()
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
                }
            )
        }

        // This route displays the form for creating a booking.
        composable(NavRoutes.CREATE_BOOKING) {
            CreateBookingScreen(

                // Return to the previous screen when the back button is pressed.
                onNavigateBack = {
                    navController.popBackStack()
                }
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
            val bookingId = backStackEntry.arguments
                ?.getString(NavRoutes.TRACK_SHIPMENT_ARG)
                ?: ""
            TrackShipmentScreen(
                bookingId = bookingId,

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
                }
            )
        }

        // This route opens the Truck Owner dashboard.
        composable(NavRoutes.OWNER_DASHBOARD) {
            TruckOwnerDashboardScreen(
                // This takes the user back to the previous screen.
                onNavigateBack = {
                    navController.popBackStack()
                },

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
                }
            )
        }

        // This route opens the Add Truck screen.
        // I use popBackStack() to return to the Truck Owner dashboard.
        composable(NavRoutes.ADD_TRUCK) {
            AddTruckScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // This route opens the My Trucks screen.
        // I use popBackStack() to return to the Truck Owner dashboard.
        composable(NavRoutes.MY_TRUCKS) {
            MyTrucksScreen(
                onNavigateBack = { navController.popBackStack() }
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
                }
            )
        }
        // This route opens the Labourer Dashboard screen.
        // I use popBackStack() to return to the Truck Owner dashboard.
        composable(NavRoutes.LABOURER_DASHBOARD) {
            LabourerDashboardScreen(
                onNavigateBack = {
                    navController.popBackStack() // This takes the user back to the previous screen.
                }
            )
        }

    }
}
