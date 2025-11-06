package com.example.skysearch.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "route_statistics")
data class RouteStatisticEntity (
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // Route identification
    val departureAirport: String,
    val departureCity: String,
    val arrivalAirport: String,
    val arrivalCity: String,

    // Statistics - store time in minutes instead of milliseconds
    val averageFlightTimeMinutes: Int,
    val flightCount: Int,

    // Metadata
    val lastUpdated: Long = System.currentTimeMillis()
)