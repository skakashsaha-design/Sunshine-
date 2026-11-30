package com.example.ui.screens

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.DisasterGuideDataset
import com.example.data.local.DisasterSurvivalGuide
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserPreferences
import com.example.ui.UiState
import com.example.ui.theme.SeverityExtreme
import com.example.ui.theme.SeverityLow
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisasterTipsScreen(
    alertsState: UiState<AlertsAndDisastersBundle>,
    prefs: UserPreferences,
    isSosWhistlePlaying: Boolean,
    onToggleSosWhistle: () -> Unit,
    onToggleGoBagItem: (String, Boolean) -> Unit,
    onResetGoBag: () -> Unit,
    onOpenEmergencyNumbers: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = All Disasters Tips, 1 = 72h Go-Bag, 2 = SOS Toolkit
    var selectedGroup by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var expandedGuideId by remember { mutableStateOf<String?>(null) }
    var showVisualSosDialog by remember { mutableStateOf(false) }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var speakingGuideId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefs.language, prefs.ttsSpeechRate, prefs.ttsPitch) {
        tts?.language = Locale.forLanguageTag(prefs.language.ttsTag)
        tts?.setSpeechRate(prefs.ttsSpeechRate)
        tts?.setPitch(prefs.ttsPitch)
    }

    LaunchedEffect(Unit) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.forLanguageTag(prefs.language.ttsTag)
                tts?.setSpeechRate(prefs.ttsSpeechRate)
                tts?.setPitch(prefs.ttsPitch)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { speakingGuideId = null }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { speakingGuideId = null }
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

    val activeBundle = (alertsState as? UiState.Success)?.data
    val matchedActiveGuides = remember(activeBundle) {
        if (activeBundle == null) emptyList()
        else {
            val alertCats = activeBundle.alerts.map { it.category }.toSet()
            val disCats = activeBundle.disasters
                .filter { (it.distanceKm ?: Double.MAX_VALUE) <= 500.0 }
                .map { it.category }
                .toSet()
            DisasterGuideDataset.matchForActiveHazards(alertCats, disCats)
        }
    }

    val filteredGuides = remember(selectedGroup, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        DisasterGuideDataset.allGuides.filter { g ->
            val groupOk = selectedGroup == "All" || g.group == selectedGroup
            val queryOk = q.isBlank() ||
                g.title.lowercase(Locale.US).contains(q) ||
                g.immediateRule.lowercase(Locale.US).contains(q) ||
                g.duringTips.any { it.lowercase(Locale.US).contains(q) }
            groupOk && queryOk
        }
    }

    if (showVisualSosDialog) {
        VisualSosBeaconDialog(onDismiss = { showVisualSosDialog = false })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.disasterTipsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (speakingGuideId != null) {
                        IconButton(onClick = {
                            tts?.stop()
                            speakingGuideId = null
                        }) {
                            Icon(Icons.Default.Stop, contentDescription = strings.stopReading)
                        }
                    }
                    IconButton(
                        onClick = onOpenEmergencyNumbers,
                        modifier = Modifier.testTag("tips_open_emergency_numbers")
                    ) {
                        Icon(Icons.Default.LocalHospital, contentDescription = strings.emergencyNumbersTitle)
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
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    modifier = Modifier.testTag("tips_tab_guides")
                ) { Text("Guides (${DisasterGuideDataset.allGuides.size})", maxLines = 1) }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    modifier = Modifier.testTag("tips_tab_gobag")
                ) { Text("72h Kit", maxLines = 1) }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    modifier = Modifier.testTag("tips_tab_sos")
                ) { Text("SOS Tools", maxLines = 1) }
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .testTag("disaster_guides_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = strings.disasterTipsSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (matchedActiveGuides.isNotEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.fillMaxWidth().testTag("tips_active_hazard_banner")
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.Warning, contentDescription = null)
                                            Text("Matched to Your Local Active Hazards", fontWeight = FontWeight.Bold)
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(matchedActiveGuides) { match ->
                                                AssistChip(
                                                    onClick = { expandedGuideId = match.id },
                                                    label = { Text("${match.emoji} ${match.title.substringBefore(",")}") }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Search disaster tips (cyclone, quake, flood, snake, ORS...)") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tips_search_input")
                            )
                        }

                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(DisasterGuideDataset.groups) { grp ->
                                    FilterChip(
                                        selected = selectedGroup == grp,
                                        onClick = { selectedGroup = grp },
                                        label = { Text(grp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }

                        items(filteredGuides, key = { it.id }) { guide ->
                            val isExpanded = expandedGuideId == guide.id
                            val isSpeaking = speakingGuideId == guide.id
                            DisasterGuideCard(
                                guide = guide,
                                expanded = isExpanded,
                                isSpeaking = isSpeaking,
                                showBilingualSubtitle = prefs.bilingualSafetyMode && prefs.language != AppLanguage.ENGLISH,
                                beforeHeader = strings.beforeDisaster,
                                duringHeader = strings.duringDisaster,
                                afterHeader = strings.afterDisaster,
                                dontHeader = strings.avoidDonts,
                                readAloudLabel = strings.readAloud,
                                stopLabel = strings.stopReading,
                                onToggleExpand = {
                                    expandedGuideId = if (isExpanded) null else guide.id
                                },
                                onToggleSpeak = {
                                    if (isSpeaking) {
                                        tts?.stop()
                                        speakingGuideId = null
                                    } else {
                                        val script = buildString {
                                            append(guide.title).append(". ")
                                            append("Immediate rule: ").append(guide.immediateRule).append(". ")
                                            append("During: ").append(guide.duringTips.joinToString(". ")).append(". ")
                                            append("Do not: ").append(guide.avoidDonts.joinToString(". "))
                                        }
                                        speakingGuideId = guide.id
                                        tts?.speak(script, TextToSpeech.QUEUE_FLUSH, null, guide.id)
                                    }
                                }
                            )
                        }
                    }
                }

                1 -> {
                    val total = DisasterGuideDataset.goBagItems.size
                    val checkedCount = DisasterGuideDataset.goBagItems.count { it.id in prefs.checkedGoBagIds }
                    val progress = if (total > 0) checkedCount.toFloat() / total.toFloat() else 0f

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .testTag("gobag_checklist"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(strings.goBagChecklist, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("$checkedCount / $total Ready", fontWeight = FontWeight.Bold)
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                    Text(
                                        "Check off supplies packed in your waterproof household grab-bag. Saved automatically offline.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (checkedCount > 0) {
                                        TextButton(onClick = onResetGoBag) {
                                            Text("Reset Checklist")
                                        }
                                    }
                                }
                            }
                        }

                        items(DisasterGuideDataset.goBagItems, key = { it.id }) { item ->
                            val isChecked = item.id in prefs.checkedGoBagIds
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                tonalElevation = if (isChecked) 1.dp else 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleGoBagItem(item.id, !isChecked) }
                                    .testTag("gobag_item_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { onToggleGoBagItem(item.id, it) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, fontWeight = FontWeight.SemiBold)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (item.priority == "Essential") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            item.priority,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSosWhistlePlaying) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Sos, contentDescription = null, tint = SeverityExtreme)
                                        Text(strings.sosToolkit, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "Works 100% offline with zero camera or microphone permissions. Conserves your voice if trapped or signaling rescuers in darkness.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = onToggleSosWhistle,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSosWhistlePlaying) SeverityExtreme else MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("sos_whistle_button")
                                    ) {
                                        Icon(
                                            if (isSosWhistlePlaying) Icons.Default.Stop else Icons.Default.Campaign,
                                            contentDescription = null
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (isSosWhistlePlaying) "Stop Acoustic SOS Whistle (··· --- ···)"
                                            else "Play Acoustic Morse SOS Whistle (3.1 kHz)"
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showVisualSosDialog = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("sos_visual_beacon_button")
                                    ) {
                                        Icon(Icons.Default.FlashlightOn, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Open Full-Screen Visual SOS Beacon")
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenEmergencyNumbers,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("${strings.emergencyNumbersTitle} & ICE Card")
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("International Distress Reference", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("• Morse SOS Signal: 3 Short (···), 3 Long (---), 3 Short (···)")
                                    Text("• Rule of Threes: 3 min without air, 3 hrs without shelter in extreme cold, 3 days without water")
                                    Text("• Indoor Shelter Sign: Mark exterior doors/windows clearly after evacuating so rescue teams know status")
                                    Text("• Safe Emergency ORS: 1 Liter clean boiled/filtered water + 6 level tsp sugar + 1/2 level tsp salt")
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
private fun DisasterGuideCard(
    guide: DisasterSurvivalGuide,
    expanded: Boolean,
    isSpeaking: Boolean,
    showBilingualSubtitle: Boolean,
    beforeHeader: String,
    duringHeader: String,
    afterHeader: String,
    dontHeader: String,
    readAloudLabel: String,
    stopLabel: String,
    onToggleExpand: () -> Unit,
    onToggleSpeak: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggleExpand)
            .testTag("guide_card_${guide.id}")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(guide.emoji, style = MaterialTheme.typography.headlineSmall)
                    Column {
                        Text(guide.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(guide.group, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onToggleSpeak, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isSpeaking) stopLabel else readAloudLabel,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Expand guide"
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "⚡ ${guide.immediateRule}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(10.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider()
                    PhaseSection(
                        title = if (showBilingualSubtitle) "$beforeHeader / Before" else beforeHeader,
                        bullets = guide.beforeTips,
                        accent = MaterialTheme.colorScheme.primary
                    )
                    PhaseSection(
                        title = if (showBilingualSubtitle) "$duringHeader / During" else duringHeader,
                        bullets = guide.duringTips,
                        accent = SeverityLow
                    )
                    PhaseSection(
                        title = if (showBilingualSubtitle) "$afterHeader / After" else afterHeader,
                        bullets = guide.afterTips,
                        accent = MaterialTheme.colorScheme.secondary
                    )
                    PhaseSection(
                        title = if (showBilingualSubtitle) "$dontHeader / Avoid" else dontHeader,
                        bullets = guide.avoidDonts,
                        accent = SeverityExtreme
                    )
                }
            }
        }
    }
}

@Composable
private fun PhaseSection(title: String, bullets: List<String>, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
        bullets.forEach { b ->
            Text("• $b", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun VisualSosBeaconDialog(onDismiss: () -> Unit) {
    var pulseBright by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            pulseBright = true
            delay(450)
            pulseBright = false
            delay(350)
        }
    }
    val bg by animateColorAsState(
        targetValue = if (pulseBright) Color.White else Color(0xFFB91C1C),
        label = "sos_beacon_color"
    )
    val fg = if (pulseBright) Color(0xFF991B1B) else Color.White

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("SOS", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold, color = fg)
                Text("· · ·   — — —   · · ·", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = fg)
                Text("Point screen upward or toward rescue aircraft/boats", style = MaterialTheme.typography.titleMedium, color = fg)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close Visual Beacon")
                }
            }
        }
    }
}
