package com.griffith.truckflowapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.griffith.truckflowapp.data.BookingRepository
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.ShipmentTracking
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

// This interface represents the different states of the tracking screen.
// I use separate states to distinguish loading, successful tracking and errors.
sealed interface TrackingUiState {

    data object Loading : TrackingUiState

    data class Success(
        val tracking: ShipmentTracking
    ) : TrackingUiState

    data class Error(
        val message: String
    ) : TrackingUiState
}

// This class is for managing shipment tracking using booking data from Room.
// I simulate the truck's movement while using the actual booking status to control its progress.
@OptIn(ExperimentalCoroutinesApi::class)
class TrackingViewModel(
    private val repository: BookingRepository = RepositoryProvider.bookings
) : ViewModel() {

    // Stores tracking flows using both the booking ID and client ID.
    private val trackingFlows = mutableMapOf<Pair<String, String>, StateFlow<TrackingUiState>>()

    // Observes a booking and validates that it belongs to the logged-in client.
    fun track(
        bookingId: String,
        clientId: String
    ): StateFlow<TrackingUiState> =
        trackingFlows.getOrPut(bookingId to clientId) {
            repository.observeBookingById(bookingId)
                .distinctUntilChanged()
                .flatMapLatest { booking ->
                    // Stops the previous simulation whenever the booking changes.
                    flow<TrackingUiState> {
                        // Checks whether the requested booking exists.
                        if (booking == null) {
                            emit(
                                TrackingUiState.Error("Booking not found.")
                            )
                            return@flow
                        }

                        // Prevents clients from tracking another client's booking.
                        if (clientId.isBlank() || booking.clientId != clientId) {
                            emit(
                                TrackingUiState.Error(
                                    "You do not have permission to track this booking."
                                )
                            )
                            return@flow
                        }

                        // Creates tracking information using actual booking details.
                        fun createTracking(progress: Float): TrackingUiState.Success {
                            return TrackingUiState.Success(
                                ShipmentTracking(
                                    bookingId = booking.id,
                                    pickupLocation = booking.pickup,
                                    deliveryLocation = booking.delivery,
                                    status = booking.status,
                                    truckLocation = null,
                                    progress = progress
                                )
                            )
                        }

                        // Controls progress based on the actual booking status.
                        when (booking.status) {
                            // The client is still waiting to accept a quote.
                            BookingStatus.PENDING -> {
                                emit(createTracking(0f))
                            }

                            // The truck has been assigned but has not started moving.
                            BookingStatus.CONFIRMED -> {
                                emit(createTracking(0f))
                            }

                            // Starts the simulation when the owner starts delivery.
                            BookingStatus.IN_TRANSIT -> {
                                val steps = 20
                                emit(createTracking(0f))

                                // Updates the simulated progress every 1.5 seconds.
                                for (i in 1..steps) {
                                    delay(1500)

                                    // Limits progress to 95% until delivery is confirmed.
                                    val progress = (i.toFloat() / steps) * 0.95f
                                    emit(createTracking(progress))
                                }
                            }

                            // Displays full progress when the owner confirms delivery.
                            BookingStatus.DELIVERED -> {
                                emit(createTracking(1f))
                            }

                            // Stops the simulation for cancelled bookings.
                            BookingStatus.CANCELLED -> {
                                emit(createTracking(0f))
                            }
                        }
                    }
                }
                // Handles errors that occur while retrieving tracking information.
                .catch {
                    emit(
                        TrackingUiState.Error(
                            "Unable to retrieve shipment tracking information."
                        )
                    )
                }
                .stateIn(
                    scope = viewModelScope,
                    // Keeps the tracking flow active during short interruptions.
                    started = SharingStarted.WhileSubscribed(
                        stopTimeoutMillis = 5_000,
                        replayExpirationMillis = 0
                    ),
                    // Displays the loading state while retrieving the booking.
                    initialValue = TrackingUiState.Loading
                )
        }
}