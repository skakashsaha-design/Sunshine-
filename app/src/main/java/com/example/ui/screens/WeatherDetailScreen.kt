package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.calc.GeoUtils
import com.example.domain.calc.MetricGlossary
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.components.OriginBadge
import java.util.Locale
import kotlin.math.roundToInt

private data class TelemetryItem(
    val glossaryKey: String?,
    val label: String,
    val value: String,
    val detail: String,
    val origin: DataOrigin
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherDetailScreen(
    bundle: WeatherBundle,
    prefs: UserPreferences,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isBn = prefs.language == AppLanguage.BENGALI
    val cur = bundle.current
    val ins = bundle.insights
    val beaufort = GeoUtils.beaufortScale(cur.windSpeedKmh)
    var activeGlossary by remember { mutableStateOf<MetricGlossaryEntry?>(null) }
    var showSourceTrace by remember { mutableStateOf(false) }

    val rows = listOf(
        TelemetryItem("temperature", if (isBn) "তাপমাত্রা" else "Temperature", GeoUtils.formatTemperature(cur.temperatureC, prefs.temperatureUnit), strings.conditionLabel(cur.condition, cur.conditionLabel), cur.origin),
        TelemetryItem("feels_like", if (isBn) "অনুভূত তাপমাত্রা" else "Feels Like", GeoUtils.formatTemperature(cur.feelsLikeC, prefs.temperatureUnit), ins.feelsLikeExplanation, cur.origin),
        TelemetryItem("feels_like", if (isBn) "তাপ সূচক (Heat Index)" else "Heat Index", GeoUtils.formatTemperature(cur.heatIndexC, prefs.temperatureUnit), if (isBn) "আর্দ্রতা-ভিত্তিক অনুভূত তাপ" else "Rothfusz apparent heat", DataOrigin.CALCULATED),
        TelemetryItem("feels_like", if (isBn) "শীতল বাতাস সূচক (Wind Chill)" else "Wind Chill", GeoUtils.formatTemperature(cur.windChillC, prefs.temperatureUnit), if (isBn) "বাতাসজনিত ঠান্ডার মাত্রা" else "NWS cold wind index", DataOrigin.CALCULATED),
        TelemetryItem("humidity", if (isBn) "আর্দ্রতা (Humidity)" else "Humidity", cur.humidityPercent?.let { "$it%" } ?: "N/A", ins.humidityComfort, cur.origin),
        TelemetryItem("dew_point", if (isBn) "শিশিরাঙ্ক (Dew Point)" else "Dew Point", GeoUtils.formatTemperature(cur.dewPointC, prefs.temperatureUnit), ins.dewPointComfort, cur.origin),
        TelemetryItem("wet_bulb", if (isBn) "ওয়েট-বাল্ব তাপমাত্রা" else "Wet-Bulb Temperature", GeoUtils.formatTemperature(cur.wetBulbTempC, prefs.temperatureUnit), if (isBn) "বাষ্পীভবন শীতলকরণ সীমা" else "Evaporative cooling threshold", DataOrigin.CALCULATED),
        TelemetryItem("pressure", if (isBn) "সমুদ্রপৃষ্ঠের বায়ুচাপ (MSL)" else "Sea-Level Pressure (MSL)", GeoUtils.formatPressure(cur.pressureHpa, prefs.pressureUnit), ins.pressureAnalysis, cur.origin),
        TelemetryItem("pressure", if (isBn) "ভূপৃষ্ঠের বায়ুচাপ" else "Surface Pressure", GeoUtils.formatPressure(cur.surfacePressureHpa, prefs.pressureUnit), if (isBn) "স্থানীয় উচ্চতায় বায়ুমণ্ডলীয় চাপ" else "Local elevation atmospheric column pressure", cur.origin),
        TelemetryItem(null, if (isBn) "বাষ্প চাপ ঘাটতি (VPD)" else "Vapor Pressure Deficit (VPD)", cur.vaporPressureDeficitKpa?.let { String.format(Locale.US, "%.2f kPa", it) } ?: "N/A", if (isBn) "বায়ুর শুষ্কতা ও উদ্ভিদ প্রস্বেদন" else "Atmospheric drying potential (0.4–1.6 kPa balanced)", cur.origin),
        TelemetryItem(null, if (isBn) "বাষ্পীভবন হার (ET0)" else "Evapotranspiration (ET0)", cur.evapotranspirationMm?.let { String.format(Locale.US, "%.2f mm", it) } ?: "N/A", if (isBn) "মাটি ও গাছ থেকে পানির ক্ষতি" else "FAO Penman-Monteith moisture loss rate", cur.origin),
        TelemetryItem(
            "wind_direction",
            if (isBn) "বাতাসের গতি ও দিক" else "Wind Speed & Direction",
            "${GeoUtils.formatWind(cur.windSpeedKmh, prefs.windUnit)} · ${if (isBn) "দিক" else "From"} ${GeoUtils.compassDirection(cur.windDirectionDeg)} (${cur.windDirectionDeg ?: "--"}°)",
            "Beaufort ${beaufort.first} (${beaufort.second})",
            cur.origin
        ),
        TelemetryItem("wind_direction", if (isBn) "দমকা বাতাস (Gusts)" else "Wind Gusts", GeoUtils.formatWind(cur.windGustKmh, prefs.windUnit), ins.cycloneWindRisk ?: ins.stormTrend, cur.origin),
        TelemetryItem("visibility", if (isBn) "দৃশ্যমানতা (Visibility)" else "Visibility", GeoUtils.formatVisibility(cur.visibilityKm, prefs.visibilityUnit), ins.visibilityRisk, cur.origin),
        TelemetryItem(null, if (isBn) "মোট মেঘাচ্ছন্নতা" else "Cloud Cover (Total)", cur.cloudCoverPercent?.let { "$it%" } ?: "N/A", if (isBn) "আকাশের মেঘের আবরণ" else "Sky opacity", cur.origin),
        TelemetryItem(null, if (isBn) "মেঘের স্তর (নিম্ন / মধ্য / উচ্চ)" else "Cloud Layers (L / M / H)", listOf(cur.cloudLowPercent, cur.cloudMidPercent, cur.cloudHighPercent).joinToString(" / ") { it?.let { v -> "$v%" } ?: "N/A" }, if (isBn) "স্তরভিত্তিক মেঘ" else "Low / Mid / High altitude clouds", cur.origin),
        TelemetryItem(null, if (isBn) "বৃষ্টিপাত ও ঝরনা বৃষ্টি" else "Precipitation & Showers", "${GeoUtils.formatPrecipitation(cur.precipitationMm, prefs.precipitationUnit)} (${GeoUtils.formatPrecipitation(cur.showersMm, prefs.precipitationUnit)})", ins.rainTrend, cur.origin),
        TelemetryItem(null, if (isBn) "বৃষ্টি / তুষারপাত / তুষার স্তর" else "Rain / Snow / Snow Depth", "${GeoUtils.formatPrecipitation(cur.rainMm, prefs.precipitationUnit)} / ${cur.snowCm?.let { "${String.format(Locale.US, "%.1f", it)} cm" } ?: "N/A"} / ${cur.snowDepthCm?.let { "${String.format(Locale.US, "%.1f", it)} cm" } ?: "N/A"}", if (isBn) "বৃষ্টিপাত ও তুষারের পরিমাণ" else "Liquid rain · Fresh snowfall · Surface snowpack", cur.origin),
        TelemetryItem(null, if (isBn) "বৃষ্টি / তুষারের সম্ভাবনা" else "Rain / Snow Probability", "${cur.rainProbabilityPercent?.let { "$it%" } ?: "N/A"} / ${cur.snowProbabilityPercent?.let { "$it%" } ?: "N/A"}", if (isBn) "পরবর্তী ঘণ্টার সম্ভাবনা" else "Next hour likelihood", DataOrigin.FORECAST),
        TelemetryItem("uv", if (isBn) "ইউভি সূচক (UV Index)" else "UV Index", cur.uvIndex?.let { "${String.format(Locale.US, "%.1f", it)} (${ins.uvExposureLevel})" } ?: "N/A", if (isBn) "অতিবেগুনি রশ্মির তীব্রতা" else "Solar UV exposure", cur.origin),
        TelemetryItem("uv", if (isBn) "সৌর বিকিরণ" else "Solar Radiation", cur.solarRadiationWm2?.let { "${it.roundToInt()} W/m²" } ?: "N/A", if (isBn) "শর্টওয়েভ সৌরশক্তি" else "Shortwave irradiance", cur.origin),
        TelemetryItem(null, if (isBn) "হিমাঙ্ক উচ্চতা" else "Freezing Level", cur.freezingLevelMeters?.let { "${it.roundToInt()} m" } ?: "N/A", "0°C isotherm altitude", cur.origin),
        TelemetryItem(null, if (isBn) "ভূপৃষ্ঠ / মাটির তাপমাত্রা" else "Surface / Soil Temperature", "${GeoUtils.formatTemperature(cur.surfaceTempC, prefs.temperatureUnit)} / ${GeoUtils.formatTemperature(cur.soilTempC, prefs.temperatureUnit)}", if (isBn) "০ সেমি মাটির স্তর" else "0 cm ground level", cur.origin),
        TelemetryItem(null, if (isBn) "মাটির আর্দ্রতা (Soil Moisture)" else "Soil Moisture", cur.soilMoistureM3?.let { "${String.format(Locale.US, "%.3f", it)} m³/m³" } ?: "N/A", if (isBn) "০–১ সেমি মাটির আর্দ্রতা" else "0–1 cm volumetric moisture", cur.origin),
        TelemetryItem("cape", "CAPE (Convective Energy)", cur.capeJoulesKg?.let { "${it.roundToInt()} J/kg" } ?: "N/A", if ((cur.capeJoulesKg ?: 0.0) > 1000) "Unstable convective atmosphere" else "Normal stability", cur.origin),
        TelemetryItem(null, if (isBn) "বাইরের আরাম সূচক" else "Outdoor Comfort Score", "${ins.outdoorComfortScore} / 100", ins.outdoorComfortLabel, DataOrigin.CALCULATED)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${bundle.location.name} · ${if (isBn) "বিস্তারিত আবহাওয়া তথ্য" else stringResource(R.string.detailed_metrics)}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (ins.landslideRisk != null || ins.cycloneWindRisk != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ins.cycloneWindRisk?.let { Text("Wind Hazard: $it", fontWeight = FontWeight.Bold) }
                                ins.landslideRisk?.let { Text("Terrain Risk: $it", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
                bundle.localObservation?.let { obs ->
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("local_observation_card")
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Sensors, contentDescription = "Ground Station")
                                        Text(
                                            text = "${strings.localObservationTitle} (${obs.stationIcao})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OriginBadge(DataOrigin.OBSERVED)
                                }
                                Text(
                                    text = "${obs.stationName} · ${String.format(Locale.US, "%.1f", obs.distanceKm)} km",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val deltaText = obs.tempC?.let { ot ->
                                    val diff = ot - cur.temperatureC
                                    val sign = if (diff >= 0) "+" else ""
                                    " ($sign${String.format(Locale.US, "%.1f", diff)}°C vs Model)"
                                } ?: ""
                                Text(
                                    text = "Temp ${GeoUtils.formatTemperature(obs.tempC, prefs.temperatureUnit)}$deltaText · Dew ${GeoUtils.formatTemperature(obs.dewpointC, prefs.temperatureUnit)} · Altimeter ${GeoUtils.formatPressure(obs.pressureHpa, prefs.pressureUnit)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Wind ${GeoUtils.formatWind(obs.windSpeedKmh, prefs.windUnit)} (${GeoUtils.compassDirection(obs.windDirDeg)}) · Vis ${GeoUtils.formatVisibility(obs.visibilityKm, prefs.visibilityUnit)} · ${obs.flightCategory ?: "Surface"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = obs.rawMetar,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Text(
                                    text = "${obs.source} · Reported ${obs.observationTimeIso.ifBlank { "Recent" }}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val body = formatObservationShareText(bundle.location.name, obs, prefs)
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Local Observation: ${obs.stationIcao} (${bundle.location.name})")
                                            putExtra(Intent.EXTRA_TEXT, body)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(shareIntent, strings.shareObservationLabel)) }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("share_local_observation_btn")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.shareObservationLabel)
                                }
                            }
                        }
                    }
                }
                if (bundle.nearbyObservations.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nearby_stations_section")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.nearbyStationsTitle} (${bundle.nearbyObservations.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OriginBadge(DataOrigin.OBSERVED)
                                }
                                bundle.nearbyObservations.forEach { st ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${st.stationIcao} · ${st.stationName}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${String.format(Locale.US, "%.1f", st.distanceKm)} km",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = "Temp ${GeoUtils.formatTemperature(st.tempC, prefs.temperatureUnit)} · Wind ${GeoUtils.formatWind(st.windSpeedKmh, prefs.windUnit)} (${GeoUtils.compassDirection(st.windDirDeg)}) · Pressure ${GeoUtils.formatPressure(st.pressureHpa, prefs.pressureUnit)} · Vis ${GeoUtils.formatVisibility(st.visibilityKm, prefs.visibilityUnit)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${st.weatherText} · ${st.observationTimeIso.ifBlank { st.source }}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val body = formatObservationShareText(bundle.location.name, st, prefs)
                                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_SUBJECT, "Station Observation: ${st.stationIcao}")
                                                            putExtra(Intent.EXTRA_TEXT, body)
                                                        }
                                                        runCatching { context.startActivity(Intent.createChooser(shareIntent, strings.shareObservationLabel)) }
                                                    },
                                                    modifier = Modifier.size(48.dp).testTag("share_nearby_station_${st.stationIcao}")
                                                ) {
                                                    Icon(Icons.Default.Share, contentDescription = "${strings.shareObservationLabel} ${st.stationIcao}")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                items(rows) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(item.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    val entry = item.glossaryKey?.let { MetricGlossary.find(it) }
                                    if (entry != null) {
                                        IconButton(
                                            onClick = { activeGlossary = entry },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Outlined.HelpOutline,
                                                contentDescription = "What does ${item.label} mean?",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                OriginBadge(item.origin)
                            }
                            Text(item.value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showSourceTrace = !showSourceTrace }
                            .testTag("telemetry_source_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Telemetry Source & Payload Trace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Icon(
                                    if (showSourceTrace) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle telemetry source"
                                )
                            }
                            if (showSourceTrace) {
                                val traceText = buildString {
                                    appendLine("{")
                                    appendLine("  \"provider\": \"${bundle.activeProvider.displayName}\",")
                                    appendLine("  \"combinedEnsemble\": ${bundle.isCombinedEnsemble},")
                                    bundle.combinedSourcesSummary?.let { appendLine("  \"ensembleSummary\": \"$it\",") }
                                    appendLine("  \"coords\": [${bundle.location.latitude}, ${bundle.location.longitude}],")
                                    appendLine("  \"metarStation\": \"${bundle.localObservation?.stationIcao ?: "none"}\",")
                                    appendLine("  \"vpdKpa\": ${cur.vaporPressureDeficitKpa ?: "null"},")
                                    appendLine("  \"et0Mm\": ${cur.evapotranspirationMm ?: "null"},")
                                    appendLine("  \"surfacePressureHpa\": ${cur.surfacePressureHpa ?: "null"},")
                                    appendLine("  \"capeJKg\": ${cur.capeJoulesKg ?: "null"}")
                                    append("}")
                                }
                                Text(
                                    text = traceText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    activeGlossary?.let { entry ->
        val isBn = prefs.language == AppLanguage.BENGALI
        AlertDialog(
            onDismissRequest = { activeGlossary = null },
            title = { Text(if (isBn) entry.titleBn else entry.titleEn) },
            text = { Text(if (isBn) entry.explanationBn else entry.explanationEn) },
            confirmButton = {
                TextButton(onClick = { activeGlossary = null }) { Text("OK") }
            }
        )
    }
}

internal fun formatObservationShareText(
    cityName: String,
    obs: LocalStationObservation,
    prefs: UserPreferences
): String = buildString {
    appendLine("Local Station Observation · ${obs.stationIcao} ($cityName)")
    appendLine("${obs.stationName} (${String.format(Locale.US, "%.1f", obs.distanceKm)} km)")
    appendLine(
        "Temp: ${GeoUtils.formatTemperature(obs.tempC, prefs.temperatureUnit)} | " +
            "Dewpoint: ${GeoUtils.formatTemperature(obs.dewpointC, prefs.temperatureUnit)}"
    )
    appendLine(
        "Wind: ${GeoUtils.formatWind(obs.windSpeedKmh, prefs.windUnit)} (${GeoUtils.compassDirection(obs.windDirDeg)}) | " +
            "Pressure: ${GeoUtils.formatPressure(obs.pressureHpa, prefs.pressureUnit)}"
    )
    appendLine(
        "Visibility: ${GeoUtils.formatVisibility(obs.visibilityKm, prefs.visibilityUnit)} | " +
            "Conditions: ${obs.weatherText.ifBlank { obs.flightCategory ?: "Surface" }}"
    )
    if (obs.rawMetar.isNotBlank()) {
        appendLine("METAR: ${obs.rawMetar}")
    }
    append("Source: ${obs.source} (${obs.observationTimeIso.ifBlank { "Recent" }})")
}
