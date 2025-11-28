package io.github.jollysleeper.antomate.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.jollysleeper.antomate.util.Constants

/**
 * Dialog showing how the automation works based on selected mode
 */
@Composable
fun HowItWorksDialog(
    automationMode: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.8f),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "How it Works",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close"
                        )
                    }
                }
                
                HorizontalDivider()
                
                // Scrollable content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (automationMode == Constants.AutomationMode.TAILSCALE) {
                        TailscaleModeInfo()
                    } else {
                        PrivateDnsModeInfo()
                    }
                }
                
                // Close button
                HorizontalDivider()
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Got it!")
                }
            }
        }
    }
}

@Composable
private fun TailscaleModeInfo() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InfoItem(
            icon = Icons.Default.Settings,
            title = "Automatic Connection",
            text = "Automatically connects Tailscale VPN when switching to mobile data"
        )
        InfoItem(
            icon = Icons.Default.WifiPassword,
            title = "Smart WiFi Detection",
            text = "Only disconnects on trusted WiFi networks. Stays connected on untrusted/public WiFi for security!"
        )
        InfoItem(
            icon = Icons.Default.Lock,
            title = "Secure by Default",
            text = "VPN stays connected on unknown WiFi networks. Add your home/office WiFi as trusted to auto-disconnect there."
        )
        InfoItem(
            icon = Icons.Default.Fingerprint,
            title = "Network Fingerprinting",
            text = "Identify trusted networks without location permission using gateway IP and DNS server"
        )
        InfoItem(
            icon = Icons.Default.TouchApp,
            title = "Manual Controls",
            text = "Use Quick Actions to manually connect/disconnect anytime"
        )
        InfoItem(
            icon = Icons.Default.Notifications,
            title = "Background Service",
            text = "Runs with persistent notification to monitor network changes"
        )
        InfoItem(
            icon = Icons.Default.Security,
            title = "Privacy First",
            text = "All automation happens locally on your device. No data collection."
        )
    }
}

@Composable
private fun PrivateDnsModeInfo() {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InfoItem(
            icon = Icons.Default.Settings,
            title = "Automatic DNS",
            text = "Automatically enables Private DNS on mobile data for ad-blocking and security"
        )
        InfoItem(
            icon = Icons.Default.WifiPassword,
            title = "Smart WiFi Filtering",
            text = "Whitelist trusted networks (home, office) to disable Private DNS only on those networks"
        )
        InfoItem(
            icon = Icons.Default.Lock,
            title = "Enhanced Security",
            text = "Private DNS stays enabled on non-whitelisted WiFi networks for better security"
        )
        InfoItem(
            icon = Icons.Default.Fingerprint,
            title = "Network Fingerprinting",
            text = "Advanced feature to identify networks without location permission using gateway IP and DNS"
        )
        InfoItem(
            icon = Icons.Default.Language,
            title = "Custom DNS",
            text = "Configure any DNS hostname: dns.google, dns.adguard.com, NextDNS, etc."
        )
        InfoItem(
            icon = Icons.Default.Security,
            title = "Permission Required",
            text = "Requires WRITE_SECURE_SETTINGS permission via ADB to modify system DNS settings"
        )
        
        // Copyable ADB command
        CopyableCommand(
            command = Constants.Adb.WRITE_SECURE_SETTINGS_COMMAND,
            onCopy = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("ADB Command", Constants.Adb.WRITE_SECURE_SETTINGS_COMMAND)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "Command copied!", Toast.LENGTH_SHORT).show()
            }
        )
        
        InfoItem(
            icon = Icons.Default.Notifications,
            title = "Background Service",
            text = "Runs with persistent notification to monitor network changes"
        )
    }
}

@Composable
private fun InfoItem(
    icon: ImageVector,
    title: String,
    text: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CopyableCommand(
    command: String,
    onCopy: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 36.dp), // Align with InfoItem text
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = command,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(
                onClick = onCopy,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy command",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

