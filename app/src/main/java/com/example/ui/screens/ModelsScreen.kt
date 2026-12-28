package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.TimeUtils
import com.example.core.UnitsAndMath
import com.example.domain.CityWeatherBundle
import com.example.domain.ModelFetchStatus
import com.example.domain.ModelForecastResult
import com.example.ui.components.ConsensusTemperatureEnvelopeChart
import com.example.ui.components.DataNoticeBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingTelemetryState
import com.example.ui.components.ModelTemperatureSpreadBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryChip
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArcticWhite
import com.example.ui.theme.CoralOutlier
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ModelPalette
import com.example.ui.theme.NavyHairline
import com.example.ui.theme.NavyHairlineSubtle
import com.example.ui.theme.SlateMuted
import kotlin.math.roundToInt

@Composable
fun ModelsScreen(
    bundle: CityWeatherBundle?,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedModelId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isLoading && bundle == null) {
            item { LoadingTelemetryState("Querying 9 independent global NWP models...") }
            return@LazyColumn
        }
        if (errorMessage != null && bundle == null) {
            item { ErrorStateCard(message = errorMessage, onRetry = onRetry) }
            return@LazyColumn
        }
        if (bundle == null) return@LazyColumn

        val c = bundle.consensus

        // Consensus Engine Header
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "9-Model Consensus", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${bundle.city.name} • Updated ${TimeUtils.formatPktTime(bundle.fetchedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    StatusBadge(
                        label = "${c.availableModelsCount}/${c.totalExpectedModels} ACTIVE",
                        accentColor = if (c.availableModelsCount == 9) EmeraldLive else AmberWarn
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryChip(
                        label = "Mean Temp",
                        value = c.avgTempC?.let { "${String.format("%.1f", it)}°C" } ?: "--",
                        accent = CyanBright,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryChip(
                        label = "Spread (σ)",
                        value = c.tempSpreadStdDev?.let { "±${String.format("%.1f", it)}°C" } ?: "--",
                        accent = if ((c.tempSpreadStdDev ?: 0.0) >= 2.0) AmberWarn else EmeraldLive,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryChip(
                        label = "Min – Max",
                        value = if (c.minTempC != null && c.maxTempC != null) {
                            "${String.format("%.1f", c.minTempC)}° / ${String.format("%.1f", c.maxTempC)}°"
                        } else "--",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryChip(
                        label = "Weighted Rain",
                        value = c.weightedPrecip24hMm?.let { "${String.format("%.1f", it)} mm" } ?: "--",
                        accent = if ((c.weightedPrecip24hMm ?: 0.0) >= 0.5) CyanPrimary else ArcticWhite,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Agreement: ${c.agreementLabel}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = c.agreementScorePercent?.let { "$it%" } ?: "--",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { ((c.agreementScorePercent ?: 0) / 100f).coerceIn(0f, 1f) },
                    color = if ((c.agreementScorePercent ?: 0) >= 70) EmeraldLive else AmberWarn,
                    trackColor = NavyHairline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Rainfall support: ${c.modelsSupportingRain} of ${c.modelsWithPrecipData} reporting models (≥0.2 mm / 24h)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Outliers & missing models notice
        if (c.outlierModelNames.isNotEmpty() || c.missingModelNames.isNotEmpty()) {
            item {
                val msg = buildString {
                    if (c.outlierModelNames.isNotEmpty()) {
                        append("Outlier forecast(s): ${c.outlierModelNames.joinToString(", ")}. ")
                    }
                    if (c.missingModelNames.isNotEmpty()) {
                        append("Missing/unavailable: ${c.missingModelNames.joinToString(", ")}. Missing values are never treated as zero.")
                    }
                }
                DataNoticeBanner(text = msg, accentColor = if (c.missingModelNames.isNotEmpty()) AmberWarn else CoralOutlier)
            }
        }

        // Multi-model envelope chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "36h Temperature Spread Envelope", icon = Icons.Rounded.ShowChart)
                Spacer(Modifier.height(10.dp))
                ConsensusTemperatureEnvelopeChart(
                    consensusPoints = c.hourlyConsensus,
                    models = c.models
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bold white curve: multi-model mean • Shaded cyan band: min–max envelope • Colored traces: individual NWP models",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // Individual 9 Model Cards
        item {
            SectionHeader(title = "Individual NWP Models (${c.availableModelsCount}/9)", icon = Icons.Rounded.Hub)
        }

        itemsIndexed(c.models, key = { _, m -> m.modelId }) { idx, model ->
            val accent = ModelPalette[idx % ModelPalette.size]
            val isExpanded = expandedModelId == model.modelId
            ModelComparisonCard(
                model = model,
                accentColor = accent,
                minTempC = c.minTempC,
                maxTempC = c.maxTempC,
                avgTempC = c.avgTempC,
                expanded = isExpanded,
                onClick = { expandedModelId = if (isExpanded) null else model.modelId }
            )
        }

        item {
            DataNoticeBanner(
                text = "Models are 9 independent global systems (ECMWF IFS, ECMWF AIFS, NOAA GFS, DWD ICON, CMC GEM, UKMO Global, JMA GSM, Météo-France ARPEGE, CMA GRAPES) via Open-Meteo. No versions of the same model are double-counted."
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ModelComparisonCard(
    model: ModelForecastResult,
    accentColor: androidx.compose.ui.graphics.Color,
    minTempC: Double?,
    maxTempC: Double?,
    avgTempC: Double?,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val isAvailable = model.status == ModelFetchStatus.AVAILABLE
    val isOutlier = model.isOutlierTemp || model.isOutlierPrecip

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("model_card_${model.modelId}"),
        borderColor = when {
            !isAvailable -> AmberWarn.copy(alpha = 0.35f)
            isOutlier -> CoralOutlier.copy(alpha = 0.55f)
            else -> NavyHairline
        },
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isAvailable) accentColor else SlateMuted)
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = model.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = ArcticWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        if (model.isAiModel) {
                            StatusBadge(label = "AI/ML", accentColor = accentColor, showDot = false)
                        }
                        if (isOutlier) {
                            StatusBadge(label = "OUTLIER", accentColor = CoralOutlier, showDot = false)
                        }
                    }
                    Text(
                        text = "${model.agency} · ${model.resolutionLabel} · Run ${TimeUtils.formatUtcRunLabel(model.runInitEpochSec)}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            if (isAvailable) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = model.currentTempC?.let { "${String.format("%.1f", it)}°" } ?: "--",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (model.isOutlierTemp) CoralOutlier else ArcticWhite
                        )
                    )
                    val delta = model.tempDeltaFromMean
                    Text(
                        text = delta?.let { "${if (it >= 0) "+" else ""}${String.format("%.1f", it)}°" } ?: "--",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (model.isOutlierTemp) CoralOutlier else SlateMuted
                        )
                    )
                }
            } else {
                StatusBadge(label = "UNAVAILABLE", accentColor = AmberWarn)
            }
        }

        if (isAvailable) {
            Spacer(Modifier.height(10.dp))
            ModelTemperatureSpreadBar(
                modelTempC = model.currentTempC,
                minTempC = minTempC,
                maxTempC = maxTempC,
                avgTempC = avgTempC,
                accentColor = accentColor,
                isOutlier = model.isOutlierTemp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "24h Rain: ${model.next24hPrecipSumMm?.let { String.format("%.1f mm", it) } ?: "N/A"}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if ((model.next24hPrecipSumMm ?: 0.0) >= 0.2) CyanBright else SlateMuted
                    )
                )
                Text(
                    text = "Wind: ${model.currentWindKmh?.let { "${it.roundToInt()} km/h" } ?: "--"} ${UnitsAndMath.degreesToCompass(model.currentWindDirDeg)}",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "RH: ${model.currentHumidity?.let { "${it.roundToInt()}%" } ?: "--"}",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        } else if (!model.errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = model.errorMessage,
                style = MaterialTheme.typography.bodySmall.copy(color = AmberWarn)
            )
        }

        AnimatedVisibility(visible = expanded && isAvailable) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = NavyHairlineSubtle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Dew Point: ${model.currentDewPointC?.let { "${String.format("%.1f", it)}°C" } ?: "N/A"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "Cloud Cover: ${model.currentCloudCover?.let { "${it.roundToInt()}%" } ?: "N/A"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "MSLP: ${model.currentPressureMslHpa?.let { "${it.roundToInt()} hPa" } ?: "N/A"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "CAPE: ${model.currentCapeJKg?.let { "${it.roundToInt()} J/kg" } ?: "N/A"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Precip Prob: ${model.currentPrecipProb?.let { "${it.roundToInt()}%" } ?: "N/A"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "Updated: ${TimeUtils.formatPktTime(model.lastUpdatedMillis)}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
