package com.example.data.local

import com.example.domain.calc.BanglaCalendarCalculator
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

    private val durgaPujaDashamiDates = mapOf(
        2024 to LunarDateEntry(10, 13),
        2025 to LunarDateEntry(10, 2),
        2026 to LunarDateEntry(10, 20),
        2027 to LunarDateEntry(10, 9),
        2028 to LunarDateEntry(9, 28),
        2029 to LunarDateEntry(10, 17)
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
            "victory_day", "Bangladesh Victory Day", "মহান বিজয় দিবস",
            CalendarEventCategory.BANGLADESH_NATIONAL, 12, 16, "🇧🇩",
            "National Victory Day (1 Poush).",
            "১৬ই ডিসেম্বর মহান বিজয় দিবস (১ পৌষ)।"
        )

        // Islamic / Bangladesh religious holidays
        ramadanStartDates[year]?.let {
            add(
                "ramadan", "Ramadan Begins (Approx.)", "পবিত্র মাহে রমজান শুরু (সম্ভাব্য)",
                CalendarEventCategory.ISLAMIC, it.month, it.day, "🌙",
                "Month of fasting; exact start depends on crescent moon sighting.",
                "পবিত্র রমজান মাস শুরু (চাঁদ দেখার ওপর নির্ভরশীল)।"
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

        // Hindu & Bengali Seasonal
        durgaPujaDashamiDates[year]?.let {
            add(
                "durga_puja", "Durga Puja (Vijaya Dashami)", "শারদীয় দুর্গাপূজা (বিজয়া দশমী)",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🪷",
                "Culmination of Sharadiya Durga Puja in Bengal & South Asia.",
                "বাঙালির অন্যতম প্রধান উৎসব শারদীয় দুর্গাপূজার বিজয়া দশমী।"
            )
        }
        diwaliDates[year]?.let {
            add(
                "diwali", "Diwali & Shyama / Kali Puja", "দীপাবলি ও শ্যামা পূজা",
                CalendarEventCategory.HINDU_BENGALI, it.month, it.day, "🪔",
                "Festival of lights celebrated across South Asia and worldwide.",
                "আলোর উৎসব দীপাবলি ও কালীপূজা।"
            )
        }

        // International Selected Events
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
        val (easterM, easterD) = calculateEasterSunday(year)
        add(
            "easter", "Easter Sunday", "ইস্টার সানডে",
            CalendarEventCategory.INTERNATIONAL, easterM, easterD, "🌷",
            "Gregorian spring holiday (Astronomical Computus date).",
            "বসন্তকালীন খ্রিস্টীয় উৎসব ইস্টার সানডে।"
        )
        add(
            "halloween", "Halloween", "হ্যালোইন",
            CalendarEventCategory.INTERNATIONAL, 10, 31, "🎃",
            "Autumn eve observed on October 31.",
            "৩১শে অক্টোবর পালিত হ্যালোইন দিবস।"
        )
        add(
            "christmas", "Christmas Day", "বড়দিন (ক্রিসমাস)",
            CalendarEventCategory.INTERNATIONAL, 12, 25, "🎄",
            "Public holiday in Bangladesh and globally on December 25.",
            "২৫শে ডিসেম্বর বড়দিন (বাংলাদেশ ও বিশ্বে সরকারি ছুটি)।"
        )

        return raw.sortedWith(compareBy<CalendarEventItem> { it.gregorianMonth }.thenBy { it.gregorianDay })
    }

    fun upcomingEvents(
        todayYear: Int,
        todayMonth: Int,
        todayDay: Int,
        enabledCategories: Set<CalendarEventCategory>,
        countryCode: String?
    ): List<CalendarEventItem> {
        val thisYear = eventsForYear(todayYear, todayYear, todayMonth, todayDay, enabledCategories)
        val nextYear = eventsForYear(todayYear + 1, todayYear, todayMonth, todayDay, enabledCategories)
        val upcoming = (thisYear + nextYear)
            .filter { it.daysUntil >= 0 }
        val isBdRegion = countryCode.equals("BD", ignoreCase = true) || countryCode.equals("IN", ignoreCase = true)
        return upcoming.sortedWith(
            compareBy<CalendarEventItem> { it.daysUntil }
                .thenByDescending {
                    isBdRegion && (it.category == CalendarEventCategory.BANGLADESH_NATIONAL ||
                        it.category == CalendarEventCategory.ISLAMIC ||
                        it.category == CalendarEventCategory.HINDU_BENGALI)
                }
        )
    }
}
