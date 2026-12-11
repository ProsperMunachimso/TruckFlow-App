package com.griffith.truckflowapp.data

import com.griffith.truckflowapp.model.Truck
import kotlinx.coroutines.flow.Flow

// This class implements the TruckRepository interface using Room.
// I use TruckDao to store and manage trucks so their details
// are retained even after the application is closed.
class RoomTruckRepository(
    private val dao: TruckDao
) : TruckRepository {

    // Observes all trucks and allows the UI to update when truck data changes.
    override fun observeTrucks(): Flow<List<Truck>> = dao.observeAll()

    // I use the filtered DAO query to retrieve only the owner's trucks.
    override fun observeTrucksByOwner(ownerId: String): Flow<List<Truck>> = dao.observeByOwner(ownerId)

    // Stores a new truck using the details entered by the truck owner.
    override suspend fun addTruck(truck: Truck) {
        dao.insert(truck)
    }

    // I use the DAO to retrieve the truck associated with a quote.
    // Returns null if the truck no longer exists in the database.
    override suspend fun findById(truckId: String): Truck? =
        dao.findById(truckId)

    override suspend fun refresh() {
        // Room automatically provides updated data when the database changes.
        // I kept this for future backend integration.
    }

    // Updates the availability of a selected truck.
    override suspend fun updateTruckAvailability(truckId: String, isAvailable: Boolean) {

        // Updates only the availability field without changing other truck details.
        dao.updateAvailability(truckId, isAvailable)
    }
}