package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.remote.NetworkClient
import com.example.data.remote.isConfiguredApiKey
import com.example.data.repository.AlertsAndDisastersBundle
import com.example.domain.calc.GeoUtils
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.UiState
import com.example.ui.theme.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.UrlTileProvider
import com.google.maps.android.compose.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

private object TileBitmapCache {
    val cache = LruCache<String, Bitmap>(160)
}

private const val GOOGLE_DARK_STYLE_JSON = """
[
  {"elementType":"geometry","stylers":[{"color":"#0b1628"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#94a3b8"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#08101e"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#071120"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#1e293b"}]}
]
"""

private const val GOOGLE_MONOCHROME_STYLE_JSON = """
[
  {"stylers":[{"saturation":-100},{"contrast":18}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#d4d4d8"}]},
  {"featureType":"landscape","elementType":"geometry","stylers":[{"color":"#fafafa"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#ffffff"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#18181b"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#ffffff"}]}
]
"""

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MapScreen(
    activeLocation: SavedLocation?,
    focusCoords: Pair<Double, Double>?,
    weatherState: UiState<WeatherBundle>,
    alertsState: UiState<AlertsAndDisastersBundle>,
    radarTimeline: RadarTimeline?,
    pointWeatherPreview: String?,
    prefs: UserPreferences,
    networkClient: NetworkClient,
    onLoadRadar: () -> Unit,
    onLoadDisasters: () -> Unit,
    onInspectPoint: (Double, Double) -> Unit,
    onSavePoint: (Double, Double) -> Unit,
    onOpenLocations: () -> Unit,
    aqiState: UiState<AirQualityData> = UiState.Idle,
    onUpdateMapDefaults: (MapBaseLayer, MapWeatherLayer, Float) -> Unit = { _, _, _ -> },
    onUpdateCustomMapLayers: (List<CustomMapLayerAddon>) -> Unit = {},
    lowRamMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current

    LaunchedEffect(Unit) {
        onLoadRadar()
        onLoadDisasters()
    }

    val hasGoogleMapsKey = remember { BuildConfig.GOOGLE_MAPS_KEY.isConfiguredApiKey() }
    val selectedProvider = prefs.personalKeys.mapProvider
    var useGoogleMapsSdk by remember(selectedProvider, hasGoogleMapsKey) {
        mutableStateOf(hasGoogleMapsKey && selectedProvider == MapProvider.GOOGLE_MAPS)
    }

    var centerLat by remember { mutableDoubleStateOf(focusCoords?.first ?: activeLocation?.latitude ?: 23.8103) }
    var centerLon by remember { mutableDoubleStateOf(focusCoords?.second ?: activeLocation?.longitude ?: 90.4125) }
    var zoom by remember { mutableIntStateOf(6) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(centerLat, centerLon), zoom.toFloat())
    }

    LaunchedEffect(focusCoords) {
        focusCoords?.let {
            centerLat = it.first
            centerLon = it.second
            if (useGoogleMapsSdk) {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(it.first, it.second), zoom.toFloat()))
            }
        }
    }

    var baseLayer by remember { mutableStateOf(prefs.defaultMapBaseLayer) }
    var weatherLayer by remember { mutableStateOf(prefs.defaultMapWeatherLayer) }
    var localOpacity by remember { mutableFloatStateOf(prefs.mapOverlayOpacity.coerceIn(0.15f, 1.0f)) }
    LaunchedEffect(prefs.defaultMapBaseLayer, prefs.defaultMapWeatherLayer, prefs.mapOverlayOpacity) {
        baseLayer = prefs.defaultMapBaseLayer
        weatherLayer = prefs.defaultMapWeatherLayer
        localOpacity = prefs.mapOverlayOpacity.coerceIn(0.15f, 1.0f)
    }
    var showDisasters by remember { mutableStateOf(true) }
    var showLayerSheet by remember { mutableStateOf(false) }
    var showAddLayerDialog by remember { mutableStateOf(false) }
    var newAddonName by remember { mutableStateOf("") }
    var newAddonUrl by remember { mutableStateOf("") }
    var newAddonKey by remember { mutableStateOf("") }

    var radarFrameIndex by remember { mutableIntStateOf(0) }
    var isRadarPlaying by remember { mutableStateOf(false) }
    var tappedMarker by remember { mutableStateOf<DisasterEvent?>(null) }
    var tappedPoint by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val activeTimelineFrames = remember(radarTimeline, weatherLayer) {
        if (weatherLayer == MapWeatherLayer.SATELLITE_IR) {
            radarTimeline?.satelliteFrames.orEmpty()
        } else {
            radarTimeline?.frames.orEmpty()
        }
    }

    LaunchedEffect(activeTimelineFrames.size, weatherLayer) {
        radarFrameIndex = if (activeTimelineFrames.isNotEmpty()) {
            (activeTimelineFrames.size - 1).coerceAtLeast(0)
        } else 0
    }

    LaunchedEffect(isRadarPlaying, activeTimelineFrames.size) {
        while (isRadarPlaying && activeTimelineFrames.isNotEmpty()) {
            delay(750L)
            radarFrameIndex = (radarFrameIndex + 1) % activeTimelineFrames.size
        }
    }

    var tileRevision by remember { mutableIntStateOf(0) }
    val pendingLoads = remember { mutableSetOf<String>() }

    val disasters = (alertsState as? UiState.Success)?.data?.disasters.orEmpty()
    val currentWeather = (weatherState as? UiState.Success)?.data?.current
    val currentAqi = (aqiState as? UiState.Success)?.data
    val keys = prefs.personalKeys
    val customOverlayUrl = keys.customMapOverlayTileUrl.trim()
    val customBaseUrl = keys.customMapBaseTileUrl.trim()
    val enabledAddonLayers = remember(prefs.customMapLayers) {
        prefs.customMapLayers.filter { it.enabled && it.tileUrl.isNotBlank() }
    }
    val overlayOpacity = localOpacity
    val bwColorFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val quickLayers = remember(customOverlayUrl) {
        buildList {
            add(MapWeatherLayer.BUILTIN_WEATHER)
            add(MapWeatherLayer.RADAR_RAIN)
            add(MapWeatherLayer.SATELLITE_IR)
            add(MapWeatherLayer.TEMPERATURE)
            add(MapWeatherLayer.RAIN)
            add(MapWeatherLayer.CLOUD_COVER)
            add(MapWeatherLayer.WIND)
            add(MapWeatherLayer.HUMIDITY)
            add(MapWeatherLayer.PRESSURE)
            add(MapWeatherLayer.UV)
            add(MapWeatherLayer.VISIBILITY)
            add(MapWeatherLayer.LIGHTNING)
            add(MapWeatherLayer.STORM_CELLS)
            add(MapWeatherLayer.AIR_QUALITY)
            add(MapWeatherLayer.DAY_NIGHT)
            add(MapWeatherLayer.RADAR_SNOW)
            if (customOverlayUrl.isNotBlank()) add(MapWeatherLayer.CUSTOM_OVERLAY)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (useGoogleMapsSdk && hasGoogleMapsKey) {
            val mapProps = remember(baseLayer) {
                val type = when (baseLayer) {
                    MapBaseLayer.SATELLITE -> MapType.SATELLITE
                    MapBaseLayer.HYBRID -> MapType.HYBRID
                    MapBaseLayer.TERRAIN, MapBaseLayer.TOPOGRAPHIC -> MapType.TERRAIN
                    else -> MapType.NORMAL
                }
                val style = when (baseLayer) {
                    MapBaseLayer.DARK -> runCatching { MapStyleOptions(GOOGLE_DARK_STYLE_JSON) }.getOrNull()
                    MapBaseLayer.MONOCHROME_BW -> runCatching { MapStyleOptions(GOOGLE_MONOCHROME_STYLE_JSON) }.getOrNull()
                    else -> null
                }
                MapProperties(mapType = type, mapStyleOptions = style)
            }

            GoogleMap(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("google_map_view"),
                cameraPositionState = cameraPositionState,
                properties = mapProps,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    compassEnabled = true,
                    mapToolbarEnabled = false
                ),
                onMapClick = { latLng ->
                    tappedMarker = null
                    tappedPoint = latLng.latitude to latLng.longitude
                    onInspectPoint(latLng.latitude, latLng.longitude)
                }
            ) {
                val isRainOrSatOverlay = weatherLayer == MapWeatherLayer.BUILTIN_WEATHER ||
                    weatherLayer == MapWeatherLayer.RADAR_RAIN ||
                    weatherLayer == MapWeatherLayer.RADAR_SNOW ||
                    weatherLayer == MapWeatherLayer.SATELLITE_IR

                if (baseLayer == MapBaseLayer.CUSTOM_TILE && customBaseUrl.isNotBlank()) {
                    key(customBaseUrl) {
                        val baseTileProvider = remember(customBaseUrl) {
                            object : UrlTileProvider(256, 256) {
                                override fun getTileUrl(x: Int, y: Int, z: Int): URL? =
                                    runCatching { URL(resolveXyzTemplate(customBaseUrl, z, x, y)) }.getOrNull()
                            }
                        }
                        TileOverlay(tileProvider = baseTileProvider, transparency = 0f)
                    }
                }

                if (weatherLayer == MapWeatherLayer.CUSTOM_OVERLAY && customOverlayUrl.isNotBlank()) {
                    key(customOverlayUrl, overlayOpacity) {
                        val overlayTileProvider = remember(customOverlayUrl) {
                            object : UrlTileProvider(256, 256) {
                                override fun getTileUrl(x: Int, y: Int, z: Int): URL? =
                                    runCatching { URL(resolveXyzTemplate(customOverlayUrl, z, x, y, keys.radarApiKey)) }.getOrNull()
                            }
                        }
                        TileOverlay(
                            tileProvider = overlayTileProvider,
                            transparency = (1f - overlayOpacity).coerceIn(0f, 0.85f)
                        )
                    }
                } else if (isRainOrSatOverlay && activeTimelineFrames.isNotEmpty()) {
                    val frame = activeTimelineFrames[radarFrameIndex.coerceIn(0, activeTimelineFrames.lastIndex)]
                    key(frame.tileUrlTemplate, overlayOpacity) {
                        val urlTileProvider = remember(frame.tileUrlTemplate) {
                            object : UrlTileProvider(256, 256) {
                                override fun getTileUrl(x: Int, y: Int, z: Int): URL? {
                                    val resolved = resolveXyzTemplate(frame.tileUrlTemplate, z, x, y, keys.radarApiKey)
                                    return runCatching { URL(resolved) }.getOrNull()
                                }
                            }
                        }
                        TileOverlay(
                            tileProvider = urlTileProvider,
                            transparency = (1f - overlayOpacity).coerceIn(0f, 0.85f)
                        )
                    }
                }

                enabledAddonLayers.forEach { addon ->
                    key(addon.id, addon.tileUrl, addon.apiKey, addon.opacity) {
                        val addonTileProvider = remember(addon.tileUrl, addon.apiKey) {
                            object : UrlTileProvider(256, 256) {
                                override fun getTileUrl(x: Int, y: Int, z: Int): URL? =
                                    runCatching { URL(resolveXyzTemplate(addon.tileUrl.trim(), z, x, y, addon.apiKey)) }.getOrNull()
                            }
                        }
                        TileOverlay(
                            tileProvider = addonTileProvider,
                            transparency = (1f - addon.opacity).coerceIn(0f, 0.85f)
                        )
                    }
                }

                activeLocation?.let { loc ->
                    key("active_${loc.id}") {
                        val markerState = remember(loc.latitude, loc.longitude) {
                            MarkerState(position = LatLng(loc.latitude, loc.longitude))
                        }
                        Marker(
                            state = markerState,
                            title = loc.name,
                            snippet = currentWeather?.let {
                                "${GeoUtils.formatTemperature(it.temperatureC, prefs.temperatureUnit)} · ${it.conditionLabel}"
                            },
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                        )
                    }
                }

                if (showDisasters) {
                    disasters.take(if (lowRamMode) 20 else 50).forEach { ev ->
                        key("disaster_${ev.id}") {
                            val dState = remember(ev.latitude, ev.longitude) {
                                MarkerState(position = LatLng(ev.latitude, ev.longitude))
                            }
                            Marker(
                                state = dState,
                                title = ev.title,
                                snippet = "${ev.category.label} · ${ev.source}",
                                icon = BitmapDescriptorFactory.defaultMarker(
                                    when (ev.severity) {
                                        AlertSeverity.EXTREME -> BitmapDescriptorFactory.HUE_RED
                                        AlertSeverity.SEVERE -> BitmapDescriptorFactory.HUE_ORANGE
                                        AlertSeverity.MODERATE -> BitmapDescriptorFactory.HUE_YELLOW
                                        else -> BitmapDescriptorFactory.HUE_CYAN
                                    }
                                ),
                                onClick = {
                                    tappedMarker = ev
                                    tappedPoint = null
                                    false
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // Interactive Multi-Provider XYZ & Telemetry Shader Engine
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("map_canvas")
                    .pointerInput(zoom) {
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            val scaleFactor = 256.0 * 2.0.pow(zoom)
                            val lonDelta = -pan.x / scaleFactor * 360.0
                            val latRad = Math.toRadians(centerLat)
                            val latDelta = pan.y / scaleFactor * 360.0 * cos(latRad)
                            centerLat = (centerLat + latDelta).coerceIn(-82.0, 82.0)
                            centerLon = ((centerLon + lonDelta + 540.0) % 360.0) - 180.0
                            if (zoomChange > 1.25f && zoom < 14) zoom++
                            else if (zoomChange < 0.8f && zoom > 2) zoom--
                        }
                    }
                    .pointerInput(centerLat, centerLon, zoom, disasters, showDisasters) {
                        detectTapGestures { offset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val (cxTile, cyTile) = GeoUtils.latLonToTileDouble(centerLat, centerLon, zoom)
                            val tapTileX = cxTile + (offset.x - w / 2f) / 256.0
                            val tapTileY = cyTile + (offset.y - h / 2f) / 256.0
                            val (tapLat, tapLon) = GeoUtils.tileDoubleToLatLon(tapTileX, tapTileY, zoom)

                            val hit = if (showDisasters) {
                                disasters.firstOrNull { ev ->
                                    val (ex, ey) = GeoUtils.latLonToTileDouble(ev.latitude, ev.longitude, zoom)
                                    val sx = w / 2f + ((ex - cxTile) * 256.0).toFloat()
                                    val sy = h / 2f + ((ey - cyTile) * 256.0).toFloat()
                                    hypot(offset.x - sx, offset.y - sy) <= 36f
                                }
                            } else null

                            if (hit != null) {
                                tappedMarker = hit
                                tappedPoint = null
                            } else {
                                tappedMarker = null
                                tappedPoint = tapLat to tapLon
                                onInspectPoint(tapLat, tapLon)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val tileCount = 1 shl zoom
                val (cxTile, cyTile) = GeoUtils.latLonToTileDouble(centerLat, centerLon, zoom)
                val minTx = floor(cxTile - w / 512.0).toInt()
                val maxTx = floor(cxTile + w / 512.0).toInt()
                val minTy = floor(cyTile - h / 512.0).toInt().coerceAtLeast(0)
                val maxTy = floor(cyTile + h / 512.0).toInt().coerceAtMost(tileCount - 1)

                @Suppress("UNUSED_VARIABLE")
                val rev = tileRevision

                val isMonochromeBw = baseLayer == MapBaseLayer.MONOCHROME_BW

                drawRect(
                    brush = if (isMonochromeBw) {
                        Brush.verticalGradient(
                            listOf(Color(0xFFF4F4F5), Color(0xFFE4E4E7), Color(0xFFF4F4F5))
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color(0xFF071222), Color(0xFF0B1C34), Color(0xFF091426))
                        )
                    }
                )

                for (txRaw in minTx..maxTx) {
                    val tx = ((txRaw % tileCount) + tileCount) % tileCount
                    for (ty in minTy..maxTy) {
                        val left = (w / 2f + (txRaw - cxTile) * 256.0).roundToInt()
                        val top = (h / 2f + (ty - cyTile) * 256.0).roundToInt()

                        val baseUrl = resolveProviderTileUrl(
                            provider = selectedProvider,
                            layer = baseLayer,
                            keys = keys,
                            z = zoom,
                            x = tx,
                            y = ty
                        )
                        val bmp = TileBitmapCache.cache.get(baseUrl)
                        if (bmp != null) {
                            drawImage(
                                image = bmp.asImageBitmap(),
                                dstOffset = IntOffset(left, top),
                                dstSize = IntSize(257, 257),
                                colorFilter = if (isMonochromeBw) bwColorFilter else null
                            )
                        } else {
                            // Crisp offline cartographic graticule while tile loads or in built-in B&W mode
                            drawRect(
                                color = if (isMonochromeBw) Color(0x3318181B) else Color(0x1638BDF8),
                                topLeft = Offset(left.toFloat(), top.toFloat()),
                                size = androidx.compose.ui.geometry.Size(256f, 256f),
                                style = Stroke(width = if (isMonochromeBw) 1.4f else 1f)
                            )
                            if (isMonochromeBw) {
                                val midX = left + 128f
                                val midY = top + 128f
                                drawLine(
                                    color = Color(0x1F18181B),
                                    start = Offset(midX, top.toFloat()),
                                    end = Offset(midX, top + 256f),
                                    strokeWidth = 0.8f
                                )
                                drawLine(
                                    color = Color(0x1F18181B),
                                    start = Offset(left.toFloat(), midY),
                                    end = Offset(left + 256f, midY),
                                    strokeWidth = 0.8f
                                )
                            }
                            if (pendingLoads.add(baseUrl)) {
                                scope.launch {
                                    val bytes = networkClient.getBytes(baseUrl)
                                    val decoded = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                                    if (decoded != null) {
                                        TileBitmapCache.cache.put(baseUrl, decoded)
                                        tileRevision++
                                    }
                                    pendingLoads.remove(baseUrl)
                                }
                            }
                        }

                        if (baseLayer == MapBaseLayer.HYBRID) {
                            val labelUrl = "https://basemaps.cartocdn.com/light_only_labels/$zoom/$tx/$ty.png"
                            val lBmp = TileBitmapCache.cache.get(labelUrl)
                            if (lBmp != null) {
                                drawImage(
                                    image = lBmp.asImageBitmap(),
                                    dstOffset = IntOffset(left, top),
                                    dstSize = IntSize(257, 257)
                                )
                            } else if (pendingLoads.add(labelUrl)) {
                                scope.launch {
                                    val bytes = networkClient.getBytes(labelUrl)
                                    val decoded = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                                    if (decoded != null) {
                                        TileBitmapCache.cache.put(labelUrl, decoded)
                                        tileRevision++
                                    }
                                    pendingLoads.remove(labelUrl)
                                }
                            }
                        }

                        val showCustomOverlay = weatherLayer == MapWeatherLayer.CUSTOM_OVERLAY && customOverlayUrl.isNotBlank()
                        val showRadarOrSat = (
                            weatherLayer == MapWeatherLayer.BUILTIN_WEATHER ||
                                weatherLayer == MapWeatherLayer.RADAR_RAIN ||
                                weatherLayer == MapWeatherLayer.RADAR_SNOW ||
                                weatherLayer == MapWeatherLayer.SATELLITE_IR
                            ) && activeTimelineFrames.isNotEmpty()

                        if (showCustomOverlay || showRadarOrSat) {
                            val overlayTemplate = if (showCustomOverlay) {
                                customOverlayUrl
                            } else {
                                activeTimelineFrames[radarFrameIndex.coerceIn(0, activeTimelineFrames.lastIndex)].tileUrlTemplate
                            }
                            val isSatFrame = !showCustomOverlay &&
                                activeTimelineFrames[radarFrameIndex.coerceIn(0, activeTimelineFrames.lastIndex)].isSatellite
                            val radarUrl = resolveXyzTemplate(overlayTemplate, zoom, tx, ty, keys.radarApiKey)
                            val rBmp = TileBitmapCache.cache.get(radarUrl)
                            if (rBmp != null) {
                                drawImage(
                                    image = rBmp.asImageBitmap(),
                                    dstOffset = IntOffset(left, top),
                                    dstSize = IntSize(257, 257),
                                    alpha = if (isSatFrame) (overlayOpacity * 0.88f).coerceIn(0.15f, 1f) else overlayOpacity
                                )
                            } else if (pendingLoads.add(radarUrl)) {
                                scope.launch {
                                    val bytes = networkClient.getBytes(radarUrl)
                                    val decoded = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                                    if (decoded != null) {
                                        TileBitmapCache.cache.put(radarUrl, decoded)
                                        tileRevision++
                                    }
                                    pendingLoads.remove(radarUrl)
                                }
                            }
                        }

                        enabledAddonLayers.forEach { addon ->
                            val addonUrl = resolveXyzTemplate(addon.tileUrl.trim(), zoom, tx, ty, addon.apiKey)
                            val aBmp = TileBitmapCache.cache.get(addonUrl)
                            if (aBmp != null) {
                                drawImage(
                                    image = aBmp.asImageBitmap(),
                                    dstOffset = IntOffset(left, top),
                                    dstSize = IntSize(257, 257),
                                    alpha = addon.opacity.coerceIn(0.15f, 1f)
                                )
                            } else if (pendingLoads.add(addonUrl)) {
                                scope.launch {
                                    val bytes = networkClient.getBytes(addonUrl)
                                    val decoded = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                                    if (decoded != null) {
                                        TileBitmapCache.cache.put(addonUrl, decoded)
                                        tileRevision++
                                    }
                                    pendingLoads.remove(addonUrl)
                                }
                            }
                        }
                    }
                }

                // Solar Day/Night Terminator Overlay
                if (weatherLayer == MapWeatherLayer.DAY_NIGHT) {
                    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                    val doy = cal.get(Calendar.DAY_OF_YEAR)
                    val utcHours = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
                    val sunDeclDeg = -23.44 * cos(Math.toRadians(360.0 / 365.0 * (doy + 10)))
                    val declRad = Math.toRadians(sunDeclDeg)
                    val subsolarLon = (12.0 - utcHours) * 15.0

                    val nightPath = Path()
                    val steps = 36
                    var started = false
                    for (i in 0..steps) {
                        val sx = (i.toFloat() / steps) * w
                        val tX = cxTile + (sx - w / 2f) / 256.0
                        val (_, lon) = GeoUtils.tileDoubleToLatLon(tX, cyTile, zoom)
                        val ha = Math.toRadians(lon - subsolarLon)
                        val termLat = if (abs(tan(declRad)) > 0.005) {
                            Math.toDegrees(atan(-cos(ha) / tan(declRad))).coerceIn(-82.0, 82.0)
                        } else 0.0
                        val (_, tyTerm) = GeoUtils.latLonToTileDouble(termLat, lon, zoom)
                        val syTerm = h / 2f + ((tyTerm - cyTile) * 256.0).toFloat()
                        if (!started) {
                            nightPath.moveTo(sx, syTerm)
                            started = true
                        } else {
                            nightPath.lineTo(sx, syTerm)
                        }
                    }
                    // Shade night hemisphere (South when sun declination > 0, North when sun declination < 0)
                    val shadeBottom = sunDeclDeg >= 0.0
                    nightPath.lineTo(w, if (shadeBottom) h else 0f)
                    nightPath.lineTo(0f, if (shadeBottom) h else 0f)
                    nightPath.close()
                    drawPath(
                        path = nightPath,
                        color = Color(0xFF020617).copy(alpha = (0.55f * overlayOpacity).coerceIn(0.15f, 0.72f))
                    )
                } else if (weatherLayer == MapWeatherLayer.BUILTIN_WEATHER &&
                    activeLocation != null &&
                    currentWeather != null
                ) {
                    // Built-in composite weather layer (Isobars + Cloud/Rain/Temp cells + Wind flow)
                    val (ax, ay) = GeoUtils.latLonToTileDouble(activeLocation.latitude, activeLocation.longitude, zoom)
                    val sx = w / 2f + ((ax - cxTile) * 256.0).toFloat()
                    val sy = h / 2f + ((ay - cyTile) * 256.0).toFloat()
                    val precipVal = currentWeather.precipitationMm ?: 0.0
                    val cloudVal = currentWeather.cloudCoverPercent ?: 35
                    val primaryTint = when {
                        precipVal >= 1.5 -> SkyCyan
                        cloudVal >= 65 -> Color(0xFF38BDF8)
                        currentWeather.temperatureC >= 32.0 -> SeverityHigh
                        else -> SkyAmber
                    }
                    val outerRadius = minOf(w, h) * 0.48f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryTint.copy(alpha = (0.42f * overlayOpacity).coerceIn(0.10f, 0.58f)),
                                SkyCyan.copy(alpha = (0.18f * overlayOpacity).coerceIn(0.04f, 0.30f)),
                                Color.Transparent
                            ),
                            center = Offset(sx, sy),
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = Offset(sx, sy)
                    )
                    // Isobar concentric atmospheric pressure rings
                    val isobarColor = if (isMonochromeBw) Color(0xFF09090B) else Color(0xFF7DD3FC)
                    val isobarDash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    listOf(0.24f, 0.42f, 0.62f).forEach { factor ->
                        drawCircle(
                            color = isobarColor.copy(alpha = (0.36f * overlayOpacity).coerceIn(0.10f, 0.55f)),
                            radius = minOf(w, h) * factor,
                            center = Offset(sx, sy),
                            style = Stroke(width = 1.8f, pathEffect = isobarDash)
                        )
                    }
                    // Built-in Wind Flow Vectors across map grid
                    val deg = (currentWeather.windDirectionDeg ?: 0).toDouble()
                    val rad = Math.toRadians(deg)
                    val arrowColor = if (isMonochromeBw) Color(0xFF0284C7) else Color(0xFF38BDF8)
                    for (gx in -2..2) {
                        for (gy in -2..2) {
                            val px = sx + gx * 90f
                            val py = sy + gy * 90f
                            if (px in 0f..w && py in 0f..h) {
                                val dx = (sin(rad) * 28f).toFloat()
                                val dy = (-cos(rad) * 28f).toFloat()
                                drawLine(
                                    color = arrowColor.copy(alpha = overlayOpacity),
                                    start = Offset(px - dx * 0.4f, py - dy * 0.4f),
                                    end = Offset(px + dx * 0.6f, py + dy * 0.6f),
                                    strokeWidth = 3.2f,
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = arrowColor.copy(alpha = overlayOpacity),
                                    radius = 3.8f,
                                    center = Offset(px + dx * 0.6f, py + dy * 0.6f)
                                )
                            }
                        }
                    }
                } else if (weatherLayer != MapWeatherLayer.NONE &&
                    weatherLayer != MapWeatherLayer.RADAR_RAIN &&
                    weatherLayer != MapWeatherLayer.RADAR_SNOW &&
                    weatherLayer != MapWeatherLayer.SATELLITE_IR &&
                    weatherLayer != MapWeatherLayer.CUSTOM_OVERLAY &&
                    activeLocation != null &&
                    currentWeather != null
                ) {
                    val (ax, ay) = GeoUtils.latLonToTileDouble(activeLocation.latitude, activeLocation.longitude, zoom)
                    val sx = w / 2f + ((ax - cxTile) * 256.0).toFloat()
                    val sy = h / 2f + ((ay - cyTile) * 256.0).toFloat()
                    val layerColor = weatherLayerColor(weatherLayer, currentWeather, currentAqi)
                    val outerRadius = minOf(w, h) * 0.45f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                layerColor.copy(alpha = (0.52f * overlayOpacity).coerceIn(0.1f, 0.7f)),
                                layerColor.copy(alpha = (0.22f * overlayOpacity).coerceIn(0.05f, 0.4f)),
                                Color.Transparent
                            ),
                            center = Offset(sx, sy),
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = Offset(sx, sy)
                    )
                    if (weatherLayer == MapWeatherLayer.WIND ||
                        weatherLayer == MapWeatherLayer.WIND_DIRECTION ||
                        weatherLayer == MapWeatherLayer.WIND_GUST
                    ) {
                        val deg = (currentWeather.windDirectionDeg ?: 0).toDouble()
                        val rad = Math.toRadians(deg)
                        for (gx in -2..2) {
                            for (gy in -2..2) {
                                val px = sx + gx * 86f
                                val py = sy + gy * 86f
                                if (px in 0f..w && py in 0f..h) {
                                    val dx = (sin(rad) * 30f).toFloat()
                                    val dy = (-cos(rad) * 30f).toFloat()
                                    drawLine(
                                        color = Color(0xFF38BDF8).copy(alpha = overlayOpacity),
                                        start = Offset(px - dx * 0.4f, py - dy * 0.4f),
                                        end = Offset(px + dx * 0.6f, py + dy * 0.6f),
                                        strokeWidth = 3.5f,
                                        cap = StrokeCap.Round
                                    )
                                    val tip = Offset(px + dx * 0.6f, py + dy * 0.6f)
                                    drawCircle(Color(0xFF7DD3FC).copy(alpha = overlayOpacity), radius = 4f, center = tip)
                                }
                            }
                        }
                    }
                }

                // Active location pulse beacon
                activeLocation?.let { loc ->
                    val (lx, ly) = GeoUtils.latLonToTileDouble(loc.latitude, loc.longitude, zoom)
                    val sx = w / 2f + ((lx - cxTile) * 256.0).toFloat()
                    val sy = h / 2f + ((ly - cyTile) * 256.0).toFloat()
                    drawCircle(SkyCyan.copy(alpha = 0.28f), radius = 22f, center = Offset(sx, sy))
                    drawCircle(Color.White, radius = 11f, center = Offset(sx, sy))
                    drawCircle(SkyCobalt, radius = 7f, center = Offset(sx, sy))
                }

                // Tapped inspection pin
                tappedPoint?.let { (tLat, tLon) ->
                    val (lx, ly) = GeoUtils.latLonToTileDouble(tLat, tLon, zoom)
                    val sx = w / 2f + ((lx - cxTile) * 256.0).toFloat()
                    val sy = h / 2f + ((ly - cyTile) * 256.0).toFloat()
                    drawCircle(SkyAmber, radius = 14f, center = Offset(sx, sy), style = Stroke(width = 4f))
                    drawCircle(Color.White, radius = 5f, center = Offset(sx, sy))
                }

                // Disaster Markers
                if (showDisasters) {
                    disasters.take(if (lowRamMode) 20 else 60).forEach { ev ->
                        val (ex, ey) = GeoUtils.latLonToTileDouble(ev.latitude, ev.longitude, zoom)
                        val sx = w / 2f + ((ex - cxTile) * 256.0).toFloat()
                        val sy = h / 2f + ((ey - cyTile) * 256.0).toFloat()
                        if (sx in -30f..(w + 30f) && sy in -30f..(h + 30f)) {
                            val mColor = when (ev.severity) {
                                AlertSeverity.EXTREME -> SeverityExtreme
                                AlertSeverity.SEVERE -> SeverityHigh
                                AlertSeverity.MODERATE -> SeverityModerate
                                else -> SeverityAdvisory
                            }
                            drawCircle(mColor.copy(alpha = 0.30f), radius = 20f, center = Offset(sx, sy))
                            drawCircle(mColor, radius = 9.5f, center = Offset(sx, sy))
                            drawCircle(Color.White, radius = 3.5f, center = Offset(sx, sy))
                        }
                    }
                }
            }
        }

        // TOP HUD: Location Bar + Base Switch + Quick Layer Chips + Live Metric Pill
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLocations)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = activeLocation?.name ?: "Tap to search city",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val engineLabel = if (useGoogleMapsSdk && hasGoogleMapsKey) "Google Maps SDK" else selectedProvider.displayName
                            Text(
                                text = "$engineLabel · ${baseLayer.label} · ${weatherLayer.label} (${GeoUtils.formatCoordinates(centerLat, centerLon, prefs.coordinateFormat)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (hasGoogleMapsKey) {
                            FilledTonalIconButton(
                                onClick = { useGoogleMapsSdk = !useGoogleMapsSdk },
                                modifier = Modifier.size(48.dp).testTag("map_toggle_google_sdk")
                            ) {
                                Icon(
                                    if (useGoogleMapsSdk) Icons.Default.SatelliteAlt else Icons.Default.Public,
                                    contentDescription = "Switch Google Maps / Open Tile Engine"
                                )
                            }
                        }
                        FilledTonalIconButton(
                            onClick = { showLayerSheet = true },
                            modifier = Modifier.size(48.dp).testTag("map_layers_button")
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = strings.allMapLayersTitle)
                        }
                    }
                }
            }

            // Quick Base Mode Pills (Standard / B&W Map / Satellite / Terrain / Dark) + Live Telemetry Readout
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(
                    listOf(
                        MapBaseLayer.STANDARD,
                        MapBaseLayer.MONOCHROME_BW,
                        MapBaseLayer.SATELLITE,
                        MapBaseLayer.TERRAIN,
                        MapBaseLayer.DARK
                    )
                ) { bLayer ->
                    FilterChip(
                        selected = baseLayer == bLayer,
                        onClick = {
                            baseLayer = bLayer
                            onUpdateMapDefaults(bLayer, weatherLayer, localOpacity)
                        },
                        label = { Text(bLayer.label, maxLines = 1) },
                        modifier = Modifier.testTag("map_base_${bLayer.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                        )
                    )
                }
            }

            // Quick Weather Layer Strip (All 16+ layers accessible with 1 tap)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("map_quick_layers_row")
            ) {
                items(quickLayers) { layer ->
                    FilterChip(
                        selected = weatherLayer == layer,
                        onClick = {
                            weatherLayer = layer
                            onUpdateMapDefaults(baseLayer, layer, localOpacity)
                        },
                        label = { Text(layer.label, maxLines = 1) },
                        modifier = Modifier.testTag("map_layer_chip_${layer.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                        )
                    )
                }
            }

            // Live Layer Metric Readout Pill
            val layerMetricSummary = remember(weatherLayer, currentWeather, currentAqi, prefs.temperatureUnit, prefs.windUnit, prefs.pressureUnit, prefs.precipitationUnit, prefs.visibilityUnit) {
                layerReadingSummary(weatherLayer, currentWeather, currentAqi, prefs)
            }
            if (layerMetricSummary != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Text(
                        text = "${weatherLayer.label}: $layerMetricSummary · ${(overlayOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // COMPACT SIDE ZOOM & CENTER CONTROLS
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    if (useGoogleMapsSdk && hasGoogleMapsKey) {
                        scope.launch { cameraPositionState.animate(CameraUpdateFactory.zoomIn()) }
                    } else if (zoom < 14) {
                        zoom++
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                modifier = Modifier.testTag("map_zoom_in")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom in")
            }
            SmallFloatingActionButton(
                onClick = {
                    if (useGoogleMapsSdk && hasGoogleMapsKey) {
                        scope.launch { cameraPositionState.animate(CameraUpdateFactory.zoomOut()) }
                    } else if (zoom > 2) {
                        zoom--
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                modifier = Modifier.testTag("map_zoom_out")
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom out")
            }
            SmallFloatingActionButton(
                onClick = {
                    activeLocation?.let {
                        centerLat = it.latitude
                        centerLon = it.longitude
                        zoom = 7
                        if (useGoogleMapsSdk && hasGoogleMapsKey) {
                            scope.launch {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 7f))
                            }
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                modifier = Modifier.testTag("map_center_location")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Center map")
            }
        }

        // BOTTOM STACK: Legend + Radar/IR Timeline + Inspection Card + Attribution
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(12.dp)
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (tappedMarker != null) {
                val ev = tappedMarker!!
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(ev.category.label, style = MaterialTheme.typography.labelLarge, color = SeverityExtreme, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { tappedMarker = null }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss")
                            }
                        }
                        Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${ev.source} · ${ev.eventTimeIso} · ${ev.distanceKm?.roundToInt() ?: "--"} km away", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (tappedPoint != null) {
                val (pLat, pLon) = tappedPoint!!
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Point Weather", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            IconButton(onClick = { tappedPoint = null }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss")
                            }
                        }
                        Text(pointWeatherPreview ?: GeoUtils.formatCoordinates(pLat, pLon, prefs.coordinateFormat), style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onSavePoint(pLat, pLon); tappedPoint = null }) {
                                Text("Save & Use")
                            }
                            OutlinedButton(onClick = {
                                val uri = Uri.parse("https://www.google.com/maps/@?api=1&map_action=pano&viewpoint=$pLat,$pLon")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            }) {
                                Icon(Icons.Default.Streetview, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Street View")
                            }
                        }
                    }
                }
            }

            // RainViewer Radar & Satellite IR Timeline + Legend
            val isRadarOrSat = weatherLayer == MapWeatherLayer.BUILTIN_WEATHER ||
                weatherLayer == MapWeatherLayer.RADAR_RAIN ||
                weatherLayer == MapWeatherLayer.RADAR_SNOW ||
                weatherLayer == MapWeatherLayer.SATELLITE_IR

            if (isRadarOrSat && activeTimelineFrames.isNotEmpty()) {
                val curFrame = activeTimelineFrames[radarFrameIndex.coerceIn(0, activeTimelineFrames.lastIndex)]
                val rawTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(curFrame.timestampEpochSec * 1000L))
                val tsFmt = GeoUtils.formatTimeString(rawTime, prefs.timeFormat)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (curFrame.isSatellite) "IR Cloud Top:" else "Radar dBZ:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (curFrame.isSatellite) {
                                            Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFFCBD5E1), Color(0xFFF8FAFC)))
                                        } else {
                                            Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF22C55E), Color(0xFFFACC15), Color(0xFFEF4444), Color(0xFFA855F7)))
                                        }
                                    )
                            )
                            Text(
                                text = if (curFrame.isSatellite) "Cold Cloud" else "Light → Severe",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { isRadarPlaying = !isRadarPlaying },
                                    modifier = Modifier.testTag("radar_play_pause")
                                ) {
                                    Icon(
                                        if (isRadarPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play or pause radar"
                                    )
                                }
                                IconButton(onClick = {
                                    isRadarPlaying = false
                                    radarFrameIndex = (radarFrameIndex - 1 + activeTimelineFrames.size) % activeTimelineFrames.size
                                }) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous radar frame")
                                }
                                IconButton(onClick = {
                                    isRadarPlaying = false
                                    radarFrameIndex = (radarFrameIndex + 1) % activeTimelineFrames.size
                                }) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Next radar frame")
                                }
                            }
                            Text(
                                text = "${if (curFrame.isSatellite) "IR Satellite" else if (curFrame.isNowcast) "Nowcast" else "Observed"} · $tsFmt",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = radarFrameIndex.toFloat(),
                            onValueChange = {
                                isRadarPlaying = false
                                radarFrameIndex = it.roundToInt().coerceIn(0, activeTimelineFrames.lastIndex)
                            },
                            valueRange = 0f..(activeTimelineFrames.lastIndex.coerceAtLeast(1)).toFloat()
                        )
                    }
                }
            }

            // Provider Attribution Pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
            ) {
                Text(
                    text = "${selectedProvider.attribution} · RainViewer · NASA/USGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }

    if (showLayerSheet) {
        ModalBottomSheet(onDismissRequest = { showLayerSheet = false }) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().testTag("map_layer_sheet_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(strings.mapEngineLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${selectedProvider.displayName} · ${selectedProvider.attribution}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MapBaseLayer.entries.forEach { layer ->
                            FilterChip(
                                selected = baseLayer == layer,
                                onClick = {
                                    baseLayer = layer
                                    onUpdateMapDefaults(layer, weatherLayer, localOpacity)
                                },
                                label = { Text(layer.label) }
                            )
                        }
                    }
                }

                item {
                    Text("${strings.layerOpacityLabel}: ${(localOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = localOpacity,
                        onValueChange = { localOpacity = it },
                        onValueChangeFinished = { onUpdateMapDefaults(baseLayer, weatherLayer, localOpacity) },
                        valueRange = 0.15f..1.0f,
                        modifier = Modifier.testTag("map_opacity_slider")
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Disaster & Seismic Markers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Switch(checked = showDisasters, onCheckedChange = { showDisasters = it })
                    }
                }

                item {
                    Text(strings.allMapLayersTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(MapWeatherLayer.entries) { wLayer ->
                    val selected = weatherLayer == wLayer
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                weatherLayer = wLayer
                                onUpdateMapDefaults(baseLayer, wLayer, localOpacity)
                                showLayerSheet = false
                            }
                            .testTag("sheet_layer_${wLayer.name.lowercase()}"),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(wLayer.label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            if (wLayer.unit.isNotEmpty()) {
                                Text(wLayer.unit, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.mapLayerAddonsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FilledTonalButton(
                            onClick = { showAddLayerDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("map_add_layer_addon_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addMapLayerButton)
                        }
                    }
                }

                items(prefs.customMapLayers, key = { it.id }) { addon ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().testTag("map_addon_row_${addon.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(addon.name, fontWeight = FontWeight.SemiBold)
                                Text(addon.tileUrl, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Switch(
                                checked = addon.enabled,
                                onCheckedChange = { checked ->
                                    val updated = prefs.customMapLayers.map {
                                        if (it.id == addon.id) it.copy(enabled = checked) else it
                                    }
                                    onUpdateCustomMapLayers(updated)
                                }
                            )
                            IconButton(
                                onClick = {
                                    onUpdateCustomMapLayers(prefs.customMapLayers.filterNot { it.id == addon.id })
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove ${addon.name}")
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showAddLayerDialog) {
        AlertDialog(
            onDismissRequest = { showAddLayerDialog = false },
            title = { Text(strings.addMapLayerButton) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newAddonName,
                        onValueChange = { newAddonName = it },
                        label = { Text("Layer Name (e.g. OWM Temp)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("map_addon_name_input")
                    )
                    OutlinedTextField(
                        value = newAddonUrl,
                        onValueChange = { newAddonUrl = it },
                        label = { Text("XYZ Tile URL Template") },
                        placeholder = { Text("https://tile.openweathermap.org/map/temp_new/{z}/{x}/{y}.png?appid={apikey}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("map_addon_url_input")
                    )
                    OutlinedTextField(
                        value = newAddonKey,
                        onValueChange = { newAddonKey = it },
                        label = { Text("API Key (replaces {apikey}, optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("map_addon_key_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newAddonName.isNotBlank() && newAddonUrl.isNotBlank()) {
                            val addon = CustomMapLayerAddon(
                                id = "layer_${System.currentTimeMillis()}",
                                name = newAddonName.trim(),
                                tileUrl = newAddonUrl.trim(),
                                apiKey = newAddonKey.trim(),
                                opacity = 0.72f,
                                enabled = true
                            )
                            onUpdateCustomMapLayers(prefs.customMapLayers + addon)
                            newAddonName = ""
                            newAddonUrl = ""
                            newAddonKey = ""
                            showAddLayerDialog = false
                        }
                    },
                    modifier = Modifier.testTag("map_save_addon_btn")
                ) {
                    Text("Save Layer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddLayerDialog = false }) { Text("Cancel") }
            }
        )
    }
}

internal fun resolveXyzTemplate(
    template: String,
    z: Int,
    x: Int,
    y: Int,
    apiKey: String = ""
): String = template
    .replace("{z}", z.toString())
    .replace("{x}", x.toString())
    .replace("{y}", y.toString())
    .replace("{apikey}", apiKey)
    .replace("{apiKey}", apiKey)

internal fun resolveProviderTileUrl(
    provider: MapProvider,
    layer: MapBaseLayer,
    keys: PersonalApiKeys,
    z: Int,
    x: Int,
    y: Int
): String {
    if (layer == MapBaseLayer.CUSTOM_TILE && keys.customMapBaseTileUrl.isNotBlank()) {
        return resolveXyzTemplate(keys.customMapBaseTileUrl.trim(), z, x, y, keys.mapApiKey)
    }
    if (layer == MapBaseLayer.SATELLITE && keys.customSatelliteTileUrl.isNotBlank()) {
        return resolveXyzTemplate(keys.customSatelliteTileUrl.trim(), z, x, y, keys.satelliteApiKey.ifBlank { keys.mapApiKey })
    }
    if ((layer == MapBaseLayer.TERRAIN || layer == MapBaseLayer.TOPOGRAPHIC) && keys.customTerrainTileUrl.isNotBlank()) {
        return resolveXyzTemplate(keys.customTerrainTileUrl.trim(), z, x, y, keys.mapApiKey)
    }

    return when (provider) {
        MapProvider.YANDEX_MAPS -> when (layer) {
            MapBaseLayer.SATELLITE, MapBaseLayer.HYBRID ->
                "https://core-sat.maps.yandex.net/tiles?l=sat&x=$x&y=$y&z=$z"
            else ->
                "https://core-renderer-tiles.maps.yandex.net/tiles?l=map&x=$x&y=$y&z=$z"
        }
        MapProvider.MAPBOX -> {
            val token = keys.mapApiKey.trim()
            if (token.isNotBlank()) {
                val styleId = when (layer) {
                    MapBaseLayer.MONOCHROME_BW -> "mapbox/light-v11"
                    MapBaseLayer.SATELLITE -> "mapbox/satellite-v9"
                    MapBaseLayer.HYBRID -> "mapbox/satellite-streets-v12"
                    MapBaseLayer.TERRAIN, MapBaseLayer.TOPOGRAPHIC -> "mapbox/outdoors-v12"
                    MapBaseLayer.DARK -> "mapbox/dark-v11"
                    else -> "mapbox/streets-v12"
                }
                "https://api.mapbox.com/styles/v1/$styleId/tiles/256/$z/$x/$y?access_token=$token"
            } else {
                defaultOpenTileUrl(layer, z, x, y)
            }
        }
        MapProvider.HERE -> {
            val apiKey = keys.mapApiKey.trim()
            if (apiKey.isNotBlank()) {
                val style = when (layer) {
                    MapBaseLayer.MONOCHROME_BW -> "lite.day"
                    MapBaseLayer.SATELLITE -> "satellite.day"
                    MapBaseLayer.HYBRID -> "hybrid.day"
                    MapBaseLayer.TERRAIN, MapBaseLayer.TOPOGRAPHIC -> "topo.day"
                    MapBaseLayer.DARK -> "explore.night"
                    else -> "explore.day"
                }
                "https://maps.hereapi.com/v3/base/mc/$z/$x/$y/png?style=$style&apiKey=$apiKey"
            } else {
                defaultOpenTileUrl(layer, z, x, y)
            }
        }
        MapProvider.CUSTOM_XYZ -> {
            if (keys.customMapBaseTileUrl.isNotBlank()) {
                resolveXyzTemplate(keys.customMapBaseTileUrl.trim(), z, x, y, keys.mapApiKey)
            } else {
                defaultOpenTileUrl(layer, z, x, y)
            }
        }
        else -> defaultOpenTileUrl(layer, z, x, y)
    }
}

private fun defaultOpenTileUrl(layer: MapBaseLayer, z: Int, x: Int, y: Int): String = when (layer) {
    MapBaseLayer.STANDARD -> "https://tile.openstreetmap.org/$z/$x/$y.png"
    MapBaseLayer.MONOCHROME_BW -> "https://basemaps.cartocdn.com/light_all/$z/$x/$y.png"
    MapBaseLayer.DARK -> "https://basemaps.cartocdn.com/dark_all/$z/$x/$y.png"
    MapBaseLayer.SATELLITE, MapBaseLayer.HYBRID ->
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
    MapBaseLayer.TERRAIN, MapBaseLayer.TOPOGRAPHIC ->
        "https://tile.opentopomap.org/$z/$x/$y.png"
    MapBaseLayer.CUSTOM_TILE -> "https://basemaps.cartocdn.com/dark_all/$z/$x/$y.png"
}

private fun weatherLayerColor(layer: MapWeatherLayer, cur: CurrentWeather, aqi: AirQualityData?): Color = when (layer) {
    MapWeatherLayer.BUILTIN_WEATHER -> SkyCyan
    MapWeatherLayer.TEMPERATURE, MapWeatherLayer.FEELS_LIKE ->
        if (cur.temperatureC >= 30) SeverityHigh else if (cur.temperatureC >= 18) SkyAmber else SkyCyan
    MapWeatherLayer.RAIN, MapWeatherLayer.PRECIPITATION, MapWeatherLayer.HUMIDITY, MapWeatherLayer.DEW_POINT -> SkyCyan
    MapWeatherLayer.SNOW -> Color(0xFFE0F2FE)
    MapWeatherLayer.WIND, MapWeatherLayer.WIND_GUST, MapWeatherLayer.WIND_DIRECTION -> Color(0xFF38BDF8)
    MapWeatherLayer.LIGHTNING, MapWeatherLayer.STORM_CELLS, MapWeatherLayer.CAPE -> SeverityExtreme
    MapWeatherLayer.UV -> Color(0xFFA855F7)
    MapWeatherLayer.VISIBILITY, MapWeatherLayer.FOG -> Color(0xFF94A3B8)
    MapWeatherLayer.AIR_QUALITY -> aqi?.usAqi?.let { aqiColor(it) } ?: SeverityLow
    else -> SkyCobalt
}

private fun layerReadingSummary(
    layer: MapWeatherLayer,
    cur: CurrentWeather?,
    aqi: AirQualityData?,
    prefs: UserPreferences
): String? {
    if (layer == MapWeatherLayer.DAY_NIGHT) return "Solar Terminator"
    if (cur == null) return null
    return when (layer) {
        MapWeatherLayer.BUILTIN_WEATHER -> buildString {
            append(GeoUtils.formatTemperature(cur.temperatureC, prefs.temperatureUnit))
            cur.windSpeedKmh?.let { append(" · ").append(GeoUtils.formatWind(it, prefs.windUnit)) }
            cur.cloudCoverPercent?.let { append(" · ").append(it).append("% clouds") }
        }
        MapWeatherLayer.TEMPERATURE -> GeoUtils.formatTemperature(cur.temperatureC, prefs.temperatureUnit)
        MapWeatherLayer.FEELS_LIKE -> GeoUtils.formatTemperature(cur.feelsLikeC, prefs.temperatureUnit)
        MapWeatherLayer.RAIN -> GeoUtils.formatPrecipitation(cur.rainMm ?: cur.precipitationMm, prefs.precipitationUnit)
        MapWeatherLayer.PRECIPITATION -> GeoUtils.formatPrecipitation(cur.precipitationMm, prefs.precipitationUnit)
        MapWeatherLayer.CLOUD_COVER -> cur.cloudCoverPercent?.let { "$it%" }
        MapWeatherLayer.WIND -> GeoUtils.formatWind(cur.windSpeedKmh, prefs.windUnit)
        MapWeatherLayer.WIND_GUST -> GeoUtils.formatWind(cur.windGustKmh, prefs.windUnit)
        MapWeatherLayer.HUMIDITY -> cur.humidityPercent?.let { "$it%" }
        MapWeatherLayer.PRESSURE -> GeoUtils.formatPressure(cur.pressureHpa, prefs.pressureUnit)
        MapWeatherLayer.UV -> cur.uvIndex?.let { String.format(Locale.US, "%.1f", it) }
        MapWeatherLayer.VISIBILITY -> GeoUtils.formatVisibility(cur.visibilityKm, prefs.visibilityUnit)
        MapWeatherLayer.AIR_QUALITY -> aqi?.usAqi?.let { "US AQI $it" }
        MapWeatherLayer.LIGHTNING, MapWeatherLayer.STORM_CELLS, MapWeatherLayer.CAPE ->
            cur.capeJoulesKg?.let { "${it.roundToInt()} J/kg" }
        else -> null
    }
}
