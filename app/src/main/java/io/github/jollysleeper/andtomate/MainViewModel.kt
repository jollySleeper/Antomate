package io.github.jollysleeper.andtomate

import android.app.Application
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.jollysleeper.andtomate.data.AppSettings
import io.github.jollysleeper.andtomate.data.SettingsRepository
import io.github.jollysleeper.andtomate.service.NetworkMonitorService
import io.github.jollysleeper.andtomate.service.PrivateDnsController
import io.github.jollysleeper.andtomate.service.TailscaleController
import io.github.jollysleeper.andtomate.util.Constants
import io.github.jollysleeper.andtomate.util.ServiceUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)

    private val _uiState = MutableStateFlow(AppSettings())
    val uiState: StateFlow<AppSettings> = _uiState.asStateFlow()

    init {
        // Collect settings changes
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.value = settings
            }
        }
    }

    fun toggleMonitoring() {
        viewModelScope.launch {
            val newEnabled = !_uiState.value.isMonitoringEnabled
            settingsRepository.setMonitoringEnabled(newEnabled)

            if (newEnabled) {
                startService()
            } else {
                stopService()
            }
        }
    }

    fun startService() {
        ServiceUtils.startService(getApplication(), NetworkMonitorService::class.java)
    }

    fun stopService() {
        ServiceUtils.stopService(getApplication(), NetworkMonitorService::class.java)
    }

    // TODO: TEMPORARY FIX - Remove when Tailscale fixes their broadcast receiver
    // This workaround opens Tailscale app first, waits for it to initialize,
    // then sends the broadcast and simulates back button to return to our app
    fun sendConnectNow() {
        val context = getApplication<Application>()
        showToast("🔄 Opening Tailscale...")

        // Open Tailscale app
        openTailscaleApp()

        // Wait for Tailscale to initialize, then send broadcast and go back
        viewModelScope.launch(Dispatchers.IO) {
            // Wait 2 seconds for Tailscale to fully launch and initialize
            delay(2000)
            
            withContext(Dispatchers.Main) {
                Log.d("MainViewModel", "Sending connect broadcast to Tailscale")
                TailscaleController.connectVpn(context)
                showToast("📤 Sent connect command to Tailscale")
                
                // Simulate back button to return to our app
                Handler(Looper.getMainLooper()).postDelayed({
                    simulateBackButton()
                }, 500)
                
                viewModelScope.launch {
                    settingsRepository.updateLastAction(
                        Constants.Actions.CONNECT_MANUAL,
                        _uiState.value.lastNetworkType
                    )
                }
            }
        }
    }

    // TODO: TEMPORARY FIX - Remove when Tailscale fixes their broadcast receiver
    // This workaround opens Tailscale app first, waits for it to initialize,
    // then sends the broadcast and simulates back button to return to our app
    fun sendDisconnectNow() {
        val context = getApplication<Application>()
        showToast("🔄 Opening Tailscale...")

        // Open Tailscale app
        openTailscaleApp()

        // Wait for Tailscale to initialize, then send broadcast and go back
        viewModelScope.launch(Dispatchers.IO) {
            // Wait 2 seconds for Tailscale to fully launch and initialize
            delay(2000)
            
            withContext(Dispatchers.Main) {
                Log.d("MainViewModel", "Sending disconnect broadcast to Tailscale")
                TailscaleController.disconnectVpn(context)
                showToast("📤 Sent disconnect command to Tailscale")
                
                // Simulate back button to return to our app
                Handler(Looper.getMainLooper()).postDelayed({
                    simulateBackButton()
                }, 500)
                
                viewModelScope.launch {
                    settingsRepository.updateLastAction(
                        Constants.Actions.DISCONNECT_MANUAL,
                        _uiState.value.lastNetworkType
                    )
                }
            }
        }
    }

    private fun openTailscaleApp() {
        if (!ServiceUtils.openTailscaleApp(getApplication())) {
            showToast("❌ Could not open Tailscale app")
        }
    }

    /**
     * Simulates pressing the back button to return from Tailscale to our app.
     * This is done by sending a broadcast with ACTION_CLOSE_SYSTEM_DIALOGS which
     * causes the current foreground activity (Tailscale) to go to background,
     * revealing our app underneath.
     */
    private fun simulateBackButton() {
        try {
            // Send HOME intent to go back to previous app (ours)
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
            
            // Immediately bring our app back to foreground
            Handler(Looper.getMainLooper()).postDelayed({
                val ourIntent = Intent(getApplication<Application>(), MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                getApplication<Application>().startActivity(ourIntent)
                Log.d("MainViewModel", "Returned to our app via back simulation")
            }, 100)
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to simulate back button", e)
        }
    }

    private fun showToast(message: String) {
        ServiceUtils.showToast(getApplication(), message)
    }

    fun getFormattedTimestamp(timestamp: Long): String {
        if (timestamp == 0L) return "Never"

        val now = System.currentTimeMillis()
        val diff = now - timestamp

        return when {
            diff < 60_000 -> "Just now" // Less than 1 minute
            diff < 3_600_000 -> "${diff / 60_000}m ago" // Minutes
            diff < 86_400_000 -> "${diff / 3_600_000}h ago" // Hours
            else -> "${diff / 86_400_000}d ago" // Days
        }
    }

    fun setAutomationMode(mode: String) {
        viewModelScope.launch {
            settingsRepository.setAutomationMode(mode)
        }
    }

    fun setPrivateDnsHostname(hostname: String) {
        viewModelScope.launch {
            settingsRepository.setPrivateDnsHostname(hostname)
        }
    }

    fun testPrivateDnsEnable() {
        val context = getApplication<Application>()
        val hostname = _uiState.value.privateDnsHostname
        
        if (hostname.isBlank()) {
            showToast("⚠️ Please set a DNS hostname first")
            return
        }
        
        viewModelScope.launch(Dispatchers.IO) {
            val success = PrivateDnsController.enablePrivateDns(context, hostname)
            withContext(Dispatchers.Main) {
                if (success) {
                    showToast("✅ Private DNS enabled with $hostname")
                    settingsRepository.updateLastAction(
                        Constants.Actions.DNS_ENABLED_MANUAL,
                        _uiState.value.lastNetworkType
                    )
                } else {
                    showToast("❌ Failed to enable Private DNS - check logs for permission error")
                }
            }
        }
    }

    fun testPrivateDnsDisable() {
        val context = getApplication<Application>()
        
        viewModelScope.launch(Dispatchers.IO) {
            val success = PrivateDnsController.disablePrivateDns(context)
            withContext(Dispatchers.Main) {
                if (success) {
                    showToast("✅ Private DNS disabled")
                    settingsRepository.updateLastAction(
                        Constants.Actions.DNS_DISABLED_MANUAL,
                        _uiState.value.lastNetworkType
                    )
                } else {
                    showToast("❌ Failed to disable Private DNS - check logs for permission error")
                }
            }
        }
    }

    fun checkPrivateDnsPermission(): Boolean {
        val context = getApplication<Application>()
        return PrivateDnsController.hasPermission(context)
    }
    
    fun hasLocationPermission(): Boolean {
        val context = getApplication<Application>()
        return io.github.jollysleeper.andtomate.util.SsidUtils.hasLocationPermission(context)
    }
    
    fun onLocationPermissionGranted() {
        showToast("✅ Location permission granted - SSID detection enabled")
        // Refresh the service to detect current SSID
        if (_uiState.value.isMonitoringEnabled) {
            stopService()
            startService()
        }
    }
    
    fun onLocationPermissionDenied() {
        showToast("⚠️ Location permission denied - SSID whitelist won't work")
    }
    
    fun addWhitelistedSsid(ssid: String) {
        viewModelScope.launch {
            val cleanedSsid = ssid.trim()
            if (cleanedSsid.isEmpty()) {
                showToast("⚠️ Please enter an SSID")
                return@launch
            }
            
            val success = settingsRepository.addWhitelistedSsid(cleanedSsid)
            if (success) {
                showToast("✅ Added '$cleanedSsid' to whitelist")
            } else {
                showToast("❌ Failed to add SSID to whitelist")
            }
        }
    }
    
    fun removeWhitelistedSsid(ssid: String) {
        viewModelScope.launch {
            val success = settingsRepository.removeWhitelistedSsid(ssid)
            if (success) {
                showToast("✅ Removed '$ssid' from whitelist")
            } else {
                showToast("❌ Failed to remove SSID from whitelist")
            }
        }
    }
    
    fun addCurrentSsidToWhitelist() {
        val currentSsid = _uiState.value.currentSsid
        if (currentSsid.isEmpty()) {
            showToast("⚠️ Not connected to WiFi or SSID unavailable")
            return
        }
        addWhitelistedSsid(currentSsid)
    }
    
    /**
     * Manually refresh the current SSID by querying WiFi state.
     * This is useful when the UI needs to display current SSID before monitoring is enabled.
     */
    fun refreshCurrentSsid() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val ssid = io.github.jollysleeper.andtomate.util.SsidUtils.getCurrentSsid(context)
            settingsRepository.updateCurrentSsid(ssid ?: "")
        }
    }
    
    /**
     * Saves the current network as trusted using fingerprinting (no location needed).
     */
    fun saveCurrentNetworkFingerprint(label: String) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val fingerprint = io.github.jollysleeper.andtomate.util.NetworkFingerprint.getCurrentFingerprint(context)
            
            if (fingerprint == null || !fingerprint.isValid()) {
                showToast("❌ Unable to detect network properties. Make sure you're connected to WiFi.")
                return@launch
            }
            
            // Add user's label to the fingerprint
            val labeledFingerprint = fingerprint.copy(label = label.ifBlank { null })
            val serialized = io.github.jollysleeper.andtomate.util.NetworkFingerprint.serialize(labeledFingerprint)
            val success = settingsRepository.addTrustedNetworkFingerprint(serialized)
            
            if (success) {
                val displayName = label.ifBlank { "Gateway ${fingerprint.gatewayIp}" }
                showToast("✅ Trusted network added: $displayName")
            } else {
                showToast("❌ Failed to add network fingerprint")
            }
        }
    }
    
    /**
     * Removes a trusted network fingerprint.
     */
    fun removeNetworkFingerprint(serializedFingerprint: String) {
        viewModelScope.launch {
            val success = settingsRepository.removeTrustedNetworkFingerprint(serializedFingerprint)
            if (success) {
                showToast("✅ Trusted network removed")
            } else {
                showToast("❌ Failed to remove network fingerprint")
            }
        }
    }
}
