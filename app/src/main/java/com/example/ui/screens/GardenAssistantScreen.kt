package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import com.example.domain.calc.BanglaCalendarCalculator
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.*
import com.example.ui.theme.SeverityHigh
import com.example.ui.theme.SeverityLow
import com.example.ui.theme.SeverityModerate
import com.example.ui.theme.SkyAmber
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GardenAssistantScreen(
    advice: GardenWeatherAdvice?,
    prefs: UserPreferences,
    onUpdateReminders: (watering: Boolean, planting: Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isBn = prefs.language == AppLanguage.BENGALI
    var selectedCategory by remember { mutableStateOf<PlantCategory?>(null) }
    var selectedRegion by remember { mutableStateOf(PlantRegion.ALL) }
    var searchInput by remember { mutableStateOf("") }
    var activeSearchQuery by remember { mutableStateOf("") }
    var peakOnly by remember { mutableStateOf(false) }
    var expandedPlantId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.gardenTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (advice == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val effectiveQuery = activeSearchQuery.ifBlank { searchInput }.trim()
        val filteredPlants = remember(advice.recommendedPlants, selectedCategory, selectedRegion, effectiveQuery, peakOnly) {
            advice.recommendedPlants.filter { rec ->
                val p = rec.profile
                val matchesCat = selectedCategory == null || p.category == selectedCategory
                val matchesRegion = selectedRegion == PlantRegion.ALL || selectedRegion in p.regions
                val matchesPeak = !peakOnly || rec.isPeakSeason
                val matchesQuery = effectiveQuery.isBlank() ||
                    p.nameEn.contains(effectiveQuery, ignoreCase = true) ||
                    p.nameBn.contains(effectiveQuery, ignoreCase = true) ||
                    p.category.labelEn.contains(effectiveQuery, ignoreCase = true) ||
                    p.basicCareEn.contains(effectiveQuery, ignoreCase = true) ||
                    p.regions.any { it.labelEn.contains(effectiveQuery, ignoreCase = true) }
                matchesCat && matchesRegion && matchesPeak && matchesQuery
            }
        }

        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("garden_screen_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${advice.locationName} · ${if (isBn) advice.climateBand.labelBn else advice.climateBand.labelEn}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.gardenSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Heat / Cold / Frost Alert Banner
                val warningText = if (isBn) advice.heatColdWarningBn else advice.heatColdWarningEn
                if (!warningText.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.fillMaxWidth().testTag("garden_heat_cold_warning")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Thermostat, contentDescription = "Temperature stress warning")
                                Text(warningText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Rain-Aware Watering Suggestion Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (advice.skipWateringForRain) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        contentColor = if (advice.skipWateringForRain) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().testTag("garden_watering_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(strings.wateringAdviceTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (advice.skipWateringForRain) SeverityLow.copy(alpha = 0.2f) else SkyAmber.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = if (advice.skipWateringForRain) {
                                            if (isBn) "বৃষ্টিতে সেচ স্থগিত" else "Rain Hold"
                                        } else {
                                            "${String.format(Locale.US, "%.1f", advice.rainNext48hMm)} mm / 48h"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isBn) advice.wateringSummaryBn else advice.wateringSummaryEn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            HorizontalDivider()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WbSunny, contentDescription = null, tint = SkyAmber, modifier = Modifier.size(18.dp))
                                Text(strings.sunlightCareTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = if (isBn) advice.sunlightSummaryBn else advice.sunlightSummaryEn,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Seed Germination & Transplanting Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(strings.seedGerminationTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = if (isBn) advice.germinationNoteBn else advice.germinationNoteEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Park, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(strings.transplantingTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = if (isBn) advice.transplantingNoteBn else advice.transplantingNoteEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Reminders Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.wateringReminderLabel, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Switch(
                                    checked = prefs.gardenWateringReminderEnabled,
                                    onCheckedChange = { onUpdateReminders(it, prefs.gardenPlantingReminderEnabled) },
                                    modifier = Modifier.testTag("garden_watering_reminder_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.plantingReminderLabel, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Switch(
                                    checked = prefs.gardenPlantingReminderEnabled,
                                    onCheckedChange = { onUpdateReminders(prefs.gardenWateringReminderEnabled, it) },
                                    modifier = Modifier.testTag("garden_planting_reminder_switch")
                                )
                            }
                            OutlinedButton(
                                onClick = onSendTestReminder,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.gardenTestNotifyButton)
                            }
                        }
                    }
                }

                // "What Can I Plant Now?" Header + Category Chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.whatCanIPlantNowTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            FilterChip(
                                selected = peakOnly,
                                onClick = { peakOnly = !peakOnly },
                                label = { Text(if (isBn) "সেরা মৌসুম" else "Best Now") },
                                modifier = Modifier.testTag("garden_peak_only_chip")
                            )
                        }

                        if (prefs.personalKeys.plantDbProviderUrl.isNotBlank()) {
                            Text(
                                text = "External Plant DB: ${prefs.personalKeys.plantDbProviderUrl}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchInput,
                                onValueChange = {
                                    searchInput = it
                                    activeSearchQuery = it
                                },
                                label = {
                                    Text(if (isBn) "গাছ, ফল, সবজি বা অঞ্চল খুঁজুন..." else "Search plants, regions, decoration...")
                                },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchInput.isNotEmpty()) {
                                        IconButton(onClick = {
                                            searchInput = ""
                                            activeSearchQuery = ""
                                        }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("garden_search_input")
                            )
                            Button(
                                onClick = { activeSearchQuery = searchInput.trim() },
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("garden_search_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isBn) "খুঁজুন" else "Search")
                            }
                        }

                        LazyRow(
                            modifier = Modifier.testTag("garden_regions_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(PlantRegion.entries) { reg ->
                                FilterChip(
                                    selected = selectedRegion == reg,
                                    onClick = { selectedRegion = reg },
                                    label = { Text(if (isBn) reg.labelBn else reg.labelEn) },
                                    modifier = Modifier.testTag("garden_region_chip_${reg.name.lowercase()}")
                                )
                            }
                        }

                        LazyRow(
                            modifier = Modifier.testTag("garden_categories_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text(if (isBn) "সবগুলো" else "All") },
                                    modifier = Modifier.testTag("garden_cat_all")
                                )
                            }
                            items(PlantCategory.entries) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(if (isBn) cat.labelBn else cat.labelEn) },
                                    modifier = Modifier.testTag("garden_cat_${cat.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                items(filteredPlants, key = { it.profile.id }) { rec ->
                    val plant = rec.profile
                    val expanded = expandedPlantId == plant.id
                    val scoreColor = when {
                        rec.suitabilityScore >= 75 -> SeverityLow
                        rec.suitabilityScore >= 50 -> SeverityModerate
                        else -> SeverityHigh
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { expandedPlantId = if (expanded) null else plant.id }
                            .testTag("plant_card_${plant.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${plant.nameEn} · ${plant.nameBn}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val regionBadges = plant.regions.joinToString(", ") { if (isBn) it.labelBn else it.labelEn }
                                    Text(
                                        text = "${if (isBn) plant.category.labelBn else plant.category.labelEn} · $regionBadges · ${if (isBn) rec.matchReasonBn else rec.matchReasonEn}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = scoreColor.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = if (isBn) "${BanglaCalendarCalculator.toBanglaDigits(rec.suitabilityScore)}%" else "${rec.suitabilityScore}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${strings.plantingPeriodLabel}: ${if (isBn) plant.plantingPeriodBn else plant.plantingPeriodEn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = "${strings.sunlightNeedsLabel}: ${if (isBn) plant.sunlightBn else plant.sunlightEn} · ${strings.waterNeedsLabel}: ${if (isBn) plant.waterNeedsBn else plant.waterNeedsEn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            AnimatedVisibility(visible = expanded) {
                                Column(
                                    modifier = Modifier.padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    HorizontalDivider()
                                    Text(
                                        text = "• ${strings.seedGerminationTitle}: ${if (isBn) plant.germinationTipBn else plant.germinationTipEn}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• ${strings.transplantingTitle}: ${if (isBn) plant.transplantTipBn else plant.transplantTipEn}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• ${if (isBn) "পরিচর্যা: ${plant.basicCareBn}" else "Care: ${plant.basicCareEn}"}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                // Organic Fertilizer Making Recipes
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.organicFertilizerTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        com.example.data.local.PlantCatalogDataset.organicFertilizerRecipes.forEach { recipe ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth().testTag("fertilizer_card_${recipe.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (isBn) recipe.titleBn else recipe.titleEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = recipe.nutrientFocus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isBn) recipe.stepsBn else recipe.stepsEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Top Gardening Tips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.topGardeningTipsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        com.example.data.local.PlantCatalogDataset.topGardeningTips.forEach { tip ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.fillMaxWidth().testTag("garden_tip_${tip.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "🌱 " + (if (isBn) tip.titleBn else tip.titleEn),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isBn) tip.detailBn else tip.detailEn,
                                        style = MaterialTheme.typography.bodySmall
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
