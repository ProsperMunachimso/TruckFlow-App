package com.griffith.truckflowapp.data

import android.content.Context
import android.provider.SyncStateContract.Helpers.update

// This object provides a central place for accessing the booking and truck repositories throughout the application.
// I use it to avoid creating separate repository instances in each screen.
object RepositoryProvider {

    // Stores the repository instances after initialisation.
    private var _bookings: BookingRepository? = null
    private var _trucks: TruckRepository? = null
    private var _users: UserDao? = null
    private var _quotes: QuoteRepository? = null
    private var _invoices: InvoiceRepository? = null
    private var _payments: PaymentRepository? = null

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

    // Provides access to the invoice repository for generating and retrieving invoices.
    val invoices: InvoiceRepository
        get() = _invoices ?: error("RepositoryProvider.initialize() not called")

    // Provides access to the payment repository for recording payments and retrieving payment history.
    val payments: PaymentRepository
        get() = _payments ?: error("RepositoryProvider.initialize() not called")

    // Initialises both repositories using the local Room database.
    fun initialize(context: Context) {
        // Prevents the repositories from being initialised more than once.
        if (_bookings != null) return

        // Retrieves the shared database instance.
        val db = TruckFlowDatabase.getInstance(context)

        // Creates the repositories using their corresponding DAOs.
        _bookings = RoomBookingRepository(db.bookingDao(), db = db) // Initialises the booking repository with the DAO and database to support transactional shipment status updates.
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

        // Initialises the invoice repository with the DAOs needed to retrieve bookings, accepted quotes and generate invoices.
        _invoices = RoomInvoiceRepository(
            invoiceDao = db.invoiceDao(),
            bookingDao = db.bookingDao(),
            quoteDao = db.quoteDao(),
            // Supports transactions when validating and generating invoices.
            db = db
        )

        // Initialises the payment repository with the DAOs needed to record payments and update invoice balances.
        _payments = RoomPaymentRepository(
            paymentDao = db.paymentDao(),
            invoiceDao = db.invoiceDao(),
            // I pass the database instance to ensure payments and invoice balances are updated within the same transaction.
            db = db
        )
    }
}