package com.example.domain.model

import com.example.ui.theme.ThemeAppearance

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val englishName: String,
    val ttsTag: String,
    val isRtl: Boolean = false
) {
    ENGLISH("en", "English", "English", "en-US", false),
    BENGALI("bn", "বাংলা", "Bengali", "bn-BD", false),
    HINDI("hi", "हिन्दी", "Hindi", "hi-IN", false),
    ARABIC("ar", "العربية", "Arabic", "ar-SA", true),
    URDU("ur", "اردو", "Urdu", "ur-PK", true),
    SPANISH("es", "Español", "Spanish", "es-ES", false),
    FRENCH("fr", "Français", "French", "fr-FR", false),
    GERMAN("de", "Deutsch", "German", "de-DE", false),
    PORTUGUESE("pt", "Português", "Portuguese", "pt-BR", false),
    RUSSIAN("ru", "Русский", "Russian", "ru-RU", false),
    JAPANESE("ja", "日本語", "Japanese", "ja-JP", false),
    KOREAN("ko", "한국어", "Korean", "ko-KR", false),
    CHINESE("zh", "中文", "Chinese", "zh-CN", false),
    INDONESIAN("id", "Bahasa Indonesia", "Indonesian", "id-ID", false)
}

enum class FontStylePreset(val label: String, val description: String) {
    MODERN_GEOMETRIC("Modern Plus", "Plus Jakarta + Inter"),
    EDITORIAL_TECH("Space Tech", "Space Grotesk + Inter"),
    SLEEK_ROUNDED("Outfit Clean", "Outfit + Plus Jakarta"),
    TELEMETRY_MONO("Telemetry Mono", "JetBrains Mono Focus")
}

enum class IconPackPreset(val label: String, val description: String) {
    MATERIAL_M3("Material M3", "Modern filled & outlined standard"),
    CLASSIC_OUTLINE("Classic Outline", "Sharp meteorological line art"),
    NEON_GLOW("Neon Vibrant", "High-contrast colorful glow"),
    MINIMAL_MONO("Monochrome", "Clean sleek minimal")
}

enum class AiProviderType(val label: String, val defaultEndpoint: String, val defaultModel: String) {
    CHATGPT("ChatGPT (OpenAI)", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini"),
    GEMINI("Google Gemini", "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent", "gemini-2.5-flash"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1/chat/completions", "openai/gpt-4o-mini"),
    GROQ("Groq", "https://api.groq.com/openai/v1/chat/completions", "llama-3.3-70b-versatile"),
    CLAUDE("Claude (Anthropic)", "https://api.anthropic.com/v1/messages", "claude-3-5-sonnet-20241022"),
    DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1/chat/completions", "deepseek-chat"),
    CUSTOM("Custom Endpoint", "", "")
}

enum class BackgroundStyle(val label: String) {
    DYNAMIC_SKY("Dynamic Weather Sky"),
    AURORA_GLOW("Aurora Horizon"),
    DEEP_SPACE("Deep Obsidian"),
    RADAR_GRID("Atmospheric Radar"),
    SOLID_CLEAN("Solid Clean")
}

enum class AnimationLevel(val label: String) {
    FULL("Full"),
    REDUCED("Reduced"),
    MINIMAL("Minimal"),
    OFF("Off")
}

enum class PerformanceMode(val label: String, val subtitle: String) {
    AUTO("Automatic", "Auto-detects device RAM tier (enables 1 GB mode on low-RAM devices)"),
    LOW_RAM_1GB("1 GB Low-RAM", "Minimal animations, lightweight tiles & memory footprint"),
    BALANCED("Balanced", "Moderate transitions & standard map caching"),
    HIGH_PERFORMANCE("High Performance", "Full dynamic sky animations, full charts & high-res layers")
}

enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F"),
    KELVIN("K"),
    REAUMUR("°Ré")
}

enum class WindUnit(val symbol: String) {
    KMH("km/h"),
    MS("m/s"),
    MPH("mph"),
    KTS("kts"),
    BEAUFORT("Bft")
}

enum class PressureUnit(val symbol: String) {
    HPA("hPa"),
    MBAR("mbar"),
    INHG("inHg"),
    MMHG("mmHg"),
    KPA("kPa"),
    PSI("psi"),
    BAR("bar"),
    ATM("atm")
}

enum class PrecipitationUnit(val symbol: String) {
    MM("mm"),
    CM("cm"),
    INCH("in")
}

enum class VisibilityUnit(val symbol: String) {
    KM("km"),
    MI("mi"),
    METERS("m"),
    NMI("nmi")
}

enum class TimeFormatPreference(val label: String) {
    HOUR_24("24-hour"),
    HOUR_12("12-hour AM/PM")
}

enum class AqiScalePreference(val label: String) {
    US_EPA("US EPA"),
    EU_EAQI("EU EAQI")
}

enum class CoordinateFormat(val label: String) {
    DECIMAL("Decimal (°)"),
    DMS("DMS (° ' \")")
}

enum class AmbientSoundType(val label: String) {
    NONE("Off"),
    RAIN("Rain"),
    THUNDER("Thunder"),
    WIND("Wind"),
    WINTER("Winter Breeze"),
    CALM("Calm Ambience"),
    CUSTOM_STREAM("Custom Audio URL")
}

enum class LiveWallpaperPreset(val label: String) {
    DYNAMIC_SKY("Dynamic Weather Sky"),
    STORM_LIGHTNING("Storm & Lightning"),
    STARFIELD_AURORA("Night Stars & Aurora"),
    MINIMAL_GRADIENT("Clean Sky Gradient")
}

enum class MapProvider(
    val displayName: String,
    val attribution: String,
    val supportsApiKey: Boolean
) {
    OPEN_STREET_MAP("OpenStreetMap", "© OpenStreetMap contributors", false),
    GOOGLE_MAPS("Google Maps", "Map data © Google", true),
    YANDEX_MAPS("Yandex Maps", "© Yandex Maps", true),
    MAPBOX("Mapbox", "© Mapbox © OpenStreetMap", true),
    HERE("HERE Maps", "© HERE Technologies", true),
    ESRI_CARTO("Esri & Carto", "© Esri · © CARTO", false),
    CUSTOM_XYZ("Custom XYZ", "Custom Tile Source", true)
}

enum class GeocodingProvider(
    val displayName: String,
    val supportsApiKey: Boolean
) {
    OPEN_METEO("Open-Meteo (Free)", false),
    NOMINATIM_OSM("OSM Nominatim (Free)", false),
    GOOGLE("Google Geocoding", true),
    MAPBOX("Mapbox Geocoding", true),
    HERE("HERE Geocoding", true),
    YANDEX("Yandex Geocoder", true)
}

enum class CalendarEventCategory(val labelEn: String, val labelBn: String) {
    BANGLADESH_NATIONAL("Bangladesh National & Cultural", "বাংলাদেশ জাতীয় ও সাংস্কৃতিক"),
    ISLAMIC("Islamic & Ramadan/Eid", "ইসলামিক (রমজান ও ঈদ)"),
    HINDU_BENGALI("Hindu & Seasonal Festivals", "হিন্দু ও ঋতু উৎসব"),
    BUDDHIST("Buddhist Festivals", "বৌদ্ধ উৎসব"),
    CHRISTIAN("Christian Festivals", "খ্রিস্টান উৎসব"),
    INTERNATIONAL("International & World Days", "আন্তর্জাতিক ও বিশ্ব দিবস")
}

data class NotificationSettings(
    val enabled: Boolean = true,
    val dailySummaryEnabled: Boolean = true,
    val dailyHour: Int = 7,
    val dailyMinute: Int = 30,
    val rainAlertsEnabled: Boolean = true,
    val severeWeatherEnabled: Boolean = true,
    val bwotAlertsEnabled: Boolean = true,
    val aqiAlertsEnabled: Boolean = true,
    val disasterAlertsEnabled: Boolean = true,
    val worldwideAlertsEnabled: Boolean = true,
    val astronomyRemindersEnabled: Boolean = true,
    val minSeverityRank: Int = 1,
    val disasterRadiusKm: Int = 500,
    val ongoingWeatherNotification: Boolean = false
)

data class CustomMapLayerAddon(
    val id: String,
    val name: String,
    val tileUrl: String,
    val apiKey: String = "",
    val opacity: Float = 0.78f,
    val enabled: Boolean = true
)

data class CustomCalendarEvent(
    val id: String,
    val title: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val note: String = "",
    val emoji: String = "📅"
)

object EmergencyContactCategories {
    val ALL: List<String> = listOf(
        "Doctor",
        "Hospital",
        "Ambulance",
        "Police",
        "Fire Fighter",
        "Bomb Squad",
        "Poison Control",
        "Family / ICE",
        "Other"
    )
}

data class PersonalApiKeys(
    // Weather
    val weatherApiKey: String = "",
    val accuWeatherKey: String = "",
    val tomorrowIoKey: String = "",
    val weatherbitKey: String = "",
    val googleWeatherKey: String = "",
    val customWeatherEndpoint: String = "",
    // Maps, Satellite, Terrain, Radar & Geocoding
    val mapProvider: MapProvider = MapProvider.OPEN_STREET_MAP,
    val mapApiKey: String = "",
    val googleMapsPersonalNote: String = "",
    val customMapBaseTileUrl: String = "",
    val customSatelliteTileUrl: String = "",
    val satelliteApiKey: String = "",
    val customTerrainTileUrl: String = "",
    val customMapOverlayTileUrl: String = "",
    val customRainViewerHost: String = "",
    val radarApiKey: String = "",
    val geocodingProvider: GeocodingProvider = GeocodingProvider.OPEN_METEO,
    val geocodingApiKey: String = "",
    // Disaster & Alerts
    val nasaFirmsKey: String = "",
    val customDisasterFeedUrl: String = "",
    val bmdCustomFeedUrl: String = "",
    val customAlertFeedUrl: String = "",
    val alertProviderName: String = "",
    val alertApiKey: String = "",
    // Astronomy
    val astronomyApiKey: String = "",
    val astronomyCustomEndpoint: String = "",
    // Plant / Garden Database
    val plantDbProviderUrl: String = "",
    val plantDbApiKey: String = "",
    // AI & Chat
    val personalAiEnabled: Boolean = false,
    val aiProvider: AiProviderType = AiProviderType.CHATGPT,
    val personalAiEndpoint: String = "",
    val personalAiModel: String = "",
    val personalAiKey: String = "",
    // News & Audio
    val newsApiKey: String = "",
    val customNewsFeedUrl: String = "",
    val customAudioStreamUrl: String = ""
)

data class PersonalEmergencyContact(
    val id: String,
    val name: String,
    val relationOrType: String,
    val number: String,
    val category: String = "Other"
)

data class EmergencyProfile(
    val fullName: String = "",
    val bloodGroup: String = "",
    val medicalNotes: String = "",
    val nearestShelter: String = "",
    val customContacts: List<PersonalEmergencyContact> = emptyList(),
    val savedBuiltInIds: List<String> = emptyList()
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val bilingualSafetyMode: Boolean = false,
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val themeAppearance: ThemeAppearance = ThemeAppearance.DYNAMIC_WEATHER,
    val fontStyle: FontStylePreset = FontStylePreset.MODERN_GEOMETRIC,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.DYNAMIC_SKY,
    val animationLevel: AnimationLevel = AnimationLevel.FULL,
    val performanceMode: PerformanceMode = PerformanceMode.AUTO,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH,
    val pressureUnit: PressureUnit = PressureUnit.HPA,
    val precipitationUnit: PrecipitationUnit = PrecipitationUnit.MM,
    val visibilityUnit: VisibilityUnit = VisibilityUnit.KM,
    val timeFormat: TimeFormatPreference = TimeFormatPreference.HOUR_24,
    val aqiScale: AqiScalePreference = AqiScalePreference.US_EPA,
    val coordinateFormat: CoordinateFormat = CoordinateFormat.DECIMAL,
    val autoProvider: Boolean = true,
    val combineWeatherApis: Boolean = false,
    val selectedProvider: ProviderId = ProviderId.OPEN_METEO,
    val notificationSettings: NotificationSettings = NotificationSettings(),
    val ambientSound: AmbientSoundType = AmbientSoundType.NONE,
    val ambientVolume: Float = 0.45f,
    val ambientAutoStopMinutes: Int = 30,
    val liveWallpaperStaticFallback: Boolean = false,
    val liveWallpaperPreset: LiveWallpaperPreset = LiveWallpaperPreset.DYNAMIC_SKY,
    val liveWallpaperShowParticles: Boolean = true,
    val liveWallpaperFps: Int = 30,
    val defaultMapBaseLayer: MapBaseLayer = MapBaseLayer.DARK,
    val defaultMapWeatherLayer: MapWeatherLayer = MapWeatherLayer.RADAR_RAIN,
    val mapOverlayOpacity: Float = 0.78f,
    val iconPack: IconPackPreset = IconPackPreset.MATERIAL_M3,
    val personalKeys: PersonalApiKeys = PersonalApiKeys(),
    val checkedGoBagIds: Set<String> = emptySet(),
    val emergencyProfile: EmergencyProfile = EmergencyProfile(),
    val enabledCalendarCategories: Set<CalendarEventCategory> = CalendarEventCategory.entries.toSet(),
    val gardenWateringReminderEnabled: Boolean = false,
    val gardenPlantingReminderEnabled: Boolean = false,
    val customMapLayers: List<CustomMapLayerAddon> = emptyList(),
    val customCalendarEvents: List<CustomCalendarEvent> = emptyList(),
    val calendarEventReminderIds: Set<String> = emptySet(),
    val batterySaverEnabled: Boolean = false,
    val autoBatterySaverOnLowBattery: Boolean = true,
    val worldClockTimezones: List<String> = listOf(
        "Asia/Dhaka",
        "Europe/London",
        "America/New_York",
        "Asia/Tokyo",
        "Asia/Riyadh",
        "Australia/Sydney"
    )
)
