package com.example.domain.calc

import com.example.domain.model.*
import kotlin.math.*

object MeteorologyCalculator {

    fun calculateDewPointC(tempC: Double, humidityPercent: Int): Double {
        val rh = humidityPercent.coerceIn(1, 100).toDouble()
        val a = 17.625
        val b = 243.04
        val alpha = ln(rh / 100.0) + (a * tempC) / (b + tempC)
        return (b * alpha) / (a - alpha)
    }

    /**
     * Stull (2011) empirical wet-bulb temperature equation (accurate for RH 5-99%, T -20..50C).
     */
    fun calculateWetBulbC(tempC: Double, humidityPercent: Int): Double {
        val rh = humidityPercent.coerceIn(1, 100).toDouble()
        return tempC * atan(0.151977 * sqrt(rh + 8.313659)) +
            atan(tempC + rh) -
            atan(rh - 1.676331) +
            0.00391838 * rh.pow(1.5) * atan(0.023101 * rh) -
            4.686035
    }

    /**
     * Rothfusz Heat Index (valid when T >= 27C and RH >= 40%).
     */
    fun calculateHeatIndexC(tempC: Double, humidityPercent: Int): Double? {
        if (tempC < 26.7 || humidityPercent < 40) return null
        val tF = tempC * 9.0 / 5.0 + 32.0
        val r = humidityPercent.toDouble()
        val hiF = -42.379 + 2.04901523 * tF + 10.14333127 * r -
            0.22475541 * tF * r - 0.00683783 * tF * tF -
            0.05481717 * r * r + 0.00122874 * tF * tF * r +
            0.00085282 * tF * r * r - 0.00000199 * tF * tF * r * r
        return (hiF - 32.0) * 5.0 / 9.0
    }

    /**
     * NWS Wind Chill (valid when T <= 10C and wind > 4.8 km/h).
     */
    fun calculateWindChillC(tempC: Double, windKmh: Double): Double? {
        if (tempC > 10.0 || windKmh <= 4.8) return null
        val vPow = windKmh.pow(0.16)
        return 13.12 + 0.6215 * tempC - 11.37 * vPow + 0.3965 * tempC * vPow
    }

    fun determinePressureTrend(hourly: List<HourlyForecast>): PressureTrend? {
        val pressures = hourly.mapNotNull { it.pressureHpa }
        if (pressures.size < 4) return null
        val delta = pressures[3] - pressures[0]
        return when {
            delta >= 2.5 -> PressureTrend.RISING_RAPIDLY
            delta >= 0.8 -> PressureTrend.RISING
            delta <= -2.5 -> PressureTrend.FALLING_RAPIDLY
            delta <= -0.8 -> PressureTrend.FALLING
            else -> PressureTrend.STEADY
        }
    }

    fun uvRiskLabel(uv: Double?): String? {
        if (uv == null) return null
        return when {
            uv < 3.0 -> "Low"
            uv < 6.0 -> "Moderate"
            uv < 8.0 -> "High"
            uv < 11.0 -> "Very High"
            else -> "Extreme"
        }
    }

    fun buildInsights(
        current: CurrentWeather,
        hourly: List<HourlyForecast>,
        comparisons: List<ProviderComparisonEntry>
    ): WeatherInsights {
        val temp = current.temperatureC
        val feels = current.feelsLikeC
        val rh = current.humidityPercent
        val wind = current.windSpeedKmh
        val dew = current.dewPointC ?: rh?.let { calculateDewPointC(temp, it) }

        val feelsExplanation = when {
            feels - temp >= 2.5 -> "High humidity and low airflow make it feel ${(feels - temp).roundToInt()}°C warmer than air temperature."
            temp - feels >= 2.5 -> "Breeze and wind chill make it feel ${(temp - feels).roundToInt()}°C cooler than air temperature."
            else -> "Feels-like temperature closely matches the actual air temperature."
        }

        val dewComfort = when {
            dew == null -> "Dew point unavailable"
            dew < 10.0 -> "Dry & crisp (${dew.roundToInt()}°C)"
            dew < 16.0 -> "Comfortable (${dew.roundToInt()}°C)"
            dew < 20.0 -> "Slightly muggy (${dew.roundToInt()}°C)"
            dew < 24.0 -> "Humid & sticky (${dew.roundToInt()}°C)"
            else -> "Oppressive moisture (${dew.roundToInt()}°C)"
        }

        val humComfort = when {
            rh == null -> "Humidity unavailable"
            rh < 30 -> "Dry air ($rh%)"
            rh <= 60 -> "Balanced ($rh%)"
            rh <= 80 -> "Humid ($rh%)"
            else -> "Very saturated ($rh%)"
        }

        val trend = current.pressureTrend ?: determinePressureTrend(hourly)
        val pressureAnalysis = when (trend) {
            PressureTrend.RISING_RAPIDLY -> "Rising rapidly — clearing skies or post-frontal ridge."
            PressureTrend.RISING -> "Rising steadily — stabilizing atmospheric conditions."
            PressureTrend.STEADY -> "Steady pressure — minimal short-term synoptic change."
            PressureTrend.FALLING -> "Falling pressure — approaching trough or rain system."
            PressureTrend.FALLING_RAPIDLY -> "Falling rapidly — deepening low-pressure or storm risk."
            null -> "Pressure trend unavailable."
        }

        val next12 = hourly.take(12)
        val maxRainProb = next12.mapNotNull { it.precipitationProbabilityPercent }.maxOrNull()
        val totalRainMm = next12.mapNotNull { it.precipitationMm }.sum()
        val rainTrend = when {
            maxRainProb == null && totalRainMm <= 0.1 -> "Dry outlook in the next 12 hours."
            (maxRainProb ?: 0) >= 70 || totalRainMm >= 10.0 -> "High rain risk (${maxRainProb ?: "--"}% peak, ~${String.format(java.util.Locale.US, "%.1f", totalRainMm)} mm expected)."
            (maxRainProb ?: 0) >= 35 || totalRainMm >= 1.0 -> "Scattered rain possible (${maxRainProb ?: "--"}% peak probability)."
            else -> "Low precipitation likelihood over the next 12 hours."
        }

        val hasStormHour = next12.any { it.condition == WeatherCondition.THUNDERSTORM }
        val maxGust = next12.mapNotNull { it.windGustKmh ?: it.windSpeedKmh }.maxOrNull() ?: wind ?: 0.0
        val stormTrend = when {
            hasStormHour || (current.capeJoulesKg ?: 0.0) > 1200.0 -> "Convective thunderstorm potential detected in upcoming hours."
            maxGust >= 50.0 -> "Strong wind gusts up to ${maxGust.roundToInt()} km/h expected."
            else -> "No convective storm signatures detected."
        }

        val visRisk = when {
            current.visibilityKm == null -> "Visibility not reported"
            current.visibilityKm < 1.0 -> "Dense fog / poor visibility (${String.format(java.util.Locale.US, "%.1f", current.visibilityKm)} km)"
            current.visibilityKm < 5.0 -> "Reduced visibility (${String.format(java.util.Locale.US, "%.1f", current.visibilityKm)} km)"
            else -> "Clear visibility (${String.format(java.util.Locale.US, "%.1f", current.visibilityKm)} km)"
        }

        val uvLabel = current.uvRiskLabel ?: uvRiskLabel(current.uvIndex) ?: "Not reported"

        var comfort = 88
        if (temp > 33 || temp < 8) comfort -= 22 else if (temp > 29 || temp < 14) comfort -= 10
        if ((rh ?: 50) > 82) comfort -= 14
        if ((wind ?: 0.0) > 35.0) comfort -= 15
        if ((maxRainProb ?: 0) > 60) comfort -= 18
        if (current.condition == WeatherCondition.THUNDERSTORM || current.condition == WeatherCondition.HEAVY_RAIN) comfort -= 25
        comfort = comfort.coerceIn(10, 100)
        val comfortLabel = when {
            comfort >= 80 -> "Ideal outdoors"
            comfort >= 60 -> "Fair conditions"
            comfort >= 40 -> "Use caution"
            else -> "Poor outdoor conditions"
        }

        val validTemps = comparisons.mapNotNull { it.temperatureC }
        val confidence = if (validTemps.size >= 2) {
            val spread = (validTemps.max() - validTemps.min()).coerceAtLeast(0.0)
            (100 - (spread * 10).roundToInt()).coerceIn(45, 99)
        } else null

        val cycloneRisk = when {
            maxGust >= 89.0 || (wind ?: 0.0) >= 89.0 -> "Cyclone/Storm-force winds (${maxGust.roundToInt()} km/h) — seek shelter."
            maxGust >= 62.0 || (wind ?: 0.0) >= 62.0 -> "Gale-force / Tropical storm wind threshold (${maxGust.roundToInt()} km/h)."
            else -> null
        }

        val rain24h = hourly.take(24).mapNotNull { it.precipitationMm }.sum()
        val landslideRisk = if (rain24h >= 75.0) {
            "Elevated landslide & slope saturation risk (${rain24h.roundToInt()} mm / 24h model estimate)."
        } else null

        return WeatherInsights(
            feelsLikeExplanation = feelsExplanation,
            dewPointComfort = dewComfort,
            humidityComfort = humComfort,
            pressureAnalysis = pressureAnalysis,
            rainTrend = rainTrend,
            stormTrend = stormTrend,
            visibilityRisk = visRisk,
            uvExposureLevel = uvLabel,
            outdoorComfortScore = comfort,
            outdoorComfortLabel = comfortLabel,
            weatherConfidencePercent = confidence,
            cycloneWindRisk = cycloneRisk,
            landslideRisk = landslideRisk
        )
    }

    fun generateHumanSummary(
        current: CurrentWeather,
        hourly: List<HourlyForecast>,
        aqi: AirQualityData?,
        unit: TemperatureUnit
    ): List<String> {
        val lines = mutableListOf<String>()
        val tempStr = GeoUtils.formatTemperature(current.temperatureC, unit)
        val feelsStr = GeoUtils.formatTemperature(current.feelsLikeC, unit)
        lines += "Currently ${current.conditionLabel.lowercase()} at $tempStr (feels like $feelsStr)."

        val nextRain = hourly.take(12).firstOrNull {
            (it.precipitationProbabilityPercent ?: 0) >= 50 || (it.precipitationMm ?: 0.0) >= 0.5
        }
        if (nextRain != null) {
            val timePart = nextRain.isoTime.substringAfter("T", "").take(5)
            val prob = nextRain.precipitationProbabilityPercent
            lines += if (prob != null) {
                "Rain probability rises to $prob% around $timePart."
            } else {
                "Precipitation expected around $timePart."
            }
        } else if (hourly.isNotEmpty()) {
            lines += "Dry conditions expected over the next 12 hours."
        }

        val peakWind = hourly.take(12).mapNotNull { it.windGustKmh ?: it.windSpeedKmh }.maxOrNull()
        if (peakWind != null && peakWind >= 35.0) {
            lines += "Gusty winds up to ${peakWind.roundToInt()} km/h expected."
        }

        if (aqi?.usAqi != null && aqi.usAqi >= 101) {
            lines += "Air quality is ${aqi.category.label.lowercase()} (US AQI ${aqi.usAqi})."
        }

        return lines
    }

    fun generateDailyAdvisor(
        current: CurrentWeather,
        hourly: List<HourlyForecast>,
        aqi: AirQualityData?,
        alerts: List<WeatherAlert>,
        disasters: List<DisasterEvent>
    ): List<String> {
        val advice = mutableListOf<String>()

        if (alerts.isNotEmpty()) {
            val top = alerts.maxByOrNull { it.severity.rank }!!
            advice += "Alert Priority: ${top.title} (${top.sourceName}). Follow local authority guidance."
        }

        val maxRainProb = hourly.take(12).mapNotNull { it.precipitationProbabilityPercent }.maxOrNull() ?: 0
        if (maxRainProb >= 50 || current.condition == WeatherCondition.RAIN || current.condition == WeatherCondition.HEAVY_RAIN) {
            advice += "Carry waterproof protection — rain probability peaks at $maxRainProb% today."
        }

        if ((current.uvIndex ?: 0.0) >= 6.0) {
            advice += "High UV (${current.uvIndex?.roundToInt()}): wear SPF 30+ sunscreen and sunglasses between 10 AM and 3 PM."
        }

        if ((current.heatIndexC ?: current.temperatureC) >= 35.0) {
            advice += "Heat stress caution: stay hydrated and avoid strenuous midday outdoor exertion."
        }

        val aqiVal = aqi?.usAqi
        if (aqiVal != null) {
            when {
                aqiVal >= 151 -> advice += "Air Quality Alert (AQI $aqiVal): wear a fitted N95 mask outdoors and keep windows closed."
                aqiVal >= 101 -> advice += "Sensitive groups should limit prolonged outdoor exercise (AQI $aqiVal)."
                aqiVal <= 50 -> advice += "Clean air today (AQI $aqiVal) — great window for outdoor activity."
            }
        }

        val nearbyDisaster = disasters.firstOrNull { (it.distanceKm ?: Double.MAX_VALUE) <= 300.0 }
        if (nearbyDisaster != null) {
            advice += "Regional Hazard Watch: ${nearbyDisaster.title} (~${nearbyDisaster.distanceKm?.roundToInt()} km away)."
        }

        if (advice.isEmpty()) {
            advice += "Favorable conditions today. No immediate severe weather or hazard advisories."
        }
        return advice
    }

    fun buildTodayAiAnalysis(
        current: CurrentWeather,
        hourly: List<HourlyForecast>,
        daily: List<DailyForecast>,
        aqi: AirQualityData?,
        unit: TemperatureUnit,
        aiEnhancedSummary: String? = null
    ): TodayAiAnalysis {
        val insights = buildInsights(current, hourly, emptyList())
        val todayHours = hourly.take(24)

        val thermalScore = when {
            current.feelsLikeC in 18.0..27.0 -> 94
            current.feelsLikeC in 14.0..31.0 -> 78
            current.feelsLikeC in 8.0..35.0 -> 58
            else -> 32
        }
        val maxRainProb = todayHours.mapNotNull { it.precipitationProbabilityPercent }.maxOrNull() ?: 0
        val rainScore = (100 - maxRainProb).coerceIn(10, 98)
        val peakGust = todayHours.mapNotNull { it.windGustKmh ?: it.windSpeedKmh }.maxOrNull() ?: current.windSpeedKmh ?: 8.0
        val windScore = (100 - (peakGust * 1.4).roundToInt()).coerceIn(15, 98)
        val aqiVal = aqi?.usAqi ?: 50
        val airScore = (100 - (aqiVal / 3)).coerceIn(10, 98)

        val overallScore = ((thermalScore * 0.30) + (rainScore * 0.30) + (airScore * 0.25) + (windScore * 0.15)).roundToInt().coerceIn(10, 99)

        val phases = listOf(
            summarizePhase("Morning", "06:00–11:59", todayHours, 6..11, unit),
            summarizePhase("Afternoon", "12:00–16:59", todayHours, 12..16, unit),
            summarizePhase("Evening", "17:00–20:59", todayHours, 17..20, unit),
            summarizePhase("Night", "21:00–05:59", todayHours, listOf(21, 22, 23, 0, 1, 2, 3, 4, 5).toSet(), unit)
        )

        val triggers = mutableListOf<String>()
        val rainStart = todayHours.firstOrNull { (it.precipitationProbabilityPercent ?: 0) >= 50 || (it.precipitationMm ?: 0.0) >= 0.4 }
        if (rainStart != null) {
            triggers += "Rain window starts around ${rainStart.isoTime.substringAfter("T", "").take(5)} (${rainStart.precipitationProbabilityPercent ?: "--"}%)"
        } else {
            triggers += "Dry pattern over the next 24h"
        }
        val warmestHour = todayHours.maxByOrNull { it.temperatureC }
        if (warmestHour != null) {
            triggers += "Peak warmth ${GeoUtils.formatTemperature(warmestHour.temperatureC, unit)} around ${warmestHour.isoTime.substringAfter("T", "").take(5)}"
        }
        val gustiestHour = todayHours.maxByOrNull { it.windGustKmh ?: it.windSpeedKmh ?: 0.0 }
        if (gustiestHour != null) {
            val g = gustiestHour.windGustKmh ?: gustiestHour.windSpeedKmh ?: 0.0
            if (g >= 25.0) {
                triggers += "Strongest gusts (${g.roundToInt()} km/h) at ${gustiestHour.isoTime.substringAfter("T", "").take(5)}"
            }
        }
        aqi?.bestOutdoorWindow?.let {
            triggers += "Cleanest air window: ${it.timeRange} (AQI ${it.avgAqi})"
        }

        val wardrobeTips = mutableListOf<String>()
        if (maxRainProb >= 45 || current.condition == WeatherCondition.RAIN || current.condition == WeatherCondition.DRIZZLE) {
            wardrobeTips += "What to Wear: Waterproof outer shell, sturdy footwear & umbrella."
            wardrobeTips += "Foods to Avoid: Avoid raw street food and exposed items during rain/damp conditions."
        } else {
            wardrobeTips += "What to Wear: Breathable cotton/linen layers & sunglasses."
        }
        if (current.feelsLikeC >= 30.0) {
            wardrobeTips += "Water & Hydration: Drink 3.0L–3.5L (12–14 glasses) of water + electrolytes today due to high heat."
            wardrobeTips += "Foods to Eat / Avoid: Eat cooling hydrating foods (watermelon, citrus, cucumbers). Avoid heavy greasy/fried meals and excess caffeine."
        } else if (current.temperatureC <= 16.0) {
            wardrobeTips += "Water & Hydration: Drink 2.0L–2.5L of water; herbal warm teas recommended."
            wardrobeTips += "Foods to Eat: Warm nourishing soups, whole grains, and seasonal vegetables."
        } else {
            wardrobeTips += "Water & Hydration: Maintain steady hydration (2.5L / 10 glasses)."
            wardrobeTips += "Foods to Eat / Avoid: Balanced diet with fresh produce; avoid overly processed snacks."
        }
        if ((current.uvIndex ?: 0.0) >= 5.5 || (daily.firstOrNull()?.uvIndexMax ?: 0.0) >= 6.0) {
            wardrobeTips += "Sun Protection: Apply SPF 30+ sunscreen and wear a wide-brimmed hat."
        }
        if (aqiVal >= 120) {
            wardrobeTips += "Air Quality Advisory: Wear an N95 mask outdoors due to elevated particulate load (AQI $aqiVal)."
        }

        val capeNote = current.capeJoulesKg?.let { "CAPE ${it.roundToInt()} J/kg" } ?: "CAPE N/A"
        val wetBulbNote = current.wetBulbTempC?.let { "Wet-bulb ${GeoUtils.formatTemperature(it, unit)}" } ?: ""
        val atmosphericSignals = "${insights.pressureAnalysis} · $capeNote${if (wetBulbNote.isNotBlank()) " · $wetBulbNote" else ""}"

        val headline = when {
            overallScore >= 80 -> "Crisp & Favorable Day Ahead"
            overallScore >= 60 -> "Manageable Weather — Watch Peak Windows"
            overallScore >= 40 -> "Mixed Weather Friction Expected"
            else -> "Challenging Weather & Air Conditions"
        }

        val execSummary = aiEnhancedSummary ?: buildString {
            append("Currently ${current.conditionLabel.lowercase()} at ${GeoUtils.formatTemperature(current.temperatureC, unit)} ")
            append("(feels like ${GeoUtils.formatTemperature(current.feelsLikeC, unit)}, ${insights.dewPointComfort.lowercase()}). ")
            if (maxRainProb >= 50) {
                append("Rain peaks near $maxRainProb%; ")
            } else {
                append("Low rain chance ($maxRainProb%); ")
            }
            if (aqi?.usAqi != null) {
                append("air quality is ${aqi.category.label.lowercase()} (US AQI ${aqi.usAqi}).")
            } else {
                append("winds peak around ${peakGust.roundToInt()} km/h.")
            }
        }

        return TodayAiAnalysis(
            headline = headline,
            executiveSummary = execSummary,
            comfortScore = overallScore,
            comfortBreakdown = listOf(
                ComfortBreakdownItem("Thermal", thermalScore),
                ComfortBreakdownItem("Dryness", rainScore),
                ComfortBreakdownItem("Air Quality", airScore),
                ComfortBreakdownItem("Wind Calm", windScore)
            ),
            phases = phases,
            keyTriggers = triggers,
            wardrobeAndHealthTips = wardrobeTips,
            atmosphericSignals = atmosphericSignals,
            isAiEnhanced = aiEnhancedSummary != null
        )
    }

    private fun summarizePhase(
        name: String,
        windowLabel: String,
        hours: List<HourlyForecast>,
        hourRange: Iterable<Int>,
        unit: TemperatureUnit
    ): DayPhaseForecast {
        val allowed = hourRange.toSet()
        val matching = hours.filter { h ->
            val hr = h.isoTime.substringAfter("T", "").take(2).toIntOrNull()
            hr != null && hr in allowed
        }
        if (matching.isEmpty()) {
            return DayPhaseForecast(name, windowLabel, "--", "No data", 0, "Telemetry pending")
        }
        val minT = matching.minOf { it.temperatureC }
        val maxT = matching.maxOf { it.temperatureC }
        val rainPeak = matching.mapNotNull { it.precipitationProbabilityPercent }.maxOrNull() ?: 0
        val rep = matching[matching.size / 2]
        val tempRange = if (minT.roundToInt() == maxT.roundToInt()) {
            GeoUtils.formatTemperature(maxT, unit, false)
        } else {
            "${GeoUtils.formatTemperature(minT, unit, false)}–${GeoUtils.formatTemperature(maxT, unit, false)}"
        }
        return DayPhaseForecast(
            phaseName = name,
            timeWindow = windowLabel,
            tempRangeLabel = tempRange,
            conditionLabel = rep.conditionLabel,
            rainRiskPercent = rainPeak,
            summary = "${rep.conditionLabel} · Rain $rainPeak%"
        )
    }

    fun buildLifestyleSafetyReport(
        bundle: WeatherBundle,
        aqi: AirQualityData?,
        alerts: List<WeatherAlert>,
        unit: TemperatureUnit
    ): LifestyleSafetyReport {
        val cur = bundle.current
        val next12 = bundle.hourly.take(12)
        val rainPeak = next12.mapNotNull { it.precipitationProbabilityPercent }.maxOrNull() ?: cur.rainProbabilityPercent ?: 0
        val maxGust = next12.mapNotNull { it.windGustKmh ?: it.windSpeedKmh }.maxOrNull() ?: cur.windGustKmh ?: cur.windSpeedKmh ?: 0.0
        val minVis = minOf(cur.visibilityKm ?: 10.0, next12.mapNotNull { it.visibilityKm }.minOrNull() ?: 10.0)
        val hasIceSnow = cur.condition in setOf(WeatherCondition.SNOW, WeatherCondition.SLEET) ||
            next12.any { it.condition in setOf(WeatherCondition.SNOW, WeatherCondition.SLEET) || it.temperatureC <= 0.5 }
        val wetBulb = cur.wetBulbTempC ?: cur.humidityPercent?.let { calculateWetBulbC(cur.temperatureC, it) } ?: cur.temperatureC
        val trend = cur.pressureTrend ?: determinePressureTrend(bundle.hourly)

        // 1. Road & Commute Hazard Safety (higher score = safer)
        var roadSafety = 95
        val roadReasons = mutableListOf<String>()
        if (hasIceSnow) {
            roadSafety -= 35; roadReasons += "Ice/snow traction hazard"
        }
        if (minVis < 1.2) {
            roadSafety -= 32; roadReasons += "Low visibility (${String.format(java.util.Locale.US, "%.1f", minVis)} km)"
        }
        if (rainPeak >= 65 || (cur.precipitationMm ?: 0.0) >= 3.0) {
            roadSafety -= 22; roadReasons += "Wet road / hydroplaning ($rainPeak%)"
        }
        if (maxGust >= 55.0) {
            roadSafety -= 20; roadReasons += "Crosswind gusts (${maxGust.roundToInt()} km/h)"
        }
        roadSafety = roadSafety.coerceIn(10, 100)
        val roadLabel = when {
            roadSafety >= 80 -> "Clear Commute"
            roadSafety >= 55 -> "Drive With Caution"
            else -> "High Travel Hazard"
        }

        // 2. Barometric Migraine & Joint Sensitivity
        val migraineRiskHigh = trend == PressureTrend.FALLING_RAPIDLY || trend == PressureTrend.RISING_RAPIDLY
        val migraineScore = when (trend) {
            PressureTrend.FALLING_RAPIDLY -> 28
            PressureTrend.RISING_RAPIDLY -> 38
            PressureTrend.FALLING -> 58
            PressureTrend.RISING -> 70
            PressureTrend.STEADY, null -> 90
        }
        val migraineLabel = when (trend) {
            PressureTrend.FALLING_RAPIDLY -> "High Trigger (Rapid Drop)"
            PressureTrend.RISING_RAPIDLY -> "Elevated Trigger (Rapid Rise)"
            PressureTrend.FALLING -> "Moderate Sensitivity"
            PressureTrend.RISING -> "Low Sensitivity"
            PressureTrend.STEADY, null -> "Minimal Trigger (Steady)"
        }

        // 3. Occupational Heatstroke & Cold Hypothermia Safety
        val thermalSafety = when {
            wetBulb >= 30.0 || cur.feelsLikeC >= 41.0 -> 20
            wetBulb >= 27.0 || cur.feelsLikeC >= 35.0 -> 45
            cur.temperatureC <= -5.0 -> 35
            cur.temperatureC <= 6.0 -> 65
            else -> 90
        }
        val thermalLabel = when {
            wetBulb >= 30.0 || cur.feelsLikeC >= 41.0 -> "Extreme Heat Stress"
            wetBulb >= 27.0 || cur.feelsLikeC >= 35.0 -> "Heat Caution"
            cur.temperatureC <= -5.0 -> "Severe Frost Risk"
            cur.temperatureC <= 6.0 -> "Cold Chill Advisory"
            else -> "Safe Thermal Zone"
        }

        // 4. Mosquito, Mold & Allergen Respiratory Environment
        val rh = cur.humidityPercent ?: 60
        val windKmh = cur.windSpeedKmh ?: 10.0
        val mosquitoHigh = cur.temperatureC in 22.0..34.0 && rh >= 68 && windKmh < 18.0
        val aqiVal = aqi?.usAqi ?: 50
        val bioScore = (100 - (if (mosquitoHigh) 30 else 0) - (if (aqiVal > 100) (aqiVal - 100) / 3 else 0) - (if (rh > 82) 15 else 0)).coerceIn(15, 96)
        val bioLabel = when {
            aqiVal >= 151 -> "Poor Air / Mask Needed"
            mosquitoHigh -> "High Mosquito & Dampness"
            rh < 35 && windKmh > 20 -> "Dust & Pollen Dispersion"
            else -> "Balanced Bio-Comfort"
        }

        // 5. Outdoor Drying & Laundry Index
        val vpd = cur.vaporPressureDeficitKpa ?: 0.8
        val dryingScore = when {
            rainPeak >= 60 || cur.condition in setOf(WeatherCondition.RAIN, WeatherCondition.HEAVY_RAIN, WeatherCondition.DRIZZLE) -> 18
            vpd >= 1.2 && rainPeak < 25 -> 95
            rh <= 65 && rainPeak < 30 -> 82
            else -> 52
        }
        val dryingLabel = when {
            dryingScore >= 80 -> "Fast Dry Outdoors"
            dryingScore >= 50 -> "Slow / Partial Dry"
            else -> "Dry Indoors (Rain Risk)"
        }

        // 6. Night Stargazing & Sky Clarity
        val cloud = cur.cloudCoverPercent ?: 40
        val starScore = (100 - cloud - (if (aqiVal > 120) 20 else 0) - (if ((cur.visibilityKm ?: 10.0) < 5.0) 25 else 0)).coerceIn(10, 98)
        val starLabel = when {
            starScore >= 78 -> "Crisp Viewing Sky"
            starScore >= 48 -> "Partly Obscured"
            else -> "Cloudy / Hazy Sky"
        }

        val hydrationLiters = when {
            cur.feelsLikeC >= 36.0 -> 3.8
            cur.feelsLikeC >= 30.0 -> 3.2
            cur.temperatureC >= 22.0 -> 2.6
            else -> 2.1
        }

        val overall = when {
            alerts.any { it.severity.rank >= AlertSeverity.SEVERE.rank } || roadSafety < 50 || thermalSafety < 40 ->
                "High Caution Advised"
            roadSafety >= 80 && thermalSafety >= 75 -> "Favorable Daily Conditions"
            else -> "Moderate Weather Friction"
        }

        val hasSevereAlert = alerts.any { it.severity.rank >= AlertSeverity.SEVERE.rank }
        val hasAdvisoryAlert = alerts.isNotEmpty()
        val goOutsideVerdict = when {
            hasSevereAlert || cur.condition == WeatherCondition.THUNDERSTORM || wetBulb >= 30.5 || aqiVal >= 200 || (cur.windGustKmh ?: 0.0) >= 60.0 ->
                SafetyDecisionLevel.AVOID to when {
                    hasSevereAlert -> "Active severe alert (${alerts.first().title}) — stay indoors."
                    cur.condition == WeatherCondition.THUNDERSTORM -> "Thunderstorm & lightning risk right now."
                    aqiVal >= 200 -> "Very unhealthy air quality (AQI $aqiVal)."
                    else -> "Extreme heat stress or dangerous wind gusts."
                }
            hasAdvisoryAlert || rainPeak >= 60 || aqiVal >= 135 || cur.feelsLikeC >= 36.0 || minVis < 2.0 ->
                SafetyDecisionLevel.CAUTION to when {
                    rainPeak >= 60 -> "High rain chance ($rainPeak%) — carry umbrella & footwear."
                    aqiVal >= 135 -> "Elevated air pollution (AQI $aqiVal) — consider a mask."
                    cur.feelsLikeC >= 36.0 -> "Feels hot (${GeoUtils.formatTemperature(cur.feelsLikeC, unit)}) — stay hydrated."
                    else -> "Moderate weather caution — check local conditions."
                }
            else -> SafetyDecisionLevel.GO to "Comfortable outdoor visibility and calm local telemetry."
        }

        val driveVerdict = when {
            roadSafety < 50 || minVis < 0.8 || (cur.windGustKmh ?: 0.0) >= 65.0 || cur.condition in setOf(WeatherCondition.HEAVY_RAIN, WeatherCondition.SLEET) ->
                SafetyDecisionLevel.AVOID to "Hazard on roads: ${roadReasons.firstOrNull() ?: "low visibility (${String.format(java.util.Locale.US, "%.1f", minVis)} km) / slick surface"}."
            roadSafety < 75 || rainPeak >= 50 || minVis < 3.0 ->
                SafetyDecisionLevel.CAUTION to "Slow down & keep extra braking gap (${roadReasons.firstOrNull() ?: "wet/windy road"})."
            else -> SafetyDecisionLevel.GO to "Clear visibility (${String.format(java.util.Locale.US, "%.1f", minVis)} km) and safe road grip."
        }

        val playVerdict = when {
            hasSevereAlert || cur.condition in setOf(WeatherCondition.THUNDERSTORM, WeatherCondition.HEAVY_RAIN, WeatherCondition.SLEET) || (cur.uvIndex ?: 0.0) >= 10.0 || cur.feelsLikeC >= 39.0 || aqiVal >= 165 ->
                SafetyDecisionLevel.AVOID to "Unsafe for open-field play (${if (cur.condition == WeatherCondition.THUNDERSTORM) "lightning danger" else if (aqiVal >= 165) "unhealthy AQI $aqiVal" else "heavy rain / extreme UV-heat"})."
            rainPeak >= 45 || (cur.uvIndex ?: 0.0) >= 7.0 || cur.feelsLikeC >= 34.0 || (cur.windGustKmh ?: 0.0) >= 35.0 || aqiVal >= 110 ->
                SafetyDecisionLevel.CAUTION to "Take water & shade breaks; watch UV (${cur.uvIndex?.roundToInt() ?: "--"}) or passing showers ($rainPeak%)."
            else -> SafetyDecisionLevel.GO to "Great weather for sports, park play, and outdoor exercise."
        }

        val activityVerdicts = listOf(
            ActivityVerdict(
                id = "go_outside",
                title = "Should I Go Outside?",
                verdict = goOutsideVerdict.first,
                verdictLabel = goOutsideVerdict.first.labelEn,
                reason = goOutsideVerdict.second
            ),
            ActivityVerdict(
                id = "drive",
                title = "Should I Drive?",
                verdict = driveVerdict.first,
                verdictLabel = driveVerdict.first.labelEn,
                reason = driveVerdict.second
            ),
            ActivityVerdict(
                id = "play_outdoors",
                title = "Should I Play Outdoors?",
                verdict = playVerdict.first,
                verdictLabel = playVerdict.first.labelEn,
                reason = playVerdict.second
            )
        )

        return LifestyleSafetyReport(
            locationName = bundle.location.name,
            overallReadinessLabel = overall,
            hydrationLitersRecommended = hydrationLiters,
            items = listOf(
                LifestyleSafetyIndex(
                    id = "road",
                    title = "Commute & Road Safety",
                    ratingLabel = roadLabel,
                    score = roadSafety,
                    isRiskHigh = roadSafety < 60,
                    detail = if (roadReasons.isEmpty()) "Good road visibility (${String.format(java.util.Locale.US, "%.1f", minVis)} km) and dry traction." else roadReasons.joinToString(" · "),
                    actionTip = if (roadSafety < 60) "Increase following distance, avoid flooded underpasses, and check tires/wipers." else "Normal commute conditions."
                ),
                LifestyleSafetyIndex(
                    id = "migraine",
                    title = "Barometric Migraine & Joint Trigger",
                    ratingLabel = migraineLabel,
                    score = migraineScore,
                    isRiskHigh = migraineRiskHigh,
                    detail = "Pressure ${cur.pressureHpa?.roundToInt() ?: "--"} hPa · ${buildInsights(cur, bundle.hourly, emptyList()).pressureAnalysis}",
                    actionTip = if (migraineRiskHigh) "Stay hydrated, avoid sudden bright glare, and keep prescribed relief nearby." else "Pressure is stable — low barometric trigger."
                ),
                LifestyleSafetyIndex(
                    id = "thermal",
                    title = "Outdoor Work & Wet-Bulb Safety",
                    ratingLabel = thermalLabel,
                    score = thermalSafety,
                    isRiskHigh = thermalSafety < 55,
                    detail = "Wet-bulb ${GeoUtils.formatTemperature(wetBulb, unit)} · Feels ${GeoUtils.formatTemperature(cur.feelsLikeC, unit)} · UV ${cur.uvIndex?.roundToInt() ?: "--"}",
                    actionTip = if (thermalSafety < 55) "Limit continuous outdoor labor; take shade/water breaks every 20–30 min." else "Safe for normal outdoor exercise with steady hydration."
                ),
                LifestyleSafetyIndex(
                    id = "bio",
                    title = "Mosquito, Mold & Air Sensitivity",
                    ratingLabel = bioLabel,
                    score = bioScore,
                    isRiskHigh = bioScore < 55,
                    detail = "Humidity $rh% · Wind ${windKmh.roundToInt()} km/h · US AQI ${aqi?.usAqi ?: "--"}",
                    actionTip = if (mosquitoHigh) "Empty standing water after rain and wear repellent at dusk/dawn." else if (aqiVal >= 151) "Wear N95 mask outdoors." else "Keep indoor ventilation active."
                ),
                LifestyleSafetyIndex(
                    id = "drying",
                    title = "Outdoor Drying & Laundry",
                    ratingLabel = dryingLabel,
                    score = dryingScore,
                    isRiskHigh = dryingScore < 40,
                    detail = "VPD ${String.format(java.util.Locale.US, "%.2f", vpd)} kPa · Rain prob $rainPeak% · RH $rh%",
                    actionTip = if (dryingScore >= 75) "Strong evaporation window — ideal for line-drying." else "Use indoor ventilation or dehumidified drying."
                ),
                LifestyleSafetyIndex(
                    id = "stargazing",
                    title = "Night Sky & Stargazing Clarity",
                    ratingLabel = starLabel,
                    score = starScore,
                    isRiskHigh = false,
                    detail = "Cloud cover $cloud% · Visibility ${String.format(java.util.Locale.US, "%.1f", cur.visibilityKm ?: 10.0)} km",
                    actionTip = if (starScore >= 75) "Clear sky window after astronomical twilight — visit Astronomy tab for planets/moon." else "Clouds or haze may obscure faint deep-sky targets."
                )
            ),
            activityVerdicts = activityVerdicts
        )
    }
}
