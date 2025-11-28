package io.github.jollysleeper.andtomate.service

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import io.github.jollysleeper.andtomate.MainActivity
import io.github.jollysleeper.andtomate.R
import io.github.jollysleeper.andtomate.data.SettingsRepository
import io.github.jollysleeper.andtomate.service.automation.AutomationMode
import io.github.jollysleeper.andtomate.service.automation.AutomationResult
import io.github.jollysleeper.andtomate.service.automation.ModeRegistry
import io.github.jollysleeper.andtomate.service.automation.TrustedNetworkDetector
import io.github.jollysleeper.andtomate.util.Constants
import kotlinx.coroutines.*

/**
 * Foreground service that monitors network changes and automatically
 * triggers automation actions based on the selected mode.
 * 
 * Uses Strategy Pattern via AutomationMode interface for easy extensibility.
 * To add a new VPN, implement AutomationMode and register in ModeRegistry.
 */
class NetworkMonitorService : Service() {
    
    companion object {
        private const val TAG = "NetworkMonitorService"
    }

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var networkMonitor: NetworkMonitor
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    private lateinit var currentMode: AutomationMode

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Service created")

        settingsRepository = SettingsRepository(this)
        
        // Initialize mode registry with settings access
        ModeRegistry.initialize { settingsRepository.getPrivateDnsHostname() }
        
        networkMonitor = NetworkMonitor(this).apply {
            onNetworkChanged = { networkType, ssid ->
                Log.d(TAG, "Network changed: type=$networkType, ssid=$ssid")
                handleNetworkChange(networkType, ssid)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "Service started")

        serviceScope.launch {
            if (!settingsRepository.isMonitoringEnabled()) {
                Log.w(TAG, "Monitoring not enabled, stopping")
                stopSelf()
                return@launch
            }

            // Load current automation mode
            val modeId = settingsRepository.getAutomationMode()
            currentMode = ModeRegistry.getMode(modeId)
            Log.i(TAG, "Active mode: ${currentMode.displayName}")

            startForeground()
            networkMonitor.startMonitoring()
        }

        return START_STICKY
    }

    override fun onDestroy() {
        Log.i(TAG, "Service destroyed")
        networkMonitor.stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ==================== Network Change Handling ====================

    private fun handleNetworkChange(networkType: String, ssid: String?) {
        serviceScope.launch {
            settingsRepository.updateCurrentSsid(ssid ?: "")
            
            // Reload mode in case user changed it
            val modeId = settingsRepository.getAutomationMode()
            currentMode = ModeRegistry.getMode(modeId)
            
            val result = when (networkType) {
                Constants.NetworkType.MOBILE -> handleMobileData()
                Constants.NetworkType.WIFI -> handleWifi(ssid)
                else -> {
                    Log.d(TAG, "Unknown network type: $networkType")
                    null
                }
            }
            
            result?.let { processResult(it, networkType) }
        }
    }
    
    private suspend fun handleMobileData(): AutomationResult {
        Log.i(TAG, "Mobile data - triggering ${currentMode.displayName}")
        
        val previousApp = getCurrentForegroundApp()
        val result = currentMode.onMobileData(this@NetworkMonitorService)
        
        // For Tailscale mode, return to previous app after opening Tailscale
        if (currentMode.modeId == Constants.AutomationMode.TAILSCALE) {
            delay(500)
            returnToPreviousApp(previousApp)
        }
        
        return result
    }
    
    private suspend fun handleWifi(ssid: String?): AutomationResult {
        Log.i(TAG, "WiFi detected - checking trusted networks")
        
        // Get trusted network configuration
        val trustedFingerprints = settingsRepository.getTrustedNetworkFingerprints()
        val whitelistedSsids = settingsRepository.getWhitelistedSsids()
        
        // Detect if current network is trusted
        val detection = TrustedNetworkDetector.detectTrustedNetwork(
            context = this@NetworkMonitorService,
            ssid = ssid,
            trustedFingerprints = trustedFingerprints,
            whitelistedSsids = whitelistedSsids
        )
        
        val previousApp = getCurrentForegroundApp()
        
        val result = when (detection) {
            is TrustedNetworkDetector.DetectionResult.Trusted -> {
                Log.i(TAG, "Trusted network: ${detection.networkName} (${detection.method})")
                currentMode.onTrustedWifi(this@NetworkMonitorService, detection.networkName)
            }
            is TrustedNetworkDetector.DetectionResult.Untrusted -> {
                Log.i(TAG, "Untrusted network: ${detection.reason}")
                currentMode.onUntrustedWifi(this@NetworkMonitorService, ssid)
            }
        }
        
        // For Tailscale mode, return to previous app after opening Tailscale
        if (currentMode.modeId == Constants.AutomationMode.TAILSCALE && 
            detection is TrustedNetworkDetector.DetectionResult.Trusted) {
            delay(500)
            returnToPreviousApp(previousApp)
        }
        
        return result
    }
    
    private suspend fun processResult(result: AutomationResult, networkType: String) {
        showNotification(result.title, result.message)
        settingsRepository.updateLastAction(result.actionType, networkType)
    }

    // ==================== Notification ====================

    private fun startForeground() {
        createNotificationChannel()
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, Constants.Service.CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(android.R.drawable.ic_secure)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(
            Constants.Service.NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            Constants.Service.CHANNEL_ID,
            "Network Monitoring",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Monitors network changes for automation"
            setShowBadge(false)
        }
        
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    private fun showNotification(title: String, message: String) {
        val notificationManager = getSystemService(NotificationManager::class.java)
        
        // Create action channel if needed
        val actionChannel = NotificationChannel(
            Constants.Service.ACTION_CHANNEL_ID,
            "Automation Actions",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications for automation actions"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 250, 250)
        }
        notificationManager.createNotificationChannel(actionChannel)

        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, Constants.Service.ACTION_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 250, 250, 250))
            .setTimeoutAfter(10000)
            .build()

        notificationManager.notify(Constants.Service.ACTION_NOTIFICATION_ID, notification)
        Log.i(TAG, "Notification: $title - $message")
    }

    // ==================== App Navigation (for Tailscale workaround) ====================

    private fun getCurrentForegroundApp(): String? {
        return try {
            val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            activityManager.runningAppProcesses
                ?.filter { it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND }
                ?.firstOrNull()
                ?.processName
                ?.substringBefore(":")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get foreground app", e)
            null
        }
    }

    private fun returnToPreviousApp(packageName: String?) {
        try {
            if (packageName == null || 
                packageName == Constants.Tailscale.PACKAGE_NAME || 
                packageName == this.packageName) {
                goToHomeScreen()
                return
            }

            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(launchIntent)
            } else {
                goToHomeScreen()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to return to previous app", e)
            goToHomeScreen()
        }
    }

    private fun goToHomeScreen() {
        try {
            startActivity(Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            Log.e(TAG, "Failed to go to home screen", e)
        }
    }
}
