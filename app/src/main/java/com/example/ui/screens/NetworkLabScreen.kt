package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BurstScatterChart
import com.example.ui.components.CyberCard
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.formatDateTimeShort
import com.example.ui.state.ResearchUiState
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberOnPrimary
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHigh
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberTextTertiary

@Composable
fun NetworkLabScreen(
    state: ResearchUiState,
    onRefreshTransport: () -> Unit,
    onSaveSnapshot: (String) -> Unit,
    onAddObservation: (String, Int, Int, String, String) -> Unit,
    onDeleteObservation: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val transport = state.liveTransport
    val transportLabel = when (transport.transportType) {
        "WIFI" -> stringResource(R.string.transport_wifi)
        "CELLULAR" -> stringResource(R.string.transport_cellular)
        "ETHERNET" -> stringResource(R.string.transport_ethernet)
        "NONE" -> stringResource(R.string.transport_none)
        else -> transport.transportType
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
                        text = stringResource(R.string.network_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CyberTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.network_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberTextSecondary
                    )
                }
            }

            // Safety & Zero-Interception Banner
            item {
                CyberCard(
                    containerColor = CyberSurfaceHigh,
                    borderColor = CyberEmerald.copy(alpha = 0.4f)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = CyberEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.network_safety_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextSecondary
                        )
                    }
                }
            }

            // Live ConnectivityManager Telemetry Card
            item {
                CyberCard(borderColor = CyberCyan.copy(alpha = 0.45f)) {
                    SectionHeader(
                        title = stringResource(R.string.live_transport_title),
                        trailing = {
                            IconButton(
                                onClick = onRefreshTransport,
                                modifier = Modifier.testTag("refresh_transport_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.rerun_engine_btn),
                                    tint = CyberCyan
                                )
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CyberSurfaceHigh,
                        border = BorderStroke(1.dp, CyberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NetRow(
                                label = stringResource(R.string.transport_type),
                                value = transportLabel,
                                accent = if (transport.transportType == "NONE") CyberAmber else CyberEmerald
                            )
                            HorizontalDivider(color = CyberBorder)
                            NetRow(
                                label = stringResource(R.string.transport_vpn),
                                value = if (transport.isVpnActive) stringResource(R.string.yes) else stringResource(R.string.no),
                                accent = if (transport.isVpnActive) CyberCyan else CyberTextSecondary
                            )
                            HorizontalDivider(color = CyberBorder)
                            NetRow(
                                label = stringResource(R.string.validated_label),
                                value = if (transport.isValidated) stringResource(R.string.yes) else stringResource(R.string.no),
                                accent = if (transport.isValidated) CyberEmerald else CyberAmber
                            )
                            HorizontalDivider(color = CyberBorder)
                            NetRow(
                                label = stringResource(R.string.metered_label),
                                value = if (transport.isMetered) stringResource(R.string.yes) else stringResource(R.string.no),
                                accent = CyberTextPrimary
                            )
                            HorizontalDivider(color = CyberBorder)
                            NetRow(
                                label = stringResource(R.string.bandwidth_label),
                                value = "${transport.downstreamKbps / 1000} / ${transport.upstreamKbps / 1000} Mbps",
                                accent = CyberCyan
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSaveSnapshot("") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberEmerald,
                                contentColor = CyberOnPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_network_snapshot_btn")
                        ) {
                            Icon(Icons.Rounded.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.capture_snapshot_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showAddDialog = true },
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_lab_obs_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.add_lab_obs),
                                color = CyberCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Metadata Burst Timing Chart
            item {
                CyberCard {
                    SectionHeader(title = stringResource(R.string.metadata_chart_title))
                    Spacer(modifier = Modifier.height(12.dp))
                    BurstScatterChart(observations = state.networkObservations)
                }
            }

            item {
                SectionHeader(
                    title = stringResource(R.string.network_obs_list),
                    trailing = {
                        Text(
                            text = "${state.networkObservations.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan
                        )
                    }
                )
            }

            items(state.networkObservations, key = { it.id }) { obs ->
                CyberCard(containerColor = CyberSurface) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (obs.isVpnActive) Icons.Rounded.VpnLock else Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = if (obs.phase == "STATUS_FETCH") CyberEmerald else CyberCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "${obs.protocolClass} · ${obs.phase}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = CyberTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatDateTimeShort(obs.timestamp)} · ${obs.transportType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberTextTertiary
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteObservation(obs.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete), tint = CyberTextTertiary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "${obs.approxBytes} B",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberEmerald
                        )
                        Text(
                            text = "RTT ${obs.rttMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberAmber
                        )
                        Text(
                            text = "${obs.downstreamKbps / 1000} Mbps",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan
                        )
                    }
                    if (obs.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = obs.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextSecondary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddDialog) {
        var protocol by remember { mutableStateOf("TLS 1.3 / QUIC") }
        var bytesStr by remember { mutableStateOf("8400") }
        var rttStr by remember { mutableStateOf("38") }
        var phase by remember { mutableStateOf("STATUS_FETCH") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = CyberSurface,
            title = { Text(stringResource(R.string.add_lab_obs), color = CyberTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = protocol,
                        onValueChange = { protocol = it },
                        label = { Text(stringResource(R.string.obs_protocol_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bytesStr,
                            onValueChange = { bytesStr = it.filter { c -> c.isDigit() } },
                            label = { Text(stringResource(R.string.obs_bytes_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rttStr,
                            onValueChange = { rttStr = it.filter { c -> c.isDigit() } },
                            label = { Text(stringResource(R.string.obs_rtt_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("STATUS_FETCH", "RECEIPT_SUPPRESSED", "BACKGROUND_SYNC").forEach { p ->
                            FilterChip(
                                selected = phase == p,
                                onClick = { phase = p },
                                label = { Text(p.take(6), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(stringResource(R.string.obs_note_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddObservation(
                        protocol,
                        bytesStr.toIntOrNull() ?: 0,
                        rttStr.toIntOrNull() ?: 0,
                        phase,
                        note
                    )
                    showAddDialog = false
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun NetRow(label: String, value: String, accent: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = accent)
    }
}
