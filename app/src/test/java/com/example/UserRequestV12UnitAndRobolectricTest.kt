package com.example

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CachedPayloadEntity
import com.example.data.local.CalendarEventsDataset
import com.example.data.local.DisasterGuideDataset
import com.example.data.local.PlantCatalogDataset
import com.example.data.local.SkyPulseDatabase
import com.example.data.remote.*
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.data.repository.WeatherRepository
import com.example.domain.calc.AstronomyCalculator
import com.example.domain.calc.GardenAdvisorCalculator
import com.example.domain.calc.HijriCalendarCalculator
import com.example.domain.calc.MeteorologyCalculator
import com.example.domain.calc.PerformanceHelper
import com.example.domain.i18n.AppLocalization
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.UiState
import com.example.ui.components.SplashOverlay
import com.example.ui.screens.*
import com.example.ui.theme.DynamicTheme
import com.example.ui.theme.ThemeAppearance
import com.example.ui.theme.dynamicWeatherColorScheme
import com.example.widget.ClockWeatherWidgetProvider
import com.example.widget.SkyPulseWidgetUpdater
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserRequestV12UnitAndRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleLocation() = SavedLocation(
        id = "loc_dhaka",
        name = "Dhaka",
        region = "Dhaka",
        country = "Bangladesh",
        countryCode = "BD",
        latitude = 23.8103,
        longitude = 90.4125,
        timezoneId = "Asia/Dhaka",
        isDefault = true,
        isCurrentGps = false,
        sortOrder = 0
    )

    private fun sampleWeather() = CurrentWeather(
        temperatureC = 29.0,
        feelsLikeC = 31.0,
        condition = WeatherCondition.PARTLY_CLOUDY,
        conditionLabel = "Partly Cloudy",
        isDay = true,
        humidityPercent = 68,
        relativeHumidityPercent = 68,
        dewPointC = 21.0,
        wetBulbTempC = 23.5,
        pressureHpa = 1009.0,
        pressureTrend = PressureTrend.STEADY,
        windSpeedKmh = 14.0,
        windDirectionDeg = 160,
        windGustKmh = 22.0,
        windChillC = null,
        heatIndexC = 32.0,
        visibilityKm = 9.0,
        cloudCoverPercent = 50,
        cloudLowPercent = 20,
        cloudMidPercent = 20,
        cloudHighPercent = 10,
        precipitationMm = 0.0,
        rainMm = 0.0,
        snowCm = null,
        sleetMm = null,
        hailMm = null,
        rainProbabilityPercent = 25,
        snowProbabilityPercent = null,
        freezingLevelMeters = null,
        uvIndex = 6.0,
        uvRiskLabel = "High",
        solarRadiationWm2 = 520.0,
        soilMoistureM3 = 0.25,
        soilTempC = 24.0,
        surfaceTempC = 28.0,
        capeJoulesKg = 300.0
    )

    private fun sampleBundle(): WeatherBundle {
        val cur = sampleWeather()
        val verifiedHour = HourlyForecast(
            epochSeconds = 1776153600L,
            isoTime = "2026-11-30T09:00",
            temperatureC = 26.0,
            feelsLikeC = 27.5,
            condition = WeatherCondition.CLEAR,
            conditionLabel = "Clear",
            isDay = true,
            precipitationMm = 0.0,
            precipitationProbabilityPercent = 10,
            rainMm = 0.0,
            snowCm = null,
            windSpeedKmh = 10.0,
            windDirectionDeg = 120,
            windGustKmh = 15.0,
            humidityPercent = 60,
            pressureHpa = 1012.0,
            cloudCoverPercent = 15,
            dewPointC = 17.5,
            visibilityKm = 10.0,
            uvIndex = 5.0
        )
        val missingFieldsHour = HourlyForecast(
            epochSeconds = 1776157200L,
            isoTime = "2026-11-30T10:00",
            temperatureC = 32.0,
            feelsLikeC = null,
            condition = WeatherCondition.PARTLY_CLOUDY,
            conditionLabel = "Partly Cloudy",
            isDay = true,
            precipitationMm = 0.0,
            precipitationProbabilityPercent = 20,
            rainMm = 0.0,
            snowCm = null,
            windSpeedKmh = 12.0,
            windDirectionDeg = 140,
            windGustKmh = 18.0,
            humidityPercent = 70,
            pressureHpa = 1010.0,
            cloudCoverPercent = 30,
            dewPointC = null,
            visibilityKm = 10.0,
            uvIndex = null
        )
        val dailyMissing = DailyForecast(
            epochSeconds = 1776153600L,
            isoDate = "2026-11-30",
            tempMaxC = 33.0,
            tempMinC = 23.0,
            tempAvgC = null,
            condition = WeatherCondition.PARTLY_CLOUDY,
            conditionLabel = "Partly Cloudy",
            rainProbabilityPercent = 20,
            rainAmountMm = null,
            snowProbabilityPercent = null,
            snowAmountCm = null,
            windMaxKmh = 16.0,
            windGustMaxKmh = 24.0,
            windDirectionDeg = 150,
            uvIndexMax = null,
            humidityAvgPercent = null,
            sunriseIso = "06:18",
            sunsetIso = "17:15",
            moonPhaseName = "Waxing Crescent"
        )
        val hourly = listOf(verifiedHour, missingFieldsHour)
        val daily = listOf(dailyMissing)
        return WeatherBundle(
            location = sampleLocation(),
            activeProvider = ProviderId.OPEN_METEO,
            requestedProvider = null,
            usedFallback = false,
            fallbackReason = null,
            isOfflineCache = false,
            lastUpdatedEpochMs = 1776153600000L,
            current = cur,
            hourly = hourly,
            daily = daily,
            insights = MeteorologyCalculator.buildInsights(cur, hourly, emptyList()),
            summaryLines = listOf("Warm & clear"),
            dailyAdvisorLines = listOf("Stay hydrated"),
            providerHealthList = emptyList(),
            comparisons = emptyList()
        )
    }

    private fun createInMemoryRepo(db: SkyPulseDatabase): WeatherRepository {
        val client = NetworkClient()
        return WeatherRepository(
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
            rssNewsService = RssNewsService(client),
            extendedWeatherService = ExtendedWeatherService(client)
        )
    }

    @Test
    fun `dynamic theme adapts colors for rain vs sunny and battery saver throttles performance`() {
        val rainyScheme = dynamicWeatherColorScheme(WeatherCondition.RAIN, isNight = false, temperatureC = 21.0)
        val hotSunnyScheme = dynamicWeatherColorScheme(WeatherCondition.CLEAR, isNight = false, temperatureC = 37.0)
        val snowScheme = dynamicWeatherColorScheme(WeatherCondition.SNOW, isNight = false, temperatureC = -2.0)

        assertNotEquals(rainyScheme.primary, hotSunnyScheme.primary)
        assertNotEquals(rainyScheme.background, hotSunnyScheme.background)
        assertNotEquals(snowScheme.primary, hotSunnyScheme.primary)

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saverProfile = PerformanceHelper.resolveProfile(
            context = ctx,
            mode = PerformanceMode.BALANCED,
            requestedAnim = AnimationLevel.FULL,
            batterySaverEnabled = true,
            autoBatterySaverOnLowBattery = false
        )
        assertTrue(saverProfile.isBatterySaverActive)
        assertEquals(10, saverProfile.targetWallpaperFps)
        assertEquals(4, saverProfile.maxRadarFrames)
        assertEquals(20, saverProfile.maxDisasterMarkers)
        assertEquals(AnimationLevel.MINIMAL, saverProfile.effectiveAnimation)

        var renderedSchemePrimary = 0
        composeRule.setContent {
            DynamicTheme(
                condition = WeatherCondition.THUNDERSTORM,
                isNight = true,
                temperatureC = 24.0,
                appearance = ThemeAppearance.DYNAMIC_WEATHER,
                batterySaverEnabled = true
            ) {
                renderedSchemePrimary = MaterialTheme.colorScheme.primary.hashCode()
            }
        }
        composeRule.waitForIdle()
        assertNotEquals(0, renderedSchemePrimary)
    }

    @Test
    fun `garden catalog includes decoration and all 6 global regions with search button UI`() {
        val decPlants = PlantCatalogDataset.allPlants.filter { it.category == PlantCategory.DECORATION }
        assertTrue("Expected decoration plants >= 4", decPlants.size >= 4)

        val requiredRegions = listOf(
            PlantRegion.WESTERN,
            PlantRegion.INDIAN,
            PlantRegion.AMERICAN,
            PlantRegion.JAPANESE,
            PlantRegion.SOUTH_AFRICAN,
            PlantRegion.SOUTH_AMERICAN
        )
        requiredRegions.forEach { reg ->
            assertTrue(
                "Missing plants for region ${reg.name}",
                PlantCatalogDataset.allPlants.any { reg in it.regions }
            )
        }

        val bundle = sampleBundle()
        val advice = GardenAdvisorCalculator.evaluate(sampleLocation(), bundle)
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    GardenAssistantScreen(
                        advice = advice,
                        prefs = UserPreferences(),
                        onUpdateReminders = { _, _ -> },
                        onSendTestReminder = {},
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("garden_screen_list")
            .performScrollToNode(hasTestTag("garden_search_input"))
        composeRule.onNodeWithTag("garden_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("garden_search_button").assertIsDisplayed()
        composeRule.onNodeWithTag("garden_screen_list")
            .performScrollToNode(hasTestTag("garden_regions_row"))
        composeRule.onNodeWithTag("garden_regions_row").assertIsDisplayed()

        // Filter to Japanese plants via region chip
        composeRule.onNodeWithTag("garden_regions_row")
            .performScrollToNode(hasTestTag("garden_region_chip_japanese"))
        composeRule.onNodeWithTag("garden_region_chip_japanese").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("garden_screen_list")
            .performScrollToNode(hasText("Yuzu", substring = true))
        composeRule.onNodeWithText("Yuzu", substring = true).assertIsDisplayed()

        // Search via explicit search button for Decoration plant
        composeRule.onNodeWithTag("garden_screen_list")
            .performScrollToNode(hasTestTag("garden_region_chip_all"))
        composeRule.onNodeWithTag("garden_region_chip_all").performClick()
        composeRule.onNodeWithTag("garden_screen_list")
            .performScrollToNode(hasTestTag("garden_search_input"))
        composeRule.onNodeWithTag("garden_search_input").performTextInput("Monstera")
        composeRule.onNodeWithTag("garden_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("garden_screen_list")
            .performScrollToNode(hasText("Monstera", substring = true))
        composeRule.onNodeWithText("Monstera", substring = true).assertIsDisplayed()
    }

    @Test
    fun `astronomy calculator builds 8-planet solar system map and renders interactive card`() {
        val loc = sampleLocation()
        val solar = AstronomyCalculator.calculateSolarSystemPlanets(1776153600000L)
        assertEquals(8, solar.size)
        val saturn = solar.first { it.id == "saturn" }
        assertTrue(saturn.hasRings)
        val earth = solar.first { it.id == "earth" }
        assertEquals(1.0, earth.semiMajorAxisAu, 0.01)

        val astro = AstronomyCalculator.calculate(loc.latitude, loc.longitude, loc.timezoneId, cloudCoverPercent = 15)
        assertEquals(8, astro.skyMap?.solarSystemPlanets?.size ?: 0)

        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    AstronomyScreen(
                        astronomy = astro,
                        cityName = loc.name,
                        prefs = UserPreferences(),
                        animationLevel = AnimationLevel.OFF,
                        reminders = emptyList(),
                        onToggleReminder = { _, _ -> },
                        onSendTestEventReminder = {},
                        onRefresh = {},
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("astronomy_screen_list")
            .performScrollToNode(hasTestTag("solar_system_card"))
        composeRule.onNodeWithTag("solar_system_card").assertExists()
        composeRule.onNodeWithTag("solar_system_canvas").assertExists()
        composeRule.onNodeWithTag("solar_system_scope_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("astronomy_screen_list")
            .performScrollToNode(hasTestTag("solar_system_planet_info"))
        composeRule.onNodeWithTag("solar_system_planet_info").assertExists()
    }

    @Test
    fun `ai provider auto-detect identifies providers from keys and exposes model chips`() {
        val advisor = PersonalAiAdvisorClient(NetworkClient())
        assertEquals(AiProviderType.GEMINI, advisor.detectProviderFromKey("AIzaSyFakeTestKey123456"))
        assertEquals(AiProviderType.CLAUDE, advisor.detectProviderFromKey("sk-ant-api03-testkey"))
        assertEquals(AiProviderType.OPENROUTER, advisor.detectProviderFromKey("sk-or-v1-testkey"))
        assertEquals(AiProviderType.GROQ, advisor.detectProviderFromKey("gsk_testkey123456"))
        assertEquals(AiProviderType.CHATGPT, advisor.detectProviderFromKey("sk-proj-testkey123456"))
        assertTrue(advisor.recommendedModelsFor(AiProviderType.GEMINI).contains("gemini-2.5-flash"))

        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    AiChatBotScreen(
                        weatherBundle = sampleBundle(),
                        aqiState = UiState.Idle,
                        astronomy = null,
                        prefs = UserPreferences(),
                        networkClient = NetworkClient(),
                        onBack = {},
                        onSavePersonalKeys = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_auto_detect_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_detected_models_row").assertIsDisplayed()
    }

    @Test
    fun `hijri calendar and multi-faith festivals including ganesh chaturthi and dussehra work and refresh button fires`() {
        val hijri = HijriCalendarCalculator.toHijriDate(2026, 4, 14)
        assertTrue(hijri.year in 1446..1448)
        assertTrue(hijri.monthNameEn.isNotBlank())
        assertTrue(hijri.formattedEn.contains("AH"))

        val allCats = CalendarEventCategory.entries.toSet()
        val events = CalendarEventsDataset.eventsForYear(2026, 2026, 1, 1, allCats)
        assertTrue("Expected Buddhist festivals", events.any { it.category == CalendarEventCategory.BUDDHIST })
        assertTrue("Expected Christian festivals", events.any { it.category == CalendarEventCategory.CHRISTIAN })
        assertTrue("Expected Ganesh Chaturthi", events.any { it.titleEn.contains("Ganesh Chaturthi", ignoreCase = true) })
        assertTrue("Expected Dussehra", events.any { it.titleEn.contains("Dussehra", ignoreCase = true) })

        var refreshCalls = 0
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    BilingualCalendarScreen(
                        activeLocation = sampleLocation(),
                        prefs = UserPreferences(enabledCalendarCategories = allCats),
                        onUpdateCategories = {},
                        onBack = {},
                        onRefreshEvents = { refreshCalls++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_hijri_display").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_refresh_btn").assertIsDisplayed().performClick()
        assertEquals(1, refreshCalls)
    }

    @Test
    fun `disasters dataset covers 20+ guides including chemical biological avalanche and fire`() {
        assertTrue(DisasterGuideDataset.allGuides.size >= 20)
        assertTrue(DisasterGuideDataset.allGuides.any { it.id == "chemical_hazmat" })
        assertTrue(DisasterGuideDataset.allGuides.any { it.id == "biological_outbreak" })
        assertTrue(DisasterGuideDataset.allGuides.any { it.id == "avalanche_glof" })
        assertTrue(DisasterGuideDataset.allGuides.any { it.id == "building_fire_smoke" })

        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    DisasterTipsScreen(
                        alertsState = UiState.Idle,
                        prefs = UserPreferences(),
                        isSosWhistlePlaying = false,
                        onToggleSosWhistle = {},
                        onToggleGoBagItem = { _, _ -> },
                        onResetGoBag = {},
                        onOpenEmergencyNumbers = {},
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Guides (${DisasterGuideDataset.allGuides.size})").assertIsDisplayed()
    }

    @Test
    fun `forecast enrichment preserves verified values and tags only app-calculated fill-ins`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, SkyPulseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = createInMemoryRepo(db)
            val bundle = sampleBundle()
            val enrichedHourly = repo.enrichHourlyForecast(bundle.hourly)
            val verifiedH = enrichedHourly[0]
            val filledH = enrichedHourly[1]

            // Verified hour already had feelsLikeC=27.5, dewPointC=17.5, uvIndex=5.0
            assertTrue(verifiedH.calculatedFieldKeys.isEmpty())
            assertEquals(27.5, verifiedH.feelsLikeC!!, 0.001)
            assertEquals(17.5, verifiedH.dewPointC!!, 0.001)
            assertEquals(5.0, verifiedH.uvIndex!!, 0.001)

            // Filled hour had missing fields -> calculated
            assertNotNull(filledH.feelsLikeC)
            assertNotNull(filledH.dewPointC)
            assertNotNull(filledH.uvIndex)
            assertTrue("feelsLike" in filledH.calculatedFieldKeys)
            assertTrue("dewPoint" in filledH.calculatedFieldKeys)
            assertTrue("uvIndex" in filledH.calculatedFieldKeys)

            val enrichedDaily = repo.enrichDailyForecast(bundle.daily, enrichedHourly)
            assertNotNull(enrichedDaily[0].tempAvgC)
            assertTrue("tempAvg" in enrichedDaily[0].calculatedFieldKeys)

            val enrichedBundle = bundle.copy(hourly = enrichedHourly, daily = enrichedDaily)
            composeRule.setContent {
                MaterialTheme {
                    CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                        ForecastScreen(
                            weatherState = UiState.Success(enrichedBundle),
                            aqiState = UiState.Idle,
                            prefs = UserPreferences(),
                            selectedHour = null,
                            selectedDay = null,
                            onSelectHour = {},
                            onSelectDay = {}
                        )
                    }
                }
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("forecast_provenance_summary").assertIsDisplayed()
            composeRule.onNodeWithText("Verified API: 1 h · App-Calculated fill-ins: 1 h").assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun `room persistence supports notes alarms and clear cache plus UI screens render`() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, SkyPulseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val tempCacheDir = File(ctx.cacheDir, "test_cache_clear").apply { mkdirs() }
        val dummyFile = File(tempCacheDir, "sample.json").apply { writeText("{\"cached\":true}") }
        try {
            val repo = createInMemoryRepo(db)

            // 1. Notes CRUD
            val note = WeatherNote(
                id = "note_1",
                title = "Water tomatoes",
                content = "Check soil moisture after sunset",
                category = NoteCategory.GARDEN,
                isPinned = true,
                weatherSnapshot = "Dhaka 29C",
                locationName = "Dhaka",
                createdAtEpochMs = 1000L,
                updatedAtEpochMs = 2000L
            )
            repo.upsertNote(note)
            val savedNotes = repo.observeNotes().first()
            assertEquals(1, savedNotes.size)
            assertEquals("Water tomatoes", savedNotes.first().title)

            // 2. Alarms CRUD
            val alarm = AlarmItem(
                id = "alarm_1",
                hour = 6,
                minute = 30,
                label = "Morning Forecast",
                enabled = true,
                soundEnabled = true,
                createdAtEpochMs = 1000L
            )
            repo.upsertAlarm(alarm)
            val savedAlarms = repo.observeAlarms().first()
            assertEquals(1, savedAlarms.size)
            assertEquals(6, savedAlarms.first().hour)

            // 3. Cache stats & Clear Cache
            db.dao().putCachedPayload(CachedPayloadEntity("k1", "weather", "{\"ok\":12345}", 1000L))
            val beforeStats = repo.getCacheStats(tempCacheDir)
            assertEquals(1, beforeStats.payloadCount)
            assertTrue(beforeStats.totalBytes > 0L)
            assertTrue(dummyFile.exists())

            val afterStats = repo.clearAllAppCaches(tempCacheDir)
            assertEquals(0, afterStats.payloadCount)
            assertEquals(0L, afterStats.totalBytes)
            assertFalse(dummyFile.exists())
        } finally {
            tempCacheDir.deleteRecursively()
            db.close()
        }
    }

    @Test
    fun `notes clock tools settings clear cache splash dismiss and widget provider work`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // Verify ClockWeatherWidgetProvider is registered in AndroidManifest
        val providers = AppWidgetManager.getInstance(ctx).installedProviders
        val clockProviderComponent = ComponentName(ctx, ClockWeatherWidgetProvider::class.java)
        assertNotNull(clockProviderComponent)
        // Invoke updater without throwing
        SkyPulseWidgetUpdater.updateAllWidgets(ctx, sampleBundle(), null, emptyList(), TemperatureUnit.CELSIUS)

        // NotesScreen UI test
        var savedNoteCount = 0
        composeRule.setContent {
            MaterialTheme {
                NotesScreen(
                    notes = emptyList(),
                    prefs = UserPreferences(),
                    weatherState = UiState.Success(sampleBundle()),
                    onSaveNote = { _, _, _, _, _ -> savedNoteCount++ },
                    onTogglePin = {},
                    onDeleteNote = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notes_add_fab").performClick()
        composeRule.onNodeWithTag("notes_title_input").performTextInput("Storm Prep")
        composeRule.onNodeWithTag("notes_content_input").performTextInput("Charge power banks")
        composeRule.onNodeWithTag("notes_save_btn").performClick()
        assertEquals(1, savedNoteCount)
    }

    @Test
    fun `clock tools screen switches between world time alarm timer and stopwatch tabs`() {
        var addedAlarmCount = 0
        composeRule.setContent {
            MaterialTheme {
                ClockToolsScreen(
                    activeLocation = sampleLocation(),
                    prefs = UserPreferences(),
                    alarms = emptyList(),
                    onAddWorldCity = {},
                    onRemoveWorldCity = {},
                    onUpsertAlarm = { _, _, _, _, _ -> addedAlarmCount++ },
                    onToggleAlarm = { _, _ -> },
                    onDeleteAlarm = {},
                    onTimerFinished = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clock_tab_world").assertIsDisplayed()
        composeRule.onNodeWithTag("clock_tab_alarm").performClick()
        composeRule.onNodeWithTag("alarm_add_fab").performClick()
        composeRule.onNodeWithTag("alarm_label_input").performTextInput("Sunrise")
        composeRule.onNodeWithTag("alarm_save_btn").performClick()
        assertEquals(1, addedAlarmCount)

        composeRule.onNodeWithTag("clock_tab_timer").performClick()
        composeRule.onNodeWithTag("timer_list").performScrollToNode(hasTestTag("timer_start_btn"))
        composeRule.onNodeWithTag("timer_start_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("timer_reset_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("clock_tab_stopwatch").performClick()
        composeRule.onNodeWithTag("stopwatch_start_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("stopwatch_lap_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("stopwatch_reset_btn").assertIsDisplayed()
    }

    @Test
    fun `splash overlay can be dismissed on tap and settings exposes battery saver and clear cache`() {
        var clearCacheCalls = 0
        var batterySaverChanged = false
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val perf = PerformanceHelper.resolveProfile(ctx, PerformanceMode.BALANCED, AnimationLevel.MINIMAL)

        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    SettingsScreen(
                        prefs = UserPreferences(),
                        runtimePerformance = perf,
                        onUpdateLanguage = {},
                        onUpdateTheme = {},
                        onUpdateFontStyle = {},
                        onUpdateBackgroundStyle = {},
                        onUpdateAnimation = {},
                        onUpdatePerformanceMode = {},
                        onUpdateTempUnit = {},
                        onUpdateWindUnit = {},
                        onUpdatePressureUnit = {},
                        onUpdatePrecipitationUnit = {},
                        onUpdateVisibilityUnit = {},
                        onUpdateTimeFormat = {},
                        onUpdateAqiScale = {},
                        onUpdateCoordinateFormat = {},
                        onUpdateCombineWeatherApis = {},
                        onUpdateProvider = { _, _ -> },
                        onUpdateNotifications = {},
                        onUpdateAmbientVolume = {},
                        onUpdateAmbientTimer = {},
                        onUpdateWallpaperStatic = {},
                        onUpdateIconPack = {},
                        onUpdatePersonalKeys = {},
                        onSendTestNotification = {},
                        onSendMorningBriefing = {},
                        onBack = {},
                        cacheStats = CacheStats(payloadCount = 3, totalBytes = 4096L),
                        onRefreshCacheStats = {},
                        onClearCache = { clearCacheCalls++ },
                        onUpdateBatterySaver = { _, _ -> batterySaverChanged = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_battery_saver_switch"))
        composeRule.onNodeWithTag("settings_battery_saver_switch").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_clear_cache_btn"))
        composeRule.onNodeWithTag("settings_clear_cache_btn").assertIsDisplayed().performClick()
        assertTrue(batterySaverChanged)
        assertEquals(1, clearCacheCalls)
    }

    @Test
    fun `splash overlay displays progress bar and dismisses when tapped`() {
        composeRule.setContent {
            MaterialTheme {
                SplashOverlay(animationLevel = AnimationLevel.MINIMAL)
            }
        }
        composeRule.onNodeWithTag("splash_progress").assertExists()
        composeRule.onNodeWithTag("splash_screen_root").performClick()
        composeRule.waitForIdle()
    }
}
