package com.griffith.truckflowapp.navigation

object NavRoutes {
    const val ROLE_SELECTION = "role_selection"
    const val CLIENT_TRUCKS = "client_trucks"
    const val CREATE_BOOKING = "create_booking"
    const val MY_BOOKINGS = "my_bookings"
    const val OWNER_DASHBOARD = "owner_dashboard"
    const val ADD_TRUCK = "add_truck"
    const val MY_TRUCKS = "my_trucks"

    // Added a route with a booking ID path argument. The pattern is used by NavHost,
    const val TRACK_SHIPMENT_PATTERN = "track_shipment/{bookingId}"
    const val TRACK_SHIPMENT_ARG = "bookingId"
    const val BOOKING_REQUESTS = "booking_requests"
    const val LABOURER_DASHBOARD = "labourer_dashboard"
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val REGISTER = "register"
    // Route used to open the quote submission screen for a specific booking.
    const val SUBMIT_QUOTE_PATTERN = "submit_quote/{bookingId}"
    const val SUBMIT_QUOTE_ARG = "bookingId"
    // Route used by the client to view quotes submitted for their booking.
    const val VIEW_QUOTES_PATTERN = "view_quotes/{bookingId}"
    const val VIEW_QUOTES_ARG = "bookingId"
    const val MY_QUOTES = "my_quotes"
    // Route for clients and owners to view their invoices.
    const val INVOICE_LIST = "invoice_list"
    // Route pattern and argument for viewing a specific invoice.
    const val INVOICE_DETAILS_PATTERN = "invoice_details/{invoiceId}"
    const val INVOICE_DETAILS_ARG = "invoiceId"
    const val OWNER_ASSIGNMENTS = "owner_assignments" // Route for displaying bookings assigned to the truck owner.
    // Route for the application's appearance settings.
    const val SETTINGS = "settings"

    // This the helper function builds a concrete route for navigate().
    fun trackShipmentRoute(bookingId: String) = "track_shipment/$bookingId"

    // I pass the selected booking ID through the navigation route.
    fun submitQuoteRoute(bookingId: String) = "submit_quote/$bookingId"

    // I pass the booking ID so the client can view quotes for that booking.
    fun viewQuotesRoute(bookingId: String) = "view_quotes/$bookingId"

    // Generates the navigation route using the selected invoice ID.
    fun invoiceDetailsRoute(invoiceId: String) = "invoice_details/$invoiceId"

}