package com.griffith.truckflowapp.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// These are the possible statuses of a quote.
// I keep them separate from BookingStatus because quotes
// and bookings have different lifecycles.
enum class QuoteStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    WITHDRAWN("Withdrawn"),
    CLOSED("Closed")
}

// This class represents a quote submitted by a truck owner for a booking.
// Multiple owners can submit quotes for the same booking.
@Entity(
    tableName = "quotes",
    foreignKeys = [
        // Associates the quote with an existing booking.
        ForeignKey(
            entity = RecentBooking::class,
            parentColumns = ["id"],
            childColumns = ["bookingId"],
            onDelete = ForeignKey.CASCADE
        ),

        // Prevents a truck from being deleted while a quote references it.
        ForeignKey(
            entity = Truck::class,
            parentColumns = ["id"],
            childColumns = ["truckId"],
            onDelete = ForeignKey.RESTRICT
        ),

        // Associates the quote with the owner who submitted it.
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["ownerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("bookingId"),
        Index("ownerId"),
        Index("truckId"),

        // Prevents an owner from submitting duplicate quotes for the same booking.
        Index(value = ["bookingId", "ownerId"], unique = true)
    ]
)
data class Quote(
    @PrimaryKey val id: String,
    val bookingId: String,
    val ownerId: String,
    val truckId: String,

    // I store monetary values in cents to avoid floating-point rounding errors.
    val transportCents: Long,
    val labourCents: Long,
    val additionalCents: Long,
    val totalCents: Long,

    val notes: String?,

    // Stores the time the quote was created in milliseconds.
    val createdAt: Long,
    val status: QuoteStatus
)