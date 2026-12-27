# OpenTone keeps no reflection of its own; the libraries bring their own rules.
# Media3's session and the playback service are reached by name from the system.
-keep class com.aerouslabs.opentone.player.PlaybackService { *; }
-keep class com.aerouslabs.opentone.player.KeepService { *; }
# kotlinx.serialization: the generated serializers of the catalogue's models.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.aerouslabs.opentone.** { *** Companion; }
-keepclasseswithmembers class com.aerouslabs.opentone.** { kotlinx.serialization.KSerializer serializer(...); }
