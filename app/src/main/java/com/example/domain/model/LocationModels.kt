package com.example.domain.model

data class SavedLocation(
    val id: String,
    val name: String,
    val region: String,
    val country: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String = "UTC",
    val isDefault: Boolean = false,
    val isCurrentGps: Boolean = false,
    val sortOrder: Int = 0
)

data class SearchLocationResult(
    val name: String,
    val region: String,
    val country: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String
)

enum class MapBaseLayer(val label: String) {
    STANDARD("Standard"),
    MONOCHROME_BW("B&W Map"),
    SATELLITE("Satellite"),
    DARK("Dark"),
    TERRAIN("Terrain"),
    TOPOGRAPHIC("Topographic"),
    HYBRID("Hybrid"),
    CUSTOM_TILE("Custom XYZ")
}

enum class MapWeatherLayer(val label: String, val unit: String) {
    NONE("None", ""),
    BUILTIN_WEATHER("Built-in Weather", "Live"),
    RADAR_RAIN("Rain Radar", "dBZ"),
    RADAR_SNOW("Snow Radar", "cm/h"),
    SATELLITE_IR("Satellite IR Clouds", "IR"),
    TEMPERATURE("Temperature", "°C"),
    FEELS_LIKE("Feels Like", "°C"),
    RAIN("Rain", "mm"),
    PRECIPITATION("Precipitation", "mm"),
    SNOW("Snow", "cm"),
    WIND("Wind Speed", "km/h"),
    WIND_GUST("Wind Gust", "km/h"),
    WIND_DIRECTION("Wind Vectors", "°"),
    CLOUD_COVER("Cloud Cover", "%"),
    LOW_CLOUDS("Low Clouds", "%"),
    MID_CLOUDS("Mid Clouds", "%"),
    HIGH_CLOUDS("High Clouds", "%"),
    VISIBILITY("Visibility", "km"),
    FOG("Fog", "%"),
    PRESSURE("Pressure", "hPa"),
    HUMIDITY("Humidity", "%"),
    DEW_POINT("Dew Point", "°C"),
    UV("UV Index", "UV"),
    LIGHTNING("Lightning Risk", "idx"),
    STORM_CELLS("Storm / Cyclone", "idx"),
    CAPE("CAPE / Convective", "J/kg"),
    AIR_QUALITY("Air Quality (AQI)", "AQI"),
    DAY_NIGHT("Day / Night Terminator", "UTC"),
    CUSTOM_OVERLAY("Custom Tile Overlay", "XYZ")
}

data class RadarFrame(
    val timestampEpochSec: Long,
    val path: String,
    val isNowcast: Boolean,
    val isSatellite: Boolean = false,
    val tileUrlTemplate: String
)

data class RadarTimeline(
    val host: String,
    val frames: List<RadarFrame>,
    val satelliteFrames: List<RadarFrame> = emptyList(),
    val generatedEpochSec: Long
)
