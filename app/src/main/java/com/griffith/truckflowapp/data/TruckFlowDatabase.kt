package com.griffith.truckflowapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.griffith.truckflowapp.model.Quote
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.model.Truck
import com.griffith.truckflowapp.model.User

// This class manages the Room database and provides access to the DAOs.
@Database(
    entities = [
        RecentBooking::class,
        Truck::class,
        User::class,
        Quote::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(
    BookingStatusConverter::class,
    QuoteStatusConverter::class
)
abstract class TruckFlowDatabase : RoomDatabase() {

    abstract fun bookingDao(): BookingDao
    abstract fun truckDao(): TruckDao
    abstract fun userDao(): UserDao
    abstract fun quoteDao(): QuoteDao
    companion object {
        // Ensures changes to the database instance are visible across threads.
        @Volatile
        private var INSTANCE: TruckFlowDatabase? = null

        // I use a singleton to maintain one database instance throughout the app.
        fun getInstance(context: Context): TruckFlowDatabase {
            return INSTANCE ?: synchronized(this) {

                // Checks again in case another thread has created the database.
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TruckFlowDatabase::class.java,
                    "truckflow.db"
                )
                    // Preserves existing records when upgrading from version 3 to 4.
                    .addMigrations(MIGRATION_3_4)

                    // Recreates the database if a required migration is missing.
                    .fallbackToDestructiveMigration()
                    .build()

                    // Stores the database instance for future use.
                    .also { INSTANCE = it }
            }
        }
    }
}

// This migration upgrades the database without deleting existing records.
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // I added three nullable columns to store the accepted quote
        // and the truck and owner assigned to the booking.
        db.execSQL(
            "ALTER TABLE `bookings` ADD COLUMN `assignedTruckId` TEXT"
        )
        db.execSQL(
            "ALTER TABLE `bookings` ADD COLUMN `assignedOwnerId` TEXT"
        )
        db.execSQL(
            "ALTER TABLE `bookings` ADD COLUMN `acceptedQuoteId` TEXT"
        )

        // Creates the quotes table using the same structure as the Quote entity.
        // Foreign keys ensure each quote references an existing booking, truck and owner.
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `quotes` (
                `id` TEXT NOT NULL,
                `bookingId` TEXT NOT NULL,
                `ownerId` TEXT NOT NULL,
                `truckId` TEXT NOT NULL,
                `transportCents` INTEGER NOT NULL,
                `labourCents` INTEGER NOT NULL,
                `additionalCents` INTEGER NOT NULL,
                `totalCents` INTEGER NOT NULL,
                `notes` TEXT,
                `createdAt` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`bookingId`) REFERENCES `bookings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`ownerId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`truckId`) REFERENCES `trucks`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
            )
            """.trimIndent()
        )

        // I created indices to improve the performance of quote queries.
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_quotes_bookingId` ON `quotes` (`bookingId`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_quotes_ownerId` ON `quotes` (`ownerId`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_quotes_truckId` ON `quotes` (`truckId`)"
        )

        // Prevents an owner from creating multiple quotes for the same booking.
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_quotes_bookingId_ownerId` ON `quotes` (`bookingId`, `ownerId`)"
        )
    }
}