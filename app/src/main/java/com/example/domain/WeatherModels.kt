package com.example.domain

import com.squareup.moshi.JsonClass

enum class PakistanProvince(val displayName: String, val shortCode: String) {
    ICT("Islamabad Capital Territory", "ICT"),
    PUNJAB("Punjab", "PB"),
    SINDH("Sindh", "SD"),
    KP("Khyber Pakhtunkhwa", "KP"),
    BALOCHISTAN("Balochistan", "BA"),
    GB("Gilgit-Baltistan", "GB"),
    AJK("Azad Jammu & Kashmir", "AJK")
}

@JsonClass(generateAdapter = true)
data class CityLocation(
    val id: String,
    val name: String,
    val province: PakistanProvince,
    val latitude: Double,
    val longitude: Double,
    val elevationM: Int? = null,
    val isCustomSearch: Boolean = false
)

/**
 * Nine genuinely independent NWP / ML forecast models with verified global coverage over Pakistan
 * accessible through Open-Meteo's open API.
 */
data class NwpModelSpec(
    val id: String,
    val apiModelParam: String,
    val fallbackApiParam: String? = null,
    val metaPath: String,
    val displayName: String,
    val shortName: String,
    val agency: String,
    val country: String,
    val resolutionLabel: String,
    val forecastDays: Int,
    val precipWeight: Double,
    val isAiModel: Boolean = false
) {
    companion object {
        val ALL_NINE: List<NwpModelSpec> = listOf(
            NwpModelSpec(
                id = "ecmwf_ifs",
                apiModelParam = "ecmwf_ifs",
                fallbackApiParam = "ecmwf_ifs025",
                metaPath = "ecmwf_ifs",
                displayName = "ECMWF IFS",
                shortName = "IFS",
                agency = "ECMWF",
                country = "Europe",
                resolutionLabel = "~9 km",
                forecastDays = 10,
                precipWeight = 1.35
            ),
            NwpModelSpec(
                id = "ecmwf_aifs",
                apiModelParam = "ecmwf_aifs025_single",
                fallbackApiParam = "ecmwf_aifs025",
                metaPath = "ecmwf_aifs025_single",
                displayName = "ECMWF AIFS",
                shortName = "AIFS",
                agency = "ECMWF AI",
                country = "Europe",
                resolutionLabel = "~28 km",
                forecastDays = 10,
                precipWeight = 1.15,
                isAiModel = true
            ),
            NwpModelSpec(
                id = "gfs_global",
                apiModelParam = "gfs_global",
                fallbackApiParam = "gfs_seamless",
                metaPath = "ncep_gfs013",
                displayName = "NOAA GFS",
                shortName = "GFS",
                agency = "NOAA / NCEP",
                country = "USA",
                resolutionLabel = "~13–25 km",
                forecastDays = 10,
                precipWeight = 1.15
            ),
            NwpModelSpec(
                id = "icon_global",
                apiModelParam = "icon_global",
                fallbackApiParam = "icon_seamless",
                metaPath = "dwd_icon",
                displayName = "DWD ICON",
                shortName = "ICON",
                agency = "DWD",
                country = "Germany",
                resolutionLabel = "~13 km",
                forecastDays = 7,
                precipWeight = 1.25
            ),
            NwpModelSpec(
                id = "gem_global",
                apiModelParam = "gem_global",
                fallbackApiParam = "gem_seamless",
                metaPath = "cmc_gem_gdps",
                displayName = "CMC GEM",
                shortName = "GEM",
                agency = "ECCC",
                country = "Canada",
                resolutionLabel = "~15 km",
                forecastDays = 10,
                precipWeight = 1.05
            ),
            NwpModelSpec(
                id = "ukmo_global",
                apiModelParam = "ukmo_global_deterministic_10km",
                fallbackApiParam = "ukmo_seamless",
                metaPath = "ukmo_global_deterministic_10km",
                displayName = "UKMO Global",
                shortName = "UKMO",
                agency = "UK Met Office",
                country = "UK",
                resolutionLabel = "~10 km",
                forecastDays = 7,
                precipWeight = 1.25
            ),
            NwpModelSpec(
                id = "jma_gsm",
                apiModelParam = "jma_gsm",
                fallbackApiParam = "jma_seamless",
                metaPath = "jma_gsm",
                displayName = "JMA GSM",
                shortName = "JMA",
                agency = "JMA",
                country = "Japan",
                resolutionLabel = "~20–55 km",
                forecastDays = 10,
                precipWeight = 1.00
            ),
            NwpModelSpec(
                id = "meteofrance_arpege",
                apiModelParam = "meteofrance_arpege_world",
                fallbackApiParam = "meteofrance_seamless",
                metaPath = "meteofrance_arpege_world025",
                displayName = "Météo-France ARPEGE",
                shortName = "ARPEGE",
                agency = "Météo-France",
                country = "France",
                resolutionLabel = "~25 km",
                forecastDays = 4,
                precipWeight = 0.95
            ),
            NwpModelSpec(
                id = "cma_grapes",
                apiModelParam = "cma_grapes_global",
                fallbackApiParam = null,
                metaPath = "cma_grapes_global",
                displayName = "CMA GRAPES",
                shortName = "GRAPES",
                agency = "CMA",
                country = "China",
                resolutionLabel = "~15–25 km",
                forecastDays = 10,
                precipWeight = 0.95
            )
        )
    }
}

enum class ModelFetchStatus {
    AVAILABLE,
    UNAVAILABLE,
    ERROR
}

@JsonClass(generateAdapter = true)
data class HourlyPoint(
    val timeIso: String,
    val temperatureC: Double? = null,
    val dewPointC: Double? = null,
    val relativeHumidity: Double? = null,
    val precipitationMm: Double? = null,
    val precipitationProbability: Double? = null,
    val windSpeedKmh: Double? = null,
    val windDirectionDeg: Double? = null,
    val windGustsKmh: Double? = null,
    val cloudCover: Double? = null,
    val pressureMslHpa: Double? = null,
    val capeJKg: Double? = null,
    val weatherCode: Int? = null,
    val isDay: Boolean = true
)

@JsonClass(generateAdapter = true)
data class DailyForecast(
    val dateIso: String,
    val tempMaxC: Double? = null,
    val tempMinC: Double? = null,
    val precipitationSumMm: Double? = null,
    val precipitationProbabilityMax: Double? = null,
    val windSpeedMaxKmh: Double? = null,
    val weatherCode: Int? = null,
    val sunriseIso: String? = null,
    val sunsetIso: String? = null,
    val uvIndexMax: Double? = null
)

@JsonClass(generateAdapter = true)
data class ModelForecastResult(
    val modelId: String,
    val displayName: String,
    val shortName: String,
    val agency: String,
    val resolutionLabel: String,
    val isAiModel: Boolean = false,
    val status: ModelFetchStatus,
    val errorMessage: String? = null,
    val runInitEpochSec: Long? = null,
    val lastUpdatedMillis: Long = System.currentTimeMillis(),
    val currentTempC: Double? = null,
    val currentDewPointC: Double? = null,
    val currentHumidity: Double? = null,
    val currentPrecipMm: Double? = null,
    val currentPrecipProb: Double? = null,
    val currentWindKmh: Double? = null,
    val currentWindDirDeg: Double? = null,
    val currentCloudCover: Double? = null,
    val currentPressureMslHpa: Double? = null,
    val currentCapeJKg: Double? = null,
    val currentWeatherCode: Int? = null,
    val isDay: Boolean = true,
    val next24hPrecipSumMm: Double? = null,
    val hourly: List<HourlyPoint> = emptyList(),
    val daily: List<DailyForecast> = emptyList(),
    val isOutlierTemp: Boolean = false,
    val isOutlierPrecip: Boolean = false,
    val tempDeltaFromMean: Double? = null
)

@JsonClass(generateAdapter = true)
data class ConsensusSummary(
    val totalExpectedModels: Int = 9,
    val availableModelsCount: Int,
    val missingModelNames: List<String>,
    val avgTempC: Double?,
    val minTempC: Double?,
    val maxTempC: Double?,
    val tempSpreadStdDev: Double?,
    val avgDewPointC: Double?,
    val avgHumidity: Double?,
    val avgWindKmh: Double?,
    val avgPressureHpa: Double?,
    val avgCloudCover: Double?,
    val meanPrecip24hMm: Double?,
    val weightedPrecip24hMm: Double?,
    val modelsSupportingRain: Int,
    val modelsWithPrecipData: Int,
    val agreementScorePercent: Int?,
    val agreementLabel: String,
    val outlierModelNames: List<String>,
    val hourlyConsensus: List<HourlyConsensusPoint> = emptyList(),
    val models: List<ModelForecastResult> = emptyList()
)

@JsonClass(generateAdapter = true)
data class HourlyConsensusPoint(
    val timeIso: String,
    val meanTempC: Double?,
    val minTempC: Double?,
    val maxTempC: Double?,
    val meanPrecipMm: Double?,
    val maxPrecipProb: Double?,
    val modelsCount: Int
)

@JsonClass(generateAdapter = true)
data class CityWeatherBundle(
    val city: CityLocation,
    val consensus: ConsensusSummary,
    val primaryHourly: List<HourlyPoint>,
    val primaryDaily: List<DailyForecast>,
    val primaryCurrent: HourlyPoint?,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean = false,
    val providerNote: String = "Open-Meteo Multi-Model NWP"
)

enum class StationStatus {
    LIVE,
    STALE,
    OFFLINE
}

@JsonClass(generateAdapter = true)
data class StationObservation(
    val icao: String,
    val name: String,
    val city: String,
    val province: PakistanProvince,
    val latitude: Double,
    val longitude: Double,
    val elevationM: Int,
    val status: StationStatus,
    val obsTimeMillis: Long?,
    val rawMetar: String?,
    val tempC: Double?,
    val dewPointC: Double?,
    val relativeHumidity: Double?,
    val windSpeedKmh: Double?,
    val windGustKmh: Double?,
    val windDirDeg: Double?,
    val pressureHpa: Double?,
    val visibilityKm: Double?,
    val cloudSummary: String?,
    val cloudCoverCode: String?,
    val wxString: String?,
    val precipMm: Double?,
    val flightCategory: String?
)

enum class SatelliteProduct(
    val id: String,
    val label: String,
    val shortLabel: String,
    val eumetsatLayer: String,
    val description: String,
    val isRainViewerFallback: Boolean = false
) {
    NATURAL_COLOR(
        "natural", "Natural Color RGB", "Natural", "msg_iodc:rgb_natural",
        "True-tone daytime RGB from Meteosat-9 solar channels (0.6, 0.8, 1.6 µm)."
    ),
    IR_108(
        "ir108", "Infrared 10.8 µm", "IR 10.8", "msg_iodc:ir108",
        "24/7 thermal infrared cloud-top temperature imagery (Meteosat-9 IODC)."
    ),
    WATER_VAPOUR(
        "wv062", "Water Vapour 6.2 µm", "WV 6.2", "msg_iodc:wv062",
        "Upper-tropospheric moisture & jet-stream dynamics (Meteosat-9 IODC)."
    ),
    VISIBLE_006(
        "vis006", "Visible 0.6 µm", "VIS 0.6", "msg_iodc:vis006",
        "High-resolution daytime solar reflectance (Meteosat-9 IODC)."
    ),
    AIRMASS_RGB(
        "airmass", "Air Mass RGB", "Air Mass", "msg_iodc:rgb_airmass",
        "Synoptic air-mass boundaries, PV anomalies & cyclogenesis (Meteosat-9 IODC)."
    ),
    CONVECTION_RGB(
        "convection", "Convection RGB", "Convect.", "msg_iodc:rgb_convection",
        "Severe deep-convection & overshooting cloud-top microphysics (Meteosat-9 IODC)."
    )
}

data class SatelliteFrame(
    val timestampMillis: Long,
    val isoUtc: String,
    val imageUrl: String,
    val sourceLabel: String
)

data class SatelliteFeedState(
    val product: SatelliteProduct,
    val frames: List<SatelliteFrame> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val sourceAvailable: Boolean = true,
    val capabilitiesCheckedAtMillis: Long? = null
)

data class RainViewerFrame(
    val timeEpochSec: Long,
    val path: String
)

data class RadarFeedData(
    val host: String,
    val generatedEpochSec: Long,
    val pastRadar: List<RainViewerFrame>,
    val nowcastRadar: List<RainViewerFrame>,
    val infraredSatellite: List<RainViewerFrame>
)

@JsonClass(generateAdapter = true)
data class UpperAirLevelData(
    val pressureHpa: Int,
    val altitudeApproxKm: Double,
    val tempC: Double?,
    val relativeHumidity: Double?,
    val dewPointC: Double?,
    val windSpeedKmh: Double?,
    val windDirectionDeg: Double?,
    val geopotentialHeightM: Double?
)

@JsonClass(generateAdapter = true)
data class UpperAirProfile(
    val modelSource: String,
    val validTimeIso: String,
    val fetchedAtMillis: Long,
    val surfaceTempC: Double?,
    val surfaceDewPointC: Double?,
    val surfacePressureHpa: Double?,
    val pressureMslHpa: Double?,
    val boundaryLayerHeightM: Double?,
    val sbCapeJKg: Double?,
    val cinJKg: Double?,
    val liftedIndex: Double?,
    val freezingLevelM: Double?,
    val kIndexComputed: Double?,
    val totalTotalsComputed: Double?,
    val lclMetersComputed: Double?,
    val shear0To6KmKnots: Double?,
    val shear0To1KmKnots: Double?,
    val pwatMm: Double? = null, // null if unavailable from feed
    val muCapeJKg: Double? = null,
    val mlCapeJKg: Double? = null,
    val lfcMeters: Double? = null,
    val srh0To3Km: Double? = null,
    val vorticity500: Double? = null,
    val omega500PaS: Double? = null,
    val levels: List<UpperAirLevelData> = emptyList()
)
