package io.github.jollysleeper.andtomate

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import io.github.jollysleeper.andtomate.data.SettingsRepository
import io.github.jollysleeper.andtomate.ui.components.*
import io.github.jollysleeper.andtomate.ui.theme.TailscaleAutoConnectTheme
import kotlinx.coroutines.launch

/**
 * Main Activity - Andtomate Network Automation App
 * Manages UI, permissions, and service lifecycle
 */
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    
    // ===================== Permission Launchers =====================
    
    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        when {
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true -> {
                Log.i(TAG, "Fine location permission granted")
                viewModel.onLocationPermissionGranted()
            }
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> {
                Log.i(TAG, "Coarse location permission granted")
                viewModel.onLocationPermissionGranted()
            }
            else -> {
                Log.w(TAG, "Location permission denied")
                viewModel.onLocationPermissionDenied()
            }
        }
    }
    
    private val notificationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.i(TAG, "Notification permission granted")
        } else {
            Log.w(TAG, "Notification permission denied")
        }
    }

    // ===================== Lifecycle =====================

    override fun onCreate(savedInstanceState: Bundle?) {
        setupEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        initializeApp()
        setupUI()
    }
    
    private fun setupEdgeToEdge() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
                detectDarkMode = { resources ->
                    (resources.configuration.uiMode and 
                     android.content.res.Configuration.UI_MODE_NIGHT_MASK) == 
                     android.content.res.Configuration.UI_MODE_NIGHT_YES
                }
            )
        )
    }
    
    private fun initializeApp() {
        checkAndRestartAutomation()
        checkLocationPermission()
        checkNotificationPermission()
    }
    
    private fun setupUI() {
        setContent {
            TailscaleAutoConnectTheme {
                MainScreen(
                    viewModel = viewModel,
                    onOpenTailscale = ::openTailscaleApp,
                    onRequestLocationPermission = ::requestLocationPermission
                )
            }
        }
    }
    
    // ===================== Permission Management =====================
    
    private fun checkLocationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasFineLocation = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            
            val hasCoarseLocation = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            
            Log.i(TAG, "Location permission: ${if (hasFineLocation || hasCoarseLocation) "granted" else "not granted"}")
        }
    }
    
    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            
            if (!hasPermission) {
                Log.i(TAG, "Requesting notification permission")
                notificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    
    private fun requestLocationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            locationPermissionRequest.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }
    
    // ===================== Service Management =====================
    
    private fun checkAndRestartAutomation() {
        lifecycleScope.launch {
            val settingsRepository = SettingsRepository(this@MainActivity)
            val isEnabled = settingsRepository.isMonitoringEnabled()
            if (isEnabled) {
                Log.i(TAG, "Automation was enabled, restarting service")
                viewModel.startService()
            }
        }
    }
    
    // ===================== External App Integration =====================

    private fun openTailscaleApp() {
        io.github.jollysleeper.andtomate.util.ServiceUtils.openTailscaleApp(this)
    }
    
    companion object {
        private const val TAG = "MainActivity"
    }
}

// =====================================================================
// Main Screen Composable
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onOpenTailscale: () -> Unit,
    onRequestLocationPermission: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var showHowItWorks by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // App Branding Header with Info Button
            AppBrandingHeader(
                onShowInfo = { showHowItWorks = true }
            )
            
            // Status Banner
            StatusBanner(
                uiState = uiState,
                viewModel = viewModel
            )

            // Mode Selection Card
            ModeSelectionCard(
                automationMode = uiState.automationMode,
                privateDnsHostname = uiState.privateDnsHostname,
                onModeChange = { viewModel.setAutomationMode(it) },
                onDnsHostnameChange = { viewModel.setPrivateDnsHostname(it) },
                hasPermission = viewModel.checkPrivateDnsPermission()
            )
            
            // SSID Whitelist Card (both modes)
            SsidWhitelistCard(
                automationMode = uiState.automationMode,
                currentSsid = uiState.currentSsid,
                whitelistedSsids = uiState.whitelistedSsids,
                hasLocationPermission = viewModel.hasLocationPermission(),
                onAddSsid = { viewModel.addWhitelistedSsid(it) },
                onRemoveSsid = { viewModel.removeWhitelistedSsid(it) },
                onAddCurrentSsid = { viewModel.addCurrentSsidToWhitelist() },
                onRequestLocationPermission = onRequestLocationPermission,
                onRefreshCurrentSsid = { viewModel.refreshCurrentSsid() }
            )
            
            // Network Fingerprint Card (both modes)
            NetworkFingerprintCard(
                automationMode = uiState.automationMode,
                trustedFingerprints = uiState.trustedNetworkFingerprints,
                onSaveFingerprint = { label -> viewModel.saveCurrentNetworkFingerprint(label) },
                onRemoveFingerprint = { viewModel.removeNetworkFingerprint(it) }
            )

            // Quick Actions Card
            QuickActionsCard(
                uiState = uiState,
                viewModel = viewModel,
                onOpenTailscale = onOpenTailscale
            )
        }
    }
    
    // Show "How it Works" dialog
    if (showHowItWorks) {
        HowItWorksDialog(
            automationMode = uiState.automationMode,
            onDismiss = { showHowItWorks = false }
        )
    }
}

