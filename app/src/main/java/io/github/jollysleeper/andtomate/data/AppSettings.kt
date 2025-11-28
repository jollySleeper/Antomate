package io.github.jollysleeper.andtomate.data

import io.github.jollysleeper.andtomate.util.Constants

/**
 * Data class representing the application settings and state.
 *
 * @property isMonitoringEnabled Whether network monitoring is currently active
 * @property automationMode The automation mode: TAILSCALE or PRIVATE_DNS
 * @property privateDnsHostname The Private DNS hostname (e.g., "dns.example.com")
 * @property whitelistedSsids Set of WiFi SSIDs where Private DNS should NOT be enabled (requires location)
 * @property trustedNetworkFingerprints Set of network fingerprints for trusted networks (no location required)
 * @property lastNetworkType The last detected network type (MOBILE, WI-FI, etc.)
 * @property lastAction The last action taken (CONNECT, DISCONNECT, etc.)
 * @property lastActionTimestamp Unix timestamp (milliseconds) of the last action
 * @property currentSsid The current WiFi SSID (empty if not on WiFi)
 */
data class AppSettings(
    val isMonitoringEnabled: Boolean = false,
    val automationMode: String = Constants.AutomationMode.TAILSCALE,
    val privateDnsHostname: String = "",
    val whitelistedSsids: Set<String> = emptySet(),
    val trustedNetworkFingerprints: Set<String> = emptySet(),
    val lastNetworkType: String = "",
    val lastAction: String = "",
    val lastActionTimestamp: Long = 0L,
    val currentSsid: String = ""
)
