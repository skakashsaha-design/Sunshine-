package com.example

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalendarEventsDataset
import com.example.data.local.DisasterGuideDataset
import com.example.data.local.EmergencyNumbersDataset
import com.example.data.local.PlantCatalogDataset
import com.example.data.local.SkyPulseDatabase
import com.example.data.remote.NetworkClient
import com.example.data.remote.PersonalAiAdvisorClient
import com.example.data.remote.RssNewsService
import com.example.domain.calc.GardenAdvisorCalculator
import com.example.domain.calc.MeteorologyCalculator
import com.example.domain.i18n.AppLocalization
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.notification.NotificationHelper
import com.example.ui.UiState
import com.example.ui.screens.AiChatBotScreen
import com.example.ui.screens.BilingualCalendarScreen
import com.example.ui.screens.EmergencyNumbersScreen
import com.example.ui.screens.GardenAssistantScreen
import com.example.ui.screens.LifestyleHealthScreen
import com.example.ui.screens.WeatherDetailScreen
import com.example.ui.screens.formatObservationShareText
import com.example.ui.screens.resolveXyzTemplate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserRequestV10UnitAndRobolectricTest {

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

    private fun sampleWeather(
        tempC: Double = 27.0,
        condition: WeatherCondition = WeatherCondition.PARTLY_CLOUDY,
        windKmh: Double = 12.0,
        gustKmh: Double = 18.0,
        visibilityKm: Double = 10.0,
        precipMm: Double = 0.0,
        rainProb: Int = 10
    ) = CurrentWeather(
        temperatureC = tempC,
        feelsLikeC = tempC,
        condition = condition,
        conditionLabel = condition.name,
        isDay = true,
        humidityPercent = 62,
        relativeHumidityPercent = 62,
        dewPointC = 19.0,
        wetBulbTempC = 21.5,
        pressureHpa = 1012.0,
        pressureTrend = PressureTrend.STEADY,
        windSpeedKmh = windKmh,
        windDirectionDeg = 180,
        windGustKmh = gustKmh,
        windChillC = null,
        heatIndexC = tempC,
        visibilityKm = visibilityKm,
        cloudCoverPercent = 25,
        cloudLowPercent = 10,
        cloudMidPercent = 10,
        cloudHighPercent = 5,
        precipitationMm = precipMm,
        rainMm = precipMm,
        snowCm = null,
        sleetMm = null,
        hailMm = null,
        rainProbabilityPercent = rainProb,
        snowProbabilityPercent = null,
        freezingLevelMeters = null,
        uvIndex = 4.5,
        uvRiskLabel = "Moderate",
        solarRadiationWm2 = 420.0,
        soilMoistureM3 = 0.25,
        soilTempC = 24.0,
        surfaceTempC = 26.0,
        capeJoulesKg = 250.0
    )

    private fun sampleBundle(current: CurrentWeather = sampleWeather()): WeatherBundle = WeatherBundle(
        location = sampleLocation(),
        activeProvider = ProviderId.OPEN_METEO,
        requestedProvider = null,
        usedFallback = false,
        fallbackReason = null,
        isOfflineCache = false,
        lastUpdatedEpochMs = 1700000000000L,
        current = current,
        hourly = listOf(
            HourlyForecast(
                epochSeconds = 1776168000L,
                isoTime = "2026-04-14T12:00",
                temperatureC = current.temperatureC,
                feelsLikeC = current.feelsLikeC,
                condition = current.condition,
                conditionLabel = current.conditionLabel,
                isDay = true,
                precipitationMm = current.precipitationMm,
                precipitationProbabilityPercent = current.rainProbabilityPercent,
                rainMm = current.rainMm,
                snowCm = null,
                windSpeedKmh = current.windSpeedKmh,
                windDirectionDeg = current.windDirectionDeg,
                windGustKmh = current.windGustKmh,
                humidityPercent = current.humidityPercent,
                pressureHpa = current.pressureHpa,
                cloudCoverPercent = current.cloudCoverPercent,
                dewPointC = current.dewPointC,
                visibilityKm = current.visibilityKm,
                uvIndex = current.uvIndex
            )
        ),
        daily = emptyList(),
        insights = MeteorologyCalculator.buildInsights(current, emptyList(), emptyList()),
        summaryLines = listOf("Clear & mild"),
        dailyAdvisorLines = listOf("Stay hydrated"),
        providerHealthList = emptyList(),
        comparisons = emptyList(),
        localObservation = LocalStationObservation(
            stationIcao = "VGHS",
            stationName = "Hazrat Shahjalal Intl",
            distanceKm = 8.4,
            tempC = 27.0,
            dewpointC = 19.0,
            windSpeedKmh = 12.0,
            windDirDeg = 180,
            pressureHpa = 1012.0,
            visibilityKm = 10.0,
            flightCategory = "VFR",
            weatherText = "Few clouds",
            rawMetar = "METAR VGHS 140600Z 18007KT 9999 FEW025 27/19 Q1012",
            observationTimeIso = "06:00Z",
            source = "AviationWeather"
        )
    )

    private fun sampleAqi(usAqi: Int, cat: AqiCategory) = AirQualityData(
        usAqi = usAqi,
        europeanAqi = usAqi,
        category = cat,
        sourceLabel = "Open-Meteo",
        origin = DataOrigin.OBSERVED,
        pm25 = 18.0,
        pm10 = 25.0,
        o3 = 30.0,
        no2 = 12.0,
        so2 = 4.0,
        co = 0.3,
        dust = null,
        aerosolOpticalDepth = null,
        pollutants = emptyList(),
        hourlyAqi = emptyList(),
        trendLabel = "Steady",
        bestOutdoorWindow = null,
        worstOutdoorWindow = null,
        healthGuidance = "Monitor",
        fetchedEpochMs = 1L
    )

    @Test
    fun `safety calculator computes go outside drive and play verdicts for calm vs severe weather`() {
        val calmReport = MeteorologyCalculator.buildLifestyleSafetyReport(
            bundle = sampleBundle(),
            aqi = sampleAqi(45, AqiCategory.GOOD),
            alerts = emptyList(),
            unit = TemperatureUnit.CELSIUS
        )
        assertEquals(3, calmReport.activityVerdicts.size)
        assertTrue(calmReport.activityVerdicts.all { it.verdict == SafetyDecisionLevel.GO })

        val severeCurrent = sampleWeather(
            tempC = 39.0,
            condition = WeatherCondition.THUNDERSTORM,
            windKmh = 58.0,
            gustKmh = 82.0,
            visibilityKm = 0.6,
            precipMm = 18.0,
            rainProb = 95
        )
        val severeAlert = WeatherAlert(
            id = "bmd_1",
            title = "Severe Thunderstorm & Squall",
            category = AlertCategory.THUNDERSTORM,
            severity = AlertSeverity.SEVERE,
            urgency = "Immediate",
            certainty = "Observed",
            sourceName = "BMD",
            issuingAuthority = "BMD",
            origin = DataOrigin.OFFICIAL_BMD,
            issueTimeIso = "10:00",
            startTimeIso = "10:00",
            expiryTimeIso = "16:00",
            affectedArea = "Dhaka",
            distanceKm = 5.0,
            latitude = 23.81,
            longitude = 90.41,
            description = "Squall winds and lightning",
            instruction = "Stay indoors"
        )
        val stormReport = MeteorologyCalculator.buildLifestyleSafetyReport(
            bundle = sampleBundle(severeCurrent),
            aqi = sampleAqi(210, AqiCategory.VERY_UNHEALTHY),
            alerts = listOf(severeAlert),
            unit = TemperatureUnit.CELSIUS
        )
        val outside = stormReport.activityVerdicts.first { it.id == "go_outside" }
        val drive = stormReport.activityVerdicts.first { it.id == "drive" }
        val play = stormReport.activityVerdicts.first { it.id == "play_outdoors" }
        assertEquals(SafetyDecisionLevel.AVOID, outside.verdict)
        assertEquals(SafetyDecisionLevel.AVOID, drive.verdict)
        assertEquals(SafetyDecisionLevel.AVOID, play.verdict)
    }

    @Test
    fun `lifestyle health screen displays should go outside drive and play verdict cards`() {
        val report = MeteorologyCalculator.buildLifestyleSafetyReport(
            bundle = sampleBundle(),
            aqi = null,
            alerts = emptyList(),
            unit = TemperatureUnit.CELSIUS
        )
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    LifestyleHealthScreen(report = report, onOpenDisasterTips = {}, onBack = {})
                }
            }
        }
        composeRule.onNodeWithTag("lifestyle_health_list").performScrollToNode(hasTestTag("verdict_card_go_outside"))
        composeRule.onNodeWithTag("verdict_card_go_outside").assertIsDisplayed()
        composeRule.onNodeWithTag("lifestyle_health_list").performScrollToNode(hasTestTag("verdict_card_drive"))
        composeRule.onNodeWithTag("verdict_card_drive").assertIsDisplayed()
        composeRule.onNodeWithTag("lifestyle_health_list").performScrollToNode(hasTestTag("verdict_card_play_outdoors"))
        composeRule.onNodeWithTag("verdict_card_play_outdoors").assertIsDisplayed()
    }

    @Test
    fun `all 14 app languages provide non blank localized strings for new keys`() {
        val en = AppLocalization.forLanguage(AppLanguage.ENGLISH)
        assertEquals(14, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val s = AppLocalization.forLanguage(lang)
            assertTrue("todaysDecisionsTitle blank in $lang", s.todaysDecisionsTitle.isNotBlank())
            assertTrue("shouldGoOutsideLabel blank in $lang", s.shouldGoOutsideLabel.isNotBlank())
            assertTrue("shouldDriveLabel blank in $lang", s.shouldDriveLabel.isNotBlank())
            assertTrue("shouldPlayLabel blank in $lang", s.shouldPlayLabel.isNotBlank())
            assertTrue("organicFertilizerTitle blank in $lang", s.organicFertilizerTitle.isNotBlank())
            assertTrue("topGardeningTipsTitle blank in $lang", s.topGardeningTipsTitle.isNotBlank())
            assertTrue("aiChatTitle blank in $lang", s.aiChatTitle.isNotBlank())
            assertTrue("ongoingNotificationLabel blank in $lang", s.ongoingNotificationLabel.isNotBlank())
            assertTrue("shareObservationLabel blank in $lang", s.shareObservationLabel.isNotBlank())
            assertTrue("mapLayerAddonsTitle blank in $lang", s.mapLayerAddonsTitle.isNotBlank())
            if (lang != AppLanguage.ENGLISH) {
                assertNotEquals("todaysDecisionsTitle not translated in $lang", en.todaysDecisionsTitle, s.todaysDecisionsTitle)
                assertNotEquals("ongoingNotificationLabel not translated in $lang", en.ongoingNotificationLabel, s.ongoingNotificationLabel)
                assertNotEquals(
                    "disasterCategoryLabel CYCLONE not translated in $lang",
                    en.disasterCategoryLabel(DisasterCategory.CYCLONE),
                    s.disasterCategoryLabel(DisasterCategory.CYCLONE)
                )
            }
        }
    }

    @Test
    fun `rss parser extracts epoch timestamps sorts newest first and adds recency filter`() {
        val xml = """
            <rss version="2.0"><channel>
              <item>
                <title>Older Flood Update</title>
                <pubDate>Mon, 20 Oct 2025 06:00:00 +0000</pubDate>
                <link>https://example.org/old</link>
              </item>
              <item>
                <title>Latest Cyclone Bulletin</title>
                <pubDate>Thu, 27 Nov 2025 14:30:00 +0000</pubDate>
                <link>https://example.org/new</link>
              </item>
            </channel></rss>
        """.trimIndent()
        val parsed = RssNewsService.parseFeedXml(xml, "BMD", "Weather")
        assertEquals(2, parsed.size)
        assertEquals("Latest Cyclone Bulletin", parsed.first().title)
        assertTrue(parsed[0].timestampEpochMs > parsed[1].timestampEpochMs)

        val feeds = RssNewsService(NetworkClient()).defaultFeedSources(AppLanguage.ENGLISH, sampleLocation())
        assertTrue(feeds.any { it.url.contains("when%3A2d") || it.url.contains("when%3A3d") })
    }

    @Test
    fun `personal ai advisor honors user key even if personalAiEnabled false and surfaces errors instead of silent mock`() = runBlocking {
        val client = PersonalAiAdvisorClient(NetworkClient())

        // Blank key -> failure
        val blankRes = client.generateChatReply(
            config = PersonalApiKeys(aiProvider = AiProviderType.GEMINI, personalAiKey = ""),
            weatherContext = "Dhaka 27C",
            historyPairs = emptyList(),
            userQuestion = "What to wear?"
        )
        assertTrue(blankRes.isFailure)

        // Custom unreachable localhost URL with personalAiEnabled = false MUST still attempt live call (never canned reply)
        val unreachableRes = client.generateChatReply(
            config = PersonalApiKeys(
                aiProvider = AiProviderType.CHATGPT,
                personalAiEnabled = false,
                personalAiKey = "sk-test-123456",
                personalAiEndpoint = "http://127.0.0.1:1/v1/chat/completions"
            ),
            weatherContext = "Dhaka 27C",
            historyPairs = listOf("user" to "hi", "assistant" to "hello"),
            userQuestion = "Should I bring an umbrella?"
        )
        assertTrue(unreachableRes.isFailure)
        assertFalse(unreachableRes.exceptionOrNull()?.message.orEmpty().contains("blank", ignoreCase = true))
    }

    @Test
    fun `disaster guides include concise immediate first aid for snake bite burns cuts poison and downed lines`() {
        val ids = DisasterGuideDataset.allGuides.map { it.id }.toSet()
        assertTrue(ids.containsAll(listOf("snake_bite", "fire_burns", "deep_cuts", "poisoning", "drowning_downed_line")))
        val snake = DisasterGuideDataset.allGuides.first { it.id == "snake_bite" }
        assertTrue(snake.immediateRule.length in 30..240)
        assertTrue(snake.avoidDonts.any { it.contains("tourniquet", ignoreCase = true) })
        val burns = DisasterGuideDataset.allGuides.first { it.id == "fire_burns" }
        assertTrue(burns.avoidDonts.any { it.contains("toothpaste", ignoreCase = true) })
    }

    @Test
    fun `emergency dataset includes bomb squad poison control and emergency screen saves categorized contacts`() {
        val bdBomb = EmergencyNumbersDataset.allEntries.filter { it.countryCode == "BD" && it.category == "Bomb Squad" }
        assertTrue(bdBomb.isNotEmpty())
        val poison = EmergencyNumbersDataset.allEntries.filter { it.category == "Poison Control" }
        assertTrue(poison.size >= 2)
        assertTrue(EmergencyContactCategories.ALL.containsAll(listOf("Doctor", "Hospital", "Ambulance", "Police", "Fire Fighter", "Bomb Squad", "Poison Control")))

        var savedProfile: EmergencyProfile? = null
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    EmergencyNumbersScreen(
                        activeCountryCode = "BD",
                        activeLocation = sampleLocation(),
                        prefs = UserPreferences(),
                        onSaveEmergencyProfile = { savedProfile = it },
                        onOpenDisasterTips = {},
                        onBack = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("emergency_add_contact_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emergency_contact_cat_hospital").performScrollTo().performClick()
        composeRule.onNodeWithTag("emergency_contact_name_input").performScrollTo().performTextInput("Dhaka Medical Trauma")
        composeRule.onNodeWithTag("emergency_contact_number_input").performScrollTo().performTextInput("0255165088")
        composeRule.onNodeWithTag("emergency_save_contact_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        val contact = savedProfile?.customContacts?.lastOrNull()
        assertNotNull(contact)
        assertEquals("Hospital", contact?.category)
        assertEquals("Dhaka Medical Trauma", contact?.name)
    }

    @Test
    fun `calendar includes expanded hindu festivals and supports refresh custom events and reminders`() {
        val events2026 = CalendarEventsDataset.eventsForYear(
            year = 2026,
            todayYear = 2026,
            todayMonth = 1,
            todayDay = 1,
            enabledCategories = setOf(CalendarEventCategory.HINDU_BENGALI)
        )
        assertTrue(events2026.any { it.id == "saraswati_puja_2026" })
        assertTrue(events2026.any { it.id == "maha_shivaratri_2026" })
        assertTrue(events2026.any { it.id == "dol_purnima_holi_2026" })
        assertTrue(events2026.any { it.id == "durga_ashtami_2026" })
        assertTrue(events2026.any { it.id == "lakshmi_puja_2026" })
        assertTrue(events2026.any { it.id == "bhai_phonta_2026" })

        val futureCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Dhaka")).apply {
            add(java.util.Calendar.DAY_OF_YEAR, 2)
        }
        val fYear = futureCal.get(java.util.Calendar.YEAR)
        val fMonth = futureCal.get(java.util.Calendar.MONTH) + 1
        val fDay = futureCal.get(java.util.Calendar.DAY_OF_MONTH)
        val expectedIso = String.format(java.util.Locale.US, "%04d-%02d-%02d", fYear, fMonth, fDay)

        var toggledReminder: Boolean? = null
        var plannedDate: String? = null
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    BilingualCalendarScreen(
                        activeLocation = sampleLocation(),
                        prefs = UserPreferences(
                            customCalendarEvents = listOf(
                                CustomCalendarEvent(
                                    id = "custom_test_1",
                                    title = "Rooftop Stargazing Picnic",
                                    year = fYear,
                                    month = fMonth,
                                    day = fDay,
                                    emoji = "🔭",
                                    note = "Bring tripod"
                                )
                            )
                        ),
                        onUpdateCategories = {},
                        onBack = {},
                        onToggleEventReminder = { _, enabled -> toggledReminder = enabled },
                        onPlanEventWeather = { plannedDate = it }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("calendar_refresh_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("calendar_add_event_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("bilingual_calendar_list").performScrollToNode(hasTestTag("calendar_reminder_custom_test_1"))
        composeRule.onNodeWithTag("calendar_reminder_custom_test_1").performClick()
        assertEquals(true, toggledReminder)
        composeRule.onNodeWithTag("bilingual_calendar_list").performScrollToNode(hasTestTag("calendar_plan_custom_test_1"))
        composeRule.onNodeWithTag("calendar_plan_custom_test_1").performClick()
        assertEquals(expectedIso, plannedDate)
    }

    @Test
    fun `garden catalog includes expanded vegetables herbs organic fertilizers and top tips`() {
        assertTrue(PlantCatalogDataset.allPlants.size >= 22)
        assertTrue(PlantCatalogDataset.allPlants.any { it.id == "okra" })
        assertTrue(PlantCatalogDataset.allPlants.any { it.id == "mango" })
        assertTrue(PlantCatalogDataset.allPlants.any { it.id == "curry_leaf" })
        assertTrue(PlantCatalogDataset.organicFertilizerRecipes.size >= 5)
        assertTrue(PlantCatalogDataset.topGardeningTips.size >= 5)

        val advice = GardenAdvisorCalculator.evaluate(
            location = sampleLocation(),
            weather = sampleBundle(),
            epochMs = 1776153600000L
        )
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
        composeRule.onNodeWithTag("garden_screen_list").performScrollToNode(hasTestTag("fertilizer_card_compost_bin"))
        composeRule.onNodeWithTag("fertilizer_card_compost_bin").assertIsDisplayed()
        composeRule.onNodeWithTag("garden_screen_list").performScrollToNode(hasTestTag("garden_tip_morning_water"))
        composeRule.onNodeWithTag("garden_tip_morning_water").assertIsDisplayed()
    }

    @Test
    fun `custom map layer addon resolves template and observation share text includes telemetry`() {
        val url = resolveXyzTemplate(
            template = "https://tile.openweathermap.org/map/precipitation_new/{z}/{x}/{y}.png?appid={apikey}",
            z = 6,
            x = 42,
            y = 28,
            apiKey = "TEST_KEY_99"
        )
        assertEquals("https://tile.openweathermap.org/map/precipitation_new/6/42/28.png?appid=TEST_KEY_99", url)

        val bundle = sampleBundle()
        val obs = bundle.localObservation!!
        val shared = formatObservationShareText("Dhaka", obs, UserPreferences())
        assertTrue(shared.contains("VGHS"))
        assertTrue(shared.contains("Dhaka"))
        assertTrue(shared.contains("METAR VGHS"))

        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    WeatherDetailScreen(bundle = bundle, prefs = UserPreferences(), onBack = {})
                }
            }
        }
        composeRule.onNodeWithTag("share_local_observation_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `ongoing notification dispatch and cancel succeed cleanly under android context`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, SkyPulseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val helper = NotificationHelper(app, db.dao())
        helper.dispatchOngoingWeatherNotification(
            weather = sampleBundle(),
            aqi = null,
            alerts = emptyList(),
            unit = TemperatureUnit.CELSIUS
        )
        helper.cancelOngoingWeatherNotification()
        db.close()
    }

    @Test
    fun `ai chat config panel opens when key is blank and saves user key`() {
        var savedKeys: PersonalApiKeys? = null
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
                        onSavePersonalKeys = { savedKeys = it }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("ai_chat_config_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_provider_chip_groq").performClick()
        composeRule.onNodeWithTag("ai_chat_key_input").performTextInput("gsk_test_key_123")
        composeRule.onNodeWithTag("ai_chat_save_key").performClick()
        assertEquals(AiProviderType.GROQ, savedKeys?.aiProvider)
        assertEquals("gsk_test_key_123", savedKeys?.personalAiKey)
        assertEquals(true, savedKeys?.personalAiEnabled)
    }
}
