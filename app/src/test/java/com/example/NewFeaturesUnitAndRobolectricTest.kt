package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AstronomyReminderEntity
import com.example.data.local.CustomRssFeedEntity
import com.example.data.local.SkyPulseDatabase
import com.example.data.remote.*
import com.example.data.repository.WeatherRepository
import com.example.domain.calc.AstronomyCalculator
import com.example.domain.calc.GeoUtils
import com.example.domain.calc.MeteorologyCalculator
import com.example.domain.model.*
import com.example.notification.NotificationIconResolver
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.DisasterGuideDataset
import com.example.data.local.EmergencyNumbersDataset
import com.example.data.local.PreferencesManager
import com.example.data.local.ProviderRegistry
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.data.repository.DisasterAlertRepository
import com.example.domain.i18n.AppLocalization
import com.example.notification.NotificationHelper
import com.example.ui.UiState
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ApiManagerDomain
import com.example.ui.screens.ApiProviderManagerScreen
import com.example.ui.screens.DisasterCenterScreen
import com.example.ui.screens.DisasterTipsScreen
import com.example.ui.screens.WeatherDetailScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewFeaturesUnitAndRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `geo utils converts all pressure precipitation visibility time and coordinate units accurately`() {
        // Temperature
        assertEquals("20°Ré", GeoUtils.formatTemperature(25.0, TemperatureUnit.REAUMUR))
        assertEquals("298K", GeoUtils.formatTemperature(25.0, TemperatureUnit.KELVIN))

        // Pressure
        assertEquals("1013 mbar", GeoUtils.formatPressure(1013.25, PressureUnit.MBAR))
        assertEquals("101.3 kPa", GeoUtils.formatPressure(1013.25, PressureUnit.KPA))
        assertTrue(GeoUtils.formatPressure(1013.25, PressureUnit.PSI).startsWith("14.7"))
        assertEquals("1.000 atm", GeoUtils.formatPressure(1013.25, PressureUnit.ATM))
        assertEquals("1.000 bar", GeoUtils.formatPressure(1000.0, PressureUnit.BAR))

        // Precipitation
        assertEquals("25.4 mm", GeoUtils.formatPrecipitation(25.4, PrecipitationUnit.MM))
        assertEquals("2.54 cm", GeoUtils.formatPrecipitation(25.4, PrecipitationUnit.CM))
        assertEquals("1.00 in", GeoUtils.formatPrecipitation(25.4, PrecipitationUnit.INCH))

        // Visibility
        assertEquals("10.0 km", GeoUtils.formatVisibility(10.0, VisibilityUnit.KM))
        assertEquals("6.2 mi", GeoUtils.formatVisibility(10.0, VisibilityUnit.MI))
        assertEquals("10000 m", GeoUtils.formatVisibility(10.0, VisibilityUnit.METERS))
        assertEquals("5.4 nmi", GeoUtils.formatVisibility(10.0, VisibilityUnit.NMI))

        // Time format
        assertEquals("00:15", GeoUtils.formatTimeString("00:15", TimeFormatPreference.HOUR_24))
        assertEquals("12:15 AM", GeoUtils.formatTimeString("00:15", TimeFormatPreference.HOUR_12))
        assertEquals("7:30 PM", GeoUtils.formatTimeString("19:30", TimeFormatPreference.HOUR_12))

        // Coordinates
        val dms = GeoUtils.formatCoordinates(23.8103, 90.4125, CoordinateFormat.DMS)
        assertTrue(dms.contains("N") && dms.contains("E") && dms.contains("23°"))
        val dec = GeoUtils.formatCoordinates(23.8103, 90.4125, CoordinateFormat.DECIMAL)
        assertEquals("23.8103°, 90.4125°", dec)
    }

    @Test
    fun `astronomy calculator provides 4 moon phases cloud-aware stargazing and hemisphere stars`() {
        val clearNight = AstronomyCalculator.calculate(
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            epochMs = 1763550000000L,
            cloudCoverPercent = 5
        )
        val overcastNight = AstronomyCalculator.calculate(
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            epochMs = 1763550000000L,
            cloudCoverPercent = 95
        )

        assertTrue(clearNight.stargazingScore > overcastNight.stargazingScore)
        assertEquals(4, clearNight.moon.upcomingPhases.size)
        assertNotEquals("N/A", clearNight.moon.nextFullMoonDate)
        assertNotEquals("N/A", clearNight.moon.nextNewMoonDate)
        assertNotEquals("N/A", clearNight.moon.nextFirstQuarterDate)
        assertNotEquals("N/A", clearNight.moon.nextLastQuarterDate)
        assertTrue(clearNight.events.isNotEmpty())
        assertTrue(clearNight.constellations.any { it.name.contains("Polaris") })

        val southern = AstronomyCalculator.calculate(
            latitude = -33.8688,
            longitude = 151.2093,
            timezoneId = "Australia/Sydney",
            epochMs = 1763550000000L,
            cloudCoverPercent = 10
        )
        assertTrue(southern.constellations.any { it.name.contains("Crux") || it.name.contains("Alpha Centauri") })
    }

    @Test
    fun `radar service parses past nowcast and satellite infrared frames`() {
        val json = """
            {
              "host": "https://tilecache.rainviewer.com",
              "generated": 1763550000,
              "radar": {
                "past": [{"time": 1763549400, "path": "/v2/radar/1763549400"}],
                "nowcast": [{"time": 1763550600, "path": "/v2/radar/nowcast_1"}]
              },
              "satellite": {
                "infrared": [{"time": 1763549700, "path": "/v2/satellite/1763549700"}]
              }
            }
        """.trimIndent()

        val timeline = RadarService.parseTimeline(json)
        assertEquals(2, timeline.frames.size)
        assertFalse(timeline.frames[0].isNowcast)
        assertTrue(timeline.frames[1].isNowcast)
        assertEquals(1, timeline.satelliteFrames.size)
        assertTrue(timeline.satelliteFrames[0].isSatellite)
        assertTrue(timeline.satelliteFrames[0].tileUrlTemplate.contains("/v2/satellite/"))
    }

    @Test
    fun `rss news service parses RSS 2_0 and Atom feeds with html stripping`() {
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>Weather Wire</title>
                <item>
                  <title>Cyclone Watch &lt;b&gt;Bay of Bengal&lt;/b&gt;</title>
                  <link>https://example.com/cyclone</link>
                  <pubDate>Thu, 20 Nov 2026 08:00:00 GMT</pubDate>
                  <description>&lt;p&gt;Heavy squalls approaching coastal districts.&lt;/p&gt;</description>
                  <source>BMD Dispatch</source>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val rssArticles = RssNewsService.parseFeedXml(rssXml, "Fallback", "Weather")
        assertEquals(1, rssArticles.size)
        assertEquals("Cyclone Watch Bay of Bengal", rssArticles.first().title)
        assertEquals("BMD Dispatch", rssArticles.first().source)
        assertTrue(rssArticles.first().summary.contains("Heavy squalls"))

        val atomXml = """
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <title>M5.2 Earthquake Near Hokkaido</title>
                <link href="https://earthquake.usgs.gov/ev/1" />
                <updated>2026-11-20T09:15:00Z</updated>
                <summary>Moderate offshore tremor detected.</summary>
              </entry>
            </feed>
        """.trimIndent()

        val atomArticles = RssNewsService.parseFeedXml(atomXml, "USGS", "Earthquakes")
        assertEquals(1, atomArticles.size)
        assertEquals("https://earthquake.usgs.gov/ev/1", atomArticles.first().link)
        assertEquals("USGS", atomArticles.first().source)
    }

    @Test
    fun `today ai analysis and ensemble blending combine weather apis and advise clothing water food`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SkyPulseDatabase::class.java).allowMainThreadQueries().build()
        val client = NetworkClient()
        val repo = WeatherRepository(
            dao = db.dao(),
            networkClient = client,
            openMeteo = OpenMeteoProvider(client),
            metNorway = MetNorwayProvider(client),
            weatherApi = WeatherApiProvider(client),
            accuWeather = AccuWeatherProvider(client),
            tomorrowIo = TomorrowIoProvider(client),
            weatherbit = WeatherbitProvider(client),
            googleWeather = GoogleWeatherProvider(client),
            personalAiClient = PersonalAiAdvisorClient(client),
            radarService = RadarService(client),
            rssNewsService = RssNewsService(client)
        )

        val curA = CurrentWeather(
            temperatureC = 32.0, feelsLikeC = 36.0, condition = WeatherCondition.THUNDERSTORM,
            conditionLabel = "Thunderstorm", isDay = true, humidityPercent = 82, relativeHumidityPercent = 82,
            dewPointC = 28.0, wetBulbTempC = 29.0, pressureHpa = 1004.0, pressureTrend = PressureTrend.FALLING,
            windSpeedKmh = 20.0, windDirectionDeg = 180, windGustKmh = 42.0, windChillC = null, heatIndexC = 37.0,
            visibilityKm = 6.0, cloudCoverPercent = 85, cloudLowPercent = 60, cloudMidPercent = 40, cloudHighPercent = 20,
            precipitationMm = 8.0, rainMm = 8.0, snowCm = null, sleetMm = null, hailMm = null,
            rainProbabilityPercent = 85, snowProbabilityPercent = null, freezingLevelMeters = null,
            uvIndex = 7.0, uvRiskLabel = "High", solarRadiationWm2 = 320.0, soilMoistureM3 = null,
            soilTempC = null, surfaceTempC = null, capeJoulesKg = 1400.0
        )
        val curB = curA.copy(temperatureC = 30.0, feelsLikeC = 34.0, humidityPercent = 78, pressureHpa = 1006.0)

        val blended = repo.blendEnsembleSnapshots(
            listOf(
                ProviderSnapshot(ProviderId.OPEN_METEO, 1000L, curA, emptyList(), emptyList(), 120L),
                ProviderSnapshot(ProviderId.MET_NORWAY, 1000L, curB, emptyList(), emptyList(), 180L)
            ),
            preferredPrimary = ProviderId.OPEN_METEO
        )
        assertEquals(31.0, blended.current.temperatureC, 0.01)
        assertEquals(35.0, blended.current.feelsLikeC, 0.01)
        assertEquals(80, blended.current.humidityPercent)
        assertEquals(1005.0, blended.current.pressureHpa ?: 0.0, 0.01)

        val analysis = MeteorologyCalculator.buildTodayAiAnalysis(
            current = curA,
            hourly = emptyList(),
            daily = emptyList(),
            aqi = AirQualityData(
                usAqi = 155,
                europeanAqi = 110,
                category = AqiCategory.UNHEALTHY,
                sourceLabel = "CAMS",
                origin = DataOrigin.MODEL_ESTIMATE,
                pm25 = 62.0,
                pm10 = 95.0,
                o3 = 40.0,
                no2 = 12.0,
                so2 = 5.0,
                co = 400.0,
                dust = null,
                aerosolOpticalDepth = null,
                pollutants = emptyList(),
                hourlyAqi = emptyList(),
                trendLabel = "Rising",
                bestOutdoorWindow = null,
                worstOutdoorWindow = null,
                healthGuidance = "Wear N95 outdoors",
                fetchedEpochMs = 0L
            ),
            unit = TemperatureUnit.CELSIUS
        )
        val joined = analysis.wardrobeAndHealthTips.joinToString("\n")
        assertTrue("Should recommend clothing", joined.contains("What to Wear:", ignoreCase = true))
        assertTrue("Should recommend hydration liters", joined.contains("Water & Hydration:", ignoreCase = true))
        assertTrue("Should advise foods to favor & avoid", joined.contains("Foods to", ignoreCase = true) && joined.contains("Avoid", ignoreCase = true))

        // Room v3 persistence check for Custom RSS feeds & Astronomy reminders
        db.dao().upsertCustomRssFeed(CustomRssFeedEntity("f1", "IMD Bulletins", "https://example.com/imd.xml", "Official", 10L))
        assertEquals(1, db.dao().observeCustomRssFeeds().first().size)
        db.dao().upsertAstronomyReminder(AstronomyReminderEntity("astro_1", "Perseids", 9999999999999L, true))
        assertEquals(1, db.dao().getEnabledAstronomyRemindersOnce().size)

        // Astronomy notification icon check
        assertEquals(R.drawable.ic_notif_astronomy, NotificationIconResolver.forAstronomyEvent().smallIconRes)

        db.close()
    }

    @Test
    fun `preferences manager persists all 10 provider domains map layers wallpaper and custom audio`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = PreferencesManager(context)
        val sampleKeys = PersonalApiKeys(
            weatherApiKey = "w-key-123",
            customWeatherEndpoint = "https://weather.custom.example/v1",
            googleMapsPersonalNote = "Personal map attribution",
            customMapBaseTileUrl = "https://tiles.example.com/base/{z}/{x}/{y}.png",
            customMapOverlayTileUrl = "https://tiles.example.com/precip/{z}/{x}/{y}.png",
            customRainViewerHost = "https://radar.custom.example",
            nasaFirmsKey = "firms-abc",
            customDisasterFeedUrl = "https://disasters.custom.example/feed.geojson",
            bmdCustomFeedUrl = "https://bmd.custom.example/rss.xml",
            customAlertFeedUrl = "https://alerts.custom.example/cap.json",
            astronomyApiKey = "astro-key-77",
            astronomyCustomEndpoint = "https://astro.custom.example/events.json",
            personalAiEnabled = true,
            aiProvider = AiProviderType.GROQ,
            personalAiEndpoint = "https://api.groq.com/openai/v1/chat/completions",
            personalAiModel = "llama-3.3-70b-versatile",
            personalAiKey = "gsk_any_personal_key",
            newsApiKey = "gnews-key",
            customNewsFeedUrl = "https://news.custom.example/rss.xml",
            customAudioStreamUrl = "https://stream.custom.example/rain.mp3"
        )
        pm.updatePersonalKeys(sampleKeys)
        pm.updateMapDefaults(MapBaseLayer.CUSTOM_TILE, MapWeatherLayer.CUSTOM_OVERLAY, 0.65f)
        pm.updateWallpaperConfig(false, LiveWallpaperPreset.STARFIELD_AURORA, true, 60)

        val loaded = pm.preferencesFlow.first()
        assertEquals(sampleKeys.customWeatherEndpoint, loaded.personalKeys.customWeatherEndpoint)
        assertEquals(sampleKeys.customMapBaseTileUrl, loaded.personalKeys.customMapBaseTileUrl)
        assertEquals(sampleKeys.customMapOverlayTileUrl, loaded.personalKeys.customMapOverlayTileUrl)
        assertEquals(sampleKeys.nasaFirmsKey, loaded.personalKeys.nasaFirmsKey)
        assertEquals(sampleKeys.customAlertFeedUrl, loaded.personalKeys.customAlertFeedUrl)
        assertEquals(sampleKeys.astronomyApiKey, loaded.personalKeys.astronomyApiKey)
        assertEquals(sampleKeys.customNewsFeedUrl, loaded.personalKeys.customNewsFeedUrl)
        assertEquals(sampleKeys.customAudioStreamUrl, loaded.personalKeys.customAudioStreamUrl)
        assertEquals(MapBaseLayer.CUSTOM_TILE, loaded.defaultMapBaseLayer)
        assertEquals(MapWeatherLayer.CUSTOM_OVERLAY, loaded.defaultMapWeatherLayer)
        assertEquals(0.65f, loaded.mapOverlayOpacity, 0.01f)
        assertEquals(LiveWallpaperPreset.STARFIELD_AURORA, loaded.liveWallpaperPreset)
        assertEquals(60, loaded.liveWallpaperFps)

        val catalog = ProviderRegistry.catalog(loaded.personalKeys)
        assertTrue(catalog.any { it.id == "nasa_firms" && it.isLiveAvailable })
        assertTrue(catalog.any { it.id == "custom_map_layers" && it.isLiveAvailable })
        assertTrue(catalog.any { it.id == "astronomy_ephemeris" && it.isLiveAvailable })
        assertTrue(catalog.any { it.id == "google_news_rss" && it.isLiveAvailable })
    }

    @Test
    fun `disaster service parses nasa firms csv hotspots`() {
        val service = DisasterAndAlertService(NetworkClient())
        val csv = """
            latitude,longitude,bright_ti4,scan,track,acq_date,acq_time,satellite,instrument,confidence,version,bright_ti5,frp,daynight
            23.81,90.41,330.5,0.4,0.4,2026-11-27,0830,N,VIIRS,nominal,2.0NRT,295.0,62.4,D
        """.trimIndent()
        val parsed = service.parseNasaFirmsCsv(csv, 23.80, 90.40)
        assertEquals(1, parsed.size)
        assertEquals(DisasterCategory.WILDFIRE, parsed.first().category)
        assertEquals(AlertSeverity.SEVERE, parsed.first().severity)
        assertEquals("NASA FIRMS VIIRS", parsed.first().source)
    }

    @Test
    fun `api provider manager screen renders all 10 domain chips and saves config`() {
        var savedKeysCalled = false
        var savedMapCalled = false
        var savedWallpaperCalled = false
        composeRule.setContent {
            MaterialTheme {
                ApiProviderManagerScreen(
                    prefs = UserPreferences(),
                    customRssFeeds = emptyList(),
                    isSoundPlaying = false,
                    activeSound = AmbientSoundType.NONE,
                    soundStatusMessage = null,
                    onSavePersonalKeys = { savedKeysCalled = true },
                    onUpdateCombineWeatherApis = {},
                    onUpdateProvider = { _, _ -> },
                    onUpdateMapDefaults = { _, _, _ -> savedMapCalled = true },
                    onUpdateNotifications = {},
                    onUpdateWallpaperConfig = { _, _, _, _ -> savedWallpaperCalled = true },
                    onToggleSound = {},
                    onUpdateAmbientVolume = {},
                    onUpdateAmbientTimer = {},
                    onAddCustomRssFeed = { _, _ -> },
                    onDeleteCustomRssFeed = {},
                    onOpenAiChat = {},
                    onOpenNewsRss = {},
                    onOpenProviderHealth = {},
                    onBack = {}
                )
            }
        }
        ApiManagerDomain.entries.forEach { domain ->
            val tag = "domain_chip_${domain.name.lowercase()}"
            composeRule.onNodeWithTag("domain_chips_row").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertExists()
        }
        composeRule.onNodeWithTag("domain_chips_row").performScrollToNode(hasTestTag("domain_chip_map_layer"))
        composeRule.onNodeWithTag("domain_chip_map_layer").performClick()
        composeRule.onNodeWithTag("input_custom_map_overlay").assertExists()
        composeRule.onNodeWithTag("save_all_provider_inputs").performClick()
        assertTrue(savedKeysCalled && savedMapCalled && savedWallpaperCalled)
    }

    @Test
    fun `open meteo extended telemetry and nearest METAR observation parse accurately`() {
        val client = NetworkClient()
        val om = OpenMeteoProvider(client)
        val json = """
            {
              "utc_offset_seconds": 21600,
              "current": {
                "temperature_2m": 28.4,
                "relative_humidity_2m": 74,
                "apparent_temperature": 31.2,
                "is_day": 1,
                "precipitation": 1.2,
                "rain": 1.2,
                "showers": 0.4,
                "snowfall": 0.0,
                "weather_code": 61,
                "cloud_cover": 60,
                "pressure_msl": 1009.5,
                "surface_pressure": 1007.2,
                "wind_speed_10m": 16.0,
                "wind_direction_10m": 190,
                "wind_gusts_10m": 28.0,
                "vapour_pressure_deficit": 0.98,
                "et0_fao_evapotranspiration": 0.34,
                "cape": 1450.0
              },
              "hourly": {
                "time": [1763550000],
                "temperature_2m": [28.4],
                "weather_code": [95],
                "cape": [1650.0],
                "snow_depth": [0.05]
              }
            }
        """.trimIndent()
        val snap = om.parseWeatherJson(json, 95L)
        assertEquals(1007.2, snap.current.surfacePressureHpa ?: 0.0, 0.01)
        assertEquals(0.98, snap.current.vaporPressureDeficitKpa ?: 0.0, 0.01)
        assertEquals(0.34, snap.current.evapotranspirationMm ?: 0.0, 0.01)
        assertEquals(0.4, snap.current.showersMm ?: 0.0, 0.01)
        assertEquals(5.0, snap.current.snowDepthCm ?: 0.0, 0.01)
        assertEquals(1650.0, snap.hourly.first().capeJoulesKg ?: 0.0, 0.01)

        val ext = ExtendedWeatherService(client)
        val metarArray = """
            [
              {"icaoId":"FAR1","name":"Distant Station","lat":25.0,"lon":92.0,"temp":24.0,"dewp":18.0,"wdir":120,"wspd":5,"visib":"6","altim":1012.0,"rawOb":"METAR FAR1"},
              {"icaoId":"VGHS","name":"Dhaka Int'l","lat":23.84,"lon":90.40,"temp":27.5,"dewp":22.0,"wdir":180,"wspd":10,"wgst":18,"visib":"10+","altim":1009.0,"fltCat":"VFR","wxString":"RA","rawOb":"METAR VGHS 1200Z 18010G18KT"}
            ]
        """.trimIndent()
        val nearest = ext.parseNearestMetarJson(metarArray, 23.8103, 90.4125)
        assertNotNull(nearest)
        assertEquals("VGHS", nearest?.stationIcao)
        assertTrue((nearest?.distanceKm ?: 999.0) < 10.0)
        assertEquals(27.5, nearest?.tempC ?: 0.0, 0.01)
        assertEquals(18.52, nearest?.windSpeedKmh ?: 0.0, 0.05)
        assertTrue(nearest?.rawMetar?.contains("VGHS") == true)
    }

    @Test
    fun `rss news service generates location-aware local news and disaster news feeds`() {
        val rss = RssNewsService(NetworkClient())
        val dhaka = SavedLocation("loc_dhaka", "Dhaka", "Dhaka", "Bangladesh", "BD", 23.81, 90.41, "Asia/Dhaka", true, false, 0)
        val feeds = rss.defaultFeedSources(AppLanguage.ENGLISH, dhaka)
        assertTrue(feeds.any { it.category == "Local News" && it.title.contains("Dhaka") })
        assertTrue(feeds.any { it.category == "Disaster News" && it.title.contains("Bangladesh") })
        assertTrue(feeds.any { it.id == "reliefweb_disasters" })
    }

    @Test
    fun `incoming thunderstorm snow and rain warnings trigger matching detection and icons`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SkyPulseDatabase::class.java).allowMainThreadQueries().build()
        val client = NetworkClient()
        val alertRepo = DisasterAlertRepository(
            dao = db.dao(),
            disasterService = DisasterAndAlertService(client),
            openMeteo = OpenMeteoProvider(client),
            bmdProvider = BmdProvider(client)
        )
        val loc = SavedLocation("loc_test", "Sapporo", "Hokkaido", "Japan", "JP", 43.06, 141.35, "Asia/Tokyo", true, false, 0)
        val baseCur = CurrentWeather(
            temperatureC = -1.0, feelsLikeC = -6.0, condition = WeatherCondition.CLOUDY, conditionLabel = "Overcast",
            isDay = true, humidityPercent = 85, relativeHumidityPercent = 85, dewPointC = -3.0, wetBulbTempC = -2.0,
            pressureHpa = 1008.0, pressureTrend = PressureTrend.FALLING, windSpeedKmh = 20.0, windDirectionDeg = 310,
            windGustKmh = 38.0, windChillC = -6.0, heatIndexC = null, visibilityKm = 6.0, cloudCoverPercent = 90,
            cloudLowPercent = 80, cloudMidPercent = 50, cloudHighPercent = 20, precipitationMm = 0.0, rainMm = 0.0,
            snowCm = 0.0, sleetMm = null, hailMm = null, rainProbabilityPercent = 70, snowProbabilityPercent = 80,
            freezingLevelMeters = 100.0, uvIndex = 1.0, uvRiskLabel = "Low", solarRadiationWm2 = 80.0,
            soilMoistureM3 = null, soilTempC = null, surfaceTempC = null, capeJoulesKg = 100.0
        )
        val baseBundle = WeatherBundle(
            location = loc, activeProvider = ProviderId.OPEN_METEO, requestedProvider = null,
            usedFallback = false, fallbackReason = null, isOfflineCache = false, lastUpdatedEpochMs = 1L,
            current = baseCur,
            hourly = listOf(
                HourlyForecast(
                    epochSeconds = 100L, isoTime = "2026-11-28T15:00", temperatureC = -1.5, feelsLikeC = -7.0,
                    condition = WeatherCondition.SNOW, conditionLabel = "Snow", isDay = true,
                    precipitationMm = 3.5, precipitationProbabilityPercent = 85, rainMm = 0.0, snowCm = 3.2,
                    windSpeedKmh = 22.0, windDirectionDeg = 310, windGustKmh = 40.0, humidityPercent = 88,
                    pressureHpa = 1006.0, cloudCoverPercent = 95, dewPointC = -3.0, visibilityKm = 2.0, uvIndex = 1.0
                )
            ),
            daily = emptyList(),
            insights = MeteorologyCalculator.buildInsights(baseCur, emptyList(), emptyList()),
            summaryLines = emptyList(), dailyAdvisorLines = emptyList(), providerHealthList = emptyList(),
            comparisons = emptyList()
        )

        val snowWarn = NotificationHelper.detectIncomingWeatherWarning(baseBundle, TemperatureUnit.CELSIUS)
        assertNotNull(snowWarn)
        assertEquals(WeatherCondition.SNOW, snowWarn?.condition)
        assertTrue(snowWarn?.title?.contains("Snow") == true)
        assertEquals(R.drawable.ic_notif_snow, NotificationIconResolver.forWeatherCondition(snowWarn!!.condition).smallIconRes)

        val snowAlerts = alertRepo.deriveWeatherAlerts(loc, baseBundle, null)
        assertTrue(snowAlerts.any { it.category == AlertCategory.SNOW })

        val thunderBundle = baseBundle.copy(
            hourly = listOf(
                baseBundle.hourly.first().copy(
                    temperatureC = 29.0, condition = WeatherCondition.THUNDERSTORM,
                    conditionLabel = "Thunderstorm", snowCm = 0.0, capeJoulesKg = 1950.0
                )
            )
        )
        val thunderWarn = NotificationHelper.detectIncomingWeatherWarning(thunderBundle, TemperatureUnit.CELSIUS)
        assertEquals(WeatherCondition.THUNDERSTORM, thunderWarn?.condition)
        assertEquals(R.drawable.ic_notif_storm, NotificationIconResolver.forWeatherCondition(WeatherCondition.THUNDERSTORM).smallIconRes)
        val thunderAlerts = alertRepo.deriveWeatherAlerts(loc, thunderBundle, null)
        assertTrue(thunderAlerts.any { it.category == AlertCategory.THUNDERSTORM })

        val rainBundle = baseBundle.copy(
            hourly = listOf(
                baseBundle.hourly.first().copy(
                    temperatureC = 22.0, condition = WeatherCondition.RAIN,
                    conditionLabel = "Rain", snowCm = 0.0, precipitationProbabilityPercent = 80, rainMm = 2.0
                )
            )
        )
        val rainWarn = NotificationHelper.detectIncomingWeatherWarning(rainBundle, TemperatureUnit.CELSIUS)
        assertEquals(WeatherCondition.RAIN, rainWarn?.condition)
        assertEquals(R.drawable.ic_notif_rain, NotificationIconResolver.forWeatherCondition(WeatherCondition.RAIN).smallIconRes)

        db.close()
    }

    @Test
    fun `weather detail screen displays METAR local observation and disaster screen filters local scope`() {
        val loc = SavedLocation("loc_d", "Dhaka", "Dhaka", "Bangladesh", "BD", 23.81, 90.41, "Asia/Dhaka", true, false, 0)
        val cur = CurrentWeather(
            temperatureC = 28.0, feelsLikeC = 31.0, condition = WeatherCondition.PARTLY_CLOUDY, conditionLabel = "Partly Cloudy",
            isDay = true, humidityPercent = 70, relativeHumidityPercent = 70, dewPointC = 22.0, wetBulbTempC = 24.0,
            pressureHpa = 1010.0, pressureTrend = PressureTrend.STEADY, windSpeedKmh = 12.0, windDirectionDeg = 180,
            windGustKmh = 20.0, windChillC = null, heatIndexC = 31.0, visibilityKm = 8.0, cloudCoverPercent = 40,
            cloudLowPercent = 20, cloudMidPercent = 15, cloudHighPercent = 5, precipitationMm = 0.0, rainMm = 0.0,
            snowCm = 0.0, sleetMm = null, hailMm = null, rainProbabilityPercent = 20, snowProbabilityPercent = null,
            freezingLevelMeters = 4500.0, uvIndex = 5.0, uvRiskLabel = "Moderate", solarRadiationWm2 = 520.0,
            soilMoistureM3 = 0.25, soilTempC = 27.0, surfaceTempC = 27.0, capeJoulesKg = 450.0,
            surfacePressureHpa = 1008.0, vaporPressureDeficitKpa = 1.15, evapotranspirationMm = 0.42
        )
        val bundle = WeatherBundle(
            location = loc, activeProvider = ProviderId.OPEN_METEO, requestedProvider = null,
            usedFallback = false, fallbackReason = null, isOfflineCache = false, lastUpdatedEpochMs = 1L,
            current = cur, hourly = emptyList(), daily = emptyList(),
            insights = MeteorologyCalculator.buildInsights(cur, emptyList(), emptyList()),
            summaryLines = emptyList(), dailyAdvisorLines = emptyList(), providerHealthList = emptyList(),
            comparisons = emptyList(),
            localObservation = LocalStationObservation(
                stationIcao = "VGHS", stationName = "Hazrat Shahjalal Int'l", distanceKm = 4.5,
                observationTimeIso = "2026-11-28T12:00Z", rawMetar = "METAR VGHS 281200Z 18008KT CAVOK 28/22 Q1010",
                tempC = 28.0, dewpointC = 22.0, windSpeedKmh = 14.8, windDirDeg = 180,
                visibilityKm = 10.0, pressureHpa = 1010.0, weatherText = "Clear", flightCategory = "VFR"
            )
        )

        composeRule.setContent {
            MaterialTheme {
                WeatherDetailScreen(bundle = bundle, prefs = UserPreferences(), onBack = {})
            }
        }
        composeRule.onNodeWithTag("local_observation_card").assertExists()
    }

    @Test
    fun `disaster center screen filters local vs global disasters cleanly`() {
        val bundle = AlertsAndDisastersBundle(
            alerts = emptyList(),
            disasters = listOf(
                DisasterEvent(
                    id = "eq_local", title = "M3.8 Earthquake — Near Narayanganj",
                    category = DisasterCategory.EARTHQUAKE, severity = AlertSeverity.MINOR,
                    magnitudeOrIntensity = "M3.8", depthKm = 12.0, tsunamiFlag = false,
                    locationName = "Narayanganj", latitude = 23.6, longitude = 90.5,
                    eventTimeIso = "2026-11-28 08:00 UTC", eventEpochMs = 1000L,
                    distanceKm = 25.0, source = "USGS", origin = DataOrigin.GLOBAL_OFFICIAL,
                    status = "Observed · Local <=500km", affectedRegion = "Dhaka Division", url = null
                )
            ),
            floodOutlook = null,
            tsunamiStatus = TsunamiStatus(false, "No Active Tsunami Warning", "Global", "", "", "USGS", null, null),
            bmdBulletin = BmdBulletin(true, false, "Dhaka", DataOrigin.CALCULATED, "", "", emptyList(), "", 0L),
            isOfflineCache = false,
            fetchedEpochMs = 0L
        )
        composeRule.setContent {
            MaterialTheme {
                DisasterCenterScreen(
                    alertsState = UiState.Success(bundle),
                    onRefresh = {},
                    onBack = {},
                    onShowOnMap = { _, _ -> }
                )
            }
        }
        composeRule.onNodeWithTag("disaster_scope_local").performClick()
        composeRule.onNodeWithTag("disaster_scope_global").performClick()
        composeRule.onNodeWithTag("disaster_empty_state").assertExists()
    }

    @Test
    fun `14-language localization RTL flags and localized RSS feeds are complete`() {
        assertEquals(14, AppLanguage.entries.size)
        assertTrue(AppLanguage.ARABIC.isRtl)
        assertTrue(AppLanguage.URDU.isRtl)
        assertFalse(AppLanguage.ENGLISH.isRtl)
        assertFalse(AppLanguage.BENGALI.isRtl)

        val rss = RssNewsService(NetworkClient())
        val dhaka = SavedLocation("loc_d", "Dhaka", "Dhaka", "Bangladesh", "BD", 23.81, 90.41, "Asia/Dhaka", true, false, 0)
        AppLanguage.entries.forEach { lang ->
            val strings = AppLocalization.forLanguage(lang)
            assertEquals(lang, strings.language)
            assertTrue("Missing navHome for $lang", strings.navHome.isNotBlank())
            assertTrue("Missing disasterTipsTitle for $lang", strings.disasterTipsTitle.isNotBlank())
            assertTrue("Missing localAlertsTab for $lang", strings.localAlertsTab.isNotBlank())
            val feeds = rss.defaultFeedSources(lang, dhaka)
            assertTrue("RSS feeds missing for $lang", feeds.any { it.category == "Weather" })
        }
    }

    @Test
    fun `emergency numbers dataset covers 34 countries and expanded BD numbers with search`() {
        val countries = EmergencyNumbersDataset.countries()
        assertTrue("Expected at least 34 countries, got ${countries.size}", countries.size >= 34)
        assertTrue(EmergencyNumbersDataset.allEntries.size >= 90)

        val bdNumbers = EmergencyNumbersDataset.forCountry("BD").map { it.number }.toSet()
        assertTrue(bdNumbers.containsAll(setOf("999", "1090", "10941", "16163", "16263", "109", "1098", "16123", "131")))

        val fireSearch = EmergencyNumbersDataset.search(query = "fire", category = "Fire & Rescue")
        assertTrue(fireSearch.isNotEmpty())
        assertTrue(fireSearch.all { it.category == "Fire & Rescue" })
    }

    @Test
    fun `all 16 disaster guides go-bag derived local alerts and lifestyle safety radar work cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SkyPulseDatabase::class.java).allowMainThreadQueries().build()
        val client = NetworkClient()
        val alertRepo = DisasterAlertRepository(
            dao = db.dao(),
            disasterService = DisasterAndAlertService(client),
            openMeteo = OpenMeteoProvider(client),
            bmdProvider = BmdProvider(client)
        )

        assertEquals(16, DisasterGuideDataset.allGuides.size)
        assertEquals(14, DisasterGuideDataset.goBagItems.size)
        assertTrue(DisasterGuideDataset.matchForAlert(AlertCategory.CYCLONE).any { it.id == "cyclone" })
        assertTrue(DisasterGuideDataset.matchForActiveHazards(setOf(AlertCategory.EXTREME_HEAT), setOf(DisasterCategory.WILDFIRE)).size >= 2)

        val loc = SavedLocation("loc_dhaka", "Dhaka", "Dhaka", "Bangladesh", "BD", 23.81, 90.41, "Asia/Dhaka", true, false, 0)
        val extremeCur = CurrentWeather(
            temperatureC = 37.5, feelsLikeC = 43.0, condition = WeatherCondition.HEAVY_RAIN, conditionLabel = "Heavy Rain",
            isDay = true, humidityPercent = 82, relativeHumidityPercent = 82, dewPointC = 29.0, wetBulbTempC = 29.5,
            pressureHpa = 1001.0, pressureTrend = PressureTrend.FALLING, windSpeedKmh = 28.0, windDirectionDeg = 180,
            windGustKmh = 55.0, windChillC = null, heatIndexC = 43.0, visibilityKm = 2.5, cloudCoverPercent = 90,
            cloudLowPercent = 80, cloudMidPercent = 40, cloudHighPercent = 20, precipitationMm = 26.0, rainMm = 26.0,
            snowCm = null, sleetMm = null, hailMm = null, rainProbabilityPercent = 90, snowProbabilityPercent = null,
            freezingLevelMeters = null, uvIndex = 9.5, uvRiskLabel = "Very High", solarRadiationWm2 = 760.0,
            soilMoistureM3 = null, soilTempC = null, surfaceTempC = null, capeJoulesKg = 2100.0
        )
        val bundle = WeatherBundle(
            location = loc, activeProvider = ProviderId.OPEN_METEO, requestedProvider = null,
            usedFallback = false, fallbackReason = null, isOfflineCache = false, lastUpdatedEpochMs = 1L,
            current = extremeCur,
            hourly = listOf(
                HourlyForecast(
                    epochSeconds = 100L, isoTime = "2026-11-28T15:00", temperatureC = 37.0, feelsLikeC = 42.0,
                    condition = WeatherCondition.HEAVY_RAIN, conditionLabel = "Heavy Rain", isDay = true,
                    precipitationMm = 24.0, precipitationProbabilityPercent = 90, rainMm = 24.0, snowCm = null,
                    windSpeedKmh = 25.0, windDirectionDeg = 180, windGustKmh = 52.0, humidityPercent = 82,
                    pressureHpa = 1000.0, cloudCoverPercent = 90, dewPointC = 28.0, visibilityKm = 2.5, uvIndex = 9.0,
                    capeJoulesKg = 2100.0
                )
            ),
            daily = emptyList(),
            insights = MeteorologyCalculator.buildInsights(extremeCur, emptyList(), emptyList()),
            summaryLines = emptyList(), dailyAdvisorLines = emptyList(), providerHealthList = emptyList(),
            comparisons = emptyList()
        )
        val unhealthyAqi = AirQualityData(
            usAqi = 175, europeanAqi = 120, category = AqiCategory.UNHEALTHY, sourceLabel = "CAMS",
            origin = DataOrigin.MODEL_ESTIMATE, pm25 = 75.0, pm10 = 110.0, o3 = 45.0, no2 = 18.0,
            so2 = 7.0, co = 500.0, dust = null, aerosolOpticalDepth = null, pollutants = emptyList(),
            hourlyAqi = emptyList(), trendLabel = "Rising", bestOutdoorWindow = null, worstOutdoorWindow = null,
            healthGuidance = "Wear N95", fetchedEpochMs = 1L
        )

        val derived = alertRepo.deriveWeatherAlerts(loc, bundle, null, unhealthyAqi)
        assertTrue(derived.any { it.category == AlertCategory.FLASH_FLOOD })
        assertTrue(derived.any { it.category == AlertCategory.EXTREME_HEAT && it.id.startsWith("derived_wetbulb_") })
        assertTrue(derived.any { it.id.startsWith("derived_uv_") })
        assertTrue(derived.any { it.id.startsWith("derived_aqi_") })

        val safetyReport = MeteorologyCalculator.buildLifestyleSafetyReport(bundle, unhealthyAqi, derived, TemperatureUnit.CELSIUS)
        assertEquals(6, safetyReport.items.size)
        assertTrue(safetyReport.hydrationLitersRecommended >= 2.8)
        assertTrue(safetyReport.items.any { it.id == "road" })
        assertTrue(safetyReport.items.any { it.id == "thermal" && it.isRiskHigh })

        db.close()
    }

    @Test
    fun `local alerts tab and quick safety buttons render cleanly`() {
        val localBundle = AlertsAndDisastersBundle(
            alerts = listOf(
                WeatherAlert(
                    id = "local_rain_1", title = "Local Flash Flood & Waterlogging Risk",
                    category = AlertCategory.FLASH_FLOOD, severity = AlertSeverity.SEVERE,
                    urgency = "Expected", certainty = "Likely", sourceName = "SkyPulse",
                    issuingAuthority = "Local Sensor Model", origin = DataOrigin.MODEL_ESTIMATE,
                    issueTimeIso = "Now", startTimeIso = "Now", expiryTimeIso = "+3h",
                    affectedArea = "Dhaka", distanceKm = 0.0, latitude = 23.81, longitude = 90.41,
                    description = "Heavy rain burst detected", instruction = "Avoid flooded roads"
                )
            ),
            disasters = emptyList(),
            floodOutlook = null,
            tsunamiStatus = TsunamiStatus(false, "Clear", "Global", "", "", "USGS", null, null),
            bmdBulletin = BmdBulletin(true, false, "Dhaka", DataOrigin.CALCULATED, "", "", emptyList(), "", 0L),
            isOfflineCache = false,
            fetchedEpochMs = 0L
        )

        composeRule.setContent {
            MaterialTheme {
                AlertsScreen(
                    alertsState = UiState.Success(localBundle),
                    activeLocationName = "Dhaka",
                    onRefresh = {},
                    onSelectAlert = {},
                    onOpenDisasters = {},
                    onOpenDisasterTips = {},
                    onOpenEmergencyNumbers = {}
                )
            }
        }
        composeRule.onNodeWithTag("alerts_tab_local").assertExists().performClick()
        composeRule.onNodeWithTag("alerts_open_tips").assertExists()
        composeRule.onNodeWithTag("alerts_open_emergency").assertExists()
    }

    @Test
    fun `disaster tips screen renders active hazard banner go-bag checklist and sos tools`() {
        var toggledId: String? = null
        val localBundle = AlertsAndDisastersBundle(
            alerts = listOf(
                WeatherAlert(
                    id = "local_rain_1", title = "Local Flash Flood & Waterlogging Risk",
                    category = AlertCategory.FLASH_FLOOD, severity = AlertSeverity.SEVERE,
                    urgency = "Expected", certainty = "Likely", sourceName = "SkyPulse",
                    issuingAuthority = "Local Sensor Model", origin = DataOrigin.MODEL_ESTIMATE,
                    issueTimeIso = "Now", startTimeIso = "Now", expiryTimeIso = "+3h",
                    affectedArea = "Dhaka", distanceKm = 0.0, latitude = 23.81, longitude = 90.41,
                    description = "Heavy rain burst detected", instruction = "Avoid flooded roads"
                )
            ),
            disasters = emptyList(),
            floodOutlook = null,
            tsunamiStatus = TsunamiStatus(false, "Clear", "Global", "", "", "USGS", null, null),
            bmdBulletin = BmdBulletin(true, false, "Dhaka", DataOrigin.CALCULATED, "", "", emptyList(), "", 0L),
            isOfflineCache = false,
            fetchedEpochMs = 0L
        )

        composeRule.setContent {
            MaterialTheme {
                DisasterTipsScreen(
                    alertsState = UiState.Success(localBundle),
                    prefs = UserPreferences(),
                    isSosWhistlePlaying = false,
                    onToggleSosWhistle = {},
                    onToggleGoBagItem = { id, _ -> toggledId = id },
                    onResetGoBag = {},
                    onOpenEmergencyNumbers = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("tips_active_hazard_banner").assertExists()
        composeRule.onNodeWithTag("tips_tab_gobag").performClick()
        composeRule.onNodeWithTag("gobag_item_water").performClick()
        assertEquals("water", toggledId)
        composeRule.onNodeWithTag("tips_tab_sos").performClick()
        composeRule.onNodeWithTag("sos_whistle_button").assertExists()
    }
}

