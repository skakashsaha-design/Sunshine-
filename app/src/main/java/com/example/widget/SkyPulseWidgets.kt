package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.domain.calc.BanglaCalendarCalculator
import com.example.domain.calc.GeoUtils
import com.example.domain.calc.HijriCalendarCalculator
import com.example.domain.model.AirQualityData
import com.example.domain.model.TemperatureUnit
import com.example.domain.model.WeatherAlert
import com.example.domain.model.WeatherBundle
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class CurrentWeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_current)
            views.setOnClickPendingIntent(R.id.widget_root, SkyPulseWidgetUpdater.launchIntent(context))
            mgr.updateAppWidget(id, views)
        }
    }
}

class CompactForecastWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_compact)
            views.setOnClickPendingIntent(R.id.widget_root, SkyPulseWidgetUpdater.launchIntent(context))
            mgr.updateAppWidget(id, views)
        }
    }
}

class HourlyForecastWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_hourly)
            views.setOnClickPendingIntent(R.id.widget_root, SkyPulseWidgetUpdater.launchIntent(context))
            mgr.updateAppWidget(id, views)
        }
    }
}

class AqiWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_aqi)
            views.setOnClickPendingIntent(R.id.widget_root, SkyPulseWidgetUpdater.launchIntent(context))
            mgr.updateAppWidget(id, views)
        }
    }
}

class AlertWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_alert)
            views.setOnClickPendingIntent(R.id.widget_root, SkyPulseWidgetUpdater.launchIntent(context))
            mgr.updateAppWidget(id, views)
        }
    }
}

class ClockWeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val localTime = SimpleDateFormat("HH:mm", Locale.US).format(Date(now))
        val utcFmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val utcTime = utcFmt.format(Date(now))
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val bangla = BanglaCalendarCalculator.toBanglaDate(y, m, d).formattedEn
        val hijri = HijriCalendarCalculator.toHijriDate(y, m, d).formattedEn
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_clock_weather)
            views.setTextViewText(R.id.widget_clock_time, localTime)
            views.setTextViewText(R.id.widget_clock_dates, "$bangla · $hijri")
            views.setTextViewText(R.id.widget_clock_world, "UTC $utcTime · Tap for SkyPulse")
            views.setOnClickPendingIntent(R.id.widget_root, SkyPulseWidgetUpdater.launchIntent(context))
            mgr.updateAppWidget(id, views)
        }
    }
}

object SkyPulseWidgetUpdater {

    fun launchIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun updateAllWidgets(
        context: Context,
        weather: WeatherBundle,
        aqi: AirQualityData?,
        alerts: List<WeatherAlert>,
        unit: TemperatureUnit
    ) {
        val mgr = AppWidgetManager.getInstance(context)
        val pi = launchIntent(context)
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US).format(Date(weather.lastUpdatedEpochMs))
        val curTemp = GeoUtils.formatTemperature(weather.current.temperatureC, unit)
        val feels = GeoUtils.formatTemperature(weather.current.feelsLikeC, unit)

        // 1. Current Weather Widget
        val curIds = mgr.getAppWidgetIds(ComponentName(context, CurrentWeatherWidgetProvider::class.java))
        curIds.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_current)
            v.setTextViewText(R.id.widget_city, weather.location.name)
            v.setTextViewText(R.id.widget_temp, curTemp)
            v.setTextViewText(R.id.widget_condition, weather.current.conditionLabel)
            v.setTextViewText(R.id.widget_meta, "Feels $feels · $timeFmt")
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(id, v)
        }

        // 2. Compact Forecast Widget
        val compactIds = mgr.getAppWidgetIds(ComponentName(context, CompactForecastWidgetProvider::class.java))
        val daysLine = weather.daily.take(3).joinToString("  |  ") { d ->
            "${d.isoDate.takeLast(5)}: ${GeoUtils.formatTemperature(d.tempMaxC, unit, false)}/${GeoUtils.formatTemperature(d.tempMinC, unit, false)}"
        }
        compactIds.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_compact)
            v.setTextViewText(R.id.widget_city, "${weather.location.name} · 3-Day")
            v.setTextViewText(R.id.widget_temp, "$curTemp · ${weather.current.conditionLabel}")
            v.setTextViewText(R.id.widget_days, daysLine.ifBlank { "No daily data" })
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(id, v)
        }

        // 3. Hourly Forecast Widget
        val hourlyIds = mgr.getAppWidgetIds(ComponentName(context, HourlyForecastWidgetProvider::class.java))
        val hourlyStrip = weather.hourly.take(4).joinToString("  ·  ") { h ->
            val hh = h.isoTime.substringAfter("T", "").take(5)
            val prob = h.precipitationProbabilityPercent?.let { " $it%" } ?: ""
            "$hh ${GeoUtils.formatTemperature(h.temperatureC, unit, false)}$prob"
        }
        hourlyIds.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_hourly)
            v.setTextViewText(R.id.widget_city, "${weather.location.name} Hourly")
            v.setTextViewText(R.id.widget_hourly_strip, hourlyStrip.ifBlank { "No hourly data" })
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(id, v)
        }

        // 4. AQI Widget
        val aqiIds = mgr.getAppWidgetIds(ComponentName(context, AqiWidgetProvider::class.java))
        aqiIds.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_aqi)
            v.setTextViewText(R.id.widget_aqi_title, "${weather.location.name} US AQI")
            v.setTextViewText(R.id.widget_aqi_score, aqi?.usAqi?.toString() ?: "--")
            v.setTextViewText(R.id.widget_aqi_detail, aqi?.category?.label ?: "Unavailable")
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(id, v)
        }

        // 5. Alert Widget
        val alertIds = mgr.getAppWidgetIds(ComponentName(context, AlertWidgetProvider::class.java))
        val topAlert = alerts.maxByOrNull { it.severity.rank }
        alertIds.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_alert)
            v.setTextViewText(
                R.id.widget_alert_header,
                if (topAlert != null) "${topAlert.severity.label} Alert (${weather.location.name})"
                else "Alerts · ${weather.location.name}"
            )
            v.setTextViewText(
                R.id.widget_alert_body,
                topAlert?.title ?: "No active weather or hazard warnings"
            )
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(id, v)
        }

        // 6. Clock, Bangla/Hijri Calendar & World Time Widget
        val clockIds = mgr.getAppWidgetIds(ComponentName(context, ClockWeatherWidgetProvider::class.java))
        if (clockIds.isNotEmpty()) {
            val nowMs = System.currentTimeMillis()
            val tz = runCatching { TimeZone.getTimeZone(weather.location.timezoneId) }.getOrDefault(TimeZone.getDefault())
            val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMs }
            val localClockFmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = tz }
            val utcFmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val localTimeStr = localClockFmt.format(Date(nowMs))
            val utcStr = utcFmt.format(Date(nowMs))
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val bangla = BanglaCalendarCalculator.toBanglaDate(y, m, d).formattedEn
            val hijri = HijriCalendarCalculator.toHijriDate(y, m, d).formattedEn
            clockIds.forEach { id ->
                val v = RemoteViews(context.packageName, R.layout.widget_clock_weather)
                v.setTextViewText(R.id.widget_clock_time, localTimeStr)
                v.setTextViewText(R.id.widget_clock_temp, curTemp)
                v.setTextViewText(R.id.widget_clock_dates, "$bangla · $hijri")
                v.setTextViewText(R.id.widget_clock_world, "${weather.location.name} · ${weather.current.conditionLabel} · UTC $utcStr")
                v.setOnClickPendingIntent(R.id.widget_root, pi)
                mgr.updateAppWidget(id, v)
            }
        }
    }

    fun requestPinWidget(context: Context, providerClass: Class<out AppWidgetProvider>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val mgr = AppWidgetManager.getInstance(context)
        if (!mgr.isRequestPinAppWidgetSupported) return false
        return runCatching {
            mgr.requestPinAppWidget(ComponentName(context, providerClass), null, null)
        }.getOrDefault(false)
    }
}
