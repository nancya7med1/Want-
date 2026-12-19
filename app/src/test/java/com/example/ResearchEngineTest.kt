package com.example

import com.example.data.local.EpistemicClass
import com.example.domain.CryptoUtils
import com.example.domain.ResearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResearchEngineTest {

    @Test
    fun confirmedWhenPublisherObservesWithReceiptsOn() {
        val outcome = ResearchEngine.classify(
            rawViewerLabel = "Researcher_B",
            postTimestamp = 1_000_000L,
            viewTimestamp = 1_060_000L,
            readReceiptEnabled = true,
            publisherObserved = true,
            groundTruthPresent = true,
            correlationWindowSec = 180
        )
        assertEquals(EpistemicClass.CONFIRMED, outcome.classification)
        assertEquals(1.0f, outcome.confidenceScore, 0.001f)
        assertEquals("Researcher_B", outcome.safeViewerLabel)
    }

    @Test
    fun unknownAndNeverFabricatesViewerWhenReceiptsOffAndNoGroundTruth() {
        val outcome = ResearchEngine.classify(
            rawViewerLabel = null,
            postTimestamp = 1_000_000L,
            viewTimestamp = 1_090_000L,
            readReceiptEnabled = false,
            publisherObserved = false,
            groundTruthPresent = false,
            correlationWindowSec = 180,
            nearbyNetworkBurst = true
        )
        assertEquals(EpistemicClass.UNKNOWN, outcome.classification)
        assertNull(outcome.safeViewerLabel)
        assertTrue(outcome.confidenceScore < 0.25f)
    }

    @Test
    fun inferredWhenReceiptsOffButConsentingGroundTruthPresent() {
        val outcome = ResearchEngine.classify(
            rawViewerLabel = "Researcher_C",
            postTimestamp = 1_000_000L,
            viewTimestamp = 1_050_000L,
            readReceiptEnabled = false,
            publisherObserved = false,
            groundTruthPresent = true,
            correlationWindowSec = 180,
            nearbyNetworkBurst = true
        )
        assertEquals(EpistemicClass.INFERRED, outcome.classification)
        assertTrue(outcome.confidenceScore in 0.7f..0.9f)
    }

    @Test
    fun pseudonymizeIsDeterministicSha256Prefix() {
        val a = CryptoUtils.pseudonymize("Researcher_B")
        val b = CryptoUtils.pseudonymize("researcher_b ")
        assertEquals(a, b)
        assertEquals(16, a.length)
    }
}
