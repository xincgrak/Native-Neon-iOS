# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Repackage and flatten internal helper packages in obfuscated release builds
-repackageclasses 'o'
-allowaccessmodification
-keepattributes Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile
-optimizationpasses 5
-overloadaggressively
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Strip debug logging in release builds to reduce reverse-engineering surface
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Protect billing client API contracts and Room generated entities
-keep class com.android.billingclient.api.** { *; }
-keep class com.example.data.*Entity { *; }
-keepclassmembers class com.example.data.*Entity { *; }
-keep class com.example.game.model.** { *; }

# Allow aggressive renaming of internal security, economy, LAN, and combat helpers
-keepnames class com.example.MainActivity

