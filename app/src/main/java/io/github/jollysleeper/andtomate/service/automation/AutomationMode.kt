package io.github.jollysleeper.andtomate.service.automation

import android.content.Context

/**
 * Strategy interface for network automation modes.
 * Implement this interface to add new VPN/DNS automation modes.
 * 
 * Design Pattern: Strategy Pattern
 * - Each mode encapsulates its own connect/disconnect behavior
 * - NetworkMonitorService delegates to the active mode
 * - Adding new VPNs only requires implementing this interface
 */
interface AutomationMode {
    
    /** Unique identifier for this mode (matches Constants.AutomationMode) */
    val modeId: String
    
    /** Human-readable name for notifications */
    val displayName: String
    
    /**
     * Called when device switches to mobile data.
     * Typically: enable protection (connect VPN / enable DNS)
     */
    suspend fun onMobileData(context: Context): AutomationResult
    
    /**
     * Called when device connects to a TRUSTED WiFi network.
     * Typically: disable protection (disconnect VPN / disable DNS)
     * 
     * @param networkName The name of the trusted network (SSID or fingerprint label)
     */
    suspend fun onTrustedWifi(context: Context, networkName: String): AutomationResult
    
    /**
     * Called when device connects to an UNTRUSTED WiFi network.
     * Typically: keep/enable protection for security
     * 
     * @param ssid The SSID if available, null otherwise
     */
    suspend fun onUntrustedWifi(context: Context, ssid: String?): AutomationResult
}

/**
 * Result of an automation action for consistent notification handling.
 */
data class AutomationResult(
    val success: Boolean,
    val title: String,
    val message: String,
    val actionType: String // For storing in settings (e.g., "CONNECT", "DISCONNECT")
)

