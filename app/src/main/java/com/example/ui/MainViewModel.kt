package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SkyPulseApp
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.domain.calc.AstronomyCalculator
import com.example.domain.calc.GardenAdvisorCalculator
import com.example.domain.calc.MeteorologyCalculator
import com.example.domain.calc.PerformanceHelper
import com.example.domain.calc.RuntimePerformanceProfile
import com.example.domain.calc.TripPlannerCalculator
import com.example.domain.model.*
import com.example.ui.theme.ThemeAppearance
import com.example.widget.SkyPulseWidgetUpdater
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class UiState<out T> {
    data object Idle : UiState<Nothing>()
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SkyPulseApp
    val container = app.container

    val preferences: StateFlow<UserPreferences> = container.preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val savedLocations: StateFlow<List<SavedLocation>> = container.locationRepository.savedLocationsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchHistory: StateFlow<List<SearchLocationResult>> = container.locationRepository.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeLocation = MutableStateFlow<SavedLocation?>(null)
    val activeLocation: StateFlow<SavedLocation?> = _activeLocation.asStateFlow()

    private val _weatherState = MutableStateFlow<UiState<WeatherBundle>>(UiState.Loading)
    val weatherState: StateFlow<UiState<WeatherBundle>> = _weatherState.asStateFlow()

    private val _aqiState = MutableStateFlow<UiState<AirQualityData>>(UiState.Idle)
    val aqiState: StateFlow<UiState<AirQualityData>> = _aqiState.asStateFlow()

    private val _astronomyExploreEpochMs = MutableStateFlow<Long?>(null)
    val astronomyExploreEpochMs: StateFlow<Long?> = _astronomyExploreEpochMs.asStateFlow()

    private val _astronomyState = MutableStateFlow<AstronomySnapshot?>(null)
    val astronomyState: StateFlow<AstronomySnapshot?> = _astronomyState.asStateFlow()

    private val _alertsState = MutableStateFlow<UiState<AlertsAndDisastersBundle>>(UiState.Idle)
    val alertsState: StateFlow<UiState<AlertsAndDisastersBundle>> = _alertsState.asStateFlow()

    private val _radarTimeline = MutableStateFlow<RadarTimeline?>(null)
    val radarTimeline: StateFlow<RadarTimeline?> = _radarTimeline.asStateFlow()

    private val _comparisonState = MutableStateFlow<UiState<List<ProviderComparisonEntry>>>(UiState.Idle)
    val comparisonState: StateFlow<UiState<List<ProviderComparisonEntry>>> = _comparisonState.asStateFlow()

    private val _pingResultsState = MutableStateFlow<UiState<List<ProviderPingResult>>>(UiState.Idle)
    val pingResultsState: StateFlow<UiState<List<ProviderPingResult>>> = _pingResultsState.asStateFlow()

    private val _newsState = MutableStateFlow<List<WeatherNewsArticle>>(emptyList())
    val newsState: StateFlow<List<WeatherNewsArticle>> = _newsState.asStateFlow()

    private val _isLoadingNews = MutableStateFlow(false)
    val isLoadingNews: StateFlow<Boolean> = _isLoadingNews.asStateFlow()

    val customRssFeeds: StateFlow<List<NewsFeedSource>> = container.weatherRepository.observeCustomRssFeeds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val astronomyReminders: StateFlow<List<AstronomyReminderState>> = container.weatherRepository.observeAstronomyReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _modelComparisonState = MutableStateFlow<UiState<ModelComparisonResult>>(UiState.Idle)
    val modelComparisonState: StateFlow<UiState<ModelComparisonResult>> = _modelComparisonState.asStateFlow()

    private val _marineState = MutableStateFlow<UiState<MarineWeatherData>>(UiState.Idle)
    val marineState: StateFlow<UiState<MarineWeatherData>> = _marineState.asStateFlow()

    private val _aviationState = MutableStateFlow<UiState<AviationMetarData>>(UiState.Idle)
    val aviationState: StateFlow<UiState<AviationMetarData>> = _aviationState.asStateFlow()

    private val _spaceWeatherState = MutableStateFlow<UiState<SpaceWeatherData>>(UiState.Idle)
    val spaceWeatherState: StateFlow<UiState<SpaceWeatherData>> = _spaceWeatherState.asStateFlow()

    val tripPlans: StateFlow<List<SavedTripPlan>> = container.weatherRepository.observeTripPlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<WeatherNote>> = container.weatherRepository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarms: StateFlow<List<AlarmItem>> = container.weatherRepository.observeAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cacheStats = MutableStateFlow(CacheStats(payloadCount = 0, totalBytes = 0L))
    val cacheStats: StateFlow<CacheStats> = _cacheStats.asStateFlow()

    private val _calendarPublicHolidays = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    val calendarPublicHolidays: StateFlow<List<CalendarEventItem>> = _calendarPublicHolidays.asStateFlow()

    private val _isRefreshingCalendar = MutableStateFlow(false)
    val isRefreshingCalendar: StateFlow<Boolean> = _isRefreshingCalendar.asStateFlow()

    val runtimePerformance: StateFlow<RuntimePerformanceProfile> = preferences
        .map {
            PerformanceHelper.resolveProfile(
                context = app,
                mode = it.performanceMode,
                requestedAnim = it.animationLevel,
                batterySaverEnabled = it.batterySaverEnabled,
                autoBatterySaverOnLowBattery = it.autoBatterySaverOnLowBattery
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            PerformanceHelper.resolveProfile(app, PerformanceMode.AUTO, AnimationLevel.FULL)
        )

    private val _searchResults = MutableStateFlow<List<SearchLocationResult>>(emptyList())
    val searchResults: StateFlow<List<SearchLocationResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _selectedDay = MutableStateFlow<DailyForecast?>(null)
    val selectedDay: StateFlow<DailyForecast?> = _selectedDay.asStateFlow()

    private val _selectedHour = MutableStateFlow<HourlyForecast?>(null)
    val selectedHour: StateFlow<HourlyForecast?> = _selectedHour.asStateFlow()

    private val _selectedAlert = MutableStateFlow<WeatherAlert?>(null)
    val selectedAlert: StateFlow<WeatherAlert?> = _selectedAlert.asStateFlow()

    private val _mapFocusCoords = MutableStateFlow<Pair<Double, Double>?>(null)
    val mapFocusCoords: StateFlow<Pair<Double, Double>?> = _mapFocusCoords.asStateFlow()

    private val _pointWeatherPreview = MutableStateFlow<String?>(null)
    val pointWeatherPreview: StateFlow<String?> = _pointWeatherPreview.asStateFlow()

    val isSoundPlaying: StateFlow<Boolean> = container.soundEngine.isPlaying
    val activeSound: StateFlow<AmbientSoundType> = container.soundEngine.activeSound
    val soundStatusMessage: StateFlow<String?> = container.soundEngine.statusMessage
    val isSosWhistlePlaying: StateFlow<Boolean> = container.soundEngine.isSosWhistlePlaying

    val lifestyleSafetyReport: StateFlow<LifestyleSafetyReport?> = combine(
        _weatherState,
        _aqiState,
        _alertsState,
        preferences
    ) { w, a, al, p ->
        val bundle = (w as? UiState.Success)?.data ?: return@combine null
        val aqi = (a as? UiState.Success)?.data
        val alerts = (al as? UiState.Success)?.data?.alerts.orEmpty()
        MeteorologyCalculator.buildLifestyleSafetyReport(bundle, aqi, alerts, p.temperatureUnit)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val gardenAdvice: StateFlow<GardenWeatherAdvice?> = combine(
        _activeLocation,
        _weatherState
    ) { loc, w ->
        val targetLoc = loc ?: return@combine null
        val bundle = (w as? UiState.Success)?.data
        GardenAdvisorCalculator.evaluate(targetLoc, bundle)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            container.locationRepository.ensureInitialLocations()
            val locs = container.locationRepository.savedLocationsFlow.first { it.isNotEmpty() }
            val def = locs.firstOrNull { it.isDefault } ?: locs.first()
            selectLocation(def, forceRefresh = false)
        }
    }

    fun selectLocation(location: SavedLocation, forceRefresh: Boolean = false) {
        _activeLocation.value = location
        _mapFocusCoords.value = location.latitude to location.longitude
        val cloudPct = (_weatherState.value as? UiState.Success)?.data?.current?.cloudCoverPercent
        _astronomyState.value = AstronomyCalculator.calculate(
            location.latitude,
            location.longitude,
            location.timezoneId,
            epochMs = _astronomyExploreEpochMs.value ?: System.currentTimeMillis(),
            cloudCoverPercent = cloudPct
        )
        viewModelScope.launch {
            container.locationRepository.setDefaultLocation(location.id)
            refreshWeatherInternal(location, forceRefresh)
        }
    }

    fun refreshWeather() {
        val loc = _activeLocation.value ?: return
        viewModelScope.launch {
            refreshWeatherInternal(loc, forceRefresh = true)
            loadAqi(forceRefresh = true)
            loadAlertsAndDisasters()
        }
    }

    private suspend fun refreshWeatherInternal(location: SavedLocation, forceRefresh: Boolean) {
        _weatherState.value = UiState.Loading
        val prefs = preferences.value
        val res = container.weatherRepository.getWeather(location, prefs, forceRefresh)
        res.fold(
            onSuccess = { bundle ->
                _weatherState.value = UiState.Success(bundle)
                _astronomyState.value = AstronomyCalculator.calculate(
                    location.latitude,
                    location.longitude,
                    location.timezoneId,
                    epochMs = _astronomyExploreEpochMs.value ?: System.currentTimeMillis(),
                    cloudCoverPercent = bundle.current.cloudCoverPercent
                )
                val aqiRes = container.weatherRepository.getAirQuality(location, forceRefresh = false)
                aqiRes.getOrNull()?.let { aqi ->
                    _aqiState.value = UiState.Success(aqi)
                    SkyPulseWidgetUpdater.updateAllWidgets(
                        context = app,
                        weather = bundle,
                        aqi = aqi,
                        alerts = (alertsState.value as? UiState.Success)?.data?.alerts.orEmpty(),
                        unit = prefs.temperatureUnit
                    )
                    syncOngoingNotification(
                        prefs = prefs,
                        weather = bundle,
                        aqi = aqi,
                        alerts = (alertsState.value as? UiState.Success)?.data?.alerts.orEmpty()
                    )
                } ?: run {
                    SkyPulseWidgetUpdater.updateAllWidgets(
                        context = app,
                        weather = bundle,
                        aqi = null,
                        alerts = emptyList(),
                        unit = prefs.temperatureUnit
                    )
                    syncOngoingNotification(
                        prefs = prefs,
                        weather = bundle,
                        aqi = null,
                        alerts = (alertsState.value as? UiState.Success)?.data?.alerts.orEmpty()
                    )
                }
            },
            onFailure = { err ->
                _weatherState.value = UiState.Error(err.message ?: "Unable to fetch weather")
            }
        )
    }

    fun loadAqi(forceRefresh: Boolean = false) {
        val loc = _activeLocation.value ?: return
        if (!forceRefresh && _aqiState.value is UiState.Success) return
        viewModelScope.launch {
            _aqiState.value = UiState.Loading
            container.weatherRepository.getAirQuality(loc, forceRefresh).fold(
                onSuccess = { _aqiState.value = UiState.Success(it) },
                onFailure = { _aqiState.value = UiState.Error(it.message ?: "AQI unavailable") }
            )
        }
    }

    fun refreshAstronomy() {
        val loc = _activeLocation.value ?: return
        val cloudPct = (_weatherState.value as? UiState.Success)?.data?.current?.cloudCoverPercent
        val epochMs = _astronomyExploreEpochMs.value ?: System.currentTimeMillis()
        val base = AstronomyCalculator.calculate(
            loc.latitude,
            loc.longitude,
            loc.timezoneId,
            epochMs = epochMs,
            cloudCoverPercent = cloudPct
        )
        _astronomyState.value = base
        val keys = preferences.value.personalKeys
        if (keys.astronomyCustomEndpoint.isNotBlank()) {
            viewModelScope.launch {
                val extraEvents = container.weatherRepository.fetchCustomAstronomyEvents(keys)
                if (extraEvents.isNotEmpty()) {
                    val cur = _astronomyState.value ?: base
                    _astronomyState.value = cur.copy(
                        events = (cur.events + extraEvents).distinctBy { it.id }
                    )
                }
            }
        }
    }

    fun setAstronomyExploreTime(epochMs: Long?) {
        _astronomyExploreEpochMs.value = epochMs
        refreshAstronomy()
    }

    fun shiftAstronomyHours(deltaHours: Int) {
        val current = _astronomyExploreEpochMs.value ?: System.currentTimeMillis()
        setAstronomyExploreTime(current + deltaHours * 3600L * 1000L)
    }

    fun toggleAstronomyReminder(event: AstronomyEventInfo, enabled: Boolean) {
        viewModelScope.launch {
            container.weatherRepository.toggleAstronomyReminder(event, enabled)
        }
    }

    fun sendAstronomyTestNotification(event: AstronomyEventInfo) {
        viewModelScope.launch {
            container.notificationHelper.dispatchAstronomyReminderNotification(
                eventId = "test_${event.id.ifBlank { event.title }}",
                title = "Astronomy Alert: ${event.title}",
                body = "${event.dateStr} · ${event.description}",
                dedupeKey = null
            )
        }
    }

    fun loadAlertsAndDisasters() {
        val loc = _activeLocation.value ?: return
        val weather = (_weatherState.value as? UiState.Success)?.data
        val aqi = (_aqiState.value as? UiState.Success)?.data
        val prefs = preferences.value
        viewModelScope.launch {
            _alertsState.value = UiState.Loading
            val bundle = container.disasterAlertRepository.loadAlertsAndDisasters(
                location = loc,
                weatherBundle = weather,
                customBmdFeedUrl = prefs.personalKeys.bmdCustomFeedUrl,
                personalKeys = prefs.personalKeys,
                aqi = aqi
            )
            _alertsState.value = UiState.Success(bundle)
            if (weather != null) {
                val aqi = (_aqiState.value as? UiState.Success)?.data
                syncOngoingNotification(prefs, weather, aqi, bundle.alerts)
                container.notificationHelper.evaluateAndDispatchAlerts(
                    settings = prefs.notificationSettings,
                    weather = weather,
                    aqi = aqi,
                    alerts = bundle.alerts,
                    disasters = bundle.disasters,
                    unit = prefs.temperatureUnit
                )
            }
        }
    }

    fun loadRadarTimeline() {
        val customHost = preferences.value.personalKeys.customRainViewerHost
        viewModelScope.launch {
            container.weatherRepository.getRadarTimeline(customHost).onSuccess {
                _radarTimeline.value = it
            }
        }
    }

    fun loadProviderComparison() {
        val loc = _activeLocation.value ?: return
        viewModelScope.launch {
            _comparisonState.value = UiState.Loading
            val entries = container.weatherRepository.compareAllProviders(loc, preferences.value)
            _comparisonState.value = UiState.Success(entries)
        }
    }

    fun runApiPingTest() {
        val loc = _activeLocation.value ?: return
        viewModelScope.launch {
            _pingResultsState.value = UiState.Loading
            val results = container.weatherRepository.pingAllEndpoints(loc, preferences.value)
            _pingResultsState.value = UiState.Success(results)
        }
    }

    fun loadWeatherNews(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoadingNews.value = true
            val prefs = preferences.value
            val list = container.weatherRepository.loadWeatherNews(
                language = prefs.language,
                forceRefresh = forceRefresh,
                personalKeys = prefs.personalKeys,
                location = _activeLocation.value
            )
            _newsState.value = list
            _isLoadingNews.value = false
        }
    }

    fun addCustomRssFeed(title: String, url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            container.weatherRepository.addCustomRssFeed(title, url)
            loadWeatherNews(forceRefresh = true)
        }
    }

    fun deleteCustomRssFeed(id: String) {
        viewModelScope.launch {
            container.weatherRepository.deleteCustomRssFeed(id)
            loadWeatherNews(forceRefresh = true)
        }
    }

    fun loadModelComparison() {
        val loc = _activeLocation.value ?: return
        viewModelScope.launch {
            _modelComparisonState.value = UiState.Loading
            container.extendedWeatherService.fetchModelComparison(loc.latitude, loc.longitude).fold(
                onSuccess = { _modelComparisonState.value = UiState.Success(it) },
                onFailure = { _modelComparisonState.value = UiState.Error(it.message ?: "Model comparison unavailable") }
            )
        }
    }

    fun loadMarineWeather() {
        val loc = _activeLocation.value ?: return
        val cur = (_weatherState.value as? UiState.Success)?.data?.current
        viewModelScope.launch {
            _marineState.value = UiState.Loading
            container.extendedWeatherService.fetchMarineWeather(
                loc.latitude, loc.longitude, cur?.windSpeedKmh, cur?.windGustKmh, cur?.pressureHpa
            ).fold(
                onSuccess = { _marineState.value = UiState.Success(it) },
                onFailure = { _marineState.value = UiState.Error(it.message ?: "Marine data unavailable") }
            )
        }
    }

    fun searchAviationAirport(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _aviationState.value = UiState.Loading
            container.extendedWeatherService.fetchAviationWeather(query).fold(
                onSuccess = { _aviationState.value = UiState.Success(it) },
                onFailure = { _aviationState.value = UiState.Error(it.message ?: "METAR unavailable") }
            )
        }
    }

    fun loadSpaceWeather() {
        viewModelScope.launch {
            _spaceWeatherState.value = UiState.Loading
            container.extendedWeatherService.fetchSpaceWeather().fold(
                onSuccess = { _spaceWeatherState.value = UiState.Success(it) },
                onFailure = { _spaceWeatherState.value = UiState.Error(it.message ?: "Space weather unavailable") }
            )
        }
    }

    fun evaluateTripDay(
        day: DailyForecast,
        activityType: TripActivityType,
        timeWindow: EventTimeWindow
    ): TripEvaluation? {
        val bundle = (_weatherState.value as? UiState.Success)?.data ?: return null
        val aqi = (_aqiState.value as? UiState.Success)?.data
        val alerts = (_alertsState.value as? UiState.Success)?.data?.alerts.orEmpty()
        return TripPlannerCalculator.evaluateDay(
            bundle = bundle,
            day = day,
            activityType = activityType,
            timeWindow = timeWindow,
            aqi = aqi,
            alerts = alerts,
            unit = preferences.value.temperatureUnit
        )
    }

    fun saveTripPlan(title: String, evaluation: TripEvaluation) {
        val loc = _activeLocation.value ?: return
        val plan = SavedTripPlan(
            id = "trip_${evaluation.isoDate}_${System.currentTimeMillis()}",
            title = title.ifBlank { "${evaluation.activityType.label} · ${loc.name}" },
            locationName = loc.name,
            latitude = loc.latitude,
            longitude = loc.longitude,
            isoDate = evaluation.isoDate,
            activityType = evaluation.activityType,
            timeWindow = evaluation.timeWindow,
            lastScore = evaluation.score,
            lastVerdict = evaluation.verdict,
            createdEpochMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            container.weatherRepository.saveTripPlan(plan)
        }
    }

    fun deleteTripPlan(id: String) {
        viewModelScope.launch { container.weatherRepository.deleteTripPlan(id) }
    }

    fun searchCities(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                _searchResults.value = emptyList()
                return@launch
            }
            _isSearching.value = true
            _searchResults.value = container.locationRepository.searchCities(query, preferences.value.personalKeys)
            _isSearching.value = false
        }
    }

    fun addAndSelectLocation(result: SearchLocationResult) {
        viewModelScope.launch {
            val saved = container.locationRepository.saveLocation(result, makeDefault = true)
            _searchResults.value = emptyList()
            selectLocation(saved, forceRefresh = true)
        }
    }

    fun requestGpsLocation(onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val gps = container.locationRepository.fetchCurrentGpsLocation()
            if (gps != null) {
                selectLocation(gps, forceRefresh = true)
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun renameLocation(id: String, name: String) {
        viewModelScope.launch { container.locationRepository.renameLocation(id, name) }
    }

    fun deleteLocation(id: String) {
        viewModelScope.launch { container.locationRepository.deleteLocation(id) }
    }

    fun moveLocation(id: String, dir: Int) {
        viewModelScope.launch { container.locationRepository.moveLocation(id, dir) }
    }

    fun inspectMapPoint(lat: Double, lon: Double) {
        _mapFocusCoords.value = lat to lon
        viewModelScope.launch {
            val p = preferences.value
            val coordText = com.example.domain.calc.GeoUtils.formatCoordinates(lat, lon, p.coordinateFormat)
            _pointWeatherPreview.value = "Inspecting $coordText..."
            val res = container.openMeteoProvider.fetchWeather(lat, lon, "UTC", null)
            _pointWeatherPreview.value = when (res) {
                is com.example.data.remote.ProviderResult.Success -> {
                    val c = res.snapshot.current
                    val temp = com.example.domain.calc.GeoUtils.formatTemperature(c.temperatureC, p.temperatureUnit)
                    val wind = com.example.domain.calc.GeoUtils.formatWind(c.windSpeedKmh, p.windUnit)
                    "Point $coordText: $temp · ${c.conditionLabel} · Wind $wind · RH ${c.humidityPercent ?: "--"}%"
                }
                else -> "Point $coordText (weather lookup unavailable offline)"
            }
        }
    }

    fun saveMapPointAsLocation(lat: Double, lon: Double) {
        addAndSelectLocation(
            SearchLocationResult(
                name = "Map (${String.format(java.util.Locale.US, "%.2f, %.2f", lat, lon)})",
                region = "Map Selection",
                country = "",
                countryCode = "",
                latitude = lat,
                longitude = lon,
                timezoneId = "UTC"
            )
        )
    }

    fun selectDay(day: DailyForecast?) { _selectedDay.value = day }
    fun selectHour(hour: HourlyForecast?) { _selectedHour.value = hour }
    fun selectAlert(alert: WeatherAlert?) { _selectedAlert.value = alert }
    fun focusMapOn(lat: Double, lon: Double) { _mapFocusCoords.value = lat to lon }

    fun toggleAmbientSound(type: AmbientSoundType) {
        val prefs = preferences.value
        if (container.soundEngine.isPlaying.value && container.soundEngine.activeSound.value == type) {
            container.soundEngine.stop()
            viewModelScope.launch { container.preferencesManager.updateAmbientSettings(AmbientSoundType.NONE, prefs.ambientVolume, prefs.ambientAutoStopMinutes) }
        } else {
            if (type == AmbientSoundType.NONE) {
                container.soundEngine.stop()
            } else {
                container.soundEngine.start(
                    type = type,
                    volume = prefs.ambientVolume,
                    autoStopMinutes = prefs.ambientAutoStopMinutes,
                    customStreamUrl = prefs.personalKeys.customAudioStreamUrl
                )
            }
            viewModelScope.launch { container.preferencesManager.updateAmbientSettings(type, prefs.ambientVolume, prefs.ambientAutoStopMinutes) }
        }
    }

    fun setAmbientVolume(volume: Float) {
        container.soundEngine.setVolume(volume)
        val prefs = preferences.value
        viewModelScope.launch { container.preferencesManager.updateAmbientSettings(prefs.ambientSound, volume, prefs.ambientAutoStopMinutes) }
    }

    fun setAmbientAutoStop(minutes: Int) {
        val prefs = preferences.value
        viewModelScope.launch { container.preferencesManager.updateAmbientSettings(prefs.ambientSound, prefs.ambientVolume, minutes) }
        if (container.soundEngine.isPlaying.value && prefs.ambientSound != AmbientSoundType.NONE) {
            container.soundEngine.start(
                type = prefs.ambientSound,
                volume = prefs.ambientVolume,
                autoStopMinutes = minutes,
                customStreamUrl = prefs.personalKeys.customAudioStreamUrl
            )
        }
    }

    fun sendQuickViewNotificationNow() {
        val weather = (_weatherState.value as? UiState.Success)?.data ?: return
        val aqi = (_aqiState.value as? UiState.Success)?.data
        viewModelScope.launch {
            container.notificationHelper.dispatchQuickViewNotification(weather, aqi, preferences.value.temperatureUnit)
        }
    }

    fun sendMorningBriefingNow() {
        val prefs = preferences.value
        val activeLoc = _activeLocation.value
        val existingWeather = (_weatherState.value as? UiState.Success)?.data
        viewModelScope.launch {
            val gpsLoc = runCatching { container.locationRepository.fetchCurrentGpsLocation() }.getOrNull()
            val targetLoc = gpsLoc ?: activeLoc ?: return@launch
            val weather = if (existingWeather != null && existingWeather.location.id == targetLoc.id) {
                existingWeather
            } else {
                container.weatherRepository.getWeather(targetLoc, prefs, forceRefresh = false).getOrNull() ?: existingWeather
            } ?: return@launch

            val aqi = (_aqiState.value as? UiState.Success)?.data
                ?: container.weatherRepository.getAirQuality(targetLoc, forceRefresh = false).getOrNull()
            val astronomy = AstronomyCalculator.calculate(
                targetLoc.latitude,
                targetLoc.longitude,
                targetLoc.timezoneId,
                cloudCoverPercent = weather.current.cloudCoverPercent
            )
            val alertsData = (_alertsState.value as? UiState.Success)?.data
                ?: container.disasterAlertRepository.loadAlertsAndDisasters(targetLoc, weather, prefs.personalKeys.bmdCustomFeedUrl, prefs.personalKeys)

            container.notificationHelper.dispatchMorningBriefingNotification(
                weather = weather,
                aqi = aqi,
                astronomy = astronomy,
                alerts = alertsData.alerts,
                disasters = alertsData.disasters,
                prefs = prefs,
                isCurrentGpsLocation = gpsLoc != null,
                respectDailyDedupe = false
            )
        }
    }

    fun toggleSosWhistle() {
        if (container.soundEngine.isSosWhistlePlaying.value) {
            container.soundEngine.stopSosWhistle()
        } else {
            container.soundEngine.startSosWhistle()
        }
    }

    // Settings mutators
    fun updateLanguage(lang: AppLanguage) { viewModelScope.launch { container.preferencesManager.updateLanguage(lang) } }
    fun updateBilingualSafetyMode(enabled: Boolean) { viewModelScope.launch { container.preferencesManager.updateBilingualSafetyMode(enabled) } }
    fun updateTtsConfig(rate: Float, pitch: Float) { viewModelScope.launch { container.preferencesManager.updateTtsConfig(rate, pitch) } }
    fun toggleGoBagItem(id: String, checked: Boolean) { viewModelScope.launch { container.preferencesManager.toggleGoBagItem(id, checked) } }
    fun resetGoBagChecklist() { viewModelScope.launch { container.preferencesManager.resetGoBagChecklist() } }
    fun updateEmergencyProfile(profile: EmergencyProfile) { viewModelScope.launch { container.preferencesManager.updateEmergencyProfile(profile) } }
    fun updateTheme(theme: ThemeAppearance) { viewModelScope.launch { container.preferencesManager.updateTheme(theme) } }
    fun updateFontStyle(style: FontStylePreset) { viewModelScope.launch { container.preferencesManager.updateFontStyle(style) } }
    fun updateBackgroundStyle(style: BackgroundStyle) { viewModelScope.launch { container.preferencesManager.updateBackgroundStyle(style) } }
    fun updateAnimationLevel(level: AnimationLevel) { viewModelScope.launch { container.preferencesManager.updateAnimationLevel(level) } }
    fun updatePerformanceMode(mode: PerformanceMode) { viewModelScope.launch { container.preferencesManager.updatePerformanceMode(mode) } }
    fun updateTempUnit(unit: TemperatureUnit) { viewModelScope.launch { container.preferencesManager.updateTemperatureUnit(unit) } }
    fun updateWindUnit(unit: WindUnit) { viewModelScope.launch { container.preferencesManager.updateWindUnit(unit) } }
    fun updatePressureUnit(unit: PressureUnit) { viewModelScope.launch { container.preferencesManager.updatePressureUnit(unit) } }
    fun updatePrecipitationUnit(unit: PrecipitationUnit) { viewModelScope.launch { container.preferencesManager.updatePrecipitationUnit(unit) } }
    fun updateVisibilityUnit(unit: VisibilityUnit) { viewModelScope.launch { container.preferencesManager.updateVisibilityUnit(unit) } }
    fun updateTimeFormat(format: TimeFormatPreference) { viewModelScope.launch { container.preferencesManager.updateTimeFormat(format) } }
    fun updateAqiScale(scale: AqiScalePreference) { viewModelScope.launch { container.preferencesManager.updateAqiScale(scale) } }
    fun updateCoordinateFormat(format: CoordinateFormat) { viewModelScope.launch { container.preferencesManager.updateCoordinateFormat(format) } }
    fun updateCombineWeatherApis(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesManager.updateCombineWeatherApis(enabled)
            _activeLocation.value?.let { refreshWeatherInternal(it, forceRefresh = true) }
        }
    }
    fun updateProvider(auto: Boolean, id: ProviderId) {
        viewModelScope.launch {
            container.preferencesManager.updateProviderSelection(auto, id)
            _activeLocation.value?.let { refreshWeatherInternal(it, forceRefresh = true) }
        }
    }
    fun updateNotificationSettings(s: NotificationSettings) {
        viewModelScope.launch {
            container.preferencesManager.updateNotificationSettings(s)
            val weather = (_weatherState.value as? UiState.Success)?.data
            val aqi = (_aqiState.value as? UiState.Success)?.data
            val alerts = (_alertsState.value as? UiState.Success)?.data?.alerts.orEmpty()
            if (s.enabled && s.ongoingWeatherNotification && weather != null) {
                container.notificationHelper.dispatchOngoingWeatherNotification(
                    weather = weather,
                    aqi = aqi,
                    alerts = alerts,
                    unit = preferences.value.temperatureUnit
                )
            } else {
                container.notificationHelper.cancelOngoingWeatherNotification()
            }
            runCatching {
                com.example.worker.MorningBriefingWorker.scheduleDaily(
                    context = app,
                    enabled = s.enabled && s.dailySummaryEnabled,
                    hour = s.dailyHour,
                    minute = s.dailyMinute,
                    replaceExisting = true
                )
            }
        }
    }

    private fun syncOngoingNotification(
        prefs: UserPreferences,
        weather: WeatherBundle?,
        aqi: AirQualityData?,
        alerts: List<WeatherAlert>
    ) {
        if (prefs.notificationSettings.enabled && prefs.notificationSettings.ongoingWeatherNotification && weather != null) {
            container.notificationHelper.dispatchOngoingWeatherNotification(
                weather = weather,
                aqi = aqi,
                alerts = alerts,
                unit = prefs.temperatureUnit
            )
        } else {
            container.notificationHelper.cancelOngoingWeatherNotification()
        }
    }
    fun updatePersonalKeys(keys: PersonalApiKeys) {
        viewModelScope.launch {
            container.preferencesManager.updatePersonalKeys(keys)
        }
    }
    fun updateWallpaperStaticFallback(staticOnly: Boolean) { viewModelScope.launch { container.preferencesManager.updateWallpaperMode(staticOnly) } }
    fun updateWallpaperConfig(staticOnly: Boolean, preset: LiveWallpaperPreset, showParticles: Boolean, fps: Int) {
        viewModelScope.launch {
            container.preferencesManager.updateWallpaperConfig(staticOnly, preset, showParticles, fps)
        }
    }
    fun updateMapDefaults(baseLayer: MapBaseLayer, weatherLayer: MapWeatherLayer, opacity: Float) {
        viewModelScope.launch {
            container.preferencesManager.updateMapDefaults(baseLayer, weatherLayer, opacity)
        }
    }
    fun updateIconPack(pack: IconPackPreset) { viewModelScope.launch { container.preferencesManager.updateIconPack(pack) } }

    fun updateEnabledCalendarCategories(categories: Set<CalendarEventCategory>) {
        viewModelScope.launch { container.preferencesManager.updateEnabledCalendarCategories(categories) }
    }

    fun updateGardenReminders(watering: Boolean, planting: Boolean) {
        viewModelScope.launch { container.preferencesManager.updateGardenReminders(watering, planting) }
    }

    fun sendGardenTestNotification() {
        val advice = gardenAdvice.value ?: return
        val isBn = preferences.value.language == AppLanguage.BENGALI
        viewModelScope.launch {
            val title = if (isBn) "বাগান ও গাছের রিমাইন্ডার (${advice.locationName})" else "Garden & Plant Reminder (${advice.locationName})"
            val body = if (isBn) advice.wateringSummaryBn else advice.wateringSummaryEn
            container.notificationHelper.dispatchGardenReminderNotification(title, body)
        }
    }

    fun updateCustomMapLayers(layers: List<CustomMapLayerAddon>) {
        viewModelScope.launch {
            container.preferencesManager.updateCustomMapLayers(layers)
        }
    }

    fun addCustomCalendarEvent(event: CustomCalendarEvent) {
        viewModelScope.launch {
            val next = (preferences.value.customCalendarEvents.filterNot { it.id == event.id } + event)
            container.preferencesManager.updateCustomCalendarEvents(next)
        }
    }

    fun deleteCustomCalendarEvent(id: String) {
        viewModelScope.launch {
            val next = preferences.value.customCalendarEvents.filterNot { it.id == id }
            container.preferencesManager.updateCustomCalendarEvents(next)
        }
    }

    fun toggleCalendarEventReminder(event: CalendarEventItem, enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesManager.toggleCalendarEventReminder(event.id, enabled)
            if (enabled) {
                val isBn = preferences.value.language == AppLanguage.BENGALI
                val title = if (isBn) {
                    "${event.themeEmoji} রিমাইন্ডার সেট: ${event.titleBn}"
                } else {
                    "${event.themeEmoji} Reminder Set: ${event.titleEn}"
                }
                val whenText = when {
                    event.isToday -> if (isBn) "আজ" else "Today"
                    event.daysUntil == 1 -> if (isBn) "আগামীকাল" else "Tomorrow"
                    else -> if (isBn) "${event.daysUntil} দিন বাকি" else "In ${event.daysUntil} days"
                }
                val body = "$whenText · ${event.banglaDate.formattedEn} (${event.noteEn})"
                container.notificationHelper.dispatchCalendarReminderNotification(
                    eventId = event.id,
                    title = title,
                    body = body
                )
            }
        }
    }

    fun updateBatterySaver(enabled: Boolean, autoOnLow: Boolean) {
        viewModelScope.launch {
            container.preferencesManager.updateBatterySaver(enabled, autoOnLow)
        }
    }

    fun refreshCacheStats() {
        viewModelScope.launch {
            _cacheStats.value = container.weatherRepository.getCacheStats(app.cacheDir)
        }
    }

    fun clearAllCaches(onDone: (CacheStats) -> Unit = {}) {
        viewModelScope.launch {
            val updated = container.weatherRepository.clearAllAppCaches(app.cacheDir)
            _cacheStats.value = updated
            onDone(updated)
        }
    }

    fun saveNote(
        existingId: String?,
        title: String,
        content: String,
        category: NoteCategory,
        attachWeatherSnapshot: Boolean
    ) {
        val now = System.currentTimeMillis()
        val weather = (_weatherState.value as? UiState.Success)?.data
        val snapText = if (attachWeatherSnapshot && weather != null) {
            val t = com.example.domain.calc.GeoUtils.formatTemperature(weather.current.temperatureC, preferences.value.temperatureUnit)
            "${weather.location.name}: $t · ${weather.current.conditionLabel}"
        } else null
        val prev = existingId?.let { id -> notes.value.firstOrNull { it.id == id } }
        val note = WeatherNote(
            id = existingId ?: "note_$now",
            title = title.trim().ifBlank { "Weather Note" },
            content = content.trim(),
            category = category,
            isPinned = prev?.isPinned ?: false,
            weatherSnapshot = snapText ?: prev?.weatherSnapshot,
            locationName = weather?.location?.name ?: _activeLocation.value?.name ?: prev?.locationName,
            createdAtEpochMs = prev?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now
        )
        viewModelScope.launch {
            container.weatherRepository.upsertNote(note)
        }
    }

    fun togglePinNote(note: WeatherNote) {
        viewModelScope.launch {
            container.weatherRepository.upsertNote(note.copy(isPinned = !note.isPinned, updatedAtEpochMs = System.currentTimeMillis()))
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            container.weatherRepository.deleteNote(id)
        }
    }

    fun upsertAlarm(hour: Int, minute: Int, label: String, soundEnabled: Boolean, existingId: String? = null) {
        val now = System.currentTimeMillis()
        val item = AlarmItem(
            id = existingId ?: "alarm_$now",
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            label = label.trim().ifBlank { "SkyPulse Alarm" },
            enabled = true,
            soundEnabled = soundEnabled,
            createdAtEpochMs = now
        )
        viewModelScope.launch {
            container.weatherRepository.upsertAlarm(item)
            com.example.notification.AlarmScheduler.scheduleAlarm(app, item)
        }
    }

    fun toggleAlarm(alarm: AlarmItem, enabled: Boolean) {
        val updated = alarm.copy(enabled = enabled)
        viewModelScope.launch {
            container.weatherRepository.upsertAlarm(updated)
            com.example.notification.AlarmScheduler.scheduleAlarm(app, updated)
        }
    }

    fun deleteAlarm(id: String) {
        viewModelScope.launch {
            com.example.notification.AlarmScheduler.cancelAlarm(app, id)
            container.weatherRepository.deleteAlarm(id)
        }
    }

    fun fireTimerDoneNotification(label: String = "Countdown Timer") {
        container.notificationHelper.dispatchAlarmOrTimerNotification(
            id = 4088,
            title = "⏱️ $label Complete",
            body = "Your SkyPulse countdown timer has finished.",
            playSound = true
        )
    }

    fun addWorldClockCity(zoneId: String) {
        val clean = zoneId.trim()
        if (clean.isBlank()) return
        val cur = preferences.value.worldClockTimezones
        if (clean in cur) return
        viewModelScope.launch {
            container.preferencesManager.updateWorldClockTimezones(cur + clean)
        }
    }

    fun removeWorldClockCity(zoneId: String) {
        val next = preferences.value.worldClockTimezones.filterNot { it == zoneId }
        viewModelScope.launch {
            container.preferencesManager.updateWorldClockTimezones(next)
        }
    }

    fun refreshCalendarEvents(year: Int) {
        val cc = _activeLocation.value?.countryCode ?: "BD"
        val cal = java.util.Calendar.getInstance()
        val ty = cal.get(java.util.Calendar.YEAR)
        val tm = cal.get(java.util.Calendar.MONTH) + 1
        val td = cal.get(java.util.Calendar.DAY_OF_MONTH)
        viewModelScope.launch {
            _isRefreshingCalendar.value = true
            val fetched = container.weatherRepository.fetchPublicHolidays(year, cc, ty, tm, td)
            val nextYear = container.weatherRepository.fetchPublicHolidays(year + 1, cc, ty, tm, td)
            _calendarPublicHolidays.value = (fetched + nextYear).distinctBy { it.id }
            _isRefreshingCalendar.value = false
        }
    }
}
