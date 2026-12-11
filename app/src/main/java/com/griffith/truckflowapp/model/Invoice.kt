package com.griffith.truckflowapp.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// This enum represents the different payment statuses of an invoice.
enum class InvoiceStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIALLY_PAID("Partially Paid"),
    PAID("Paid")
}

// This class represents an invoice generated from an accepted quote.
// I store the agreed prices separately so the invoice retains its
// original amounts even if the quote is modified later.
@Entity(
    tableName = "invoices",
    foreignKeys = [
        // Links the invoice to its associated booking.
        // Deleting the booking also deletes its invoice.
        ForeignKey(
            entity = RecentBooking::class,
            parentColumns = ["id"],
            childColumns = ["bookingId"],
            onDelete = ForeignKey.CASCADE
        ),

        // Links the invoice to the quote accepted by the client.
        // I use RESTRICT to prevent an invoiced quote from being deleted.
        ForeignKey(
            entity = Quote::class,
            parentColumns = ["id"],
            childColumns = ["acceptedQuoteId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        // Ensures that only one invoice can be generated per booking.
        Index("bookingId", unique = true),

        // These indices improve queries when retrieving invoices
        // belonging to a particular client, owner or accepted quote.
        Index("clientId"),
        Index("ownerId"),
        Index("acceptedQuoteId")
    ]
)
data class Invoice(
    @PrimaryKey val id: String,

    // The invoice number displayed to the client and truck owner.
    val invoiceNumber: String,

    // Identifies the booking and accepted quote used to generate the invoice.
    val bookingId: String,
    val acceptedQuoteId: String,

    // Identifies the parties involved and the truck assigned to the booking.
    val clientId: String,
    val ownerId: String,
    val truckId: String,

    // I store monetary values in cents using Long to avoid
    // floating-point precision issues when calculating prices.
    val transportCents: Long,
    val labourCents: Long,
    val additionalCents: Long,

    // Stores the total agreed cost copied from the accepted quote.
    val totalCents: Long,

    // Stores the invoice creation date in milliseconds.
    val issueDate: Long,

    // Stores the payment deadline, intended to be 30 days after issue.
    val dueDate: Long,

    // Indicates whether the invoice is unpaid, partially paid or fully paid.
    val status: InvoiceStatus,

    // Stores the total amount paid towards the invoice.
    // This should be updated in the same transaction that records a payment.
    val paidCents: Long
)