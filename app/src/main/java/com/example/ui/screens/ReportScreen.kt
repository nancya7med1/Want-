package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CyberCard
import com.example.ui.components.SectionHeader
import com.example.ui.state.ResearchUiState
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberOnPrimary
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHigh
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun ReportScreen(
    state: ResearchUiState,
    onSetLanguage: (String) -> Unit,
    onBuildReportMarkdown: () -> String,
    onReloadDemo: () -> Unit,
    onWipeAllData: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isArabic = state.languageCode == "ar"
    var showWipeConfirm by remember { mutableStateOf(false) }

    val buildCommands = """
keytool -genkey -v -keystore release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias upload

export KEYSTORE_PATH=/path/to/release.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password

./gradlew assembleRelease
apksigner verify --print-certs \
  app/build/outputs/apk/release/app-release.apk
""".trimIndent()

    val exportReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(onBuildReportMarkdown())
                }
                onShowMessage(context.getString(R.string.report_exported_msg))
            } catch (e: Exception) {
                onShowMessage(e.localizedMessage ?: context.getString(R.string.error_generic))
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
                        text = stringResource(R.string.report_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CyberTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.report_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberTextSecondary
                    )
                }
            }

            // Export & Share Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { exportReportLauncher.launch("status_privacy_academic_report.md") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberEmerald,
                            contentColor = CyberOnPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_report_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.export_report_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, onBuildReportMarkdown())
                            }
                            context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.share_report_btn)))
                        },
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_report_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.share_report_btn), color = CyberCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Live Empirical Results Summary
            item {
                CyberCard(borderColor = CyberEmerald.copy(alpha = 0.4f)) {
                    SectionHeader(title = stringResource(R.string.live_metrics_title))
                    Spacer(modifier = Modifier.height(10.dp))
                    MetricRow(if (isArabic) "الحسابات الاختبارية الموافَق عليها" else "Consenting test accounts", "${state.accounts.size}", CyberCyan)
                    HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 6.dp))
                    MetricRow(if (isArabic) "المشاهدات المؤكدة (CONFIRMED)" else "Confirmed views", "${state.metrics.confirmedCount}", CyberEmerald)
                    HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 6.dp))
                    MetricRow(if (isArabic) "الأحداث المستنتجة (INFERRED)" else "Inferred events", "${state.metrics.inferredCount}", CyberAmber)
                    HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 6.dp))
                    MetricRow(if (isArabic) "غير المعروفة / المخفية (UNKNOWN)" else "Unknown / hidden", "${state.metrics.unknownCount}", CyberTextSecondary)
                    HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 6.dp))
                    MetricRow(if (isArabic) "معدل إخفاء المشاهدة" else "Suppression discrepancy rate", "${state.metrics.discrepancyRatePercent}%", CyberCyan)
                }
            }

            // Academic Report Expandable Sections
            item {
                ExpandableAcademicSection(
                    title = if (isArabic) "١. البنية المعمارية وحدود البيانات الحقيقية" else "1. Architecture & Real Data Boundaries",
                    initiallyExpanded = true,
                    body = if (isArabic) {
                        "• البنية: Kotlin + Jetpack Compose (M3) + MVVM + Room SQLite محلي + DataStore للإعدادات.\n" +
                            "• متاح فعلياً: إيصالات القراءة الظاهرة لصاحب الحالة عند تفعيلها، السجلات المصرح باستيرادها (JSON/CSV)، وبيانات النقل الوصفية عبر ConnectivityManager.\n" +
                            "• يحتاج مختبر اختبار مضبوط: مقارنة تفعيل/تعطيل إيصالات القراءة وسجل الحقيقة الأرضية (Ground Truth) من حساب مشاهد يملكه الباحث.\n" +
                            "• غير متاح تقنياً أو أخلاقياً: واجهات واتساب الخاصة، فك تشفير TLS/Noise، أو كشف هوية مشاهدين عطّلوا الإيصالات دون موافقة."
                    } else {
                        "• Architecture: Kotlin + Jetpack Compose (M3) + MVVM + local Room SQLite + DataStore preferences.\n" +
                            "• Obtainable in practice: Visible read receipts on consenting accounts, user-imported JSON/CSV test logs, and passive transport metadata via ConnectivityManager.\n" +
                            "• Requires controlled lab: Read-receipt ON vs OFF A/B comparisons and viewer-side ground-truth logs.\n" +
                            "• Inaccessible / out of scope: Private WhatsApp APIs, TLS/Noise decryption, or deanonymizing suppressed viewers without consent."
                    }
                )
            }

            item {
                ExpandableAcademicSection(
                    title = if (isArabic) "٢. المنهجية ومحرك التصنيف المعرفي" else "2. Methodology & Epistemic Engine",
                    body = if (isArabic) {
                        "تُجرى التجارب عبر حسابين اختباريين أو أكثر يملكهما الباحث بموافقة موثقة. يتم تعمية جميع المعرفات بخوارزمية SHA-256، وتُقارن الطوابع الزمنية ضمن نافذة مطابقة قابلة للتعديل (30 ثانية – 30 دقيقة).\n" +
                            "يفصل المحرك بصرامة بين: (مؤكد) عند وجود إيصال قراءة مرئي، (مستنتج) عند اقتران سجل الحقيقة الأرضية مع إخفاء الإيصال، و(غير معروف) عند غياب الدليل القاطع."
                    } else {
                        "Experiments run across two or more researcher-owned accounts with documented consent. Identifiers are pseudonymized with SHA-256, and timestamps are correlated inside an adjustable window (30s–30m).\n" +
                            "The engine strictly separates Confirmed (explicit receipt), Inferred (ground-truth correlation under suppressed receipt), and Unknown (insufficient evidence; never fabricated)."
                    }
                )
            }

            item {
                ExpandableAcademicSection(
                    title = if (isArabic) "٣. القيود العلمية والاعتبارات الأخلاقية" else "3. Limitations & Ethical Considerations",
                    body = if (isArabic) {
                        "• القيود: تأخير مزامنة الخلفية، التخزين المؤقت دون اتصال، وانتهاء صلاحية الحالة بعد 24 ساعة قد تؤثر على الفارق الزمني وتمنع الاستنتاج الدقيق.\n" +
                            "• الأخلاقيات: يمنع استخدام التطبيق لمراقبة أي طرف ثالث. تُحفظ البيانات محلياً فقط مع تعطيل النسخ السحابي التلقائي (allowBackup=false) وصفر أذونات تخزين أو جهات اتصال."
                    } else {
                        "• Limitations: Background sync jitter, offline caching, and the 24h status TTL introduce timing variance that limits pure timestamp inference.\n" +
                            "• Ethics: Third-party surveillance is strictly prohibited. Records stay strictly on-device with allowBackup=false and zero storage or contacts permissions."
                    }
                )
            }

            // Signed Release APK Build Guide
            item {
                CyberCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                            Text(
                                text = stringResource(R.string.build_guide_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberTextPrimary,
                                maxLines = 2
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("release_build", buildCommands))
                                onShowMessage(context.getString(R.string.copied))
                            },
                            modifier = Modifier.testTag("copy_build_guide_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.copy),
                                tint = CyberEmerald
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyberSurfaceHigh,
                        border = BorderStroke(1.dp, CyberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = buildCommands,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = CyberEmerald,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Language Switcher Card
            item {
                CyberCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.language_section), style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = isArabic,
                            onClick = { onSetLanguage("ar") },
                            label = { Text(stringResource(R.string.lang_arabic)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberEmerald.copy(alpha = 0.2f),
                                selectedLabelColor = CyberEmerald
                            ),
                            modifier = Modifier.testTag("lang_chip_ar")
                        )
                        FilterChip(
                            selected = !isArabic,
                            onClick = { onSetLanguage("en") },
                            label = { Text(stringResource(R.string.lang_english)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                                selectedLabelColor = CyberCyan
                            ),
                            modifier = Modifier.testTag("lang_chip_en")
                        )
                    }
                }
            }

            // Local SQLite Data Security Controls
            item {
                CyberCard(borderColor = CyberCrimson.copy(alpha = 0.3f)) {
                    SectionHeader(title = stringResource(R.string.data_controls_title))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReloadDemo,
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reload_demo_button")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.reset_demo_btn),
                                color = CyberCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { showWipeConfirm = true },
                            border = BorderStroke(1.dp, CyberCrimson.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wipe_data_button")
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = CyberCrimson, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.wipe_data_btn),
                                color = CyberCrimson,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            containerColor = CyberSurface,
            title = { Text(stringResource(R.string.wipe_confirm_title), color = CyberTextPrimary) },
            text = { Text(stringResource(R.string.wipe_confirm_body), color = CyberTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onWipeAllData()
                        showWipeConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCrimson)
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun MetricRow(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun ExpandableAcademicSection(
    title: String,
    body: String,
    initiallyExpanded: Boolean = false
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    CyberCard(modifier = Modifier.clickable { expanded = !expanded }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = CyberTextPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = CyberCyan
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextSecondary
                )
            }
        }
    }
}
