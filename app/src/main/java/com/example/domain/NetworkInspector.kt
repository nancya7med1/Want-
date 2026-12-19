package com.example.domain

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.NetworkObservationEntity

data class LiveTransportSnapshot(
    val transportType: String,
    val isVpnActive: Boolean,
    val isMetered: Boolean,
    val isValidated: Boolean,
    val downstreamKbps: Int,
    val upstreamKbps: Int,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toEntity(note: String = ""): NetworkObservationEntity {
        return NetworkObservationEntity(
            timestamp = timestamp,
            transportType = transportType,
            isVpnActive = isVpnActive,
            isMetered = isMetered,
            isValidated = isValidated,
            downstreamKbps = downstreamKbps,
            upstreamKbps = upstreamKbps,
            protocolClass = if (isVpnActive) "TUN/TLS 1.3" else "TLS 1.3 / QUIC",
            approxBytes = 0,
            rttMs = 0,
            phase = "LIVE_SNAPSHOT",
            note = note,
            isDemoData = false
        )
    }
}

/**
 * Passive, privacy-safe network metadata reader using standard ConnectivityManager APIs.
 * Requires only ACCESS_NETWORK_STATE (normal install-time permission).
 * Never inspects payloads, IPs, contacts, or third-party app traffic.
 */
object NetworkInspector {
    fun readCurrentTransport(context: Context): LiveTransportSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return LiveTransportSnapshot("NONE", false, false, false, 0, 0)

        val network = cm.activeNetwork
            ?: return LiveTransportSnapshot("NONE", false, false, false, 0, 0)

        val caps = cm.getNetworkCapabilities(network)
            ?: return LiveTransportSnapshot("NONE", false, false, false, 0, 0)

        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
            else -> "OTHER"
        }

        return LiveTransportSnapshot(
            transportType = type,
            isVpnActive = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            downstreamKbps = caps.linkDownstreamBandwidthKbps.coerceAtLeast(0),
            upstreamKbps = caps.linkUpstreamBandwidthKbps.coerceAtLeast(0)
        )
    }
}
