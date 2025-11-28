package io.github.jollysleeper.andtomate.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import io.github.jollysleeper.andtomate.util.Constants
import io.github.jollysleeper.andtomate.util.SsidUtils

/**
 * Monitors network connectivity changes and notifies listeners.
 * Tracks transitions between Wi-Fi, Mobile data, and other network types.
 * Also tracks WiFi SSID changes for filtering purposes.
 */
class NetworkMonitor(private val context: Context) {

    private val TAG = "NetworkMonitor"

    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    @Volatile
    private var currentNetworkType: String = Constants.NetworkType.NONE
    
    @Volatile
    private var currentSsid: String? = null
    
    @Volatile
    private var currentNetwork: Network? = null
    
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    /**
     * Callback invoked when network type or SSID changes.
     * Parameters: networkType, ssid (null if not WiFi or unavailable)
     */
    var onNetworkChanged: ((networkType: String, ssid: String?) -> Unit)? = null

    fun startMonitoring() {
        if (networkCallback != null) {
            Log.w(TAG, "Network monitoring already started")
            return
        }

        val networkRequest = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                handleNetworkChange(network, "AVAILABLE")
            }

            override fun onLost(network: Network) {
                super.onLost(network)
                // When network is lost, check what the active network is now
                checkCurrentNetwork()
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                super.onCapabilitiesChanged(network, networkCapabilities)
                handleNetworkChange(network, "CAPABILITIES_CHANGED")
            }
        }

        try {
            connectivityManager.registerNetworkCallback(networkRequest, networkCallback!!)
            Log.i(TAG, "Network monitoring started")

            // Check initial network state
            checkCurrentNetwork()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start network monitoring", e)
        }
    }

    fun stopMonitoring() {
        networkCallback?.let { callback ->
            try {
                connectivityManager.unregisterNetworkCallback(callback)
                Log.i(TAG, "Network monitoring stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to stop network monitoring", e)
            }
        }
        networkCallback = null
    }

    private fun handleNetworkChange(network: Network, reason: String) {
        val networkCapabilities = connectivityManager.getNetworkCapabilities(network)
        val newNetworkType = getNetworkType(networkCapabilities)
        val newSsid = if (newNetworkType == Constants.NetworkType.WIFI) {
            SsidUtils.getCurrentSsid(context)
        } else {
            null
        }

        Log.d(TAG, "Network change detected: $newNetworkType, SSID: ${newSsid ?: "N/A"} (reason: $reason)")

        // Detect if network actually changed:
        // 1. Network type changed (WiFi -> Mobile, etc.)
        // 2. SSID changed (when available)
        // 3. Network object changed (different WiFi network, even without SSID)
        val networkChanged = currentNetwork != network
        val typeChanged = newNetworkType != currentNetworkType
        val ssidChanged = newSsid != null && newSsid != currentSsid

        val shouldNotify = networkChanged || typeChanged || ssidChanged

        if (shouldNotify) {
            Log.i(TAG, "🔄 Network change confirmed! Notifying service: $newNetworkType, SSID: ${newSsid ?: "N/A"} (networkChanged=$networkChanged, typeChanged=$typeChanged, ssidChanged=$ssidChanged)")
            currentNetwork = network
            currentNetworkType = newNetworkType
            currentSsid = newSsid
            onNetworkChanged?.invoke(newNetworkType, newSsid)
        } else {
            Log.d(TAG, "Same network, skipping notification (capabilities changed but network didn't)")
        }
    }

    private fun checkCurrentNetwork() {
        val activeNetwork = connectivityManager.activeNetwork
        val networkCapabilities = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val newNetworkType = getNetworkType(networkCapabilities)
        val newSsid = if (newNetworkType == Constants.NetworkType.WIFI) {
            SsidUtils.getCurrentSsid(context)
        } else {
            null
        }

        Log.d(TAG, "Current network check: $newNetworkType, SSID: ${newSsid ?: "N/A"}")

        // Same logic as handleNetworkChange
        val networkChanged = activeNetwork != currentNetwork
        val typeChanged = newNetworkType != currentNetworkType
        val ssidChanged = newSsid != null && newSsid != currentSsid

        if (networkChanged || typeChanged || ssidChanged) {
            Log.i(TAG, "🔄 Initial network detected, notifying service: $newNetworkType")
            currentNetwork = activeNetwork
            currentNetworkType = newNetworkType
            currentSsid = newSsid
            onNetworkChanged?.invoke(newNetworkType, newSsid)
        }
    }

    private fun getNetworkType(capabilities: NetworkCapabilities?): String {
        if (capabilities == null) {
            return Constants.NetworkType.NONE
        }

        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Constants.NetworkType.MOBILE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Constants.NetworkType.WIFI
            else -> Constants.NetworkType.OTHER
        }
    }
}
