package com.example.ui.screens

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.remote.NetworkClient
import com.example.data.remote.PersonalAiAdvisorClient
import com.example.data.remote.isConfiguredApiKey
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.wallpaper.SkyPulseWallpaperService
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiProviderManagerScreen(
    prefs: UserPreferences,
    customRssFeeds: List<NewsFeedSource>,
    isSoundPlaying: Boolean,
    activeSound: AmbientSoundType,
    soundStatusMessage: String?,
    onSavePersonalKeys: (PersonalApiKeys) -> Unit,
    onUpdateCombineWeatherApis: (Boolean) -> Unit,
    onUpdateProvider: (Boolean, ProviderId) -> Unit,
    onUpdateMapDefaults: (MapBaseLayer, MapWeatherLayer, Float) -> Unit,
    onUpdateNotifications: (NotificationSettings) -> Unit,
    onUpdateWallpaperConfig: (Boolean, LiveWallpaperPreset, Boolean, Int) -> Unit,
    onToggleSound: (AmbientSoundType) -> Unit,
    onUpdateAmbientVolume: (Float) -> Unit,
    onUpdateAmbientTimer: (Int) -> Unit,
    onAddCustomRssFeed: (String, String) -> Unit,
    onDeleteCustomRssFeed: (String) -> Unit,
    onUpdateGardenReminders: (Boolean, Boolean) -> Unit = { _, _ -> },
    onSaveCustomMapLayers: (List<CustomMapLayerAddon>) -> Unit = {},
    onOpenAiChat: () -> Unit,
    onOpenNewsRss: () -> Unit,
    onOpenProviderHealth: () -> Unit,
    onBack: () -> Unit,
    networkClient: NetworkClient? = null
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isBn = prefs.language == AppLanguage.BENGALI
    val scope = rememberCoroutineScope()
    val advisorClient = remember(networkClient) { networkClient?.let { PersonalAiAdvisorClient(it) } }
    var selectedDomain by remember { mutableStateOf(ApiManagerDomain.ALL) }

    var keysDraft by remember(prefs.personalKeys) { mutableStateOf(prefs.personalKeys) }
    var customLayersDraft by remember(prefs.customMapLayers) { mutableStateOf(prefs.customMapLayers) }
    var newAddonName by remember { mutableStateOf("") }
    var newAddonUrl by remember { mutableStateOf("") }
    var newAddonKey by remember { mutableStateOf("") }
    var mapBaseDraft by remember(prefs.defaultMapBaseLayer) { mutableStateOf(prefs.defaultMapBaseLayer) }
    var mapWeatherDraft by remember(prefs.defaultMapWeatherLayer) { mutableStateOf(prefs.defaultMapWeatherLayer) }
    var mapOpacityDraft by remember(prefs.mapOverlayOpacity) { mutableFloatStateOf(prefs.mapOverlayOpacity) }
    var wallpaperStaticDraft by remember(prefs.liveWallpaperStaticFallback) { mutableStateOf(prefs.liveWallpaperStaticFallback) }
    var wallpaperPresetDraft by remember(prefs.liveWallpaperPreset) { mutableStateOf(prefs.liveWallpaperPreset) }
    var wallpaperParticlesDraft by remember(prefs.liveWallpaperShowParticles) { mutableStateOf(prefs.liveWallpaperShowParticles) }
    var wallpaperFpsDraft by remember(prefs.liveWallpaperFps) { mutableIntStateOf(prefs.liveWallpaperFps) }

    var rssTitleDraft by remember { mutableStateOf("") }
    var rssUrlDraft by remember { mutableStateOf("") }
    var savedToast by remember { mutableStateOf(false) }

    fun saveAll() {
        val syncedKeys = if (keysDraft.personalAiKey.isConfiguredApiKey()) {
            keysDraft.copy(personalAiEnabled = true)
        } else keysDraft
        keysDraft = syncedKeys
        onSavePersonalKeys(syncedKeys)
        onSaveCustomMapLayers(customLayersDraft)
        onUpdateMapDefaults(mapBaseDraft, mapWeatherDraft, mapOpacityDraft)
        onUpdateWallpaperConfig(
            wallpaperStaticDraft,
            wallpaperPresetDraft,
            wallpaperParticlesDraft,
            wallpaperFpsDraft
        )
        savedToast = true
    }

    val show: (ApiManagerDomain) -> Boolean = { domain ->
        selectedDomain == ApiManagerDomain.ALL || selectedDomain == domain
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API & Provider Manager") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenProviderHealth,
                        modifier = Modifier.size(48.dp).testTag("api_manager_ping_action")
                    ) {
                        Icon(Icons.Default.NetworkPing, contentDescription = "Provider Health & Ping")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { saveAll() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_all_provider_inputs")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (savedToast) "All Providers Saved ✓" else "Save All Changes")
                    }
                    OutlinedButton(
                        onClick = onOpenProviderHealth,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Ping Test")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("domain_chips_row"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ApiManagerDomain.entries) { domain ->
                    FilterChip(
                        selected = selectedDomain == domain,
                        onClick = { selectedDomain = domain },
                        label = { Text(domain.label, maxLines = 1) },
                        modifier = Modifier.testTag("domain_chip_${domain.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isBn) {
                                "সকল প্রোভাইডার ও এপিআই ম্যানেজার: আবহাওয়া, মানচিত্র, স্যাটেলাইট, রাডার, জিওকোডিং, সতর্কতা, জ্যোতির্বিদ্যা, উদ্ভিদ ডাটাবেস, AI ও সংবাদ কনফিগার করুন।"
                            } else {
                                "Zero-gate personal input manager: configure Map & Geocoding providers, satellite/terrain/radar tile URLs, alerts, plant DB, astronomy, AI, audio & RSS."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // 1. WEATHER
                if (show(ApiManagerDomain.WEATHER)) {
                    item {
                        ManagerDomainCard(
                            title = "Weather APIs & Fusion",
                            subtitle = "Open-Meteo, MET Norway & optional commercial weather keys",
                            icon = Icons.Default.Cloud,
                            badgeText = if (prefs.combineWeatherApis) "Ensemble ON" else prefs.selectedProvider.displayName,
                            badgeActive = true
                        ) {
                            ManagerToggleRow(
                                label = "Combine Weather APIs (Ensemble)",
                                subtitle = "Blend online sources in parallel for higher accuracy",
                                checked = prefs.combineWeatherApis,
                                onCheckedChange = onUpdateCombineWeatherApis
                            )
                            ManagerToggleRow(
                                label = "Automatic Smart Fallback",
                                checked = prefs.autoProvider,
                                onCheckedChange = { onUpdateProvider(it, prefs.selectedProvider) }
                            )
                            if (!prefs.autoProvider) {
                                ManagerChipSelector(
                                    items = ProviderId.entries.filter { it != ProviderId.BMD },
                                    selected = prefs.selectedProvider,
                                    labelFor = { it.displayName },
                                    onSelect = { onUpdateProvider(false, it) }
                                )
                            }
                            ManagerPasteableField(keysDraft.weatherApiKey, { keysDraft = keysDraft.copy(weatherApiKey = it) }, "WeatherAPI Personal Key", tag = "input_weatherapi_key")
                            ManagerPasteableField(keysDraft.accuWeatherKey, { keysDraft = keysDraft.copy(accuWeatherKey = it) }, "AccuWeather Personal Key")
                            ManagerPasteableField(keysDraft.tomorrowIoKey, { keysDraft = keysDraft.copy(tomorrowIoKey = it) }, "Tomorrow.io Personal Key")
                            ManagerPasteableField(keysDraft.weatherbitKey, { keysDraft = keysDraft.copy(weatherbitKey = it) }, "Weatherbit Personal Key")
                            ManagerPasteableField(keysDraft.googleWeatherKey, { keysDraft = keysDraft.copy(googleWeatherKey = it) }, "Google Weather API Key")
                            ManagerPasteableField(
                                value = keysDraft.customWeatherEndpoint,
                                onValueChange = { keysDraft = keysDraft.copy(customWeatherEndpoint = it) },
                                label = "Custom Weather Endpoint URL",
                                placeholder = "https://api.example.com/weather?lat={lat}&lon={lon}",
                                tag = "input_custom_weather_endpoint"
                            )
                        }
                    }
                }

                // 2. MAPS & GEOCODING
                if (show(ApiManagerDomain.MAPS)) {
                    val hasGmaps = BuildConfig.GOOGLE_MAPS_KEY.isConfiguredApiKey()
                    item {
                        ManagerDomainCard(
                            title = strings.mapGeocodingProvidersTitle,
                            subtitle = "OSM, Google, Yandex, Mapbox, HERE, Esri & Geocoding providers",
                            icon = Icons.Default.Map,
                            badgeText = keysDraft.mapProvider.displayName,
                            badgeActive = hasGmaps || keysDraft.mapApiKey.isNotBlank() || keysDraft.mapProvider == MapProvider.OPEN_STREET_MAP
                        ) {
                            Text("Map Provider", style = MaterialTheme.typography.labelLarge)
                            ManagerChipSelector(
                                items = MapProvider.entries,
                                selected = keysDraft.mapProvider,
                                labelFor = { it.displayName },
                                onSelect = { keysDraft = keysDraft.copy(mapProvider = it) }
                            )
                            ManagerPasteableField(
                                value = keysDraft.mapApiKey,
                                onValueChange = { keysDraft = keysDraft.copy(mapApiKey = it) },
                                label = "Map Provider API Key (${keysDraft.mapProvider.displayName})",
                                tag = "input_map_api_key"
                            )
                            Text("Default Base Style", style = MaterialTheme.typography.labelLarge)
                            ManagerChipSelector(
                                items = MapBaseLayer.entries,
                                selected = mapBaseDraft,
                                labelFor = { it.label },
                                onSelect = { mapBaseDraft = it }
                            )
                            ManagerPasteableField(
                                value = keysDraft.customMapBaseTileUrl,
                                onValueChange = { keysDraft = keysDraft.copy(customMapBaseTileUrl = it) },
                                label = "Custom Map Base XYZ Tile URL",
                                placeholder = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
                                tag = "input_custom_map_base"
                            )
                            ManagerPasteableField(
                                value = keysDraft.customSatelliteTileUrl,
                                onValueChange = { keysDraft = keysDraft.copy(customSatelliteTileUrl = it) },
                                label = "Satellite XYZ Tile URL (optional override)",
                                placeholder = "https://server.arcgisonline.com/.../{z}/{y}/{x}",
                                tag = "input_custom_satellite_url"
                            )
                            ManagerPasteableField(
                                value = keysDraft.satelliteApiKey,
                                onValueChange = { keysDraft = keysDraft.copy(satelliteApiKey = it) },
                                label = "Satellite Provider API Key",
                                tag = "input_satellite_api_key"
                            )
                            ManagerPasteableField(
                                value = keysDraft.customTerrainTileUrl,
                                onValueChange = { keysDraft = keysDraft.copy(customTerrainTileUrl = it) },
                                label = "Terrain XYZ Tile URL (optional override)",
                                placeholder = "https://tile.opentopomap.org/{z}/{x}/{y}.png",
                                tag = "input_custom_terrain_url"
                            )
                            HorizontalDivider()
                            Text("Geocoding Provider", style = MaterialTheme.typography.labelLarge)
                            ManagerChipSelector(
                                items = GeocodingProvider.entries,
                                selected = keysDraft.geocodingProvider,
                                labelFor = { it.displayName },
                                onSelect = { keysDraft = keysDraft.copy(geocodingProvider = it) }
                            )
                            ManagerPasteableField(
                                value = keysDraft.geocodingApiKey,
                                onValueChange = { keysDraft = keysDraft.copy(geocodingApiKey = it) },
                                label = "Geocoding API Key (${keysDraft.geocodingProvider.displayName})",
                                tag = "input_geocoding_api_key"
                            )
                            ManagerPasteableField(
                                value = keysDraft.googleMapsPersonalNote,
                                onValueChange = { keysDraft = keysDraft.copy(googleMapsPersonalNote = it) },
                                label = "Attribution / Key Note"
                            )
                        }
                    }
                }

                // 3. MAP LAYER
                if (show(ApiManagerDomain.MAP_LAYER)) {
                    item {
                        ManagerDomainCard(
                            title = "Weather Map Layers & Radar",
                            subtitle = "RainViewer radar, Satellite IR, all 16 layers, opacity & overlay tiles",
                            icon = Icons.Default.Layers,
                            badgeText = mapWeatherDraft.label,
                            badgeActive = mapWeatherDraft != MapWeatherLayer.NONE
                        ) {
                            Text("Default Weather Layer", style = MaterialTheme.typography.labelLarge)
                            ManagerChipSelector(
                                items = MapWeatherLayer.entries,
                                selected = mapWeatherDraft,
                                labelFor = { it.label },
                                onSelect = { mapWeatherDraft = it }
                            )
                            Text("Overlay Opacity: ${(mapOpacityDraft * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                            Slider(
                                value = mapOpacityDraft,
                                onValueChange = { mapOpacityDraft = it },
                                valueRange = 0.15f..1.0f
                            )
                            ManagerPasteableField(
                                value = keysDraft.customMapOverlayTileUrl,
                                onValueChange = { keysDraft = keysDraft.copy(customMapOverlayTileUrl = it) },
                                label = "Custom Weather Overlay XYZ Tile URL",
                                placeholder = "https://tiles.example.com/clouds/{z}/{x}/{y}.png",
                                tag = "input_custom_map_overlay"
                            )
                            ManagerPasteableField(
                                value = keysDraft.customRainViewerHost,
                                onValueChange = { keysDraft = keysDraft.copy(customRainViewerHost = it) },
                                label = "Radar Provider / RainViewer JSON URL",
                                placeholder = "https://api.rainviewer.com/public/weather-maps.json"
                            )
                            ManagerPasteableField(
                                value = keysDraft.radarApiKey,
                                onValueChange = { keysDraft = keysDraft.copy(radarApiKey = it) },
                                label = "Radar Provider API Key (optional)",
                                tag = "input_radar_api_key"
                            )
                            HorizontalDivider()
                            Text(strings.mapLayerAddonsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            ManagerPasteableField(
                                value = newAddonName,
                                onValueChange = { newAddonName = it },
                                label = "Add-On Layer Name",
                                placeholder = "e.g. OpenWeather Precip",
                                tag = "input_addon_layer_name"
                            )
                            ManagerPasteableField(
                                value = newAddonUrl,
                                onValueChange = { newAddonUrl = it },
                                label = "Add-On XYZ Tile URL",
                                placeholder = "https://tile.openweathermap.org/map/precipitation_new/{z}/{x}/{y}.png?appid={apikey}",
                                tag = "input_addon_layer_url"
                            )
                            ManagerPasteableField(
                                value = newAddonKey,
                                onValueChange = { newAddonKey = it },
                                label = "Add-On API Key (optional)",
                                tag = "input_addon_layer_key"
                            )
                            Button(
                                onClick = {
                                    if (newAddonName.isNotBlank() && newAddonUrl.isNotBlank()) {
                                        val next = customLayersDraft + CustomMapLayerAddon(
                                            id = "layer_${System.currentTimeMillis()}",
                                            name = newAddonName.trim(),
                                            tileUrl = newAddonUrl.trim(),
                                            apiKey = newAddonKey.trim(),
                                            opacity = 0.72f,
                                            enabled = true
                                        )
                                        customLayersDraft = next
                                        onSaveCustomMapLayers(next)
                                        newAddonName = ""
                                        newAddonUrl = ""
                                        newAddonKey = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_add_map_layer_addon")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addMapLayerButton)
                            }
                            customLayersDraft.forEach { layer ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(layer.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(layer.tileUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Switch(
                                        checked = layer.enabled,
                                        onCheckedChange = { checked ->
                                            val next = customLayersDraft.map { if (it.id == layer.id) it.copy(enabled = checked) else it }
                                            customLayersDraft = next
                                            onSaveCustomMapLayers(next)
                                        }
                                    )
                                    IconButton(
                                        onClick = {
                                            val next = customLayersDraft.filterNot { it.id == layer.id }
                                            customLayersDraft = next
                                            onSaveCustomMapLayers(next)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove ${layer.name}")
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. DISASTER
                if (show(ApiManagerDomain.DISASTER)) {
                    item {
                        ManagerDomainCard(
                            title = "Disaster Telemetry Providers",
                            subtitle = "USGS Earthquakes, NASA EONET, GDACS + NASA FIRMS & custom feeds",
                            icon = Icons.Default.Public,
                            badgeText = "USGS + EONET + GDACS",
                            badgeActive = true
                        ) {
                            ManagerPasteableField(
                                value = keysDraft.nasaFirmsKey,
                                onValueChange = { keysDraft = keysDraft.copy(nasaFirmsKey = it) },
                                label = "NASA FIRMS MAP_KEY (Active Wildfires, optional)",
                                tag = "input_nasa_firms"
                            )
                            ManagerPasteableField(
                                value = keysDraft.customDisasterFeedUrl,
                                onValueChange = { keysDraft = keysDraft.copy(customDisasterFeedUrl = it) },
                                label = "Custom Disaster Feed URL (GeoJSON / RSS / Atom)",
                                placeholder = "https://example.com/disasters.geojson",
                                tag = "input_custom_disaster"
                            )
                        }
                    }
                }

                // 5. ALERTS
                if (show(ApiManagerDomain.ALERTS)) {
                    item {
                        ManagerDomainCard(
                            title = "Alerts & Warnings Providers",
                            subtitle = "Bangladesh BMD, BWOT Kalboishakhi, NOAA NWS, GloFAS & custom CAP",
                            icon = Icons.Default.Warning,
                            badgeText = if (prefs.notificationSettings.enabled) "Active" else "Paused",
                            badgeActive = prefs.notificationSettings.enabled
                        ) {
                            val ns = prefs.notificationSettings
                            ManagerToggleRow(
                                label = strings.ongoingNotificationLabel,
                                subtitle = "Pin live temperature & active warning in status bar",
                                checked = ns.ongoingWeatherNotification,
                                onCheckedChange = { onUpdateNotifications(ns.copy(ongoingWeatherNotification = it)) },
                                tag = "api_manager_ongoing_notif"
                            )
                            ManagerPasteableField(
                                value = keysDraft.alertProviderName,
                                onValueChange = { keysDraft = keysDraft.copy(alertProviderName = it) },
                                label = "Preferred Alert Provider Name",
                                placeholder = "BMD / NWS / Custom CAP",
                                tag = "input_alert_provider_name"
                            )
                            ManagerPasteableField(
                                value = keysDraft.alertApiKey,
                                onValueChange = { keysDraft = keysDraft.copy(alertApiKey = it) },
                                label = "Alert Provider API Key (optional)",
                                tag = "input_alert_api_key"
                            )
                            ManagerPasteableField(
                                value = keysDraft.bmdCustomFeedUrl,
                                onValueChange = { keysDraft = keysDraft.copy(bmdCustomFeedUrl = it) },
                                label = "Authorized BMD Bulletin Feed URL",
                                placeholder = "https://bmd.gov.bd/... or custom proxy",
                                tag = "input_bmd_feed"
                            )
                            ManagerPasteableField(
                                value = keysDraft.customAlertFeedUrl,
                                onValueChange = { keysDraft = keysDraft.copy(customAlertFeedUrl = it) },
                                label = "Custom Weather Alert Feed URL (CAP / JSON / RSS)",
                                tag = "input_custom_alert"
                            )
                        }
                    }
                }

                // 6. ASTRONOMY
                if (show(ApiManagerDomain.ASTRONOMY)) {
                    item {
                        ManagerDomainCard(
                            title = "Astronomy & Sky Ephemeris",
                            subtitle = "Local Jean Meeus moon/sun/stars/planets + optional custom sky endpoint",
                            icon = Icons.Default.NightsStay,
                            badgeText = "Local + Optional API",
                            badgeActive = true
                        ) {
                            val ns = prefs.notificationSettings
                            ManagerToggleRow(
                                label = "Special Astronomy Event Reminders",
                                subtitle = "Notify on meteor showers, eclipses & supermoons",
                                checked = ns.astronomyRemindersEnabled,
                                onCheckedChange = { onUpdateNotifications(ns.copy(astronomyRemindersEnabled = it)) }
                            )
                            ManagerPasteableField(
                                value = keysDraft.astronomyApiKey,
                                onValueChange = { keysDraft = keysDraft.copy(astronomyApiKey = it) },
                                label = "Astronomy API Key (optional)",
                                tag = "input_astronomy_key"
                            )
                            ManagerPasteableField(
                                value = keysDraft.astronomyCustomEndpoint,
                                onValueChange = { keysDraft = keysDraft.copy(astronomyCustomEndpoint = it) },
                                label = "Custom Astronomy Events JSON Endpoint",
                                placeholder = "https://example.com/astronomy-events.json"
                            )
                        }
                    }
                }

                // 6b. GARDEN & PLANT DATABASE
                if (show(ApiManagerDomain.GARDEN_PLANT)) {
                    item {
                        ManagerDomainCard(
                            title = strings.gardenTitle,
                            subtitle = "Regional EN/BN plant guide + optional external plant database API",
                            icon = Icons.Default.Spa,
                            badgeText = if (keysDraft.plantDbProviderUrl.isNotBlank()) "Custom DB" else "Built-in EN/BN",
                            badgeActive = true
                        ) {
                            ManagerToggleRow(
                                label = strings.wateringReminderLabel,
                                subtitle = "Rain-aware daily watering reminder toggle",
                                checked = prefs.gardenWateringReminderEnabled,
                                onCheckedChange = { onUpdateGardenReminders(it, prefs.gardenPlantingReminderEnabled) },
                                tag = "api_manager_garden_watering_toggle"
                            )
                            ManagerToggleRow(
                                label = strings.plantingReminderLabel,
                                subtitle = "Seasonal sowing & transplanting reminders",
                                checked = prefs.gardenPlantingReminderEnabled,
                                onCheckedChange = { onUpdateGardenReminders(prefs.gardenWateringReminderEnabled, it) },
                                tag = "api_manager_garden_planting_toggle"
                            )
                            ManagerPasteableField(
                                value = keysDraft.plantDbProviderUrl,
                                onValueChange = { keysDraft = keysDraft.copy(plantDbProviderUrl = it) },
                                label = "Plant Database API / Endpoint URL (optional)",
                                placeholder = "https://perenual.com/api/species-list",
                                tag = "input_plant_db_url"
                            )
                            ManagerPasteableField(
                                value = keysDraft.plantDbApiKey,
                                onValueChange = { keysDraft = keysDraft.copy(plantDbApiKey = it) },
                                label = "Plant Database API Key (optional)",
                                tag = "input_plant_db_key"
                            )
                        }
                    }
                }

                // 7. CHAT / AI
                if (show(ApiManagerDomain.CHAT_AI)) {
                    item {
                        var isDetectingAi by remember { mutableStateOf(false) }
                        var aiDetectStatus by remember { mutableStateOf<String?>(null) }
                        var detectedAiModels by remember(keysDraft.aiProvider) {
                            mutableStateOf(
                                advisorClient?.recommendedModelsFor(keysDraft.aiProvider)
                                    ?: PersonalAiAdvisorClient(NetworkClient()).recommendedModelsFor(keysDraft.aiProvider)
                            )
                        }
                        ManagerDomainCard(
                            title = "AI Chat & Today Analysis",
                            subtitle = "ChatGPT, Gemini, OpenRouter, Groq, Claude, DeepSeek or Custom",
                            icon = Icons.Default.SmartToy,
                            badgeText = if (keysDraft.personalAiEnabled) keysDraft.aiProvider.label else "On-device Ready",
                            badgeActive = keysDraft.personalAiEnabled
                        ) {
                            ManagerToggleRow(
                                label = "Enable Personal AI Provider",
                                subtitle = "Applies to AI Chatbot and Today AI Analysis briefs",
                                checked = keysDraft.personalAiEnabled,
                                onCheckedChange = { keysDraft = keysDraft.copy(personalAiEnabled = it) },
                                tag = "toggle_personal_ai"
                            )
                            Text("AI Provider Preset", style = MaterialTheme.typography.labelLarge)
                            ManagerChipSelector(
                                items = AiProviderType.entries,
                                selected = keysDraft.aiProvider,
                                labelFor = { it.label },
                                onSelect = {
                                    keysDraft = keysDraft.copy(
                                        aiProvider = it,
                                        personalAiEndpoint = it.defaultEndpoint,
                                        personalAiModel = it.defaultModel
                                    )
                                }
                            )
                            ManagerPasteableField(
                                value = keysDraft.personalAiEndpoint.ifBlank { keysDraft.aiProvider.defaultEndpoint },
                                onValueChange = { keysDraft = keysDraft.copy(personalAiEndpoint = it) },
                                label = "AI Chat Endpoint URL"
                            )
                            ManagerPasteableField(
                                value = keysDraft.personalAiModel.ifBlank { keysDraft.aiProvider.defaultModel },
                                onValueChange = { keysDraft = keysDraft.copy(personalAiModel = it) },
                                label = "AI Model ID"
                            )
                            if (detectedAiModels.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("api_manager_ai_models_row")
                                ) {
                                    items(detectedAiModels) { modelId ->
                                        val activeModel = keysDraft.personalAiModel.ifBlank { keysDraft.aiProvider.defaultModel }
                                        FilterChip(
                                            selected = activeModel == modelId,
                                            onClick = { keysDraft = keysDraft.copy(personalAiModel = modelId) },
                                            label = { Text(modelId, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                            ManagerPasteableField(
                                value = keysDraft.personalAiKey,
                                onValueChange = { raw ->
                                    val helper = advisorClient ?: PersonalAiAdvisorClient(NetworkClient())
                                    val autoProv = helper.detectProviderFromKey(raw)
                                    keysDraft = if (autoProv != null && autoProv != keysDraft.aiProvider) {
                                        keysDraft.copy(
                                            aiProvider = autoProv,
                                            personalAiEndpoint = autoProv.defaultEndpoint,
                                            personalAiModel = autoProv.defaultModel,
                                            personalAiKey = raw,
                                            personalAiEnabled = raw.isConfiguredApiKey()
                                        )
                                    } else {
                                        keysDraft.copy(
                                            personalAiKey = raw,
                                            personalAiEnabled = raw.isConfiguredApiKey()
                                        )
                                    }
                                    if (autoProv != null) aiDetectStatus = "Auto-detected ${autoProv.label} key prefix"
                                },
                                label = "Personal AI API Key (${keysDraft.aiProvider.label})",
                                tag = "input_personal_ai_key"
                            )
                            FilledTonalButton(
                                enabled = keysDraft.personalAiKey.isConfiguredApiKey() && !isDetectingAi,
                                onClick = {
                                    scope.launch {
                                        isDetectingAi = true
                                        val client = advisorClient ?: PersonalAiAdvisorClient(NetworkClient())
                                        val res = client.autoDetectProviderAndModels(keysDraft)
                                        res.fold(
                                            onSuccess = { det ->
                                                detectedAiModels = det.models
                                                keysDraft = keysDraft.copy(
                                                    aiProvider = det.detectedProvider,
                                                    personalAiEndpoint = det.detectedProvider.defaultEndpoint,
                                                    personalAiModel = det.recommendedModel,
                                                    personalAiEnabled = true
                                                )
                                                aiDetectStatus = det.statusMessage
                                            },
                                            onFailure = { err ->
                                                aiDetectStatus = "Auto-Detect Failed: ${err.message ?: "Error"}"
                                            }
                                        )
                                        isDetectingAi = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("api_manager_ai_auto_detect_btn")
                            ) {
                                Text(if (isDetectingAi) "Detecting Provider & Models..." else "Auto-Detect AI Provider & Models")
                            }
                            if (!aiDetectStatus.isNullOrBlank()) {
                                Text(
                                    text = aiDetectStatus!!,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    saveAll()
                                    onOpenAiChat()
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Save & Open AI Weather & Safety Chat")
                            }
                        }
                    }
                }

                // 8. LIVE WALLPAPER
                if (show(ApiManagerDomain.WALLPAPER)) {
                    item {
                        ManagerDomainCard(
                            title = "Live Weather Wallpaper",
                            subtitle = "Customize sky preset, particle effects, FPS & battery fallback",
                            icon = Icons.Default.Wallpaper,
                            badgeText = wallpaperPresetDraft.label,
                            badgeActive = !wallpaperStaticDraft
                        ) {
                            Text("Wallpaper Visual Preset", style = MaterialTheme.typography.labelLarge)
                            ManagerChipSelector(
                                items = LiveWallpaperPreset.entries,
                                selected = wallpaperPresetDraft,
                                labelFor = { it.label },
                                onSelect = { wallpaperPresetDraft = it }
                            )
                            ManagerToggleRow(
                                label = "Static Battery-Saver Mode",
                                subtitle = "Renders calm static sky frame instead of continuous animation",
                                checked = wallpaperStaticDraft,
                                onCheckedChange = { wallpaperStaticDraft = it }
                            )
                            ManagerToggleRow(
                                label = "Show Rain / Snow / Storm Particles",
                                checked = wallpaperParticlesDraft,
                                onCheckedChange = { wallpaperParticlesDraft = it }
                            )
                            Text("Target Frame Rate", style = MaterialTheme.typography.labelLarge)
                            ManagerChipSelector(
                                items = listOf(15, 30, 60),
                                selected = wallpaperFpsDraft,
                                labelFor = { "$it FPS" },
                                onSelect = { wallpaperFpsDraft = it }
                            )
                            OutlinedButton(
                                onClick = {
                                    saveAll()
                                    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                                        putExtra(
                                            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                                            ComponentName(context, SkyPulseWallpaperService::class.java)
                                        )
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_live_wallpaper_btn")
                            ) {
                                Text("Save & Set Live Wallpaper")
                            }
                        }
                    }
                }

                // 9. SOUND & AUDIO
                if (show(ApiManagerDomain.SOUND_AUDIO)) {
                    item {
                        ManagerDomainCard(
                            title = "Ambient Sound & Audio Streams",
                            subtitle = "Procedural AudioTrack weather scenes + custom streaming URL",
                            icon = Icons.Default.GraphicEq,
                            badgeText = if (isSoundPlaying) "Playing: ${activeSound.label}" else "Stopped",
                            badgeActive = isSoundPlaying
                        ) {
                            ManagerChipSelector(
                                items = AmbientSoundType.entries.filter { it != AmbientSoundType.NONE },
                                selected = activeSound,
                                labelFor = { it.label },
                                onSelect = { sound ->
                                    if (sound == AmbientSoundType.CUSTOM_STREAM) {
                                        onSavePersonalKeys(keysDraft)
                                    }
                                    onToggleSound(sound)
                                }
                            )
                            if (!soundStatusMessage.isNullOrBlank()) {
                                Text(
                                    text = soundStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text("Volume: ${(prefs.ambientVolume * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                            Slider(
                                value = prefs.ambientVolume,
                                onValueChange = onUpdateAmbientVolume,
                                valueRange = 0f..1f
                            )
                            Text("Auto-Stop Timer", style = MaterialTheme.typography.labelLarge)
                            ManagerChipSelector(
                                items = listOf(15, 30, 60, 0),
                                selected = prefs.ambientAutoStopMinutes,
                                labelFor = { if (it == 0) "Continuous" else "${it}m" },
                                onSelect = onUpdateAmbientTimer
                            )
                            ManagerPasteableField(
                                value = keysDraft.customAudioStreamUrl,
                                onValueChange = { keysDraft = keysDraft.copy(customAudioStreamUrl = it) },
                                label = "Custom Audio Stream URL (MP3 / AAC / OGG / HLS)",
                                placeholder = "https://example.com/ambient-rain.mp3",
                                tag = "input_custom_audio_url"
                            )
                            if (isSoundPlaying) {
                                OutlinedButton(
                                    onClick = { onToggleSound(AmbientSoundType.NONE) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Stop Audio Playback")
                                }
                            }
                        }
                    }
                }

                // 10. NEWS
                if (show(ApiManagerDomain.NEWS)) {
                    item {
                        ManagerDomainCard(
                            title = "News, RSS & TTS Feeds",
                            subtitle = "Localized Google News RSS, GDACS, USGS + GNews API & custom RSS",
                            icon = Icons.Default.RssFeed,
                            badgeText = "${customRssFeeds.size} Custom Feeds",
                            badgeActive = true
                        ) {
                            ManagerPasteableField(
                                value = keysDraft.newsApiKey,
                                onValueChange = { keysDraft = keysDraft.copy(newsApiKey = it) },
                                label = "GNews / News API Key (optional)",
                                tag = "input_news_api_key"
                            )
                            ManagerPasteableField(
                                value = keysDraft.customNewsFeedUrl,
                                onValueChange = { keysDraft = keysDraft.copy(customNewsFeedUrl = it) },
                                label = "Primary Custom News RSS / Atom URL",
                                placeholder = "https://news.google.com/rss/...",
                                tag = "input_custom_news_url"
                            )
                            HorizontalDivider()
                            Text("Quick Add Subscribed RSS Feed", style = MaterialTheme.typography.labelLarge)
                            OutlinedTextField(
                                value = rssTitleDraft,
                                onValueChange = { rssTitleDraft = it },
                                label = { Text("Feed Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ManagerPasteableField(
                                value = rssUrlDraft,
                                onValueChange = { rssUrlDraft = it },
                                label = "RSS / Atom Feed URL"
                            )
                            Button(
                                onClick = {
                                    if (rssUrlDraft.isNotBlank()) {
                                        onAddCustomRssFeed(rssTitleDraft, rssUrlDraft)
                                        rssTitleDraft = ""
                                        rssUrlDraft = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add RSS Feed Subscription")
                            }
                            customRssFeeds.forEach { feed ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(feed.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(feed.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    IconButton(
                                        onClick = { onDeleteCustomRssFeed(feed.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove ${feed.title}")
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenNewsRss,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Open News & Text-to-Speech Reader")
                            }
                        }
                    }
                }
            }
        }
    }
}
