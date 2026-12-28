package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.core.TimeUtils
import com.example.domain.SatelliteFeedState
import com.example.domain.SatelliteProduct
import com.example.ui.components.DataNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArcticWhite
import com.example.ui.theme.CoralOutlier
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NavyHairline
import com.example.ui.theme.SlateMuted
import kotlinx.coroutines.delay

@Composable
fun SatelliteScreen(
    feedState: SatelliteFeedState,
    wideRegionView: Boolean,
    onSelectProduct: (SatelliteProduct) -> Unit,
    onToggleRegionScope: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var frameIndex by remember(feedState.frames) {
        mutableIntStateOf((feedState.frames.size - 1).coerceAtLeast(0))
    }
    var isPlaying by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, feedState.frames.size) {
        while (isPlaying && feedState.frames.size > 1) {
            delay(850L)
            frameIndex = (frameIndex + 1) % feedState.frames.size
        }
    }

    val currentFrame = feedState.frames.getOrNull(frameIndex)

    if (isFullScreen) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MidnightBg)
        ) {
            SatelliteImageViewport(
                imageUrl = currentFrame?.imageUrl,
                isLoading = feedState.isLoading,
                errorMessage = feedState.errorMessage,
                scale = scale,
                offsetX = offsetX,
                offsetY = offsetY,
                onGesture = { zoom, panX, panY ->
                    scale = (scale * zoom).coerceIn(1f, 5f)
                    if (scale > 1f) {
                        offsetX += panX
                        offsetY += panY
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MidnightBg.copy(alpha = 0.78f))
                    .border(1.dp, NavyHairline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                currentFrame?.let {
                    Text(
                        text = TimeUtils.formatPktDateTime(it.timestampMillis),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                IconButton(onClick = { isFullScreen = false }) {
                    Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit full screen", tint = ArcticWhite)
                }
            }
        }
        return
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
                    Text("Meteosat-9 Satellite", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "EUMETSAT Indian Ocean Data Coverage (IODC)",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_satellite_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh satellite", tint = CyanPrimary)
                }
            }
        }

        // Product selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SatelliteProduct.entries) { prod ->
                    FilterChip(
                        selected = feedState.product == prod,
                        onClick = {
                            isPlaying = false
                            scale = 1f; offsetX = 0f; offsetY = 0f
                            onSelectProduct(prod)
                        },
                        label = { Text(prod.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = CyanPrimary
                        ),
                        modifier = Modifier.testTag("sat_product_${prod.id}")
                    )
                }
            }
        }

        // Region scope pills (Pakistan Focus vs Wide Region incl. Arabian Sea, Bay of Bengal, Iran, Afghanistan, India, Central Asia)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = wideRegionView,
                    onClick = { onToggleRegionScope(true) },
                    label = { Text("South Asia & Seas") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldLive.copy(alpha = 0.18f),
                        selectedLabelColor = EmeraldLive
                    )
                )
                FilterChip(
                    selected = !wideRegionView,
                    onClick = { onToggleRegionScope(false) },
                    label = { Text("Pakistan Focus") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldLive.copy(alpha = 0.18f),
                        selectedLabelColor = EmeraldLive
                    )
                )
            }
        }

        // Main Georeferenced Viewer Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = if (feedState.sourceAvailable) "EUMETSAT LIVE WMS" else "SERVICE UNAVAILABLE",
                        accentColor = if (feedState.sourceAvailable) EmeraldLive else CoralOutlier
                    )
                    IconButton(
                        onClick = { isFullScreen = true },
                        modifier = Modifier.testTag("sat_fullscreen_button")
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "Full screen", tint = ArcticWhite)
                    }
                }

                Spacer(Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MidnightBg)
                        .border(1.dp, NavyHairline, RoundedCornerShape(14.dp))
                ) {
                    SatelliteImageViewport(
                        imageUrl = currentFrame?.imageUrl,
                        isLoading = feedState.isLoading,
                        errorMessage = feedState.errorMessage,
                        scale = scale,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        onGesture = { zoom, panX, panY ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offsetX += panX
                                offsetY += panY
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Georeference label overlay
                    Text(
                        text = if (wideRegionView) "6°N–44°N · 46°E–96°E (EPSG:4326)" else "21°N–39°N · 58°E–80°E (EPSG:4326)",
                        style = MaterialTheme.typography.labelSmall.copy(color = ArcticWhite),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MidnightBg.copy(alpha = 0.72f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Real timestamp & animation controls
                if (feedState.frames.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.testTag("sat_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = CyanPrimary
                            )
                        }
                        Slider(
                            value = frameIndex.toFloat(),
                            onValueChange = {
                                isPlaying = false
                                frameIndex = it.toInt().coerceIn(0, (feedState.frames.size - 1).coerceAtLeast(0))
                            },
                            valueRange = 0f..(feedState.frames.size - 1).coerceAtLeast(1).toFloat(),
                            steps = (feedState.frames.size - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = CyanPrimary,
                                activeTrackColor = CyanPrimary,
                                inactiveTrackColor = NavyHairline
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = currentFrame?.let { "Frame: ${TimeUtils.formatPktDateTime(it.timestampMillis)}" } ?: "--",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${frameIndex + 1}/${feedState.frames.size}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.SatelliteAlt, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                    Text(feedState.product.label, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(feedState.product.description, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "WMS Layer: ${feedState.product.eumetsatLayer} • Coverage: Pakistan, Northern India, Arabian Sea, Bay of Bengal, Afghanistan, Iran, Central Asia",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        item {
            DataNoticeBanner(
                text = stringResource(R.string.satellite_disclaimer),
                accentColor = if (feedState.sourceAvailable) CyanPrimary else AmberWarn
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SatelliteImageViewport(
    imageUrl: String?,
    isLoading: Boolean,
    errorMessage: String?,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    onGesture: (zoom: Float, panX: Float, panY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                onGesture(zoom, pan.x, pan.y)
            }
        },
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoading -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = CyanPrimary)
                    Text("Connecting to EUMETSAT EUMETView WMS...", style = MaterialTheme.typography.bodySmall)
                }
            }
            imageUrl != null -> {
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = stringResource(R.string.cd_satellite_image),
                    contentScale = ContentScale.Fit,
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CyanPrimary)
                        }
                    },
                    error = {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "Meteosat-9 frame failed to load",
                                style = MaterialTheme.typography.titleSmall,
                                color = CoralOutlier
                            )
                            Text(
                                "EUMETSAT WMS did not return an image for this timestamp/region. No dummy imagery is substituted.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )
            }
            else -> {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Live Meteosat-9 imagery unavailable",
                        style = MaterialTheme.typography.titleSmall,
                        color = AmberWarn
                    )
                    Text(
                        text = errorMessage ?: "EUMETSAT WMS could not be reached. No placeholder satellite photo is shown.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        }
    }
}
