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
import com.example.domain.calc.HijriCalendarCalculator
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
    onBack: () -> Unit,
    onAddCustomEvent: (CustomCalendarEvent) -> Unit = {},
    onDeleteCustomEvent: (String) -> Unit = {},
    onToggleEventReminder: (CalendarEventItem, Boolean) -> Unit = { _, _ -> },
    onPlanEventWeather: (String) -> Unit = {},
    extraPublicHolidays: List<CalendarEventItem> = emptyList(),
    isRefreshing: Boolean = false,
    onRefreshEvents: (Int) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val isBn = prefs.language == AppLanguage.BENGALI

    val tz = remember(activeLocation?.timezoneId) {
        runCatching { TimeZone.getTimeZone(activeLocation?.timezoneId ?: "Asia/Dhaka") }.getOrDefault(TimeZone.getDefault())
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    var refreshBanner by remember { mutableStateOf<String?>(null) }

    val todayCal = remember(tz, refreshTick) { Calendar.getInstance(tz) }
    val todayY = todayCal.get(Calendar.YEAR)
    val todayM = todayCal.get(Calendar.MONTH) + 1
    val todayD = todayCal.get(Calendar.DAY_OF_MONTH)
    val todayBangla = remember(todayY, todayM, todayD) {
        BanglaCalendarCalculator.toBanglaDate(todayY, todayM, todayD)
    }
    val todayHijri = remember(todayY, todayM, todayD) {
        HijriCalendarCalculator.toHijriDate(todayY, todayM, todayD)
    }

    var viewYear by remember { mutableIntStateOf(todayY) }
    var viewMonth by remember { mutableIntStateOf(todayM) }
    var selectedDay by remember { mutableIntStateOf(todayD) }
    var showAddEventDialog by remember { mutableStateOf(false) }

    var customTitle by remember { mutableStateOf("") }
    var customNote by remember { mutableStateOf("") }
    var customEmoji by remember { mutableStateOf("📌") }

    val enabledCats = prefs.enabledCalendarCategories

    val customEventItemsForView = remember(prefs.customCalendarEvents, viewYear, todayY, todayM, todayD) {
        prefs.customCalendarEvents.mapNotNull { ce ->
            if (ce.year != viewYear) return@mapNotNull null
            val daysUntil = daysBetweenGregorian(todayY, todayM, todayD, ce.year, ce.month, ce.day)
            CalendarEventItem(
                id = ce.id,
                titleEn = ce.title,
                titleBn = ce.title,
                gregorianYear = ce.year,
                gregorianMonth = ce.month,
                gregorianDay = ce.day,
                banglaDate = BanglaCalendarCalculator.toBanglaDate(ce.year, ce.month, ce.day),
                category = CalendarEventCategory.INTERNATIONAL,
                daysUntil = daysUntil,
                isToday = daysUntil == 0,
                themeEmoji = ce.emoji.ifBlank { "📌" },
                noteEn = ce.note.ifBlank { "Personal Event" },
                noteBn = ce.note.ifBlank { "ব্যক্তিগত ইভেন্ট" }
            )
        }
    }

    val yearEvents = remember(viewYear, todayY, todayM, todayD, enabledCats, customEventItemsForView, extraPublicHolidays, refreshTick) {
        val baseYearEvents = CalendarEventsDataset.eventsForYear(viewYear, todayY, todayM, todayD, enabledCats)
        val extraForViewYear = extraPublicHolidays.filter { it.gregorianYear == viewYear }
        val merged = CalendarEventsDataset.mergeWithPublicHolidays(baseYearEvents, extraForViewYear, enabledCats)
        (merged + customEventItemsForView)
            .sortedWith(compareBy({ it.gregorianMonth }, { it.gregorianDay }, { it.titleEn }))
    }
    val monthEvents = remember(yearEvents, viewMonth) {
        yearEvents.filter { it.gregorianMonth == viewMonth }
    }
    val upcomingCustomEvents = remember(prefs.customCalendarEvents, todayY, todayM, todayD, refreshTick) {
        prefs.customCalendarEvents.mapNotNull { ce ->
            val daysUntil = daysBetweenGregorian(todayY, todayM, todayD, ce.year, ce.month, ce.day)
            if (daysUntil < 0) return@mapNotNull null
            CalendarEventItem(
                id = ce.id,
                titleEn = ce.title,
                titleBn = ce.title,
                gregorianYear = ce.year,
                gregorianMonth = ce.month,
                gregorianDay = ce.day,
                banglaDate = BanglaCalendarCalculator.toBanglaDate(ce.year, ce.month, ce.day),
                hijriDate = HijriCalendarCalculator.toHijriDate(ce.year, ce.month, ce.day),
                category = CalendarEventCategory.INTERNATIONAL,
                daysUntil = daysUntil,
                isToday = daysUntil == 0,
                themeEmoji = ce.emoji.ifBlank { "📌" },
                noteEn = ce.note.ifBlank { "Personal Event" },
                noteBn = ce.note.ifBlank { "ব্যক্তিগত ইভেন্ট" }
            )
        }
    }
    val allUpcomingEvents = remember(todayY, todayM, todayD, enabledCats, activeLocation?.countryCode, upcomingCustomEvents, extraPublicHolidays, refreshTick) {
        (CalendarEventsDataset.upcomingEvents(todayY, todayM, todayD, enabledCats, activeLocation?.countryCode, extraPublicHolidays) + upcomingCustomEvents)
            .sortedBy { it.daysUntil }
    }

    val daysInMonth = remember(viewYear, viewMonth) {
        BanglaCalendarCalculator.gregorianDaysInMonth(viewYear, viewMonth)
    }
    val firstDayOffset = remember(viewYear, viewMonth) {
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(viewYear, viewMonth - 1, 1, 12, 0, 0)
        }
        c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    val monthCells = remember(viewYear, viewMonth, monthEvents, todayY, todayM, todayD) {
        buildList {
            for (d in 1..daysInMonth) {
                val bDate = BanglaCalendarCalculator.toBanglaDate(viewYear, viewMonth, d)
                val hDate = HijriCalendarCalculator.toHijriDate(viewYear, viewMonth, d)
                val dayEv = monthEvents.filter { it.gregorianDay == d }
                add(
                    CalendarDayCell(
                        gregorianYear = viewYear,
                        gregorianMonth = viewMonth,
                        gregorianDay = d,
                        banglaDate = bDate,
                        hijriDate = hDate,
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

    if (showAddEventDialog) {
        val emojiChoices = listOf("📌", "🎂", "🪔", "🎉", "✈️", "🌿", "🕌")
        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            title = { Text(strings.addEventButton) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${BanglaCalendarCalculator.englishMonthName(viewMonth)} $selectedDay, $viewYear (${selectedCell.banglaDate.formattedEn})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(emojiChoices) { em ->
                            FilterChip(
                                selected = customEmoji == em,
                                onClick = { customEmoji = em },
                                label = { Text(em) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Event Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("calendar_custom_title_input")
                    )
                    OutlinedTextField(
                        value = customNote,
                        onValueChange = { customNote = it },
                        label = { Text("Note / Plan Details (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customTitle.isNotBlank()) {
                            onAddCustomEvent(
                                CustomCalendarEvent(
                                    id = "custom_${System.currentTimeMillis()}",
                                    title = customTitle.trim(),
                                    year = viewYear,
                                    month = viewMonth,
                                    day = selectedDay,
                                    note = customNote.trim(),
                                    emoji = customEmoji
                                )
                            )
                            customTitle = ""
                            customNote = ""
                            showAddEventDialog = false
                        }
                    },
                    modifier = Modifier.testTag("calendar_save_custom_event_btn")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEventDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.calendarTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val now = Calendar.getInstance(tz)
                            viewYear = now.get(Calendar.YEAR)
                            viewMonth = now.get(Calendar.MONTH) + 1
                            selectedDay = now.get(Calendar.DAY_OF_MONTH)
                            refreshTick++
                            onRefreshEvents(viewYear)
                            refreshBanner = if (isBn) {
                                "${allUpcomingEvents.size}টি ইভেন্ট ও সরকারি ছুটি রিফ্রেশ করা হয়েছে"
                            } else {
                                "${allUpcomingEvents.size} events & public holidays refreshed"
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("calendar_refresh_btn")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = strings.refreshLabel)
                        }
                    }
                    IconButton(
                        onClick = { showAddEventDialog = true },
                        modifier = Modifier.size(48.dp).testTag("calendar_add_event_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = strings.addEventButton)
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
                if (!refreshBanner.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(refreshBanner!!, style = MaterialTheme.typography.labelLarge)
                                TextButton(onClick = { refreshBanner = null }) { Text("OK") }
                            }
                        }
                    }
                }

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
                            Text(
                                text = if (isBn) {
                                    "হিজরি: ${todayHijri.formattedBn} (${todayHijri.monthNameAr})"
                                } else {
                                    "Hijri: ${todayHijri.formattedEn} · ${todayHijri.monthNameAr}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.testTag("calendar_hijri_display")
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

                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = buildString {
                                            append("${BanglaCalendarCalculator.englishMonthName(selectedCell.gregorianMonth)} ${selectedCell.gregorianDay}, ${selectedCell.gregorianYear}  ⇄  ${selectedCell.banglaDate.formattedBn}")
                                            selectedCell.hijriDate?.let { hd ->
                                                append("  ·  ${if (isBn) hd.formattedBn else hd.formattedEn}")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { showAddEventDialog = true }) {
                                        Text("+ Event")
                                    }
                                }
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

                // All Events & Countdowns (no truncation)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.upcomingEventsTitle} (${allUpcomingEvents.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { showAddEventDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addEventButton)
                        }
                    }
                }

                items(allUpcomingEvents, key = { it.id }) { ev ->
                    val isReminderOn = ev.id in prefs.calendarEventReminderIds
                    val isCustom = ev.id.startsWith("custom_")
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
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                        text = buildString {
                                            append("${BanglaCalendarCalculator.englishMonthName(ev.gregorianMonth)} ${ev.gregorianDay}, ${ev.gregorianYear} · ${ev.banglaDate.formattedBn}")
                                            ev.hijriDate?.let { hd ->
                                                append(" · ${if (isBn) hd.formattedBn else hd.formattedEn}")
                                            }
                                        },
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        val iso = String.format(java.util.Locale.US, "%04d-%02d-%02d", ev.gregorianYear, ev.gregorianMonth, ev.gregorianDay)
                                        onPlanEventWeather(iso)
                                    },
                                    modifier = Modifier.testTag("calendar_plan_${ev.id}")
                                ) {
                                    Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.planEventButton)
                                }
                                if (isCustom) {
                                    IconButton(
                                        onClick = { onDeleteCustomEvent(ev.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete custom event")
                                    }
                                }
                                IconToggleButton(
                                    checked = isReminderOn,
                                    onCheckedChange = { onToggleEventReminder(ev, it) },
                                    modifier = Modifier.size(48.dp).testTag("calendar_reminder_${ev.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isReminderOn) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                        contentDescription = strings.reminderLabel,
                                        tint = if (isReminderOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun daysBetweenGregorian(
    y1: Int, m1: Int, d1: Int,
    y2: Int, m2: Int, d2: Int
): Int {
    val c1 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(y1, m1 - 1, d1, 12, 0, 0)
    }
    val c2 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(y2, m2 - 1, d2, 12, 0, 0)
    }
    val diffMs = c2.timeInMillis - c1.timeInMillis
    return (diffMs / (24L * 3600L * 1000L)).toInt()
}
