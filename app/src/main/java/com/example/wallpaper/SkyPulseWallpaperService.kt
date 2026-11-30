package com.example.wallpaper

import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.example.SkyPulseApp
import com.example.domain.model.LiveWallpaperPreset
import com.example.domain.model.WeatherCondition
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.firstOrNull
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Native Android Live Weather Wallpaper Service.
 * Renders dynamic day/night sky gradients, aurora curtains, stars, drifting particles,
 * and lightning flashes driven by cached weather telemetry and user wallpaper preferences.
 */
class SkyPulseWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = SkyEngine()

    inner class SkyEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var width = 0
        private var height = 0
        private var tick = 0f
        private var condition = WeatherCondition.PARTLY_CLOUDY
        private var isDay = true
        private var preset = LiveWallpaperPreset.DYNAMIC_SKY
        private var staticFallback = false
        private var showParticles = true
        private var frameDelayMs = 33L
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val particles = List(45) {
            floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.4f + Random.nextFloat() * 0.8f)
        }

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible && !staticFallback) {
                    handler.postDelayed(this, frameDelayMs)
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                refreshCachedWeatherState()
                handler.post(drawRunnable)
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            this.width = width
            this.height = height
            if (visible) {
                handler.post(drawRunnable)
            }
        }

        override fun onDestroy() {
            handler.removeCallbacks(drawRunnable)
            scope.cancel()
            super.onDestroy()
        }

        private fun refreshCachedWeatherState() {
            scope.launch {
                val app = applicationContext as? SkyPulseApp ?: return@launch
                val prefs = app.container.preferencesManager.preferencesFlow.firstOrNull()
                if (prefs != null) {
                    preset = prefs.liveWallpaperPreset
                    staticFallback = prefs.liveWallpaperStaticFallback
                    showParticles = prefs.liveWallpaperShowParticles && !prefs.batterySaverEnabled
                    val baseFps = if (prefs.batterySaverEnabled) 10 else prefs.liveWallpaperFps
                    val fps = baseFps.coerceIn(10, 60)
                    frameDelayMs = (1000L / fps).coerceIn(16L, 120L)
                }
                val dao = app.container.database.dao()
                val saved = dao.getSavedLocationsOnce()
                val active = saved.firstOrNull { it.isDefault } ?: saved.firstOrNull() ?: return@launch
                val payload = dao.getCachedPayload("weather_${active.id}_ens")
                    ?: dao.getCachedPayload("weather_${active.id}_single")
                    ?: dao.getCachedPayload("weather_${active.id}")
                    ?: return@launch
                val json = payload.payloadJson
                isDay = !json.contains("\"isDay\":false")
                condition = when {
                    json.contains("THUNDERSTORM") -> WeatherCondition.THUNDERSTORM
                    json.contains("HEAVY_RAIN") -> WeatherCondition.HEAVY_RAIN
                    json.contains("\"RAIN\"") -> WeatherCondition.RAIN
                    json.contains("SNOW") -> WeatherCondition.SNOW
                    json.contains("FOG") -> WeatherCondition.FOG
                    json.contains("CLOUDY") -> WeatherCondition.CLOUDY
                    json.contains("CLEAR") -> WeatherCondition.CLEAR
                    else -> WeatherCondition.PARTLY_CLOUDY
                }
                if (visible && staticFallback) {
                    handler.post(drawRunnable)
                }
            }
        }

        private fun drawFrame() {
            if (width <= 0 || height <= 0) return
            val holder = surfaceHolder
            val canvas: Canvas? = runCatching { holder.lockCanvas() }.getOrNull()
            if (canvas == null) return
            try {
                if (!staticFallback) {
                    tick += 0.03f
                }
                val topColor: Int
                val bottomColor: Int
                when (preset) {
                    LiveWallpaperPreset.STORM_LIGHTNING -> {
                        topColor = Color.rgb(12, 18, 36)
                        bottomColor = Color.rgb(30, 27, 75)
                    }
                    LiveWallpaperPreset.STARFIELD_AURORA -> {
                        topColor = Color.rgb(4, 10, 24)
                        bottomColor = Color.rgb(15, 39, 54)
                    }
                    LiveWallpaperPreset.MINIMAL_GRADIENT -> {
                        if (isDay) {
                            topColor = Color.rgb(14, 116, 180)
                            bottomColor = Color.rgb(56, 189, 248)
                        } else {
                            topColor = Color.rgb(8, 17, 36)
                            bottomColor = Color.rgb(30, 41, 59)
                        }
                    }
                    LiveWallpaperPreset.DYNAMIC_SKY -> when {
                        condition == WeatherCondition.THUNDERSTORM -> {
                            topColor = Color.rgb(15, 23, 42)
                            bottomColor = Color.rgb(30, 27, 75)
                        }
                        condition == WeatherCondition.RAIN || condition == WeatherCondition.HEAVY_RAIN -> {
                            topColor = Color.rgb(30, 41, 59)
                            bottomColor = Color.rgb(51, 65, 85)
                        }
                        !isDay -> {
                            topColor = Color.rgb(6, 14, 30)
                            bottomColor = Color.rgb(30, 41, 59)
                        }
                        else -> {
                            topColor = Color.rgb(2, 132, 199)
                            bottomColor = Color.rgb(56, 189, 248)
                        }
                    }
                }

                val bgPaint = Paint().apply {
                    shader = LinearGradient(0f, 0f, 0f, height.toFloat(), topColor, bottomColor, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                if (preset == LiveWallpaperPreset.STARFIELD_AURORA) {
                    val auroraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            width * (0.4f + sin(tick * 0.25f) * 0.15f),
                            height * 0.28f,
                            width * 0.75f,
                            Color.argb(95, 52, 211, 153),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, width.toFloat(), height * 0.65f, auroraPaint)
                }

                // Sun or Moon orb (skipped in minimal gradient for ultra-clean backdrop)
                if (preset != LiveWallpaperPreset.MINIMAL_GRADIENT) {
                    val orbDay = preset == LiveWallpaperPreset.DYNAMIC_SKY && isDay
                    val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (orbDay) Color.argb(180, 251, 191, 36) else Color.argb(200, 226, 232, 240)
                    }
                    val orbX = width * 0.72f + sin(tick * 0.1f) * 18f
                    val orbY = height * 0.22f + cos(tick * 0.1f) * 10f
                    canvas.drawCircle(orbX, orbY, width * 0.085f, orbPaint)
                }

                // Stars at night or in Starfield preset
                if ((!isDay && preset != LiveWallpaperPreset.MINIMAL_GRADIENT) || preset == LiveWallpaperPreset.STARFIELD_AURORA) {
                    val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 255, 255, 255) }
                    particles.take(26).forEachIndexed { idx, p ->
                        val sx = p[0] * width
                        val sy = p[1] * height * 0.6f
                        val r = 1.5f + sin(tick * 2f + idx) * 0.8f
                        canvas.drawCircle(sx, sy, r.coerceAtLeast(0.5f), starPaint)
                    }
                }

                // Rain / Snow / Storm particles
                if (showParticles && preset != LiveWallpaperPreset.MINIMAL_GRADIENT && preset != LiveWallpaperPreset.STARFIELD_AURORA) {
                    val forceStorm = preset == LiveWallpaperPreset.STORM_LIGHTNING
                    if (forceStorm || condition == WeatherCondition.RAIN || condition == WeatherCondition.HEAVY_RAIN || condition == WeatherCondition.THUNDERSTORM) {
                        val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(145, 186, 230, 253)
                            strokeWidth = 3f
                        }
                        particles.forEach { p ->
                            if (!staticFallback) {
                                p[1] = (p[1] + 0.025f * p[2]) % 1f
                            }
                            val px = p[0] * width
                            val py = p[1] * height
                            canvas.drawLine(px, py, px - 6f, py + 28f, rainPaint)
                        }
                        if ((forceStorm || condition == WeatherCondition.THUNDERSTORM) && !staticFallback && sin(tick * 4.5f) > 0.97f) {
                            canvas.drawColor(Color.argb(55, 224, 242, 254))
                        }
                    } else if (condition == WeatherCondition.SNOW) {
                        val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(200, 255, 255, 255)
                        }
                        particles.forEach { p ->
                            if (!staticFallback) {
                                p[1] = (p[1] + 0.008f * p[2]) % 1f
                            }
                            val px = p[0] * width + sin(tick + p[1] * 10f) * 14f
                            val py = p[1] * height
                            canvas.drawCircle(px, py, 5f * p[2], snowPaint)
                        }
                    }
                }
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }
}
