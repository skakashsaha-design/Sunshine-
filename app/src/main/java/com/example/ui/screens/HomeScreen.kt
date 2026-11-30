package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.domain.calc.GeoUtils
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.UiState
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.components.InteractiveTempPrecipChart
import com.example.ui.components.OriginBadge
import com.example.ui.components.SeverityChip
import com.example.ui.components.SkyPulseLogo
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    weatherState: UiState<WeatherBundle>,
    aqiState: UiState<AirQualityData>,
    astronomy: AstronomySnapshot?,
    alertsState: UiState<AlertsAndDisastersBundle>,
    savedLocations: List<SavedLocation>,
    activeLocation: SavedLocation?,
    prefs: UserPreferences,
    onRefresh: () -> Unit,
    onSelectLocation: (SavedLocation) -> Unit,
    onRequestGps: () -> Unit,
    onOpenLocations: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenForecast: () -> Unit,
    onSelectHour: (HourlyForecast) -> Unit,
    onOpenAqi: () -> Unit,
    onOpenAstronomy: () -> Unit,
    onOpenAlerts: () -> Unit,
    onSelectAlert: (WeatherAlert) -> Unit,
    onOpenTripPlanner: () -> Unit = {},
    onOpenDisasterTips: () -> Unit = {},
    onOpenEmergencyNumbers: () -> Unit = {},
    onOpenLifestyleHealth: () -> Unit = {},
    onOpenGarden: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    modifier: Modifier = Modifier,
    onOpenNotes: () -> Unit = {},
    onOpenClockTools: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isBn = prefs.language == AppLanguage.BENGALI
    var locationMenuOpen by remember { mutableStateOf(false) }
    var aiAnalysisExpanded by remember { mutableStateOf(false) }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) onRequestGps()
    }

    val headerTint = LocalContentColor.current
    val cardBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
    val cardFg = MaterialTheme.colorScheme.onSurface
    val cardSubFg = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("home_feed_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Location & Action Row (Guaranteed High-Contrast on Sky Backdrop)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { locationMenuOpen = true }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("home_location_selector"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SkyPulseLogo(size = 28.dp)
                            val flag = GeoUtils.countryCodeToFlagEmoji(activeLocation?.countryCode)
                            Text(
                                text = listOfNotNull(flag.takeIf { it.isNotBlank() }, activeLocation?.name ?: "Select City").joinToString(" "),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = headerTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Switch location",
                                tint = headerTint
                            )
                        }

                        DropdownMenu(
                            expanded = locationMenuOpen,
                            onDismissRequest = { locationMenuOpen = false }
                        ) {
                            savedLocations.forEach { loc ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${GeoUtils.countryCodeToFlagEmoji(loc.countryCode)} ${loc.name}")
                                    },
                                    onClick = {
                                        locationMenuOpen = false
                                        onSelectLocation(loc)
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.title_locations)) },
                                leadingIcon = { Icon(Icons.Default.EditLocationAlt, contentDescription = null) },
                                onClick = {
                                    locationMenuOpen = false
                                    onOpenLocations()
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = {
                                gpsPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier.testTag("home_gps_button")
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = stringResource(R.string.use_gps), tint = headerTint)
                        }
                        IconButton(
                            onClick = onOpenLocations,
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search locations", tint = headerTint)
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("home_refresh_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh), tint = headerTint)
                        }
                    }
                }
            }

            when (weatherState) {
                is UiState.Loading, UiState.Idle -> {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = cardBg,
                            contentColor = cardFg
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text("Syncing meteorological telemetry...", style = MaterialTheme.typography.bodyMedium, color = cardFg)
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Weather Unavailable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(weatherState.message, style = MaterialTheme.typography.bodyMedium)
                                Button(onClick = onRefresh) { Text("Retry") }
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val bundle = weatherState.data
                    val cur = bundle.current
                    val today = bundle.daily.firstOrNull()
                    val timeFmtRaw = SimpleDateFormat("HH:mm", Locale.US).format(Date(bundle.lastUpdatedEpochMs))
                    val timeFmt = GeoUtils.formatTimeString(timeFmtRaw, prefs.timeFormat)

                    // Status & Provider Transparency Strip
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val statusBg = if (bundle.isOfflineCache) SeverityModerate else SeverityLow
                                Surface(
                                    color = statusBg.copy(alpha = 0.24f),
                                    contentColor = statusBg,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (bundle.isOfflineCache) stringResource(R.string.status_offline) else stringResource(R.string.status_online),
                                        color = statusBg,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (bundle.isCombinedEnsemble) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "COMBINED APIS",
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${bundle.activeProvider.displayName} · ${stringResource(R.string.status_last_updated, timeFmt)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = headerTint.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (bundle.isCombinedEnsemble && !bundle.combinedSourcesSummary.isNullOrBlank()) {
                                Surface(
                                    color = cardBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = bundle.combinedSourcesSummary,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            if (bundle.usedFallback && bundle.fallbackReason != null) {
                                Surface(
                                    color = cardBg,
                                    contentColor = SeverityModerate,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.status_fallback_used, "${bundle.activeProvider.displayName} (${bundle.fallbackReason})"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cardFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Hero Current Weather Card (Tappable -> Detailed Weather)
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onOpenDetail)
                                .testTag("home_hero_card"),
                            color = cardBg,
                            contentColor = cardFg,
                            tonalElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    OriginBadge(origin = cur.origin)
                                    Text(
                                        text = GeoUtils.formatTemperature(cur.temperatureC, prefs.temperatureUnit),
                                        style = MaterialTheme.typography.displayLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = cardFg
                                    )
                                    Text(
                                        text = strings.conditionLabel(cur.condition, cur.conditionLabel),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = cardFg
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.feels_like,
                                            GeoUtils.formatTemperature(cur.feelsLikeC, prefs.temperatureUnit)
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cardSubFg
                                    )
                                    if (today != null) {
                                        Text(
                                            text = stringResource(
                                                R.string.high_low,
                                                GeoUtils.formatTemperature(today.tempMaxC, prefs.temperatureUnit),
                                                GeoUtils.formatTemperature(today.tempMinC, prefs.temperatureUnit)
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tap for 30+ telemetry parameters →",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                AnimatedWeatherIcon(
                                    condition = cur.condition,
                                    isDay = cur.isDay,
                                    animationLevel = prefs.animationLevel,
                                    size = 94.dp,
                                    iconPack = prefs.iconPack
                                )
                            }
                        }
                    }

                    // Active Alert / BWOT / Worldwide Banner
                    val alertsBundle = (alertsState as? UiState.Success)?.data
                    val topAlert = alertsBundle?.alerts?.firstOrNull()
                    if (topAlert != null) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectAlert(topAlert) }
                                    .testTag("home_alert_banner"),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                tonalElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = "Alert", tint = SeverityExtreme)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            SeverityChip(topAlert.severity)
                                            OriginBadge(topAlert.origin)
                                        }
                                        Text(
                                            text = topAlert.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${topAlert.sourceName} · Tap for details",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Open alert")
                                }
                            }
                        }
                    }

                    // Hourly Outlook Strip
                    if (bundle.hourly.isNotEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = cardBg,
                                contentColor = cardFg
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.hourly_outlook),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = cardFg
                                        )
                                        TextButton(onClick = onOpenForecast) {
                                            Text(stringResource(R.string.view_all))
                                        }
                                    }
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(bundle.hourly.take(24)) { hour ->
                                            Surface(
                                                modifier = Modifier
                                                    .width(74.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { onSelectHour(hour) },
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = GeoUtils.formatTimeString(hour.isoTime.substringAfter("T", "").take(5), prefs.timeFormat),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    AnimatedWeatherIcon(
                                                        condition = hour.condition,
                                                        isDay = hour.isDay,
                                                        animationLevel = AnimationLevel.OFF,
                                                        size = 30.dp,
                                                        iconPack = prefs.iconPack
                                                    )
                                                    Text(
                                                        text = GeoUtils.formatTemperature(hour.temperatureC, prefs.temperatureUnit, false),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = cardFg
                                                    )
                                                    val prob = hour.precipitationProbabilityPercent
                                                    Text(
                                                        text = if (prob != null && prob > 0) "$prob%" else "",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (prefs.language == AppLanguage.BENGALI) {
                                                "তাপমাত্রা ও বৃষ্টির সম্ভাবনা গ্রাফ"
                                            } else {
                                                "24h Temperature & Rain Probability"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = cardFg
                                        )
                                        Icon(
                                            Icons.Default.ShowChart,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    InteractiveTempPrecipChart(
                                        hourly = bundle.hourly,
                                        temperatureUnit = prefs.temperatureUnit,
                                        timeFormat = prefs.timeFormat,
                                        modifier = Modifier.testTag("home_hourly_dual_chart")
                                    )
                                }
                            }
                        }
                    }

                    // Today AI Analysis Card (Multi-Phase + Comfort Indexes + Action Advice)
                    item {
                        val ai = bundle.todayAiAnalysis
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { aiAnalysisExpanded = !aiAnalysisExpanded }
                                .testTag("home_today_ai_card"),
                            color = cardBg,
                            contentColor = cardFg
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = "Today AI Analysis",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = cardFg
                                        )
                                    }
                                    Icon(
                                        if (aiAnalysisExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Expand AI analysis",
                                        tint = cardSubFg
                                    )
                                }

                                if (ai != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ai.headline,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ) {
                                            Text(
                                                text = "Comfort ${ai.comfortScore}/100",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Text(text = ai.executiveSummary, style = MaterialTheme.typography.bodyMedium, color = cardFg)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ai.comfortBreakdown.take(4).forEach { item ->
                                            ComfortPill(item.label, item.score, Modifier.weight(1f))
                                        }
                                    }

                                    if (aiAnalysisExpanded) {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Text("Daypart Breakdown", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        ai.phases.forEach { p ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(Modifier.padding(10.dp)) {
                                                    Text(
                                                        "${p.phaseName} (${p.timeWindow}) · ${p.tempRangeLabel} · Rain ${p.rainRiskPercent}%",
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                    Text(p.summary, style = MaterialTheme.typography.bodyMedium)
                                                }
                                            }
                                        }
                                        if (ai.keyTriggers.isNotEmpty()) {
                                            Text("Key Atmospheric Triggers", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            ai.keyTriggers.forEach { trigger ->
                                                Text("• $trigger", style = MaterialTheme.typography.bodyMedium, color = cardFg)
                                            }
                                        }
                                        if (ai.wardrobeAndHealthTips.isNotEmpty()) {
                                            Text("Wardrobe & Health Plan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            ai.wardrobeAndHealthTips.forEach { tip ->
                                                Text("✓ $tip", style = MaterialTheme.typography.bodyMedium, color = cardFg)
                                            }
                                        }
                                        Text(
                                            text = ai.atmosphericSignals,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cardSubFg
                                        )
                                    }
                                } else {
                                    bundle.summaryLines.forEach { line ->
                                        Text(text = "• $line", style = MaterialTheme.typography.bodyMedium, color = cardFg)
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = stringResource(R.string.daily_advisor),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    bundle.dailyAdvisorLines.take(3).forEach { tip ->
                                        Text(text = "• $tip", style = MaterialTheme.typography.bodyMedium, color = cardFg)
                                    }
                                }
                            }
                        }
                    }

                    // Quick Trip & Event Host Planner Entry Card
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onOpenTripPlanner)
                                .testTag("home_trip_planner_card"),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.EventAvailable, contentDescription = null)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Trip & Event Host Planner",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Check whether any upcoming date is safe to host an event or travel →",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = "Open Trip Planner")
                            }
                        }
                    }

                    // Essential 2x2 Quick Metric Cards (Rain, AQI, Wind, Sunrise/Sunset)
                    item {
                        val aqiData = (aqiState as? UiState.Success)?.data
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HomeMetricTile(
                                    title = stringResource(R.string.rain_probability),
                                    value = cur.rainProbabilityPercent?.let { "$it%" } ?: "N/A",
                                    subtitle = cur.precipitationMm?.let { "${GeoUtils.formatPrecipitation(it, prefs.precipitationUnit)} now" } ?: "Tap for forecast",
                                    icon = Icons.Default.WaterDrop,
                                    onClick = onOpenForecast,
                                    modifier = Modifier.weight(1f)
                                )
                                val aqiPrimary = if (prefs.aqiScale == AqiScalePreference.EU_EAQI) aqiData?.europeanAqi else aqiData?.usAqi
                                val aqiTitle = if (prefs.aqiScale == AqiScalePreference.EU_EAQI) "Air Quality (EU)" else stringResource(R.string.air_quality)
                                HomeMetricTile(
                                    title = aqiTitle,
                                    value = aqiPrimary?.toString() ?: "N/A",
                                    subtitle = aqiData?.category?.label ?: "Tap for pollutants",
                                    icon = Icons.Default.Air,
                                    accentColor = aqiData?.usAqi?.let { aqiColor(it) },
                                    onClick = onOpenAqi,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HomeMetricTile(
                                    title = stringResource(R.string.wind),
                                    value = GeoUtils.formatWind(cur.windSpeedKmh, prefs.windUnit),
                                    subtitle = "From ${GeoUtils.compassDirection(cur.windDirectionDeg)} · Gust ${GeoUtils.formatWind(cur.windGustKmh, prefs.windUnit)}",
                                    icon = Icons.Default.Explore,
                                    onClick = onOpenDetail,
                                    modifier = Modifier.weight(1f)
                                )
                                HomeMetricTile(
                                    title = stringResource(R.string.sunrise_sunset),
                                    value = GeoUtils.formatTimeString(astronomy?.sun?.sunriseTime, prefs.timeFormat),
                                    subtitle = "Set ${GeoUtils.formatTimeString(astronomy?.sun?.sunsetTime, prefs.timeFormat)} · ${astronomy?.moon?.phaseType?.label ?: ""}",
                                    icon = Icons.Default.WbTwilight,
                                    onClick = onOpenAstronomy,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Safety, Emergency & Lifestyle Quick Dock
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_safety_quick_dock"),
                            shape = RoundedCornerShape(18.dp),
                            color = cardBg,
                            contentColor = cardFg
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenDisasterTips,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_tips"),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Tips & SOS", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                FilledTonalButton(
                                    onClick = onOpenEmergencyNumbers,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_emergency"),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.LocalHospital, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("SOS Dial", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                FilledTonalButton(
                                    onClick = onOpenLifestyleHealth,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_lifestyle"),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "নিরাপত্তা" else "Safety Radar", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // Garden, English+Bangla Calendar & Star Map Quick Access Row
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_lifestyle_tools_dock"),
                            shape = RoundedCornerShape(18.dp),
                            color = cardBg,
                            contentColor = cardFg
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onOpenGarden,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_garden"),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "বাগান" else "Garden", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenCalendar,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_calendar"),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "বাংলা পঞ্জিকা" else "Calendar", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenAstronomy,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_starmap"),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.NightsStay, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "তারার আকাশ" else "Star Map", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onOpenNotes,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_notes"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "নোট ও লগ" else "Notes", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenClockTools,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_clock_tools"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "ঘড়ি ও অ্যালার্ম" else "Clock & Alarm", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    // Local Ground Station Observation Card (when nearby METAR reported)
                    bundle.localObservation?.let { obs ->
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(onClick = onOpenDetail)
                                    .testTag("home_local_observation_card"),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.90f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Sensors, contentDescription = "Local station observation")
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OriginBadge(DataOrigin.OBSERVED)
                                            Text(
                                                text = "Station ${obs.stationIcao} (${obs.distanceKm.roundToInt()} km)",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "Observed ${GeoUtils.formatTemperature(obs.tempC, prefs.temperatureUnit)} · Wind ${GeoUtils.formatWind(obs.windSpeedKmh, prefs.windUnit)} · ${obs.weatherText}${if (bundle.nearbyObservations.size > 1) " (+${bundle.nearbyObservations.size - 1} stations)" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val body = formatObservationShareText(bundle.location.name, obs, prefs)
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Local Observation: ${obs.stationIcao} (${bundle.location.name})")
                                                putExtra(Intent.EXTRA_TEXT, body)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(shareIntent, strings.shareObservationLabel)) }
                                        },
                                        modifier = Modifier.size(48.dp).testTag("home_share_local_observation_btn")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = strings.shareObservationLabel)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = "View station telemetry")
                                }
                            }
                        }
                    }

                    // Selected Useful Metrics Bar + Full Telemetry Link
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onOpenDetail),
                            color = cardBg,
                            contentColor = cardFg
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.detailed_metrics),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cardFg
                                    )
                                    Text(
                                        text = "UV ${cur.uvIndex?.roundToInt() ?: "N/A"} · RH ${cur.humidityPercent?.let { "$it%" } ?: "N/A"} · ${GeoUtils.formatPressure(cur.pressureHpa, prefs.pressureUnit)} · Comfort ${bundle.insights.outdoorComfortScore}/100",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cardSubFg
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = "Open full telemetry", tint = cardSubFg)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComfortPill(label: String, score: Int, modifier: Modifier = Modifier) {
    val pillColor = when {
        score >= 75 -> SeverityLow
        score >= 50 -> SeverityModerate
        else -> SeverityHigh
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = pillColor.copy(alpha = 0.16f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$score%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = pillColor)
        }
    }
}

@Composable
private fun HomeMetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val cardFg = MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        contentColor = cardFg
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = title, tint = accentColor ?: MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor ?: cardFg
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun aqiColor(usAqi: Int): Color = when {
    usAqi <= 50 -> AqiGood
    usAqi <= 100 -> AqiModerate
    usAqi <= 150 -> AqiSensitive
    usAqi <= 200 -> AqiUnhealthy
    usAqi <= 300 -> AqiVeryUnhealthy
    else -> AqiHazardous
}
