package com.example.data.local

import com.example.domain.calc.BanglaCalendarCalculator
import com.example.domain.calc.HijriCalendarCalculator
import com.example.domain.model.CalendarEventCategory
import com.example.domain.model.CalendarEventItem

object CalendarEventsDataset {

    private data class LunarDateEntry(val month: Int, val day: Int)

    // Verified regional festival dates across 2024–2029 (Lunar/Hijri/Panjika events; subject to local moon sighting)
    private val ramadanStartDates = mapOf(
        2024 to LunarDateEntry(3, 12),
        2025 to LunarDateEntry(3, 2),
        2026 to LunarDateEntry(2, 19),
        2027 to LunarDateEntry(2, 8),
        2028 to LunarDateEntry(1, 28),
        2029 to LunarDateEntry(1, 16)
    )

    private val eidUlFitrDates = mapOf(
        2024 to LunarDateEntry(4, 11),
        2025 to LunarDateEntry(3, 31),
        2026 to LunarDateEntry(3, 21),
        2027 to LunarDateEntry(3, 10),
        2028 to LunarDateEntry(2, 27),
        2029 to LunarDateEntry(2, 15)
    )

    private val eidUlAdhaDates = mapOf(
        2024 to LunarDateEntry(6, 17),
        2025 to LunarDateEntry(6, 7),
        2026 to LunarDateEntry(5, 27),
        2027 to LunarDateEntry(5, 17),
        2028 to LunarDateEntry(5, 5),
        2029 to LunarDateEntry(4, 24)
    )

    private val eidMiladUnNabiDates = mapOf(
        2024 to LunarDateEntry(9, 16),
        2025 to LunarDateEntry(9, 6),
        2026 to LunarDateEntry(8, 26),
        2027 to LunarDateEntry(8, 15),
        2028 to LunarDateEntry(8, 4),
        2029 to LunarDateEntry(7, 24)
    )

    private val shabEMerajDates = mapOf(
        2024 to LunarDateEntry(2, 8),
        2025 to LunarDateEntry(1, 27),
        2026 to LunarDateEntry(1, 17),
        2027 to LunarDateEntry(1, 6),
        2028 to LunarDateEntry(12, 15),
        2029 to LunarDateEntry(12, 4)
    )

    private val laylatAlQadrDates = mapOf(
        2024 to LunarDateEntry(4, 6),
        2025 to LunarDateEntry(3, 27),
        2026 to LunarDateEntry(3, 17),
        2027 to LunarDateEntry(3, 6),
        2028 to LunarDateEntry(2, 23),
        2029 to LunarDateEntry(2, 11)
    )

    private val islamicNewYearDates = mapOf(
        2024 to LunarDateEntry(7, 8),
        2025 to LunarDateEntry(6, 27),
        2026 to LunarDateEntry(6, 17),
        2027 to LunarDateEntry(6, 6),
        2028 to LunarDateEntry(5, 25),
        2029 to LunarDateEntry(5, 15)
    )

    private val durgaPujaDashamiDates = mapOf(
        2024 to LunarDateEntry(10, 13),
        2025 to LunarDateEntry(10, 2),
        2026 to LunarDateEntry(10, 20),
        2027 to LunarDateEntry(10, 9),
        2028 to LunarDateEntry(9, 28),
        2029 to LunarDateEntry(10, 17)
    )

    private val ganeshChaturthiDates = mapOf(
        2024 to LunarDateEntry(9, 7),
        2025 to LunarDateEntry(8, 27),
        2026 to LunarDateEntry(9, 14),
        2027 to LunarDateEntry(9, 4),
        2028 to LunarDateEntry(8, 23),
        2029 to LunarDateEntry(9, 11)
    )

    private val navratriStartDates = mapOf(
        2024 to LunarDateEntry(10, 3),
        2025 to LunarDateEntry(9, 22),
        2026 to LunarDateEntry(10, 11),
        2027 to LunarDateEntry(9, 30),
        2028 to LunarDateEntry(9, 19),
        2029 to LunarDateEntry(10, 8)
    )

    private val ramNavamiDates = mapOf(
        2024 to LunarDateEntry(4, 17),
        2025 to LunarDateEntry(4, 6),
        2026 to LunarDateEntry(3, 26),
        2027 to LunarDateEntry(4, 15),
        2028 to LunarDateEntry(4, 3),
        2029 to LunarDateEntry(3, 24)
    )

    private val rakshaBandhanDates = mapOf(
        2024 to LunarDateEntry(8, 19),
        2025 to LunarDateEntry(8, 9),
        2026 to LunarDateEntry(8, 28),
        2027 to LunarDateEntry(8, 17),
        2028 to LunarDateEntry(8, 6),
        2029 to LunarDateEntry(8, 24)
    )

    private val diwaliDates = mapOf(
        2024 to LunarDateEntry(10, 31),
        2025 to LunarDateEntry(10, 20),
        2026 to LunarDateEntry(11, 8),
        2027 to LunarDateEntry(10, 29),
        2028 to LunarDateEntry(10, 17),
        2029 to LunarDateEntry(11, 5)
    )

    private val lunarNewYearDates = mapOf(
        2024 to LunarDateEntry(2, 10),
        2025 to LunarDateEntry(1, 29),
        2026 to LunarDateEntry(2, 17),
        2027 to LunarDateEntry(2, 6),
        2028 to LunarDateEntry(1, 26),
        2029 to LunarDateEntry(2, 13)
    )

    // Hindu Panjika Festivals across 2024–2029
    private val saraswatiPujaDates = mapOf(
        2024 to LunarDateEntry(2, 14),
        2025 to LunarDateEntry(2, 3),
        2026 to LunarDateEntry(1, 23),
        2027 to LunarDateEntry(2, 11),
        2028 to LunarDateEntry(2, 1),
        2029 to LunarDateEntry(1, 20)
    )

    private val mahaShivaratriDates = mapOf(
        2024 to LunarDateEntry(3, 8),
        2025 to LunarDateEntry(2, 26),
        2026 to LunarDateEntry(2, 15),
        2027 to LunarDateEntry(3, 6),
        2028 to LunarDateEntry(2, 23),
        2029 to LunarDateEntry(2, 12)
    )

    private val dolHoliDates = mapOf(
        2024 to LunarDateEntry(3, 25),
        2025 to LunarDateEntry(3, 14),
        2026 to LunarDateEntry(3, 4),
        2027 to LunarDateEntry(3, 22),
        2028 to LunarDateEntry(3, 11),
        2029 to LunarDateEntry(3, 1)
    )

    private val rathYatraDates = mapOf(
        2024 to LunarDateEntry(7, 7),
        2025 to LunarDateEntry(6, 27),
        2026 to LunarDateEntry(7, 16),
        2027 to LunarDateEntry(7, 5),
        2028 to LunarDateEntry(6, 23),
        2029 to LunarDateEntry(7, 12)
    )

    private val janmashtamiDates = mapOf(
        2024 to LunarDateEntry(8, 26),
        2025 to LunarDateEntry(8, 16),
        2026 to LunarDateEntry(9, 4),
        2027 to LunarDateEntry(8, 25),
        2028 to LunarDateEntry(8, 13),
        2029 to LunarDateEntry(9, 2)
    )

    private val mahalayaDates = mapOf(
        2024 to LunarDateEntry(10, 2),
        2025 to LunarDateEntry(9, 21),
        2026 to LunarDateEntry(10, 10),
        2027 to LunarDateEntry(9, 29),
        2028 to LunarDateEntry(9, 18),
        2029 to LunarDateEntry(10, 7)
    )

    private val durgaSaptamiDates = mapOf(
        2024 to LunarDateEntry(10, 10),
        2025 to LunarDateEntry(9, 29),
        2026 to LunarDateEntry(10, 17),
        2027 to LunarDateEntry(10, 6),
        2028 to LunarDateEntry(9, 25),
        2029 to LunarDateEntry(10, 14)
    )

    private val durgaAshtamiDates = mapOf(
        2024 to LunarDateEntry(10, 11),
        2025 to LunarDateEntry(9, 30),
        2026 to LunarDateEntry(10, 18),
        2027 to LunarDateEntry(10, 7),
        2028 to LunarDateEntry(9, 26),
        2029 to LunarDateEntry(10, 15)
    )

    private val durgaNavamiDates = mapOf(
        2024 to LunarDateEntry(10, 12),
        2025 to LunarDateEntry(10, 1),
        2026 to LunarDateEntry(10, 19),
        2027 to LunarDateEntry(10, 8),
        2028 to LunarDateEntry(9, 27),
        2029 to LunarDateEntry(10, 16)
    )

    private val lakshmiPujaDates = mapOf(
        2024 to LunarDateEntry(10, 16),
        2025 to LunarDateEntry(10, 6),
        2026 to LunarDateEntry(10, 25),
        2027 to LunarDateEntry(10, 15),
        2028 to LunarDateEntry(10, 3),
        2029 to LunarDateEntry(10, 22)
    )

    private val bhaiPhontaDates = mapOf(
        2024 to LunarDateEntry(11, 3),
        2025 to LunarDateEntry(10, 23),
        2026 to LunarDateEntry(11, 11),
        2027 to LunarDateEntry(10, 31),
        2028 to LunarDateEntry(10, 19),
        2029 to LunarDateEntry(11, 7)
    )

    private val jagaddhatriPujaDates = mapOf(
        2024 to LunarDateEntry(11, 10),
        2025 to LunarDateEntry(10, 30),
        2026 to LunarDateEntry(11, 18),
        2027 to LunarDateEntry(11, 8),
        2028 to LunarDateEntry(10, 27),
        2029 to LunarDateEntry(11, 15)
    )

    // Buddhist Purnima & Observance Dates (2024–2029)
    private val maghaPurnimaDates = mapOf(
        2024 to LunarDateEntry(2, 24),
        2025 to LunarDateEntry(2, 12),
        2026 to LunarDateEntry(2, 1),
        2027 to LunarDateEntry(2, 20),
        2028 to LunarDateEntry(2, 9),
        2029 to LunarDateEntry(1, 29)
    )

    private val buddhaPurnimaDates = mapOf(
        2024 to LunarDateEntry(5, 22),
        2025 to LunarDateEntry(5, 11),
        2026 to LunarDateEntry(5, 1),
        2027 to LunarDateEntry(5, 20),
        2028 to LunarDateEntry(5, 8),
        2029 to LunarDateEntry(4, 27)
    )

    private val asalhaPujaDates = mapOf(
        2024 to LunarDateEntry(7, 21),
        2025 to LunarDateEntry(7, 10),
        2026 to LunarDateEntry(7, 29),
        2027 to LunarDateEntry(7, 18),
        2028 to LunarDateEntry(7, 6),
        2029 to LunarDateEntry(7, 25)
    )

    private val pravaranaPurnimaDates = mapOf(
        2024 to LunarDateEntry(10, 16),
        2025 to LunarDateEntry(10, 6),
        2026 to LunarDateEntry(10, 25),
        2027 to LunarDateEntry(10, 15),
        2028 to LunarDateEntry(10, 3),
        2029 to LunarDateEntry(10, 22)
    )

    private val kathinaDates = mapOf(
        2024 to LunarDateEntry(11, 15),
        2025 to LunarDateEntry(11, 5),
        2026 to LunarDateEntry(11, 24),
        2027 to LunarDateEntry(11, 13),
        2028 to LunarDateEntry(11, 1),
        2029 to LunarDateEntry(11, 20)
    )

    private val shabEBaratDates = mapOf(
        2024 to LunarDateEntry(2, 26),
        2025 to LunarDateEntry(2, 15),
        2026 to LunarDateEntry(2, 4),
        2027 to LunarDateEntry(1, 24),
        2028 to LunarDateEntry(1, 14),
        2029 to LunarDateEntry(1, 2)
    )

    private val ashuraDates = mapOf(
        2024 to LunarDateEntry(7, 17),
        2025 to LunarDateEntry(7, 6),
        2026 to LunarDateEntry(6, 26),
        2027 to LunarDateEntry(6, 15),
        2028 to LunarDateEntry(6, 3),
        2029 to LunarDateEntry(5, 24)
    )

    /**
     * Exact Anonymous Gregorian Computus for Western Easter Sunday (month 1..12, day).
     */
    fun calculateEasterSunday(year: Int): Pair<Int, Int> {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return month to day
    }

    private fun shiftGregorianDays(year: Int, month: Int, day: Int, offsetDays: Int): Triple<Int, Int, Int> {
        val cal = java.util.GregorianCalendar(year, month - 1, day).apply {
            add(java.util.Calendar.DAY_OF_MONTH, offsetDays)
        }
        return Triple(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    fun eventsForYear(
        year: Int,
        todayYear: Int,
        todayMonth: Int,
        todayDay: Int,
        enabledCategories: Set<CalendarEventCategory>
    ): List<CalendarEventItem> {
        val raw = mutableListOf<CalendarEventItem>()

        fun add(
            id: String,
            titleEn: String,
            titleBn: String,
            cat: CalendarEventCategory,
            m: Int,
            d: Int,
            emoji: String,
            noteEn: String,
            noteBn: String
        ) {
            if (cat !in enabledCategories) return
            val bDate = BanglaCalendarCalculator.toBanglaDate(year, m, d)
            val hDate = HijriCalendarCalculator.toHijriDate(year, m, d)
            val diff = BanglaCalendarCalculator.daysBetweenGregorian(todayYear, todayMonth, todayDay, year, m, d)
            raw += CalendarEventItem(
                id = "${id}_$year",
                titleEn = titleEn,
                titleBn = titleBn,
                category = cat,
                gregorianYear = year,
                gregorianMonth = m,
                gregorianDay = d,
                banglaDate = bDate,
                hijriDate = hDate,
                themeEmoji = emoji,
                noteEn = noteEn,
                noteBn = noteBn,
                daysUntil = diff,
                isToday = diff == 0
            )
        }

        // Bangladesh National & Bengali Cultural
        add(
            "pahela_falgun", "Pahela Falgun (Spring Day)", "পহেলা ফাল্গুন (বসন্ত উৎসব)",
            CalendarEventCategory.BANGLADESH_NATIONAL, 2, 14, "🌼",
            "First day of spring in Bangladesh (1 Falgun).",
            "বাংলা বসন্তের প্রথম দিন (১ ফাল্গুন)।"
        )
        add(
            "ekushey", "International Mother Language Day", "শহীদ দিবস ও আন্তর্জাতিক মাতৃভাষা দিবস",
            CalendarEventCategory.BANGLADESH_NATIONAL, 2, 21, "🕊️",
            "National Martyrs' Day & UNESCO Mother Language Day (8 Falgun).",
            "মহান একুশে ফেব্রুয়ারি ও আন্তর্জাতিক মাতৃভাষা দিবস।"
        )
        add(
            "independence_day", "Bangladesh Independence Day", "মহান স্বাধীনতা ও জাতীয় দিবস",
            CalendarEventCategory.BANGLADESH_NATIONAL, 3, 26, "🇧🇩",
            "National Day commemorating 1971 Independence (12 Chaitra).",
            "২৬শে মার্চ বাংলাদেশের মহান স্বাধীনতা দিবস।"
        )
        add(
            "pohela_boishakh", "Pohela Boishakh (Bangla New Year)", "পহেলা বৈশাখ (বাংলা নববর্ষ)",
            CalendarEventCategory.BANGLADESH_NATIONAL, 4, 14, "🎉",
            "Bengali New Year ${year - 593} Bongabdo (1 Boishakh).",
            "শুভ বাংলা নববর্ষ ${BanglaCalendarCalculator.toBanglaDigits(year - 593)} বঙ্গাব্দ (১ বৈশাখ)।"
        )
        add(
            "national_mourning_or_july", "May Day / Labour Day (BD Holiday)", "মহান মে দিবস (সরকারি ছুটি)",
            CalendarEventCategory.BANGLADESH_NATIONAL, 5, 1, "🛠️",
            "Public holiday in Bangladesh celebrating workers & labor solidarity.",
            "বাংলাদেশ ও বিশ্বব্যাপী শ্রমিক সংহতি দিবস (১ মে)।"
        )
        add(
            "victory_day", "Bangladesh Victory Day", "মহান বিজয় দিবস",
            CalendarEventCategory.BANGLADESH_NATIONAL, 12, 16, "🇧🇩",
            "National Victory Day (1 Poush).",
            "১৬ই ডিসেম্বর মহান বিজয় দিবস (১ পৌষ)।"
        )

        // Islamic / Hijri Religious Events
        shabEMerajDates[year]?.let {
            add(
                "shab_e_meraj", "Shab-e-Meraj (Approx.)", "পবিত্র শবে মেরাজ (সম্ভাব্য)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "✨",
                "Night Journey & Ascension observance (27 Rajab).",
                "২৭ রজব পবিত্র শবে মেরাজ (চাঁদ দেখার ওপর নির্ভরশীল)।"
            )
        }
        shabEBaratDates[year]?.let {
            add(
                "shab_e_barat", "Shab-e-Barat (Approx.)", "পবিত্র শবে বরাত (সম্ভাব্য)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "🕯️",
                "Night of Fortune and Forgiveness (15 Sha'ban).",
                "মহিমান্বিত রজনী শবে বরাত (চাঁদ দেখার ওপর নির্ভরশীল)।"
            )
        }
        ramadanStartDates[year]?.let {
            add(
                "ramadan", "Ramadan Begins (Approx.)", "পবিত্র মাহে রমজান শুরু (সম্ভাব্য)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "🌙",
                "Month of fasting; exact start depends on crescent moon sighting.",
                "পবিত্র রমজান মাস শুরু (চাঁদ দেখার ওপর নির্ভরশীল)।"
            )
        }
        laylatAlQadrDates[year]?.let {
            add(
                "laylat_al_qadr", "Shab-e-Qadr / Laylat al-Qadr (Approx.)", "পবিত্র শবে কদর (সম্ভাব্য)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "🌟",
                "Night of Power during the last odd nights of Ramadan (27 Ramadan).",
                "হাজার মাসের চেয়ে উত্তম রজনী পবিত্র শবে কদর (২৭ রমজান)।"
            )
        }
        eidUlFitrDates[year]?.let {
            add(
                "eid_fitr", "Eid-ul-Fitr (Approx.)", "পবিত্র ঈদুল ফিতর (সম্ভাব্য)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "🕌",
                "Festival marking the end of Ramadan; subject to moon sighting.",
                "রমজান শেষে খুশির ঈদুল ফিতর (চাঁদ দেখার ওপর নির্ভরশীল)।"
            )
        }
        eidUlAdhaDates[year]?.let {
            add(
                "eid_adha", "Eid-ul-Adha (Approx.)", "পবিত্র ঈদুল আযহা (সম্ভাব্য)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "🐑",
                "Festival of sacrifice; exact date follows Dhul Hijjah moon sighting.",
                "ত্যাগের মহিমায় ভাস্বর ঈদুল আযহা (চাঁদ দেখার ওপর নির্ভরশীল)।"
            )
        }
        islamicNewYearDates[year]?.let {
            add(
                "islamic_new_year", "Islamic New Year (1 Muharram)", "হিজরি নববর্ষ (১ মহররম)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "☪️",
                "First day of Muharram marking the start of a new Hijri year.",
                "হিজরি সনের প্রথম দিন (১ মহররম)।"
            )
        }
        ashuraDates[year]?.let {
            add(
                "ashura", "Holy Ashura (Approx.)", "পবিত্র আশুরা (সম্ভাব্য)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "☪️",
                "10th of Muharram solemn observance.",
                "১০ মহররম পবিত্র আশুরা (চাঁদ দেখার ওপর নির্ভরশীল)।"
            )
        }
        eidMiladUnNabiDates[year]?.let {
            add(
                "eid_milad_un_nabi", "Eid-e-Milad-un-Nabi (Approx.)", "পবিত্র ঈদে মিলাদুন্নবী (সা.)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "🕌",
                "12 Rabi' al-Awwal observance.",
                "১২ রবিউল আউয়াল পবিত্র ঈদে মিলাদুন্নবী (সা.)।"
            )
        }

        // Hindu & Bengali Panjika Festivals (incl. Ganesh Chaturthi & Dussehra)
        add(
            "makar_sankranti", "Makar Sankranti / Poush Parbon", "মকর সংক্রান্তি / পৌষ পার্বণ",
            CalendarEventCategory.HINDU_BENGALI, 1, 14, "🪁",
            "Harvest festival celebrating Pitha-Puli in Bengal and winter solstice transition.",
            "পৌষ সংক্রান্তি ও বাঙালির ঐতিহ্যবাহী পিঠা-পুলি উৎসব।"
        )
        saraswatiPujaDates[year]?.let {
            add(
                "saraswati_puja", "Saraswati Puja (Vasant Panchami)", "সরস্বতী পূজা (বসন্ত পঞ্চমী)",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "📚",
                "Worship of Goddess Saraswati for wisdom, arts & learning.",
                "বিদ্যা, সংগীত ও শিল্পকলার দেবী সরস্বতীর আরাধনা।"
            )
        }
        mahaShivaratriDates[year]?.let {
            add(
                "maha_shivaratri", "Maha Shivaratri", "মহান শিবরাত্রি",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🔱",
                "Sacred night of fasting and devotion to Lord Shiva.",
                "দেবাদিদেব মহাদেবের পূজা ও পবিত্র শিবরাত্রি।"
            )
        }
        dolHoliDates[year]?.let {
            add(
                "dol_purnima_holi", "Dol Purnima / Holi Festival", "দোল পূর্ণিমা ও হোলি উৎসব",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🎨",
                "Spring Festival of Colors (Doljatra in Bengal & India).",
                "বসন্তের রঙের উৎসব দোলযাত্রা ও হোলি।"
            )
        }
        ramNavamiDates[year]?.let {
            add(
                "ram_navami", "Ram Navami", "শ্রী রাম নবমী",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🏹",
                "Spring celebration marking the birth of Lord Rama.",
                "শ্রী রামের জন্মতিথি ও পবিত্র রাম নবমী।"
            )
        }
        add(
            "chaitra_sankranti", "Chaitra Sankranti & Charak Puja", "চৈত্র সংক্রান্তি ও চড়ক পূজা",
            CalendarEventCategory.HINDU_BENGALI, 4, 13, "🥁",
            "Final day of the Bangla year preceding Pohela Boishakh.",
            "বাংলা বর্ষের শেষ দিন চৈত্র সংক্রান্তি ও চড়ক পূজা।"
        )
        add(
            "rabindra_jayanti", "Rabindra Jayanti (25 Boishakh)", "রবীন্দ্র জয়ন্তী (২৫ বৈশাখ)",
            CalendarEventCategory.HINDU_BENGALI, 5, 8, "🎼",
            "Birth anniversary celebration of Rabindranath Tagore.",
            "বিশ্বকবি রবীন্দ্রনাথ ঠাকুরের জন্মজয়ন্তী।"
        )
        rathYatraDates[year]?.let {
            add(
                "rath_yatra", "Rath Yatra (Chariot Festival)", "রথযাত্রা উৎসব",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🛕",
                "Annual chariot procession of Lord Jagannath, Balabhadra & Subhadra.",
                "শ্রীজগন্নাথদেবের ঐতিহ্যবাহী রথযাত্রা মহোৎসব।"
            )
        }
        rakshaBandhanDates[year]?.let {
            add(
                "raksha_bandhan", "Raksha Bandhan (Jhulan Purnima)", "রাখী পূর্ণিমা ও ঝুলন যাত্রা",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🧵",
                "Sacred thread festival celebrating sibling protection and love.",
                "ভাই-বোনের স্নেহ ও সুরক্ষার বন্ধন উৎসব রাখী বন্ধন।"
            )
        }
        janmashtamiDates[year]?.let {
            add(
                "janmashtami", "Shubho Janmashtami", "শুভ জন্মাষ্টমী",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🦚",
                "Birth celebration of Lord Sri Krishna (Public holiday in BD).",
                "ভগবান শ্রীকৃষ্ণের শুভ আবির্ভাব তিথি জন্মাষ্টমী।"
            )
        }
        ganeshChaturthiDates[year]?.let {
            add(
                "ganesh_chaturthi", "Ganesh Chaturthi (Vinayaka Chaturthi)", "গণেশ চতুর্থী (শ্রী গণেশ পূজা)",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🐘",
                "Celebration of Lord Ganesha, remover of obstacles and patron of wisdom.",
                "বিঘ্নহর্তা ভগবান শ্রী গণেশের শুভ পূজা ও গণেশ চতুর্থী।"
            )
        }
        mahalayaDates[year]?.let {
            add(
                "mahalaya", "Mahalaya (Debi Pokkho Begins)", "শুভ মহালয়া (দেবীপক্ষের সূচনা)",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🌺",
                "Dawn of Devi Paksha heralding Sharadiya Durga Puja.",
                "পিতৃপক্ষের অবসান ও দেবীপক্ষের সূচনা — আগমনী মহালয়া।"
            )
        }
        navratriStartDates[year]?.let {
            add(
                "sharad_navratri", "Sharad Navratri Begins", "শারদীয় নবরাত্রি শুরু",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🔱",
                "Nine-night sacred celebration honoring Goddess Durga's nine forms.",
                "মা দুর্গার নয় রূপের আরাধনায় পবিত্র শারদীয় নবরাত্রি সূচনা।"
            )
        }
        durgaSaptamiDates[year]?.let {
            add(
                "durga_saptami", "Durga Puja (Maha Saptami)", "শারদীয় দুর্গাপূজা (মহাসপ্তমী)",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🔔",
                "Nava Patrika Snan and morning Pushpanjali celebrations.",
                "নবপত্রিকা স্নান ও মহাসপ্তমী অঞ্জলি।"
            )
        }
        durgaAshtamiDates[year]?.let {
            add(
                "durga_ashtami", "Durga Puja (Maha Ashtami & Sandhi Puja)", "মহাষ্টমী ও সন্ধিপূজা",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🕯️",
                "Kumari Puja & auspicious 48-minute Sandhi Puja.",
                "কুমারী পূজা ও পবিত্র সন্ধিপূজার তিথি।"
            )
        }
        durgaNavamiDates[year]?.let {
            add(
                "durga_navami", "Durga Puja (Maha Navami)", "শারদীয় দুর্গাপূজা (মহানবমী)",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🌺",
                "Ninth day of Durga Puja & Navratri Homa rituals.",
                "শারদীয় দুর্গাপূজার মহানবমী ও হোম-যজ্ঞ।"
            )
        }
        durgaPujaDashamiDates[year]?.let {
            add(
                "durga_puja", "Durga Puja (Vijaya Dashami / Dussehra)", "বিজয়া দশমী ও দশেরা উৎসব",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🪷",
                "Vijaya Dashami & Dussehra celebrating the triumph of good over evil.",
                "শারদীয় দুর্গাপূজার বিজয়া দশমী ও দশেরা — অশুভের ওপর শুভের বিজয় উৎসব।"
            )
        }
        lakshmiPujaDates[year]?.let {
            add(
                "lakshmi_puja", "Kojagari Lakshmi Puja", "কোজাগরী লক্ষ্মীপূজা",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🌕",
                "Full moon autumn worship of Goddess Lakshmi for prosperity.",
                "শরৎ পূর্ণিমায় ধন ও সমৃদ্ধির দেবী কোজাগরী লক্ষ্মীর আরাধনা।"
            )
        }
        diwaliDates[year]?.let {
            add(
                "diwali", "Diwali & Shyama / Kali Puja", "দীপাবলি ও শ্যামা পূজা",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🪔",
                "Festival of lights & midnight Maa Kali worship across Bengal & South Asia.",
                "আলোর উৎসব দীপাবলি ও শ্যামা মায়ের কালীপূজা।"
            )
        }
        bhaiPhontaDates[year]?.let {
            add(
                "bhai_phonta", "Bhai Phonta (Bhratri Dwitiya)", "ভাইফোঁটা (ভ্রাতৃদ্বিতীয়া)",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🤍",
                "Festival celebrating the bond between brothers and sisters.",
                "ভাই-বোনের মধুর বন্ধন ও মঙ্গল কামনার উৎসব ভাইফোঁটা।"
            )
        }
        jagaddhatriPujaDates[year]?.let {
            add(
                "jagaddhatri_puja", "Jagaddhatri Puja", "জগদ্ধাত্রী পূজা",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🦁",
                "Kartik Navami worship of Goddess Jagaddhatri.",
                "কার্তিক মাসের শুক্লানবমীতে দেবী জগদ্ধাত্রীর পূজা।"
            )
        }

        // Buddhist Festivals
        maghaPurnimaDates[year]?.let {
            add(
                "magha_purnima", "Magha Purnima", "মাঘী পূর্ণিমা (বৌদ্ধ উৎসব)",
                CalendarEventCategory.BUDDHIST, it.month, it.day, "☸️",
                "Sacred full moon commemorating Buddha's Sangha assembly & Mahaparinirvana announcement.",
                "বৌদ্ধ ধর্মাবলম্বীদের পবিত্র মাঘী পূর্ণিমা উৎসব।"
            )
        }
        buddhaPurnimaDates[year]?.let {
            add(
                "buddha_purnima", "Buddha Purnima (Vesak)", "শুভ বুদ্ধ পূর্ণিমা (বৈশাখী পূর্ণিমা)",
                CalendarEventCategory.BUDDHIST, it.month, it.day, "🪷",
                "Public holiday celebrating Birth, Enlightenment & Parinirvana of Gautama Buddha.",
                "গৌতম বুদ্ধের জন্ম, বোধিলাভ ও মহাপরিনির্বাণের ত্রিস্মৃতিবিজড়িত বুদ্ধ পূর্ণিমা।"
            )
        }
        asalhaPujaDates[year]?.let {
            add(
                "asalha_puja", "Asalha Puja (Ashari Purnima)", "আষাঢ়ী পূর্ণিমা (ধর্মচক্র প্রবর্তন)",
                CalendarEventCategory.BUDDHIST, it.month, it.day, "☸️",
                "Marks Buddha's first sermon at Sarnath & beginning of Vassa rains retreat.",
                "বুদ্ধের প্রথম ধর্মোপদেশ ও তিন মাসব্যাপী বর্ষাবাস শুরুর আষাঢ়ী পূর্ণিমা।"
            )
        }
        pravaranaPurnimaDates[year]?.let {
            add(
                "pravarana_purnima", "Pravarana Purnima (Modhu Purnima / Fanush)", "প্রবারণা পূর্ণিমা (ফানুস উৎসব)",
                CalendarEventCategory.BUDDHIST, it.month, it.day, "🏮",
                "Marks completion of monastic Vassa retreat with glowing sky lanterns (Fanush).",
                "বর্ষাবাস সমাপ্তিতে ফানুস ওড়ানো ও পবিত্র প্রবারণা পূর্ণিমা।"
            )
        }
        kathinaDates[year]?.let {
            add(
                "kathina_civar", "Kathina Civara Dana Season Peak", "কঠিন চীবর দান উৎসব",
                CalendarEventCategory.BUDDHIST, it.month, it.day, "🧘",
                "Auspicious monastic robe-offering ceremony celebrated in Buddhist viharas.",
                "বৌদ্ধ বিহারসমূহে পুণ্যময় কঠিন চীবর দান মহোৎসব।"
            )
        }
        add(
            "bodhi_day", "Bodhi Day (Rohatsu)", "বোধি দিবস",
            CalendarEventCategory.BUDDHIST, 12, 8, "🌳",
            "Commemoration of Siddhartha Gautama's enlightenment beneath the Bodhi Tree.",
            "বোধিবৃক্ষ তলে সিদ্ধার্থ গৌতমের বোধিজ্ঞান লাভ স্মরণে বোধি দিবস।"
        )

        // Christian Festivals
        add(
            "epiphany", "Epiphany (Three Kings Day)", "এপিফ্যানি উৎসব",
            CalendarEventCategory.CHRISTIAN, 1, 6, "⭐",
            "Christian feast celebrating the manifestation of Christ & Magi visit.",
            "যিশুখ্রিস্টের প্রকাশ ও তিন পণ্ডিতের আগমন স্মরণ উৎসব।"
        )
        val (easterM, easterD) = calculateEasterSunday(year)
        val (ashY, ashM, ashD) = shiftGregorianDays(year, easterM, easterD, -46)
        if (ashY == year) {
            add(
                "ash_wednesday", "Ash Wednesday (Lent Begins)", "ভস্ম বুধবার (রোজা শুরু)",
                CalendarEventCategory.CHRISTIAN, ashM, ashD, "✝️",
                "First day of the 40-day Lenten season of prayer and fasting.",
                "চল্লিশ দিনব্যাপী লেন্ট উপবাসের প্রথম দিন ভস্ম বুধবার।"
            )
        }
        val (palmY, palmM, palmD) = shiftGregorianDays(year, easterM, easterD, -7)
        if (palmY == year) {
            add(
                "palm_sunday", "Palm Sunday", "পাম সানডে (তালরবিবার)",
                CalendarEventCategory.CHRISTIAN, palmM, palmD, "🌿",
                "Beginning of Holy Week preceding Easter.",
                "ইস্টার পূর্ববর্তী পবিত্র সপ্তাহের সূচনা — পাম সানডে।"
            )
        }
        val (gfY, gfM, gfD) = shiftGregorianDays(year, easterM, easterD, -2)
        if (gfY == year) {
            add(
                "good_friday", "Good Friday", "শুভ শুক্রবার (গুড ফ্রাইডে)",
                CalendarEventCategory.CHRISTIAN, gfM, gfD, "✝️",
                "Solemn Christian observance commemorating the Crucifixion.",
                "যিশুখ্রিস্টের আত্মত্যাগ স্মরণে পবিত্র গুড ফ্রাইডে।"
            )
        }
        add(
            "easter", "Easter Sunday", "ইস্টার সানডে",
            CalendarEventCategory.CHRISTIAN, easterM, easterD, "🌷",
            "Resurrection Sunday (Astronomical Computus date).",
            "পুনরুত্থান উৎসব ইস্টার সানডে।"
        )
        val (pentY, pentM, pentD) = shiftGregorianDays(year, easterM, easterD, 49)
        if (pentY == year) {
            add(
                "pentecost", "Pentecost (Whit Sunday)", "পেন্টেকস্ট উৎসব",
                CalendarEventCategory.CHRISTIAN, pentM, pentD, "🕊️",
                "Christian feast 50 days after Easter celebrating the Holy Spirit.",
                "ইস্টারের ৫০তম দিনে পালিত পবিত্র পেন্টেকস্ট দিবস।"
            )
        }
        add(
            "all_saints", "All Saints' Day", "সকল সাধু দিবস (অল সেন্টস ডে)",
            CalendarEventCategory.CHRISTIAN, 11, 1, "🕯️",
            "Christian solemnity honoring all saints and departed faithful.",
            "সকল সাধু-সন্তদের স্মরণে পবিত্র দিবস।"
        )
        add(
            "christmas_eve", "Christmas Eve", "বড়দিনের পূর্বসন্ধ্যা (ক্রিসমাস ইভ)",
            CalendarEventCategory.CHRISTIAN, 12, 24, "🔔",
            "Midnight carols and vigil celebrating Christmas Eve.",
            "২৪শে ডিসেম্বর বড়দিনের পূর্বসন্ধ্যা ও মধ্যরাতের প্রার্থনা।"
        )
        add(
            "christmas", "Christmas Day", "বড়দিন (ক্রিসমাস)",
            CalendarEventCategory.CHRISTIAN, 12, 25, "🎄",
            "Public holiday in Bangladesh and globally celebrating the Nativity on December 25.",
            "২৫শে ডিসেম্বর বড়দিন (বাংলাদেশ ও বিশ্বে সরকারি ছুটি)।"
        )

        // International & Global Observances
        add(
            "new_year", "New Year's Day", "ইংরেজি নববর্ষ",
            CalendarEventCategory.INTERNATIONAL, 1, 1, "✨",
            "First day of the Gregorian year $year.",
            "গ্রেগরীয় বর্ষপঞ্জির প্রথম দিন।"
        )
        lunarNewYearDates[year]?.let {
            add(
                "lunar_new_year", "Lunar New Year", "চন্দ্র নববর্ষ",
                CalendarEventCategory.INTERNATIONAL, it.month, it.day, "🏮",
                "East & Southeast Asian Lunisolar Spring Festival.",
                "পূর্ব এশীয় চন্দ্র নববর্ষ উৎসব।"
            )
        }
        add(
            "valentines", "Valentine's Day", "ভালোবাসা দিবস",
            CalendarEventCategory.INTERNATIONAL, 2, 14, "❤️",
            "International celebration of love & friendship (same day as Pahela Falgun).",
            "ভালোবাসা দিবস (বাংলাদেশের পহেলা ফাল্গুনের সাথে একই দিনে)।"
        )
        add(
            "world_met_day", "World Meteorological Day", "বিশ্ব আবহাওয়া দিবস",
            CalendarEventCategory.INTERNATIONAL, 3, 23, "🌦️",
            "WMO anniversary honoring weather & climate monitoring worldwide.",
            "বিশ্ব আবহাওয়া সংস্থা (WMO) দিবস।"
        )
        add(
            "earth_day", "International Earth Day", "বিশ্ব ধরিত্রী দিবস",
            CalendarEventCategory.INTERNATIONAL, 4, 22, "🌍",
            "Global day dedicated to climate action & ecological stewardship.",
            "পরিবেশ সুরক্ষা ও জলবায়ু সচেতনতার বিশ্ব ধরিত্রী দিবস।"
        )
        add(
            "world_environment_day", "World Environment Day", "বিশ্ব পরিবেশ দিবস",
            CalendarEventCategory.INTERNATIONAL, 6, 5, "🌱",
            "UN flagship day encouraging ecosystem restoration & tree planting.",
            "জাতিসংঘ বিশ্ব পরিবেশ দিবস — বৃক্ষরোপণ ও প্রকৃতি রক্ষা।"
        )
        add(
            "halloween", "Halloween", "হ্যালোইন",
            CalendarEventCategory.INTERNATIONAL, 10, 31, "🎃",
            "Autumn eve observed on October 31.",
            "৩১শে অক্টোবর পালিত হ্যালোইন দিবস।"
        )
        add(
            "new_years_eve", "New Year's Eve", "ইংরেজি বর্ষবিদায় (থার্টি ফার্স্ট)",
            CalendarEventCategory.INTERNATIONAL, 12, 31, "🎆",
            "Final evening of the Gregorian year $year.",
            "৩১শে ডিসেম্বর গ্রেগরীয় বর্ষবিদায় সন্ধ্যা।"
        )

        return raw.sortedWith(compareBy<CalendarEventItem> { it.gregorianMonth }.thenBy { it.gregorianDay })
    }

    fun mergeWithPublicHolidays(
        baseEvents: List<CalendarEventItem>,
        liveHolidays: List<CalendarEventItem>,
        enabledCategories: Set<CalendarEventCategory>
    ): List<CalendarEventItem> {
        if (liveHolidays.isEmpty()) return baseEvents
        val existingDayKeys = baseEvents.map { "${it.gregorianYear}-${it.gregorianMonth}-${it.gregorianDay}" }.toSet()
        val additions = liveHolidays.filter { h ->
            h.category in enabledCategories &&
                "${h.gregorianYear}-${h.gregorianMonth}-${h.gregorianDay}" !in existingDayKeys
        }
        return (baseEvents + additions).sortedWith(
            compareBy<CalendarEventItem> { it.gregorianMonth }.thenBy { it.gregorianDay }
        )
    }

    fun upcomingEvents(
        todayYear: Int,
        todayMonth: Int,
        todayDay: Int,
        enabledCategories: Set<CalendarEventCategory>,
        countryCode: String?,
        extraPublicHolidays: List<CalendarEventItem> = emptyList()
    ): List<CalendarEventItem> {
        val thisYear = eventsForYear(todayYear, todayYear, todayMonth, todayDay, enabledCategories)
        val nextYear = eventsForYear(todayYear + 1, todayYear, todayMonth, todayDay, enabledCategories)
        val merged = mergeWithPublicHolidays(thisYear + nextYear, extraPublicHolidays, enabledCategories)
        val upcoming = merged.filter { it.daysUntil >= 0 }
        val isBdRegion = countryCode.equals("BD", ignoreCase = true) || countryCode.equals("IN", ignoreCase = true)
        return upcoming.sortedWith(
            compareBy<CalendarEventItem> { it.daysUntil }
                .thenByDescending {
                    isBdRegion && (it.category == CalendarEventCategory.BANGLADESH_NATIONAL ||
                        it.category == CalendarEventCategory.ISLAMIC ||
                        it.category == CalendarEventCategory.HINDU_BENGALI ||
                        it.category == CalendarEventCategory.BUDDHIST)
                }
        )
    }
}

