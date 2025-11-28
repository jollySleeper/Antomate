package io.github.jollysleeper.andtomate.service.automation

import android.content.Context
import android.util.Log
import io.github.jollysleeper.andtomate.service.TailscaleController
import io.github.jollysleeper.andtomate.util.Constants
import io.github.jollysleeper.andtomate.util.ServiceUtils
import kotlinx.coroutines.delay

/**
 * Tailscale VPN automation mode.
 * 
 * Behavior:
 * - Mobile Data: Connect VPN
 * - Trusted WiFi: Disconnect VPN
 * - Untrusted WiFi: Keep VPN connected (security)
 * 
 * Note: Due to Tailscale's background execution limitations,
 * we must open the app before sending broadcast intents.
 */
class TailscaleMode : AutomationMode {
    
    override val modeId: String = Constants.AutomationMode.TAILSCALE
    override val displayName: String = "Tailscale VPN"
    
    companion object {
        private const val TAG = "TailscaleMode"
        private const val TAILSCALE_INIT_DELAY_MS = 2000L
    }
    
    override suspend fun onMobileData(context: Context): AutomationResult {
        Log.i(TAG, "Mobile data detected - Connecting VPN")
        
        // Open Tailscale app first (required workaround)
        ServiceUtils.openTailscaleApp(context)
        delay(TAILSCALE_INIT_DELAY_MS)
        
        TailscaleController.connectVpn(context)
        
        return AutomationResult(
            success = true,
            title = "🔗 VPN Connected",
            message = "Switched to mobile data",
            actionType = Constants.Actions.CONNECT
        )
    }
    
    override suspend fun onTrustedWifi(context: Context, networkName: String): AutomationResult {
        Log.i(TAG, "Trusted WiFi detected ($networkName) - Disconnecting VPN")
        
        // Open Tailscale app first (required workaround)
        ServiceUtils.openTailscaleApp(context)
        delay(TAILSCALE_INIT_DELAY_MS)
        
        TailscaleController.disconnectVpn(context)
        
        return AutomationResult(
            success = true,
            title = "📶 VPN Disconnected",
            message = "Connected to trusted: $networkName",
            actionType = Constants.Actions.DISCONNECT
        )
    }
    
    override suspend fun onUntrustedWifi(context: Context, ssid: String?): AutomationResult {
        val networkDesc = ssid ?: "Unknown network"
        Log.i(TAG, "Untrusted WiFi ($networkDesc) - Keeping VPN connected")
        
        // Don't disconnect - keep VPN connected for security
        // No action needed, just notify user
        
        return AutomationResult(
            success = true,
            title = "🔒 VPN Stays Connected",
            message = "$networkDesc - Add to trusted to auto-disconnect",
            actionType = Constants.Actions.CONNECT // VPN remains connected
        )
    }
}

