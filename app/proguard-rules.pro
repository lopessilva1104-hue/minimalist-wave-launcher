# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.minimalist.wavelauncher.**$$serializer { *; }
-keepclassmembers class com.minimalist.wavelauncher.** {
    *** Companion;
}
-keepclasseswithmembers class com.minimalist.wavelauncher.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp / Ktor
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.naming.**
