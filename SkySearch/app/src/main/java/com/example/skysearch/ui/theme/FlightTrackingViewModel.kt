package com.example.skysearch.ui.theme

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.skysearch.data.FlightRepo
import com.example.skysearch.data.NotificationHelper
import com.example.skysearch.data.db.FlightDatabase
import com.example.skysearch.data.model.Flight
import com.example.skysearch.data.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import java.util.Timer
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimerTask

class FlightTrackingViewModel(application: Application) : AndroidViewModel(application) {
    private val database = FlightDatabase.getDatabase(application)
    private val repository = FlightRepo(database)

    private val context: Context = getApplication()
    private val helper = NotificationHelper()
    init {
        helper.createChannel(context)
    }
    private val _uiState = MutableStateFlow<FlightTrackingState>(FlightTrackingState.Initial)
    val uiState: StateFlow<FlightTrackingState> = _uiState

    private val _lastFetchTime = MutableStateFlow<String?>(null)
    val lastFetchTime: StateFlow<String?> = _lastFetchTime

    // Add a flag to track when tracking is stopped
    private val _isTrackingStopped = MutableStateFlow(false)
    val isTrackingStopped: StateFlow<Boolean> = _isTrackingStopped

    // Add a flag to track if flight tracking was stopped and can be resumed
    private val _canResumeTracking = MutableStateFlow(false)
    val canResumeTracking: StateFlow<Boolean> = _canResumeTracking

    private var trackingTimer: Timer? = null
    private var currentFlightNumber: String? = null

    fun trackFlight(flightNumber: String, isResuming: Boolean = false) {
        if (flightNumber.isBlank()) {
            _uiState.value = FlightTrackingState.Error("Please enter a valid flight number")
            return
        }

        _uiState.value = FlightTrackingState.Loading

        // Reset tracking stopped flag
        _isTrackingStopped.value = false
        _canResumeTracking.value = false

        // Cancel any existing timer
        stopTracking(false)

        // Store the current flight number
        currentFlightNumber = flightNumber

        // Start fetching flight data immediately
        fetchFlightData(flightNumber, !isResuming) // Pass true for isInitialTracking if not resuming

        // Set up periodic updates every minute
        trackingTimer = Timer().apply {
            schedule(object : TimerTask() {
                override fun run() {
                    fetchFlightData(flightNumber, false) // Always pass false for updates
                }
            }, 60000, 60000) // Update every minute after the first fetch
        }
    }

    private fun fetchFlightData(flightNumber: String, isInitialTracking: Boolean = false) {
        viewModelScope.launch {
            // Update fetch time for every attempt
            _lastFetchTime.value = getCurrentTime()

            repository.getFlightByNumber(flightNumber)
                .catch { e ->
                    // Log the detailed error
                    Log.e("FlightTrackingViewModel", "API Error: ${e.message}")
                    // Show user-friendly message
                    _uiState.value = FlightTrackingState.Error("Network Error. Please try again later")
                }
                .collect { result ->
                    when (result) {
                        is Result.Loading -> {
                            if (_uiState.value !is FlightTrackingState.Success) {
                                _uiState.value = FlightTrackingState.Loading
                            }
                        }
                        is Result.Success -> {
                            val flight = result.data
                            if (flight != null) {
                                _uiState.value = FlightTrackingState.Success(flight)
                                val identifier: String? = flight.flightInfo?.number
                                if (!isInitialTracking) {
                                    helper.showFlightNotification(
                                        context,
                                        "Flight $identifier Status Updated",
                                        "Current status: ${flight.flightStatus}. Last fetched: ${_lastFetchTime.value}",
                                        identifier
                                    )
                                }
                                // Store flight data in the database for statistics
                                saveFlight(flight, isInitialTracking)
                            } else {
                                _uiState.value = FlightTrackingState.Error("Flight not found")
                                stopTracking(true)
                            }
                        }
                        is Result.Error -> {
                            // Log the detailed error
                            Log.e("FlightTrackingViewModel", "API Error: ${result.message}")
                            // Show user-friendly message
                            _uiState.value = FlightTrackingState.Error("Network Error. Please try again later")
                            stopTracking(true)
                        }

                        else -> {}
                    }
                }
        }
    }

    private fun saveFlight(flight: Flight, isInitialTracking: Boolean) {
        viewModelScope.launch {
            repository.saveFlight(flight, isInitialTracking)
        }
    }

    fun resumeTracking() {
        currentFlightNumber?.let {
            trackFlight(it, true)
        }
    }

    fun stopTracking(setStoppedFlag: Boolean = true) {
        trackingTimer?.cancel()
        trackingTimer = null

        if (setStoppedFlag) {
            _isTrackingStopped.value = true
            // Enable resume functionality if we have a flight number
            _canResumeTracking.value = currentFlightNumber != null
        }
    }

    fun resetTrackingStatus() {
        if (_isTrackingStopped.value) {
            _isTrackingStopped.value = true
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopTracking()
    }

    private fun getCurrentTime(): String {
        val dateFormat = SimpleDateFormat("dd, mmm, yyyy HH:mm:ss", Locale.getDefault())
        return dateFormat.format(java.util.Date())
    }
}

sealed class FlightTrackingState {
    object Initial : FlightTrackingState()
    object Loading : FlightTrackingState()
    data class Success(val flight: Flight) : FlightTrackingState()
    data class Error(val message: String) : FlightTrackingState()
}