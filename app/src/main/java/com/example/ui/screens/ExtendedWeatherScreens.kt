package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.EmergencyNumbersDataset
import com.example.data.remote.ExtendedWeatherService
import com.example.domain.calc.GeoUtils
import com.example.domain.model.*
import com.example.ui.UiState
import com.example.ui.components.OriginBadge
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelComparisonScreen(
    modelState: UiState<ModelComparisonResult>,
    cityName: String,
    prefs: UserPreferences,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (modelState is UiState.Idle) onRefresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$cityName · Model & Ensemble") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh models")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            when (modelState) {
                is UiState.Loading, UiState.Idle -> {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(10.dp))
                        Text("Comparing ECMWF, GFS, ICON, JMA & GEM models...")
                    }
                }
                is UiState.Error -> {
                    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(modelState.message, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onRefresh) { Text("Retry") }
                    }
                }
                is UiState.Success -> {
                    val data = modelState.data
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(data.agreementLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        OriginBadge(DataOrigin.CALCULATED)
                                    }
                                    Text("Forecast Confidence: ${data.confidenceLabel}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(data.confidenceExplanation, style = MaterialTheme.typography.bodyMedium)
                                    if (data.ensembleMedianTempC != null && data.ensembleMinTempC != null && data.ensembleMaxTempC != null) {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Text(
                                            text = "Multi-Model Temperature Ensemble: ${GeoUtils.formatTemperature(data.ensembleMedianTempC, prefs.temperatureUnit)} (Possible range: ${GeoUtils.formatTemperature(data.ensembleMinTempC, prefs.temperatureUnit, false)}–${GeoUtils.formatTemperature(data.ensembleMaxTempC, prefs.temperatureUnit)} · Spread ${String.format(Locale.US, "%.1f", data.ensembleSpreadC ?: 0.0)}°C)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Wider spread indicates higher forecast uncertainty across global atmospheric models.",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }

                        items(data.models) { m ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(m.modelName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            GeoUtils.formatTemperature(m.temperatureC, prefs.temperatureUnit),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        "Feels ${GeoUtils.formatTemperature(m.feelsLikeC, prefs.temperatureUnit)} · Rain ${m.rainProbabilityPercent?.let { "$it%" } ?: "N/A"} (${m.precipitationMm?.let { "$it mm" } ?: "--"})",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "Wind ${GeoUtils.formatWind(m.windSpeedKmh, prefs.windUnit)} · Pressure ${GeoUtils.formatPressure(m.pressureHpa, prefs.pressureUnit)} · Cloud ${m.cloudCoverPercent ?: "--"}% · RH ${m.humidityPercent ?: "--"}%",
                                        style = MaterialTheme.typography.labelMedium,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarineWeatherScreen(
    marineState: UiState<MarineWeatherData>,
    cityName: String,
    prefs: UserPreferences,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (marineState is UiState.Idle) onRefresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$cityName · Marine & Tide") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh marine")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            when (marineState) {
                is UiState.Loading, UiState.Idle -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text(marineState.message) }
                is UiState.Success -> {
                    val m = marineState.data
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Ocean & Coastal State", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        OriginBadge(DataOrigin.MODEL_ESTIMATE)
                                    }
                                    if (!m.isMarineArea) {
                                        Text(
                                            "Selected coordinates are inland — marine wave height & sea surface temperature are unavailable for inland points. Select a coastal city (e.g. Chattogram, Cox's Bazar, Tokyo) for ocean wave telemetry.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text("Wave Height: ${m.waveHeightM?.let { "$it m" } ?: "N/A"} · Swell: ${m.swellHeightM?.let { "$it m" } ?: "N/A"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Wave Period: ${m.wavePeriodSec?.let { "$it s" } ?: "N/A"} · Direction: ${GeoUtils.compassDirection(m.waveDirectionDeg)} (${m.waveDirectionDeg ?: "--"}°)", style = MaterialTheme.typography.bodyMedium)
                                        Text("Sea Surface Temp: ${GeoUtils.formatTemperature(m.seaSurfaceTempC, prefs.temperatureUnit)}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text(
                                        "Wind: ${GeoUtils.formatWind(m.windSpeedKmh, prefs.windUnit)} · Gust: ${GeoUtils.formatWind(m.windGustKmh, prefs.windUnit)} · Pressure: ${GeoUtils.formatPressure(m.pressureHpa, prefs.pressureUnit)}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text("Source: ${m.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Tide Forecast Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(m.tideStatusNote, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        if (m.hourlyWaveHeights.isNotEmpty()) {
                            item {
                                Text("Upcoming Wave Heights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(m.hourlyWaveHeights) { (time, meters) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(time, fontWeight = FontWeight.SemiBold)
                                        Text("${String.format(Locale.US, "%.2f", meters)} m", fontWeight = FontWeight.Bold, color = SkyCyan)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AviationWeatherScreen(
    aviationState: UiState<AviationMetarData>,
    service: ExtendedWeatherService,
    onSearchAirport: (String) -> Unit,
    onBack: () -> Unit
) {
    var airportQuery by remember { mutableStateOf("DAC") }
    LaunchedEffect(Unit) {
        if (aviationState is UiState.Idle) onSearchAirport("DAC")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Aviation Weather (METAR / TAF)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = airportQuery,
                        onValueChange = { airportQuery = it },
                        label = { Text("Airport IATA / ICAO (e.g. DAC, VGHS, DEL, HND, JFK)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("aviation_search_input")
                    )
                    Button(onClick = { onSearchAirport(airportQuery) }) {
                        Text("Fetch")
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(service.commonAirports.take(10)) { preset ->
                        FilterChip(
                            selected = airportQuery.equals(preset.iata, true) || airportQuery.equals(preset.icao, true),
                            onClick = {
                                airportQuery = preset.iata
                                onSearchAirport(preset.icao)
                            },
                            label = { Text("${GeoUtils.countryCodeToFlagEmoji(preset.countryCode)} ${preset.iata}/${preset.icao}") }
                        )
                    }
                }
            }

            item {
                when (aviationState) {
                    is UiState.Loading, UiState.Idle -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    is UiState.Error -> Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(aviationState.message, modifier = Modifier.padding(14.dp))
                    }
                    is UiState.Success -> {
                        val m = aviationState.data
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${m.icao}${m.iata?.let { " ($it)" } ?: ""}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                    m.flightCategory?.let { cat ->
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                            Text(cat, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(m.airportName, style = MaterialTheme.typography.titleMedium)
                                Text("Observation: ${m.observationTimeIso} · Source: ${m.source}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                HorizontalDivider()
                                Text("Wind: ${m.windDirDeg ?: "--"}° @ ${m.windSpeedKt ?: "--"} kt", fontWeight = FontWeight.SemiBold)
                                Text("Visibility: ${m.visibilityStr} · Ceiling: ${m.ceilingStr}")
                                Text("Temp / Dew Point: ${m.tempC ?: "--"}°C / ${m.dewpointC ?: "--"}°C · QNH: ${m.altimeterHpa ?: "--"} hPa")
                                Text("Conditions: ${m.weatherString}")
                                HorizontalDivider()
                                Text("RAW METAR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(m.rawMetar, style = MaterialTheme.typography.bodyMedium)
                                m.rawTaf?.let { taf ->
                                    Text("RAW TAF", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(taf, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    "Informational weather reference only — never use for operational flight briefing or dispatch.",
                                    style = MaterialTheme.typography.labelSmall,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceWeatherScreen(
    spaceState: UiState<SpaceWeatherData>,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (spaceState is UiState.Idle) onRefresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Space Weather (NOAA SWPC)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh space weather")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            when (spaceState) {
                is UiState.Loading, UiState.Idle -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text(spaceState.message) }
                is UiState.Success -> {
                    val s = spaceState.data
                    Column(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Geomagnetic Kp Index", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    OriginBadge(DataOrigin.GLOBAL_OFFICIAL)
                                }
                                Text(
                                    text = s.kpIndex?.let { String.format(Locale.US, "Kp %.1f", it) } ?: "N/A",
                                    style = MaterialTheme.typography.displayMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if ((s.kpIndex ?: 0.0) >= 5.0) SeverityHigh else SeverityLow
                                )
                                Text(s.geomagneticStatus, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Solar Wind Speed: ${s.solarWindSpeedKms?.let { "${it.toInt()} km/s" } ?: "N/A"}")
                                Text("Aurora Visibility: ${s.auroraPossibility}")
                                Text(
                                    "Distinct from tropospheric weather · Source: ${s.source} · Observed ${s.observationTimeIso}",
                                    style = MaterialTheme.typography.labelSmall,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EmergencyNumbersScreen(
    activeCountryCode: String?,
    activeLocation: SavedLocation? = null,
    prefs: UserPreferences = UserPreferences(),
    onSaveEmergencyProfile: (EmergencyProfile) -> Unit = {},
    onOpenDisasterTips: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = com.example.domain.i18n.LocalAppStrings.current
    val countries = remember { EmergencyNumbersDataset.countries() }
    var selectedCode by remember(activeCountryCode) {
        mutableStateOf(
            activeCountryCode?.uppercase()?.takeIf { c -> countries.any { it.first == c } } ?: "BD"
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    var profileDraft by remember(prefs.emergencyProfile) { mutableStateOf(prefs.emergencyProfile) }
    var editingIce by remember { mutableStateOf(false) }
    var addingContact by remember { mutableStateOf(false) }
    var newContactName by remember { mutableStateOf("") }
    var newContactCategory by remember { mutableStateOf("Doctor") }
    var newContactRelation by remember { mutableStateOf("") }
    var newContactNumber by remember { mutableStateOf("") }

    val savedKeys = remember(prefs.emergencyProfile.savedBuiltInIds) {
        prefs.emergencyProfile.savedBuiltInIds.toSet()
    }
    val savedEntries = remember(prefs.emergencyProfile.savedBuiltInIds) {
        prefs.emergencyProfile.savedBuiltInIds.mapNotNull { EmergencyNumbersDataset.findByKey(it) }
    }

    fun toggleSavedBuiltIn(entry: EmergencyNumberEntry) {
        val key = EmergencyNumbersDataset.entryKey(entry)
        val cur = prefs.emergencyProfile.savedBuiltInIds
        val updated = if (key in cur) cur.filterNot { it == key } else cur + key
        onSaveEmergencyProfile(prefs.emergencyProfile.copy(savedBuiltInIds = updated))
    }

    val entries = remember(searchQuery, selectedCode, selectedCategory, savedKeys) {
        EmergencyNumbersDataset.search(
            query = searchQuery,
            countryCode = if (searchQuery.isBlank() && selectedCategory != "Saved") selectedCode else null,
            category = selectedCategory,
            savedKeys = savedKeys,
            preferredCountryCode = selectedCode
        )
    }

    val quickQueries = remember {
        listOf("999", "112", "16263", "Bomb Squad", "Poison", "Hospital", "Disaster")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.emergencyNumbersTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenDisasterTips,
                        modifier = Modifier.testTag("emergency_open_tips")
                    ) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = strings.disasterTipsTitle)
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
                    .widthIn(max = 720.dp)
                    .testTag("emergency_numbers_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Personal ICE Medical Card & GPS SOS Share
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emergency_ice_card")
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.MedicalInformation, contentDescription = null)
                                    Text(strings.emergencyIceCardTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { editingIce = !editingIce }) {
                                    Text(if (editingIce) "Close" else "Edit ICE")
                                }
                            }

                            if (editingIce) {
                                OutlinedTextField(
                                    value = profileDraft.fullName,
                                    onValueChange = { profileDraft = profileDraft.copy(fullName = it) },
                                    label = { Text("Full Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = profileDraft.bloodGroup,
                                    onValueChange = { profileDraft = profileDraft.copy(bloodGroup = it) },
                                    label = { Text("Blood Group (e.g. O+, A-)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = profileDraft.medicalNotes,
                                    onValueChange = { profileDraft = profileDraft.copy(medicalNotes = it) },
                                    label = { Text("Allergies / Medical Conditions") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = profileDraft.nearestShelter,
                                    onValueChange = { profileDraft = profileDraft.copy(nearestShelter = it) },
                                    label = { Text("Nearest Cyclone Shelter / Meeting Point") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onSaveEmergencyProfile(profileDraft)
                                        editingIce = false
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Save ICE Profile")
                                }
                            } else {
                                val prof = prefs.emergencyProfile
                                Text(
                                    text = buildString {
                                        append("Name: ").append(prof.fullName.ifBlank { "Tap 'Edit ICE' to set" })
                                        append(" · Blood: ").append(prof.bloodGroup.ifBlank { "--" })
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (prof.medicalNotes.isNotBlank()) {
                                    Text("Medical Notes: ${prof.medicalNotes}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (prof.nearestShelter.isNotBlank()) {
                                    Text("Safe Shelter / Rally Point: ${prof.nearestShelter}", style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            Button(
                                onClick = {
                                    val loc = activeLocation
                                    val prof = prefs.emergencyProfile
                                    val sosBody = buildString {
                                        append("EMERGENCY SOS")
                                        if (prof.fullName.isNotBlank()) append(" from ${prof.fullName}")
                                        append("\n")
                                        if (loc != null) {
                                            append("Location: ${loc.name} (${GeoUtils.formatCoordinates(loc.latitude, loc.longitude, prefs.coordinateFormat)})\n")
                                            append("Map: https://maps.google.com/?q=${String.format(Locale.US, "%.5f,%.5f", loc.latitude, loc.longitude)}\n")
                                        }
                                        if (prof.bloodGroup.isNotBlank()) append("Blood Group: ${prof.bloodGroup}\n")
                                        if (prof.medicalNotes.isNotBlank()) append("Medical: ${prof.medicalNotes}\n")
                                        if (prof.nearestShelter.isNotBlank()) append("Shelter/Point: ${prof.nearestShelter}\n")
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "EMERGENCY SOS LOCATION")
                                        putExtra(Intent.EXTRA_TEXT, sosBody)
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(shareIntent, strings.shareSosLocation)) }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("emergency_share_gps_sos")
                            ) {
                                Icon(Icons.Default.ShareLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.shareSosLocation)
                            }
                        }
                    }
                }

                // Personal Emergency Contacts Section
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().testTag("emergency_personal_contacts")
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Personal Emergency Contacts (${prefs.emergencyProfile.customContacts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                TextButton(
                                    onClick = { addingContact = !addingContact },
                                    modifier = Modifier.testTag("emergency_add_contact_btn")
                                ) {
                                    Text(if (addingContact) "Cancel" else "+ Add")
                                }
                            }
                            if (addingContact) {
                                Text("Category", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    EmergencyContactCategories.ALL.forEach { cat ->
                                        FilterChip(
                                            selected = newContactCategory == cat,
                                            onClick = { newContactCategory = cat },
                                            label = { Text(cat, maxLines = 1) },
                                            modifier = Modifier.testTag("emergency_contact_cat_${cat.lowercase().replace(" ", "_")}")
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = newContactName,
                                    onValueChange = { newContactName = it },
                                    label = { Text("Name (e.g. Dr. Rahman, City Hospital, Station 4)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("emergency_contact_name_input")
                                )
                                OutlinedTextField(
                                    value = newContactRelation,
                                    onValueChange = { newContactRelation = it },
                                    label = { Text("Specialty / Unit / Address Note (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = newContactNumber,
                                    onValueChange = { newContactNumber = it },
                                    label = { Text("Phone Number") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("emergency_contact_number_input")
                                )
                                Button(
                                    onClick = {
                                        if (newContactName.isNotBlank() && newContactNumber.isNotBlank()) {
                                            val updated = prefs.emergencyProfile.customContacts + PersonalEmergencyContact(
                                                id = "c_${System.currentTimeMillis()}",
                                                name = newContactName.trim(),
                                                relationOrType = newContactRelation.trim().ifBlank { newContactCategory },
                                                number = newContactNumber.trim(),
                                                category = newContactCategory
                                            )
                                            onSaveEmergencyProfile(prefs.emergencyProfile.copy(customContacts = updated))
                                            newContactName = ""
                                            newContactRelation = ""
                                            newContactNumber = ""
                                            addingContact = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("emergency_save_contact_btn")
                                ) {
                                    Text(strings.addPersonalNumber)
                                }
                            }
                            prefs.emergencyProfile.customContacts.forEach { c ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = c.category.ifBlank { "Other" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(c.name, fontWeight = FontWeight.Bold)
                                        }
                                        Text("${c.relationOrType} · ${c.number}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        val updated = prefs.emergencyProfile.customContacts.filterNot { it.id == c.id }
                                        onSaveEmergencyProfile(prefs.emergencyProfile.copy(customContacts = updated))
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove contact")
                                    }
                                    Button(onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.number}"))) }
                                    }) {
                                        Icon(Icons.Default.Call, contentDescription = "Call ${c.number}", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Dial")
                                    }
                                }
                            }
                        }
                    }
                }

                // Bookmarked / Saved Directory Helplines Section
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 2.dp,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emergency_saved_section")
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "Saved Helplines (${savedEntries.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Tap bookmark on any line below",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (savedEntries.isEmpty()) {
                                Text(
                                    text = "Bookmark important national, medical, fire, or poison control numbers below for instant offline quick-dial.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                savedEntries.forEachIndexed { idx, s ->
                                    val flag = GeoUtils.countryCodeToFlagEmoji(s.countryCode)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("$flag ${s.organization}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                            Text("${s.countryName} · ${s.service} · ${s.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(
                                            onClick = { toggleSavedBuiltIn(s) },
                                            modifier = Modifier.size(48.dp).testTag("emergency_unsave_saved_$idx")
                                        ) {
                                            Icon(Icons.Default.BookmarkRemove, contentDescription = "Remove saved helpline")
                                        }
                                        Button(
                                            onClick = {
                                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${s.number}"))) }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = "Call ${s.number}", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.number, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Search All Countries & Numbers (by digits, service, country, or keyword)
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("${strings.emergencySearchHint} (e.g. 999, 16263, Poison, Bomb)") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("emergency_search_input")
                    )
                }

                // Quick Digit & Service Search Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickQueries) { q ->
                            AssistChip(
                                onClick = { searchQuery = if (searchQuery.equals(q, ignoreCase = true)) "" else q },
                                label = { Text(q) },
                                modifier = Modifier.testTag("emergency_quick_query_${q.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                // Category Filter Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EmergencyNumbersDataset.categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(if (cat == "Saved") "Saved (${savedEntries.size})" else cat) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("emergency_cat_${cat.lowercase().replace(" ", "_").replace("&", "and")}")
                            )
                        }
                    }
                }

                if (searchQuery.isBlank() && selectedCategory != "Saved") {
                    item {
                        Text(
                            "Select Country (${countries.size} countries · ${EmergencyNumbersDataset.allEntries.size} verified lines)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(countries) { (code, name) ->
                                FilterChip(
                                    selected = selectedCode == code,
                                    onClick = { selectedCode = code },
                                    label = { Text("${GeoUtils.countryCodeToFlagEmoji(code)} $name") },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("emergency_country_$code")
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "${entries.size} matching numbers across ${countries.size} countries"
                            } else {
                                "${entries.size} saved emergency lines"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("emergency_search_count")
                        )
                    }
                }

                if (entries.isEmpty()) {
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No emergency numbers matched your search/category filter.",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                itemsIndexed(entries, key = { _, e -> EmergencyNumbersDataset.entryKey(e) }) { idx, e ->
                    val flag = GeoUtils.countryCodeToFlagEmoji(e.countryCode)
                    val eKey = EmergencyNumbersDataset.entryKey(e)
                    val isSaved = eKey in savedKeys
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("$flag ${e.organization}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${e.countryName} · ${e.service} · ${e.category}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Source: ${e.source} · Verified ${e.verifiedDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { toggleSavedBuiltIn(e) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("emergency_save_row_$idx")
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove ${e.organization} from saved" else "Save ${e.organization} number",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${e.number}"))
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "Call ${e.number}", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(e.number, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

