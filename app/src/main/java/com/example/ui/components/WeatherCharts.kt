package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.calc.GeoUtils
import com.example.domain.model.HourlyForecast
import com.example.domain.model.TemperatureUnit
import com.example.domain.model.TimeFormatPreference
import com.example.ui.theme.SkyAmber
import com.example.ui.theme.SkyCyan
import kotlin.math.roundToInt

enum class ChartMetricType(val label: String, val unit: String) {
    TEMPERATURE("Temperature", "°"),
    RAIN_PROB("Rain Prob", "%"),
    PRECIP("Precip", "mm"),
    WIND("Wind", "km/h"),
    AQI("US AQI", "")
}

data class ChartPoint(
    val timeLabel: String,
    val value: Double,
    val secondaryLabel: String = ""
)

/**
 * Recharts-inspired interactive multi-series hourly Temperature & Precipitation Probability
 * composed line/area/bar chart with touch/drag crosshair scrubbing and dual Y-axes.
 */
@Composable
fun InteractiveTempPrecipChart(
    hourly: List<HourlyForecast>,
    temperatureUnit: TemperatureUnit,
    timeFormat: TimeFormatPreference,
    modifier: Modifier = Modifier
) {
    val slice = remember(hourly) { hourly.take(24) }
    if (slice.isEmpty()) {
        Text(
            text = "Hourly trend data unavailable",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(12.dp)
        )
        return
    }

    val temps = remember(slice, temperatureUnit) {
        slice.map { GeoUtils.convertTemperature(it.temperatureC, temperatureUnit) }
    }
    val probs = remember(slice) {
        slice.map { (it.precipitationProbabilityPercent ?: 0).coerceIn(0, 100).toDouble() }
    }
    val timeLabels = remember(slice, timeFormat) {
        slice.map { h ->
            GeoUtils.formatTimeString(h.isoTime.substringAfter("T", "").take(5), timeFormat)
        }
    }

    var selectedIdx by remember(slice) { mutableIntStateOf(0) }
    var showTempSeries by remember { mutableStateOf(true) }
    var showPrecipSeries by remember { mutableStateOf(true) }

    val safeIdx = selectedIdx.coerceIn(0, slice.lastIndex)
    val activeHour = slice[safeIdx]
    val activeTemp = temps[safeIdx]
    val activeProb = probs[safeIdx].roundToInt()
    val unitSym = if (temperatureUnit == TemperatureUnit.FAHRENHEIT) "°F" else "°C"

    val rawMinT = temps.minOrNull() ?: 0.0
    val rawMaxT = temps.maxOrNull() ?: 1.0
    val minTemp = kotlin.math.floor(rawMinT - 1.5)
    val maxTemp = kotlin.math.ceil(rawMaxT + 1.5).coerceAtLeast(minTemp + 4.0)
    val tempRange = (maxTemp - minTemp).coerceAtLeast(1.0)
    val midTemp = (minTemp + maxTemp) / 2.0

    val tempColor = SkyAmber
    val precipColor = SkyCyan

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Recharts-style Interactive Legend Row + Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showTempSeries,
                    onClick = {
                        if (!showTempSeries || showPrecipSeries) {
                            showTempSeries = !showTempSeries
                        }
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(tempColor)
                        )
                    },
                    label = { Text("Temp ($unitSym)", maxLines = 1) },
                    modifier = Modifier.testTag("chart_legend_temp"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tempColor.copy(alpha = 0.16f)
                    )
                )
                FilterChip(
                    selected = showPrecipSeries,
                    onClick = {
                        if (!showPrecipSeries || showTempSeries) {
                            showPrecipSeries = !showPrecipSeries
                        }
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(precipColor)
                        )
                    },
                    label = { Text("Precip (%)", maxLines = 1) },
                    modifier = Modifier.testTag("chart_legend_precip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = precipColor.copy(alpha = 0.16f)
                    )
                )
            }
            Text(
                text = "Drag or tap",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Recharts-style Active Tooltip Banner for Selected Hour
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hourly_chart_tooltip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val condName = remember(activeHour.condition) {
                        activeHour.condition.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                    }
                    Text(
                        text = "${timeLabels[safeIdx]} · $condName",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val rainMmText = activeHour.precipitationMm?.let {
                        if (it > 0.05) String.format(java.util.Locale.US, " · %.1f mm", it) else ""
                    }.orEmpty()
                    val windText = activeHour.windSpeedKmh?.let { " · ${it.roundToInt()} km/h wind" }.orEmpty()
                    Text(
                        text = "Hour ${safeIdx + 1}/${slice.size}$rainMmText$windText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showTempSeries) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${activeTemp.roundToInt()}$unitSym",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = tempColor
                            )
                            Text(
                                text = "Temp",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (showPrecipSeries) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$activeProb%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = precipColor
                            )
                            Text(
                                text = "Rain Prob",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Dual Y-Axis + Interactive Recharts Canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Y-Axis (Temperature)
            Column(
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${maxTemp.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showTempSeries) tempColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${midTemp.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${minTemp.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showTempSeries) tempColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.width(6.dp))

            val gridStrokeColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("hourly_dual_chart_canvas")
                    .pointerInput(slice) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            selectedIdx = (frac * (slice.size - 1)).roundToInt().coerceIn(0, slice.lastIndex)
                        }
                    }
                    .pointerInput(slice) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            selectedIdx = (frac * (slice.size - 1)).roundToInt().coerceIn(0, slice.lastIndex)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val padTop = 14f
                val padBottom = 14f
                val chartH = (h - padTop - padBottom).coerceAtLeast(12f)
                val stepX = if (slice.size > 1) w / (slice.size - 1).toFloat() else w
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                // Horizontal Recharts-style dashed reference grid (0%, 25%, 50%, 75%, 100%)
                for (g in 0..4) {
                    val gy = padTop + chartH * (g / 4f)
                    drawLine(
                        color = gridStrokeColor,
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 1.2f,
                        pathEffect = if (g == 4) null else dashEffect
                    )
                }

                // Vertical reference grid at 4 intervals
                if (slice.size > 4) {
                    listOf(0.25f, 0.5f, 0.75f).forEach { vxFrac ->
                        val vx = w * vxFrac
                        drawLine(
                            color = gridStrokeColor.copy(alpha = 0.35f),
                            start = Offset(vx, padTop),
                            end = Offset(vx, h - padBottom),
                            strokeWidth = 1f,
                            pathEffect = dashEffect
                        )
                    }
                }

                // Compute series screen coordinates
                val precipCoords = probs.mapIndexed { idx, p ->
                    val x = idx * stepX
                    val norm = (p / 100.0).toFloat().coerceIn(0f, 1f)
                    Offset(x, padTop + chartH * (1f - norm))
                }
                val tempCoords = temps.mapIndexed { idx, t ->
                    val x = idx * stepX
                    val norm = ((t - minTemp) / tempRange).toFloat().coerceIn(0f, 1f)
                    Offset(x, padTop + chartH * (1f - norm))
                }

                // Draw Precipitation Probability bars + smooth area/line
                if (showPrecipSeries) {
                    val barW = (w / slice.size.coerceAtLeast(1) * 0.44f).coerceIn(4f, 18f)
                    probs.forEachIndexed { idx, p ->
                        if (p > 0.0) {
                            val barH = (chartH * (p / 100.0).toFloat()).coerceAtLeast(3f)
                            val cx = idx * stepX
                            drawRoundRect(
                                color = if (idx == safeIdx) precipColor.copy(alpha = 0.36f) else precipColor.copy(alpha = 0.16f),
                                topLeft = Offset((cx - barW / 2f).coerceIn(0f, w - barW), h - padBottom - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }

                    val pStroke = buildSmoothPath(precipCoords)
                    val pFill = buildSmoothFillPath(precipCoords, h - padBottom)
                    drawPath(
                        path = pFill,
                        brush = Brush.verticalGradient(
                            colors = listOf(precipColor.copy(alpha = 0.22f), Color.Transparent),
                            startY = padTop,
                            endY = h - padBottom
                        )
                    )
                    drawPath(
                        path = pStroke,
                        color = precipColor,
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    precipCoords.forEachIndexed { idx, pt ->
                        if (idx % 3 == 0 || idx == safeIdx) {
                            drawCircle(
                                color = precipColor.copy(alpha = if (idx == safeIdx) 1f else 0.72f),
                                radius = if (idx == safeIdx) 5.5f else 3f,
                                center = pt
                            )
                        }
                    }
                }

                // Draw Temperature smooth cubic curve + warm area fill
                if (showTempSeries) {
                    val tStroke = buildSmoothPath(tempCoords)
                    val tFill = buildSmoothFillPath(tempCoords, h - padBottom)
                    drawPath(
                        path = tFill,
                        brush = Brush.verticalGradient(
                            colors = listOf(tempColor.copy(alpha = 0.28f), Color.Transparent),
                            startY = padTop,
                            endY = h - padBottom
                        )
                    )
                    drawPath(
                        path = tStroke,
                        color = tempColor,
                        style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    tempCoords.forEachIndexed { idx, pt ->
                        if (idx % 3 == 0 || idx == safeIdx) {
                            drawCircle(
                                color = tempColor.copy(alpha = if (idx == safeIdx) 1f else 0.8f),
                                radius = if (idx == safeIdx) 6f else 3.2f,
                                center = pt
                            )
                        }
                    }
                }

                // Vertical Crosshair + Active Point Highlights
                val activeX = safeIdx * stepX
                drawLine(
                    color = crosshairColor,
                    start = Offset(activeX, padTop),
                    end = Offset(activeX, h - padBottom),
                    strokeWidth = 2f,
                    pathEffect = dashEffect
                )
                if (showPrecipSeries) {
                    val pPt = precipCoords[safeIdx]
                    drawCircle(Color.White, radius = 9f, center = pPt)
                    drawCircle(precipColor, radius = 5.5f, center = pPt)
                }
                if (showTempSeries) {
                    val tPt = tempCoords[safeIdx]
                    drawCircle(Color.White, radius = 9.5f, center = tPt)
                    drawCircle(tempColor, radius = 6f, center = tPt)
                }
            }

            Spacer(Modifier.width(6.dp))

            // Right Y-Axis (Precipitation Probability %)
            Column(
                modifier = Modifier
                    .width(36.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "100%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showPrecipSeries) precipColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "50%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "0%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showPrecipSeries) precipColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // X-Axis Time Labels aligned under chart area
        val tickIndices = remember(slice.size) {
            if (slice.size <= 5) {
                slice.indices.toList()
            } else {
                listOf(0, slice.size / 4, slice.size / 2, (slice.size * 3) / 4, slice.lastIndex)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 44.dp, end = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            tickIndices.forEach { idx ->
                Text(
                    text = timeLabels[idx],
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == safeIdx) FontWeight.Bold else FontWeight.Normal,
                    color = if (idx == safeIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun buildSmoothPath(coords: List<Offset>): Path {
    val path = Path()
    if (coords.isEmpty()) return path
    path.moveTo(coords.first().x, coords.first().y)
    for (i in 1 until coords.size) {
        val prev = coords[i - 1]
        val curr = coords[i]
        val midX = (prev.x + curr.x) / 2f
        path.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
    }
    return path
}

private fun buildSmoothFillPath(coords: List<Offset>, baselineY: Float): Path {
    val path = Path()
    if (coords.isEmpty()) return path
    path.moveTo(coords.first().x, baselineY)
    path.lineTo(coords.first().x, coords.first().y)
    for (i in 1 until coords.size) {
        val prev = coords[i - 1]
        val curr = coords[i]
        val midX = (prev.x + curr.x) / 2f
        path.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
    }
    path.lineTo(coords.last().x, baselineY)
    path.close()
    return path
}

@Composable
fun InteractiveWeatherChart(
    points: List<ChartPoint>,
    metric: ChartMetricType,
    lineColor: Color,
    isBarChart: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Text(
            text = "No ${metric.label.lowercase()} chart data available",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(16.dp)
        )
        return
    }

    var selectedIdx by remember(points, metric) { mutableIntStateOf(0) }
    val safeIdx = selectedIdx.coerceIn(0, points.lastIndex)
    val selected = points[safeIdx]

    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${selected.timeLabel} · ${selected.value.roundToInt()}${metric.unit}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = lineColor
            )
            Text(
                text = "Range ${minVal.roundToInt()}–${maxVal.roundToInt()}${metric.unit}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        selectedIdx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        selectedIdx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val padTop = 14f
            val padBottom = 14f
            val chartH = (h - padTop - padBottom).coerceAtLeast(10f)
            val stepX = if (points.size > 1) w / (points.size - 1).toFloat() else w

            // Subtle horizontal guide lines
            for (g in 0..2) {
                val gy = padTop + chartH * (g / 2f)
                drawLine(
                    color = Color.Gray.copy(alpha = 0.2f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1f
                )
            }

            if (isBarChart) {
                val barW = (w / points.size.coerceAtLeast(1) * 0.6f).coerceIn(4f, 24f)
                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val norm = ((pt.value - minVal) / range).toFloat().coerceIn(0.05f, 1f)
                    val barH = chartH * norm
                    drawRect(
                        color = if (idx == safeIdx) lineColor else lineColor.copy(alpha = 0.55f),
                        topLeft = Offset((x - barW / 2f).coerceIn(0f, w - barW), h - padBottom - barH),
                        size = Size(barW, barH)
                    )
                }
            } else {
                val coords = points.mapIndexed { idx, pt ->
                    val x = idx * stepX
                    val norm = ((pt.value - minVal) / range).toFloat().coerceIn(0f, 1f)
                    val y = padTop + chartH * (1f - norm)
                    Offset(x, y)
                }
                val path = buildSmoothPath(coords)
                val fillPath = buildSmoothFillPath(coords, h - padBottom)

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent))
                )
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )

                val selPt = coords[safeIdx]
                drawLine(
                    color = lineColor.copy(alpha = 0.45f),
                    start = Offset(selPt.x, padTop),
                    end = Offset(selPt.x, h - padBottom),
                    strokeWidth = 2f
                )
                drawCircle(color = Color.White, radius = 8f, center = selPt)
                drawCircle(color = lineColor, radius = 5f, center = selPt)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        // Non-overlapping evenly spaced X-axis time labels (max 5 labels)
        val labelIndices = if (points.size <= 5) {
            points.indices.toList()
        } else {
            listOf(0, points.size / 4, points.size / 2, (points.size * 3) / 4, points.lastIndex)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labelIndices.forEach { idx ->
                Text(
                    text = points[idx].timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
