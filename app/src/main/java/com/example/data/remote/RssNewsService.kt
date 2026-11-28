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
import java.util.Locale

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

        val qWeather = URLEncoder.encode("weather cyclone storm rain snow forecast", "UTF-8")
        val qDisaster = URLEncoder.encode("earthquake tsunami wildfire flood landslide cyclone disaster", "UTF-8")
        val qBd = URLEncoder.encode("Bangladesh BMD weather cyclone flood disaster", "UTF-8")

        val list = mutableListOf<NewsFeedSource>()

        if (location != null) {
            val cityToken = location.name.trim()
            val countryToken = location.country.ifBlank { cityToken }.trim()
            val qLocalWeather = URLEncoder.encode("\"$cityToken\" weather OR rain OR storm OR forecast", "UTF-8")
            val qLocalDisaster = URLEncoder.encode("\"$countryToken\" OR \"$cityToken\" earthquake OR flood OR cyclone OR disaster", "UTF-8")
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
        location: SavedLocation? = null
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
                        src.url,
                        headers = mapOf("Accept" to "application/rss+xml, application/atom+xml, application/xml, text/xml")
                    ).getOrNull() ?: return@async emptyList()
                    parseFeedXml(xml, src.title, src.category).take(8)
                }
            }
            val gnewsAsync = async {
                val cleanKey = newsApiKey.trim()
                if (!cleanKey.isConfiguredApiKey()) return@async emptyList()
                val gnewsUrl = "https://gnews.io/api/v4/search?q=weather%20OR%20cyclone%20OR%20earthquake&lang=${language.code}&max=8&apikey=$cleanKey"
                val json = client.getString(gnewsUrl).getOrNull() ?: return@async emptyList()
                parseGNewsJson(json)
            }
            (rssAsync.awaitAll().flatten() + gnewsAsync.await())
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
                add(
                    WeatherNewsArticle(
                        id = "gnews_api_$i",
                        title = title,
                        source = sourceName,
                        publishedAt = simplifyDate(a.optString("publishedAt", "")),
                        summary = a.optString("description", "").take(240),
                        category = "Weather API",
                        link = a.optString("url", "")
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
                                    articles += WeatherNewsArticle(
                                        id = (link.ifBlank { title }).hashCode().toString(),
                                        title = title,
                                        source = itemSource,
                                        publishedAt = simplifyDate(pubDate),
                                        summary = cleanSummary,
                                        category = category,
                                        link = link
                                    )
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
            }
            return articles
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

        private fun simplifyDate(raw: String): String {
            if (raw.isBlank()) return "Recent"
            return raw.replace(" +0000", "").replace(" GMT", "").take(22)
        }
    }
}
