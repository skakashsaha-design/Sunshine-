package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.*
import com.example.ui.theme.ThemeAppearance
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "skypulse_prefs")

class PreferencesManager(private val context: Context) {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val emergencyProfileAdapter = moshi.adapter(EmergencyProfile::class.java)
    private val mapLayerListAdapter = moshi.adapter<List<CustomMapLayerAddon>>(
        Types.newParameterizedType(List::class.java, CustomMapLayerAddon::class.java)
    )
    private val customEventListAdapter = moshi.adapter<List<CustomCalendarEvent>>(
        Types.newParameterizedType(List::class.java, CustomCalendarEvent::class.java)
    )
    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val BILINGUAL_SAFETY = booleanPreferencesKey("bilingual_safety")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val THEME = stringPreferencesKey("theme")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val ANIMATION = stringPreferencesKey("animation")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val PRESSURE_UNIT = stringPreferencesKey("pressure_unit")
        val PRECIP_UNIT = stringPreferencesKey("precip_unit")
        val VISIBILITY_UNIT = stringPreferencesKey("visibility_unit")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val AQI_SCALE = stringPreferencesKey("aqi_scale")
        val COORD_FORMAT = stringPreferencesKey("coord_format")
        val AUTO_PROVIDER = booleanPreferencesKey("auto_provider")
        val COMBINE_WEATHER_APIS = booleanPreferencesKey("combine_weather_apis")
        val SELECTED_PROVIDER = stringPreferencesKey("selected_provider")

        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val NOTIF_DAILY = booleanPreferencesKey("notif_daily")
        val NOTIF_DAILY_HOUR = intPreferencesKey("notif_daily_hour")
        val NOTIF_DAILY_MIN = intPreferencesKey("notif_daily_min")
        val NOTIF_RAIN = booleanPreferencesKey("notif_rain")
        val NOTIF_SEVERE = booleanPreferencesKey("notif_severe")
        val NOTIF_BWOT = booleanPreferencesKey("notif_bwot")
        val NOTIF_AQI = booleanPreferencesKey("notif_aqi")
        val NOTIF_DISASTER = booleanPreferencesKey("notif_disaster")
        val NOTIF_WORLDWIDE = booleanPreferencesKey("notif_worldwide")
        val NOTIF_ASTRO = booleanPreferencesKey("notif_astro")
        val NOTIF_MIN_SEV = intPreferencesKey("notif_min_sev")
        val NOTIF_RADIUS = intPreferencesKey("notif_radius")
        val NOTIF_ONGOING = booleanPreferencesKey("notif_ongoing")

        val AMBIENT_SOUND = stringPreferencesKey("ambient_sound")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val AMBIENT_TIMER = intPreferencesKey("ambient_timer")
        val WALLPAPER_STATIC = booleanPreferencesKey("wallpaper_static")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val WALLPAPER_PARTICLES = booleanPreferencesKey("wallpaper_particles")
        val WALLPAPER_FPS = intPreferencesKey("wallpaper_fps")
        val MAP_BASE_LAYER = stringPreferencesKey("map_base_layer")
        val MAP_WEATHER_LAYER = stringPreferencesKey("map_weather_layer")
        val MAP_OVERLAY_OPACITY = floatPreferencesKey("map_overlay_opacity")
        val ICON_PACK = stringPreferencesKey("icon_pack")

        val KEY_WEATHERAPI = stringPreferencesKey("key_weatherapi")
        val KEY_ACCUWEATHER = stringPreferencesKey("key_accuweather")
        val KEY_TOMORROWIO = stringPreferencesKey("key_tomorrowio")
        val KEY_WEATHERBIT = stringPreferencesKey("key_weatherbit")
        val KEY_GOOGLE_WEATHER = stringPreferencesKey("key_google_weather")
        val CUSTOM_WEATHER_ENDPOINT = stringPreferencesKey("custom_weather_endpoint")
        val GOOGLE_MAPS_PERSONAL_NOTE = stringPreferencesKey("google_maps_personal_note")
        val CUSTOM_MAP_BASE_TILE = stringPreferencesKey("custom_map_base_tile")
        val MAP_PROVIDER = stringPreferencesKey("map_provider")
        val KEY_MAP = stringPreferencesKey("key_map")
        val CUSTOM_SATELLITE_TILE = stringPreferencesKey("custom_satellite_tile")
        val KEY_SATELLITE = stringPreferencesKey("key_satellite")
        val CUSTOM_TERRAIN_TILE = stringPreferencesKey("custom_terrain_tile")
        val CUSTOM_MAP_OVERLAY_TILE = stringPreferencesKey("custom_map_overlay_tile")
        val CUSTOM_RAINVIEWER_HOST = stringPreferencesKey("custom_rainviewer_host")
        val KEY_RADAR = stringPreferencesKey("key_radar")
        val GEOCODING_PROVIDER = stringPreferencesKey("geocoding_provider")
        val KEY_GEOCODING = stringPreferencesKey("key_geocoding")
        val KEY_NASA_FIRMS = stringPreferencesKey("key_nasa_firms")
        val CUSTOM_DISASTER_FEED = stringPreferencesKey("custom_disaster_feed")
        val BMD_FEED_URL = stringPreferencesKey("bmd_feed_url")
        val CUSTOM_ALERT_FEED = stringPreferencesKey("custom_alert_feed")
        val ALERT_PROVIDER_NAME = stringPreferencesKey("alert_provider_name")
        val KEY_ALERT_API = stringPreferencesKey("key_alert_api")
        val KEY_ASTRONOMY = stringPreferencesKey("key_astronomy")
        val CUSTOM_ASTRONOMY_ENDPOINT = stringPreferencesKey("custom_astronomy_endpoint")
        val PLANT_DB_URL = stringPreferencesKey("plant_db_url")
        val KEY_PLANT_DB = stringPreferencesKey("key_plant_db")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_ENDPOINT = stringPreferencesKey("ai_endpoint")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_KEY = stringPreferencesKey("ai_key")
        val KEY_NEWS_API = stringPreferencesKey("key_news_api")
        val CUSTOM_NEWS_FEED = stringPreferencesKey("custom_news_feed")
        val CUSTOM_AUDIO_STREAM = stringPreferencesKey("custom_audio_stream")
        val GO_BAG_CHECKED = stringSetPreferencesKey("go_bag_checked")
        val EMERGENCY_PROFILE_JSON = stringPreferencesKey("emergency_profile_json")
        val ENABLED_CALENDAR_CATEGORIES = stringSetPreferencesKey("enabled_calendar_categories")
        val GARDEN_WATERING_REMINDER = booleanPreferencesKey("garden_watering_reminder")
        val GARDEN_PLANTING_REMINDER = booleanPreferencesKey("garden_planting_reminder")
        val CUSTOM_MAP_LAYERS_JSON = stringPreferencesKey("custom_map_layers_json")
        val CUSTOM_CALENDAR_EVENTS_JSON = stringPreferencesKey("custom_calendar_events_json")
        val CALENDAR_EVENT_REMINDERS = stringSetPreferencesKey("calendar_event_reminders")
        val BATTERY_SAVER_ENABLED = booleanPreferencesKey("battery_saver_enabled")
        val AUTO_BATTERY_SAVER = booleanPreferencesKey("auto_battery_saver")
        val WORLD_CLOCK_ZONES_JSON = stringPreferencesKey("world_clock_zones_json")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p ->
            UserPreferences(
                language = enumValueOrDefault(p[Keys.LANGUAGE], AppLanguage.ENGLISH),
                bilingualSafetyMode = p[Keys.BILINGUAL_SAFETY] ?: false,
                ttsSpeechRate = (p[Keys.TTS_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f),
                ttsPitch = (p[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.7f, 1.4f),
                themeAppearance = enumValueOrDefault(p[Keys.THEME], ThemeAppearance.DYNAMIC_WEATHER),
                fontStyle = enumValueOrDefault(p[Keys.FONT_STYLE], FontStylePreset.MODERN_GEOMETRIC),
                backgroundStyle = enumValueOrDefault(p[Keys.BACKGROUND_STYLE], BackgroundStyle.DYNAMIC_SKY),
                animationLevel = enumValueOrDefault(p[Keys.ANIMATION], AnimationLevel.FULL),
                performanceMode = enumValueOrDefault(p[Keys.PERFORMANCE_MODE], PerformanceMode.AUTO),
                temperatureUnit = enumValueOrDefault(p[Keys.TEMP_UNIT], TemperatureUnit.CELSIUS),
                windUnit = enumValueOrDefault(p[Keys.WIND_UNIT], WindUnit.KMH),
                pressureUnit = enumValueOrDefault(p[Keys.PRESSURE_UNIT], PressureUnit.HPA),
                precipitationUnit = enumValueOrDefault(p[Keys.PRECIP_UNIT], PrecipitationUnit.MM),
                visibilityUnit = enumValueOrDefault(p[Keys.VISIBILITY_UNIT], VisibilityUnit.KM),
                timeFormat = enumValueOrDefault(p[Keys.TIME_FORMAT], TimeFormatPreference.HOUR_24),
                aqiScale = enumValueOrDefault(p[Keys.AQI_SCALE], AqiScalePreference.US_EPA),
                coordinateFormat = enumValueOrDefault(p[Keys.COORD_FORMAT], CoordinateFormat.DECIMAL),
                autoProvider = p[Keys.AUTO_PROVIDER] ?: true,
                combineWeatherApis = p[Keys.COMBINE_WEATHER_APIS] ?: false,
                selectedProvider = enumValueOrDefault(p[Keys.SELECTED_PROVIDER], ProviderId.OPEN_METEO),
                notificationSettings = NotificationSettings(
                    enabled = p[Keys.NOTIF_ENABLED] ?: true,
                    dailySummaryEnabled = p[Keys.NOTIF_DAILY] ?: true,
                    dailyHour = p[Keys.NOTIF_DAILY_HOUR] ?: 7,
                    dailyMinute = p[Keys.NOTIF_DAILY_MIN] ?: 30,
                    rainAlertsEnabled = p[Keys.NOTIF_RAIN] ?: true,
                    severeWeatherEnabled = p[Keys.NOTIF_SEVERE] ?: true,
                    bwotAlertsEnabled = p[Keys.NOTIF_BWOT] ?: true,
                    aqiAlertsEnabled = p[Keys.NOTIF_AQI] ?: true,
                    disasterAlertsEnabled = p[Keys.NOTIF_DISASTER] ?: true,
                    worldwideAlertsEnabled = p[Keys.NOTIF_WORLDWIDE] ?: true,
                    astronomyRemindersEnabled = p[Keys.NOTIF_ASTRO] ?: true,
                    minSeverityRank = p[Keys.NOTIF_MIN_SEV] ?: 1,
                    disasterRadiusKm = p[Keys.NOTIF_RADIUS] ?: 500,
                    ongoingWeatherNotification = p[Keys.NOTIF_ONGOING] ?: false
                ),
                ambientSound = enumValueOrDefault(p[Keys.AMBIENT_SOUND], AmbientSoundType.NONE),
                ambientVolume = p[Keys.AMBIENT_VOLUME] ?: 0.45f,
                ambientAutoStopMinutes = p[Keys.AMBIENT_TIMER] ?: 30,
                liveWallpaperStaticFallback = p[Keys.WALLPAPER_STATIC] ?: false,
                liveWallpaperPreset = enumValueOrDefault(p[Keys.WALLPAPER_PRESET], LiveWallpaperPreset.DYNAMIC_SKY),
                liveWallpaperShowParticles = p[Keys.WALLPAPER_PARTICLES] ?: true,
                liveWallpaperFps = p[Keys.WALLPAPER_FPS] ?: 30,
                defaultMapBaseLayer = enumValueOrDefault(p[Keys.MAP_BASE_LAYER], MapBaseLayer.DARK),
                defaultMapWeatherLayer = enumValueOrDefault(p[Keys.MAP_WEATHER_LAYER], MapWeatherLayer.RADAR_RAIN),
                mapOverlayOpacity = p[Keys.MAP_OVERLAY_OPACITY] ?: 0.78f,
                iconPack = enumValueOrDefault(p[Keys.ICON_PACK], IconPackPreset.MATERIAL_M3),
                personalKeys = PersonalApiKeys(
                    weatherApiKey = p[Keys.KEY_WEATHERAPI] ?: "",
                    accuWeatherKey = p[Keys.KEY_ACCUWEATHER] ?: "",
                    tomorrowIoKey = p[Keys.KEY_TOMORROWIO] ?: "",
                    weatherbitKey = p[Keys.KEY_WEATHERBIT] ?: "",
                    googleWeatherKey = p[Keys.KEY_GOOGLE_WEATHER] ?: "",
                    customWeatherEndpoint = p[Keys.CUSTOM_WEATHER_ENDPOINT] ?: "",
                    mapProvider = enumValueOrDefault(p[Keys.MAP_PROVIDER], MapProvider.OPEN_STREET_MAP),
                    mapApiKey = p[Keys.KEY_MAP] ?: "",
                    googleMapsPersonalNote = p[Keys.GOOGLE_MAPS_PERSONAL_NOTE] ?: "",
                    customMapBaseTileUrl = p[Keys.CUSTOM_MAP_BASE_TILE] ?: "",
                    customSatelliteTileUrl = p[Keys.CUSTOM_SATELLITE_TILE] ?: "",
                    satelliteApiKey = p[Keys.KEY_SATELLITE] ?: "",
                    customTerrainTileUrl = p[Keys.CUSTOM_TERRAIN_TILE] ?: "",
                    customMapOverlayTileUrl = p[Keys.CUSTOM_MAP_OVERLAY_TILE] ?: "",
                    customRainViewerHost = p[Keys.CUSTOM_RAINVIEWER_HOST] ?: "",
                    radarApiKey = p[Keys.KEY_RADAR] ?: "",
                    geocodingProvider = enumValueOrDefault(p[Keys.GEOCODING_PROVIDER], GeocodingProvider.OPEN_METEO),
                    geocodingApiKey = p[Keys.KEY_GEOCODING] ?: "",
                    nasaFirmsKey = p[Keys.KEY_NASA_FIRMS] ?: "",
                    customDisasterFeedUrl = p[Keys.CUSTOM_DISASTER_FEED] ?: "",
                    bmdCustomFeedUrl = p[Keys.BMD_FEED_URL] ?: "",
                    customAlertFeedUrl = p[Keys.CUSTOM_ALERT_FEED] ?: "",
                    alertProviderName = p[Keys.ALERT_PROVIDER_NAME] ?: "",
                    alertApiKey = p[Keys.KEY_ALERT_API] ?: "",
                    astronomyApiKey = p[Keys.KEY_ASTRONOMY] ?: "",
                    astronomyCustomEndpoint = p[Keys.CUSTOM_ASTRONOMY_ENDPOINT] ?: "",
                    plantDbProviderUrl = p[Keys.PLANT_DB_URL] ?: "",
                    plantDbApiKey = p[Keys.KEY_PLANT_DB] ?: "",
                    personalAiEnabled = p[Keys.AI_ENABLED] ?: false,
                    aiProvider = enumValueOrDefault(p[Keys.AI_PROVIDER], AiProviderType.CHATGPT),
                    personalAiEndpoint = p[Keys.AI_ENDPOINT] ?: "",
                    personalAiModel = p[Keys.AI_MODEL] ?: "",
                    personalAiKey = p[Keys.AI_KEY] ?: "",
                    newsApiKey = p[Keys.KEY_NEWS_API] ?: "",
                    customNewsFeedUrl = p[Keys.CUSTOM_NEWS_FEED] ?: "",
                    customAudioStreamUrl = p[Keys.CUSTOM_AUDIO_STREAM] ?: ""
                ),
                checkedGoBagIds = p[Keys.GO_BAG_CHECKED] ?: emptySet(),
                emergencyProfile = p[Keys.EMERGENCY_PROFILE_JSON]?.let { raw ->
                    runCatching { emergencyProfileAdapter.fromJson(raw) }.getOrNull()
                } ?: EmergencyProfile(),
                enabledCalendarCategories = p[Keys.ENABLED_CALENDAR_CATEGORIES]?.mapNotNull { raw ->
                    runCatching { enumValueOf<CalendarEventCategory>(raw) }.getOrNull()
                }?.toSet()?.takeIf { it.isNotEmpty() } ?: CalendarEventCategory.entries.toSet(),
                gardenWateringReminderEnabled = p[Keys.GARDEN_WATERING_REMINDER] ?: false,
                gardenPlantingReminderEnabled = p[Keys.GARDEN_PLANTING_REMINDER] ?: false,
                customMapLayers = p[Keys.CUSTOM_MAP_LAYERS_JSON]?.let { raw ->
                    runCatching { mapLayerListAdapter.fromJson(raw) }.getOrNull()
                } ?: emptyList(),
                customCalendarEvents = p[Keys.CUSTOM_CALENDAR_EVENTS_JSON]?.let { raw ->
                    runCatching { customEventListAdapter.fromJson(raw) }.getOrNull()
                } ?: emptyList(),
                calendarEventReminderIds = p[Keys.CALENDAR_EVENT_REMINDERS] ?: emptySet(),
                batterySaverEnabled = p[Keys.BATTERY_SAVER_ENABLED] ?: false,
                autoBatterySaverOnLowBattery = p[Keys.AUTO_BATTERY_SAVER] ?: true,
                worldClockTimezones = p[Keys.WORLD_CLOCK_ZONES_JSON]?.let { raw ->
                    runCatching { stringListAdapter.fromJson(raw) }.getOrNull()
                } ?: listOf("Asia/Dhaka", "Europe/London", "America/New_York", "Asia/Tokyo", "Asia/Riyadh", "Australia/Sydney")
            )
        }

    suspend fun updateLanguage(language: AppLanguage) = edit { it[Keys.LANGUAGE] = language.name }
    suspend fun updateBilingualSafetyMode(enabled: Boolean) = edit { it[Keys.BILINGUAL_SAFETY] = enabled }
    suspend fun updateTtsConfig(rate: Float, pitch: Float) = edit {
        it[Keys.TTS_RATE] = rate.coerceIn(0.6f, 1.6f)
        it[Keys.TTS_PITCH] = pitch.coerceIn(0.7f, 1.4f)
    }
    suspend fun toggleGoBagItem(itemId: String, checked: Boolean) = edit { prefs ->
        val cur = prefs[Keys.GO_BAG_CHECKED]?.toMutableSet() ?: mutableSetOf()
        if (checked) cur.add(itemId) else cur.remove(itemId)
        prefs[Keys.GO_BAG_CHECKED] = cur
    }
    suspend fun resetGoBagChecklist() = edit { it[Keys.GO_BAG_CHECKED] = emptySet() }
    suspend fun updateEmergencyProfile(profile: EmergencyProfile) = edit {
        it[Keys.EMERGENCY_PROFILE_JSON] = emergencyProfileAdapter.toJson(profile)
    }
    suspend fun updateTheme(theme: ThemeAppearance) = edit { it[Keys.THEME] = theme.name }
    suspend fun updateFontStyle(style: FontStylePreset) = edit { it[Keys.FONT_STYLE] = style.name }
    suspend fun updateBackgroundStyle(style: BackgroundStyle) = edit { it[Keys.BACKGROUND_STYLE] = style.name }
    suspend fun updateAnimationLevel(level: AnimationLevel) = edit { it[Keys.ANIMATION] = level.name }
    suspend fun updatePerformanceMode(mode: PerformanceMode) = edit { it[Keys.PERFORMANCE_MODE] = mode.name }
    suspend fun updateTemperatureUnit(unit: TemperatureUnit) = edit { it[Keys.TEMP_UNIT] = unit.name }
    suspend fun updateWindUnit(unit: WindUnit) = edit { it[Keys.WIND_UNIT] = unit.name }
    suspend fun updatePressureUnit(unit: PressureUnit) = edit { it[Keys.PRESSURE_UNIT] = unit.name }
    suspend fun updatePrecipitationUnit(unit: PrecipitationUnit) = edit { it[Keys.PRECIP_UNIT] = unit.name }
    suspend fun updateVisibilityUnit(unit: VisibilityUnit) = edit { it[Keys.VISIBILITY_UNIT] = unit.name }
    suspend fun updateTimeFormat(fmt: TimeFormatPreference) = edit { it[Keys.TIME_FORMAT] = fmt.name }
    suspend fun updateAqiScale(scale: AqiScalePreference) = edit { it[Keys.AQI_SCALE] = scale.name }
    suspend fun updateCoordinateFormat(fmt: CoordinateFormat) = edit { it[Keys.COORD_FORMAT] = fmt.name }
    suspend fun updateCombineWeatherApis(enabled: Boolean) = edit { it[Keys.COMBINE_WEATHER_APIS] = enabled }

    suspend fun updateProviderSelection(auto: Boolean, provider: ProviderId) = edit {
        it[Keys.AUTO_PROVIDER] = auto
        it[Keys.SELECTED_PROVIDER] = provider.name
    }

    suspend fun updateNotificationSettings(s: NotificationSettings) = edit {
        it[Keys.NOTIF_ENABLED] = s.enabled
        it[Keys.NOTIF_DAILY] = s.dailySummaryEnabled
        it[Keys.NOTIF_DAILY_HOUR] = s.dailyHour
        it[Keys.NOTIF_DAILY_MIN] = s.dailyMinute
        it[Keys.NOTIF_RAIN] = s.rainAlertsEnabled
        it[Keys.NOTIF_SEVERE] = s.severeWeatherEnabled
        it[Keys.NOTIF_BWOT] = s.bwotAlertsEnabled
        it[Keys.NOTIF_AQI] = s.aqiAlertsEnabled
        it[Keys.NOTIF_DISASTER] = s.disasterAlertsEnabled
        it[Keys.NOTIF_WORLDWIDE] = s.worldwideAlertsEnabled
        it[Keys.NOTIF_ASTRO] = s.astronomyRemindersEnabled
        it[Keys.NOTIF_MIN_SEV] = s.minSeverityRank
        it[Keys.NOTIF_RADIUS] = s.disasterRadiusKm
        it[Keys.NOTIF_ONGOING] = s.ongoingWeatherNotification
    }

    suspend fun updateAmbientSettings(sound: AmbientSoundType, volume: Float, timerMin: Int) = edit {
        it[Keys.AMBIENT_SOUND] = sound.name
        it[Keys.AMBIENT_VOLUME] = volume
        it[Keys.AMBIENT_TIMER] = timerMin
    }

    suspend fun updateWallpaperMode(staticFallback: Boolean) = edit {
        it[Keys.WALLPAPER_STATIC] = staticFallback
    }

    suspend fun updateWallpaperConfig(
        staticFallback: Boolean,
        preset: LiveWallpaperPreset,
        showParticles: Boolean,
        fps: Int
    ) = edit {
        it[Keys.WALLPAPER_STATIC] = staticFallback
        it[Keys.WALLPAPER_PRESET] = preset.name
        it[Keys.WALLPAPER_PARTICLES] = showParticles
        it[Keys.WALLPAPER_FPS] = fps.coerceIn(10, 60)
    }

    suspend fun updateMapDefaults(
        baseLayer: MapBaseLayer,
        weatherLayer: MapWeatherLayer,
        opacity: Float
    ) = edit {
        it[Keys.MAP_BASE_LAYER] = baseLayer.name
        it[Keys.MAP_WEATHER_LAYER] = weatherLayer.name
        it[Keys.MAP_OVERLAY_OPACITY] = opacity.coerceIn(0.15f, 1.0f)
    }

    suspend fun updateIconPack(pack: IconPackPreset) = edit {
        it[Keys.ICON_PACK] = pack.name
    }

    suspend fun updatePersonalKeys(keys: PersonalApiKeys) = edit {
        it[Keys.KEY_WEATHERAPI] = keys.weatherApiKey
        it[Keys.KEY_ACCUWEATHER] = keys.accuWeatherKey
        it[Keys.KEY_TOMORROWIO] = keys.tomorrowIoKey
        it[Keys.KEY_WEATHERBIT] = keys.weatherbitKey
        it[Keys.KEY_GOOGLE_WEATHER] = keys.googleWeatherKey
        it[Keys.CUSTOM_WEATHER_ENDPOINT] = keys.customWeatherEndpoint
        it[Keys.MAP_PROVIDER] = keys.mapProvider.name
        it[Keys.KEY_MAP] = keys.mapApiKey
        it[Keys.GOOGLE_MAPS_PERSONAL_NOTE] = keys.googleMapsPersonalNote
        it[Keys.CUSTOM_MAP_BASE_TILE] = keys.customMapBaseTileUrl
        it[Keys.CUSTOM_SATELLITE_TILE] = keys.customSatelliteTileUrl
        it[Keys.KEY_SATELLITE] = keys.satelliteApiKey
        it[Keys.CUSTOM_TERRAIN_TILE] = keys.customTerrainTileUrl
        it[Keys.CUSTOM_MAP_OVERLAY_TILE] = keys.customMapOverlayTileUrl
        it[Keys.CUSTOM_RAINVIEWER_HOST] = keys.customRainViewerHost
        it[Keys.KEY_RADAR] = keys.radarApiKey
        it[Keys.GEOCODING_PROVIDER] = keys.geocodingProvider.name
        it[Keys.KEY_GEOCODING] = keys.geocodingApiKey
        it[Keys.KEY_NASA_FIRMS] = keys.nasaFirmsKey
        it[Keys.CUSTOM_DISASTER_FEED] = keys.customDisasterFeedUrl
        it[Keys.BMD_FEED_URL] = keys.bmdCustomFeedUrl
        it[Keys.CUSTOM_ALERT_FEED] = keys.customAlertFeedUrl
        it[Keys.ALERT_PROVIDER_NAME] = keys.alertProviderName
        it[Keys.KEY_ALERT_API] = keys.alertApiKey
        it[Keys.KEY_ASTRONOMY] = keys.astronomyApiKey
        it[Keys.CUSTOM_ASTRONOMY_ENDPOINT] = keys.astronomyCustomEndpoint
        it[Keys.PLANT_DB_URL] = keys.plantDbProviderUrl
        it[Keys.KEY_PLANT_DB] = keys.plantDbApiKey
        it[Keys.AI_ENABLED] = keys.personalAiEnabled
        it[Keys.AI_PROVIDER] = keys.aiProvider.name
        it[Keys.AI_ENDPOINT] = keys.personalAiEndpoint
        it[Keys.AI_MODEL] = keys.personalAiModel
        it[Keys.AI_KEY] = keys.personalAiKey
        it[Keys.KEY_NEWS_API] = keys.newsApiKey
        it[Keys.CUSTOM_NEWS_FEED] = keys.customNewsFeedUrl
        it[Keys.CUSTOM_AUDIO_STREAM] = keys.customAudioStreamUrl
    }

    suspend fun updateEnabledCalendarCategories(categories: Set<CalendarEventCategory>) = edit {
        it[Keys.ENABLED_CALENDAR_CATEGORIES] = categories.map { c -> c.name }.toSet()
    }

    suspend fun updateGardenReminders(watering: Boolean, planting: Boolean) = edit {
        it[Keys.GARDEN_WATERING_REMINDER] = watering
        it[Keys.GARDEN_PLANTING_REMINDER] = planting
    }

    suspend fun updateCustomMapLayers(layers: List<CustomMapLayerAddon>) = edit {
        it[Keys.CUSTOM_MAP_LAYERS_JSON] = mapLayerListAdapter.toJson(layers)
    }

    suspend fun updateCustomCalendarEvents(events: List<CustomCalendarEvent>) = edit {
        it[Keys.CUSTOM_CALENDAR_EVENTS_JSON] = customEventListAdapter.toJson(events)
    }

    suspend fun toggleCalendarEventReminder(eventId: String, enabled: Boolean) = edit { prefs ->
        val cur = prefs[Keys.CALENDAR_EVENT_REMINDERS]?.toMutableSet() ?: mutableSetOf()
        if (enabled) cur.add(eventId) else cur.remove(eventId)
        prefs[Keys.CALENDAR_EVENT_REMINDERS] = cur
    }

    suspend fun updateBatterySaver(enabled: Boolean, autoOnLowBattery: Boolean) = edit {
        it[Keys.BATTERY_SAVER_ENABLED] = enabled
        it[Keys.AUTO_BATTERY_SAVER] = autoOnLowBattery
    }

    suspend fun updateWorldClockTimezones(zones: List<String>) = edit {
        it[Keys.WORLD_CLOCK_ZONES_JSON] = stringListAdapter.toJson(zones.distinct())
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
