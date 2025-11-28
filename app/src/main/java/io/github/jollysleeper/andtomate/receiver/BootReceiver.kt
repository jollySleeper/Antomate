package io.github.jollysleeper.andtomate.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import io.github.jollysleeper.andtomate.data.SettingsRepository
import io.github.jollysleeper.andtomate.service.NetworkMonitorService
import io.github.jollysleeper.andtomate.util.ServiceUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver that handles device boot completion.
 * Restarts the NetworkMonitorService if monitoring was previously enabled.
 */
class BootReceiver : BroadcastReceiver() {

    private val TAG = "BootReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.i(TAG, "Device boot completed, checking if monitoring should be restarted")

            // Use goAsync() to handle long-running operation properly
            val pendingResult = goAsync()
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settingsRepository = SettingsRepository(context)
                    val isEnabled = settingsRepository.isMonitoringEnabled()
                    
                    if (isEnabled) {
                        Log.i(TAG, "Monitoring was enabled, restarting NetworkMonitorService")
                        ServiceUtils.startService(context, NetworkMonitorService::class.java)
                    } else {
                        Log.i(TAG, "Monitoring was not enabled, not starting service")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error handling boot completion", e)
                } finally {
                    // Always finish the pending result
                    pendingResult.finish()
                }
            }
        }
    }
}
