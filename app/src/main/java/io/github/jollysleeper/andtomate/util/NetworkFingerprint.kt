package io.github.jollysleeper.andtomate.util

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log

/**
 * Network fingerprinting utility for detecting home network without SSID.
 * Uses network properties (gateway, DNS, IP range) instead of network name.
 * 
 * **No location permission required!**
 * 
 * This is an advanced feature that allows privacy-conscious users to identify
 * their home network without enabling location services.
 */
object NetworkFingerprint {
    
    private const val TAG = "NetworkFingerprint"
    
    /**
     * Data class representing a network's fingerprint.
     */
    data class Fingerprint(
        val gatewayIp: String? = null,
        val dnsServer: String? = null,
        val ipSubnet: String? = null,  // e.g., "192.168.1" (first 3 octets)
        val subnetMask: String? = null,
        val label: String? = null  // User-friendly name like "Home WiFi", "Office"
    ) {
        /**
         * Checks if this fingerprint matches another fingerprint.
         * Returns true if at least 2 properties match (configurable).
         */
        fun matches(other: Fingerprint, minMatchCount: Int = 2): Boolean {
            var matchCount = 0
            
            if (gatewayIp != null && gatewayIp == other.gatewayIp) {
                Log.d(TAG, "Gateway match: $gatewayIp")
                matchCount++
            }
            
            if (dnsServer != null && dnsServer == other.dnsServer) {
                Log.d(TAG, "DNS server match: $dnsServer")
                matchCount++
            }
            
            if (ipSubnet != null && ipSubnet == other.ipSubnet) {
                Log.d(TAG, "IP subnet match: $ipSubnet")
                matchCount++
            }
            
            if (subnetMask != null && subnetMask == other.subnetMask) {
                Log.d(TAG, "Subnet mask match: $subnetMask")
                matchCount++
            }
            
            val isMatch = matchCount >= minMatchCount
            Log.d(TAG, "Fingerprint match result: $isMatch ($matchCount/$minMatchCount matches)")
            return isMatch
        }
        
        /**
         * Checks if this fingerprint is valid (has at least some data).
         */
        fun isValid(): Boolean {
            return gatewayIp != null || dnsServer != null || ipSubnet != null
        }
        
        override fun toString(): String {
            return "Fingerprint(gateway=$gatewayIp, dns=$dnsServer, subnet=$ipSubnet, mask=$subnetMask)"
        }
    }
    
    /**
     * Gets the current network's fingerprint.
     * Returns null if not on WiFi or unable to get network info.
     * 
     * **Does NOT require location permission!**
     */
    fun getCurrentFingerprint(context: Context): Fingerprint? {
        Log.d(TAG, "Getting current network fingerprint...")
        
        return try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            
            // Check if WiFi is enabled
            if (!wifiManager.isWifiEnabled) {
                Log.d(TAG, "WiFi is disabled")
                return null
            }
            
            val dhcpInfo = wifiManager.dhcpInfo
            
            if (dhcpInfo == null) {
                Log.w(TAG, "DHCP info is null")
                return null
            }
            
            // Convert integer IPs to readable format
            val gateway = intToIp(dhcpInfo.gateway)
            val dns = intToIp(dhcpInfo.dns1)
            val ipAddress = intToIp(dhcpInfo.ipAddress)
            val netmask = intToIp(dhcpInfo.netmask)
            
            // Extract subnet (first 3 octets) from IP address
            val subnet = ipAddress?.let { extractSubnet(it) }
            
            Log.d(TAG, "Network info - Gateway: $gateway, DNS: $dns, IP: $ipAddress, Subnet: $subnet, Netmask: $netmask")
            
            val fingerprint = Fingerprint(
                gatewayIp = gateway,
                dnsServer = dns,
                ipSubnet = subnet,
                subnetMask = netmask
            )
            
            Log.i(TAG, "Current fingerprint: $fingerprint")
            
            if (!fingerprint.isValid()) {
                Log.w(TAG, "Fingerprint is invalid (no data)")
                return null
            }
            
            fingerprint
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get network fingerprint", e)
            null
        }
    }
    
    /**
     * Checks if the current network matches the given fingerprint.
     */
    fun isOnNetwork(context: Context, targetFingerprint: Fingerprint, minMatchCount: Int = 2): Boolean {
        val currentFingerprint = getCurrentFingerprint(context) ?: return false
        return currentFingerprint.matches(targetFingerprint, minMatchCount)
    }
    
    /**
     * Converts an integer IP address to string format.
     */
    private fun intToIp(ip: Int): String? {
        if (ip == 0) return null
        
        return try {
            String.format(
                "%d.%d.%d.%d",
                ip and 0xff,
                ip shr 8 and 0xff,
                ip shr 16 and 0xff,
                ip shr 24 and 0xff
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to convert IP: $ip", e)
            null
        }
    }
    
    /**
     * Extracts subnet (first 3 octets) from an IP address.
     * Example: "192.168.1.100" -> "192.168.1"
     */
    private fun extractSubnet(ip: String): String? {
        return try {
            val parts = ip.split(".")
            if (parts.size >= 3) {
                "${parts[0]}.${parts[1]}.${parts[2]}"
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract subnet from: $ip", e)
            null
        }
    }
    
    /**
     * Serializes fingerprint to string for storage.
     * Format: "gateway|dns|subnet|netmask|label"
     */
    fun serialize(fingerprint: Fingerprint): String {
        return listOf(
            fingerprint.gatewayIp ?: "",
            fingerprint.dnsServer ?: "",
            fingerprint.ipSubnet ?: "",
            fingerprint.subnetMask ?: "",
            fingerprint.label ?: ""
        ).joinToString("|")
    }
    
    /**
     * Deserializes fingerprint from string.
     */
    fun deserialize(data: String): Fingerprint? {
        return try {
            val parts = data.split("|")
            // Support old format (4 parts) and new format (5 parts with label)
            if (parts.size < 4) return null
            
            Fingerprint(
                gatewayIp = parts[0].ifEmpty { null },
                dnsServer = parts[1].ifEmpty { null },
                ipSubnet = parts[2].ifEmpty { null },
                subnetMask = parts[3].ifEmpty { null },
                label = if (parts.size > 4) parts[4].ifEmpty { null } else null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to deserialize fingerprint: $data", e)
            null
        }
    }
}

