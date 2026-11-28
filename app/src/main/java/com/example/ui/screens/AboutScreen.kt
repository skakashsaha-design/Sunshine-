package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.SkyPulseLogo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_about)) },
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
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(shape = RoundedCornerShape(20.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SkyPulseLogo(modifier = Modifier.size(46.dp))
                                Text("SkyPulse Meteorological Platform", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            }
                            Text("Developer: ${stringResource(R.string.about_developer_name)} (Bangladesh)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.about_developer_role), style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:skakashsaha@gmail.com"))
                                    runCatching { context.startActivity(intent) }
                                }
                            ) {
                                Icon(Icons.Default.Email, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.about_developer_email))
                            }
                        }
                    }
                }

                item {
                    Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Authoritative Data Sources", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text("• Weather & Extended Telemetry: Open-Meteo (VPD, ET0, CAPE, Surface Pressure), MET Norway Locationforecast 2.0, WeatherAPI, AccuWeather, Tomorrow.io, Weatherbit, Google Weather")
                            Text("• Local Ground Station Observations: NOAA Aviation Weather Center Live METAR (ICAO/Surface)")
                            Text("• Air Quality: Open-Meteo CAMS Global Atmospheric Model")
                            Text("• Precipitation Radar & IR: RainViewer Weather Maps")
                            Text("• Local & Global Disasters: USGS Earthquakes (Global M2.5+ & Local <=500 km M1.5+), NASA EONET v3, UN/EC GDACS, NOAA NWS, NASA FIRMS, ReliefWeb")
                            Text("• News & RSS: Google News Localized & Disaster RSS, ReliefWeb, GDACS, USGS, Custom RSS/Atom Feeds")
                            Text("• Bangladesh Companion: BMD Threshold Engine & BWOT Convective Watch (bmd.gov.bd)")
                            Text("• Map Base Tiles: Google Maps Compose SDK, OpenStreetMap, CartoDB, Esri World Imagery, OpenTopoMap")
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_source_code_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Source Code & Open Architecture", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Native Kotlin + Jetpack Compose Material 3 project exportable as source ZIP or GitHub repository with GitHub Actions CI/CD APK & Release workflows.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "App ID: ${BuildConfig.APPLICATION_ID} · Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "app/src/main/java/com/example/\n" +
                                        "├── data/local/       Room v3 DB, DataStore, ProviderRegistry\n" +
                                        "├── data/remote/      OpenMeteo, MET, METAR, Radar, USGS, RSS\n" +
                                        "├── data/repository/  Ensemble Blending, Local Obs, Disasters\n" +
                                        "├── domain/calc/      Meteorology, Astronomy, AQI, GeoUtils\n" +
                                        "├── notification/     Storm/Snow/Rain Warnings & Icon Resolver\n" +
                                        "├── ui/screens/       10-Domain API Manager, Maps, News, Chat\n" +
                                        "└── worker/widget/    WorkManager Sync & Glance M3 Widgets",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
