package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProviderRegistry
import com.example.domain.calc.GeoUtils
import com.example.domain.model.ProviderComparisonEntry
import com.example.domain.model.ProviderPingResult
import com.example.domain.model.UserPreferences
import com.example.ui.UiState
import com.example.ui.theme.SeverityHigh
import com.example.ui.theme.SeverityLow
import com.example.ui.theme.SeverityModerate
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderComparisonScreen(
    comparisonState: UiState<List<ProviderComparisonEntry>>,
    pingResultsState: UiState<List<ProviderPingResult>>,
    cityName: String,
    prefs: UserPreferences,
    onRefresh: () -> Unit,
    onRunPingTest: () -> Unit,
    onToggleCombineApis: (Boolean) -> Unit,
    onOpenApiManager: () -> Unit = {},
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (comparisonState is UiState.Idle) onRefresh()
    }

    var tabIndex by remember { mutableIntStateOf(0) }
    val registry = remember(prefs.personalKeys) { ProviderRegistry.catalog(prefs.personalKeys) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$cityName · Data Sources & Ping") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenApiManager,
                        modifier = Modifier.size(48.dp).testTag("providers_open_api_manager")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "API & Provider Input Manager")
                    }
                    IconButton(
                        onClick = {
                            if (tabIndex == 2) onRunPingTest() else onRefresh()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh comparison or ping test")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quick Combine Weather APIs Fusion Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Combine Weather APIs (Ensemble Fusion)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (prefs.combineWeatherApis) "Active: blending online weather sources for consensus accuracy"
                            else "Optional: blend Open-Meteo, MET Norway & configured APIs",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Switch(
                        checked = prefs.combineWeatherApis,
                        onCheckedChange = onToggleCombineApis,
                        modifier = Modifier.testTag("providers_combine_switch")
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3)
                ) { Text("Compare", maxLines = 1) }
                SegmentedButton(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3)
                ) { Text("Catalog (${registry.size})", maxLines = 1) }
                SegmentedButton(
                    selected = tabIndex == 2,
                    onClick = {
                        tabIndex = 2
                        if (pingResultsState is UiState.Idle) onRunPingTest()
                    },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    modifier = Modifier.testTag("tab_api_ping")
                ) { Text("API Ping", maxLines = 1) }
            }

            when (tabIndex) {
                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        Button(
                            onClick = onRunPingTest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("run_api_ping_button")
                        ) {
                            Icon(Icons.Default.NetworkPing, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Run All-API Ping Test (Weather, Maps, Alerts, Space, News & AI)")
                        }
                        when (pingResultsState) {
                            is UiState.Loading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator()
                                        Text("Pinging all meteorological, map, disaster, space, news & AI APIs...")
                                    }
                                }
                            }
                            is UiState.Success -> {
                                val results = pingResultsState.data
                                val reachable = results.filter { it.reachable }
                                val avgLatency = if (reachable.isNotEmpty()) reachable.map { it.latencyMs }.average().toLong() else 0L
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.fillMaxWidth().testTag("api_ping_summary_card")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Reachable: ${reachable.size}/${results.size} endpoints",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Avg ${avgLatency} ms",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    items(results) { p ->
                                        val ok = p.reachable
                                        val badgeColor = when {
                                            ok && p.latencyMs < 500 -> SeverityLow
                                            ok -> SeverityModerate
                                            p.note.contains("optional", ignoreCase = true) -> MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> SeverityHigh
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            tonalElevation = 2.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(p.providerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    Text(p.endpoint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                                    Text(p.note, style = MaterialTheme.typography.bodySmall)
                                                }
                                                Surface(
                                                    color = badgeColor.copy(alpha = 0.18f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = if (ok) "${p.latencyMs} ms · HTTP ${p.statusCode ?: 200}" else if (p.statusCode != null) "HTTP ${p.statusCode}" else "Unconfigured / Offline",
                                                        color = badgeColor,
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
                            else -> {
                                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text("Tap Run Live HTTP Ping Test to measure latency and status across weather, radar & hazard feeds.")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(registry) { entry ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(entry.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Surface(
                                            color = (if (entry.isLiveAvailable) SeverityLow else SeverityModerate).copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = entry.availabilityStatus,
                                                color = if (entry.isLiveAvailable) SeverityLow else SeverityModerate,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text("${entry.category.label} · ${entry.supportedCountries}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(entry.supportedFeatures, style = MaterialTheme.typography.bodyMedium)
                                    Text("Auth: ${entry.authRequirement} · Attribution: ${entry.licenseAttribution}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                else -> {
                    when (comparisonState) {
                        is UiState.Loading, UiState.Idle -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(10.dp))
                                Text("Querying all 7 weather providers...")
                            }
                        }
                        is UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(comparisonState.message)
                            }
                        }
                        is UiState.Success -> {
                            val entries = comparisonState.data
                            val onlineTemps = entries.mapNotNull { it.temperatureC }
                            val meanTempC = if (onlineTemps.isNotEmpty()) onlineTemps.average() else null
                            val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

                            LazyColumn(
                                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (meanTempC != null && onlineTemps.size >= 2) {
                                    item {
                                        val spread = (onlineTemps.max() - onlineTemps.min()).coerceAtLeast(0.0)
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    "Consensus Mean: ${GeoUtils.formatTemperature(meanTempC, prefs.temperatureUnit)} (${onlineTemps.size} live APIs)",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "Cross-API Temperature Spread: ${String.format(Locale.US, "%.1f", spread)}°C",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }
                                }

                                items(entries) { e ->
                                    val isOnline = e.status == "Online"
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        tonalElevation = 2.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(e.providerId.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Surface(
                                                    color = (if (isOnline) SeverityLow else SeverityModerate).copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = e.status + (e.responseTimeMs?.let { " · ${it}ms" } ?: ""),
                                                        color = if (isOnline) SeverityLow else SeverityModerate,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }

                                            if (isOnline) {
                                                val deltaStr = if (meanTempC != null && e.temperatureC != null) {
                                                    val diff = e.temperatureC - meanTempC
                                                    val sign = if (diff >= 0) "+" else "-"
                                                    " (${sign}${String.format(Locale.US, "%.1f", abs(diff))}° vs mean)"
                                                } else ""
                                                Text(
                                                    text = "Temp: ${GeoUtils.formatTemperature(e.temperatureC, prefs.temperatureUnit)}$deltaStr · Feels ${GeoUtils.formatTemperature(e.feelsLikeC, prefs.temperatureUnit)} · ${e.conditionLabel ?: "N/A"}",
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Rain Prob: ${e.rainProbabilityPercent?.let { "$it%" } ?: "N/A"} · Precip: ${GeoUtils.formatPrecipitation(e.precipitationMm, prefs.precipitationUnit)}",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Text(
                                                    text = "Wind: ${GeoUtils.formatWind(e.windSpeedKmh, prefs.windUnit)} · RH: ${e.humidityPercent?.let { "$it%" } ?: "N/A"} · Pressure: ${GeoUtils.formatPressure(e.pressureHpa, prefs.pressureUnit)} · UV: ${e.uvIndex?.toString() ?: "N/A"}",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                e.fetchedEpochMs?.let {
                                                    Text("Timestamp: ${GeoUtils.formatTimeString(fmt.format(Date(it)).take(5), prefs.timeFormat)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            } else {
                                                Text(
                                                    text = e.error ?: "Provider not configured",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
