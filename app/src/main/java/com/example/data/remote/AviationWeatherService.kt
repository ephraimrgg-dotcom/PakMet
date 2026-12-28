package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class MetarCloudDto(
    val cover: String? = null,
    val base: Int? = null
)

@JsonClass(generateAdapter = true)
data class MetarDto(
    @Json(name = "icaoId") val icaoId: String? = null,
    @Json(name = "obsTime") val obsTime: Long? = null,
    @Json(name = "reportTime") val reportTime: String? = null,
    val temp: Double? = null,
    val dewp: Double? = null,
    val wdir: Any? = null, // can be Int or "VRB"
    val wspd: Double? = null,
    val wgst: Double? = null,
    val visib: Any? = null, // can be Double or "10+"
    val altim: Double? = null,
    val slp: Double? = null,
    val wxString: String? = null,
    val precip: Double? = null,
    val clouds: List<MetarCloudDto>? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val elev: Int? = null,
    val name: String? = null,
    val rawOb: String? = null,
    val fltCat: String? = null
)

interface AviationWeatherService {
    @GET("api/data/metar")
    suspend fun getMetars(
        @Query("ids") ids: String,
        @Query("format") format: String = "json",
        @Query("hours") hours: Int = 6
    ): List<MetarDto>
}
