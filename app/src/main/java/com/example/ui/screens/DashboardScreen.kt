package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EpistemicClass
import com.example.data.local.StatusEventEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.EpistemicRingChart
import com.example.ui.components.EventDetailSheet
import com.example.ui.components.EventListCard
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.TimelineBarChart
import com.example.ui.state.ResearchUiState
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberAmberSoft
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberOnPrimary
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHigh
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberTextTertiary
import com.example.ui.theme.CyberUnknown
import com.example.ui.theme.CyberVoid

@Composable
fun DashboardScreen(
    state: ResearchUiState,
    onToggleLanguage: () -> Unit,
    onNavigateToLab: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onDeleteEvent: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = state.languageCode == "ar"
    var activeFilter by remember { mutableStateOf("ALL") }
    var selectedEvent by remember { mutableStateOf<StatusEventEntity?>(null) }

    val filteredEvents by remember(state.events, activeFilter) {
        derivedStateOf {
            when (activeFilter) {
                EpistemicClass.CONFIRMED.key -> state.events.filter { it.classification == EpistemicClass.CONFIRMED.key }
                EpistemicClass.INFERRED.key -> state.events.filter { it.classification == EpistemicClass.INFERRED.key }
                EpistemicClass.UNKNOWN.key -> state.events.filter { it.classification == EpistemicClass.UNKNOWN.key }
                else -> state.events
            }
        }
    }

    val hasDemoData = remember(state.events) { state.events.any { it.isDemoData } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    color = CyberSurface
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_research_hero),
                            contentDescription = stringResource(R.string.hero_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (isArabic) {
                                            listOf(
                                                CyberVoid.copy(alpha = 0.58f),
                                                CyberVoid.copy(alpha = 0.88f),
                                                CyberVoid.copy(alpha = 0.96f)
                                            )
                                        } else {
                                            listOf(
                                                CyberVoid.copy(alpha = 0.96f),
                                                CyberVoid.copy(alpha = 0.88f),
                                                CyberVoid.copy(alpha = 0.58f)
                                            )
                                        }
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = CyberCyan.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = CyberCyan,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.hero_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyberCyan,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onToggleLanguage,
                                    shape = RoundedCornerShape(10.dp),
                                    color = CyberSurfaceHigh.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, CyberBorder),
                                    modifier = Modifier.testTag("language_toggle_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Language,
                                            contentDescription = stringResource(R.string.language_section),
                                            tint = CyberEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.lang_switch),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyberTextPrimary
                                        )
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.hero_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = CyberTextPrimary
                            )
                            Text(
                                text = stringResource(R.string.hero_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyberTextSecondary
                            )

                            if (hasDemoData) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CyberAmberSoft.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = stringResource(R.string.demo_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onNavigateToLab,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberEmerald,
                                        contentColor = CyberOnPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dashboard_new_trial_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Biotech,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_new_trial),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onNavigateToLogs,
                                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dashboard_import_log_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.UploadFile,
                                        contentDescription = null,
                                        tint = CyberCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_import_log),
                                        color = CyberCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // KPI Grid (2x2 for crisp readability on narrow and wide screens)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = stringResource(R.string.kpi_confirmed),
                            value = state.metrics.confirmedCount.toString(),
                            accent = CyberEmerald,
                            subtitle = "${pct(state.metrics.confirmedCount, state.metrics.totalEvents)}%",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = stringResource(R.string.kpi_inferred),
                            value = state.metrics.inferredCount.toString(),
                            accent = CyberAmber,
                            subtitle = "${pct(state.metrics.inferredCount, state.metrics.totalEvents)}%",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = stringResource(R.string.kpi_unknown),
                            value = state.metrics.unknownCount.toString(),
                            accent = CyberUnknown,
                            subtitle = "${pct(state.metrics.unknownCount, state.metrics.totalEvents)}%",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = stringResource(R.string.discrepancy_rate),
                            value = "${state.metrics.discrepancyRatePercent}%",
                            accent = CyberCyan,
                            subtitle = "${state.accounts.size} ${stringResource(R.string.active_accounts)}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Distribution Ring Chart
            item {
                CyberCard {
                    SectionHeader(title = stringResource(R.string.chart_distribution_title))
                    Spacer(modifier = Modifier.height(14.dp))
                    EpistemicRingChart(metrics = state.metrics)
                }
            }

            // Timeline Activity Bar Chart
            item {
                CyberCard {
                    SectionHeader(title = stringResource(R.string.chart_timeline_title))
                    Spacer(modifier = Modifier.height(14.dp))
                    TimelineBarChart(buckets = state.metrics.hourlyBuckets)
                }
            }

            // Epistemic Boundary Notice
            item {
                CyberCard(
                    containerColor = CyberSurfaceHigh,
                    borderColor = CyberAmber.copy(alpha = 0.35f)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = CyberAmber,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.epistemic_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberAmber
                            )
                            Text(
                                text = stringResource(R.string.epistemic_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberTextSecondary
                            )
                        }
                    }
                }
            }

            // Recent Events Filter Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.recent_events),
                        trailing = {
                            Text(
                                text = "${filteredEvents.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberCyan
                            )
                        }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filters = listOf(
                            "ALL" to stringResource(R.string.filter_all),
                            EpistemicClass.CONFIRMED.key to stringResource(R.string.kpi_confirmed),
                            EpistemicClass.INFERRED.key to stringResource(R.string.kpi_inferred),
                            EpistemicClass.UNKNOWN.key to stringResource(R.string.kpi_unknown)
                        )
                        filters.forEach { (key, label) ->
                            val selected = activeFilter == key
                            FilterChip(
                                selected = selected,
                                onClick = { activeFilter = key },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = CyberCyan,
                                    containerColor = CyberSurface,
                                    labelColor = CyberTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = CyberBorder,
                                    selectedBorderColor = CyberCyan
                                ),
                                modifier = Modifier.testTag("dashboard_filter_$key")
                            )
                        }
                    }
                }
            }

            if (filteredEvents.isEmpty()) {
                item {
                    CyberCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = CyberTextTertiary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_events_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberTextPrimary
                            )
                            Text(
                                text = stringResource(R.string.empty_events_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberTextSecondary
                            )
                        }
                    }
                }
            } else {
                items(filteredEvents.take(12), key = { it.id }) { event ->
                    EventListCard(
                        event = event,
                        isArabic = isArabic,
                        onClick = { selectedEvent = event }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    selectedEvent?.let { ev ->
        EventDetailSheet(
            event = ev,
            isArabic = isArabic,
            onDismiss = { selectedEvent = null },
            onDelete = onDeleteEvent
        )
    }
}

private fun pct(part: Int, total: Int): Int = if (total > 0) ((part * 100f) / total).toInt() else 0
