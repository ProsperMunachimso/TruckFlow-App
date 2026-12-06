package com.griffith.truckflowapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.model.Truck
import com.griffith.truckflowapp.model.User

// This class is for setting up and managing the local Room database.
// It stores bookings, trucks and registered users so their data can persist even after the application is closed.
@Database(
    entities = [RecentBooking::class, Truck::class, User::class],
    version = 2,
    exportSchema = false
)

// Registers the converter used to store and retrieve booking statuses.
@TypeConverters(BookingStatusConverter::class)
abstract class TruckFlowDatabase : RoomDatabase() {

    // Provides access to the booking, truck and user database operations.
    abstract fun bookingDao(): BookingDao
    abstract fun truckDao(): TruckDao
    abstract fun userDao(): UserDao

    companion object {
        // I use a singleton to ensure the application shares one instance of the database.
        @Volatile
        private var INSTANCE: TruckFlowDatabase? = null

        // Returns the existing database instance or creates one if needed.
        fun getInstance(context: Context): TruckFlowDatabase {

            // Synchronised access prevents multiple threads from creating separate database instances.
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TruckFlowDatabase::class.java,
                    "truckflow.db"
                )
                    // Allows Room to recreate the database when the schema changes and no migration is provided.
                    // This deletes existing data, so proper migrations would be needed in production.
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it } // Stores the database instance for reuse.
            }
        }
    }
}