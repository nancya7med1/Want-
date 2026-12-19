package com.example.domain

import com.example.data.local.EpistemicClass
import com.example.data.local.NetworkObservationEntity
import com.example.data.local.StatusEventEntity
import kotlin.math.abs

data class ClassificationOutcome(
    val classification: EpistemicClass,
    val confidenceScore: Float,
    val safeViewerLabel: String?,
    val reasoningAr: String,
    val reasoningEn: String
)

data class DashboardMetrics(
    val totalEvents: Int = 0,
    val confirmedCount: Int = 0,
    val inferredCount: Int = 0,
    val unknownCount: Int = 0,
    val suppressedCount: Int = 0,
    val discrepancyRatePercent: Int = 0,
    val hourlyBuckets: List<Int> = List(12) { 0 }
)

/**
 * Deterministic research analysis engine.
 * Strict epistemic rule: NEVER fabricates viewer names or claims hidden viewers were identified
 * when publisher receipts are absent and no consenting ground-truth log supports the inference.
 */
object ResearchEngine {
    private const val STATUS_TTL_MS = 24L * 60L * 60L * 1000L

    fun classify(
        rawViewerLabel: String?,
        postTimestamp: Long,
        viewTimestamp: Long,
        readReceiptEnabled: Boolean,
        publisherObserved: Boolean,
        groundTruthPresent: Boolean,
        correlationWindowSec: Int,
        nearbyNetworkBurst: Boolean = false
    ): ClassificationOutcome {
        val deltaSec = ((viewTimestamp - postTimestamp) / 1000L).coerceAtLeast(0L)
        val withinTtl = (viewTimestamp - postTimestamp) <= STATUS_TTL_MS && viewTimestamp >= postTimestamp
        val withinCorrelation = deltaSec <= correlationWindowSec.toLong()

        // Rule 1: Explicit publisher receipt while Read Receipts are ON -> CONFIRMED
        if (publisherObserved && readReceiptEnabled) {
            val score = if (groundTruthPresent) 1.0f else 0.94f
            val ar = if (groundTruthPresent) {
                "مشاهدة مؤكدة: تطابق مباشر بين إيصال قراءة الناشر وسجل الحقيقة الأرضية الموافَق عليه (+${deltaSec}ث)."
            } else {
                "مشاهدة مؤكدة: إيصال قراءة مرئي على حساب الناشر ضمن نافذة الصلاحية (+${deltaSec}ث)."
            }
            val en = if (groundTruthPresent) {
                "Confirmed view: Direct match between publisher read receipt and consenting ground-truth log (+${deltaSec}s)."
            } else {
                "Confirmed view: Visible read receipt recorded on publisher account within status TTL (+${deltaSec}s)."
            }
            return ClassificationOutcome(
                classification = EpistemicClass.CONFIRMED,
                confidenceScore = score,
                safeViewerLabel = rawViewerLabel?.takeIf { it.isNotBlank() },
                reasoningAr = ar,
                reasoningEn = en
            )
        }

        // Rule 2: Suppressed receipt (or unobserved by publisher) BUT consenting ground-truth exists -> INFERRED
        // Strictly reflects cross-log correlation in a controlled test lab; never claims WhatsApp revealed it.
        if (!publisherObserved && groundTruthPresent) {
            val baseConfidence = when {
                withinTtl && withinCorrelation && nearbyNetworkBurst -> 0.82f
                withinTtl && withinCorrelation -> 0.72f
                withinTtl -> 0.56f
                else -> 0.38f
            }
            val ar = buildString {
                append("حدث مستنتَج (مختبر موافَق عليه): ")
                if (!readReceiptEnabled) {
                    append("إيصالات القراءة معطّلة فاختفى المشاهد من قائمة الناشر. ")
                } else {
                    append("لم يظهر الإيصال في سجل الناشر رغم وجود سجل الحقيقة الأرضية. ")
                }
                append("فارق التوقيت +${deltaSec}ث")
                if (withinCorrelation) append(" (داخل نافذة المطابقة ${correlationWindowSec}ث).")
                else append(" (خارج نافذة المطابقة ${correlationWindowSec}ث).")
                if (nearbyNetworkBurst) append(" متزامن مع نشاط بيانات وصفي.")
            }
            val en = buildString {
                append("Inferred event (consenting lab): ")
                if (!readReceiptEnabled) {
                    append("Read receipts OFF suppressed publisher visibility. ")
                } else {
                    append("Publisher receipt absent despite consenting viewer ground-truth log. ")
                }
                append("Delta +${deltaSec}s")
                if (withinCorrelation) append(" (within ${correlationWindowSec}s window).")
                else append(" (outside ${correlationWindowSec}s window).")
                if (nearbyNetworkBurst) append(" Coincides with passive metadata burst.")
            }
            return ClassificationOutcome(
                classification = EpistemicClass.INFERRED,
                confidenceScore = baseConfidence,
                // Keep label only if ground-truth explicitly came from consenting lab account
                safeViewerLabel = rawViewerLabel?.takeIf { it.isNotBlank() },
                reasoningAr = ar,
                reasoningEn = en
            )
        }

        // Rule 3: Publisher observed with receipts flagged OFF (edge discrepancy in logs) -> INFERRED
        if (publisherObserved && !readReceiptEnabled) {
            return ClassificationOutcome(
                classification = EpistemicClass.INFERRED,
                confidenceScore = 0.62f,
                safeViewerLabel = null,
                reasoningAr = "تعارض في البيانات الوصفية: تم رصد مؤشر على الناشر رغم تسجيل تعطيل الإيصالات (قد يعود لتأخير مزامنة الإعدادات).",
                reasoningEn = "Metadata discrepancy: Publisher observation recorded while receipts flagged OFF (possible setting sync delay)."
            )
        }

        // Rule 4: No publisher receipt and no consenting ground-truth log -> UNKNOWN (NEVER fabricate identity!)
        val arUnknown = buildString {
            append("غير معروف: ")
            if (!readReceiptEnabled) {
                append("إيصالات القراءة معطّلة ولا يوجد سجل حقيقة أرضية موافَق عليه؛ لا يمكن إثبات أو تحديد هوية المشاهد.")
            } else if (!withinTtl) {
                append("الحدث خارج نافذة صلاحية الحالة (24 ساعة) أو غير قابل للمطابقة الزمنية.")
            } else {
                append("غياب الإيصال الصريح وسجل الحقيقة الأرضية يمنع نسبة المشاهدة لأي حساب.")
            }
            if (nearbyNetworkBurst) {
                append(" تم رصد حركة شبكة وصفية قريبة لكنها غير كافية لتحديد الهوية.")
            }
        }
        val enUnknown = buildString {
            append("Unknown: ")
            if (!readReceiptEnabled) {
                append("Read receipts OFF and no consenting ground-truth log; viewer identity cannot be proven or inferred.")
            } else if (!withinTtl) {
                append("Event falls outside 24h status TTL or cannot be timestamp-correlated.")
            } else {
                append("Neither an explicit receipt nor a consenting viewer log is available.")
            }
            if (nearbyNetworkBurst) {
                append(" Passive network metadata burst observed nearby, insufficient for attribution.")
            }
        }
        return ClassificationOutcome(
            classification = EpistemicClass.UNKNOWN,
            confidenceScore = if (nearbyNetworkBurst) 0.18f else 0.05f,
            safeViewerLabel = null, // strictly never fabricated!
            reasoningAr = arUnknown,
            reasoningEn = enUnknown
        )
    }

    fun reanalyze(
        event: StatusEventEntity,
        correlationWindowSec: Int,
        networkObservations: List<NetworkObservationEntity>
    ): StatusEventEntity {
        val windowMs = correlationWindowSec * 1000L
        val nearbyBurst = networkObservations.any {
            abs(it.timestamp - event.viewTimestamp) <= windowMs && it.approxBytes >= 2048
        }
        val outcome = classify(
            rawViewerLabel = event.viewerDisplayLabel,
            postTimestamp = event.postTimestamp,
            viewTimestamp = event.viewTimestamp,
            readReceiptEnabled = event.readReceiptEnabled,
            publisherObserved = event.publisherObserved,
            groundTruthPresent = event.groundTruthPresent,
            correlationWindowSec = correlationWindowSec,
            nearbyNetworkBurst = nearbyBurst
        )
        return event.copy(
            classification = outcome.classification.key,
            confidenceScore = outcome.confidenceScore,
            viewerDisplayLabel = outcome.safeViewerLabel,
            reasoningAr = outcome.reasoningAr,
            reasoningEn = outcome.reasoningEn
        )
    }

    fun computeMetrics(events: List<StatusEventEntity>, nowMs: Long = System.currentTimeMillis()): DashboardMetrics {
        if (events.isEmpty()) return DashboardMetrics()
        val confirmed = events.count { it.classification == EpistemicClass.CONFIRMED.key }
        val inferred = events.count { it.classification == EpistemicClass.INFERRED.key }
        val unknown = events.count { it.classification == EpistemicClass.UNKNOWN.key }
        val suppressed = events.count { !it.readReceiptEnabled && !it.publisherObserved }
        val offEvents = events.count { !it.readReceiptEnabled }
        val discrepancyRate = if (offEvents > 0) ((suppressed * 100f) / offEvents).toInt() else 0

        // 12 buckets spanning the last 24 hours (2h per bucket)
        val buckets = MutableList(12) { 0 }
        val twentyFourHoursMs = 24L * 60L * 60L * 1000L
        val bucketWidthMs = twoHoursMs()
        events.forEach { ev ->
            val age = nowMs - ev.viewTimestamp
            if (age in 0..twentyFourHoursMs) {
                val idxFromRight = (age / bucketWidthMs).toInt().coerceIn(0, 11)
                val chartIdx = 11 - idxFromRight
                buckets[chartIdx] = buckets[chartIdx] + 1
            }
        }

        return DashboardMetrics(
            totalEvents = events.size,
            confirmedCount = confirmed,
            inferredCount = inferred,
            unknownCount = unknown,
            suppressedCount = suppressed,
            discrepancyRatePercent = discrepancyRate,
            hourlyBuckets = buckets
        )
    }

    private fun twoHoursMs() = 2L * 60L * 60L * 1000L
}
