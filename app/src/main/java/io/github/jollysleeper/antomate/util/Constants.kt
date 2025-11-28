package io.github.jollysleeper.antomate.util

/**
 * Application-wide constants to follow DRY principle and avoid hardcoded strings.
 */
object Constants {
    
    /**
     * Network type identifiers
     */
    object NetworkType {
        const val MOBILE: String = "MOBILE"
        const val WIFI: String = "WIFI"
        const val OTHER: String = "OTHER"
        const val NONE: String = "NONE"
    }
    
    /**
     * Automation mode types
     */
    object AutomationMode {
        const val TAILSCALE: String = "TAILSCALE"
        const val PRIVATE_DNS: String = "PRIVATE_DNS"
    }
    
    /**
     * Action identifiers for tracking user and automated actions
     */
    object Actions {
        const val CONNECT: String = "CONNECT"
        const val DISCONNECT: String = "DISCONNECT"
        const val CONNECT_MANUAL: String = "CONNECT_MANUAL"
        const val DISCONNECT_MANUAL: String = "DISCONNECT_MANUAL"
        const val DNS_ENABLED: String = "DNS_ENABLED"
        const val DNS_DISABLED: String = "DNS_DISABLED"
        const val DNS_ENABLED_MANUAL: String = "DNS_ENABLED_MANUAL"
        const val DNS_DISABLED_MANUAL: String = "DNS_DISABLED_MANUAL"
    }

    /**
     * Tailscale app integration constants
     */
    object Tailscale {
        const val PACKAGE_NAME: String = "com.tailscale.ipn"
        const val RECEIVER_CLASS: String = "com.tailscale.ipn.IPNReceiver"
        const val ACTION_CONNECT: String = "CONNECT_VPN"
        const val ACTION_DISCONNECT: String = "DISCONNECT_VPN"
        const val BROADCAST_PREFIX: String = "com.tailscale.ipn."
    }
    
    /**
     * Private DNS configuration constants
     */
    object PrivateDns {
        const val MODE_OPPORTUNISTIC: String = "opportunistic"
        const val MODE_HOSTNAME: String = "hostname"
        const val MODE_OFF: String = "off"
    }
    
    /**
     * SSID filtering constants
     */
    object Ssid {
        const val UNKNOWN_SSID: String = "<unknown ssid>"
        const val DELIMITER: String = "|||"
    }
    
    /**
     * Service and notification configuration
     */
    object Service {
        const val NOTIFICATION_ID = 1001
        const val ACTION_NOTIFICATION_ID = 1002
        const val CHANNEL_ID = "network_monitoring"
        const val ACTION_CHANNEL_ID = "network_actions"
        const val DEBOUNCE_MS = 30_000L // 30 seconds
    }
    
    /**
     * ADB commands for permissions
     */
    object Adb {
        const val PACKAGE_NAME = "io.github.jollysleeper.antomate"
        const val WRITE_SECURE_SETTINGS_COMMAND = "adb shell pm grant $PACKAGE_NAME android.permission.WRITE_SECURE_SETTINGS"
    }
}

