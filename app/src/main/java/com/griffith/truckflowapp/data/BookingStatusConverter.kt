package com.griffith.truckflowapp.data

import androidx.room.TypeConverter
import com.griffith.truckflowapp.model.BookingStatus

// This class is for converting booking statuses when storing
// and retrieving bookings from the Room database.
// I use strings instead of integers so changing the order
// of the enum values does not affect existing bookings.
class BookingStatusConverter {

    // Converts the booking status to a string before storing it in the database.
    @TypeConverter
    fun fromBookingStatus(status: BookingStatus): String = status.name

    // Converts the stored string back to its corresponding BookingStatus enum.
    @TypeConverter
    fun toBookingStatus(name: String): BookingStatus = BookingStatus.valueOf(name)
}