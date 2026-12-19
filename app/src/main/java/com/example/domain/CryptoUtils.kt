package com.example.domain

import java.security.MessageDigest

object CryptoUtils {
    /**
     * Generates a deterministic short SHA-256 pseudonym token for privacy-safe storage & export.
     * Never exposes raw phone numbers or personal identifiers.
     */
    fun pseudonymize(input: String, salt: String = "status_privacy_lab_v1"): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:${input.trim().lowercase()}".toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    fun shortDigest(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(4).joinToString("") { "%02x".format(it) }.uppercase()
    }
}
