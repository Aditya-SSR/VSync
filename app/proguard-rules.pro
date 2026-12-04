# V-Sync release rules (R8).

# The Rust scraper is bound by JNI name: keep the class and its native methods untouched.
-keep class com.minimallabs.vsync.bridge.Native { *; }
-keepclasseswithmembernames class * { native <methods>; }

# Errors cross the bridge by name; keep their shape for logs and matching.
-keepclassmembers class com.minimallabs.vsync.bridge.VtopError { *; }

# kotlinx.serialization: serializers are found through Companion.serializer() and $$serializer.
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations
-keepclassmembers class **$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.minimallabs.vsync.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# The VTOP web view talks to its page through @JavascriptInterface methods.
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }

# Keep readable stack traces in crash reports.
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
