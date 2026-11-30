package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calc.BanglaCalendarCalculator
import com.example.domain.calc.HijriCalendarCalculator
import com.example.domain.model.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

private val worldTimeZoneCatalog = listOf(
    Triple("Asia/Dhaka", "Dhaka", "Bangladesh"),
    Triple("Asia/Kolkata", "Kolkata / Delhi", "India"),
    Triple("UTC", "UTC", "Coordinated Universal Time"),
    Triple("Europe/London", "London", "United Kingdom"),
    Triple("Europe/Paris", "Paris / Berlin", "Central Europe"),
    Triple("America/New_York", "New York", "US Eastern"),
    Triple("America/Los_Angeles", "Los Angeles", "US Pacific"),
    Triple("Asia/Tokyo", "Tokyo", "Japan"),
    Triple("Australia/Sydney", "Sydney", "Australia"),
    Triple("Asia/Dubai", "Dubai", "UAE"),
    Triple("Asia/Riyadh", "Riyadh", "Saudi Arabia"),
    Triple("Asia/Singapore", "Singapore", "Singapore"),
    Triple("Africa/Johannesburg", "Johannesburg", "South Africa"),
    Triple("America/Sao_Paulo", "São Paulo", "Brazil")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockToolsScreen(
    activeLocation: SavedLocation?,
    prefs: UserPreferences,
    alarms: List<AlarmItem>,
    onAddWorldCity: (String) -> Unit,
    onRemoveWorldCity: (String) -> Unit,
    onUpsertAlarm: (hour: Int, minute: Int, label: String, soundEnabled: Boolean, existingId: String?) -> Unit,
    onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onTimerFinished: (String) -> Unit,
    onBack: () -> Unit
) {
    val isBn = prefs.language == AppLanguage.BENGALI
    var tabIndex by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Timer state
    var timerTotalSeconds by remember { mutableIntStateOf(300) }
    var timerRemainingSeconds by remember { mutableIntStateOf(300) }
    var timerRunning by remember { mutableStateOf(false) }
    var timerCustomMin by remember { mutableStateOf("5") }
    var timerCustomSec by remember { mutableStateOf("0") }
    var timerDoneBanner by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingSeconds > 0) {
            delay(1000L)
            timerRemainingSeconds = (timerRemainingSeconds - 1).coerceAtLeast(0)
            if (timerRemainingSeconds == 0) {
                timerRunning = false
                timerDoneBanner = true
                onTimerFinished("SkyPulse Timer")
            }
        }
    }

    // Stopwatch state
    var stopwatchRunning by remember { mutableStateOf(false) }
    var stopwatchElapsedMs by remember { mutableLongStateOf(0L) }
    var stopwatchLaps by remember { mutableStateOf<List<Long>>(emptyList()) }

    LaunchedEffect(stopwatchRunning) {
        var lastTick = System.currentTimeMillis()
        while (stopwatchRunning) {
            delay(50L)
            val cur = System.currentTimeMillis()
            stopwatchElapsedMs += (cur - lastTick).coerceAtLeast(0L)
            lastTick = cur
        }
    }

    // World Clock picker dialog
    var showAddCityDialog by remember { mutableStateOf(false) }
    var customZoneInput by remember { mutableStateOf("") }

    // Alarm add/edit dialog
    var showAlarmDialog by remember { mutableStateOf(false) }
    var alarmHourStr by remember { mutableStateOf("07") }
    var alarmMinuteStr by remember { mutableStateOf("00") }
    var alarmLabelStr by remember { mutableStateOf("") }
    var alarmSoundEnabled by remember { mutableStateOf(true) }

    if (showAddCityDialog) {
        AlertDialog(
            onDismissRequest = { showAddCityDialog = false },
            title = { Text(if (isBn) "বিশ্ব সময় শহর যোগ করুন" else "Add World Clock Timezone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customZoneInput,
                        onValueChange = { customZoneInput = it },
                        label = { Text("Custom Zone ID (e.g., Asia/Seoul)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(worldTimeZoneCatalog) { (zoneId, city, region) ->
                            TextButton(
                                onClick = {
                                    onAddWorldCity(zoneId)
                                    showAddCityDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("$city ($region) · $zoneId", modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (customZoneInput.isNotBlank()) {
                        onAddWorldCity(customZoneInput.trim())
                        customZoneInput = ""
                    }
                    showAddCityDialog = false
                }) {
                    Text(if (isBn) "যোগ করুন" else "Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCityDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }

    if (showAlarmDialog) {
        AlertDialog(
            onDismissRequest = { showAlarmDialog = false },
            title = { Text(if (isBn) "নতুন অ্যালার্ম সেট করুন" else "Set New Alarm") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = alarmHourStr,
                            onValueChange = { alarmHourStr = it.filter(Char::isDigit).take(2) },
                            label = { Text("Hour (0-23)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("alarm_hour_input")
                        )
                        OutlinedTextField(
                            value = alarmMinuteStr,
                            onValueChange = { alarmMinuteStr = it.filter(Char::isDigit).take(2) },
                            label = { Text("Min (0-59)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("alarm_minute_input")
                        )
                    }
                    OutlinedTextField(
                        value = alarmLabelStr,
                        onValueChange = { alarmLabelStr = it },
                        label = { Text(if (isBn) "অ্যালার্ম লেবেল" else "Alarm Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("alarm_label_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isBn) "সাউন্ড রিংটোন" else "Play Alarm Sound")
                        Switch(
                            checked = alarmSoundEnabled,
                            onCheckedChange = { alarmSoundEnabled = it },
                            modifier = Modifier.testTag("alarm_sound_switch")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = (alarmHourStr.toIntOrNull() ?: 7).coerceIn(0, 23)
                        val m = (alarmMinuteStr.toIntOrNull() ?: 0).coerceIn(0, 59)
                        onUpsertAlarm(h, m, alarmLabelStr, alarmSoundEnabled, null)
                        alarmLabelStr = ""
                        showAlarmDialog = false
                    },
                    modifier = Modifier.testTag("alarm_save_btn")
                ) {
                    Text(if (isBn) "সেভ" else "Save Alarm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAlarmDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isBn) "ঘড়ি, বিশ্ব সময়, অ্যালার্ম ও টাইমার" else "Clock, World Time, Alarm & Timer") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (tabIndex == 1) {
                FloatingActionButton(
                    onClick = { showAlarmDialog = true },
                    modifier = Modifier.testTag("alarm_add_fab")
                ) {
                    Icon(Icons.Default.AlarmAdd, contentDescription = "Add Alarm")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 4),
                    modifier = Modifier.testTag("clock_tab_world")
                ) { Text(if (isBn) "বিশ্ব সময়" else "Clock", maxLines = 1) }
                SegmentedButton(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 4),
                    modifier = Modifier.testTag("clock_tab_alarm")
                ) { Text(if (isBn) "অ্যালার্ম" else "Alarm", maxLines = 1) }
                SegmentedButton(
                    selected = tabIndex == 2,
                    onClick = { tabIndex = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 4),
                    modifier = Modifier.testTag("clock_tab_timer")
                ) { Text(if (isBn) "টাইমার" else "Timer", maxLines = 1) }
                SegmentedButton(
                    selected = tabIndex == 3,
                    onClick = { tabIndex = 3 },
                    shape = SegmentedButtonDefaults.itemShape(3, 4),
                    modifier = Modifier.testTag("clock_tab_stopwatch")
                ) { Text(if (isBn) "স্টপওয়াচ" else "Watch", maxLines = 1) }
            }

            when (tabIndex) {
                0 -> {
                    val activeTz = remember(activeLocation?.timezoneId) {
                        runCatching { TimeZone.getTimeZone(activeLocation?.timezoneId ?: TimeZone.getDefault().id) }
                            .getOrDefault(TimeZone.getDefault())
                    }
                    val cal = remember(nowMs, activeTz) {
                        Calendar.getInstance(activeTz).apply { timeInMillis = nowMs }
                    }
                    val y = cal.get(Calendar.YEAR)
                    val m = cal.get(Calendar.MONTH) + 1
                    val d = cal.get(Calendar.DAY_OF_MONTH)
                    val banglaDate = remember(y, m, d) { BanglaCalendarCalculator.toBanglaDate(y, m, d) }
                    val hijriDate = remember(y, m, d) { HijriCalendarCalculator.toHijriDate(y, m, d) }
                    val timeFmt = remember(activeTz) {
                        SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = activeTz }
                    }
                    val dateFmt = remember(activeTz) {
                        SimpleDateFormat("EEE, MMM dd, yyyy", Locale.US).apply { timeZone = activeTz }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier.fillMaxWidth().testTag("clock_hero_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    val dialPrimary = MaterialTheme.colorScheme.primary
                                    val dialOn = MaterialTheme.colorScheme.onPrimaryContainer
                                    val hours = cal.get(Calendar.HOUR)
                                    val mins = cal.get(Calendar.MINUTE)
                                    val secs = cal.get(Calendar.SECOND)
                                    Canvas(modifier = Modifier.size(96.dp)) {
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val r = size.minDimension * 0.45f
                                        drawCircle(dialPrimary.copy(alpha = 0.14f), radius = r, center = Offset(cx, cy))
                                        drawCircle(dialPrimary, radius = r, center = Offset(cx, cy), style = Stroke(width = 3f))
                                        val secAng = Math.toRadians((secs * 6 - 90).toDouble())
                                        val minAng = Math.toRadians((mins * 6 + secs * 0.1 - 90).toDouble())
                                        val hrAng = Math.toRadians((hours * 30 + mins * 0.5 - 90).toDouble())
                                        drawLine(dialOn, Offset(cx, cy), Offset(cx + (r * 0.52f * cos(hrAng)).toFloat(), cy + (r * 0.52f * sin(hrAng)).toFloat()), strokeWidth = 5f, cap = StrokeCap.Round)
                                        drawLine(dialOn, Offset(cx, cy), Offset(cx + (r * 0.74f * cos(minAng)).toFloat(), cy + (r * 0.74f * sin(minAng)).toFloat()), strokeWidth = 3.5f, cap = StrokeCap.Round)
                                        drawLine(dialPrimary, Offset(cx, cy), Offset(cx + (r * 0.85f * cos(secAng)).toFloat(), cy + (r * 0.85f * sin(secAng)).toFloat()), strokeWidth = 2f, cap = StrokeCap.Round)
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = activeLocation?.name ?: activeTz.id,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = timeFmt.format(Date(nowMs)),
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(dateFmt.format(Date(nowMs)), style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = if (isBn) "${banglaDate.formattedBn} · ${hijriDate.formattedBn}" else "${banglaDate.formattedEn} · ${hijriDate.formattedEn}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "বিশ্ব সময় অঞ্চল (${prefs.worldClockTimezones.size})" else "World Time Zones (${prefs.worldClockTimezones.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                FilledTonalButton(
                                    onClick = { showAddCityDialog = true },
                                    modifier = Modifier.testTag("clock_add_zone_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "শহর যোগ" else "Add Zone")
                                }
                            }
                        }

                        items(prefs.worldClockTimezones, key = { it }) { zoneId ->
                            val z = remember(zoneId) { TimeZone.getTimeZone(zoneId) }
                            val zFmt = remember(zoneId) { SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = z } }
                            val zDateFmt = remember(zoneId) { SimpleDateFormat("EEE, MMM d", Locale.US).apply { timeZone = z } }
                            val offsetHours = (z.getOffset(nowMs) - activeTz.getOffset(nowMs)) / 3_600_000.0
                            val relStr = when {
                                kotlin.math.abs(offsetHours) < 0.01 -> "Same time"
                                offsetHours > 0 -> "+${String.format(Locale.US, "%.1f", offsetHours)}h"
                                else -> "${String.format(Locale.US, "%.1f", offsetHours)}h"
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth().testTag("world_clock_item_$zoneId")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(zoneId.substringAfterLast('/').replace('_', ' '), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${zDateFmt.format(Date(nowMs))} · $relStr (${zoneId})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(zFmt.format(Date(nowMs)), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                    if (prefs.worldClockTimezones.size > 1) {
                                        IconButton(onClick = { onRemoveWorldCity(zoneId) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove $zoneId")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (alarms.isEmpty()) {
                            item {
                                Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(if (isBn) "কোনো অ্যালার্ম সেট করা নেই। + বাটনে চাপ দিন।" else "No alarms scheduled. Tap + to create an alarm.")
                                    }
                                }
                            }
                        }
                        items(alarms, key = { it.id }) { alarm ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth().testTag("alarm_card_${alarm.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${alarm.label}${if (alarm.soundEnabled) " · 🔔 Sound" else " · 🔕 Silent"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = alarm.enabled,
                                        onCheckedChange = { onToggleAlarm(alarm, it) },
                                        modifier = Modifier.testTag("alarm_toggle_${alarm.id}")
                                    )
                                    IconButton(
                                        onClick = { onDeleteAlarm(alarm.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete alarm")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val progress = if (timerTotalSeconds > 0) timerRemainingSeconds.toFloat() / timerTotalSeconds.toFloat() else 0f
                    val hrs = timerRemainingSeconds / 3600
                    val mins = (timerRemainingSeconds % 3600) / 60
                    val secs = timerRemainingSeconds % 60
                    val formattedTimer = if (hrs > 0) {
                        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
                    } else {
                        String.format(Locale.US, "%02d:%02d", mins, secs)
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("timer_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(modifier = Modifier.size(180.dp), contentAlignment = Alignment.Center) {
                                        val ringColor = MaterialTheme.colorScheme.primary
                                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(trackColor, radius = size.minDimension * 0.44f, style = Stroke(width = 14f))
                                            drawArc(
                                                color = ringColor,
                                                startAngle = -90f,
                                                sweepAngle = 360f * progress,
                                                useCenter = false,
                                                topLeft = Offset(size.width * 0.06f, size.height * 0.06f),
                                                size = Size(size.width * 0.88f, size.height * 0.88f),
                                                style = Stroke(width = 14f, cap = StrokeCap.Round)
                                            )
                                        }
                                        Text(
                                            text = formattedTimer,
                                            style = MaterialTheme.typography.headlineLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.testTag("timer_display")
                                        )
                                    }

                                    if (timerDoneBanner) {
                                        Text(
                                            text = if (isBn) "⏱️ টাইমার সম্পন্ন হয়েছে!" else "⏱️ Timer Complete!",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(1 to "1m", 5 to "5m", 10 to "10m", 25 to "25m").forEach { (mVal, label) ->
                                            FilterChip(
                                                selected = timerTotalSeconds == mVal * 60,
                                                onClick = {
                                                    timerRunning = false
                                                    timerDoneBanner = false
                                                    timerTotalSeconds = mVal * 60
                                                    timerRemainingSeconds = mVal * 60
                                                },
                                                label = { Text(label) }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = timerCustomMin,
                                            onValueChange = { timerCustomMin = it.filter(Char::isDigit).take(3) },
                                            label = { Text("Min") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = timerCustomSec,
                                            onValueChange = { timerCustomSec = it.filter(Char::isDigit).take(2) },
                                            label = { Text("Sec") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilledTonalButton(
                                            onClick = {
                                                val total = ((timerCustomMin.toIntOrNull() ?: 0) * 60 + (timerCustomSec.toIntOrNull() ?: 0)).coerceAtLeast(5)
                                                timerRunning = false
                                                timerDoneBanner = false
                                                timerTotalSeconds = total
                                                timerRemainingSeconds = total
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Set")
                                        }
                                    }

                                    Spacer(Modifier.height(2.dp))
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (timerRemainingSeconds == 0) timerRemainingSeconds = timerTotalSeconds
                                        timerDoneBanner = false
                                        timerRunning = !timerRunning
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("timer_start_btn")
                                ) {
                                    Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (timerRunning) "Pause" else "Start")
                                }
                                OutlinedButton(
                                    onClick = {
                                        timerRunning = false
                                        timerDoneBanner = false
                                        timerRemainingSeconds = timerTotalSeconds
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("timer_reset_btn")
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }

                else -> {
                    val mins = (stopwatchElapsedMs / 60000L)
                    val secs = (stopwatchElapsedMs % 60000L) / 1000L
                    val centis = (stopwatchElapsedMs % 1000L) / 10L
                    val formattedWatch = String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = formattedWatch,
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.testTag("stopwatch_display")
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { stopwatchRunning = !stopwatchRunning },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("stopwatch_start_btn")
                                        ) {
                                            Icon(if (stopwatchRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (stopwatchRunning) "Pause" else "Start")
                                        }
                                        FilledTonalButton(
                                            onClick = { stopwatchLaps = listOf(stopwatchElapsedMs) + stopwatchLaps },
                                            enabled = stopwatchElapsedMs > 0L,
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("stopwatch_lap_btn")
                                        ) {
                                            Icon(Icons.Default.Flag, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Lap")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                stopwatchRunning = false
                                                stopwatchElapsedMs = 0L
                                                stopwatchLaps = emptyList()
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("stopwatch_reset_btn")
                                        ) {
                                            Text("Reset")
                                        }
                                    }
                                }
                            }
                        }

                        items(stopwatchLaps.withIndex().toList()) { (idx, lapMs) ->
                            val lm = lapMs / 60000L
                            val ls = (lapMs % 60000L) / 1000L
                            val lc = (lapMs % 1000L) / 10L
                            Surface(shape = RoundedCornerShape(14.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Lap #${stopwatchLaps.size - idx}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(String.format(Locale.US, "%02d:%02d.%02d", lm, ls, lc), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
