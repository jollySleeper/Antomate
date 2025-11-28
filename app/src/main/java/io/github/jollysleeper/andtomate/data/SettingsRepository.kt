package io.github.jollysleeper.andtomate.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import io.github.jollysleeper.andtomate.util.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Repository for managing app settings using DataStore.
 * Provides error handling for all DataStore operations.
 */
class SettingsRepository(private val context: Context) {

    private val TAG = "SettingsRepository"

    private object PreferencesKeys {
        val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
        val AUTOMATION_MODE = stringPreferencesKey("automation_mode")
        val PRIVATE_DNS_HOSTNAME = stringPreferencesKey("private_dns_hostname")
        val WHITELISTED_SSIDS = stringPreferencesKey("whitelisted_ssids")
        val TRUSTED_NETWORK_FINGERPRINTS = stringPreferencesKey("trusted_network_fingerprints")
        val LAST_NETWORK_TYPE = stringPreferencesKey("last_network_type")
        val LAST_ACTION = stringPreferencesKey("last_action")
        val LAST_ACTION_TIMESTAMP = longPreferencesKey("last_action_timestamp")
        val CURRENT_SSID = stringPreferencesKey("current_ssid")
    }

    /**
     * Flow of app settings with error handling.
     * On error, emits default AppSettings.
     */
    val settingsFlow: Flow<AppSettings> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading preferences", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val whitelistedSsidsString = preferences[PreferencesKeys.WHITELISTED_SSIDS] ?: ""
            val whitelistedSsids = if (whitelistedSsidsString.isNotEmpty()) {
                whitelistedSsidsString.split(Constants.Ssid.DELIMITER).toSet()
            } else {
                emptySet()
            }
            
            val trustedFingerprintsString = preferences[PreferencesKeys.TRUSTED_NETWORK_FINGERPRINTS] ?: ""
            val trustedFingerprints = if (trustedFingerprintsString.isNotEmpty()) {
                trustedFingerprintsString.split(Constants.Ssid.DELIMITER).toSet()
            } else {
                emptySet()
            }
            
            AppSettings(
                isMonitoringEnabled = preferences[PreferencesKeys.MONITORING_ENABLED] ?: false,
                automationMode = preferences[PreferencesKeys.AUTOMATION_MODE] ?: Constants.AutomationMode.TAILSCALE,
                privateDnsHostname = preferences[PreferencesKeys.PRIVATE_DNS_HOSTNAME] ?: "",
                whitelistedSsids = whitelistedSsids,
                trustedNetworkFingerprints = trustedFingerprints,
                lastNetworkType = preferences[PreferencesKeys.LAST_NETWORK_TYPE] ?: "",
                lastAction = preferences[PreferencesKeys.LAST_ACTION] ?: "",
                lastActionTimestamp = preferences[PreferencesKeys.LAST_ACTION_TIMESTAMP] ?: 0L,
                currentSsid = preferences[PreferencesKeys.CURRENT_SSID] ?: ""
            )
        }

    /**
     * Enables or disables monitoring.
     * Returns true if successful, false otherwise.
     */
    suspend fun setMonitoringEnabled(enabled: Boolean): Boolean {
        return try {
            context.dataStore.edit { preferences ->
                preferences[PreferencesKeys.MONITORING_ENABLED] = enabled
            }
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to save monitoring state", e)
            false
        }
    }

    /**
     * Updates the last action and network type.
     * Returns true if successful, false otherwise.
     */
    suspend fun updateLastAction(action: String, networkType: String): Boolean {
        return try {
            val timestamp = System.currentTimeMillis()
            context.dataStore.edit { preferences ->
                preferences[PreferencesKeys.LAST_ACTION] = action
                preferences[PreferencesKeys.LAST_NETWORK_TYPE] = networkType
                preferences[PreferencesKeys.LAST_ACTION_TIMESTAMP] = timestamp
            }
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to update last action", e)
            false
        }
    }

    /**
     * Checks if monitoring is currently enabled.
     * Returns false on error.
     */
    suspend fun isMonitoringEnabled(): Boolean {
        return try {
            context.dataStore.data.firstOrNull()
                ?.get(PreferencesKeys.MONITORING_ENABLED) ?: false
        } catch (e: IOException) {
            Log.e(TAG, "Failed to read monitoring state", e)
            false
        }
    }

    /**
     * Sets the automation mode (TAILSCALE or PRIVATE_DNS).
     * Returns true if successful, false otherwise.
     */
    suspend fun setAutomationMode(mode: String): Boolean {
        return try {
            context.dataStore.edit { preferences ->
                preferences[PreferencesKeys.AUTOMATION_MODE] = mode
            }
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to save automation mode", e)
            false
        }
    }

    /**
     * Sets the Private DNS hostname.
     * Returns true if successful, false otherwise.
     */
    suspend fun setPrivateDnsHostname(hostname: String): Boolean {
        return try {
            context.dataStore.edit { preferences ->
                preferences[PreferencesKeys.PRIVATE_DNS_HOSTNAME] = hostname
            }
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to save Private DNS hostname", e)
            false
        }
    }

    /**
     * Gets the current automation mode.
     * Returns TAILSCALE as default on error.
     */
    suspend fun getAutomationMode(): String {
        return try {
            context.dataStore.data.firstOrNull()
                ?.get(PreferencesKeys.AUTOMATION_MODE) ?: Constants.AutomationMode.TAILSCALE
        } catch (e: IOException) {
            Log.e(TAG, "Failed to read automation mode", e)
            Constants.AutomationMode.TAILSCALE
        }
    }

    /**
     * Gets the current Private DNS hostname.
     * Returns empty string on error.
     */
    suspend fun getPrivateDnsHostname(): String {
        return try {
            context.dataStore.data.firstOrNull()
                ?.get(PreferencesKeys.PRIVATE_DNS_HOSTNAME) ?: ""
        } catch (e: IOException) {
            Log.e(TAG, "Failed to read Private DNS hostname", e)
            ""
        }
    }
    
    /**
     * Adds an SSID to the whitelist.
     * Returns true if successful, false otherwise.
     */
    suspend fun addWhitelistedSsid(ssid: String): Boolean {
        return try {
            context.dataStore.edit { preferences ->
                val currentSsids = preferences[PreferencesKeys.WHITELISTED_SSIDS] ?: ""
                val ssidSet = if (currentSsids.isNotEmpty()) {
                    currentSsids.split(Constants.Ssid.DELIMITER).toMutableSet()
                } else {
                    mutableSetOf()
                }
                ssidSet.add(ssid)
                preferences[PreferencesKeys.WHITELISTED_SSIDS] = ssidSet.joinToString(Constants.Ssid.DELIMITER)
            }
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to add whitelisted SSID", e)
            false
        }
    }
    
    /**
     * Removes an SSID from the whitelist.
     * Returns true if successful, false otherwise.
     */
    suspend fun removeWhitelistedSsid(ssid: String): Boolean {
        return try {
            context.dataStore.edit { preferences ->
                val currentSsids = preferences[PreferencesKeys.WHITELISTED_SSIDS] ?: ""
                val ssidSet = if (currentSsids.isNotEmpty()) {
                    currentSsids.split(Constants.Ssid.DELIMITER).toMutableSet()
                } else {
                    mutableSetOf()
                }
                ssidSet.remove(ssid)
                preferences[PreferencesKeys.WHITELISTED_SSIDS] = ssidSet.joinToString(Constants.Ssid.DELIMITER)
            }
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to remove whitelisted SSID", e)
            false
        }
    }
    
    /**
     * Gets the current set of whitelisted SSIDs.
     * Returns empty set on error.
     */
    suspend fun getWhitelistedSsids(): Set<String> {
        return try {
            val ssidsString = context.dataStore.data.firstOrNull()
                ?.get(PreferencesKeys.WHITELISTED_SSIDS) ?: ""
            if (ssidsString.isNotEmpty()) {
                ssidsString.split(Constants.Ssid.DELIMITER).toSet()
            } else {
                emptySet()
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to read whitelisted SSIDs", e)
            emptySet()
        }
    }
    
    /**
     * Updates the current SSID.
     * Returns true if successful, false otherwise.
     */
    suspend fun updateCurrentSsid(ssid: String): Boolean {
        return try {
            context.dataStore.edit { preferences ->
                preferences[PreferencesKeys.CURRENT_SSID] = ssid
            }
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to update current SSID", e)
            false
        }
    }
    
    /**
     * Adds a trusted network fingerprint.
     * Returns true if successful, false otherwise.
     */
    suspend fun addTrustedNetworkFingerprint(fingerprint: String): Boolean {
        return try {
            context.dataStore.edit { preferences ->
                val current = preferences[PreferencesKeys.TRUSTED_NETWORK_FINGERPRINTS] ?: ""
                val currentSet = if (current.isNotEmpty()) {
                    current.split(Constants.Ssid.DELIMITER).toMutableSet()
                } else {
                    mutableSetOf()
                }
                currentSet.add(fingerprint)
                preferences[PreferencesKeys.TRUSTED_NETWORK_FINGERPRINTS] = currentSet.joinToString(Constants.Ssid.DELIMITER)
            }
            Log.i(TAG, "Trusted network fingerprint added")
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to add trusted network fingerprint", e)
            false
        }
    }
    
    /**
     * Removes a trusted network fingerprint.
     * Returns true if successful, false otherwise.
     */
    suspend fun removeTrustedNetworkFingerprint(fingerprint: String): Boolean {
        return try {
            context.dataStore.edit { preferences ->
                val current = preferences[PreferencesKeys.TRUSTED_NETWORK_FINGERPRINTS] ?: ""
                val currentSet = if (current.isNotEmpty()) {
                    current.split(Constants.Ssid.DELIMITER).toMutableSet()
                } else {
                    mutableSetOf()
                }
                currentSet.remove(fingerprint)
                preferences[PreferencesKeys.TRUSTED_NETWORK_FINGERPRINTS] = currentSet.joinToString(Constants.Ssid.DELIMITER)
            }
            Log.i(TAG, "Trusted network fingerprint removed")
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to remove trusted network fingerprint", e)
            false
        }
    }
    
    /**
     * Gets all trusted network fingerprints.
     * Returns empty set if none configured.
     */
    suspend fun getTrustedNetworkFingerprints(): Set<String> {
        return try {
            val preferences = context.dataStore.data.firstOrNull()
            val fingerprintsString = preferences?.get(PreferencesKeys.TRUSTED_NETWORK_FINGERPRINTS) ?: ""
            if (fingerprintsString.isNotEmpty()) {
                fingerprintsString.split(Constants.Ssid.DELIMITER).toSet()
            } else {
                emptySet()
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to get trusted network fingerprints", e)
            emptySet()
        }
    }
}
