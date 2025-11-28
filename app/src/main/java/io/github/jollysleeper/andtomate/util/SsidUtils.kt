package io.github.jollysleeper.andtomate.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Utility class for SSID-related operations.
 * Uses standard WifiManager API with proper location permission handling.
 * 
 * Note: Android requires location services to be ENABLED for SSID detection (system requirement).
 */
object SsidUtils {
    
    private const val TAG = "SsidUtils"
    
    /**
     * Gets the current WiFi SSID using WifiManager.
     * Returns null if not connected to WiFi, permission denied, or SSID unavailable.
     * 
     * Requirements:
     * - Android 10+: ACCESS_FINE_LOCATION or ACCESS_COARSE_LOCATION permission
     * - Android 10+: Location services must be ENABLED on device
     */
    fun getCurrentSsid(context: Context): String? {
        Log.d(TAG, "getCurrentSsid() called - Android version: ${Build.VERSION.SDK_INT}")
        
        // Check for location permission (required on Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (!hasLocationPermission(context)) {
                Log.w(TAG, "Location permission not granted, cannot get SSID on Android 10+")
                return null
            }
            Log.d(TAG, "Location permission verified ✓")
        }
        
        return try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            Log.d(TAG, "WifiManager obtained")
            
            val wifiInfo: WifiInfo? = wifiManager.connectionInfo
            
            if (wifiInfo == null) {
                Log.w(TAG, "WifiInfo is null - not connected to WiFi?")
                return null
            }
            
            Log.d(TAG, "WifiInfo obtained - Network ID: ${wifiInfo.networkId}")
            
            val ssid = wifiInfo.ssid
            Log.d(TAG, "Raw SSID from WifiInfo: '$ssid'")
            
            val cleaned = cleanSsid(ssid)
            
            if (cleaned != null) {
                Log.i(TAG, "✓ Current SSID detected: '$cleaned'")
            } else {
                Log.w(TAG, "✗ SSID is unknown or empty (raw value was: '$ssid')")
                Log.w(TAG, "   Possible causes: Not connected to WiFi, or Location services disabled on device")
            }
            
            cleaned
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: Missing location permission", e)
            Log.e(TAG, "Exception message: ${e.message}")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get current SSID: ${e.javaClass.simpleName}", e)
            Log.e(TAG, "Exception message: ${e.message}")
            null
        }
    }
    
    /**
     * Checks if location permission is granted.
     * Required for SSID detection on Android 10+.
     * Accepts either FINE or COARSE location permission.
     */
    fun hasLocationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasFineLocation = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            
            val hasCoarseLocation = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            
            // Either permission is sufficient
            val hasPermission = hasFineLocation || hasCoarseLocation
            
            Log.d(TAG, "Location permission check: FINE=$hasFineLocation, COARSE=$hasCoarseLocation, Result=$hasPermission")
            
            hasPermission
        } else {
            true // Not required before Android 10
        }
    }
    
    /**
     * Cleans and normalizes an SSID string.
     * Removes quotes, whitespace, and handles special cases.
     * Returns null if SSID is invalid or unknown.
     */
    private fun cleanSsid(ssid: String?): String? {
        if (ssid == null || ssid.isEmpty()) {
            return null
        }
        
        var cleaned = ssid.trim()
        
        // Remove quotes if present
        if (cleaned.startsWith("\"") && cleaned.endsWith("\"") && cleaned.length > 1) {
            cleaned = cleaned.substring(1, cleaned.length - 1)
        }
        
        // Check for unknown SSID markers
        if (cleaned == Constants.Ssid.UNKNOWN_SSID || 
            cleaned.equals("unknown ssid", ignoreCase = true) ||
            cleaned.isEmpty()) {
            return null
        }
        
        return cleaned
    }
}

