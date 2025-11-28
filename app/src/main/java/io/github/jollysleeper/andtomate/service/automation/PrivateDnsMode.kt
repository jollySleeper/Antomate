package io.github.jollysleeper.andtomate.service.automation

import android.content.Context
import android.util.Log
import io.github.jollysleeper.andtomate.service.PrivateDnsController
import io.github.jollysleeper.andtomate.util.Constants

/**
 * Private DNS automation mode.
 * 
 * Behavior:
 * - Mobile Data: Enable Private DNS
 * - Trusted WiFi: Disable Private DNS
 * - Untrusted WiFi: Enable Private DNS (security)
 * 
 * Requires WRITE_SECURE_SETTINGS permission via ADB.
 */
class PrivateDnsMode(
    private val getHostname: suspend () -> String
) : AutomationMode {
    
    override val modeId: String = Constants.AutomationMode.PRIVATE_DNS
    override val displayName: String = "Private DNS"
    
    companion object {
        private const val TAG = "PrivateDnsMode"
    }
    
    override suspend fun onMobileData(context: Context): AutomationResult {
        Log.i(TAG, "Mobile data detected - Enabling Private DNS")
        
        val hostname = getHostname()
        if (hostname.isBlank()) {
            return AutomationResult(
                success = false,
                title = "⚠️ Private DNS Not Configured",
                message = "Please set a DNS hostname in settings",
                actionType = Constants.Actions.DNS_ENABLED
            )
        }
        
        val success = PrivateDnsController.enablePrivateDns(context, hostname)
        
        return if (success) {
            AutomationResult(
                success = true,
                title = "🔒 Private DNS Enabled",
                message = "Using $hostname on mobile data",
                actionType = Constants.Actions.DNS_ENABLED
            )
        } else {
            AutomationResult(
                success = false,
                title = "❌ Private DNS Failed",
                message = "Check permissions in logs",
                actionType = Constants.Actions.DNS_ENABLED
            )
        }
    }
    
    override suspend fun onTrustedWifi(context: Context, networkName: String): AutomationResult {
        Log.i(TAG, "Trusted WiFi detected ($networkName) - Disabling Private DNS")
        
        val success = PrivateDnsController.disablePrivateDns(context)
        
        return if (success) {
            AutomationResult(
                success = true,
                title = "📶 Private DNS Disabled",
                message = "Connected to trusted: $networkName",
                actionType = Constants.Actions.DNS_DISABLED
            )
        } else {
            AutomationResult(
                success = false,
                title = "❌ Private DNS Failed",
                message = "Check permissions in logs",
                actionType = Constants.Actions.DNS_DISABLED
            )
        }
    }
    
    override suspend fun onUntrustedWifi(context: Context, ssid: String?): AutomationResult {
        val networkDesc = ssid ?: "Unknown network"
        Log.i(TAG, "Untrusted WiFi ($networkDesc) - Enabling Private DNS")
        
        val hostname = getHostname()
        if (hostname.isBlank()) {
            return AutomationResult(
                success = false,
                title = "⚠️ Private DNS Not Configured",
                message = "Please set a DNS hostname in settings",
                actionType = Constants.Actions.DNS_ENABLED
            )
        }
        
        val success = PrivateDnsController.enablePrivateDns(context, hostname)
        
        return if (success) {
            AutomationResult(
                success = true,
                title = "🔒 Private DNS Enabled",
                message = "Using $hostname on $networkDesc",
                actionType = Constants.Actions.DNS_ENABLED
            )
        } else {
            AutomationResult(
                success = false,
                title = "❌ Private DNS Failed",
                message = "Check permissions in logs",
                actionType = Constants.Actions.DNS_ENABLED
            )
        }
    }
}

