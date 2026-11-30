package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.AlarmEntity
import com.example.data.local.AstronomyReminderEntity
import com.example.data.local.CachedPayloadEntity
import com.example.data.local.CustomRssFeedEntity
import com.example.data.local.NoteEntity
import com.example.data.local.SkyPulseDao
import com.example.data.remote.*
import com.example.domain.calc.BanglaCalendarCalculator
import com.example.domain.calc.HijriCalendarCalculator
import com.example.domain.calc.MeteorologyCalculator
import com.example.domain.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository(
    private val dao: SkyPulseDao,
    private val networkClient: NetworkClient,
    private val openMeteo: OpenMeteoProvider,
    private val metNorway: MetNorwayProvider,
    private val weatherApi: WeatherApiProvider,
    private val accuWeather: AccuWeatherProvider,
    private val tomorrowIo: TomorrowIoProvider,
    private val weatherbit: WeatherbitProvider,
    private val googleWeather: GoogleWeatherProvider,
    private val personalAiClient: PersonalAiAdvisorClient,
    private val radarService: RadarService,
    private val rssNewsService: RssNewsService,
    private val extendedWeatherService: ExtendedWeatherService? = null
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val bundleAdapter = moshi.adapter(WeatherBundle::class.java)
    private val aqiAdapter = moshi.adapter(AirQualityData::class.java)
    private val radarAdapter = moshi.adapter(RadarTimeline::class.java)
    private val newsListType = Types.newParameterizedType(List::class.java, WeatherNewsArticle::class.java)
    private val newsAdapter = moshi.adapter<List<WeatherNewsArticle>>(newsListType)

    private val providers: Map<ProviderId, WeatherProvider> = mapOf(
        ProviderId.OPEN_METEO to openMeteo,
        ProviderId.MET_NORWAY to metNorway,
        ProviderId.WEATHER_API to weatherApi,
        ProviderId.ACCU_WEATHER to accuWeather,
        ProviderId.TOMORROW_IO to tomorrowIo,
        ProviderId.WEATHERBIT to weatherbit,
        ProviderId.GOOGLE_WEATHER to googleWeather
    )

    fun resolveApiKey(providerId: ProviderId, personal: PersonalApiKeys): String? = when (providerId) {
        ProviderId.WEATHER_API -> personal.weatherApiKey.takeIf { it.isConfiguredApiKey() }
            ?: BuildConfig.WEATHERAPI_KEY.takeIf { it.isConfiguredApiKey() }
        ProviderId.ACCU_WEATHER -> personal.accuWeatherKey.takeIf { it.isConfiguredApiKey() }
            ?: BuildConfig.ACCUWEATHER_KEY.takeIf { it.isConfiguredApiKey() }
        ProviderId.TOMORROW_IO -> personal.tomorrowIoKey.takeIf { it.isConfiguredApiKey() }
            ?: BuildConfig.TOMORROWIO_KEY.takeIf { it.isConfiguredApiKey() }
        ProviderId.WEATHERBIT -> personal.weatherbitKey.takeIf { it.isConfiguredApiKey() }
            ?: BuildConfig.WEATHERBIT_KEY.takeIf { it.isConfiguredApiKey() }
        ProviderId.GOOGLE_WEATHER -> personal.googleWeatherKey.takeIf { it.isConfiguredApiKey() }
            ?: BuildConfig.GOOGLE_WEATHER_API_KEY.takeIf { it.isConfiguredApiKey() }
        else -> null
    }

    suspend fun getWeather(
        location: SavedLocation,
        prefs: UserPreferences,
        forceRefresh: Boolean = false
    ): Result<WeatherBundle> = withContext(Dispatchers.IO) {
        val modeSuffix = if (prefs.combineWeatherApis) "ens" else "single"
        val cacheKey = "weather_${location.id}_$modeSuffix"
        if (!forceRefresh) {
            val cached = dao.getCachedPayload(cacheKey)
            if (cached != null && System.currentTimeMillis() - cached.updatedEpochMs < 10 * 60 * 1000L) {
                val decoded = runCatching { bundleAdapter.fromJson(cached.payloadJson) }.getOrNull()
                if (decoded != null) return@withContext Result.success(decoded)
            }
        }

        val healthList = mutableListOf<ProviderHealth>()
        var winningSnapshot: ProviderSnapshot? = null
        var fallbackReason: String? = null
        val requested = if (prefs.autoProvider) null else prefs.selectedProvider
        var isCombined = false
        var combinedSummary: String? = null
        var comparisonsForInsights = emptyList<ProviderComparisonEntry>()

        if (prefs.combineWeatherApis) {
            val candidateIds = listOf(
                ProviderId.OPEN_METEO,
                ProviderId.MET_NORWAY,
                ProviderId.WEATHER_API,
                ProviderId.ACCU_WEATHER,
                ProviderId.TOMORROW_IO,
                ProviderId.WEATHERBIT,
                ProviderId.GOOGLE_WEATHER
            ).filter { pid ->
                !pid.requiresKey || resolveApiKey(pid, prefs.personalKeys) != null
            }

            val results = coroutineScope {
                candidateIds.map { pid ->
                    async {
                        val provider = providers[pid] ?: return@async pid to ProviderResult.Failure(pid, "Unavailable", 0L)
                        val key = resolveApiKey(pid, prefs.personalKeys)
                        pid to provider.fetchWeather(location.latitude, location.longitude, location.timezoneId, key)
                    }
                }.awaitAll()
            }

            val successfulSnapshots = mutableListOf<ProviderSnapshot>()
            results.forEachIndexed { idx, (pid, res) ->
                when (res) {
                    is ProviderResult.Success -> {
                        successfulSnapshots += res.snapshot
                        healthList += ProviderHealth(
                            providerId = pid,
                            isAvailable = true,
                            isFallback = idx > 0,
                            lastSuccessEpochMs = res.snapshot.fetchedEpochMs,
                            responseTimeMs = res.snapshot.responseTimeMs,
                            errorMessage = null
                        )
                    }
                    is ProviderResult.MissingApiKey -> {
                        healthList += ProviderHealth(pid, false, false, null, null, res.message)
                    }
                    is ProviderResult.Failure -> {
                        healthList += ProviderHealth(pid, false, false, null, res.responseTimeMs, res.reason)
                    }
                }
            }

            if (successfulSnapshots.size >= 2) {
                isCombined = true
                winningSnapshot = blendEnsembleSnapshots(successfulSnapshots, prefs.selectedProvider)
                val temps = successfulSnapshots.map { it.current.temperatureC }
                val spread = ((temps.maxOrNull() ?: 0.0) - (temps.minOrNull() ?: 0.0)).coerceAtLeast(0.0)
                combinedSummary = "Blended ${successfulSnapshots.size} APIs (${
                    successfulSnapshots.joinToString(" + ") { it.providerId.displayName }
                } · spread ${String.format(Locale.US, "%.1f", spread)}°C)"
                comparisonsForInsights = successfulSnapshots.map { s ->
                    ProviderComparisonEntry(
                        providerId = s.providerId,
                        status = "Online",
                        fetchedEpochMs = s.fetchedEpochMs,
                        responseTimeMs = s.responseTimeMs,
                        temperatureC = s.current.temperatureC,
                        feelsLikeC = s.current.feelsLikeC,
                        rainProbabilityPercent = s.current.rainProbabilityPercent,
                        precipitationMm = s.current.precipitationMm,
                        windSpeedKmh = s.current.windSpeedKmh,
                        humidityPercent = s.current.humidityPercent,
                        pressureHpa = s.current.pressureHpa,
                        uvIndex = s.current.uvIndex,
                        conditionLabel = s.current.conditionLabel,
                        error = null
                    )
                }
            } else if (successfulSnapshots.size == 1) {
                winningSnapshot = successfulSnapshots.first()
                combinedSummary = "Single reachable source (${winningSnapshot.providerId.displayName})"
            }
        }

        if (winningSnapshot == null) {
            val orderedChain = buildFallbackChain(prefs.autoProvider, prefs.selectedProvider)
            for ((idx, pid) in orderedChain.withIndex()) {
                val provider = providers[pid] ?: continue
                val key = resolveApiKey(pid, prefs.personalKeys)
                when (val res = provider.fetchWeather(location.latitude, location.longitude, location.timezoneId, key)) {
                    is ProviderResult.Success -> {
                        healthList += ProviderHealth(
                            providerId = pid,
                            isAvailable = true,
                            isFallback = idx > 0,
                            lastSuccessEpochMs = res.snapshot.fetchedEpochMs,
                            responseTimeMs = res.snapshot.responseTimeMs,
                            errorMessage = null
                        )
                        if (winningSnapshot == null) {
                            winningSnapshot = res.snapshot
                            break
                        }
                    }
                    is ProviderResult.MissingApiKey -> {
                        healthList += ProviderHealth(
                            providerId = pid,
                            isAvailable = false,
                            isFallback = false,
                            lastSuccessEpochMs = null,
                            responseTimeMs = null,
                            errorMessage = res.message
                        )
                        if (idx == 0 && !prefs.autoProvider) {
                            fallbackReason = "${pid.displayName}: ${res.message}"
                        }
                    }
                    is ProviderResult.Failure -> {
                        healthList += ProviderHealth(
                            providerId = pid,
                            isAvailable = false,
                            isFallback = false,
                            lastSuccessEpochMs = null,
                            responseTimeMs = res.responseTimeMs,
                            errorMessage = res.reason
                        )
                        if (idx == 0 && fallbackReason == null) {
                            fallbackReason = "${pid.displayName} failed (${res.reason})"
                        }
                    }
                }
            }
        }

        if (winningSnapshot == null) {
            val cached = dao.getCachedPayload(cacheKey)
                ?: dao.getCachedPayload("weather_${location.id}_single")
                ?: dao.getCachedPayload("weather_${location.id}_ens")
            val decoded = cached?.let { runCatching { bundleAdapter.fromJson(it.payloadJson) }.getOrNull() }
            if (decoded != null) {
                return@withContext Result.success(
                    decoded.copy(
                        isOfflineCache = true,
                        providerHealthList = healthList
                    )
                )
            }
            return@withContext Result.failure(
                IllegalStateException(fallbackReason ?: "All weather providers unreachable and no offline cache available.")
            )
        }

        val (aqi, nearbyObs) = coroutineScope {
            val aqiDef = async { getAirQuality(location, forceRefresh = forceRefresh).getOrNull() }
            val obsDef = async { extendedWeatherService?.fetchNearbyLocalObservations(location.latitude, location.longitude).orEmpty() }
            aqiDef.await() to obsDef.await()
        }
        val localObs = nearbyObs.firstOrNull()
        val insights = MeteorologyCalculator.buildInsights(
            winningSnapshot.current,
            winningSnapshot.hourly,
            comparisonsForInsights
        )
        val summary = MeteorologyCalculator.generateHumanSummary(
            winningSnapshot.current,
            winningSnapshot.hourly,
            aqi,
            prefs.temperatureUnit
        )
        val advisor = MeteorologyCalculator.generateDailyAdvisor(
            winningSnapshot.current,
            winningSnapshot.hourly,
            aqi,
            emptyList(),
            emptyList()
        ).toMutableList()

        var aiEnhancedBrief: String? = null
        if (prefs.personalKeys.personalAiEnabled && prefs.personalKeys.personalAiKey.isNotBlank()) {
            val contextPrompt = "${location.name}: ${summary.joinToString(" ")} AQI: ${aqi?.usAqi ?: "unknown"}"
            personalAiClient.generateOptionalPersonalBrief(prefs.personalKeys, contextPrompt)?.let { aiText ->
                aiEnhancedBrief = aiText
                advisor.add(0, "Personal AI Brief: $aiText")
            }
        }

        val todayAnalysis = MeteorologyCalculator.buildTodayAiAnalysis(
            current = winningSnapshot.current,
            hourly = winningSnapshot.hourly,
            daily = winningSnapshot.daily,
            aqi = aqi,
            unit = prefs.temperatureUnit,
            aiEnhancedSummary = aiEnhancedBrief
        )

        val usedFallback = !isCombined && (
            (!prefs.autoProvider && winningSnapshot.providerId != prefs.selectedProvider) ||
                (prefs.autoProvider && fallbackReason != null)
            )

        val enrichedHourly = enrichHourlyForecast(winningSnapshot.hourly)
        val enrichedDaily = enrichDailyForecast(winningSnapshot.daily, enrichedHourly)

        val bundle = WeatherBundle(
            location = location,
            activeProvider = winningSnapshot.providerId,
            requestedProvider = requested,
            usedFallback = usedFallback,
            fallbackReason = if (usedFallback) fallbackReason ?: "Switched to ${winningSnapshot.providerId.displayName}" else null,
            isOfflineCache = false,
            lastUpdatedEpochMs = winningSnapshot.fetchedEpochMs,
            current = winningSnapshot.current,
            hourly = enrichedHourly,
            daily = enrichedDaily,
            insights = insights,
            summaryLines = summary,
            dailyAdvisorLines = advisor,
            providerHealthList = healthList,
            comparisons = comparisonsForInsights,
            todayAiAnalysis = todayAnalysis,
            isCombinedEnsemble = isCombined,
            combinedSourcesSummary = combinedSummary,
            localObservation = localObs,
            nearbyObservations = nearbyObs
        )

        runCatching {
            val json = bundleAdapter.toJson(bundle)
            dao.putCachedPayload(CachedPayloadEntity(cacheKey, "weather", json, bundle.lastUpdatedEpochMs))
        }

        Result.success(bundle)
    }

    fun blendEnsembleSnapshots(
        snapshots: List<ProviderSnapshot>,
        preferredPrimary: ProviderId
    ): ProviderSnapshot {
        val anchor = snapshots.firstOrNull { it.providerId == ProviderId.OPEN_METEO }
            ?: snapshots.firstOrNull { it.providerId == preferredPrimary }
            ?: snapshots.first()

        fun avgDouble(extract: (CurrentWeather) -> Double?): Double? {
            val vals = snapshots.mapNotNull { extract(it.current) }
            return if (vals.isEmpty()) null else vals.average()
        }
        fun avgInt(extract: (CurrentWeather) -> Int?): Int? {
            val vals = snapshots.mapNotNull { extract(it.current) }
            return if (vals.isEmpty()) null else vals.average().roundToInt()
        }

        val curTemp = snapshots.map { it.current.temperatureC }.average()
        val curFeels = snapshots.map { it.current.feelsLikeC }.average()
        val blendedCurrent = anchor.current.copy(
            temperatureC = curTemp,
            feelsLikeC = curFeels,
            humidityPercent = avgInt { it.humidityPercent },
            dewPointC = avgDouble { it.dewPointC },
            pressureHpa = avgDouble { it.pressureHpa },
            windSpeedKmh = avgDouble { it.windSpeedKmh },
            windGustKmh = avgDouble { it.windGustKmh },
            visibilityKm = avgDouble { it.visibilityKm },
            cloudCoverPercent = avgInt { it.cloudCoverPercent },
            precipitationMm = avgDouble { it.precipitationMm },
            rainProbabilityPercent = avgInt { it.rainProbabilityPercent },
            uvIndex = avgDouble { it.uvIndex },
            surfacePressureHpa = avgDouble { it.surfacePressureHpa },
            vaporPressureDeficitKpa = avgDouble { it.vaporPressureDeficitKpa },
            evapotranspirationMm = avgDouble { it.evapotranspirationMm },
            showersMm = avgDouble { it.showersMm },
            snowDepthCm = avgDouble { it.snowDepthCm }
        )

        val blendedHourly = anchor.hourly.map { baseHour ->
            val matching = snapshots.mapNotNull { snap ->
                snap.hourly.firstOrNull { it.isoTime.take(13) == baseHour.isoTime.take(13) }
            }
            if (matching.size <= 1) {
                baseHour
            } else {
                baseHour.copy(
                    temperatureC = matching.map { it.temperatureC }.average(),
                    feelsLikeC = matching.mapNotNull { it.feelsLikeC }.takeIf { it.isNotEmpty() }?.average() ?: baseHour.feelsLikeC,
                    precipitationMm = matching.mapNotNull { it.precipitationMm }.takeIf { it.isNotEmpty() }?.average() ?: baseHour.precipitationMm,
                    precipitationProbabilityPercent = matching.mapNotNull { it.precipitationProbabilityPercent }
                        .takeIf { it.isNotEmpty() }?.average()?.roundToInt() ?: baseHour.precipitationProbabilityPercent,
                    windSpeedKmh = matching.mapNotNull { it.windSpeedKmh }.takeIf { it.isNotEmpty() }?.average() ?: baseHour.windSpeedKmh,
                    humidityPercent = matching.mapNotNull { it.humidityPercent }.takeIf { it.isNotEmpty() }?.average()?.roundToInt() ?: baseHour.humidityPercent,
                    pressureHpa = matching.mapNotNull { it.pressureHpa }.takeIf { it.isNotEmpty() }?.average() ?: baseHour.pressureHpa
                )
            }
        }

        val blendedDaily = anchor.daily.map { baseDay ->
            val matching = snapshots.mapNotNull { snap ->
                snap.daily.firstOrNull { it.isoDate.take(10) == baseDay.isoDate.take(10) }
            }
            if (matching.size <= 1) {
                baseDay
            } else {
                baseDay.copy(
                    tempMaxC = matching.map { it.tempMaxC }.average(),
                    tempMinC = matching.map { it.tempMinC }.average(),
                    rainProbabilityPercent = matching.mapNotNull { it.rainProbabilityPercent }
                        .takeIf { it.isNotEmpty() }?.average()?.roundToInt() ?: baseDay.rainProbabilityPercent,
                    rainAmountMm = matching.mapNotNull { it.rainAmountMm }.takeIf { it.isNotEmpty() }?.average() ?: baseDay.rainAmountMm,
                    windMaxKmh = matching.mapNotNull { it.windMaxKmh }.takeIf { it.isNotEmpty() }?.average() ?: baseDay.windMaxKmh
                )
            }
        }

        return anchor.copy(
            current = blendedCurrent,
            hourly = blendedHourly,
            daily = blendedDaily,
            responseTimeMs = snapshots.maxOf { it.responseTimeMs }
        )
    }

    fun observeTripPlans(): Flow<List<SavedTripPlan>> =
        dao.observeTripPlans().map { list -> list.map { it.toDomain() } }

    suspend fun saveTripPlan(plan: SavedTripPlan) = withContext(Dispatchers.IO) {
        dao.upsertTripPlan(com.example.data.local.TripPlanEntity.fromDomain(plan))
    }

    suspend fun deleteTripPlan(id: String) = withContext(Dispatchers.IO) {
        dao.deleteTripPlan(id)
    }

    fun observeCustomRssFeeds(): Flow<List<NewsFeedSource>> =
        dao.observeCustomRssFeeds().map { list -> list.map { it.toDomain() } }

    suspend fun addCustomRssFeed(title: String, url: String, category: String = "Custom RSS") = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return@withContext
        val cleanTitle = title.trim().ifBlank { cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore("/") }
        dao.upsertCustomRssFeed(
            CustomRssFeedEntity(
                id = cleanUrl.hashCode().toString(),
                title = cleanTitle,
                url = cleanUrl,
                category = category,
                createdEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomRssFeed(id: String) = withContext(Dispatchers.IO) {
        dao.deleteCustomRssFeed(id)
    }

    suspend fun loadWeatherNews(
        language: AppLanguage,
        forceRefresh: Boolean = false,
        personalKeys: PersonalApiKeys = PersonalApiKeys(),
        location: SavedLocation? = null
    ): List<WeatherNewsArticle> =
        withContext(Dispatchers.IO) {
            val cacheKey = "news_${language.code}_${location?.id ?: "global"}"
            val customList: List<NewsFeedSource> = runCatching {
                dao.observeCustomRssFeeds().firstOrNull()?.map { it.toDomain() }.orEmpty()
            }.getOrDefault(emptyList())
            val hasCustomExtras = customList.isNotEmpty() ||
                personalKeys.customNewsFeedUrl.isNotBlank() ||
                personalKeys.newsApiKey.isConfiguredApiKey()

            if (!forceRefresh && !hasCustomExtras) {
                val cached = dao.getCachedPayload(cacheKey)
                if (cached != null && System.currentTimeMillis() - cached.updatedEpochMs < 2 * 60 * 1000L) {
                    val decoded = runCatching { newsAdapter.fromJson(cached.payloadJson) }.getOrNull()
                    if (!decoded.isNullOrEmpty()) return@withContext decoded
                }
            }

            val fetched = rssNewsService.fetchAllFeeds(
                language = language,
                customFeeds = customList,
                newsApiKey = personalKeys.newsApiKey,
                extraFeedUrl = personalKeys.customNewsFeedUrl,
                location = location,
                forceRefresh = forceRefresh
            )
            if (fetched.isNotEmpty()) {
                runCatching {
                    dao.putCachedPayload(
                        CachedPayloadEntity(cacheKey, "news", newsAdapter.toJson(fetched), System.currentTimeMillis())
                    )
                }
                return@withContext fetched
            }

            val fallback = dao.getCachedPayload(cacheKey)?.let {
                runCatching { newsAdapter.fromJson(it.payloadJson) }.getOrNull()
            }.orEmpty()
            fallback
        }

    suspend fun fetchCustomAstronomyEvents(keys: PersonalApiKeys): List<AstronomyEventInfo> =
        withContext(Dispatchers.IO) {
            val url = keys.astronomyCustomEndpoint.trim()
            if (url.isBlank()) return@withContext emptyList()
            val headers = buildMap {
                if (keys.astronomyApiKey.isConfiguredApiKey()) {
                    put("X-API-Key", keys.astronomyApiKey.trim())
                }
            }
            val body = networkClient.getString(url, headers).getOrNull() ?: return@withContext emptyList()
            runCatching {
                val trimmed = body.trim()
                val arr = if (trimmed.startsWith("[")) {
                    org.json.JSONArray(trimmed)
                } else {
                    val obj = org.json.JSONObject(trimmed)
                    obj.optJSONArray("events") ?: obj.optJSONArray("data") ?: org.json.JSONArray()
                }
                buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        val title = item.optString("title", item.optString("name", "")).trim()
                        if (title.isBlank()) continue
                        add(
                            AstronomyEventInfo(
                                id = item.optString("id", "custom_astro_$i"),
                                title = title,
                                dateStr = item.optString("date", item.optString("dateStr", "Upcoming")),
                                description = item.optString("description", "Custom astronomy feed event"),
                                category = item.optString("category", "Custom Sky"),
                                epochMs = item.optLong("epochMs", System.currentTimeMillis() + (i + 1) * 86_400_000L)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

    fun observeAstronomyReminders(): Flow<List<AstronomyReminderState>> =
        dao.observeAstronomyReminders().map { list -> list.map { it.toDomain() } }

    suspend fun toggleAstronomyReminder(event: AstronomyEventInfo, enabled: Boolean) = withContext(Dispatchers.IO) {
        val stableId = event.id.ifBlank { "${event.title}_${event.dateStr}".hashCode().toString() }
        dao.upsertAstronomyReminder(
            AstronomyReminderEntity(
                eventId = stableId,
                eventTitle = event.title,
                eventEpochMs = event.epochMs,
                enabled = enabled
            )
        )
    }

    suspend fun getEnabledAstronomyRemindersOnce(): List<AstronomyReminderEntity> = withContext(Dispatchers.IO) {
        dao.getEnabledAstronomyRemindersOnce()
    }

    suspend fun pingAllEndpoints(
        location: SavedLocation,
        prefs: UserPreferences
    ): List<ProviderPingResult> = coroutineScope {
        val lat = String.format(Locale.US, "%.4f", location.latitude)
        val lon = String.format(Locale.US, "%.4f", location.longitude)
        val weatherApiKey = resolveApiKey(ProviderId.WEATHER_API, prefs.personalKeys)
        val accuKey = resolveApiKey(ProviderId.ACCU_WEATHER, prefs.personalKeys)
        val tomorrowKey = resolveApiKey(ProviderId.TOMORROW_IO, prefs.personalKeys)
        val weatherbitKey = resolveApiKey(ProviderId.WEATHERBIT, prefs.personalKeys)
        val googleWeatherKey = resolveApiKey(ProviderId.GOOGLE_WEATHER, prefs.personalKeys)

        val targets = listOf(
            Triple("Open-Meteo Weather", "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m", "No key required"),
            Triple("MET Norway", "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=$lat&lon=$lon", "No key required"),
            Triple("Open-Meteo AQI", "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=us_aqi", "Air quality feed"),
            Triple("Open-Meteo Marine", "https://marine-api.open-meteo.com/v1/marine?latitude=$lat&longitude=$lon&hourly=wave_height", "Wave & swell model"),
            Triple("RainViewer Radar & IR", "https://api.rainviewer.com/public/weather-maps.json", "Global radar + IR satellite"),
            Triple("USGS Earthquakes", "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/2.5_day.geojson", "Seismic telemetry"),
            Triple("NASA EONET", "https://eonet.gsfc.nasa.gov/api/v3/events?status=open&limit=5", "Global natural hazards"),
            Triple("GDACS Alerts", "https://www.gdacs.org/xml/rss.xml", "Cyclones / floods / earthquakes"),
            Triple("NOAA NWS Alerts", "https://api.weather.gov/alerts/active?point=$lat,$lon", "Official CAP weather alerts"),
            Triple("NOAA SWPC Space Weather", "https://services.swpc.noaa.gov/products/noaa-planetary-k-index.json", "Kp geomagnetic aurora index"),
            Triple("Aviation METAR", "https://aviationweather.gov/api/data/metar?format=json&bbox=${location.longitude - 1},${location.latitude - 1},${location.longitude + 1},${location.latitude + 1}", "Airport METAR stations"),
            Triple("Open-Meteo Geocoding", "https://geocoding-api.open-meteo.com/v1/search?name=Dhaka&count=1", "Location search API"),
            Triple("OSM Nominatim Geocode", "https://nominatim.openstreetmap.org/reverse?lat=$lat&lon=$lon&format=json", "Reverse geocoding"),
            Triple("OpenStreetMap Tiles", "https://tile.openstreetmap.org/2/2/1.png", "Standard vector-raster tile"),
            Triple("CARTO Dark Matter Tiles", "https://basemaps.cartocdn.com/dark_all/2/2/1.png", "Built-in monochrome base map"),
            Triple("Google News Weather RSS", "https://news.google.com/rss/search?q=weather+storm&hl=en-US&gl=US&ceid=US:en", "Live regional weather news"),
            Triple("Nager.Date Public Holidays", "https://date.nager.at/api/v3/PublicHolidays/2026/${(location.countryCode ?: "US").uppercase(Locale.US)}", "Calendar public holiday sync")
        )

        val baseResults = targets.map { (name, url, note) ->
            async(Dispatchers.IO) {
                val (ok, code, ms) = networkClient.pingUrl(url)
                ProviderPingResult(
                    providerName = name,
                    endpoint = url.substringBefore("?"),
                    reachable = ok && (code == null || code < 400),
                    statusCode = code,
                    latencyMs = ms,
                    note = note
                )
            }
        }

        val optionalKeyTargets = listOf(
            Triple("WeatherAPI", weatherApiKey, weatherApiKey?.let { "https://api.weatherapi.com/v1/current.json?key=$it&q=$lat,$lon" }),
            Triple("AccuWeather", accuKey, accuKey?.let { "https://dataservice.accuweather.com/locations/v1/cities/geoposition/search?apikey=$it&q=$lat,$lon" }),
            Triple("Tomorrow.io", tomorrowKey, tomorrowKey?.let { "https://api.tomorrow.io/v4/weather/realtime?location=$lat,$lon&apikey=$it" }),
            Triple("Weatherbit", weatherbitKey, weatherbitKey?.let { "https://api.weatherbit.io/v2.0/current?lat=$lat&lon=$lon&key=$it" }),
            Triple("Google Weather", googleWeatherKey, googleWeatherKey?.let { "https://weather.googleapis.com/v1/currentConditions:lookup?key=$it&location.latitude=$lat&location.longitude=$lon" })
        ).map { (name, key, url) ->
            async(Dispatchers.IO) {
                if (key == null || url == null) {
                    ProviderPingResult(
                        providerName = name,
                        endpoint = "Optional personal key",
                        reachable = false,
                        statusCode = null,
                        latencyMs = 0L,
                        note = "Key not entered (optional)"
                    )
                } else {
                    val (ok, code, ms) = networkClient.pingUrl(url)
                    ProviderPingResult(
                        providerName = name,
                        endpoint = url.substringBefore("?"),
                        reachable = ok && (code == null || code < 400),
                        statusCode = code,
                        latencyMs = ms,
                        note = if (code != null && code >= 400) "HTTP $code (check key/quota)" else "Key active"
                    )
                }
            }
        }

        val aiPingTarget = prefs.personalKeys.personalAiKey.trim().takeIf { it.isConfiguredApiKey() }?.let { aiKey ->
            val aiProvider = personalAiClient.detectProviderFromKey(aiKey) ?: prefs.personalKeys.aiProvider
            val url = when (aiProvider) {
                AiProviderType.GEMINI -> "https://generativelanguage.googleapis.com/v1beta/models?key=$aiKey"
                AiProviderType.CHATGPT -> "https://api.openai.com/v1/models"
                AiProviderType.GROQ -> "https://api.groq.com/openai/v1/models"
                AiProviderType.OPENROUTER -> "https://openrouter.ai/api/v1/models"
                AiProviderType.DEEPSEEK -> "https://api.deepseek.com/v1/models"
                else -> prefs.personalKeys.personalAiEndpoint.ifBlank { aiProvider.defaultEndpoint }
            }
            Triple("AI (${aiProvider.label})", url, "Configured personal AI key")
        }

        val customTargets = (listOfNotNull(
            aiPingTarget,
            prefs.personalKeys.customWeatherEndpoint.trim().takeIf { it.isNotBlank() }?.let { Triple("Custom Weather Endpoint", it, "Personal Weather") },
            prefs.personalKeys.customRainViewerHost.trim().takeIf { it.isNotBlank() }?.let { Triple("Custom Radar Host", it, "Custom RainViewer") },
            prefs.personalKeys.bmdCustomFeedUrl.trim().takeIf { it.isNotBlank() }?.let { Triple("BMD Custom Alert Feed", it, "Official/Personal BMD") },
            prefs.personalKeys.customAlertFeedUrl.trim().takeIf { it.isNotBlank() }?.let { Triple("Custom Alert Feed", it, "CAP/RSS Alerts") },
            prefs.personalKeys.customDisasterFeedUrl.trim().takeIf { it.isNotBlank() }?.let { Triple("Custom Disaster Feed", it, "GeoJSON/RSS Hazards") },
            prefs.personalKeys.astronomyCustomEndpoint.trim().takeIf { it.isNotBlank() }?.let { Triple("Custom Astronomy Endpoint", it, "Celestial Events") },
            prefs.personalKeys.plantDbProviderUrl.trim().takeIf { it.isNotBlank() }?.let { Triple("Custom Plant Database", it, "Garden/Plant API") },
            prefs.personalKeys.customNewsFeedUrl.trim().takeIf { it.isNotBlank() }?.let { Triple("Custom News RSS", it, "Personal News Feed") },
            prefs.personalKeys.customAudioStreamUrl.trim().takeIf { it.isNotBlank() }?.let { Triple("Custom Audio Stream", it, "Ambient Stream") }
        )).map { (name, url, note) ->
            async(Dispatchers.IO) {
                val (ok, code, ms) = networkClient.pingUrl(url)
                ProviderPingResult(
                    providerName = name,
                    endpoint = url.substringBefore("?"),
                    reachable = ok && (code == null || code < 400),
                    statusCode = code,
                    latencyMs = ms,
                    note = note
                )
            }
        }

        (baseResults + optionalKeyTargets + customTargets).awaitAll()
    }

    suspend fun compareAllProviders(
        location: SavedLocation,
        prefs: UserPreferences
    ): List<ProviderComparisonEntry> = coroutineScope {
        val ids = listOf(
            ProviderId.OPEN_METEO,
            ProviderId.MET_NORWAY,
            ProviderId.WEATHER_API,
            ProviderId.ACCU_WEATHER,
            ProviderId.TOMORROW_IO,
            ProviderId.WEATHERBIT,
            ProviderId.GOOGLE_WEATHER
        )
        ids.map { pid ->
            async(Dispatchers.IO) {
                val p = providers[pid]!!
                val key = resolveApiKey(pid, prefs.personalKeys)
                when (val res = p.fetchWeather(location.latitude, location.longitude, location.timezoneId, key)) {
                    is ProviderResult.Success -> {
                        val s = res.snapshot
                        ProviderComparisonEntry(
                            providerId = pid,
                            status = "Online",
                            fetchedEpochMs = s.fetchedEpochMs,
                            responseTimeMs = s.responseTimeMs,
                            temperatureC = s.current.temperatureC,
                            feelsLikeC = s.current.feelsLikeC,
                            rainProbabilityPercent = s.current.rainProbabilityPercent,
                            precipitationMm = s.current.precipitationMm,
                            windSpeedKmh = s.current.windSpeedKmh,
                            humidityPercent = s.current.humidityPercent,
                            pressureHpa = s.current.pressureHpa,
                            uvIndex = s.current.uvIndex,
                            conditionLabel = s.current.conditionLabel,
                            error = null
                        )
                    }
                    is ProviderResult.MissingApiKey -> ProviderComparisonEntry(
                        providerId = pid,
                        status = "Key Required",
                        fetchedEpochMs = null,
                        responseTimeMs = null,
                        temperatureC = null,
                        feelsLikeC = null,
                        rainProbabilityPercent = null,
                        precipitationMm = null,
                        windSpeedKmh = null,
                        humidityPercent = null,
                        pressureHpa = null,
                        uvIndex = null,
                        conditionLabel = null,
                        error = res.message
                    )
                    is ProviderResult.Failure -> ProviderComparisonEntry(
                        providerId = pid,
                        status = "Error",
                        fetchedEpochMs = null,
                        responseTimeMs = res.responseTimeMs,
                        temperatureC = null,
                        feelsLikeC = null,
                        rainProbabilityPercent = null,
                        precipitationMm = null,
                        windSpeedKmh = null,
                        humidityPercent = null,
                        pressureHpa = null,
                        uvIndex = null,
                        conditionLabel = null,
                        error = res.reason
                    )
                }
            }
        }.awaitAll()
    }

    suspend fun getAirQuality(location: SavedLocation, forceRefresh: Boolean = false): Result<AirQualityData> =
        withContext(Dispatchers.IO) {
            val cacheKey = "aqi_${location.id}"
            if (!forceRefresh) {
                val cached = dao.getCachedPayload(cacheKey)
                if (cached != null && System.currentTimeMillis() - cached.updatedEpochMs < 20 * 60 * 1000L) {
                    val decoded = runCatching { aqiAdapter.fromJson(cached.payloadJson) }.getOrNull()
                    if (decoded != null) return@withContext Result.success(decoded)
                }
            }
            val res = openMeteo.fetchAirQuality(location.latitude, location.longitude)
            if (res.isSuccess) {
                val data = res.getOrThrow()
                runCatching {
                    dao.putCachedPayload(CachedPayloadEntity(cacheKey, "aqi", aqiAdapter.toJson(data), data.fetchedEpochMs))
                }
                return@withContext res
            }
            val fallback = dao.getCachedPayload(cacheKey)?.let {
                runCatching { aqiAdapter.fromJson(it.payloadJson) }.getOrNull()
            }
            if (fallback != null) Result.success(fallback) else res
        }

    suspend fun getRadarTimeline(customHost: String = ""): Result<RadarTimeline> = withContext(Dispatchers.IO) {
        val cacheKey = if (customHost.isBlank()) "radar_timeline" else "radar_timeline_custom"
        val res = radarService.fetchRainViewerTimeline(customHost)
        if (res.isSuccess) {
            val data = res.getOrThrow()
            runCatching {
                dao.putCachedPayload(CachedPayloadEntity(cacheKey, "radar", radarAdapter.toJson(data), System.currentTimeMillis()))
            }
            return@withContext res
        }
        val cached = dao.getCachedPayload(cacheKey)?.let {
            runCatching { radarAdapter.fromJson(it.payloadJson) }.getOrNull()
        }
        if (cached != null) Result.success(cached) else res
    }

    fun enrichHourlyForecast(hourly: List<HourlyForecast>): List<HourlyForecast> =
        hourly.map { h ->
            val calcKeys = h.calculatedFieldKeys.toMutableSet()
            val rh = h.humidityPercent
            val dew = h.dewPointC ?: rh?.let {
                calcKeys += "dewPoint"
                MeteorologyCalculator.calculateDewPointC(h.temperatureC, it)
            }
            val feels = h.feelsLikeC ?: run {
                val hi = rh?.let { MeteorologyCalculator.calculateHeatIndexC(h.temperatureC, it) }
                val wc = h.windSpeedKmh?.let { MeteorologyCalculator.calculateWindChillC(h.temperatureC, it) }
                calcKeys += "feelsLike"
                hi ?: wc ?: h.temperatureC
            }
            val uv = h.uvIndex ?: run {
                calcKeys += "uvIndex"
                if (!h.isDay) 0.0 else {
                    val cloudFactor = 1.0 - 0.65 * ((h.cloudCoverPercent ?: 35) / 100.0)
                    (7.5 * cloudFactor).coerceIn(0.5, 9.0)
                }
            }
            h.copy(
                feelsLikeC = feels,
                dewPointC = dew,
                uvIndex = uv,
                calculatedFieldKeys = calcKeys
            )
        }

    fun enrichDailyForecast(daily: List<DailyForecast>, hourly: List<HourlyForecast>): List<DailyForecast> =
        daily.map { d ->
            val calcKeys = d.calculatedFieldKeys.toMutableSet()
            val avg = d.tempAvgC ?: run {
                calcKeys += "tempAvg"
                (d.tempMaxC + d.tempMinC) / 2.0
            }
            val dayHours = hourly.filter { it.isoTime.startsWith(d.isoDate.take(10)) }
            val rhAvg = d.humidityAvgPercent ?: dayHours.mapNotNull { it.humidityPercent }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()?.also {
                calcKeys += "humidityAvg"
            }
            val uvMax = d.uvIndexMax ?: dayHours.mapNotNull { it.uvIndex }.maxOrNull()?.also {
                calcKeys += "uvMax"
            }
            val rainMm = d.rainAmountMm ?: dayHours.mapNotNull { it.precipitationMm }.takeIf { it.isNotEmpty() }?.sum()?.also {
                calcKeys += "rainAmount"
            }
            d.copy(
                tempAvgC = avg,
                humidityAvgPercent = rhAvg,
                uvIndexMax = uvMax,
                rainAmountMm = rainMm,
                calculatedFieldKeys = calcKeys
            )
        }

    suspend fun fetchPublicHolidays(
        year: Int,
        countryCode: String?,
        todayYear: Int,
        todayMonth: Int,
        todayDay: Int
    ): List<CalendarEventItem> = withContext(Dispatchers.IO) {
        val cc = (countryCode ?: "US").uppercase(Locale.US).take(2).ifBlank { "US" }
        val url = "https://date.nager.at/api/v3/PublicHolidays/$year/$cc"
        val body = networkClient.getString(url).getOrNull() ?: return@withContext emptyList()
        runCatching {
            val arr = org.json.JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val dateStr = obj.optString("date").trim()
                    val parts = dateStr.split("-")
                    if (parts.size != 3) continue
                    val y = parts[0].toIntOrNull() ?: continue
                    val m = parts[1].toIntOrNull() ?: continue
                    val d = parts[2].toIntOrNull() ?: continue
                    val nameEn = obj.optString("name", obj.optString("localName", "Public Holiday")).trim()
                    val localName = obj.optString("localName", nameEn).trim()
                    val bDate = BanglaCalendarCalculator.toBanglaDate(y, m, d)
                    val hDate = HijriCalendarCalculator.toHijriDate(y, m, d)
                    val diff = BanglaCalendarCalculator.daysBetweenGregorian(todayYear, todayMonth, todayDay, y, m, d)
                    add(
                        CalendarEventItem(
                            id = "nager_${cc}_${dateStr}_$i",
                            titleEn = "$nameEn ($cc)",
                            titleBn = "$localName ($cc)",
                            category = CalendarEventCategory.INTERNATIONAL,
                            gregorianYear = y,
                            gregorianMonth = m,
                            gregorianDay = d,
                            banglaDate = bDate,
                            hijriDate = hDate,
                            themeEmoji = "🏛️",
                            noteEn = "Live official public holiday ($cc) synced via Nager.Date.",
                            noteBn = "$cc সরকারি ছুটির দিন (লাইভ সিঙ্ক)।",
                            daysUntil = diff,
                            isToday = diff == 0
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun getCacheStats(cacheDir: File?): CacheStats = withContext(Dispatchers.IO) {
        val count = dao.countCachedPayloads()
        val dbBytes = dao.sumCachedPayloadBytes()
        val diskBytes = cacheDir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        CacheStats(payloadCount = count, totalBytes = dbBytes + diskBytes)
    }

    suspend fun clearAllAppCaches(cacheDir: File?): CacheStats = withContext(Dispatchers.IO) {
        dao.clearAllCachedPayloads()
        runCatching {
            cacheDir?.listFiles()?.forEach { child -> child.deleteRecursively() }
        }
        getCacheStats(cacheDir)
    }

    fun observeNotes(): Flow<List<WeatherNote>> =
        dao.observeNotes().map { list -> list.map { it.toDomain() } }

    suspend fun upsertNote(note: WeatherNote) = withContext(Dispatchers.IO) {
        dao.upsertNote(NoteEntity.fromDomain(note))
    }

    suspend fun deleteNote(id: String) = withContext(Dispatchers.IO) {
        dao.deleteNote(id)
    }

    fun observeAlarms(): Flow<List<AlarmItem>> =
        dao.observeAlarms().map { list -> list.map { it.toDomain() } }

    suspend fun upsertAlarm(alarm: AlarmItem) = withContext(Dispatchers.IO) {
        dao.upsertAlarm(AlarmEntity.fromDomain(alarm))
    }

    suspend fun deleteAlarm(id: String) = withContext(Dispatchers.IO) {
        dao.deleteAlarm(id)
    }

    private fun buildFallbackChain(auto: Boolean, selected: ProviderId): List<ProviderId> {
        val all = listOf(
            ProviderId.OPEN_METEO,
            ProviderId.MET_NORWAY,
            ProviderId.WEATHER_API,
            ProviderId.ACCU_WEATHER,
            ProviderId.TOMORROW_IO,
            ProviderId.WEATHERBIT,
            ProviderId.GOOGLE_WEATHER
        )
        return if (auto) all else listOf(selected) + all.filter { it != selected }
    }
}
