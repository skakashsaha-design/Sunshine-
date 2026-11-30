package com.example.domain.calc

import com.example.domain.model.HijriDate
import kotlin.math.floor

/**
 * Astronomical / Kuwaiti Tabular Hijri Calendar converter.
 * Maps Gregorian dates accurately to Hijri day, month (1..12), and year with English, Arabic & Bangla labels.
 */
object HijriCalendarCalculator {

    private val monthNamesEn = listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Awwal",
        "Jumada al-Thani",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    private val monthNamesAr = listOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة"
    )

    private val monthNamesBn = listOf(
        "মহররম",
        "সফর",
        "রবিউল আউয়াল",
        "রবিউস সানি",
        "জমাদিউল আউয়াল",
        "জমাদিউস সানি",
        "রজব",
        "শাবান",
        "রমজান",
        "শাওয়াল",
        "জিলকদ",
        "জিলহজ"
    )

    fun toHijriDate(gregorianYear: Int, gregorianMonth: Int, gregorianDay: Int): HijriDate {
        val jd = gregorianToJulianDay(gregorianYear, gregorianMonth, gregorianDay)
        val l0 = jd - 1948440 + 10632
        val n = floor((l0 - 1) / 10631.0).toInt()
        val l1 = l0 - 10631 * n + 354
        val j = (floor((10985 - l1) / 5316.0).toInt() * floor((50 * l1) / 17719.0).toInt()) +
            (floor(l1 / 5670.0).toInt() * floor((43 * l1) / 15238.0).toInt())
        val l2 = l1 - (floor((30 - j) / 15.0).toInt() * floor((17719 * j) / 50.0).toInt()) -
            (floor(j / 16.0).toInt() * floor((15238 * j) / 43.0).toInt()) + 29
        val m = floor((24 * l2) / 709.0).toInt().coerceIn(1, 12)
        val d = (l2 - floor((709 * m) / 24.0).toInt()).toInt().coerceIn(1, 30)
        val y = (30 * n + j - 30).toInt().coerceAtLeast(1)

        val nameEn = monthNamesEn[m - 1]
        val nameAr = monthNamesAr[m - 1]
        val nameBn = monthNamesBn[m - 1]
        val formattedEn = "$d $nameEn $y AH"
        val formattedBn = "${BanglaCalendarCalculator.toBanglaDigits(d)} $nameBn ${BanglaCalendarCalculator.toBanglaDigits(y)} হিজরি"

        return HijriDate(
            day = d,
            monthNumber = m,
            monthNameEn = nameEn,
            monthNameAr = nameAr,
            monthNameBn = nameBn,
            year = y,
            formattedEn = formattedEn,
            formattedBn = formattedBn
        )
    }

    private fun gregorianToJulianDay(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day.toLong() +
            ((153L * m + 2L) / 5L) +
            365L * y +
            (y / 4L) -
            (y / 100L) +
            (y / 400L) -
            32045L
    }
}
