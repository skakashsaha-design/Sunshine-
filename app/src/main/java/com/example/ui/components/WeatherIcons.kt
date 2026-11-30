package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SkyPulseLogo(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        drawCircle(
            color = Color(0xFF0A2140),
            radius = w * 0.48f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF38BDF8),
            radius = w * 0.46f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.045f)
        )
        drawArc(
            color = Color(0xFF34D399),
            startAngle = -55f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = Color(0xFFFBBF24),
            radius = w * 0.16f,
            center = Offset(cx + w * 0.11f, cy - h * 0.12f)
        )
        drawStyledCloud(cx - w * 0.04f, cy + h * 0.09f, w * 0.56f, Color.White, IconPackPreset.MATERIAL_M3)
    }
}

@Composable
fun AnimatedWeatherIcon(
    condition: WeatherCondition,
    isDay: Boolean,
    animationLevel: AnimationLevel = AnimationLevel.FULL,
    size: Dp = 64.dp,
    iconPack: IconPackPreset = IconPackPreset.MATERIAL_M3,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "weather_icon")
    val pulse by if (animationLevel == AnimationLevel.OFF || animationLevel == AnimationLevel.MINIMAL) {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (animationLevel == AnimationLevel.REDUCED) 4000 else 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "icon_phase"
        )
    }

    val sunCoreColor = when (iconPack) {
        IconPackPreset.NEON_GLOW -> Color(0xFFFFD60A)
        IconPackPreset.MINIMAL_MONO -> Color(0xFFE2E8F0)
        else -> Color(0xFFFBBF24)
    }
    val cloudMainColor = when (iconPack) {
        IconPackPreset.NEON_GLOW -> Color(0xFFE0F2FE)
        IconPackPreset.MINIMAL_MONO -> Color(0xFFCBD5E1)
        IconPackPreset.CLASSIC_OUTLINE -> Color(0xFF93C5FD)
        IconPackPreset.MATERIAL_M3 -> Color.White
    }
    val cloudStormColor = when (iconPack) {
        IconPackPreset.NEON_GLOW -> Color(0xFFA855F7)
        IconPackPreset.MINIMAL_MONO -> Color(0xFF94A3B8)
        else -> Color(0xFF64748B)
    }
    val rainColor = when (iconPack) {
        IconPackPreset.NEON_GLOW -> Color(0xFF22D3EE)
        IconPackPreset.MINIMAL_MONO -> Color(0xFFE2E8F0)
        else -> Color(0xFF60A5FA)
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        when (condition) {
            WeatherCondition.CLEAR -> {
                if (isDay) drawStyledSun(cx, cy, w * 0.24f, pulse, sunCoreColor, iconPack)
                else drawStyledMoonOrb(cx, cy, w * 0.25f, iconPack)
            }
            WeatherCondition.PARTLY_CLOUDY -> {
                if (isDay) drawStyledSun(cx + w * 0.14f, cy - h * 0.12f, w * 0.18f, pulse, sunCoreColor, iconPack)
                else drawStyledMoonOrb(cx + w * 0.15f, cy - h * 0.12f, w * 0.17f, iconPack)
                drawStyledCloud(cx - w * 0.05f, cy + h * 0.08f, w * 0.62f, cloudMainColor, iconPack)
            }
            WeatherCondition.CLOUDY -> {
                drawStyledCloud(cx + w * 0.08f, cy - h * 0.06f, w * 0.50f, cloudMainColor.copy(alpha = 0.72f), iconPack)
                drawStyledCloud(cx - w * 0.04f, cy + h * 0.08f, w * 0.66f, cloudMainColor, iconPack)
            }
            WeatherCondition.FOG -> {
                drawStyledCloud(cx, cy - h * 0.08f, w * 0.58f, cloudMainColor.copy(alpha = 0.85f), iconPack)
                val drift = sin(pulse * 6.283f) * w * 0.04f
                for (row in 0..2) {
                    val y = cy + h * (0.14f + row * 0.10f)
                    drawLine(
                        color = if (iconPack == IconPackPreset.NEON_GLOW) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                        start = Offset(w * 0.2f + drift, y),
                        end = Offset(w * 0.8f + drift, y),
                        strokeWidth = w * 0.055f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> {
                drawStyledCloud(cx, cy - h * 0.10f, w * 0.64f, cloudMainColor, iconPack)
                drawRainDrops(w, h, pulse, count = 3, heavy = false, dropColor = rainColor)
            }
            WeatherCondition.HEAVY_RAIN -> {
                drawStyledCloud(cx, cy - h * 0.12f, w * 0.68f, cloudStormColor, iconPack)
                drawRainDrops(w, h, pulse, count = 5, heavy = true, dropColor = rainColor)
            }
            WeatherCondition.THUNDERSTORM -> {
                drawStyledCloud(cx, cy - h * 0.14f, w * 0.68f, cloudStormColor, iconPack)
                drawRainDrops(w, h, pulse, count = 3, heavy = false, dropColor = rainColor)
                val flashAlpha = if (pulse in 0.72f..0.85f) 1f else 0.78f
                val bolt = Path().apply {
                    moveTo(cx + w * 0.02f, cy + h * 0.02f)
                    lineTo(cx - w * 0.09f, cy + h * 0.20f)
                    lineTo(cx + w * 0.02f, cy + h * 0.20f)
                    lineTo(cx - w * 0.06f, cy + h * 0.38f)
                    lineTo(cx + w * 0.14f, cy + h * 0.15f)
                    lineTo(cx + w * 0.03f, cy + h * 0.15f)
                    close()
                }
                val boltColor = when (iconPack) {
                    IconPackPreset.MINIMAL_MONO -> Color.White
                    IconPackPreset.NEON_GLOW -> Color(0xFFFEF08A)
                    else -> Color(0xFFFBBF24)
                }
                if (iconPack == IconPackPreset.CLASSIC_OUTLINE) {
                    drawPath(bolt, boltColor.copy(alpha = flashAlpha), style = Stroke(width = w * 0.04f))
                } else {
                    drawPath(bolt, boltColor.copy(alpha = flashAlpha))
                }
            }
            WeatherCondition.SNOW -> {
                drawStyledCloud(cx, cy - h * 0.12f, w * 0.64f, cloudMainColor, iconPack)
                for (i in 0..3) {
                    val x = w * (0.28f + i * 0.15f)
                    val y = cy + h * 0.10f + ((pulse + i * 0.25f) % 1f) * h * 0.25f
                    drawCircle(
                        color = if (iconPack == IconPackPreset.NEON_GLOW) Color(0xFF67E8F9) else Color(0xFFE0F2FE),
                        radius = w * 0.042f,
                        center = Offset(x, y)
                    )
                }
            }
            WeatherCondition.SLEET -> {
                drawStyledCloud(cx, cy - h * 0.12f, w * 0.64f, cloudMainColor, iconPack)
                drawRainDrops(w, h, pulse, count = 2, heavy = false, dropColor = rainColor)
                val y = cy + h * 0.12f + (pulse * h * 0.24f)
                drawCircle(Color.White, radius = w * 0.045f, center = Offset(cx + w * 0.12f, y))
            }
            WeatherCondition.WINDY -> {
                val shift = sin(pulse * 6.283f) * w * 0.05f
                val windClr = when (iconPack) {
                    IconPackPreset.NEON_GLOW -> Color(0xFF2DD4BF)
                    IconPackPreset.MINIMAL_MONO -> Color(0xFFE2E8F0)
                    else -> Color(0xFF38BDF8)
                }
                for (row in 0..2) {
                    val y = cy - h * 0.12f + row * h * 0.14f
                    drawLine(
                        color = windClr,
                        start = Offset(w * 0.15f + shift, y),
                        end = Offset(w * (0.78f - row * 0.08f) + shift, y),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStyledSun(
    cx: Float,
    cy: Float,
    r: Float,
    pulse: Float,
    coreColor: Color,
    iconPack: IconPackPreset
) {
    if (iconPack == IconPackPreset.NEON_GLOW) {
        drawCircle(color = Color(0x55F97316), radius = r * (1.55f + 0.14f * sin(pulse * 6.283f)), center = Offset(cx, cy))
    } else if (iconPack == IconPackPreset.MATERIAL_M3) {
        drawCircle(color = Color(0x44FBBF24), radius = r * (1.35f + 0.12f * sin(pulse * 6.283f)), center = Offset(cx, cy))
    }

    if (iconPack == IconPackPreset.CLASSIC_OUTLINE) {
        drawCircle(color = coreColor, radius = r, center = Offset(cx, cy), style = Stroke(width = r * 0.22f))
    } else {
        drawCircle(color = coreColor, radius = r, center = Offset(cx, cy))
    }

    val rayColor = when (iconPack) {
        IconPackPreset.MINIMAL_MONO -> Color(0xFFCBD5E1)
        IconPackPreset.NEON_GLOW -> Color(0xFFFB923C)
        else -> Color(0xFFF59E0B)
    }
    for (i in 0 until 8) {
        val angle = (i * 45.0 + pulse * 45.0) * Math.PI / 180.0
        val start = Offset(cx + (r * 1.25f * cos(angle)).toFloat(), cy + (r * 1.25f * sin(angle)).toFloat())
        val end = Offset(cx + (r * 1.62f * cos(angle)).toFloat(), cy + (r * 1.62f * sin(angle)).toFloat())
        drawLine(rayColor, start, end, strokeWidth = r * 0.18f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawStyledMoonOrb(cx: Float, cy: Float, r: Float, iconPack: IconPackPreset) {
    val halo = if (iconPack == IconPackPreset.NEON_GLOW) Color(0x4438BDF8) else Color(0x33E2E8F0)
    val orbColor = if (iconPack == IconPackPreset.NEON_GLOW) Color(0xFFBAE6FD) else Color(0xFFE2E8F0)
    if (iconPack != IconPackPreset.CLASSIC_OUTLINE) {
        drawCircle(color = halo, radius = r * 1.35f, center = Offset(cx, cy))
        drawCircle(color = orbColor, radius = r, center = Offset(cx, cy))
        drawCircle(color = Color(0xFF94A3B8), radius = r * 0.22f, center = Offset(cx - r * 0.3f, cy - r * 0.2f))
        drawCircle(color = Color(0xFF94A3B8), radius = r * 0.15f, center = Offset(cx + r * 0.25f, cy + r * 0.28f))
    } else {
        drawCircle(color = orbColor, radius = r, center = Offset(cx, cy), style = Stroke(width = r * 0.2f))
    }
}

private fun DrawScope.drawStyledCloud(
    cx: Float,
    cy: Float,
    width: Float,
    color: Color,
    iconPack: IconPackPreset
) {
    val h = width * 0.42f
    if (iconPack == IconPackPreset.NEON_GLOW) {
        drawRoundRect(
            color = Color(0x4438BDF8),
            topLeft = Offset(cx - width * 0.54f, cy - h * 0.24f),
            size = Size(width * 1.08f, h * 0.80f),
            cornerRadius = CornerRadius(h * 0.4f, h * 0.4f)
        )
    }
    if (iconPack == IconPackPreset.CLASSIC_OUTLINE) {
        val stroke = Stroke(width = width * 0.08f)
        drawRoundRect(
            color = color,
            topLeft = Offset(cx - width * 0.5f, cy - h * 0.2f),
            size = Size(width, h * 0.72f),
            cornerRadius = CornerRadius(h * 0.36f, h * 0.36f),
            style = stroke
        )
        drawCircle(color, radius = width * 0.24f, center = Offset(cx - width * 0.12f, cy - h * 0.25f), style = stroke)
        drawCircle(color, radius = width * 0.19f, center = Offset(cx + width * 0.18f, cy - h * 0.12f), style = stroke)
    } else {
        drawRoundRect(
            color = color,
            topLeft = Offset(cx - width * 0.5f, cy - h * 0.2f),
            size = Size(width, h * 0.72f),
            cornerRadius = CornerRadius(h * 0.36f, h * 0.36f)
        )
        drawCircle(color, radius = width * 0.24f, center = Offset(cx - width * 0.12f, cy - h * 0.25f))
        drawCircle(color, radius = width * 0.19f, center = Offset(cx + width * 0.18f, cy - h * 0.12f))
    }
}

private fun DrawScope.drawRainDrops(w: Float, h: Float, pulse: Float, count: Int, heavy: Boolean, dropColor: Color) {
    val step = w * 0.46f / count.coerceAtLeast(1)
    for (i in 0 until count) {
        val x = w * 0.28f + i * step
        val offset = ((pulse + i * 0.31f) % 1f) * h * 0.22f
        val y1 = h * 0.56f + offset
        drawLine(
            color = dropColor,
            start = Offset(x, y1),
            end = Offset(x - w * 0.04f, y1 + h * 0.12f),
            strokeWidth = w * (if (heavy) 0.055f else 0.045f),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun OriginBadge(origin: DataOrigin, modifier: Modifier = Modifier) {
    val (label, bg, fg) = when (origin) {
        DataOrigin.OFFICIAL_BMD -> Triple("OFFICIAL BMD", Color(0xFF15803D), Color.White)
        DataOrigin.GLOBAL_OFFICIAL -> Triple("GLOBAL OFFICIAL", Color(0xFF1D4ED8), Color.White)
        DataOrigin.OBSERVED -> Triple("OBSERVED", Color(0xFF0F766E), Color.White)
        DataOrigin.FORECAST -> Triple("FORECAST", Color(0xFF475569), Color.White)
        DataOrigin.MODEL_ESTIMATE -> Triple("MODEL ESTIMATE", Color(0xFF7C3AED), Color.White)
        DataOrigin.CALCULATED -> Triple("APP-CALCULATED", Color(0xFFB45309), Color.White)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun SeverityChip(severity: AlertSeverity, modifier: Modifier = Modifier) {
    val color = when (severity) {
        AlertSeverity.EXTREME -> SeverityExtreme
        AlertSeverity.SEVERE -> SeverityHigh
        AlertSeverity.MODERATE -> SeverityModerate
        AlertSeverity.MINOR -> SeverityLow
        AlertSeverity.ADVISORY -> SeverityAdvisory
    }
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, RoundedCornerShape(4.dp))
        )
        Text(
            text = severity.label.uppercase(),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

enum class WeatherGlyphType(val label: String) {
    CYCLONE("Cyclone"),
    HEATWAVE("Heatwave"),
    HAIL("Hail / Ice"),
    FROST("Night Frost"),
    DUST_HAZE("Dust / Haze"),
    SOLAR_FLARE("Solar Flare"),
    TSUNAMI("Tsunami"),
    TREMOR("Earthquake")
}

@Composable
fun WeatherDetailGlyph(
    type: WeatherGlyphType,
    size: Dp = 28.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.36f
        when (type) {
            WeatherGlyphType.CYCLONE -> {
                drawCircle(tint, radius = r * 0.25f, center = Offset(cx, cy))
                drawArc(
                    color = tint,
                    startAngle = -30f,
                    sweepAngle = 200f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r * 0.85f),
                    size = Size(r * 2f, r * 1.7f),
                    style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint.copy(alpha = 0.78f),
                    startAngle = 150f,
                    sweepAngle = 200f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.7f, cy - r * 0.55f),
                    size = Size(r * 1.4f, r * 1.1f),
                    style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
                )
            }
            WeatherGlyphType.HEATWAVE -> {
                val hotColor = Color(0xFFEF4444)
                drawCircle(hotColor, radius = r * 0.45f, center = Offset(cx, cy - h * 0.08f))
                for (i in 0 until 8) {
                    val ang = i * Math.PI / 4.0
                    drawLine(
                        color = Color(0xFFF59E0B),
                        start = Offset(cx + (r * 0.62f * cos(ang)).toFloat(), cy - h * 0.08f + (r * 0.62f * sin(ang)).toFloat()),
                        end = Offset(cx + (r * 0.96f * cos(ang)).toFloat(), cy - h * 0.08f + (r * 0.96f * sin(ang)).toFloat()),
                        strokeWidth = w * 0.07f,
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = hotColor,
                    start = Offset(w * 0.22f, h * 0.82f),
                    end = Offset(w * 0.78f, h * 0.82f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round
                )
            }
            WeatherGlyphType.HAIL -> {
                drawStyledCloud(cx, cy - h * 0.1f, w * 0.58f, Color(0xFFCBD5E1), IconPackPreset.MATERIAL_M3)
                for (i in 0..2) {
                    val hx = w * (0.3f + i * 0.2f)
                    val hy = h * (0.70f + (i % 2) * 0.1f)
                    drawCircle(Color(0xFF38BDF8), radius = w * 0.065f, center = Offset(hx, hy))
                }
            }
            WeatherGlyphType.FROST -> {
                val ice = Color(0xFF67E8F9)
                for (i in 0 until 3) {
                    val ang = i * Math.PI / 3.0
                    val dx = (r * cos(ang)).toFloat()
                    val dy = (r * sin(ang)).toFloat()
                    drawLine(ice, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                }
            }
            WeatherGlyphType.DUST_HAZE -> {
                val dust = Color(0xFFD97706)
                for (row in 0..2) {
                    val y = h * (0.3f + row * 0.2f)
                    drawLine(dust.copy(alpha = 0.85f - row * 0.15f), Offset(w * 0.18f, y), Offset(w * 0.82f, y), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
                }
            }
            WeatherGlyphType.SOLAR_FLARE -> {
                drawCircle(Color(0xFFFBBF24), radius = r * 0.55f, center = Offset(cx, cy))
                drawArc(
                    color = Color(0xFFF97316),
                    startAngle = -50f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.05f, cy - r * 1.05f),
                    size = Size(r * 2.1f, r * 2.1f),
                    style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
                )
            }
            WeatherGlyphType.TSUNAMI -> {
                val wave = Color(0xFF0EA5E9)
                val path = Path().apply {
                    moveTo(w * 0.14f, h * 0.72f)
                    cubicTo(w * 0.28f, h * 0.22f, w * 0.65f, h * 0.20f, w * 0.74f, h * 0.52f)
                    cubicTo(w * 0.58f, h * 0.45f, w * 0.48f, h * 0.62f, w * 0.86f, h * 0.72f)
                }
                drawPath(path, wave, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
            }
            WeatherGlyphType.TREMOR -> {
                val quake = Color(0xFFDC2626)
                val path = Path().apply {
                    moveTo(w * 0.12f, cy)
                    lineTo(w * 0.30f, cy)
                    lineTo(w * 0.40f, h * 0.22f)
                    lineTo(w * 0.54f, h * 0.78f)
                    lineTo(w * 0.66f, h * 0.36f)
                    lineTo(w * 0.75f, cy)
                    lineTo(w * 0.88f, cy)
                }
                drawPath(path, quake, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun MetricProvenanceChip(
    isCalculated: Boolean,
    modifier: Modifier = Modifier
) {
    val label = if (isCalculated) "APP-CALC" else "VERIFIED"
    val color = if (isCalculated) Color(0xFFB45309) else Color(0xFF15803D)
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

