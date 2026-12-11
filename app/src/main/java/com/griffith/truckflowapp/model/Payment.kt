package com.griffith.truckflowapp.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// This enum represents the different payment methods
// that can be used when recording a payment.
enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    BANK_TRANSFER("Bank Transfer"),
    CARD("Card"),
    CHEQUE("Cheque"),
    OTHER("Other")
}

// This class represents an individual payment made towards an invoice.
// I allow multiple payments per invoice so clients can make deposits,
// partial payments or pay the full outstanding balance.
@Entity(
    tableName = "payments",
    foreignKeys = [
        // Links each payment to its associated invoice.
        // Deleting the invoice also removes its payment records.
        ForeignKey(
            entity = Invoice::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    // Improves queries when retrieving the payment history of an invoice.
    indices = [Index("invoiceId")]
)
data class Payment(
    @PrimaryKey val id: String,
    // Identifies the invoice that the payment belongs to.
    val invoiceId: String,
    // I store the payment amount in cents to maintain accurate calculations.
    val amountCents: Long,
    // Stores the method used to make the payment.
    val method: PaymentMethod,
    // Stores the date and time the payment was made in milliseconds.
    val paidAt: Long,
    // Allows an optional note or payment reference to be recorded.
    val note: String?
)