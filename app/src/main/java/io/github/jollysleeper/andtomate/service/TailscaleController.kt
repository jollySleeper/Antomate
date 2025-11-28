package io.github.jollysleeper.andtomate.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import io.github.jollysleeper.andtomate.util.Constants
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Controller for interacting with the Tailscale VPN app via broadcasts.
 * Includes debouncing to prevent rapid connect/disconnect cycles.
 *
 * Thread-safe implementation using atomic variables.
 *
 * TODO: TEMPORARY IMPLEMENTATION - Replace with proper Tailscale API when available
 * Currently uses broadcast intents due to Tailscale's background execution limitations.
 * When Tailscale provides proper API or fixes broadcast handling, replace this approach.
 */
object TailscaleController {

    private const val TAG = "TailscaleController"

    // Thread-safe state management using atomic variables
    private val lastActionTime = AtomicLong(0L)
    private val lastAction = AtomicReference("")

    /**
     * Sends a connect command to the Tailscale VPN app.
     */
    fun connectVpn(context: Context) {
        sendBroadcast(context, Constants.Tailscale.ACTION_CONNECT)
    }

    /**
     * Sends a disconnect command to the Tailscale VPN app.
     */
    fun disconnectVpn(context: Context) {
        sendBroadcast(context, Constants.Tailscale.ACTION_DISCONNECT)
    }

    /**
     * Sends a broadcast intent to the Tailscale app with debouncing.
     *
     * @param context Application context
     * @param action Action to send (CONNECT_VPN or DISCONNECT_VPN)
     */
    private fun sendBroadcast(context: Context, action: String) {
        if (!shouldSendIntent(action)) {
            Log.d(TAG, "Skipping $action broadcast due to debounce")
            return
        }

        val intent = Intent("${Constants.Tailscale.BROADCAST_PREFIX}$action").apply {
            component = ComponentName(
                Constants.Tailscale.PACKAGE_NAME,
                Constants.Tailscale.RECEIVER_CLASS
            )
        }

        try {
            context.sendBroadcast(intent)
            updateLastAction(action)
            Log.i(TAG, "Sent $action broadcast to Tailscale")
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to send $action broadcast - Tailscale app may not be installed", e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error sending $action broadcast", e)
        }
    }

    /**
     * Checks if enough time has passed since the last action or if it's a different action.
     * Implements debouncing to prevent rapid action cycles.
     */
    private fun shouldSendIntent(action: String): Boolean {
        val now = System.currentTimeMillis()
        val lastTime = lastActionTime.get()
        val timeSinceLastAction = now - lastTime

        // Allow if enough time has passed OR if it's a different action
        return timeSinceLastAction > Constants.Service.DEBOUNCE_MS ||
               lastAction.get() != action
    }

    /**
     * Updates the last action timestamp and action type.
     * Thread-safe operation using atomic variables.
     */
    private fun updateLastAction(action: String) {
        lastActionTime.set(System.currentTimeMillis())
        lastAction.set(action)
    }
}
