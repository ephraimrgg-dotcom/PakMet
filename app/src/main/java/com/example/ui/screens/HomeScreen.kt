package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.TimeUtils
import com.example.core.UnitsAndMath
import com.example.core.WeatherCodeUtils
import com.example.domain.CityLocation
import com.example.domain.CityWeatherBundle
import com.example.domain.StationObservation
import com.example.domain.StationStatus
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingTelemetryState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StationStatusColor
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryChip
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArcticWhite
import com.example.ui.theme.CoralOutlier
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NavyHairline
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SlateMuted
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    city: CityLocation,
    bundle: CityWeatherBundle?,
    stations: List<StationObservation>,
    isLoading: Boolean,
    errorMessage: String?,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onRetry: () -> Unit,
    onNavigateTo: (PakMetTab) -> Unit,
    onOpenCitySearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Weather Card
        item {
            HeroCityWeatherCard(
                city = city,
                bundle = bundle,
                isSaved = isSaved,
                onToggleSave = onToggleSave,
                onOpenCitySearch = onOpenCitySearch
            )
        }

        if (isLoading && bundle == null) {
            item { LoadingTelemetryState("Fetching 9 global NWP models for ${city.name}...") }
        }

        if (errorMessage != null && bundle == null) {
            item { ErrorStateCard(message = errorMessage, onRetry = onRetry) }
        }

        if (bundle != null) {
            // Current telemetry KPI grid
            item {
                val cur = bundle.primaryCurrent
                val cons = bundle.consensus
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryChip(
                        label = "Humidity",
                        value = cons.avgHumidity?.let { "${it.roundToInt()}%" } ?: cur?.relativeHumidity?.let { "${it.roundToInt()}%" } ?: "--",
                        icon = Icons.Rounded.WaterDrop,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryChip(
                        label = "Wind",
                        value = (cons.avgWindKmh ?: cur?.windSpeedKmh)?.let { "${it.roundToInt()} km/h" } ?: "--",
                        icon = Icons.Rounded.Air,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryChip(
                        label = "Pressure",
                        value = (cons.avgPressureHpa ?: cur?.pressureMslHpa)?.let { "${it.roundToInt()} hPa" } ?: "--",
                        icon = Icons.Rounded.Compress,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryChip(
                        label = "Dew Point",
                        value = (cons.avgDewPointC ?: cur?.dewPointC)?.let { "${String.format("%.1f", it)}°C" } ?: "--",
                        icon = Icons.Rounded.Thermostat,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 9-Model Consensus Summary Card
            item {
                val c = bundle.consensus
                GlassCard(
                    onClick = { onNavigateTo(PakMetTab.MODELS) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_consensus_card")
                ) {
                    SectionHeader(
                        title = stringResource(R.string.section_consensus),
                        icon = Icons.Rounded.Hub,
                        trailing = "Compare →",
                        onTrailingClick = { onNavigateTo(PakMetTab.MODELS) }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = c.avgTempC?.let { "${String.format("%.1f", it)}°C" } ?: "--",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = CyanBright
                                )
                            )
                            Text(
                                text = if (c.minTempC != null && c.maxTempC != null) {
                                    "Range ${String.format("%.1f", c.minTempC)}° – ${String.format("%.1f", c.maxTempC)}°C"
                                } else "Range unavailable",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge(
                                label = "${c.availableModelsCount}/${c.totalExpectedModels} MODELS",
                                accentColor = if (c.availableModelsCount >= 7) EmeraldLive else AmberWarn
                            )
                            StatusBadge(
                                label = c.agreementLabel.uppercase(),
                                accentColor = when {
                                    (c.agreementScorePercent ?: 0) >= 80 -> EmeraldLive
                                    (c.agreementScorePercent ?: 0) >= 60 -> CyanPrimary
                                    else -> AmberWarn
                                },
                                showDot = false
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { ((c.agreementScorePercent ?: 0) / 100f).coerceIn(0f, 1f) },
                        color = if ((c.agreementScorePercent ?: 0) >= 70) CyanPrimary else AmberWarn,
                        trackColor = NavyHairline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Rain consensus: ${c.modelsSupportingRain}/${c.modelsWithPrecipData} models",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = c.weightedPrecip24hMm?.let { "24h: ${String.format("%.1f", it)} mm" } ?: "24h: --",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    if (c.outlierModelNames.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Outlier(s): ${c.outlierModelNames.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall.copy(color = CoralOutlier)
                        )
                    }
                    if (c.missingModelNames.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Unavailable: ${c.missingModelNames.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall.copy(color = AmberWarn)
                        )
                    }
                }
            }

            // Today's Hourly Strip
            item {
                SectionHeader(
                    title = stringResource(R.string.section_today_hourly),
                    icon = Icons.Rounded.Schedule,
                    trailing = "Full →",
                    onTrailingClick = { onNavigateTo(PakMetTab.FORECAST) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(bundle.primaryHourly.take(18)) { pt ->
                        Column(
                            modifier = Modifier
                                .width(76.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(NavySurfaceElevated.copy(alpha = 0.76f))
                                .border(1.dp, NavyHairline, RoundedCornerShape(16.dp))
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = TimeUtils.formatIsoToPktHour(pt.timeIso),
                                style = MaterialTheme.typography.labelSmall
                            )
                            WeatherConditionIcon(
                                type = WeatherCodeUtils.visualType(pt.weatherCode, pt.isDay, pt.windSpeedKmh),
                                size = 32.dp,
                                animated = false,
                                description = WeatherCodeUtils.describe(pt.weatherCode)
                            )
                            Text(
                                text = pt.temperatureC?.let { "${it.roundToInt()}°" } ?: "--",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = ArcticWhite
                                )
                            )
                            Text(
                                text = pt.precipitationProbability?.let { "${it.roundToInt()}%" } ?: "—",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if ((pt.precipitationProbability ?: 0.0) >= 30.0) CyanPrimary else SlateMuted
                                )
                            )
                        }
                    }
                }
            }

            // 10-Day Forecast Preview
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateTo(PakMetTab.FORECAST) }
                ) {
                    SectionHeader(
                        title = stringResource(R.string.section_ten_day),
                        icon = Icons.Rounded.CalendarMonth,
                        trailing = "10 Days →",
                        onTrailingClick = { onNavigateTo(PakMetTab.FORECAST) }
                    )
                    Spacer(Modifier.height(10.dp))
                    bundle.primaryDaily.take(5).forEach { day ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = TimeUtils.formatIsoDayName(day.dateIso),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.width(62.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.width(72.dp)
                            ) {
                                WeatherConditionIcon(
                                    type = WeatherCodeUtils.visualType(day.weatherCode, true),
                                    size = 24.dp,
                                    animated = false
                                )
                                Text(
                                    text = day.precipitationProbabilityMax?.let { "${it.roundToInt()}%" } ?: "--",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if ((day.precipitationProbabilityMax ?: 0.0) >= 30.0) CyanPrimary else SlateMuted
                                    )
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = day.tempMinC?.let { "${it.roundToInt()}°" } ?: "--",
                                    style = MaterialTheme.typography.labelMedium.copy(color = SlateMuted)
                                )
                                Text(
                                    text = day.tempMaxC?.let { "${it.roundToInt()}°" } ?: "--",
                                    style = MaterialTheme.typography.labelMedium.copy(color = ArcticWhite)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Latest Real Station Observations Shortcut
        item {
            val liveStations = stations.filter { it.status == StationStatus.LIVE }.take(4)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_stations_card"),
                onClick = { onNavigateTo(PakMetTab.STATIONS) }
            ) {
                SectionHeader(
                    title = stringResource(R.string.section_stations_latest),
                    icon = Icons.Rounded.Sensors,
                    trailing = "Map →",
                    onTrailingClick = { onNavigateTo(PakMetTab.STATIONS) }
                )
                Spacer(Modifier.height(8.dp))
                StatusBadge(
                    label = "${stations.count { it.status == StationStatus.LIVE }} LIVE · ${stations.count { it.status == StationStatus.STALE }} STALE · ${stations.count { it.status == StationStatus.OFFLINE }} OFFLINE",
                    accentColor = EmeraldLive
                )
                Spacer(Modifier.height(10.dp))
                if (liveStations.isEmpty()) {
                    Text(
                        text = "Fetching live METAR observations from AviationWeather.gov...",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    liveStations.forEach { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${st.city} (${st.icao})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = st.obsTimeMillis?.let { TimeUtils.formatPktTime(it) } ?: "No timestamp",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = st.windSpeedKmh?.let { "${it.roundToInt()} km/h ${UnitsAndMath.degreesToCompass(st.windDirDeg)}" } ?: "--",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = st.tempC?.let { "${it.roundToInt()}°C" } ?: "--",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = StationStatusColor(st.status)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Satellite, Weather Maps & Upper-Air Shortcuts
        item {
            SectionHeader(
                title = stringResource(R.string.section_shortcuts),
                icon = Icons.Rounded.SatelliteAlt
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShortcutTile(
                    title = "Meteosat-9",
                    subtitle = "IODC Live WMS",
                    icon = Icons.Rounded.SatelliteAlt,
                    accent = CyanPrimary,
                    onClick = { onNavigateTo(PakMetTab.SATELLITE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shortcut_satellite")
                )
                ShortcutTile(
                    title = "Weather Maps",
                    subtitle = "Radar & Layers",
                    icon = Icons.Rounded.Map,
                    accent = EmeraldLive,
                    onClick = { onNavigateTo(PakMetTab.MAPS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shortcut_maps")
                )
            }
            Spacer(Modifier.height(10.dp))
            ShortcutTile(
                title = "Upper-Air & Meteorological Analysis",
                subtitle = "Hodograph · CAPE/CIN · K-Index · 850/700/500/250 hPa",
                icon = Icons.Rounded.Cloud,
                accent = Color(0xFFA78BFA),
                onClick = { onNavigateTo(PakMetTab.ANALYSIS) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shortcut_analysis")
            )
        }

        // Data freshness footer
        if (bundle != null) {
            item {
                Text(
                    text = "Updated ${TimeUtils.formatPktDateTime(bundle.fetchedAtMillis)} • ${if (bundle.isFromCache) "Offline Cache" else "Live Feed"} • ${bundle.providerNote}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroCityWeatherCard(
    city: CityLocation,
    bundle: CityWeatherBundle?,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onOpenCitySearch: () -> Unit
) {
    val cur = bundle?.primaryCurrent
    val cons = bundle?.consensus
    val tempDisplay = cons?.avgTempC ?: cur?.temperatureC
    val wxCode = cur?.weatherCode
    val isDay = cur?.isDay ?: true
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, NavyHairline, shape)
    ) {
        Image(
            painter = painterResource(R.drawable.hero_atmosphere_bg_1798464141734),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(MidnightBg.copy(alpha = 0.28f), MidnightBg.copy(alpha = 0.72f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenCitySearch)
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${city.province.displayName} · ${String.format("%.2f", city.latitude)}°N, ${String.format("%.2f", city.longitude)}°E",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("toggle_save_city_button")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = stringResource(R.string.cd_toggle_favorite),
                        tint = if (isSaved) CyanPrimary else ArcticWhite
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tempDisplay?.let { "${it.roundToInt()}°" } ?: "--°",
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                    Text(
                        text = WeatherCodeUtils.describe(wxCode),
                        style = MaterialTheme.typography.titleMedium,
                        color = CyanBright
                    )
                    val today = bundle?.primaryDaily?.firstOrNull()
                    if (today?.tempMinC != null && today.tempMaxC != null) {
                        Text(
                            text = "H ${today.tempMaxC.roundToInt()}° · L ${today.tempMinC.roundToInt()}° · ${if (bundle.isFromCache) "CACHED" else "PKT LIVE"}",
                            style = MaterialTheme.typography.labelMedium.copy(color = ArcticWhite.copy(alpha = 0.8f))
                        )
                    }
                }
                WeatherConditionIcon(
                    type = WeatherCodeUtils.visualType(wxCode, isDay, cur?.windSpeedKmh),
                    size = 92.dp,
                    animated = true,
                    description = WeatherCodeUtils.describe(wxCode)
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(
                    label = stringResource(R.string.badge_model_estimate),
                    accentColor = CyanPrimary
                )
                if (bundle?.isFromCache == true) {
                    StatusBadge(
                        label = stringResource(R.string.badge_cached),
                        accentColor = AmberWarn
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.35f),
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
