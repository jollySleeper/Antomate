package io.github.jollysleeper.andtomate.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.jollysleeper.andtomate.util.Constants

/**
 * Card for selecting automation mode (Tailscale or Private DNS) and configuring DNS settings
 */
@Composable
fun ModeSelectionCard(
    automationMode: String,
    privateDnsHostname: String,
    onModeChange: (String) -> Unit,
    onDnsHostnameChange: (String) -> Unit,
    hasPermission: Boolean
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Automation Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Modern segmented button for mode selection
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = automationMode == Constants.AutomationMode.TAILSCALE,
                    onClick = { onModeChange(Constants.AutomationMode.TAILSCALE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        SegmentedButtonDefaults.Icon(active = automationMode == Constants.AutomationMode.TAILSCALE) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                ) {
                    Text("Tailscale")
                }
                
                SegmentedButton(
                    selected = automationMode == Constants.AutomationMode.PRIVATE_DNS,
                    onClick = { onModeChange(Constants.AutomationMode.PRIVATE_DNS) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        SegmentedButtonDefaults.Icon(active = automationMode == Constants.AutomationMode.PRIVATE_DNS) {
                            Icon(
                                imageVector = Icons.Default.Dns,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                ) {
                    Text("Private DNS")
                }
            }

            // DNS Configuration (animated appearance)
            AnimatedVisibility(
                visible = automationMode == Constants.AutomationMode.PRIVATE_DNS,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider()
                    
                    var dnsInput by remember(privateDnsHostname) { mutableStateOf(privateDnsHostname) }
                    
                    OutlinedTextField(
                        value = dnsInput,
                        onValueChange = { dnsInput = it },
                        label = { Text("DNS Hostname") },
                        placeholder = { Text("dns.google, dns.adguard.com") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        supportingText = if (dnsInput.isNotEmpty() && dnsInput != privateDnsHostname) {
                            { Text("Press Save to apply changes", style = MaterialTheme.typography.bodySmall) }
                        } else null
                    )
                    
                    FilledTonalButton(
                        onClick = { 
                            onDnsHostnameChange(dnsInput)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = dnsInput.isNotEmpty() && dnsInput != privateDnsHostname
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Configuration")
                    }
                    
                    // Permission warning banner
                    AnimatedVisibility(visible = !hasPermission) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Permission Required",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "Run via ADB:\nadb shell pm grant io.github.jollysleeper.andtomate android.permission.WRITE_SECURE_SETTINGS",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

