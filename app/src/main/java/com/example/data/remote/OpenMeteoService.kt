package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenMeteoService {

    @GET("v1/forecast")
    suspend fun getModelForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("models") model: String,
        @Query("hourly") hourly: String = MODEL_HOURLY_VARS,
        @Query("daily") daily: String = DAILY_VARS,
        @Query("current") current: String = CURRENT_VARS,
        @Query("forecast_days") forecastDays: Int = 10,
        @Query("timezone") timezone: String = "Asia/Karachi"
    ): OpenMeteoForecastResponse

    @GET("v1/forecast")
    suspend fun getUpperAirSounding(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("models") model: String = "gfs_seamless",
        @Query("hourly") hourly: String = UPPER_AIR_VARS,
        @Query("forecast_days") forecastDays: Int = 2,
        @Query("timezone") timezone: String = "Asia/Karachi"
    ): OpenMeteoForecastResponse

    @GET("data/{metaPath}/static/meta.json")
    suspend fun getModelMeta(
        @Path("metaPath") metaPath: String
    ): OpenMeteoMetaDto

    companion object {
        const val CURRENT_VARS =
            "temperature_2m,dew_point_2m,relative_humidity_2m,precipitation,cloud_cover,pressure_msl,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m,weather_code,is_day"

        const val MODEL_HOURLY_VARS =
            "temperature_2m,dew_point_2m,relative_humidity_2m,precipitation,precipitation_probability,wind_speed_10m,wind_direction_10m,wind_gusts_10m,cloud_cover,pressure_msl,cape,weather_code,is_day"

        const val DAILY_VARS =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max,wind_speed_10m_max,sunrise,sunset,uv_index_max"

        const val UPPER_AIR_VARS =
            "temperature_2m,dew_point_2m,surface_pressure,pressure_msl,cape,convective_inhibition,lifted_index,freezing_level_height,boundary_layer_height,wind_speed_10m,wind_direction_10m," +
                "temperature_925hPa,relative_humidity_925hPa,wind_speed_925hPa,wind_direction_925hPa,geopotential_height_925hPa," +
                "temperature_850hPa,relative_humidity_850hPa,wind_speed_850hPa,wind_direction_850hPa,geopotential_height_850hPa," +
                "temperature_700hPa,relative_humidity_700hPa,wind_speed_700hPa,wind_direction_700hPa,geopotential_height_700hPa," +
                "temperature_500hPa,relative_humidity_500hPa,wind_speed_500hPa,wind_direction_500hPa,geopotential_height_500hPa," +
                "temperature_300hPa,relative_humidity_300hPa,wind_speed_300hPa,wind_direction_300hPa,geopotential_height_300hPa," +
                "temperature_250hPa,relative_humidity_250hPa,wind_speed_250hPa,wind_direction_250hPa,geopotential_height_250hPa"
    }
}

interface OpenMeteoGeocodingService {
    @GET("v1/search")
    suspend fun searchLocations(
        @Query("name") query: String,
        @Query("count") count: Int = 20,
        @Query("countryCode") countryCode: String = "PK",
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}
