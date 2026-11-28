package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
    LaunchedEffect(Unit) { onRefresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$cityName · ${if (isBn) strings.starMapTitle else stringResource(R.string.title_astronomy)}") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    .widthIn(max = 720.dp),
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
                                            .pointerInput(skyMap) {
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
                                                    val pDist = nearestPlanet?.let { hypot(it.normX * w - tap.x, it.normY * h - tap.y) } ?: Float.MAX_VALUE
                                                    val sDist = nearestStar?.let { hypot(it.normX * w - tap.x, it.normY * h - tap.y) } ?: Float.MAX_VALUE
                                                    selectedSkyObject = when {
                                                        pDist < 54f && pDist <= sDist && nearestPlanet != null ->
                                                            "${nearestPlanet.symbol} ${nearestPlanet.name} (${nearestPlanet.nameBn}) · Alt ${String.format(Locale.US, "%.0f°", nearestPlanet.altitudeDeg)} ${nearestPlanet.directionLabel}"
                                                        sDist < 54f && nearestStar != null ->
                                                            "★ ${nearestStar.name} (${nearestStar.constellation}) · Mag ${nearestStar.magnitude} · Alt ${String.format(Locale.US, "%.0f°", nearestStar.altitudeDeg)}"
                                                        else -> null
                                                    }
                                                }
                                            }
                                    ) {
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val horizonR = size.minDimension * 0.45f

                                        // Deep celestial dome background
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(Color(0xFF0A1633), Color(0xFF040919), Color(0xFF02040D)),
                                                center = Offset(cx, cy),
                                                radius = horizonR * 1.12f
                                            ),
                                            radius = horizonR,
                                            center = Offset(cx, cy)
                                        )
                                        // Altitude rings (30°, 60°, Horizon 0°)
                                        drawCircle(Color(0x3364748B), radius = horizonR, center = Offset(cx, cy), style = Stroke(2f))
                                        drawCircle(Color(0x2264748B), radius = horizonR * 0.66f, center = Offset(cx, cy), style = Stroke(1.2f))
                                        drawCircle(Color(0x2264748B), radius = horizonR * 0.33f, center = Offset(cx, cy), style = Stroke(1.2f))
                                        // N-S / E-W crosshairs
                                        drawLine(Color(0x2264748B), Offset(cx, cy - horizonR), Offset(cx, cy + horizonR), strokeWidth = 1f)
                                        drawLine(Color(0x2264748B), Offset(cx - horizonR, cy), Offset(cx + horizonR, cy), strokeWidth = 1f)

                                        val starMap = skyMap.stars.associateBy { it.id }

                                        // Constellation Lines (only when both endpoints are above horizon)
                                        skyMap.constellationLines.forEach { seg ->
                                            val from = starMap[seg.fromStarId]
                                            val to = starMap[seg.toStarId]
                                            if (from != null && to != null && from.isVisible && to.isVisible) {
                                                drawLine(
                                                    color = SkyCyan.copy(alpha = 0.42f),
                                                    start = Offset(from.normX * size.width, from.normY * size.height),
                                                    end = Offset(to.normX * size.width, to.normY * size.height),
                                                    strokeWidth = 2f
                                                )
                                            }
                                        }

                                        // Visible Catalog Stars
                                        skyMap.stars.filter { it.isVisible }.forEach { star ->
                                            val sx = star.normX * size.width
                                            val sy = star.normY * size.height
                                            val magRadius = (5.8 - star.magnitude).toFloat().coerceIn(2.0f, 7.5f)
                                            drawCircle(
                                                color = Color(star.spectralColorArgb).copy(alpha = 0.25f),
                                                radius = magRadius * 1.9f,
                                                center = Offset(sx, sy)
                                            )
                                            drawCircle(
                                                color = Color(star.spectralColorArgb),
                                                radius = magRadius,
                                                center = Offset(sx, sy)
                                            )
                                        }

                                        // Active Meteor Shower Radiants
                                        skyMap.meteorShowers.filter { it.isRadiantUp && it.isActiveNow }.forEach { m ->
                                            val mx = m.normX * size.width
                                            val my = m.normY * size.height
                                            drawCircle(Color(0xFFF472B6), radius = 10f, center = Offset(mx, my), style = Stroke(2f))
                                            drawCircle(Color(0xFFF472B6), radius = 3.5f, center = Offset(mx, my))
                                        }

                                        // Visible Planets
                                        skyMap.planets.filter { it.isVisible }.forEach { p ->
                                            val px = p.normX * size.width
                                            val py = p.normY * size.height
                                            drawCircle(Color(p.colorArgb).copy(alpha = 0.3f), radius = 13f, center = Offset(px, py))
                                            drawCircle(Color(p.colorArgb), radius = 6.5f, center = Offset(px, py))
                                        }

                                        // Moon
                                        if (moon.moonAltitudeDeg > 0.0) {
                                            val mx = skyMap.moonNormX * size.width
                                            val my = skyMap.moonNormY * size.height
                                            drawCircle(Color(0x55F8FAFC), radius = 18f, center = Offset(mx, my))
                                            drawCircle(Color(0xFFF8FAFC), radius = 9.5f, center = Offset(mx, my))
                                        }

                                        // Sun (if above horizon)
                                        if (sun.sunAltitudeDeg > 0.0) {
                                            val sx = skyMap.sunNormX * size.width
                                            val sy = skyMap.sunNormY * size.height
                                            drawCircle(SkyAmber.copy(alpha = 0.35f), radius = 20f, center = Offset(sx, sy))
                                            drawCircle(SkyAmber, radius = 10f, center = Offset(sx, sy))
                                        }
                                    }

                                    // Cardinal Labels around dome edge (Sky Dome convention: N top, E left, S bottom, W right)
                                    Text("N", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SkyCyan, modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
                                    Text("S", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
                                    Text("E", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp))
                                    Text("W", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp))
                                }

                                Text(
                                    text = selectedSkyObject ?: if (isBn) {
                                        "যেকোনো তারা বা গ্রহে ট্যাপ করে বিস্তারিত দেখুন (উপরে উত্তর, বামে পূর্ব)"
                                    } else {
                                        "Tap any star or planet in the dome to inspect · Zenith at center"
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
