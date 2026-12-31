# Preserve Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class com.iarisu.gallery.data.model.** { *; }

# Preserve Media3 ExoPlayer reflection entry points
-dontwarn androidx.media3.**

# Preserve ExifInterface
-keep class androidx.exifinterface.media.ExifInterface { *; }

# Preserve BiometricPrompt
-keep class androidx.biometric.** { *; }

# Strip debug logs in release
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
