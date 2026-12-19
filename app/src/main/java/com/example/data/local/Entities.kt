package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AccountRole(val key: String) {
    PUBLISHER("PUBLISHER"),
    VIEWER("VIEWER")
}

enum class EpistemicClass(val key: String) {
    CONFIRMED("CONFIRMED"),
    INFERRED("INFERRED"),
    UNKNOWN("UNKNOWN")
}

enum class LogSource(val key: String) {
    CONSENT_LAB("CONSENT_LAB"),
    IMPORTED_JSON("IMPORTED_JSON"),
    IMPORTED_CSV("IMPORTED_CSV"),
    SIMULATION_AB("SIMULATION_AB")
}

@Entity(tableName = "test_accounts")
data class TestAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alias: String,
    val role: String,
    val pseudonymHash: String,
    val readReceiptsEnabled: Boolean,
    val consentGranted: Boolean,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isDemoData: Boolean = false
)

@Entity(tableName = "status_posts")
data class StatusPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postCode: String,
    val title: String,
    val publisherAccountId: Long,
    val publisherAlias: String,
    val postedAt: Long,
    val expiresAt: Long,
    val isDemoData: Boolean = false
)

@Entity(tableName = "status_events")
data class StatusEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val statusPostId: Long,
    val postCode: String,
    val publisherAlias: String,
    val viewerHash: String,
    /** Null or empty when the identity is not proven by explicit receipt or consenting ground-truth. */
    val viewerDisplayLabel: String? = null,
    val viewTimestamp: Long,
    val postTimestamp: Long,
    val readReceiptEnabled: Boolean,
    val publisherObserved: Boolean,
    val groundTruthPresent: Boolean,
    val logSource: String,
    val classification: String,
    val confidenceScore: Float,
    val reasoningAr: String,
    val reasoningEn: String,
    val experimentGroup: String = "",
    val notes: String = "",
    val isDemoData: Boolean = false
)

@Entity(tableName = "network_observations")
data class NetworkObservationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val transportType: String,
    val isVpnActive: Boolean,
    val isMetered: Boolean,
    val isValidated: Boolean,
    val downstreamKbps: Int,
    val upstreamKbps: Int,
    val protocolClass: String,
    val approxBytes: Int,
    val rttMs: Int,
    val phase: String,
    val note: String = "",
    val isDemoData: Boolean = false
)
