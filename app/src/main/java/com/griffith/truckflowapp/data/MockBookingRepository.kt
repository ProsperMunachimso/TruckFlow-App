package com.griffith.truckflowapp.data

import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.RecentBooking
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// This repository stores the client's bookings temporarily in memory.
// I use a singleton so different screens can access the same booking list.
object MockBookingRepository {

    // These are sample bookings used before connecting the app to the backend.
    private val seedBookings = listOf(
        RecentBooking("BK-ABC123", "Dublin", "Galway", BookingStatus.CONFIRMED, "15 Nov 2026", needsLabour = false),
        RecentBooking("BK-DEF456", "Cork", "Blanchardstown", BookingStatus.PENDING, "20 Nov 2026", needsLabour = true),
        RecentBooking("BK-GHI789", "Limerick", "Dun Laoghaire", BookingStatus.IN_TRANSIT, "3 Dec 2026", needsLabour = true)
    )

    // I use MutableStateFlow to store bookings and notify screens when the list changes.
    private val _bookings = MutableStateFlow(seedBookings)

    // These routes are used to generate different bookings during testing.
    private val newBookingRoutes = listOf(
        "Dublin" to "Cork",
        "Galway" to "Belfast",
        "Sligo" to "Dublin",
        "Waterford" to "Limerick",
        "Cork" to "Galway"
    )

    // This keeps track of how many times the bookings have been refreshed.
    private var refreshCounter = 0

    // This provides the booking list as a read-only Flow.
    fun observeBookings(): Flow<List<RecentBooking>> = _bookings.asStateFlow()

    // This function simulates fetching updated bookings from the backend.
    suspend fun refresh() {

        // I use a delay to simulate the time taken by a network request.
        delay(800)

        refreshCounter++

        // This selects a route based on the number of refreshes.
        val (pickup, delivery) =
            newBookingRoutes[refreshCounter % newBookingRoutes.size]

        // This records the current time for the new booking.
        val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

        // I create a sample booking to show that the data has changed.
        val newBooking = RecentBooking(
            id = "BK-NEW-${refreshCounter.toString().padStart(3, '0')}",
            pickup = pickup,
            delivery = delivery,
            status = BookingStatus.PENDING,
            pickupDate = "Just now, $now"
        )

        // I added the new booking to the beginning and keep only five bookings.
        _bookings.update { current ->
            (listOf(newBooking) + current).take(5)
        }
    }

    // This function adds a booking created by the client.
    fun addBooking(booking: RecentBooking) {

        // I place the new booking first so it appears at the top of the list.
        _bookings.update { current ->
            (listOf(booking) + current).take(5)
        }
    }

    // This function generates an ID for each booking created by the client.
    fun nextBookingId(): String {

        // I find the highest existing user booking number.
        val maxNumber = _bookings.value
            .mapNotNull {
                it.id.removePrefix("BK-USR-").toIntOrNull()
            }
            .maxOrNull() ?: 0

        // This creates the next booking ID with leading zeros.
        return "BK-USR-${(maxNumber + 1).toString().padStart(3, '0')}"
    }

    // Updates a booking when a Labourer accepts the job.
    fun acceptLabourJob(bookingId: String) {
        _bookings.update { current ->
            current.map { booking ->
                if (booking.id == bookingId) {
                    // Remove the labour requirement and confirm the booking.
                    booking.copy(
                        needsLabour = false,
                        status = BookingStatus.CONFIRMED
                    )
                } else {
                    booking
                }
            }
        }
    }

    fun findById(id: String): RecentBooking? = _bookings.value.find {
        it.id == id
    }
    fun getFirstBooking(): RecentBooking? = _bookings.value.firstOrNull()
}
