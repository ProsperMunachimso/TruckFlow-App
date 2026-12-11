package com.griffith.truckflowapp.data

import java.util.UUID

// This object is for generating IDs for new bookings and trucks.
// I use UUIDs instead of counters to avoid IDs resetting when the application is restarted.
object IdGenerator {

    // Generates a booking ID with the BK prefix.
    fun newBookingId(): String =
        "BK-" + UUID.randomUUID().toString().take(6).uppercase()

    // Generates a truck ID with the TRK prefix.
    fun newTruckId(): String =
        "TRK-" + UUID.randomUUID().toString().take(6).uppercase()

    // Generates a new User ID with the USR prefix.
    fun newUserId(): String =
        "USR-" + UUID.randomUUID().toString().take(8).uppercase()

    // Generates an ID for each new quote.
    fun newQuoteId(): String =
        "QT-" + UUID.randomUUID().toString().take(8).uppercase()

    // Generates an invoice ID using the first eight characters of a UUID.
    fun newInvoiceId(): String =
        "INV-" + UUID.randomUUID().toString().take(8).uppercase()

    // Generates a payment ID for each payment recorded against an invoice.
    fun newPaymentId(): String =
        "PAY-" + UUID.randomUUID().toString().take(8).uppercase()
}