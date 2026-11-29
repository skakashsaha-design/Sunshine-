package com.example.domain.model

data class ProviderPingResult(
    val providerName: String,
    val endpoint: String,
    val reachable: Boolean,
    val statusCode: Int?,
    val latencyMs: Long,
    val note: String
)

data class NewsFeedSource(
    val id: String,
    val title: String,
    val url: String,
    val category: String,
    val isCustom: Boolean = false
)

data class WeatherNewsArticle(
    val id: String,
    val title: String,
    val source: String,
    val publishedAt: String,
    val summary: String,
    val category: String,
    val link: String = "",
    val timestampEpochMs: Long = 0L
)

data class AstronomyReminderState(
    val eventId: String,
    val eventTitle: String,
    val eventEpochMs: Long,
    val enabled: Boolean
)
