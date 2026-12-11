package com.griffith.truckflowapp.data

import com.griffith.truckflowapp.model.Quote
import kotlinx.coroutines.flow.Flow

// This interface defines the operations for managing quotes.
interface QuoteRepository {

    // Observes all quotes submitted for a specific booking.
    fun observeByBooking(bookingId: String): Flow<List<Quote>>

    // Observes quotes submitted by a specific truck owner.
    fun observeByOwner(ownerId: String): Flow<List<Quote>>

    // Counts the owner's pending quotes.
    fun countPendingByOwner(ownerId: String): Flow<Int>

    // Retrieves an existing pending quote so the owner can revise it.
    suspend fun findPendingQuote(bookingId: String, ownerId: String): Quote?

    // Submits a new quote or updates an existing pending quote.
    suspend fun submitQuote(quote: Quote)

    // Allows the owner to withdraw a pending quote.
    suspend fun withdrawQuote(quoteId: String)

    // Accepts a quote and assigns the selected truck to the booking.
   suspend fun acceptQuote(quoteId: String, clientId: String)

    // Allows the client to reject a quote.
   suspend fun rejectQuote(quoteId: String)
}