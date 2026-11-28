package com.example.data.repository

import com.example.data.local.CachedPayloadEntity
import com.example.data.local.SkyPulseDao
import com.example.data.remote.BmdProvider
import com.example.data.remote.DisasterAndAlertService
import com.example.data.remote.OpenMeteoProvider
import com.example.domain.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class AlertsAndDisastersBundle(
    val alerts: List<WeatherAlert>,
    val disasters: List<DisasterEvent>,
    val floodOutlook: FloodOutlook?,
    val tsunamiStatus: TsunamiStatus,
    val bmdBulletin: BmdBulletin,
    val isOfflineCache: Boolean,
    val fetchedEpochMs: Long
)

class DisasterAlertRepository(
    private val dao: SkyPulseDao,
    private val disasterService: DisasterAndAlertService,
    private val openMeteo: OpenMeteoProvider,
    private val bmdProvider: BmdProvider
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val disasterListType = Types.newParameterizedType(List::class.java, DisasterEvent::class.java)
    private val disasterAdapter = moshi.adapter<List<DisasterEvent>>(disasterListType)
    private val alertListType = Types.newParameterizedType(List::class.java, WeatherAlert::class.java)
    private val alertAdapter = moshi.adapter<List<WeatherAlert>>(alertListType)

    suspend fun loadAlertsAndDisasters(
        location: SavedLocation,
        weatherBundle: WeatherBundle?,
        customBmdFeedUrl: String,
        personalKeys: PersonalApiKeys = PersonalApiKeys(),
        aqi: AirQualityData? = null
    ): AlertsAndDisastersBundle = withContext(Dispatchers.IO) {
        coroutineScope {
            val eqDeferred = async { disasterService.fetchUsgsEarthquakes(location.latitude, location.longitude) }
            val localEqDeferred = async { disasterService.fetchLocalUsgsEarthquakes(location.latitude, location.longitude) }
            val eonetDeferred = async { disasterService.fetchNasaEonet(location.latitude, location.longitude) }
            val gdacsDeferred = async { disasterService.fetchGdacsEvents(location.latitude, location.longitude) }
            val nwsDeferred = async { disasterService.fetchNwsAlerts(location.latitude, location.longitude) }
            val firmsDeferred = async { disasterService.fetchNasaFirmsFires(personalKeys.nasaFirmsKey, location.latitude, location.longitude) }
            val customDisasterDeferred = async { disasterService.fetchCustomDisasterFeed(personalKeys.customDisasterFeedUrl, location.latitude, location.longitude) }
            val customAlertDeferred = async { disasterService.fetchCustomAlertFeed(personalKeys.customAlertFeedUrl, location.latitude, location.longitude) }
            val floodDeferred = async { openMeteo.fetchFloodOutlook(location.latitude, location.longitude).getOrNull() }
            val bmdDeferred = async { bmdProvider.evaluateBangladeshStatus(location, weatherBundle, customBmdFeedUrl.ifBlank { personalKeys.bmdCustomFeedUrl }) }

            val eq = eqDeferred.await()
            val localEq = localEqDeferred.await()
            val eonet = eonetDeferred.await()
            val gdacs = gdacsDeferred.await()
            val nws = nwsDeferred.await()
            val firms = firmsDeferred.await()
            val customDisasters = customDisasterDeferred.await()
            val customAlerts = customAlertDeferred.await()
            val flood = floodDeferred.await()
            val bmd = bmdDeferred.await()

            var mergedDisasters = (localEq + eq + gdacs + eonet + firms + customDisasters)
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<DisasterEvent> { (it.distanceKm ?: Double.MAX_VALUE) <= 500.0 }
                        .thenByDescending { it.severity.rank }
                        .thenBy { it.distanceKm ?: Double.MAX_VALUE }
                )

            var isOffline = false
            val disasterCacheKey = "disasters_global"
            if (mergedDisasters.isEmpty()) {
                val cached = dao.getCachedPayload(disasterCacheKey)
                if (cached != null) {
                    mergedDisasters = runCatching { disasterAdapter.fromJson(cached.payloadJson) }.getOrNull().orEmpty()
                    if (mergedDisasters.isNotEmpty()) isOffline = true
                }
            } else {
                runCatching {
                    dao.putCachedPayload(CachedPayloadEntity(disasterCacheKey, "disasters", disasterAdapter.toJson(mergedDisasters), System.currentTimeMillis()))
                }
            }

            // Promote nearby disasters (<= 500 km) into local actionable alerts
            val nearbyDisasterAlerts = mergedDisasters
                .filter { ev ->
                    val dist = ev.distanceKm ?: Double.MAX_VALUE
                    (dist <= 500.0 && ev.severity.rank >= AlertSeverity.MODERATE.rank) ||
                        (dist <= 150.0)
                }
                .take(5)
                .map { ev ->
                    val cat = when (ev.category) {
                        DisasterCategory.EARTHQUAKE -> AlertCategory.EARTHQUAKE
                        DisasterCategory.TSUNAMI -> AlertCategory.TSUNAMI
                        DisasterCategory.CYCLONE -> AlertCategory.CYCLONE
                        DisasterCategory.FLOOD -> AlertCategory.RIVER_FLOOD
                        DisasterCategory.WILDFIRE -> AlertCategory.WILDFIRE
                        DisasterCategory.VOLCANO -> AlertCategory.VOLCANO
                        DisasterCategory.LANDSLIDE -> AlertCategory.LANDSLIDE
                        DisasterCategory.DROUGHT -> AlertCategory.DROUGHT
                        DisasterCategory.SEVERE_STORM -> AlertCategory.SEVERE_WEATHER
                        else -> AlertCategory.OTHER
                    }
                    val distKm = ev.distanceKm?.toInt() ?: 0
                    WeatherAlert(
                        id = "local_dis_${ev.id}",
                        title = "Local ${ev.category.label} (${distKm} km): ${ev.title}",
                        category = cat,
                        severity = ev.severity,
                        urgency = "Immediate",
                        certainty = "Observed",
                        sourceName = ev.source,
                        issuingAuthority = ev.source,
                        origin = ev.origin,
                        issueTimeIso = ev.eventTimeIso,
                        startTimeIso = ev.eventTimeIso,
                        expiryTimeIso = "Active Monitor",
                        affectedArea = "${ev.locationName} (~$distKm km from ${location.name})",
                        distanceKm = ev.distanceKm,
                        latitude = ev.latitude,
                        longitude = ev.longitude,
                        description = "${ev.category.label} detected ~$distKm km from ${location.name}. Status: ${ev.status}.",
                        instruction = "Open Disaster & Emergency Tips for immediate Before/During/After survival actions."
                    )
                }

            // Synthesize transparent MODEL_ESTIMATE local alerts for severe weather, UV, wet-bulb, flood & AQI
            val derivedAlerts = deriveWeatherAlerts(location, weatherBundle, flood, aqi)
            var mergedAlerts = (bmd.alerts + nws + customAlerts + nearbyDisasterAlerts + derivedAlerts)
                .distinctBy { it.id }
                .sortedByDescending { it.severity.rank }

            val alertCacheKey = "alerts_${location.id}"
            if (mergedAlerts.isEmpty() && nws.isEmpty() && weatherBundle == null) {
                val cached = dao.getCachedPayload(alertCacheKey)
                if (cached != null) {
                    mergedAlerts = runCatching { alertAdapter.fromJson(cached.payloadJson) }.getOrNull().orEmpty()
                    if (mergedAlerts.isNotEmpty()) isOffline = true
                }
            } else {
                runCatching {
                    dao.putCachedPayload(CachedPayloadEntity(alertCacheKey, "alerts", alertAdapter.toJson(mergedAlerts), System.currentTimeMillis()))
                }
            }

            val tsunamiEvent = mergedDisasters.firstOrNull { it.tsunamiFlag || it.category == DisasterCategory.TSUNAMI }
            val tsunamiStatus = if (tsunamiEvent != null) {
                TsunamiStatus(
                    activeWarning = true,
                    statusLabel = "Tsunami Watch / Flag Active",
                    region = tsunamiEvent.locationName,
                    issueTimeIso = tsunamiEvent.eventTimeIso,
                    expiryTimeIso = "Active — Monitor PTWC/NOAA/USGS",
                    source = tsunamiEvent.source,
                    latitude = tsunamiEvent.latitude,
                    longitude = tsunamiEvent.longitude
                )
            } else {
                TsunamiStatus(
                    activeWarning = false,
                    statusLabel = "No Active Tsunami Warning",
                    region = "Global Pacific / Indian Ocean Basins",
                    issueTimeIso = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }.format(Date()),
                    expiryTimeIso = "None",
                    source = "USGS / GDACS",
                    latitude = null,
                    longitude = null
                )
            }

            AlertsAndDisastersBundle(
                alerts = mergedAlerts,
                disasters = mergedDisasters,
                floodOutlook = flood,
                tsunamiStatus = tsunamiStatus,
                bmdBulletin = bmd,
                isOfflineCache = isOffline,
                fetchedEpochMs = System.currentTimeMillis()
            )
        }
    }

    internal fun deriveWeatherAlerts(
        loc: SavedLocation,
        weather: WeatherBundle?,
        flood: FloodOutlook?,
        aqi: AirQualityData? = null
    ): List<WeatherAlert> {
        if (weather == null) return emptyList()
        val list = mutableListOf<WeatherAlert>()
        val nowIso = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val cur = weather.current
        val next6 = weather.hourly.take(6)
        val next24 = weather.hourly.take(24)
        val maxGust = next24.mapNotNull { it.windGustKmh ?: it.windSpeedKmh }.maxOrNull() ?: cur.windGustKmh ?: 0.0
        val rain24 = next24.mapNotNull { it.precipitationMm }.sum()

        fun buildLocalAlert(
            id: String,
            title: String,
            category: AlertCategory,
            severity: AlertSeverity,
            urgency: String,
            expiry: String,
            desc: String,
            instruction: String? = null
        ) = WeatherAlert(
            id = id,
            title = title,
            category = category,
            severity = severity,
            urgency = urgency,
            certainty = "Likely",
            sourceName = "SkyPulse Meteorological Engine",
            issuingAuthority = "Forecast Model Detection",
            origin = DataOrigin.MODEL_ESTIMATE,
            issueTimeIso = nowIso,
            startTimeIso = nowIso,
            expiryTimeIso = expiry,
            affectedArea = loc.name,
            distanceKm = 0.0,
            latitude = loc.latitude,
            longitude = loc.longitude,
            description = desc,
            instruction = instruction
        )

        val incomingThunder = next6.firstOrNull {
            it.condition == WeatherCondition.THUNDERSTORM || (it.capeJoulesKg ?: 0.0) >= 1200.0
        }
        if (incomingThunder != null || (cur.capeJoulesKg ?: 0.0) >= 1500.0) {
            val hhmm = incomingThunder?.isoTime?.substringAfter("T", "")?.take(5)?.ifBlank { "Now" } ?: "Now"
            val capeVal = (incomingThunder?.capeJoulesKg ?: cur.capeJoulesKg ?: 0.0).toInt()
            list += buildLocalAlert(
                id = "derived_thunder_${loc.id}",
                title = "Incoming Thunderstorm Warning (~$hhmm)",
                category = AlertCategory.THUNDERSTORM,
                severity = if (capeVal >= 1800) AlertSeverity.SEVERE else AlertSeverity.MODERATE,
                urgency = "Immediate",
                expiry = "+6h",
                desc = "Convective thunderstorm activity detected around $hhmm" +
                    if (capeVal > 0) " (CAPE $capeVal J/kg)." else ".",
                instruction = "Avoid open water, tall isolated trees, and secure loose outdoor objects."
            )
        }

        val incomingSnow = next6.firstOrNull {
            it.condition == WeatherCondition.SNOW || (it.snowCm ?: 0.0) >= 0.2
        }
        val snowSum24 = next24.mapNotNull { it.snowCm }.sum()
        if (incomingSnow != null || (cur.snowCm ?: 0.0) >= 0.2 || snowSum24 >= 1.0) {
            val hhmm = incomingSnow?.isoTime?.substringAfter("T", "")?.take(5)?.ifBlank { "Now" } ?: "Now"
            list += buildLocalAlert(
                id = "derived_snow_${loc.id}",
                title = "Incoming Snow Warning (~$hhmm)",
                category = AlertCategory.SNOW,
                severity = if (snowSum24 >= 10.0 || (incomingSnow?.snowCm ?: 0.0) >= 3.0) AlertSeverity.SEVERE else AlertSeverity.MODERATE,
                urgency = "Expected",
                expiry = "+12h",
                desc = "Snowfall approaching around $hhmm (24h modeled accumulation ${String.format(Locale.US, "%.1f", snowSum24)} cm).",
                instruction = "Allow extra travel time and prepare thermal winter outerwear."
            )
        }

        val incomingSleet = next6.firstOrNull { it.condition == WeatherCondition.SLEET }
        if (incomingSleet != null) {
            val hhmm = incomingSleet.isoTime.substringAfter("T", "").take(5).ifBlank { "Soon" }
            list += buildLocalAlert(
                id = "derived_ice_${loc.id}",
                title = "Freezing Rain & Sleet Advisory (~$hhmm)",
                category = AlertCategory.ICE,
                severity = AlertSeverity.SEVERE,
                urgency = "Expected",
                expiry = "+6h",
                desc = "Freezing precipitation / icy glaze risk expected around $hhmm at ${String.format(Locale.US, "%.1f", incomingSleet.temperatureC)}°C.",
                instruction = "Watch for slippery black ice on bridges, sidewalks, and roads."
            )
        }

        val incomingHeavyOrLikelyRain = next6.firstOrNull {
            it.condition == WeatherCondition.HEAVY_RAIN ||
                it.condition == WeatherCondition.RAIN ||
                (it.precipitationProbabilityPercent ?: 0) >= 65 ||
                (it.precipitationMm ?: 0.0) >= 1.5
        }
        if (rain24 >= 50.0 || incomingHeavyOrLikelyRain != null) {
            val hhmm = incomingHeavyOrLikelyRain?.isoTime?.substringAfter("T", "")?.take(5)?.ifBlank { "Now" } ?: "Today"
            val prob = incomingHeavyOrLikelyRain?.precipitationProbabilityPercent ?: cur.rainProbabilityPercent ?: 70
            val isHeavy = rain24 >= 50.0 || incomingHeavyOrLikelyRain?.condition == WeatherCondition.HEAVY_RAIN ||
                (incomingHeavyOrLikelyRain?.precipitationMm ?: 0.0) >= 7.0
            list += buildLocalAlert(
                id = "derived_rain_${loc.id}",
                title = if (isHeavy) "Incoming Heavy Rain Warning (~$hhmm)" else "Incoming Rain Advisory (~$hhmm · $prob%)",
                category = AlertCategory.HEAVY_RAIN,
                severity = when {
                    rain24 >= 100.0 -> AlertSeverity.SEVERE
                    isHeavy -> AlertSeverity.MODERATE
                    else -> AlertSeverity.MINOR
                },
                urgency = "Expected",
                expiry = "+12h",
                desc = "Incoming rain near $hhmm ($prob% chance; 24h modeled rainfall ${rain24.toInt()} mm).",
                instruction = "Carry waterproof rain gear and watch for surface water ponding."
            )
        }

        if (maxGust >= 62.0) {
            list += buildLocalAlert(
                id = "derived_wind_${loc.id}",
                title = "Strong Gale / Storm Wind Advisory (${maxGust.toInt()} km/h)",
                category = if (maxGust >= 89.0) AlertCategory.CYCLONE else AlertCategory.STRONG_WIND,
                severity = if (maxGust >= 89.0) AlertSeverity.EXTREME else AlertSeverity.SEVERE,
                urgency = "Expected",
                expiry = "+24h",
                desc = "Modeled peak wind gusts reach ${maxGust.toInt()} km/h over the next 24 hours.",
                instruction = "Secure loose outdoor items, stay clear of unstable trees/scaffolding, and follow local shelter notices."
            )
        }

        val denseFogHour = next6.firstOrNull { it.condition == WeatherCondition.FOG || (it.visibilityKm ?: 10.0) < 0.8 }
        if ((cur.visibilityKm ?: 10.0) < 0.8 || denseFogHour != null) {
            val vis = cur.visibilityKm ?: denseFogHour?.visibilityKm ?: 0.5
            list += buildLocalAlert(
                id = "derived_fog_${loc.id}",
                title = "Dense Fog & Low Visibility (${String.format(Locale.US, "%.1f", vis)} km)",
                category = AlertCategory.FOG,
                severity = AlertSeverity.MODERATE,
                urgency = "Immediate",
                expiry = "+6h",
                desc = "Surface visibility below 1 km; exercise caution while driving or navigating.",
                instruction = "Use low-beam headlights and fog lights, increase following distance, and avoid high speeds."
            )
        }

        val peakTemp24 = (listOf(cur.heatIndexC ?: cur.temperatureC) + next24.map { it.feelsLikeC ?: it.temperatureC }).max()
        if (peakTemp24 >= 39.0) {
            list += buildLocalAlert(
                id = "derived_heat_${loc.id}",
                title = "Extreme Heat & Thermal Stress (${peakTemp24.toInt()}°C feels like)",
                category = AlertCategory.EXTREME_HEAT,
                severity = if (peakTemp24 >= 42.0) AlertSeverity.SEVERE else AlertSeverity.MODERATE,
                urgency = "Expected",
                expiry = "+24h",
                desc = "Peak apparent temperature reaches ${peakTemp24.toInt()}°C. Hydrate frequently and limit midday exertion.",
                instruction = "Drink water regularly, stay in shaded/ventilated areas 11:00–16:00, and check on vulnerable neighbors."
            )
        }

        val minTemp24 = (listOf(cur.windChillC ?: cur.temperatureC) + next24.map { it.temperatureC }).min()
        if (minTemp24 <= -2.0) {
            list += buildLocalAlert(
                id = "derived_cold_${loc.id}",
                title = "Freezing Cold / Frost Warning (${minTemp24.toInt()}°C)",
                category = AlertCategory.EXTREME_COLD,
                severity = if (minTemp24 <= -10.0) AlertSeverity.SEVERE else AlertSeverity.MODERATE,
                urgency = "Expected",
                expiry = "+24h",
                desc = "Temperatures drop to ${minTemp24.toInt()}°C. Protect exposed pipes, crops, and wear insulated layers.",
                instruction = "Wear insulated layers, cover sensitive plants/seedlings overnight, and keep indoor heating safely ventilated."
            )
        }

        val peakHourlyRain = next24.mapNotNull { it.rainMm ?: it.precipitationMm }.maxOrNull() ?: cur.rainMm ?: 0.0
        if (peakHourlyRain >= 15.0 || rain24 >= 75.0) {
            list += buildLocalAlert(
                id = "derived_flash_flood_${loc.id}",
                title = "Flash Flood & Urban Waterlogging Risk (${rain24.toInt()} mm/24h)",
                category = AlertCategory.FLASH_FLOOD,
                severity = if (peakHourlyRain >= 25.0 || rain24 >= 110.0) AlertSeverity.SEVERE else AlertSeverity.MODERATE,
                urgency = "Immediate",
                expiry = "+12h",
                desc = "Intense rain rate (${String.format(Locale.US, "%.1f", peakHourlyRain)} mm/h peak, ${rain24.toInt()} mm/24h) can trigger local street flooding or slope saturation.",
                instruction = "Never walk or drive across flooded streets or underpasses. Elevate ground-floor valuables."
            )
        }

        val wetBulb = cur.wetBulbTempC ?: 0.0
        if (wetBulb >= 28.0) {
            list += buildLocalAlert(
                id = "derived_wetbulb_${loc.id}",
                title = "Dangerous Wet-Bulb Heat Stress (${String.format(Locale.US, "%.1f", wetBulb)}°C)",
                category = AlertCategory.EXTREME_HEAT,
                severity = if (wetBulb >= 30.5) AlertSeverity.EXTREME else AlertSeverity.SEVERE,
                urgency = "Immediate",
                expiry = "+8h",
                desc = "Humid heat pushes Wet-Bulb temperature to ${String.format(Locale.US, "%.1f", wetBulb)}°C, sharply reducing body sweat cooling.",
                instruction = "Stop strenuous outdoor work, use shaded fans/water cooling, and drink ORS electrolytes."
            )
        }

        val maxUv = maxOf(cur.uvIndex ?: 0.0, next24.mapNotNull { it.uvIndex }.maxOrNull() ?: 0.0)
        if (maxUv >= 8.0) {
            list += buildLocalAlert(
                id = "derived_uv_${loc.id}",
                title = "Very High / Extreme UV Alert (UV ${maxUv.toInt()})",
                category = AlertCategory.SEVERE_WEATHER,
                severity = if (maxUv >= 11.0) AlertSeverity.MODERATE else AlertSeverity.MINOR,
                urgency = "Expected",
                expiry = "+8h",
                desc = "Peak solar UV index reaches ${String.format(Locale.US, "%.1f", maxUv)} in ${loc.name}. Unprotected skin can burn rapidly.",
                instruction = "Apply SPF 30+ sunscreen, wear UV sunglasses and hat between 10:00 and 15:30."
            )
        }

        val usAqi = aqi?.usAqi ?: 0
        if (usAqi >= 151) {
            list += buildLocalAlert(
                id = "derived_aqi_${loc.id}",
                title = "Local Unhealthy Air Quality Alert (US AQI $usAqi)",
                category = AlertCategory.OTHER,
                severity = if (usAqi >= 201) AlertSeverity.SEVERE else AlertSeverity.MODERATE,
                urgency = "Immediate",
                expiry = "+12h",
                desc = "Local air quality is ${aqi?.category?.label ?: "Unhealthy"} (US AQI $usAqi). ${aqi?.healthGuidance ?: ""}",
                instruction = "Wear a fitted N95/KN95 mask outdoors and keep windows closed."
            )
        }

        if (flood != null && flood.riskLevel.contains("Elevated", ignoreCase = true)) {
            list += WeatherAlert(
                id = "derived_flood_${loc.id}",
                title = "Elevated River Flood Outlook",
                category = AlertCategory.RIVER_FLOOD,
                severity = AlertSeverity.SEVERE,
                urgency = "Expected",
                certainty = "Model Estimate",
                sourceName = "Open-Meteo GloFAS Flood Model",
                issuingAuthority = "Hydrological Forecast Model",
                origin = DataOrigin.MODEL_ESTIMATE,
                issueTimeIso = nowIso,
                startTimeIso = nowIso,
                expiryTimeIso = "+7d",
                affectedArea = loc.name,
                distanceKm = 0.0,
                latitude = loc.latitude,
                longitude = loc.longitude,
                description = flood.summary,
                instruction = "Monitor local river embankments and prepare emergency Go-Bag if living on floodplains."
            )
        }
        if (rain24 >= 120.0 && (cur.soilMoistureM3 ?: 0.0) >= 0.36) {
            list += buildLocalAlert(
                id = "derived_landslide_${loc.id}",
                title = "Slope Saturation & Landslide Precaution (${rain24.toInt()} mm/24h)",
                category = AlertCategory.LANDSLIDE,
                severity = AlertSeverity.MODERATE,
                urgency = "Expected",
                expiry = "+24h",
                desc = "Heavy rainfall onto saturated soil increases hillside and embankment instability risk.",
                instruction = "Stay alert near steep slopes, retaining walls, or hillside roads; relocate if cracking or mudflow appears."
            )
        }
        return list
    }
}
