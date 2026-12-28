package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.TimeUtils
import com.example.core.UnitsAndMath
import com.example.core.WeatherCodeUtils
import com.example.domain.CityWeatherBundle
import com.example.ui.components.DataNoticeBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.HourlyPrecipBarChart
import com.example.ui.components.LoadingTelemetryState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.theme.ArcticWhite
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyHairlineSubtle
import com.example.ui.theme.SlateMuted
import kotlin.math.roundToInt

@Composable
fun ForecastScreen(
    bundle: CityWeatherBundle?,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedDay by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isLoading && bundle == null) {
            item { LoadingTelemetryState("Loading hourly & 10-day forecast...") }
            return@LazyColumn
        }
        if (errorMessage != null && bundle == null) {
            item { ErrorStateCard(message = errorMessage, onRetry = onRetry) }
            return@LazyColumn
        }
        if (bundle == null) return@LazyColumn

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "${bundle.city.name} Forecast", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Times in PKT (UTC+5) • Updated ${TimeUtils.formatPktTime(bundle.fetchedAtMillis)}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                StatusBadge(label = "MODEL ESTIMATE", accentColor = CyanPrimary)
            }
        }

        // Precipitation Probability & Volume Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "24-Hour Precipitation & Probability", icon = Icons.Rounded.WaterDrop)
                Spacer(Modifier.height(10.dp))
                HourlyPrecipBarChart(hourly = bundle.primaryHourly)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bright cyan bars: rainfall mm/hr • Translucent blue bars: rain probability %",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // Hourly breakdown table (next 24 hours)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Hourly Timeline (Next 24h)", icon = Icons.Rounded.Schedule)
                Spacer(Modifier.height(10.dp))
                bundle.primaryHourly.take(24).forEachIndexed { idx, pt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = TimeUtils.formatIsoToPktHour(pt.timeIso),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(50.dp)
                        )
                        WeatherConditionIcon(
                            type = WeatherCodeUtils.visualType(pt.weatherCode, pt.isDay, pt.windSpeedKmh),
                            size = 26.dp,
                            animated = false
                        )
                        Text(
                            text = pt.temperatureC?.let { "${String.format("%.1f", it)}°" } ?: "--",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = ArcticWhite
                            ),
                            modifier = Modifier.width(52.dp)
                        )
                        Text(
                            text = "${pt.precipitationMm?.let { String.format("%.1f", it) } ?: "--"}mm",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if ((pt.precipitationMm ?: 0.0) > 0.0) CyanBright else SlateMuted
                            ),
                            modifier = Modifier.width(52.dp)
                        )
                        Text(
                            text = pt.windSpeedKmh?.let { "${it.roundToInt()}km/h" } ?: "--",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(56.dp)
                        )
                        Text(
                            text = pt.relativeHumidity?.let { "${it.roundToInt()}%" } ?: "--",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (idx < 23) HorizontalDivider(color = NavyHairlineSubtle)
                }
            }
        }

        // 10-Day Detailed Forecast
        item {
            SectionHeader(title = "10-Day Extended Outlook", icon = Icons.Rounded.CalendarMonth)
        }
        items(bundle.primaryDaily, key = { it.dateIso }) { day ->
            val isExpanded = expandedDay == day.dateIso
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("forecast_day_${day.dateIso}"),
                onClick = { expandedDay = if (isExpanded) null else day.dateIso },
                contentPadding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = TimeUtils.formatIsoDateShort(day.dateIso),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = ArcticWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = WeatherCodeUtils.describe(day.weatherCode),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WeatherConditionIcon(
                            type = WeatherCodeUtils.visualType(day.weatherCode, true),
                            size = 30.dp,
                            animated = false
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${day.tempMaxC?.roundToInt() ?: "--"}° / ${day.tempMinC?.roundToInt() ?: "--"}°",
                                style = MaterialTheme.typography.labelMedium.copy(color = ArcticWhite)
                            )
                            Text(
                                text = "Rain ${day.precipitationProbabilityMax?.roundToInt() ?: 0}% · ${day.precipitationSumMm?.let { String.format("%.1f", it) } ?: "--"}mm",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if ((day.precipitationProbabilityMax ?: 0.0) >= 30.0) CyanPrimary else SlateMuted
                                )
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(color = NavyHairlineSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Max Wind: ${day.windSpeedMaxKmh?.let { "${it.roundToInt()} km/h" } ?: "--"}",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "Max UV: ${day.uvIndexMax?.let { String.format("%.1f", it) } ?: "--"}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sunrise: ${day.sunriseIso?.let { TimeUtils.formatIsoToPktHour(it) } ?: "--"} PKT",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "Sunset: ${day.sunsetIso?.let { TimeUtils.formatIsoToPktHour(it) } ?: "--"} PKT",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        item {
            DataNoticeBanner(
                text = "Baseline hourly & 10-day series uses the highest-ranked available model (${bundle.providerNote}). For cross-model spread and outliers, switch to Models."
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
