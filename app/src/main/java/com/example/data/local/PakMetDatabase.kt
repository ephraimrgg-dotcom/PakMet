package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WeatherBundleCacheEntity::class,
        StationObservationCacheEntity::class,
        UpperAirCacheEntity::class,
        SavedLocationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PakMetDatabase : RoomDatabase() {
    abstract fun weatherDao(): WeatherDao

    companion object {
        @Volatile
        private var INSTANCE: PakMetDatabase? = null

        fun getInstance(context: Context): PakMetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PakMetDatabase::class.java,
                    "pakmet_weather_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
