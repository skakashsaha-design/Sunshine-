package com.example.domain.model

data class BanglaMonthInfo(
    val index: Int, // 1..12
    val nameEn: String,
    val nameBn: String,
    val seasonEn: String,
    val seasonBn: String
)

data class BanglaDate(
    val day: Int,
    val month: BanglaMonthInfo,
    val year: Int,
    val formattedEn: String,
    val formattedBn: String
)

data class CalendarEventItem(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val category: CalendarEventCategory,
    val gregorianYear: Int,
    val gregorianMonth: Int, // 1..12
    val gregorianDay: Int,
    val banglaDate: BanglaDate,
    val themeEmoji: String,
    val noteEn: String,
    val noteBn: String,
    val daysUntil: Int,
    val isToday: Boolean
)

data class CalendarDayCell(
    val gregorianYear: Int,
    val gregorianMonth: Int, // 1..12
    val gregorianDay: Int,
    val banglaDate: BanglaDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val events: List<CalendarEventItem>
)
