package com.griffith.truckflowapp.data

import androidx.room.withTransaction
import com.griffith.truckflowapp.model.InvoiceStatus
import com.griffith.truckflowapp.model.Payment
import kotlinx.coroutines.flow.Flow

// This class implements PaymentRepository using the Room database.
// It handles payment recording, validation and invoice balance updates.
class RoomPaymentRepository(
    private val paymentDao: PaymentDao,
    private val invoiceDao: InvoiceDao,
    private val db: TruckFlowDatabase
) : PaymentRepository {
    // Retrieves the payment history associated with a specific invoice.
    override fun observeByInvoice(invoiceId: String) =
        paymentDao.observeByInvoice(invoiceId)

    // Retrieves the total revenue received by the owner from a given date.
    override fun observeRevenueForOwnerSince(
        ownerId: String,
        sinceMillis: Long
    ) = paymentDao.observeRevenueForOwnerSince(ownerId, sinceMillis)

    // This function records a payment against an invoice.
    // It supports both partial and full payments.
    override suspend fun recordPayment(payment: Payment, clientId: String) {
        // I use a transaction to ensure the payment record and invoice balance are updated together.
        // If either operation fails, the entire transaction is rolled back.
        db.withTransaction {

            // Prevents zero or negative payment amounts from being recorded.
            if (payment.amountCents <= 0) {
                throw IllegalStateException("Payment amount must be positive")
            }

            // Retrieves the invoice associated with the payment.
            val invoice = invoiceDao.findById(payment.invoiceId)
                ?: throw IllegalStateException("Invoice not found")

            // I check that the invoice belongs to the client making the payment.
            if (clientId.isBlank() || invoice.clientId != clientId) {
                throw IllegalStateException("You cannot pay another client's invoice")
            }

            // Prevents additional payments against a fully paid invoice.
            if (invoice.status == InvoiceStatus.PAID) {
                throw IllegalStateException("Invoice is already fully paid")
            }

            // Calculates the remaining balance by subtracting the amount already paid from the total invoice amount.
            val remaining = invoice.totalCents - invoice.paidCents

            // I prevent overpayments by checking the payment amount against the remaining invoice balance.
            if (payment.amountCents > remaining) {
                throw IllegalStateException(
                    "Payment exceeds outstanding balance of €%.2f".format(remaining / 100.0)
                )
            }

            // Saves the individual payment to maintain a payment history.
            paymentDao.insert(payment)
            // Calculates the updated total amount paid towards the invoice.
            val newPaid = invoice.paidCents + payment.amountCents

            // Determines the invoice status based on the updated payment total.
            val newStatus = when {
                // The invoice is fully paid when the total amount is covered.
                newPaid >= invoice.totalCents -> InvoiceStatus.PAID

                // The invoice is partially paid when an outstanding balance remains.
                newPaid > 0 -> InvoiceStatus.PARTIALLY_PAID

                // The invoice remains unpaid if no amount has been paid.
                else -> InvoiceStatus.UNPAID
            }
            // Updates the invoice balance and status within the same transaction used to insert the payment record.
            invoiceDao.updatePaymentStatus(invoice.id, newPaid, newStatus)
        }
    }
}