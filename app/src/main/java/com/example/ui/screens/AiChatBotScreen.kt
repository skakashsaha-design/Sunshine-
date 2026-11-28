package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.NetworkClient
import com.example.data.remote.PersonalAiAdvisorClient
import com.example.domain.calc.GeoUtils
import com.example.domain.model.*
import com.example.ui.UiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ChatMessage(
    val sender: String,
    val text: String,
    val isUser: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatBotScreen(
    weatherBundle: WeatherBundle?,
    aqiState: UiState<AirQualityData>,
    astronomy: AstronomySnapshot?,
    prefs: UserPreferences,
    networkClient: NetworkClient,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val advisorClient = remember { PersonalAiAdvisorClient(networkClient) }
    val personalKeys = prefs.personalKeys
    val aqiData = (aqiState as? UiState.Success)?.data

    var inputMessage by remember { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    sender = if (personalKeys.personalAiEnabled && personalKeys.personalAiKey.isNotBlank()) {
                        "SkyPulse · ${personalKeys.aiProvider.label}"
                    } else {
                        "SkyPulse Safety Advisor"
                    },
                    text = "Ask me what to wear today, how much water to drink, which foods to eat or avoid, storm/AQI risks, or tonight's moon & stargazing window.",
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

    fun sendQuestion(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank() || isThinking) return
        val historySnapshot = messages.map { (if (it.isUser) "User" else "Assistant") to it.text }
        messages = messages + ChatMessage("You", text, true)
        inputMessage = ""
        isThinking = true

        scope.launch {
            val cur = weatherBundle?.current
            val aiAnalysis = weatherBundle?.todayAiAnalysis
            val contextSummary = buildString {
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

            val aiRes = if (personalKeys.personalAiEnabled && personalKeys.personalAiKey.isNotBlank()) {
                advisorClient.generateChatReply(personalKeys, contextSummary, historySnapshot, text)
            } else null

            val replySender = if (aiRes?.isSuccess == true) {
                "AI · ${personalKeys.aiProvider.label}"
            } else {
                "SkyPulse Advisor"
            }

            val replyText = aiRes?.getOrNull() ?: buildDeterministicAdvisorReply(
                question = text,
                weatherBundle = weatherBundle,
                aqiData = aqiData,
                astronomy = astronomy,
                prefs = prefs
            )

            messages = messages + ChatMessage(replySender, replyText, false)
            isThinking = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AI Weather & Safety Chat")
                        Text(
                            text = if (personalKeys.personalAiEnabled && personalKeys.personalAiKey.isNotBlank()) {
                                "Active: ${personalKeys.aiProvider.label}"
                            } else {
                                "Offline Meteorological & Health Advisor"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                            color = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (msg.isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            tonalElevation = 2.dp,
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(msg.sender, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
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
                            Text("Analyzing telemetry...", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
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
