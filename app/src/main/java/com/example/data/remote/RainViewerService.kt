package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET

@JsonClass(generateAdapter = true)
data class RainViewerMapsResponse(
    val version: String? = null,
    val generated: Long? = null,
    val host: String? = null,
    val radar: RainViewerRadarBlock? = null,
    val satellite: RainViewerSatelliteBlock? = null
)

@JsonClass(generateAdapter = true)
data class RainViewerRadarBlock(
    val past: List<RainViewerFrameDto>? = null,
    val nowcast: List<RainViewerFrameDto>? = null
)

@JsonClass(generateAdapter = true)
data class RainViewerSatelliteBlock(
    val infrared: List<RainViewerFrameDto>? = null
)

@JsonClass(generateAdapter = true)
data class RainViewerFrameDto(
    val time: Long,
    val path: String
)

interface RainViewerService {
    @GET("public/weather-maps.json")
    suspend fun getWeatherMaps(): RainViewerMapsResponse
}
