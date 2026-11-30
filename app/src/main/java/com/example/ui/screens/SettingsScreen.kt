package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.calc.RuntimePerformanceProfile
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.theme.ThemeAppearance
import com.example.widget.ClockWeatherWidgetProvider
import com.example.widget.CurrentWeatherWidgetProvider
import com.example.widget.CompactForecastWidgetProvider
import com.example.widget.SkyPulseWidgetUpdater
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    runtimePerformance: RuntimePerformanceProfile,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateBilingualSafety: (Boolean) -> Unit = {},
    onUpdateTtsConfig: (Float, Float) -> Unit = { _, _ -> },
    onUpdateTheme: (ThemeAppearance) -> Unit,
    onUpdateFontStyle: (FontStylePreset) -> Unit,
    onUpdateBackgroundStyle: (BackgroundStyle) -> Unit,
    onUpdateAnimation: (AnimationLevel) -> Unit,
    onUpdatePerformanceMode: (PerformanceMode) -> Unit,
    onUpdateTempUnit: (TemperatureUnit) -> Unit,
    onUpdateWindUnit: (WindUnit) -> Unit,
    onUpdatePressureUnit: (PressureUnit) -> Unit,
    onUpdatePrecipitationUnit: (PrecipitationUnit) -> Unit,
    onUpdateVisibilityUnit: (VisibilityUnit) -> Unit,
    onUpdateTimeFormat: (TimeFormatPreference) -> Unit,
    onUpdateAqiScale: (AqiScalePreference) -> Unit,
    onUpdateCoordinateFormat: (CoordinateFormat) -> Unit,
    onUpdateCombineWeatherApis: (Boolean) -> Unit,
    onUpdateProvider: (Boolean, ProviderId) -> Unit,
    onUpdateNotifications: (NotificationSettings) -> Unit,
    onUpdateAmbientVolume: (Float) -> Unit,
    onUpdateAmbientTimer: (Int) -> Unit,
    onUpdateWallpaperStatic: (Boolean) -> Unit,
    onUpdateIconPack: (IconPackPreset) -> Unit,
    onUpdatePersonalKeys: (PersonalApiKeys) -> Unit,
    onUpdateCalendarCategories: (Set<CalendarEventCategory>) -> Unit = {},
    onUpdateGardenReminders: (Boolean, Boolean) -> Unit = { _, _ -> },
    onOpenApiManager: () -> Unit = {},
    onSendTestNotification: () -> Unit,
    onSendMorningBriefing: () -> Unit,
    onBack: () -> Unit,
    cacheStats: CacheStats = CacheStats(0, 0L),
    onRefreshCacheStats: () -> Unit = {},
    onClearCache: () -> Unit = {},
    onUpdateBatterySaver: (Boolean, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isBn = prefs.language == AppLanguage.BENGALI
    var keysDraft by remember(prefs.personalKeys) { mutableStateOf(prefs.personalKeys) }
    var keysSavedFeedback by remember { mutableStateOf(false) }
    var cacheClearedFeedback by remember { mutableStateOf<String?>(null) }
    var widgetPinFeedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { onRefreshCacheStats() }
    var pendingPreviewAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingPreviewAction?.invoke()
    }
    var voiceTester by remember { mutableStateOf<TextToSpeech?>(null) }
    LaunchedEffect(Unit) {
        voiceTester = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                voiceTester?.language = Locale.forLanguageTag(prefs.language.ttsTag)
                voiceTester?.setSpeechRate(prefs.ttsSpeechRate)
                voiceTester?.setPitch(prefs.ttsPitch)
            }
        }
    }
    LaunchedEffect(prefs.language, prefs.ttsSpeechRate, prefs.ttsPitch) {
        voiceTester?.language = Locale.forLanguageTag(prefs.language.ttsTag)
        voiceTester?.setSpeechRate(prefs.ttsSpeechRate)
        voiceTester?.setPitch(prefs.ttsPitch)
    }
    DisposableEffect(Unit) {
        onDispose {
            voiceTester?.stop()
            voiceTester?.shutdown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_settings)) },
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
                    .widthIn(max = 720.dp)
                    .testTag("settings_screen_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Advanced Language, RTL & Voice Studio
                item {
                    SettingsSection(strings.settingsLanguageSection) {
                        Text(
                            "14 UI, News & Voice languages (${AppLanguage.entries.count { it.isRtl }} RTL supported)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowChipGroup(
                            items = AppLanguage.entries,
                            selected = prefs.language,
                            labelFor = { "${it.displayName} (${it.englishName})${if (it.isRtl) " · RTL" else ""}" },
                            onSelect = onUpdateLanguage
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.bilingualSafetyTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(strings.bilingualSafetySubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = prefs.bilingualSafetyMode,
                                onCheckedChange = onUpdateBilingualSafety,
                                modifier = Modifier.testTag("settings_bilingual_safety")
                            )
                        }
                        Text(
                            "${strings.ttsSpeedLabel}: ${String.format(Locale.US, "%.2fx", prefs.ttsSpeechRate)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = prefs.ttsSpeechRate,
                            onValueChange = { onUpdateTtsConfig(it, prefs.ttsPitch) },
                            valueRange = 0.6f..1.6f
                        )
                        Text(
                            "${strings.ttsPitchLabel}: ${String.format(Locale.US, "%.2fx", prefs.ttsPitch)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = prefs.ttsPitch,
                            onValueChange = { onUpdateTtsConfig(prefs.ttsSpeechRate, it) },
                            valueRange = 0.7f..1.4f
                        )
                        OutlinedButton(
                            onClick = {
                                val sample = "${strings.alertsCenterTitle}. ${strings.disasterTipsTitle}."
                                voiceTester?.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "settings_test")
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_test_voice")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.testVoiceButton)
                        }
                    }
                }

                // Custom Fonts, Themes & Backgrounds
                item {
                    SettingsSection("Custom Typography, Theme & Icon Packs") {
                        Text("Font Style", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(
                            items = FontStylePreset.entries,
                            selected = prefs.fontStyle,
                            labelFor = { it.label },
                            onSelect = onUpdateFontStyle
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Theme Appearance", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(
                            items = ThemeAppearance.entries,
                            selected = prefs.themeAppearance,
                            labelFor = { it.label },
                            onSelect = onUpdateTheme
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Atmospheric Background", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(
                            items = BackgroundStyle.entries,
                            selected = prefs.backgroundStyle,
                            labelFor = { it.label },
                            onSelect = onUpdateBackgroundStyle
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Weather Icon Pack Style", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(
                            items = IconPackPreset.entries,
                            selected = prefs.iconPack,
                            labelFor = { it.label },
                            onSelect = onUpdateIconPack
                        )
                    }
                }

                // 1 GB RAM Mode & Animation Optimization
                item {
                    SettingsSection("Performance & 1 GB Low-RAM Optimization") {
                        Text(
                            "Detected Device RAM: ${runtimePerformance.totalRamMb} MB · Active Mode: ${runtimePerformance.effectiveMode.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowChipGroup(
                            items = PerformanceMode.entries,
                            selected = prefs.performanceMode,
                            labelFor = { it.label },
                            onSelect = onUpdatePerformanceMode
                        )
                        Text(
                            prefs.performanceMode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Weather Animation Level", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(
                            items = AnimationLevel.entries,
                            selected = prefs.animationLevel,
                            labelFor = { it.label },
                            onSelect = onUpdateAnimation
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Static Live Wallpaper Fallback")
                            Switch(checked = prefs.liveWallpaperStaticFallback, onCheckedChange = onUpdateWallpaperStatic)
                        }
                    }
                }

                // Battery Saver & Power Optimization
                item {
                    SettingsSection(if (isBn) "ব্যাটারি সেভার ও পাওয়ার" else "Battery Saver & Power") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.BatterySaver, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(if (isBn) "ব্যাটারি সেভার মোড" else "Battery Saver Mode", fontWeight = FontWeight.SemiBold)
                                }
                                Text(
                                    text = if (isBn) {
                                        "অ্যানিমেশন, ওয়ালপেপার FPS (১০ FPS) এবং ব্যাকগ্রাউন্ড খরচ কমায় · ব্যাটারি: ${runtimePerformance.systemBatteryPercent}%"
                                    } else {
                                        "Throttles UI & live wallpaper to 10 FPS and pauses heavy effects · Battery: ${runtimePerformance.systemBatteryPercent}%"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.batterySaverEnabled,
                                onCheckedChange = { onUpdateBatterySaver(it, prefs.autoBatterySaverOnLowBattery) },
                                modifier = Modifier.testTag("settings_battery_saver_switch")
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isBn) "লো ব্যাটারিতে স্বয়ংক্রিয় সেভার" else "Auto Battery Saver (≤ 20% or OS Saver)", fontWeight = FontWeight.Medium)
                            }
                            Switch(
                                checked = prefs.autoBatterySaverOnLowBattery,
                                onCheckedChange = { onUpdateBatterySaver(prefs.batterySaverEnabled, it) },
                                modifier = Modifier.testTag("settings_auto_battery_saver_switch")
                            )
                        }
                    }
                }

                // Storage & Clear Cache
                item {
                    val sizeKb = (cacheStats.totalBytes / 1024.0)
                    val formattedSize = if (sizeKb >= 1024.0) {
                        String.format(Locale.US, "%.2f MB", sizeKb / 1024.0)
                    } else {
                        String.format(Locale.US, "%.1f KB", sizeKb)
                    }
                    SettingsSection(if (isBn) "স্টোরেজ ও ক্যাশ পরিষ্কার" else "Storage & Clear Cache") {
                        Text(
                            text = if (isBn) {
                                "ক্যাশড পেলোড: ${cacheStats.payloadCount} টি · আনুমানিক আকার: $formattedSize"
                            } else {
                                "Cached payloads: ${cacheStats.payloadCount} · Disk cache: $formattedSize"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.testTag("settings_cache_size_label")
                        )
                        Button(
                            onClick = {
                                onClearCache()
                                cacheClearedFeedback = if (isBn) "সব ক্যাশ সফলভাবে পরিষ্কার হয়েছে ✓" else "All weather & temp caches cleared ✓"
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_clear_cache_btn")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBn) "ক্যাশ পরিষ্কার করুন" else "Clear Cache")
                        }
                        if (!cacheClearedFeedback.isNullOrBlank()) {
                            Text(
                                text = cacheClearedFeedback!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Home Screen Widgets Pinning
                item {
                    SettingsSection(if (isBn) "হোম স্ক্রিন উইজেট" else "Home Screen Widgets") {
                        Text(
                            text = if (isBn) "ক্লক, বিশ্ব সময়, বাংলা ও হিজরি তারিখ এবং আবহাওয়া উইজেট যোগ করুন।" else "Pin Clock + Calendar + Weather or Current/Forecast widgets to your launcher.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val ok = SkyPulseWidgetUpdater.requestPinWidget(context, ClockWeatherWidgetProvider::class.java)
                                    widgetPinFeedback = if (ok) "Clock & Calendar widget pin requested ✓" else "Launcher pinning unavailable — add from launcher widget drawer"
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_pin_clock_widget_btn")
                            ) {
                                Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Clock+Weather", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val ok = SkyPulseWidgetUpdater.requestPinWidget(context, CurrentWeatherWidgetProvider::class.java)
                                    widgetPinFeedback = if (ok) "Current Weather widget pin requested ✓" else "Launcher pinning unavailable — add from launcher widget drawer"
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_pin_current_widget_btn")
                            ) {
                                Text("Current", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val ok = SkyPulseWidgetUpdater.requestPinWidget(context, CompactForecastWidgetProvider::class.java)
                                    widgetPinFeedback = if (ok) "Forecast widget pin requested ✓" else "Launcher pinning unavailable — add from launcher widget drawer"
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Forecast", maxLines = 1)
                            }
                        }
                        if (!widgetPinFeedback.isNullOrBlank()) {
                            Text(
                                text = widgetPinFeedback!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Expanded All Units & Formats
                item {
                    SettingsSection("All Units & Measurement Scales") {
                        Text("Temperature", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(TemperatureUnit.entries, prefs.temperatureUnit, { it.symbol }, onUpdateTempUnit)
                        Text("Wind Speed & Scale", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(WindUnit.entries, prefs.windUnit, { it.symbol }, onUpdateWindUnit)
                        Text("Atmospheric Pressure", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(PressureUnit.entries, prefs.pressureUnit, { it.symbol }, onUpdatePressureUnit)
                        Text("Precipitation Amount", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(PrecipitationUnit.entries, prefs.precipitationUnit, { it.symbol }, onUpdatePrecipitationUnit)
                        Text("Visibility Distance", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(VisibilityUnit.entries, prefs.visibilityUnit, { it.symbol }, onUpdateVisibilityUnit)
                        Text("Clock Time Format", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(TimeFormatPreference.entries, prefs.timeFormat, { it.label }, onUpdateTimeFormat)
                        Text("Air Quality Index Scale", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(AqiScalePreference.entries, prefs.aqiScale, { it.label }, onUpdateAqiScale)
                        Text("Coordinate Format", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(CoordinateFormat.entries, prefs.coordinateFormat, { it.label }, onUpdateCoordinateFormat)
                    }
                }

                // Provider Selection + Combine Weather APIs
                item {
                    SettingsSection("Weather Data Provider & API Fusion") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Combine Weather APIs (Optional Ensemble)", fontWeight = FontWeight.SemiBold)
                                Text("Queries Open-Meteo, MET Norway & configured APIs in parallel and blends consensus telemetry", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = prefs.combineWeatherApis,
                                onCheckedChange = onUpdateCombineWeatherApis,
                                modifier = Modifier.testTag("settings_combine_apis")
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Automatic Smart Fallback", fontWeight = FontWeight.SemiBold)
                                Text("Uses Open-Meteo → MET Norway → Configured keys", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = prefs.autoProvider,
                                onCheckedChange = { onUpdateProvider(it, prefs.selectedProvider) },
                                modifier = Modifier.testTag("settings_auto_provider")
                            )
                        }
                        if (!prefs.autoProvider) {
                            FlowChipGroup(
                                items = ProviderId.entries.filter { it != ProviderId.BMD },
                                selected = prefs.selectedProvider,
                                labelFor = { it.displayName },
                                onSelect = { onUpdateProvider(false, it) }
                            )
                        }
                    }
                }

                // Notifications, Morning Briefing, BWOT, Worldwide & Astronomy
                item {
                    val ns = prefs.notificationSettings
                    SettingsSection("Notifications, Morning Briefing & Warnings") {
                        ToggleRow("Enable All Notifications", ns.enabled) { onUpdateNotifications(ns.copy(enabled = it)) }
                        ToggleRow("Daily Morning Weather Briefing", ns.dailySummaryEnabled) { onUpdateNotifications(ns.copy(dailySummaryEnabled = it)) }
                        if (ns.enabled && ns.dailySummaryEnabled) {
                            val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", ns.dailyHour, ns.dailyMinute)
                            Text(
                                text = "Morning Briefing Time: $formattedTime (uses live GPS location if permitted, else default city)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val presets = listOf(6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0, 9 to 0)
                            FlowChipGroup(
                                items = presets,
                                selected = ns.dailyHour to ns.dailyMinute,
                                labelFor = { (h, m) -> String.format(java.util.Locale.US, "%02d:%02d", h, m) },
                                onSelect = { (h, m) -> onUpdateNotifications(ns.copy(dailyHour = h, dailyMinute = m)) }
                            )
                        }
                        ToggleRow("Rain & Storm Approaching", ns.rainAlertsEnabled) { onUpdateNotifications(ns.copy(rainAlertsEnabled = it)) }
                        ToggleRow("Severe Weather & BMD Warnings", ns.severeWeatherEnabled) { onUpdateNotifications(ns.copy(severeWeatherEnabled = it)) }
                        ToggleRow("BWOT Kalboishakhi & Convective Alerts", ns.bwotAlertsEnabled) { onUpdateNotifications(ns.copy(bwotAlertsEnabled = it)) }
                        ToggleRow("Air Quality Advisories", ns.aqiAlertsEnabled) { onUpdateNotifications(ns.copy(aqiAlertsEnabled = it)) }
                        ToggleRow("Nearby Disasters (within radius)", ns.disasterAlertsEnabled) { onUpdateNotifications(ns.copy(disasterAlertsEnabled = it)) }
                        ToggleRow("Worldwide Critical Hazard Alerts", ns.worldwideAlertsEnabled) { onUpdateNotifications(ns.copy(worldwideAlertsEnabled = it)) }
                        ToggleRow("Special Astronomy Event Reminders", ns.astronomyRemindersEnabled) { onUpdateNotifications(ns.copy(astronomyRemindersEnabled = it)) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.ongoingNotificationLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = ns.ongoingWeatherNotification,
                                onCheckedChange = { onUpdateNotifications(ns.copy(ongoingWeatherNotification = it)) },
                                modifier = Modifier.testTag("settings_ongoing_notif")
                            )
                        }

                        Text("Nearby Disaster Radius: ${ns.disasterRadiusKm} km", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = ns.disasterRadiusKm.toFloat(),
                            onValueChange = { onUpdateNotifications(ns.copy(disasterRadiusKm = it.toInt())) },
                            valueRange = 100f..2000f
                        )
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pendingPreviewAction = onSendMorningBriefing
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendMorningBriefing()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_send_morning_briefing")
                        ) {
                            Text("Send Morning Briefing Now")
                        }
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pendingPreviewAction = onSendTestNotification
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestNotification()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Send Quick-View Notification Now")
                        }
                    }
                }

                // Ambient Audio Settings
                item {
                    SettingsSection("Ambient Audio Controls") {
                        Text("Volume: ${(prefs.ambientVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = prefs.ambientVolume,
                            onValueChange = onUpdateAmbientVolume,
                            valueRange = 0f..1f
                        )
                        Text("Auto-Stop Timer", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(
                            items = listOf(15, 30, 60, 0),
                            selected = prefs.ambientAutoStopMinutes,
                            labelFor = { if (it == 0) "Continuous" else "${it}m" },
                            onSelect = onUpdateAmbientTimer
                        )
                    }
                }

                // Garden Reminders & Calendar Event Categories
                item {
                    SettingsSection(if (isBn) "বাগান রিমাইন্ডার ও পঞ্জিকা ইভেন্ট" else "${strings.gardenTitle} & ${strings.calendarTitle}") {
                        ToggleRow(strings.wateringReminderLabel, prefs.gardenWateringReminderEnabled) {
                            onUpdateGardenReminders(it, prefs.gardenPlantingReminderEnabled)
                        }
                        ToggleRow(strings.plantingReminderLabel, prefs.gardenPlantingReminderEnabled) {
                            onUpdateGardenReminders(prefs.gardenWateringReminderEnabled, it)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(strings.eventCategoriesTitle, style = MaterialTheme.typography.labelLarge)
                        CalendarEventCategory.entries.forEach { cat ->
                            val enabled = cat in prefs.enabledCalendarCategories
                            ToggleRow(if (isBn) cat.labelBn else cat.labelEn, enabled) { checked ->
                                val next = prefs.enabledCalendarCategories.toMutableSet()
                                if (checked) next.add(cat) else next.remove(cat)
                                onUpdateCalendarCategories(next)
                            }
                        }
                    }
                }

                // Optional Personal AI & Commercial Provider Keys (no key validation gate — paste anything personal)
                item {
                    SettingsSection(if (isBn) "ঐচ্ছিক এপিআই ও AI কী" else "Optional Personal API & AI Keys") {
                        Text(
                            "No API key is required for core weather, AQI, radar, astronomy, or Today AI Analysis. Paste any personal AI or weather key below with 1 tap — no strict key-format gate is enforced.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ToggleRow("Enable Optional Personal AI Brief & Chat", keysDraft.personalAiEnabled) {
                            keysDraft = keysDraft.copy(personalAiEnabled = it)
                        }
                        Text("Select AI Provider", style = MaterialTheme.typography.labelLarge)
                        FlowChipGroup(
                            items = AiProviderType.entries,
                            selected = keysDraft.aiProvider,
                            labelFor = { it.label },
                            onSelect = {
                                keysDraft = keysDraft.copy(
                                    aiProvider = it,
                                    personalAiEndpoint = it.defaultEndpoint,
                                    personalAiModel = it.defaultModel
                                )
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = keysDraft.personalAiEndpoint.ifBlank { keysDraft.aiProvider.defaultEndpoint },
                            onValueChange = { keysDraft = keysDraft.copy(personalAiEndpoint = it) },
                            label = { Text("AI Endpoint URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = keysDraft.personalAiModel.ifBlank { keysDraft.aiProvider.defaultModel },
                            onValueChange = { keysDraft = keysDraft.copy(personalAiModel = it) },
                            label = { Text("AI Model ID (optional override)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PasteableKeyField(
                            value = keysDraft.personalAiKey,
                            onValueChange = {
                                keysDraft = keysDraft.copy(
                                    personalAiKey = it,
                                    personalAiEnabled = it.isNotBlank()
                                )
                            },
                            label = "Personal AI API Key (${keysDraft.aiProvider.label})"
                        )
                        PasteableKeyField(
                            value = keysDraft.weatherApiKey,
                            onValueChange = { keysDraft = keysDraft.copy(weatherApiKey = it) },
                            label = "WeatherAPI Personal Key (optional)"
                        )
                        PasteableKeyField(
                            value = keysDraft.accuWeatherKey,
                            onValueChange = { keysDraft = keysDraft.copy(accuWeatherKey = it) },
                            label = "AccuWeather Personal Key (optional)"
                        )
                        PasteableKeyField(
                            value = keysDraft.tomorrowIoKey,
                            onValueChange = { keysDraft = keysDraft.copy(tomorrowIoKey = it) },
                            label = "Tomorrow.io Personal Key (optional)"
                        )
                        PasteableKeyField(
                            value = keysDraft.weatherbitKey,
                            onValueChange = { keysDraft = keysDraft.copy(weatherbitKey = it) },
                            label = "Weatherbit Personal Key (optional)"
                        )
                        PasteableKeyField(
                            value = keysDraft.googleWeatherKey,
                            onValueChange = { keysDraft = keysDraft.copy(googleWeatherKey = it) },
                            label = "Google Weather API Key (optional)"
                        )
                        OutlinedTextField(
                            value = keysDraft.bmdCustomFeedUrl,
                            onValueChange = { keysDraft = keysDraft.copy(bmdCustomFeedUrl = it) },
                            label = { Text("Authorized BMD Feed URL (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val normalized = if (keysDraft.personalAiKey.isNotBlank()) {
                                    keysDraft.copy(personalAiEnabled = true)
                                } else keysDraft
                                keysDraft = normalized
                                onUpdatePersonalKeys(normalized)
                                keysSavedFeedback = true
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_save_keys")
                        ) {
                            Text(if (keysSavedFeedback) "Saved Optional Keys ✓" else "Save Optional Keys")
                        }
                        OutlinedButton(
                            onClick = onOpenApiManager,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_open_api_manager")
                        ) {
                            Text(if (isBn) "সব প্রোভাইডার ও এপিআই ম্যানেজার খুলুন" else "Open Full 11-Domain API & Provider Manager")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PasteableKeyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    val clipboard = LocalClipboardManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        trailingIcon = {
            Row {
                IconButton(onClick = {
                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                    if (clip.isNotBlank()) onValueChange(clip)
                }) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste API key from clipboard")
                }
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear key")
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> FlowChipGroup(
    items: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(labelFor(item)) }
            )
        }
    }
}
