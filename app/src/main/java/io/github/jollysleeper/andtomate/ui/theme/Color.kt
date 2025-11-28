package io.github.jollysleeper.andtomate.ui.theme

import androidx.compose.ui.graphics.Color

// Fallback colors for Android 10-11 (before Material You/Dynamic Colors)
// Network/Tech themed: Blue-Green palette for automation/connectivity

// Dark theme colors (Android 10-11 only)
val Blue80: Color = Color(0xFF82B1FF)          // Light blue for primary
val Teal80: Color = Color(0xFF80CBC4)          // Light teal for secondary  
val Cyan80: Color = Color(0xFF84FFFF)          // Light cyan for tertiary

// Light theme colors (Android 10-11 only)
val Blue40: Color = Color(0xFF2979FF)          // Vibrant blue for primary
val Teal40: Color = Color(0xFF00897B)          // Deep teal for secondary
val Cyan40: Color = Color(0xFF00BCD4)          // Cyan for tertiary

// Note: Android 12+ devices (90%+ of users) will use Material You dynamic colors
// These colors only apply to Android 10-11 devices as a fallback
