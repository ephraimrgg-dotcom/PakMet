package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.TimeUtils
import com.example.core.UnitsAndMath
import com.example.domain.CityLocation
import com.example.domain.UpperAirProfile
import com.example.ui.components.DataNoticeBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingTelemetryState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryChip
import com.example.ui.components.UpperAirTempProfileChart
import com.example.ui.components.WindHodographCanvas
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArcticWhite
import com.example.ui.theme.CoralOutlier
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyHairlineSubtle
import com.example.ui.theme.SlateMuted
import kotlin.math.roundToInt

@Composable
fun AnalysisScreen(
    city: CityLocation,
    profile: UpperAirProfile?,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Meteorological Analysis", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${city.name} • Upper-Air & Convective Sounding",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        item {
            DataNoticeBanner(text = stringResource(R.string.analysis_disclaimer))
        }

        if (isLoading && profile == null) {
            item { LoadingTelemetryState("Loading GFS upper-air pressure levels...") }
            return@LazyColumn
        }
        if (errorMessage != null && profile == null) {
            item { ErrorStateCard(message = errorMessage, onRetry = onRetry) }
            return@LazyColumn
        }
        if (profile == null) return@LazyColumn

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Valid: ${profile.validTimeIso.replace("T", " ")} PKT",
                    style = MaterialTheme.typography.labelMedium
                )
                StatusBadge(label = "GFS SOUNDING", accentColor = CyanPrimary)
            }
        }

        // Convective & Stability Indices
        item {
            SectionHeader(title = stringResource(R.string.section_instability), icon = Icons.Rounded.Bolt)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryChip(
                    label = "SBCAPE",
                    value = profile.sbCapeJKg?.let { "${it.roundToInt()} J/kg" } ?: "N/A",
                    accent = if ((profile.sbCapeJKg ?: 0.0) >= 1000.0) CoralOutlier else CyanBright,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "CIN",
                    value = profile.cinJKg?.let { "${it.roundToInt()} J/kg" } ?: "N/A",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryChip(
                    label = "Lifted Index",
                    value = profile.liftedIndex?.let { String.format("%.1f °C", it) } ?: "N/A",
                    accent = if ((profile.liftedIndex ?: 0.0) < -2.0) AmberWarn else ArcticWhite,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "Freezing Lvl",
                    value = profile.freezingLevelM?.let { "${it.roundToInt()} m" } ?: "N/A",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryChip(
                    label = "K-Index (Calc)",
                    value = profile.kIndexComputed?.let { String.format("%.1f", it) } ?: "N/A",
                    accent = if ((profile.kIndexComputed ?: 0.0) >= 30.0) AmberWarn else ArcticWhite,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "Total Totals",
                    value = profile.totalTotalsComputed?.let { String.format("%.1f", it) } ?: "N/A",
                    accent = if ((profile.totalTotalsComputed ?: 0.0) >= 48.0) AmberWarn else ArcticWhite,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryChip(
                    label = "LCL (Espy)",
                    value = profile.lclMetersComputed?.let { "${it.roundToInt()} m AGL" } ?: "N/A",
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "PBL Height",
                    value = profile.boundaryLayerHeightM?.let { "${it.roundToInt()} m" } ?: "N/A",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Bulk Wind Shear & Hodograph
        item {
            SectionHeader(title = stringResource(R.string.section_shear), icon = Icons.Rounded.Air)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryChip(
                    label = "0–6 km Shear",
                    value = profile.shear0To6KmKnots?.let { "${String.format("%.1f", it)} kt" } ?: "N/A",
                    accent = if ((profile.shear0To6KmKnots ?: 0.0) >= 35.0) AmberWarn else EmeraldLive,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "0–1 km Shear",
                    value = profile.shear0To1KmKnots?.let { "${String.format("%.1f", it)} kt" } ?: "N/A",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = stringResource(R.string.section_hodograph), icon = Icons.Rounded.Analytics)
                Spacer(Modifier.height(8.dp))
                WindHodographCanvas(
                    surfaceWindKmh = null,
                    surfaceWindDirDeg = null,
                    levels = profile.levels
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Plotted from actual GFS wind vectors: 925 · 850 · 700 · 500 · 300 · 250 hPa (knots).",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // Vertical Temperature & Dew Point Profile Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Vertical Temperature Profile (925–250 hPa)", icon = Icons.Rounded.ShowChart)
                Spacer(Modifier.height(8.dp))
                UpperAirTempProfileChart(levels = profile.levels)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Red: Air Temperature (°C) • Green: Dew Point (°C) • Dashed cyan: 0°C isotherm",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // Upper-Air Level Cards (850 / 700 / 500 / 250 hPa highlighted)
        item {
            SectionHeader(title = stringResource(R.string.section_upper_air), icon = Icons.Rounded.Layers)
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                profile.levels.forEachIndexed { idx, lvl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${lvl.pressureHpa} hPa",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = CyanBright,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = lvl.geopotentialHeightM?.let { "${it.roundToInt()} gpm (~${lvl.altitudeApproxKm} km)" }
                                    ?: "~${lvl.altitudeApproxKm} km",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = lvl.tempC?.let { "${String.format("%.1f", it)}°C" } ?: "--",
                            style = MaterialTheme.typography.labelMedium.copy(color = ArcticWhite)
                        )
                        Spacer(Modifier.weight(0.25f))
                        Text(
                            text = lvl.relativeHumidity?.let { "RH ${it.roundToInt()}%" } ?: "--",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(Modifier.weight(0.25f))
                        Text(
                            text = lvl.windSpeedKmh?.let {
                                "${it.roundToInt()} km/h ${UnitsAndMath.degreesToCompass(lvl.windDirectionDeg)}"
                            } ?: "--",
                            style = MaterialTheme.typography.labelSmall.copy(color = ArcticWhite)
                        )
                    }
                    if (idx < profile.levels.size - 1) HorizontalDivider(color = NavyHairlineSubtle)
                }
            }
        }

        // Honest unavailable parameters inventory
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Specialized Parameters Status", style = MaterialTheme.typography.titleSmall, color = ArcticWhite)
                    StatusBadge(label = "UNAVAILABLE IN FEED", accentColor = SlateMuted, showDot = false)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "The following fields are not published by Open-Meteo's open endpoint and are intentionally left blank rather than fabricated: MUCAPE, MLCAPE, PWAT, LFC, 0–3 km SRH, Temperature Advection, Relative Vorticity, and 500 hPa Omega Vertical Velocity.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
