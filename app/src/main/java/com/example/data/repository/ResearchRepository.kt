package com.example.data.repository

import com.example.data.local.AccountRole
import com.example.data.local.LogSource
import com.example.data.local.NetworkObservationEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ResearchDao
import com.example.data.local.StatusEventEntity
import com.example.data.local.StatusPostEntity
import com.example.data.local.TestAccountEntity
import com.example.domain.CryptoUtils
import com.example.domain.ImportResult
import com.example.domain.LogCodec
import com.example.domain.ResearchEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ResearchRepository(
    private val dao: ResearchDao,
    private val prefs: PreferencesManager
) {
    val accountsFlow: Flow<List<TestAccountEntity>> = dao.observeAccounts()
    val statusPostsFlow: Flow<List<StatusPostEntity>> = dao.observeStatusPosts()
    val eventsFlow: Flow<List<StatusEventEntity>> = dao.observeEvents()
    val networkObservationsFlow: Flow<List<NetworkObservationEntity>> = dao.observeNetworkObservations()
    val languageCodeFlow: Flow<String> = prefs.languageCodeFlow
    val correlationWindowSecFlow: Flow<Int> = prefs.correlationWindowSecFlow

    suspend fun ensureDemoSeededIfNeeded() {
        val alreadySeeded = prefs.demoInitializedFlow.first()
        if (!alreadySeeded && dao.getAccountsOnce().isEmpty()) {
            seedConsentingDemoDataset()
            prefs.setDemoInitialized(true)
        }
    }

    suspend fun setLanguageCode(code: String) = prefs.setLanguageCode(code)

    suspend fun setCorrelationWindowAndReanalyze(seconds: Int) {
        prefs.setCorrelationWindowSec(seconds)
        reanalyzeAllEvents(seconds)
    }

    suspend fun reanalyzeAllEvents(windowSec: Int? = null) {
        val activeWindow = windowSec ?: prefs.correlationWindowSecFlow.first()
        val observations = dao.observeNetworkObservations().first()
        val current = dao.getEventsOnce()
        val updated = current.map { ResearchEngine.reanalyze(it, activeWindow, observations) }
        if (updated.isNotEmpty()) {
            dao.updateEvents(updated)
        }
    }

    suspend fun addAccount(
        alias: String,
        role: AccountRole,
        readReceiptsEnabled: Boolean,
        consentGranted: Boolean,
        notes: String
    ): Long {
        val cleanAlias = alias.trim().ifEmpty { "Test_${System.currentTimeMillis() % 1000}" }
        return dao.insertAccount(
            TestAccountEntity(
                alias = cleanAlias,
                role = role.key,
                pseudonymHash = CryptoUtils.pseudonymize(cleanAlias),
                readReceiptsEnabled = readReceiptsEnabled,
                consentGranted = consentGranted,
                notes = notes.trim(),
                isDemoData = false
            )
        )
    }

    suspend fun updateAccount(account: TestAccountEntity) = dao.updateAccount(account)

    suspend fun deleteAccount(id: Long) = dao.deleteAccountById(id)

    suspend fun createStatusPost(publisher: TestAccountEntity, title: String): Long {
        val now = System.currentTimeMillis()
        val code = "LAB-${(100..999).random()}"
        return dao.insertStatusPost(
            StatusPostEntity(
                postCode = code,
                title = title.trim().ifEmpty { code },
                publisherAccountId = publisher.id,
                publisherAlias = publisher.alias,
                postedAt = now,
                expiresAt = now + 24L * 60L * 60L * 1000L,
                isDemoData = false
            )
        )
    }

    suspend fun recordControlledEvent(
        post: StatusPostEntity,
        viewer: TestAccountEntity,
        includeGroundTruth: Boolean,
        note: String
    ) {
        val now = System.currentTimeMillis()
        val window = prefs.correlationWindowSecFlow.first()
        val observations = dao.observeNetworkObservations().first()
        val publisherObserved = viewer.readReceiptsEnabled
        val event = StatusEventEntity(
            statusPostId = post.id,
            postCode = post.postCode,
            publisherAlias = post.publisherAlias,
            viewerHash = if (publisherObserved || includeGroundTruth) viewer.pseudonymHash else "anon-${CryptoUtils.shortDigest("${post.postCode}:$now").lowercase()}",
            viewerDisplayLabel = if (publisherObserved || includeGroundTruth) viewer.alias else null,
            viewTimestamp = now,
            postTimestamp = post.postedAt,
            readReceiptEnabled = viewer.readReceiptsEnabled,
            publisherObserved = publisherObserved,
            groundTruthPresent = includeGroundTruth,
            logSource = LogSource.CONSENT_LAB.key,
            classification = "UNKNOWN",
            confidenceScore = 0f,
            reasoningAr = "",
            reasoningEn = "",
            experimentGroup = "MANUAL_LAB",
            notes = note.trim(),
            isDemoData = false
        )
        dao.insertEvent(ResearchEngine.reanalyze(event, window, observations))
    }

    suspend fun runPairedAbComparison(
        post: StatusPostEntity,
        viewer: TestAccountEntity,
        includeGroundTruthForOffCase: Boolean
    ) {
        val now = System.currentTimeMillis()
        val window = prefs.correlationWindowSecFlow.first()
        val observations = dao.observeNetworkObservations().first()
        val groupId = "AB-${CryptoUtils.shortDigest("$now")}"

        val caseOn = StatusEventEntity(
            statusPostId = post.id,
            postCode = post.postCode,
            publisherAlias = post.publisherAlias,
            viewerHash = viewer.pseudonymHash,
            viewerDisplayLabel = viewer.alias,
            viewTimestamp = now - 15_000L,
            postTimestamp = post.postedAt,
            readReceiptEnabled = true,
            publisherObserved = true,
            groundTruthPresent = true,
            logSource = LogSource.SIMULATION_AB.key,
            classification = "CONFIRMED",
            confidenceScore = 1f,
            reasoningAr = "",
            reasoningEn = "",
            experimentGroup = groupId,
            notes = "A/B Pair [$groupId]: Read Receipts ON",
            isDemoData = false
        )
        val caseOff = StatusEventEntity(
            statusPostId = post.id,
            postCode = post.postCode,
            publisherAlias = post.publisherAlias,
            viewerHash = if (includeGroundTruthForOffCase) viewer.pseudonymHash else "anon-${CryptoUtils.shortDigest("$groupId:off").lowercase()}",
            viewerDisplayLabel = if (includeGroundTruthForOffCase) viewer.alias else null,
            viewTimestamp = now,
            postTimestamp = post.postedAt,
            readReceiptEnabled = false,
            publisherObserved = false,
            groundTruthPresent = includeGroundTruthForOffCase,
            logSource = LogSource.SIMULATION_AB.key,
            classification = "UNKNOWN",
            confidenceScore = 0f,
            reasoningAr = "",
            reasoningEn = "",
            experimentGroup = groupId,
            notes = if (includeGroundTruthForOffCase) {
                "A/B Pair [$groupId]: Read Receipts OFF (consenting ground truth attached)"
            } else {
                "A/B Pair [$groupId]: Read Receipts OFF (publisher log only — unattributable)"
            },
            isDemoData = false
        )

        dao.insertEvents(
            listOf(
                ResearchEngine.reanalyze(caseOn, window, observations),
                ResearchEngine.reanalyze(caseOff, window, observations)
            )
        )
    }

    suspend fun importAuthorizedLog(rawContent: String): ImportResult {
        val window = prefs.correlationWindowSecFlow.first()
        val observations = dao.observeNetworkObservations().first()
        val result = LogCodec.parseAuthorizedLog(rawContent, window, observations)
        if (result.events.isNotEmpty()) {
            dao.insertEvents(result.events)
        }
        return result
    }

    suspend fun deleteEvent(id: Long) = dao.deleteEventById(id)

    suspend fun addNetworkObservation(obs: NetworkObservationEntity): Long = dao.insertNetworkObservation(obs)

    suspend fun deleteNetworkObservation(id: Long) = dao.deleteNetworkObservationById(id)

    suspend fun wipeAllData() {
        dao.clearEvents()
        dao.clearStatusPosts()
        dao.clearAccounts()
        dao.clearNetworkObservations()
    }

    suspend fun resetAndReloadDemo() {
        wipeAllData()
        seedConsentingDemoDataset()
        prefs.setDemoInitialized(true)
    }

    /**
     * Realistic consenting two-account (+ 1 secondary control viewer) demonstration dataset.
     * Clearly tagged with isDemoData = true so researchers distinguish demo seed from live imports.
     */
    private suspend fun seedConsentingDemoDataset() {
        val now = System.currentTimeMillis()
        val h = 3_600_000L
        val m = 60_000L

        val accA = dao.insertAccount(
            TestAccountEntity(
                alias = "Researcher_A",
                role = AccountRole.PUBLISHER.key,
                pseudonymHash = CryptoUtils.pseudonymize("Researcher_A"),
                readReceiptsEnabled = true,
                consentGranted = true,
                notes = "Primary lab publisher device (consenting)",
                createdAt = now - 20 * h,
                isDemoData = true
            )
        )
        dao.insertAccount(
            TestAccountEntity(
                alias = "Researcher_B",
                role = AccountRole.VIEWER.key,
                pseudonymHash = CryptoUtils.pseudonymize("Researcher_B"),
                readReceiptsEnabled = true,
                consentGranted = true,
                notes = "Primary consenting test viewer (ON/OFF toggle trials)",
                createdAt = now - 19 * h,
                isDemoData = true
            )
        )
        dao.insertAccount(
            TestAccountEntity(
                alias = "Researcher_C",
                role = AccountRole.VIEWER.key,
                pseudonymHash = CryptoUtils.pseudonymize("Researcher_C"),
                readReceiptsEnabled = false,
                consentGranted = true,
                notes = "Secondary control viewer (read receipts disabled)",
                createdAt = now - 18 * h,
                isDemoData = true
            )
        )

        val post1 = dao.insertStatusPost(
            StatusPostEntity(
                postCode = "LAB-101",
                title = "Control Trial #1 — Receipts ON",
                publisherAccountId = accA,
                publisherAlias = "Researcher_A",
                postedAt = now - 12 * h,
                expiresAt = now + 12 * h,
                isDemoData = true
            )
        )
        val post2 = dao.insertStatusPost(
            StatusPostEntity(
                postCode = "LAB-102",
                title = "Suppressed Trial #2 — Receipts OFF",
                publisherAccountId = accA,
                publisherAlias = "Researcher_A",
                postedAt = now - 6 * h,
                expiresAt = now + 18 * h,
                isDemoData = true
            )
        )
        val post3 = dao.insertStatusPost(
            StatusPostEntity(
                postCode = "LAB-103",
                title = "Paired A/B Trial #3 — Timing Drift",
                publisherAccountId = accA,
                publisherAlias = "Researcher_A",
                postedAt = now - 2 * h,
                expiresAt = now + 22 * h,
                isDemoData = true
            )
        )

        val obsList = listOf(
            NetworkObservationEntity(
                timestamp = now - 11 * h - 55 * m,
                transportType = "WIFI",
                isVpnActive = false,
                isMetered = false,
                isValidated = true,
                downstreamKbps = 48000,
                upstreamKbps = 18000,
                protocolClass = "TLS 1.3 / QUIC",
                approxBytes = 14800,
                rttMs = 34,
                phase = "STATUS_FETCH",
                note = "Demo lab: media prefetch burst",
                isDemoData = true
            ),
            NetworkObservationEntity(
                timestamp = now - 5 * h - 58 * m,
                transportType = "WIFI",
                isVpnActive = false,
                isMetered = false,
                isValidated = true,
                downstreamKbps = 44000,
                upstreamKbps = 16500,
                protocolClass = "TLS 1.3",
                approxBytes = 4200,
                rttMs = 41,
                phase = "RECEIPT_SUPPRESSED",
                note = "Demo lab: minimal ack traffic (no viewer ID exposed)",
                isDemoData = true
            ),
            NetworkObservationEntity(
                timestamp = now - 1 * h - 50 * m,
                transportType = "CELLULAR",
                isVpnActive = true,
                isMetered = true,
                isValidated = true,
                downstreamKbps = 22000,
                upstreamKbps = 7500,
                protocolClass = "TUN/TLS 1.3",
                approxBytes = 9600,
                rttMs = 68,
                phase = "BACKGROUND_SYNC",
                note = "Demo lab: background noise overlaps status window",
                isDemoData = true
            ),
            NetworkObservationEntity(
                timestamp = now - 45 * m,
                transportType = "WIFI",
                isVpnActive = false,
                isMetered = false,
                isValidated = true,
                downstreamKbps = 51000,
                upstreamKbps = 20000,
                protocolClass = "TLS 1.3 / QUIC",
                approxBytes = 18400,
                rttMs = 29,
                phase = "STATUS_FETCH",
                note = "Demo lab: paired A/B test burst",
                isDemoData = true
            )
        )
        dao.insertNetworkObservations(obsList)

        val window = 180
        val hashB = CryptoUtils.pseudonymize("Researcher_B")
        val hashC = CryptoUtils.pseudonymize("Researcher_C")

        val rawSeedEvents = listOf(
            StatusEventEntity(
                statusPostId = post1, postCode = "LAB-101", publisherAlias = "Researcher_A",
                viewerHash = hashB, viewerDisplayLabel = "Researcher_B",
                postTimestamp = now - 12 * h, viewTimestamp = now - 11 * h - 58 * m,
                readReceiptEnabled = true, publisherObserved = true, groundTruthPresent = true,
                logSource = LogSource.CONSENT_LAB.key, classification = "CONFIRMED", confidenceScore = 1f,
                reasoningAr = "", reasoningEn = "", experimentGroup = "DEMO-1",
                notes = "Baseline control: read receipts ON, matched both sides.", isDemoData = true
            ),
            StatusEventEntity(
                statusPostId = post1, postCode = "LAB-101", publisherAlias = "Researcher_A",
                viewerHash = hashC, viewerDisplayLabel = "Researcher_C",
                postTimestamp = now - 12 * h, viewTimestamp = now - 11 * h - 55 * m,
                readReceiptEnabled = false, publisherObserved = false, groundTruthPresent = true,
                logSource = LogSource.CONSENT_LAB.key, classification = "INFERRED", confidenceScore = 0.72f,
                reasoningAr = "", reasoningEn = "", experimentGroup = "DEMO-1",
                notes = "Viewer C receipts OFF; ground-truth log confirms view locally only.", isDemoData = true
            ),
            StatusEventEntity(
                statusPostId = post2, postCode = "LAB-102", publisherAlias = "Researcher_A",
                viewerHash = "anon-7a91c2", viewerDisplayLabel = null,
                postTimestamp = now - 6 * h, viewTimestamp = now - 5 * h - 58 * m,
                readReceiptEnabled = false, publisherObserved = false, groundTruthPresent = false,
                logSource = LogSource.IMPORTED_JSON.key, classification = "UNKNOWN", confidenceScore = 0.1f,
                reasoningAr = "", reasoningEn = "", experimentGroup = "DEMO-2",
                notes = "Publisher-only export while receipts OFF: identity cannot be determined.", isDemoData = true
            ),
            StatusEventEntity(
                statusPostId = post2, postCode = "LAB-102", publisherAlias = "Researcher_A",
                viewerHash = hashB, viewerDisplayLabel = "Researcher_B",
                postTimestamp = now - 6 * h, viewTimestamp = now - 5 * h - 50 * m,
                readReceiptEnabled = true, publisherObserved = true, groundTruthPresent = false,
                logSource = LogSource.IMPORTED_CSV.key, classification = "CONFIRMED", confidenceScore = 0.94f,
                reasoningAr = "", reasoningEn = "", experimentGroup = "DEMO-2",
                notes = "Publisher receipt visible after Researcher_B re-enabled receipts.", isDemoData = true
            ),
            StatusEventEntity(
                statusPostId = post3, postCode = "LAB-103", publisherAlias = "Researcher_A",
                viewerHash = hashB, viewerDisplayLabel = "Researcher_B",
                postTimestamp = now - 2 * h, viewTimestamp = now - 1 * h - 58 * m,
                readReceiptEnabled = true, publisherObserved = true, groundTruthPresent = true,
                logSource = LogSource.SIMULATION_AB.key, classification = "CONFIRMED", confidenceScore = 1f,
                reasoningAr = "", reasoningEn = "", experimentGroup = "AB-DEMO",
                notes = "Paired A/B Trial — Case A (Read Receipts ON).", isDemoData = true
            ),
            StatusEventEntity(
                statusPostId = post3, postCode = "LAB-103", publisherAlias = "Researcher_A",
                viewerHash = hashC, viewerDisplayLabel = "Researcher_C",
                postTimestamp = now - 2 * h, viewTimestamp = now - 1 * h - 50 * m,
                readReceiptEnabled = false, publisherObserved = false, groundTruthPresent = true,
                logSource = LogSource.SIMULATION_AB.key, classification = "INFERRED", confidenceScore = 0.56f,
                reasoningAr = "", reasoningEn = "", experimentGroup = "AB-DEMO",
                notes = "Paired A/B Trial — Case B (Receipts OFF, consenting ground truth).", isDemoData = true
            ),
            StatusEventEntity(
                statusPostId = post3, postCode = "LAB-103", publisherAlias = "Researcher_A",
                viewerHash = "anon-4f2b8d", viewerDisplayLabel = null,
                postTimestamp = now - 2 * h, viewTimestamp = now - 45 * m,
                readReceiptEnabled = false, publisherObserved = false, groundTruthPresent = false,
                logSource = LogSource.IMPORTED_JSON.key, classification = "UNKNOWN", confidenceScore = 0.18f,
                reasoningAr = "", reasoningEn = "", experimentGroup = "DEMO-3",
                notes = "Unmatched burst near status window; strictly classified Unknown.", isDemoData = true
            ),
            StatusEventEntity(
                statusPostId = post3, postCode = "LAB-103", publisherAlias = "Researcher_A",
                viewerHash = hashB, viewerDisplayLabel = "Researcher_B",
                postTimestamp = now - 2 * h, viewTimestamp = now - 22 * m,
                readReceiptEnabled = true, publisherObserved = true, groundTruthPresent = true,
                logSource = LogSource.CONSENT_LAB.key, classification = "CONFIRMED", confidenceScore = 1f,
                reasoningAr = "", reasoningEn = "", experimentGroup = "DEMO-3",
                notes = "Repeat verification view with Researcher_B.", isDemoData = true
            )
        )

        dao.insertEvents(rawSeedEvents.map { ResearchEngine.reanalyze(it, window, obsList) })
    }
}
