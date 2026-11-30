package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.NetworkClient
import com.example.data.remote.PersonalAiAdvisorClient
import com.example.data.remote.isConfiguredApiKey
import com.example.domain.calc.GeoUtils
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.UiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ChatMessage(
    val sender: String,
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false,
    val originalPrompt: String? = null
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiChatBotScreen(
    weatherBundle: WeatherBundle?,
    aqiState: UiState<AirQualityData>,
    astronomy: AstronomySnapshot?,
    prefs: UserPreferences,
    networkClient: NetworkClient,
    onBack: () -> Unit,
    onSavePersonalKeys: (PersonalApiKeys) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val advisorClient = remember { PersonalAiAdvisorClient(networkClient) }
    val personalKeys = prefs.personalKeys
    val aqiData = (aqiState as? UiState.Success)?.data

    var keysDraft by remember(personalKeys) { mutableStateOf(personalKeys) }
    var showConfigPanel by remember { mutableStateOf(!personalKeys.personalAiKey.isConfiguredApiKey()) }
    var testStatusMessage by remember { mutableStateOf<String?>(null) }
    var isTestingKey by remember { mutableStateOf(false) }
    var isDetectingModels by remember { mutableStateOf(false) }
    var detectedModels by remember(keysDraft.aiProvider) {
        mutableStateOf(advisorClient.recommendedModelsFor(keysDraft.aiProvider))
    }

    val effectiveKeys = if (keysDraft.personalAiKey.isConfiguredApiKey()) {
        keysDraft.copy(personalAiEnabled = true)
    } else {
        keysDraft
    }
    val hasActiveKey = effectiveKeys.personalAiKey.isConfiguredApiKey()

    var inputMessage by remember { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    sender = if (hasActiveKey) {
                        "SkyPulse · ${effectiveKeys.aiProvider.label}"
                    } else {
                        "SkyPulse Safety Advisor"
                    },
                    text = if (hasActiveKey) {
                        "Connected to ${effectiveKeys.aiProvider.label} (${effectiveKeys.personalAiModel.ifBlank { effectiveKeys.aiProvider.defaultModel }}). Ask anything about today's weather, outfits, hydration, foods or storms."
                    } else {
                        "Ask me what to wear today, how much water to drink, which foods to eat or avoid, storm/AQI risks, or tonight's moon & stargazing window. Tap the key icon above to connect your own ChatGPT, Gemini, OpenRouter, Groq, Claude or DeepSeek API key."
                    },
                    isUser = false
                )
            )
        )
    }
    var isThinking by remember { mutableStateOf(false) }

    val quickPrompts = listOf(
        "What should I wear?",
        "Water & hydration plan",
        "Foods to eat & avoid",
        "Rain & storm safety",
        "Tonight's moon & stars"
    )

    fun buildContextSummary(): String {
        val cur = weatherBundle?.current
        val aiAnalysis = weatherBundle?.todayAiAnalysis
        return buildString {
            append("City: ${weatherBundle?.location?.name ?: "Unknown"}. ")
            if (cur != null) {
                append("Temp: ${GeoUtils.formatTemperature(cur.temperatureC, prefs.temperatureUnit)}, Feels: ${GeoUtils.formatTemperature(cur.feelsLikeC, prefs.temperatureUnit)}, ")
                append("Condition: ${cur.conditionLabel}, Humidity: ${cur.humidityPercent ?: "--"}%, Wind: ${GeoUtils.formatWind(cur.windSpeedKmh, prefs.windUnit)}, ")
                append("UV: ${cur.uvIndex ?: "--"}, Rain Prob: ${cur.rainProbabilityPercent ?: "--"}%. ")
            }
            if (aqiData?.usAqi != null) {
                append("US AQI: ${aqiData.usAqi} (${aqiData.category.label}). ")
            }
            if (aiAnalysis != null) {
                append("Guidance summary: ${aiAnalysis.wardrobeAndHealthTips.joinToString(" | ")}. ")
            }
            if (astronomy != null) {
                append("Moon: ${astronomy.moon.phaseType.label} (${astronomy.moon.illuminationPercent.roundToInt()}%), Stargazing ${astronomy.stargazingScore}/100.")
            }
        }
    }

    fun sendQuestion(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank() || isThinking) return
        val historySnapshot = messages
            .filter { !it.isError }
            .map { (if (it.isUser) "User" else "Assistant") to it.text }
        messages = messages + ChatMessage("You", text, true)
        inputMessage = ""
        isThinking = true

        scope.launch {
            val active = if (keysDraft.personalAiKey.isConfiguredApiKey()) {
                val synced = keysDraft.copy(personalAiEnabled = true)
                if (synced != prefs.personalKeys) {
                    onSavePersonalKeys(synced)
                }
                synced
            } else {
                keysDraft
            }

            if (active.personalAiKey.isConfiguredApiKey()) {
                val aiRes = advisorClient.generateChatReply(active, buildContextSummary(), historySnapshot, text)
                if (aiRes.isSuccess) {
                    messages = messages + ChatMessage(
                        sender = "AI · ${active.aiProvider.label}",
                        text = aiRes.getOrThrow(),
                        isUser = false
                    )
                } else {
                    val errDetail = aiRes.exceptionOrNull()?.message ?: "Unknown API failure"
                    messages = messages + ChatMessage(
                        sender = "AI Error · ${active.aiProvider.label}",
                        text = "Live API call failed ($errDetail). Check your ${active.aiProvider.label} API key, model ID, or network access.",
                        isUser = false,
                        isError = true,
                        originalPrompt = text
                    )
                }
            } else {
                messages = messages + ChatMessage(
                    sender = "SkyPulse Offline Advisor",
                    text = buildDeterministicAdvisorReply(
                        question = text,
                        weatherBundle = weatherBundle,
                        aqiData = aqiData,
                        astronomy = astronomy,
                        prefs = prefs
                    ),
                    isUser = false
                )
            }
            isThinking = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(strings.aiChatTitle)
                        Text(
                            text = if (hasActiveKey) {
                                "Live AI: ${effectiveKeys.aiProvider.label} · ${effectiveKeys.personalAiModel.ifBlank { effectiveKeys.aiProvider.defaultModel }}"
                            } else {
                                "Offline Meteorological & Health Advisor"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showConfigPanel = !showConfigPanel },
                        modifier = Modifier.size(48.dp).testTag("ai_chat_config_toggle")
                    ) {
                        Icon(
                            Icons.Default.Key,
                            contentDescription = "Configure AI Provider & API Key",
                            tint = if (hasActiveKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedVisibility(visible = showConfigPanel) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("ai_chat_config_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.aiConfigureProviderLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(AiProviderType.entries) { prov ->
                                FilterChip(
                                    selected = keysDraft.aiProvider == prov,
                                    onClick = {
                                        keysDraft = keysDraft.copy(
                                            aiProvider = prov,
                                            personalAiEndpoint = prov.defaultEndpoint,
                                            personalAiModel = prov.defaultModel
                                        )
                                        testStatusMessage = null
                                    },
                                    label = { Text(prov.label, maxLines = 1) },
                                    modifier = Modifier.testTag("ai_provider_chip_${prov.name.lowercase()}")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = keysDraft.personalAiKey,
                            onValueChange = { raw ->
                                val autoProv = advisorClient.detectProviderFromKey(raw)
                                keysDraft = if (autoProv != null && autoProv != keysDraft.aiProvider) {
                                    keysDraft.copy(
                                        aiProvider = autoProv,
                                        personalAiEndpoint = autoProv.defaultEndpoint,
                                        personalAiModel = autoProv.defaultModel,
                                        personalAiKey = raw,
                                        personalAiEnabled = raw.isConfiguredApiKey()
                                    )
                                } else {
                                    keysDraft.copy(
                                        personalAiKey = raw,
                                        personalAiEnabled = raw.isConfiguredApiKey()
                                    )
                                }
                                testStatusMessage = if (autoProv != null) "Auto-detected ${autoProv.label} key prefix" else null
                            },
                            label = { Text("${keysDraft.aiProvider.label} API Key") },
                            singleLine = true,
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val clip = clipboard.getText()?.text?.trim().orEmpty()
                                            if (clip.isNotBlank()) {
                                                val autoProv = advisorClient.detectProviderFromKey(clip)
                                                keysDraft = if (autoProv != null) {
                                                    keysDraft.copy(
                                                        aiProvider = autoProv,
                                                        personalAiEndpoint = autoProv.defaultEndpoint,
                                                        personalAiModel = autoProv.defaultModel,
                                                        personalAiKey = clip,
                                                        personalAiEnabled = clip.isConfiguredApiKey()
                                                    )
                                                } else {
                                                    keysDraft.copy(
                                                        personalAiKey = clip,
                                                        personalAiEnabled = clip.isConfiguredApiKey()
                                                    )
                                                }
                                                testStatusMessage = if (autoProv != null) "Pasted & auto-detected ${autoProv.label}" else null
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentPaste, contentDescription = "Paste API Key")
                                    }
                                    if (keysDraft.personalAiKey.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                keysDraft = keysDraft.copy(personalAiKey = "", personalAiEnabled = false)
                                                testStatusMessage = null
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear Key")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("ai_chat_key_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = keysDraft.personalAiModel.ifBlank { keysDraft.aiProvider.defaultModel },
                                onValueChange = { keysDraft = keysDraft.copy(personalAiModel = it) },
                                label = { Text("Model ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = keysDraft.personalAiEndpoint.ifBlank { keysDraft.aiProvider.defaultEndpoint },
                                onValueChange = { keysDraft = keysDraft.copy(personalAiEndpoint = it) },
                                label = { Text("Endpoint URL") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (detectedModels.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("ai_detected_models_row")
                            ) {
                                items(detectedModels) { modelId ->
                                    val activeModel = keysDraft.personalAiModel.ifBlank { keysDraft.aiProvider.defaultModel }
                                    FilterChip(
                                        selected = activeModel == modelId,
                                        onClick = { keysDraft = keysDraft.copy(personalAiModel = modelId) },
                                        label = { Text(modelId, maxLines = 1) }
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val saved = keysDraft.copy(
                                        personalAiKey = keysDraft.personalAiKey.trim(),
                                        personalAiEnabled = keysDraft.personalAiKey.isConfiguredApiKey()
                                    )
                                    keysDraft = saved
                                    onSavePersonalKeys(saved)
                                    testStatusMessage = if (saved.personalAiEnabled) {
                                        "Saved ${saved.aiProvider.label} key ✓"
                                    } else {
                                        "Cleared personal key — offline mode active"
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ai_chat_save_key")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save Key")
                            }
                            OutlinedButton(
                                enabled = keysDraft.personalAiKey.isConfiguredApiKey() && !isDetectingModels,
                                onClick = {
                                    scope.launch {
                                        isDetectingModels = true
                                        val res = advisorClient.autoDetectProviderAndModels(keysDraft)
                                        res.fold(
                                            onSuccess = { det ->
                                                detectedModels = det.models
                                                keysDraft = keysDraft.copy(
                                                    aiProvider = det.detectedProvider,
                                                    personalAiEndpoint = det.detectedProvider.defaultEndpoint,
                                                    personalAiModel = det.recommendedModel,
                                                    personalAiEnabled = true
                                                )
                                                onSavePersonalKeys(keysDraft)
                                                testStatusMessage = det.statusMessage
                                            },
                                            onFailure = { err ->
                                                testStatusMessage = "Auto-Detect Failed: ${err.message ?: "Error"}"
                                            }
                                        )
                                        isDetectingModels = false
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ai_auto_detect_btn")
                            ) {
                                Text(if (isDetectingModels) "Detecting..." else "Auto-Detect", maxLines = 1)
                            }
                            OutlinedButton(
                                enabled = keysDraft.personalAiKey.isConfiguredApiKey() && !isTestingKey,
                                onClick = {
                                    scope.launch {
                                        isTestingKey = true
                                        val clean = keysDraft.copy(
                                            personalAiKey = keysDraft.personalAiKey.trim(),
                                            personalAiEnabled = true
                                        )
                                        onSavePersonalKeys(clean)
                                        val res = advisorClient.testConnection(clean)
                                        testStatusMessage = res.fold(
                                            onSuccess = { reply -> "Connected ✓ (${clean.aiProvider.label}): ${reply.take(60)}" },
                                            onFailure = { err -> "Test Failed: ${err.message ?: "Error"}" }
                                        )
                                        isTestingKey = false
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ai_chat_test_key")
                            ) {
                                Icon(Icons.Default.WifiTethering, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isTestingKey) "Testing..." else "Test", maxLines = 1)
                            }
                        }
                        if (!testStatusMessage.isNullOrBlank()) {
                            Text(
                                text = testStatusMessage!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (testStatusMessage!!.contains("Failed", ignoreCase = true)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                msg.isError -> MaterialTheme.colorScheme.errorContainer
                                msg.isUser -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = when {
                                msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                                msg.isUser -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            tonalElevation = 2.dp,
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(msg.sender, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                if (msg.isError && !msg.originalPrompt.isNullOrBlank()) {
                                    TextButton(
                                        onClick = {
                                            val fallback = buildDeterministicAdvisorReply(
                                                question = msg.originalPrompt,
                                                weatherBundle = weatherBundle,
                                                aqiData = aqiData,
                                                astronomy = astronomy,
                                                prefs = prefs
                                            )
                                            messages = messages + ChatMessage("SkyPulse Offline Advisor", fallback, false)
                                        },
                                        modifier = Modifier.testTag("ai_chat_offline_fallback_btn")
                                    ) {
                                        Text("Use Offline Answer Instead")
                                    }
                                }
                            }
                        }
                    }
                }
                if (isThinking) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            tonalElevation = 1.dp
                        ) {
                            Text(
                                text = if (hasActiveKey) "Contacting ${effectiveKeys.aiProvider.label}..." else "Analyzing telemetry...",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickPrompts) { prompt ->
                        SuggestionChip(
                            onClick = { sendQuestion(prompt) },
                            label = { Text(prompt, maxLines = 1) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputMessage,
                        onValueChange = { inputMessage = it },
                        placeholder = { Text("Ask about clothes, water, food or weather...") },
                        modifier = Modifier.weight(1f).testTag("ai_chat_input"),
                        singleLine = true
                    )
                    IconButton(
                        onClick = { sendQuestion(inputMessage) },
                        modifier = Modifier.size(50.dp).testTag("ai_chat_send"),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                    }
                }
            }
        }
    }
}

private fun buildDeterministicAdvisorReply(
    question: String,
    weatherBundle: WeatherBundle?,
    aqiData: AirQualityData?,
    astronomy: AstronomySnapshot?,
    prefs: UserPreferences
): String {
    val cur = weatherBundle?.current
    val loc = weatherBundle?.location?.name ?: "your location"
    val tips = weatherBundle?.todayAiAnalysis?.wardrobeAndHealthTips.orEmpty()

    return when {
        question.contains("wear", true) || question.contains("cloth", true) || question.contains("outfit", true) -> {
            val wearTip = tips.firstOrNull { it.startsWith("What to Wear") }
            val temp = GeoUtils.formatTemperature(cur?.temperatureC, prefs.temperatureUnit)
            val feels = GeoUtils.formatTemperature(cur?.feelsLikeC, prefs.temperatureUnit)
            val uv = if ((cur?.uvIndex ?: 0.0) >= 6.0) " Also bring UV sunglasses & SPF 30+ sunscreen." else ""
            val aqi = if ((aqiData?.usAqi ?: 0) >= 120) " Wear an N95 mask outdoors (AQI ${aqiData?.usAqi})." else ""
            (wearTip ?: "At $loc ($temp, feels $feels), wear breathable cotton layers.") + uv + aqi
        }
        question.contains("water", true) || question.contains("drink", true) || question.contains("hydrat", true) -> {
            tips.firstOrNull { it.startsWith("Water") }
                ?: "Drink 2.5L–3.5L (10–14 glasses) of water evenly through the day; add electrolytes if walking outdoors."
        }
        question.contains("food", true) || question.contains("eat", true) || question.contains("avoid", true) -> {
            val foodTips = tips.filter { it.contains("Food", ignoreCase = true) }
            if (foodTips.isNotEmpty()) foodTips.joinToString(" ")
            else "Eat fresh hydrating produce (cucumber, citrus, light soups). Avoid heavy fried/oily meals during high heat or uncovered street foods during rain."
        }
        question.contains("moon", true) || question.contains("star", true) || question.contains("astro", true) -> {
            if (astronomy != null) {
                "Tonight's sky at $loc: ${astronomy.moon.phaseType.label} (${astronomy.moon.illuminationPercent.roundToInt()}% lit, next Full Moon ${astronomy.moon.nextFullMoonDate}, New Moon ${astronomy.moon.nextNewMoonDate}). Stargazing index is ${astronomy.stargazingScore}/100 (${astronomy.stargazingLabel})."
            } else {
                "Open the Astronomy screen for moon phase dates, visible constellations, and special event reminders."
            }
        }
        else -> {
            val summary = weatherBundle?.summaryLines?.joinToString(" ") ?: "Current telemetry is up to date."
            val advice = weatherBundle?.dailyAdvisorLines?.take(2)?.joinToString(" ") ?: ""
            "$loc: $summary $advice".trim()
        }
    }
}
