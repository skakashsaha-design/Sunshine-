package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.i18n.LocalAppStrings
import com.example.domain.model.ActivityVerdict
import com.example.domain.model.LifestyleSafetyIndex
import com.example.domain.model.LifestyleSafetyReport
import com.example.domain.model.SafetyDecisionLevel
import com.example.ui.theme.SeverityExtreme
import com.example.ui.theme.SeverityLow
import com.example.ui.theme.SeverityModerate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifestyleHealthScreen(
    report: LifestyleSafetyReport?,
    onOpenDisasterTips: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.dailySafetyHealthTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenDisasterTips) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = strings.disasterTipsTitle)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (report == null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(10.dp))
                    Text(strings.calculatingSafetyLabel)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("lifestyle_health_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(report.locationName, style = MaterialTheme.typography.labelLarge)
                                Text(report.overallReadinessLabel, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        "${strings.hydrationTargetLabel}: ${String.format(Locale.US, "%.1f", report.hydrationLitersRecommended)} L / day",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    if (report.activityVerdicts.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = strings.todaysDecisionsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                report.activityVerdicts.forEach { av ->
                                    val localizedTitle = when (av.id) {
                                        "go_outside" -> strings.shouldGoOutsideLabel
                                        "drive" -> strings.shouldDriveLabel
                                        "play_outdoors" -> strings.shouldPlayLabel
                                        else -> av.title
                                    }
                                    val localizedBadge = when (av.verdict) {
                                        SafetyDecisionLevel.GO -> strings.verdictSafeGo
                                        SafetyDecisionLevel.CAUTION -> strings.verdictCaution
                                        SafetyDecisionLevel.AVOID -> strings.verdictAvoid
                                    }
                                    ActivityVerdictCard(
                                        verdict = av.copy(title = localizedTitle, verdictLabel = localizedBadge)
                                    )
                                }
                            }
                        }
                    }

                    items(report.items, key = { it.id }) { idx ->
                        SafetyIndexCard(idx, strings.adviceLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityVerdictCard(verdict: ActivityVerdict) {
    val (accent, icon) = when (verdict.verdict) {
        SafetyDecisionLevel.GO -> SeverityLow to when (verdict.id) {
            "drive" -> Icons.Default.DirectionsCar
            "play_outdoors" -> Icons.Default.SportsSoccer
            else -> Icons.Default.DirectionsWalk
        }
        SafetyDecisionLevel.CAUTION -> SeverityModerate to Icons.Default.WarningAmber
        SafetyDecisionLevel.AVOID -> SeverityExtreme to Icons.Default.Dangerous
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.12f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verdict_card_${verdict.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.22f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = verdict.title, tint = accent)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = verdict.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent
                    ) {
                        Text(
                            text = verdict.verdictLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = verdict.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SafetyIndexCard(item: LifestyleSafetyIndex, adviceLabel: String = "Advice") {
    val accent: Color = when {
        item.isRiskHigh -> SeverityExtreme
        item.score >= 75 -> SeverityLow
        else -> SeverityModerate
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lifestyle_card_${item.id}")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = item.ratingLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (item.score / 100f).coerceIn(0f, 1f) },
                color = accent,
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
            )
            Text(item.detail, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Advice: ${item.actionTip}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
