# Keep JavaScript bridge classes
-keepclassmembers class com.vscodemobile.bridge.** {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.vscodemobile.bridge.** { *; }

# Keep models used in JSON serialization
-keep class com.vscodemobile.model.** { *; }
