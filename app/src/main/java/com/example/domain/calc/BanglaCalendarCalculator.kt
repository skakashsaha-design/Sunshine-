package com.example.domain.calc

import com.example.domain.model.BanglaDate
import com.example.domain.model.BanglaMonthInfo
import java.util.Calendar
import java.util.TimeZone

/**
 * Implements the official Revised Bangla Academy Calendar (2019 reform used in Bangladesh):
 * - Pohela Boishakh always begins on April 14.
 * - First 6 months (Boishakh through Ashwin) have 31 days.
 * - Kartik, Agrahayan, Poush, Magh, Chaitra have 30 days.
 * - Falgun has 29 days in standard years and 30 days when the spanning February (Gregorian year + 1) is a leap year.
 */
object BanglaCalendarCalculator {

    val banglaMonths: List<BanglaMonthInfo> = listOf(
        BanglaMonthInfo(1, "Boishakh", "বৈশাখ", "Summer (Grishmo)", "গ্রীষ্ম"),
        BanglaMonthInfo(2, "Joishtho", "জ্যৈষ্ঠ", "Summer (Grishmo)", "গ্রীষ্ম"),
        BanglaMonthInfo(3, "Asharh", "আষাঢ়", "Monsoon (Borsha)", "বর্ষা"),
        BanglaMonthInfo(4, "Srabon", "শ্রাবণ", "Monsoon (Borsha)", "বর্ষা"),
        BanglaMonthInfo(5, "Bhadro", "ভাদ্র", "Autumn (Shorot)", "শরৎ"),
        BanglaMonthInfo(6, "Ashwin", "আশ্বিন", "Autumn (Shorot)", "শরৎ"),
        BanglaMonthInfo(7, "Kartik", "কার্তিক", "Late Autumn (Hemonto)", "হেমন্ত"),
        BanglaMonthInfo(8, "Agrahayan", "অগ্রহায়ণ", "Late Autumn (Hemonto)", "হেমন্ত"),
        BanglaMonthInfo(9, "Poush", "পৌষ", "Winter (Sheet)", "শীত"),
        BanglaMonthInfo(10, "Magh", "মাঘ", "Winter (Sheet)", "শীত"),
        BanglaMonthInfo(11, "Falgun", "ফাল্গুন", "Spring (Bosonto)", "বসন্ত"),
        BanglaMonthInfo(12, "Chaitra", "চৈত্র", "Spring (Bosonto)", "বসন্ত")
    )

    val gregorianMonthNamesEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val gregorianMonthNamesBn = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    fun englishMonthName(month1Based: Int): String =
        gregorianMonthNamesEn.getOrElse((month1Based - 1).coerceIn(0, 11)) { "January" }

    fun englishMonthNameBn(month1Based: Int): String =
        gregorianMonthNamesBn.getOrElse((month1Based - 1).coerceIn(0, 11)) { "জানুয়ারি" }

    fun isGregorianLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun toBanglaDigits(number: Int): String = toBanglaDigits(number.toString())

    fun toBanglaDigits(input: String): String {
        val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        return buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') append(map[ch - '0']) else append(ch)
            }
        }
    }

    fun toBanglaDate(epochMs: Long, timezoneId: String = "Asia/Dhaka"): BanglaDate {
        val tz = runCatching { TimeZone.getTimeZone(timezoneId) }.getOrDefault(TimeZone.getDefault())
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMs }
        return toBanglaDate(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toBanglaDate(year: Int, month1Based: Int, day: Int): BanglaDate {
        val afterBoishakh = month1Based > 4 || (month1Based == 4 && day >= 14)
        val startGregYear = if (afterBoishakh) year else year - 1
        val banglaYear = startGregYear - 593

        val utc = TimeZone.getTimeZone("UTC")
        val startCal = Calendar.getInstance(utc).apply {
            set(startGregYear, Calendar.APRIL, 14, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val targetCal = Calendar.getInstance(utc).apply {
            set(year, month1Based - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val daysElapsed = ((targetCal.timeInMillis - startCal.timeInMillis) / 86_400_000L).toInt().coerceAtLeast(0)
        val falgunDays = if (isGregorianLeapYear(startGregYear + 1)) 30 else 29
        val monthLengths = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, falgunDays, 30)

        var rem = daysElapsed
        var mIdx = 0
        while (mIdx < 11 && rem >= monthLengths[mIdx]) {
            rem -= monthLengths[mIdx]
            mIdx++
        }
        val bDay = rem + 1
        val bMonth = banglaMonths[mIdx]
        return BanglaDate(
            day = bDay,
            month = bMonth,
            year = banglaYear,
            formattedEn = "$bDay ${bMonth.nameEn} $banglaYear",
            formattedBn = "${toBanglaDigits(bDay)} ${bMonth.nameBn} ${toBanglaDigits(banglaYear)} বঙ্গাব্দ"
        )
    }

    fun gregorianDaysInMonth(year: Int, month1Based: Int): Int = when (month1Based) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isGregorianLeapYear(year)) 29 else 28
        else -> 30
    }

    /**
     * Returns 0 = Sunday .. 6 = Saturday for the 1st day of the given month.
     */
    fun firstDayOfWeekSundayBased(year: Int, month1Based: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, month1Based - 1, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun daysBetweenGregorian(
        fromYear: Int,
        fromMonth: Int,
        fromDay: Int,
        toYear: Int,
        toMonth: Int,
        toDay: Int
    ): Int {
        val utc = TimeZone.getTimeZone("UTC")
        val a = Calendar.getInstance(utc).apply {
            set(fromYear, fromMonth - 1, fromDay, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val b = Calendar.getInstance(utc).apply {
            set(toYear, toMonth - 1, toDay, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return ((b.timeInMillis - a.timeInMillis) / 86_400_000L).toInt()
    }
}
