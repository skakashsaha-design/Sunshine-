<div align="center">

# 🛰️ SkyPulse — Weather, Local Telemetry, Astronomy & Global Hazard Intelligence

**Native Kotlin · Jetpack Compose Material 3 · Offline-First · 1 GB Low-RAM Optimized**

[![Android CI & APK](https://img.shields.io/badge/Android-API%2024%E2%80%9336-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#-build-test--apk-workflows)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x%20%2B%20Coroutines-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#-source-code-architecture)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](#-core-capabilities)
[![Google Maps + RainViewer](https://img.shields.io/badge/Maps-Google%20Maps%20%2B%20RainViewer-EA4335?style=for-the-badge&logo=googlemaps&logoColor=white)](#-core-capabilities)
[![Gradle](https://img.shields.io/badge/Gradle-9.3.1-02303A?style=for-the-badge&logo=gradle&logoColor=white)](#-build-test--apk-workflows)

</div>

---

## 🌍 Overview

**SkyPulse** is an open-architecture Android meteorological, environmental, astronomy, and disaster intelligence application built with **Kotlin** and **Jetpack Compose Material 3**. It works immediately out of the box with zero-key public feeds while offering an optional **10-Domain API & Provider Manager** so power users can plug in personal API keys, custom endpoints, map tile layers, RSS feeds, and AI models without any server pre-validation.

---

## ✨ Core Capabilities

| Domain | Highlights |
| --- | --- |
| 📡 **Local Ground Observations (METAR)** | Automatically queries the nearest **NOAA Aviation Weather METAR** station near your active coordinates, displaying ICAO code, distance (km), live observed temperature vs. model delta, dewpoint, wind, visibility, altimeter pressure, flight category (`VFR`/`MVFR`/`IFR`), and raw `METAR` string (`OBSERVED`). |
| 📊 **High-Precision Telemetry** | 25+ real-time meteorological metrics including **Sea-Level vs. Surface Pressure**, **Vapor Pressure Deficit (VPD)**, **Evapotranspiration (ET₀)**, **Wet-Bulb Temperature**, **Convective Showers**, **Snowfall & Snow Depth**, **CAPE**, **Freezing Level**, **Soil Temp/Moisture**, and an expandable **Raw Telemetry Trace** JSON viewer. |
| ⛈️ **Incoming Storm, Rain & Snow Warnings** | Proactive 6-hour & 24-hour hazard detector + **WorkManager** background monitor that warns and notifies with distinct category icons (`ic_notif_storm`, `ic_notif_snow`, `ic_notif_rain`, `ic_notif_cloudy`) for incoming **Thunderstorms (WMO/CAPE)**, **Snowfall**, **Freezing Rain / Sleet**, **Heavy Rain**, **Rain**, **Gale Winds**, and **Dense Fog**. |
| 🌋 **Local (≤ 500 km) & Global Disasters** | Dual **Local + Global USGS Earthquake** feeds (`M1.5+` within `500 km` & `M2.5+` worldwide), **NASA EONET**, **UN/EC GDACS**, **NOAA NWS**, **Open-Meteo GloFAS Floods**, optional **NASA FIRMS** thermal hotspots, **Scope Filter Chips** (`All` / `Local ≤500 km` / `Global`), plus **Bangladesh BMD & BWOT Watch** (cyclones, *Kalboishakhi* squalls, monsoon rain, heatwaves, cold waves). |
| 📰 **Local, Weather & Disaster News + TTS** | Dynamic city/country-targeted **Google News Local RSS**, **Disaster News RSS**, **ReliefWeb Disasters**, **GDACS**, and **USGS** feeds + Room-persisted **Custom RSS/Atom** subscriptions, category chips (`All`, `Local News`, `Disaster News`, `Weather`, `Earthquakes`, `Custom`), 6-language support (`EN`, `BN`, `HI`, `ES`, `FR`, `JA`), and built-in **Text-to-Speech** narration. |
| 🗺️ **Interactive Weather Maps & Layers** | **Google Maps Compose SDK** (when `GOOGLE_MAPS_KEY` is configured) or zero-key **OpenStreetMap / CartoDB / Esri / OpenTopoMap / Custom XYZ** renderer with **RainViewer Past & Nowcast Radar**, **Infrared Satellite**, **Wind**, **Disaster Pins**, and **Point-Tap Weather Inspection**. |
| 🎛️ **10-Domain API & Provider Manager** | Unified personal configuration center covering **Weather**, **Maps**, **Map Layers**, **Disasters**, **Alerts**, **Astronomy**, **AI Chat & Advisor**, **Live Wallpaper**, **Sound & Audio**, and **News & RSS**—plus live **Combine Weather APIs** ensemble blending and **API Ping Test & Compare**. |
| 🤖 **Optional Personal AI & Today Advisor** | Built-in **Morning/Afternoon/Evening/Night** analysis advising **what to wear**, **daily hydration targets (L & glasses)**, and **foods to eat or avoid**. Optionally bring your own unvalidated key for **ChatGPT**, **Gemini**, **OpenRouter**, **Groq**, **Claude**, **DeepSeek**, or a **Custom Endpoint**. |
| 🌙 **Astronomy, Live Wallpaper & Widgets** | Exact solar twilights, **next New / First Quarter / Full / Last Quarter Moon calendar dates**, stargazing index, seasonal **Star Catalog**, **24h/1h Event Reminders**, OpenGL-light **Live Wallpaper & Soundscapes**, and **Jetpack Glance Material 3** home-screen widgets. |

---

## 💻 Source Code Architecture

```text
app/src/main/java/com/example/
├── audio/            # Ambient rain, thunder, wind & custom stream SoundEngine
├── data/
│   ├── local/        # Room Database (v3), DataStore Preferences, ProviderRegistry
│   ├── remote/       # OpenMeteo, MET Norway, WeatherAPI, AccuWeather, Tomorrow.io,
│   │                 # Weatherbit, Google Weather, NOAA METAR, BMD, USGS Local/Global,
│   │                 # NASA EONET/FIRMS, GDACS, ReliefWeb, RainViewer, Google News RSS
│   └── repository/   # WeatherRepository (Ensemble Blending, Local Obs, Ping, News),
│                     # DisasterAlertRepository, LocationRepository
├── domain/
│   ├── calc/         # MeteorologyCalculator, AstronomyCalculator, AqiCalculator,
│   │                 # TripPlannerCalculator, GeoUtils (all global units), PerformanceHelper
│   └── model/        # WeatherModels, AlertDisasterModels, AstronomyModels, SettingsModels
├── notification/     # Incoming Storm/Snow/Rain Warnings, MorningBriefingBuilder, IconResolver
├── ui/
│   ├── components/   # 4 Weather Icon Packs, Vector Logo, Charts, SplashOverlay
│   ├── screens/      # Home, Forecast, WeatherDetail (+ METAR & Trace), Map, Alerts,
│   │                 # Disasters (Local/Global), News & TTS, ApiManager (10 Domains), About
│   └── theme/        # Bundled Google Fonts Typography, ColorSchemes, M3 Shapes
├── wallpaper/        # Interactive Live Sky Wallpaper Service
├── widget/           # Jetpack Glance M3 & Classic RemoteViews Widgets
└── worker/           # WorkManager Background Alert/Disaster Sync, Morning Briefing & Astronomy
```

---

## 🔑 Zero-Key Defaults & Optional Secrets

SkyPulse requires **zero API keys** to fetch live telemetry, ground METAR observations, local/global disasters, radar frames, and localized news.

- **Build-time Secrets (AI Studio Secrets Panel or `.env`)**: Optionally set `GOOGLE_MAPS_KEY` (only needed for Google Maps Compose tiles; OSM/Carto/Esri works automatically) or pre-populate commercial keys. Never edit `local.properties` or commit `.env`.
- **In-App Personal API Manager**: Paste keys or custom endpoints directly inside **More → All API & Provider Manager** across all 10 domains—no external key validation gatekeeping is enforced.

---

## 🚀 Build, Test & APK Workflows

### Local Gradle Commands

```bash
# 🧪 Run all Unit & Robolectric Tests
gradle :app:testDebugUnitTest

# 🔍 Run Android Lint
gradle :app:lintDebug

# 📦 Build Debug APK (app/build/outputs/apk/debug/app-debug.apk)
gradle :app:assembleDebug
```

### GitHub Actions Workflows

1. **⚡ Continuous Integration & Debug APK (`.github/workflows/android-apk.yml`)**
   - Triggers on `push`, `pull_request` (`main` / `master`), and manual dispatch.
   - Runs **Unit & Robolectric Tests (`:app:testDebugUnitTest`)**, **Android Lint (`:app:lintDebug`)**, and **Debug APK build (`:app:assembleDebug`)** (plus optional signed Release APK when `KEYSTORE_BASE64` secret is provided).
   - Publishes a Markdown summary table to `$GITHUB_STEP_SUMMARY` and uploads `skypulse-debug-apk`, `unit-test-reports`, and `android-lint-report`.
2. **🏷️ Tagged Release APK & AAB Publisher (`.github/workflows/android-release.yml`)**
   - Triggers automatically on version tags (`v*`, e.g., `v1.2.0`) or manual dispatch.
   - Verifies unit tests, packages both **Release APK (`:app:assembleRelease`)** & **Play Store App Bundle (`:app:bundleRelease`)** (falling back cleanly to debug-signed APK when release keystore secrets aren't set), and creates a **GitHub Release** with attached `.apk` / `.aab` artifacts.

---

## 👨‍💻 Developer

- **Developer**: Arko Saha (`skakashsaha@gmail.com`)  
Origin (Bangladesh 🇧🇩)
Telegram https://t.me/+3YxmuB2BSyI2MmI1
