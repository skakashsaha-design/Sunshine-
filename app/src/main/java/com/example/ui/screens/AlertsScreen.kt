package com.example.ui.screens

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DisasterGuideDataset
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.notification.alertCategoryVector
import com.example.ui.UiState
import com.example.ui.components.OriginBadge
import com.example.ui.components.SeverityChip
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AlertsScreen(
    alertsState: UiState<AlertsAndDisastersBundle>,
    activeLocationName: String? = null,
    onRefresh: () -> Unit,
    onSelectAlert: (WeatherAlert) -> Unit,
    onOpenDisasters: () -> Unit,
    onOpenDisasterTips: () -> Unit = {},
    onOpenEmergencyNumbers: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    LaunchedEffect(Unit) {
        if (alertsState is UiState.Idle) onRefresh()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Local Alerts, 1 = All Active, 2 = Bangladesh BMD

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.alertsCenterTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (!activeLocationName.isNullOrBlank()) {
                            Text(
                                text = "Monitoring: $activeLocationName & ≤500 km zone",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                }
            }

            val isBn = strings.language == AppLanguage.BENGALI
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenDisasterTips,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("alerts_open_tips")
                    ) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "দুর্যোগ টিপস" else "Disaster Tips", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onOpenEmergencyNumbers,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("alerts_open_emergency")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "জরুরি নম্বর" else "SOS Numbers", maxLines = 1)
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        modifier = Modifier.testTag("alerts_tab_local")
                    ) { Text(strings.localAlertsTab, maxLines = 1) }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        modifier = Modifier.testTag("alerts_tab_all")
                    ) { Text(strings.allActiveAlertsTab, maxLines = 1) }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        modifier = Modifier.testTag("alerts_tab_bmd")
                    ) { Text(strings.bmdTab, maxLines = 1) }
                }
            }

            when (alertsState) {
                is UiState.Loading, UiState.Idle -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(alertsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val bundle = alertsState.data
                    val localAlerts = bundle.alerts.filter { (it.distanceKm ?: 0.0) <= 500.0 }

                    when (selectedTab) {
                        0 -> {
                            val localQuakeCount = bundle.disasters.count { (it.distanceKm ?: Double.MAX_VALUE) <= 500.0 }
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Local Radius Watch (${localAlerts.size} weather/local alerts · $localQuakeCount nearby events)",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "Includes thunderstorms, rain bursts, UV, wet-bulb heat, AQI, BMD/BWOT, NWS & disasters <=500 km.",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                            if (localAlerts.isEmpty()) {
                                item {
                                    EmptyAlertsCard(
                                        title = strings.noLocalAlerts,
                                        subtitle = "Checked local NWS, BMD/BWOT, UV, rain-rate, wet-bulb, AQI & 500 km hazard feeds.",
                                        onOpenDisasters = onOpenDisasters,
                                        onOpenDisasterTips = onOpenDisasterTips
                                    )
                                }
                            } else {
                                items(localAlerts, key = { it.id }) { alert ->
                                    AlertCard(alert = alert, onClick = { onSelectAlert(alert) })
                                }
                            }
                        }
                        1 -> {
                            if (bundle.alerts.isEmpty()) {
                                item {
                                    EmptyAlertsCard(
                                        title = "No Active Severe Weather Alerts",
                                        subtitle = "Checked official NWS, Bangladesh BMD thresholds, and hydrological flood feeds.",
                                        onOpenDisasters = onOpenDisasters,
                                        onOpenDisasterTips = onOpenDisasterTips
                                    )
                                }
                            } else {
                                items(bundle.alerts, key = { it.id }) { alert ->
                                    AlertCard(alert = alert, onClick = { onSelectAlert(alert) })
                                }
                            }
                        }
                        else -> {
                            val bmd = bundle.bmdBulletin
                            item {
                                BmdHeroBanner(bmd = bmd)
                            }
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("Maritime & Coastal Outlook", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            OriginBadge(bmd.bulletinOrigin)
                                        }
                                        Text(bmd.marineWarning, style = MaterialTheme.typography.bodyMedium)
                                        HorizontalDivider()
                                        Text("Inland River Ports & Squall Outlook", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(bmd.inlandWarning, style = MaterialTheme.typography.bodyMedium)
                                        if (bmd.bwotWatchSummary.isNotBlank()) {
                                            HorizontalDivider()
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("BWOT Convective & Kalboishakhi Watch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        "Risk: ${bmd.bwotSquallRisk}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(bmd.bwotWatchSummary, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        HorizontalDivider()
                                        Text(bmd.statusNote, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        OutlinedButton(onClick = onOpenDisasters, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Open Worldwide Hazard Monitor")
                                        }
                                    }
                                }
                            }
                            items(bmd.alerts) { alert ->
                                AlertCard(alert = alert, onClick = { onSelectAlert(alert) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAlertsCard(
    title: String,
    subtitle: String,
    onOpenDisasters: () -> Unit,
    onOpenDisasterTips: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SeverityLow, modifier = Modifier.size(40.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenDisasters) {
                    Text("Disasters")
                }
                Button(onClick = onOpenDisasterTips) {
                    Text("Preparedness Tips")
                }
            }
        }
    }
}

@Composable
private fun BmdHeroBanner(bmd: BmdBulletin) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0F766E))))
            drawCircle(Color(0x33EF4444), radius = size.height * 0.45f, center = Offset(size.width * 0.85f, size.height * 0.5f))
        }
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🇧🇩", style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.title_bmd), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            }
            OriginBadge(bmd.bulletinOrigin)
            Text("Region: ${bmd.stationOrRegion}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD1FAE5))
        }
    }
}

@Composable
private fun AlertCard(alert: WeatherAlert, onClick: () -> Unit) {
    val strings = LocalAppStrings.current
    val safetyTip = remember(alert.id, alert.instruction, alert.category) {
        alert.instruction?.takeIf { it.isNotBlank() }
            ?: DisasterGuideDataset.matchForAlert(alert.category).firstOrNull()?.immediateRule
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = alertCategoryVector(alert.category),
                        contentDescription = alert.category.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    SeverityChip(alert.severity)
                }
                OriginBadge(alert.origin)
            }
            Text(alert.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${alert.category.label} · ${alert.affectedArea}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(alert.description, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
            if (!safetyTip.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.safetyTipLabel}: $safetyTip",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 2
                    )
                }
            }
            val timeWindow = listOfNotNull(
                alert.startTimeIso.takeIf { it.isNotBlank() },
                alert.expiryTimeIso.takeIf { it.isNotBlank() }
            ).joinToString(" → ")
            val updated = alert.issueTimeIso.takeIf { it.isNotBlank() }?.let { " · Updated $it" } ?: ""
            Text(
                text = "${alert.sourceName}${if (timeWindow.isNotBlank()) " · $timeWindow" else ""}$updated",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertDetailScreen(
    alert: WeatherAlert,
    prefs: UserPreferences = UserPreferences(),
    onBack: () -> Unit,
    onShowOnMap: (Double, Double) -> Unit,
    onOpenEmergencyNumbers: () -> Unit = {},
    onOpenDisasterTips: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }
    val matchedGuides = remember(alert.category) { DisasterGuideDataset.matchForAlert(alert.category) }

    LaunchedEffect(Unit) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.forLanguageTag(prefs.language.ttsTag)
                tts?.setSpeechRate(prefs.ttsSpeechRate)
                tts?.setPitch(prefs.ttsPitch)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { isSpeaking = false }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { isSpeaking = false }
                })
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alert Detail & Survival Tips") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (isSpeaking) {
                            tts?.stop()
                            isSpeaking = false
                        } else {
                            val msg = "${alert.severity.label} alert: ${alert.title}. ${alert.description}. ${alert.instruction.orEmpty()}"
                            isSpeaking = true
                            tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "alert_detail")
                        }
                    }) {
                        Icon(
                            if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isSpeaking) strings.stopReading else strings.readAloud
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = alertCategoryVector(alert.category),
                        contentDescription = alert.category.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    SeverityChip(alert.severity)
                    OriginBadge(alert.origin)
                }
            }
            item {
                Text(alert.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            item {
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Category: ${alert.category.label}")
                        Text("Urgency: ${alert.urgency} · Certainty: ${alert.certainty}")
                        Text("Source: ${alert.sourceName}")
                        Text("Issuing Authority: ${alert.issuingAuthority}")
                        Text("Issued: ${alert.issueTimeIso}")
                        Text("Effective: ${alert.startTimeIso} → ${alert.expiryTimeIso}")
                        Text("Affected Area: ${alert.affectedArea}")
                        alert.distanceKm?.let { Text("Distance: ${it.roundToInt()} km") }
                    }
                }
            }
            item {
                Text("Description", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(alert.description, style = MaterialTheme.typography.bodyLarge)
            }
            alert.instruction?.takeIf { it.isNotBlank() }?.let { inst ->
                item {
                    Text("Recommended Action", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(inst, style = MaterialTheme.typography.bodyLarge)
                }
            }
            items(matchedGuides) { guide ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${guide.emoji} Emergency Survival Checklist · ${guide.title}", fontWeight = FontWeight.Bold)
                        Text("⚡ ${guide.immediateRule}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        guide.duringTips.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Don't: ${guide.avoidDonts.firstOrNull().orEmpty()}", style = MaterialTheme.typography.labelMedium, color = SeverityExtreme)
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenDisasterTips, modifier = Modifier.weight(1f)) {
                        Text("All Disaster Tips")
                    }
                    OutlinedButton(onClick = onOpenEmergencyNumbers, modifier = Modifier.weight(1f)) {
                        Text("Emergency Numbers")
                    }
                }
            }
            if (alert.latitude != null && alert.longitude != null) {
                item {
                    Button(
                        onClick = { onShowOnMap(alert.latitude, alert.longitude) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Inspect on Map")
                    }
                }
            }
        }
    }
}

