package com.example.domain.model

enum class MoonPhaseType(val label: String) {
    NEW_MOON("New Moon"),
    WAXING_CRESCENT("Waxing Crescent"),
    FIRST_QUARTER("First Quarter"),
    WAXING_GIBBOUS("Waxing Gibbous"),
    FULL_MOON("Full Moon"),
    WANING_GIBBOUS("Waning Gibbous"),
    LAST_QUARTER("Last Quarter"),
    WANING_CRESCENT("Waning Crescent")
}

data class SunData(
    val sunriseTime: String,
    val sunsetTime: String,
    val solarNoonTime: String,
    val civilDawnTime: String,
    val civilDuskTime: String,
    val goldenHourMorning: String,
    val goldenHourEvening: String,
    val blueHourMorning: String,
    val blueHourEvening: String,
    val dayLengthFormatted: String,
    val dayLengthMinutes: Int,
    val remainingDaylightFormatted: String,
    val sunProgressFraction: Float,
    val sunAltitudeDeg: Double,
    val sunAzimuthDeg: Double,
    val isDaylight: Boolean,
    val isTwilight: Boolean
)

data class MoonPhaseDateEntry(
    val phaseName: String,
    val dateFormatted: String,
    val daysAway: Int,
    val epochMs: Long
)

data class MoonData(
    val phaseType: MoonPhaseType,
    val phaseFraction: Double,
    val illuminationPercent: Double,
    val moonAgeDays: Double,
    val moonriseTime: String,
    val moonsetTime: String,
    val moonAltitudeDeg: Double,
    val moonAzimuthDeg: Double,
    val moonDistanceKm: Int,
    val nextFullMoonDate: String,
    val nextNewMoonDate: String,
    val nextFirstQuarterDate: String = "",
    val nextLastQuarterDate: String = "",
    val upcomingPhases: List<MoonPhaseDateEntry> = emptyList()
)

data class StarConstellationInfo(
    val name: String,
    val bestVisibility: String,
    val direction: String,
    val magnitudeNote: String = "",
    val hemisphereNote: String = "Global",
    val description: String
)

data class AstronomyEventInfo(
    val id: String = "",
    val title: String,
    val dateStr: String,
    val epochMs: Long = 0L,
    val category: String = "Sky Event",
    val description: String
)

data class SkyStarPoint(
    val id: String,
    val name: String,
    val constellation: String,
    val rightAscensionHours: Double,
    val declinationDeg: Double,
    val magnitude: Double,
    val spectralColorArgb: Long,
    val altitudeDeg: Double,
    val azimuthDeg: Double,
    val normX: Float,
    val normY: Float,
    val isVisible: Boolean
)

data class SkyConstellationLine(
    val constellation: String,
    val fromStarId: String,
    val toStarId: String
)

data class VisiblePlanetInfo(
    val name: String,
    val nameBn: String,
    val symbol: String,
    val colorArgb: Long,
    val altitudeDeg: Double,
    val azimuthDeg: Double,
    val normX: Float,
    val normY: Float,
    val magnitudeLabel: String,
    val directionLabel: String,
    val isVisible: Boolean
)

data class MeteorShowerInfo(
    val id: String,
    val name: String,
    val nameBn: String,
    val peakDateStr: String,
    val activeWindow: String,
    val zhrPerHour: Int,
    val radiantConstellation: String,
    val altitudeDeg: Double,
    val azimuthDeg: Double,
    val normX: Float,
    val normY: Float,
    val isRadiantUp: Boolean,
    val isActiveNow: Boolean
)

data class SolarSystemPlanet(
    val id: String,
    val name: String,
    val nameBn: String,
    val symbol: String,
    val colorArgb: Long,
    val semiMajorAxisAu: Double,
    val orbitalAngleDeg: Double,
    val distanceFromEarthAu: Double,
    val orbitalPeriodDays: Double,
    val relativeSize: Float,
    val hasRings: Boolean = false,
    val moonsCount: Int = 0,
    val isInnerPlanet: Boolean = true,
    val summaryEn: String,
    val summaryBn: String
)

data class SkyMapData(
    val epochMs: Long,
    val localSiderealTimeStr: String,
    val stars: List<SkyStarPoint>,
    val constellationLines: List<SkyConstellationLine>,
    val planets: List<VisiblePlanetInfo>,
    val moonNormX: Float,
    val moonNormY: Float,
    val sunNormX: Float,
    val sunNormY: Float,
    val meteorShowers: List<MeteorShowerInfo>,
    val solarSystemPlanets: List<SolarSystemPlanet> = emptyList()
)

data class AstronomySnapshot(
    val sun: SunData,
    val moon: MoonData,
    val stargazingScore: Int = 80,
    val stargazingLabel: String = "Good Viewing",
    val constellations: List<StarConstellationInfo>,
    val events: List<AstronomyEventInfo>,
    val calculatedAtEpochMs: Long,
    val origin: DataOrigin = DataOrigin.CALCULATED,
    val skyMap: SkyMapData? = null
)
