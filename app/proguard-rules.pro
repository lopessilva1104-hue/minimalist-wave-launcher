# Preserve line numbers for readable crash diagnostics
-keepattributes SourceFile,LineNumberTable,*Annotation*,InnerClasses,Signature,EnclosingMethod

# ---------------------------------------------------------------------------
# 1. Kotlinx Serialization (DataStore Settings, Cached Weather, Open-Meteo DTOs, SAF JSON Backup)
# ---------------------------------------------------------------------------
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
-keep @kotlinx.serialization.Serializable class com.minimalist.wavelauncher.** { *; }

# ---------------------------------------------------------------------------
# 2. Room Database (Entities, DAOs & Generated _Impl)
# ---------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# ---------------------------------------------------------------------------
# 3. Hilt / Dagger & AndroidX WorkManager (@HiltWorker)
# ---------------------------------------------------------------------------
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.minimalist.wavelauncher.data.worker.** { *; }

# ---------------------------------------------------------------------------
# 4. Android System Services, AppWidgetHost & StatusBarManager Reflection
# ---------------------------------------------------------------------------
-keep public class com.minimalist.wavelauncher.MainActivity
-keep public class com.minimalist.wavelauncher.WaveLauncherApp
-keep public class com.minimalist.wavelauncher.data.system.WaveNotificationListenerService { *; }
-keep public class com.minimalist.wavelauncher.data.system.WaveLockAccessibilityService { *; }
-keep public class com.minimalist.wavelauncher.data.system.LauncherAppWidgetHost { *; }
-keep public class com.minimalist.wavelauncher.data.system.LauncherAppWidgetHostView { *; }
-dontwarn android.app.StatusBarManager

# ---------------------------------------------------------------------------
# 5. Ktor Client, OkHttp & Coroutines
# ---------------------------------------------------------------------------
-dontwarn io.ktor.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.naming.**
-dontwarn org.slf4j.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
