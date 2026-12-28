package com.example.data.repository

import com.example.core.PakistanLocations
import com.example.core.PakistanStations
import com.example.core.TimeUtils
import com.example.core.UnitsAndMath
import com.example.data.local.SavedLocationEntity
import com.example.data.local.StationObservationCacheEntity
import com.example.data.local.UpperAirCacheEntity
import com.example.data.local.WeatherBundleCacheEntity
import com.example.data.local.WeatherDao
import com.example.data.remote.AviationWeatherService
import com.example.data.remote.EumetsatWmsClient
import com.example.data.remote.NetworkModule
import com.example.data.remote.OpenMeteoForecastResponse
import com.example.data.remote.OpenMeteoGeocodingService
import com.example.data.remote.OpenMeteoService
import com.example.data.remote.RainViewerService
import com.example.domain.CityLocation
import com.example.domain.CityWeatherBundle
import com.example.domain.DailyForecast
import com.example.domain.HourlyPoint
import com.example.domain.ModelFetchStatus
import com.example.domain.ModelForecastResult
import com.example.domain.NineModelConsensusEngine
import com.example.domain.NwpModelSpec
import com.example.domain.PakistanProvince
import com.example.domain.RadarFeedData
import com.example.domain.RainViewerFrame
import com.example.domain.SatelliteFeedState
import com.example.domain.SatelliteProduct
import com.example.domain.StationObservation
import com.example.domain.StationStatus
import com.example.domain.UpperAirLevelData
import com.example.domain.UpperAirProfile
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class WeatherRepository(
    private val dao: WeatherDao,
    private val openMeteo: OpenMeteoService = NetworkModule.openMeteoService,
    private val geocoding: OpenMeteoGeocodingService = NetworkModule.geocodingService,
    private val aviationWeather: AviationWeatherService = NetworkModule.aviationWeatherService,
    private val rainViewer: RainViewerService = NetworkModule.rainViewerService,
    private val eumetsatWms: EumetsatWmsClient = NetworkModule.eumetsatWmsClient,
    private val moshi: Moshi = NetworkModule.moshi
) {

    private val bundleAdapter = moshi.adapter(CityWeatherBundle::class.java)
    private val stationAdapter = moshi.adapter(StationObservation::class.java)
    private val upperAirAdapter = moshi.adapter(UpperAirProfile::class.java)

    val savedLocations: Flow<List<CityLocation>> = dao.observeSavedLocations().map { entities ->
        entities.map { entity ->
            CityLocation(
                id = entity.cityId,
                name = entity.name,
                province = PakistanProvince.entries.find { it.displayName == entity.provinceName }
                    ?: PakistanProvince.PUNJAB,
                latitude = entity.latitude,
                longitude = entity.longitude,
                elevationM = entity.elevationM,
                isCustomSearch = PakistanLocations.findById(entity.cityId) == null
            )
        }
    }

    suspend fun toggleSavedLocation(city: CityLocation, currentlySaved: Boolean) {
        if (currentlySaved) {
            dao.deleteSavedLocation(city.id)
        } else {
            dao.saveLocation(
                SavedLocationEntity(
                    cityId = city.id,
                    name = city.name,
                    provinceName = city.province.displayName,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    elevationM = city.elevationM
                )
            )
        }
    }

    suspend fun getCachedCityBundle(cityId: String): CityWeatherBundle? = withContext(Dispatchers.IO) {
        try {
            val cached = dao.getWeatherBundle(cityId) ?: return@withContext null
            bundleAdapter.fromJson(cached.payloadJson)?.copy(isFromCache = true)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetches all 9 independent global NWP models in parallel for the given city.
     * Each model request is strictly isolated so a single model failure never breaks consensus.
     */
    suspend fun fetchCityWeather9Models(city: CityLocation): Result<CityWeatherBundle> =
        withContext(Dispatchers.IO) {
            try {
                val modelResults = coroutineScope {
                    NwpModelSpec.ALL_NINE.map { spec ->
                        async { fetchSingleModel(city, spec) }
                    }.awaitAll()
                }

                val consensus = NineModelConsensusEngine.compute(
                    specs = NwpModelSpec.ALL_NINE,
                    results = modelResults
                )

                val available = consensus.models.filter { it.status == ModelFetchStatus.AVAILABLE }
                if (available.isEmpty()) {
                    val cached = getCachedCityBundle(city.id)
                    return@withContext if (cached != null) {
                        Result.success(cached)
                    } else {
                        Result.failure(IllegalStateException("All 9 NWP model endpoints failed to respond."))
                    }
                }

                // Prefer ECMWF IFS -> GFS -> ICON -> first available for baseline hourly/daily series
                val preferredOrder = listOf("ecmwf_ifs", "gfs_global", "icon_global", "ukmo_global", "gem_global")
                val primaryModel = preferredOrder
                    .firstNotNullOfOrNull { id -> available.find { it.modelId == id && it.daily.isNotEmpty() } }
                    ?: available.first()

                val currentIsoHour = TimeUtils.currentPktHourIso()
                val primaryCurrent = primaryModel.hourly.find { it.timeIso == currentIsoHour }
                    ?: primaryModel.hourly.firstOrNull()
                    ?: HourlyPoint(
                        timeIso = currentIsoHour,
                        temperatureC = primaryModel.currentTempC,
                        dewPointC = primaryModel.currentDewPointC,
                        relativeHumidity = primaryModel.currentHumidity,
                        precipitationMm = primaryModel.currentPrecipMm,
                        precipitationProbability = primaryModel.currentPrecipProb,
                        windSpeedKmh = primaryModel.currentWindKmh,
                        windDirectionDeg = primaryModel.currentWindDirDeg,
                        cloudCover = primaryModel.currentCloudCover,
                        pressureMslHpa = primaryModel.currentPressureMslHpa,
                        capeJKg = primaryModel.currentCapeJKg,
                        weatherCode = primaryModel.currentWeatherCode,
                        isDay = primaryModel.isDay
                    )

                // Merge daily forecast preferring longest horizon (10-day)
                val bestDaily = available.maxByOrNull { it.daily.size }?.daily ?: emptyList()

                val now = System.currentTimeMillis()
                val bundle = CityWeatherBundle(
                    city = city,
                    consensus = consensus,
                    primaryHourly = primaryModel.hourly,
                    primaryDaily = bestDaily,
                    primaryCurrent = primaryCurrent,
                    fetchedAtMillis = now,
                    isFromCache = false,
                    providerNote = "${consensus.availableModelsCount}/9 NWP Models • Primary: ${primaryModel.displayName}"
                )

                try {
                    dao.upsertWeatherBundle(
                        WeatherBundleCacheEntity(
                            cityId = city.id,
                            payloadJson = bundleAdapter.toJson(bundle),
                            fetchedAtMillis = now
                        )
                    )
                } catch (_: Exception) {
                    // cache failure must not drop live result
                }

                Result.success(bundle)
            } catch (e: Exception) {
                val cached = getCachedCityBundle(city.id)
                if (cached != null) Result.success(cached) else Result.failure(e)
            }
        }

    private suspend fun fetchSingleModel(city: CityLocation, spec: NwpModelSpec): ModelForecastResult {
        val metaDeferred = coroutineScope {
            async {
                try {
                    openMeteo.getModelMeta(spec.metaPath).lastRunInitTime
                } catch (_: Exception) {
                    null
                }
            }
        }

        val candidates = listOfNotNull(spec.apiModelParam, spec.fallbackApiParam)
        var lastError: String? = null

        for (param in candidates) {
            try {
                val response = openMeteo.getModelForecast(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    model = param,
                    forecastDays = spec.forecastDays
                )
                val parsed = mapToModelResult(spec, response, metaDeferred.await())
                if (parsed.status == ModelFetchStatus.AVAILABLE) {
                    return parsed
                } else {
                    lastError = parsed.errorMessage
                }
            } catch (e: Exception) {
                lastError = e.message ?: "Request failed"
            }
        }

        return ModelForecastResult(
            modelId = spec.id,
            displayName = spec.displayName,
            shortName = spec.shortName,
            agency = spec.agency,
            resolutionLabel = spec.resolutionLabel,
            isAiModel = spec.isAiModel,
            status = ModelFetchStatus.UNAVAILABLE,
            errorMessage = lastError ?: "Model feed unavailable",
            runInitEpochSec = metaDeferred.await()
        )
    }

    private fun mapToModelResult(
        spec: NwpModelSpec,
        response: OpenMeteoForecastResponse,
        runInitSec: Long?
    ): ModelForecastResult {
        val hourlyDto = response.hourly
        val times = hourlyDto?.time.orEmpty()
        val hourlyPoints = times.indices.map { i ->
            val t = hourlyDto?.temperature2m?.getOrNull(i)
            val td = hourlyDto?.dewPoint2m?.getOrNull(i)
            val rh = hourlyDto?.relativeHumidity2m?.getOrNull(i)
            HourlyPoint(
                timeIso = times[i],
                temperatureC = t,
                dewPointC = td ?: UnitsAndMath.computeDewPoint(t, rh),
                relativeHumidity = rh ?: UnitsAndMath.computeRelativeHumidity(t, td),
                precipitationMm = hourlyDto?.precipitation?.getOrNull(i),
                precipitationProbability = hourlyDto?.precipitationProbability?.getOrNull(i),
                windSpeedKmh = hourlyDto?.windSpeed10m?.getOrNull(i),
                windDirectionDeg = hourlyDto?.windDirection10m?.getOrNull(i),
                windGustsKmh = hourlyDto?.windGusts10m?.getOrNull(i),
                cloudCover = hourlyDto?.cloudCover?.getOrNull(i),
                pressureMslHpa = hourlyDto?.pressureMsl?.getOrNull(i),
                capeJKg = hourlyDto?.cape?.getOrNull(i),
                weatherCode = hourlyDto?.weatherCode?.getOrNull(i),
                isDay = (hourlyDto?.isDay?.getOrNull(i) ?: 1) == 1
            )
        }

        val currentIso = TimeUtils.currentPktHourIso()
        val currentIdx = hourlyPoints.indexOfFirst { it.timeIso >= currentIso }.takeIf { it >= 0 } ?: 0
        val currentHour = hourlyPoints.getOrNull(currentIdx)
        val curr = response.current

        val curTemp = curr?.temperature2m ?: currentHour?.temperatureC
        val hasRealData = curTemp != null || hourlyPoints.any { it.temperatureC != null }
        if (!hasRealData) {
            return ModelForecastResult(
                modelId = spec.id,
                displayName = spec.displayName,
                shortName = spec.shortName,
                agency = spec.agency,
                resolutionLabel = spec.resolutionLabel,
                isAiModel = spec.isAiModel,
                status = ModelFetchStatus.UNAVAILABLE,
                errorMessage = "Empty temperature series returned",
                runInitEpochSec = runInitSec
            )
        }

        // Next 24 hours precipitation sum (only if at least one non-null value exists!)
        val next24hPrecipValues = hourlyPoints
            .drop(currentIdx)
            .take(24)
            .mapNotNull { it.precipitationMm }
        val next24hSum = if (next24hPrecipValues.isNotEmpty()) next24hPrecipValues.sum() else null

        val dailyDto = response.daily
        val dailyList = dailyDto?.time.orEmpty().indices.map { i ->
            DailyForecast(
                dateIso = dailyDto!!.time[i],
                tempMaxC = dailyDto.temperature2mMax?.getOrNull(i),
                tempMinC = dailyDto.temperature2mMin?.getOrNull(i),
                precipitationSumMm = dailyDto.precipitationSum?.getOrNull(i),
                precipitationProbabilityMax = dailyDto.precipitationProbabilityMax?.getOrNull(i),
                windSpeedMaxKmh = dailyDto.windSpeed10mMax?.getOrNull(i),
                weatherCode = dailyDto.weatherCode?.getOrNull(i),
                sunriseIso = dailyDto.sunrise?.getOrNull(i),
                sunsetIso = dailyDto.sunset?.getOrNull(i),
                uvIndexMax = dailyDto.uvIndexMax?.getOrNull(i)
            )
        }

        val curRh = curr?.relativeHumidity2m ?: currentHour?.relativeHumidity
        val curDew = curr?.dewPoint2m ?: currentHour?.dewPointC ?: UnitsAndMath.computeDewPoint(curTemp, curRh)

        return ModelForecastResult(
            modelId = spec.id,
            displayName = spec.displayName,
            shortName = spec.shortName,
            agency = spec.agency,
            resolutionLabel = spec.resolutionLabel,
            isAiModel = spec.isAiModel,
            status = ModelFetchStatus.AVAILABLE,
            runInitEpochSec = runInitSec,
            lastUpdatedMillis = System.currentTimeMillis(),
            currentTempC = curTemp,
            currentDewPointC = curDew,
            currentHumidity = curRh ?: UnitsAndMath.computeRelativeHumidity(curTemp, curDew),
            currentPrecipMm = curr?.precipitation ?: currentHour?.precipitationMm,
            currentPrecipProb = currentHour?.precipitationProbability,
            currentWindKmh = curr?.windSpeed10m ?: currentHour?.windSpeedKmh,
            currentWindDirDeg = curr?.windDirection10m ?: currentHour?.windDirectionDeg,
            currentCloudCover = curr?.cloudCover ?: currentHour?.cloudCover,
            currentPressureMslHpa = curr?.pressureMsl ?: currentHour?.pressureMslHpa,
            currentCapeJKg = currentHour?.capeJKg,
            currentWeatherCode = curr?.weatherCode ?: currentHour?.weatherCode,
            isDay = (curr?.isDay ?: if (currentHour?.isDay != false) 1 else 0) == 1,
            next24hPrecipSumMm = next24hSum,
            hourly = hourlyPoints.drop(currentIdx).take(72),
            daily = dailyList
        )
    }

    /**
     * Fetches real METAR weather station observations across Pakistan via AviationWeather.gov.
     * Stations without reports in the last 6 hours are honestly flagged OFFLINE;
     * reports older than 90 minutes are flagged STALE.
     */
    suspend fun fetchLiveStations(): Result<List<StationObservation>> = withContext(Dispatchers.IO) {
        try {
            val metars = aviationWeather.getMetars(
                ids = PakistanStations.ICAO_QUERY_STRING,
                hours = 6
            )
            // Keep latest report per ICAO
            val latestByIcao = metars
                .filter { !it.icaoId.isNullOrBlank() }
                .groupBy { it.icaoId!!.uppercase() }
                .mapValues { (_, list) -> list.maxByOrNull { it.obsTime ?: 0L }!! }

            val now = System.currentTimeMillis()
            val observations = PakistanStations.ALL.map { meta ->
                val dto = latestByIcao[meta.icao]
                if (dto == null) {
                    StationObservation(
                        icao = meta.icao,
                        name = meta.name,
                        city = meta.city,
                        province = meta.province,
                        latitude = meta.latitude,
                        longitude = meta.longitude,
                        elevationM = meta.elevationM,
                        status = StationStatus.OFFLINE,
                        obsTimeMillis = null,
                        rawMetar = null,
                        tempC = null,
                        dewPointC = null,
                        relativeHumidity = null,
                        windSpeedKmh = null,
                        windGustKmh = null,
                        windDirDeg = null,
                        pressureHpa = null,
                        visibilityKm = null,
                        cloudSummary = null,
                        cloudCoverCode = null,
                        wxString = null,
                        precipMm = null,
                        flightCategory = null
                    )
                } else {
                    val obsMillis = dto.obsTime?.let { it * 1000L }
                    val ageMinutes = if (obsMillis != null) (now - obsMillis) / 60_000L else Long.MAX_VALUE
                    val status = when {
                        obsMillis == null -> StationStatus.OFFLINE
                        ageMinutes > 90L -> StationStatus.STALE
                        else -> StationStatus.LIVE
                    }
                    val wdirNum = when (val w = dto.wdir) {
                        is Number -> w.toDouble()
                        is String -> w.toDoubleOrNull()
                        else -> null
                    }
                    val visKm = when (val v = dto.visib) {
                        is Number -> UnitsAndMath.statuteMilesToKm(v.toDouble())
                        is String -> {
                            val clean = v.replace("+", "").trim().toDoubleOrNull()
                            clean?.let { UnitsAndMath.statuteMilesToKm(it) }
                        }
                        else -> null
                    }
                    val cloudsText = dto.clouds.orEmpty()
                        .mapNotNull { c ->
                            val cov = c.cover ?: return@mapNotNull null
                            if (c.base != null) "$cov ${c.base}ft" else cov
                        }
                        .joinToString(" · ")
                        .takeIf { it.isNotBlank() }
                    val highestCloud = dto.clouds.orEmpty().lastOrNull()?.cover

                    StationObservation(
                        icao = meta.icao,
                        name = meta.name,
                        city = meta.city,
                        province = meta.province,
                        latitude = dto.lat ?: meta.latitude,
                        longitude = dto.lon ?: meta.longitude,
                        elevationM = dto.elev ?: meta.elevationM,
                        status = status,
                        obsTimeMillis = obsMillis,
                        rawMetar = dto.rawOb,
                        tempC = dto.temp,
                        dewPointC = dto.dewp,
                        relativeHumidity = UnitsAndMath.computeRelativeHumidity(dto.temp, dto.dewp),
                        windSpeedKmh = dto.wspd?.let { UnitsAndMath.knotsToKmh(it) },
                        windGustKmh = dto.wgst?.let { UnitsAndMath.knotsToKmh(it) },
                        windDirDeg = wdirNum,
                        pressureHpa = dto.slp ?: dto.altim,
                        visibilityKm = visKm,
                        cloudSummary = cloudsText,
                        cloudCoverCode = highestCloud,
                        wxString = dto.wxString,
                        precipMm = dto.precip,
                        flightCategory = dto.fltCat
                    )
                }
            }

            try {
                dao.upsertStations(
                    observations.map {
                        StationObservationCacheEntity(
                            icao = it.icao,
                            payloadJson = stationAdapter.toJson(it),
                            fetchedAtMillis = now
                        )
                    }
                )
            } catch (_: Exception) {
                // ignore cache failure
            }

            Result.success(observations)
        } catch (e: Exception) {
            val cached = dao.getAllStationsSnapshot()
                .mapNotNull {
                    try { stationAdapter.fromJson(it.payloadJson) } catch (_: Exception) { null }
                }
            if (cached.isNotEmpty()) {
                Result.success(cached)
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Fetches real upper-air pressure level sounding & instability indices from Open-Meteo GFS/ECMWF.
     * Derived indices (K-Index, Total Totals, LCL, Bulk Shear) are computed from real sounding values.
     */
    suspend fun fetchUpperAirProfile(city: CityLocation): Result<UpperAirProfile> =
        withContext(Dispatchers.IO) {
            try {
                val response = openMeteo.getUpperAirSounding(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    model = "gfs_seamless"
                )
                val h = response.hourly ?: return@withContext Result.failure(
                    IllegalStateException("Upper-air sounding unavailable")
                )
                val currentIso = TimeUtils.currentPktHourIso()
                val idx = h.time.indexOfFirst { it >= currentIso }.takeIf { it >= 0 } ?: 0
                val validTime = h.time.getOrNull(idx) ?: currentIso

                fun makeLevel(
                    p: Int,
                    approxKm: Double,
                    tList: List<Double?>?,
                    rhList: List<Double?>?,
                    wsList: List<Double?>?,
                    wdList: List<Double?>?,
                    ghList: List<Double?>?
                ): UpperAirLevelData {
                    val t = tList?.getOrNull(idx)
                    val rh = rhList?.getOrNull(idx)
                    return UpperAirLevelData(
                        pressureHpa = p,
                        altitudeApproxKm = approxKm,
                        tempC = t,
                        relativeHumidity = rh,
                        dewPointC = UnitsAndMath.computeDewPoint(t, rh),
                        windSpeedKmh = wsList?.getOrNull(idx),
                        windDirectionDeg = wdList?.getOrNull(idx),
                        geopotentialHeightM = ghList?.getOrNull(idx)
                    )
                }

                val l925 = makeLevel(925, 0.8, h.temperature925, h.rh925, h.windSpeed925, h.windDir925, h.height925)
                val l850 = makeLevel(850, 1.5, h.temperature850, h.rh850, h.windSpeed850, h.windDir850, h.height850)
                val l700 = makeLevel(700, 3.0, h.temperature700, h.rh700, h.windSpeed700, h.windDir700, h.height700)
                val l500 = makeLevel(500, 5.5, h.temperature500, h.rh500, h.windSpeed500, h.windDir500, h.height500)
                val l300 = makeLevel(300, 9.2, h.temperature300, h.rh300, h.windSpeed300, h.windDir300, h.height300)
                val l250 = makeLevel(250, 10.4, h.temperature250, h.rh250, h.windSpeed250, h.windDir250, h.height250)

                val sfcT = h.temperature2m?.getOrNull(idx)
                val sfcTd = h.dewPoint2m?.getOrNull(idx)
                val sfcWs = h.windSpeed10m?.getOrNull(idx)
                val sfcWd = h.windDirection10m?.getOrNull(idx)

                val shear06Kmh = UnitsAndMath.computeBulkShear(sfcWs, sfcWd, l500.windSpeedKmh, l500.windDirectionDeg)
                val shear01Kmh = UnitsAndMath.computeBulkShear(sfcWs, sfcWd, l925.windSpeedKmh, l925.windDirectionDeg)

                val profile = UpperAirProfile(
                    modelSource = "NOAA GFS Upper-Air (Open-Meteo)",
                    validTimeIso = validTime,
                    fetchedAtMillis = System.currentTimeMillis(),
                    surfaceTempC = sfcT,
                    surfaceDewPointC = sfcTd,
                    surfacePressureHpa = h.surfacePressure?.getOrNull(idx),
                    pressureMslHpa = h.pressureMsl?.getOrNull(idx),
                    boundaryLayerHeightM = h.boundaryLayerHeight?.getOrNull(idx),
                    sbCapeJKg = h.cape?.getOrNull(idx),
                    cinJKg = h.convectiveInhibition?.getOrNull(idx),
                    liftedIndex = h.liftedIndex?.getOrNull(idx),
                    freezingLevelM = h.freezingLevelHeight?.getOrNull(idx),
                    kIndexComputed = UnitsAndMath.computeKIndex(
                        l850.tempC, l850.dewPointC, l700.tempC, l700.dewPointC, l500.tempC
                    ),
                    totalTotalsComputed = UnitsAndMath.computeTotalTotals(
                        l850.tempC, l850.dewPointC, l500.tempC
                    ),
                    lclMetersComputed = UnitsAndMath.computeLclMeters(sfcT, sfcTd),
                    shear0To6KmKnots = shear06Kmh?.let { UnitsAndMath.kmhToKnots(it) },
                    shear0To1KmKnots = shear01Kmh?.let { UnitsAndMath.kmhToKnots(it) },
                    levels = listOf(l925, l850, l700, l500, l300, l250)
                )

                try {
                    dao.upsertUpperAir(
                        UpperAirCacheEntity(
                            cityId = city.id,
                            payloadJson = upperAirAdapter.toJson(profile),
                            fetchedAtMillis = profile.fetchedAtMillis
                        )
                    )
                } catch (_: Exception) {
                    // ignore cache write issue
                }

                Result.success(profile)
            } catch (e: Exception) {
                val cached = dao.getUpperAir(city.id)?.let {
                    try { upperAirAdapter.fromJson(it.payloadJson) } catch (_: Exception) { null }
                }
                if (cached != null) Result.success(cached) else Result.failure(e)
            }
        }

    suspend fun fetchRainViewerFeed(): Result<RadarFeedData> = withContext(Dispatchers.IO) {
        try {
            val dto = rainViewer.getWeatherMaps()
            val host = dto.host ?: return@withContext Result.failure(
                IllegalStateException("Missing RainViewer tile host")
            )
            Result.success(
                RadarFeedData(
                    host = host,
                    generatedEpochSec = dto.generated ?: 0L,
                    pastRadar = dto.radar?.past.orEmpty().map { RainViewerFrame(it.time, it.path) },
                    nowcastRadar = dto.radar?.nowcast.orEmpty().map { RainViewerFrame(it.time, it.path) },
                    infraredSatellite = dto.satellite?.infrared.orEmpty().map { RainViewerFrame(it.time, it.path) }
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchMeteosatProduct(
        product: SatelliteProduct,
        wideView: Boolean = true,
        forceRefresh: Boolean = false
    ): SatelliteFeedState {
        return eumetsatWms.getProductFrames(
            product = product,
            minLon = if (wideView) EumetsatWmsClient.REGION_MIN_LON else EumetsatWmsClient.PAK_MIN_LON,
            minLat = if (wideView) EumetsatWmsClient.REGION_MIN_LAT else EumetsatWmsClient.PAK_MIN_LAT,
            maxLon = if (wideView) EumetsatWmsClient.REGION_MAX_LON else EumetsatWmsClient.PAK_MAX_LON,
            maxLat = if (wideView) EumetsatWmsClient.REGION_MAX_LAT else EumetsatWmsClient.PAK_MAX_LAT,
            width = 1024,
            height = 768,
            forceRefresh = forceRefresh
        )
    }

    fun getEumetsatOverlayUrl(layer: String = "msg_iodc:ir108"): String {
        return eumetsatWms.buildGetMapUrl(
            layer = layer,
            isoTimeUtc = null,
            minLon = EumetsatWmsClient.REGION_MIN_LON,
            minLat = EumetsatWmsClient.REGION_MIN_LAT,
            maxLon = EumetsatWmsClient.REGION_MAX_LON,
            maxLat = EumetsatWmsClient.REGION_MAX_LAT,
            width = 960,
            height = 720,
            transparent = true
        )
    }

    /**
     * Searches curated Pakistan locations immediately + augments with Open-Meteo Geocoding for any town.
     */
    suspend fun searchPakistanCities(query: String): List<CityLocation> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext PakistanLocations.ALL

        val localMatches = PakistanLocations.ALL.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.province.displayName.contains(trimmed, ignoreCase = true)
        }

        if (trimmed.length < 3) return@withContext localMatches

        val remoteMatches = try {
            geocoding.searchLocations(query = trimmed, countryCode = "PK").results.orEmpty()
                .map { dto ->
                    val prov = mapAdmin1ToProvince(dto.admin1)
                    CityLocation(
                        id = "geo_${dto.id ?: "${dto.latitude}_${dto.longitude}"}",
                        name = dto.name,
                        province = prov,
                        latitude = dto.latitude,
                        longitude = dto.longitude,
                        elevationM = dto.elevation?.toInt(),
                        isCustomSearch = true
                    )
                }
        } catch (_: Exception) {
            emptyList()
        }

        (localMatches + remoteMatches)
            .distinctBy { "${it.name.lowercase()}_${it.province.shortCode}" }
    }

    private fun mapAdmin1ToProvince(admin1: String?): PakistanProvince {
        val a = admin1.orEmpty().lowercase()
        return when {
            a.contains("islamabad") -> PakistanProvince.ICT
            a.contains("punjab") -> PakistanProvince.PUNJAB
            a.contains("sindh") -> PakistanProvince.SINDH
            a.contains("khyber") || a.contains("pakhtunkhwa") || a.contains("fata") -> PakistanProvince.KP
            a.contains("baloch") -> PakistanProvince.BALOCHISTAN
            a.contains("gilgit") || a.contains("baltistan") -> PakistanProvince.GB
            a.contains("azad") || a.contains("kashmir") -> PakistanProvince.AJK
            else -> PakistanProvince.PUNJAB
        }
    }
}
