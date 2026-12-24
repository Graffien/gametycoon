# R8 / ProGuard configuration for PixelForge Tycoon

# Preserve metadata required by Firebase Firestore reflection & Kotlin data classes
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Preserve @Keep annotated Firestore models and their members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Preserve Firestore data transfer models
-keep class com.example.model.CloudSaveSlot { *; }
-keep class com.example.model.SaveSlotPayload { *; }
-keep class com.example.model.HallOfFameEntry { *; }

# Preserve Jetpack Credential Manager & Google Identity Services classes used via reflection
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Strip verbose and debug logs in release builds to avoid leaking runtime diagnostics
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
