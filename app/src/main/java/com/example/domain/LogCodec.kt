package com.example.domain

import com.example.data.local.LogSource
import com.example.data.local.NetworkObservationEntity
import com.example.data.local.StatusEventEntity
import com.example.data.local.TestAccountEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ImportResult(
    val events: List<StatusEventEntity>,
    val skippedCount: Int,
    val errorMessage: String? = null
)

object LogCodec {
    val SAMPLE_JSON_TEMPLATE: String = """
[
  {
    "postCode": "LAB-104",
    "publisherAlias": "Researcher_A",
    "viewerAlias": "Researcher_B",
    "postTimestampOffsetSec": -600,
    "viewTimestampOffsetSec": -480,
    "readReceiptEnabled": true,
    "publisherObserved": true,
    "groundTruthPresent": true,
    "notes": "Consenting control check (receipts ON)"
  },
  {
    "postCode": "LAB-104",
    "publisherAlias": "Researcher_A",
    "viewerAlias": "Researcher_B",
    "postTimestampOffsetSec": -600,
    "viewTimestampOffsetSec": -300,
    "readReceiptEnabled": false,
    "publisherObserved": false,
    "groundTruthPresent": true,
    "notes": "Consenting viewer ground-truth log (receipts OFF)"
  },
  {
    "postCode": "LAB-104",
    "publisherAlias": "Researcher_A",
    "viewerAlias": "",
    "postTimestampOffsetSec": -600,
    "viewTimestampOffsetSec": -120,
    "readReceiptEnabled": false,
    "publisherObserved": false,
    "groundTruthPresent": false,
    "notes": "Unattributed event with no ground truth"
  }
]
""".trimIndent()

    const val SAMPLE_CSV_TEMPLATE: String =
        "postCode,publisherAlias,viewerAlias,readReceiptEnabled,publisherObserved,groundTruthPresent,deltaSec,notes\n" +
            "LAB-201,Researcher_A,Researcher_B,true,true,true,45,CSV control ON\n" +
            "LAB-201,Researcher_A,Researcher_B,false,false,true,95,CSV receipts OFF with ground truth\n" +
            "LAB-201,Researcher_A,,false,false,false,160,CSV anonymous suppressed"

    fun parseAuthorizedLog(
        rawContent: String,
        correlationWindowSec: Int,
        networkObservations: List<NetworkObservationEntity>
    ): ImportResult {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            return ImportResult(emptyList(), 0, "Empty log content")
        }
        return if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            parseJson(trimmed, correlationWindowSec, networkObservations)
        } else {
            parseCsv(trimmed, correlationWindowSec, networkObservations)
        }
    }

    private fun parseJson(
        raw: String,
        correlationWindowSec: Int,
        networkObservations: List<NetworkObservationEntity>
    ): ImportResult {
        val events = mutableListOf<StatusEventEntity>()
        var skipped = 0
        val now = System.currentTimeMillis()
        try {
            val array = if (raw.startsWith("{")) {
                val root = JSONObject(raw)
                when {
                    root.has("events") -> root.getJSONArray("events")
                    else -> JSONArray().put(root)
                }
            } else {
                JSONArray(raw)
            }

            for (i in 0 until array.length().coerceAtMost(500)) {
                val obj = array.optJSONObject(i)
                if (obj == null) {
                    skipped++
                    continue
                }
                val postCode = obj.optString("postCode", "IMP-${i + 1}").take(32)
                val publisherAlias = obj.optString("publisherAlias", "Researcher_A").take(40)
                val rawViewer = obj.optString("viewerAlias", "").trim().take(40).ifEmpty { null }
                val readReceiptEnabled = obj.optBoolean("readReceiptEnabled", false)
                val publisherObserved = obj.optBoolean("publisherObserved", false)
                val groundTruthPresent = obj.optBoolean("groundTruthPresent", false)
                val notes = obj.optString("notes", "").take(240)

                val postTs = when {
                    obj.has("postTimestamp") -> obj.optLong("postTimestamp", now - 600_000L)
                    obj.has("postTimestampOffsetSec") -> now + (obj.optLong("postTimestampOffsetSec", -600L) * 1000L)
                    else -> now - 600_000L
                }
                val viewTs = when {
                    obj.has("viewTimestamp") -> obj.optLong("viewTimestamp", postTs + 60_000L)
                    obj.has("viewTimestampOffsetSec") -> now + (obj.optLong("viewTimestampOffsetSec", -300L) * 1000L)
                    else -> postTs + (obj.optLong("deltaSec", 90L) * 1000L)
                }

                val safeViewTs = if (viewTs < postTs) postTs else viewTs
                val viewerHash = rawViewer?.let { CryptoUtils.pseudonymize(it) }
                    ?: "anon-${CryptoUtils.shortDigest("$postCode:$safeViewTs").lowercase()}"

                val baseEvent = StatusEventEntity(
                    statusPostId = 0L,
                    postCode = postCode,
                    publisherAlias = publisherAlias,
                    viewerHash = viewerHash,
                    viewerDisplayLabel = rawViewer,
                    viewTimestamp = safeViewTs,
                    postTimestamp = postTs,
                    readReceiptEnabled = readReceiptEnabled,
                    publisherObserved = publisherObserved,
                    groundTruthPresent = groundTruthPresent,
                    logSource = LogSource.IMPORTED_JSON.key,
                    classification = "UNKNOWN",
                    confidenceScore = 0f,
                    reasoningAr = "",
                    reasoningEn = "",
                    experimentGroup = "IMPORT",
                    notes = notes,
                    isDemoData = false
                )
                events.add(ResearchEngine.reanalyze(baseEvent, correlationWindowSec, networkObservations))
            }
        } catch (e: Exception) {
            return ImportResult(events, skipped, "Invalid JSON format: ${e.message}")
        }
        return ImportResult(events, skipped)
    }

    private fun parseCsv(
        raw: String,
        correlationWindowSec: Int,
        networkObservations: List<NetworkObservationEntity>
    ): ImportResult {
        val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return ImportResult(emptyList(), 0, "Empty CSV")

        val startIdx = if (lines.first().lowercase().contains("postcode")) 1 else 0
        val events = mutableListOf<StatusEventEntity>()
        var skipped = 0
        val now = System.currentTimeMillis()

        for (i in startIdx until lines.size.coerceAtMost(500)) {
            val cols = lines[i].split(",").map { it.trim() }
            if (cols.size < 6) {
                skipped++
                continue
            }
            val postCode = cols[0].ifEmpty { "CSV-$i" }.take(32)
            val publisherAlias = cols[1].ifEmpty { "Researcher_A" }.take(40)
            val rawViewer = cols[2].ifEmpty { null }?.take(40)
            val readReceiptEnabled = cols[3].equals("true", ignoreCase = true) || cols[3] == "1"
            val publisherObserved = cols[4].equals("true", ignoreCase = true) || cols[4] == "1"
            val groundTruthPresent = cols[5].equals("true", ignoreCase = true) || cols[5] == "1"
            val deltaSec = cols.getOrNull(6)?.toLongOrNull()?.coerceIn(0L, 172800L) ?: 60L
            val notes = cols.drop(7).joinToString(", ").take(240)

            val postTs = now - (deltaSec * 1000L) - 120_000L
            val viewTs = postTs + (deltaSec * 1000L)
            val viewerHash = rawViewer?.let { CryptoUtils.pseudonymize(it) }
                ?: "anon-${CryptoUtils.shortDigest("$postCode:$viewTs").lowercase()}"

            val baseEvent = StatusEventEntity(
                statusPostId = 0L,
                postCode = postCode,
                publisherAlias = publisherAlias,
                viewerHash = viewerHash,
                viewerDisplayLabel = rawViewer,
                viewTimestamp = viewTs,
                postTimestamp = postTs,
                readReceiptEnabled = readReceiptEnabled,
                publisherObserved = publisherObserved,
                groundTruthPresent = groundTruthPresent,
                logSource = LogSource.IMPORTED_CSV.key,
                classification = "UNKNOWN",
                confidenceScore = 0f,
                reasoningAr = "",
                reasoningEn = "",
                experimentGroup = "IMPORT",
                notes = notes,
                isDemoData = false
            )
            events.add(ResearchEngine.reanalyze(baseEvent, correlationWindowSec, networkObservations))
        }
        return ImportResult(events, skipped)
    }

    fun exportPseudonymizedJson(
        accounts: List<TestAccountEntity>,
        events: List<StatusEventEntity>,
        observations: List<NetworkObservationEntity>
    ): String {
        val root = JSONObject()
        root.put("schema", "status-privacy-lab-v1")
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
        root.put("note", "Pseudonymized SHA-256 export; raw identifiers omitted.")

        val accArr = JSONArray()
        accounts.forEach { acc ->
            accArr.put(
                JSONObject().apply {
                    put("pseudonymHash", acc.pseudonymHash)
                    put("role", acc.role)
                    put("readReceiptsEnabled", acc.readReceiptsEnabled)
                    put("consentGranted", acc.consentGranted)
                }
            )
        }
        root.put("accounts", accArr)

        val evArr = JSONArray()
        events.forEach { ev ->
            evArr.put(
                JSONObject().apply {
                    put("postCode", ev.postCode)
                    put("viewerHash", ev.viewerHash)
                    put("postTimestamp", ev.postTimestamp)
                    put("viewTimestamp", ev.viewTimestamp)
                    put("readReceiptEnabled", ev.readReceiptEnabled)
                    put("publisherObserved", ev.publisherObserved)
                    put("groundTruthPresent", ev.groundTruthPresent)
                    put("logSource", ev.logSource)
                    put("classification", ev.classification)
                    put("confidenceScore", ev.confidenceScore.toDouble())
                }
            )
        }
        root.put("events", evArr)

        val obsArr = JSONArray()
        observations.forEach { ob ->
            obsArr.put(
                JSONObject().apply {
                    put("timestamp", ob.timestamp)
                    put("transportType", ob.transportType)
                    put("vpn", ob.isVpnActive)
                    put("metered", ob.isMetered)
                    put("protocolClass", ob.protocolClass)
                    put("approxBytes", ob.approxBytes)
                    put("rttMs", ob.rttMs)
                    put("phase", ob.phase)
                }
            )
        }
        root.put("networkObservations", obsArr)

        return root.toString(2)
    }

    fun buildAcademicReport(
        languageCode: String,
        metrics: DashboardMetrics,
        accountCount: Int,
        observationCount: Int,
        correlationWindowSec: Int
    ): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        return if (languageCode == "ar") {
            """
# التقرير الأكاديمي: محلل خصوصية حالات واتساب
تاريخ التصدير: $dateStr

## 1. ملخص النتائج الحية (SQLite المحلية)
- إجمالي الحسابات الاختبارية الموافَق عليها: $accountCount
- إجمالي الأحداث المحللة: ${metrics.totalEvents}
- المشاهدات المؤكدة (CONFIRMED): ${metrics.confirmedCount}
- الأحداث المستنتجة (INFERRED): ${metrics.inferredCount}
- النتائج غير المعروفة / المخفية (UNKNOWN): ${metrics.unknownCount}
- معدل إخفاء المشاهدة عند تعطيل إيصالات القراءة: ${metrics.discrepancyRatePercent}%
- لقطات الشبكة الوصفية المحفوظة: $observationCount
- نافذة المطابقة الزمنية المستخدمة: ${correlationWindowSec} ثانية

## 2. البنية المعمارية وحدود البيانات الحقيقية
يعتمد التطبيق على معمارية MVVM مع قاعدة بيانات SQLite محلية (Room) ومحرك تحليل حتمي يفصل بين:
- ما يمكن الحصول عليه فعلياً: إيصالات القراءة الظاهرة لصاحب الحالة عند تفعيلها، بيانات النقل الوصفية للجهاز (ConnectivityManager)، والملفات المصدرة من الحسابات الموافَق عليها.
- ما يتطلب بيئة اختبار مضبوطة: مقارنة السلوك عند تعطيل إيصالات القراءة، وسجل الحقيقة الأرضية (Ground Truth) من حساب مشاهد يملكه الباحث.
- ما لا يمكن الوصول إليه تقنياً وأخلاقياً: واجهات واتساب الخاصة، فك تشفير TLS/Noise، أو كشف هوية المشاهدين المخفيين عند تعطيل الإيصالات.

## 3. المنهجية
1. إنشاء حسابين اختباريين أو أكثر بملكية الباحث وموافقة صريحة.
2. نشر حالة تجريبية وتنفيذ مشاهدات متطابقة تحت وضعين: إيصالات مفعلة / إيصالات معطلة.
3. استيراد السجلات بصيغة JSON/CSV ومطابقة الفارق الزمني مع تعمية المعرّفات عبر SHA-256.
4. التصنيف المعرفي الصارم (مؤكد / مستنتج / غير معروف) دون اختلاق أي أسماء.

## 4. القيود والاعتبارات الأخلاقية
- قد تسبب مزامنة الخلفية والتخزين المؤقت تبايناً زمنياً يرفع احتمالية الاستنتاج الخاطئ.
- لا يجوز استخدام أي حسابات دون موافقة موثقة.
- البيانات تبقى محلية فقط (`allowBackup=false`) ولا تُرسل إلى أي خادم خارجي.

## 5. تعليمات بناء ملف APK موقع (Release)
1. أنشئ مفتاح التوقيع:
   keytool -genkey -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
2. أعد متغيرات البيئة (KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD).
3. نفّذ البناء عبر:
   ./gradlew assembleRelease
4. تحقّق من التوقيع:
   apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
""".trimIndent()
        } else {
            """
# Academic Report: WhatsApp Status Privacy Research Analyzer
Exported: $dateStr

## 1. Live Empirical Summary (Local SQLite)
- Consenting test accounts: $accountCount
- Total analyzed events: ${metrics.totalEvents}
- Confirmed views (CONFIRMED): ${metrics.confirmedCount}
- Inferred events (INFERRED): ${metrics.inferredCount}
- Unknown / hidden results (UNKNOWN): ${metrics.unknownCount}
- Read-receipt suppression discrepancy rate: ${metrics.discrepancyRatePercent}%
- Saved passive network metadata snapshots: $observationCount
- Correlation window: ${correlationWindowSec}s

## 2. Architecture & Real Data Boundaries
Built with Kotlin, Jetpack Compose (M3), MVVM, and local Room SQLite storage:
- Actually obtainable: visible read receipts on consenting accounts, local transport metadata (ConnectivityManager), and authorized imported JSON/CSV logs.
- Requires controlled test lab: A/B read-receipt comparison and viewer-side ground-truth timestamps.
- Technically/ethically inaccessible: private WhatsApp APIs, encrypted TLS/Noise payloads, or suppressed viewer identities without consent.

## 3. Methodology
1. Register two or more researcher-owned test accounts with explicit consent.
2. Publish a test status and execute identical views under receipts ON vs OFF.
3. Import JSON/CSV logs, pseudonymize IDs with SHA-256, and correlate timestamps.
4. Apply strict epistemic classification (Confirmed / Inferred / Unknown) without fabricating names.

## 4. Limitations & Ethics
- Background sync jitter and caching limit purely timing-based inference.
- Explicit informed consent is mandatory for all logged test accounts.
- All records remain strictly local (`allowBackup=false`) with zero remote transmission.

## 5. Signed Release APK Build Instructions
1. Generate keystore:
   keytool -genkey -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
2. Export KEYSTORE_PATH, STORE_PASSWORD, and KEY_PASSWORD environment variables.
3. Build release APK:
   ./gradlew assembleRelease
4. Verify signature:
   apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
""".trimIndent()
        }
    }
}
