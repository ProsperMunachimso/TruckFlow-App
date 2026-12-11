package com.griffith.truckflowapp.data

import androidx.room.TypeConverter
import com.griffith.truckflowapp.model.QuoteStatus

// This class converts QuoteStatus between an enum and a String.
// I store the status by its name rather than its position in the enum.
class QuoteStatusConverter {

    // Converts the quote status to a String for database storage.
    @TypeConverter
    fun fromQuoteStatus(status: QuoteStatus): String = status.name

    // Converts the stored String back to a QuoteStatus.
    @TypeConverter
    fun toQuoteStatus(name: String): QuoteStatus =
        QuoteStatus.valueOf(name)
}