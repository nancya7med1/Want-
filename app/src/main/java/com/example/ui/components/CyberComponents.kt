package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.EpistemicClass
import com.example.data.local.NetworkObservationEntity
import com.example.data.local.StatusEventEntity
import com.example.domain.DashboardMetrics
import com.example.ui.i18n.formatDateTimeShort
import com.example.ui.i18n.formatDeltaSec
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberAmberSoft
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldSoft
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHigh
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberTextTertiary
import com.example.ui.theme.CyberUnknown
import com.example.ui.theme.CyberUnknownSoft
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.max

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CyberSurface,
    borderColor: Color = CyberBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = CyberTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun epistemicColor(classification: String): Triple<Color, Color, Int> = when (classification) {
    EpistemicClass.CONFIRMED.key -> Triple(CyberEmerald, CyberEmeraldSoft, R.string.status_confirmed)
    EpistemicClass.INFERRED.key -> Triple(CyberAmber, CyberAmberSoft, R.string.status_inferred)
    else -> Triple(CyberUnknown, CyberUnknownSoft, R.string.status_unknown)
}

@Composable
fun ClassificationBadge(classification: String, compact: Boolean = false) {
    val (fg, bg, labelRes) = epistemicColor(classification)
    val icon = when (classification) {
        EpistemicClass.CONFIRMED.key -> Icons.Rounded.CheckCircle
        EpistemicClass.INFERRED.key -> Icons.Rounded.WarningAmber
        else -> Icons.Rounded.HelpOutline
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
            )
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 10.sp else 11.sp
                ),
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CyberSurface,
        border = BorderStroke(1.dp, CyberBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = CyberTextPrimary
                ),
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun EpistemicRingChart(
    metrics: DashboardMetrics,
    modifier: Modifier = Modifier
) {
    val total = max(1, metrics.totalEvents).toFloat()
    val confirmedSweep by animateFloatAsState(
        targetValue = (metrics.confirmedCount / total) * 360f,
        animationSpec = tween(550),
        label = "confirmed"
    )
    val inferredSweep by animateFloatAsState(
        targetValue = (metrics.inferredCount / total) * 360f,
        animationSpec = tween(550),
        label = "inferred"
    )
    val unknownSweep by animateFloatAsState(
        targetValue = (metrics.unknownCount / total) * 360f,
        animationSpec = tween(550),
        label = "unknown"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(108.dp)) {
                val strokeWidth = 14.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = CyberSurfaceHigh,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var start = -90f
                if (confirmedSweep > 0f) {
                    drawArc(
                        color = CyberEmerald,
                        startAngle = start,
                        sweepAngle = confirmedSweep.coerceAtLeast(3f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    start += confirmedSweep
                }
                if (inferredSweep > 0f) {
                    drawArc(
                        color = CyberAmber,
                        startAngle = start,
                        sweepAngle = inferredSweep.coerceAtLeast(3f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    start += inferredSweep
                }
                if (unknownSweep > 0f) {
                    drawArc(
                        color = CyberUnknown,
                        startAngle = start,
                        sweepAngle = unknownSweep.coerceAtLeast(3f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = metrics.totalEvents.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = CyberTextPrimary
                )
                Text(
                    text = stringResource(R.string.kpi_total),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberTextTertiary,
                    maxLines = 1
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChartLegendRow(
                label = stringResource(R.string.status_confirmed),
                count = metrics.confirmedCount,
                total = metrics.totalEvents,
                color = CyberEmerald
            )
            ChartLegendRow(
                label = stringResource(R.string.status_inferred),
                count = metrics.inferredCount,
                total = metrics.totalEvents,
                color = CyberAmber
            )
            ChartLegendRow(
                label = stringResource(R.string.status_unknown),
                count = metrics.unknownCount,
                total = metrics.totalEvents,
                color = CyberUnknown
            )
        }
    }
}

@Composable
private fun ChartLegendRow(
    label: String,
    count: Int,
    total: Int,
    color: Color
) {
    val pct = if (total > 0) ((count * 100f) / total).toInt() else 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$count ($pct%)",
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

@Composable
fun TimelineBarChart(
    buckets: List<Int>,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1, buckets.maxOrNull() ?: 1)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
        ) {
            val count = max(1, buckets.size)
            val gap = 6.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            val baseline = size.height

            // Subtle guide lines
            drawLine(
                color = CyberBorder.copy(alpha = 0.6f),
                start = Offset(0f, baseline * 0.25f),
                end = Offset(size.width, baseline * 0.25f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = CyberBorder.copy(alpha = 0.6f),
                start = Offset(0f, baseline * 0.6f),
                end = Offset(size.width, baseline * 0.6f),
                strokeWidth = 1.dp.toPx()
            )

            buckets.forEachIndexed { idx, value ->
                val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barHeight = max(6.dp.toPx(), (size.height - 6.dp.toPx()) * ratio)
                val x = idx * (barWidth + gap)
                val top = baseline - barHeight

                drawRoundRect(
                    brush = if (value > 0) {
                        Brush.verticalGradient(listOf(CyberCyan, CyberEmerald.copy(alpha = 0.7f)))
                    } else {
                        Brush.verticalGradient(listOf(CyberSurfaceHigh, CyberSurfaceHigh))
                    },
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("-24h", style = MaterialTheme.typography.labelSmall, color = CyberTextTertiary)
            Text("-12h", style = MaterialTheme.typography.labelSmall, color = CyberTextTertiary)
            Text("0h", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
        }
    }
}

@Composable
fun BurstScatterChart(
    observations: List<NetworkObservationEntity>,
    modifier: Modifier = Modifier
) {
    val ordered = observations.take(16).reversed()
    val maxBytes = max(2048, ordered.maxOfOrNull { it.approxBytes } ?: 2048).toFloat()
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            // Horizontal grid
            for (i in 1..3) {
                val y = size.height * (i / 4f)
                drawLine(
                    color = CyberBorder.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (ordered.isEmpty()) return@Canvas
            val step = if (ordered.size == 1) 0f else (size.width - 24.dp.toPx()) / (ordered.size - 1)
            ordered.forEachIndexed { idx, obs ->
                val x = 12.dp.toPx() + step * idx
                val ratio = (obs.approxBytes / maxBytes).coerceIn(0.08f, 0.95f)
                val y = size.height - ratio * (size.height - 14.dp.toPx()) - 4.dp.toPx()
                val dotColor = when (obs.phase) {
                    "STATUS_FETCH" -> CyberEmerald
                    "RECEIPT_SUPPRESSED" -> CyberAmber
                    "BACKGROUND_SYNC" -> CyberUnknown
                    else -> CyberCyan
                }
                drawLine(
                    color = dotColor.copy(alpha = 0.35f),
                    start = Offset(x, size.height),
                    end = Offset(x, y),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = dotColor,
                    radius = if (obs.approxBytes >= 8000) 6.dp.toPx() else 4.5.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendDot("Fetch", CyberEmerald)
            LegendDot("Suppressed", CyberAmber)
            LegendDot("Sync", CyberUnknown)
            LegendDot("Live", CyberCyan)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = CyberTextTertiary)
    }
}

@Composable
fun EventListCard(
    event: StatusEventEntity,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (accent, _, _) = epistemicColor(event.classification)
    val viewerText = event.viewerDisplayLabel?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.hidden_viewer)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("event_item_card_${event.id}"),
        shape = RoundedCornerShape(14.dp),
        color = CyberSurface,
        border = BorderStroke(1.dp, CyberBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(accent)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = viewerText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (event.viewerDisplayLabel.isNullOrBlank()) CyberUnknown else CyberTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ClassificationBadge(event.classification, compact = true)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.postCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberCyan
                    )
                    Text(
                        text = "·",
                        color = CyberTextTertiary
                    )
                    Text(
                        text = formatDeltaSec(event.postTimestamp, event.viewTimestamp, isArabic),
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberTextSecondary
                    )
                    Text(
                        text = "·",
                        color = CyberTextTertiary
                    )
                    Text(
                        text = "${(event.confidenceScore * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!event.readReceiptEnabled) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = CyberAmber,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (event.readReceiptEnabled) {
                                stringResource(R.string.receipts_on)
                            } else {
                                stringResource(R.string.receipts_off)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = event.viewerHash.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberTextTertiary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailSheet(
    event: StatusEventEntity,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CyberSurface,
        contentColor = CyberTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.event_detail_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = CyberTextPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = CyberTextSecondary
                    )
                }
            }

            ClassificationBadge(event.classification)

            CyberCard(containerColor = CyberSurfaceHigh) {
                DetailRow(
                    label = stringResource(R.string.detail_pseudonym),
                    value = event.viewerHash,
                    mono = true
                )
                HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(
                    label = stringResource(R.string.detail_confidence),
                    value = "${(event.confidenceScore * 100).toInt()}%",
                    mono = true
                )
                HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(
                    label = stringResource(R.string.detail_delta),
                    value = "${formatDeltaSec(event.postTimestamp, event.viewTimestamp, isArabic)} (${formatDateTimeShort(event.viewTimestamp)})",
                    mono = true
                )
                HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(
                    label = stringResource(R.string.detail_receipt),
                    value = if (event.readReceiptEnabled) stringResource(R.string.receipts_on) else stringResource(R.string.receipts_off)
                )
                HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(
                    label = stringResource(R.string.detail_ground_truth),
                    value = if (event.groundTruthPresent) stringResource(R.string.present) else stringResource(R.string.absent)
                )
                HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(
                    label = stringResource(R.string.detail_source),
                    value = event.logSource,
                    mono = true
                )
            }

            CyberCard(containerColor = CyberSurfaceHigh) {
                Text(
                    text = stringResource(R.string.detail_reasoning),
                    style = MaterialTheme.typography.titleSmall,
                    color = CyberCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isArabic) event.reasoningAr else event.reasoningEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextPrimary
                )
                if (event.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = event.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        onDelete(event.id)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("delete_event_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    mono: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
            color = CyberTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
