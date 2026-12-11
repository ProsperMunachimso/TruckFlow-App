package com.griffith.truckflowapp.data

import androidx.room.TypeConverter
import com.griffith.truckflowapp.model.InvoiceStatus
import com.griffith.truckflowapp.model.PaymentMethod

// This class is for converting InvoiceStatus between an enum and a String.
// I use this to allow Room to store and retrieve invoice statuses.
class InvoiceStatusConverter {

    // Converts the invoice status to a String before storing it in Room.
    @TypeConverter
    fun fromStatus(status: InvoiceStatus): String = status.name

    // Converts the stored String back to its corresponding InvoiceStatus.
    @TypeConverter
    fun toStatus(name: String): InvoiceStatus = InvoiceStatus.valueOf(name)
}

// This class is for converting PaymentMethod between an enum and a String.
// I use this to store the payment method associated with each payment record.
class PaymentMethodConverter {

    // Converts the payment method to a String before storing it in Room.
    @TypeConverter
    fun fromMethod(method: PaymentMethod): String = method.name

    // Converts the stored String back to its corresponding PaymentMethod.
    @TypeConverter
    fun toMethod(name: String): PaymentMethod = PaymentMethod.valueOf(name)
}