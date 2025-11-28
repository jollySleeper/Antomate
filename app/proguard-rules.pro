# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Compose - Keep only what's necessary
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.runtime.**

# DataStore - Keep preferences classes
-keepclassmembers class * extends androidx.datastore.preferences.core.Preferences {
    *;
}
-dontwarn androidx.datastore.**

# Keep ViewModel classes
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Kotlin coroutines
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# Keep data classes for DataStore (reflection usage)
-keep class io.github.jollysleeper.andtomate.data.** { *; }

# Keep Service and Receiver classes (accessed by Android framework)
-keep class io.github.jollysleeper.andtomate.service.** { *; }
-keep class io.github.jollysleeper.andtomate.receiver.** { *; }

# Keep MainActivity (entry point)
-keep class io.github.jollysleeper.andtomate.MainActivity { *; }

# Optimize other app classes (ViewModel, etc.)
-keepclassmembers class io.github.jollysleeper.andtomate.MainViewModel {
    public <methods>;
}

# Keep generic signatures for better optimization
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable

# Remove logging in release builds for better performance
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
