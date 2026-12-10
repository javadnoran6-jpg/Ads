# Keep the Aether core bridge in case it uses reflection or JNI.
-keep class com.example.aethervpn.core.** { *; }
# Adivery SDK keep rules.
-keep class com.adivery.** { *; }
-dontwarn com.adivery.**
