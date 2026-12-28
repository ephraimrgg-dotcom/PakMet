package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PakistanLocations
import com.example.data.local.PakMetDatabase
import com.example.data.repository.WeatherRepository
import com.example.domain.CityLocation
import com.example.domain.CityWeatherBundle
import com.example.domain.RadarFeedData
import com.example.domain.SatelliteFeedState
import com.example.domain.SatelliteProduct
import com.example.domain.StationObservation
import com.example.domain.UpperAirProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PakMetUiState(
    val selectedCity: CityLocation = PakistanLocations.DEFAULT_CITY,
    val weatherBundle: CityWeatherBundle? = null,
    val isWeatherLoading: Boolean = false,
    val weatherError: String? = null,

    val stations: List<StationObservation> = emptyList(),
    val isStationsLoading: Boolean = false,
    val stationsError: String? = null,
    val stationsLastFetchedMillis: Long? = null,

    val upperAirProfile: UpperAirProfile? = null,
    val isUpperAirLoading: Boolean = false,
    val upperAirError: String? = null,

    val radarFeed: RadarFeedData? = null,
    val isRadarLoading: Boolean = false,
    val radarError: String? = null,

    val satelliteState: SatelliteFeedState = SatelliteFeedState(SatelliteProduct.IR_108),
    val satelliteWideView: Boolean = true,

    val searchQuery: String = "",
    val searchResults: List<CityLocation> = PakistanLocations.ALL,
    val isSearchSheetOpen: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = PakMetDatabase.getInstance(application)
    private val repository = WeatherRepository(database.weatherDao())

    private val _uiState = MutableStateFlow(PakMetUiState())
    val uiState: StateFlow<PakMetUiState> = _uiState.asStateFlow()

    val savedLocations: StateFlow<List<CityLocation>> = repository.savedLocations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var searchJob: Job? = null
    private var autoRefreshJob: Job? = null

    init {
        loadInitialData()
        startPeriodicRefresh()
    }

    private fun loadInitialData() {
        val city = _uiState.value.selectedCity
        viewModelScope.launch {
            val cached = repository.getCachedCityBundle(city.id)
            if (cached != null) {
                _uiState.update { it.copy(weatherBundle = cached) }
            }
            refreshCityWeather(city)
        }
        refreshStations()
        refreshUpperAir(city)
        refreshRadar()
        loadSatelliteProduct(SatelliteProduct.IR_108, wideView = true, forceRefresh = false)
    }

    /**
     * Gentle background refresh every 15 minutes while ViewModel is active.
     */
    private fun startPeriodicRefresh() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            while (true) {
                delay(15 * 60_000L)
                val city = _uiState.value.selectedCity
                refreshCityWeather(city)
                refreshStations()
                refreshRadar()
            }
        }
    }

    fun selectCity(city: CityLocation) {
        _uiState.update {
            it.copy(
                selectedCity = city,
                weatherBundle = null,
                weatherError = null,
                upperAirProfile = null,
                upperAirError = null
            )
        }
        viewModelScope.launch {
            val cached = repository.getCachedCityBundle(city.id)
            if (cached != null) {
                _uiState.update { it.copy(weatherBundle = cached) }
            }
            refreshCityWeather(city)
        }
        refreshUpperAir(city)
    }

    fun refreshAll() {
        val state = _uiState.value
        refreshCityWeather(state.selectedCity)
        refreshStations()
        refreshUpperAir(state.selectedCity)
        refreshRadar()
        loadSatelliteProduct(state.satelliteState.product, state.satelliteWideView, forceRefresh = true)
    }

    fun refreshCityWeather(city: CityLocation = _uiState.value.selectedCity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWeatherLoading = true, weatherError = null) }
            repository.fetchCityWeather9Models(city)
                .onSuccess { bundle ->
                    _uiState.update {
                        it.copy(
                            weatherBundle = bundle,
                            isWeatherLoading = false,
                            weatherError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isWeatherLoading = false,
                            weatherError = err.message ?: "Unable to fetch forecast models."
                        )
                    }
                }
        }
    }

    fun refreshStations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isStationsLoading = true, stationsError = null) }
            repository.fetchLiveStations()
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            stations = list,
                            isStationsLoading = false,
                            stationsLastFetchedMillis = System.currentTimeMillis()
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isStationsLoading = false,
                            stationsError = err.message ?: "Unable to reach METAR observation server."
                        )
                    }
                }
        }
    }

    fun refreshUpperAir(city: CityLocation = _uiState.value.selectedCity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpperAirLoading = true, upperAirError = null) }
            repository.fetchUpperAirProfile(city)
                .onSuccess { profile ->
                    _uiState.update { it.copy(upperAirProfile = profile, isUpperAirLoading = false) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isUpperAirLoading = false,
                            upperAirError = err.message ?: "Upper-air sounding unavailable."
                        )
                    }
                }
        }
    }

    fun refreshRadar() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRadarLoading = true, radarError = null) }
            repository.fetchRainViewerFeed()
                .onSuccess { feed ->
                    _uiState.update { it.copy(radarFeed = feed, isRadarLoading = false) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRadarLoading = false,
                            radarError = err.message ?: "RainViewer radar unavailable."
                        )
                    }
                }
        }
    }

    fun loadSatelliteProduct(
        product: SatelliteProduct = _uiState.value.satelliteState.product,
        wideView: Boolean = _uiState.value.satelliteWideView,
        forceRefresh: Boolean = false
    ) {
        _uiState.update {
            it.copy(
                satelliteWideView = wideView,
                satelliteState = SatelliteFeedState(product = product, isLoading = true)
            )
        }
        viewModelScope.launch {
            val state = repository.fetchMeteosatProduct(product, wideView, forceRefresh)
            _uiState.update { it.copy(satelliteState = state) }
        }
    }

    fun toggleSavedCity(city: CityLocation) {
        val currentlySaved = savedLocations.value.any { it.id == city.id }
        viewModelScope.launch {
            repository.toggleSavedLocation(city, currentlySaved)
        }
    }

    fun setSearchSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isSearchSheetOpen = open) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (query.isBlank()) {
                _uiState.update { it.copy(searchResults = PakistanLocations.ALL) }
                return@launch
            }
            delay(250L)
            val results = repository.searchPakistanCities(query)
            _uiState.update { it.copy(searchResults = results) }
        }
    }
}
