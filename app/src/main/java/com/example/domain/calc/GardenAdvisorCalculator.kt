package com.example.domain.calc

import com.example.data.local.PlantCatalogDataset
import com.example.domain.model.*
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

object GardenAdvisorCalculator {

    fun resolveClimateBand(latitude: Double, countryCode: String?): ClimateBand {
        val cc = countryCode?.uppercase(Locale.US).orEmpty()
        return when {
            abs(latitude) <= 26.5 || cc in setOf("BD", "IN", "TH", "VN", "MY", "ID", "PH", "LK", "SG") ->
                ClimateBand.TROPICAL_MONSOON
            latitude in 26.5..35.0 -> ClimateBand.SUBTROPICAL
            latitude < -26.5 -> ClimateBand.TEMPERATE_SOUTH
            else -> ClimateBand.TEMPERATE_NORTH
        }
    }

    fun evaluate(
        location: SavedLocation,
        weather: WeatherBundle?,
        epochMs: Long = System.currentTimeMillis()
    ): GardenWeatherAdvice {
        val tz = runCatching { TimeZone.getTimeZone(location.timezoneId) }.getOrDefault(TimeZone.getDefault())
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMs }
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val climate = resolveClimateBand(location.latitude, location.countryCode)

        val cur = weather?.current
        val daily = weather?.daily.orEmpty()
        val hourly = weather?.hourly.orEmpty()

        val rain48h = hourly.take(48).mapNotNull { it.precipitationMm }.sum()
            .takeIf { hourly.isNotEmpty() }
            ?: daily.take(2).mapNotNull { it.rainAmountMm }.sum()
        val maxRainProb48 = hourly.take(24).mapNotNull { it.precipitationProbabilityPercent }.maxOrNull()
            ?: cur?.rainProbabilityPercent ?: 0

        val curTemp = cur?.temperatureC ?: 26.0
        val forecastMax = daily.take(5).maxOfOrNull { it.tempMaxC } ?: curTemp
        val forecastMin = daily.take(5).minOfOrNull { it.tempMinC } ?: curTemp
        val avgUv = daily.firstOrNull()?.uvIndexMax ?: cur?.uvIndex ?: 5.0
        val humidity = cur?.humidityPercent ?: 65
        val soilTemp = cur?.soilTempC ?: curTemp
        val soilMoisture = cur?.soilMoistureM3

        val skipWatering = rain48h >= 6.0 || maxRainProb48 >= 75 || (soilMoisture ?: 0.0) >= 0.38
        val rainStr = String.format(Locale.US, "%.1f", rain48h)

        val (waterEn, waterBn) = when {
            skipWatering -> {
                "Skip routine outdoor watering today — ${rainStr} mm rain ($maxRainProb48% peak probability) is forecast over the next 48 hours. Check pot drainage holes." to
                    "আজ বাগানে নিয়মিত পানি দেওয়া বাদ দিন — আগামী ৪৮ ঘণ্টায় ${BanglaCalendarCalculator.toBanglaDigits(rainStr)} মিমি বৃষ্টির সম্ভাবনা ($maxRainProb48%) রয়েছে। টবের পানি নিষ্কাশন পথ খোলা রাখুন।"
            }
            curTemp >= 34.0 || (cur?.evapotranspirationMm ?: 0.0) >= 4.5 -> {
                "Water deeply in early morning (06:00–08:30) or after sunset; high evaporation today (ET0 ${String.format(Locale.US, "%.1f", cur?.evapotranspirationMm ?: 5.0)} mm). Mulch pots to lock moisture." to
                    "ভোর (৬:০০–৮:৩০) বা সূর্যাস্তের পর গভীরভাবে পানি দিন; আজ বাষ্পীভবন বেশি। মাটিতে খড় বা শুকনো পাতা দিয়ে মালচিং করুন।"
            }
            curTemp <= 10.0 -> {
                "Water sparingly around midday only if topsoil is dry; cold roots rot easily if kept soggy overnight." to
                    "শীতল আবহাওয়ায় মাটি শুকালে তবেই দুপুরে অল্প পানি দিন; রাতে শিকড় অতিরিক্ত ভেজা রাখবেন না।"
            }
            else -> {
                "Moderate watering recommended (next 48h rain only $rainStr mm). Water directly at root zone before 09:00." to
                    "মাঝারি সেচ প্রয়োজন (আগামী ৪৮ ঘণ্টায় বৃষ্টি মাত্র ${BanglaCalendarCalculator.toBanglaDigits(rainStr)} মিমি)। সকাল ৯টার আগে গাছের গোড়ায় পানি দিন।"
            }
        }

        val (sunEn, sunBn) = when {
            avgUv >= 8.0 && forecastMax >= 35.0 ->
                "High UV (${String.format(Locale.US, "%.1f", avgUv)}) & strong sun — move shade-sensitive herbs & fresh transplants under 30–50% shade cloth from 11:30–15:30." to
                    "উচ্চ ইউভি (${BanglaCalendarCalculator.toBanglaDigits(String.format(Locale.US, "%.1f", avgUv))}) ও তীব্র রোদ — বেলা ১১:৩০–৩:৩০ পর্যন্ত নাজুক চারা ও হার্বস ছায়ায় রাখুন।"
            (cur?.cloudCoverPercent ?: 40) >= 75 ->
                "Overcast sky today — keep sun-loving vegetables & fruit pots in the brightest open spot for maximum light." to
                    "আজ আকাশ মেঘলা — সবজি ও ফলের টব সর্বোচ্চ খোলা আলোর স্থানে রাখুন।"
            else ->
                "Balanced sunlight today (UV ${String.format(Locale.US, "%.1f", avgUv)}). Ideal for outdoor photosynthesis & morning garden care." to
                    "আজ পরিমিত সূর্যালোক রয়েছে। বাগানের গাছের বৃদ্ধি ও সকালের পরিচর্যার জন্য চমৎকার পরিবেশ।"
        }

        val heatColdEn: String? = when {
            forecastMax >= 37.5 -> "Heat Stress Warning: Peaks near ${forecastMax.roundToInt()}°C. Shade seedlings, mist foliage after dusk, and avoid fertilizing during heatwaves."
            forecastMin <= 4.0 -> "Frost / Cold Stress Warning: Lows drop to ${forecastMin.roundToInt()}°C. Cover tender tropical plants overnight and move potted herbs indoors."
            else -> null
        }
        val heatColdBn: String? = when {
            forecastMax >= 37.5 -> "তাপপ্রবাহ সতর্কতা: তাপমাত্রা ${BanglaCalendarCalculator.toBanglaDigits(forecastMax.roundToInt())}°C পর্যন্ত উঠতে পারে। চারা ছায়ায় রাখুন ও কড়া রোদে সার দেবেন না।"
            forecastMin <= 4.0 -> "শৈত্য / তুষারপাত সতর্কতা: সর্বনিম্ন তাপমাত্রা ${BanglaCalendarCalculator.toBanglaDigits(forecastMin.roundToInt())}°C। সংবেদনশীল চারা ও টবের গাছ রাতে ঢেকে রাখুন।"
            else -> null
        }

        val (germEn, germBn) = when {
            soilTemp in 18.0..30.0 ->
                "Ideal germination soil warmth (${soilTemp.roundToInt()}°C, RH $humidity%). Keep seed trays evenly damp — fast sprouting expected." to
                    "বীজ অঙ্কুরোদ্গমের জন্য মাটির তাপমাত্রা (${BanglaCalendarCalculator.toBanglaDigits(soilTemp.roundToInt())}°C) অত্যন্ত অনুকূল। বীজতলা হালকা আর্দ্র রাখুন।"
            soilTemp < 16.0 ->
                "Cool soil (${soilTemp.roundToInt()}°C) slows warm-season seeds (okra, chili). Start seeds in sunny indoor trays or prioritize cool-season greens." to
                    "মাটি ঠান্ডা (${BanglaCalendarCalculator.toBanglaDigits(soilTemp.roundToInt())}°C) — গ্রীষ্মকালীন বীজ রোদযুক্ত ট্রেতে বপন করুন অথবা শীতকালীন শাক বেছে নিন।"
            else ->
                "Warm soil (${soilTemp.roundToInt()}°C) — keep seedbeds covered with damp burlap/shade until sprouting to prevent crusting." to
                    "মাটি বেশ উষ্ণ (${BanglaCalendarCalculator.toBanglaDigits(soilTemp.roundToInt())}°C) — অঙ্কুর না বের হওয়া পর্যন্ত বীজতলায় হালকা ছায়া ও আর্দ্রতা বজায় রাখুন।"
        }

        val (transEn, transBn) = when {
            rain48h >= 25.0 ->
                "Hold outdoor transplanting during heavy downpours (${rainStr} mm forecast); wait until soil drains so tender roots aren't washed out." to
                    "ভারী বৃষ্টির পূর্বাভাসে চারা রোপণ স্থগিত রাখুন; বৃষ্টির পর মাটি কিছুটা ঝরঝরে হলে চারা বসান।"
            curTemp >= 34.0 ->
                "Transplant strictly after 16:30–17:30, water immediately, and provide 48 hours of leaf shade so seedlings don't wilt." to
                    "তাপমাত্রা বেশি থাকায় বিকেল ৪:৩০–৫:৩০ এর পরে চারা রোপণ করে সাথে সাথে সেচ ও ২ দিন ছায়ার ব্যবস্থা করুন।"
            else ->
                "Good transplanting window — set hardened seedlings out in late afternoon and water gently at the root collar." to
                    "চারা রোপণের অনুকূল সময় — বিকেলে শক্তপোক্ত চারা বসিয়ে গোড়ায় হালকা সেচ দিন।"
        }

        val recs = PlantCatalogDataset.allPlants.map { plant ->
            val seasonMonths = when (climate) {
                ClimateBand.TROPICAL_MONSOON, ClimateBand.SUBTROPICAL -> plant.tropicalMonths
                ClimateBand.TEMPERATE_NORTH -> plant.temperateNorthMonths
                ClimateBand.TEMPERATE_SOUTH -> plant.temperateSouthMonths
            }
            val inSeason = month in seasonMonths
            var score = if (inSeason) 68 else 26
            val midIdeal = (plant.idealMinTempC + plant.idealMaxTempC) / 2.0
            if (curTemp in plant.idealMinTempC..plant.idealMaxTempC) {
                score += 24
            } else {
                val dist = minOf(abs(curTemp - plant.idealMinTempC), abs(curTemp - plant.idealMaxTempC))
                score += (20 - (dist * 2.5)).roundToInt().coerceAtLeast(-15)
            }
            if (forecastMin <= 4.0 && !plant.frostTolerant) score -= 18
            if (forecastMax >= 36.5 && !plant.heatTolerant) score -= 16
            if (rain48h >= 30.0 && plant.category == PlantCategory.CONTAINER) score += 6
            score = score.coerceIn(5, 99)

            val reasonEn = buildString {
                append(if (inSeason) "In planting window this month" else "Off-peak season locally")
                append(" · Ideal ${plant.idealMinTempC.toInt()}–${plant.idealMaxTempC.toInt()}°C")
                if (curTemp in plant.idealMinTempC..plant.idealMaxTempC) append(" (matches today's ${curTemp.roundToInt()}°C)")
                if (plant.containerFriendly) append(" · Pot-ready")
            }
            val reasonBn = buildString {
                append(if (inSeason) "এই মাসে রোপণের সেরা সময়" else "এখন মূল মৌসুম নয়")
                append(" · আদর্শ তাপমাত্রা ${BanglaCalendarCalculator.toBanglaDigits(plant.idealMinTempC.toInt())}–${BanglaCalendarCalculator.toBanglaDigits(plant.idealMaxTempC.toInt())}°C")
                if (plant.containerFriendly) append(" · টবের উপযোগী")
            }
            PlantRecommendation(
                profile = plant,
                suitabilityScore = score,
                isPeakSeason = inSeason && score >= 70,
                matchReasonEn = reasonEn,
                matchReasonBn = reasonBn
            )
        }.sortedWith(compareByDescending<PlantRecommendation> { it.isPeakSeason }.thenByDescending { it.suitabilityScore })

        return GardenWeatherAdvice(
            locationName = location.name,
            monthNumber = month,
            climateBand = climate,
            skipWateringForRain = skipWatering,
            rainNext48hMm = rain48h,
            wateringSummaryEn = waterEn,
            wateringSummaryBn = waterBn,
            sunlightSummaryEn = sunEn,
            sunlightSummaryBn = sunBn,
            heatColdWarningEn = heatColdEn,
            heatColdWarningBn = heatColdBn,
            germinationNoteEn = germEn,
            germinationNoteBn = germBn,
            transplantingNoteEn = transEn,
            transplantingNoteBn = transBn,
            recommendedPlants = recs
        )
    }
}
