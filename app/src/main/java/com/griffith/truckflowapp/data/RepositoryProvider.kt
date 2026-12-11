package com.griffith.truckflowapp.data

import android.content.Context

// This object provides a central place for accessing the booking and truck repositories throughout the application.
// I use it to avoid creating separate repository instances in each screen.
object RepositoryProvider {

    // Stores the repository instances after initialisation.
    private var _bookings: BookingRepository? = null
    private var _trucks: TruckRepository? = null
    private var _users: UserDao? = null
    private var _quotes: QuoteRepository? = null

    // Provides access to the booking repository.
    val bookings: BookingRepository
        get() = _bookings ?: error("RepositoryProvider.initialize() not called")

    // Provides access to the truck repository.
    val trucks: TruckRepository
        get() = _trucks ?: error("RepositoryProvider.initialize() not called")

    // Provides access to user database operations for authentication.
    val users: UserDao
        get() = _users ?: error("RepositoryProvider.initialize() not called")

    // Provides access to the quote repository after initialisation.
    val quotes: QuoteRepository
        get() = _quotes ?: error("RepositoryProvider.initialize() not called")

    // Initialises both repositories using the local Room database.
    fun initialize(context: Context) {
        // Prevents the repositories from being initialised more than once.
        if (_bookings != null) return

        // Retrieves the shared database instance.
        val db = TruckFlowDatabase.getInstance(context)

        // Creates the repositories using their corresponding DAOs.
        _bookings = RoomBookingRepository(db.bookingDao())
        _trucks = RoomTruckRepository(db.truckDao())
        // Retrieves the UserDao for registration, login and session validation.
        _users = db.userDao()
        // Initialises the quote repository with the DAOs needed to manage quotes, validate trucks and update bookings.
        _quotes = RoomQuoteRepository(
            quoteDao = db.quoteDao(),
            truckDao = db.truckDao(),
            bookingDao = db.bookingDao(),
            db = db  // I pass the database instance to support transactions when accepting quotes and confirming bookings.
        )
    }
}