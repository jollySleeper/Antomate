package io.github.jollysleeper.andtomate.util

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast

/**
 * Utility functions for service management to avoid code duplication (DRY principle).
 */
object ServiceUtils {
    
    private const val TAG = "ServiceUtils"
    
    /**
     * Opens the Tailscale app.
     * @return true if successfully launched, false otherwise
     */
    fun openTailscaleApp(context: Context): Boolean {
        val intent = Intent().apply {
            setClassName(Constants.Tailscale.PACKAGE_NAME, "${Constants.Tailscale.PACKAGE_NAME}.MainActivity")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Log.d(TAG, "Opened Tailscale app")
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not open Tailscale app", e)
            false
        }
    }
    
    /**
     * Shows a toast message on the main thread (safe to call from any thread).
     */
    fun showToast(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Starts a service using the appropriate method based on Android version.
     * On Android O+ (API 26+), uses startForegroundService().
     * On older versions, uses startService().
     *
     * @param context The context to start the service from
     * @param serviceClass The service class to start
     * @return true if the service was started successfully, false otherwise
     */
    fun <T> startService(context: Context, serviceClass: Class<T>): Boolean {
        return try {
            val intent = Intent(context, serviceClass)

            context.startForegroundService(intent)

            Log.d(TAG, "Started service: ${serviceClass.simpleName}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start service: ${serviceClass.simpleName}", e)
            false
        }
    }
    
    /**
     * Stops a service.
     *
     * @param context The context to stop the service from
     * @param serviceClass The service class to stop
     * @return true if the service was stopped successfully, false otherwise
     */
    fun <T> stopService(context: Context, serviceClass: Class<T>): Boolean {
        return try {
            val intent = Intent(context, serviceClass)
            context.stopService(intent)
            
            Log.d(TAG, "Stopped service: ${serviceClass.simpleName}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop service: ${serviceClass.simpleName}", e)
            false
        }
    }
}

