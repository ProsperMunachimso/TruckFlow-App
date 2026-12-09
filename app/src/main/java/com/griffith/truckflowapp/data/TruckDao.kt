package com.griffith.truckflowapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.griffith.truckflowapp.model.Truck
import kotlinx.coroutines.flow.Flow

// This interface defines the database operations used
// to store, retrieve and manage trucks in TruckFlow.
@Dao
interface TruckDao {

    // Retrieves all trucks with the most recently inserted truck first.
    // Flow allows the UI to update automatically when truck data changes.
    @Query("SELECT * FROM trucks ORDER BY rowid DESC")
    fun observeAll(): Flow<List<Truck>>

    // Retrieves only the trucks belonging to the specified truck owner.
    @Query("SELECT * FROM trucks WHERE ownerId = :ownerId ORDER BY rowid DESC")
    fun observeByOwner(ownerId: String): Flow<List<Truck>>

    // Retrieves a specific truck using its ID.
    @Query("SELECT * FROM trucks WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): Truck?

    // Inserts a truck or replaces an existing truck with the same ID.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(truck: Truck)

    // Inserts multiple trucks into the database at once.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trucks: List<Truck>)

    // Updates only the availability of the selected truck without modifying its other details.
    @Query("UPDATE trucks SET isAvailable = :isAvailable WHERE id = :id")
    suspend fun updateAvailability(id: String, isAvailable: Boolean)

    // Removes all trucks from the trucks table.
    @Query("DELETE FROM trucks")
    suspend fun clear()

    // Returns the total number of trucks stored in the database.
    @Query("SELECT COUNT(*) FROM trucks")
    suspend fun count(): Int
}