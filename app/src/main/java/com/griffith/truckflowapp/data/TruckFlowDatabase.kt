package com.griffith.truckflowapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.griffith.truckflowapp.model.Invoice
import com.griffith.truckflowapp.model.Payment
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
        Quote::class,
        Invoice::class,
        Payment::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(
    BookingStatusConverter::class,
    QuoteStatusConverter::class,
    InvoiceStatusConverter::class,
    PaymentMethodConverter::class
)
abstract class TruckFlowDatabase : RoomDatabase() {

    abstract fun bookingDao(): BookingDao
    abstract fun truckDao(): TruckDao
    abstract fun userDao(): UserDao
    abstract fun quoteDao(): QuoteDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun paymentDao(): PaymentDao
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
                    // I register both migrations to preserve existing records when upgrading the database from version 3 or 4 to version 5 and then version 6.
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)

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

// This migration upgrades the database from version 4 to version 5.
// I create the invoices and payments tables without deleting existing bookings, trucks, users or quotes.
val MIGRATION_4_5 = object : Migration(4, 5) {

    override fun migrate(db: SupportSQLiteDatabase) {

        // Creates the invoices table using the structure defined
        // in the Invoice entity.
        // Each invoice references an existing booking and accepted quote.
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `invoices` (
                `id` TEXT NOT NULL,
                `invoiceNumber` TEXT NOT NULL,
                `bookingId` TEXT NOT NULL,
                `acceptedQuoteId` TEXT NOT NULL,
                `clientId` TEXT NOT NULL,
                `ownerId` TEXT NOT NULL,
                `truckId` TEXT NOT NULL,
                `transportCents` INTEGER NOT NULL,
                `labourCents` INTEGER NOT NULL,
                `additionalCents` INTEGER NOT NULL,
                `totalCents` INTEGER NOT NULL,
                `issueDate` INTEGER NOT NULL,
                `dueDate` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `paidCents` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`bookingId`) REFERENCES `bookings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`acceptedQuoteId`) REFERENCES `quotes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
            )
            """.trimIndent()
        )

        // I use a unique index to prevent multiple invoices
        // from being generated for the same booking.
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_invoices_bookingId` ON `invoices` (`bookingId`)"
        )

        // Improves the performance of queries when retrieving
        // invoices belonging to a specific client.
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_invoices_clientId` ON `invoices` (`clientId`)"
        )
        // Improves queries when retrieving a truck owner's invoices.
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_invoices_ownerId` ON `invoices` (`ownerId`)"
        )
        // Creates an index for the accepted quote referenced by the invoice.
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_invoices_acceptedQuoteId` ON `invoices` (`acceptedQuoteId`)"
        )

        // Creates the payments table using the structure defined in the Payment entity.
        // I use a foreign key to ensure each payment belongs to an existing invoice.
        db.execSQL(
            """ CREATE TABLE IF NOT EXISTS `payments` (
                `id` TEXT NOT NULL,
                `invoiceId` TEXT NOT NULL,
                `amountCents` INTEGER NOT NULL,
                `method` TEXT NOT NULL,
                `paidAt` INTEGER NOT NULL,
                `note` TEXT,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`invoiceId`) REFERENCES `invoices`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            ) """.trimIndent()
        )
        // Improves the performance of queries when retrieving the payment history associated with an invoice.
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_payments_invoiceId` ON `payments` (`invoiceId`)"
        )
    }
}

// This migration upgrades the database from version 5 to version 6.
// I add two nullable columns to support labourer assignment and completion without deleting existing bookings.
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Stores the ID of the labourer who accepted the job.
        db.execSQL(
            "ALTER TABLE `bookings` ADD COLUMN `acceptedByLabourerId` TEXT"
        )
        // Stores the timestamp when the labourer completes the job.
        db.execSQL(
            "ALTER TABLE `bookings` ADD COLUMN `labourCompletedAt` INTEGER"
        )
    }
}