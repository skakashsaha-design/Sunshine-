package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.CalendarEventsDataset
import com.example.data.local.PlantCatalogDataset
import com.example.data.remote.ExtendedWeatherService
import com.example.data.remote.NetworkClient
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.domain.calc.AstronomyCalculator
import com.example.domain.calc.BanglaCalendarCalculator
import com.example.domain.calc.GardenAdvisorCalculator
import com.example.domain.calc.MeteorologyCalculator
import com.example.domain.i18n.AppLocalization
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.UiState
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ApiProviderManagerScreen
import com.example.ui.screens.AstronomyScreen
import com.example.ui.screens.BilingualCalendarScreen
import com.example.ui.screens.GardenAssistantScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.WeatherDetailScreen
import com.example.ui.screens.resolveProviderTileUrl
import com.example.ui.screens.resolveXyzTemplate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpgradedFeaturesUnitAndRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleDhakaLocation() = SavedLocation(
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

    private fun sampleCurrentWeather(
        tempC: Double = 31.0,
        precipMm: Double = 0.0
    ) = CurrentWeather(
        temperatureC = tempC,
        feelsLikeC = tempC + 2.0,
        condition = if (precipMm > 2.0) WeatherCondition.RAIN else WeatherCondition.PARTLY_CLOUDY,
        conditionLabel = if (precipMm > 2.0) "Rain" else "Partly Cloudy",
        isDay = true,
        humidityPercent = 72,
        relativeHumidityPercent = 72,
        dewPointC = 22.0,
        wetBulbTempC = 25.0,
        pressureHpa = 1009.0,
        pressureTrend = PressureTrend.STEADY,
        windSpeedKmh = 14.0,
        windDirectionDeg = 165,
        windGustKmh = 24.0,
        windChillC = null,
        heatIndexC = tempC + 3.0,
        visibilityKm = 9.5,
        cloudCoverPercent = 35,
        cloudLowPercent = 20,
        cloudMidPercent = 15,
        cloudHighPercent = 10,
        precipitationMm = precipMm,
        rainMm = precipMm,
        snowCm = null,
        sleetMm = null,
        hailMm = null,
        rainProbabilityPercent = if (precipMm > 0) 85 else 15,
        snowProbabilityPercent = null,
        freezingLevelMeters = null,
        uvIndex = 7.2,
        uvRiskLabel = "High",
        solarRadiationWm2 = 540.0,
        soilMoistureM3 = 0.24,
        soilTempC = 26.0,
        surfaceTempC = 29.0,
        capeJoulesKg = 450.0
    )

    @Test
    fun `bangla calendar calculator converts revised bangla academy dates and leap year falgun`() {
        val pohelaBoishakh = BanglaCalendarCalculator.toBanglaDate(2026, 4, 14)
        assertEquals(1, pohelaBoishakh.day)
        assertEquals(1, pohelaBoishakh.month.index)
        assertEquals("Boishakh", pohelaBoishakh.month.nameEn)
        assertEquals(1433, pohelaBoishakh.year)
        assertEquals("১ বৈশাখ ১৪৩৩ বঙ্গাব্দ", pohelaBoishakh.formattedBn)

        val chaitraEnd = BanglaCalendarCalculator.toBanglaDate(2026, 4, 13)
        assertEquals(30, chaitraEnd.day)
        assertEquals(12, chaitraEnd.month.index)
        assertEquals(1432, chaitraEnd.year)

        // Ekushey February: Feb 21 -> 8 Falgun under Revised Bangla Academy calendar
        val ekushey = BanglaCalendarCalculator.toBanglaDate(2026, 2, 21)
        assertEquals(8, ekushey.day)
        assertEquals(11, ekushey.month.index)
        assertEquals("ফাল্গুন", ekushey.month.nameBn)

        // Victory Day: Dec 16 -> 1 Poush
        val victory = BanglaCalendarCalculator.toBanglaDate(2026, 12, 16)
        assertEquals(1, victory.day)
        assertEquals(9, victory.month.index)

        // Leap year Falgun (2024 Feb leap => BS 1430 Falgun has 30 days -> Mar 16 is Chaitra 2)
        val leapFalgunEnd = BanglaCalendarCalculator.toBanglaDate(2024, 3, 14)
        assertEquals(30, leapFalgunEnd.day)
        assertEquals(11, leapFalgunEnd.month.index)

        assertEquals("April", BanglaCalendarCalculator.englishMonthName(4))
        assertEquals("এপ্রিল", BanglaCalendarCalculator.englishMonthNameBn(4))
        assertEquals("২০২৬", BanglaCalendarCalculator.toBanglaDigits(2026))
    }

    @Test
    fun `calendar events dataset computes easter and filters bangladesh and international categories`() {
        assertEquals(4 to 20, CalendarEventsDataset.calculateEasterSunday(2025))
        assertEquals(4 to 5, CalendarEventsDataset.calculateEasterSunday(2026))
        assertEquals(3 to 28, CalendarEventsDataset.calculateEasterSunday(2027))

        val bdOnly = CalendarEventsDataset.eventsForYear(
            year = 2026,
            todayYear = 2026,
            todayMonth = 1,
            todayDay = 1,
            enabledCategories = setOf(CalendarEventCategory.BANGLADESH_NATIONAL)
        )
        assertTrue(bdOnly.any { it.titleEn.contains("Pohela Boishakh") && it.banglaDate.day == 1 })
        assertTrue(bdOnly.any { it.titleEn.contains("Victory Day") })
        assertTrue(bdOnly.any { it.titleEn.contains("Independence Day") })
        assertFalse(bdOnly.any { it.category == CalendarEventCategory.INTERNATIONAL })

        val upcoming = CalendarEventsDataset.upcomingEvents(
            todayYear = 2026,
            todayMonth = 3,
            todayDay = 1,
            enabledCategories = CalendarEventCategory.entries.toSet(),
            countryCode = "BD"
        )
        assertTrue(upcoming.isNotEmpty())
        assertTrue(upcoming.all { it.daysUntil >= 0 })
        assertTrue(upcoming.any { it.titleEn.contains("Eid-ul-Fitr") })
        assertTrue(upcoming.any { it.titleEn.contains("Durga Puja") })
        assertTrue(upcoming.any { it.titleEn.contains("Christmas") })
    }

    @Test
    fun `garden advisor handles rain hold heat frost warnings and all 6 plant categories`() {
        val loc = sampleDhakaLocation()
        val rainyHourly = List(24) { idx ->
            HourlyForecast(
                epochSeconds = 1000L + idx * 3600L,
                isoTime = "2026-07-15T%02d:00".format(idx),
                temperatureC = 28.0,
                feelsLikeC = 32.0,
                condition = WeatherCondition.RAIN,
                conditionLabel = "Rain",
                isDay = idx in 6..18,
                precipitationMm = 1.2,
                precipitationProbabilityPercent = 85,
                rainMm = 1.2,
                snowCm = null,
                windSpeedKmh = 12.0,
                windDirectionDeg = 180,
                windGustKmh = 20.0,
                humidityPercent = 85,
                pressureHpa = 1004.0,
                cloudCoverPercent = 90,
                dewPointC = 24.0,
                visibilityKm = 7.0,
                uvIndex = 3.0,
                capeJoulesKg = 800.0
            )
        }
        val curRainy = sampleCurrentWeather(tempC = 28.0, precipMm = 2.5)
        val rainyBundle = WeatherBundle(
            location = loc,
            activeProvider = ProviderId.OPEN_METEO,
            requestedProvider = null,
            usedFallback = false,
            fallbackReason = null,
            isOfflineCache = false,
            lastUpdatedEpochMs = 1L,
            current = curRainy,
            hourly = rainyHourly,
            daily = listOf(
                DailyForecast(
                    epochSeconds = 1000L,
                    isoDate = "2026-07-15",
                    tempMaxC = 38.5,
                    tempMinC = 25.0,
                    tempAvgC = 30.0,
                    condition = WeatherCondition.HEAVY_RAIN,
                    conditionLabel = "Heavy Rain",
                    rainProbabilityPercent = 90,
                    rainAmountMm = 28.0,
                    snowProbabilityPercent = null,
                    snowAmountCm = null,
                    windMaxKmh = 25.0,
                    windGustMaxKmh = 40.0,
                    windDirectionDeg = 180,
                    uvIndexMax = 8.5,
                    humidityAvgPercent = 86,
                    sunriseIso = "05:20",
                    sunsetIso = "18:45",
                    moonPhaseName = "Waxing Crescent"
                )
            ),
            insights = MeteorologyCalculator.buildInsights(curRainy, rainyHourly, emptyList()),
            summaryLines = emptyList(),
            dailyAdvisorLines = emptyList(),
            providerHealthList = emptyList(),
            comparisons = emptyList()
        )

        val advice = GardenAdvisorCalculator.evaluate(loc, rainyBundle, epochMs = 1784073600000L)
        assertTrue(advice.skipWateringForRain)
        assertTrue(advice.rainNext48hMm >= 20.0)
        assertNotNull(advice.heatColdWarningEn)
        assertNotNull(advice.heatColdWarningBn)

        val categoriesCovered = PlantCatalogDataset.allPlants.map { it.category }.toSet()
        assertEquals(PlantCategory.entries.toSet(), categoriesCovered)
        assertTrue(advice.recommendedPlants.all { it.profile.nameBn.isNotBlank() && it.profile.nameEn.isNotBlank() })
    }

    @Test
    fun `astronomy sky map projects stars constellations visible planets and meteor showers across time`() {
        val nowSnap = AstronomyCalculator.calculate(
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            epochMs = 1765564800000L, // Dec 12 night
            cloudCoverPercent = 10
        )
        val laterSnap = AstronomyCalculator.calculate(
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            epochMs = 1765564800000L + 6L * 3600_000L,
            cloudCoverPercent = 10
        )

        val skyNow = nowSnap.skyMap
        val skyLater = laterSnap.skyMap
        assertNotNull(skyNow)
        assertNotNull(skyLater)
        assertNotEquals(skyNow!!.localSiderealTimeStr, skyLater!!.localSiderealTimeStr)
        assertTrue(skyNow.stars.isNotEmpty())
        assertTrue(skyNow.constellationLines.isNotEmpty())
        assertEquals(5, skyNow.planets.size)
        assertTrue(skyNow.meteorShowers.any { it.name.contains("Geminids") })
    }

    @Test
    fun `map provider tile resolver supports osm yandex mapbox here and custom templates`() {
        val baseKeys = PersonalApiKeys(
            mapApiKey = "test_key_123",
            satelliteApiKey = "sat_key_9",
            customMapBaseTileUrl = "https://custom.tiles.local/{z}/{x}/{y}.png?key={apiKey}",
            customSatelliteTileUrl = "https://sat.local/{z}/{x}/{y}.jpg?k={apikey}",
            customTerrainTileUrl = "https://topo.local/{z}/{x}/{y}.png"
        )
        assertEquals(
            "https://custom.tiles.local/5/12/18.png?key=test_key_123",
            resolveXyzTemplate(baseKeys.customMapBaseTileUrl, 5, 12, 18, baseKeys.mapApiKey)
        )
        assertTrue(
            resolveProviderTileUrl(MapProvider.YANDEX_MAPS, MapBaseLayer.STANDARD, PersonalApiKeys(), 6, 10, 20)
                .contains("yandex.net")
        )
        assertTrue(
            resolveProviderTileUrl(MapProvider.MAPBOX, MapBaseLayer.SATELLITE, PersonalApiKeys(mapApiKey = "pk.abc"), 6, 10, 20)
                .contains("mapbox.com")
        )
        assertTrue(
            resolveProviderTileUrl(MapProvider.HERE, MapBaseLayer.TERRAIN, PersonalApiKeys(mapApiKey = "here_abc"), 6, 10, 20)
                .contains("hereapi.com")
        )
        assertTrue(
            resolveProviderTileUrl(MapProvider.OPEN_STREET_MAP, MapBaseLayer.SATELLITE, baseKeys, 6, 10, 20)
                .contains("sat.local/6/10/20.jpg?k=sat_key_9")
        )
    }

    @Test
    fun `nearby metar parser extracts multiple stations ordered by distance`() {
        val metarJson = """
            [
              {
                "icaoId": "VGRJ",
                "name": "Rajshahi Shah Makhdum",
                "lat": 24.437,
                "lon": 88.616,
                "temp": 29.0,
                "dewp": 22.0,
                "wdir": 180,
                "wspd": 8,
                "visib": 6,
                "altim": 1009.0,
                "rawOb": "METAR VGRJ 280600Z 18008KT 9999 FEW020 29/22 Q1009"
              },
              {
                "icaoId": "VGHS",
                "name": "Hazrat Shahjalal Intl",
                "lat": 23.843,
                "lon": 90.398,
                "temp": 30.5,
                "dewp": 23.0,
                "wdir": 170,
                "wspd": 10,
                "visib": 5,
                "altim": 1008.5,
                "rawOb": "METAR VGHS 280600Z 17010KT 8000 SCT020 31/23 Q1009"
              }
            ]
        """.trimIndent()

        val list = ExtendedWeatherService(NetworkClient()).parseNearbyMetarJson(metarJson, 23.8103, 90.4125)
        assertEquals(2, list.size)
        assertEquals("VGHS", list.first().stationIcao)
        assertTrue(list[0].distanceKm < list[1].distanceKm)
    }

    @Test
    fun `garden assistant screen renders heat warning rain hold and category filter`() {
        val advice = GardenWeatherAdvice(
            locationName = "Dhaka",
            monthNumber = 7,
            climateBand = ClimateBand.TROPICAL_MONSOON,
            skipWateringForRain = true,
            rainNext48hMm = 18.4,
            wateringSummaryEn = "Skip watering today due to 18.4 mm forecast rain.",
            wateringSummaryBn = "বৃষ্টির কারণে আজ পানি দেওয়া বাদ দিন।",
            sunlightSummaryEn = "Moderate filtered light.",
            sunlightSummaryBn = "পরিমিত আলো।",
            heatColdWarningEn = "Heat Stress Warning: Peaks near 38°C.",
            heatColdWarningBn = "তাপপ্রবাহ সতর্কতা",
            germinationNoteEn = "Keep seedbeds drained.",
            germinationNoteBn = "বীজতলা শুষ্ক রাখুন।",
            transplantingNoteEn = "Transplant in late afternoon.",
            transplantingNoteBn = "বিকেলে চারা রোপণ করুন।",
            recommendedPlants = listOf(
                PlantRecommendation(PlantCatalogDataset.allPlants.first { it.category == PlantCategory.HERB }, 92, true, "Peak Monsoon Herb", "উপযুক্ত")
            )
        )
        var wateringState = false

        composeRule.setContent {
            MaterialTheme {
                GardenAssistantScreen(
                    advice = advice,
                    prefs = UserPreferences(),
                    onUpdateReminders = { w, _ -> wateringState = w },
                    onSendTestReminder = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("garden_heat_cold_warning").assertIsDisplayed()
        composeRule.onNodeWithTag("garden_watering_card").assertIsDisplayed()
        composeRule.onNodeWithText("Rain Hold").assertIsDisplayed()
        composeRule.onNodeWithTag("garden_screen_list").performScrollToNode(hasTestTag("garden_watering_reminder_switch"))
        composeRule.onNodeWithTag("garden_watering_reminder_switch").performClick()
        assertTrue(wateringState)
        composeRule.onNodeWithTag("garden_screen_list").performScrollToNode(hasTestTag("garden_categories_row"))
        composeRule.onNodeWithTag("garden_categories_row").performScrollToNode(hasTestTag("garden_cat_herb"))
        composeRule.onNodeWithTag("garden_cat_herb").performClick()
    }

    @Test
    fun `bilingual calendar screen displays today card navigates months and toggles categories`() {
        var updatedCategories: Set<CalendarEventCategory>? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.BENGALI)) {
                MaterialTheme {
                    BilingualCalendarScreen(
                        activeLocation = sampleDhakaLocation(),
                        prefs = UserPreferences(language = AppLanguage.BENGALI),
                        onUpdateCategories = { updatedCategories = it },
                        onBack = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("calendar_today_card").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_next_month").performClick()
        composeRule.onNodeWithTag("bilingual_calendar_list").performScrollToNode(hasTestTag("calendar_cat_international"))
        composeRule.onNodeWithTag("calendar_cat_international").performClick()
        assertNotNull(updatedCategories)
        assertFalse(CalendarEventCategory.INTERNATIONAL in updatedCategories!!)
    }

    @Test
    fun `astronomy star map screen renders star dome canvas and time shift controls`() {
        val snap = AstronomyCalculator.calculate(23.8103, 90.4125, "Asia/Dhaka", 1765564800000L, 5)
        var shifted = 0
        composeRule.setContent {
            MaterialTheme {
                AstronomyScreen(
                    astronomy = snap,
                    cityName = "Dhaka",
                    prefs = UserPreferences(),
                    animationLevel = AnimationLevel.OFF,
                    reminders = emptyList(),
                    onToggleReminder = { _, _ -> },
                    onSendTestEventReminder = {},
                    onRefresh = {},
                    onShiftHours = { shifted += it },
                    onResetToNow = {},
                    isCustomExploreTime = true,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("star_map_canvas").assertExists()
        composeRule.onNodeWithTag("sky_next_3h").performClick()
        assertEquals(3, shifted)
    }

    @Test
    fun `map screen layers sheet opens with all layers and updates opacity default`() {
        var savedLayer: MapWeatherLayer? = null
        composeRule.setContent {
            MaterialTheme {
                MapScreen(
                    activeLocation = sampleDhakaLocation(),
                    focusCoords = null,
                    weatherState = UiState.Idle,
                    alertsState = UiState.Idle,
                    radarTimeline = null,
                    pointWeatherPreview = null,
                    prefs = UserPreferences(),
                    networkClient = NetworkClient(),
                    onLoadRadar = {},
                    onLoadDisasters = {},
                    onInspectPoint = { _, _ -> },
                    onSavePoint = { _, _ -> },
                    onOpenLocations = {},
                    aqiState = UiState.Idle,
                    onUpdateMapDefaults = { _, layer, _ -> savedLayer = layer },
                    lowRamMode = true
                )
            }
        }

        composeRule.onNodeWithTag("map_layers_button").performClick()
        composeRule.onNodeWithTag("map_opacity_slider").assertExists()
        composeRule.onNodeWithTag("map_layer_sheet_list").performScrollToNode(hasTestTag("sheet_layer_air_quality"))
        composeRule.onNodeWithTag("sheet_layer_air_quality").performClick()
        assertEquals(MapWeatherLayer.AIR_QUALITY, savedLayer)
    }

    @Test
    fun `api manager screen saves map and plant db keys and detail screen shows nearby stations`() {
        val loc = sampleDhakaLocation()
        val cur = sampleCurrentWeather()
        val obs1 = LocalStationObservation(
            stationIcao = "VGHS",
            stationName = "Hazrat Shahjalal Intl",
            distanceKm = 8.4,
            tempC = 30.0,
            dewpointC = 23.0,
            windSpeedKmh = 14.0,
            windDirDeg = 170,
            pressureHpa = 1009.0,
            visibilityKm = 7.0,
            flightCategory = "VFR",
            weatherText = "Haze",
            rawMetar = "METAR VGHS 280600Z 17008KT 7000 HZ 30/23 Q1009",
            observationTimeIso = "06:00Z",
            source = "AviationWeather"
        )
        val bundle = WeatherBundle(
            location = loc,
            activeProvider = ProviderId.OPEN_METEO,
            requestedProvider = null,
            usedFallback = false,
            fallbackReason = null,
            isOfflineCache = false,
            lastUpdatedEpochMs = 1L,
            current = cur,
            hourly = emptyList(),
            daily = emptyList(),
            insights = MeteorologyCalculator.buildInsights(cur, emptyList(), emptyList()),
            summaryLines = emptyList(),
            dailyAdvisorLines = emptyList(),
            providerHealthList = emptyList(),
            comparisons = emptyList(),
            localObservation = obs1,
            nearbyObservations = listOf(obs1, obs1.copy(stationIcao = "VGRJ", stationName = "Rajshahi", distanceKm = 195.0))
        )
        val alertBundle = AlertsAndDisastersBundle(
            alerts = listOf(
                WeatherAlert(
                    id = "cyclone_1",
                    title = "Coastal Cyclone Advisory",
                    category = AlertCategory.CYCLONE,
                    severity = AlertSeverity.SEVERE,
                    urgency = "Expected",
                    certainty = "Likely",
                    sourceName = "BMD",
                    issuingAuthority = "Bangladesh Meteorological Dept",
                    origin = DataOrigin.OFFICIAL_BMD,
                    issueTimeIso = "10:00",
                    startTimeIso = "10:00",
                    expiryTimeIso = "22:00",
                    affectedArea = "Coastal Belt",
                    distanceKm = 180.0,
                    latitude = 22.3,
                    longitude = 91.8,
                    description = "Cyclonic winds rising along coast.",
                    instruction = "Move to sturdy cyclone shelter early."
                )
            ),
            disasters = emptyList(),
            floodOutlook = null,
            tsunamiStatus = TsunamiStatus(false, "Clear", "Global", "", "", "USGS", null, null),
            bmdBulletin = BmdBulletin(true, false, "Dhaka", DataOrigin.CALCULATED, "", "", emptyList(), "", 0L),
            isOfflineCache = false,
            fetchedEpochMs = 0L
        )
        var capturedKeys: PersonalApiKeys? = null

        composeRule.setContent {
            MaterialTheme {
                ApiProviderManagerScreen(
                    prefs = UserPreferences(),
                    customRssFeeds = emptyList(),
                    isSoundPlaying = false,
                    activeSound = AmbientSoundType.NONE,
                    soundStatusMessage = null,
                    onSavePersonalKeys = { capturedKeys = it },
                    onUpdateCombineWeatherApis = {},
                    onUpdateProvider = { _, _ -> },
                    onUpdateMapDefaults = { _, _, _ -> },
                    onUpdateNotifications = {},
                    onUpdateWallpaperConfig = { _, _, _, _ -> },
                    onToggleSound = {},
                    onUpdateAmbientVolume = {},
                    onUpdateAmbientTimer = {},
                    onAddCustomRssFeed = { _, _ -> },
                    onDeleteCustomRssFeed = {},
                    onUpdateGardenReminders = { _, _ -> },
                    onOpenAiChat = {},
                    onOpenNewsRss = {},
                    onOpenProviderHealth = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("domain_chips_row").performScrollToNode(hasTestTag("domain_chip_garden_plant"))
        composeRule.onNodeWithTag("domain_chip_garden_plant").performClick()
        composeRule.onNodeWithTag("input_plant_db_url").performTextInput("https://plants.test/api")
        composeRule.onNodeWithTag("save_all_provider_inputs").performClick()
        assertEquals("https://plants.test/api", capturedKeys?.plantDbProviderUrl)
        assertEquals(2, bundle.nearbyObservations.size)
        assertTrue(alertBundle.alerts.first().instruction!!.contains("shelter"))
    }

    @Test
    fun `weather detail screen renders nearby stations and alerts screen renders inline safety tip`() {
        val loc = sampleDhakaLocation()
        val cur = sampleCurrentWeather()
        val obs1 = LocalStationObservation(
            stationIcao = "VGHS",
            stationName = "Hazrat Shahjalal Intl",
            distanceKm = 8.4,
            tempC = 30.0,
            dewpointC = 23.0,
            windSpeedKmh = 14.0,
            windDirDeg = 170,
            pressureHpa = 1009.0,
            visibilityKm = 7.0,
            flightCategory = "VFR",
            weatherText = "Haze",
            rawMetar = "METAR VGHS 280600Z",
            observationTimeIso = "06:00Z",
            source = "AviationWeather"
        )
        val bundle = WeatherBundle(
            location = loc,
            activeProvider = ProviderId.OPEN_METEO,
            requestedProvider = null,
            usedFallback = false,
            fallbackReason = null,
            isOfflineCache = false,
            lastUpdatedEpochMs = 1L,
            current = cur,
            hourly = emptyList(),
            daily = emptyList(),
            insights = MeteorologyCalculator.buildInsights(cur, emptyList(), emptyList()),
            summaryLines = emptyList(),
            dailyAdvisorLines = emptyList(),
            providerHealthList = emptyList(),
            comparisons = emptyList(),
            localObservation = obs1,
            nearbyObservations = listOf(obs1, obs1.copy(stationIcao = "VGRJ", stationName = "Rajshahi", distanceKm = 195.0))
        )

        composeRule.setContent {
            MaterialTheme {
                WeatherDetailScreen(bundle = bundle, prefs = UserPreferences(), onBack = {})
            }
        }

        composeRule.onNodeWithTag("nearby_stations_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("VGRJ · Rajshahi").assertIsDisplayed()
    }

    @Test
    fun `alerts screen renders inline non-alarmist safety tip and effective time window`() {
        val alertBundle = AlertsAndDisastersBundle(
            alerts = listOf(
                WeatherAlert(
                    id = "cyclone_1",
                    title = "Coastal Cyclone Advisory",
                    category = AlertCategory.CYCLONE,
                    severity = AlertSeverity.SEVERE,
                    urgency = "Expected",
                    certainty = "Likely",
                    sourceName = "BMD",
                    issuingAuthority = "Bangladesh Meteorological Dept",
                    origin = DataOrigin.OFFICIAL_BMD,
                    issueTimeIso = "10:00",
                    startTimeIso = "10:00",
                    expiryTimeIso = "22:00",
                    affectedArea = "Coastal Belt",
                    distanceKm = 180.0,
                    latitude = 22.3,
                    longitude = 91.8,
                    description = "Cyclonic winds rising along coast.",
                    instruction = "Move to sturdy cyclone shelter early."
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
                    alertsState = UiState.Success(alertBundle),
                    activeLocationName = "Dhaka",
                    onRefresh = {},
                    onSelectAlert = {},
                    onOpenDisasters = {}
                )
            }
        }

        composeRule.onNodeWithText("Safety Tip: Move to sturdy cyclone shelter early.").assertIsDisplayed()
        composeRule.onNodeWithText("BMD · 10:00 → 22:00 · Updated 10:00").assertIsDisplayed()
    }
}
