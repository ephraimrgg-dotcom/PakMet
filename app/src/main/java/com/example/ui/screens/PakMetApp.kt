package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.MainViewModel
import com.example.ui.theme.ArcticWhite
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NavyHairline
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SlateMuted

enum class PakMetTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    FORECAST(R.string.nav_forecast, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_forecast"),
    MODELS(R.string.nav_models, Icons.Rounded.Hub, Icons.Outlined.Hub, "nav_models"),
    STATIONS(R.string.nav_stations, Icons.Rounded.Sensors, Icons.Outlined.Sensors, "nav_stations"),
    SATELLITE(R.string.nav_satellite, Icons.Rounded.SatelliteAlt, Icons.Outlined.SatelliteAlt, "nav_satellite"),
    MAPS(R.string.nav_maps, Icons.Rounded.Map, Icons.Outlined.Map, "nav_maps"),
    ANALYSIS(R.string.nav_analysis, Icons.Rounded.Analytics, Icons.Outlined.Analytics, "nav_analysis")
}

@Composable
fun PakMetApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedLocations by viewModel.savedLocations.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(PakMetTab.HOME) }

    if (activeTab != PakMetTab.HOME) {
        BackHandler { activeTab = PakMetTab.HOME }
    }

    val isCurrentCitySaved = savedLocations.any { it.id == state.selectedCity.id }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF050B16), MidnightBg, Color(0xFF081426))
                )
            )
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                NavigationRail(
                    containerColor = NavySurface.copy(alpha = 0.94f),
                    contentColor = ArcticWhite,
                    modifier = Modifier
                        .fillMaxHeight()
                        .border(1.dp, NavyHairline)
                ) {
                    Spacer(Modifier.height(12.dp))
                    PakMetTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { activeTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = CyanPrimary,
                                selectedTextColor = CyanPrimary,
                                indicatorColor = CyanPrimary.copy(alpha = 0.16f),
                                unselectedIconColor = SlateMuted,
                                unselectedTextColor = SlateMuted
                            ),
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        PakMetTopBar(
                            cityName = state.selectedCity.name,
                            onOpenSearch = { viewModel.setSearchSheetOpen(true) },
                            onRefresh = { viewModel.refreshAll() }
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        PakMetScreenContent(
                            tab = activeTab,
                            state = state,
                            isSaved = isCurrentCitySaved,
                            viewModel = viewModel,
                            onSelectTab = { activeTab = it },
                            modifier = Modifier.widthIn(max = 860.dp)
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    PakMetTopBar(
                        cityName = state.selectedCity.name,
                        onOpenSearch = { viewModel.setSearchSheetOpen(true) },
                        onRefresh = { viewModel.refreshAll() },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                    )
                },
                bottomBar = {
                    PakMetBottomDock(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it }
                    )
                }
            ) { padding ->
                PakMetScreenContent(
                    tab = activeTab,
                    state = state,
                    isSaved = isCurrentCitySaved,
                    viewModel = viewModel,
                    onSelectTab = { activeTab = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }
        }
    }

    if (state.isSearchSheetOpen) {
        CitySearchSheet(
            query = state.searchQuery,
            searchResults = state.searchResults,
            savedLocations = savedLocations,
            selectedCityId = state.selectedCity.id,
            onQueryChange = { viewModel.onSearchQueryChange(it) },
            onSelectCity = { viewModel.selectCity(it) },
            onDismiss = { viewModel.setSearchSheetOpen(false) }
        )
    }
}

@Composable
private fun PakMetTopBar(
    cityName: String,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(NavySurface.copy(alpha = 0.72f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PAKMET",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = CyanPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "• $cityName",
                    style = MaterialTheme.typography.titleSmall.copy(color = ArcticWhite),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "PKT (UTC+5) · 9-Model Intelligence",
                style = MaterialTheme.typography.labelSmall
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("topbar_search_button")
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search_location),
                    tint = ArcticWhite
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("topbar_refresh_button")
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh_weather),
                    tint = CyanBright
                )
            }
        }
    }
}

@Composable
private fun PakMetBottomDock(
    activeTab: PakMetTab,
    onSelectTab: (PakMetTab) -> Unit
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavySurface.copy(alpha = 0.96f))
            .border(width = 1.dp, color = NavyHairline)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .horizontalScroll(scrollState)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PakMetTab.entries.forEach { tab ->
            val selected = activeTab == tab
            Column(
                modifier = Modifier
                    .width(62.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) CyanPrimary.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 8.dp, horizontal = 2.dp)
                    .testTag(tab.tag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                    tint = if (selected) CyanPrimary else SlateMuted,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(tab.labelRes),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (selected) CyanPrimary else SlateMuted,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PakMetScreenContent(
    tab: PakMetTab,
    state: com.example.ui.PakMetUiState,
    isSaved: Boolean,
    viewModel: MainViewModel,
    onSelectTab: (PakMetTab) -> Unit,
    modifier: Modifier = Modifier
) {
    when (tab) {
        PakMetTab.HOME -> HomeScreen(
            city = state.selectedCity,
            bundle = state.weatherBundle,
            stations = state.stations,
            isLoading = state.isWeatherLoading,
            errorMessage = state.weatherError,
            isSaved = isSaved,
            onToggleSave = { viewModel.toggleSavedCity(state.selectedCity) },
            onRetry = { viewModel.refreshCityWeather() },
            onNavigateTo = onSelectTab,
            onOpenCitySearch = { viewModel.setSearchSheetOpen(true) },
            modifier = modifier
        )
        PakMetTab.FORECAST -> ForecastScreen(
            bundle = state.weatherBundle,
            isLoading = state.isWeatherLoading,
            errorMessage = state.weatherError,
            onRetry = { viewModel.refreshCityWeather() },
            modifier = modifier
        )
        PakMetTab.MODELS -> ModelsScreen(
            bundle = state.weatherBundle,
            isLoading = state.isWeatherLoading,
            errorMessage = state.weatherError,
            onRetry = { viewModel.refreshCityWeather() },
            modifier = modifier
        )
        PakMetTab.STATIONS -> StationsScreen(
            stations = state.stations,
            isLoading = state.isStationsLoading,
            errorMessage = state.stationsError,
            lastFetchedMillis = state.stationsLastFetchedMillis,
            onRefresh = { viewModel.refreshStations() },
            modifier = modifier
        )
        PakMetTab.SATELLITE -> SatelliteScreen(
            feedState = state.satelliteState,
            wideRegionView = state.satelliteWideView,
            onSelectProduct = { viewModel.loadSatelliteProduct(it, state.satelliteWideView) },
            onToggleRegionScope = { wide -> viewModel.loadSatelliteProduct(state.satelliteState.product, wide) },
            onRefresh = { viewModel.loadSatelliteProduct(state.satelliteState.product, state.satelliteWideView, forceRefresh = true) },
            modifier = modifier
        )
        PakMetTab.MAPS -> MapsScreen(
            radarFeed = state.radarFeed,
            stations = state.stations,
            isLoading = state.isRadarLoading,
            errorMessage = state.radarError,
            onRefresh = { viewModel.refreshRadar() },
            modifier = modifier
        )
        PakMetTab.ANALYSIS -> AnalysisScreen(
            city = state.selectedCity,
            profile = state.upperAirProfile,
            isLoading = state.isUpperAirLoading,
            errorMessage = state.upperAirError,
            onRetry = { viewModel.refreshUpperAir() },
            modifier = modifier
        )
    }
}
