package io.github.jollysleeper.andtomate.service.automation

import io.github.jollysleeper.andtomate.util.Constants

/**
 * Registry for automation modes.
 * 
 * To add a new VPN/mode:
 * 1. Create a new class implementing AutomationMode
 * 2. Add it to the modes map in this registry
 * 3. Add the mode ID to Constants.AutomationMode
 * 4. Update UI components to show the new mode option
 * 
 * That's it! The NetworkMonitorService will automatically use the new mode.
 */
object ModeRegistry {
    
    private var modes: Map<String, AutomationMode> = emptyMap()
    
    /**
     * Initialize the registry with available modes.
     * Called once during service startup.
     * 
     * @param getHostname Lambda to get the Private DNS hostname from settings
     */
    fun initialize(getHostname: suspend () -> String) {
        modes = mapOf(
            Constants.AutomationMode.TAILSCALE to TailscaleMode(),
            Constants.AutomationMode.PRIVATE_DNS to PrivateDnsMode(getHostname)
            
            // To add a new VPN, just add it here:
            // Constants.AutomationMode.WIREGUARD to WireGuardMode(),
            // Constants.AutomationMode.OPENVPN to OpenVpnMode(),
        )
    }
    
    /**
     * Get the automation mode for the given mode ID.
     * 
     * @param modeId The mode identifier (from Constants.AutomationMode)
     * @return The mode implementation, or TailscaleMode as fallback
     */
    fun getMode(modeId: String): AutomationMode {
        return modes[modeId] ?: modes[Constants.AutomationMode.TAILSCALE]!!
    }
    
    /**
     * Get all available mode IDs.
     */
    fun getAvailableModes(): List<String> = modes.keys.toList()
    
    /**
     * Check if a mode is available.
     */
    fun hasMode(modeId: String): Boolean = modes.containsKey(modeId)
}

