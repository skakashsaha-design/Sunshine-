package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.calc.GeoUtils
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.components.OriginBadge
import com.example.ui.theme.SkyAmber
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyDeepNavy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AstronomyScreen(
    astronomy: AstronomySnapshot?,
    cityName: String,
    prefs: UserPreferences,
    animationLevel: AnimationLevel,
    reminders: List<AstronomyReminderState>,
    onToggleReminder: (AstronomyEventInfo, Boolean) -> Unit,
    onSendTestEventReminder: (AstronomyEventInfo) -> Unit,
    onRefresh: () -> Unit,
    onShiftHours: (Int) -> Unit = {},
    onResetToNow: () -> Unit = {},
    isCustomExploreTime: Boolean = false,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isBn = prefs.language == AppLanguage.BENGALI
    var refreshNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { onRefresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$cityName · ${if (isBn) strings.starMapTitle else stringResource(R.string.title_astronomy)}") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onRefresh()
                            refreshNonce++
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("astronomy_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.refreshLabel)
                    }
                }
            )
        }
    ) { padding ->
        if (astronomy == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val sun = astronomy.sun
        val moon = astronomy.moon
        val skyMap = astronomy.skyMap
        val enabledMap = remember(reminders) { reminders.associateBy({ it.eventId }, { it.enabled }) }
        var selectedSkyObject by remember { mutableStateOf<String?>(null) }
        var selectedCoord by remember { mutableStateOf<Pair<Float, Float>?>(null) }
        var showLabels by remember { mutableStateOf(true) }
        var showConstellations by remember { mutableStateOf(true) }
        var showGridAndEcliptic by remember { mutableStateOf(true) }
        var nightVisionMode by remember { mutableStateOf(false) }

        val shimmer by if (animationLevel == AnimationLevel.OFF) {
            remember { mutableFloatStateOf(0.5f) }
        } else {
            rememberInfiniteTransition(label = "astro").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Reverse),
                label = "astro_shimmer"
            )
        }

        val timeFmt = remember(astronomy.calculatedAtEpochMs) {
            SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.US).format(Date(astronomy.calculatedAtEpochMs))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("astronomy_screen_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // STARGAZING SUITABILITY SUMMARY
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isBn) "রাতের আকাশ পর্যবেক্ষণ সূচক" else "Night Sky Viewing Index",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(astronomy.stargazingLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isBn) "মেঘ ও চাঁদের আলো বিশ্লেষণ করে তারার দৃশ্যমানতা" else "Combines live cloud cover & lunar glare for deep-sky visibility",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Text(
                                    text = "${astronomy.stargazingScore}/100",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // INTERACTIVE STAR MAP & SKY EXPLORER
                if (skyMap != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            tonalElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(strings.starMapTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "$timeFmt · LST ${skyMap.localSiderealTimeStr}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (isCustomExploreTime) {
                                        TextButton(
                                            onClick = onResetToNow,
                                            modifier = Modifier.testTag("sky_reset_now")
                                        ) {
                                            Text(strings.skyTimeResetNow)
                                        }
                                    }
                                }

                                // Time & Date Navigation Bar
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onShiftHours(-24) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sky_prev_day"),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) { Text("-1d") }
                                    OutlinedButton(
                                        onClick = { onShiftHours(-3) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sky_prev_3h"),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) { Text("-3h") }
                                    FilledTonalButton(
                                        onClick = onResetToNow,
                                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("sky_now_btn"),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "এখন" else "Now")
                                    }
                                    OutlinedButton(
                                        onClick = { onShiftHours(3) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sky_next_3h"),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) { Text("+3h") }
                                    OutlinedButton(
                                        onClick = { onShiftHours(24) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sky_next_day"),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) { Text("+1d") }
                                }

                                // Sky Map Interactive Layer Chips
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item {
                                        FilterChip(
                                            selected = showLabels,
                                            onClick = { showLabels = !showLabels },
                                            label = { Text(if (isBn) "নাম" else "Labels") },
                                            modifier = Modifier.testTag("sky_chip_labels")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = showConstellations,
                                            onClick = { showConstellations = !showConstellations },
                                            label = { Text(if (isBn) "নক্ষত্রমণ্ডল" else "Constellations") },
                                            modifier = Modifier.testTag("sky_chip_constellations")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = showGridAndEcliptic,
                                            onClick = { showGridAndEcliptic = !showGridAndEcliptic },
                                            label = { Text(if (isBn) "গ্রিড ও ক্রান্তিবৃত্ত" else "Grid & Ecliptic") },
                                            modifier = Modifier.testTag("sky_chip_grid")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = nightVisionMode,
                                            onClick = { nightVisionMode = !nightVisionMode },
                                            label = { Text(if (isBn) "নাইট ভিশন" else "Night Vision") },
                                            modifier = Modifier.testTag("sky_chip_night_vision")
                                        )
                                    }
                                }

                                // Circular All-Sky Star Dome Canvas
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("star_map_canvas")
                                            .pointerInput(skyMap, moon.moonAltitudeDeg, sun.sunAltitudeDeg) {
                                                detectTapGestures { tap ->
                                                    val w = size.width.toFloat()
                                                    val h = size.height.toFloat()
                                                    val starById = skyMap.stars.filter { it.isVisible }
                                                    val nearestPlanet = skyMap.planets.filter { it.isVisible }.minByOrNull { p ->
                                                        hypot(p.normX * w - tap.x, p.normY * h - tap.y)
                                                    }
                                                    val nearestStar = starById.minByOrNull { s ->
                                                        hypot(s.normX * w - tap.x, s.normY * h - tap.y)
                                                    }
                                                    val nearestShower = skyMap.meteorShowers.filter { it.isRadiantUp && it.isActiveNow }.minByOrNull { m ->
                                                        hypot(m.normX * w - tap.x, m.normY * h - tap.y)
                                                    }
                                                    val moonDist = if (moon.moonAltitudeDeg > 0.0) {
                                                        hypot(skyMap.moonNormX * w - tap.x, skyMap.moonNormY * h - tap.y)
                                                    } else Float.MAX_VALUE
                                                    val sunDist = if (sun.sunAltitudeDeg > 0.0) {
                                                        hypot(skyMap.sunNormX * w - tap.x, skyMap.sunNormY * h - tap.y)
                                                    } else Float.MAX_VALUE
                                                    val pDist = nearestPlanet?.let { hypot(it.normX * w - tap.x, it.normY * h - tap.y) } ?: Float.MAX_VALUE
                                                    val sDist = nearestStar?.let { hypot(it.normX * w - tap.x, it.normY * h - tap.y) } ?: Float.MAX_VALUE
                                                    val mDist = nearestShower?.let { hypot(it.normX * w - tap.x, it.normY * h - tap.y) } ?: Float.MAX_VALUE

                                                    when {
                                                        moonDist < 54f && moonDist <= sunDist && moonDist <= pDist -> {
                                                            selectedCoord = skyMap.moonNormX to skyMap.moonNormY
                                                            selectedSkyObject = "🌕 Moon · ${moon.phaseType.label} (${moon.illuminationPercent.toInt()}% lit) · Alt ${String.format(Locale.US, "%.0f°", moon.moonAltitudeDeg)}"
                                                        }
                                                        sunDist < 54f && sunDist <= pDist -> {
                                                            selectedCoord = skyMap.sunNormX to skyMap.sunNormY
                                                            selectedSkyObject = "☀️ Sun · Alt ${String.format(Locale.US, "%.0f°", sun.sunAltitudeDeg)} · Az ${String.format(Locale.US, "%.0f°", sun.sunAzimuthDeg)}"
                                                        }
                                                        pDist < 54f && pDist <= sDist && nearestPlanet != null -> {
                                                            selectedCoord = nearestPlanet.normX to nearestPlanet.normY
                                                            selectedSkyObject = "${nearestPlanet.symbol} ${nearestPlanet.name} (${nearestPlanet.nameBn}) · ${nearestPlanet.magnitudeLabel} · Alt ${String.format(Locale.US, "%.0f°", nearestPlanet.altitudeDeg)} ${nearestPlanet.directionLabel}"
                                                        }
                                                        mDist < 52f && nearestShower != null -> {
                                                            selectedCoord = nearestShower.normX to nearestShower.normY
                                                            selectedSkyObject = "☄️ ${nearestShower.name} Radiant · Peak ${nearestShower.peakDateStr} · ZHR ${nearestShower.zhrPerHour}/hr"
                                                        }
                                                        sDist < 54f && nearestStar != null -> {
                                                            selectedCoord = nearestStar.normX to nearestStar.normY
                                                            selectedSkyObject = "★ ${nearestStar.name} (${nearestStar.constellation}) · Mag ${nearestStar.magnitude} · Alt ${String.format(Locale.US, "%.0f°", nearestStar.altitudeDeg)}"
                                                        }
                                                        else -> {
                                                            selectedCoord = null
                                                            selectedSkyObject = null
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val horizonR = size.minDimension * 0.45f
                                        val accentLine = if (nightVisionMode) Color(0xFFEF4444) else SkyCyan

                                        // Outer dark cosmic frame + deep celestial dome background
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = if (nightVisionMode) {
                                                    listOf(Color(0xFF280508), Color(0xFF150204), Color(0xFF0A0102))
                                                } else {
                                                    listOf(Color(0xFF0E1F47), Color(0xFF060E24), Color(0xFF02040D))
                                                },
                                                center = Offset(cx, cy),
                                                radius = horizonR * 1.12f
                                            ),
                                            radius = horizonR,
                                            center = Offset(cx, cy)
                                        )

                                        // Subtle Milky Way diagonal luminous galactic band
                                        drawLine(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    (if (nightVisionMode) Color(0xFF7F1D1D) else Color(0xFF38BDF8)).copy(alpha = 0.08f),
                                                    (if (nightVisionMode) Color(0xFF991B1B) else Color(0xFF818CF8)).copy(alpha = 0.11f),
                                                    Color.Transparent
                                                ),
                                                start = Offset(cx - horizonR * 0.72f, cy - horizonR * 0.65f),
                                                end = Offset(cx + horizonR * 0.72f, cy + horizonR * 0.65f)
                                            ),
                                            start = Offset(cx - horizonR * 0.75f, cy - horizonR * 0.68f),
                                            end = Offset(cx + horizonR * 0.75f, cy + horizonR * 0.68f),
                                            strokeWidth = horizonR * 0.34f,
                                            cap = StrokeCap.Round
                                        )

                                        // Ambient background starfield micro-dots (deterministic positions within horizon circle)
                                        for (idx in 0 until 52) {
                                            val angle = ((idx * 137.508) % 360.0) * PI / 180.0
                                            val radFrac = kotlin.math.sqrt(((idx + 0.5) / 52.0)).toFloat() * 0.96f
                                            val bx = cx + (horizonR * radFrac * cos(angle)).toFloat()
                                            val by = cy + (horizonR * radFrac * sin(angle)).toFloat()
                                            val twinkle = 0.22f + 0.32f * ((0.5 + 0.5 * sin(shimmer * PI * 2.0 + idx * 0.9)).toFloat())
                                            drawCircle(
                                                color = if (nightVisionMode) Color(0xFFFCA5A5).copy(alpha = twinkle * 0.7f) else Color.White.copy(alpha = twinkle),
                                                radius = if (idx % 5 == 0) 1.8f else 1.1f,
                                                center = Offset(bx, by)
                                            )
                                        }

                                        if (showGridAndEcliptic) {
                                            // Altitude rings (0° Horizon, 30°, 60°) + Bezel Degree Ticks
                                            val gridTint = if (nightVisionMode) Color(0x55EF4444) else Color(0x3864748B)
                                            drawCircle(accentLine.copy(alpha = 0.45f), radius = horizonR, center = Offset(cx, cy), style = Stroke(2.4f))
                                            drawCircle(gridTint, radius = horizonR * 0.66f, center = Offset(cx, cy), style = Stroke(1.2f))
                                            drawCircle(gridTint, radius = horizonR * 0.33f, center = Offset(cx, cy), style = Stroke(1.2f))
                                            // Azimuth tick marks every 15 degrees
                                            for (deg in 0 until 360 step 15) {
                                                val rad = Math.toRadians(deg.toDouble())
                                                val isMajor = deg % 45 == 0
                                                val innerTick = horizonR * (if (isMajor) 0.94f else 0.97f)
                                                drawLine(
                                                    color = accentLine.copy(alpha = if (isMajor) 0.6f else 0.3f),
                                                    start = Offset(cx + innerTick * sin(rad).toFloat(), cy - innerTick * cos(rad).toFloat()),
                                                    end = Offset(cx + horizonR * sin(rad).toFloat(), cy - horizonR * cos(rad).toFloat()),
                                                    strokeWidth = if (isMajor) 2f else 1.2f
                                                )
                                            }
                                            // N-S / E-W crosshairs
                                            val crosshairDash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
                                            drawLine(gridTint, Offset(cx, cy - horizonR), Offset(cx, cy + horizonR), strokeWidth = 1f, pathEffect = crosshairDash)
                                            drawLine(gridTint, Offset(cx - horizonR, cy), Offset(cx + horizonR, cy), strokeWidth = 1f, pathEffect = crosshairDash)

                                            // Ecliptic Plane Arc connecting visible solar system bodies
                                            val canvasW = size.width
                                            val canvasH = size.height
                                            val eclipticPts = buildList {
                                                if (sun.sunAltitudeDeg > -15.0) add(Offset(skyMap.sunNormX * canvasW, skyMap.sunNormY * canvasH))
                                                if (moon.moonAltitudeDeg > -15.0) add(Offset(skyMap.moonNormX * canvasW, skyMap.moonNormY * canvasH))
                                                skyMap.planets.filter { it.altitudeDeg > -10.0 }.forEach {
                                                    add(Offset(it.normX * canvasW, it.normY * canvasH))
                                                }
                                            }.sortedBy { kotlin.math.atan2(it.y - cy, it.x - cx) }
                                            if (eclipticPts.size >= 2) {
                                                val eclPath = Path().apply {
                                                    moveTo(eclipticPts.first().x, eclipticPts.first().y)
                                                    eclipticPts.drop(1).forEach { lineTo(it.x, it.y) }
                                                }
                                                drawPath(
                                                    path = eclPath,
                                                    color = (if (nightVisionMode) Color(0xFFF87171) else SkyAmber).copy(alpha = 0.32f),
                                                    style = Stroke(width = 2.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f))
                                                )
                                            }
                                        }

                                        val starMap = skyMap.stars.associateBy { it.id }

                                        // Constellation Lines (only when both endpoints are above horizon)
                                        if (showConstellations) {
                                            skyMap.constellationLines.forEach { seg ->
                                                val from = starMap[seg.fromStarId]
                                                val to = starMap[seg.toStarId]
                                                if (from != null && to != null && from.isVisible && to.isVisible) {
                                                    val p1 = Offset(from.normX * size.width, from.normY * size.height)
                                                    val p2 = Offset(to.normX * size.width, to.normY * size.height)
                                                    drawLine(
                                                        color = accentLine.copy(alpha = 0.16f),
                                                        start = p1,
                                                        end = p2,
                                                        strokeWidth = 6f,
                                                        cap = StrokeCap.Round
                                                    )
                                                    drawLine(
                                                        color = accentLine.copy(alpha = 0.62f),
                                                        start = p1,
                                                        end = p2,
                                                        strokeWidth = 2f,
                                                        cap = StrokeCap.Round
                                                    )
                                                }
                                            }
                                        }

                                        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                            color = if (nightVisionMode) android.graphics.Color.argb(220, 252, 165, 165)
                                            else android.graphics.Color.argb(230, 226, 232, 240)
                                            textSize = 23f
                                            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                                        }
                                        val subtleLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                            color = if (nightVisionMode) android.graphics.Color.argb(180, 248, 113, 113)
                                            else android.graphics.Color.argb(195, 125, 211, 252)
                                            textSize = 20f
                                            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                                        }

                                        // Visible Catalog Stars with twinkle shimmer + diffraction spikes on bright Tier-1 stars
                                        skyMap.stars.filter { it.isVisible }.forEachIndexed { sIdx, star ->
                                            val sx = star.normX * size.width
                                            val sy = star.normY * size.height
                                            val twinkleScale = 0.78f + 0.28f * (0.5f + 0.5f * sin((shimmer * PI * 2.0 + sIdx * 1.3)).toFloat())
                                            val magRadius = (5.8 - star.magnitude).toFloat().coerceIn(2.0f, 7.6f)
                                            val baseStarColor = if (nightVisionMode) Color(0xFFFCA5A5) else Color(star.spectralColorArgb)
                                            drawCircle(
                                                color = baseStarColor.copy(alpha = 0.28f * twinkleScale),
                                                radius = magRadius * 2.1f * twinkleScale,
                                                center = Offset(sx, sy)
                                            )
                                            if (star.magnitude < 1.1) {
                                                val spike = magRadius * 2.4f * twinkleScale
                                                drawLine(
                                                    color = baseStarColor.copy(alpha = 0.55f),
                                                    start = Offset(sx - spike, sy),
                                                    end = Offset(sx + spike, sy),
                                                    strokeWidth = 1.4f
                                                )
                                                drawLine(
                                                    color = baseStarColor.copy(alpha = 0.55f),
                                                    start = Offset(sx, sy - spike),
                                                    end = Offset(sx, sy + spike),
                                                    strokeWidth = 1.4f
                                                )
                                            }
                                            drawCircle(
                                                color = baseStarColor,
                                                radius = magRadius,
                                                center = Offset(sx, sy)
                                            )
                                            if (showLabels && star.magnitude <= 0.85) {
                                                drawContext.canvas.nativeCanvas.drawText(
                                                    star.name,
                                                    sx + magRadius + 6f,
                                                    sy + 5f,
                                                    subtleLabelPaint
                                                )
                                            }
                                        }

                                        // Active Meteor Shower Radiants
                                        skyMap.meteorShowers.filter { it.isRadiantUp && it.isActiveNow }.forEach { m ->
                                            val mx = m.normX * size.width
                                            val my = m.normY * size.height
                                            val radColor = if (nightVisionMode) Color(0xFFEF4444) else Color(0xFFF472B6)
                                            drawCircle(radColor.copy(alpha = 0.8f), radius = 12f, center = Offset(mx, my), style = Stroke(2.2f))
                                            drawCircle(radColor, radius = 4f, center = Offset(mx, my))
                                            if (showLabels) {
                                                drawContext.canvas.nativeCanvas.drawText("☄ ${m.name}", mx + 14f, my + 6f, subtleLabelPaint)
                                            }
                                        }

                                        // Visible Planets
                                        skyMap.planets.filter { it.isVisible }.forEach { p ->
                                            val px = p.normX * size.width
                                            val py = p.normY * size.height
                                            val pColor = if (nightVisionMode) Color(0xFFF87171) else Color(p.colorArgb)
                                            drawCircle(pColor.copy(alpha = 0.34f), radius = 15f, center = Offset(px, py))
                                            drawCircle(pColor, radius = 7f, center = Offset(px, py))
                                            if (showLabels) {
                                                drawContext.canvas.nativeCanvas.drawText("${p.symbol} ${p.name}", px + 12f, py - 6f, labelPaint)
                                            }
                                        }

                                        // Moon
                                        if (moon.moonAltitudeDeg > 0.0) {
                                            val mx = skyMap.moonNormX * size.width
                                            val my = skyMap.moonNormY * size.height
                                            val moonTone = if (nightVisionMode) Color(0xFFFCA5A5) else Color(0xFFF8FAFC)
                                            drawCircle(moonTone.copy(alpha = 0.32f), radius = 20f, center = Offset(mx, my))
                                            drawCircle(moonTone, radius = 10f, center = Offset(mx, my))
                                            if (showLabels) {
                                                drawContext.canvas.nativeCanvas.drawText("Moon", mx + 14f, my + 6f, labelPaint)
                                            }
                                        }

                                        // Sun (if above horizon)
                                        if (sun.sunAltitudeDeg > 0.0) {
                                            val sx = skyMap.sunNormX * size.width
                                            val sy = skyMap.sunNormY * size.height
                                            val sunTone = if (nightVisionMode) Color(0xFFEF4444) else SkyAmber
                                            drawCircle(sunTone.copy(alpha = 0.38f), radius = 22f, center = Offset(sx, sy))
                                            drawCircle(sunTone, radius = 10.5f, center = Offset(sx, sy))
                                            if (showLabels) {
                                                drawContext.canvas.nativeCanvas.drawText("Sun", sx + 14f, sy + 6f, labelPaint)
                                            }
                                        }

                                        // Highlight Reticle Ring on Selected Star / Planet
                                        selectedCoord?.let { (tx, ty) ->
                                            val rx = tx * size.width
                                            val ry = ty * size.height
                                            val reticlePulse = 18f + 6f * shimmer
                                            drawCircle(
                                                color = accentLine.copy(alpha = 0.85f),
                                                radius = reticlePulse,
                                                center = Offset(rx, ry),
                                                style = Stroke(width = 2.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                                            )
                                        }
                                    }

                                    // Cardinal Labels around dome edge (Sky Dome convention: N top, E left, S bottom, W right)
                                    Text("N", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (nightVisionMode) Color(0xFFEF4444) else SkyCyan, modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
                                    Text("S", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
                                    Text("E", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp))
                                    Text("W", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp))
                                }

                                Text(
                                    text = selectedSkyObject ?: if (isBn) {
                                        "যেকোনো তারা, গ্রহ বা চাঁদে ট্যাপ করে বিস্তারিত দেখুন (উপরে উত্তর, বামে পূর্ব)"
                                    } else {
                                        "Tap any star, planet, Moon or meteor radiant · Updated #$refreshNonce"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selectedSkyObject != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // VISIBLE PLANETS CARD
                    item {
                        Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(strings.visiblePlanetsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                skyMap.planets.forEach { planet ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${planet.symbol} ${planet.name} (${planet.nameBn})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${planet.magnitudeLabel} · Az ${String.format(Locale.US, "%.0f°", planet.azimuthDeg)} (${planet.directionLabel})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (planet.isVisible) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = if (planet.isVisible) {
                                                    "Alt ${String.format(Locale.US, "%.0f°", planet.altitudeDeg)}"
                                                } else if (isBn) "দিগন্তের নিচে" else "Below Horizon",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (planet != skyMap.planets.last()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    }
                                }
                            }
                        }
                    }

                    // METEOR SHOWERS CARD
                    item {
                        Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(strings.meteorShowersTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                skyMap.meteorShowers.forEach { shower ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${shower.name} (${shower.nameBn})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Peak ${shower.peakDateStr} · ZHR ${shower.zhrPerHour}/hr · ${shower.radiantConstellation}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (shower.isActiveNow) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = if (shower.isActiveNow) {
                                                    if (isBn) "সক্রিয়" else "Active"
                                                } else shower.activeWindow,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // INTERACTIVE HELIOCENTRIC SOLAR SYSTEM ORBITAL MAP
                    if (skyMap.solarSystemPlanets.isNotEmpty()) {
                        item {
                            var innerOnly by remember { mutableStateOf(false) }
                            var selectedSolarPlanet by remember(skyMap.solarSystemPlanets) {
                                mutableStateOf(skyMap.solarSystemPlanets.firstOrNull { it.id == "earth" } ?: skyMap.solarSystemPlanets.first())
                            }
                            var planetPositions by remember { mutableStateOf<Map<String, Offset>>(emptyMap()) }
                            val visibleOrbitPlanets = remember(skyMap.solarSystemPlanets, innerOnly) {
                                if (innerOnly) skyMap.solarSystemPlanets.filter { it.isInnerPlanet } else skyMap.solarSystemPlanets
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                tonalElevation = 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("solar_system_card")
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isBn) "সৌরজগৎ কক্ষপথ মানচিত্র" else "Solar System Orbital Map",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (isBn) "যেকোনো গ্রহে ট্যাপ করুন · AU দূরত্ব ও কক্ষপথ" else "Tap any planet to inspect AU distance & moons",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilterChip(
                                            selected = innerOnly,
                                            onClick = { innerOnly = !innerOnly },
                                            label = { Text(if (innerOnly) "Inner (4)" else "Full (8)") },
                                            modifier = Modifier.testTag("solar_system_scope_toggle")
                                        )
                                    }

                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(270.dp)
                                            .pointerInput(visibleOrbitPlanets) {
                                                detectTapGestures { tap ->
                                                    val hit = planetPositions.entries.minByOrNull { (_, pos) ->
                                                        hypot((tap.x - pos.x).toDouble(), (tap.y - pos.y).toDouble())
                                                    }
                                                    if (hit != null && hypot((tap.x - hit.value.x).toDouble(), (tap.y - hit.value.y).toDouble()) < 64.0) {
                                                        visibleOrbitPlanets.firstOrNull { it.id == hit.key }?.let { selectedSolarPlanet = it }
                                                    }
                                                }
                                            }
                                            .testTag("solar_system_canvas")
                                    ) {
                                        val w = size.width
                                        val h = size.height
                                        val cx = w / 2f
                                        val cy = h / 2f
                                        val maxR = minOf(w, h) * 0.45f

                                        drawRect(
                                            brush = Brush.radialGradient(
                                                colors = listOf(Color(0xFF1E1B4B), Color(0xFF090D1F), Color(0xFF030712)),
                                                center = Offset(cx, cy),
                                                radius = maxR * 1.4f
                                            ),
                                            size = Size(w, h)
                                        )

                                        // Sun core + corona
                                        drawCircle(Color(0x33FBBF24), radius = 26f, center = Offset(cx, cy))
                                        drawCircle(Color(0xFFF59E0B), radius = 14f, center = Offset(cx, cy))
                                        drawCircle(Color(0xFFFEF08A), radius = 8f, center = Offset(cx, cy))

                                        val count = visibleOrbitPlanets.size.coerceAtLeast(1)
                                        val computed = mutableMapOf<String, Offset>()
                                        val labelPaint = Paint().apply {
                                            isAntiAlias = true
                                            color = android.graphics.Color.argb(230, 226, 232, 240)
                                            textSize = 24f
                                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                        }

                                        visibleOrbitPlanets.forEachIndexed { idx, p ->
                                            val frac = (idx + 1f) / (count + 0.35f)
                                            val orbitR = maxR * (0.17f + 0.83f * frac)
                                            drawCircle(
                                                color = if (p.id == "earth") Color(0x5538BDF8) else Color(0x2894A3B8),
                                                radius = orbitR,
                                                center = Offset(cx, cy),
                                                style = Stroke(width = if (p.id == selectedSolarPlanet.id) 2.5f else 1.2f)
                                            )
                                            val rad = Math.toRadians(p.orbitalAngleDeg)
                                            val px = cx + (orbitR * cos(rad)).toFloat()
                                            val py = cy - (orbitR * sin(rad)).toFloat()
                                            computed[p.id] = Offset(px, py)

                                            val planetRadius = (5f + p.relativeSize * 6.5f).coerceIn(5.5f, 15f)
                                            val pColor = Color(p.colorArgb.toInt())
                                            if (p.hasRings) {
                                                drawOval(
                                                    color = pColor.copy(alpha = 0.65f),
                                                    topLeft = Offset(px - planetRadius * 1.75f, py - planetRadius * 0.55f),
                                                    size = Size(planetRadius * 3.5f, planetRadius * 1.1f),
                                                    style = Stroke(width = 2.4f)
                                                )
                                            }
                                            if (p.id == selectedSolarPlanet.id) {
                                                drawCircle(Color.White.copy(alpha = 0.55f), radius = planetRadius + 5f, center = Offset(px, py), style = Stroke(width = 2f))
                                            }
                                            drawCircle(pColor, radius = planetRadius, center = Offset(px, py))
                                            drawContext.canvas.nativeCanvas.drawText(
                                                p.name.take(3),
                                                px + planetRadius + 4f,
                                                py + 7f,
                                                labelPaint
                                            )
                                        }
                                        planetPositions = computed
                                    }

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(visibleOrbitPlanets, key = { it.id }) { planet ->
                                            FilterChip(
                                                selected = selectedSolarPlanet.id == planet.id,
                                                onClick = { selectedSolarPlanet = planet },
                                                label = { Text("${planet.symbol} ${if (isBn) planet.nameBn else planet.name}") }
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("solar_system_planet_info")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "${selectedSolarPlanet.symbol} ${selectedSolarPlanet.name} (${selectedSolarPlanet.nameBn})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Sun Orbit: ${String.format(Locale.US, "%.2f", selectedSolarPlanet.semiMajorAxisAu)} AU · Earth Dist: ${String.format(Locale.US, "%.2f", selectedSolarPlanet.distanceFromEarthAu)} AU · Moons: ${selectedSolarPlanet.moonsCount}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = if (isBn) selectedSolarPlanet.summaryBn else selectedSolarPlanet.summaryEn,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SUN PATH CARD
                item {
                    Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isBn) "সূর্যোদয়, সূর্যাস্ত ও গোধূলি" else "Solar Trajectory & Twilight",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                OriginBadge(DataOrigin.CALCULATED)
                            }

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(155.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val horizonY = h * 0.78f
                                val arcRadius = minOf(w * 0.42f, h * 0.65f)
                                val cx = w / 2f

                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            if (sun.isDaylight) Color(0x220284C7) else Color(0x441E1B4B),
                                            if (sun.isTwilight) Color(0x55F97316) else Color.Transparent
                                        )
                                    ),
                                    size = Size(w, horizonY)
                                )
                                drawLine(
                                    color = Color.Gray.copy(alpha = 0.5f),
                                    start = Offset(16f, horizonY),
                                    end = Offset(w - 16f, horizonY),
                                    strokeWidth = 2f
                                )
                                drawArc(
                                    color = SkyAmber.copy(alpha = 0.45f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = Offset(cx - arcRadius, horizonY - arcRadius),
                                    size = Size(arcRadius * 2, arcRadius * 2),
                                    style = Stroke(
                                        width = 5f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                    )
                                )
                                val angleRad = PI * (1.0 - sun.sunProgressFraction.toDouble())
                                val sunX = cx + (arcRadius * cos(angleRad)).toFloat()
                                val sunY = horizonY - (arcRadius * sin(angleRad)).toFloat()
                                if (sun.isDaylight) {
                                    drawCircle(SkyAmber.copy(alpha = 0.25f + 0.12f * shimmer), radius = 26f, center = Offset(sunX, sunY))
                                    drawCircle(SkyAmber, radius = 14f, center = Offset(sunX, sunY))
                                } else {
                                    drawCircle(Color(0xFF94A3B8), radius = 10f, center = Offset(cx - arcRadius, horizonY))
                                }
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                AstroStat(if (isBn) "সূর্যোদয়" else "Sunrise", GeoUtils.formatTimeString(sun.sunriseTime, prefs.timeFormat))
                                AstroStat(if (isBn) "মধ্যাহ্ন" else "Solar Noon", GeoUtils.formatTimeString(sun.solarNoonTime, prefs.timeFormat))
                                AstroStat(if (isBn) "সূর্যাস্ত" else "Sunset", GeoUtils.formatTimeString(sun.sunsetTime, prefs.timeFormat))
                            }
                            HorizontalDivider()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                AstroStat(if (isBn) "উষা" else "Civil Dawn", GeoUtils.formatTimeString(sun.civilDawnTime, prefs.timeFormat))
                                AstroStat(if (isBn) "দিনের দৈর্ঘ্য" else "Day Length", sun.dayLengthFormatted)
                                AstroStat(if (isBn) "সন্ধ্যা" else "Civil Dusk", GeoUtils.formatTimeString(sun.civilDuskTime, prefs.timeFormat))
                            }
                            HorizontalDivider()
                            Text("Golden Hour: ${sun.goldenHourMorning}  |  ${sun.goldenHourEvening}", style = MaterialTheme.typography.bodyMedium)
                            Text("Blue Hour: ${sun.blueHourMorning}  |  ${sun.blueHourEvening}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Sun Altitude: ${String.format(Locale.US, "%.1f°", sun.sunAltitudeDeg)} · Azimuth: ${String.format(Locale.US, "%.1f°", sun.sunAzimuthDeg)} · Daylight left: ${sun.remainingDaylightFormatted}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // MOON PHASE & FULL 4-PHASE CALENDAR DATES CARD
                item {
                    Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isBn) "চাঁদের দশা ও তিথি" else "Lunar Phase & Dates",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                OriginBadge(DataOrigin.CALCULATED)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Canvas(modifier = Modifier.size(92.dp)) {
                                    val r = size.minDimension / 2.2f
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    drawCircle(SkyDeepNavy, radius = r + 4f, center = center)
                                    drawCircle(Color(0xFF1E293B), radius = r, center = center)
                                    val illum = (moon.illuminationPercent / 100.0).toFloat().coerceIn(0f, 1f)
                                    val isWaxing = moon.phaseFraction <= 0.5
                                    if (illum > 0.02f) {
                                        drawArc(
                                            color = Color(0xFFF1F5F9),
                                            startAngle = if (isWaxing) -90f else 90f,
                                            sweepAngle = 180f,
                                            useCenter = true,
                                            topLeft = Offset(center.x - r, center.y - r),
                                            size = Size(r * 2f, r * 2f)
                                        )
                                        val innerWidth = r * kotlin.math.abs(1f - 2f * illum)
                                        val innerColor = if (illum >= 0.5f) Color(0xFFF1F5F9) else Color(0xFF1E293B)
                                        drawOval(
                                            color = innerColor,
                                            topLeft = Offset(center.x - innerWidth, center.y - r),
                                            size = Size(innerWidth * 2f, r * 2f)
                                        )
                                    }
                                    drawCircle(Color(0x5594A3B8), radius = r, center = center, style = Stroke(width = 2f, cap = StrokeCap.Round))
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(moon.phaseType.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("Illumination: ${String.format(Locale.US, "%.1f", moon.illuminationPercent)}%", style = MaterialTheme.typography.bodyMedium)
                                    Text("Moon Age: ${String.format(Locale.US, "%.1f", moon.moonAgeDays)} days", style = MaterialTheme.typography.bodyMedium)
                                    Text("Distance: ${moon.moonDistanceKm} km", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            HorizontalDivider()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                AstroStat(if (isBn) "চন্দ্রোদয়" else "Moonrise", GeoUtils.formatTimeString(moon.moonriseTime, prefs.timeFormat))
                                AstroStat(if (isBn) "চন্দ্রাস্ত" else "Moonset", GeoUtils.formatTimeString(moon.moonsetTime, prefs.timeFormat))
                                AstroStat(if (isBn) "উচ্চতা" else "Altitude", "${String.format(Locale.US, "%.1f°", moon.moonAltitudeDeg)}")
                            }

                            Text(
                                text = if (isBn) "আসন্ন চন্দ্র দশার তারিখ" else "Upcoming Moon Phase Dates",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (moon.upcomingPhases.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(moon.upcomingPhases) { entry ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                Text(entry.phaseName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                Text(entry.dateFormatted, style = MaterialTheme.typography.bodySmall)
                                                Text("In ${entry.daysAway}d", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // STAR DATA & SEASONAL CONSTELLATIONS CARD
                item {
                    Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isBn) "নক্ষত্রমণ্ডল ও তারার বিবরণ" else "Star Data & Visible Constellations",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            astronomy.constellations.forEach { c ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        Text(c.direction, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (c.magnitudeNote.isNotBlank()) {
                                        Text("${c.magnitudeNote} · ${c.hemisphereNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Text("Visibility: ${c.bestVisibility} · ${c.description}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (c != astronomy.constellations.last()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                }

                // SPECIAL ASTRONOMY EVENTS & REMINDERS CARD
                item {
                    Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = if (isBn) "বিশেষ জ্যোতির্বিজ্ঞান ইভেন্ট রিমাইন্ডার" else "Special Astronomy Event Reminders",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = if (isBn) {
                                    "উল্কাবৃষ্টি, গ্রহণ, বিষুব ও পূর্ণিমার আগে স্থানীয় নোটিফিকেশন পেতে রিমাইন্ডার চালু করুন।"
                                } else {
                                    "Toggle reminders on any meteor shower, equinox, solstice, or lunar event to receive 24h & 1h local notifications."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            astronomy.events.forEach { ev ->
                                val isReminded = enabledMap[ev.id] == true
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${ev.category} · ${ev.dateStr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                        Switch(
                                            checked = isReminded,
                                            onCheckedChange = { onToggleReminder(ev, it) },
                                            modifier = Modifier.testTag("astro_reminder_${ev.id}")
                                        )
                                    }
                                    Text(ev.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    TextButton(
                                        onClick = { onSendTestEventReminder(ev) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isBn) "স্কাই ইভেন্ট নোটিফিকেশন দেখুন" else "Preview Sky Event Notification")
                                    }
                                }
                                if (ev != astronomy.events.last()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AstroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
