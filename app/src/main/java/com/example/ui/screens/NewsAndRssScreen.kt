package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.NewsFeedSource
import com.example.domain.model.WeatherNewsArticle
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsAndRssScreen(
    currentLanguage: AppLanguage,
    articles: List<WeatherNewsArticle>,
    customFeeds: List<NewsFeedSource>,
    isLoading: Boolean,
    ttsSpeechRate: Float = 1.0f,
    ttsPitch: Float = 1.0f,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRefresh: () -> Unit,
    onAddCustomFeed: (String, String) -> Unit,
    onDeleteCustomFeed: (String) -> Unit,
    onBack: () -> Unit,
    activeLocationName: String? = null
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var speakingArticleId by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("All") }
    var customTitleInput by remember { mutableStateOf("") }
    var customRssInput by remember { mutableStateOf("") }

    fun toLocale(lang: AppLanguage): Locale = Locale.forLanguageTag(lang.ttsTag)

    LaunchedEffect(Unit) {
        onRefresh()
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = toLocale(currentLanguage)
                tts?.setSpeechRate(ttsSpeechRate)
                tts?.setPitch(ttsPitch)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { speakingArticleId = null }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { speakingArticleId = null }
                })
            }
        }
    }

    LaunchedEffect(currentLanguage, ttsSpeechRate, ttsPitch) {
        tts?.language = toLocale(currentLanguage)
        tts?.setSpeechRate(ttsSpeechRate)
        tts?.setPitch(ttsPitch)
        onRefresh()
    }

    DisposableEffect(Unit) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    val displayArticles = articles.ifEmpty {
        listOf(
            WeatherNewsArticle(
                id = "fallback_wmo",
                title = "Global & Local Meteorological Watch: Storms, Cyclones & Disasters",
                source = "WMO / Google News",
                publishedAt = "Live Feed",
                summary = "Tap refresh when online to load real-time localized news for ${activeLocationName ?: "your city"}, ReliefWeb & GDACS disaster reports, and USGS earthquakes.",
                category = "Weather",
                link = ""
            )
        )
    }

    val categories = listOf("All", "Local News", "Disaster News", "Weather", "Earthquakes", "Custom")
    val filteredArticles = remember(displayArticles, selectedCategory) {
        when (selectedCategory) {
            "All" -> displayArticles
            "Disaster News" -> displayArticles.filter {
                it.category.contains("Disaster", ignoreCase = true) || it.category.equals("Disasters", ignoreCase = true)
            }
            "Custom" -> displayArticles.filter {
                it.category.contains("Custom", ignoreCase = true) || it.category.contains("Weather API", ignoreCase = true)
            }
            else -> displayArticles.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (!activeLocationName.isNullOrBlank()) "${strings.newsRssTitle} · $activeLocationName"
                        else strings.newsRssTitle
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (speakingArticleId != null) {
                        IconButton(onClick = {
                            tts?.stop()
                            speakingArticleId = null
                        }) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop speaking")
                        }
                    } else {
                        IconButton(onClick = {
                            val combined = displayArticles.take(5).joinToString(". ") { "${it.title}. ${it.summary}" }
                            speakingArticleId = "all"
                            tts?.speak(combined, TextToSpeech.QUEUE_FLUSH, null, "all")
                        }) {
                            Icon(Icons.Default.Campaign, contentDescription = "Read top headlines aloud")
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.refreshLabel)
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
            // Language Filter Strip (updates both Google News RSS locale & Text-to-Speech voice)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(AppLanguage.entries) { lang ->
                    FilterChip(
                        selected = currentLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.displayName, maxLines = 1) }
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
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Live News (${filteredArticles.size})") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("news_custom_rss_tab")
                ) { Text("Custom RSS (${customFeeds.size})") }
            }

            if (selectedTab == 0) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .testTag("news_category_chips"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(categories) { cat ->
                        val tag = "news_chip_${cat.lowercase(Locale.US).replace(" ", "_")}"
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, maxLines = 1) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag(tag)
                        )
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp))
            }

            if (selectedTab == 1) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Subscribe to Custom RSS / Atom Feed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    item {
                        OutlinedTextField(
                            value = customTitleInput,
                            onValueChange = { customTitleInput = it },
                            label = { Text("Feed Name (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = customRssInput,
                            onValueChange = { customRssInput = it },
                            label = { Text("RSS / Atom Feed URL (https://...)") },
                            modifier = Modifier.fillMaxWidth().testTag("news_rss_url_input"),
                            singleLine = true
                        )
                    }
                    item {
                        Button(
                            onClick = {
                                if (customRssInput.isNotBlank()) {
                                    onAddCustomFeed(customTitleInput, customRssInput)
                                    customTitleInput = ""
                                    customRssInput = ""
                                    selectedTab = 0
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("news_subscribe_button")
                        ) {
                            Icon(Icons.Default.RssFeed, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Subscribe & Load Feed")
                        }
                    }
                    item {
                        Text(
                            "Default built-in feeds: Google News Weather, Google News Disasters, Bangladesh BMD & Regional, GDACS Global Alerts, USGS Earthquakes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (customFeeds.isNotEmpty()) {
                        item {
                            Text("Your Custom Subscribed Feeds", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        items(customFeeds) { feed ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(feed.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(feed.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    IconButton(onClick = { onDeleteCustomFeed(feed.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove RSS feed")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredArticles.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No articles found in \"$selectedCategory\". Tap Refresh or switch to All.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                    items(filteredArticles, key = { it.id + it.title }) { item ->
                        val isReadingThis = speakingArticleId == item.id
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = item.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (item.link.isNotBlank()) {
                                            IconButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link)))
                                                    }
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open article in browser", tint = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                if (isReadingThis) {
                                                    tts?.stop()
                                                    speakingArticleId = null
                                                } else {
                                                    speakingArticleId = item.id
                                                    tts?.speak("${item.title}. ${item.summary}", TextToSpeech.QUEUE_FLUSH, null, item.id)
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                if (isReadingThis) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = if (isReadingThis) "Stop reading" else "Read aloud",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(item.summary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${item.source} · ${item.publishedAt}",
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
