package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EpistemicClass
import com.example.data.local.StatusEventEntity
import com.example.domain.ImportResult
import com.example.domain.LogCodec
import com.example.ui.components.CyberCard
import com.example.ui.components.EventDetailSheet
import com.example.ui.components.EventListCard
import com.example.ui.components.SectionHeader
import com.example.ui.state.ResearchUiState
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberOnPrimary
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun LogsScreen(
    state: ResearchUiState,
    onUpdateCorrelationWindow: (Int) -> Unit,
    onRerunEngine: () -> Unit,
    onImportRaw: (String, (ImportResult) -> Unit) -> Unit,
    onBuildExportJson: () -> String,
    onDeleteEvent: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isArabic = state.languageCode == "ar"

    var searchQuery by remember { mutableStateOf("") }
    var filterKey by remember { mutableStateOf("ALL") }
    var showPasteDialog by remember { mutableStateOf(false) }
    var selectedEvent by remember { mutableStateOf<StatusEventEntity?>(null) }
    var sliderSec by remember(state.correlationWindowSec) { mutableFloatStateOf(state.correlationWindowSec.toFloat()) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
                if (raw.isBlank()) {
                    onShowMessage(context.getString(R.string.import_error_empty))
                } else {
                    onImportRaw(raw) { result ->
                        val msg = when {
                            result.events.isEmpty() -> result.errorMessage ?: context.getString(R.string.import_error_empty)
                            result.skippedCount > 0 -> context.getString(R.string.import_partial_fmt, result.events.size, result.skippedCount)
                            else -> context.getString(R.string.import_success_fmt, result.events.size)
                        }
                        onShowMessage(msg)
                    }
                }
            } catch (e: Exception) {
                onShowMessage(e.localizedMessage ?: context.getString(R.string.error_generic))
            }
        }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = onBuildExportJson()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(json)
                }
                onShowMessage(context.getString(R.string.export_success_msg))
            } catch (e: Exception) {
                onShowMessage(e.localizedMessage ?: context.getString(R.string.error_generic))
            }
        }
    }

    val filteredEvents by remember(state.events, searchQuery, filterKey) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            state.events.filter { ev ->
                val matchesClass = filterKey == "ALL" || ev.classification == filterKey
                val matchesSearch = q.isEmpty() ||
                    ev.postCode.lowercase().contains(q) ||
                    ev.viewerHash.lowercase().contains(q) ||
                    (ev.viewerDisplayLabel?.lowercase()?.contains(q) == true) ||
                    ev.notes.lowercase().contains(q) ||
                    ev.reasoningAr.lowercase().contains(q) ||
                    ev.reasoningEn.lowercase().contains(q)
                matchesClass && matchesSearch
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.logs_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CyberTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.logs_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberTextSecondary
                    )
                }
            }

            // Import & Export Action Card
            item {
                CyberCard {
                    Button(
                        onClick = {
                            openDocLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberEmerald,
                            contentColor = CyberOnPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("import_saf_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.import_saf_btn))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPasteDialog = true },
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("paste_log_button")
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.paste_log_btn),
                                color = CyberCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                createDocLauncher.launch("status_privacy_lab_export.json")
                            },
                            border = BorderStroke(1.dp, CyberBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = CyberTextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.export_json_btn),
                                color = CyberTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Correlation Engine Tuning Card
            item {
                CyberCard(borderColor = CyberCyan.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.correlation_window_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberTextPrimary
                            )
                        }
                        Text(
                            text = if (sliderSec < 120f) {
                                stringResource(R.string.seconds_fmt, sliderSec.roundToInt())
                            } else {
                                stringResource(R.string.minutes_fmt, (sliderSec / 60f).roundToInt())
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan
                        )
                    }
                    Slider(
                        value = sliderSec,
                        onValueChange = { sliderSec = it },
                        onValueChangeFinished = {
                            onUpdateCorrelationWindow(sliderSec.roundToInt())
                        },
                        valueRange = 30f..1800f,
                        steps = 11,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberCyan,
                            activeTrackColor = CyberCyan
                        ),
                        modifier = Modifier.testTag("correlation_window_slider")
                    )
                    OutlinedButton(
                        onClick = onRerunEngine,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("rerun_engine_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.rerun_engine_btn), color = CyberCyan)
                    }
                }
            }

            // Search & Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CyberTextSecondary) },
                        placeholder = { Text(stringResource(R.string.search_logs_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_logs_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to stringResource(R.string.filter_all),
                            EpistemicClass.CONFIRMED.key to stringResource(R.string.kpi_confirmed),
                            EpistemicClass.INFERRED.key to stringResource(R.string.kpi_inferred),
                            EpistemicClass.UNKNOWN.key to stringResource(R.string.kpi_unknown)
                        ).forEach { (k, label) ->
                            val selected = filterKey == k
                            FilterChip(
                                selected = selected,
                                onClick = { filterKey = k },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = CyberCyan
                                )
                            )
                        }
                    }
                    SectionHeader(
                        title = stringResource(R.string.recent_events),
                        trailing = {
                            Text(
                                text = "${filteredEvents.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberEmerald
                            )
                        }
                    )
                }
            }

            items(filteredEvents, key = { it.id }) { event ->
                EventListCard(
                    event = event,
                    isArabic = isArabic,
                    onClick = { selectedEvent = event }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showPasteDialog) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            containerColor = CyberSurface,
            title = { Text(stringResource(R.string.paste_dialog_title), color = CyberTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { text = LogCodec.SAMPLE_JSON_TEMPLATE }) {
                            Text("JSON", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(onClick = { text = LogCodec.SAMPLE_CSV_TEMPLATE }) {
                            Text("CSV", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        minLines = 6,
                        maxLines = 10,
                        textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth().testTag("paste_log_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportRaw(text) { result ->
                            val msg = when {
                                result.events.isEmpty() -> result.errorMessage ?: context.getString(R.string.import_error_empty)
                                result.skippedCount > 0 -> context.getString(R.string.import_partial_fmt, result.events.size, result.skippedCount)
                                else -> context.getString(R.string.import_success_fmt, result.events.size)
                            }
                            onShowMessage(msg)
                        }
                        showPasteDialog = false
                    },
                    enabled = text.isNotBlank()
                ) {
                    Text(stringResource(R.string.analyze_and_import))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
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
