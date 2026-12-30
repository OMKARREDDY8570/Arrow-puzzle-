# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.wayline.arrowescape.**$$serializer { *; }
-keepclassmembers class com.wayline.arrowescape.** {
    *** Companion;
}
-keepclasseswithmembers class com.wayline.arrowescape.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Google Mobile Ads classes safe under R8
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.android.gms.ads.**
