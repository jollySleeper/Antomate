package io.github.jollysleeper.andtomate.service

import android.content.Context
import android.provider.Settings
import android.util.Log
import io.github.jollysleeper.andtomate.util.Constants

/**
 * Controller for managing Private DNS settings on Android.
 * 
 * IMPORTANT: Changing Private DNS requires WRITE_SECURE_SETTINGS permission,
 * which must be granted via ADB:
 * adb shell pm grant io.github.jollysleeper.andtomate android.permission.WRITE_SECURE_SETTINGS
 * 
 * Private DNS was introduced in Android 9 (API 28) and allows automatic DNS-over-TLS.
 */
object PrivateDnsController {
    private const val TAG = "PrivateDnsController"
    
    /**
     * Enables Private DNS with the specified hostname on mobile data.
     * @param context Application context
     * @param hostname The Private DNS hostname (e.g., "dns.example.com")
     * @return true if successful, false otherwise
     */
    fun enablePrivateDns(context: Context, hostname: String): Boolean {
        if (hostname.isBlank()) {
            Log.e(TAG, "Cannot enable Private DNS: hostname is empty")
            return false
        }
        
        return try {
            // Set Private DNS mode to "hostname" mode
            Settings.Global.putString(
                context.contentResolver,
                "private_dns_mode",
                Constants.PrivateDns.MODE_HOSTNAME
            )
            
            // Set the Private DNS hostname
            Settings.Global.putString(
                context.contentResolver,
                "private_dns_specifier",
                hostname
            )
            
            Log.i(TAG, "Private DNS enabled with hostname: $hostname")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: Missing WRITE_SECURE_SETTINGS permission", e)
            Log.e(TAG, "Run: adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enable Private DNS", e)
            false
        }
    }
    
    /**
     * Disables Private DNS (sets to "off" mode) on WiFi.
     * @param context Application context
     * @return true if successful, false otherwise
     */
    fun disablePrivateDns(context: Context): Boolean {
        return try {
            // Set Private DNS mode to "off"
            Settings.Global.putString(
                context.contentResolver,
                "private_dns_mode",
                Constants.PrivateDns.MODE_OFF
            )
            
            // Clear the hostname specifier
            Settings.Global.putString(
                context.contentResolver,
                "private_dns_specifier",
                ""
            )
            
            Log.i(TAG, "Private DNS disabled")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: Missing WRITE_SECURE_SETTINGS permission", e)
            Log.e(TAG, "Run: adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to disable Private DNS", e)
            false
        }
    }
    
    /**
     * Checks if WRITE_SECURE_SETTINGS permission is granted.
     * @param context Application context
     * @return true if permission is granted, false otherwise
     */
    fun hasPermission(context: Context): Boolean {
        return try {
            // Try to read the current mode first
            val currentMode = Settings.Global.getString(
                context.contentResolver,
                "private_dns_mode"
            ) ?: "opportunistic"
            
            // Try to write the same value back (this tests write permission)
            Settings.Global.putString(
                context.contentResolver,
                "private_dns_mode",
                currentMode
            )
            
            Log.d(TAG, "WRITE_SECURE_SETTINGS permission: GRANTED")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "WRITE_SECURE_SETTINGS permission: DENIED", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error checking WRITE_SECURE_SETTINGS permission", e)
            false
        }
    }
}

