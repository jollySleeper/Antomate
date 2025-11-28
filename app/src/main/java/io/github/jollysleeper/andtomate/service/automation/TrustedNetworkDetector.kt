package io.github.jollysleeper.andtomate.service.automation

import android.content.Context
import android.util.Log
import io.github.jollysleeper.andtomate.util.NetworkFingerprint

/**
 * Utility for detecting trusted networks.
 * 
 * Centralizes the logic for checking:
 * 1. Network fingerprints (no location needed)
 * 2. SSID whitelist (requires location)
 * 
 * Used by NetworkMonitorService to determine if current network is trusted.
 */
object TrustedNetworkDetector {
    
    private const val TAG = "TrustedNetworkDetector"
    
    /**
     * Result of trusted network detection.
     */
    sealed class DetectionResult {
        /** Network is trusted - includes the network name */
        data class Trusted(val networkName: String, val method: String) : DetectionResult()
        
        /** Network is not trusted */
        data class Untrusted(val reason: String) : DetectionResult()
    }
    
    /**
     * Check if the current network is trusted.
     * 
     * Priority:
     * 1. Network fingerprints (checked first, no location needed)
     * 2. SSID whitelist (requires location permission)
     * 
     * @param context Application context
     * @param ssid Current SSID (may be null if location permission not granted)
     * @param trustedFingerprints Set of serialized network fingerprints
     * @param whitelistedSsids Set of whitelisted SSIDs
     * @return DetectionResult indicating if network is trusted
     */
    fun detectTrustedNetwork(
        context: Context,
        ssid: String?,
        trustedFingerprints: Set<String>,
        whitelistedSsids: Set<String>
    ): DetectionResult {
        
        // Method 1: Check network fingerprints (no location needed!)
        if (trustedFingerprints.isNotEmpty()) {
            Log.d(TAG, "Checking ${trustedFingerprints.size} network fingerprint(s)")
            
            for (serializedFingerprint in trustedFingerprints) {
                val trustedFingerprint = NetworkFingerprint.deserialize(serializedFingerprint)
                
                if (trustedFingerprint != null) {
                    val isMatch = NetworkFingerprint.isOnNetwork(
                        context,
                        trustedFingerprint,
                        minMatchCount = 2
                    )
                    
                    if (isMatch) {
                        val networkName = trustedFingerprint.label ?: "Fingerprint: ${trustedFingerprint.gatewayIp}"
                        Log.i(TAG, "✅ Fingerprint match: $networkName")
                        return DetectionResult.Trusted(networkName, "fingerprint")
                    }
                }
            }
            Log.d(TAG, "No fingerprint matches")
        }
        
        // Method 2: Check SSID whitelist (requires location)
        if (ssid != null && whitelistedSsids.contains(ssid)) {
            Log.i(TAG, "✅ SSID whitelisted: $ssid")
            return DetectionResult.Trusted(ssid, "ssid")
        }
        
        // No match - network is untrusted
        val reason = when {
            ssid == null && trustedFingerprints.isEmpty() && whitelistedSsids.isEmpty() -> 
                "No trusted networks configured"
            ssid == null -> 
                "SSID unavailable, no fingerprint match"
            else -> 
                "SSID '$ssid' not whitelisted, no fingerprint match"
        }
        
        Log.d(TAG, "❌ Untrusted: $reason")
        return DetectionResult.Untrusted(reason)
    }
}

