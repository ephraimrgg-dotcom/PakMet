package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.TileMath
import com.example.core.TimeUtils
import com.example.core.UnitsAndMath
import com.example.core.WeatherCodeUtils
import com.example.domain.StationObservation
import com.example.domain.StationStatus
import com.example.ui.components.DataNoticeBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingTelemetryState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StationStatusColor
import com.example.ui.components.StatusBadge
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
import com.example.ui.theme.NavyHairlineSubtle
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SlateMuted
import kotlin.math.roundToInt

@Composable
fun StationsScreen(
    stations: List<StationObservation>,
    isLoading: Boolean,
    errorMessage: String?,
    lastFetchedMillis: Long?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<StationStatus?>(null) }
    var selectedIcao by remember(stations) {
        mutableStateOf(
            stations.firstOrNull { it.status == StationStatus.LIVE }?.icao
                ?: stations.firstOrNull()?.icao
        )
    }

    val filtered = remember(stations, statusFilter) {
        val base = if (statusFilter == null) stations else stations.filter { it.status == statusFilter }
        base.sortedWith(compareBy<StationObservation> { it.status.ordinal }.thenBy { it.city })
    }
    val selectedStation = remember(stations, selectedIcao) {
        stations.find { it.icao == selectedIcao } ?: stations.firstOrNull()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Live Weather Stations", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = lastFetchedMillis?.let { "Checked ${TimeUtils.formatPktTime(it)}" }
                            ?: "AviationWeather.gov METAR network",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_stations_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh stations", tint = CyanPrimary)
                }
            }
        }

        item {
            DataNoticeBanner(
                text = stringResource(R.string.station_disclaimer),
                accentColor = EmeraldLive
            )
        }

        if (isLoading && stations.isEmpty()) {
            item { LoadingTelemetryState("Fetching live Pakistan METAR observations...") }
            return@LazyColumn
        }
        if (errorMessage != null && stations.isEmpty()) {
            item { ErrorStateCard(message = errorMessage, onRetry = onRefresh) }
            return@LazyColumn
        }

        // Interactive Pakistan Station Map (real georeferenced CARTO dark base tile grid z=5)
        item {
            StationPakistanMapCard(
                stations = stations,
                selectedIcao = selectedIcao,
                onSelect = { selectedIcao = it }
            )
        }

        // Selected Station Detailed Inspector
        if (selectedStation != null) {
            item {
                StationDetailCard(station = selectedStation)
            }
        }

        // Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All (${stations.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = CyanPrimary
                        )
                    )
                }
                item {
                    val liveCount = stations.count { it.status == StationStatus.LIVE }
                    FilterChip(
                        selected = statusFilter == StationStatus.LIVE,
                        onClick = { statusFilter = if (statusFilter == StationStatus.LIVE) null else StationStatus.LIVE },
                        label = { Text("Live ($liveCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldLive.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldLive
                        )
                    )
                }
                item {
                    val staleCount = stations.count { it.status == StationStatus.STALE }
                    FilterChip(
                        selected = statusFilter == StationStatus.STALE,
                        onClick = { statusFilter = if (statusFilter == StationStatus.STALE) null else StationStatus.STALE },
                        label = { Text("Stale ($staleCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberWarn.copy(alpha = 0.2f),
                            selectedLabelColor = AmberWarn
                        )
                    )
                }
                item {
                    val offCount = stations.count { it.status == StationStatus.OFFLINE }
                    FilterChip(
                        selected = statusFilter == StationStatus.OFFLINE,
                        onClick = { statusFilter = if (statusFilter == StationStatus.OFFLINE) null else StationStatus.OFFLINE },
                        label = { Text("Offline ($offCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralOutlier.copy(alpha = 0.2f),
                            selectedLabelColor = CoralOutlier
                        )
                    )
                }
            }
        }

        // Station List
        item {
            SectionHeader(title = "Pakistan ICAO Stations", icon = Icons.Rounded.Sensors)
        }
        items(filtered, key = { it.icao }) { st ->
            val accent = StationStatusColor(st.status)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_item_${st.icao}"),
                borderColor = if (st.icao == selectedIcao) CyanPrimary else NavyHairlineSubtle,
                contentPadding = 12.dp,
                onClick = { selectedIcao = st.icao }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = st.icao,
                                style = MaterialTheme.typography.labelMedium.copy(color = CyanBright)
                            )
                            Text(
                                text = st.city,
                                style = MaterialTheme.typography.titleSmall.copy(color = ArcticWhite)
                            )
                            StatusBadge(label = st.status.name, accentColor = accent)
                        }
                        Text(
                            text = "${st.name} · ${st.province.shortCode}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = st.tempC?.let { "${String.format("%.1f", it)}°C" } ?: "--",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (st.status == StationStatus.OFFLINE) SlateMuted else ArcticWhite
                            )
                        )
                        Text(
                            text = st.obsTimeMillis?.let { TimeUtils.formatRelativeAge(it) } ?: "No report",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun StationPakistanMapCard(
    stations: List<StationObservation>,
    selectedIcao: String?,
    onSelect: (String) -> Unit
) {
    // Fixed Web Mercator zoom=5 tile patch covering Pakistan (tiles x=21..22, y=12..13 -> lon 56.25..78.75, lat 21.94..40.98)
    val zoom = 5
    val startX = 21
    val startY = 12
    val minLon = TileMath.tileXToLon(startX.toDouble(), zoom)
    val maxLon = TileMath.tileXToLon((startX + 2).toDouble(), zoom)
    val maxLat = TileMath.tileYToLat(startY.toDouble(), zoom)
    val minLat = TileMath.tileYToLat((startY + 2).toDouble(), zoom)

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Text(
            text = "Pakistan Station Map (Tap a pin to inspect METAR)",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(6.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MidnightBg)
                .border(1.dp, NavyHairline, RoundedCornerShape(14.dp))
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()

            // 2x2 real CARTO Dark Matter tiles aligned in Web Mercator
            Column(modifier = Modifier.fillMaxSize()) {
                for (row in 0..1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        for (col in 0..1) {
                            val tx = startX + col
                            val ty = startY + row
                            AsyncImage(
                                model = "https://basemaps.cartocdn.com/dark_all/$zoom/$tx/$ty@2x.png",
                                contentDescription = "Map tile",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                        }
                    }
                }
            }

            // Projected station pins using Web Mercator y
            val minMercY = TileMath.latToTileY(maxLat, zoom)
            val maxMercY = TileMath.latToTileY(minLat, zoom)
            val minMercX = TileMath.lonToTileX(minLon, zoom)
            val maxMercX = TileMath.lonToTileX(maxLon, zoom)

            stations.forEach { st ->
                val tx = TileMath.lonToTileX(st.longitude, zoom)
                val ty = TileMath.latToTileY(st.latitude, zoom)
                val fx = ((tx - minMercX) / (maxMercX - minMercX)).toFloat()
                val fy = ((ty - minMercY) / (maxMercY - minMercY)).toFloat()
                if (fx in 0f..1f && fy in 0f..1f) {
                    val isSelected = st.icao == selectedIcao
                    val color = StationStatusColor(st.status)
                    val pinSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (fx * wPx - pinSizePx / 2f).roundToInt(),
                                    (fy * hPx - pinSizePx / 2f).roundToInt()
                                )
                            }
                            .size(48.dp)
                            .clickable { onSelect(st.icao) }
                            .semantics { contentDescription = "Station ${st.icao} ${st.city}" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 18.dp else 11.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) ArcticWhite else MidnightBg,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            // Map attribution badge
            Text(
                text = "© CARTO · © OpenStreetMap",
                style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MidnightBg.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun StationDetailCard(station: StationObservation) {
    val accent = StationStatusColor(station.status)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_station_detail"),
        borderColor = accent.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${station.icao} · ${station.city}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(label = if (station.status == StationStatus.LIVE) "LIVE METAR" else station.status.name, accentColor = accent)
                }
                Text(
                    text = "${station.name} • ${station.province.displayName}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "${String.format("%.4f", station.latitude)}°N, ${String.format("%.4f", station.longitude)}°E · Elev ${station.elevationM}m",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (station.status != StationStatus.OFFLINE) {
                WeatherConditionIcon(
                    type = WeatherCodeUtils.visualFromMetar(station.wxString, station.cloudCoverCode),
                    size = 44.dp,
                    animated = false
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = NavyHairlineSubtle)
        Spacer(Modifier.height(10.dp))

        if (station.status == StationStatus.OFFLINE) {
            Text(
                text = "No METAR observation received from ${station.icao} in the past 6 hours.",
                style = MaterialTheme.typography.bodyMedium,
                color = CoralOutlier
            )
        } else {
            Text(
                text = "Observed: ${station.obsTimeMillis?.let { "${TimeUtils.formatPktDateTime(it)} (${TimeUtils.formatRelativeAge(it)})" } ?: "Unknown"}",
                style = MaterialTheme.typography.labelMedium.copy(color = accent)
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StationMetric("TEMP", station.tempC?.let { "${String.format("%.1f", it)}°C" } ?: "--")
                StationMetric("DEW PT", station.dewPointC?.let { "${String.format("%.1f", it)}°C" } ?: "--")
                StationMetric("RH", station.relativeHumidity?.let { "${it.roundToInt()}%" } ?: "--")
                StationMetric("QNH/SLP", station.pressureHpa?.let { "${it.roundToInt()} hPa" } ?: "--")
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StationMetric(
                    "WIND",
                    station.windSpeedKmh?.let { "${it.roundToInt()} km/h ${UnitsAndMath.degreesToCompass(station.windDirDeg)}" } ?: "--"
                )
                StationMetric("VIS", station.visibilityKm?.let { "${String.format("%.1f", it)} km" } ?: "--")
                StationMetric("PRECIP", station.precipMm?.let { "${String.format("%.1f", it)} mm" } ?: "N/R")
                StationMetric("FLT CAT", station.flightCategory ?: "--")
            }
            if (!station.cloudSummary.isNullOrBlank() || !station.wxString.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Sky/Wx: ${listOfNotNull(station.wxString, station.cloudSummary).joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (!station.rawMetar.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = station.rawMetar,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = CyanBright
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(NavySurfaceElevated)
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun StationMetric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(color = ArcticWhite)
        )
    }
}
