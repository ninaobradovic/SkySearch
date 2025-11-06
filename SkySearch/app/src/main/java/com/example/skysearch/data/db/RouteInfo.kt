package com.example.skysearch.data.db

import androidx.room.ColumnInfo

data class RouteInfo (
    @ColumnInfo(name = "departureAirport") val departureAirport: String,
    @ColumnInfo(name = "arrivalAirport") val arrivalAirport: String
)