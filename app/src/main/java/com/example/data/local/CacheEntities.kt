package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_bundle_cache")
data class WeatherBundleCacheEntity(
    @PrimaryKey val cityId: String,
    val payloadJson: String,
    val fetchedAtMillis: Long
)

@Entity(tableName = "station_observations_cache")
data class StationObservationCacheEntity(
    @PrimaryKey val icao: String,
    val payloadJson: String,
    val fetchedAtMillis: Long
)

@Entity(tableName = "upper_air_cache")
data class UpperAirCacheEntity(
    @PrimaryKey val cityId: String,
    val payloadJson: String,
    val fetchedAtMillis: Long
)

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
    @PrimaryKey val cityId: String,
    val name: String,
    val provinceName: String,
    val latitude: Double,
    val longitude: Double,
    val elevationM: Int?,
    val addedAtMillis: Long = System.currentTimeMillis()
)
