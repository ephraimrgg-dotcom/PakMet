package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.TileMath
import com.example.core.TimeUtils
import com.example.domain.RadarFeedData
import com.example.domain.StationObservation
import com.example.domain.StationStatus
import com.example.ui.components.DataNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.StationStatusColor
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArcticWhite
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NavyHairline
import com.example.ui.theme.SlateMuted
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class WeatherMapLayer(val label: String, val attribution: String) {
    RADAR("Radar Precip", "RainViewer Public Radar Tiles"),
    IR_SAT("IR Clouds", "RainViewer Global Infrared Satellite"),
    STATIONS("Live Stations", "AviationWeather.gov METAR Overlay"),
    BASE_MAP("Terrain / Borders", "CARTO Dark Matter Basemap")
}

@Composable
fun MapsScreen(
    radarFeed: RadarFeedData?,
    stations: List<StationObservation>,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeLayer by remember { mutableStateOf(WeatherMapLayer.RADAR) }
    var overlayOpacity by remember { mutableFloatStateOf(0.78f) }
    var zoom by remember { mutableIntStateOf(5) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var pinchScale by remember { mutableFloatStateOf(1f) }
    var isPlaying by remember { mutableStateOf(false) }

    val frames = remember(radarFeed, activeLayer) {
        when (activeLayer) {
            WeatherMapLayer.RADAR -> (radarFeed?.pastRadar.orEmpty() + radarFeed?.nowcastRadar.orEmpty())
            WeatherMapLayer.IR_SAT -> radarFeed?.infraredSatellite.orEmpty()
            else -> emptyList()
        }
    }
    var frameIdx by remember(frames) { mutableIntStateOf((frames.size - 1).coerceAtLeast(0)) }

    LaunchedEffect(isPlaying, frames.size) {
        while (isPlaying && frames.size > 1) {
            delay(750L)
            frameIdx = (frameIdx + 1) % frames.size
        }
    }

    // Center tile anchor for Pakistan
    val startTileX = if (zoom == 4) 10 else if (zoom == 5) 21 else 43
    val startTileY = if (zoom == 4) 6 else if (zoom == 5) 12 else 24
    val gridSize = 2

    val activeFrame = frames.getOrNull(frameIdx)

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
                    Text("Interactive Weather Maps", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = activeLayer.attribution,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_maps_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh map layers", tint = CyanPrimary)
                }
            }
        }

        // Layer selection chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WeatherMapLayer.entries) { layer ->
                    FilterChip(
                        selected = activeLayer == layer,
                        onClick = {
                            isPlaying = false
                            activeLayer = layer
                        },
                        label = { Text(layer.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = CyanPrimary
                        ),
                        modifier = Modifier.testTag("map_layer_${layer.name.lowercase()}")
                    )
                }
            }
        }

        // Slippy Tile Map Canvas
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = when {
                            activeLayer == WeatherMapLayer.STATIONS -> "${stations.count { it.status == StationStatus.LIVE }} LIVE PINS"
                            activeFrame != null -> TimeUtils.formatPktTime(activeFrame.timeEpochSec * 1000L)
                            isLoading -> "LOADING TILES"
                            else -> "NO LIVE OVERLAY"
                        },
                        accentColor = if (activeFrame != null || activeLayer == WeatherMapLayer.STATIONS || activeLayer == WeatherMapLayer.BASE_MAP) EmeraldLive else AmberWarn
                    )
                    Row {
                        IconButton(onClick = { zoom = (zoom - 1).coerceIn(4, 6); panX = 0f; panY = 0f; pinchScale = 1f }) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = ArcticWhite)
                        }
                        IconButton(onClick = { zoom = (zoom + 1).coerceIn(4, 6); panX = 0f; panY = 0f; pinchScale = 1f }) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = ArcticWhite)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MidnightBg)
                        .border(1.dp, NavyHairline, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, z, _ ->
                                pinchScale = (pinchScale * z).coerceIn(1f, 3.5f)
                                panX += pan.x
                                panY += pan.y
                            }
                        }
                ) {
                    val wPx = constraints.maxWidth.toFloat()
                    val hPx = constraints.maxHeight.toFloat()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = pinchScale
                                scaleY = pinchScale
                                translationX = panX
                                translationY = panY
                            }
                    ) {
                        // Base tiles: CARTO Dark Matter
                        Column(modifier = Modifier.fillMaxSize()) {
                            for (r in 0 until gridSize) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    for (c in 0 until gridSize) {
                                        val tx = TileMath.wrapTileX(startTileX + c, zoom)
                                        val ty = startTileY + r
                                        AsyncImage(
                                            model = "https://basemaps.cartocdn.com/dark_all/$zoom/$tx/$ty@2x.png",
                                            contentDescription = "Base map tile",
                                            contentScale = ContentScale.FillBounds,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }

                        // Real RainViewer Radar or IR Satellite Tile Overlay
                        if ((activeLayer == WeatherMapLayer.RADAR || activeLayer == WeatherMapLayer.IR_SAT) &&
                            radarFeed != null && activeFrame != null
                        ) {
                            val colorScheme = if (activeLayer == WeatherMapLayer.RADAR) "2" else "0"
                            val options = if (activeLayer == WeatherMapLayer.RADAR) "1_1" else "0_0"
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(overlayOpacity)
                            ) {
                                for (r in 0 until gridSize) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    ) {
                                        for (c in 0 until gridSize) {
                                            val tx = TileMath.wrapTileX(startTileX + c, zoom)
                                            val ty = startTileY + r
                                            val overlayUrl = "${radarFeed.host}${activeFrame.path}/256/$zoom/$tx/$ty/$colorScheme/$options.png"
                                            AsyncImage(
                                                model = overlayUrl,
                                                contentDescription = "Weather overlay tile",
                                                contentScale = ContentScale.FillBounds,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Live Station Pins Overlay
                        if (activeLayer == WeatherMapLayer.STATIONS || activeLayer == WeatherMapLayer.RADAR) {
                            val minMercX = startTileX.toDouble()
                            val maxMercX = (startTileX + gridSize).toDouble()
                            val minMercY = startTileY.toDouble()
                            val maxMercY = (startTileY + gridSize).toDouble()
                            val density = androidx.compose.ui.platform.LocalDensity.current
                            val dotPx = with(density) { 10.dp.toPx() }
                            stations.filter { it.status != StationStatus.OFFLINE }.forEach { st ->
                                val tx = TileMath.lonToTileX(st.longitude, zoom)
                                val ty = TileMath.latToTileY(st.latitude, zoom)
                                val fx = ((tx - minMercX) / (maxMercX - minMercX)).toFloat()
                                val fy = ((ty - minMercY) / (maxMercY - minMercY)).toFloat()
                                if (fx in 0f..1f && fy in 0f..1f) {
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(
                                                    (fx * wPx - dotPx / 2f).roundToInt(),
                                                    (fy * hPx - dotPx / 2f).roundToInt()
                                                )
                                            }
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(StationStatusColor(st.status))
                                            .border(1.dp, MidnightBg, CircleShape)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "z=$zoom · © CARTO / OSM / RainViewer",
                        style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MidnightBg.copy(alpha = 0.72f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Frame timeline scrubber for Radar / IR Satellite
                if (frames.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.testTag("map_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause radar",
                                tint = CyanPrimary
                            )
                        }
                        Slider(
                            value = frameIdx.toFloat(),
                            onValueChange = {
                                isPlaying = false
                                frameIdx = it.toInt().coerceIn(0, (frames.size - 1).coerceAtLeast(0))
                            },
                            valueRange = 0f..(frames.size - 1).coerceAtLeast(1).toFloat(),
                            steps = (frames.size - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = CyanPrimary,
                                activeTrackColor = CyanPrimary,
                                inactiveTrackColor = NavyHairline
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Layer Opacity (${(overlayOpacity * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Slider(
                        value = overlayOpacity,
                        onValueChange = { overlayOpacity = it },
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(thumbColor = CyanPrimary, activeTrackColor = CyanPrimary),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        if (errorMessage != null && radarFeed == null) {
            item {
                DataNoticeBanner(
                    text = "RainViewer radar/IR feed unavailable: $errorMessage. Base map & station pins remain accessible.",
                    accentColor = AmberWarn
                )
            }
        }

        item {
            DataNoticeBanner(
                text = "Maps render genuine georeferenced Web Mercator tiles from CARTO & RainViewer. For EUMETSAT Meteosat-9 Natural/IR/WV/RGB products, open the Satellite tab."
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
