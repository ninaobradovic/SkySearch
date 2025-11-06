package com.example.skysearch.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RouteStatisticDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateRouteStatistic(routeStatistic: RouteStatisticEntity)

    @Query("SELECT * FROM route_statistics ORDER BY flightCount DESC")
    fun getAllRouteStatistics(): Flow<List<RouteStatisticEntity>>

    @Query("""
        SELECT * FROM route_statistics 
        WHERE departureAirport = :departureAirport AND arrivalAirport = :arrivalAirport
        LIMIT 1
    """)
    suspend fun getRouteStatistic(departureAirport: String, arrivalAirport: String): RouteStatisticEntity?

    @Query("DELETE FROM route_statistics WHERE lastUpdated < :olderThan")
    suspend fun deleteOldRouteStatistics(olderThan: Long)

    @Query("""
        UPDATE route_statistics 
        SET flightCount = :flightCount,
            averageFlightTimeMinutes = :averageTimeMinutes,
            lastUpdated = :lastUpdated
        WHERE departureAirport = :departureAirport AND arrivalAirport = :arrivalAirport
    """)
    suspend fun updateRouteStatistics(
        departureAirport: String,
        arrivalAirport: String,
        flightCount: Int,
        averageTimeMinutes: Int,
        lastUpdated: Long = System.currentTimeMillis()
    )
}