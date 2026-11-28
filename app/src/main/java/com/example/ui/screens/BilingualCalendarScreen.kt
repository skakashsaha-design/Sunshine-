package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarEventsDataset
import com.example.domain.calc.BanglaCalendarCalculator
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.theme.SeverityLow
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BilingualCalendarScreen(
    activeLocation: SavedLocation?,
    prefs: UserPreferences,
    onUpdateCategories: (Set<CalendarEventCategory>) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isBn = prefs.language == AppLanguage.BENGALI

    val tz = remember(activeLocation?.timezoneId) {
        runCatching { TimeZone.getTimeZone(activeLocation?.timezoneId ?: "Asia/Dhaka") }.getOrDefault(TimeZone.getDefault())
    }
    val todayCal = remember(tz) { Calendar.getInstance(tz) }
    val todayY = todayCal.get(Calendar.YEAR)
    val todayM = todayCal.get(Calendar.MONTH) + 1
    val todayD = todayCal.get(Calendar.DAY_OF_MONTH)
    val todayBangla = remember(todayY, todayM, todayD) {
        BanglaCalendarCalculator.toBanglaDate(todayY, todayM, todayD)
    }

    var viewYear by remember { mutableIntStateOf(todayY) }
    var viewMonth by remember { mutableIntStateOf(todayM) }
    var selectedDay by remember { mutableIntStateOf(todayD) }

    val enabledCats = prefs.enabledCalendarCategories
    val yearEvents = remember(viewYear, todayY, todayM, todayD, enabledCats) {
        CalendarEventsDataset.eventsForYear(viewYear, todayY, todayM, todayD, enabledCats)
    }
    val monthEvents = remember(yearEvents, viewMonth) {
        yearEvents.filter { it.gregorianMonth == viewMonth }
    }
    val upcomingEvents = remember(todayY, todayM, todayD, enabledCats, activeLocation?.countryCode) {
        CalendarEventsDataset.upcomingEvents(todayY, todayM, todayD, enabledCats, activeLocation?.countryCode)
    }

    val daysInMonth = remember(viewYear, viewMonth) {
        BanglaCalendarCalculator.gregorianDaysInMonth(viewYear, viewMonth)
    }
    val firstDayOffset = remember(viewYear, viewMonth) {
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(viewYear, viewMonth - 1, 1, 12, 0, 0)
        }
        // Sun = 0 .. Sat = 6
        c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    val monthCells = remember(viewYear, viewMonth, monthEvents, todayY, todayM, todayD) {
        buildList {
            for (d in 1..daysInMonth) {
                val bDate = BanglaCalendarCalculator.toBanglaDate(viewYear, viewMonth, d)
                val dayEv = monthEvents.filter { it.gregorianDay == d }
                add(
                    CalendarDayCell(
                        gregorianYear = viewYear,
                        gregorianMonth = viewMonth,
                        gregorianDay = d,
                        banglaDate = bDate,
                        isCurrentMonth = true,
                        isToday = (viewYear == todayY && viewMonth == todayM && d == todayD),
                        events = dayEv
                    )
                )
            }
        }
    }

    val firstCellBangla = monthCells.first().banglaDate
    val lastCellBangla = monthCells.last().banglaDate
    val banglaSpanEn = if (firstCellBangla.month.index == lastCellBangla.month.index) {
        "${firstCellBangla.month.nameEn} ${firstCellBangla.year}"
    } else {
        "${firstCellBangla.month.nameEn} – ${lastCellBangla.month.nameEn} ${lastCellBangla.year}"
    }
    val banglaSpanBn = if (firstCellBangla.month.index == lastCellBangla.month.index) {
        "${firstCellBangla.month.nameBn} ${BanglaCalendarCalculator.toBanglaDigits(firstCellBangla.year)}"
    } else {
        "${firstCellBangla.month.nameBn} – ${lastCellBangla.month.nameBn} ${BanglaCalendarCalculator.toBanglaDigits(lastCellBangla.year)}"
    }

    val selectedCell = monthCells.getOrNull((selectedDay - 1).coerceIn(0, monthCells.lastIndex)) ?: monthCells.first()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.calendarTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("bilingual_calendar_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Today Dual-Calendar Hero Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth().testTag("calendar_today_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.todayLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isBn) "${todayBangla.month.seasonBn} ঋতু" else "${todayBangla.month.seasonEn} Season",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(
                                text = "${BanglaCalendarCalculator.englishMonthName(todayM)} $todayD, $todayY",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn) todayBangla.formattedBn else "${todayBangla.formattedEn} (${todayBangla.formattedBn})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Month Selector + Dual Calendar Grid
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (viewMonth == 1) {
                                            viewMonth = 12; viewYear--
                                        } else {
                                            viewMonth--
                                        }
                                        selectedDay = 1
                                    },
                                    modifier = Modifier.size(48.dp).testTag("calendar_prev_month")
                                ) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month")
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${BanglaCalendarCalculator.englishMonthName(viewMonth)} $viewYear · ${BanglaCalendarCalculator.englishMonthNameBn(viewMonth)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isBn) "$banglaSpanBn বঙ্গাব্দ" else "$banglaSpanEn · $banglaSpanBn",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (viewMonth == 12) {
                                            viewMonth = 1; viewYear++
                                        } else {
                                            viewMonth++
                                        }
                                        selectedDay = 1
                                    },
                                    modifier = Modifier.size(48.dp).testTag("calendar_next_month")
                                ) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Next Month")
                                }
                            }

                            // Weekday Headers (Sun..Sat)
                            val dayHeaders = if (isBn) {
                                listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
                            } else {
                                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                dayHeaders.forEach { dLabel ->
                                    Text(
                                        text = dLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            val totalSlots = firstDayOffset + monthCells.size
                            val rows = (totalSlots + 6) / 7
                            for (r in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (c in 0 until 7) {
                                        val idx = r * 7 + c - firstDayOffset
                                        if (idx in monthCells.indices) {
                                            val cell = monthCells[idx]
                                            val isSelected = cell.gregorianDay == selectedDay
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(52.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                            cell.isToday -> SeverityLow.copy(alpha = 0.18f)
                                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                                        }
                                                    )
                                                    .then(
                                                        if (cell.isToday) {
                                                            Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                                        } else Modifier
                                                    )
                                                    .clickable { selectedDay = cell.gregorianDay },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = cell.gregorianDay.toString(),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                    Text(
                                                        text = BanglaCalendarCalculator.toBanglaDigits(cell.banglaDate.day),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    if (cell.events.isNotEmpty()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.tertiary)
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f).height(52.dp))
                                        }
                                    }
                                }
                            }

                            // Selected Day Inspection Strip
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${BanglaCalendarCalculator.englishMonthName(selectedCell.gregorianMonth)} ${selectedCell.gregorianDay}, ${selectedCell.gregorianYear}  ⇄  ${selectedCell.banglaDate.formattedBn} (${selectedCell.banglaDate.formattedEn})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                selectedCell.events.forEach { ev ->
                                    Text(
                                        text = "${ev.themeEmoji} ${if (isBn) ev.titleBn else ev.titleEn} — ${if (isBn) ev.noteBn else ev.noteEn}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Region-Aware Configurable Event Categories
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.eventCategoriesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalendarEventCategory.entries.forEach { cat ->
                                    val enabled = cat in enabledCats
                                    FilterChip(
                                        selected = enabled,
                                        onClick = {
                                            val next = if (enabled) enabledCats - cat else enabledCats + cat
                                            onUpdateCategories(next)
                                        },
                                        label = { Text(if (isBn) cat.labelBn else cat.labelEn) },
                                        modifier = Modifier.testTag("calendar_cat_${cat.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Upcoming Events & Countdowns
                item {
                    Text(
                        text = strings.upcomingEventsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(upcomingEvents.take(16), key = { it.id }) { ev ->
                    val countdownLabel = when {
                        ev.isToday -> if (isBn) "আজ" else "Today"
                        ev.daysUntil == 1 -> if (isBn) "আগামীকাল" else "Tomorrow"
                        else -> if (isBn) "${BanglaCalendarCalculator.toBanglaDigits(ev.daysUntil)} দিন বাকি" else "In ${ev.daysUntil} days"
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().testTag("calendar_event_${ev.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ev.themeEmoji, style = MaterialTheme.typography.headlineMedium)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isBn) ev.titleBn else ev.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${BanglaCalendarCalculator.englishMonthName(ev.gregorianMonth)} ${ev.gregorianDay}, ${ev.gregorianYear} · ${ev.banglaDate.formattedBn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isBn) ev.noteBn else ev.noteEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (ev.isToday) SeverityLow.copy(alpha = 0.2f) else MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = countdownLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
