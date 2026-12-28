package com.example.domain

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure, deterministic 9-Model NWP Consensus Engine.
 *
 * Strict integrity rules:
 * - Never treats null / missing model values as zero.
 * - Never fabricates values for unavailable models.
 * - Clearly reports exact available model count out of 9 and explicit missing model names.
 * - Detects outlier temperature & precipitation forecasts using robust spread metrics.
 */
object NineModelConsensusEngine {

    private const val RAIN_THRESHOLD_MM = 0.2
    private const val TEMP_OUTLIER_MIN_DELTA_C = 2.5
    private const val TEMP_OUTLIER_SIGMA = 1.65

    fun compute(
        specs: List<NwpModelSpec> = NwpModelSpec.ALL_NINE,
        results: List<ModelForecastResult>
    ): ConsensusSummary {
        val resultById = results.associateBy { it.modelId }
        val orderedResults = specs.mapNotNull { resultById[it.id] }
        val weightById = specs.associate { it.id to it.precipWeight }

        val available = orderedResults.filter { it.status == ModelFetchStatus.AVAILABLE }
        val missingNames = specs.filter { spec ->
            resultById[spec.id]?.status != ModelFetchStatus.AVAILABLE
        }.map { it.displayName }

        // Temperature stats (ignoring nulls strictly)
        val temps = available.mapNotNull { it.currentTempC }
        val avgTemp = if (temps.isNotEmpty()) temps.average() else null
        val minTemp = temps.minOrNull()
        val maxTemp = temps.maxOrNull()
        val tempStdDev = if (temps.size >= 2 && avgTemp != null) {
            sqrt(temps.sumOf { (it - avgTemp) * (it - avgTemp) } / temps.size)
        } else null

        // Other meteorological averages (null-safe)
        val avgDew = available.mapNotNull { it.currentDewPointC }.takeIf { it.isNotEmpty() }?.average()
        val avgRh = available.mapNotNull { it.currentHumidity }.takeIf { it.isNotEmpty() }?.average()
        val avgWind = available.mapNotNull { it.currentWindKmh }.takeIf { it.isNotEmpty() }?.average()
        val avgPress = available.mapNotNull { it.currentPressureMslHpa }.takeIf { it.isNotEmpty() }?.average()
        val avgCloud = available.mapNotNull { it.currentCloudCover }.takeIf { it.isNotEmpty() }?.average()

        // Precipitation consensus (24h cumulative) — only across models reporting non-null precip
        val precipPairs = available.mapNotNull { model ->
            val p = model.next24hPrecipSumMm ?: return@mapNotNull null
            val w = weightById[model.modelId] ?: 1.0
            Triple(model.displayName, p, w)
        }
        val meanPrecip = if (precipPairs.isNotEmpty()) precipPairs.map { it.second }.average() else null
        val totalWeight = precipPairs.sumOf { it.third }
        val weightedPrecip = if (precipPairs.isNotEmpty() && totalWeight > 0.0) {
            precipPairs.sumOf { it.second * it.third } / totalWeight
        } else null
        val modelsSupportingRain = precipPairs.count { it.second >= RAIN_THRESHOLD_MM }

        // Outlier detection on current temperature
        val outlierTempIds = mutableSetOf<String>()
        val outlierPrecipIds = mutableSetOf<String>()
        val precipMean = meanPrecip ?: 0.0
        val precipValues = precipPairs.map { it.second }
        val precipStdDev = if (precipValues.size >= 3) {
            sqrt(precipValues.sumOf { (it - precipMean) * (it - precipMean) } / precipValues.size)
        } else 0.0

        val updatedModels = orderedResults.map { model ->
            val tempDelta = if (model.status == ModelFetchStatus.AVAILABLE && model.currentTempC != null && avgTemp != null) {
                model.currentTempC - avgTemp
            } else null

            val isTempOutlier = if (temps.size >= 4 && tempDelta != null && tempStdDev != null) {
                abs(tempDelta) >= TEMP_OUTLIER_MIN_DELTA_C && abs(tempDelta) >= TEMP_OUTLIER_SIGMA * tempStdDev
            } else false

            val isPrecipOutlier = if (precipPairs.size >= 4 && model.next24hPrecipSumMm != null) {
                val pDiff = abs(model.next24hPrecipSumMm - precipMean)
                pDiff >= 5.0 && pDiff >= 1.8 * precipStdDev.coerceAtLeast(1.5)
            } else false

            if (isTempOutlier) outlierTempIds.add(model.displayName)
            if (isPrecipOutlier) outlierPrecipIds.add(model.displayName)

            model.copy(
                isOutlierTemp = isTempOutlier,
                isOutlierPrecip = isPrecipOutlier,
                tempDeltaFromMean = tempDelta
            )
        }

        val allOutliers = (outlierTempIds + outlierPrecipIds).toList().sorted()

        // Agreement score (0..100%) blending temperature spread & precipitation agreement
        val agreementScore: Int? = if (temps.size >= 2 && tempStdDev != null) {
            val tempScore = (100.0 - (tempStdDev * 16.0)).coerceIn(20.0, 100.0)
            val precipScore = if (precipPairs.size >= 2) {
                val majority = maxOf(modelsSupportingRain, precipPairs.size - modelsSupportingRain)
                (majority.toDouble() / precipPairs.size) * 100.0
            } else tempScore
            ((tempScore * 0.65) + (precipScore * 0.35)).roundToInt().coerceIn(0, 100)
        } else null

        val agreementLabel = when {
            agreementScore == null -> if (available.isEmpty()) "No Models" else "Single Model"
            agreementScore >= 85 -> "High Agreement"
            agreementScore >= 65 -> "Moderate Agreement"
            agreementScore >= 45 -> "Split Consensus"
            else -> "Low Agreement"
        }

        // Build hourly consensus series (up to next 48 hours aligned by ISO timestamp)
        val hourlyByTime = linkedMapOf<String, MutableList<HourlyPoint>>()
        for (model in available) {
            for (pt in model.hourly) {
                hourlyByTime.getOrPut(pt.timeIso) { mutableListOf() }.add(pt)
            }
        }
        val hourlyConsensus = hourlyByTime.entries
            .sortedBy { it.key }
            .map { (timeIso, points) ->
                val tList = points.mapNotNull { it.temperatureC }
                val pList = points.mapNotNull { it.precipitationMm }
                val probList = points.mapNotNull { it.precipitationProbability }
                HourlyConsensusPoint(
                    timeIso = timeIso,
                    meanTempC = tList.takeIf { it.isNotEmpty() }?.average(),
                    minTempC = tList.minOrNull(),
                    maxTempC = tList.maxOrNull(),
                    meanPrecipMm = pList.takeIf { it.isNotEmpty() }?.average(),
                    maxPrecipProb = probList.maxOrNull(),
                    modelsCount = points.size
                )
            }

        return ConsensusSummary(
            totalExpectedModels = specs.size,
            availableModelsCount = available.size,
            missingModelNames = missingNames,
            avgTempC = avgTemp,
            minTempC = minTemp,
            maxTempC = maxTemp,
            tempSpreadStdDev = tempStdDev,
            avgDewPointC = avgDew,
            avgHumidity = avgRh,
            avgWindKmh = avgWind,
            avgPressureHpa = avgPress,
            avgCloudCover = avgCloud,
            meanPrecip24hMm = meanPrecip,
            weightedPrecip24hMm = weightedPrecip,
            modelsSupportingRain = modelsSupportingRain,
            modelsWithPrecipData = precipPairs.size,
            agreementScorePercent = agreementScore,
            agreementLabel = agreementLabel,
            outlierModelNames = allOutliers,
            hourlyConsensus = hourlyConsensus,
            models = updatedModels
        )
    }
}
