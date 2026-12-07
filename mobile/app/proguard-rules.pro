# Preserve Kotlinx Serialization classes and serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.nexusremote.network.protocol.**$$serializer { *; }
-keepclassmembers class com.nexusremote.network.protocol.** { *** Companion; }
-keepclasseswithmembers class com.nexusremote.network.protocol.** { kotlinx.serialization.KSerializer serializer(...); }

# Preserve Retrofit interfaces
-keepattributes Signature, Exceptions
-keepclassmembers,allowshrinking,allowobfuscation interface * { @retrofit2.http.* <methods>; }

# Preserve OkHttp & WebRTC JNI classes
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

# Preserve ML Kit & CameraX
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
