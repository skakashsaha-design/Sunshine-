package com.example.data.remote

import com.example.domain.model.RadarFrame
import com.example.domain.model.RadarTimeline
import org.json.JSONObject

class RadarService(private val client: NetworkClient) {

    suspend fun fetchRainViewerTimeline(customHost: String = ""): Result<RadarTimeline> {
        val cleanCustom = customHost.trim().trimEnd('/')
        val url = when {
            cleanCustom.isBlank() -> "https://api.rainviewer.com/public/weather-maps.json"
            cleanCustom.endsWith(".json", ignoreCase = true) -> cleanCustom
            else -> "$cleanCustom/public/weather-maps.json"
        }
        return client.getString(url).mapCatching { body -> parseTimeline(body) }
    }

    companion object {
        fun parseTimeline(body: String): RadarTimeline {
            val root = JSONObject(body)
            val host = root.optString("host", "https://tilecache.rainviewer.com")
            val generated = root.optLong("generated", System.currentTimeMillis() / 1000L)
            val radar = root.optJSONObject("radar")
            val frames = mutableListOf<RadarFrame>()

            val past = radar?.optJSONArray("past")
            if (past != null) {
                for (i in 0 until past.length()) {
                    val f = past.getJSONObject(i)
                    val path = f.getString("path")
                    frames += RadarFrame(
                        timestampEpochSec = f.getLong("time"),
                        path = path,
                        isNowcast = false,
                        isSatellite = false,
                        tileUrlTemplate = "$host$path/256/{z}/{x}/{y}/2/1_1.png"
                    )
                }
            }
            val nowcast = radar?.optJSONArray("nowcast")
            if (nowcast != null) {
                for (i in 0 until nowcast.length()) {
                    val f = nowcast.getJSONObject(i)
                    val path = f.getString("path")
                    frames += RadarFrame(
                        timestampEpochSec = f.getLong("time"),
                        path = path,
                        isNowcast = true,
                        isSatellite = false,
                        tileUrlTemplate = "$host$path/256/{z}/{x}/{y}/2/1_1.png"
                    )
                }
            }

            val satFrames = mutableListOf<RadarFrame>()
            val infrared = root.optJSONObject("satellite")?.optJSONArray("infrared")
            if (infrared != null) {
                for (i in 0 until infrared.length()) {
                    val f = infrared.getJSONObject(i)
                    val path = f.getString("path")
                    satFrames += RadarFrame(
                        timestampEpochSec = f.getLong("time"),
                        path = path,
                        isNowcast = false,
                        isSatellite = true,
                        tileUrlTemplate = "$host$path/256/{z}/{x}/{y}/0/0_0.png"
                    )
                }
            }

            return RadarTimeline(
                host = host,
                frames = frames,
                satelliteFrames = satFrames,
                generatedEpochSec = generated
            )
        }
    }
}
