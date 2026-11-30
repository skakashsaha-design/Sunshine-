package com.example.domain.calc

import com.example.domain.model.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

object AstronomyCalculator {

    private const val SYNODIC_MONTH = 29.530588853
    // Known New Moon epoch: 2000-01-06 18:14 UTC
    private const val NEW_MOON_EPOCH_MS = 947182440000L

    fun calculate(
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        epochMs: Long = System.currentTimeMillis(),
        cloudCoverPercent: Int? = null
    ): AstronomySnapshot {
        val tz = runCatching { TimeZone.getTimeZone(timezoneId) }.getOrDefault(TimeZone.getDefault())
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMs }

        val sunPos = calculateSolarPosition(latitude, longitude, epochMs)
        val sunriseMin = calculateSunEventMinutes(latitude, longitude, cal, tz, zenithDeg = 90.833, isSunrise = true)
        val sunsetMin = calculateSunEventMinutes(latitude, longitude, cal, tz, zenithDeg = 90.833, isSunrise = false)
        val civilDawnMin = calculateSunEventMinutes(latitude, longitude, cal, tz, zenithDeg = 96.0, isSunrise = true)
        val civilDuskMin = calculateSunEventMinutes(latitude, longitude, cal, tz, zenithDeg = 96.0, isSunrise = false)
        val goldenEndMorningMin = calculateSunEventMinutes(latitude, longitude, cal, tz, zenithDeg = 84.0, isSunrise = true)
        val goldenStartEveningMin = calculateSunEventMinutes(latitude, longitude, cal, tz, zenithDeg = 84.0, isSunrise = false)

        val solarNoonMin = if (sunriseMin != null && sunsetMin != null) {
            (sunriseMin + sunsetMin) / 2
        } else {
            (720 - (longitude * 4.0).roundToInt() + tz.getOffset(epochMs) / 60000).coerceIn(0, 1439)
        }

        val dayLengthMin = if (sunriseMin != null && sunsetMin != null) {
            (sunsetMin - sunriseMin).coerceIn(0, 1440)
        } else if (sunPos.first > 0) 1440 else 0

        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val isDay = sunriseMin != null && sunsetMin != null && nowMin in sunriseMin..sunsetMin
        val remainingMin = when {
            sunriseMin == null || sunsetMin == null -> 0
            nowMin < sunriseMin -> dayLengthMin
            nowMin <= sunsetMin -> (sunsetMin - nowMin).coerceAtLeast(0)
            else -> 0
        }

        val progress = if (sunriseMin != null && sunsetMin != null && sunsetMin > sunriseMin) {
            ((nowMin - sunriseMin).toFloat() / (sunsetMin - sunriseMin).toFloat()).coerceIn(0f, 1f)
        } else 0f

        val sunData = SunData(
            sunriseTime = formatMinutes(sunriseMin),
            sunsetTime = formatMinutes(sunsetMin),
            solarNoonTime = formatMinutes(solarNoonMin),
            civilDawnTime = formatMinutes(civilDawnMin),
            civilDuskTime = formatMinutes(civilDuskMin),
            goldenHourMorning = if (sunriseMin != null && goldenEndMorningMin != null) "${formatMinutes(sunriseMin)} – ${formatMinutes(goldenEndMorningMin)}" else "N/A",
            goldenHourEvening = if (goldenStartEveningMin != null && sunsetMin != null) "${formatMinutes(goldenStartEveningMin)} – ${formatMinutes(sunsetMin)}" else "N/A",
            blueHourMorning = if (civilDawnMin != null && sunriseMin != null) "${formatMinutes(civilDawnMin)} – ${formatMinutes(sunriseMin)}" else "N/A",
            blueHourEvening = if (sunsetMin != null && civilDuskMin != null) "${formatMinutes(sunsetMin)} – ${formatMinutes(civilDuskMin)}" else "N/A",
            dayLengthFormatted = "${dayLengthMin / 60}h ${dayLengthMin % 60}m",
            dayLengthMinutes = dayLengthMin,
            remainingDaylightFormatted = "${remainingMin / 60}h ${remainingMin % 60}m",
            sunProgressFraction = progress,
            sunAltitudeDeg = sunPos.first,
            sunAzimuthDeg = sunPos.second,
            isDaylight = isDay,
            isTwilight = !isDay && sunPos.first > -6.0
        )

        val moonData = calculateMoon(latitude, longitude, tz, epochMs)

        // Dynamic Stargazing suitability score factoring cloud cover + lunar glare
        val cloudPenalty = ((cloudCoverPercent ?: 25) * 0.78).roundToInt()
        val glarePenalty = ((moonData.illuminationPercent / 100.0) * 16.0).roundToInt()
        val stargazingScore = (100 - cloudPenalty - glarePenalty).coerceIn(5, 99)
        val stargazingLabel = when {
            stargazingScore >= 80 -> "Pristine Stargazing"
            stargazingScore >= 60 -> "Good Viewing Window"
            stargazingScore >= 38 -> "Partial Cloud Obstruction"
            else -> "Overcast / Obstructed"
        }

        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val isNorthern = latitude >= 0.0
        val constellations = buildVisibleConstellations(month, isNorthern)
        val events = buildUpcomingEvents(epochMs, tz, moonData)
        val skyMap = buildSkyMap(latitude, longitude, epochMs, cal, sunPos, moonData.moonAltitudeDeg, moonData.moonAzimuthDeg)

        return AstronomySnapshot(
            sun = sunData,
            moon = moonData,
            stargazingScore = stargazingScore,
            stargazingLabel = stargazingLabel,
            constellations = constellations,
            events = events,
            calculatedAtEpochMs = epochMs,
            origin = DataOrigin.CALCULATED,
            skyMap = skyMap
        )
    }

    private data class CatalogStar(
        val id: String,
        val name: String,
        val constellation: String,
        val raHours: Double,
        val decDeg: Double,
        val magnitude: Double,
        val colorArgb: Long
    )

    private val starCatalog = listOf(
        // Orion
        CatalogStar("ori_betelgeuse", "Betelgeuse", "Orion", 5.9195, 7.407, 0.42, 0xFFFFB078),
        CatalogStar("ori_rigel", "Rigel", "Orion", 5.2423, -8.202, 0.13, 0xFFBAE6FD),
        CatalogStar("ori_bellatrix", "Bellatrix", "Orion", 5.4189, 6.350, 1.64, 0xFFE0F2FE),
        CatalogStar("ori_saiph", "Saiph", "Orion", 5.7959, -9.670, 2.09, 0xFFE0F2FE),
        CatalogStar("ori_alnitak", "Alnitak", "Orion", 5.6793, -1.943, 1.77, 0xFFBAE6FD),
        CatalogStar("ori_alnilam", "Alnilam", "Orion", 5.6036, -1.202, 1.69, 0xFFBAE6FD),
        CatalogStar("ori_mintaka", "Mintaka", "Orion", 5.5334, -0.299, 2.23, 0xFFE0F2FE),
        // Canis Major / Minor & Taurus
        CatalogStar("cma_sirius", "Sirius", "Canis Major", 6.7525, -16.716, -1.46, 0xFFE0F2FE),
        CatalogStar("cmi_procyon", "Procyon", "Canis Minor", 7.6550, 5.225, 0.34, 0xFFFEF3C7),
        CatalogStar("tau_aldebaran", "Aldebaran", "Taurus", 4.5987, 16.509, 0.85, 0xFFFDBA74),
        CatalogStar("tau_elnath", "Elnath", "Taurus", 5.4382, 28.607, 1.65, 0xFFE0F2FE),
        CatalogStar("aur_capella", "Capella", "Auriga", 5.2782, 45.998, 0.08, 0xFFFEF08A),
        CatalogStar("gem_pollux", "Pollux", "Gemini", 7.7553, 28.026, 1.14, 0xFFFDE68A),
        CatalogStar("gem_castor", "Castor", "Gemini", 7.5767, 31.888, 1.58, 0xFFF8FAFC),
        // Ursa Major & Polaris
        CatalogStar("umi_polaris", "Polaris", "Ursa Minor", 2.5303, 89.264, 1.98, 0xFFFEF08A),
        CatalogStar("uma_dubhe", "Dubhe", "Ursa Major", 11.0621, 61.751, 1.79, 0xFFFDE68A),
        CatalogStar("uma_merak", "Merak", "Ursa Major", 11.0307, 56.382, 2.37, 0xFFF8FAFC),
        CatalogStar("uma_phecda", "Phecda", "Ursa Major", 11.8972, 53.695, 2.44, 0xFFF8FAFC),
        CatalogStar("uma_megrez", "Megrez", "Ursa Major", 12.2570, 57.033, 3.31, 0xFFF8FAFC),
        CatalogStar("uma_alioth", "Alioth", "Ursa Major", 12.9005, 55.960, 1.77, 0xFFF8FAFC),
        CatalogStar("uma_mizar", "Mizar", "Ursa Major", 13.3988, 54.925, 2.27, 0xFFF8FAFC),
        CatalogStar("uma_alkaid", "Alkaid", "Ursa Major", 13.7923, 49.313, 1.86, 0xFFBAE6FD),
        // Cassiopeia
        CatalogStar("cas_caph", "Caph", "Cassiopeia", 0.1529, 59.150, 2.28, 0xFFFEF3C7),
        CatalogStar("cas_schedar", "Schedar", "Cassiopeia", 0.6751, 56.537, 2.23, 0xFFFDBA74),
        CatalogStar("cas_gamma", "Navi", "Cassiopeia", 0.9451, 60.717, 2.47, 0xFFBAE6FD),
        CatalogStar("cas_ruchbah", "Ruchbah", "Cassiopeia", 1.4303, 60.235, 2.68, 0xFFF8FAFC),
        CatalogStar("cas_segin", "Segin", "Cassiopeia", 1.9066, 63.670, 3.37, 0xFFBAE6FD),
        // Summer Triangle & Cygnus
        CatalogStar("lyr_vega", "Vega", "Lyra", 18.6156, 38.784, 0.03, 0xFFBAE6FD),
        CatalogStar("aql_altair", "Altair", "Aquila", 19.8464, 8.868, 0.77, 0xFFF8FAFC),
        CatalogStar("cyg_deneb", "Deneb", "Cygnus", 20.6905, 45.280, 1.25, 0xFFE0F2FE),
        CatalogStar("cyg_sadr", "Sadr", "Cygnus", 20.3705, 40.257, 2.20, 0xFFFEF08A),
        CatalogStar("cyg_albireo", "Albireo", "Cygnus", 19.5126, 27.960, 3.08, 0xFFFDBA74),
        // Leo & Spring
        CatalogStar("leo_regulus", "Regulus", "Leo", 10.1395, 11.967, 1.35, 0xFFBAE6FD),
        CatalogStar("leo_algieba", "Algieba", "Leo", 10.3329, 19.841, 2.08, 0xFFFDBA74),
        CatalogStar("leo_denebola", "Denebola", "Leo", 11.8177, 14.572, 2.14, 0xFFF8FAFC),
        CatalogStar("boo_arcturus", "Arcturus", "Bootes", 14.2610, 19.182, -0.05, 0xFFFB923C),
        CatalogStar("vir_spica", "Spica", "Virgo", 13.4199, -11.161, 0.97, 0xFFBAE6FD),
        // Scorpius & Southern
        CatalogStar("sco_antares", "Antares", "Scorpius", 16.4901, -26.432, 0.96, 0xFFF87171),
        CatalogStar("sco_shaula", "Shaula", "Scorpius", 17.5601, -37.104, 1.63, 0xFFBAE6FD),
        CatalogStar("sco_sargas", "Sargas", "Scorpius", 17.6220, -42.998, 1.87, 0xFFFEF08A),
        CatalogStar("psa_fomalhaut", "Fomalhaut", "Piscis Austrinus", 22.9608, -29.622, 1.16, 0xFFF8FAFC),
        CatalogStar("cru_acrux", "Acrux", "Crux", 12.4433, -63.099, 0.77, 0xFFBAE6FD),
        CatalogStar("cru_mimosa", "Mimosa", "Crux", 12.7953, -59.689, 1.25, 0xFFBAE6FD),
        CatalogStar("cru_gacrux", "Gacrux", "Crux", 12.5194, -57.113, 1.63, 0xFFF87171),
        CatalogStar("cen_alpha", "Alpha Centauri", "Centaurus", 14.6600, -60.834, -0.27, 0xFFFEF08A)
    )

    private val constellationSegments = listOf(
        SkyConstellationLine("Orion", "ori_betelgeuse", "ori_bellatrix"),
        SkyConstellationLine("Orion", "ori_betelgeuse", "ori_alnitak"),
        SkyConstellationLine("Orion", "ori_bellatrix", "ori_mintaka"),
        SkyConstellationLine("Orion", "ori_mintaka", "ori_alnilam"),
        SkyConstellationLine("Orion", "ori_alnilam", "ori_alnitak"),
        SkyConstellationLine("Orion", "ori_mintaka", "ori_rigel"),
        SkyConstellationLine("Orion", "ori_alnitak", "ori_saiph"),
        SkyConstellationLine("Orion", "ori_rigel", "ori_saiph"),
        SkyConstellationLine("Ursa Major", "uma_dubhe", "uma_merak"),
        SkyConstellationLine("Ursa Major", "uma_merak", "uma_phecda"),
        SkyConstellationLine("Ursa Major", "uma_phecda", "uma_megrez"),
        SkyConstellationLine("Ursa Major", "uma_megrez", "uma_dubhe"),
        SkyConstellationLine("Ursa Major", "uma_megrez", "uma_alioth"),
        SkyConstellationLine("Ursa Major", "uma_alioth", "uma_mizar"),
        SkyConstellationLine("Ursa Major", "uma_mizar", "uma_alkaid"),
        SkyConstellationLine("Cassiopeia", "cas_caph", "cas_schedar"),
        SkyConstellationLine("Cassiopeia", "cas_schedar", "cas_gamma"),
        SkyConstellationLine("Cassiopeia", "cas_gamma", "cas_ruchbah"),
        SkyConstellationLine("Cassiopeia", "cas_ruchbah", "cas_segin"),
        SkyConstellationLine("Summer Triangle", "lyr_vega", "cyg_deneb"),
        SkyConstellationLine("Summer Triangle", "cyg_deneb", "aql_altair"),
        SkyConstellationLine("Summer Triangle", "aql_altair", "lyr_vega"),
        SkyConstellationLine("Cygnus", "cyg_deneb", "cyg_sadr"),
        SkyConstellationLine("Cygnus", "cyg_sadr", "cyg_albireo"),
        SkyConstellationLine("Leo", "leo_regulus", "leo_algieba"),
        SkyConstellationLine("Leo", "leo_algieba", "leo_denebola"),
        SkyConstellationLine("Leo", "leo_denebola", "leo_regulus"),
        SkyConstellationLine("Scorpius", "sco_antares", "sco_shaula"),
        SkyConstellationLine("Scorpius", "sco_shaula", "sco_sargas"),
        SkyConstellationLine("Crux", "cru_acrux", "cru_gacrux"),
        SkyConstellationLine("Crux", "cru_mimosa", "cru_acrux")
    )

    private fun raDecToAltAz(
        raHours: Double,
        decDeg: Double,
        latitude: Double,
        longitude: Double,
        epochMs: Long
    ): Pair<Double, Double> {
        val jd = epochMs / 86400000.0 + 2440587.5
        val d = jd - 2451545.0
        val gmstHours = ((18.697374558 + 24.06570982441908 * d) % 24.0 + 24.0) % 24.0
        val lstHours = ((gmstHours + longitude / 15.0) % 24.0 + 24.0) % 24.0
        val haRad = Math.toRadians((lstHours - raHours) * 15.0)
        val decRad = Math.toRadians(decDeg)
        val latRad = Math.toRadians(latitude)
        val alt = asin((sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(haRad)).coerceIn(-1.0, 1.0))
        val az = atan2(-sin(haRad), tan(decRad) * cos(latRad) - sin(latRad) * cos(haRad))
        return Math.toDegrees(alt) to ((Math.toDegrees(az) + 360.0) % 360.0)
    }

    private fun projectHorizonDome(altDeg: Double, azDeg: Double): Pair<Float, Float> {
        val r = ((90.0 - altDeg) / 90.0).coerceIn(0.0, 1.35)
        val azRad = Math.toRadians(azDeg)
        // Zenith centered: North=Up, East=Left, South=Down, West=Right
        val nx = (0.5 - 0.45 * r * sin(azRad)).toFloat()
        val ny = (0.5 - 0.45 * r * cos(azRad)).toFloat()
        return nx to ny
    }

    private fun compassLabel(azDeg: Double): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((azDeg + 22.5) / 45.0).toInt()) % 8
        return dirs[idx]
    }

    private data class OrbitalElements(
        val name: String,
        val nameBn: String,
        val symbol: String,
        val colorArgb: Long,
        val magLabel: String,
        val n0: Double, val nDot: Double,
        val i0: Double, val iDot: Double,
        val w0: Double, val wDot: Double,
        val a: Double, val e0: Double, val eDot: Double,
        val m0: Double, val mDot: Double
    )

    private fun heliocentricEcliptic(el: OrbitalElements, d: Double): Triple<Double, Double, Double> {
        val n = Math.toRadians(el.n0 + el.nDot * d)
        val i = Math.toRadians(el.i0 + el.iDot * d)
        val w = Math.toRadians(el.w0 + el.wDot * d)
        val e = el.e0 + el.eDot * d
        val mDeg = ((el.m0 + el.mDot * d) % 360.0 + 360.0) % 360.0
        val m = Math.toRadians(mDeg)
        var ecc = m + e * sin(m) * (1.0 + e * cos(m))
        repeat(3) {
            ecc -= (ecc - e * sin(ecc) - m) / (1.0 - e * cos(ecc))
        }
        val xv = el.a * (cos(ecc) - e)
        val yv = el.a * sqrt(1.0 - e * e) * sin(ecc)
        val v = atan2(yv, xv)
        val r = hypot(xv, yv)
        val xh = r * (cos(n) * cos(v + w) - sin(n) * sin(v + w) * cos(i))
        val yh = r * (sin(n) * cos(v + w) + cos(n) * sin(v + w) * cos(i))
        val zh = r * (sin(v + w) * sin(i))
        return Triple(xh, yh, zh)
    }

    private fun calculateVisiblePlanets(latitude: Double, longitude: Double, epochMs: Long): List<VisiblePlanetInfo> {
        val jd = epochMs / 86400000.0 + 2440587.5
        val d = jd - 2451543.5
        val earth = heliocentricEcliptic(
            OrbitalElements("Earth", "পৃথিবী", "⊕", 0xFF38BDF8, "", 0.0, 0.0, 0.0, 0.0, 282.9404, 4.70935E-5, 1.0, 0.016709, -1.151E-9, 356.0470, 0.9856002585),
            d
        )
        val eps = Math.toRadians(23.4393 - 3.563E-7 * d)
        val planets = listOf(
            OrbitalElements("Mercury", "বুধ", "☿", 0xFFCBD5E1, "Mag -0.2", 48.3313, 3.24587E-5, 7.0047, 5.00E-8, 29.1241, 1.01444E-5, 0.387098, 0.205635, 5.59E-10, 168.6562, 4.0923344368),
            OrbitalElements("Venus", "শুক্র", "♀", 0xFFFEF9C3, "Mag -4.0", 76.6799, 2.46590E-5, 3.3946, 2.75E-8, 54.8910, 1.38374E-5, 0.723330, 0.006773, -1.302E-9, 48.0052, 1.6021302244),
            OrbitalElements("Mars", "মঙ্গল", "♂", 0xFFF87171, "Mag +0.5", 49.5574, 2.11081E-5, 1.8497, -1.78E-8, 286.5016, 2.92961E-5, 1.523688, 0.093405, 2.516E-9, 18.6021, 0.5240207766),
            OrbitalElements("Jupiter", "বৃহস্পতি", "♃", 0xFFFDE68A, "Mag -2.2", 100.4542, 2.76854E-5, 1.3030, -1.557E-7, 273.8777, 1.64505E-5, 5.20256, 0.048498, 4.469E-9, 19.8950, 0.0830853001),
            OrbitalElements("Saturn", "শনি", "♄", 0xFFFDBA74, "Mag +0.6", 113.6634, 2.38980E-5, 2.4886, -1.081E-7, 339.3939, 2.97661E-5, 9.55475, 0.055546, -9.499E-9, 316.9670, 0.0334442282)
        )
        return planets.map { p ->
            val pos = heliocentricEcliptic(p, d)
            val gx = pos.first - earth.first
            val gy = pos.second - earth.second
            val gz = pos.third - earth.third
            val lonEcl = atan2(gy, gx)
            val latEcl = atan2(gz, hypot(gx, gy))
            val xEq = cos(lonEcl) * cos(latEcl)
            val yEq = sin(lonEcl) * cos(latEcl) * cos(eps) - sin(latEcl) * sin(eps)
            val zEq = sin(lonEcl) * cos(latEcl) * sin(eps) + sin(latEcl) * cos(eps)
            val raHours = (((Math.toDegrees(atan2(yEq, xEq)) / 15.0) % 24.0) + 24.0) % 24.0
            val decDeg = Math.toDegrees(atan2(zEq, hypot(xEq, yEq)))
            val (alt, az) = raDecToAltAz(raHours, decDeg, latitude, longitude, epochMs)
            val (nx, ny) = projectHorizonDome(alt, az)
            VisiblePlanetInfo(
                name = p.name,
                nameBn = p.nameBn,
                symbol = p.symbol,
                colorArgb = p.colorArgb,
                altitudeDeg = alt,
                azimuthDeg = az,
                normX = nx,
                normY = ny,
                magnitudeLabel = p.magLabel,
                directionLabel = compassLabel(az),
                isVisible = alt > 0.0
            )
        }
    }

    fun calculateSolarSystemPlanets(epochMs: Long): List<SolarSystemPlanet> {
        val jd = epochMs / 86400000.0 + 2440587.5
        val d = jd - 2451543.5
        data class PlanetSpec(
            val id: String,
            val name: String,
            val nameBn: String,
            val symbol: String,
            val colorArgb: Long,
            val a: Double,
            val l0: Double,
            val rateDegPerDay: Double,
            val periodDays: Double,
            val relSize: Float,
            val hasRings: Boolean,
            val moons: Int,
            val inner: Boolean,
            val summaryEn: String,
            val summaryBn: String
        )
        val specs = listOf(
            PlanetSpec("mercury", "Mercury", "বুধ", "☿", 0xFFCBD5E1, 0.387, 252.25, 4.092334, 88.0, 0.38f, false, 0, true, "Closest rocky world to the Sun; fastest 88-day orbit.", "সূর্যের সবচেয়ে কাছের পাথুরে গ্রহ; কক্ষপথ ৮৮ দিনে পূর্ণ হয়।"),
            PlanetSpec("venus", "Venus", "শুক্র", "♀", 0xFFFEF08A, 0.723, 181.98, 1.602130, 224.7, 0.72f, false, 0, true, "Brightest planet ('Morning/Evening Star') with thick CO₂ clouds.", "সবচেয়ে উজ্জ্বল গ্রহ ('শুকতারা/সন্ধ্যাতারা'); ঘন মেঘে ঢাকা।"),
            PlanetSpec("earth", "Earth", "পৃথিবী", "⊕", 0xFF38BDF8, 1.000, 100.46, 0.985609, 365.25, 0.78f, false, 1, true, "Our home world at 1.00 AU with liquid oceans & Moon.", "আমাদের বাসযোগ্য গ্রহ (১.০০ AU দূরত্ব ও একটি চাঁদ)।"),
            PlanetSpec("mars", "Mars", "মঙ্গল", "♂", 0xFFF87171, 1.524, 355.45, 0.524033, 687.0, 0.56f, false, 2, true, "Red Planet with polar ice caps, Olympus Mons & Phobos/Deimos.", "লাল গ্রহ; মেরু বরফ, অলিম্পাস মন্স ও ২টি উপগ্রহ রয়েছে।"),
            PlanetSpec("jupiter", "Jupiter", "বৃহস্পতি", "♃", 0xFFFDE68A, 5.203, 34.40, 0.083091, 4332.6, 1.45f, false, 95, false, "Largest gas giant with Great Red Spot & 4 Galilean moons.", "সৌরজগতের বৃহত্তম গ্রহ; মহা-লাল বিন্দু ও ৯৫টি উপগ্রহ রয়েছে।"),
            PlanetSpec("saturn", "Saturn", "শনি", "♄", 0xFFFDBA74, 9.537, 49.94, 0.033459, 10759.2, 1.25f, true, 146, false, "Iconic icy ring system visible even through small telescopes.", "সুদৃশ্য বরফের বলয়যুক্ত গ্রহ; ছোট টেলিস্কোপেই বলয় দেখা যায়।"),
            PlanetSpec("uranus", "Uranus", "ইউরেনাস", "♅", 0xFF67E8F9, 19.191, 313.23, 0.011732, 30688.5, 0.96f, true, 28, false, "Ice giant tilted 98° on its side with faint vertical rings.", "৯৮° হেলে থাকা নীল-সবুজ বরফ দৈত্য ও ২৮টি উপগ্রহ।"),
            PlanetSpec("neptune", "Neptune", "নেপচুন", "♆", 0xFF60A5FA, 30.069, 304.88, 0.005981, 60182.0, 0.94f, false, 16, false, "Outermost supersonic-wind blue ice giant at 30 AU.", "সৌরজগতের দূরতম নীল গ্রহ (৩০ AU); প্রবল ঝড়ো বাতাস বয়ে চলে।")
        )
        val earthAngle = Math.toRadians(((100.46 + 0.985609 * d) % 360.0 + 360.0) % 360.0)
        val earthX = cos(earthAngle)
        val earthY = sin(earthAngle)
        return specs.map { p ->
            val deg = ((p.l0 + p.rateDegPerDay * d) % 360.0 + 360.0) % 360.0
            val rad = Math.toRadians(deg)
            val px = p.a * cos(rad)
            val py = p.a * sin(rad)
            val distFromEarth = if (p.id == "earth") 0.0 else hypot(px - earthX, py - earthY)
            SolarSystemPlanet(
                id = p.id,
                name = p.name,
                nameBn = p.nameBn,
                symbol = p.symbol,
                colorArgb = p.colorArgb,
                semiMajorAxisAu = p.a,
                orbitalAngleDeg = deg,
                distanceFromEarthAu = distFromEarth,
                orbitalPeriodDays = p.periodDays,
                relativeSize = p.relSize,
                hasRings = p.hasRings,
                moonsCount = p.moons,
                isInnerPlanet = p.inner,
                summaryEn = p.summaryEn,
                summaryBn = p.summaryBn
            )
        }
    }

    private fun buildMeteorShowers(
        cal: Calendar,
        latitude: Double,
        longitude: Double,
        epochMs: Long
    ): List<MeteorShowerInfo> {
        val doy = cal.get(Calendar.DAY_OF_YEAR)
        data class ShowerDef(
            val id: String, val name: String, val nameBn: String,
            val peak: String, val window: String, val zhr: Int,
            val constellation: String, val raH: Double, val decD: Double,
            val startDoy: Int, val endDoy: Int
        )
        val defs = listOf(
            ShowerDef("quadrantids", "Quadrantids", "কোয়াড্রান্টিডস", "Jan 3–4", "Dec 28 – Jan 12", 110, "Boötes", 15.3, 49.0, 1, 12),
            ShowerDef("lyrids", "Lyrids", "লাইরিডস", "Apr 22", "Apr 14 – Apr 30", 18, "Lyra", 18.1, 34.0, 104, 120),
            ShowerDef("eta_aquariids", "Eta Aquariids", "ইটা অ্যাকোয়ারিডস", "May 6", "Apr 19 – May 28", 50, "Aquarius", 22.5, -1.0, 109, 148),
            ShowerDef("perseids", "Perseids", "পার্সিডস", "Aug 12–13", "Jul 17 – Aug 24", 100, "Perseus", 3.2, 58.0, 198, 236),
            ShowerDef("orionids", "Orionids", "ওরিওনিডস", "Oct 21", "Oct 2 – Nov 7", 20, "Orion", 6.3, 16.0, 275, 311),
            ShowerDef("leonids", "Leonids", "লিওনিডস", "Nov 17–18", "Nov 6 – Nov 30", 15, "Leo", 10.1, 22.0, 310, 334),
            ShowerDef("geminids", "Geminids", "জেমিনিডস", "Dec 13–14", "Dec 4 – Dec 17", 120, "Gemini", 7.5, 33.0, 338, 352)
        )
        return defs.map { s ->
            val (alt, az) = raDecToAltAz(s.raH, s.decD, latitude, longitude, epochMs)
            val (nx, ny) = projectHorizonDome(alt, az)
            MeteorShowerInfo(
                id = s.id,
                name = s.name,
                nameBn = s.nameBn,
                peakDateStr = s.peak,
                activeWindow = s.window,
                zhrPerHour = s.zhr,
                radiantConstellation = s.constellation,
                altitudeDeg = alt,
                azimuthDeg = az,
                normX = nx,
                normY = ny,
                isRadiantUp = alt > 0.0,
                isActiveNow = doy in s.startDoy..s.endDoy
            )
        }
    }

    private fun buildSkyMap(
        latitude: Double,
        longitude: Double,
        epochMs: Long,
        cal: Calendar,
        sunPos: Pair<Double, Double>,
        moonAlt: Double,
        moonAz: Double
    ): SkyMapData {
        val jd = epochMs / 86400000.0 + 2440587.5
        val d = jd - 2451545.0
        val gmstHours = ((18.697374558 + 24.06570982441908 * d) % 24.0 + 24.0) % 24.0
        val lstHours = ((gmstHours + longitude / 15.0) % 24.0 + 24.0) % 24.0
        val lstH = floor(lstHours).toInt()
        val lstM = ((lstHours - lstH) * 60.0).toInt().coerceIn(0, 59)
        val lstStr = String.format(Locale.US, "%02dh %02dm", lstH, lstM)

        val stars = starCatalog.map { s ->
            val (alt, az) = raDecToAltAz(s.raHours, s.decDeg, latitude, longitude, epochMs)
            val (nx, ny) = projectHorizonDome(alt, az)
            SkyStarPoint(
                id = s.id,
                name = s.name,
                constellation = s.constellation,
                rightAscensionHours = s.raHours,
                declinationDeg = s.decDeg,
                magnitude = s.magnitude,
                spectralColorArgb = s.colorArgb,
                altitudeDeg = alt,
                azimuthDeg = az,
                normX = nx,
                normY = ny,
                isVisible = alt > 0.0
            )
        }
        val planets = calculateVisiblePlanets(latitude, longitude, epochMs)
        val (sunNx, sunNy) = projectHorizonDome(sunPos.first, sunPos.second)
        val (moonNx, moonNy) = projectHorizonDome(moonAlt, moonAz)
        val showers = buildMeteorShowers(cal, latitude, longitude, epochMs)
        val solarSystem = calculateSolarSystemPlanets(epochMs)

        return SkyMapData(
            epochMs = epochMs,
            localSiderealTimeStr = lstStr,
            stars = stars,
            constellationLines = constellationSegments,
            planets = planets,
            moonNormX = moonNx,
            moonNormY = moonNy,
            sunNormX = sunNx,
            sunNormY = sunNy,
            meteorShowers = showers,
            solarSystemPlanets = solarSystem
        )
    }

    private fun buildVisibleConstellations(month: Int, isNorthern: Boolean): List<StarConstellationInfo> {
        val list = mutableListOf<StarConstellationInfo>()
        // Seasonal highlights matched to current month
        when (month) {
            11, 12, 1, 2 -> {
                list += StarConstellationInfo("Orion & Betelgeuse / Rigel", "20:00 – 03:30", if (isNorthern) "East to South" else "Northeast to North", "Mag 0.1–0.4", "Global", "Prominent winter constellation featuring Orion's Belt & the Orion Nebula (M42).")
                list += StarConstellationInfo("Sirius (Canis Major)", "21:30 – 04:30", if (isNorthern) "Southeast" else "Overhead / East", "Mag -1.46 (Brightest Star)", "Global", "Brightest star in Earth's night sky; sparkling blue-white diamond.")
                list += StarConstellationInfo("Taurus & Pleiades Cluster", "19:30 – 02:30", if (isNorthern) "South-High" else "North", "Mag 0.85 (Aldebaran)", "Global", "Open star cluster M45 easily visible to the naked eye.")
            }
            3, 4, 5 -> {
                list += StarConstellationInfo("Leo & Regulus", "20:00 – 03:00", if (isNorthern) "South" else "North", "Mag 1.35", "Global", "Distinctive sickle-shaped lion asterism high in spring skies.")
                list += StarConstellationInfo("Bootes & Arcturus", "21:30 – 04:30", if (isNorthern) "East to Overhead" else "Northeast", "Mag -0.05", "Global", "Giant orange-gold star easy to locate along the Big Dipper handle arc.")
                list += StarConstellationInfo("Virgo & Spica", "22:00 – 04:00", "Southeast", "Mag 0.97", "Global", "Rich galaxy cluster region near bright blue star Spica.")
            }
            6, 7, 8 -> {
                list += StarConstellationInfo("Summer Triangle (Vega, Deneb, Altair)", "21:00 – 04:30", "Overhead / East", "Mag 0.03 (Vega)", "Global", "Vast asterism spanning Lyra, Cygnus, and Aquila across the Milky Way core.")
                list += StarConstellationInfo("Scorpius & Antares", "20:30 – 02:00", if (isNorthern) "South Horizon" else "Overhead", "Mag 0.96 (Red Supergiant)", "Global", "Distinctive hooked tail bracketing the Milky Way center.")
            }
            else -> {
                list += StarConstellationInfo("Pegasus Great Square & Andromeda", "20:00 – 03:00", "Overhead / East", "M31 Naked-Eye Galaxy", "Global", "Gateway to locating the Andromeda Galaxy under dark skies.")
                list += StarConstellationInfo("Cygnus (Northern Cross)", "19:30 – 01:30", if (isNorthern) "West / Overhead" else "Northwest", "Mag 1.25 (Deneb)", "Global", "Soaring swan constellation traced through dense Milky Way dust lanes.")
            }
        }
        // Hemisphere circumpolar stars
        if (isNorthern) {
            list += StarConstellationInfo("Ursa Major & Polaris", "All Night (Circumpolar)", "North", "Mag 1.98 (North Star)", "Northern Hemisphere", "Big Dipper pointers reliably align directly toward Polaris.")
            list += StarConstellationInfo("Cassiopeia (W-Asterism)", "All Night (Circumpolar)", "North-Northeast", "Double Cluster Nearby", "Northern Hemisphere", "Bright W-shaped constellation opposite Ursa Major.")
        } else {
            list += StarConstellationInfo("Crux (Southern Cross)", "All Night (Circumpolar)", "South", "Mag 0.77 (Acrux)", "Southern Hemisphere", "Compact jewel-box cross pointing toward the South Celestial Pole.")
            list += StarConstellationInfo("Alpha Centauri (Rigil Kentaurus)", "All Night", "South", "Mag -0.27 (Closest System)", "Southern Hemisphere", "Third brightest star in Earth's sky at 4.37 light-years.")
        }
        return list
    }

    private fun buildUpcomingEvents(epochMs: Long, tz: TimeZone, moon: MoonData): List<AstronomyEventInfo> {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMs }
        val year = cal.get(Calendar.YEAR)
        val dateFmt = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).apply { timeZone = tz }

        fun nextAnnualDate(monthZeroBased: Int, day: Int, hour: Int = 21): Long {
            val c = Calendar.getInstance(tz).apply {
                set(year, monthZeroBased, day, hour, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (c.timeInMillis < epochMs - 12 * 3600 * 1000L) {
                c.add(Calendar.YEAR, 1)
            }
            return c.timeInMillis
        }

        val events = mutableListOf<AstronomyEventInfo>()

        // Next Lunar Full / New Moon as remindable events
        moon.upcomingPhases.firstOrNull { it.phaseName == "Full Moon" }?.let { full ->
            events += AstronomyEventInfo(
                id = "astro_full_moon_${full.epochMs / 86400000L}",
                title = "Next Full Moon Peak",
                dateStr = full.dateFormatted,
                epochMs = full.epochMs,
                category = "Lunar Phase",
                description = "100% lunar illumination in ${full.daysAway} days. Ideal for moonlit landscapes."
            )
        }
        moon.upcomingPhases.firstOrNull { it.phaseName == "New Moon" }?.let { newM ->
            events += AstronomyEventInfo(
                id = "astro_new_moon_${newM.epochMs / 86400000L}",
                title = "Dark-Sky New Moon Window",
                dateStr = newM.dateFormatted,
                epochMs = newM.epochMs,
                category = "Lunar Phase",
                description = "0% lunar glare in ${newM.daysAway} days — best night of the month for deep-sky & Milky Way viewing."
            )
        }

        val annualCalendar = listOf(
            Triple("astro_quadrantids", "Quadrantids Meteor Shower Peak", Calendar.JANUARY to 3) to ("Meteor Shower" to "Sharp peak up to 80–120 meteors/hr radiating from Bootes."),
            Triple("astro_vernal_equinox", "March Equinox", Calendar.MARCH to 20) to ("Seasonal" to "Equal 12h day and night worldwide; Sun crosses celestial equator."),
            Triple("astro_lyrids", "Lyrids Meteor Shower Peak", Calendar.APRIL to 22) to ("Meteor Shower" to "Bright fast meteors with occasional luminous dust trains."),
            Triple("astro_eta_aquariids", "Eta Aquariids Meteor Peak", Calendar.MAY to 6) to ("Meteor Shower" to "Debris from Halley's Comet producing swift meteors before dawn."),
            Triple("astro_june_solstice", "June Solstice", Calendar.JUNE to 21) to ("Seasonal" to "Northern Hemisphere longest day / Southern shortest day."),
            Triple("astro_perseids", "Perseids Meteor Shower Peak", Calendar.AUGUST to 12) to ("Meteor Shower" to "100+ bright summer meteors/hr under clear dark late-night skies."),
            Triple("astro_sept_equinox", "September Equinox", Calendar.SEPTEMBER to 22) to ("Seasonal" to "Sun crosses equator southward; balanced global daylight."),
            Triple("astro_orionids", "Orionids Meteor Shower Peak", Calendar.OCTOBER to 21) to ("Meteor Shower" to "20+ swift meteors/hr crossing near Orion and Taurus."),
            Triple("astro_leonids", "Leonids Meteor Shower Peak", Calendar.NOVEMBER to 17) to ("Meteor Shower" to "Ultra-fast meteors streaking from Leo before dawn."),
            Triple("astro_geminids", "Geminids Meteor Shower Peak", Calendar.DECEMBER to 13) to ("Meteor Shower" to "King of meteor showers — up to 120 multicolored meteors/hr."),
            Triple("astro_dec_solstice", "December Solstice", Calendar.DECEMBER to 21) to ("Seasonal" to "Winter Solstice in North / Summer Solstice in South.")
        )

        annualCalendar.forEach { (idTitleDate, catDesc) ->
            val (baseId, title, md) = idTitleDate
            val evEpoch = nextAnnualDate(md.first, md.second)
            events += AstronomyEventInfo(
                id = "${baseId}_${evEpoch / 86400000L}",
                title = title,
                dateStr = dateFmt.format(Date(evEpoch)),
                epochMs = evEpoch,
                category = catDesc.first,
                description = catDesc.second
            )
        }

        return events.sortedBy { it.epochMs }.take(8)
    }

    /**
     * Returns (altitudeDeg, azimuthDeg) for the Sun at the given epochMs.
     */
    fun calculateSolarPosition(latitude: Double, longitude: Double, epochMs: Long): Pair<Double, Double> {
        val jd = epochMs / 86400000.0 + 2440587.5
        val d = jd - 2451545.0
        val g = Math.toRadians((357.529 + 0.98560028 * d) % 360.0)
        val q = (280.459 + 0.98564736 * d) % 360.0
        val l = Math.toRadians((q + 1.915 * sin(g) + 0.020 * sin(2 * g)) % 360.0)
        val e = Math.toRadians(23.439 - 0.00000036 * d)

        val ra = atan2(cos(e) * sin(l), cos(l))
        val dec = asin(sin(e) * sin(l))

        val gmstHours = (18.697374558 + 24.06570982441908 * d) % 24.0
        val lstRad = Math.toRadians(((gmstHours * 15.0 + longitude) % 360.0 + 360.0) % 360.0)
        val ha = lstRad - ra
        val latRad = Math.toRadians(latitude)

        val alt = asin(sin(latRad) * sin(dec) + cos(latRad) * cos(dec) * cos(ha))
        val az = atan2(-sin(ha), tan(dec) * cos(latRad) - sin(latRad) * cos(ha))
        val azDeg = (Math.toDegrees(az) + 360.0) % 360.0
        return Math.toDegrees(alt) to azDeg
    }

    private fun calculateSunEventMinutes(
        latitude: Double,
        longitude: Double,
        cal: Calendar,
        tz: TimeZone,
        zenithDeg: Double,
        isSunrise: Boolean
    ): Int? {
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val lngHour = longitude / 15.0
        val t = if (isSunrise) dayOfYear + ((6.0 - lngHour) / 24.0) else dayOfYear + ((18.0 - lngHour) / 24.0)
        val m = (0.9856 * t) - 3.289
        var l = m + (1.916 * sin(Math.toRadians(m))) + (0.020 * sin(Math.toRadians(2 * m))) + 282.634
        l = ((l % 360.0) + 360.0) % 360.0

        var ra = Math.toDegrees(atan(0.91764 * tan(Math.toRadians(l))))
        ra = ((ra % 360.0) + 360.0) % 360.0
        val lQuad = floor(l / 90.0) * 90.0
        val raQuad = floor(ra / 90.0) * 90.0
        ra = (ra + (lQuad - raQuad)) / 15.0

        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(asin(sinDec))
        val cosH = (cos(Math.toRadians(zenithDeg)) - (sinDec * sin(Math.toRadians(latitude)))) /
            (cosDec * cos(Math.toRadians(latitude)))
        if (cosH > 1.0 || cosH < -1.0) return null

        val h = if (isSunrise) {
            (360.0 - Math.toDegrees(acos(cosH))) / 15.0
        } else {
            Math.toDegrees(acos(cosH)) / 15.0
        }

        val localMeanTime = h + ra - (0.06571 * t) - 6.622
        var utcHours = (localMeanTime - lngHour) % 24.0
        if (utcHours < 0) utcHours += 24.0

        val offsetHours = tz.getOffset(cal.timeInMillis) / 3600000.0
        var localHours = (utcHours + offsetHours) % 24.0
        if (localHours < 0) localHours += 24.0
        return (localHours * 60.0).roundToInt().coerceIn(0, 1439)
    }

    private fun calculateMoon(
        latitude: Double,
        longitude: Double,
        tz: TimeZone,
        epochMs: Long
    ): MoonData {
        val daysSinceEpoch = (epochMs - NEW_MOON_EPOCH_MS) / 86400000.0
        val cycles = daysSinceEpoch / SYNODIC_MONTH
        val phaseFraction = cycles - floor(cycles)
        val moonAgeDays = phaseFraction * SYNODIC_MONTH
        val illumination = (1.0 - cos(2.0 * PI * phaseFraction)) / 2.0 * 100.0

        val phaseType = when {
            phaseFraction < 0.03 || phaseFraction >= 0.97 -> MoonPhaseType.NEW_MOON
            phaseFraction < 0.22 -> MoonPhaseType.WAXING_CRESCENT
            phaseFraction < 0.28 -> MoonPhaseType.FIRST_QUARTER
            phaseFraction < 0.47 -> MoonPhaseType.WAXING_GIBBOUS
            phaseFraction < 0.53 -> MoonPhaseType.FULL_MOON
            phaseFraction < 0.72 -> MoonPhaseType.WANING_GIBBOUS
            phaseFraction < 0.78 -> MoonPhaseType.LAST_QUARTER
            else -> MoonPhaseType.WANING_CRESCENT
        }

        val jd = epochMs / 86400000.0 + 2440587.5
        val d = jd - 2451545.0
        val l0 = Math.toRadians((218.316 + 13.176396 * d) % 360.0)
        val mMoon = Math.toRadians((134.963 + 13.064993 * d) % 360.0)
        val fMoon = Math.toRadians((93.272 + 13.229350 * d) % 360.0)

        val lonEcl = l0 + Math.toRadians(6.289 * sin(mMoon))
        val latEcl = Math.toRadians(5.128 * sin(fMoon))
        val distanceKm = (385001.0 - 20905.0 * cos(mMoon)).roundToInt()

        val eps = Math.toRadians(23.4393)
        val ra = atan2(sin(lonEcl) * cos(eps) - tan(latEcl) * sin(eps), cos(lonEcl))
        val dec = asin(sin(latEcl) * cos(eps) + cos(latEcl) * sin(eps) * sin(lonEcl))

        val gmstHours = (18.697374558 + 24.06570982441908 * d) % 24.0
        val lstRad = Math.toRadians(((gmstHours * 15.0 + longitude) % 360.0 + 360.0) % 360.0)
        val ha = lstRad - ra
        val latRad = Math.toRadians(latitude)

        val altDeg = Math.toDegrees(asin(sin(latRad) * sin(dec) + cos(latRad) * cos(dec) * cos(ha)))
        val azDeg = (Math.toDegrees(atan2(-sin(ha), tan(dec) * cos(latRad) - sin(latRad) * cos(ha))) + 360.0) % 360.0

        val dayStartCal = Calendar.getInstance(tz).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        var riseMin: Int? = null
        var setMin: Int? = null
        var prevAlt = moonAltAt(latitude, longitude, dayStartCal.timeInMillis)
        for (m in 10..1440 step 10) {
            val curAlt = moonAltAt(latitude, longitude, dayStartCal.timeInMillis + m * 60000L)
            if (prevAlt <= 0.0 && curAlt > 0.0 && riseMin == null) riseMin = m - 5
            if (prevAlt >= 0.0 && curAlt < 0.0 && setMin == null) setMin = m - 5
            prevAlt = curAlt
        }

        fun daysUntilTargetFraction(target: Double): Double {
            return if (phaseFraction <= target) (target - phaseFraction) * SYNODIC_MONTH
            else (target + 1.0 - phaseFraction) * SYNODIC_MONTH
        }

        val daysToNew = daysUntilTargetFraction(1.0)
        val daysToFirstQ = daysUntilTargetFraction(0.25)
        val daysToFull = daysUntilTargetFraction(0.50)
        val daysToLastQ = daysUntilTargetFraction(0.75)

        val shortFmt = SimpleDateFormat("MMM dd", Locale.US).apply { timeZone = tz }
        val detailFmt = SimpleDateFormat("MMM dd, yyyy", Locale.US).apply { timeZone = tz }

        val newEpoch = epochMs + (daysToNew * 86400000.0).toLong()
        val firstQEpoch = epochMs + (daysToFirstQ * 86400000.0).toLong()
        val fullEpoch = epochMs + (daysToFull * 86400000.0).toLong()
        val lastQEpoch = epochMs + (daysToLastQ * 86400000.0).toLong()

        val upcoming = listOf(
            MoonPhaseDateEntry("New Moon", detailFmt.format(Date(newEpoch)), daysToNew.roundToInt(), newEpoch),
            MoonPhaseDateEntry("First Quarter", detailFmt.format(Date(firstQEpoch)), daysToFirstQ.roundToInt(), firstQEpoch),
            MoonPhaseDateEntry("Full Moon", detailFmt.format(Date(fullEpoch)), daysToFull.roundToInt(), fullEpoch),
            MoonPhaseDateEntry("Last Quarter", detailFmt.format(Date(lastQEpoch)), daysToLastQ.roundToInt(), lastQEpoch)
        ).sortedBy { it.epochMs }

        return MoonData(
            phaseType = phaseType,
            phaseFraction = phaseFraction,
            illuminationPercent = illumination,
            moonAgeDays = moonAgeDays,
            moonriseTime = formatMinutes(riseMin),
            moonsetTime = formatMinutes(setMin),
            moonAltitudeDeg = altDeg,
            moonAzimuthDeg = azDeg,
            moonDistanceKm = distanceKm,
            nextFullMoonDate = shortFmt.format(Date(fullEpoch)),
            nextNewMoonDate = shortFmt.format(Date(newEpoch)),
            nextFirstQuarterDate = shortFmt.format(Date(firstQEpoch)),
            nextLastQuarterDate = shortFmt.format(Date(lastQEpoch)),
            upcomingPhases = upcoming
        )
    }

    private fun moonAltAt(latitude: Double, longitude: Double, epochMs: Long): Double {
        val jd = epochMs / 86400000.0 + 2440587.5
        val d = jd - 2451545.0
        val l0 = Math.toRadians((218.316 + 13.176396 * d) % 360.0)
        val mMoon = Math.toRadians((134.963 + 13.064993 * d) % 360.0)
        val fMoon = Math.toRadians((93.272 + 13.229350 * d) % 360.0)
        val lonEcl = l0 + Math.toRadians(6.289 * sin(mMoon))
        val latEcl = Math.toRadians(5.128 * sin(fMoon))
        val eps = Math.toRadians(23.4393)
        val ra = atan2(sin(lonEcl) * cos(eps) - tan(latEcl) * sin(eps), cos(lonEcl))
        val dec = asin(sin(latEcl) * cos(eps) + cos(latEcl) * sin(eps) * sin(lonEcl))
        val gmstHours = (18.697374558 + 24.06570982441908 * d) % 24.0
        val lstRad = Math.toRadians(((gmstHours * 15.0 + longitude) % 360.0 + 360.0) % 360.0)
        val ha = lstRad - ra
        val latRad = Math.toRadians(latitude)
        return Math.toDegrees(asin(sin(latRad) * sin(dec) + cos(latRad) * cos(dec) * cos(ha)))
    }

    private fun formatMinutes(minutes: Int?): String {
        if (minutes == null) return "N/A"
        val h = (minutes / 60) % 24
        val m = minutes % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }
}
