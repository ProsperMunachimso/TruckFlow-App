package com.griffith.truckflowapp.data

import androidx.room.withTransaction
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.Quote
import com.griffith.truckflowapp.model.QuoteStatus
import kotlinx.coroutines.flow.Flow

// This class implements QuoteRepository using Room.
// I validate truck ownership and availability before saving quotes.
class RoomQuoteRepository(
    private val quoteDao: QuoteDao,
    private val truckDao: TruckDao,
    private val bookingDao: BookingDao,
    private val db: TruckFlowDatabase
) : QuoteRepository {

    // Retrieves all quotes associated with a booking.
    override fun observeByBooking(bookingId: String): Flow<List<Quote>> =
        quoteDao.observeByBooking(bookingId)

    // Retrieves quotes belonging to the specified truck owner.
    override fun observeByOwner(ownerId: String): Flow<List<Quote>> =
        quoteDao.observeByOwner(ownerId)

    // Observes the number of pending quotes submitted by the owner.
    override fun countPendingByOwner(ownerId: String): Flow<Int> =
        quoteDao.countPendingByOwner(ownerId)

    // Retrieves an existing pending quote for the booking and owner.
    override suspend fun findPendingQuote(
        bookingId: String,
        ownerId: String
    ): Quote? =
        quoteDao.findPendingByBookingAndOwner(bookingId, ownerId)

    // This function handles new quotes, revisions and resubmissions.
    override suspend fun submitQuote(quote: Quote) {

        // Retrieves the selected truck from the database.
        val truck = truckDao.findById(quote.truckId)
            ?: throw IllegalStateException("Truck not found")

        // Ensures the selected truck belongs to the owner submitting the quote.
        if (truck.ownerId != quote.ownerId) {
            throw IllegalStateException("Truck does not belong to this owner")
        }

        // Prevents unavailable trucks from being offered.
        if (!truck.isAvailable) {
            throw IllegalStateException("Truck is not available")
        }

        // I retrieve the existing quote regardless of its status.
        // This allows rejected and withdrawn quotes to be found when resubmitting.
        val existing = quoteDao.findByBookingAndOwner(
            quote.bookingId,
            quote.ownerId
        )

        if (existing != null) {

            // Prevents the owner from reopening an accepted or closed quote.
            if (existing.status == QuoteStatus.ACCEPTED ||
                existing.status == QuoteStatus.CLOSED
            ) {
                throw IllegalStateException(
                    "Cannot resubmit a ${existing.status.name.lowercase()} quote"
                )
            }

            // I update the existing quote instead of inserting a duplicate.
            // Using copy preserves the original quote ID and creation date.
            quoteDao.update(
                existing.copy(
                    truckId = quote.truckId,
                    transportCents = quote.transportCents,
                    labourCents = quote.labourCents,
                    additionalCents = quote.additionalCents,
                    totalCents = quote.totalCents,
                    notes = quote.notes,

                    // Returns rejected or withdrawn quotes to pending
                    // so the client can review the updated offer.
                    status = QuoteStatus.PENDING
                )
            )
        } else {

            // Creates a new quote if the owner has not quoted on this booking before.
            quoteDao.insert(quote)
        }
    }

    // Allows a truck owner to withdraw a pending quote.
    override suspend fun withdrawQuote(quoteId: String) {

        // Returns without making changes if the quote does not exist.
        val existing = quoteDao.findById(quoteId) ?: return

        // Prevents quotes that are no longer pending from being withdrawn.
        if (existing.status != QuoteStatus.PENDING) {
            throw IllegalStateException("Only pending quotes can be withdrawn")
        }

        // Updates the status instead of deleting the quote,
        // allowing the owner to resubmit it later.
        quoteDao.updateStatus(quoteId, QuoteStatus.WITHDRAWN)
    }

    // This function allows a client to accept a quote and confirm their booking.
    override suspend fun acceptQuote(quoteId: String, clientId: String) {
        // I use a Room transaction to ensure all database changes succeed together.
        // If any operation fails, the changes made within the transaction are rolled back.
        db.withTransaction {

            // Retrieves the quote selected by the client.
            val quote = quoteDao.findById(quoteId)
                ?: throw IllegalStateException("Quote not found")

            // Prevents the client from accepting a quote that is no longer pending.
            if (quote.status != QuoteStatus.PENDING) {
                throw IllegalStateException("This quote is no longer pending")
            }

            // Retrieves the booking associated with the selected quote.
            val booking = bookingDao.findById(quote.bookingId)
                ?: throw IllegalStateException("Booking not found")

            // Ensures the booking belongs to the client accepting the quote.
            if (booking.clientId != clientId) {
                throw IllegalStateException("You do not own this booking")
            }

            // Prevents a quote from being accepted for a booking
            // that is already confirmed, cancelled or completed.
            if (booking.status != BookingStatus.PENDING) {
                throw IllegalStateException(
                    "Booking is already ${booking.status.label.lowercase()}"
                )
            }

            // Retrieves the truck offered by the owner.
            val truck = truckDao.findById(quote.truckId)
                ?: throw IllegalStateException("Truck no longer exists")

            // I check the truck's availability again because it may have
            // changed since the owner originally submitted the quote.
            if (!truck.isAvailable) {
                throw IllegalStateException("Truck is no longer available")
            }
            // Confirms the booking and assigns the selected truck and owner.
            bookingDao.update(
                booking.copy(
                    status = BookingStatus.CONFIRMED,
                    assignedTruckId = quote.truckId,
                    assignedOwnerId = quote.ownerId,

                    // Stores the accepted quote ID for future invoice generation.
                    acceptedQuoteId = quote.id
                )
            )
            // Marks the client's selected quote as accepted.
            quoteDao.updateStatus(quote.id, QuoteStatus.ACCEPTED)

            // Closes the remaining pending quotes because the booking has now been assigned to a truck owner.
            quoteDao.closeCompetitors(quote.bookingId, quote.id)
        }
    }

    // This function allows a client to reject an individual quote without cancelling the booking.
    override suspend fun rejectQuote(quoteId: String) {
        // Retrieves the quote the client wants to reject.
        val quote = quoteDao.findById(quoteId)
            ?: throw IllegalStateException("Quote not found")

        // Prevents quotes that are no longer pending from being rejected.
        if (quote.status != QuoteStatus.PENDING) {
            throw IllegalStateException("Only pending quotes can be rejected")
        }
        // Updates only the quote status so the client can still review and accept other offers for the booking.
        quoteDao.updateStatus(quoteId, QuoteStatus.REJECTED)
    }
}