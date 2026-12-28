package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastResponse(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val elevation: Double? = null,
    val timezone: String? = null,
    val hourly: OpenMeteoHourlyDto? = null,
    val daily: OpenMeteoDailyDto? = null,
    val current: OpenMeteoCurrentDto? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrentDto(
    val time: String? = null,
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
    @Json(name = "dew_point_2m") val dewPoint2m: Double? = null,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Double? = null,
    val precipitation: Double? = null,
    @Json(name = "cloud_cover") val cloudCover: Double? = null,
    @Json(name = "pressure_msl") val pressureMsl: Double? = null,
    @Json(name = "surface_pressure") val surfacePressure: Double? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double? = null,
    @Json(name = "wind_direction_10m") val windDirection10m: Double? = null,
    @Json(name = "wind_gusts_10m") val windGusts10m: Double? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null,
    @Json(name = "is_day") val isDay: Int? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoHourlyDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m") val temperature2m: List<Double?>? = null,
    @Json(name = "dew_point_2m") val dewPoint2m: List<Double?>? = null,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: List<Double?>? = null,
    val precipitation: List<Double?>? = null,
    @Json(name = "precipitation_probability") val precipitationProbability: List<Double?>? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double?>? = null,
    @Json(name = "wind_direction_10m") val windDirection10m: List<Double?>? = null,
    @Json(name = "wind_gusts_10m") val windGusts10m: List<Double?>? = null,
    @Json(name = "cloud_cover") val cloudCover: List<Double?>? = null,
    @Json(name = "pressure_msl") val pressureMsl: List<Double?>? = null,
    @Json(name = "surface_pressure") val surfacePressure: List<Double?>? = null,
    val cape: List<Double?>? = null,
    @Json(name = "convective_inhibition") val convectiveInhibition: List<Double?>? = null,
    @Json(name = "lifted_index") val liftedIndex: List<Double?>? = null,
    @Json(name = "freezing_level_height") val freezingLevelHeight: List<Double?>? = null,
    @Json(name = "boundary_layer_height") val boundaryLayerHeight: List<Double?>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int?>? = null,
    @Json(name = "is_day") val isDay: List<Int?>? = null,

    // Upper-air pressure levels
    @Json(name = "temperature_925hPa") val temperature925: List<Double?>? = null,
    @Json(name = "relative_humidity_925hPa") val rh925: List<Double?>? = null,
    @Json(name = "wind_speed_925hPa") val windSpeed925: List<Double?>? = null,
    @Json(name = "wind_direction_925hPa") val windDir925: List<Double?>? = null,
    @Json(name = "geopotential_height_925hPa") val height925: List<Double?>? = null,

    @Json(name = "temperature_850hPa") val temperature850: List<Double?>? = null,
    @Json(name = "relative_humidity_850hPa") val rh850: List<Double?>? = null,
    @Json(name = "wind_speed_850hPa") val windSpeed850: List<Double?>? = null,
    @Json(name = "wind_direction_850hPa") val windDir850: List<Double?>? = null,
    @Json(name = "geopotential_height_850hPa") val height850: List<Double?>? = null,

    @Json(name = "temperature_700hPa") val temperature700: List<Double?>? = null,
    @Json(name = "relative_humidity_700hPa") val rh700: List<Double?>? = null,
    @Json(name = "wind_speed_700hPa") val windSpeed700: List<Double?>? = null,
    @Json(name = "wind_direction_700hPa") val windDir700: List<Double?>? = null,
    @Json(name = "geopotential_height_700hPa") val height700: List<Double?>? = null,

    @Json(name = "temperature_500hPa") val temperature500: List<Double?>? = null,
    @Json(name = "relative_humidity_500hPa") val rh500: List<Double?>? = null,
    @Json(name = "wind_speed_500hPa") val windSpeed500: List<Double?>? = null,
    @Json(name = "wind_direction_500hPa") val windDir500: List<Double?>? = null,
    @Json(name = "geopotential_height_500hPa") val height500: List<Double?>? = null,

    @Json(name = "temperature_300hPa") val temperature300: List<Double?>? = null,
    @Json(name = "relative_humidity_300hPa") val rh300: List<Double?>? = null,
    @Json(name = "wind_speed_300hPa") val windSpeed300: List<Double?>? = null,
    @Json(name = "wind_direction_300hPa") val windDir300: List<Double?>? = null,
    @Json(name = "geopotential_height_300hPa") val height300: List<Double?>? = null,

    @Json(name = "temperature_250hPa") val temperature250: List<Double?>? = null,
    @Json(name = "relative_humidity_250hPa") val rh250: List<Double?>? = null,
    @Json(name = "wind_speed_250hPa") val windSpeed250: List<Double?>? = null,
    @Json(name = "wind_direction_250hPa") val windDir250: List<Double?>? = null,
    @Json(name = "geopotential_height_250hPa") val height250: List<Double?>? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoDailyDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double?>? = null,
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double?>? = null,
    @Json(name = "precipitation_sum") val precipitationSum: List<Double?>? = null,
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Double?>? = null,
    @Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double?>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int?>? = null,
    val sunrise: List<String?>? = null,
    val sunset: List<String?>? = null,
    @Json(name = "uv_index_max") val uvIndexMax: List<Double?>? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoMetaDto(
    @Json(name = "last_run_initialisation_time") val lastRunInitTime: Long? = null,
    @Json(name = "last_run_availability_time") val lastRunAvailabilityTime: Long? = null,
    @Json(name = "temporal_resolution_seconds") val temporalResolutionSeconds: Int? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResultDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    val id: Long? = null,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val elevation: Double? = null,
    @Json(name = "country_code") val countryCode: String? = null,
    val admin1: String? = null
)
