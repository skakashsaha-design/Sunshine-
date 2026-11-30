package com.example.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.NotificationLogEntity
import com.example.data.local.SkyPulseDao
import com.example.domain.calc.GeoUtils
import com.example.domain.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class NotificationHelper(
    private val context: Context,
    private val dao: SkyPulseDao
) {
    companion object {
        const val CHANNEL_DAILY = "skypulse_daily"
        const val CHANNEL_ALERTS = "skypulse_alerts"
        const val CHANNEL_RAIN = "skypulse_rain"
        const val CHANNEL_AQI = "skypulse_aqi"
        const val CHANNEL_DISASTER = "skypulse_disaster"
        const val CHANNEL_WORLDWIDE = "skypulse_worldwide"
        const val CHANNEL_ASTRONOMY = "skypulse_astronomy"
        const val CHANNEL_GARDEN = "skypulse_garden"
        const val CHANNEL_ONGOING = "skypulse_ongoing"
        const val CHANNEL_ALARM = "skypulse_alarm"
        const val ID_ONGOING_WEATHER = 1005

        fun detectIncomingWeatherWarning(
            weather: WeatherBundle,
            unit: TemperatureUnit
        ): IncomingWeatherWarning? {
            val upcoming = weather.hourly.take(6)
            if (upcoming.isEmpty()) return null
            val city = weather.location.name
            val thunder = upcoming.firstOrNull {
                it.condition == WeatherCondition.THUNDERSTORM || (it.capeJoulesKg ?: 0.0) >= 1400.0
            }
            if (thunder != null) {
                val time = thunder.isoTime.substringAfter("T", "").take(5).ifBlank { "soon" }
                val capePart = thunder.capeJoulesKg?.let { " · CAPE ${it.roundToInt()} J/kg" } ?: ""
                return IncomingWeatherWarning(
                    dedupeKey = "wx_thunder_${weather.location.id}_${thunder.isoTime.take(13)}",
                    title = "Incoming Thunderstorm Warning: $city",
                    body = "Expected around $time · ${GeoUtils.formatTemperature(thunder.temperatureC, unit)}$capePart",
                    condition = WeatherCondition.THUNDERSTORM,
                    isCritical = true
                )
            }
            val snow = upcoming.firstOrNull {
                it.condition == WeatherCondition.SNOW || (it.snowCm ?: 0.0) >= 0.2
            }
            if (snow != null) {
                val time = snow.isoTime.substringAfter("T", "").take(5).ifBlank { "soon" }
                val snowStr = snow.snowCm?.let { " · ${String.format(Locale.US, "%.1f", it)} cm/h" } ?: ""
                return IncomingWeatherWarning(
                    dedupeKey = "wx_snow_${weather.location.id}_${snow.isoTime.take(13)}",
                    title = "Incoming Snow Warning: $city",
                    body = "Snow expected around $time · ${GeoUtils.formatTemperature(snow.temperatureC, unit)}$snowStr",
                    condition = WeatherCondition.SNOW,
                    isCritical = (snow.snowCm ?: 0.0) >= 2.0
                )
            }
            val sleet = upcoming.firstOrNull { it.condition == WeatherCondition.SLEET }
            if (sleet != null) {
                val time = sleet.isoTime.substringAfter("T", "").take(5).ifBlank { "soon" }
                return IncomingWeatherWarning(
                    dedupeKey = "wx_sleet_${weather.location.id}_${sleet.isoTime.take(13)}",
                    title = "Freezing Rain / Sleet Warning: $city",
                    body = "Icy precipitation expected around $time · ${GeoUtils.formatTemperature(sleet.temperatureC, unit)}",
                    condition = WeatherCondition.SLEET,
                    isCritical = true
                )
            }
            val heavyRain = upcoming.firstOrNull {
                it.condition == WeatherCondition.HEAVY_RAIN ||
                    (it.rainMm ?: 0.0) >= 7.0 ||
                    (it.precipitationMm ?: 0.0) >= 7.0
            }
            if (heavyRain != null) {
                val time = heavyRain.isoTime.substringAfter("T", "").take(5).ifBlank { "soon" }
                val mm = heavyRain.rainMm ?: heavyRain.precipitationMm ?: 7.0
                return IncomingWeatherWarning(
                    dedupeKey = "wx_heavyrain_${weather.location.id}_${heavyRain.isoTime.take(13)}",
                    title = "Incoming Heavy Rain Warning: $city",
                    body = "Up to ${String.format(Locale.US, "%.1f", mm)} mm/h around $time · ${GeoUtils.formatTemperature(heavyRain.temperatureC, unit)}",
                    condition = WeatherCondition.HEAVY_RAIN,
                    isCritical = true
                )
            }
            val rain = upcoming.firstOrNull {
                it.condition == WeatherCondition.RAIN ||
                    (it.precipitationProbabilityPercent ?: 0) >= 65
            }
            if (rain != null) {
                val time = rain.isoTime.substringAfter("T", "").take(5).ifBlank { "soon" }
                return IncomingWeatherWarning(
                    dedupeKey = "wx_rain_${weather.location.id}_${rain.isoTime.take(13)}",
                    title = "Incoming Rain Warning: $city",
                    body = "${rain.precipitationProbabilityPercent ?: 70}% chance around $time · ${GeoUtils.formatTemperature(rain.temperatureC, unit)}",
                    condition = WeatherCondition.RAIN,
                    isCritical = false
                )
            }
            val fog = upcoming.firstOrNull {
                it.condition == WeatherCondition.FOG || (it.visibilityKm ?: 10.0) < 0.8
            }
            if (fog != null) {
                val time = fog.isoTime.substringAfter("T", "").take(5).ifBlank { "soon" }
                return IncomingWeatherWarning(
                    dedupeKey = "wx_fog_${weather.location.id}_${fog.isoTime.take(13)}",
                    title = "Dense Fog Advisory: $city",
                    body = "Low visibility forecast around $time · ${GeoUtils.formatTemperature(fog.temperatureC, unit)}",
                    condition = WeatherCondition.FOG,
                    isCritical = false
                )
            }
            return null
        }
    }

    data class IncomingWeatherWarning(
        val dedupeKey: String,
        val title: String,
        val body: String,
        val condition: WeatherCondition,
        val isCritical: Boolean
    )

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(CHANNEL_DAILY, context.getString(R.string.channel_daily_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Scheduled daily morning weather briefing for your current location"
            },
            NotificationChannel(CHANNEL_ALERTS, context.getString(R.string.channel_alerts_name), NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_RAIN, context.getString(R.string.channel_rain_name), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_AQI, context.getString(R.string.channel_aqi_name), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_DISASTER, context.getString(R.string.channel_disaster_name), NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_WORLDWIDE, "Worldwide Hazards & BWOT Alerts", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_ASTRONOMY, "Special Astronomy & Sky Event Reminders", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_GARDEN, "Garden Watering & Planting Reminders", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_ONGOING, "Ongoing Live Weather Bar", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Persistent status bar weather and active alert readout"
                setShowBadge(false)
            },
            NotificationChannel(CHANNEL_ALARM, "Clock Alarms & Timers", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Scheduled clock alarms and countdown timer completion alerts"
                enableVibration(true)
            }
        )
        mgr.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    suspend fun dispatchAstronomyReminderNotification(
        eventId: String,
        title: String,
        body: String,
        bigText: String? = null,
        dedupeKey: String? = null
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        val now = System.currentTimeMillis()
        if (dedupeKey != null && wasRecentlySent(dedupeKey, now, 30L * 24L * 3600L * 1000L)) {
            return false
        }
        postNotification(
            id = ("astro_$eventId").hashCode(),
            channelId = CHANNEL_ASTRONOMY,
            title = title,
            body = body,
            bigText = bigText ?: body,
            iconSpec = NotificationIconResolver.forAstronomyEvent()
        )
        if (dedupeKey != null) {
            dao.markNotificationSent(NotificationLogEntity(dedupeKey, now))
        }
        return true
    }

    suspend fun dispatchGardenReminderNotification(
        title: String,
        body: String
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        postNotification(
            id = 2042,
            channelId = CHANNEL_GARDEN,
            title = title,
            body = body,
            bigText = body,
            iconSpec = NotificationIconResolver.forWeatherCondition(WeatherCondition.PARTLY_CLOUDY)
        )
        return true
    }

    suspend fun dispatchMorningBriefingNotification(
        weather: WeatherBundle,
        aqi: AirQualityData?,
        astronomy: AstronomySnapshot?,
        alerts: List<WeatherAlert>,
        disasters: List<DisasterEvent>,
        prefs: UserPreferences,
        isCurrentGpsLocation: Boolean,
        respectDailyDedupe: Boolean = true
    ): Boolean {
        if (!prefs.notificationSettings.enabled || !hasNotificationPermission()) return false
        if (respectDailyDedupe && !prefs.notificationSettings.dailySummaryEnabled) return false
        ensureChannels()

        val now = System.currentTimeMillis()
        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val dedupeKey = "morning_briefing_${weather.location.id}_$todayDate"
        if (respectDailyDedupe && wasRecentlySent(dedupeKey, now, 18 * 60 * 60 * 1000L)) {
            return false
        }

        val briefing = MorningBriefingBuilder.build(
            weather = weather,
            aqi = aqi,
            astronomy = astronomy,
            alerts = alerts,
            disasters = disasters,
            prefs = prefs,
            isCurrentGpsLocation = isCurrentGpsLocation
        )

        postNotification(
            id = 1002,
            channelId = CHANNEL_DAILY,
            title = briefing.title,
            body = briefing.compactSummary,
            bigText = briefing.fullBriefingText,
            iconSpec = briefing.iconSpec
        )
        if (respectDailyDedupe) {
            dao.markNotificationSent(NotificationLogEntity(dedupeKey, now))
        }
        return true
    }

    suspend fun dispatchQuickViewNotification(
        weather: WeatherBundle,
        aqi: AirQualityData?,
        unit: TemperatureUnit
    ) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val temp = GeoUtils.formatTemperature(weather.current.temperatureC, unit)
        val feels = GeoUtils.formatTemperature(weather.current.feelsLikeC, unit)
        val nextRain = weather.hourly.take(8).firstOrNull { (it.precipitationProbabilityPercent ?: 0) >= 45 }
        val rainPart = if (nextRain != null) {
            val hhmm = nextRain.isoTime.substringAfter("T", "").take(5)
            "Rain ${nextRain.precipitationProbabilityPercent}% around $hhmm"
        } else {
            "Dry next 8h"
        }
        val aqiPart = aqi?.usAqi?.let { "AQI $it" } ?: "AQI --"
        val title = "${weather.location.name}  $temp · ${weather.current.conditionLabel}"
        val body = "Feels like $feels · $rainPart · $aqiPart"

        postNotification(
            id = 1001,
            channelId = CHANNEL_DAILY,
            title = title,
            body = body,
            bigText = "$body\n${weather.todayAiAnalysis?.executiveSummary ?: weather.dailyAdvisorLines.firstOrNull().orEmpty()}",
            iconSpec = NotificationIconResolver.forWeatherCondition(weather.current.condition)
        )
    }

    suspend fun evaluateAndDispatchAlerts(
        settings: NotificationSettings,
        weather: WeatherBundle,
        aqi: AirQualityData?,
        alerts: List<WeatherAlert>,
        disasters: List<DisasterEvent>,
        unit: TemperatureUnit
    ) {
        if (!settings.enabled || !hasNotificationPermission()) return
        ensureChannels()
        val now = System.currentTimeMillis()
        val dedupeWindowMs = 6 * 60 * 60 * 1000L

        if (settings.severeWeatherEnabled) {
            alerts
                .filter { alert ->
                    val isBwotOrBd = alert.id.startsWith("bwot_") || alert.id.startsWith("bd_")
                    (alert.severity.rank >= settings.minSeverityRank) &&
                        (!isBwotOrBd || settings.bwotAlertsEnabled)
                }
                .take(3)
                .forEach { alert ->
                    if (!wasRecentlySent("alert_${alert.id}", now, dedupeWindowMs)) {
                        postNotification(
                            id = alert.id.hashCode(),
                            channelId = CHANNEL_ALERTS,
                            title = "${alert.severity.label}: ${alert.title}",
                            body = "${alert.sourceName} · ${alert.affectedArea}",
                            bigText = alert.description,
                            iconSpec = NotificationIconResolver.forAlertCategory(alert.category, alert.severity)
                        )
                        dao.markNotificationSent(NotificationLogEntity("alert_${alert.id}", now))
                    }
                }
        }

        if (settings.rainAlertsEnabled) {
            val warning = detectIncomingWeatherWarning(weather, unit)
            if (warning != null && !wasRecentlySent(warning.dedupeKey, now, dedupeWindowMs)) {
                val spec = NotificationIconResolver.forWeatherCondition(warning.condition)
                postNotification(
                    id = warning.dedupeKey.hashCode(),
                    channelId = if (warning.isCritical) CHANNEL_ALERTS else CHANNEL_RAIN,
                    title = warning.title,
                    body = warning.body,
                    bigText = null,
                    iconSpec = spec
                )
                dao.markNotificationSent(NotificationLogEntity(warning.dedupeKey, now))
            }
        }

        if (settings.aqiAlertsEnabled && (aqi?.usAqi ?: 0) >= 151) {
            val key = "aqi_${weather.location.id}"
            val usAqi = aqi?.usAqi ?: 151
            if (!wasRecentlySent(key, now, dedupeWindowMs)) {
                postNotification(
                    id = key.hashCode(),
                    channelId = CHANNEL_AQI,
                    title = "Unhealthy Air Quality in ${weather.location.name} (AQI $usAqi)",
                    body = aqi?.healthGuidance ?: "Wear a mask outdoors.",
                    bigText = null,
                    iconSpec = NotificationIconResolver.forAqi(usAqi)
                )
                dao.markNotificationSent(NotificationLogEntity(key, now))
            }
        }

        if (settings.disasterAlertsEnabled) {
            val nearby = disasters.firstOrNull {
                (it.distanceKm ?: Double.MAX_VALUE) <= settings.disasterRadiusKm &&
                    it.severity.rank >= settings.minSeverityRank
            }
            if (nearby != null) {
                val key = "disaster_${nearby.id}"
                if (!wasRecentlySent(key, now, dedupeWindowMs * 2)) {
                    postNotification(
                        id = key.hashCode(),
                        channelId = CHANNEL_DISASTER,
                        title = "${nearby.category.label}: ${nearby.title}",
                        body = "${nearby.distanceKm?.roundToInt()} km away · Source: ${nearby.source}",
                        bigText = "${nearby.affectedRegion} · ${nearby.status}",
                        iconSpec = NotificationIconResolver.forDisasterCategory(nearby.category, nearby.tsunamiFlag)
                    )
                    dao.markNotificationSent(NotificationLogEntity(key, now))
                }
            }
        }

        if (settings.worldwideAlertsEnabled) {
            val globalCritical = disasters
                .filter { ev ->
                    ev.severity.rank >= AlertSeverity.SEVERE.rank || ev.tsunamiFlag
                }
                .take(2)
            globalCritical.forEach { ev ->
                val key = "worldwide_${ev.id}"
                if (!wasRecentlySent(key, now, dedupeWindowMs * 2)) {
                    val distLabel = ev.distanceKm?.let { " · ${it.roundToInt()} km from you" } ?: ""
                    postNotification(
                        id = key.hashCode(),
                        channelId = CHANNEL_WORLDWIDE,
                        title = "Worldwide Alert: ${ev.title}",
                        body = "${ev.source} · ${ev.status}$distLabel",
                        bigText = "${ev.category.label} in ${ev.locationName} (${ev.eventTimeIso}). Source: ${ev.source}",
                        iconSpec = NotificationIconResolver.forDisasterCategory(ev.category, ev.tsunamiFlag)
                    )
                    dao.markNotificationSent(NotificationLogEntity(key, now))
                }
            }
        }
    }

    private suspend fun wasRecentlySent(key: String, now: Long, windowMs: Long): Boolean {
        val log = dao.getNotificationLog(key) ?: return false
        return (now - log.sentEpochMs) < windowMs
    }

    private fun postNotification(
        id: Int,
        channelId: String,
        title: String,
        body: String,
        bigText: String?,
        iconSpec: NotificationIconSpec
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val badgeBitmap = NotificationIconResolver.createLargeBadgeBitmap(context, iconSpec)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(iconSpec.smallIconRes)
            .setColor(iconSpec.accentColorArgb)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(
                if (channelId == CHANNEL_ALERTS || channelId == CHANNEL_DISASTER || channelId == CHANNEL_WORLDWIDE) {
                    NotificationCompat.PRIORITY_HIGH
                } else NotificationCompat.PRIORITY_DEFAULT
            )
        if (badgeBitmap != null) {
            builder.setLargeIcon(badgeBitmap)
        }
        if (!bigText.isNullOrBlank()) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        }
    }

    fun dispatchOngoingWeatherNotification(
        weather: WeatherBundle,
        aqi: AirQualityData?,
        alerts: List<WeatherAlert>,
        unit: TemperatureUnit
    ) {
        if (!hasNotificationPermission()) return
        ensureChannels()
        val cur = weather.current
        val temp = GeoUtils.formatTemperature(cur.temperatureC, unit)
        val feels = GeoUtils.formatTemperature(cur.feelsLikeC, unit)
        val aqiPart = aqi?.usAqi?.let { " · AQI $it" } ?: ""
        val alertPart = alerts.firstOrNull()?.let { " · Alert: ${it.title}" } ?: ""
        val title = "${weather.location.name} · $temp · ${cur.conditionLabel}"
        val body = "Feels $feels · RH ${cur.humidityPercent ?: "--"}% · Wind ${cur.windSpeedKmh?.roundToInt() ?: "--"} km/h$aqiPart$alertPart"

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            ID_ONGOING_WEATHER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val iconSpec = NotificationIconResolver.forWeatherCondition(cur.condition)
        val badgeBitmap = NotificationIconResolver.createLargeBadgeBitmap(context, iconSpec)
        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(iconSpec.smallIconRes)
            .setColor(iconSpec.accentColorArgb)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        if (badgeBitmap != null) {
            builder.setLargeIcon(badgeBitmap)
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(ID_ONGOING_WEATHER, builder.build())
        }
    }

    fun cancelOngoingWeatherNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(ID_ONGOING_WEATHER)
        }
    }

    suspend fun dispatchCalendarReminderNotification(
        eventId: String,
        title: String,
        body: String
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        postNotification(
            id = ("cal_$eventId").hashCode(),
            channelId = CHANNEL_ASTRONOMY,
            title = title,
            body = body,
            bigText = body,
            iconSpec = NotificationIconResolver.forAstronomyEvent()
        )
        return true
    }

    fun dispatchAlarmOrTimerNotification(
        id: Int,
        title: String,
        body: String,
        playSound: Boolean = true
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val iconSpec = NotificationIconResolver.forAstronomyEvent()
        val builder = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(iconSpec.smallIconRes)
            .setColor(iconSpec.accentColorArgb)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setSilent(!playSound)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        runCatching {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        }
        return true
    }
}
