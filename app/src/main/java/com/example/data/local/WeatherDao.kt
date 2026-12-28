package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    @Query("SELECT * FROM weather_bundle_cache WHERE cityId = :cityId LIMIT 1")
    suspend fun getWeatherBundle(cityId: String): WeatherBundleCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeatherBundle(entity: WeatherBundleCacheEntity)

    @Query("SELECT * FROM station_observations_cache ORDER BY icao ASC")
    fun observeAllStations(): Flow<List<StationObservationCacheEntity>>

    @Query("SELECT * FROM station_observations_cache ORDER BY icao ASC")
    suspend fun getAllStationsSnapshot(): List<StationObservationCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStations(entities: List<StationObservationCacheEntity>)

    @Query("SELECT * FROM upper_air_cache WHERE cityId = :cityId LIMIT 1")
    suspend fun getUpperAir(cityId: String): UpperAirCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUpperAir(entity: UpperAirCacheEntity)

    @Query("SELECT * FROM saved_locations ORDER BY addedAtMillis DESC")
    fun observeSavedLocations(): Flow<List<SavedLocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLocation(entity: SavedLocationEntity)

    @Query("DELETE FROM saved_locations WHERE cityId = :cityId")
    suspend fun deleteSavedLocation(cityId: String)
}
