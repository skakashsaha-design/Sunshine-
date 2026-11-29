package com.example.data.remote

import android.text.Html
import com.example.domain.model.AppLanguage
import com.example.domain.model.NewsFeedSource
import com.example.domain.model.SavedLocation
import com.example.domain.model.WeatherNewsArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class RssNewsService(private val client: NetworkClient) {

    fun defaultFeedSources(
        language: AppLanguage,
        location: SavedLocation? = null
    ): List<NewsFeedSource> {
        val (hl, gl, ceid) = when (language) {
            AppLanguage.BENGALI -> Triple("bn", "BD", "BD:bn")
            AppLanguage.HINDI -> Triple("hi", "IN", "IN:hi")
            AppLanguage.ARABIC -> Triple("ar", "SA", "SA:ar")
            AppLanguage.URDU -> Triple("ur", "PK", "PK:ur")
            AppLanguage.SPANISH -> Triple("es", "ES", "ES:es")
            AppLanguage.FRENCH -> Triple("fr", "FR", "FR:fr")
            AppLanguage.GERMAN -> Triple("de", "DE", "DE:de")
            AppLanguage.PORTUGUESE -> Triple("pt-BR", "BR", "BR:pt-419")
            AppLanguage.RUSSIAN -> Triple("ru", "RU", "RU:ru")
            AppLanguage.JAPANESE -> Triple("ja", "JP", "JP:ja")
            AppLanguage.KOREAN -> Triple("ko", "KR", "KR:ko")
            AppLanguage.CHINESE -> Triple("zh-CN", "CN", "CN:zh-Hans")
            AppLanguage.INDONESIAN -> Triple("id", "ID", "ID:id")
            AppLanguage.ENGLISH -> Triple("en-US", "US", "US:en")
        }
        val localCc = location?.countryCode?.uppercase(Locale.US)?.takeIf { it.length == 2 }
        val localGl = localCc ?: gl
        val localCeid = if (localCc != null) "$localCc:${language.code.substringBefore("-")}" else ceid

        val qWeather = URLEncoder.encode("weather OR cyclone OR storm OR rain OR heatwave when:2d", "UTF-8")
        val qDisaster = URLEncoder.encode("earthquake OR tsunami OR wildfire OR flood OR landslide OR cyclone when:2d", "UTF-8")
        val qBd = URLEncoder.encode("Bangladesh BMD OR cyclone OR flood OR weather when:3d", "UTF-8")

        val list = mutableListOf<NewsFeedSource>()

        if (location != null) {
            val cityToken = location.name.trim()
            val countryToken = location.country.ifBlank { cityToken }.trim()
            val qLocalWeather = URLEncoder.encode("\"$cityToken\" weather OR rain OR storm OR forecast when:3d", "UTF-8")
            val qLocalDisaster = URLEncoder.encode("\"$countryToken\" OR \"$cityToken\" earthquake OR flood OR cyclone OR disaster when:3d", "UTF-8")
            list += NewsFeedSource(
                id = "gnews_local_${location.id}_${language.code}",
                title = "Local News · $cityToken",
                url = "https://news.google.com/rss/search?q=$qLocalWeather&hl=$hl&gl=$localGl&ceid=$localCeid",
                category = "Local News",
                isCustom = false
            )
            list += NewsFeedSource(
                id = "gnews_local_disaster_${location.id}_${language.code}",
                title = "Local Disaster News · $countryToken",
                url = "https://news.google.com/rss/search?q=$qLocalDisaster&hl=$hl&gl=$localGl&ceid=$localCeid",
                category = "Disaster News",
                isCustom = false
            )
        }

        list += listOf(
            NewsFeedSource(
                id = "gnews_weather_${language.code}",
                title = "Google News · Weather",
                url = "https://news.google.com/rss/search?q=$qWeather&hl=$hl&gl=$gl&ceid=$ceid",
                category = "Weather",
                isCustom = false
            ),
            NewsFeedSource(
                id = "gnews_disaster_${language.code}",
                title = "Google News · Disaster News",
                url = "https://news.google.com/rss/search?q=$qDisaster&hl=$hl&gl=$gl&ceid=$ceid",
                category = "Disaster News",
                isCustom = false
            ),
            NewsFeedSource(
                id = "gnews_bd_${language.code}",
                title = "Bangladesh BMD & Regional",
                url = "https://news.google.com/rss/search?q=$qBd&hl=$hl&gl=$gl&ceid=$ceid",
                category = if (location?.countryCode.equals("BD", ignoreCase = true)) "Local News" else "Disaster News",
                isCustom = false
            ),
            NewsFeedSource(
                id = "reliefweb_disasters",
                title = "ReliefWeb Disasters",
                url = "https://reliefweb.int/disasters/rss.xml",
                category = "Disaster News",
                isCustom = false
            ),
            NewsFeedSource(
                id = "gdacs_rss",
                title = "GDACS Global Disasters",
                url = "https://www.gdacs.org/xml/rss.xml",
                category = "Disaster News",
                isCustom = false
            ),
            NewsFeedSource(
                id = "usgs_eq_atom",
                title = "USGS M4.5+ Earthquakes",
                url = "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/4.5_day.atom",
                category = "Earthquakes",
                isCustom = false
            )
        )
        return list
    }

    suspend fun fetchAllFeeds(
        language: AppLanguage,
        customFeeds: List<NewsFeedSource>,
        newsApiKey: String = "",
        extraFeedUrl: String = "",
        location: SavedLocation? = null,
        forceRefresh: Boolean = true
    ): List<WeatherNewsArticle> = withContext(Dispatchers.IO) {
        val extraSource = extraFeedUrl.trim().takeIf { it.isNotBlank() }?.let { url ->
            listOf(
                NewsFeedSource(
                    id = "personal_news_feed",
                    title = "Personal News Feed",
                    url = url,
                    category = "Custom",
                    isCustom = true
                )
            )
        }.orEmpty()
        val sources = defaultFeedSources(language, location) + customFeeds + extraSource
        coroutineScope {
            val rssAsync = sources.map { src ->
                async {
                    val xml = client.getString(
                        url = src.url,
                        headers = mapOf("Accept" to "application/rss+xml, application/atom+xml, application/xml, text/xml"),
                        bypassCache = forceRefresh,
                        timeoutMs = 4500L
                    ).getOrNull() ?: return@async emptyList()
                    parseFeedXml(xml, src.title, src.category).take(10)
                }
            }
            val gnewsAsync = async {
                val cleanKey = newsApiKey.trim()
                if (!cleanKey.isConfiguredApiKey()) return@async emptyList()
                val gnewsUrl = "https://gnews.io/api/v4/search?q=weather%20OR%20cyclone%20OR%20earthquake&lang=${language.code}&sortby=publishedAt&max=10&apikey=$cleanKey"
                val json = client.getString(
                    url = gnewsUrl,
                    bypassCache = forceRefresh,
                    timeoutMs = 4500L
                ).getOrNull() ?: return@async emptyList()
                parseGNewsJson(json)
            }
            (rssAsync.awaitAll().flatten() + gnewsAsync.await())
                .sortedByDescending { it.timestampEpochMs }
                .distinctBy { it.title.lowercase(Locale.US).take(60) }
        }
    }

    private fun parseGNewsJson(raw: String): List<WeatherNewsArticle> = runCatching {
        val root = org.json.JSONObject(raw)
        val arr = root.optJSONArray("articles") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                val title = a.optString("title", "").trim()
                if (title.isBlank()) continue
                val sourceName = a.optJSONObject("source")?.optString("name", "GNews") ?: "GNews"
                val rawDate = a.optString("publishedAt", "")
                val epoch = parseEpochMs(rawDate)
                add(
                    WeatherNewsArticle(
                        id = "gnews_api_$i",
                        title = title,
                        source = sourceName,
                        publishedAt = formatPublishedLabel(rawDate, epoch),
                        summary = a.optString("description", "").take(240),
                        category = "Weather API",
                        link = a.optString("url", ""),
                        timestampEpochMs = epoch
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    companion object {
        fun parseFeedXml(
            xmlBody: String,
            fallbackSource: String,
            category: String
        ): List<WeatherNewsArticle> {
            val articles = mutableListOf<WeatherNewsArticle>()
            runCatching {
                val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
                val parser = factory.newPullParser()
                parser.setInput(StringReader(xmlBody))

                var insideItem = false
                var isAtomEntry = false
                var title = ""
                var link = ""
                var pubDate = ""
                var summary = ""
                var itemSource = fallbackSource

                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    val tag = parser.name?.lowercase(Locale.US).orEmpty()
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            if (tag == "item" || tag == "entry") {
                                insideItem = true
                                isAtomEntry = (tag == "entry")
                                title = ""
                                link = ""
                                pubDate = ""
                                summary = ""
                                itemSource = fallbackSource
                            } else if (insideItem) {
                                when (tag) {
                                    "title" -> title = cleanHtml(readSafeText(parser))
                                    "link" -> {
                                        val href = parser.getAttributeValue(null, "href").orEmpty()
                                        val text = readSafeText(parser)
                                        link = href.ifBlank { text }.trim()
                                    }
                                    "pubdate", "updated", "published", "dc:date" -> {
                                        if (pubDate.isBlank()) pubDate = readSafeText(parser).trim()
                                    }
                                    "description", "summary", "content" -> {
                                        if (summary.isBlank()) summary = cleanHtml(readSafeText(parser))
                                    }
                                    "source" -> {
                                        val srcName = readSafeText(parser).trim()
                                        if (srcName.isNotBlank()) itemSource = srcName
                                    }
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if ((tag == "item" || (isAtomEntry && tag == "entry")) && insideItem) {
                                insideItem = false
                                if (title.isNotBlank()) {
                                    val cleanSummary = summary.ifBlank {
                                        "$category headline from $itemSource. Tap to open full article or listen with Text-to-Speech."
                                    }.take(260)
                                    val epoch = parseEpochMs(pubDate)
                                    articles += WeatherNewsArticle(
                                        id = (link.ifBlank { title }).hashCode().toString(),
                                        title = title,
                                        source = itemSource,
                                        publishedAt = formatPublishedLabel(pubDate, epoch),
                                        summary = cleanSummary,
                                        category = category,
                                        link = link,
                                        timestampEpochMs = epoch
                                    )
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
            }
            return articles.sortedByDescending { it.timestampEpochMs }
        }

        private fun readSafeText(parser: XmlPullParser): String {
            var depth = 1
            val sb = StringBuilder()
            while (depth > 0) {
                when (parser.next()) {
                    XmlPullParser.END_TAG -> depth--
                    XmlPullParser.START_TAG -> depth++
                    XmlPullParser.TEXT, XmlPullParser.CDSECT -> sb.append(parser.text ?: "")
                    XmlPullParser.END_DOCUMENT -> break
                }
            }
            return sb.toString()
        }

        private fun cleanHtml(raw: String): String {
            val noTags = runCatching {
                Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY)?.toString()
            }.getOrNull()?.takeIf { it.isNotBlank() || raw.isBlank() }
                ?: raw.replace(Regex("<[^>]*>"), " ")
            return noTags.replace(Regex("\\s+"), " ").trim()
        }

        fun parseEpochMs(raw: String): Long {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return 0L
            val patterns = listOf(
                "EEE, dd MMM yyyy HH:mm:ss Z",
                "EEE, dd MMM yyyy HH:mm:ss zzz",
                "dd MMM yyyy HH:mm:ss Z",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd HH:mm:ss"
            )
            for (pat in patterns) {
                val parsed = runCatching {
                    SimpleDateFormat(pat, Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }.parse(trimmed)?.time
                }.getOrNull()
                if (parsed != null && parsed > 0L) return parsed
            }
            return 0L
        }

        private fun formatPublishedLabel(raw: String, epochMs: Long): String {
            if (epochMs > 0L) {
                val diffMin = ((System.currentTimeMillis() - epochMs) / 60_000L)
                if (diffMin in 0..59) return if (diffMin <= 1) "Just now" else "${diffMin}m ago"
                if (diffMin in 60..(24 * 60 - 1)) return "${diffMin / 60}h ago"
                if (diffMin in (24 * 60)..(7 * 24 * 60)) return "${diffMin / (24 * 60)}d ago"
            }
            if (raw.isBlank()) return "Recent"
            return raw.replace(" +0000", "").replace(" GMT", "").take(22)
        }
    }
}
