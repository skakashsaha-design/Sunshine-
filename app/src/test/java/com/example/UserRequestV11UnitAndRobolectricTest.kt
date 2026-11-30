package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.EmergencyNumbersDataset
import com.example.data.remote.NetworkClient
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.domain.calc.AstronomyCalculator
import com.example.domain.calc.MeteorologyCalculator
import com.example.domain.i18n.AppLocalization
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.UiState
import com.example.ui.components.InteractiveTempPrecipChart
import com.example.ui.screens.AstronomyScreen
import com.example.ui.screens.EmergencyNumbersScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.resolveProviderTileUrl
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserRequestV11UnitAndRobolectricTest {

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
        cloudCoverPercent = 70,
        cloudLowPercent = 30,
        cloudMidPercent = 25,
        cloudHighPercent = 15,
        precipitationMm = 1.6,
        rainMm = 1.6,
        snowCm = null,
        sleetMm = null,
        hailMm = null,
        rainProbabilityPercent = 65,
        snowProbabilityPercent = null,
        freezingLevelMeters = null,
        uvIndex = 6.0,
        uvRiskLabel = "High",
        solarRadiationWm2 = 520.0,
        soilMoistureM3 = 0.25,
        soilTempC = 24.0,
        surfaceTempC = 28.0,
        capeJoulesKg = 450.0
    )

    private fun sampleHourly(): List<HourlyForecast> = (0 until 24).map { h ->
        HourlyForecast(
            epochSeconds = 1776153600L + h * 3600L,
            isoTime = String.format(java.util.Locale.US, "2026-11-29T%02d:00", h),
            temperatureC = 23.0 + kotlin.math.sin(h / 3.8) * 6.0,
            feelsLikeC = 24.0 + kotlin.math.sin(h / 3.8) * 6.0,
            condition = if (h % 4 == 0) WeatherCondition.RAIN else WeatherCondition.PARTLY_CLOUDY,
            conditionLabel = if (h % 4 == 0) "Rain" else "Partly Cloudy",
            isDay = h in 6..17,
            precipitationMm = if (h % 4 == 0) 1.2 else 0.0,
            precipitationProbabilityPercent = ((h * 13) % 95),
            rainMm = if (h % 4 == 0) 1.2 else 0.0,
            snowCm = null,
            windSpeedKmh = 10.0 + (h % 6),
            windDirectionDeg = 150,
            windGustKmh = 16.0,
            humidityPercent = 65,
            pressureHpa = 1010.0,
            cloudCoverPercent = 50,
            dewPointC = 20.0,
            visibilityKm = 10.0,
            uvIndex = 3.0
        )
    }

    private fun sampleBundle(): WeatherBundle {
        val cur = sampleWeather()
        val hourly = sampleHourly()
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
            daily = emptyList(),
            insights = MeteorologyCalculator.buildInsights(cur, hourly, emptyList()),
            summaryLines = listOf("Warm & breezy"),
            dailyAdvisorLines = listOf("Carry umbrella"),
            providerHealthList = emptyList(),
            comparisons = emptyList()
        )
    }

    private fun emptyAlertsBundle() = AlertsAndDisastersBundle(
        alerts = emptyList(),
        disasters = emptyList(),
        floodOutlook = null,
        tsunamiStatus = TsunamiStatus(
            activeWarning = false,
            statusLabel = "No tsunami threat",
            region = "Bay of Bengal",
            issueTimeIso = "2026-11-29T00:00Z",
            expiryTimeIso = "",
            source = "PTWC",
            latitude = null,
            longitude = null
        ),
        bmdBulletin = BmdBulletin(
            isBangladeshLocation = true,
            hasOfficialLiveBulletin = true,
            stationOrRegion = "Dhaka",
            bulletinOrigin = DataOrigin.OFFICIAL_BMD,
            marineWarning = "No signal",
            inlandWarning = "Normal",
            alerts = emptyList(),
            statusNote = "Routine conditions",
            lastCheckedEpochMs = 1776153600000L
        ),
        isOfflineCache = false,
        fetchedEpochMs = 1776153600000L
    )

    @Test
    fun `interactive hourly temp and precip chart renders dual series toggles`() {
        val hourly = sampleHourly()
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    InteractiveTempPrecipChart(
                        hourly = hourly,
                        temperatureUnit = TemperatureUnit.CELSIUS,
                        timeFormat = TimeFormatPreference.HOUR_24
                    )
                }
            }
        }
        composeRule.onNodeWithTag("hourly_chart_tooltip").assertIsDisplayed()
        composeRule.onNodeWithTag("hourly_dual_chart_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("chart_legend_temp").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("chart_legend_temp").performClick()
        composeRule.onNodeWithTag("chart_legend_precip").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("chart_legend_precip").performClick()
    }

    @Test
    fun `home screen dashboard embeds interactive hourly dual chart`() {
        val bundle = sampleBundle()
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    HomeScreen(
                        weatherState = UiState.Success(bundle),
                        aqiState = UiState.Idle,
                        astronomy = null,
                        alertsState = UiState.Success(emptyAlertsBundle()),
                        savedLocations = listOf(sampleLocation()),
                        activeLocation = sampleLocation(),
                        prefs = UserPreferences(),
                        onRefresh = {},
                        onSelectLocation = {},
                        onRequestGps = {},
                        onOpenLocations = {},
                        onOpenDetail = {},
                        onOpenForecast = {},
                        onSelectHour = {},
                        onOpenAqi = {},
                        onOpenAstronomy = {},
                        onOpenAlerts = {},
                        onSelectAlert = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("home_hourly_dual_chart").assertExists()
    }

    @Test
    fun `astronomy screen provides refresh button and interactive sky layer controls`() {
        val loc = sampleLocation()
        val astro = AstronomyCalculator.calculate(loc.latitude, loc.longitude, loc.timezoneId, cloudCoverPercent = 15)
        var refreshCalls = 0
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
                        onRefresh = { refreshCalls++ },
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val initialCalls = refreshCalls
        composeRule.onNodeWithTag("astronomy_refresh_btn").assertIsDisplayed().performClick()
        assertEquals(initialCalls + 1, refreshCalls)
        composeRule.onNodeWithTag("sky_chip_labels").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("sky_chip_constellations").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("sky_chip_grid").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("sky_chip_night_vision").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("star_map_canvas").assertIsDisplayed()
    }

    @Test
    fun `map screen supports built in monochrome b and w map and built in weather layer`() {
        val bwUrl = resolveProviderTileUrl(
            provider = MapProvider.OPEN_STREET_MAP,
            layer = MapBaseLayer.MONOCHROME_BW,
            keys = PersonalApiKeys(),
            z = 6,
            x = 48,
            y = 27
        )
        assertTrue(bwUrl.contains("light_all"))

        var updatedBase: MapBaseLayer? = null
        var updatedWeather: MapWeatherLayer? = null
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides AppLocalization.forLanguage(AppLanguage.ENGLISH)) {
                    MapScreen(
                        activeLocation = sampleLocation(),
                        focusCoords = null,
                        weatherState = UiState.Success(sampleBundle()),
                        alertsState = UiState.Success(emptyAlertsBundle()),
                        radarTimeline = null,
                        pointWeatherPreview = null,
                        prefs = UserPreferences(
                            defaultMapBaseLayer = MapBaseLayer.STANDARD,
                            defaultMapWeatherLayer = MapWeatherLayer.RADAR_RAIN
                        ),
                        networkClient = NetworkClient(),
                        onLoadRadar = {},
                        onLoadDisasters = {},
                        onInspectPoint = { _, _ -> },
                        onSavePoint = { _, _ -> },
                        onOpenLocations = {},
                        onUpdateMapDefaults = { base, weather, _ ->
                            updatedBase = base
                            updatedWeather = weather
                        }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("map_base_monochrome_bw").assertIsDisplayed().performClick()
        assertEquals(MapBaseLayer.MONOCHROME_BW, updatedBase)
        composeRule.onNodeWithTag("map_layer_chip_builtin_weather").assertIsDisplayed().performClick()
        assertEquals(MapWeatherLayer.BUILTIN_WEATHER, updatedWeather)
    }

    @Test
    fun `emergency dataset expanded count digit search and saving built in helpline to profile`() {
        assertTrue(EmergencyNumbersDataset.allEntries.size >= 145)

        val bdHealth = EmergencyNumbersDataset.search(query = "16263")
        assertTrue(bdHealth.any { it.countryCode == "BD" && it.number == "16263" })

        val bdHighwayDigits = EmergencyNumbersDataset.search(query = "01320182598")
        assertTrue(bdHighwayDigits.any { it.countryCode == "BD" && it.service.contains("Highway Police", ignoreCase = true) })

        val ffwcSearch = EmergencyNumbersDataset.search(query = "FFWC")
        assertTrue(ffwcSearch.any { it.countryCode == "BD" && it.service.contains("Flood Forecasting", ignoreCase = true) })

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

        composeRule.onNodeWithTag("emergency_numbers_list").performScrollToNode(hasTestTag("emergency_save_row_0"))
        composeRule.onNodeWithTag("emergency_save_row_0").performClick()
        composeRule.waitForIdle()
        val saved = savedProfile
        assertNotNull(saved)
        assertTrue(saved!!.savedBuiltInIds.isNotEmpty())
        val expectedKey = EmergencyNumbersDataset.entryKey(EmergencyNumbersDataset.forCountry("BD").first())
        assertTrue(expectedKey in saved.savedBuiltInIds)

        composeRule.onNodeWithTag("emergency_numbers_list").performScrollToNode(hasTestTag("emergency_search_input"))
        composeRule.onNodeWithTag("emergency_search_input").performTextInput("16263")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emergency_numbers_list").performScrollToNode(hasTestTag("emergency_search_count"))
        composeRule.onNodeWithTag("emergency_search_count").assertIsDisplayed()
        composeRule.onNodeWithTag("emergency_numbers_list").performScrollToNode(androidx.compose.ui.test.hasText("🇧🇩 Shastho Batayon (DGHS)"))
        composeRule.onNodeWithText("🇧🇩 Shastho Batayon (DGHS)").assertIsDisplayed()
    }
}
