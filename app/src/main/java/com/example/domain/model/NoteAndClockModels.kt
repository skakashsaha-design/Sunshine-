package com.example.domain.model

enum class NoteCategory(
    val labelEn: String,
    val labelBn: String,
    val emoji: String
) {
    GENERAL("General", "সাধারণ", "📝"),
    WEATHER("Weather Log", "আবহাওয়া নোট", "🌦️"),
    GARDEN("Garden & Plants", "বাগান ও গাছ", "🪴"),
    EMERGENCY("Emergency Prep", "জরুরি প্রস্তুতি", "🆘"),
    TRAVEL("Travel & Plans", "ভ্রমণ ও পরিকল্পনা", "🧭")
}

data class WeatherNote(
    val id: String,
    val title: String,
    val content: String,
    val category: NoteCategory = NoteCategory.GENERAL,
    val isPinned: Boolean = false,
    val weatherSnapshot: String? = null,
    val locationName: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

data class WorldClockCity(
    val timezoneId: String,
    val label: String,
    val regionLabel: String
)

data class AlarmItem(
    val id: String,
    val hour: Int,
    val minute: Int,
    val label: String,
    val enabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

data class CacheStats(
    val payloadCount: Int,
    val totalBytes: Long
)
